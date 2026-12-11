package com.example.data

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.model.LocalizedText
import com.example.model.SchoolNewsItem
import java.net.URLEncoder
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import kotlin.coroutines.resume

/**
 * Extracts rendered public posts from https://www.facebook.com/<pageId> using an offscreen
 * WebView configured for low memory & software rendering, scrolling across multiple ticks to
 * collect recent and older posts while protecting against Chromium renderer crashes.
 */
object FacebookWebViewExtractor {
  private const val DESKTOP_CHROME_UA =
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
  private const val MOBILE_CHROME_UA =
    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

  private const val CRASH_COOLDOWN_MS = 600_000L
  private const val VIEW_WIDTH = 540
  private const val VIEW_HEIGHT = 1280

  private val scrapeMutex = Mutex()
  @Volatile private var rendererCooldownUntilElapsedMs: Long = 0L

  private data class WebAttemptOutcome(
    val items: List<SchoolNewsItem>,
    val rendererCrashed: Boolean,
  )

  private const val PREPARE_AND_SCROLL_JS = """
    (function() {
      try {
        var closeBtns = document.querySelectorAll(
          '[role="dialog"] [aria-label="Close"], [role="dialog"] [aria-label="Жабу"], [role="dialog"] [aria-label="Закрыть"], div[aria-label="Close"][role="button"]'
        );
        for (var i = 0; i < closeBtns.length; i++) {
          try { closeBtns[i].click(); } catch (_) {}
        }
        var buttons = document.querySelectorAll('div[role="article"] div[role="button"], article div[role="button"]');
        for (var b = 0; b < buttons.length; b++) {
          var btn = buttons[b];
          if (btn.closest && btn.closest('a')) continue;
          var label = (btn.innerText || btn.textContent || '').trim();
          if (/^(See more|Толығырақ|Ещё|Показать полностью)$/i.test(label)) {
            try { btn.click(); } catch (_) {}
          }
        }
      } catch (_) {}
    })();
  """

  private const val SCROLL_DOWN_JS = """
    (function() {
      try {
        window.scrollBy(0, 1200);
        if (document.documentElement) document.documentElement.scrollTop += 1200;
        if (document.body) document.body.scrollTop += 1200;
        var scrollables = document.querySelectorAll('.uiScrollableAreaWrap, [style*="overflow"]');
        for (var i = 0; i < scrollables.length; i++) {
          var s = scrollables[i];
          if (s.scrollHeight > s.clientHeight + 40) {
            s.scrollTop += 1100;
          }
        }
      } catch (_) {}
    })();
  """

  // Collect only compact Relay JSON <script> tags containing posts (capped well below 1MB Binder IPC limit)
  private const val EXTRACT_RELAY_SCRIPTS_JS = """
    (function() {
      try {
        var scripts = document.querySelectorAll('script[type="application/json"]');
        var out = [];
        var total = 0;
        for (var i = 0; i < scripts.length; i++) {
          var txt = scripts[i].textContent || '';
          if (txt.length < 40 || txt.length > 140000) continue;
          if (txt.indexOf('"message"') === -1 && txt.indexOf('"story_message"') === -1) continue;
          if (total + txt.length > 180000) break;
          out.push('<script type="application/json">' + txt + '</script>');
          total += txt.length;
        }
        return out.join('\n');
      } catch (_) {
        return '';
      }
    })();
  """

