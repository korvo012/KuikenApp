package com.example.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.Log
import com.example.model.ShortTermPlanItem
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseStoppedException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.UnknownException
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import java.io.File
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

private class KtzhTruncatedJsonException(message: String) : IllegalStateException(message)

sealed interface KmzhAiScanState {
  data object Idle : KmzhAiScanState

  data class Scanning(
    val fileName: String,
    val currentPage: Int = 0,
    val totalPages: Int = 0,
    val extractedCount: Int = 0,
  ) : KmzhAiScanState

  data class Success(val itemCount: Int, val fileName: String) : KmzhAiScanState

  data class Error(val message: String) : KmzhAiScanState
}

internal data class ParsedKtzhBatch(
  val academicYear: String,
  val chapter: String,
  val subject: String,
  val className: String,
  val items: List<ShortTermPlanItem>,
)

object KmzhPdfAiAnalyzer {
  private const val TAG = "KmzhPdfAiAnalyzer"
  private const val PRIMARY_TIMEOUT_MS = 25_000L
  private const val FALLBACK_TIMEOUT_MS = 35_000L
  private const val SPLIT_STAGE_TIMEOUT_MS = 25_000L
  private const val MAX_DIRECT_INLINE_PDF_BYTES = 10 * 1024 * 1024
  private const val MAX_INLINE_PAGES = 3
  private const val PAGES_PER_BATCH = 2
  private const val MAX_PDF_FILE_BYTES = 20 * 1024 * 1024
  private const val MAX_RENDERED_PAGES = 60
  private const val RENDER_MAX_DIMENSION_PX = 2200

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
  private val HEADER_PLACEHOLDER_TOPICS =
    setOf(
      "сабақ тақырыбы",
      "сабақтың тақырыбы",
      "тақырыбы",
      "тема урока",
      "тема",
      "№",
      "р/с",
    )

  private val kmzhLessonItemSchema =
    Schema.obj(
      properties =
        mapOf(
          "rowNumber" to
            Schema.integer(
              description = "Original row / lesson number from the table № / р/с column if shown"
            ),
          "chapter" to
            Schema.string(
              description =
                "Section, chapter, or unit title (Тарау / Бөлім / Раздел) active for this lesson row"
            ),
          "dateIso" to
            Schema.string(
              description =
                "Exact date from the table date column (YYYY-MM-DD, DD.MM.YYYY, or DD.MM verbatim). Leave empty only if the date cell is blank."
            ),
          "subject" to
            Schema.string(
              description =
                "Exact school subject name from inside the document without extra words (e.g. Алгебра, Физика, Қазақ тілі)"
            ),
          "className" to
            Schema.string(description = "Grade or class label from inside the document (e.g. 7-сынып or 7 «А»)"),
          "topic" to
            Schema.string(description = "Lesson topic / title (Сабақ тақырыбы / Тема урока)"),
          "objective" to
            Schema.string(
              description =
                "Learning objective (Оқу мақсаты / Сабақ мақсаты / Цели обучения)"
            ),
        ),
      optionalProperties =
        listOf("rowNumber", "chapter", "dateIso", "subject", "className", "objective"),
    )

