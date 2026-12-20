package com.example.ui.screens

import android.annotation.SuppressLint
import android.view.View
import android.view.ViewGroup
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.DeviceRuntimeEnv
import com.example.model.BookBookmarkRecord
import com.example.model.GoogleBookItem
import com.example.ui.AppStrings

private enum class ReaderPaperStyle {
  LIGHT,
  SEPIA,
  DARK,
}

private enum class ReaderViewMode {
  TEXT,
  WEB,
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun BookReaderScreen(
  book: GoogleBookItem,
  readableText: String?,
  isLoadingText: Boolean,
  isSavedOffline: Boolean,
  isSavingOffline: Boolean,
  initialPageIndex: Int,
  strings: AppStrings,
  isRegistered: Boolean = false,
  isFavorite: Boolean = false,
  isFinished: Boolean = false,
  savedBookmark: BookBookmarkRecord? = null,
  onToggleFavorite: () -> Unit = {},
  onSaveBookmark: (pageIndex: Int, totalPages: Int) -> Unit = { _, _ -> },
  onRemoveBookmark: () -> Unit = {},
  onFinishBook: () -> Unit = {},
  onRequireRegistration: () -> Unit = {},
  onSaveOffline: () -> Unit,
  onRemoveOffline: () -> Unit,
  onPageChanged: (Int) -> Unit,
  onBack: () -> Unit,
) {
  val context = LocalContext.current
  val webUrl = book.bestOnlineReaderUrl
  val hasDirectReadableText = !book.inlineText.isNullOrBlank() || !book.fullTextUrl.isNullOrBlank() || isSavedOffline

  var viewMode by rememberSaveable(book.id) {
    mutableStateOf(ReaderViewMode.TEXT)
  }
  var paperStyle by rememberSaveable { mutableStateOf(ReaderPaperStyle.LIGHT) }
  var fontSizeSp by rememberSaveable { mutableIntStateOf(17) }

  val pages =
    remember(readableText) {
      paginateBookText(readableText.orEmpty(), targetCharsPerPage = 1650)
    }
  val totalPages = pages.size.coerceAtLeast(1)

  val startingPage =
    remember(book.id) { (savedBookmark?.pageIndex ?: initialPageIndex).coerceAtLeast(0) }
  var currentPage by rememberSaveable(book.id) { mutableIntStateOf(startingPage) }
  var userClearedBookmarkThisSession by remember(book.id) { mutableStateOf(false) }

  LaunchedEffect(savedBookmark?.pageIndex, pages.size) {
    val bmPage = savedBookmark?.pageIndex
    if (bmPage != null && currentPage == 0 && bmPage > 0 && pages.isNotEmpty()) {
      currentPage = bmPage.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
    }
  }

  LaunchedEffect(pages.size) {
    if (pages.isNotEmpty() && currentPage >= pages.size) {
      currentPage = (pages.size - 1).coerceAtLeast(0)
    }
  }

  val paperColors =
    when (paperStyle) {
      ReaderPaperStyle.LIGHT -> Color(0xFFFCFBF8) to Color(0xFF1A1D24)
      ReaderPaperStyle.SEPIA -> Color(0xFFF6EEDB) to Color(0xFF3E2F1E)
      ReaderPaperStyle.DARK -> Color(0xFF141820) to Color(0xFFE7ECF4)
    }

  val isCurrentPageBookmarked =
    savedBookmark != null && savedBookmark.pageIndex == currentPage

  val triggerFavorite: () -> Unit = {
    if (isRegistered) {
      onToggleFavorite()
    } else {
      Toast.makeText(context, strings.libraryAuthRequiredMsg, Toast.LENGTH_SHORT).show()
      onRequireRegistration()
    }
  }

  val triggerBookmark: () -> Unit = {
    if (isRegistered) {
      if (isCurrentPageBookmarked) {
        userClearedBookmarkThisSession = true
        onRemoveBookmark()
      } else {
        userClearedBookmarkThisSession = false
        onSaveBookmark(currentPage, totalPages)
        Toast.makeText(
          context,
          strings.libraryBookmarkSavedToast(currentPage + 1),
          Toast.LENGTH_SHORT,
        ).show()
      }
    } else {
      Toast.makeText(context, strings.libraryAuthRequiredMsg, Toast.LENGTH_SHORT).show()
      onRequireRegistration()
    }
  }

  val triggerFinishBook: () -> Unit = {
    if (isRegistered) {
      onFinishBook()
      Toast.makeText(context, strings.libraryBookFinishedToast, Toast.LENGTH_SHORT).show()
    } else {
      Toast.makeText(context, strings.libraryAuthRequiredMsg, Toast.LENGTH_SHORT).show()
      onRequireRegistration()
    }
  }

  FullScreenPageScaffold(
    title = book.title,
    subtitle = book.authors.joinToString(", ").ifBlank { book.sourceLabel },
    backContentDescription = strings.entBackBtn,
    onBack = onBack,
    screenTestTag = "book_reader_screen",
    backButtonTestTag = "book_reader_back_btn",
    actions = {
      IconButton(
        onClick = triggerFavorite,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("reader_favorite_btn"),
      ) {
        Icon(
          imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
          contentDescription =
            if (isFavorite) strings.libraryRemoveFavoriteBtn else strings.libraryAddFavoriteBtn,
          tint =
            if (isFavorite) Color(0xFFD93848) else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      IconButton(
        onClick = triggerBookmark,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("reader_bookmark_btn"),
      ) {
        Icon(
          imageVector =
            if (savedBookmark != null) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
          contentDescription = strings.libraryBookmarkBtn,
          tint =
            if (isCurrentPageBookmarked) MaterialTheme.colorScheme.primary
            else if (savedBookmark != null) MaterialTheme.colorScheme.secondary
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      if (isSavingOffline) {
        Box(
          modifier = Modifier.minimumInteractiveComponentSize().padding(horizontal = 8.dp),
          contentAlignment = Alignment.Center,
        ) {
          CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
        }
      } else if (isSavedOffline) {
        IconButton(
          onClick = onRemoveOffline,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("reader_remove_offline_btn"),
        ) {
          Icon(
            imageVector = Icons.Filled.CloudDone,
            contentDescription = strings.libraryOfflineRemoveBtn,
            tint = MaterialTheme.colorScheme.primary,
          )
        }
      } else {
        IconButton(
          onClick = onSaveOffline,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("reader_save_offline_btn"),
        ) {
          Icon(
            imageVector = Icons.Filled.CloudDownload,
            contentDescription = strings.libraryOfflineSaveBtn,
            tint = MaterialTheme.colorScheme.primary,
          )
        }
      }
    },
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      // Compact top toolbar: Offline / Bookmark / Text <-> Web toggle / Paper & Font settings
      Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (!webUrl.isNullOrBlank()) {
              FilterChip(
                selected = viewMode == ReaderViewMode.TEXT,
                onClick = { viewMode = ReaderViewMode.TEXT },
                leadingIcon = {
                  Icon(
                    Icons.AutoMirrored.Filled.MenuBook,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                },
                label = { Text(strings.libraryReaderTextMode, maxLines = 1) },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("reader_mode_text"),
              )
              FilterChip(
                selected = viewMode == ReaderViewMode.WEB,
                onClick = { viewMode = ReaderViewMode.WEB },
                leadingIcon = {
                  Icon(Icons.Filled.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                label = { Text(strings.libraryReaderWebMode, maxLines = 1) },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("reader_mode_web"),
              )
            }

            Spacer(modifier = Modifier.weight(1f))

            if (viewMode == ReaderViewMode.TEXT) {
              Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(999.dp),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.padding(horizontal = 4.dp),
                ) {
                  IconButton(
                    onClick = { if (fontSizeSp > 13) fontSizeSp -= 1 },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                  ) {
                    Text("A-", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                  }
                  Icon(
                    imageVector = Icons.Filled.FormatSize,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                  IconButton(
                    onClick = { if (fontSizeSp < 25) fontSizeSp += 1 },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                  ) {
                    Text("A+", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                  }
                }
              }
            }
          }

          if (viewMode == ReaderViewMode.TEXT) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              ReaderPaperStyle.entries.forEach { style ->
                val selected = style == paperStyle
                val label =
                  when (style) {
                    ReaderPaperStyle.LIGHT -> strings.libraryReaderPaperLight
                    ReaderPaperStyle.SEPIA -> strings.libraryReaderPaperSepia
                    ReaderPaperStyle.DARK -> strings.libraryReaderPaperDark
                  }
                val swatchColor =
                  when (style) {
                    ReaderPaperStyle.LIGHT -> Color(0xFFFCFBF8)
                    ReaderPaperStyle.SEPIA -> Color(0xFFF6EEDB)
                    ReaderPaperStyle.DARK -> Color(0xFF141820)
                  }
                Surface(
                  color = swatchColor,
                  shape = RoundedCornerShape(999.dp),
                  border =
                    BorderStroke(
                      width = if (selected) 2.dp else 1.dp,
                      color =
                        if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant,
                    ),
                  modifier =
                    Modifier.minimumInteractiveComponentSize()
                      .clip(RoundedCornerShape(999.dp))
                      .clickable { paperStyle = style },
                ) {
                  Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (style == ReaderPaperStyle.DARK) Color.White else Color(0xFF1A1D24),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                  )
                }
              }

              Spacer(modifier = Modifier.weight(1f))

              Surface(
                color =
                  if (isSavedOffline) MaterialTheme.colorScheme.primaryContainer
                  else MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(999.dp),
                modifier =
                  Modifier.minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(enabled = !isSavingOffline) {
                      if (isSavedOffline) onRemoveOffline() else onSaveOffline()
                    }
                    .testTag("reader_offline_chip"),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                  Icon(
                    imageVector =
                      if (isSavedOffline) Icons.Filled.BookmarkAdded else Icons.Filled.CloudDownload,
                    contentDescription = null,
                    tint =
                      if (isSavedOffline) MaterialTheme.colorScheme.onPrimaryContainer
                      else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp),
                  )
                  Text(
                    text =
                      if (isSavedOffline) strings.libraryOfflineSavedBadge
                      else strings.libraryOfflineSaveBtn,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color =
                      if (isSavedOffline) MaterialTheme.colorScheme.onPrimaryContainer
                      else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }

          if (isRegistered && (savedBookmark != null || isFinished)) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              savedBookmark?.let { bm ->
                Surface(
                  color = MaterialTheme.colorScheme.secondaryContainer,
                  shape = RoundedCornerShape(999.dp),
                  modifier =
                    Modifier.minimumInteractiveComponentSize()
                      .clip(RoundedCornerShape(999.dp))
                      .clickable {
                        viewMode = ReaderViewMode.TEXT
                        currentPage = bm.pageIndex.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
                      }
                      .testTag("reader_bookmark_jump_chip"),
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Bookmark,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.onSecondaryContainer,
                      modifier = Modifier.size(14.dp),
                    )
                    Text(
                      text = strings.libraryBookmarkedBadge(bm.pageIndex + 1),
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.SemiBold,
                      color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                  }
                }
              }

              if (isFinished) {
                Surface(
                  color = Color(0xFF1B8A4E).copy(alpha = 0.16f),
                  shape = RoundedCornerShape(999.dp),
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.CheckCircle,
                      contentDescription = null,
                      tint = Color(0xFF1B8A4E),
                      modifier = Modifier.size(14.dp),
                    )
                    Text(
                      text = strings.libraryFinishedBadge,
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                      color = Color(0xFF1B8A4E),
                    )
                  }
                }
              }
            }
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
      }

      if (viewMode == ReaderViewMode.WEB && !webUrl.isNullOrBlank()) {
        Column(modifier = Modifier.fillMaxWidth().weight(1f)) {
          BookWebReaderPane(
            url = webUrl,
            onFallbackToText = { viewMode = ReaderViewMode.TEXT },
            fallbackLabel = strings.libraryReaderTextMode,
            modifier = Modifier.fillMaxWidth().weight(1f),
          )
          Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              FilledTonalButton(
                onClick = triggerBookmark,
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
              ) {
                Icon(Icons.Filled.Bookmark, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.libraryBookmarkBtn, maxLines = 1)
              }
              Button(
                onClick = triggerFinishBook,
                enabled = !isFinished,
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
              ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = if (isFinished) strings.libraryFinishedBadge else strings.libraryFinishBookBtn,
                  maxLines = 1,
                )
              }
            }
          }
        }
      } else {
        // Clean, fast, offline-ready Book Text Reader
        if (isLoadingText && readableText.isNullOrBlank()) {
          Box(
            modifier = Modifier.fillMaxWidth().weight(1f).background(paperColors.first),
            contentAlignment = Alignment.Center,
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              CircularProgressIndicator()
              Text(
                text = strings.libraryReaderLoadingText,
                style = MaterialTheme.typography.bodyMedium,
                color = paperColors.second,
              )
            }
          }
        } else {
          val pageText = pages.getOrElse(currentPage) { readableText.orEmpty() }
          val scrollState = rememberScrollState()

          LaunchedEffect(currentPage, pages.size, isRegistered) {
            scrollState.scrollTo(0)
            onPageChanged(currentPage)
            if (isRegistered && !userClearedBookmarkThisSession && (savedBookmark != null || currentPage > 0)) {
              onSaveBookmark(currentPage, totalPages)
            }
          }

          Box(
            modifier =
              Modifier.fillMaxWidth()
                .weight(1f)
                .background(paperColors.first)
                .padding(horizontal = 20.dp, vertical = 16.dp),
          ) {
            SelectionContainer {
              Column(
                modifier = Modifier.fillMaxSize().verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                if (currentPage == 0) {
                  Text(
                    text = book.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = paperColors.second,
                  )
                  if (book.authors.isNotEmpty()) {
                    Text(
                      text = book.authors.joinToString(", "),
                      style = MaterialTheme.typography.titleSmall,
                      color = MaterialTheme.colorScheme.primary,
                      fontWeight = FontWeight.SemiBold,
                    )
                  }
                  HorizontalDivider(color = paperColors.second.copy(alpha = 0.16f))
                }

                Text(
                  text = pageText,
                  fontSize = fontSizeSp.sp,
                  lineHeight = (fontSizeSp * 1.58f).sp,
                  color = paperColors.second,
                  modifier = Modifier.fillMaxWidth().testTag("reader_text_content"),
                )

                if (!webUrl.isNullOrBlank() && totalPages == 1 && !hasDirectReadableText) {
                  Spacer(modifier = Modifier.height(8.dp))
                  FilledTonalButton(
                    onClick = { viewMode = ReaderViewMode.WEB },
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                  ) {
                    Icon(
                      imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("${strings.libraryReaderWebMode} • ${book.sourceLabel}")
                  }
                }

                // "Оқып болдым" action card at the end (last page) of the book
                if (currentPage >= totalPages - 1) {
                  Spacer(modifier = Modifier.height(10.dp))
                  HorizontalDivider(color = paperColors.second.copy(alpha = 0.16f))
                  Surface(
                    color =
                      if (isFinished) Color(0xFF1B8A4E).copy(alpha = 0.14f)
                      else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = MaterialTheme.shapes.large,
                    border =
                      BorderStroke(
                        1.dp,
                        if (isFinished) Color(0xFF1B8A4E).copy(alpha = 0.4f)
                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                      ),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Column(
                      modifier = Modifier.fillMaxWidth().padding(14.dp),
                      verticalArrangement = Arrangement.spacedBy(8.dp),
                      horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                      Button(
                        onClick = triggerFinishBook,
                        enabled = !isFinished,
                        colors =
                          ButtonDefaults.buttonColors(
                            containerColor =
                              if (isFinished) Color(0xFF1B8A4E) else MaterialTheme.colorScheme.primary,
                          ),
                        modifier =
                          Modifier.fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("reader_finish_book_btn"),
                      ) {
                        Icon(
                          imageVector = Icons.Filled.CheckCircle,
                          contentDescription = null,
                          modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                          text =
                            if (isFinished) strings.libraryFinishedBadge
                            else strings.libraryFinishBookBtn,
                          fontWeight = FontWeight.Bold,
                        )
                      }
                    }
                  }
                  Spacer(modifier = Modifier.height(16.dp))
                }
              }
            }
          }

          // Bottom Pagination Bar
          Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.fillMaxWidth()) {
              LinearProgressIndicator(
                progress = { (currentPage + 1).toFloat() / totalPages.toFloat() },
                modifier = Modifier.fillMaxWidth().height(3.dp),
              )
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                FilledTonalButton(
                  onClick = { if (currentPage > 0) currentPage -= 1 },
                  enabled = currentPage > 0,
                  modifier = Modifier.minimumInteractiveComponentSize().testTag("reader_prev_page_btn"),
                ) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = strings.libraryReaderPrevPage,
                  )
                  Text(strings.libraryReaderPrevPage, maxLines = 1)
                }

