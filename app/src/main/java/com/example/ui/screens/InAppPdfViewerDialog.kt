package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.PdfCacheManager
import com.example.model.AppLanguage
import com.example.model.OlympiadPdfResource
import com.example.ui.AppStrings
import com.example.ui.IntentHelpers
import java.io.File
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

@Composable
internal fun InAppPdfViewerDialog(
  resource: OlympiadPdfResource,
  language: AppLanguage,
  strings: AppStrings,
  onCachedReady: () -> Unit,
  onDismiss: () -> Unit,
) {
  BackHandler(onBack = onDismiss)

  val context = LocalContext.current
  var retryNonce by remember { mutableIntStateOf(0) }
  var pdfFile by remember(resource.id) { mutableStateOf<File?>(null) }
  var isLoading by remember(resource.id) { mutableStateOf(true) }
  var loadError by remember(resource.id) { mutableStateOf<String?>(null) }
  var zoomScale by remember { mutableFloatStateOf(1f) }

  LaunchedEffect(resource.id, retryNonce) {
    isLoading = true
    loadError = null
    val result = PdfCacheManager.getOrDownloadPdf(context, resource.id, resource.pdfUrl)
    result.onSuccess { file ->
      pdfFile = file
      isLoading = false
      onCachedReady()
    }.onFailure { err ->
      pdfFile = null
      loadError = err.localizedMessage ?: strings.olympiadPdfErrorMsg
      isLoading = false
    }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier.fillMaxSize().testTag("in_app_pdf_viewer_dialog"),
      color = MaterialTheme.colorScheme.surface,
    ) {
      Column(modifier = Modifier.fillMaxSize()) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.PictureAsPdf,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp),
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = resource.title.get(language),
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "${resource.gradeLabel.get(language)} • ${resource.sourceLabel}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          IconButton(
            onClick = { zoomScale = (zoomScale - 0.3f).coerceAtLeast(1f) },
            enabled = zoomScale > 1f,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("pdf_zoom_out_btn"),
          ) {
            Icon(Icons.Filled.ZoomOut, contentDescription = "Zoom out")
          }
          IconButton(
            onClick = { zoomScale = (zoomScale + 0.3f).coerceAtMost(2.2f) },
            enabled = zoomScale < 2.2f,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("pdf_zoom_in_btn"),
          ) {
            Icon(Icons.Filled.ZoomIn, contentDescription = "Zoom in")
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("pdf_viewer_close_btn"),
          ) {
            Icon(Icons.Filled.Close, contentDescription = strings.closePostBtn)
          }
        }

        HorizontalDivider()

        Box(modifier = Modifier.fillMaxSize()) {
          when {
            isLoading -> {
              Column(
                modifier = Modifier.align(Alignment.Center).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                CircularProgressIndicator()
                Text(
                  text = strings.olympiadPdfDownloadingMsg,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                )
                Text(
                  text = "${resource.fileSizeLabel} • ${resource.sourceLabel}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            loadError != null -> {
              Column(
                modifier = Modifier.align(Alignment.Center).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Text(
                  text = strings.olympiadPdfErrorMsg,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                )
                Text(
                  text = loadError ?: "",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Button(
                    onClick = { retryNonce++ },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("pdf_retry_btn"),
                  ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.retry)
                  }
                  OutlinedButton(
                    onClick = {
                      IntentHelpers.openUrlExternal(context, resource.pdfUrl, strings.noAppError)
                    },
                    modifier =
                      Modifier.minimumInteractiveComponentSize().testTag("pdf_open_browser_btn"),
                  ) {
                    Icon(
                      Icons.AutoMirrored.Filled.OpenInNew,
                      contentDescription = null,
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.openExternalBrowser)
                  }
                }
              }
            }
            pdfFile != null -> {
              PdfPagesBody(
                file = pdfFile!!,
                zoomScale = zoomScale,
                strings = strings,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PdfPagesBody(
  file: File,
  zoomScale: Float,
  strings: AppStrings,
) {
  val rendererHolder = remember(file.absolutePath) {
    runCatching {
      val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
      val renderer = PdfRenderer(pfd)
      Triple(pfd, renderer, Mutex())
    }.getOrNull()
  }

  DisposableEffect(rendererHolder) {
    onDispose {
      rendererHolder?.let { (pfd, renderer, _) ->
        runCatching { renderer.close() }
        runCatching { pfd.close() }
      }
    }
  }

  if (rendererHolder == null) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
      Text(text = strings.olympiadPdfErrorMsg, style = MaterialTheme.typography.bodyMedium)
    }
    return
  }

  val (_, renderer, renderMutex) = rendererHolder
  val pageCount = renderer.pageCount

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val density = LocalDensity.current
    val baseWidthDp = (maxWidth - 24.dp).coerceAtLeast(240.dp)
    val zoomedWidthDp = baseWidthDp * zoomScale
    val maxRenderPx = if (zoomScale <= 1.05f) 1080 else 1600
    val targetPixelWidth =
      with(density) { zoomedWidthDp.toPx().roundToInt().coerceIn(480, maxRenderPx) }
    val horizontalScrollState = rememberScrollState()

    Column(modifier = Modifier.fillMaxSize()) {
      Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = strings.olympiadPdfPagesCount(pageCount),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
          )
          Text(
            text = "${(zoomScale * 100).roundToInt()}%",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }

      Box(
        modifier =
          Modifier.fillMaxSize()
            .then(
              if (zoomScale > 1.05f) Modifier.horizontalScroll(horizontalScrollState) else Modifier
            )
      ) {
        LazyColumn(
          modifier = Modifier.width(zoomedWidthDp + 24.dp),
          contentPadding = PaddingValues(12.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          items(count = pageCount, key = { it }, contentType = { "pdf_page" }) { pageIdx ->
            val bitmapState by
              produceState<ImageBitmap?>(
                initialValue = null,
                key1 = file.absolutePath,
                key2 = pageIdx,
                key3 = targetPixelWidth,
              ) {
                value =
                  withContext(Dispatchers.Default) {
                    renderMutex.withLock {
                      runCatching {
                          renderer.openPage(pageIdx).use { page ->
                            val ratio = page.height.toFloat() / page.width.coerceAtLeast(1).toFloat()
                            val bmpW = targetPixelWidth
                            val bmpH = (bmpW * ratio).roundToInt().coerceIn(200, 2400)
                            val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.RGB_565)
                            Canvas(bmp).drawColor(AndroidColor.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            bmp.asImageBitmap()
                          }
                        }
                        .getOrNull()
                    }
                  }
              }

            Column(
              modifier = Modifier.fillMaxWidth(),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              val rendered = bitmapState
              if (rendered != null) {
                Image(
                  bitmap = rendered,
                  contentDescription = strings.olympiadPdfPageLabel(pageIdx + 1, pageCount),
                  contentScale = ContentScale.FillWidth,
                  modifier =
                    Modifier.fillMaxWidth()
                      .background(androidx.compose.ui.graphics.Color.White, RoundedCornerShape(8.dp))
                      .border(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant,
                        RoundedCornerShape(8.dp),
                      ),
                )
              } else {
                Surface(
                  color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                  shape = RoundedCornerShape(8.dp),
                  modifier = Modifier.fillMaxWidth().height(340.dp),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                  }
                }
              }
              Text(
                text = strings.olympiadPdfPageLabel(pageIdx + 1, pageCount),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally),
              )
            }
          }
        }
      }
    }
  }
}
