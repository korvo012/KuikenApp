package com.example.data

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.Base64
import com.example.model.QmzhCloudDoc
import com.example.model.QmzhSubmission
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class PreparedQmzhPdf(
  val pdfFilePath: String,
  val pdfFileName: String,
  val pdfBase64: String,
)

object QmzhPdfExporter {
  private const val A4_WIDTH_PT = 595
  private const val A4_HEIGHT_PT = 842
  private const val MARGIN_PT = 28f
  private const val CONTENT_WIDTH_INT = A4_WIDTH_PT - 56
  private const val MAX_RAW_PDF_BYTES_FOR_CLOUD = 620_000
  private const val MAX_BASE64_LENGTH = 840_000
  private const val MAX_RENDERED_PAGES = 20
  private val SAFE_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]+$")

  fun buildPdfFileName(originalName: String): String {
    val trimmed = originalName.trim().ifBlank { "qmzh_plan" }
    val base = trimmed.substringBeforeLast('.').ifBlank { "qmzh_plan" }
    return "${base.take(150)}.pdf"
  }

  suspend fun prepareSubmissionPdf(
    submission: QmzhSubmission,
    extractedBodyText: String,
    docxBlocks: List<DocxBlock> = emptyList(),
  ): PreparedQmzhPdf =
    withContext(Dispatchers.IO) {
      val pdfFileName = buildPdfFileName(submission.fileName)
      val sourceFile = File(submission.internalFilePath)

      // 1. Preserve original uploaded PDFs byte-for-byte (exact tables, fonts, and layout untouched).
      if (submission.fileExtension.equals("pdf", ignoreCase = true) && sourceFile.exists()) {
        val rawBytes = runCatching { sourceFile.readBytes() }.getOrNull()
        if (rawBytes != null &&
          rawBytes.isNotEmpty() &&
          rawBytes.size <= MAX_RAW_PDF_BYTES_FOR_CLOUD &&
          KmzhPdfAiAnalyzer.hasPdfHeader(rawBytes)
        ) {
          val b64 = Base64.encodeToString(rawBytes, Base64.NO_WRAP)
          if (b64.length <= MAX_BASE64_LENGTH) {
            return@withContext PreparedQmzhPdf(
              pdfFilePath = sourceFile.absolutePath,
              pdfFileName = pdfFileName,
              pdfBase64 = b64,
            )
          }
        }
      }

      // 2. Render Word (.docx/.doc) or oversized PDF faithfully with real bordered tables preserved.
      val parentDir = sourceFile.parentFile ?: error("ҚМЖ папкасы табылмады.")
      if (!parentDir.exists()) parentDir.mkdirs()
      val safeId =
        submission.id.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.ifBlank { "qmzh" }
      val generatedFile = File(parentDir, "${safeId}_view.pdf")

      var pdfBytes =
        if (docxBlocks.isNotEmpty()) {
          renderBlocksPdfBytes(docxBlocks)
        } else {
          renderStructuredPdfBytes(submission, extractedBodyText.take(24_000))
        }

      if (pdfBytes.size > MAX_RAW_PDF_BYTES_FOR_CLOUD && docxBlocks.isNotEmpty()) {
        pdfBytes = renderBlocksPdfBytes(docxBlocks.take(120))
      }
      if (pdfBytes.size > MAX_RAW_PDF_BYTES_FOR_CLOUD) {
        var bodyLimit = 14_000
        pdfBytes = renderStructuredPdfBytes(submission, extractedBodyText.take(bodyLimit))
        while (pdfBytes.size > MAX_RAW_PDF_BYTES_FOR_CLOUD && bodyLimit > 2_000) {
          bodyLimit = (bodyLimit * 0.6).toInt()
          pdfBytes = renderStructuredPdfBytes(submission, extractedBodyText.take(bodyLimit))
        }
        if (pdfBytes.size > MAX_RAW_PDF_BYTES_FOR_CLOUD) {
          pdfBytes = renderStructuredPdfBytes(submission, "")
        }
      }

      generatedFile.writeBytes(pdfBytes)
      val b64 =
        Base64.encodeToString(pdfBytes, Base64.NO_WRAP)
          .takeIf { it.length <= MAX_BASE64_LENGTH }
          .orEmpty()

      // Keep the original unaltered PDF (up to 20 MB) for on-device viewing whenever the upload is a PDF.
      val finalLocalPdfPath =
        if (submission.fileExtension.equals("pdf", ignoreCase = true) && sourceFile.exists()) {
          sourceFile.absolutePath
        } else {
          generatedFile.absolutePath
        }

      PreparedQmzhPdf(
        pdfFilePath = finalLocalPdfPath,
        pdfFileName = pdfFileName,
        pdfBase64 = b64,
      )
    }

  suspend fun decodeCloudDocToCachePdf(
    context: Context,
    doc: QmzhCloudDoc,
  ): Result<File> =
    withContext(Dispatchers.IO) {
      runCatching {
        val safeId =
          doc.id.trim().take(100).takeIf { SAFE_ID_REGEX.matches(it) }
            ?: "preview_${System.currentTimeMillis()}"
        val previewDir = File(context.cacheDir, "qmzh_preview").apply { mkdirs() }
        val targetFile = File(previewDir, "$safeId.pdf")
        // Verify canonical path stays strictly inside cacheDir/qmzh_preview/
        val baseCanonical = previewDir.canonicalPath + File.separator
        require(targetFile.canonicalPath.startsWith(baseCanonical)) { "Қауіпсіздік шектеуі: файл жолы жарамсыз." }

        // Return immediately if this PDF preview was already decoded and cached.
        if (targetFile.exists() && targetFile.length() > 100L) {
          return@runCatching targetFile
        }

        val b64 = doc.pdfBase64.trim()
        if (b64.isNotEmpty()) {
          val decoded = Base64.decode(b64, Base64.DEFAULT)
          if (decoded.isNotEmpty() && KmzhPdfAiAnalyzer.hasPdfHeader(decoded)) {
            targetFile.writeBytes(decoded)
            return@runCatching targetFile
          }
        }

        // Fallback for older submissions uploaded before pdfBase64 existed: build structured A4 PDF.
        val synthetic =
          QmzhSubmission(
            id = safeId,
            userId = doc.userId,
            ownerName = doc.ownerName,
            teacherName = doc.teacherName,
            dateIso = doc.dateIso,
            className = doc.className,
            subject = doc.subject,
            topic = doc.topic,
            learningObjective = doc.learningObjective,
            lessonObjective = doc.lessonObjective,
            fileName = doc.fileName,
            mimeType = doc.mimeType,
            fileExtension = doc.fileExtension,
            internalFilePath = "",
            aiVerified = doc.aiVerified,
            zavuchComment = doc.zavuchComment,
          )
        val fallbackBytes =
          renderStructuredPdfBytes(
            submission = synthetic,
            bodyText =
              "Бұл ҚМЖ бұлтқа ертерек жүктелгендіктен, тек негізгі бөлімдері PDF түрінде көрсетілген.",
          )
        targetFile.writeBytes(fallbackBytes)
        targetFile
      }
    }

  private fun renderBlocksPdfBytes(blocks: List<DocxBlock>): ByteArray {
    val pdf = PdfDocument()
    try {
      var pageNum = 1
      var page = pdf.startPage(PdfDocument.PageInfo.Builder(A4_WIDTH_PT, A4_HEIGHT_PT, pageNum).create())
      var canvas: Canvas = page.canvas
      var y = MARGIN_PT
      val maxBottom = A4_HEIGHT_PT - 34f

      val textPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.BLACK
          textSize = 9.5f
        }
      val boldCellPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.BLACK
          textSize = 9f
          typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
      val cellPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.BLACK
          textSize = 8.5f
        }
      val borderPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.rgb(71, 85, 105)
          style = Paint.Style.STROKE
          strokeWidth = 0.7f
        }
      val headerFillPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.rgb(241, 245, 249)
          style = Paint.Style.FILL
        }
      val footerPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.rgb(100, 116, 139)
          textSize = 8f
        }

      fun finishPage() {
        canvas.drawText(
          "$pageNum-бет",
          A4_WIDTH_PT - MARGIN_PT - 32f,
          A4_HEIGHT_PT - 14f,
          footerPaint,
        )
        pdf.finishPage(page)
      }

      fun nextPage(): Boolean {
        if (pageNum >= MAX_RENDERED_PAGES) return false
        finishPage()
        pageNum++
        page = pdf.startPage(PdfDocument.PageInfo.Builder(A4_WIDTH_PT, A4_HEIGHT_PT, pageNum).create())
        canvas = page.canvas
        y = MARGIN_PT
        return true
      }

      fun drawParagraph(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val layout =
          StaticLayout.Builder.obtain(clean, 0, clean.length, textPaint, CONTENT_WIDTH_INT)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(1.5f, 1.12f)
            .setIncludePad(false)
            .build()
        for (lineIdx in 0 until layout.lineCount) {
          val lineH = (layout.getLineBottom(lineIdx) - layout.getLineTop(lineIdx)).toFloat().coerceAtLeast(11f)
          if (y + lineH > maxBottom) {
            if (!nextPage()) return
          }
          val s = layout.getLineStart(lineIdx)
          val e = layout.getLineEnd(lineIdx)
          canvas.drawText(clean.substring(s, e).trimEnd('\n'), MARGIN_PT, y - layout.getLineAscent(lineIdx), textPaint)
          y += lineH
        }
        y += 5f
      }

      fun computeColWidths(rows: List<List<String>>, colCount: Int): FloatArray {
        val weights = FloatArray(colCount) { 1f }
        for (row in rows.take(12)) {
          for (c in 0 until colCount) {
            val len = row.getOrNull(c).orEmpty().length.coerceIn(4, 140)
            if (len > weights[c]) weights[c] = len.toFloat()
          }
        }
        // Soft-root weighting prevents one verbose column from squashing narrow columns to unreadability.
        val softened = FloatArray(colCount) { Math.sqrt(weights[it].toDouble()).toFloat().coerceAtLeast(2.2f) }
        val total = softened.sum().coerceAtLeast(1f)
        val widths = FloatArray(colCount) { (softened[it] / total) * CONTENT_WIDTH_INT.toFloat() }
        return widths
      }

      fun drawTable(rows: List<List<String>>) {
        val colCount = rows.maxOfOrNull { it.size }?.coerceIn(1, 10) ?: return
        val colWidths = computeColWidths(rows, colCount)
        val cellPadX = 4.5f
        val cellPadY = 4f
        y += 3f

        for ((rowIdx, row) in rows.withIndex()) {
          val paintForRow = if (rowIdx == 0 && rows.size > 1) boldCellPaint else cellPaint
          val layouts =
            Array(colCount) { c ->
              val cellStr = row.getOrNull(c).orEmpty()
              val innerW = (colWidths[c] - cellPadX * 2f).toInt().coerceAtLeast(22)
              StaticLayout.Builder.obtain(cellStr, 0, cellStr.length, paintForRow, innerW)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(1f, 1.08f)
                .setIncludePad(false)
                .build()
            }
          val rowH =
            layouts
              .maxOf { it.height.toFloat() }
              .coerceAtLeast(12f) + cellPadY * 2f

          val usableHeight = maxBottom - MARGIN_PT
          val clampedRowH = rowH.coerceAtMost(usableHeight)
          if (y + clampedRowH > maxBottom && y > MARGIN_PT + 10f) {
            if (!nextPage()) return
          }

          val top = y
          val bottom = (y + clampedRowH).coerceAtMost(maxBottom)
          var x = MARGIN_PT
          for (c in 0 until colCount) {
            val w = colWidths[c]
            val rect = RectF(x, top, x + w, bottom)
            if (rowIdx == 0 && rows.size > 1) {
              canvas.drawRect(rect, headerFillPaint)
            }
            canvas.drawRect(rect, borderPaint)
            canvas.save()
            canvas.clipRect(x + 1f, top + 1f, x + w - 1f, bottom - 1f)
            canvas.translate(x + cellPadX, top + cellPadY)
            layouts[c].draw(canvas)
            canvas.restore()
            x += w
          }
          y = bottom
        }
        y += 7f
      }

      for (block in blocks) {
        if (pageNum >= MAX_RENDERED_PAGES && y > maxBottom - 16f) break
        when (block) {
          is DocxBlock.Paragraph -> drawParagraph(block.text)
          is DocxBlock.Table -> drawTable(block.rows)
        }
      }

      finishPage()
      val out = ByteArrayOutputStream()
      pdf.writeTo(out)
      return out.toByteArray()
    } finally {
      pdf.close()
    }
  }

  private fun renderStructuredPdfBytes(
    submission: QmzhSubmission,
    bodyText: String,
  ): ByteArray {
    val pdf = PdfDocument()
    try {
      var pageNum = 1
      var pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH_PT, A4_HEIGHT_PT, pageNum).create()
      var page = pdf.startPage(pageInfo)
      var canvas: Canvas = page.canvas
      var y = MARGIN_PT

      val brandPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.rgb(26, 86, 219)
          style = Paint.Style.FILL
        }
      val cardBgPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.rgb(241, 245, 249)
          style = Paint.Style.FILL
        }
      val borderPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.rgb(203, 213, 225)
          style = Paint.Style.STROKE
          strokeWidth = 1f
        }
      val titlePaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.WHITE
          textSize = 15f
          typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
      val subtitlePaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.rgb(226, 232, 240)
          textSize = 10f
        }
      val sectionPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.rgb(15, 23, 42)
          textSize = 11.5f
          typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
      val labelPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.rgb(71, 85, 105)
          textSize = 9.5f
          typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
      val bodyPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.rgb(15, 23, 42)
          textSize = 10f
        }
      val footerPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.rgb(100, 116, 139)
          textSize = 8.5f
        }

      fun finishCurrentPage() {
        canvas.drawText(
          "Күйкен ЖББМ • ҚМЖ PDF • $pageNum-бет",
          MARGIN_PT,
          A4_HEIGHT_PT - 18f,
          footerPaint,
        )
        pdf.finishPage(page)
      }

      fun startNextPage(): Boolean {
        if (pageNum >= MAX_RENDERED_PAGES) return false
        finishCurrentPage()
        pageNum++
        pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH_PT, A4_HEIGHT_PT, pageNum).create()
        page = pdf.startPage(pageInfo)
        canvas = page.canvas
        y = MARGIN_PT
        return true
      }

      fun drawWrappedText(text: String, paint: TextPaint, width: Int, leftX: Float, extraSpace: Float = 6f) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val paragraphs = clean.split('\n')
        for (para in paragraphs) {
          val p = para.trim()
          if (p.isEmpty()) {
            y += 6f
            continue
          }
          val layout =
            StaticLayout.Builder.obtain(p, 0, p.length, paint, width)
              .setAlignment(Layout.Alignment.ALIGN_NORMAL)
              .setLineSpacing(2f, 1.12f)
              .setIncludePad(false)
              .build()
          for (lineIdx in 0 until layout.lineCount) {
            val lineTop = layout.getLineTop(lineIdx)
            val lineBottom = layout.getLineBottom(lineIdx)
            val lineHeight = (lineBottom - lineTop).toFloat().coerceAtLeast(12f)
            if (y + lineHeight > A4_HEIGHT_PT - 42f) {
              if (!startNextPage()) return
            }
            val start = layout.getLineStart(lineIdx)
            val end = layout.getLineEnd(lineIdx)
            val lineStr = p.substring(start, end).trimEnd('\n')
            canvas.drawText(lineStr, leftX, y - layout.getLineAscent(lineIdx), paint)
            y += lineHeight
          }
          y += 2f
        }
        y += extraSpace
      }

      // Header banner
      val headerRect = RectF(MARGIN_PT, y, A4_WIDTH_PT - MARGIN_PT, y + 54f)
      canvas.drawRoundRect(headerRect, 10f, 10f, brandPaint)
      canvas.drawText("ҚЫСҚА МЕРЗІМДІ ЖОСПАР (ҚМЖ)", MARGIN_PT + 16f, y + 24f, titlePaint)
      val extLabel = submission.fileExtension.uppercase(Locale.ROOT).ifBlank { "PDF" }
      canvas.drawText(
        "Күйкен ЖББМ • Бастапқы файл: ${submission.fileName.take(65)} ($extLabel)",
        MARGIN_PT + 16f,
        y + 42f,
        subtitlePaint,
      )
      y += 68f

      val metaRows =
        listOf(
          "1. Мұғалімнің аты-жөні:" to submission.teacherName.ifBlank { submission.ownerName },
          "2. Сабақ күні:" to PersonalScheduleHelper.formatDisplayDate(submission.dateIso),
          "Сынып / Пән:" to
            listOf(submission.className, submission.subject).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { "—" },
          "3. Сабақ тақырыбы:" to submission.topic.ifBlank { "—" },
          "4. Оқу мақсаты:" to submission.learningObjective.ifBlank { "—" },
          "5. Сабақ мақсаты:" to submission.lessonObjective.ifBlank { "—" },
        )
      drawWrappedText("Негізгі бөлімдер", sectionPaint, CONTENT_WIDTH_INT, MARGIN_PT, extraSpace = 6f)
      for ((label, value) in metaRows) {
        val approxHeight = 38f
        if (y + approxHeight > A4_HEIGHT_PT - 48f) {
          if (!startNextPage()) break
        }
        val boxStartPage = pageNum
        val boxTop = y
        y += 8f
        drawWrappedText(label, labelPaint, CONTENT_WIDTH_INT - 20, MARGIN_PT + 10f, extraSpace = 2f)
        drawWrappedText(value, bodyPaint, CONTENT_WIDTH_INT - 20, MARGIN_PT + 10f, extraSpace = 6f)
        if (pageNum == boxStartPage) {
          val boxBottom = y
          val rect = RectF(MARGIN_PT, boxTop, A4_WIDTH_PT - MARGIN_PT, boxBottom)
          canvas.drawRoundRect(rect, 6f, 6f, borderPaint)
          canvas.drawRect(MARGIN_PT + 1f, boxTop + 1f, MARGIN_PT + 4f, boxBottom - 1f, brandPaint)
        }
        y += 6f
      }

      if (bodyText.isNotBlank()) {
        y += 6f
        if (y > A4_HEIGHT_PT - 90f) {
          startNextPage()
        }
        val dividerRect = RectF(MARGIN_PT, y, A4_WIDTH_PT - MARGIN_PT, y + 24f)
        canvas.drawRoundRect(dividerRect, 5f, 5f, cardBgPaint)
        canvas.drawText("Құжат мазмұны", MARGIN_PT + 10f, y + 16f, sectionPaint)
        y += 34f
        drawWrappedText(bodyText, bodyPaint, CONTENT_WIDTH_INT, MARGIN_PT, extraSpace = 4f)
      }

      finishCurrentPage()
      val out = ByteArrayOutputStream()
      pdf.writeTo(out)
      return out.toByteArray()
    } finally {
      pdf.close()
    }
  }
}