                Text(
                  text = strings.libraryReaderPageCounter(currentPage + 1, totalPages),
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.testTag("reader_page_counter"),
                )

                FilledTonalButton(
                  onClick = { if (currentPage < totalPages - 1) currentPage += 1 },
                  enabled = currentPage < totalPages - 1,
                  modifier = Modifier.minimumInteractiveComponentSize().testTag("reader_next_page_btn"),
                ) {
                  Text(strings.libraryReaderNextPage, maxLines = 1)
                  Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = strings.libraryReaderNextPage,
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun BookWebReaderPane(
  url: String,
  onFallbackToText: () -> Unit,
  fallbackLabel: String,
  modifier: Modifier = Modifier,
) {
  var progress by remember { mutableIntStateOf(0) }
  var isLoading by remember { mutableStateOf(true) }
  var hasError by remember { mutableStateOf(false) }

  Box(modifier = modifier) {
    if (hasError) {
      Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.MenuBook,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(44.dp),
        )
        Spacer(modifier = Modifier.height(10.dp))
        FilledTonalButton(
          onClick = onFallbackToText,
          modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
          Text(fallbackLabel)
        }
      }
    } else {
      AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
          WebView(ctx).apply {
            layoutParams =
              ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
              )
            if (DeviceRuntimeEnv.isEmulatorEnvironment()) {
              setLayerType(View.LAYER_TYPE_SOFTWARE, null)
            }
            settings.apply {
              javaScriptEnabled = true
              domStorageEnabled = true
              builtInZoomControls = true
              displayZoomControls = false
              loadWithOverviewMode = true
              useWideViewPort = true
              mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            }
            webChromeClient =
              object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                  progress = newProgress
                  isLoading = newProgress < 100
                }
              }
            webViewClient =
              object : WebViewClient() {
                override fun onReceivedError(
                  view: WebView?,
                  request: WebResourceRequest?,
                  error: WebResourceError?,
                ) {
                  if (request?.isForMainFrame == true) {
                    hasError = true
                    isLoading = false
                  }
                }

