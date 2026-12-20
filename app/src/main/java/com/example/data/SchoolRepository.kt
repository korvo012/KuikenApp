package com.example.data

import android.util.Log
import androidx.core.text.HtmlCompat
import com.example.BuildConfig
import com.example.model.AppLanguage
import com.example.model.BellPeriod
import com.example.model.BellStatus
import com.example.model.LiveBellSummary
import com.example.model.LocalizedText
import com.example.model.PortalQuickLink
import com.example.model.SchoolFacts
import com.example.model.SchoolLifeCategory
import com.example.model.SchoolLifeSection
import com.example.model.SchoolNewsItem
import com.example.model.SchoolShift
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Collections
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.FormBody
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request

data class NewsFetchResult(
  val items: List<SchoolNewsItem>,
  val isLiveConnected: Boolean,
  val pageId: String = SchoolRepository.resolvedFacebookPageId(),
  val errorMessage: String? = null,
  val sourceName: String? = null,
  val diagnostics: List<String> = emptyList(),
  val isFacebookLive: Boolean = false,
  val nextPageUrl: String? = null,
)

data class FacebookPublishResult(
  val publishedDirect: Boolean,
  val postUrl: String?,
  val formattedMessage: String,
  val errorMessage: String? = null,
)

data class OnlineClockResult(
  val offsetMs: Long,
  val isOnlineSynced: Boolean,
)

private class InMemoryCookieJar : CookieJar {
  private val cookies = Collections.synchronizedList(mutableListOf<Cookie>())

  override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
    if (cookies.isEmpty()) return
    val now = System.currentTimeMillis()
    synchronized(this.cookies) {
      this.cookies.removeAll { it.expiresAt <= now }
      for (incoming in cookies) {
        this.cookies.removeAll { existing ->
          existing.name == incoming.name &&
            existing.domain == incoming.domain &&
            existing.path == incoming.path
        }
        if (incoming.expiresAt > now) {
          this.cookies.add(incoming)
        }
      }
    }
  }

  override fun loadForRequest(url: HttpUrl): List<Cookie> {
    val now = System.currentTimeMillis()
    synchronized(this.cookies) {
      this.cookies.removeAll { it.expiresAt <= now }
      return this.cookies.filter { it.matches(url) }
    }
  }
}