  private val kmzhDocumentSchema =
    Schema.obj(
      properties =
        mapOf(
          "academicYear" to
            Schema.string(
              description =
                "Academic year from document header or cover if present, e.g. 2025-2026 or 2026-2027"
            ),
          "chapter" to
            Schema.string(
              description = "Active chapter / unit / section title (Тарау / Бөлім / Раздел)"
            ),
          "subject" to
            Schema.string(
              description =
                "Canonical subject name stated inside the KTZH document (e.g. Алгебра, Геометрия, Физика, Қазақ тілі)"
            ),
          "className" to
            Schema.string(
              description =
                "Overall class or grade level stated inside the KTZH document (e.g. 7-сынып or 7 «А»)"
            ),
          "lessons" to
            Schema.array(
              items = kmzhLessonItemSchema,
              description =
                "Complete ordered list of all lesson rows extracted ONLY from the calendar-thematic plan (КТЖ / КТП) table",
            ),
        ),
      optionalProperties = listOf("academicYear", "chapter", "subject", "className"),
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

  internal fun hasPdfHeader(bytes: ByteArray): Boolean {
    if (bytes.size < 4) return false
    val limit = minOf(bytes.size - 4, 1024)
    for (i in 0..limit) {
      if (
        bytes[i] == '%'.code.toByte() &&
          bytes[i + 1] == 'P'.code.toByte() &&
          bytes[i + 2] == 'D'.code.toByte() &&
          bytes[i + 3] == 'F'.code.toByte()
      ) {
        return true
      }
    }
    return false
  }

  internal fun hasOfflineNetworkCause(throwable: Throwable?): Boolean {
    var cur: Throwable? = throwable
    var depth = 0
    while (cur != null && depth < 12) {
      if (
        cur is UnknownHostException ||
          cur is ConnectException ||
          cur is NoRouteToHostException
      ) {
        return true
      }
      cur = cur.cause
      depth++
    }
    return false
  }

  internal fun hasSocketTimeoutCause(throwable: Throwable?): Boolean {
    var cur: Throwable? = throwable
    var depth = 0
    while (cur != null && depth < 12) {
      val name = cur.javaClass.name
      if (cur is SocketTimeoutException || name.endsWith("SocketTimeoutException")) {
        return true
      }
      cur = cur.cause
      depth++
    }
    return false
  }

  internal fun describeCauseChain(throwable: Throwable?): String {
    if (throwable == null) return ""
    val parts = mutableListOf<String>()
    var cur: Throwable? = throwable
    var depth = 0
    while (cur != null && depth < 6) {
      val cls = cur.javaClass.simpleName.ifBlank { "Throwable" }
      val msg = cur.message?.trim().orEmpty()
      parts += if (msg.isNotBlank()) "$cls: $msg" else cls
      cur = cur.cause
      depth++
    }
    return parts.joinToString(" -> ")
  }

  internal fun isAppCheckOrAuthFailure(e: Exception): Boolean {
    if (e is ServerException) {
      val msg = e.message.orEmpty().lowercase()
      return "app check" in msg || Regex("\\b(?:401|403)\\b").containsMatchIn(msg)
    }
    return false
  }

  internal fun isTransientAiFailure(e: Exception): Boolean {
    if (e is RequestTimeoutException || e is QuotaExceededException) {
      return true
    }
    if (e is UnknownException) {
      return !hasOfflineNetworkCause(e)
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

  internal fun toUserFriendlyErrorMessage(e: Exception, fallbackMessage: String): String {
    if (hasOfflineNetworkCause(e)) {
      return "Интернет байланысы жоқ немесе серверге қосылу мүмкін болмады. Желіні тексеріп қайта көріңіз."
    }
    if (
      e is TimeoutCancellationException ||
        e is RequestTimeoutException ||
        hasSocketTimeoutCause(e)
    ) {
      return "Уақыт асып кетті. Интернет байланысын немесе PDF өлшемін тексеріп қайта көріңіз."
    }
    if (isAppCheckOrAuthFailure(e)) {
      return "Қолданбаны тексеру (App Check) қатесі шықты. Интернетті тексеріп, қолданбаны қайта ашып көріңіз."
    }
    if (e is QuotaExceededException) {
      return "Қазір ЖИ сұраныс шегі толып тұр. Біраз уақыттан соң қайта көріңіз."
    }
    if (e is ServerException) {
      val msg = e.message.orEmpty().lowercase()
      if (TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) || "overloaded" in msg || "unavailable" in msg) {
        return "ЖИ сервері уақытша бос емес. Біраз уақыттан соң қайта көріңіз."
      }
    }
    if (e is UnknownException) {
      val root = generateSequence<Throwable>(e) { it.cause }.lastOrNull()
      val rootHint =
        root?.let { r ->
          val cls = r.javaClass.simpleName
          val m = r.message?.trim().orEmpty().take(80)
          if (m.isNotBlank() && m != "Something unexpected happened.") "$cls: $m" else cls
        }.orEmpty()
      return if (rootHint.isNotBlank()) {
        "PDF құжатын ЖИ арқылы талдау мүмкін болмады ($rootHint)."
      } else {
        "PDF құжатын ЖИ арқылы талдау кезінде күтпеген қате шықты. Қайта көріңіз."
      }
    }
    return e.localizedMessage?.takeIf { it.isNotBlank() && it != "Something unexpected happened." }
      ?: fallbackMessage
  }

  private fun isTruncationOrParseFailure(e: Exception): Boolean =
    e is ResponseStoppedException || e is KtzhTruncatedJsonException

  private fun canSplitOrFallback(e: Exception): Boolean =
    isTruncationOrParseFailure(e) ||
      e is TimeoutCancellationException ||
      isTransientAiFailure(e) ||
      (e is UnknownException && !hasOfflineNetworkCause(e))

  private suspend fun generateJsonText(model: GenerativeModel, requestContent: Content): String {
    val startMs = System.currentTimeMillis()
    try {
      val buffer = StringBuilder()
      model.generateContentStream(requestContent).collect { chunk ->
        buffer.append(chunk.text.orEmpty())
      }
      val streamed = buffer.toString().trim()
      if (streamed.isNotBlank()) {
        return streamed
      }
      Log.w(TAG, "Stream returned empty text; trying unary generateContent")
    } catch (e: CancellationException) {
      throw e
    } catch (e: ResponseStoppedException) {
      throw e
    } catch (e: UnknownException) {
      if (hasOfflineNetworkCause(e)) {
        throw e
      }
      val elapsed = System.currentTimeMillis() - startMs
      if (elapsed > 18_000L) {
        throw e
      }
      Log.w(
        TAG,
        "Streaming failed with UnknownException (${describeCauseChain(e)}); trying unary generateContent",
        e,
      )
    }
    return model.generateContent(requestContent).text.orEmpty().trim()
  }

  private suspend fun <T> runWithFallback(
    primaryTimeoutMs: Long = PRIMARY_TIMEOUT_MS,
    fallbackTimeoutMs: Long = FALLBACK_TIMEOUT_MS,
    block: suspend (GenerativeModel) -> T,
  ): T {
    try {
      return withTimeout(primaryTimeoutMs) { block(primaryModel) }
    } catch (e: TimeoutCancellationException) {
      currentCoroutineContext().ensureActive()
      Log.w(TAG, "Primary model timed out after ${primaryTimeoutMs}ms; falling back", e)
    } catch (e: CancellationException) {
      throw e
    } catch (e: ResponseStoppedException) {
      // Do not burn another 35s retrying MAX_TOKENS on fallback; let caller split pages cleanly.
      throw e
    } catch (e: Exception) {
      if (!isTransientAiFailure(e)) {
        throw e
      }
      Log.w(
        TAG,
        "Primary model hit recoverable error (${describeCauseChain(e)}); falling back",
        e,
      )
    }
    return withTimeout(fallbackTimeoutMs) { block(fallbackModel) }
  }

  private fun getPdfPageCount(pdfFile: File): Int =
    ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
      PdfRenderer(pfd).use { renderer -> renderer.pageCount }
    }

  private fun renderPdfPageRangeToBitmaps(
    pdfFile: File,
    startPage: Int,
    endPageExclusive: Int,
  ): List<Bitmap> {
    val bitmaps = mutableListOf<Bitmap>()
    try {
      ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
        PdfRenderer(pfd).use { renderer ->
          val safeStart = startPage.coerceAtLeast(0)
          val safeEnd = minOf(endPageExclusive, renderer.pageCount, MAX_RENDERED_PAGES)
          for (i in safeStart until safeEnd) {
            renderer.openPage(i).use { page ->
              val srcW = max(page.width, 1)
              val srcH = max(page.height, 1)
              val scale = RENDER_MAX_DIMENSION_PX.toFloat() / max(srcW, srcH).toFloat()
              val targetW = max((srcW * scale).roundToInt(), 1)
              val targetH = max((srcH * scale).roundToInt(), 1)
              val bitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
              Canvas(bitmap).drawColor(Color.WHITE)
              page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
              bitmaps += bitmap
            }
          }
        }
      }
    } catch (t: Throwable) {
      bitmaps.forEach { runCatching { it.recycle() } }
      bitmaps.clear()
      throw t
    }
    return bitmaps
  }

