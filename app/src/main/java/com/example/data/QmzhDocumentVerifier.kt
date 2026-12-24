package com.example.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.Log
import com.example.model.QmzhAiCheckResult
import com.example.model.QmzhFieldCheck
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.UnknownException
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.nio.charset.Charset
import java.util.Locale
import java.util.zip.ZipInputStream
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

sealed interface DocxBlock {
  data class Paragraph(val text: String) : DocxBlock
  data class Table(val rows: List<List<String>>) : DocxBlock
}

object QmzhDocumentVerifier {
  private const val TAG = "QmzhDocumentVerifier"
  private const val PRIMARY_TIMEOUT_MS = 25_000L
  private const val FALLBACK_TIMEOUT_MS = 35_000L
  private const val MAX_FILE_BYTES = 20 * 1024 * 1024
  private const val MAX_INLINE_PDF_BYTES = 10 * 1024 * 1024
  private const val MAX_INLINE_PDF_PAGES = 3
  private const val MAX_RENDERED_PAGES = 4
  private const val RENDER_MAX_DIMENSION_PX = 1800
  private const val MAX_DOCX_TEXT_CHARS = 24_000

  private val WORD_TAG_REGEX = Regex("<(/?)w:([a-zA-Z]+)(?:\\s[^>]*)?(/?)>")
  private val ENTITY_NUMERIC_REGEX = Regex("&#(x?[0-9a-fA-F]+);")

  private fun fieldCheckSchema(description: String): Schema =
    Schema.obj(
      properties =
        mapOf(
          "valid" to Schema.boolean(description = "true only if this required field is clearly present, complete, and meaningful; false if missing, placeholder, or invalid"),
          "value" to Schema.string(description = "Exact value extracted from the document (empty string if missing)"),
          "error" to Schema.string(description = "Short actionable error in Kazakh explaining what is missing or wrong (empty string if valid)"),
        ),
      optionalProperties = listOf("value", "error"),
      description = description,
    )

  private val qmzhVerificationSchema =
    Schema.obj(
      properties =
        mapOf(
          "isLessonPlan" to Schema.boolean(description = "true if the uploaded document is a school short-term lesson plan (ҚМЖ / КСП / Поурочный план)"),
          "documentError" to Schema.string(description = "If isLessonPlan is false, explain in Kazakh why this file is not a valid ҚМЖ"),
          "className" to Schema.string(description = "Normalized class name if present in the document, e.g. 7 «А», 8 «Б», or 7-сынып"),
          "subject" to Schema.string(description = "School subject name from the document, e.g. Алгебра, Қазақ тілі, Физика"),
          "teacherName" to fieldCheckSchema("Check 1: Full name of the teacher (Мұғалімнің аты-жөні / Педагогтің аты-жөні / ФИО учителя)"),
          "date" to fieldCheckSchema("Check 2: Lesson date (Күні / Дата / Өткізілетін күні) — must be a real date"),
          "topic" to fieldCheckSchema("Check 3: Lesson topic (Сабақ тақырыбы / Сабақтың тақырыбы / Тема урока)"),
          "learningObjective" to fieldCheckSchema("Check 4: Learning objective from curriculum (Оқу бағдарламасына сәйкес оқыту мақсаты / Оқу мақсаты / Цели обучения)"),
          "lessonObjective" to fieldCheckSchema("Check 5: Lesson objective (Сабақтың мақсаты / Сабақ мақсаты / Цель урока)"),
        ),
      optionalProperties = listOf("documentError", "className", "subject"),
    )

  private fun qmzhConfig(level: ThinkingLevel) = generationConfig {
    responseMimeType = "application/json"
    responseSchema = qmzhVerificationSchema
    maxOutputTokens = 4096
    thinkingConfig = thinkingConfig { thinkingLevel = level }
  }

