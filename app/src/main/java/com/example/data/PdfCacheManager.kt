package com.example.data

import android.content.Context
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request

object PdfCacheManager {

  private class InMemoryCookieJar : CookieJar {
    private val store = mutableListOf<Cookie>()

    @Synchronized
    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
      val now = System.currentTimeMillis()
      store.removeAll { existing ->
        existing.expiresAt < now ||
          cookies.any { incoming ->
            incoming.name == existing.name &&
              incoming.domain == existing.domain &&
              incoming.path == existing.path
          }
      }
      store.addAll(cookies.filter { it.expiresAt >= now })
    }

    @Synchronized
    override fun loadForRequest(url: HttpUrl): List<Cookie> {
      val now = System.currentTimeMillis()
      store.removeAll { it.expiresAt < now }
      return store.filter { it.matches(url) }
    }
  }

  private val client: OkHttpClient by lazy { createDefaultClient() }

  internal fun createDefaultClient(): OkHttpClient =
    OkHttpClient.Builder()
      .cookieJar(InMemoryCookieJar())
      .followRedirects(true)
      .followSslRedirects(true)
      .retryOnConnectionFailure(true)
      .connectTimeout(25, TimeUnit.SECONDS)
      .readTimeout(60, TimeUnit.SECONDS)
      .build()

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
    downloadToTargetFile(
      dest = targetFile(context, resourceId),
      pdfUrl = pdfUrl,
      httpClient = client,
    )

  internal suspend fun downloadToTargetFile(
    dest: File,
    pdfUrl: String,
    httpClient: OkHttpClient = client,
  ): Result<File> =
    withContext(Dispatchers.IO) {
      if (isValidPdfFile(dest) && normalizePdfFileStart(dest)) {
        return@withContext Result.success(dest)
      }
      if (dest.exists()) dest.delete()
      dest.parentFile?.let { if (!it.exists()) it.mkdirs() }

      val temp = File(dest.parentFile, "${dest.name}.part")
      var lastError: Exception? = null

      try {
        val candidates = buildCandidateUrls(pdfUrl)
        val visited = HashSet<String>()

        for (candidate in candidates) {
          var currentUrl: String? = candidate
          var hops = 0
          while (currentUrl != null && hops < 3) {
            if (!visited.add(currentUrl)) break
            hops++
            try {
              downloadToFile(httpClient, currentUrl, temp)
              if (normalizePdfFileStart(temp)) {
                if (dest.exists()) dest.delete()
                if (!temp.renameTo(dest)) {
                  temp.copyTo(dest, overwrite = true)
                  temp.delete()
                }
                return@withContext Result.success(dest)
              }
              val previewText = readHeadText(temp, 24_000)
              currentUrl = extractFollowUpUrl(previewText, currentUrl)
            } catch (e: Exception) {
              lastError = e
              currentUrl = null
            }
          }
        }

        if (temp.exists()) temp.delete()
        Result.failure(lastError ?: IOException("Downloaded file is not a valid PDF document"))
      } catch (e: Exception) {
        if (temp.exists()) temp.delete()
        Result.failure(e)
      }
    }

  private fun downloadToFile(httpClient: OkHttpClient, url: String, outFile: File) {
    val req =
      Request.Builder()
        .url(url)
        .header(
          "User-Agent",
          "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/126.0 Mobile Safari/537.36",
        )
        .header("Accept", "application/pdf,application/octet-stream,*/*;q=0.8")
        .build()
    httpClient.newCall(req).execute().use { resp ->
      if (!resp.isSuccessful) {
        throw IOException("HTTP ${resp.code}")
      }
      val body = resp.body ?: throw IOException("Empty HTTP body")
      outFile.outputStream().use { output ->
        body.byteStream().use { input -> input.copyTo(output) }
      }
    }
  }

  internal fun extractDriveFileId(url: String): String? {
    val idParam = Regex("[?&]id=([a-zA-Z0-9_-]{8,})").find(url)?.groupValues?.getOrNull(1)
    if (!idParam.isNullOrBlank()) return idParam
    val pathMatch = Regex("/d/([a-zA-Z0-9_-]{8,})").find(url)?.groupValues?.getOrNull(1)
    return pathMatch
  }

  internal fun buildCandidateUrls(pdfUrl: String): List<String> {
    val trimmed = pdfUrl.trim()
    val driveId =
      if (trimmed.contains("drive.google.com", ignoreCase = true) ||
        trimmed.contains("drive.usercontent.google.com", ignoreCase = true)
      ) {
        extractDriveFileId(trimmed)
      } else {
        null
      }
    if (driveId == null) return listOf(trimmed)

    return listOf(
        "https://drive.usercontent.google.com/download?id=$driveId&export=download&confirm=t",
        trimmed,
        "https://drive.google.com/uc?export=download&confirm=t&id=$driveId",
      )
      .distinct()
  }

  internal fun extractFollowUpUrl(html: String, baseUrl: String): String? {
    if (html.isBlank()) return null

    // 1. Modern Google Drive interstitial form (<form id="download-form" action="..."> + hidden inputs)
    val formMatch =
      Regex("<form[^>]+(?:id=[\"']download-form[\"']|action=[\"'][^\"']*download[^\"']*[\"'])[^>]*>([\\s\\S]*?)</form>", RegexOption.IGNORE_CASE)
        .find(html)
    if (formMatch != null) {
      val formTag = formMatch.value
      val actionRaw =
        Regex("action=[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE)
          .find(formTag)
          ?.groupValues
          ?.getOrNull(1)
          ?.replace("&amp;", "&")
      val actionResolved = resolveUrl(baseUrl, actionRaw)
      if (actionResolved != null) {
        val params = LinkedHashMap<String, String>()
        Regex("<input\\b[^>]*>", RegexOption.IGNORE_CASE).findAll(formMatch.groupValues[1]).forEach { inputMatch ->
          val tag = inputMatch.value
          val name =
            Regex("name=[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE)
              .find(tag)
              ?.groupValues
              ?.getOrNull(1)
          val value =
            Regex("value=[\"']([^\"']*)[\"']", RegexOption.IGNORE_CASE)
              .find(tag)
              ?.groupValues
              ?.getOrNull(1)
              ?.replace("&amp;", "&")
              ?: ""
          if (!name.isNullOrBlank()) {
            params[name] = value
          }
        }
        val baseHttp = actionResolved.toHttpUrlOrNull()
        if (baseHttp != null) {
          val builder = baseHttp.newBuilder()
          val existingNames = baseHttp.queryParameterNames
          params.forEach { (k, v) ->
            if (!existingNames.contains(k)) {
              builder.addQueryParameter(k, v)
            }
          }
          if (!params.containsKey("confirm") && !existingNames.contains("confirm")) {
            builder.addQueryParameter("confirm", "t")
          }
          return builder.build().toString()
        } else if (params.isNotEmpty()) {
          val sep = if (actionResolved.contains("?")) "&" else "?"
          val qs =
            params.entries.joinToString("&") { (k, v) ->
              "${URLEncoder.encode(k, "UTF-8")}=${URLEncoder.encode(v, "UTF-8")}"
            }
          return "$actionResolved$sep$qs"
        }
      }
    }

    // 2. Legacy Drive confirm/uuid query token
    val driveId = extractDriveFileId(baseUrl)
    val confirmMatch = Regex("confirm=([0-9A-Za-z_-]+)").find(html)
    if (driveId != null && confirmMatch != null) {
      val confirm = confirmMatch.groupValues[1]
      val uuidMatch = Regex("uuid=([0-9A-Za-z_-]+)").find(html)
      val uuidPart = uuidMatch?.let { "&uuid=${it.groupValues[1]}" } ?: ""
      return "https://drive.usercontent.google.com/download?id=$driveId&export=download&confirm=$confirm$uuidPart"
    }

    // 3. Direct drive.usercontent download URL inside HTML
    val directUserContent =
      Regex("https://drive\\.usercontent\\.google\\.com/download\\?[^\"'\\s<>]+", RegexOption.IGNORE_CASE)
        .find(html)
        ?.value
        ?.replace("&amp;", "&")
    if (!directUserContent.isNullOrBlank()) {
      return directUserContent
    }

    // 4. Meta refresh redirect or JS location redirect
    val metaRefresh =
      Regex("<meta[^>]+http-equiv=[\"']refresh[\"'][^>]+content=[\"'][^\"']*url=([^\"';\\s]+)[\"']", RegexOption.IGNORE_CASE)
        .find(html)
        ?.groupValues
        ?.getOrNull(1)
        ?.replace("&amp;", "&")
    resolveUrl(baseUrl, metaRefresh)?.let { return it }

    val jsRedirect =
      Regex("(?:window\\.)?location(?:\\.href)?\\s*=\\s*[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE)
        .find(html)
        ?.groupValues
        ?.getOrNull(1)
        ?.replace("&amp;", "&")
    resolveUrl(baseUrl, jsRedirect)?.let { return it }

    // 5. Embedded PDF link in landing page
    val embeddedPdf =
      Regex("href=[\"']([^\"']+\\.pdf(?:\\?[^\"']*)?)[\"']", RegexOption.IGNORE_CASE)
        .find(html)
        ?.groupValues
        ?.getOrNull(1)
        ?.replace("&amp;", "&")
    return resolveUrl(baseUrl, embeddedPdf)
  }

  private fun resolveUrl(baseUrl: String, candidate: String?): String? {
    val clean = candidate?.trim()?.takeIf { it.isNotBlank() } ?: return null
    val base = baseUrl.toHttpUrlOrNull() ?: return clean.takeIf { it.startsWith("http") }
    return base.resolve(clean)?.toString()
  }

  private fun readHeadText(file: File, maxBytes: Int): String =
    runCatching {
        FileInputStream(file).use { fis ->
          val buf = ByteArray(maxBytes)
          val read = fis.read(buf)
          if (read <= 0) "" else String(buf, 0, read, Charsets.UTF_8)
        }
      }
      .getOrDefault("")

  internal fun findPdfSignatureOffset(bytes: ByteArray, length: Int): Int {
    val magic = "%PDF-".toByteArray(Charsets.US_ASCII)
    val limit = (length - magic.size).coerceAtMost(bytes.size - magic.size)
    if (limit < 0) return -1
    for (i in 0..limit) {
      var matched = true
      for (j in magic.indices) {
        if (bytes[i + j] != magic[j]) {
          matched = false
          break
        }
      }
      if (matched) return i
    }
    return -1
  }

  internal fun normalizePdfFileStart(file: File): Boolean {
    if (!file.exists() || file.length() < 64) return false
    val head = ByteArray(2048)
    val readCount =
      runCatching {
          FileInputStream(file).use { fis -> fis.read(head) }
        }
        .getOrDefault(-1)
    if (readCount < 5) return false
    val offset = findPdfSignatureOffset(head, readCount)
    if (offset < 0) return false
    if (offset == 0) return true

    // Strip BOM or leading whitespace bytes before %PDF- so PdfRenderer opens cleanly
    val trimmedFile = File(file.parentFile, "${file.name}.norm")
    val ok =
      runCatching {
          FileInputStream(file).use { fis ->
            var skipped = 0L
            while (skipped < offset) {
              val s = fis.skip(offset - skipped)
              if (s <= 0) break
              skipped += s
            }
            if (skipped != offset.toLong()) return@runCatching false
            trimmedFile.outputStream().use { out -> fis.copyTo(out) }
          }
          trimmedFile.length() >= 64
        }
        .getOrDefault(false)
    if (!ok) {
      if (trimmedFile.exists()) trimmedFile.delete()
      return false
    }
    if (file.exists()) file.delete()
    if (!trimmedFile.renameTo(file)) {
      trimmedFile.copyTo(file, overwrite = true)
      trimmedFile.delete()
    }
    return isValidPdfFile(file)
  }

  internal fun isValidPdfFile(file: File): Boolean {
    if (!file.exists() || file.length() < 64) return false
    return runCatching {
        FileInputStream(file).use { fis ->
          val head = ByteArray(2048)
          val read = fis.read(head)
          read >= 5 && findPdfSignatureOffset(head, read) >= 0
        }
      }
      .getOrDefault(false)
  }
}