  private const val EXTRACT_JS = """
    (function() {
      try {
        var results = [];
        var seen = {};
        var containers = Array.prototype.slice.call(
          document.querySelectorAll(
            'div[data-pagelet^="FeedUnit"], div[role="article"], article, div.userContentWrapper, div._1dwg, div[data-ft], div[data-tracking-duration-id]'
          )
        );
        for (var i = 0; i < containers.length && results.length < 36; i++) {
          var el = containers[i];
          if (!el) continue;
          if (el.closest && el.closest('[role="dialog"]')) continue;
          if (el.parentElement && el.parentElement.closest &&
              el.parentElement.closest('div[data-pagelet^="FeedUnit"], div[role="article"], article')) {
            continue;
          }

          var msgNodes = el.querySelectorAll(
            'div[data-ad-preview="message"], div[data-testid="post_message"], div.userContent, p'
          );
          var parts = [];
          var takenNodes = [];
          for (var m = 0; m < msgNodes.length; m++) {
            var node = msgNodes[m];
            var isNested = false;
            for (var pIdx = 0; pIdx < takenNodes.length; pIdx++) {
              if (takenNodes[pIdx].contains(node)) { isNested = true; break; }
            }
            if (isNested) continue;
            var t = (node.innerText || node.textContent || '').trim();
            if (t.length >= 12) {
              takenNodes.push(node);
              parts.push(t);
            }
          }
          if (parts.length === 0) {
            var dirNodes = el.querySelectorAll('div[dir="auto"], span[dir="auto"]');
            for (var d = 0; d < dirNodes.length; d++) {
              var dn = dirNodes[d];
              if (dn.closest && dn.closest('a[role="link"]')) continue;
              var dnNested = false;
              for (var tIdx = 0; tIdx < takenNodes.length; tIdx++) {
                if (takenNodes[tIdx].contains(dn)) { dnNested = true; break; }
              }
              if (dnNested) continue;
              var dt = (dn.innerText || dn.textContent || '').trim();
              if (dt.length >= 18 &&
                  !/^(Like|Comment|Share|Reply|See more|Ұнады|Пікір|Бөлісу|Жауап беру|Нравится|Комментировать|Поделиться|Ещё)$/i.test(dt)) {
                takenNodes.push(dn);
                parts.push(dt);
              }
            }
          }
          var text = parts.join(' ').replace(/\s+/g, ' ').trim();
          if (text.length < 16) continue;
          var key = text.slice(0, 72);
          if (seen[key]) continue;
          seen[key] = true;

          var postLink = '';
          var links = el.querySelectorAll('a[href]');
          for (var l = 0; l < links.length; l++) {
            var href = links[l].getAttribute('href') || '';
            if (/(\/posts\/|story_fbid=|\/permalink|\/videos\/|\/reel\/|pfbid)/i.test(href)) {
              postLink = href;
              break;
            }
          }

          var utime = 0;
          var timeText = '';
          var abbr = el.querySelector('abbr[data-utime], abbr, time[datetime]');
          if (abbr) {
            var rawU = abbr.getAttribute('data-utime');
            if (rawU && /^\d{9,12}$/.test(rawU)) utime = parseInt(rawU, 10);
            var dtAttr = abbr.getAttribute('datetime') || '';
            timeText = dtAttr || (abbr.innerText || abbr.textContent || '').trim();
          }
          if (!timeText && utime === 0) {
            for (var tl = 0; tl < links.length; tl++) {
              var aria = (links[tl].getAttribute('aria-label') || '').trim();
              var txt = (links[tl].innerText || links[tl].textContent || '').replace(/\s+/g, ' ').trim();
              if (aria && /\d/.test(aria) && aria.length <= 48 &&
                  /(just now|қазір|мин|сағ|күн|апта|ч|дн|h\b|m\b|d\b|w\b|кеше|бүгін|вчера|сегодня|yesterday|202\d|қаңтар|ақпан|наурыз|сәуір|мамыр|маусым|шілде|тамыз|қыркүйек|қазан|қараша|желтоқсан|январ|феврал|март|апрел|мая|июн|июл|август|сентябр|октябр|ноябр|декабр|jan|feb|mar|apr|may|jun|jul|aug|sep|oct|nov|dec)/i.test(aria)) {
                timeText = aria;
                break;
              }
              if (txt && txt.length <= 36 &&
                  /(\d+\s*(h|m|d|w|сағ|мин|күн|апта|ч|дн)|yesterday|кеше|вчера|бүгін|сегодня|just now|қазір|202\d)/i.test(txt)) {
                timeText = txt;
                break;
              }
            }
          }

          var imgs = [];
          var imgEls = el.querySelectorAll('img[src]');
          for (var g = 0; g < imgEls.length; g++) {
            var src = imgEls[g].getAttribute('src') || '';
            if (/(fbcdn|scontent)/i.test(src) && !/(emoji|rsrc\.php|static\.xx|32x32|40x40|48x48|50x50|60x60)/i.test(src)) {
              if (imgs.indexOf(src) === -1) imgs.push(src);
            }
          }

          var videoUrl = '';
          var vidEl = el.querySelector('video[src], video source[src]');
          if (vidEl) videoUrl = vidEl.getAttribute('src') || '';
          if (!videoUrl) {
            for (var vl = 0; vl < links.length; vl++) {
              var vh = links[vl].getAttribute('href') || '';
              if (/youtu\.be\/|youtube\.com\/(watch|shorts|live)/i.test(vh)) {
                videoUrl = vh;
                break;
              }
            }
          }

          results.push({
            text: text,
            href: postLink,
            utime: utime,
            timeText: timeText,
            images: imgs,
            videoUrl: videoUrl
          });
        }
        return JSON.stringify(results);
      } catch (e) {
        return "[]";
      }
    })();
  """