  private fun buildKtzhTablePrompt(
    pdfFileName: String = "",
    pageRangeNote: String = "",
    carriedAcademicYear: String = "",
    carriedChapter: String = "",
    carriedSubject: String = "",
    carriedClassName: String = "",
    lastExtractedTopic: String = "",
  ): String {
    val contextLines = buildList {
      if (pdfFileName.isNotBlank()) add("- Файл атауы (тек қосымша бағдар): $pdfFileName")
      if (pageRangeNote.isNotBlank()) add("- Беттер / бөлік: $pageRangeNote")
      if (carriedAcademicYear.isNotBlank()) add("- Алдыңғы беттерден анықталған оқу жылы: $carriedAcademicYear")
      if (carriedChapter.isNotBlank()) add("- Алдыңғы беттен жалғасып келе жатқан тарау/бөлім: $carriedChapter")
      if (carriedSubject.isNotBlank()) add("- Алдыңғы беттерден анықталған пән: $carriedSubject")
      if (carriedClassName.isNotBlank()) add("- Алдыңғы беттерден анықталған сынып: $carriedClassName")
      if (lastExtractedTopic.isNotBlank()) {
        add("- Алдыңғы бөліктегі соңғы сабақ: $lastExtractedTopic (осыдан кейінгі жолдарды қалдырмай жалғастырып көшір)")
      }
    }
    val contextBlock =
      if (contextLines.isNotEmpty()) {
        "\nҚұжат контексі:\n${contextLines.joinToString("\n")}\n"
      } else {
        ""
      }

    return """
      Сен мектеп мұғалімінің күнтізбелік-тақырыптық жоспарынан (КТЖ / КТП / Календарно-тематический план) ТЕК КЕСТЕНІ ҒАНА әріппе-әріп дәлме-дәл көшіретін жүйесің.
      ТАЛАПТАР:
      1) ТЕК КТЖ КЕСТЕСІН КӨШІР: титул бетті, «Бекітемін / Келісілді» бұрыштамасын, мұқабаны, «Түсінік хат / Пояснительная записка» мәтінін және қол қою жолдарын МҮЛДЕМ КӨШІРМЕ. Егер бұл беттерде сабақ кестесі жоқ болса (тек мұқаба немесе түсінік хат), бірақ ішінде сынып/пән/оқу жылы жазылған болса — оларды жоғарғы өрістерге міндетті түрде толтырып, lessons = [] қайтар.
      2) БҮКІЛ КЕСТЕНІ ҚАТЕСІЗ ТОЛЫҚ КӨШІР: кестедегі әрбір сабақ жолын БІРЕУІН ДЕ ҚАЛДЫРМАЙ, үстінен астына дейін ретімен дәл көшір. Тақырыпты (topic) және оқу мақсатын (objective) қысқартпа, оқу мақсатының кодтарын (мысалы 7.1.2.1) толық сақта.
      3) ДАТАСЫМЕН ДҰРЫС КӨШІР (dateIso): ТЕК «Мерзімі / Күні / Дата / Сроки / Өткізілетін мерзімі / Уақыты» бағанындағы күнді дәл оқып жаз (YYYY-MM-DD, DD.MM.YYYY немесе DD.MM). Сағат санын («1», «2») немесе оқу мақсатының кодын («5.2.1.1») күнмен шатастырма! Егер бір күн ұяшығы бірнеше жолға біріктірілген (merged) болса, сол күнді ішіндегі барлық жолдарға жаз.
      4) ТАРАУ / БӨЛІМ (chapter): кестеде бөлім/тарау атауы жол үстінде немесе сол жақ біріктірілген ұяшықта тұрса, оны ішіндегі барлық сабақ жолдарының chapter өрісіне міндетті түрде жаз.
      5) ПӘН МЕН СЫНЫПТЫ КТЖ ІШІНЕН АЛ (subject, className): құжат тақырыбынан немесе кесте үстінен пәннің нақты таза атауын («Алгебра», «Геометрия», «Информатика», «Математика», «Қазақ тілі», «Физика» — «пәні» деген сөзсіз) және сыныпты («7-сынып», «7 «А»») дәл оқы. Бүкіл кесте бойы сол таза пән атауын өзгертпей сақта (тек PDF ішінде басқа пән/сынып кестесі басталса ғана ауыстыр).
      6) PDF-тегі түпнұсқа тілді (қазақша/орысша әріптерін ә, і, ң, ғ, ү, ұ, қ, ө, һ қатесіз) сақта, ешнәрсе ойдан қоспа.$contextBlock
    """
      .trimIndent()
  }

