package com.example.data

import android.util.Log
import com.example.model.ShortTermPlanItem
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

sealed interface KmzhAiScanState {
  data object Idle : KmzhAiScanState

  data class Scanning(val fileName: String) : KmzhAiScanState

  data class Success(val itemCount: Int, val fileName: String) : KmzhAiScanState

  data class Error(val message: String) : KmzhAiScanState
}

object KmzhPdfAiAnalyzer {
  private const val TAG = "KmzhPdfAiAnalyzer"
  private const val PRIMARY_TIMEOUT_MS = 25_000L
  private const val FALLBACK_TIMEOUT_MS = 35_000L
  private const val MAX_INLINE_PDF_BYTES = 19 * 1024 * 1024

  private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
  private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
  private val TRANSIENT_SERVER_ERROR_PHRASES =
    listOf(
      "unavailable",
      "overloaded",
      "high demand",
      "resource exhausted",
      "resource_exhausted",
      "quota",
      "rate limit",
      "too many requests",
      "deadline exceeded",
    )

  private val kmzhLessonItemSchema =
    Schema.obj(
      properties =
        mapOf(
          "chapter" to
            Schema.string(
              description = "Chapter or unit title (Тарау / Бөлім / Раздел) for this lesson"
            ),
          "dateIso" to
            Schema.string(
              description =
                "Lesson date formatted as YYYY-MM-DD (or DD.MM.YYYY if extracted verbatim)"
            ),
          "subject" to Schema.string(description = "School subject name (Пән / Предмет)"),
          "className" to Schema.string(description = "Grade or class label (e.g. 7 «А»)"),
          "topic" to Schema.string(description = "Lesson topic / title (Сабақ тақырыбы / Тема урока)"),
          "objective" to
            Schema.string(
              description = "Learning objective (Оқу мақсаты / Сабақ мақсаты / Цели обучения)"
            ),
        ),
      optionalProperties = listOf("chapter", "dateIso", "subject", "className", "objective"),
    )

  private val kmzhDocumentSchema =
    Schema.obj(
      properties =
        mapOf(
          "chapter" to
            Schema.string(
              description = "Main chapter / unit / section title at the top of the PDF plan (Тарау / Бөлім)"
            ),
          "subject" to Schema.string(description = "Overall subject name in the document"),
          "className" to Schema.string(description = "Overall class or grade level in the document"),
          "lessons" to
            Schema.array(
              items = kmzhLessonItemSchema,
              description = "Ordered list of all lesson rows extracted from the PDF short-term plan",
            ),
        ),
      optionalProperties = listOf("chapter", "subject", "className"),
    )

  private fun kmzhConfig(level: ThinkingLevel) = generationConfig {
    responseMimeType = "application/json"
    responseSchema = kmzhDocumentSchema
    maxOutputTokens = 8192
    thinkingConfig = thinkingConfig { thinkingLevel = level }
  }