  @SuppressLint("SetJavaScriptEnabled")
  suspend fun fetchPublicFacebookItems(
    context: Context,
    pageId: String,
    repository: SchoolRepository,
    diagnostics: MutableList<String>,
    targetMinPosts: Int = 10,
    maxScrollSteps: Int = 7,
  ): List<SchoolNewsItem> {
    if (DeviceRuntimeEnv.isEmulatorEnvironment()) {
      diagnostics.add("FB WebView skipped: emulator environment")
      return emptyList()
    }
    return scrapeMutex.withLock {
      val nowElapsed = SystemClock.elapsedRealtime()
      if (nowElapsed < rendererCooldownUntilElapsedMs) {
        diagnostics.add("FB WebView skipped: renderer cooldown active")
        return@withLock emptyList()
      }

      val cleanPageId = pageId.trim().ifBlank { SchoolRepository.DEFAULT_FACEBOOK_PAGE_ID }
      val fbPageUrl = "https://www.facebook.com/$cleanPageId/"
      val encodedPageUrl = URLEncoder.encode("https://www.facebook.com/$cleanPageId", "UTF-8")

      // Use only lighter embed/mobile views to minimize Chromium renderer memory pressure
      val targets =
        listOf(
          "https://www.facebook.com/plugins/page.php?href=$encodedPageUrl&tabs=timeline&width=500&height=2400&small_header=false&adapt_container_width=true&hide_cover=false&show_facepile=false" to DESKTOP_CHROME_UA,
          "https://m.facebook.com/$cleanPageId" to MOBILE_CHROME_UA,
        )

      var collected = emptyList<SchoolNewsItem>()
      for ((index, targetPair) in targets.withIndex()) {
        val (targetUrl, userAgent) = targetPair
        val outcome =
          tryUrlInWebView(
            context = context.applicationContext,
            targetUrl = targetUrl,
            userAgent = userAgent,
            fbPageUrl = fbPageUrl,
            repository = repository,
            diagnostics = diagnostics,
            targetMinPosts = targetMinPosts,
            maxScrollSteps = maxScrollSteps,
          )
        if (outcome.items.isNotEmpty()) {
          collected = SchoolRepository.deduplicateFacebookItems(collected + outcome.items)
          if (collected.size >= targetMinPosts) {
            return@withLock collected
          }
        }
        if (outcome.rendererCrashed) {
          rendererCooldownUntilElapsedMs = SystemClock.elapsedRealtime() + CRASH_COOLDOWN_MS
          break
        }
        if (index < targets.lastIndex) {
          delay(250L)
        }
      }
      collected
    }
  }

  @SuppressLint("SetJavaScriptEnabled")
  private suspend fun tryUrlInWebView(
    context: Context,
    targetUrl: String,
    userAgent: String,
    fbPageUrl: String,
    repository: SchoolRepository,
    diagnostics: MutableList<String>,
    targetMinPosts: Int,
    maxScrollSteps: Int,
  ): WebAttemptOutcome {
    val renderFailed = AtomicBoolean(false)
    val disposed = AtomicBoolean(false)
    var webViewRef: WebView? = null
    return withTimeoutOrNull(14_000L) {
      withContext(Dispatchers.Main.immediate) {
        try {
          val pageFinished = CompletableDeferred<Unit>()

          CookieManager.getInstance().setAcceptCookie(true)

          val wv =
            WebView(context).apply {
              layoutParams = ViewGroup.LayoutParams(VIEW_WIDTH, VIEW_HEIGHT)
              measure(
                View.MeasureSpec.makeMeasureSpec(VIEW_WIDTH, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(VIEW_HEIGHT, View.MeasureSpec.EXACTLY),
              )
              layout(0, 0, VIEW_WIDTH, VIEW_HEIGHT)
              setLayerType(View.LAYER_TYPE_SOFTWARE, null)
              CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, false)
                settings.safeBrowsingEnabled = false
              }
              settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                cacheMode = WebSettings.LOAD_NO_CACHE
                loadsImagesAutomatically = false
                blockNetworkImage = true
                mediaPlaybackRequiresUserGesture = true
                allowFileAccess = false
                allowContentAccess = false
                @Suppress("DEPRECATION")
                setGeolocationEnabled(false)
                setSupportMultipleWindows(false)
                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                userAgentString = userAgent
              }
              webViewClient =
                object : WebViewClient() {
                  override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    super.onPageStarted(view, url, favicon)
                  }

                  override fun onPageFinished(view: WebView?, url: String?) {
                    if (!pageFinished.isCompleted) {
                      pageFinished.complete(Unit)
                    }
                  }

                  override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?,
                  ): Boolean {
                    val u = request?.url?.toString().orEmpty()
                    if (u.startsWith("fb://") || u.startsWith("intent://")) return true
                    return false
                  }

                  override fun onRenderProcessGone(
                    view: WebView?,
                    detail: RenderProcessGoneDetail?,
                  ): Boolean {
                    renderFailed.set(true)
                    if (disposed.compareAndSet(false, true)) {
                      runCatching {
                        view?.stopLoading()
                        (view?.parent as? ViewGroup)?.removeView(view)
                        view?.removeAllViews()
                        view?.destroy()
                      }
                    }
                    webViewRef = null
                    if (!pageFinished.isCompleted) pageFinished.complete(Unit)
                    return true
                  }
                }
            }
          webViewRef = wv
          wv.loadUrl(targetUrl, mapOf("Cache-Control" to "no-cache"))