  suspend fun analyzePdf(
    userId: String,
    pdfFileName: String,
    pdfInternalPath: String,
    defaultSubject: String,
    defaultTodayIso: String = PersonalScheduleHelper.todayIso(),
    onProgress: (currentPage: Int, totalPages: Int, extractedCount: Int) -> Unit = { _, _, _ -> },
  ): List<ShortTermPlanItem> {
    val pdfFile = File(pdfInternalPath)
    val pdfBytes =
      withContext(Dispatchers.IO) {
        if (!pdfFile.exists() || pdfFile.length() == 0L) {
          error("Таңдалған PDF файл бос немесе табылмады.")
        }
        if (pdfFile.length() > MAX_PDF_FILE_BYTES) {
          error("PDF өлшемі 20 МБ-тан аспауы керек.")
        }
        val bytes = pdfFile.readBytes()
        if (!hasPdfHeader(bytes)) {
          error("Таңдалған файл жарамды PDF форматында емес.")
        }
        bytes
      }

    val pageCount =
      withContext(Dispatchers.IO) {
        runCatching { getPdfPageCount(pdfFile) }.getOrDefault(0)
      }
    val nowMillis = System.currentTimeMillis()
    onProgress(0, pageCount.coerceAtLeast(1), 0)

    // Short PDFs (<= 3 pages & <= 10 MB): try direct inline PDF first; fall back seamlessly to
    // batched bitmap scanning on truncation, timeout, or transient failure.
    if (pageCount in 1..MAX_INLINE_PAGES && pdfBytes.size <= MAX_DIRECT_INLINE_PDF_BYTES) {
      val inlinePrompt = buildKtzhTablePrompt(pdfFileName = pdfFileName, pageRangeNote = "1–$pageCount")
      val inlineRequestContent = content {
        inlineData(pdfBytes, "application/pdf")
        text(inlinePrompt)
      }
      try {
        val jsonString =
          runWithFallback(
            primaryTimeoutMs = SPLIT_STAGE_TIMEOUT_MS,
            fallbackTimeoutMs = FALLBACK_TIMEOUT_MS,
          ) { model ->
            generateJsonText(model, inlineRequestContent)
          }
        if (jsonString.isNotBlank()) {
          val parsed =
            parseKmzhJsonResponse(
              jsonString = jsonString,
              userId = userId,
              pdfFileName = pdfFileName,
              pdfInternalPath = pdfInternalPath,
              defaultSubject = "",
              defaultTodayIso = defaultTodayIso,
              nowMillis = nowMillis,
            )
          if (parsed.isNotEmpty()) {
            onProgress(pageCount, pageCount, parsed.size)
            return applyFinalSubjectFallback(parsed, pdfFileName, defaultSubject)
          }
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        if (hasOfflineNetworkCause(e) || isAppCheckOrAuthFailure(e)) {
          throw e
        }
        currentCoroutineContext().ensureActive()
        Log.w(
          TAG,
          "Inline PDF pass needs batched page extraction (${describeCauseChain(e)}); scanning rendered pages",
          e,
        )
      }
    }

    val effectivePages =
      when {
        pageCount > 0 -> minOf(pageCount, MAX_RENDERED_PAGES)
        else -> MAX_RENDERED_PAGES
      }
    val batchedItems =
      analyzePdfInBatches(
        pdfFile = pdfFile,
        totalPages = effectivePages,
        userId = userId,
        pdfFileName = pdfFileName,
        pdfInternalPath = pdfInternalPath,
        defaultTodayIso = defaultTodayIso,
        nowMillis = nowMillis,
        onProgress = onProgress,
      )

    if (batchedItems.isEmpty()) {
      error("PDF ішінен КТЖ кестесі табылмады.")
    }
    return applyFinalSubjectFallback(batchedItems, pdfFileName, defaultSubject)
  }

  private fun applyFinalSubjectFallback(
    items: List<ShortTermPlanItem>,
    pdfFileName: String,
    defaultSubject: String,
  ): List<ShortTermPlanItem> {
    val firstDiscoveredSubject =
      items
        .firstNotNullOfOrNull {
          PersonalScheduleHelper.cleanKtzhSubjectLabel(it.subject).takeIf { s -> s.isNotBlank() }
        }
        .orEmpty()
    val cleanDefault = PersonalScheduleHelper.cleanKtzhSubjectLabel(defaultSubject)
    return items.map { item ->
      val cleaned = PersonalScheduleHelper.cleanKtzhSubjectLabel(item.subject)
      val resolvedSubject =
        cleaned.ifBlank { firstDiscoveredSubject }.ifBlank { cleanDefault }.ifBlank {
          pdfFileName.removeSuffix(".pdf").removeSuffix(".PDF").trim()
        }
      if (resolvedSubject != item.subject) item.copy(subject = resolvedSubject) else item
    }
  }

  private suspend fun analyzePdfInBatches(
    pdfFile: File,
    totalPages: Int,
    userId: String,
    pdfFileName: String,
    pdfInternalPath: String,
    defaultTodayIso: String,
    nowMillis: Long,
    onProgress: (currentPage: Int, totalPages: Int, extractedCount: Int) -> Unit,
  ): List<ShortTermPlanItem> {
    var carriedAcademicYear = ""
    var carriedChapter = ""
    // Never seed carriedSubject with user's profile subject before reading the PDF itself!
    var carriedSubject = ""
    var carriedClassName = ""
    var lastExtractedTopic = ""
    val allBatches = mutableListOf<ParsedKtzhBatch>()
    var runningCount = 0

    var start = 0
    while (start < totalPages) {
      currentCoroutineContext().ensureActive()
      val end = minOf(start + PAGES_PER_BATCH, totalPages)
      onProgress(start + 1, totalPages, runningCount)
      val subBatches =
        extractPageRangeWithAdaptiveSplit(
          pdfFile = pdfFile,
          startPage = start,
          endPageExclusive = end,
          userId = userId,
          pdfFileName = pdfFileName,
          pdfInternalPath = pdfInternalPath,
          defaultTodayIso = defaultTodayIso,
          nowMillis = nowMillis,
          initialAcademicYear = carriedAcademicYear,
          initialChapter = carriedChapter,
          initialSubject = carriedSubject,
          initialClassName = carriedClassName,
          lastExtractedTopic = lastExtractedTopic,
        )
      subBatches.forEach { batch ->
        if (batch.academicYear.isNotBlank()) carriedAcademicYear = batch.academicYear
        if (batch.chapter.isNotBlank()) carriedChapter = batch.chapter
        if (batch.subject.isNotBlank()) carriedSubject = batch.subject
        if (batch.className.isNotBlank()) carriedClassName = batch.className
        if (batch.items.isNotEmpty()) {
          val lastItem = batch.items.last()
          if (lastItem.chapter.isNotBlank()) carriedChapter = lastItem.chapter
          if (lastItem.subject.isNotBlank()) carriedSubject = lastItem.subject
          if (lastItem.className.isNotBlank()) carriedClassName = lastItem.className
          lastExtractedTopic = lastItem.topic
          runningCount += batch.items.size
          allBatches += batch
        }
      }
      onProgress(end, totalPages, runningCount)
      start = end
    }

    return mergeBatchesWithoutBoundaryDuplicates(allBatches, nowMillis)
  }

  private suspend fun extractPageRangeWithAdaptiveSplit(
    pdfFile: File,
    startPage: Int,
    endPageExclusive: Int,
    userId: String,
    pdfFileName: String,
    pdfInternalPath: String,
    defaultTodayIso: String,
    nowMillis: Long,
    initialAcademicYear: String,
    initialChapter: String,
    initialSubject: String,
    initialClassName: String,
    lastExtractedTopic: String,
  ): List<ParsedKtzhBatch> {
    val pageBitmaps =
      withContext(Dispatchers.IO) { renderPdfPageRangeToBitmaps(pdfFile, startPage, endPageExclusive) }
    if (pageBitmaps.isEmpty()) return emptyList()

    val span = endPageExclusive - startPage
    val pageNote =
      if (span == 1) "${startPage + 1}-бет" else "${startPage + 1}–$endPageExclusive беттер"

    val promptText =
      buildKtzhTablePrompt(
        pdfFileName = pdfFileName,
        pageRangeNote = pageNote,
        carriedAcademicYear = initialAcademicYear,
        carriedChapter = initialChapter,
        carriedSubject = initialSubject,
        carriedClassName = initialClassName,
        lastExtractedTopic = lastExtractedTopic,
      )

    val jsonString =
      try {
        val imageContent = content {
          pageBitmaps.forEach { bitmap -> image(bitmap) }
          text(promptText)
        }
        runWithFallback(
          primaryTimeoutMs = PRIMARY_TIMEOUT_MS,
          fallbackTimeoutMs = FALLBACK_TIMEOUT_MS,
        ) { model ->
          generateJsonText(model, imageContent)
        }
      } catch (e: CancellationException) {
        pageBitmaps.forEach { runCatching { it.recycle() } }
        throw e
      } catch (e: Exception) {
        if (span > 1 && canSplitOrFallback(e)) {
          pageBitmaps.forEach { runCatching { it.recycle() } }
          Log.w(TAG, "Batch ${startPage + 1}..$endPageExclusive failed (${describeCauseChain(e)}); splitting by page", e)
          val mid = startPage + span / 2
          return splitPageRangeInHalf(
            pdfFile = pdfFile,
            startPage = startPage,
            midPage = mid,
            endPageExclusive = endPageExclusive,
            userId = userId,
            pdfFileName = pdfFileName,
            pdfInternalPath = pdfInternalPath,
            defaultTodayIso = defaultTodayIso,
            nowMillis = nowMillis,
            initialAcademicYear = initialAcademicYear,
            initialChapter = initialChapter,
            initialSubject = initialSubject,
            initialClassName = initialClassName,
            lastExtractedTopic = lastExtractedTopic,
          )
        }
        if (span == 1 && canSplitOrFallback(e)) {
          val pageBitmap = pageBitmaps.first()
          Log.w(TAG, "Single page ${startPage + 1} failed (${describeCauseChain(e)}); splitting vertically into top/bottom halves", e)
          return try {
            extractSinglePageInVerticalHalves(
              fullBitmap = pageBitmap,
              pageNumberOneBased = startPage + 1,
              userId = userId,
              pdfFileName = pdfFileName,
              pdfInternalPath = pdfInternalPath,
              defaultTodayIso = defaultTodayIso,
              nowMillis = nowMillis,
              initialAcademicYear = initialAcademicYear,
              initialChapter = initialChapter,
              initialSubject = initialSubject,
              initialClassName = initialClassName,
              lastExtractedTopic = lastExtractedTopic,
            )
          } finally {
            pageBitmaps.forEach { runCatching { it.recycle() } }
          }
        }
        pageBitmaps.forEach { runCatching { it.recycle() } }
        throw e
      }

    if (jsonString.isBlank()) {
      pageBitmaps.forEach { runCatching { it.recycle() } }
      return emptyList()
    }

    return try {
      val parsedBatch =
        parseKmzhBatch(
          jsonString = jsonString,
          userId = userId,
          pdfFileName = pdfFileName,
          pdfInternalPath = pdfInternalPath,
          defaultSubject = "",
          defaultTodayIso = defaultTodayIso,
          nowMillis = nowMillis,
          initialAcademicYear = initialAcademicYear,
          initialChapter = initialChapter,
          initialSubject = initialSubject,
          initialClassName = initialClassName,
        )
      pageBitmaps.forEach { runCatching { it.recycle() } }
      listOf(parsedBatch)
    } catch (e: KtzhTruncatedJsonException) {
      if (span > 1) {
        pageBitmaps.forEach { runCatching { it.recycle() } }
        Log.w(TAG, "Malformed JSON on batch ${startPage + 1}..$endPageExclusive; splitting in half", e)
        val mid = startPage + span / 2
        splitPageRangeInHalf(
          pdfFile = pdfFile,
          startPage = startPage,
          midPage = mid,
          endPageExclusive = endPageExclusive,
          userId = userId,
          pdfFileName = pdfFileName,
          pdfInternalPath = pdfInternalPath,
          defaultTodayIso = defaultTodayIso,
          nowMillis = nowMillis,
          initialAcademicYear = initialAcademicYear,
          initialChapter = initialChapter,
          initialSubject = initialSubject,
          initialClassName = initialClassName,
          lastExtractedTopic = lastExtractedTopic,
        )
      } else {
        val pageBitmap = pageBitmaps.first()
        Log.w(TAG, "Malformed JSON on single page ${startPage + 1}; splitting vertically into top/bottom halves", e)
        try {
          extractSinglePageInVerticalHalves(
            fullBitmap = pageBitmap,
            pageNumberOneBased = startPage + 1,
            userId = userId,
            pdfFileName = pdfFileName,
            pdfInternalPath = pdfInternalPath,
            defaultTodayIso = defaultTodayIso,
            nowMillis = nowMillis,
            initialAcademicYear = initialAcademicYear,
            initialChapter = initialChapter,
            initialSubject = initialSubject,
            initialClassName = initialClassName,
            lastExtractedTopic = lastExtractedTopic,
          )
        } finally {
          pageBitmaps.forEach { runCatching { it.recycle() } }
        }
      }
    } catch (t: Throwable) {
      pageBitmaps.forEach { runCatching { it.recycle() } }
      throw t
    }
  }

  private suspend fun splitPageRangeInHalf(
    pdfFile: File,
    startPage: Int,
    midPage: Int,
    endPageExclusive: Int,
    userId: String,
    pdfFileName: String,
    pdfInternalPath: String,
    defaultTodayIso: String,
    nowMillis: Long,
    initialAcademicYear: String,
    initialChapter: String,
    initialSubject: String,
    initialClassName: String,
    lastExtractedTopic: String,
  ): List<ParsedKtzhBatch> {
    val firstHalf =
      extractPageRangeWithAdaptiveSplit(
        pdfFile, startPage, midPage, userId, pdfFileName, pdfInternalPath,
        defaultTodayIso, nowMillis,
        initialAcademicYear, initialChapter, initialSubject, initialClassName, lastExtractedTopic,
      )
    val lastFromFirst = firstHalf.lastOrNull()
    val secondHalf =
      extractPageRangeWithAdaptiveSplit(
        pdfFile, midPage, endPageExclusive, userId, pdfFileName, pdfInternalPath,
        defaultTodayIso, nowMillis,
        lastFromFirst?.academicYear?.ifBlank { initialAcademicYear } ?: initialAcademicYear,
        lastFromFirst?.items?.lastOrNull()?.chapter?.ifBlank { initialChapter } ?: initialChapter,
        lastFromFirst?.subject?.ifBlank { initialSubject } ?: initialSubject,
        lastFromFirst?.className?.ifBlank { initialClassName } ?: initialClassName,
        lastFromFirst?.items?.lastOrNull()?.topic ?: lastExtractedTopic,
      )
    return firstHalf + secondHalf
  }

  private suspend fun extractSinglePageInVerticalHalves(
    fullBitmap: Bitmap,
    pageNumberOneBased: Int,
    userId: String,
    pdfFileName: String,
    pdfInternalPath: String,
    defaultTodayIso: String,
    nowMillis: Long,
    initialAcademicYear: String,
    initialChapter: String,
    initialSubject: String,
    initialClassName: String,
    lastExtractedTopic: String,
  ): List<ParsedKtzhBatch> {
    val width = fullBitmap.width
    val height = fullBitmap.height
    if (width <= 1 || height < 200) {
      return emptyList()
    }
    // 58% top + 58% bottom ensures overlapping border rows are never sliced mid-cell.
    val topHeight = (height * 0.58f).roundToInt().coerceIn(1, height)
    val bottomStart = (height * 0.42f).roundToInt().coerceIn(0, height - 1)
    val bottomHeight = (height - bottomStart).coerceAtLeast(1)

    val topBitmap = Bitmap.createBitmap(fullBitmap, 0, 0, width, topHeight)
    val bottomBitmap = Bitmap.createBitmap(fullBitmap, 0, bottomStart, width, bottomHeight)
    val results = mutableListOf<ParsedKtzhBatch>()

    try {
      val topPrompt =
        buildKtzhTablePrompt(
          pdfFileName = pdfFileName,
          pageRangeNote = "$pageNumberOneBased-бет (жоғарғы бөлігі)",
          carriedAcademicYear = initialAcademicYear,
          carriedChapter = initialChapter,
          carriedSubject = initialSubject,
          carriedClassName = initialClassName,
          lastExtractedTopic = lastExtractedTopic,
        )
      val topJson =
        runWithFallback(
          primaryTimeoutMs = PRIMARY_TIMEOUT_MS,
          fallbackTimeoutMs = FALLBACK_TIMEOUT_MS,
        ) { model ->
          generateJsonText(
            model,
            content {
              image(topBitmap)
              text(topPrompt)
            },
          )
        }
      val topBatch =
        if (topJson.isNotBlank()) {
          parseKmzhBatch(
            jsonString = topJson,
            userId = userId,
            pdfFileName = pdfFileName,
            pdfInternalPath = pdfInternalPath,
            defaultSubject = "",
            defaultTodayIso = defaultTodayIso,
            nowMillis = nowMillis,
            initialAcademicYear = initialAcademicYear,
            initialChapter = initialChapter,
            initialSubject = initialSubject,
            initialClassName = initialClassName,
          )
        } else null
      if (topBatch != null) {
        results += topBatch
      }

      val nextYear = topBatch?.academicYear?.ifBlank { initialAcademicYear } ?: initialAcademicYear
      val nextChapter =
        topBatch?.items?.lastOrNull()?.chapter?.ifBlank { initialChapter }
          ?: topBatch?.chapter?.ifBlank { initialChapter }
          ?: initialChapter
      val nextSubject = topBatch?.subject?.ifBlank { initialSubject } ?: initialSubject
      val nextClass = topBatch?.className?.ifBlank { initialClassName } ?: initialClassName
      val nextTopic = topBatch?.items?.lastOrNull()?.topic ?: lastExtractedTopic

      val bottomPrompt =
        buildKtzhTablePrompt(
          pdfFileName = pdfFileName,
          pageRangeNote = "$pageNumberOneBased-бет (төменгі бөлігі)",
          carriedAcademicYear = nextYear,
          carriedChapter = nextChapter,
          carriedSubject = nextSubject,
          carriedClassName = nextClass,
          lastExtractedTopic = nextTopic,
        )
      val bottomJson =
        runWithFallback(
          primaryTimeoutMs = PRIMARY_TIMEOUT_MS,
          fallbackTimeoutMs = FALLBACK_TIMEOUT_MS,
        ) { model ->
          generateJsonText(
            model,
            content {
              image(bottomBitmap)
              text(bottomPrompt)
            },
          )
        }
      if (bottomJson.isNotBlank()) {
        results +=
          parseKmzhBatch(
            jsonString = bottomJson,
            userId = userId,
            pdfFileName = pdfFileName,
            pdfInternalPath = pdfInternalPath,
            defaultSubject = "",
            defaultTodayIso = defaultTodayIso,
            nowMillis = nowMillis,
            initialAcademicYear = nextYear,
            initialChapter = nextChapter,
            initialSubject = nextSubject,
            initialClassName = nextClass,
          )
      }
      return results
    } finally {
      runCatching { topBitmap.recycle() }
      runCatching { bottomBitmap.recycle() }
    }
  }

  internal fun mergeBatchesWithoutBoundaryDuplicates(
    batches: List<ParsedKtzhBatch>,
    nowMillis: Long,
  ): List<ShortTermPlanItem> {
    if (batches.isEmpty()) return emptyList()
    val merged = mutableListOf<ShortTermPlanItem>()
    batches.forEach { batch ->
      val trailingWindow = merged.takeLast(8)
      batch.items.forEachIndexed { idx, item ->
        val isBoundaryDuplicate =
          idx < 8 &&
            trailingWindow.any { prev ->
              prev.topic.equals(item.topic, ignoreCase = true) &&
                prev.dateIso == item.dateIso &&
                prev.objective.equals(item.objective, ignoreCase = true) &&
                prev.className.equals(item.className, ignoreCase = true) &&
                prev.subject.equals(item.subject, ignoreCase = true)
            }
        if (!isBoundaryDuplicate) {
          merged += item
        }
      }
    }
    val prefix = "ktzh_ai_${nowMillis}"
    return merged.mapIndexed { idx, item ->
      item.copy(id = "${prefix}_%04d".format(Locale.US, idx))
    }
  }

  private fun stripJsonCodeFencesAndVerifyComplete(raw: String): String {
    var clean = raw.trim()
    if (clean.startsWith("```")) {
      clean = clean.removePrefix("```json").removePrefix("```JSON").removePrefix("```").trim()
      if (clean.endsWith("```")) {
        clean = clean.removeSuffix("```").trim()
      }
    }
    if (!clean.startsWith("{")) {
      val firstBrace = clean.indexOf('{')
      if (firstBrace >= 0) clean = clean.substring(firstBrace)
    }
    if (clean.isEmpty() || !clean.startsWith("{") || !clean.endsWith("}")) {
      throw KtzhTruncatedJsonException("Incomplete JSON object")
    }
    var depth = 0
    var inString = false
    var escaped = false
    for (ch in clean) {
      if (escaped) {
        escaped = false
        continue
      }
      if (ch == '\\' && inString) {
        escaped = true
        continue
      }
      if (ch == '"') {
        inString = !inString
        continue
      }
      if (!inString) {
        when (ch) {
          '{', '[' -> depth++
          '}', ']' -> {
            depth--
            if (depth < 0) throw KtzhTruncatedJsonException("Unbalanced JSON closing token")
          }
        }
      }
    }
    if (inString || depth != 0) {
      throw KtzhTruncatedJsonException("Truncated JSON string or container (depth=$depth)")
    }
    return clean
  }

  internal fun parseKmzhBatch(
    jsonString: String,
    userId: String,
    pdfFileName: String,
    pdfInternalPath: String,
    defaultSubject: String,
    defaultTodayIso: String,
    nowMillis: Long = System.currentTimeMillis(),
    initialAcademicYear: String = "",
    initialChapter: String = "",
    initialSubject: String = "",
    initialClassName: String = "",
  ): ParsedKtzhBatch {
    val cleanJson = stripJsonCodeFencesAndVerifyComplete(jsonString)
    val root =
      JsonMiniParser(cleanJson).parseObject()
        ?: throw KtzhTruncatedJsonException("Failed to parse JSON root object")
    val docAcademicYear =
      (root["academicYear"] as? String).orEmpty().trim().ifBlank { initialAcademicYear }
    val docChapter =
      (root["chapter"] as? String).orEmpty().trim().ifBlank { initialChapter }
    val docSubject =
      PersonalScheduleHelper.cleanKtzhSubjectLabel((root["subject"] as? String).orEmpty())
        .ifBlank { PersonalScheduleHelper.cleanKtzhSubjectLabel(initialSubject) }
        .ifBlank { PersonalScheduleHelper.cleanKtzhSubjectLabel(defaultSubject) }
    val docClass =
      (root["className"] as? String)
        .orEmpty()
        .trim()
        .let { if (it.isNotBlank()) PersonalScheduleHelper.normalizeClassNameLabel(it) else "" }
        .ifBlank { initialClassName }
    val lessonsList =
      root["lessons"] as? List<*>
        ?: return ParsedKtzhBatch(docAcademicYear, docChapter, docSubject, docClass, emptyList())

    var runningChapter = docChapter
    var runningSubject = docSubject
    var runningClass = docClass

    val batchPrefix = "ktzh_ai_${nowMillis}"
    val items = buildList {
      var seq = 0
      for (entry in lessonsList) {
        val obj = entry as? Map<*, *> ?: continue
        val topic = (obj["topic"] as? String).orEmpty().trim()
        val objective = (obj["objective"] as? String).orEmpty().trim()
        val rowChapter = (obj["chapter"] as? String).orEmpty().trim()
        if (rowChapter.isNotBlank()) {
          runningChapter = rowChapter
        }
        val rowSubject =
          PersonalScheduleHelper.cleanKtzhSubjectLabel((obj["subject"] as? String).orEmpty())
        if (rowSubject.isNotBlank()) {
          runningSubject = rowSubject
        }
        val rowClass = (obj["className"] as? String).orEmpty().trim()
        if (rowClass.isNotBlank()) {
          runningClass = PersonalScheduleHelper.normalizeClassNameLabel(rowClass)
        }

        if (topic.isBlank() && objective.isBlank()) continue
        if (topic.lowercase(Locale.ROOT) in HEADER_PLACEHOLDER_TOPICS && objective.isBlank()) {
          continue
        }

        val rawDate = (obj["dateIso"] as? String).orEmpty().trim()
        val itemDateIso =
          PersonalScheduleHelper.normalizeTableDateIso(
            raw = rawDate,
            academicYearHint = docAcademicYear,
            referenceIso = defaultTodayIso,
          )

        add(
          ShortTermPlanItem(
            id = "${batchPrefix}_%04d".format(Locale.US, seq++),
            userId = userId,
            dateIso = itemDateIso,
            subject = runningSubject,
            className = runningClass,
            topic = topic.ifBlank { objective },
            objective = objective,
            chapter = runningChapter,
            pdfFileName = pdfFileName,
            pdfInternalPath = pdfInternalPath,
            updatedAtMillis = nowMillis,
          )
        )
      }
    }
    return ParsedKtzhBatch(
      academicYear = docAcademicYear,
      chapter = runningChapter.ifBlank { docChapter },
      subject = runningSubject,
      className = runningClass,
      items = items,
    )
  }

  internal fun parseKmzhJsonResponse(
    jsonString: String,
    userId: String,
    pdfFileName: String,
    pdfInternalPath: String,
    defaultSubject: String,
    defaultTodayIso: String,
    nowMillis: Long = System.currentTimeMillis(),
  ): List<ShortTermPlanItem> =
    parseKmzhBatch(
      jsonString = jsonString,
      userId = userId,
      pdfFileName = pdfFileName,
      pdfInternalPath = pdfInternalPath,
      defaultSubject = defaultSubject,
      defaultTodayIso = defaultTodayIso,
      nowMillis = nowMillis,
    ).items
}
