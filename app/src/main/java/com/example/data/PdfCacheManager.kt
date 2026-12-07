package com.example.data

import android.content.Context
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

object PdfCacheManager {

  private val client: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .followRedirects(true)
      .followSslRedirects(true)
      .connectTimeout(25, TimeUnit.SECONDS)
      .readTimeout(60, TimeUnit.SECONDS)
      .build()
  }

  private fun cacheDir(context: Context): File {
    val dir = File(context.filesDir, "olympiad_pdfs")
    if (!dir.exists()) dir.mkdirs()
    return dir
  }

  fun targetFile(context: Context, resourceId: String): File {
    val safeName = resourceId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
    return File(cacheDir(context), "$safeName.pdf")
  }

  fun isPdfCached(context: Context, resourceId: String): Boolean {
    val file = targetFile(context, resourceId)
    return isValidPdfFile(file)
  }

  fun deleteCachedPdf(context: Context, resourceId: String) {
    val file = targetFile(context, resourceId)
    if (file.exists()) file.delete()
  }

  suspend fun getOrDownloadPdf(
    context: Context,
    resourceId: String,
    pdfUrl: String,
  ): Result<File> =
    withContext(Dispatchers.IO) {
      val dest = targetFile(context, resourceId)
      if (isValidPdfFile(dest)) {
        return@withContext Result.success(dest)
      }
      if (dest.exists()) dest.delete()

      val temp = File(dest.parentFile, "${dest.name}.part")
      try {
        downloadToFile(pdfUrl, temp)
        if (!isValidPdfFile(temp)) {
          val previewText = runCatching { temp.readText().take(2000) }.getOrDefault("")
          val confirmUrl = extractDriveConfirmUrl(previewText, pdfUrl)
          if (confirmUrl != null) {
            downloadToFile(confirmUrl, temp)
          }
        }
        if (!isValidPdfFile(temp)) {
          temp.delete()
          return@withContext Result.failure(IOException("Downloaded file is not a valid PDF document"))
        }
        if (dest.exists()) dest.delete()
        if (!temp.renameTo(dest)) {
          temp.copyTo(dest, overwrite = true)
          temp.delete()
        }
        Result.success(dest)
      } catch (e: Exception) {
        if (temp.exists()) temp.delete()
        Result.failure(e)
      }
    }

  private fun downloadToFile(url: String, outFile: File) {
    val req =
      Request.Builder()
        .url(url)
        .header(
          "User-Agent",
          "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/126.0 Mobile Safari/537.36",
        )
        .build()
    client.newCall(req).execute().use { resp ->
      if (!resp.isSuccessful) {
        throw IOException("HTTP ${resp.code}")
      }
      val body = resp.body ?: throw IOException("Empty HTTP body")
      outFile.outputStream().use { output ->
        body.byteStream().use { input -> input.copyTo(output) }
      }
    }
  }

  private fun extractDriveConfirmUrl(html: String, originalUrl: String): String? {
    val idMatch = Regex("[?&]id=([a-zA-Z0-9_-]+)").find(originalUrl) ?: return null
    val confirmMatch = Regex("confirm=([0-9A-Za-z_-]+)").find(html) ?: return null
    val uuidMatch = Regex("uuid=([0-9A-Za-z_-]+)").find(html)
    val id = idMatch.groupValues[1]
    val confirm = confirmMatch.groupValues[1]
    val uuidPart = uuidMatch?.let { "&uuid=${it.groupValues[1]}" } ?: ""
    return "https://drive.usercontent.google.com/download?id=$id&export=download&confirm=$confirm$uuidPart"
  }

  internal fun isValidPdfFile(file: File): Boolean {
    if (!file.exists() || file.length() < 64) return false
    return runCatching {
        FileInputStream(file).use { fis ->
          val header = ByteArray(5)
          val read = fis.read(header)
          read == 5 && String(header, Charsets.US_ASCII) == "%PDF-"
        }
      }
      .getOrDefault(false)
  }
}