          withTimeoutOrNull(6_000L) { pageFinished.await() }
          if (renderFailed.get() || disposed.get()) {
            diagnostics.add("FB WebView ${SchoolRepository.sanitizeUrl(targetUrl)}: renderer exited")
            return@withContext WebAttemptOutcome(emptyList(), rendererCrashed = true)
          }

          var cumulative = emptyList<SchoolNewsItem>()
          var stagnantSteps = 0

          for (attempt in 0 until maxScrollSteps) {
            delay(if (attempt == 0) 650L else 900L)
            if (renderFailed.get() || disposed.get()) {
              return@withContext WebAttemptOutcome(cumulative, rendererCrashed = true)
            }

            val prevCount = cumulative.size
            evalJsSafe(wv, PREPARE_AND_SCROLL_JS, disposed, renderFailed)
            delay(150L)
            if (renderFailed.get() || disposed.get()) {
              return@withContext WebAttemptOutcome(cumulative, rendererCrashed = true)
            }

            val domJsonRaw = evalJsSafe(wv, EXTRACT_JS, disposed, renderFailed)
            if (renderFailed.get() || disposed.get()) {
              return@withContext WebAttemptOutcome(cumulative, rendererCrashed = true)
            }
            val domItems = parseWebViewDomJson(domJsonRaw, fbPageUrl)

            val relayItems =
              if (attempt == 0 && domItems.size < 4) {
                val relayHtmlRaw = evalJsSafe(wv, EXTRACT_RELAY_SCRIPTS_JS, disposed, renderFailed)
                val decodedRelay = decodeJsStringResult(relayHtmlRaw)
                if (decodedRelay.length > 60) {
                  repository.parseFacebookHtmlPosts(decodedRelay, fbPageUrl)
                } else {
                  emptyList()
                }
              } else {
                emptyList()
              }

            cumulative = SchoolRepository.deduplicateFacebookItems(cumulative + domItems + relayItems)

            if (cumulative.size >= targetMinPosts) {
              diagnostics.add(
                "FB WebView ${SchoolRepository.sanitizeUrl(targetUrl)}: ${cumulative.size} posts (scroll=$attempt)"
              )
              return@withContext WebAttemptOutcome(cumulative, rendererCrashed = false)
            }

            if (cumulative.size == prevCount && attempt >= 2) {
              stagnantSteps++
              if (cumulative.isNotEmpty() && stagnantSteps >= 2) {
                break
              }
            } else {
              stagnantSteps = 0
            }

            evalJsSafe(wv, SCROLL_DOWN_JS, disposed, renderFailed)
          }

