package com.example.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.DeviceRuntimeEnv
import com.example.data.SchoolRepository
import com.example.ui.AppStrings
import com.example.ui.IntentHelpers
import com.example.ui.MainUiState

private const val DESKTOP_USER_AGENT =
  "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PortalBrowserScreen(
  uiState: MainUiState,
  strings: AppStrings,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val lang = uiState.language

  var webViewRef by remember { mutableStateOf<WebView?>(null) }
  var webViewKey by remember { mutableIntStateOf(0) }
  var useSoftwareLayer by rememberSaveable { mutableStateOf(DeviceRuntimeEnv.isEmulatorEnvironment()) }
  var defaultMobileUa by remember { mutableStateOf<String?>(null) }
  var isDesktopMode by rememberSaveable { mutableStateOf(false) }
  var currentUrl by remember { mutableStateOf(uiState.portalTarget.url) }
  var pageTitle by remember { mutableStateOf("mektep.edu.kz") }
  var loadProgress by remember { mutableIntStateOf(0) }
  var isLoading by remember { mutableStateOf(true) }
  var hasMainFrameError by remember { mutableStateOf(false) }
  var canGoBack by remember { mutableStateOf(false) }
  var canGoForward by remember { mutableStateOf(false) }

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_PAUSE -> webViewRef?.onPause()
        Lifecycle.Event.ON_RESUME -> webViewRef?.onResume()
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  fun applyViewportMode(wv: WebView, desktop: Boolean, mobileUa: String?) {
    wv.settings.apply {
      userAgentString = if (desktop) DESKTOP_USER_AGENT else mobileUa
      useWideViewPort = true
      loadWithOverviewMode = desktop
      builtInZoomControls = true
      displayZoomControls = false
    }
    wv.setInitialScale(0)
  }

  LaunchedEffect(uiState.portalTarget.requestNonce) {
    val target = uiState.portalTarget.url
    val wv = webViewRef
    if (target.isNotBlank()) {
      hasMainFrameError = false
      if (wv != null && wv.url != target) {
        currentUrl = target
        wv.loadUrl(target)
      } else if (wv == null) {
        currentUrl = target
        webViewKey++
      }
    }
  }

  BackHandler(enabled = canGoBack) {
    webViewRef?.goBack()
  }

  Column(modifier = modifier.fillMaxSize()) {
    // Browser Toolbar
    Surface(
      tonalElevation = 2.dp,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = { webViewRef?.goBack() },
              enabled = canGoBack,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("portal_back_btn"),
            ) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            IconButton(
              onClick = { webViewRef?.goForward() },
              enabled = canGoForward,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("portal_forward_btn"),
            ) {
              Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Forward")
            }
            IconButton(
              onClick = {
                hasMainFrameError = false
                currentUrl = SchoolRepository.PORTAL_URL
                webViewRef?.loadUrl(SchoolRepository.PORTAL_URL)
              },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("portal_home_btn"),
            ) {
              Icon(Icons.Filled.Home, contentDescription = strings.navPortal)
            }
          }

          Text(
            text = pageTitle.ifBlank { "mektep.edu.kz" },
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
          )

          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = {
                hasMainFrameError = false
                webViewRef?.reload()
              },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("portal_reload_btn"),
            ) {
              Icon(Icons.Filled.Refresh, contentDescription = strings.refresh)
            }
            IconButton(
              onClick = {
                IntentHelpers.shareUrl(context, pageTitle, currentUrl, strings.noAppError)
              },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("portal_share_btn"),
            ) {
              Icon(Icons.Filled.Share, contentDescription = strings.shareLink)
            }
            IconButton(
              onClick = {
                IntentHelpers.openUrlExternal(context, currentUrl, strings.noAppError)
              },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("portal_external_btn"),
            ) {
              Icon(
                Icons.AutoMirrored.Filled.OpenInNew,
                contentDescription = strings.openExternalBrowser,
              )
            }
          }
        }

        // Mobile vs Desktop View Toggle + Quick-jump chips
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          FilterChip(
            selected = !isDesktopMode,
            onClick = {
              if (isDesktopMode) {
                isDesktopMode = false
                webViewRef?.let { wv ->
                  applyViewportMode(wv, desktop = false, mobileUa = defaultMobileUa)
                  wv.loadUrl(currentUrl)
                }
              }
            },
            leadingIcon = {
              Icon(
                imageVector = Icons.Filled.Smartphone,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
            },
            label = { Text(text = strings.mobileViewLabel, style = MaterialTheme.typography.labelMedium) },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("portal_mobile_mode_chip"),
          )
          FilterChip(
            selected = isDesktopMode,
            onClick = {
              if (!isDesktopMode) {
                isDesktopMode = true
                webViewRef?.let { wv ->
                  applyViewportMode(wv, desktop = true, mobileUa = defaultMobileUa)
                  wv.loadUrl(currentUrl)
                }
              }
            },
            leadingIcon = {
              Icon(
                imageVector = Icons.Filled.Computer,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
            },
            label = { Text(text = strings.desktopViewLabel, style = MaterialTheme.typography.labelMedium) },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("portal_desktop_mode_chip"),
          )
        }

        LazyRow(
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(uiState.portalQuickLinks, key = { it.id }) { link ->
            AssistChip(
              onClick = {
                hasMainFrameError = false
                currentUrl = link.url
                webViewRef?.loadUrl(link.url)
              },
              label = { Text(text = link.title.get(lang), style = MaterialTheme.typography.labelMedium) },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("portal_chip_${link.id}"),
            )
          }
        }

        if (isLoading && loadProgress in 1..99) {
          LinearProgressIndicator(
            progress = { loadProgress / 100f },
            modifier = Modifier.fillMaxWidth().height(3.dp),
          )
        }
      }
    }

    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
      key(webViewKey) {
        AndroidView(
          modifier = Modifier.fillMaxSize().testTag("portal_webview"),
          factory = { ctx ->
            WebView(ctx).apply {
              layoutParams =
                ViewGroup.LayoutParams(
                  ViewGroup.LayoutParams.MATCH_PARENT,
                  ViewGroup.LayoutParams.MATCH_PARENT,
                )
              defaultMobileUa = settings.userAgentString
              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, false)
                settings.safeBrowsingEnabled = false
              }
              if (useSoftwareLayer) {
                setLayerType(View.LAYER_TYPE_SOFTWARE, null)
              }
              CookieManager.getInstance().setAcceptCookie(true)
              settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                cacheMode = WebSettings.LOAD_DEFAULT
                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                mediaPlaybackRequiresUserGesture = true
                allowFileAccess = false
                allowContentAccess = false
                @Suppress("DEPRECATION")
                setGeolocationEnabled(false)
                setSupportMultipleWindows(false)
              }
              applyViewportMode(this, desktop = isDesktopMode, mobileUa = defaultMobileUa)
              webChromeClient =
                object : WebChromeClient() {
                  override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    loadProgress = newProgress
                    isLoading = newProgress < 100
                  }

                  override fun onReceivedTitle(view: WebView?, title: String?) {
                    if (!title.isNullOrBlank()) pageTitle = title
                  }
                }
              webViewClient =
                object : WebViewClient() {
                  override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    isLoading = true
                    hasMainFrameError = false
                    if (!url.isNullOrBlank()) currentUrl = url
                    canGoBack = view?.canGoBack() == true
                    canGoForward = view?.canGoForward() == true
                  }

                  override fun onPageFinished(view: WebView?, url: String?) {
                    isLoading = false
                    if (!url.isNullOrBlank()) currentUrl = url
                    canGoBack = view?.canGoBack() == true
                    canGoForward = view?.canGoForward() == true
                  }

                  override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?,
                  ) {
                    if (request?.isForMainFrame == true) {
                      hasMainFrameError = true
                      isLoading = false
                    }
                  }

                  override fun onRenderProcessGone(
                    view: WebView?,
                    detail: RenderProcessGoneDetail?,
                  ): Boolean {
                    view?.stopLoading()
                    (view?.parent as? ViewGroup)?.removeView(view)
                    view?.removeAllViews()
                    view?.destroy()
                    if (webViewRef === view) {
                      webViewRef = null
                    }
                    useSoftwareLayer = true
                    hasMainFrameError = true
                    isLoading = false
                    return true
                  }

                  override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?,
                  ): Boolean {
                    val target = request?.url?.toString() ?: return false
                    return when {
                      target.startsWith("tel:") -> {
                        IntentHelpers.dialPhone(context, target.removePrefix("tel:"), strings.noAppError)
                        true
                      }
                      target.startsWith("mailto:") -> {
                        IntentHelpers.openUrlExternal(context, target, strings.noAppError)
                        true
                      }
                      target.startsWith("geo:") ||
                        target.startsWith("fb:") ||
                        target.startsWith("intent:") ||
                        target.contains("facebook.com", ignoreCase = true) ||
                        target.contains("fb.com", ignoreCase = true) ||
                        target.contains("youtube.com", ignoreCase = true) ||
                        target.contains("youtu.be", ignoreCase = true) ||
                        target.contains("instagram.com", ignoreCase = true) ||
                        target.contains("t.me", ignoreCase = true) ||
                        target.contains("wa.me", ignoreCase = true) -> {
                        IntentHelpers.openUrlExternal(context, target, strings.noAppError)
                        true
                      }
                      else -> false
                    }
                  }
                }
              loadUrl(currentUrl)
              webViewRef = this
            }
          },
          onRelease = { wv ->
            wv.stopLoading()
            wv.onPause()
            wv.webChromeClient = null
            (wv.parent as? ViewGroup)?.removeView(wv)
            wv.removeAllViews()
            wv.destroy()
            if (webViewRef === wv) {
              webViewRef = null
            }
          },
        )
      }

      if (hasMainFrameError) {
        Surface(
          modifier = Modifier.fillMaxSize(),
          color = MaterialTheme.colorScheme.surface,
        ) {
          Column(
            modifier = Modifier.fillMaxSize().padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.CloudOff,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(54.dp),
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
              text = strings.portalLoadingError,
              style = MaterialTheme.typography.bodyLarge,
              textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(18.dp))
            Button(
              onClick = {
                hasMainFrameError = false
                val wv = webViewRef
                if (wv != null) {
                  wv.loadUrl(currentUrl)
                } else {
                  webViewKey++
                }
              },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("portal_retry_btn"),
            ) {
              Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.size(8.dp))
              Text(text = strings.retry)
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
              onClick = {
                IntentHelpers.openUrlExternal(context, currentUrl, strings.noAppError)
              },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("portal_open_external_fallback_btn"),
            ) {
              Icon(
                Icons.AutoMirrored.Filled.OpenInNew,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.size(8.dp))
              Text(text = strings.openExternalBrowser)
            }
          }
        }
      }
    }
  }
}