                override fun onRenderProcessGone(
                  view: WebView?,
                  detail: RenderProcessGoneDetail?,
                ): Boolean {
                  hasError = true
                  return true
                }
              }
            loadUrl(url)
          }
        },
        update = { wv ->
          if (wv.url != url && url.isNotBlank()) {
            wv.loadUrl(url)
          }
        },
      )
      if (isLoading && progress in 1..99) {
        LinearProgressIndicator(
          progress = { progress / 100f },
          modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
        )
      }
    }
  }
}

internal fun paginateBookText(
  fullText: String,
  targetCharsPerPage: Int = 1650,
): List<String> {
  val trimmed = fullText.trim()
  if (trimmed.isBlank()) return emptyList()
  if (trimmed.length <= targetCharsPerPage) return listOf(trimmed)

  val paragraphs = trimmed.split(Regex("\n\n+"))
  val pages = ArrayList<String>()
  val current = StringBuilder()

  for (para in paragraphs) {
    val cleanPara = para.trim()
    if (cleanPara.isEmpty()) continue
    if (current.isNotEmpty() && current.length + cleanPara.length + 2 > targetCharsPerPage) {
      pages.add(current.toString().trim())
      current.clear()
    }
    if (cleanPara.length > targetCharsPerPage) {
      // Split long paragraph on whitespace boundaries
      var idx = 0
      while (idx < cleanPara.length) {
        val end = (idx + targetCharsPerPage).coerceAtMost(cleanPara.length)
        val splitAt =
          if (end < cleanPara.length) {
            cleanPara.lastIndexOf(' ', end).takeIf { it > idx + 200 } ?: end
          } else {
            end
          }
        val slice = cleanPara.substring(idx, splitAt).trim()
        if (slice.isNotEmpty()) {
          if (current.isNotEmpty()) {
            pages.add(current.toString().trim())
            current.clear()
          }
          pages.add(slice)
        }
        idx = splitAt
      }
    } else {
      if (current.isNotEmpty()) current.append("\n\n")
      current.append(cleanPara)
    }
  }
  if (current.isNotEmpty()) {
    pages.add(current.toString().trim())
  }
  return pages
}