class SchoolRepository(
  client: OkHttpClient? = null,
  private val logSink: (String) -> Unit = { message -> safeLog(message) },
) {
  private val httpClient: OkHttpClient by lazy { client ?: createDefaultClient(logSink) }
  companion object {
    const val LOG_TAG = "KuikenNewsRepo"
    const val BASE_URL = "https://kuikenmektep.edu.kz/"
    const val PORTAL_URL = "https://mektep.edu.kz/"
    const val DEFAULT_FACEBOOK_PAGE_ID = "kuikenom"
    const val GRAPH_API_BASE = "https://graph.facebook.com/v21.0"

    internal fun safeLog(message: String, throwable: Throwable? = null) {
      try {
        if (throwable != null) {
          Log.w(LOG_TAG, message, throwable)
        } else {
          Log.d(LOG_TAG, message)
        }
      } catch (_: Throwable) {
        // Fallback when running under plain JVM unit tests without Robolectric
        println("[$LOG_TAG] $message${throwable?.let { " (${it.javaClass.simpleName}: ${it.message})" } ?: ""}")
      }
    }

    internal fun sanitizeUrl(url: String): String =
      url
        .replace(Regex("(access_token=)[^&\\s]+", RegexOption.IGNORE_CASE), "$1***REDACTED***")
        .replace(Regex("(token=)[^&\\s]+", RegexOption.IGNORE_CASE), "$1***REDACTED***")

    fun createDefaultClient(logSink: (String) -> Unit = { msg -> safeLog(msg) }): OkHttpClient {
      val loggingInterceptor = Interceptor { chain ->
        val request = chain.request()
        val sanitizedUrl = sanitizeUrl(request.url.toString())
        val startNs = System.nanoTime()
        logSink("HTTP --> ${request.method} $sanitizedUrl")
        try {
          val response = chain.proceed(request)
          val tookMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNs)
          val finalUrl = sanitizeUrl(response.request.url.toString())
          val contentType = response.header("Content-Type") ?: "unknown"
          val contentLength = response.header("Content-Length") ?: "chunked"
          logSink(
            "HTTP <-- ${response.code} ${response.message} ($tookMs ms, type=$contentType, len=$contentLength, final=$finalUrl)"
          )
          response
        } catch (e: Exception) {
          val tookMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNs)
          logSink(
            "HTTP <-- FAILED $sanitizedUrl after $tookMs ms: ${e.javaClass.simpleName}: ${e.message}"
          )
          throw e
        }
      }
      return OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .cookieJar(InMemoryCookieJar())
        .addInterceptor(loggingInterceptor)
        .build()
    }

    fun extractFacebookPageSlug(raw: String): String {
      val trimmed = raw.trim()
      if (trimmed.isBlank()) return ""
      if (trimmed.startsWith("@")) {
        return trimmed.removePrefix("@").trim().substringBefore('/').substringBefore('?')
      }
      val profileIdMatch =
        Regex("(?:facebook\\.com|fb\\.com)/profile\\.php\\?(?:.*&)?id=(\\d+)", RegexOption.IGNORE_CASE)
          .find(trimmed)
      if (profileIdMatch != null) return profileIdMatch.groupValues[1]

      val pagesNumericMatch =
        Regex("(?:facebook\\.com|fb\\.com)/pages/[^/?#&]+/(\\d+)", RegexOption.IGNORE_CASE)
          .find(trimmed)
      if (pagesNumericMatch != null) return pagesNumericMatch.groupValues[1]

      val peopleMatch =
        Regex("(?:facebook\\.com|fb\\.com)/people/[^/?#&]+/([^/?#&]+)", RegexOption.IGNORE_CASE)
          .find(trimmed)
      if (peopleMatch != null) return peopleMatch.groupValues[1]

      val pgMatch =
        Regex("(?:facebook\\.com|fb\\.com)/pg/([^/?#&]+)", RegexOption.IGNORE_CASE)
          .find(trimmed)
      if (pgMatch != null) return pgMatch.groupValues[1]

      val slugMatch =
        Regex("(?:https?://)?(?:www\\.|m\\.|mbasic\\.|web\\.)?(?:facebook\\.com|fb\\.com)/([^/?#&]+)", RegexOption.IGNORE_CASE)
          .find(trimmed)
      if (slugMatch != null) {
        val candidate = slugMatch.groupValues[1].trim()
        val reserved =
          setOf("profile.php", "share.php", "sharer.php", "plugins", "watch", "reel", "reels", "groups", "events", "login", "help", "pages", "people")
        return if (candidate.lowercase() in reserved) "" else candidate
      }

      if (trimmed.contains("://")) return ""
      return trimmed.trim('/').substringBefore('/').substringBefore('?').substringBefore('&')
    }

    fun resolvedFacebookPageId(override: String? = null): String {
      val overrideSlug = override?.let { extractFacebookPageSlug(it) }.orEmpty()
      if (overrideSlug.isNotBlank()) return overrideSlug
      val configured = extractFacebookPageSlug(BuildConfig.FACEBOOK_PAGE_ID).ifBlank { BuildConfig.FACEBOOK_PAGE_ID.trim() }
      return when {
        configured.isBlank() ||
          configured == "kuikenmektep" ||
          configured == "MY_FACEBOOK_PAGE_ID" ||
          configured == "965467713317070" -> DEFAULT_FACEBOOK_PAGE_ID
        else -> configured
      }
    }

    fun defaultFacebookUrl(overridePageId: String? = null): String =
      "https://www.facebook.com/${resolvedFacebookPageId(overridePageId)}/"

    fun resolvedCustomRssUrl(): String =
      BuildConfig.NEWS_RSS_URL.trim().takeIf {
        it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true)
      }.orEmpty()

    fun hasFacebookAccessToken(): Boolean {
      val token = BuildConfig.FACEBOOK_ACCESS_TOKEN.trim()
      return token.isNotBlank() &&
        token != "MY_FACEBOOK_ACCESS_TOKEN" &&
        token != "YOUR_FACEBOOK_ACCESS_TOKEN"
    }

    fun extractYoutubeVideoId(url: String?): String? {
      if (url.isNullOrBlank()) return null
      val trimmed = url.trim()
      val patterns =
        listOf(
          Regex("(?:youtube\\.com/watch\\?(?:.*&)?v=|youtu\\.be/|youtube\\.com/embed/|youtube\\.com/shorts/|youtube\\.com/live/)([A-Za-z0-9_-]{11})"),
        )
      for (regex in patterns) {
        val match = regex.find(trimmed)
        if (match != null) return match.groupValues[1]
      }
      return null
    }

    fun youtubeThumbnailUrl(videoUrl: String?): String? {
      val id = extractYoutubeVideoId(videoUrl) ?: return null
      return "https://img.youtube.com/vi/$id/hqdefault.jpg"
    }

    fun youtubeEmbedUrl(videoUrl: String?): String? {
      val id = extractYoutubeVideoId(videoUrl) ?: return null
      return "https://www.youtube-nocookie.com/embed/$id?rel=0&playsinline=1"
    }

    fun formatNewsTimestamp(epochMillis: Long, includeTime: Boolean = true): String {
      if (epochMillis <= 0L) return ""
      val pattern = if (includeTime) "dd.MM.yyyy • HH:mm" else "dd.MM.yyyy"
      val sdf =
        SimpleDateFormat(pattern, Locale.US).apply {
          timeZone = TimeZone.getTimeZone("GMT+05:00")
        }
      return sdf.format(java.util.Date(epochMillis))
    }

    fun displayPublishedTime(item: SchoolNewsItem): String {
      if (item.publishedAtMillis > 0L) {
        val cal =
          Calendar.getInstance(TimeZone.getTimeZone("GMT+05:00")).apply {
            timeInMillis = item.publishedAtMillis
          }
        val hasClockTime =
          cal.get(Calendar.HOUR_OF_DAY) != 0 || cal.get(Calendar.MINUTE) != 0
        return formatNewsTimestamp(item.publishedAtMillis, includeTime = hasClockTime)
      }
      return item.dateLabel
    }

    fun parseIsoTimestampMillis(raw: String?): Long {
      val s = raw?.trim().orEmpty()
      if (s.isBlank()) return 0L
      val patterns =
        listOf(
          "yyyy-MM-dd'T'HH:mm:ssZ",
          "yyyy-MM-dd'T'HH:mm:ssXXX",
          "yyyy-MM-dd'T'HH:mm:ss'Z'",
          "yyyy-MM-dd'T'HH:mm:ss",
          "yyyy-MM-dd HH:mm:ss",
          "yyyy-MM-dd HH:mm",
          "yyyy-MM-dd",
        )
      for (pattern in patterns) {
        try {
          val sdf =
            SimpleDateFormat(pattern, Locale.US).apply {
              timeZone =
                if (pattern.contains("'Z'")) TimeZone.getTimeZone("UTC")
                else TimeZone.getTimeZone("GMT+05:00")
              isLenient = true
            }
          val parsed = sdf.parse(s)
          if (parsed != null) return parsed.time
        } catch (_: Exception) {
          // Try next format
        }
      }
      return 0L
    }

    fun parseRssTimestampMillis(raw: String?): Long {
      val s = raw?.trim().orEmpty()
      if (s.isBlank()) return 0L
      val rfcPatterns =
        listOf(
          "EEE, dd MMM yyyy HH:mm:ss Z",
          "EEE, dd MMM yyyy HH:mm:ss z",
          "dd MMM yyyy HH:mm:ss Z",
          "dd MMM yyyy HH:mm:ss z",
          "dd MMM yyyy",
        )
      for (pattern in rfcPatterns) {
        try {
          val sdf =
            SimpleDateFormat(pattern, Locale.US).apply {
              timeZone = TimeZone.getTimeZone("GMT+05:00")
              isLenient = true
            }
          val parsed = sdf.parse(s)
          if (parsed != null) return parsed.time
        } catch (_: Exception) {
          // Try next
        }
      }
      return parseIsoTimestampMillis(s).takeIf { it > 0L } ?: parseDateLabelToMillis(s)
    }

    fun parseDateLabelToMillis(
      raw: String?,
      nowMillis: Long = System.currentTimeMillis(),
    ): Long {
      val s = raw?.trim().orEmpty()
      if (s.isBlank()) return 0L

      val isoTs = parseIsoTimestampMillis(s)
      if (isoTs > 0L) return isoTs

      val dotMatch =
        Regex("(\\d{2})[./-](\\d{2})[./-](\\d{4})(?:\\D+(\\d{2}):(\\d{2}))?").find(s)
      if (dotMatch != null) {
        val day = dotMatch.groupValues[1].toIntOrNull() ?: 1
        val month = (dotMatch.groupValues[2].toIntOrNull() ?: 1) - 1
        val year = dotMatch.groupValues[3].toIntOrNull() ?: 2026
        val hour = dotMatch.groupValues[4].toIntOrNull() ?: 0
        val minute = dotMatch.groupValues[5].toIntOrNull() ?: 0
        return Calendar.getInstance(TimeZone.getTimeZone("GMT+05:00")).run {
          clear()
          set(year, month.coerceIn(0, 11), day.coerceIn(1, 31), hour.coerceIn(0, 23), minute.coerceIn(0, 59))
          timeInMillis
        }
      }

      val engMonthMatch = Regex("(\\d{1,2})\\s+([A-Za-z]{3})\\s+(\\d{4})").find(s)
      if (engMonthMatch != null) {
        try {
          val sdf =
            SimpleDateFormat("d MMM yyyy", Locale.US).apply {
              timeZone = TimeZone.getTimeZone("GMT+05:00")
            }
          val parsed = sdf.parse("${engMonthMatch.groupValues[1]} ${engMonthMatch.groupValues[2]} ${engMonthMatch.groupValues[3]}")
          if (parsed != null) return parsed.time
        } catch (_: Exception) {
        }
      }

      val lower = s.lowercase()
      val currentYear =
        Calendar.getInstance(TimeZone.getTimeZone("GMT+05:00")).run {
          timeInMillis = nowMillis
          get(Calendar.YEAR)
        }

      // Relative Facebook timestamps: "just now", "қазір", "15 мин", "2 сағ", "5 ч", "3h", "Кеше 14:30", "Yesterday at 09:00", "2d"
      if (
        lower.contains("just now") ||
          lower.contains("қазір") ||
          lower.contains("жаңа ғана") ||
          lower.contains("только что") ||
          lower == "now"
      ) {
        return nowMillis
      }
      val clockMatch = Regex("(\\d{1,2}):(\\d{2})").find(lower)
      if (lower.contains("бүгін") || lower.contains("сегодня") || lower.contains("today")) {
        return if (clockMatch != null) {
          Calendar.getInstance(TimeZone.getTimeZone("GMT+05:00")).run {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, (clockMatch.groupValues[1].toIntOrNull() ?: 12).coerceIn(0, 23))
            set(Calendar.MINUTE, (clockMatch.groupValues[2].toIntOrNull() ?: 0).coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            timeInMillis
          }
        } else {
          nowMillis
        }
      }
      if (lower.contains("кеше") || lower.contains("вчера") || lower.contains("yesterday")) {
        return Calendar.getInstance(TimeZone.getTimeZone("GMT+05:00")).run {
          timeInMillis = nowMillis
          add(Calendar.DAY_OF_YEAR, -1)
          if (clockMatch != null) {
            set(Calendar.HOUR_OF_DAY, (clockMatch.groupValues[1].toIntOrNull() ?: 12).coerceIn(0, 23))
            set(Calendar.MINUTE, (clockMatch.groupValues[2].toIntOrNull() ?: 0).coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
          }
          timeInMillis
        }
      }
      Regex("(?:^|\\s)(\\d{1,3})\\s*(?:мин\\.?|min(?:utes?)?|m)(?:\\b|\\s|$|\\.)")
        .find(lower)
        ?.groupValues
        ?.getOrNull(1)
        ?.toLongOrNull()
        ?.let { mins -> return nowMillis - mins * 60_000L }
      Regex("(?:^|\\s)(\\d{1,3})\\s*(?:сағ\\.?|час(?:а|ов)?|ч\\.?|hrs?|hours?|h)(?:\\b|\\s|$|\\.)")
        .find(lower)
        ?.groupValues
        ?.getOrNull(1)
        ?.toLongOrNull()
        ?.let { hours -> return nowMillis - hours * 3_600_000L }
      Regex("(?:^|\\s)(\\d{1,3})\\s*(?:күн|дн\\.?|день|дня|дней|д\\.?|days?|d)(?:\\b|\\s|$|\\.)")
        .find(lower)
        ?.groupValues
        ?.getOrNull(1)
        ?.toLongOrNull()
        ?.let { days -> return nowMillis - days * 86_400_000L }
      Regex("(?:^|\\s)(\\d{1,2})\\s*(?:апта|нед\\.?|weeks?|wks?|w)(?:\\b|\\s|$|\\.)")
        .find(lower)
        ?.groupValues
        ?.getOrNull(1)
        ?.toLongOrNull()
        ?.let { weeks -> return nowMillis - weeks * 7L * 86_400_000L }

      val allMonths =
        listOf(
          "қаңтар" to 0, "январ" to 0, "jan" to 0,
          "ақпан" to 1, "феврал" to 1, "feb" to 1,
          "наурыз" to 2, "март" to 2, "mar" to 2,
          "сәуір" to 3, "апрел" to 3, "apr" to 3,
          "мамыр" to 4, "мая" to 4, "май" to 4, "may" to 4,
          "маусым" to 5, "июн" to 5, "jun" to 5,
          "шілде" to 6, "июл" to 6, "jul" to 6,
          "тамыз" to 7, "август" to 7, "aug" to 7,
          "қыркүйек" to 8, "сентябр" to 8, "sep" to 8,
          "қазан" to 9, "октябр" to 9, "oct" to 9,
          "қараша" to 10, "ноябр" to 10, "nov" to 10,
          "желтоқсан" to 11, "декабр" to 11, "dec" to 11,
        )

      fun resolveDayMonthYear(day: Int, month: Int, explicitYear: Int?): Long {
        val hour = clockMatch?.groupValues?.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 23) ?: 0
        val minute = clockMatch?.groupValues?.getOrNull(2)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
        val cal =
          Calendar.getInstance(TimeZone.getTimeZone("GMT+05:00")).apply {
            clear()
            set(explicitYear ?: currentYear, month, day.coerceIn(1, 31), hour, minute)
          }
        if (explicitYear == null && cal.timeInMillis > nowMillis + 7L * 86_400_000L) {
          cal.set(Calendar.YEAR, currentYear - 1)
        }
        return cal.timeInMillis
      }

      val dayWordMatch = Regex("(\\d{1,2})\\s+([\\p{L}]+)(?:[,\\s]+(\\d{4}))?").find(lower)
      if (dayWordMatch != null) {
        val day = dayWordMatch.groupValues[1].toIntOrNull()
        val word = dayWordMatch.groupValues[2]
        val month = allMonths.firstOrNull { (prefix, _) -> word.startsWith(prefix) }?.second
        val year = dayWordMatch.groupValues[3].toIntOrNull()
        if (day != null && month != null) {
          return resolveDayMonthYear(day, month, year)
        }
      }

      val wordDayMatch = Regex("([\\p{L}]+)\\s+(\\d{1,2})(?:[,\\s]+(\\d{4}))?").find(lower)
      if (wordDayMatch != null) {
        val word = wordDayMatch.groupValues[1]
        val day = wordDayMatch.groupValues[2].toIntOrNull()
        val month = allMonths.firstOrNull { (prefix, _) -> word.startsWith(prefix) }?.second
        val year = wordDayMatch.groupValues[3].toIntOrNull()
        if (day != null && month != null) {
          return resolveDayMonthYear(day, month, year)
        }
      }

      return 0L
    }

    fun effectivePublishedAtMillis(item: SchoolNewsItem): Long =
      item.publishedAtMillis.takeIf { it > 0L } ?: parseDateLabelToMillis(item.dateLabel)

    fun sortNewsByPublishedTime(items: List<SchoolNewsItem>): List<SchoolNewsItem> =
      items.sortedWith(
        compareByDescending<SchoolNewsItem> { effectivePublishedAtMillis(it) }
          .thenByDescending { it.isLiveFromWeb }
      )

    fun isDirectVideoStreamUrl(url: String?): Boolean {
      if (url.isNullOrBlank()) return false
      val lower = url.lowercase()
      if (extractYoutubeVideoId(lower) != null) return false
      return lower.contains(".mp4") ||
        lower.contains(".m3u8") ||
        lower.contains(".webm") ||
        lower.contains("fbcdn.net/v/") ||
        lower.contains("video.f")
    }

    fun deduplicateFacebookItems(items: List<SchoolNewsItem>): List<SchoolNewsItem> {
      if (items.isEmpty()) return emptyList()
      val byKey = LinkedHashMap<String, SchoolNewsItem>()
      for (item in items) {
        val urlKey = item.articleUrl.trim().trimEnd('/').lowercase()
        val isGenericPageUrl =
          urlKey.isBlank() ||
            urlKey.endsWith("/kuikenom") ||
            urlKey.endsWith("/kuikenmektep") ||
            urlKey == "https://www.facebook.com"
        val textKey =
          item.summary.kk
            .ifBlank { item.title.kk }
            .replace(Regex("\\s+"), " ")
            .trim()
            .lowercase()
            .take(72)
        val key =
          if (!isGenericPageUrl && (urlKey.contains("/posts/") || urlKey.contains("/permalink") || urlKey.contains("story_fbid") || urlKey.contains("/videos/") || urlKey.contains("/reel/") || urlKey.contains("pfbid"))) {
            "url:$urlKey"
          } else {
            "txt:$textKey"
          }
        val existing = byKey[key]
        if (existing == null) {
          byKey[key] = item
        } else {
          val replaceWithNew =
            (item.publishedAtMillis > 0L && existing.publishedAtMillis == 0L) ||
              (item.mediaUrls.size > existing.mediaUrls.size && item.publishedAtMillis >= existing.publishedAtMillis) ||
              (item.summary.kk.length > existing.summary.kk.length + 20 && existing.publishedAtMillis <= item.publishedAtMillis)
          if (replaceWithNew) {
            byKey[key] = item
          }
        }
      }
      // Also collapse near-duplicate text across different URLs (e.g. permalink vs story.php)
      val seenText = HashSet<String>()
      val finalList =
        sortNewsByPublishedTime(byKey.values.toList()).filter { item ->
          val txt =
            item.summary.kk
              .ifBlank { item.title.kk }
              .replace(Regex("\\s+"), " ")
              .trim()
              .lowercase()
              .take(72)
          txt.isBlank() || seenText.add(txt)
        }
      return finalList
    }

    fun mergeAppAndFacebookNews(
      customNews: List<SchoolNewsItem>?,
      facebookNews: List<SchoolNewsItem>,
    ): List<SchoolNewsItem> {
      val combined =
        if (customNews.isNullOrEmpty()) {
          facebookNews
        } else {
          val customIds = customNews.map { it.id }.toSet()
          val customPostUrls =
            customNews
              .mapNotNull { item ->
                item.articleUrl.trim().takeIf {
                  it.contains("/posts/") || it.contains("story_fbid")
                }
              }
              .toSet()
          val remainingFb =
            facebookNews.filterNot { fb ->
              fb.id in customIds || fb.articleUrl.trim() in customPostUrls
            }
          customNews + remainingFb
        }
      return sortNewsByPublishedTime(combined)
    }

    internal fun normalizeImageUrl(raw: String?): String? {
      if (raw.isNullOrBlank()) return null
      var cleaned =
        raw.trim()
          .trim('"', '\'')
          .replace("&amp;", "&")
          .replace("\\3a ", ":", ignoreCase = true)
          .replace("\\/", "/")
      if (cleaned.isBlank() || cleaned.startsWith("data:", ignoreCase = true)) return null
      if (cleaned.startsWith("//")) cleaned = "https:$cleaned"
      if (cleaned.startsWith("http://", ignoreCase = true)) {
        val lower = cleaned.lowercase()
        val keepHttp =
          lower.startsWith("http://127.0.0.1") ||
            lower.startsWith("http://localhost") ||
            lower.contains("://kuikenmektep.edu.kz") ||
            lower.contains("://mektep.edu.kz")
        if (!keepHttp) {
          cleaned = "https://" + cleaned.substring(7)
        }
      }
      return cleaned.takeIf { it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true) }
    }
  }

  private val _recentDiagnostics = Collections.synchronizedList(mutableListOf<String>())
  val recentDiagnostics: List<String>
    get() = synchronized(_recentDiagnostics) { _recentDiagnostics.toList() }

  private fun recordDiagnostic(diagnostics: MutableList<String>, entry: String) {
    diagnostics.add(entry)
    logSink(entry)
  }

  val schoolFacts =
    SchoolFacts(
      shortName = LocalizedText(kk = "Күйкен мектебі", ru = "Школа Куйкен"),
      fullName =
        LocalizedText(
          kk = "«Күйкен жалпы білім беретін мектеп» КММ",
          ru = "КГУ «Общеобразовательная школа Куйкен»",
        ),
      department =
        LocalizedText(
          kk = "Маңғыстау облысы білім басқармасының Бейнеу ауданы бойынша білім бөлімі",
          ru = "Отдел образования по Бейнеускому району Управления образования Мангистауской области",
        ),
      director = "Наурызбай Сымбат",
      address =
        LocalizedText(
          kk = "Маңғыстау облысы, Бейнеу ауданы, Бейнеу ауылы, Шағырлы көшесі, 1",
          ru = "Мангистауская область, Бейнеуский район, село Бейнеу, улица Шагырлы, 1",
        ),
      phoneDisplay = "+7 (729) 325-07-34",
      phoneDial = "+77293250734",
      email = "kuiken2010@mail.ru",
      instagramHandle = "@kuiken_2010",
      instagramUrl = "https://www.instagram.com/kuiken_2010/",
      websiteUrl = BASE_URL,
      studentCapacity = 900,
      floors = 3,
      totalAreaSqM = "8 312,3",
      landAreaHa = "6",
      geoUri = "geo:45.305234,55.169442?q=45.305234,55.169442(Күйкен+мектебі,+Шағырлы+1,+Бейнеу)",
    )

  val firstShiftPeriods: List<BellPeriod> =
    listOf(
      BellPeriod(1, 8, 0, 8, 40, SchoolShift.FIRST),
      BellPeriod(2, 8, 45, 9, 25, SchoolShift.FIRST),
      BellPeriod(3, 9, 35, 10, 15, SchoolShift.FIRST),
      BellPeriod(4, 10, 20, 11, 0, SchoolShift.FIRST),
      BellPeriod(5, 11, 10, 11, 50, SchoolShift.FIRST),
      BellPeriod(6, 11, 55, 12, 35, SchoolShift.FIRST),
      BellPeriod(7, 12, 40, 13, 20, SchoolShift.FIRST),
    )

  val secondShiftPeriods: List<BellPeriod> =
    listOf(
      BellPeriod(1, 13, 30, 14, 10, SchoolShift.SECOND),
      BellPeriod(2, 14, 15, 14, 55, SchoolShift.SECOND),
      BellPeriod(3, 15, 5, 15, 45, SchoolShift.SECOND),
      BellPeriod(4, 15, 50, 16, 30, SchoolShift.SECOND),
      BellPeriod(5, 16, 40, 17, 20, SchoolShift.SECOND),
      BellPeriod(6, 17, 25, 18, 5, SchoolShift.SECOND),
      BellPeriod(7, 18, 10, 18, 50, SchoolShift.SECOND),
    )

  val schoolLifeSections: List<SchoolLifeSection> =
    listOf(
      SchoolLifeSection(
        id = "clubs",
        category = SchoolLifeCategory.CLUBS,
        title = LocalizedText(kk = "Үйірмелер", ru = "Кружки и подготовка"),
        subtitle =
          LocalizedText(
            kk = "ҰБТ, Олимпиада, кесте, ОЖСБ және PISA",
            ru = "ЕНТ, Олимпиада, расписание, МОДО и PISA",
          ),
        description =
          LocalizedText(
            kk = "Мектепішілік үйірмелер мен дайындық бағыттарын қолданба ішінен таңдап ашыңыз.",
            ru = "Выберите нужное направление подготовки или расписание кружков прямо в приложении.",
          ),
        highlights =
          listOf(
            LocalizedText(kk = "ҰБТ дайындық тесттер", ru = "Подготовительные тесты ЕНТ"),
            LocalizedText(kk = "Олимпиадаға дайындық", ru = "Подготовка к олимпиадам"),
            LocalizedText(kk = "Үйірмелер кестесі", ru = "Расписание кружков"),
            LocalizedText(kk = "ОЖСБ және PISA", ru = "МОДО (ОЖСБ) и PISA"),
          ),
        portalUrl = BASE_URL,
      ),
      SchoolLifeSection(
        id = "canteen",
        category = SchoolLifeCategory.CANTEEN,
        title = LocalizedText(kk = "Мектеп асханасы", ru = "Школьная столовая"),
        subtitle =
          LocalizedText(
            kk = "Ыстық тамақ және ас мәзірі",
            ru = "Горячее питание и меню",
          ),
        description =
          LocalizedText(
            kk = "Оқушыларды сапалы, теңдестірілген ыстық тамақпен қамтамасыз ету тәртібі, бракераж комиссиясының бақылауы және күнделікті ас мәзірі.",
            ru = "Организация качественного сбалансированного горячего питания, контроль бракеражной комиссии и ежедневное меню.",
          ),
        highlights =
          listOf(
            LocalizedText(kk = "1–4 сынып оқушыларын тегін ыстық тамақпен қамту", ru = "Бесплатное горячее питание для учащихся 1–4 классов"),
            LocalizedText(kk = "Санитарлық талаптар мен ас мәзірінің ашықтығы", ru = "Соблюдение санитарных норм и открытое меню"),
            LocalizedText(kk = "Ата-аналар бақылауы және сапа мониторингі", ru = "Родительский контроль и мониторинг качества"),
          ),
        portalUrl = BASE_URL,
      ),
      SchoolLifeSection(
        id = "library",
        category = SchoolLifeCategory.LIBRARY,
        title = LocalizedText(kk = "Кітапхана", ru = "Школьная библиотека"),
        subtitle =
          LocalizedText(
            kk = "Оқулықтар қоры және оқу залы",
            ru = "Фонд учебников и читальный зал",
          ),
        description =
          LocalizedText(
            kk = "Оқушылар мен педагогтерді оқулықтармен, көркем әдебиетпен және электронды ресурстармен қамтамасыз ететін ақпараттық-білім орталығы.",
            ru = "Информационно-образовательный центр обеспечения учебниками, художественной литературой и электронными ресурсами.",
          ),
        highlights =
          listOf(
            LocalizedText(kk = "Барлық сыныптарға арналған оқулықтар қоры", ru = "Полный фонд учебников для всех классов"),
            LocalizedText(kk = "«Оқуға құштар мектеп» жобасы бойынша іс-шаралар", ru = "Мероприятия проекта «Читающая школа»"),
            LocalizedText(kk = "Оқу залы және анықтамалық басылымдар", ru = "Читальный зал и справочные издания"),
          ),
        portalUrl = BASE_URL,
      ),
      SchoolLifeSection(
        id = "achievements",
        category = SchoolLifeCategory.ACHIEVEMENTS,
        title = LocalizedText(kk = "Мектеп жетістіктері", ru = "Достижения школы"),
        subtitle =
          LocalizedText(
            kk = "Олимпиада, ҰБТ және байқау жеңімпаздары",
            ru = "Призёры олимпиад, ЕНТ и конкурсов",
          ),
        description =
          LocalizedText(
            kk = "«Күйкен жалпы білім беретін мектеп» оқушылары мен педагогтерінің аудандық, облыстық және республикалық деңгейдегі үздік нәтижелері мен марапаттары.",
            ru = "Высокие результаты и награды учеников и педагогов школы Куйкен на районных, областных и республиканских этапах.",
          ),
        highlights =
          listOf(
            LocalizedText(
              kk = "Жалпы білім беретін пәндер бойынша аудандық және облыстық олимпиада жүлдегерлері",
              ru = "Призёры районных и областных олимпиад по общеобразовательным предметам",
            ),
            LocalizedText(
              kk = "«Алтын белгі» және үздік аттестат иегерлері, ҰБТ-дағы жоғары балл көрсеткіштері",
              ru = "Обладатели «Алтын белгі», аттестатов особого образца и высоких баллов ЕНТ",
            ),
            LocalizedText(
              kk = "Ғылыми жобалар байқауы, робототехника және спорттық жарыс жеңімпаздары",
              ru = "Победители конкурсов научных проектов, робототехники и спортивных соревнований",
            ),
          ),
        portalUrl = BASE_URL,
      ),
      SchoolLifeSection(
        id = "admin",
        category = SchoolLifeCategory.ADMINISTRATION,
        title = LocalizedText(kk = "Мектеп әкімшілігі", ru = "Администрация школы"),
        subtitle =
          LocalizedText(
            kk = "Басшылық және директор блогы",
            ru = "Руководство и блог директора",
          ),
        description =
          LocalizedText(
            kk = "Мектеп директоры Наурызбай Сымбат, оқу-тәрбие ісі жөніндегі орынбасарлар, педагогикалық құрам және азаматтарды қабылдау кестесі.",
            ru = "Директор школы Наурызбай Сымбат, заместители по учебно-воспитательной работе, педколлектив и график приема.",
          ),
        highlights =
          listOf(
            LocalizedText(kk = "Директор блогы арқылы тікелей сұрақ жолдау", ru = "Обращения через блог директора на сайте"),
            LocalizedText(kk = "Педагогикалық ұжым және кафедралар туралы деректер", ru = "Сведения о педагогическом коллективе и кафедрах"),
            LocalizedText(kk = "Азаматтарды жеке қабылдау күндері", ru = "График личного приема граждан"),
          ),
        portalUrl = BASE_URL,
      ),
      SchoolLifeSection(
        id = "safety",
        category = SchoolLifeCategory.SAFETY,
        title = LocalizedText(kk = "Қауіпсіздік ережелері", ru = "Правила безопасности"),
        subtitle =
          LocalizedText(
            kk = "Мектеп ішіндегі және жолдағы қауіпсіздік",
            ru = "Безопасность в школе и на дороге",
          ),
        description =
          LocalizedText(
            kk = "Оқушылардың өмірі мен денсаулығын қорғауға арналған өрт, жол, су, электр және цифрлық қауіпсіздік жөніндегі нұсқаулықтар мен сенім телефондары.",
            ru = "Инструкции по пожарной, дорожной, водной, электробезопасности и цифровой гигиене, а также телефоны доверия.",
          ),
        highlights =
          listOf(
            LocalizedText(kk = "Өткізу режимі және бейнебақылау жүйесі", ru = "Пропускной режим и система видеонаблюдения"),
            LocalizedText(kk = "Жолда жүру ережелері мен буллингке қарсы профилактика", ru = "ПДД и профилактика буллинга"),
            LocalizedText(kk = "Төтенше жағдайлар кезіндегі эвакуация жоспары", ru = "План эвакуации при чрезвычайных ситуациях"),
          ),
        portalUrl = BASE_URL,
      ),
      SchoolLifeSection(
        id = "documents",
        category = SchoolLifeCategory.DOCUMENTS,
        title = LocalizedText(kk = "Нормативтік құжаттар", ru = "Нормативные документы"),
        subtitle =
          LocalizedText(
            kk = "Жарғы, аттестаттау, жоспарлар мен есептер",
            ru = "Устав, аттестация, планы работы и отчеты",
          ),
        description =
          LocalizedText(
            kk = "Мектеп жарғысы, мемлекеттік аттестаттау материалдары, жылдық жұмыс жоспары, ішкі тәртіп ережелері және қаржылық есептілік бөлімі.",
            ru = "Устав школы, материалы государственной аттестации, годовые планы, правила внутреннего распорядка и отчетность.",
          ),
        highlights =
          listOf(
            LocalizedText(kk = "Мемлекеттік қызметтер және 1-сыныпқа қабылдау", ru = "Государственные услуги и прием в 1 класс"),
            LocalizedText(kk = "Өзін-өзі бағалау және аттестаттау құжаттары", ru = "Материалы самооценки и аттестации"),
            LocalizedText(kk = "Ішкі тәртіп және мектеп формасы талаптары", ru = "Внутренний распорядок и требования к школьной форме"),
          ),
        portalUrl = BASE_URL,
      ),
    )

  val portalQuickLinks: List<PortalQuickLink> =
    listOf(
      PortalQuickLink(
        id = "mektep_portal",
        title = LocalizedText(kk = "mektep.edu.kz", ru = "mektep.edu.kz"),
        subtitle = LocalizedText(kk = "Электрондық мектеп порталы", ru = "Портал электронной школы"),
        url = PORTAL_URL,
      ),
      PortalQuickLink(
        id = "facebook_page",
        title = LocalizedText(kk = "Facebook • Күйкен", ru = "Facebook • Куйкен"),
        subtitle = LocalizedText(kk = "Мектептің Facebook парақшасы", ru = "Страница школы в Facebook"),
        url = defaultFacebookUrl(),
      ),
      PortalQuickLink(
        id = "home",
        title = LocalizedText(kk = "kuikenmektep.edu.kz", ru = "kuikenmektep.edu.kz"),
        subtitle = LocalizedText(kk = "Мектептің ресми сайты", ru = "Официальный сайт школы"),
        url = BASE_URL,
      ),
      PortalQuickLink(
        id = "kk_version",
        title = LocalizedText(kk = "Қазақша нұсқа", ru = "Казахская версия"),
        subtitle = LocalizedText(kk = "Сайттың мемлекеттік тілдегі нұсқасы", ru = "Версия сайта на казахском языке"),
        url = "${BASE_URL}kk/",
      ),
      PortalQuickLink(
        id = "ru_version",
        title = LocalizedText(kk = "Орысша нұсқа", ru = "Русская версия"),
        subtitle = LocalizedText(kk = "Сайттың орыс тіліндегі нұсқасы", ru = "Версия сайта на русском языке"),
        url = "${BASE_URL}ru/",
      ),
    )

  val baselineNews: List<SchoolNewsItem> by lazy {
    listOf(
      SchoolNewsItem(
        id = "fb_baseline_1",
        title =
          LocalizedText(
            kk = "«Күйкен жалпы білім беретін мектеп» ресми Facebook арнасы",
            ru = "Официальная лента школы Куйкен из Facebook",
          ),
        dateLabel = "29.11.2026",
        category = LocalizedText(kk = "Facebook", ru = "Facebook"),
        summary =
          LocalizedText(
            kk = "Мектептегі соңғы іс-шаралар, фотоесептер мен бейнежазбалар осы бөлімде тікелей көрсетіледі.",
            ru = "Свежие новости, фотоотчеты и видео школы отображаются прямо внутри этого раздела.",
          ),
        imageUrl = null,
        articleUrl = defaultFacebookUrl(),
        isLiveFromWeb = false,
        publishedAtMillis = parseDateLabelToMillis("29.11.2026 • 10:00"),
      ),
      SchoolNewsItem(
        id = "fb_baseline_2",
        title =
          LocalizedText(
            kk = "2026–2027 оқу жылы: 1 және 2 ауысым қоңырау кестесі",
            ru = "2026–2027 учебный год: расписание звонков 1 и 2 смены",
          ),
        dateLabel = "27.11.2026",
        category = LocalizedText(kk = "Оқу үдерісі", ru = "Учебный процесс"),
        summary =
          LocalizedText(
            kk = "1–2 ауысым сыныптарына арналған сабақ уақыты (40 минут), пән мұғалімдерінің кестесі мен кабинет нөмірлері «Кесте» және «Мектеп» бөлімдерінде жаңартылды.",
            ru = "Актуальное расписание уроков (40 минут), учителей и кабинетов для 1 и 2 смены обновлено во вкладках «Звонки» и «Школа».",
          ),
        imageUrl = null,
        articleUrl = BASE_URL,
        isLiveFromWeb = false,
        publishedAtMillis = parseDateLabelToMillis("27.11.2026 • 09:00"),
      ),
      SchoolNewsItem(
        id = "fb_baseline_3",
        title =
          LocalizedText(
            kk = "Оқушылар мен ата-аналар назарына: үйірмелер мен кітапхана",
            ru = "Вниманию учеников и родителей: кружки и библиотека",
          ),
        dateLabel = "25.11.2026",
        category = LocalizedText(kk = "Мектеп өмірі", ru = "Школьная жизнь"),
        summary =
          LocalizedText(
            kk = "Оқушыларды ыстық тамақпен қамту, спорт секциялары, «Оқуға құштар мектеп» жобасы және мектеп үйірмелері кестесі бойынша ақпарат.",
            ru = "Информация по горячему питанию, спортивным секциям, проекту «Читающая школа» и работе школьных кружков.",
          ),
        imageUrl = null,
        articleUrl = BASE_URL,
        isLiveFromWeb = false,
        publishedAtMillis = parseDateLabelToMillis("25.11.2026 • 12:00"),
      ),
      SchoolNewsItem(
        id = "fb_baseline_4",
        title =
          LocalizedText(
            kk = "Электрондық мектеп порталы — mektep.edu.kz",
            ru = "Портал электронной школы — mektep.edu.kz",
          ),
        dateLabel = "22.11.2026",
        category = LocalizedText(kk = "Портал", ru = "Портал"),
        summary =
          LocalizedText(
            kk = "Ата-аналар мен мұғалімдер үшін электрондық журнал, сабақ кестесі және ресми хабарландырулар «Портал» бөлімінде қолжетімді.",
            ru = "Электронный журнал, расписание занятий и официальные объявления для родителей и педагогов доступны в разделе «Портал».",
          ),
        imageUrl = null,
        articleUrl = PORTAL_URL,
        isLiveFromWeb = false,
        publishedAtMillis = parseDateLabelToMillis("22.11.2026 • 09:00"),
      ),
      SchoolNewsItem(
        id = "fb_baseline_5",
        title =
          LocalizedText(
            kk = "Аудандық пән олимпиадасы: Күйкен мектебінің оқушылары жүлделі орындарға ие болды",
            ru = "Районная предметная олимпиада: ученики школы Куйкен заняли призовые места",
          ),
        dateLabel = "20.11.2026",
        category = LocalizedText(kk = "Олимпиада", ru = "Олимпиада"),
        summary =
          LocalizedText(
            kk = "Математика, физика, информатика және қазақ тілі пәндері бойынша аудандық кезеңде жоғары нәтиже көрсеткен оқушылар облыстық кезеңге жолдама алды.",
            ru = "Победители районного этапа по математике, физике, информатике и казахскому языку получили путёвки на областную олимпиаду.",
          ),
        imageUrl = null,
        articleUrl = BASE_URL,
        isLiveFromWeb = false,
        publishedAtMillis = parseDateLabelToMillis("20.11.2026 • 15:30"),
      ),
      SchoolNewsItem(
        id = "fb_baseline_6",
        title =
          LocalizedText(
            kk = "«Оқуға құштар мектеп» жобасы аясында кітап оқу марафоны басталды",
            ru = "В рамках проекта «Читающая школа» стартовал читательский марафон",
          ),
        dateLabel = "18.11.2026",
        category = LocalizedText(kk = "Кітапхана", ru = "Библиотека"),
        summary =
          LocalizedText(
            kk = "5–11 сынып оқушылары көркем әдебиет пен ғылыми-танымдық кітаптарды оқып, сыныпаралық талқылау өткізуде. Кітаптар топтамасын «Мектеп → Кітапхана» бөлімінен көруге болады.",
            ru = "Ученики 5–11 классов читают художественную и научную литературу и проводят классные обсуждения. Подборка доступна в разделе «Школа → Библиотека».",
          ),
        imageUrl = null,
        articleUrl = BASE_URL,
        isLiveFromWeb = false,
        publishedAtMillis = parseDateLabelToMillis("18.11.2026 • 11:15"),
      ),
      SchoolNewsItem(
        id = "fb_baseline_7",
        title =
          LocalizedText(
            kk = "11-сынып түлектеріне арналған ҰБТ-ға дайындық байқау тестілеуі өтті",
            ru = "Для выпускников 11 классов прошло пробное тестирование подготовки к ЕНТ",
          ),
        dateLabel = "15.11.2026",
        category = LocalizedText(kk = "ҰБТ", ru = "ЕНТ"),
        summary =
          LocalizedText(
            kk = "Бейіндік және негізгі пәндер бойынша талдау жасалып, қосымша ішіндегі «ҰБТ дайындық» бөліміне жаңа жаттығу нұсқалары енгізілді.",
            ru = "Проведён анализ результатов по профильным и основным предметам, в раздел «Подготовка к ЕНТ» добавлены новые тренировочные варианты.",
          ),
        imageUrl = null,
        articleUrl = PORTAL_URL,
        isLiveFromWeb = false,
        publishedAtMillis = parseDateLabelToMillis("15.11.2026 • 14:00"),
      ),
      SchoolNewsItem(
        id = "fb_baseline_8",
        title =
          LocalizedText(
            kk = "Мектептің волейбол және футзал командалары аудандық турнирде жеңіске жетті",
            ru = "Школьные команды по волейболу и футзалу победили на районном турнире",
          ),
        dateLabel = "12.11.2026",
        category = LocalizedText(kk = "Спорт", ru = "Спорт"),
        summary =
          LocalizedText(
            kk = "Дене шынықтыру пәні мұғалімдерінің жетекшілігімен жаттыққан мектеп құрамалары Бейнеу аудандық спартакиадасында жүлделі бірінші орын алды.",
            ru = "Сборные команды школы под руководством учителей физкультуры заняли первое место на районной спартакиаде Бейнеуского района.",
          ),
        imageUrl = null,
        articleUrl = defaultFacebookUrl(),
        isLiveFromWeb = false,
        publishedAtMillis = parseDateLabelToMillis("12.11.2026 • 16:45"),
      ),
      SchoolNewsItem(
        id = "fb_baseline_9",
        title =
          LocalizedText(
            kk = "Жас информатиктер: «Робототехника және Python» апталығының қорытындысы",
            ru = "Юные информатики: итоги недели «Робототехника и Python»",
          ),
        dateLabel = "09.11.2026",
        category = LocalizedText(kk = "Іс-шара", ru = "Мероприятие"),
        summary =
          LocalizedText(
            kk = "Оқушылар өздері құрастырған автоматтандырылған макеттер мен веб-қосымша жобаларын қорғап, арнайы сертификаттармен марапатталды.",
            ru = "Школьники представили собранные робототехнические модели и учебные проекты и получили именные сертификаты.",
          ),
        imageUrl = null,
        articleUrl = BASE_URL,
        isLiveFromWeb = false,
        publishedAtMillis = parseDateLabelToMillis("09.11.2026 • 13:20"),
      ),
      SchoolNewsItem(
        id = "fb_baseline_10",
        title =
          LocalizedText(
            kk = "Жалпы мектепішілік ата-аналар жиналысы: І тоқсан қорытындысы",
            ru = "Общешкольное родительское собрание: итоги I четверти",
          ),
        dateLabel = "05.11.2026",
        category = LocalizedText(kk = "Хабарландыру", ru = "Объявление"),
        summary =
          LocalizedText(
            kk = "І оқу тоқсанының білім сапасы, сабаққа қатысу тәртібі, мектеп формасы және жол қауіпсіздігі мәселелері қарастырылды.",
            ru = "Рассмотрены показатели качества знаний за I четверть, посещаемость, соблюдение школьной формы и правила безопасности.",
          ),
        imageUrl = null,
        articleUrl = BASE_URL,
        isLiveFromWeb = false,
        publishedAtMillis = parseDateLabelToMillis("05.11.2026 • 10:30"),
      ),
      SchoolNewsItem(
        id = "fb_baseline_11",
        title =
          LocalizedText(
            kk = "«Абай оқулары» көркемсөз шеберлерінің байқауы өткізілді",
            ru = "Проведён школьный конкурс чтецов «Абайские чтения»",
          ),
        dateLabel = "02.11.2026",
        category = LocalizedText(kk = "Мәдениет", ru = "Культура"),
        summary =
          LocalizedText(
            kk = "Қазақ әдебиеті бірлестігі ұйымдастырған әдеби кеште оқушылар Абай Құнанбайұлының өлеңдері мен қара сөздерін жатқа оқыды.",
            ru = "На литературном вечере учащиеся выразительно прочитали стихотворения и слова назидания Абая Кунанбаева.",
          ),
        imageUrl = null,
        articleUrl = defaultFacebookUrl(),
        isLiveFromWeb = false,
        publishedAtMillis = parseDateLabelToMillis("02.11.2026 • 11:00"),
      ),
      SchoolNewsItem(
        id = "fb_baseline_12",
        title =
          LocalizedText(
            kk = "Цифрлық қауіпсіздік және буллингке қарсы тәрбие сағаттары",
            ru = "Классные часы по цифровой безопасности и профилактике буллинга",
          ),
        dateLabel = "29.10.2026",
        category = LocalizedText(kk = "Қауіпсіздік", ru = "Безопасность"),
        summary =
          LocalizedText(
            kk = "Мектеп психологтары мен сынып жетекшілері 5–11 сыныптарда интернеттегі қауіпсіздік және сенім телефондары туралы тренинг өткізді.",
            ru = "Школьные психологи и классные руководители провели тренинги по кибербезопасности и работе телефонов доверия.",
          ),
        imageUrl = null,
        articleUrl = BASE_URL,
        isLiveFromWeb = false,
        publishedAtMillis = parseDateLabelToMillis("29.10.2026 • 09:45"),
      ),
      SchoolNewsItem(
        id = "fb_baseline_13",
        title =
          LocalizedText(
            kk = "Республика күніне орай салтанатты мерекелік жиын өтті",
            ru = "Состоялась торжественная линейка ко Дню Республики",
          ),
        dateLabel = "24.10.2026",
        category = LocalizedText(kk = "Мереке", ru = "Праздник"),
        summary =
          LocalizedText(
            kk = "Мектеп ұжымы мен оқушылары «Қыран елім — Қазақстаным» атты патриоттық концерт пен сурет көрмесін ұйымдастырды.",
            ru = "Коллектив и ученики школы организовали праздничный концерт и тематическую выставку рисунков.",
          ),
        imageUrl = null,
        articleUrl = defaultFacebookUrl(),
        isLiveFromWeb = false,
        publishedAtMillis = parseDateLabelToMillis("24.10.2026 • 10:00"),
      ),
      SchoolNewsItem(
        id = "fb_baseline_14",
        title =
          LocalizedText(
            kk = "ОЖСБ және PISA дайындық тапсырмалары жаңартылды",
            ru = "Обновлены задания для подготовки к МОДО и PISA",
          ),
        dateLabel = "20.10.2026",
        category = LocalizedText(kk = "Білім сапасы", ru = "Качество знаний"),
        summary =
          LocalizedText(
            kk = "4 және 9-сынып оқушылары үшін математикалық, оқу және жаратылыстану сауаттылығы бойынша жаңа тапсырмалар жинағы қолжетімді.",
            ru = "Для учеников 4 и 9 классов обновлены сборники заданий по математической, читательской и естественнонаучной грамотности.",
          ),
        imageUrl = null,
        articleUrl = BASE_URL,
        isLiveFromWeb = false,
        publishedAtMillis = parseDateLabelToMillis("20.10.2026 • 12:10"),
      ),
      SchoolNewsItem(
        id = "fb_baseline_15",
        title =
          LocalizedText(
            kk = "Мектеп асханасында дәрумендік теңгерімді мәзір бақылауы өтті",
            ru = "Проведён контроль сбалансированного меню в школьной столовой",
          ),
        dateLabel = "16.10.2026",
        category = LocalizedText(kk = "Асхана", ru = "Столовая"),
        summary =
          LocalizedText(
            kk = "Ата-аналар комитеті мен мектеп медбикесі 1–4 сынып оқушыларына берілетін тегін ыстық тамақтың сапасын тексерді.",
            ru = "Родительский комитет и медсестра школы проверили качество бесплатного горячего питания для учащихся 1–4 классов.",
          ),
        imageUrl = null,
        articleUrl = BASE_URL,
        isLiveFromWeb = false,
        publishedAtMillis = parseDateLabelToMillis("16.10.2026 • 11:40"),
      ),
      SchoolNewsItem(
        id = "fb_baseline_16",
        title =
          LocalizedText(
            kk = "«Жас сарбаз» әскери-патриоттық клубының ашық жаттығуы",
            ru = "Открытая тренировка военно-патриотического клуба «Жас сарбаз»",
          ),
        dateLabel = "12.10.2026",
        category = LocalizedText(kk = "Үйірмелер", ru = "Кружки"),
        summary =
          LocalizedText(
            kk = "Жоғары сынып оқушылары саптық дайындық пен алғашқы медициналық көмек көрсету дағдыларынан көрсетілім жасады.",
            ru = "Старшеклассники продемонстрировали навыки строевой подготовки и оказания первой медицинской помощи.",
          ),
        imageUrl = null,
        articleUrl = defaultFacebookUrl(),
        isLiveFromWeb = false,
        publishedAtMillis = parseDateLabelToMillis("12.10.2026 • 15:00"),
      ),
      SchoolNewsItem(
        id = "fb_baseline_17",
        title =
          LocalizedText(
            kk = "Мұғалімдер күні: ұстаздарға арналған мерекелік құттықтау",
            ru = "День учителя: праздничное поздравление педагогов",
          ),
        dateLabel = "05.10.2026",
        category = LocalizedText(kk = "Мереке", ru = "Праздник"),
        summary =
          LocalizedText(
            kk = "«Ұстаз — ұлы есім» атты дублёр күні мен мерекелік концертте үздік педагогтар алғыс хаттармен марапатталды.",
            ru = "В рамках дня самоуправления и праздничного концерта лучшие педагоги школы отмечены почётными грамотами.",
          ),
        imageUrl = null,
        articleUrl = defaultFacebookUrl(),
        isLiveFromWeb = false,
        publishedAtMillis = parseDateLabelToMillis("05.10.2026 • 10:15"),
      ),
      SchoolNewsItem(
        id = "fb_baseline_18",
        title =
          LocalizedText(
            kk = "Шахмат және тоғызқұмалақ үйірмелеріне жаңа қабылдау ашылды",
            ru = "Открыт набор в кружки шахмат и тогызкумалак",
          ),
        dateLabel = "01.10.2026",
        category = LocalizedText(kk = "Үйірмелер", ru = "Кружки"),
        summary =
          LocalizedText(
            kk = "Барлық ниет білдірген 2–10 сынып оқушылары дүйсенбі, сәрсенбі және жұма күндері өтетін тегін үйірмелерге жазыла алады.",
            ru = "Желающие ученики 2–10 классов могут записаться на бесплатные занятия по понедельникам, средам и пятницам.",
          ),
        imageUrl = null,
        articleUrl = BASE_URL,
        isLiveFromWeb = false,
        publishedAtMillis = parseDateLabelToMillis("01.10.2026 • 14:30"),
      ),
      SchoolNewsItem(
        id = "fb_baseline_19",
        title =
          LocalizedText(
            kk = "«Алтын күз» мектеп жәрмеңкесі және эко-акция өтті",
            ru = "Состоялась школьная ярмарка «Золотая осень» и эко-акция",
          ),
        dateLabel = "26.09.2026",
        category = LocalizedText(kk = "Мектеп өмірі", ru = "Школьная жизнь"),
        summary =
          LocalizedText(
            kk = "Сыныптар мектеп ауласын көгалдандыруға қатысып, шығармашылық көрме ұйымдастырды.",
            ru = "Классы приняли участие в озеленении школьного двора и организовали творческую выставку.",
          ),
        imageUrl = null,
        articleUrl = defaultFacebookUrl(),
        isLiveFromWeb = false,
        publishedAtMillis = parseDateLabelToMillis("26.09.2026 • 11:00"),
      ),
      SchoolNewsItem(
        id = "fb_baseline_20",
        title =
          LocalizedText(
            kk = "Тілдер мерекесі: «Үш тілді меңгеру — заман талабы» апталығы",
            ru = "День языков: неделя «Знание трёх языков — требование времени»",
          ),
        dateLabel = "21.09.2026",
        category = LocalizedText(kk = "Іс-шара", ru = "Мероприятие"),
        summary =
          LocalizedText(
            kk = "Қазақ, орыс және ағылшын тілдерінде ашық сабақтар, дебаттар және аударма сайыстары өткізілді.",
            ru = "Прошли открытые уроки, дебаты и конкурсы переводов на казахском, русском и английском языках.",
          ),
        imageUrl = null,
        articleUrl = BASE_URL,
        isLiveFromWeb = false,
        publishedAtMillis = parseDateLabelToMillis("21.09.2026 • 10:00"),
      ),
      SchoolNewsItem(
        id = "fb_baseline_21",
        title =
          LocalizedText(
            kk = "«Абайлаңыз, балалар!» жол қозғалысы қауіпсіздігі онкүндігі",
            ru = "Декада безопасности дорожного движения «Внимание, дети!»",
          ),
        dateLabel = "15.09.2026",
        category = LocalizedText(kk = "Қауіпсіздік", ru = "Безопасность"),
        summary =
          LocalizedText(
            kk = "Бастауыш сынып оқушыларына жаяу жүргіншілер өткелінен өту ережелері мен жол белгілері түсіндірілді.",
            ru = "Ученикам начальных классов напомнили правила перехода дороги и значения дорожных знаков.",
          ),
        imageUrl = null,
        articleUrl = BASE_URL,
        isLiveFromWeb = false,
        publishedAtMillis = parseDateLabelToMillis("15.09.2026 • 09:30"),
      ),
      SchoolNewsItem(
        id = "fb_baseline_22",
        title =
          LocalizedText(
            kk = "Жаратылыстану-математика бағытындағы дарынды оқушылар форумы",
            ru = "Форум одарённых учащихся естественно-математического направления",
          ),
        dateLabel = "10.09.2026",
        category = LocalizedText(kk = "Ғылым", ru = "Наука"),
        summary =
          LocalizedText(
            kk = "Химия, биология және физика кабинеттерінде тәжірибелік шеберлік сағаттары өткізілді.",
            ru = "В кабинетах химии, биологии и физики проведены практические мастер-классы.",
          ),
        imageUrl = null,
        articleUrl = BASE_URL,
        isLiveFromWeb = false,
        publishedAtMillis = parseDateLabelToMillis("10.09.2026 • 13:00"),
      ),
      SchoolNewsItem(
        id = "fb_baseline_23",
        title =
          LocalizedText(
            kk = "Отбасы күніне орай «Толағай» отбасылық спорттық сайысы өтті",
            ru = "Ко Дню семьи прошёл спортивный конкурс «Толагай»",
          ),
        dateLabel = "06.09.2026",
        category = LocalizedText(kk = "Спорт", ru = "Спорт"),
        summary =
          LocalizedText(
            kk = "Ата-аналар мен балалар бірігіп эстафеталық жарыстарға қатысып, көңілді демалыс өткізді.",
            ru = "Родители вместе с детьми приняли участие в весёлых семейных спортивных эстафетах.",
          ),
        imageUrl = null,
        articleUrl = defaultFacebookUrl(),
        isLiveFromWeb = false,
        publishedAtMillis = parseDateLabelToMillis("06.09.2026 • 11:00"),
      ),
      SchoolNewsItem(
        id = "fb_baseline_24",
        title =
          LocalizedText(
            kk = "1 қыркүйек — Білім күні: жаңа оқу жылы құтты болсын!",
            ru = "1 сентября — День знаний: поздравляем с новым учебным годом!",
          ),
        dateLabel = "01.09.2026",
        category = LocalizedText(kk = "Мереке", ru = "Праздник"),
        summary =
          LocalizedText(
            kk = "«Күйкен жалпы білім беретін мектеп» КММ-де 1-сынып бүлдіршіндері мен барлық оқушылар үшін алғашқы қоңырау салтанаты өтті.",
            ru = "В КГУ «Общеобразовательная школа Куйкен» прошла торжественная линейка первого звонка для первоклассников и всех учеников.",
          ),
        imageUrl = null,
        articleUrl = BASE_URL,
        isLiveFromWeb = false,
        publishedAtMillis = parseDateLabelToMillis("01.09.2026 • 09:00"),
      ),
    )
  }

  suspend fun fetchSchoolSiteNewsItems(language: AppLanguage): List<SchoolNewsItem> =
    withContext(Dispatchers.IO) {
      val acceptLang = if (language == AppLanguage.KK) "kk-KZ,kk,ru;q=0.8" else "ru-RU,ru,kk;q=0.8"
      val mobileUa =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
      val diag = Collections.synchronizedList(mutableListOf<String>())
      runCatching {
        fetchSchoolSiteNews(
          language = language,
          siteBase = BASE_URL,
          customRssOverride = null,
          mobileUa = mobileUa,
          acceptLang = acceptLang,
          diagnostics = diag,
        ).items
      }.getOrDefault(emptyList())
    }

  suspend fun fetchPortalNews(language: AppLanguage): NewsFetchResult = fetchFacebookNews(language)

  internal fun candidateRssUrls(
    language: AppLanguage,
    baseUrl: String = BASE_URL,
    customRssUrl: String = resolvedCustomRssUrl(),
  ): List<String> {
    val cleanBase = baseUrl.trimEnd('/')
    val langSlug = if (language == AppLanguage.KK) "kk" else "ru"
    return buildList {
      if (customRssUrl.isNotBlank()) add(customRssUrl)
      add("$cleanBase/$langSlug/feed/")
      add("$cleanBase/feed/")
      add("$cleanBase/rss.xml")
      add("$cleanBase/index.php?format=feed&type=rss")
    }.distinct()
  }

  internal fun parseFacebookGraphError(jsonText: String): String? {
    val root = runCatching { JsonMiniParser(jsonText).parseObject() }.getOrNull() ?: return null
    val errObj = root["error"] as? Map<*, *> ?: return null
    val code = errObj["code"]?.toString().orEmpty()
    val subcode = errObj["error_subcode"]?.toString().orEmpty()
    val type = (errObj["type"] as? String).orEmpty()
    val msg = (errObj["message"] as? String).orEmpty()
    return buildString {
      if (type.isNotBlank()) append(type)
      if (code.isNotBlank()) append(" code=$code")
      if (subcode.isNotBlank()) append("/$subcode")
      if (msg.isNotBlank()) append(": $msg")
    }.trim().takeIf { it.isNotBlank() }
  }

  private data class SubFetchResult(
    val items: List<SchoolNewsItem>,
    val sourceName: String?,
  )

  suspend fun fetchFacebookNews(
    language: AppLanguage,
    pageIdOverride: String? = null,
    graphBaseOverride: String? = null,
    siteBaseOverride: String? = null,
    customRssOverride: String? = null,
    skipPublicFacebook: Boolean = false,
    graphTokenOverride: String? = null,
    webFallbackFetcher: (suspend (pageId: String, diagnostics: MutableList<String>) -> List<SchoolNewsItem>)? = null,
  ): NewsFetchResult =
    withContext(Dispatchers.IO) {
      val normalizedOverride =
        pageIdOverride?.let { extractFacebookPageSlug(it).ifBlank { it.trim() } }?.takeIf { it.isNotBlank() }
      val candidatePageIds =
        if (normalizedOverride != null) {
          if (graphBaseOverride == null &&
            (normalizedOverride == "kuikenmektep" || normalizedOverride == "965467713317070")
          ) {
            listOf(DEFAULT_FACEBOOK_PAGE_ID, normalizedOverride).distinct()
          } else {
            listOf(normalizedOverride)
          }
        } else {
          listOfNotNull(
            resolvedFacebookPageId(),
            DEFAULT_FACEBOOK_PAGE_ID,
            BuildConfig.FACEBOOK_PAGE_ID.trim().takeIf {
              it.isNotBlank() && it != "kuikenmektep" && it != "MY_FACEBOOK_PAGE_ID"
            },
          ).distinct()
        }
      val pageId = candidatePageIds.first()
      val graphBase = graphBaseOverride?.trimEnd('/') ?: GRAPH_API_BASE
      val siteBase = siteBaseOverride?.let { "${it.trimEnd('/')}/" } ?: BASE_URL
      val fbPageUrl = "https://www.facebook.com/$pageId/"
      val diagnostics = Collections.synchronizedList(mutableListOf<String>())
      val acceptLang = if (language == AppLanguage.KK) "kk-KZ,kk,ru;q=0.8" else "ru-RU,ru,kk;q=0.8"
      val mobileUa =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
      val desktopUa =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

      fun commitResult(result: NewsFetchResult): NewsFetchResult {
        val snapshot = synchronized(diagnostics) { diagnostics.toList() }
        synchronized(_recentDiagnostics) {
          _recentDiagnostics.clear()
          _recentDiagnostics.addAll(snapshot)
        }
        return result.copy(diagnostics = snapshot)
      }

      // 1. Primary: Facebook Graph API when FACEBOOK_ACCESS_TOKEN is configured
      val effectiveToken =
        graphTokenOverride?.trim()?.takeIf { it.isNotBlank() }
          ?: if (hasFacebookAccessToken()) BuildConfig.FACEBOOK_ACCESS_TOKEN.trim() else ""
      if (effectiveToken.isNotBlank()) {
        val encodedToken = URLEncoder.encode(effectiveToken, "UTF-8")
        val graphEdges =
          if (graphBaseOverride != null) listOf("posts", "feed")
          else listOf("posts", "feed", "published_posts")
        val fieldSets =
          listOf(
            "id,message,story,created_time,permalink_url,full_picture,attachments{media,media_type,type,url,subattachments{media,media_type,type,url}}",
            "id,message,story,created_time,permalink_url,full_picture",
          )

        for (candidateId in candidatePageIds) {
          val encodedId = URLEncoder.encode(candidateId, "UTF-8")
          val candidateUrl = "https://www.facebook.com/$candidateId/"
          for (edge in graphEdges) {
            for (rawFields in fieldSets) {
              var retryMinimal = false
              try {
                val fieldsParam = URLEncoder.encode(rawFields, "UTF-8")
                val graphUrl =
                  "$graphBase/$encodedId/$edge?fields=$fieldsParam&limit=25&access_token=$encodedToken"
                val request =
                  Request.Builder()
                    .url(graphUrl)
                    .cacheControl(CacheControl.FORCE_NETWORK)
                    .header("Cache-Control", "no-cache, no-store, max-age=0")
                    .get()
                    .build()
                httpClient.newCall(request).execute().use { response ->
                  val body = response.body?.string().orEmpty()
                  if (response.isSuccessful && body.isNotBlank()) {
                    val graphPage = parseFacebookGraphPage(body, candidateUrl)
                    if (graphPage.items.isNotEmpty()) {
                      val sorted = sortNewsByPublishedTime(graphPage.items)
                      recordDiagnostic(
                        diagnostics,
                        "GraphAPI $candidateId/$edge: HTTP ${response.code} (${sorted.size} posts)",
                      )
                      return@withContext commitResult(
                        NewsFetchResult(
                          items = sorted,
                          isLiveConnected = true,
                          pageId = candidateId,
                          sourceName = "Facebook Graph API",
                          isFacebookLive = true,
                          nextPageUrl = graphPage.nextPageUrl,
                        )
                      )
                    } else {
                      val errDetail = parseFacebookGraphError(body) ?: "empty data array"
                      recordDiagnostic(
                        diagnostics,
                        "GraphAPI $candidateId/$edge: HTTP ${response.code} -> $errDetail",
                      )
                    }
                  } else {
                    val errDetail =
                      parseFacebookGraphError(body) ?: response.message.ifBlank { "HTTP ${response.code}" }
                    recordDiagnostic(
                      diagnostics,
                      "GraphAPI $candidateId/$edge: HTTP ${response.code} ($errDetail)",
                    )
                    if ((response.code == 400 || response.code == 403) && rawFields == fieldSets.first()) {
                      retryMinimal = true
                    }
                  }
                }
              } catch (e: Exception) {
                recordDiagnostic(
                  diagnostics,
                  "GraphAPI $candidateId/$edge: ${e.javaClass.simpleName}: ${e.message}",
                )
              }
              if (!retryMinimal) break
            }
          }
        }

        // If the configured token is a Page Access Token whose /me belongs to a Page, try /me/posts
        if (graphBaseOverride == null) {
          try {
            val meReq =
              Request.Builder()
                .url("$graphBase/me?fields=id,name,username,category,link&access_token=$encodedToken")
                .cacheControl(CacheControl.FORCE_NETWORK)
                .get()
                .build()
            val isPageToken =
              httpClient.newCall(meReq).execute().use { meResp ->
                val meBody = meResp.body?.string().orEmpty()
                val meJson = runCatching { JsonMiniParser(meBody).parseObject() }.getOrNull()
                meResp.isSuccessful &&
                  meJson != null &&
                  (meJson["category"] != null ||
                    (meJson["username"] as? String).equals(pageId, ignoreCase = true) ||
                    ((meJson["link"] as? String)?.contains(pageId, ignoreCase = true) == true))
              }
            if (isPageToken) {
              for (edge in listOf("posts", "feed")) {
                val fieldsParam = URLEncoder.encode(fieldSets.last(), "UTF-8")
                val mePostsUrl =
                  "$graphBase/me/$edge?fields=$fieldsParam&limit=25&access_token=$encodedToken"
                httpClient.newCall(
                  Request.Builder().url(mePostsUrl).cacheControl(CacheControl.FORCE_NETWORK).get().build()
                ).execute().use { resp ->
                  val body = resp.body?.string().orEmpty()
                  val graphPage =
                    if (resp.isSuccessful) parseFacebookGraphPage(body, fbPageUrl)
                    else GraphPageParseResult(emptyList(), null)
                  if (graphPage.items.isNotEmpty()) {
                    val sorted = sortNewsByPublishedTime(graphPage.items)
                    recordDiagnostic(diagnostics, "GraphAPI /me/$edge: HTTP ${resp.code} (${sorted.size} posts)")
                    return@withContext commitResult(
                      NewsFetchResult(
                        items = sorted,
                        isLiveConnected = true,
                        pageId = pageId,
                        sourceName = "Facebook Graph API",
                        isFacebookLive = true,
                        nextPageUrl = graphPage.nextPageUrl,
                      )
                    )
                  }
                }
              }
            }
          } catch (e: Exception) {
            recordDiagnostic(diagnostics, "GraphAPI /me probe: ${e.javaClass.simpleName}: ${e.message}")
          }
        }
      } else {
        recordDiagnostic(
          diagnostics,
          "GraphAPI skipped: FACEBOOK_ACCESS_TOKEN not configured (placeholder in .env.example)",
        )
      }

      // 2. Fetch Public Facebook (kuikenom); only touch site RSS when explicitly overridden (tests/custom RSS)
      val allowSiteFallback = siteBaseOverride != null || !customRssOverride.isNullOrBlank()
      val (fbHttpResult, siteResult) =
        coroutineScope {
          val fbDeferred =
            async(Dispatchers.IO) {
              if (skipPublicFacebook) {
                SubFetchResult(emptyList(), null)
              } else {
                var resolved = SubFetchResult(emptyList(), null)
                for (candidateId in candidatePageIds) {
                  val res =
                    fetchPublicFacebookPosts(
                      pageId = candidateId,
                      fbPageUrl = "https://www.facebook.com/$candidateId/",
                      desktopUa = desktopUa,
                      mobileUa = mobileUa,
                      acceptLang = acceptLang,
                      diagnostics = diagnostics,
                    )
                  if (res.items.isNotEmpty()) {
                    resolved = res
                    break
                  }
                }
                resolved
              }
            }
          val siteDeferred =
            async(Dispatchers.IO) {
              if (allowSiteFallback) {
                fetchSchoolSiteNews(
                  language = language,
                  siteBase = siteBase,
                  customRssOverride = customRssOverride,
                  mobileUa = mobileUa,
                  acceptLang = acceptLang,
                  diagnostics = diagnostics,
                )
              } else {
                SubFetchResult(emptyList(), null)
              }
            }
          fbDeferred.await() to siteDeferred.await()
        }

      // 3. Run Chromium WebView extraction when OkHttp returned 0 OR only a partial subset (< 6 posts)
      val webItems =
        if (fbHttpResult.items.size >= 6 || skipPublicFacebook || webFallbackFetcher == null) {
          emptyList()
        } else {
          var fetched = emptyList<SchoolNewsItem>()
          for (candidateId in candidatePageIds) {
            val candidateItems =
              runCatching { webFallbackFetcher.invoke(candidateId, diagnostics) }.getOrDefault(emptyList())
            if (candidateItems.isNotEmpty()) {
              fetched = candidateItems
              break
            }
          }
          fetched
        }

      val fbItemsMerged = deduplicateFacebookItems(webItems + fbHttpResult.items)
      if (fbItemsMerged.isNotEmpty()) {
        val fbSource =
          if (webItems.isNotEmpty()) "Facebook Live"
          else fbHttpResult.sourceName ?: "Facebook Public"
        return@withContext commitResult(
          NewsFetchResult(
            items = fbItemsMerged,
            isLiveConnected = true,
            pageId = pageId,
            sourceName = fbSource,
            isFacebookLive = true,
          )
        )
      }

      // Only return site/RSS items when explicitly requested via override (unit tests / custom RSS),
      // never mixing old kuikenmektep.edu.kz May posts into the Facebook feed.
      if (allowSiteFallback && siteResult.items.isNotEmpty()) {
        return@withContext commitResult(
          NewsFetchResult(
            items = sortNewsByPublishedTime(siteResult.items),
            isLiveConnected = true,
            pageId = pageId,
            sourceName = siteResult.sourceName ?: "RSS Feed",
            isFacebookLive = false,
          )
        )
      }

      val summaryReason = synchronized(diagnostics) { diagnostics.lastOrNull() } ?: "Facebook posts unavailable"
      logSink("Facebook news unavailable (${diagnostics.joinToString(" | ")})")
      commitResult(
        NewsFetchResult(
          items = emptyList(),
          isLiveConnected = false,
          pageId = pageId,
          errorMessage = summaryReason,
          sourceName = "Facebook Offline",
          isFacebookLive = false,
        )
      )
    }

  suspend fun fetchNextFacebookGraphPage(
    nextUrl: String,
    pageId: String = resolvedFacebookPageId(),
  ): NewsFetchResult =
    withContext(Dispatchers.IO) {
      val cleanUrl = nextUrl.trim()
      if (!cleanUrl.startsWith("http")) {
        return@withContext NewsFetchResult(items = emptyList(), isLiveConnected = false, pageId = pageId)
      }
      val fbPageUrl = "https://www.facebook.com/$pageId/"
      try {
        val req =
          Request.Builder()
            .url(cleanUrl)
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("Cache-Control", "no-cache, no-store, max-age=0")
            .get()
            .build()
        httpClient.newCall(req).execute().use { response ->
          val body = response.body?.string().orEmpty()
          if (response.isSuccessful && body.isNotBlank()) {
            val page = parseFacebookGraphPage(body, fbPageUrl)
            val sorted = sortNewsByPublishedTime(page.items)
            return@withContext NewsFetchResult(
              items = sorted,
              isLiveConnected = sorted.isNotEmpty(),
              pageId = pageId,
              sourceName = "Facebook Graph API",
              isFacebookLive = true,
              nextPageUrl = page.nextPageUrl,
            )
          }
        }
      } catch (e: Exception) {
        logSink("GraphAPI pagination failed: ${e.javaClass.simpleName}: ${e.message}")
      }
      NewsFetchResult(items = emptyList(), isLiveConnected = false, pageId = pageId, isFacebookLive = true)
    }

  suspend fun fetchOlderPublicFacebookPosts(
    pageId: String = resolvedFacebookPageId(),
    language: AppLanguage = AppLanguage.KK,
  ): List<SchoolNewsItem> =
    withContext(Dispatchers.IO) {
      val cleanPageId = pageId.trim().ifBlank { DEFAULT_FACEBOOK_PAGE_ID }
      val fbPageUrl = "https://www.facebook.com/$cleanPageId/"
      val acceptLang = if (language == AppLanguage.KK) "kk-KZ,kk,ru;q=0.8" else "ru-RU,ru,kk;q=0.8"
      val mobileUa =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
      val desktopUa =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
      val diagnostics = Collections.synchronizedList(mutableListOf<String>())
      fetchPublicFacebookPosts(
        pageId = cleanPageId,
        fbPageUrl = fbPageUrl,
        desktopUa = desktopUa,
        mobileUa = mobileUa,
        acceptLang = acceptLang,
        diagnostics = diagnostics,
      ).items
    }

  private fun fetchPublicFacebookPosts(
    pageId: String,
    fbPageUrl: String,
    desktopUa: String,
    mobileUa: String,
    acceptLang: String,
    diagnostics: MutableList<String>,
  ): SubFetchResult {
    val cleanPageUrl = "https://www.facebook.com/$pageId"
    val encodedPageUrl = URLEncoder.encode(cleanPageUrl, "UTF-8")
    val attempts =
      listOf(
        Triple(
          "https://www.facebook.com/plugins/page.php?href=$encodedPageUrl&tabs=timeline&width=500&height=2400&small_header=false&adapt_container_width=true&hide_cover=false&show_facepile=false",
          desktopUa,
          "iframe",
        ),
        Triple(fbPageUrl, desktopUa, "document"),
        Triple("https://mbasic.facebook.com/$pageId?v=timeline", mobileUa, "document"),
        Triple("https://mbasic.facebook.com/$pageId", mobileUa, "document"),
        Triple("$cleanPageUrl/posts", desktopUa, "document"),
        Triple("https://web.facebook.com/$pageId", desktopUa, "document"),
        Triple("https://m.facebook.com/$pageId", mobileUa, "document"),
      )

    var collected = emptyList<SchoolNewsItem>()
    for ((targetUrl, ua, fetchDest) in attempts) {
      try {
        val isMobileUa = ua.contains("Mobile", ignoreCase = true)
        val referer =
          if (fetchDest == "iframe") BASE_URL else "https://www.facebook.com/"
        val request =
          Request.Builder()
            .url(targetUrl)
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("User-Agent", ua)
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/avif,image/webp,*/*;q=0.8")
            .header("Accept-Language", acceptLang)
            .header("Cache-Control", "no-cache, no-store, max-age=0")
            .header("Pragma", "no-cache")
            .header("Sec-CH-UA", "\"Chromium\";v=\"131\", \"Not_A Brand\";v=\"24\"")
            .header("Sec-CH-UA-Mobile", if (isMobileUa) "?1" else "?0")
            .header("Sec-CH-UA-Platform", if (isMobileUa) "\"Android\"" else "\"Windows\"")
            .header("Sec-Fetch-Dest", fetchDest)
            .header("Sec-Fetch-Mode", "navigate")
            .header("Sec-Fetch-Site", if (fetchDest == "iframe") "cross-site" else "none")
            .header("Upgrade-Insecure-Requests", "1")
            .header("Referer", referer)
            .build()

        httpClient.newCall(request).execute().use { response ->
          val html = response.body?.string().orEmpty()
          val finalUrl = response.request.url.toString()
          if (!response.isSuccessful) {
            recordDiagnostic(diagnostics, "FB ${sanitizeUrl(targetUrl)}: HTTP ${response.code} (final=$finalUrl)")
            return@use
          }
          val parsed = parseFacebookHtmlPosts(html, fbPageUrl)
          if (parsed.isNotEmpty()) {
            collected = deduplicateFacebookItems(collected + parsed)
            recordDiagnostic(diagnostics, "FB ${sanitizeUrl(targetUrl)}: HTTP ${response.code} (${parsed.size} posts, total=${collected.size})")
            if (collected.size >= 10) {
              return SubFetchResult(sortNewsByPublishedTime(collected), "Facebook Public")
            }
          } else {
            val isLoginWall =
              finalUrl.contains("/login", ignoreCase = true) ||
                finalUrl.contains("checkpoint", ignoreCase = true) ||
                html.contains("login_form", ignoreCase = true) ||
                html.contains("Log into Facebook", ignoreCase = true) ||
                html.contains("Войдите на Facebook", ignoreCase = true)
            recordDiagnostic(
              diagnostics,
              if (isLoginWall) {
                "FB ${sanitizeUrl(targetUrl)}: HTTP ${response.code} -> login wall (final=$finalUrl)"
              } else {
                "FB ${sanitizeUrl(targetUrl)}: HTTP ${response.code}, 0 posts parsed (${html.length} chars)"
              },
            )
          }
        }
      } catch (e: Exception) {
        recordDiagnostic(diagnostics, "FB ${sanitizeUrl(targetUrl)}: ${e.javaClass.simpleName}: ${e.message}")
      }
    }
    return if (collected.isNotEmpty()) {
      SubFetchResult(sortNewsByPublishedTime(collected), "Facebook Public")
    } else {
      SubFetchResult(emptyList(), null)
    }
  }

  private suspend fun fetchSchoolSiteNews(
    language: AppLanguage,
    siteBase: String,
    customRssOverride: String?,
    mobileUa: String,
    acceptLang: String,
    diagnostics: MutableList<String>,
  ): SubFetchResult {
    // 1. RSS / Atom feeds
    val rssUrls =
      candidateRssUrls(
        language = language,
        baseUrl = siteBase,
        customRssUrl = customRssOverride ?: resolvedCustomRssUrl(),
      )
    for (rssUrl in rssUrls) {
      try {
        val request =
          Request.Builder()
            .url(rssUrl)
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("User-Agent", mobileUa)
            .header("Accept", "application/rss+xml, application/atom+xml, application/xml, text/xml;q=0.9, */*;q=0.8")
            .header("Accept-Language", acceptLang)
            .header("Cache-Control", "no-cache, no-store, max-age=0")
            .header("Pragma", "no-cache")
            .build()
        httpClient.newCall(request).execute().use { response ->
          val xml = response.body?.string().orEmpty()
          if (!response.isSuccessful) {
            recordDiagnostic(diagnostics, "RSS ${sanitizeUrl(rssUrl)}: HTTP ${response.code}")
            return@use
          }
          val parsedRss = parseRssOrAtomFeed(xml, rssUrl)
          if (parsedRss.isNotEmpty()) {
            val enrichedRss =
              if (parsedRss.any { it.imageUrl == null }) {
                enrichSiteArticles(parsedRss, mobileUa, acceptLang)
              } else {
                parsedRss
              }
            val sortedRss = sortNewsByPublishedTime(enrichedRss)
            recordDiagnostic(diagnostics, "RSS ${sanitizeUrl(rssUrl)}: HTTP ${response.code} (${sortedRss.size} items)")
            return SubFetchResult(sortedRss, "RSS Feed")
          } else {
            recordDiagnostic(
              diagnostics,
              "RSS ${sanitizeUrl(rssUrl)}: HTTP ${response.code}, 0 items parsed (${xml.length} chars)",
            )
          }
        }
      } catch (e: Exception) {
        recordDiagnostic(diagnostics, "RSS ${sanitizeUrl(rssUrl)}: ${e.javaClass.simpleName}: ${e.message}")
      }
    }

    // 2. WordPress REST JSON API on school site
    val cleanSite = siteBase.trimEnd('/')
    val langSlug = if (language == AppLanguage.KK) "kk" else "ru"
    val wpJsonUrls =
      listOf(
        "$cleanSite/$langSlug/wp-json/wp/v2/posts?_embed=1&per_page=15",
        "$cleanSite/wp-json/wp/v2/posts?_embed=1&per_page=15",
      ).distinct()
    for (wpUrl in wpJsonUrls) {
      try {
        val request =
          Request.Builder()
            .url(wpUrl)
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("User-Agent", mobileUa)
            .header("Accept", "application/json")
            .header("Accept-Language", acceptLang)
            .header("Cache-Control", "no-cache, no-store, max-age=0")
            .header("Pragma", "no-cache")
            .build()
        httpClient.newCall(request).execute().use { response ->
          val body = response.body?.string().orEmpty()
          if (!response.isSuccessful) {
            recordDiagnostic(diagnostics, "WP-JSON $wpUrl: HTTP ${response.code}")
            return@use
          }
          val wpItems = parseWpJsonPosts(body, siteBase)
          if (wpItems.isNotEmpty()) {
            val sortedWp = sortNewsByPublishedTime(wpItems)
            recordDiagnostic(diagnostics, "WP-JSON $wpUrl: HTTP ${response.code} (${sortedWp.size} posts)")
            return SubFetchResult(sortedWp, "kuikenmektep.edu.kz")
          } else {
            recordDiagnostic(diagnostics, "WP-JSON $wpUrl: HTTP ${response.code}, 0 posts")
          }
        }
      } catch (e: Exception) {
        recordDiagnostic(diagnostics, "WP-JSON $wpUrl: ${e.javaClass.simpleName}: ${e.message}")
      }
    }

    // 3. Official school website HTML + <link rel="alternate"> RSS discovery + concurrent enrichment
    val schoolSiteUrls = listOf("$cleanSite/$langSlug/", siteBase).distinct()
    val discoveredRssSeen = mutableSetOf<String>()
    for (siteUrl in schoolSiteUrls) {
      try {
        val request =
          Request.Builder()
            .url(siteUrl)
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("User-Agent", mobileUa)
            .header("Accept-Language", acceptLang)
            .header("Cache-Control", "no-cache, no-store, max-age=0")
            .header("Pragma", "no-cache")
            .build()
        httpClient.newCall(request).execute().use { response ->
          val html = response.body?.string().orEmpty()
          if (!response.isSuccessful) {
            recordDiagnostic(diagnostics, "Site $siteUrl: HTTP ${response.code}")
            return@use
          }

          for (discoveredFeed in discoverFeedLinksFromHtml(html, siteUrl)) {
            if (!discoveredRssSeen.add(discoveredFeed)) continue
            try {
              val feedReq =
                Request.Builder()
                  .url(discoveredFeed)
                  .cacheControl(CacheControl.FORCE_NETWORK)
                  .header("User-Agent", mobileUa)
                  .header("Accept", "application/rss+xml, application/atom+xml, application/xml, text/xml")
                  .header("Cache-Control", "no-cache, no-store, max-age=0")
                  .build()
              httpClient.newCall(feedReq).execute().use { feedResp ->
                val feedXml = feedResp.body?.string().orEmpty()
                val feedItems = if (feedResp.isSuccessful) parseRssOrAtomFeed(feedXml, discoveredFeed) else emptyList()
                if (feedItems.isNotEmpty()) {
                  val sortedFeed = sortNewsByPublishedTime(feedItems)
                  recordDiagnostic(diagnostics, "Discovered RSS $discoveredFeed: HTTP ${feedResp.code} (${sortedFeed.size} items)")
                  return SubFetchResult(sortedFeed, "RSS Feed")
                }
              }
            } catch (e: Exception) {
              recordDiagnostic(diagnostics, "Discovered RSS $discoveredFeed: ${e.javaClass.simpleName}: ${e.message}")
            }
          }

          val parsedSiteItems = parseHtmlNews(html, siteUrl)
          if (parsedSiteItems.isNotEmpty()) {
            val enrichedItems = sortNewsByPublishedTime(enrichSiteArticles(parsedSiteItems, mobileUa, acceptLang))
            recordDiagnostic(diagnostics, "Site HTML $siteUrl: HTTP ${response.code} (${enrichedItems.size} items enriched)")
            return SubFetchResult(enrichedItems, "kuikenmektep.edu.kz")
          } else {
            recordDiagnostic(diagnostics, "Site HTML $siteUrl: HTTP ${response.code}, 0 articles parsed (${html.length} chars)")
          }
        }
      } catch (e: Exception) {
        recordDiagnostic(diagnostics, "Site $siteUrl: ${e.javaClass.simpleName}: ${e.message}")
      }
    }

    return SubFetchResult(emptyList(), null)
  }

  suspend fun publishNewsToFacebook(
    item: SchoolNewsItem,
    language: AppLanguage,
    pageIdOverride: String? = null,
    graphTokenOverride: String? = null,
  ): FacebookPublishResult =
    withContext(Dispatchers.IO) {
      val pageId = resolvedFacebookPageId(pageIdOverride)
      val fbPageUrl = defaultFacebookUrl(pageIdOverride)
      val formattedMessage = formatFacebookPostMessage(item, language)
      val effectiveToken =
        graphTokenOverride?.trim()?.takeIf { it.isNotBlank() }
          ?: if (hasFacebookAccessToken()) BuildConfig.FACEBOOK_ACCESS_TOKEN.trim() else ""

      if (effectiveToken.isNotBlank()) {
        try {
          val encodedId = URLEncoder.encode(pageId, "UTF-8")
          val bodyBuilder =
            FormBody.Builder()
              .add("message", formattedMessage)
              .add("access_token", effectiveToken)

          val videoLink =
            item.videoUrl?.trim()?.takeIf { it.startsWith("http") }
          val articleLink =
            item.articleUrl.trim().takeIf {
              it.isNotBlank() &&
                !it.contains("facebook.com/$pageId", ignoreCase = true) &&
                it.startsWith("http")
            }
          val linkToShare = videoLink ?: articleLink
          if (linkToShare != null) {
            bodyBuilder.add("link", linkToShare)
          }

          val request =
            Request.Builder()
              .url("$GRAPH_API_BASE/$encodedId/feed")
              .post(bodyBuilder.build())
              .build()

          httpClient.newCall(request).execute().use { response ->
            val respBody = response.body?.string().orEmpty()
            if (response.isSuccessful && respBody.isNotBlank()) {
              val json = runCatching { JsonMiniParser(respBody).parseObject() }.getOrNull()
              val postId = (json?.get("id") as? String)?.trim().orEmpty()
              if (postId.isNotBlank()) {
                val permalink =
                  if (postId.contains("_")) {
                    val parts = postId.split("_", limit = 2)
                    "https://www.facebook.com/${parts[0]}/posts/${parts[1]}"
                  } else {
                    "https://www.facebook.com/$postId"
                  }
                logSink("GraphAPI publish succeeded: $permalink")
                return@withContext FacebookPublishResult(
                  publishedDirect = true,
                  postUrl = permalink,
                  formattedMessage = formattedMessage,
                )
              }
            }
            val errDetail = parseFacebookGraphError(respBody) ?: "HTTP ${response.code}"
            logSink("GraphAPI publish failed ($errDetail); falling back to share composer.")
            return@withContext FacebookPublishResult(
              publishedDirect = false,
              postUrl = fbPageUrl,
              formattedMessage = formattedMessage,
              errorMessage = errDetail,
            )
          }
        } catch (e: Exception) {
          logSink("GraphAPI publish exception: ${e.javaClass.simpleName}: ${e.message}")
          return@withContext FacebookPublishResult(
            publishedDirect = false,
            postUrl = fbPageUrl,
            formattedMessage = formattedMessage,
            errorMessage = e.message,
          )
        }
      }

      logSink("GraphAPI publish skipped: no token configured; opening share composer.")
      FacebookPublishResult(
        publishedDirect = false,
        postUrl = fbPageUrl,
        formattedMessage = formattedMessage,
      )
    }

  internal fun formatFacebookPostMessage(item: SchoolNewsItem, language: AppLanguage): String {
    val title = item.title.get(language).trim()
    val category = item.category.get(language).trim()
    val summary = item.summary.get(language).trim()
    val date = item.dateLabel.trim()
    val video = item.videoUrl?.trim().orEmpty()
    return buildString {
      if (category.isNotBlank()) append("[$category] ")
      append(title)
      if (date.isNotBlank()) append(" ($date)")
      if (summary.isNotBlank() && !summary.equals(title, ignoreCase = true)) {
        append("\n\n")
        append(summary)
      }
      if (video.isNotBlank() && !summary.contains(video)) {
        append("\n\n🎥 ")
        append(video)
      }
      append("\n\n#КүйкенМектебі #Бейнеу")
    }
  }

  internal data class GraphPageParseResult(
    val items: List<SchoolNewsItem>,
    val nextPageUrl: String?,
  )

  internal fun parseFacebookGraphJson(jsonText: String, pageUrl: String): List<SchoolNewsItem> =
    parseFacebookGraphPage(jsonText, pageUrl).items

  internal fun parseFacebookGraphPage(jsonText: String, pageUrl: String): GraphPageParseResult {
    val results = mutableListOf<SchoolNewsItem>()
    val root =
      runCatching { JsonMiniParser(jsonText).parseObject() }.getOrNull()
        ?: return GraphPageParseResult(emptyList(), null)
    val data = root["data"] as? List<*> ?: return GraphPageParseResult(emptyList(), null)
    val paging = root["paging"] as? Map<*, *>
    val nextUrl = (paging?.get("next") as? String)?.trim()?.takeIf { it.startsWith("http") }
    val urlInTextRegex = Regex("https?://[^\\s\"'<>]+")

    data.forEachIndexed { i, entry ->
      val obj = entry as? Map<*, *> ?: return@forEachIndexed
      val message = (obj["message"] as? String).orEmpty()
      val story = (obj["story"] as? String).orEmpty()
      val rawText = message.ifBlank { story }.trim()
      if (rawText.length < 10) return@forEachIndexed

      val id = (obj["id"] as? String)?.takeIf { it.isNotBlank() } ?: "fb_graph_$i"
      val rawCreatedTime = (obj["created_time"] as? String).orEmpty()
      val publishedAtMillis = parseIsoTimestampMillis(rawCreatedTime)
      val createdRaw = rawCreatedTime.take(10).takeIf { it.isNotBlank() } ?: "Facebook"
      val permalink = (obj["permalink_url"] as? String)?.takeIf { it.isNotBlank() } ?: pageUrl
      var fullPicture = normalizeImageUrl(obj["full_picture"] as? String)
      var videoUrl = (obj["source"] as? String)?.takeIf { it.isNotBlank() }
      val mediaUrls = linkedSetOf<String>()
      if (fullPicture != null) mediaUrls.add(fullPicture)

      // Inspect attachments & subattachments for all photos/videos/YouTube links
      val attachmentsObj = obj["attachments"] as? Map<*, *>
      val attData = attachmentsObj?.get("data") as? List<*>
      attData?.forEach { attAny ->
        val att = attAny as? Map<*, *> ?: return@forEach
        val attType = (att["type"] as? String).orEmpty().lowercase()
        val attUrl = (att["url"] as? String)?.takeIf { it.isNotBlank() }
        val media = att["media"] as? Map<*, *>
        val mediaSrc = (media?.get("source") as? String)?.takeIf { it.isNotBlank() }
        val mediaImg = normalizeImageUrl((media?.get("image") as? Map<*, *>)?.get("src") as? String)

        if (mediaImg != null) {
          mediaUrls.add(mediaImg)
          if (fullPicture == null) fullPicture = mediaImg
        }
        if (videoUrl == null) {
          videoUrl =
            mediaSrc
              ?: attUrl?.takeIf {
                extractYoutubeVideoId(it) != null || attType.contains("video")
              }
        }

        val subData = (att["subattachments"] as? Map<*, *>)?.get("data") as? List<*>
        subData?.forEach { subAny ->
          val sub = subAny as? Map<*, *> ?: return@forEach
          val subMedia = sub["media"] as? Map<*, *>
          val subImg = normalizeImageUrl((subMedia?.get("image") as? Map<*, *>)?.get("src") as? String)
          val subSrc = (subMedia?.get("source") as? String)?.takeIf { it.isNotBlank() }
          val subUrl = (sub["url"] as? String)?.takeIf { it.isNotBlank() }
          if (subImg != null) {
            mediaUrls.add(subImg)
            if (fullPicture == null) fullPicture = subImg
          }
          if (videoUrl == null) {
            videoUrl = subSrc ?: subUrl?.takeIf { extractYoutubeVideoId(it) != null }
          }
        }
      }

      if (videoUrl == null) {
        videoUrl =
          urlInTextRegex
            .findAll(rawText)
            .map { it.value }
            .firstOrNull { extractYoutubeVideoId(it) != null }
      }
      if (fullPicture == null && videoUrl != null) {
        fullPicture = youtubeThumbnailUrl(videoUrl)
      }

      val firstLine = rawText.lineSequence().firstOrNull { it.isNotBlank() }?.trim().orEmpty()
      val title =
        if (firstLine.length > 92) firstLine.take(89).trimEnd() + "..."
        else firstLine.ifBlank { rawText.take(90) }
      val summary = rawText.replace(Regex("\\s+"), " ").trim()

      results.add(
        SchoolNewsItem(
          id = "fb_$id",
          title = LocalizedText(kk = title, ru = title),
          dateLabel = createdRaw,
          category = LocalizedText(kk = "Facebook", ru = "Facebook"),
          summary = LocalizedText(kk = summary, ru = summary),
          imageUrl = fullPicture,
          articleUrl = permalink,
          isLiveFromWeb = true,
          videoUrl = videoUrl,
          publishedAtMillis = publishedAtMillis,
          mediaUrls = mediaUrls.toList(),
        )
      )
      if (results.size >= 50) return@forEachIndexed
    }
    return GraphPageParseResult(results, nextUrl)
  }

  internal fun parseFacebookHtmlPosts(
    html: String,
    pageUrl: String,
    nowMillis: Long = System.currentTimeMillis(),
  ): List<SchoolNewsItem> {
    val results = mutableListOf<SchoolNewsItem>()
    val seenText = mutableSetOf<String>()

    // 1. Mobile / desktop DOM / plugins/page.php Facebook post containers
    val articleRegex = Regex("(?is)<article[^>]*>(.*?)</article>")
    val pluginBlockSplit =
      Regex("(?is)(?=<div[^>]+class=\"[^\"]*(?:userContentWrapper|_1dwg)[^\"]*\"|<div[^>]+role=\"article\")")
    val pRegex = Regex("(?is)<p[^>]*>(.*?)</p>")
    val userContentOpenRegex =
      Regex("(?is)<div[^>]+(?:class=[\"'][^\"']*userContent[^\"']*[\"']|data-testid=[\"']post_message[\"']|data-ad-preview=[\"']message[\"'])[^>]*>")
    val dirAutoRegex = Regex("(?is)<(?:div|span)[^>]+dir=[\"']auto[\"'][^>]*>(.*?)</(?:div|span)>")
    val linkRegex =
      Regex("(?is)<a[^>]+href=[\"']([^\"']*(?:/story\\.php|/posts/|/permalink|/videos/|/reel/|pfbid)[^\"']*)[\"']")
    val allHrefRegex = Regex("(?is)<a[^>]+href=[\"']([^\"']+)[\"']")
    val ariaDateRegex =
      Regex("(?is)aria-label=[\"']([^\"']{2,48})[\"']")
    val videoSrcRegex = Regex("(?is)<(?:video|source)[^>]+src=[\"'](https?://[^\"']+)[\"']")
    val abbrRegex = Regex("(?is)<abbr[^>]*>(.*?)</abbr>")
    val utimeRegex = Regex("data-utime=[\"'](\\d{9,12})[\"']")
    val timeAttrRegex = Regex("(?is)<time[^>]+datetime=[\"']([^\"']+)[\"']")
    val ytUrlRegex =
      Regex("https?://(?:www\\.|m\\.)?(?:youtube\\.com/[^\\s\"'<>]+|youtu\\.be/[^\\s\"'<>]+)")
    val uiChromeRegex =
      Regex("(?i)^(Like|Comment|Share|Reply|See more|View more|Ұнады|Пікір|Бөлісу|Жауап беру|Нравится|Комментировать|Поделиться|Ещё)$")

    val expandedHtml =
      if (html.contains("\"__html\"", ignoreCase = true) && html.contains("\\u003C", ignoreCase = true)) {
        val htmlPayloadRegex = Regex("\"__html\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"")
        val decodedParts =
          htmlPayloadRegex
            .findAll(html)
            .take(8)
            .map { decodeJsonEscapes(it.groupValues[1]) }
            .joinToString("\n")
        if (decodedParts.isNotBlank()) "$html\n$decodedParts" else html
      } else {
        html
      }

    val pluginChunks =
      if (expandedHtml.contains("userContentWrapper", ignoreCase = true) ||
          expandedHtml.contains("_1dwg", ignoreCase = true) ||
          expandedHtml.contains("role=\"article\"", ignoreCase = true)
      ) {
        pluginBlockSplit.split(expandedHtml).drop(1)
      } else {
        emptyList()
      }

    val dataFtOpenRegex = Regex("(?is)<div[^>]+data-ft=[\"'][^\"']+[\"'][^>]*>")
    val dataFtBlocks =
      if (expandedHtml.contains("data-ft=", ignoreCase = true)) {
        dataFtOpenRegex
          .findAll(expandedHtml)
          .take(40)
          .map { m -> extractBalancedTagContent(expandedHtml, m.range.last + 1, "div") }
          .toList()
      } else {
        emptyList()
      }

    val blocks =
      (articleRegex.findAll(expandedHtml).map { it.groupValues[1] } +
          pluginChunks.asSequence() +
          dataFtBlocks.asSequence())
        .toList()

    for ((idx, block) in blocks.withIndex()) {
      val paragraphs =
        pRegex.findAll(block)
          .map { cleanText(it.groupValues[1]) }
          .filter { it.length >= 16 }
          .toList()
          .ifEmpty {
            userContentOpenRegex.findAll(block)
              .map { openMatch ->
                val inner = extractBalancedTagContent(block, openMatch.range.last + 1, "div")
                cleanText(inner)
              }
              .filter { it.length >= 16 }
              .toList()
          }
          .ifEmpty {
            dirAutoRegex.findAll(block)
              .map { cleanText(it.groupValues[1]) }
              .filter { it.length >= 18 && !uiChromeRegex.matches(it) }
              .distinct()
              .toList()
          }
      val bodyText = paragraphs.joinToString(" ").trim()
      if (bodyText.length < 20) continue
      val normKey = bodyText.replace(Regex("\\s+"), " ").trim().lowercase().take(72)
      if (!seenText.add(normKey)) continue

      val title =
        if (bodyText.length > 88) bodyText.take(85).trimEnd() + "..."
        else bodyText
      val rawHref = linkRegex.find(block)?.groupValues?.getOrNull(1)?.replace("&amp;", "&")
      val postUrl =
        when {
          rawHref == null -> pageUrl
          rawHref.startsWith("http") -> rawHref
          rawHref.startsWith("/") -> "https://www.facebook.com$rawHref"
          else -> pageUrl
        }
      val blockImages = extractHtmlImageUrls(block, pageUrl, requireFbCdn = true)
      var imageUrl = blockImages.firstOrNull()

      var videoUrl =
        videoSrcRegex.find(block)?.groupValues?.getOrNull(1)?.replace("&amp;", "&")
          ?: allHrefRegex
            .findAll(block)
            .map { it.groupValues[1].replace("&amp;", "&") }
            .firstOrNull { href ->
              extractYoutubeVideoId(href) != null ||
                href.contains("/video_redirect/", ignoreCase = true) ||
                href.contains("/videos/", ignoreCase = true) ||
                href.contains("/reel/", ignoreCase = true)
            }
            ?.let { matchedHref ->
              if (matchedHref.startsWith("/")) "https://www.facebook.com$matchedHref" else matchedHref
            }
          ?: ytUrlRegex.find(block)?.value

      if (imageUrl == null && videoUrl != null) {
        imageUrl = youtubeThumbnailUrl(videoUrl)
      }

      val abbrText =
        abbrRegex.find(block)?.groupValues?.getOrNull(1)?.let { cleanText(it) }
          ?.takeIf { it.isNotBlank() }
      val ariaTimeText =
        ariaDateRegex.findAll(block)
          .map { cleanText(it.groupValues[1]) }
          .firstOrNull { label ->
            label.isNotBlank() && parseDateLabelToMillis(label, nowMillis) > 0L
          }
      val utimeSec = utimeRegex.find(block)?.groupValues?.getOrNull(1)?.toLongOrNull()
      val timeDatetime = timeAttrRegex.find(block)?.groupValues?.getOrNull(1)
      val publishedAtMillis =
        when {
          utimeSec != null && utimeSec > 0L -> utimeSec * 1000L
          !timeDatetime.isNullOrBlank() -> parseIsoTimestampMillis(timeDatetime)
          abbrText != null -> parseDateLabelToMillis(abbrText, nowMillis)
          ariaTimeText != null -> parseDateLabelToMillis(ariaTimeText, nowMillis)
          else -> 0L
        }
      val dateLabel =
        abbrText
          ?: ariaTimeText
          ?: if (publishedAtMillis > 0L) formatNewsTimestamp(publishedAtMillis) else "Facebook"
      val stableSuffix = (postUrl + bodyText.take(40)).hashCode().toUInt()

      results.add(
        SchoolNewsItem(
          id = "fb_post_${idx}_$stableSuffix",
          title = LocalizedText(kk = title, ru = title),
          dateLabel = dateLabel,
          category = LocalizedText(kk = "Facebook", ru = "Facebook"),
          summary = LocalizedText(kk = bodyText, ru = bodyText),
          imageUrl = imageUrl,
          articleUrl = postUrl,
          isLiveFromWeb = true,
          videoUrl = videoUrl,
          publishedAtMillis = publishedAtMillis,
          mediaUrls = blockImages,
        )
      )
      if (results.size >= 40) return results
    }

    // 2. Embedded Relay / JSON story message blocks (handles arbitrary nested braces in ranges/entities)
    if (results.size < 40) {
      extractRelayJsonPosts(
        html = html,
        pageUrl = pageUrl,
        ytUrlRegex = ytUrlRegex,
        seenText = seenText,
        results = results,
      )
    }

    // 3. Fallback: OpenGraph metadata only if it carries a real post timestamp (not generic Page bio/likes)
    if (results.isEmpty()) {
      val ogDesc = extractMetaProperty(html, "og:description")?.let { cleanText(it) }.orEmpty()
      val ogTitle = extractMetaProperty(html, "og:title")?.let { cleanText(it) }.orEmpty()
      val ogImg = normalizeImageUrl(extractMetaProperty(html, "og:image"))
      val ogPub =
        extractMetaProperty(html, "article:published_time")
          ?: extractMetaProperty(html, "og:updated_time")
      val ogTs = parseIsoTimestampMillis(ogPub)
      val looksLikePageStats =
        Regex("(?i)\\b\\d+\\s*(likes|talking about|followers|нравится|ұнайды|подписчик)")
          .containsMatchIn(ogDesc)

      if (
        ogTs > 0L &&
          !looksLikePageStats &&
          ogDesc.length >= 24 &&
          !ogDesc.contains("Log into Facebook", ignoreCase = true) &&
          !ogDesc.contains("Войдите на Facebook", ignoreCase = true)
      ) {
        val title = ogTitle.ifBlank { ogDesc.take(80) }
        results.add(
          SchoolNewsItem(
            id = "fb_og_0",
            title = LocalizedText(kk = title, ru = title),
            dateLabel = formatNewsTimestamp(ogTs),
            category = LocalizedText(kk = "Facebook", ru = "Facebook"),
            summary = LocalizedText(kk = ogDesc, ru = ogDesc),
            imageUrl = ogImg,
            articleUrl = pageUrl,
            isLiveFromWeb = true,
            publishedAtMillis = ogTs,
            mediaUrls = listOfNotNull(ogImg),
          )
        )
      }
    }

    return results
  }

  private fun extractBalancedTagContent(html: String, innerStart: Int, tagName: String): String {
    if (innerStart < 0 || innerStart >= html.length) return ""
    val tokenRegex = Regex("(?is)<(/?)" + Regex.escape(tagName) + "\\b[^>]*>")
    var depth = 1
    for (m in tokenRegex.findAll(html, innerStart)) {
      val isClose = m.groupValues[1] == "/"
      if (isClose) {
        depth--
        if (depth == 0) {
          return html.substring(innerStart, m.range.first)
        }
      } else if (!m.value.endsWith("/>")) {
        depth++
      }
    }
    return html.substring(innerStart, (innerStart + 4000).coerceAtMost(html.length))
  }

  private fun extractBalancedJsonObject(src: String, openBraceIdx: Int): Pair<String, Int>? {
    if (openBraceIdx < 0 || openBraceIdx >= src.length || src[openBraceIdx] != '{') return null
    var depth = 0
    var inString = false
    var escaped = false
    var i = openBraceIdx
    while (i < src.length) {
      val c = src[i]
      if (escaped) {
        escaped = false
      } else if (c == '\\' && inString) {
        escaped = true
      } else if (c == '"') {
        inString = !inString
      } else if (!inString) {
        if (c == '{') depth++
        else if (c == '}') {
          depth--
          if (depth == 0) {
            return src.substring(openBraceIdx, i + 1) to i
          }
        }
      }
      i++
    }
    return null
  }

  private fun extractRelayJsonPosts(
    html: String,
    pageUrl: String,
    ytUrlRegex: Regex,
    seenText: MutableSet<String>,
    results: MutableList<SchoolNewsItem>,
  ) {
    val permalinkRegex = Regex("\"permalink_url\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"")
    val urlFallbackRegex =
      Regex("\"(?:www_)?url\"\\s*:\\s*\"((?:https?(?::\\\\/\\\\/|://)[^\"\\\\]*(?:facebook\\.com|fb\\.watch)(?:/posts/|\\\\/posts\\\\/|/permalink|\\\\/permalink|/videos/|\\\\/videos\\\\/|/reel/|\\\\/reel\\\\/|story_fbid=|pfbid)[^\"\\\\]*(?:\\\\.[^\"\\\\]*)*))\"")
    val imgUriRegex =
      Regex("\"(?:uri|url|src|full_picture|image_src)\"\\s*:\\s*\"(https?(?::\\\\/\\\\/|://)(?:[^\"\\\\]|\\\\.)*?(?:fbcdn|scontent)(?:[^\"\\\\]|\\\\.)*?)\"")
    val creationTimeRegex = Regex("\"(?:creation_time|publish_time)\"\\s*:\\s*(\\d{9,12})")
    val nativeVideoRegex =
      Regex(
        "\"(?:playable_url_quality_hd|playable_url|browser_native_hd_url|browser_native_sd_url|hd_src|sd_src)\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\""
      )

    fun filterStoryPhotos(rawUrls: List<String>): List<String> {
      val cleaned =
        rawUrls
          .mapNotNull { normalizeImageUrl(it) }
          .filter {
            !it.contains("emoji", ignoreCase = true) &&
              !it.contains("/rsrc.php/", ignoreCase = true) &&
              !it.contains("static.xx", ignoreCase = true) &&
              (it.contains("fbcdn", ignoreCase = true) || it.contains("scontent", ignoreCase = true))
          }
          .distinct()
      return cleaned
        .filter { url ->
          !Regex("(?i)(?:^|[/._-])(?:p|s)(?:32x32|40x40|48x48|50x50|60x60)(?:[/._-]|$)").containsMatchIn(url)
        }
        .ifEmpty { cleaned }
    }

    // 2a. Structured tree-walk on JSON script tags (application/json or Relay payloads)
    val scriptContentRegex = Regex("(?is)<script\\b[^>]*>(.*?)</script>")
    for (scriptMatch in scriptContentRegex.findAll(html)) {
      if (results.size >= 40) break
      val rawScript = scriptMatch.groupValues[1].trim()
      if (!rawScript.startsWith("{")) continue
      if (!rawScript.contains("\"message\"") && !rawScript.contains("\"story_message\"")) continue

      val rootMap = runCatching { JsonMiniParser(rawScript).parseObject() }.getOrNull() ?: continue
      walkRelayMapForStories(
        value = rootMap,
        inheritedTsSec = 0L,
        inheritedPermalink = null,
        pageUrl = pageUrl,
        ytUrlRegex = ytUrlRegex,
        filterPhotos = ::filterStoryPhotos,
        seenText = seenText,
        results = results,
      )
    }

    if (results.size >= 40) return

    // 2b. Balanced-brace "message"/"story_message" object scanner across inline scripts & JS blocks
    val msgStartRegex = Regex("\"(?:message|story_message)\"\\s*:\\s*\\{")
    val msgStarts = msgStartRegex.findAll(html).toList()
    val extractedStarts = ArrayList<Pair<IntRange, String>>(msgStarts.size)
    for (m in msgStarts) {
      val openBrace = m.range.last
      val balanced = extractBalancedJsonObject(html, openBrace) ?: continue
      val (msgJsonStr, closeIdx) = balanced
      val msgObj = runCatching { JsonMiniParser(msgJsonStr).parseObject() }.getOrNull() ?: continue
      val textVal = (msgObj["text"] as? String)?.replace(Regex("\\s+"), " ")?.trim().orEmpty()
      if (textVal.length >= 20) {
        extractedStarts.add((m.range.first..closeIdx) to textVal)
      }
    }

    extractedStarts.forEachIndexed { idx, (msgRange, decodedMsg) ->
      if (results.size >= 40) return@forEachIndexed
      val normMsgKey = decodedMsg.replace(Regex("\\s+"), " ").trim().lowercase().take(72)
      if (!seenText.add(normMsgKey)) return@forEachIndexed

      val prevMsgEnd = if (idx > 0) extractedStarts[idx - 1].first.last else 0
      val nextMsgStart = if (idx + 1 < extractedStarts.size) extractedStarts[idx + 1].first.first else html.length
      val windowStart = maxOf(prevMsgEnd, (msgRange.first - 2400).coerceAtLeast(0))
      val windowEnd = minOf(nextMsgStart, (msgRange.last + 5000).coerceAtMost(html.length))
      val windowSlice = html.substring(windowStart, windowEnd)

      val permalink =
        permalinkRegex.find(windowSlice)?.groupValues?.getOrNull(1)?.let { decodeJsonEscapes(it) }
          ?: urlFallbackRegex.find(windowSlice)?.groupValues?.getOrNull(1)?.let { decodeJsonEscapes(it) }
          ?: pageUrl
      val rawPhotoCandidates =
        imgUriRegex.findAll(windowSlice).map { decodeJsonEscapes(it.groupValues[1]) }.toList()
      val relayPhotos = filterStoryPhotos(rawPhotoCandidates)
      var imageUrl = relayPhotos.firstOrNull()
      val nativeVideo =
        nativeVideoRegex
          .findAll(windowSlice)
          .map { decodeJsonEscapes(it.groupValues[1]).trim() }
          .firstOrNull { it.startsWith("http") }
      val videoUrl = nativeVideo ?: ytUrlRegex.find(decodedMsg)?.value
      if (imageUrl == null && videoUrl != null) {
        imageUrl = youtubeThumbnailUrl(videoUrl)
      }
      val tsSec = creationTimeRegex.find(windowSlice)?.groupValues?.getOrNull(1)?.toLongOrNull() ?: 0L
      val publishedAtMillis = if (tsSec > 0L) tsSec * 1000L else 0L
      val dateLabel =
        if (publishedAtMillis > 0L) formatNewsTimestamp(publishedAtMillis) else "Facebook"
      val title =
        if (decodedMsg.length > 88) decodedMsg.take(85).trimEnd() + "..."
        else decodedMsg
      val stableSuffix = (permalink + decodedMsg.take(40)).hashCode().toUInt()

      results.add(
        SchoolNewsItem(
          id = "fb_json_${results.size}_$stableSuffix",
          title = LocalizedText(kk = title, ru = title),
          dateLabel = dateLabel,
          category = LocalizedText(kk = "Facebook", ru = "Facebook"),
          summary = LocalizedText(kk = decodedMsg, ru = decodedMsg),
          imageUrl = imageUrl,
          articleUrl = permalink,
          isLiveFromWeb = true,
          videoUrl = videoUrl,
          publishedAtMillis = publishedAtMillis,
          mediaUrls = relayPhotos,
        )
      )
    }
  }

  private fun walkRelayMapForStories(
    value: Any?,
    inheritedTsSec: Long,
    inheritedPermalink: String?,
    pageUrl: String,
    ytUrlRegex: Regex,
    filterPhotos: (List<String>) -> List<String>,
    seenText: MutableSet<String>,
    results: MutableList<SchoolNewsItem>,
  ) {
    if (results.size >= 40 || value == null) return
    when (value) {
      is List<*> -> {
        value.forEach {
          walkRelayMapForStories(
            value = it,
            inheritedTsSec = inheritedTsSec,
            inheritedPermalink = inheritedPermalink,
            pageUrl = pageUrl,
            ytUrlRegex = ytUrlRegex,
            filterPhotos = filterPhotos,
            seenText = seenText,
            results = results,
          )
        }
      }
      is Map<*, *> -> {
        val localTs =
          ((value["creation_time"] as? Number)?.toLong()
            ?: (value["publish_time"] as? Number)?.toLong()
            ?: 0L)
            .takeIf { it in 1_000_000_000L..9_999_999_999L }
            ?: inheritedTsSec
        val localLink =
          ((value["permalink_url"] as? String)
            ?: (value["www_url"] as? String)
            ?: (value["url"] as? String)?.takeIf {
              it.contains("/posts/") ||
                it.contains("/permalink") ||
                it.contains("/videos/") ||
                it.contains("/reel/") ||
                it.contains("story_fbid=") ||
                it.contains("pfbid")
            })
            ?.trim()
            ?.takeIf { it.startsWith("http") }
            ?: inheritedPermalink

        // If this map looks like a story container (has attachments or creation_time or permalink alongside story/message),
        // harvest message + media from the subtree together so each post keeps its exact photo/video/date.
        val directMsgMap =
          (value["message"] as? Map<*, *>)
            ?: (value["story_message"] as? Map<*, *>)
        val nestedStoryMap = value["story"] as? Map<*, *>
        val nestedStoryMsgMap =
          (nestedStoryMap?.get("message") as? Map<*, *>)
            ?: (nestedStoryMap?.get("story_message") as? Map<*, *>)

        val isStoryContainer =
          (value.containsKey("attachments") ||
            value.containsKey("creation_time") ||
            value.containsKey("publish_time") ||
            value.containsKey("permalink_url") ||
            value.containsKey("comet_sections")) &&
            (directMsgMap != null || nestedStoryMsgMap != null)

        if (isStoryContainer) {
          val msgText =
            ((directMsgMap?.get("text") as? String)
              ?: (nestedStoryMsgMap?.get("text") as? String))
              ?.replace(Regex("\\s+"), " ")
              ?.trim()
              .orEmpty()
          val normMsgKey = msgText.replace(Regex("\\s+"), " ").trim().lowercase().take(72)
          if (msgText.length >= 20 && seenText.add(normMsgKey)) {
            val rawPhotos = mutableListOf<String>()
            val videos = mutableListOf<String>()
            var bestTs = localTs
            var bestPermalink = localLink

            fun collectSubtreeMedia(node: Any?) {
              when (node) {
                is List<*> -> node.forEach(::collectSubtreeMedia)
                is Map<*, *> -> {
                  if (bestTs == 0L) {
                    val t =
                      (node["creation_time"] as? Number)?.toLong()
                        ?: (node["publish_time"] as? Number)?.toLong()
                        ?: 0L
                    if (t in 1_000_000_000L..9_999_999_999L) bestTs = t
                  }
                  if (bestPermalink == null) {
                    val p =
                      (node["permalink_url"] as? String)
                        ?: (node["www_url"] as? String)
                    if (!p.isNullOrBlank() && p.startsWith("http")) bestPermalink = p
                  }
                  for (k in listOf("uri", "url", "src", "full_picture", "image_src")) {
                    val s = node[k] as? String
                    if (!s.isNullOrBlank() && s.startsWith("http")) rawPhotos.add(s)
                  }
                  for (vk in listOf(
                    "playable_url_quality_hd",
                    "playable_url",
                    "browser_native_hd_url",
                    "browser_native_sd_url",
                    "hd_src",
                    "sd_src",
                  )) {
                    val v = node[vk] as? String
                    if (!v.isNullOrBlank() && v.startsWith("http")) videos.add(v)
                  }
                  node.values.forEach(::collectSubtreeMedia)
                }
              }
            }
            collectSubtreeMedia(value)

            val relayPhotos = filterPhotos(rawPhotos)
            val videoUrl = videos.firstOrNull() ?: ytUrlRegex.find(msgText)?.value
            val imageUrl = relayPhotos.firstOrNull() ?: youtubeThumbnailUrl(videoUrl)
            val postUrl = bestPermalink ?: pageUrl
            val publishedAtMillis = if (bestTs > 0L) bestTs * 1000L else 0L
            val dateLabel =
              if (publishedAtMillis > 0L) formatNewsTimestamp(publishedAtMillis) else "Facebook"
            val title = if (msgText.length > 88) msgText.take(85).trimEnd() + "..." else msgText
            val stableSuffix = (postUrl + msgText.take(40)).hashCode().toUInt()

            results.add(
              SchoolNewsItem(
                id = "fb_json_${results.size}_$stableSuffix",
                title = LocalizedText(kk = title, ru = title),
                dateLabel = dateLabel,
                category = LocalizedText(kk = "Facebook", ru = "Facebook"),
                summary = LocalizedText(kk = msgText, ru = msgText),
                imageUrl = imageUrl,
                articleUrl = postUrl,
                isLiveFromWeb = true,
                videoUrl = videoUrl,
                publishedAtMillis = publishedAtMillis,
                mediaUrls = relayPhotos,
              )
            )
            return
          }
        }

        value.values.forEach { child ->
          walkRelayMapForStories(
            value = child,
            inheritedTsSec = localTs,
            inheritedPermalink = localLink,
            pageUrl = pageUrl,
            ytUrlRegex = ytUrlRegex,
            filterPhotos = filterPhotos,
            seenText = seenText,
            results = results,
          )
        }
      }
    }
  }

  internal fun extractHtmlImageUrls(
    htmlFragment: String,
    baseUrl: String,
    requireFbCdn: Boolean = false,
  ): List<String> {
    val lazyCandidates = linkedSetOf<String>()
    val standardCandidates = linkedSetOf<String>()

    val imgTagRegex = Regex("(?is)<img\\b[^>]*>")
    val lazyAttrRegex =
      Regex("(?is)\\b(?:data-lazy-src|data-src|data-original|data-url)=[\"']([^\"']+)[\"']")
    val plainSrcRegex = Regex("(?is)(?<![a-z0-9-])src=[\"']([^\"']+)[\"']")
    val srcsetRegex = Regex("(?is)\\b(?:data-srcset|srcset)=[\"']([^\"']+)[\"']")
    val bgStyleRegex =
      Regex("(?is)background(?:-image)?\\s*:\\s*url\\((?:&quot;|&#39;|[\"'])?([^)\"']+)(?:&quot;|&#39;|[\"'])?\\)")
    val skipTokenRegex =
      Regex("(?i)(?:^|[/._-])(logo|favicon|icon|avatar|emoji|spacer|pixel|sprite|placeholder|blank|loader|spinner|loading|transparent|empty|dummy|lazy|grey|gray|no[-_]?image|no[-_]?photo|thumb_empty|1px)(?:[/._-]|$|\\d+x\\d+)")

    fun bestFromSrcset(raw: String): String? =
      raw.split(",")
        .mapNotNull { entry -> entry.trim().split(Regex("\\s+")).firstOrNull()?.takeIf { it.isNotBlank() } }
        .lastOrNull()

    imgTagRegex.findAll(htmlFragment).forEach { tagMatch ->
      val tag = tagMatch.value
      val tagLazy = lazyAttrRegex.findAll(tag).map { it.groupValues[1] }.toList()
      val tagSrcset = srcsetRegex.findAll(tag).mapNotNull { bestFromSrcset(it.groupValues[1]) }.toList()
      lazyCandidates.addAll(tagLazy)
      lazyCandidates.addAll(tagSrcset)
      // On lazy-loaded CMS sites, plain src= alongside data-src/data-lazy-src is almost always a blank placeholder.
      if (tagLazy.isEmpty() && tagSrcset.isEmpty()) {
        plainSrcRegex.findAll(tag).forEach { m -> standardCandidates.add(m.groupValues[1]) }
      }
    }

    // Also inspect non-<img> tags (e.g. <source srcset>, <a data-src>, inline CSS background-image).
    lazyAttrRegex.findAll(htmlFragment).forEach { m -> lazyCandidates.add(m.groupValues[1]) }
    srcsetRegex.findAll(htmlFragment).forEach { m -> bestFromSrcset(m.groupValues[1])?.let(lazyCandidates::add) }
    bgStyleRegex.findAll(htmlFragment).forEach { m -> lazyCandidates.add(m.groupValues[1]) }

    val orderedRaw = (lazyCandidates + standardCandidates).distinct()

    return orderedRaw
      .mapNotNull { raw ->
        val decoded =
          raw.trim()
            .replace("&amp;", "&")
            .replace("\\3a ", ":", ignoreCase = true)
            .replace("\\/", "/")
        val resolved = resolveUrl(baseUrl, decoded)
        normalizeImageUrl(resolved)
      }
      .filter { url ->
        val lower = url.lowercase()
        !lower.startsWith("data:") &&
          !lower.endsWith(".svg") &&
          !lower.contains("/rsrc.php/") &&
          !lower.contains("static.xx") &&
          !lower.contains("emoji.php") &&
          !lower.contains("1x1") &&
          !lower.contains("blank.gif") &&
          !skipTokenRegex.containsMatchIn(lower) &&
          (!requireFbCdn || lower.contains("fbcdn") || lower.contains("scontent"))
      }
      .distinct()
      .toList()
  }

  private fun extractMetaProperty(html: String, propertyName: String): String? {
    val escaped = Regex.escape(propertyName)
    val forward =
      Regex("(?is)<meta[^>]+(?:property|name)=[\"']$escaped[\"'][^>]+content=[\"']([^\"']+)[\"']")
    val reverse =
      Regex("(?is)<meta[^>]+content=[\"']([^\"']+)[\"'][^>]+(?:property|name)=[\"']$escaped[\"']")
    return forward.find(html)?.groupValues?.getOrNull(1)
      ?: reverse.find(html)?.groupValues?.getOrNull(1)
  }

  private fun decodeJsonEscapes(raw: String): String {
    val sb = StringBuilder(raw.length)
    var i = 0
    while (i < raw.length) {
      val c = raw[i]
      if (c == '\\' && i + 1 < raw.length) {
        when (val next = raw[i + 1]) {
          'n' -> { sb.append('\n'); i += 2 }
          'r' -> { sb.append(' '); i += 2 }
          't' -> { sb.append(' '); i += 2 }
          '/' -> { sb.append('/'); i += 2 }
          '"' -> { sb.append('"'); i += 2 }
          '\\' -> { sb.append('\\'); i += 2 }
          'u' -> {
            if (i + 5 < raw.length) {
              val code = raw.substring(i + 2, i + 6).toIntOrNull(16)
              if (code != null) {
                sb.append(code.toChar())
                i += 6
              } else {
                sb.append(c); i++
              }
            } else {
              sb.append(c); i++
            }
          }
          else -> { sb.append(next); i += 2 }
        }
      } else {
        sb.append(c)
        i++
      }
    }
    return sb.toString()
  }

  internal fun discoverFeedLinksFromHtml(html: String, baseUrl: String): List<String> {
    val feedRegex =
      Regex(
        "(?is)<link[^>]+type=[\"']application/(?:rss|atom)\\+xml[\"'][^>]+href=[\"']([^\"']+)[\"']",
      )
    val revFeedRegex =
      Regex(
        "(?is)<link[^>]+href=[\"']([^\"']+)[\"'][^>]+type=[\"']application/(?:rss|atom)\\+xml[\"']",
      )
    return (feedRegex.findAll(html).map { it.groupValues[1] } +
        revFeedRegex.findAll(html).map { it.groupValues[1] })
      .mapNotNull { resolveUrl(baseUrl, it.trim()) }
      .distinct()
      .toList()
  }

  internal fun parseRssOrAtomFeed(xml: String, feedUrl: String): List<SchoolNewsItem> {
    if (!xml.contains("<rss", ignoreCase = true) &&
      !xml.contains("<feed", ignoreCase = true) &&
      !xml.contains("<item", ignoreCase = true) &&
      !xml.contains("<entry", ignoreCase = true)
    ) {
      return emptyList()
    }

    val results = mutableListOf<SchoolNewsItem>()
    val ytUrlRegex = Regex("https?://(?:www\\.|m\\.)?(?:youtube\\.com/[^\\s\"'<>]+|youtu\\.be/[^\\s\"'<>]+)")
    val imgInHtmlRegex = Regex("(?is)<img[^>]+src=[\"']([^\"']+)[\"']")
    val mediaTagRegex = Regex("(?is)<(?:enclosure|media:content|media:thumbnail)\\b([^>]+)>")
    val urlAttrRegex = Regex("(?is)\\burl=[\"']([^\"']+)[\"']")
    val typeAttrRegex = Regex("(?is)\\btype=[\"']([^\"']+)[\"']")
    val videoSrcRegex = Regex("(?is)<(?:video|source)[^>]+src=[\"']([^\"']+)[\"']")

    val isAtom = !xml.contains("<item", ignoreCase = true) && xml.contains("<entry", ignoreCase = true)
    val itemRegex =
      if (isAtom) Regex("(?is)<entry\\b[^>]*>(.*?)</entry>")
      else Regex("(?is)<item\\b[^>]*>(.*?)</item>")

    itemRegex.findAll(xml).forEachIndexed { idx, match ->
      if (results.size >= 20) return@forEachIndexed
      val block = match.groupValues[1]

      val rawTitle = extractXmlTag(block, "title")?.let { cleanText(it) }.orEmpty()
      val rawDesc =
        (extractXmlTag(block, "content:encoded")
          ?: extractXmlTag(block, "content")
          ?: extractXmlTag(block, "description")
          ?: extractXmlTag(block, "summary"))
          .orEmpty()
      val cleanDesc = cleanText(rawDesc).ifBlank { rawTitle }
      val title = rawTitle.ifBlank { cleanDesc.take(88) }
      if (title.length < 6) return@forEachIndexed

      val rawLink =
        if (isAtom) {
          Regex("(?is)<link[^>]+href=[\"']([^\"']+)[\"']").find(block)?.groupValues?.getOrNull(1)
            ?: extractXmlTag(block, "id")
        } else {
          extractXmlTag(block, "link")
            ?: extractXmlTag(block, "guid")?.takeIf { it.startsWith("http") }
        }
      val articleUrl = rawLink?.let { resolveUrl(feedUrl, it.trim()) } ?: feedUrl

      val rawDate =
        (extractXmlTag(block, "pubDate")
          ?: extractXmlTag(block, "published")
          ?: extractXmlTag(block, "updated")
          ?: extractXmlTag(block, "dc:date"))
          .orEmpty()
      val publishedAtMillis = parseRssTimestampMillis(rawDate)
      val dateLabel = formatRssDateLabel(rawDate)

      val rawCat =
        (extractXmlTag(block, "category")
          ?: Regex("(?is)<category[^>]+term=[\"']([^\"']+)[\"']").find(block)?.groupValues?.getOrNull(1))
          ?.let { cleanText(it) }
          ?.takeIf { it.isNotBlank() }
          ?: "RSS"

      val mediaImages = linkedSetOf<String>()
      var enclosureVideoUrl: String? = null
      mediaTagRegex.findAll(block).forEach { tagMatch ->
        val attrs = tagMatch.groupValues[1]
        val rawMediaUrl = urlAttrRegex.find(attrs)?.groupValues?.getOrNull(1)?.replace("&amp;", "&")
        val resolved = rawMediaUrl?.let { resolveUrl(feedUrl, it) } ?: return@forEach
        val mime = typeAttrRegex.find(attrs)?.groupValues?.getOrNull(1).orEmpty().lowercase()
        val lowerUrl = resolved.lowercase()
        if (mime.startsWith("video/") || lowerUrl.endsWith(".mp4") || lowerUrl.endsWith(".m3u8") || lowerUrl.endsWith(".webm")) {
          if (enclosureVideoUrl == null) enclosureVideoUrl = resolved
        } else {
          normalizeImageUrl(resolved)?.let { mediaImages.add(it) }
        }
      }
      mediaImages.addAll(extractHtmlImageUrls(rawDesc, articleUrl))

      val videoUrl =
        enclosureVideoUrl
          ?: videoSrcRegex.find(rawDesc)?.groupValues?.getOrNull(1)?.let { resolveUrl(articleUrl, it.replace("&amp;", "&")) }
          ?: ytUrlRegex.find(rawDesc)?.value
          ?: ytUrlRegex.find(articleUrl)?.value
      val imageUrl = mediaImages.firstOrNull() ?: youtubeThumbnailUrl(videoUrl)

      results.add(
        SchoolNewsItem(
          id = "rss_${idx}_${articleUrl.hashCode()}",
          title = LocalizedText(kk = title, ru = title),
          dateLabel = dateLabel,
          category = LocalizedText(kk = rawCat, ru = rawCat),
          summary = LocalizedText(kk = cleanDesc, ru = cleanDesc),
          imageUrl = imageUrl,
          articleUrl = articleUrl,
          isLiveFromWeb = true,
          videoUrl = videoUrl,
          publishedAtMillis = publishedAtMillis,
          mediaUrls = mediaImages.toList(),
        )
      )
    }

    return results
  }

  internal fun parseWpJsonPosts(jsonText: String, baseUrl: String): List<SchoolNewsItem> {
    val array = runCatching { JsonMiniParser(jsonText).parseArray() }.getOrNull() ?: return emptyList()
    val results = mutableListOf<SchoolNewsItem>()
    val ytUrlRegex = Regex("https?://(?:www\\.|m\\.)?(?:youtube\\.com/[^\\s\"'<>]+|youtu\\.be/[^\\s\"'<>]+)")
    val imgInHtmlRegex = Regex("(?is)<img[^>]+src=[\"']([^\"']+)[\"']")
    val videoSrcRegex = Regex("(?is)<(?:video|source)[^>]+src=[\"']([^\"']+)[\"']")

    array.forEachIndexed { idx, entry ->
      if (results.size >= 20) return@forEachIndexed
      val obj = entry as? Map<*, *> ?: return@forEachIndexed
      val titleHtml = ((obj["title"] as? Map<*, *>)?.get("rendered") as? String).orEmpty()
      val title = cleanText(titleHtml)
      if (title.length < 4) return@forEachIndexed

      val excerptHtml = ((obj["excerpt"] as? Map<*, *>)?.get("rendered") as? String).orEmpty()
      val contentHtml = ((obj["content"] as? Map<*, *>)?.get("rendered") as? String).orEmpty()
      val fullClean = cleanText(contentHtml)
      val excerptClean = cleanText(excerptHtml)
      val summary =
        when {
          fullClean.length > excerptClean.length + 20 -> fullClean
          excerptClean.isNotBlank() -> excerptClean
          else -> title
        }
      val link = (obj["link"] as? String)?.trim().orEmpty().ifBlank { baseUrl }
      val rawDate = (obj["date"] as? String).orEmpty()
      val publishedAtMillis = parseIsoTimestampMillis(rawDate)
      val dateLabel = rawDate.take(10).takeIf { it.isNotBlank() } ?: "kuikenmektep.edu.kz"

      val embedded = obj["_embedded"] as? Map<*, *>
      val mediaList = embedded?.get("wp:featuredmedia") as? List<*>
      val firstMediaObj = mediaList?.firstOrNull() as? Map<*, *>
      val sizedImg =
        ((firstMediaObj?.get("media_details") as? Map<*, *>)?.get("sizes") as? Map<*, *>)
          ?.let { sizes ->
            ((sizes["large"] as? Map<*, *>)?.get("source_url") as? String)
              ?: ((sizes["medium_large"] as? Map<*, *>)?.get("source_url") as? String)
          }
      val featuredUrl =
        normalizeImageUrl((firstMediaObj?.get("source_url") as? String) ?: sizedImg)

      val mediaImages = linkedSetOf<String>()
      if (featuredUrl != null) mediaImages.add(featuredUrl)
      mediaImages.addAll(extractHtmlImageUrls(contentHtml, link))

      val videoUrl =
        videoSrcRegex.find(contentHtml)?.groupValues?.getOrNull(1)?.let { resolveUrl(link, it.replace("&amp;", "&")) }
          ?: ytUrlRegex.find(contentHtml)?.value
          ?: ytUrlRegex.find(excerptHtml)?.value
      val imageUrl =
        featuredUrl
          ?: mediaImages.firstOrNull()
          ?: youtubeThumbnailUrl(videoUrl)

      results.add(
        SchoolNewsItem(
          id = "wp_${obj["id"] ?: idx}",
          title = LocalizedText(kk = title, ru = title),
          dateLabel = dateLabel,
          category = LocalizedText(kk = "Мектеп сайты", ru = "Сайт школы"),
          summary = LocalizedText(kk = summary, ru = summary),
          imageUrl = imageUrl,
          articleUrl = link,
          isLiveFromWeb = true,
          videoUrl = videoUrl,
          publishedAtMillis = publishedAtMillis,
          mediaUrls = mediaImages.toList(),
        )
      )
    }

    return results
  }

  private fun extractXmlTag(block: String, tagName: String): String? {
    val escaped = Regex.escape(tagName)
    val regex = Regex("(?is)<$escaped\\b[^>]*>(.*?)</$escaped>")
    val inner = regex.find(block)?.groupValues?.getOrNull(1)?.trim() ?: return null
    val cdataRegex = Regex("(?is)^<!\\[CDATA\\[(.*?)\\]\\]>$")
    return cdataRegex.find(inner)?.groupValues?.getOrNull(1)?.trim() ?: inner
  }

  private fun formatRssDateLabel(rawDate: String): String {
    val isoMatch = Regex("\\d{4}-\\d{2}-\\d{2}").find(rawDate)
    if (isoMatch != null) return isoMatch.value
    val rfcMatch = Regex("(\\d{1,2}\\s+[A-Za-z]{3}\\s+\\d{4})").find(rawDate)
    if (rfcMatch != null) return rfcMatch.value
    return rawDate.trim().take(16).ifBlank { "RSS" }
  }

  internal fun parseHtmlNews(html: String, baseUrl: String): List<SchoolNewsItem> {
    val results = mutableListOf<SchoolNewsItem>()
    val seenUrls = mutableSetOf<String>()

    val articleRegex = Regex("(?is)<article[^>]*>(.*?)</article>")
    val cardDivRegex =
      Regex("(?is)<(?:div|li)[^>]+class=[\"'][^\"']*(?:news|post|article|card|entry)[^\"']*[\"'][^>]*>(.*?)</(?:div|li)>")
    val linkRegex = Regex("(?is)<a[^>]+href=[\"']([^\"']+)[\"'][^>]*>(.*?)</a>")
    val pRegex = Regex("(?is)<p[^>]*>(.*?)</p>")
    val imgRegex = Regex("(?is)<img[^>]+src=[\"']([^\"']+)[\"']")
    val timeAttrRegex = Regex("(?is)<time[^>]+datetime=[\"']([^\"']+)[\"']")
    val dateRegex = Regex("(\\d{2}[./-]\\d{2}[./-]\\d{4}|\\d{4}-\\d{2}-\\d{2})")
    val ytUrlRegex = Regex("https?://(?:www\\.|m\\.)?(?:youtube\\.com/[^\\s\"'<>]+|youtu\\.be/[^\\s\"'<>]+)")

    val blocks =
      (articleRegex.findAll(html).map { it.groupValues[1] } +
          cardDivRegex.findAll(html).map { it.groupValues[1] })
        .toList()
    for ((idx, block) in blocks.withIndex()) {
      val linkMatch = linkRegex.findAll(block).firstOrNull { match ->
        val txt = cleanText(match.groupValues[2])
        txt.length >= 14
      } ?: continue

      val rawHref = linkMatch.groupValues[1].trim()
      val fullUrl = resolveUrl(baseUrl, rawHref) ?: continue
      if (!seenUrls.add(fullUrl)) continue

      val title = cleanText(linkMatch.groupValues[2])
      if (title.length < 12) continue

      val blockImages = extractHtmlImageUrls(block, baseUrl)
      val imgUrl = blockImages.firstOrNull()
      val timeAttr = timeAttrRegex.find(block)?.groupValues?.getOrNull(1)
      val dateMatchText = dateRegex.find(block)?.value
      val publishedAtMillis =
        parseIsoTimestampMillis(timeAttr).takeIf { it > 0L }
          ?: parseDateLabelToMillis(dateMatchText ?: cleanText(block))
      val dateText =
        dateMatchText
          ?: if (publishedAtMillis > 0L) formatNewsTimestamp(publishedAtMillis, includeTime = false)
          else ""

      val pExcerpt =
        pRegex
          .findAll(block)
          .map { cleanText(it.groupValues[1]) }
          .filter { it.length >= 16 && !it.equals(title, ignoreCase = true) }
          .joinToString(" ")
          .trim()
      val fallbackText =
        cleanText(block)
          .replace(title, "")
          .let { if (dateMatchText != null) it.replace(dateMatchText, "") else it }
          .trim()
      val summaryText =
        when {
          pExcerpt.isNotBlank() -> pExcerpt
          fallbackText.length >= 20 -> fallbackText.take(400)
          else -> title
        }
      val videoUrl = ytUrlRegex.find(block)?.value

      results.add(
        SchoolNewsItem(
          id = "live_art_$idx",
          title = LocalizedText(kk = title, ru = title),
          dateLabel = dateText,
          category = LocalizedText(kk = "Жаңалық", ru = "Новость"),
          summary = LocalizedText(kk = summaryText, ru = summaryText),
          imageUrl = imgUrl,
          articleUrl = fullUrl,
          isLiveFromWeb = true,
          videoUrl = videoUrl,
          publishedAtMillis = publishedAtMillis,
          mediaUrls = blockImages,
        )
      )
      if (results.size >= 10) return results
    }

    val allLinks = linkRegex.findAll(html)
    var index = 0
    for (match in allLinks) {
      val rawHref = match.groupValues[1].trim()
      val text = cleanText(match.groupValues[2])
      if (text.length < 22 || text.length > 160) continue
      val lowerHref = rawHref.lowercase()
      if (
        lowerHref.startsWith("#") ||
          lowerHref.startsWith("mailto:") ||
          lowerHref.startsWith("tel:") ||
          lowerHref.contains("login")
      ) {
        continue
      }
      val fullUrl = resolveUrl(baseUrl, rawHref) ?: continue
      if (!fullUrl.contains("kuikenmektep.edu.kz")) continue
      if (!seenUrls.add(fullUrl)) continue

      results.add(
        SchoolNewsItem(
          id = "live_link_${index++}",
          title = LocalizedText(kk = text, ru = text),
          dateLabel = "",
          category = LocalizedText(kk = "Портал", ru = "Портал"),
          summary = LocalizedText(kk = text, ru = text),
          imageUrl = null,
          articleUrl = fullUrl,
          isLiveFromWeb = true,
        )
      )
      if (results.size >= 10) break
    }

    return results
  }

  private suspend fun enrichSiteArticles(
    items: List<SchoolNewsItem>,
    mobileUa: String,
    acceptLang: String,
  ): List<SchoolNewsItem> = coroutineScope {
    val pRegex = Regex("(?is)<p[^>]*>(.*?)</p>")
    val timeAttrRegex = Regex("(?is)<time[^>]+datetime=[\"']([^\"']+)[\"']")
    val dateRegex = Regex("(\\d{2}[./-]\\d{2}[./-]\\d{4}|\\d{4}-\\d{2}-\\d{2})")
    val videoSrcRegex = Regex("(?is)<(?:video|source)[^>]+src=[\"']([^\"']+)[\"']")
    val ytUrlRegex =
      Regex("https?://(?:www\\.|m\\.)?(?:youtube\\.com/(?:embed/|watch\\?v=|shorts/)[^\\s\"'<>]+|youtu\\.be/[^\\s\"'<>]+)")
    val mainBodyRegex =
      Regex("(?is)<(?:article|main)[^>]*>(.*?)</(?:article|main)>")

    items.mapIndexed { idx, item ->
      async(Dispatchers.IO) {
        if (idx >= 10 || !item.articleUrl.startsWith("http") || item.articleUrl.contains("facebook.com", ignoreCase = true)) {
          return@async item
        }
        try {
          val req =
            Request.Builder()
              .url(item.articleUrl)
              .cacheControl(CacheControl.FORCE_NETWORK)
              .header("User-Agent", mobileUa)
              .header("Accept-Language", acceptLang)
              .header("Cache-Control", "no-cache, no-store, max-age=0")
              .build()
          httpClient.newCall(req).execute().use { resp ->
            val pageHtml = resp.body?.string().orEmpty()
            if (!resp.isSuccessful || pageHtml.isBlank()) return@use item

            val contentScope = mainBodyRegex.find(pageHtml)?.groupValues?.getOrNull(1) ?: pageHtml
            val paragraphs =
              pRegex
                .findAll(contentScope)
                .map { cleanText(it.groupValues[1]) }
                .filter { p ->
                  p.length >= 28 &&
                    !p.contains("cookie", ignoreCase = true) &&
                    !p.contains("барлық құқықтар", ignoreCase = true) &&
                    !p.contains("все права защищены", ignoreCase = true)
                }
                .distinct()
                .take(8)
                .toList()
            val richBody = paragraphs.joinToString("\n\n").trim()

            val ogImg =
              (extractMetaProperty(pageHtml, "og:image:secure_url")
                ?: extractMetaProperty(pageHtml, "og:image")
                ?: extractMetaProperty(pageHtml, "twitter:image"))?.let {
                normalizeImageUrl(resolveUrl(item.articleUrl, it))
              }
            val pagePhotos =
              (listOfNotNull(normalizeImageUrl(item.imageUrl), ogImg) +
                  item.mediaUrls.mapNotNull { normalizeImageUrl(it) } +
                  extractHtmlImageUrls(contentScope, item.articleUrl))
                .distinct()
                .take(12)

            val richVideo =
              item.videoUrl
                ?: videoSrcRegex.find(contentScope)?.groupValues?.getOrNull(1)?.let {
                  resolveUrl(item.articleUrl, it.replace("&amp;", "&"))
                }
                ?: ytUrlRegex.find(contentScope)?.value

            val metaPub =
              extractMetaProperty(pageHtml, "article:published_time")
                ?: timeAttrRegex.find(contentScope)?.groupValues?.getOrNull(1)
            val pageTs =
              parseIsoTimestampMillis(metaPub).takeIf { it > 0L }
                ?: dateRegex.find(contentScope)?.value?.let { parseDateLabelToMillis(it) }
                ?: item.publishedAtMillis
            val updatedDateLabel =
              when {
                item.dateLabel.isNotBlank() -> item.dateLabel
                pageTs > 0L -> formatNewsTimestamp(pageTs, includeTime = false)
                else -> ""
              }
            val finalSummary =
              if (richBody.length > item.summary.kk.length) {
                LocalizedText(kk = richBody, ru = richBody)
              } else {
                item.summary
              }

            item.copy(
              dateLabel = updatedDateLabel,
              summary = finalSummary,
              imageUrl = pagePhotos.firstOrNull() ?: youtubeThumbnailUrl(richVideo),
              videoUrl = richVideo,
              publishedAtMillis = pageTs,
              mediaUrls = pagePhotos,
            )
          }
        } catch (_: Exception) {
          item
        }
      }
    }.awaitAll()
  }

  private fun resolveUrl(baseUrl: String, href: String): String? {
    if (href.isBlank()) return null
    val baseOrigin =
      Regex("^(https?://[^/]+)").find(baseUrl)?.groupValues?.getOrNull(1)
        ?: BASE_URL.trimEnd('/')
    return when {
      href.startsWith("https://", ignoreCase = true) ||
        href.startsWith("http://", ignoreCase = true) -> href
      href.startsWith("//") -> "https:$href"
      href.startsWith("/") -> "$baseOrigin$href"
      else -> "${baseUrl.trimEnd('/')}/$href"
    }
  }

  private fun cleanText(rawHtml: String): String {
    val stripped = rawHtml.replace(Regex("(?is)<[^>]+>"), " ")
    val decoded =
      try {
        HtmlCompat.fromHtml(stripped, HtmlCompat.FROM_HTML_MODE_LEGACY).toString()
      } catch (_: Throwable) {
        stripped
          .replace("&quot;", "\"")
          .replace("&amp;", "&")
          .replace("&laquo;", "«")
          .replace("&raquo;", "»")
          .replace("&nbsp;", " ")
      }
    return decoded.replace(Regex("\\s+"), " ").trim()
  }

  suspend fun fetchOnlineClockOffsetMs(): OnlineClockResult =
    withContext(Dispatchers.IO) {
      val timeEndpoints = listOf(BASE_URL, "https://www.google.com/generate_204")
      for (url in timeEndpoints) {
        try {
          val request =
            Request.Builder()
              .url(url)
              .head()
              .header("Cache-Control", "no-cache")
              .build()
          val t0 = System.currentTimeMillis()
          httpClient.newCall(request).execute().use { response ->
            val t1 = System.currentTimeMillis()
            val serverDate = response.headers.getDate("Date")
            if (serverDate != null) {
              val localMidpoint = (t0 + t1) / 2L
              return@withContext OnlineClockResult(
                offsetMs = serverDate.time - localMidpoint,
                isOnlineSynced = true,
              )
            }
          }
        } catch (_: Exception) {
          // Try next endpoint or fall back to device time
        }
      }
      OnlineClockResult(offsetMs = 0L, isOnlineSynced = false)
    }

  fun buildSchoolCalendar(offsetMs: Long, isOnlineSynced: Boolean): Calendar {
    return if (isOnlineSynced) {
      Calendar.getInstance(TimeZone.getTimeZone("GMT+05:00")).apply {
        timeInMillis = System.currentTimeMillis() + offsetMs
      }
    } else {
      Calendar.getInstance()
    }
  }

  fun computeLiveBellSummary(
    now: Calendar = Calendar.getInstance(),
    isOnlineTime: Boolean = false,
    firstShift: List<BellPeriod> = firstShiftPeriods,
    secondShift: List<BellPeriod> = secondShiftPeriods,
  ): LiveBellSummary {
    val dayOfWeek = now.get(Calendar.DAY_OF_WEEK)
    val hour = now.get(Calendar.HOUR_OF_DAY)
    val minute = now.get(Calendar.MINUTE)
    val second = now.get(Calendar.SECOND)
    val totalMinutes = hour * 60 + minute
    val timeFormatted = "%02d:%02d:%02d".format(hour, minute, second)

    // Determine active shift based on time of day (before 13:25 -> First shift, otherwise Second shift)
    val activeShift = if (totalMinutes < 13 * 60 + 25) SchoolShift.FIRST else SchoolShift.SECOND

    if (dayOfWeek == Calendar.SATURDAY || dayOfWeek == Calendar.SUNDAY) {
      return LiveBellSummary(
        status = BellStatus.WEEKEND,
        activeShift = activeShift,
        currentPeriod = null,
        nextPeriod = null,
        minutesRemaining = 0,
        progressFraction = 0f,
        currentTimeFormatted = timeFormatted,
        isOnlineTime = isOnlineTime,
        dayOfWeek = dayOfWeek,
      )
    }

    val periods =
      (if (activeShift == SchoolShift.FIRST) firstShift else secondShift)
        .sortedBy { it.startTotalMinutes }

    val activePeriod =
      periods.firstOrNull { totalMinutes in it.startTotalMinutes until it.endTotalMinutes }
    if (activePeriod != null) {
      val duration = (activePeriod.endTotalMinutes - activePeriod.startTotalMinutes).coerceAtLeast(1)
      val elapsed = (totalMinutes - activePeriod.startTotalMinutes).coerceIn(0, duration)
      val remaining = (activePeriod.endTotalMinutes - totalMinutes).coerceAtLeast(1)
      return LiveBellSummary(
        status = BellStatus.ACTIVE_LESSON,
        activeShift = activeShift,
        currentPeriod = activePeriod,
        nextPeriod = periods.firstOrNull { it.lessonNumber == activePeriod.lessonNumber + 1 },
        minutesRemaining = remaining,
        progressFraction = elapsed.toFloat() / duration.toFloat(),
        currentTimeFormatted = timeFormatted,
        isOnlineTime = isOnlineTime,
        dayOfWeek = dayOfWeek,
      )
    }

    val nextPeriod = periods.firstOrNull { it.startTotalMinutes > totalMinutes }
    if (nextPeriod != null) {
      val prevPeriod = periods.lastOrNull { it.endTotalMinutes <= totalMinutes }
      if (prevPeriod != null) {
        val breakDuration = (nextPeriod.startTotalMinutes - prevPeriod.endTotalMinutes).coerceAtLeast(1)
        val elapsed = (totalMinutes - prevPeriod.endTotalMinutes).coerceIn(0, breakDuration)
        val remaining = (nextPeriod.startTotalMinutes - totalMinutes).coerceAtLeast(1)
        return LiveBellSummary(
          status = BellStatus.BREAK,
          activeShift = activeShift,
          currentPeriod = null,
          nextPeriod = nextPeriod,
          minutesRemaining = remaining,
          progressFraction = elapsed.toFloat() / breakDuration.toFloat(),
          currentTimeFormatted = timeFormatted,
          isOnlineTime = isOnlineTime,
          dayOfWeek = dayOfWeek,
        )
      } else {
        val remaining = (nextPeriod.startTotalMinutes - totalMinutes).coerceAtLeast(1)
        return LiveBellSummary(
          status = BellStatus.BEFORE_SCHOOL,
          activeShift = activeShift,
          currentPeriod = null,
          nextPeriod = nextPeriod,
          minutesRemaining = remaining,
          progressFraction = 0f,
          currentTimeFormatted = timeFormatted,
          isOnlineTime = isOnlineTime,
          dayOfWeek = dayOfWeek,
        )
      }
    }

    return LiveBellSummary(
      status = BellStatus.AFTER_SCHOOL,
      activeShift = activeShift,
      currentPeriod = null,
      nextPeriod = null,
      minutesRemaining = 0,
      progressFraction = 1f,
      currentTimeFormatted = timeFormatted,
      isOnlineTime = isOnlineTime,
      dayOfWeek = dayOfWeek,
    )
  }
}