  private val primaryModel by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-4-hydrogen",
      generationConfig = kmzhConfig(ThinkingLevel.LOW),
    )
  }

  private val fallbackModel by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-3.5-flash-lite",
      generationConfig = kmzhConfig(ThinkingLevel.MINIMAL),
    )
  }

  private fun isTransientAiFailure(e: Exception): Boolean {
    if (e is RequestTimeoutException || e is QuotaExceededException) {
      return true
    }
    if (e is ServerException) {
      val message = e.message.orEmpty().lowercase()
      if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
        return false
      }
      return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
        TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
    }
    return false
  }

  private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
    try {
      return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
    } catch (e: TimeoutCancellationException) {
      currentCoroutineContext().ensureActive()
      Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (!isTransientAiFailure(e)) {
        throw e
      }
      Log.w(TAG, "Primary model hit transient error; falling back", e)
    }
    return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
  }

  suspend fun analyzePdf(
    userId: String,
    pdfFileName: String,
    pdfInternalPath: String,
    defaultSubject: String,
    defaultTodayIso: String = PersonalScheduleHelper.todayIso(),
  ): List<ShortTermPlanItem> {
    val pdfBytes =
      withContext(Dispatchers.IO) {
        val file = File(pdfInternalPath)
        if (!file.exists() || file.length() == 0L) {
          error("Таңдалған PDF файл бос немесе табылмады.")
        }
        if (file.length() > MAX_INLINE_PDF_BYTES) {
          error("PDF өлшемі 19 МБ-тан аспауы керек.")
        }
        file.readBytes()
      }

    val promptText =
      """
      Сен мектеп мұғалімінің қысқа мерзімді жоспарын (ҚМЖ / КСП / Lesson Plan) талдайтын жүйесің.
      Берілген PDF құжатын мұқият сканерлеп, кесте немесе мәтін түріндегі барлық сабақтарды дәл шығарып бер:
      1) chapter: жоспардың басындағы тарау / бөлім (Тарау / Бөлім / Раздел) атауы.
      2) lessons тізіміндегі әр сабақ үшін:
         - chapter: сол сабақ жататын тарау атауы (бос болса жоғарғы chapter)
         - dateIso: сабаққа қойылған күні YYYY-MM-DD форматында (мысалы 2026-04-15). Егер тек DD.MM.YYYY берілсе, соны жаз. Егер күн мүлде көрсетілмесе бос қалдыр.
         - topic: сабақ тақырыбы (Сабақ тақырыбы / Тема урока).
         - objective: сабақ мақсаты / оқу мақсаты (Сабақ мақсаты / Оқу мақсаты / Цели обучения).
         - subject, className: пән және сынып (егер құжатта көрсетілсе).
      PDF-тегі түпнұсқа тілді (қазақша немесе орысша) сақта, ойдан сабақ қоспа.
      """
        .trimIndent()

    val requestContent = content {
      inlineData(pdfBytes, "application/pdf")
      text(promptText)
    }

    val jsonString = runWithFallback { model ->
      val buffer = StringBuilder()
      model.generateContentStream(requestContent).collect { chunk ->
        buffer.append(chunk.text.orEmpty())
      }
      buffer.toString()
    }

    if (jsonString.isBlank()) {
      error("ЖИ бос жауап қайтарды. Қайта тексеріп көріңіз.")
    }

    val parsedItems =
      parseKmzhJsonResponse(
        jsonString = jsonString,
        userId = userId,
        pdfFileName = pdfFileName,
        pdfInternalPath = pdfInternalPath,
        defaultSubject = defaultSubject,
        defaultTodayIso = defaultTodayIso,
      )

    if (parsedItems.isEmpty()) {
      error("PDF ішінен сабақ кестесі табылмады.")
    }

    return parsedItems
  }

  internal fun parseKmzhJsonResponse(
    jsonString: String,
    userId: String,
    pdfFileName: String,
    pdfInternalPath: String,
    defaultSubject: String,
    defaultTodayIso: String,
    nowMillis: Long = System.currentTimeMillis(),
  ): List<ShortTermPlanItem> {
    val root = JSONObject(jsonString)
    val docChapter = root.optString("chapter", "").trim()
    val docSubject = root.optString("subject", "").trim()
    val docClass = root.optString("className", "").trim()
    val lessonsArray = root.optJSONArray("lessons") ?: return emptyList()

    val batchPrefix = "kmzh_ai_${nowMillis}"
    return buildList {
      for (i in 0 until lessonsArray.length()) {
        val obj = lessonsArray.optJSONObject(i) ?: continue
        val topic = obj.optString("topic", "").trim()
        val objective = obj.optString("objective", "").trim()
        if (topic.isBlank() && objective.isBlank()) continue

        val itemChapter = obj.optString("chapter", "").trim().ifBlank { docChapter }
        val rawDate = obj.optString("dateIso", "").trim()
        val itemDateIso =
          PersonalScheduleHelper.normalizeDateIsoOrFallback(rawDate, defaultTodayIso)
        val itemSubject =
          obj.optString("subject", "").trim().ifBlank { docSubject }.ifBlank { defaultSubject }
        val itemClass = obj.optString("className", "").trim().ifBlank { docClass }

        add(
          ShortTermPlanItem(
            id = "${batchPrefix}_$i",
            userId = userId,
            dateIso = itemDateIso,
            subject = itemSubject,
            className = itemClass,
            topic = topic.ifBlank { objective },
            objective = objective,
            chapter = itemChapter,
            pdfFileName = pdfFileName,
            pdfInternalPath = pdfInternalPath,
            updatedAtMillis = nowMillis,
          )
        )
      }
    }
  }
}