  private val primaryModel by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-4-hydrogen",
      generationConfig = qmzhConfig(ThinkingLevel.LOW),
    )
  }

  private val fallbackModel by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-3.5-flash-lite",
      generationConfig = qmzhConfig(ThinkingLevel.MINIMAL),
    )
  }

  suspend fun verifyDocument(
    filePath: String,
    fileName: String,
    fileExtension: String,
    expectedTeacherName: String = "",
    onStage: (String) -> Unit = {},
  ): QmzhAiCheckResult {
    val file = File(filePath)
    val bytes =
      withContext(Dispatchers.IO) {
        if (!file.exists() || file.length() == 0L) {
          error("Таңдалған файл бос немесе табылмады.")
        }
        if (file.length() > MAX_FILE_BYTES) {
          error("Файл өлшемі 20 МБ-тан аспауы керек.")
        }
        file.readBytes()
      }

    val ext = fileExtension.lowercase(Locale.ROOT)
    val prompt = buildVerificationPrompt(fileName = fileName, expectedTeacherName = expectedTeacherName)

    val rawJson =
      when (ext) {
        "pdf" -> verifyPdf(file = file, bytes = bytes, prompt = prompt, onStage = onStage)
        "docx" -> {
          onStage("Word (.docx) мәтіні оқылуда...")
          val extractedText =
            withContext(Dispatchers.IO) {
              bytes.inputStream().use { extractDocxTextFromStream(it) }
            }
          if (extractedText.isBlank()) {
            error("Word (.docx) құжатынан мәтін оқу мүмкін болмады. Құжатты тексеріп, қайта сақтаңыз.")
          }
          onStage("ЖИ ҚМЖ талаптарын тексеруде...")
          val textContent = content {
            text(prompt)
            text("\n--- ҚМЖ ҚҰЖАТ МӘТІНІ ---\n${extractedText.take(MAX_DOCX_TEXT_CHARS)}")
          }
          runWithFallback { model -> generateJsonText(model, textContent) }
        }
        "doc" -> {
          onStage("Word (.doc) мәтіні оқылуда...")
          val extractedText =
            withContext(Dispatchers.IO) { extractReadableTextFromLegacyDoc(bytes) }
          if (extractedText.length < 40) {
            error("Ескі .doc форматынан мәтінді толық оқу мүмкін болмады. Құжатты .docx немесе PDF ретінде сақтап жүктеңіз.")
          }
          onStage("ЖИ ҚМЖ талаптарын тексеруде...")
          val textContent = content {
            text(prompt)
            text("\n--- ҚМЖ ҚҰЖАТ МӘТІНІ ---\n${extractedText.take(MAX_DOCX_TEXT_CHARS)}")
          }
          runWithFallback { model -> generateJsonText(model, textContent) }
        }
        else -> error("Тек PDF, .docx немесе .doc форматтары қабылданады.")
      }

    if (rawJson.isBlank()) {
      error("ЖИ серверінен жауап келмеді. Қайта тексеріп көріңіз.")
    }
    return parseVerificationJson(rawJson)
  }

  suspend fun extractDocumentTextForPdf(
    filePath: String,
    fileExtension: String,
  ): String =
    withContext(Dispatchers.IO) {
      val file = File(filePath)
      if (!file.exists() || file.length() == 0L) return@withContext ""
      val ext = fileExtension.lowercase(Locale.ROOT)
      runCatching {
        val bytes = file.readBytes()
        when (ext) {
          "docx" -> bytes.inputStream().use { extractDocxTextFromStream(it) }
          "doc" -> extractReadableTextFromLegacyDoc(bytes)
          else -> ""
        }
      }.getOrDefault("")
    }

  suspend fun extractDocxBlocksForPdf(
    filePath: String,
    fileExtension: String,
  ): List<DocxBlock> =
    withContext(Dispatchers.IO) {
      if (!fileExtension.equals("docx", ignoreCase = true)) return@withContext emptyList()
      val file = File(filePath)
      if (!file.exists() || file.length() == 0L) return@withContext emptyList()
      runCatching {
        file.inputStream().use { extractDocxBlocksFromStream(it) }
      }.getOrDefault(emptyList())
    }

  private suspend fun verifyPdf(
    file: File,
    bytes: ByteArray,
    prompt: String,
    onStage: (String) -> Unit,
  ): String {
    if (!KmzhPdfAiAnalyzer.hasPdfHeader(bytes)) {
      error("Таңдалған файл жарамды PDF форматында емес.")
    }
    val pageCount =
      withContext(Dispatchers.IO) {
        runCatching {
          ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { it.pageCount }
          }
        }.getOrDefault(0)
      }

    if (pageCount in 1..MAX_INLINE_PDF_PAGES && bytes.size <= MAX_INLINE_PDF_BYTES) {
      onStage("ЖИ PDF құжатын тексеруде...")
      val inlineReq = content {
        inlineData(bytes, "application/pdf")
        text(prompt)
      }
      try {
        return runWithFallback { model -> generateJsonText(model, inlineReq) }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        if (KmzhPdfAiAnalyzer.hasOfflineNetworkCause(e) || KmzhPdfAiAnalyzer.isAppCheckOrAuthFailure(e)) {
          throw e
        }
        currentCoroutineContext().ensureActive()
        Log.w(TAG, "Inline PDF check fell back to rendered pages: ${e.message}", e)
      }
    }

    onStage("PDF беттері сканерленіп, тексерілуде...")
    val bitmaps = withContext(Dispatchers.IO) { renderFirstPdfPages(file, MAX_RENDERED_PAGES) }
    if (bitmaps.isEmpty()) {
      error("PDF беттерін оқу мүмкін болмады.")
    }
    return try {
      val imageReq = content {
        bitmaps.forEach { image(it) }
        text(prompt)
      }
      runWithFallback { model -> generateJsonText(model, imageReq) }
    } finally {
      bitmaps.forEach { runCatching { it.recycle() } }
    }
  }

  private fun renderFirstPdfPages(pdfFile: File, maxPages: Int): List<Bitmap> {
    val bitmaps = mutableListOf<Bitmap>()
    try {
      ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
        PdfRenderer(pfd).use { renderer ->
          val count = minOf(renderer.pageCount, maxPages)
          for (i in 0 until count) {
            renderer.openPage(i).use { page ->
              val srcW = max(page.width, 1)
              val srcH = max(page.height, 1)
              val scale = RENDER_MAX_DIMENSION_PX.toFloat() / max(srcW, srcH).toFloat()
              val w = max((srcW * scale).roundToInt(), 1)
              val h = max((srcH * scale).roundToInt(), 1)
              val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
              Canvas(bmp).drawColor(Color.WHITE)
              page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
              bitmaps += bmp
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

  private suspend fun generateJsonText(model: GenerativeModel, requestContent: Content): String {
    val startMs = System.currentTimeMillis()
    try {
      val buffer = StringBuilder()
      model.generateContentStream(requestContent).collect { chunk ->
        buffer.append(chunk.text.orEmpty())
      }
      val streamed = buffer.toString().trim()
      if (streamed.isNotBlank()) return streamed
    } catch (e: CancellationException) {
      throw e
    } catch (e: UnknownException) {
      if (KmzhPdfAiAnalyzer.hasOfflineNetworkCause(e)) throw e
      if (System.currentTimeMillis() - startMs > 18_000L) throw e
      Log.w(TAG, "Stream failed early; retrying unary generateContent", e)
    }
    return model.generateContent(requestContent).text.orEmpty().trim()
  }

  private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
    try {
      return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
    } catch (e: TimeoutCancellationException) {
      currentCoroutineContext().ensureActive()
      Log.w(TAG, "Primary ҚМЖ verification model timed out; falling back", e)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (!KmzhPdfAiAnalyzer.isTransientAiFailure(e)) throw e
      Log.w(TAG, "Primary ҚМЖ model failed (${e.message}); falling back", e)
    }
    return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
  }

  private fun buildVerificationPrompt(fileName: String, expectedTeacherName: String): String {
    val hint =
      if (expectedTeacherName.isNotBlank()) {
        "\nҚосымша ақпарат (тіркелген мұғалім есімі): $expectedTeacherName. Бірақ тек құжаттың ІШІНДЕ жазылған аты-жөнді тексер, ойдан қоспа!\n"
      } else {
        ""
      }
    return """
      Сен мектептің оқу ісі жөніндегі орынбасары (завуч) атынан электронды ҚМЖ (Қысқа мерзімді жоспар / КСП / Поурочный план) құжатын қатаң тексеретін сарапшы жүйесің.
      Файл атауы: $fileName
      $hint
      МІНДЕТТІ 5 ӨРІСТІ ТЕКСЕР (бәрі құжат ішінде нақты, толтырылған, мағыналы болуы тиіс):
      1. teacherName (Педагогтің / Мұғалімнің аты-жөні, ФИО учителя): толық аты-жөні жазылған ба? Бос немесе «____» / «Аты-жөні» деген үлгі тұрса — valid=false!
      2. date (Күні / Дата / Өткізілетін күні): нақты күн (мысалы 12.11.2026, 2026-11-12, 12 қараша 2026) жазылған ба? Бос немесе «__.11.20__» деген үлгі тұрса — valid=false!
      3. topic (Сабақ тақырыбы / Тема урока): нақты сабақ тақырыбы бар ма? Бос болса — valid=false!
      4. learningObjective (Оқу мақсаты / Оқу бағдарламасына сәйкес оқыту мақсаты / Цели обучения): нақты оқу мақсаты (мүмкін кодымен, мысалы 7.1.2.1) бар ма? Бос болса — valid=false!
      5. lessonObjective (Сабақ мақсаты / Сабақтың мақсаты / Цель урока): сабақ мақсаты жазылған ба? Оқу мақсатынан бөлек нақты сабақ мақсаты болуы керек. Бос болса — valid=false!

      ҚОСЫМША:
      - className: құжаттағы сыныпты таза түрде шығар (мысалы: 7 «А», 8 «Б», 10-сынып). Егер сынып жазылмаса бос қалдыр.
      - subject: пән атауын таза түрде шығар (мысалы: Алгебра, Физика, Қазақ тілі).
      - Егер құжат мүлдем ҚМЖ болмаса (мысалы чек, сурет, қарапайым хат) — isLessonPlan=false қойып, documentError ішіне қазақша түсіндір.
      - Барлық error хабарламаларын қысқа, түсінікті ҚАЗАҚ тілінде жаз.
      - Ешнәрсені ойдан қоспа; табылмаған өріске міндетті түрде valid=false және value="" қой.
    """
      .trimIndent()
  }

  internal fun extractDocxTextFromStream(inputStream: InputStream): String {
    val headerParts = mutableListOf<Pair<String, String>>()
    var bodyText = ""
    ZipInputStream(inputStream).use { zis ->
      var entry = zis.nextEntry
      while (entry != null) {
        val name = entry.name.lowercase(Locale.ROOT)
        if (!entry.isDirectory && (name == "word/document.xml" || name.startsWith("word/header"))) {
          val xml = readEntryBytesLimited(zis, 4 * 1024 * 1024).toString(Charsets.UTF_8)
          val text = extractWordXmlText(xml)
          if (name == "word/document.xml") {
            bodyText = text
          } else if (text.isNotBlank()) {
            headerParts += name to text
          }
        }
        zis.closeEntry()
        entry = zis.nextEntry
      }
    }
    val combinedHeaders = headerParts.sortedBy { it.first }.joinToString("\n") { it.second }
    return buildString {
      if (combinedHeaders.isNotBlank()) {
        append(combinedHeaders.trim())
        append("\n")
      }
      append(bodyText.trim())
    }.trim()
  }

  internal fun extractDocxBlocksFromStream(inputStream: InputStream): List<DocxBlock> {
    val headerBlocks = mutableListOf<Pair<String, List<DocxBlock>>>()
    var bodyBlocks: List<DocxBlock> = emptyList()
    ZipInputStream(inputStream).use { zis ->
      var entry = zis.nextEntry
      while (entry != null) {
        val name = entry.name.lowercase(Locale.ROOT)
        if (!entry.isDirectory && (name == "word/document.xml" || name.startsWith("word/header"))) {
          val xml = readEntryBytesLimited(zis, 4 * 1024 * 1024).toString(Charsets.UTF_8)
          val parsed = extractWordXmlBlocks(xml)
          if (name == "word/document.xml") {
            bodyBlocks = parsed
          } else if (parsed.isNotEmpty()) {
            headerBlocks += name to parsed
          }
        }
        zis.closeEntry()
        entry = zis.nextEntry
      }
    }
    return buildList {
      headerBlocks.sortedBy { it.first }.forEach { addAll(it.second) }
      addAll(bodyBlocks)
    }
  }

  internal fun extractWordXmlBlocks(xml: String): List<DocxBlock> {
    val blocks = mutableListOf<DocxBlock>()
    val curText = StringBuilder()
    var inTextTag = false
    var tableDepth = 0
    var rowDepth = 0
    var cellDepth = 0
    val currentTableRows = mutableListOf<List<String>>()
    val currentRowCells = mutableListOf<String>()
    val currentCellText = StringBuilder()
    var cursor = 0

    fun flushParagraph() {
      val clean = curText.toString().replace(Regex("[ \\t\\r]+"), " ").trim()
      if (clean.isNotEmpty()) {
        blocks += DocxBlock.Paragraph(clean)
      }
      curText.setLength(0)
    }

    fun appendChunk(raw: String) {
      if (tableDepth > 0 && cellDepth > 0) {
        currentCellText.append(raw)
      } else if (tableDepth == 0) {
        curText.append(raw)
      }
    }

    for (match in WORD_TAG_REGEX.findAll(xml)) {
      if (inTextTag && match.range.first > cursor) {
        appendChunk(decodeXmlEntities(xml.substring(cursor, match.range.first)))
      }
      val isClosing = match.groupValues[1] == "/"
      val tag = match.groupValues[2]
      val isSelfClosing = match.groupValues[3] == "/"

      when (tag) {
        "t" -> inTextTag = !isClosing && !isSelfClosing
        "tab" -> appendChunk(" ")
        "br", "cr" -> appendChunk("\n")
        "tbl" -> {
          if (!isClosing && !isSelfClosing) {
            if (tableDepth == 0) {
              flushParagraph()
              currentTableRows.clear()
            }
            tableDepth++
          } else if (isClosing && tableDepth > 0) {
            tableDepth--
            if (tableDepth == 0 && currentTableRows.isNotEmpty()) {
              blocks += DocxBlock.Table(currentTableRows.toList())
              currentTableRows.clear()
            }
          }
        }
        "tr" -> {
          if (!isClosing && !isSelfClosing && tableDepth == 1) {
            rowDepth++
            currentRowCells.clear()
          } else if (isClosing && tableDepth == 1 && rowDepth > 0) {
            rowDepth--
            if (currentRowCells.any { it.isNotBlank() }) {
              currentTableRows += currentRowCells.toList()
            }
            currentRowCells.clear()
          }
        }
        "tc" -> {
          if (!isClosing && !isSelfClosing && tableDepth == 1 && rowDepth == 1) {
            cellDepth++
            currentCellText.setLength(0)
          } else if (isClosing && tableDepth == 1 && rowDepth == 1 && cellDepth > 0) {
            cellDepth--
            val cleanedCell =
              currentCellText
                .toString()
                .lines()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .joinToString("\n")
            currentRowCells += cleanedCell
            currentCellText.setLength(0)
          } else if (tableDepth > 1 && isClosing) {
            // Preserve nested table cells cleanly inline with separator
            currentCellText.append(" | ")
          }
        }
        "p" -> {
          if (isClosing || isSelfClosing) {
            if (tableDepth > 0 && cellDepth > 0) {
              if (currentCellText.isNotEmpty() && currentCellText.last() != '\n') {
                currentCellText.append('\n')
              }
            } else if (tableDepth == 0) {
              flushParagraph()
            }
          }
        }
      }
      cursor = match.range.last + 1
    }
    flushParagraph()
    return blocks
  }

  internal fun extractWordXmlText(xml: String): String {
    val out = StringBuilder(minOf(xml.length / 2, 16_384))
    var inTextTag = false
    var cursor = 0
    for (match in WORD_TAG_REGEX.findAll(xml)) {
      if (inTextTag && match.range.first > cursor) {
        out.append(decodeXmlEntities(xml.substring(cursor, match.range.first)))
      }
      val isClosing = match.groupValues[1] == "/"
      val tag = match.groupValues[2]
      val isSelfClosing = match.groupValues[3] == "/"
      when (tag) {
        "t" -> {
          inTextTag = !isClosing && !isSelfClosing
        }
        "tab" -> out.append(' ')
        "br", "cr" -> out.append('\n')
        "p" -> if (isClosing || isSelfClosing) {
          if (out.isNotEmpty() && out.last() != '\n') out.append('\n')
        }
        "tr" -> if (isClosing) {
          if (out.isNotEmpty() && out.last() != '\n') out.append('\n')
        }
        "tc" -> if (isClosing) {
          while (out.isNotEmpty() && (out.last() == '\n' || out.last() == ' ')) {
            out.deleteCharAt(out.lastIndex)
          }
          if (out.isNotEmpty() && out.last() != '|') {
            out.append(" | ")
          }
        }
      }
      cursor = match.range.last + 1
    }
    return out
      .toString()
      .lines()
      .map { it.trim().trim('|').trim() }
      .filter { it.isNotBlank() }
      .joinToString("\n")
  }

  private fun decodeXmlEntities(raw: String): String {
    if ('&' !in raw) return raw
    var s =
      raw
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&apos;", "'")
    if ('&' in s) {
      s =
        ENTITY_NUMERIC_REGEX.replace(s) { m ->
          val body = m.groupValues[1]
          val code =
            if (body.startsWith("x", ignoreCase = true)) body.drop(1).toIntOrNull(16)
            else body.toIntOrNull(10)
          if (code != null && code in 1..0xFFFF) code.toChar().toString() else m.value
        }
    }
    return s
  }

  private fun readEntryBytesLimited(zis: ZipInputStream, maxBytes: Int): ByteArray {
    val bos = ByteArrayOutputStream()
    val buf = ByteArray(8192)
    var total = 0
    while (total < maxBytes) {
      val read = zis.read(buf, 0, minOf(buf.size, maxBytes - total))
      if (read <= 0) break
      bos.write(buf, 0, read)
      total += read
    }
    return bos.toByteArray()
  }

  internal fun extractReadableTextFromLegacyDoc(bytes: ByteArray): String {
    val utf16 = extractPrintableRuns(bytes.toString(Charset.forName("UTF-16LE")), minRun = 10)
    val cp1251 =
      runCatching {
        extractPrintableRuns(bytes.toString(Charset.forName("windows-1251")), minRun = 14)
      }.getOrDefault("")
    val best = if (utf16.length >= cp1251.length) utf16 else cp1251
    return best.take(MAX_DOCX_TEXT_CHARS)
  }

  private fun extractPrintableRuns(raw: String, minRun: Int): String {
    val runs = mutableListOf<String>()
    val cur = StringBuilder()
    for (ch in raw) {
      val isGood =
        ch.isLetterOrDigit() ||
          ch in " .,;:!?()-–—«»\"'/№\n\t" ||
          ch in '\u0400'..'\u04FF'
      if (isGood) {
        cur.append(ch)
      } else {
        if (cur.length >= minRun) {
          val candidate = cur.toString().trim()
          if (candidate.count { it.isLetter() } >= minRun / 2) {
            runs += candidate
          }
        }
        cur.setLength(0)
      }
    }
    if (cur.length >= minRun) {
      val candidate = cur.toString().trim()
      if (candidate.count { it.isLetter() } >= minRun / 2) {
        runs += candidate
      }
    }
    return runs.joinToString("\n")
  }

  internal fun parseVerificationJson(rawJson: String): QmzhAiCheckResult {
    var clean = rawJson.trim()
    if (clean.startsWith("```")) {
      clean = clean.removePrefix("```json").removePrefix("```JSON").removePrefix("```").trim()
      if (clean.endsWith("```")) clean = clean.removeSuffix("```").trim()
    }
    val startIdx = clean.indexOf('{')
    val endIdx = clean.lastIndexOf('}')
    if (startIdx >= 0 && endIdx > startIdx) {
      clean = clean.substring(startIdx, endIdx + 1)
    }
    val root =
      JsonMiniParser(clean).parseObject()
        ?: error("ЖИ жауабын талдау мүмкін болмады. Қайта көріңіз.")

    val isLessonPlan = (root["isLessonPlan"] as? Boolean) ?: true
    val docErr = (root["documentError"] as? String).orEmpty().trim()
    val rawClass = (root["className"] as? String).orEmpty().trim()
    val className =
      if (rawClass.isNotBlank()) PersonalScheduleHelper.normalizeClassNameLabel(rawClass) else ""
    val subject =
      PersonalScheduleHelper.cleanKtzhSubjectLabel((root["subject"] as? String).orEmpty())

    fun readCheck(key: String, defaultError: String): QmzhFieldCheck {
      val obj = root[key] as? Map<*, *>
      val value = (obj?.get("value") as? String).orEmpty().trim()
      val aiValid = (obj?.get("valid") as? Boolean) ?: false
      val aiError = (obj?.get("error") as? String).orEmpty().trim()
      val strictlyValid = aiValid && value.isNotBlank() && !isPlaceholderValue(value)
      return QmzhFieldCheck(
        fieldKey = key,
        valid = strictlyValid,
        extractedValue = if (isPlaceholderValue(value)) "" else value,
        errorMessage = if (strictlyValid) "" else aiError.ifBlank { defaultError },
      )
    }

    val teacherCheck =
      readCheck("teacherName", "Мұғалімнің аты-жөні табылмады немесе толық жазылмаған.")
    val dateRawCheck = readCheck("date", "Сабақтың өткізілетін күні көрсетілмеген.")
    val normalizedDate =
      if (dateRawCheck.extractedValue.isNotBlank()) {
        val iso =
          PersonalScheduleHelper.normalizeTableDateIso(
            raw = dateRawCheck.extractedValue,
            academicYearHint = "",
            referenceIso = PersonalScheduleHelper.todayIso(),
          )
        iso.ifBlank { dateRawCheck.extractedValue }
      } else {
        ""
      }
    val dateCheck =
      dateRawCheck.copy(
        extractedValue = normalizedDate.ifBlank { dateRawCheck.extractedValue },
      )
    val topicCheck = readCheck("topic", "Сабақ тақырыбы табылмады.")
    val learningObjCheck = readCheck("learningObjective", "Оқу мақсаты табылмады.")
    val lessonObjCheck = readCheck("lessonObjective", "Сабақ мақсаты табылмады.")

    val summaryError =
      if (!isLessonPlan) {
        docErr.ifBlank { "Бұл құжат ҚМЖ (сабақ жоспары) форматына сәйкес келмейді." }
      } else {
        ""
      }

    return QmzhAiCheckResult(
      teacherNameCheck = teacherCheck,
      dateCheck = dateCheck,
      topicCheck = topicCheck,
      learningObjectiveCheck = learningObjCheck,
      lessonObjectiveCheck = lessonObjCheck,
      className = className,
      subject = subject,
      summaryError = summaryError,
    )
  }

  private fun isPlaceholderValue(raw: String): Boolean {
    val clean = raw.trim()
    if (clean.isEmpty()) return true
    val withoutPunct = clean.filterNot { it == '_' || it == '-' || it == '.' || it == ' ' || it == '/' }
    return withoutPunct.isEmpty()
  }
}
