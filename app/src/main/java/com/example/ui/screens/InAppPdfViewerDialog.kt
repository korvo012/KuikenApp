package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.widget.Toast
import androidx.core.content.FileProvider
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
import com.example.data.PdfCacheManager
import com.example.model.AppLanguage
import com.example.model.OlympiadPdfResource
import com.example.ui.AppStrings
import com.example.ui.IntentHelpers
import java.io.File
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

@Composable
internal fun InAppPdfViewerScreen(
  resource: OlympiadPdfResource,
  language: AppLanguage,
  strings: AppStrings,
  onCachedReady: () -> Unit,
  onBack: () -> Unit,
) {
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

  FullScreenPageScaffold(
    title = resource.title.get(language),
    subtitle = "${resource.gradeLabel.get(language)} • ${resource.sourceLabel}",
    backContentDescription = strings.closePostBtn,
    onBack = onBack,
    screenTestTag = "in_app_pdf_viewer_dialog",
    backButtonTestTag = "pdf_viewer_close_btn",
    constrainMaxWidth = false,
    actions = {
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
    },
  ) {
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

@Composable
internal fun LocalPdfFileViewerScreen(
  filePath: String,
  title: String,
  subtitle: String?,
  strings: AppStrings,
  onBack: () -> Unit,
) {
  val context = LocalContext.current
  var zoomScale by remember { mutableFloatStateOf(1f) }
  val file = remember(filePath) { File(filePath) }
  val exists by
    produceState<Boolean?>(initialValue = null, key1 = filePath) {
      value = withContext(Dispatchers.IO) { file.exists() && file.length() > 0L }
    }

  val openExternally: () -> Unit = {
    runCatching {
      val uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
      val intent =
        Intent(Intent.ACTION_VIEW).apply {
          setDataAndType(uri, "application/pdf")
          addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
      context.startActivity(Intent.createChooser(intent, title))
    }.onFailure {
      Toast.makeText(context, strings.noAppError, Toast.LENGTH_SHORT).show()
    }
  }

  FullScreenPageScaffold(
    title = title,
    subtitle = subtitle?.takeIf { it.isNotBlank() },
    backContentDescription = strings.closePostBtn,
    onBack = onBack,
    screenTestTag = "local_pdf_viewer_screen",
    backButtonTestTag = "local_pdf_viewer_close_btn",
    constrainMaxWidth = false,
    actions = {
      if (exists == true) {
        IconButton(
          onClick = openExternally,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("local_pdf_open_external_btn"),
        ) {
          Icon(
            Icons.AutoMirrored.Filled.OpenInNew,
            contentDescription = strings.openExternalBrowser,
          )
        }
      }
      IconButton(
        onClick = { zoomScale = (zoomScale - 0.3f).coerceAtLeast(1f) },
        enabled = zoomScale > 1f,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("local_pdf_zoom_out_btn"),
      ) {
        Icon(Icons.Filled.ZoomOut, contentDescription = "Zoom out")
      }
      IconButton(
        onClick = { zoomScale = (zoomScale + 0.3f).coerceAtMost(2.2f) },
        enabled = zoomScale < 2.2f,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("local_pdf_zoom_in_btn"),
      ) {
        Icon(Icons.Filled.ZoomIn, contentDescription = "Zoom in")
      }
    },
  ) {
    when (exists) {
      null -> {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          CircularProgressIndicator()
        }
      }
      false -> {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
          Text(
            text = strings.kmzhPdfReadError,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
          )
        }
      }
      true -> {
        PdfPagesBody(
          file = file,
          zoomScale = zoomScale,
          strings = strings,
          onOpenExternally = openExternally,
        )
      }
    }
  }
}

private class PdfRendererHolder(
  val pfd: ParcelFileDescriptor,
  val renderer: PdfRenderer,
  val pageCount: Int,
  val mutex: Mutex = Mutex(),
  @Volatile var isClosed: Boolean = false,
)

private sealed interface PdfPageRenderState {
  data object Loading : PdfPageRenderState
  data class Ready(val bitmap: ImageBitmap) : PdfPageRenderState
  data object Failed : PdfPageRenderState
}

@Composable
private fun PdfPagesBody(
  file: File,
  zoomScale: Float,
  strings: AppStrings,
  onOpenExternally: (() -> Unit)? = null,
) {
  var rendererHolder by remember(file.absolutePath) { mutableStateOf<PdfRendererHolder?>(null) }
  var isOpening by remember(file.absolutePath) { mutableStateOf(true) }

  LaunchedEffect(file.absolutePath) {
    rendererHolder = null
    isOpening = true
    val opened =
      withContext(Dispatchers.IO) {
        runCatching {
            val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            try {
              val renderer = PdfRenderer(pfd)
              PdfRendererHolder(pfd = pfd, renderer = renderer, pageCount = renderer.pageCount)
            } catch (t: Throwable) {
              runCatching { pfd.close() }
              throw t
            }
          }
          .getOrNull()
      }
    if (!isActive) {
      opened?.let { orphan ->
        orphan.isClosed = true
        CoroutineScope(Dispatchers.IO).launch {
          runCatching { orphan.renderer.close() }
          runCatching { orphan.pfd.close() }
        }
      }
      return@LaunchedEffect
    }
    rendererHolder = opened
    isOpening = false
  }

  DisposableEffect(rendererHolder) {
    val activeHolder = rendererHolder
    onDispose {
      if (activeHolder != null) {
        activeHolder.isClosed = true
        CoroutineScope(Dispatchers.IO).launch {
          activeHolder.mutex.withLock {
            runCatching { activeHolder.renderer.close() }
            runCatching { activeHolder.pfd.close() }
          }
        }
      }
    }
  }

  if (isOpening) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
      CircularProgressIndicator()
    }
    return
  }

  val activeHolder = rendererHolder
  if (activeHolder == null) {
    Column(
      modifier = Modifier.fillMaxSize().padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Text(text = strings.olympiadPdfErrorMsg, style = MaterialTheme.typography.bodyMedium)
      if (onOpenExternally != null) {
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedButton(
          onClick = onOpenExternally,
          modifier = Modifier.minimumInteractiveComponentSize(),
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
    return
  }

  val pageCount = activeHolder.pageCount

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
            val pageState by
              produceState<PdfPageRenderState>(
                initialValue = PdfPageRenderState.Loading,
                key1 = activeHolder,
                key2 = pageIdx,
                key3 = targetPixelWidth,
              ) {
                value =
                  withContext(Dispatchers.Default) {
                    activeHolder.mutex.withLock {
                      if (activeHolder.isClosed) {
                        PdfPageRenderState.Failed
                      } else {
                        runCatching {
                            activeHolder.renderer.openPage(pageIdx).use { page ->
                              val ratio = page.height.toFloat() / page.width.coerceAtLeast(1).toFloat()
                              val bmpW = targetPixelWidth
                              val bmpH = (bmpW * ratio).roundToInt().coerceIn(200, 2400)
                              // PdfRenderer.Page.render strictly requires ARGB_8888 (RGB_565 throws IllegalArgumentException).
                              val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                              Canvas(bmp).drawColor(AndroidColor.WHITE)
                              page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                              PdfPageRenderState.Ready(bmp.asImageBitmap())
                            }
                          }
                          .getOrElse { PdfPageRenderState.Failed }
                      }
                    }
                  }
              }

            Column(
              modifier = Modifier.fillMaxWidth(),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              when (val state = pageState) {
                is PdfPageRenderState.Ready -> {
                  Image(
                    bitmap = state.bitmap,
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
                }
                PdfPageRenderState.Loading -> {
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
                PdfPageRenderState.Failed -> {
                  Surface(
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                  ) {
                    Column(
                      modifier = Modifier.fillMaxWidth().padding(18.dp),
                      horizontalAlignment = Alignment.CenterHorizontally,
                      verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      Text(
                        text = strings.kmzhPdfReadError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                      )
                      if (onOpenExternally != null) {
                        OutlinedButton(
                          onClick = onOpenExternally,
                          modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                          Text(strings.openExternalBrowser)
                        }
                      }
                    }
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