          if (cumulative.isNotEmpty()) {
            diagnostics.add(
              "FB WebView ${SchoolRepository.sanitizeUrl(targetUrl)}: ${cumulative.size} posts"
            )
            WebAttemptOutcome(cumulative, rendererCrashed = renderFailed.get())
          } else {
            diagnostics.add("FB WebView ${SchoolRepository.sanitizeUrl(targetUrl)}: 0 posts after scroll")
            WebAttemptOutcome(emptyList(), rendererCrashed = renderFailed.get())
          }
        } catch (t: Throwable) {
          diagnostics.add(
            "FB WebView ${SchoolRepository.sanitizeUrl(targetUrl)}: ${t.javaClass.simpleName}: ${t.message}"
          )
          WebAttemptOutcome(emptyList(), rendererCrashed = renderFailed.get())
        } finally {
          if (disposed.compareAndSet(false, true)) {
            withContext(NonCancellable + Dispatchers.Main.immediate) {
              runCatching {
                webViewRef?.apply {
                  stopLoading()
                  (parent as? ViewGroup)?.removeView(this)
                  removeAllViews()
                  destroy()
                }
              }
              webViewRef = null
            }
          }
        }
      }
    } ?: WebAttemptOutcome(emptyList(), rendererCrashed = renderFailed.get())
  }

  private suspend fun evalJsSafe(
    webView: WebView,
    script: String,
    disposed: AtomicBoolean,
    renderFailed: AtomicBoolean,
  ): String {
    if (disposed.get() || renderFailed.get()) return ""
    return suspendCancellableCoroutine { cont ->
      try {
        webView.evaluateJavascript(script) { value ->
          if (cont.isActive) cont.resume(value ?: "")
        }
      } catch (_: Throwable) {
        if (cont.isActive) cont.resume("")
      }
    }
  }

  private fun decodeJsStringResult(raw: String): String {
    if (raw.isBlank() || raw == "null") return ""
    return runCatching { JSONArray("[$raw]").optString(0, "") }.getOrDefault("")
  }

  private fun parseWebViewDomJson(
    rawEvalResult: String,
    fbPageUrl: String,
  ): List<SchoolNewsItem> {
    val unquoted = decodeJsStringResult(rawEvalResult)
    val jsonStr = unquoted.ifBlank { rawEvalResult }.trim()
    if (!jsonStr.startsWith("[")) return emptyList()

    val arr = runCatching { JSONArray(jsonStr) }.getOrNull() ?: return emptyList()
    val results = mutableListOf<SchoolNewsItem>()
    val nowMs = System.currentTimeMillis()
    val ytRegex =
      Regex("https?://(?:www\\.|m\\.)?(?:youtube\\.com/[^\\s\"'<>]+|youtu\\.be/[^\\s\"'<>]+)")

    for (i in 0 until arr.length()) {
      val obj = arr.optJSONObject(i) ?: continue
      val text = obj.optString("text", "").replace(Regex("\\s+"), " ").trim()
      if (text.length < 16) continue

      val rawHref = obj.optString("href", "").trim()
      val postUrl =
        when {
          rawHref.startsWith("http") -> rawHref
          rawHref.startsWith("/") -> "https://www.facebook.com$rawHref"
          else -> fbPageUrl
        }
      val utime = obj.optLong("utime", 0L)
      val timeText = obj.optString("timeText", "").trim()
      val publishedAtMillis =
        when {
          utime > 0L -> utime * 1000L
          timeText.isNotBlank() -> SchoolRepository.parseDateLabelToMillis(timeText, nowMs)
          else -> 0L
        }
      val dateLabel =
        when {
          timeText.isNotBlank() -> timeText
          publishedAtMillis > 0L -> SchoolRepository.formatNewsTimestamp(publishedAtMillis)
          else -> "Facebook"
        }

      val imgsArr = obj.optJSONArray("images")
      val mediaUrls =
        buildList {
          if (imgsArr != null) {
            for (m in 0 until imgsArr.length()) {
              val cleaned = SchoolRepository.normalizeImageUrl(imgsArr.optString(m, ""))
              if (cleaned != null && !contains(cleaned)) add(cleaned)
            }
          }
        }
      var videoUrl = obj.optString("videoUrl", "").trim().takeIf { it.startsWith("http") }
      if (videoUrl == null) {
        videoUrl = ytRegex.find(text)?.value
      }
      val imageUrl = mediaUrls.firstOrNull() ?: SchoolRepository.youtubeThumbnailUrl(videoUrl)
      val title =
        if (text.length > 88) text.take(85).trimEnd() + "..."
        else text
      val stableSuffix = (postUrl + text.take(40)).hashCode().toUInt()

      results.add(
        SchoolNewsItem(
          id = "fb_post_${i}_$stableSuffix",
          title = LocalizedText(kk = title, ru = title),
          dateLabel = dateLabel,
          category = LocalizedText(kk = "Facebook", ru = "Facebook"),
          summary = LocalizedText(kk = text, ru = text),
          imageUrl = imageUrl,
          articleUrl = postUrl,
          isLiveFromWeb = true,
          videoUrl = videoUrl,
          publishedAtMillis = publishedAtMillis,
          mediaUrls = mediaUrls,
        )
      )
      if (results.size >= 36) break
    }
    return results
  }
}
