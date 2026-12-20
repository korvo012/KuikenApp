package com.example.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImagePainter
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.example.R
import com.example.model.BookGenreFilter
import com.example.model.BookLanguageFilter
import com.example.model.GoogleBookItem
import com.example.model.LibraryBooksUiState
import com.example.ui.AppStrings
import com.example.ui.theme.EditorialAmberAccent
import com.example.ui.theme.EditorialBlueAccent
import com.example.ui.theme.EditorialInkCharcoal
import java.util.Locale

private data class LibraryGenreTileSpec(
  val genre: BookGenreFilter,
  val title: String,
  val badgeText: String?,
  val icon: ImageVector,
  val accentColor: Color,
  val onAccentColor: Color,
  @DrawableRes val illustrationRes: Int,
)

internal fun bookLanguageLabel(
  languageFilter: BookLanguageFilter,
  strings: AppStrings,
): String =
  when (languageFilter) {
    BookLanguageFilter.KK -> strings.libraryLangKk
    BookLanguageFilter.EN -> strings.libraryLangEn
    BookLanguageFilter.RU -> strings.libraryLangRu
  }

internal fun bookGenreLabel(
  genreFilter: BookGenreFilter,
  strings: AppStrings,
): String =
  when (genreFilter) {
    BookGenreFilter.TOP_100 -> strings.libraryGenreTop100
    BookGenreFilter.FAVORITES -> strings.libraryGenreFavorites
    BookGenreFilter.FICTION -> strings.libraryGenreFiction
    BookGenreFilter.SCIENCE -> strings.libraryGenreScience
    BookGenreFilter.HISTORY -> strings.libraryGenreHistory
    BookGenreFilter.COMPUTERS -> strings.libraryGenreComputers
    BookGenreFilter.PSYCHOLOGY -> strings.libraryGenrePsychology
    BookGenreFilter.JUVENILE -> strings.libraryGenreJuvenile
    BookGenreFilter.BIOGRAPHY -> strings.libraryGenreBiography
    BookGenreFilter.BUSINESS -> strings.libraryGenreBusiness
    BookGenreFilter.OFFLINE_SAVED -> strings.libraryGenreOffline
  }

@DrawableRes
internal fun bookGenreIllustrationRes(genre: BookGenreFilter): Int =
  when (genre) {
    BookGenreFilter.TOP_100 -> R.drawable.ill_genre_top100
    BookGenreFilter.FAVORITES -> R.drawable.ill_genre_favorites
    BookGenreFilter.FICTION -> R.drawable.ill_genre_fiction
    BookGenreFilter.SCIENCE -> R.drawable.ill_genre_science
    BookGenreFilter.HISTORY -> R.drawable.ill_genre_history
    BookGenreFilter.COMPUTERS -> R.drawable.ill_genre_computers
    BookGenreFilter.PSYCHOLOGY -> R.drawable.ill_genre_psychology
    BookGenreFilter.JUVENILE -> R.drawable.ill_genre_juvenile
    BookGenreFilter.BIOGRAPHY -> R.drawable.ill_genre_biography
    BookGenreFilter.BUSINESS -> R.drawable.ill_genre_business
    BookGenreFilter.OFFLINE_SAVED -> R.drawable.ill_genre_offline
  }

private fun bookGenreIcon(genre: BookGenreFilter): ImageVector =
  when (genre) {
    BookGenreFilter.TOP_100 -> Icons.Filled.AutoAwesome
    BookGenreFilter.FAVORITES -> Icons.Filled.Favorite
    BookGenreFilter.FICTION -> Icons.Filled.AutoStories
    BookGenreFilter.SCIENCE -> Icons.Filled.Science
    BookGenreFilter.HISTORY -> Icons.Filled.AccountBalance
    BookGenreFilter.COMPUTERS -> Icons.Filled.Code
    BookGenreFilter.PSYCHOLOGY -> Icons.Filled.Psychology
    BookGenreFilter.JUVENILE -> Icons.Filled.RocketLaunch
    BookGenreFilter.BIOGRAPHY -> Icons.Filled.PersonOutline
    BookGenreFilter.BUSINESS -> Icons.AutoMirrored.Filled.TrendingUp
    BookGenreFilter.OFFLINE_SAVED -> Icons.Filled.CloudDone
  }

private fun bookGenreBadgeColors(genre: BookGenreFilter): Pair<Color, Color> =
  when (genre) {
    BookGenreFilter.TOP_100 -> EditorialAmberAccent to EditorialInkCharcoal
    BookGenreFilter.FAVORITES -> Color(0xFFD93848) to Color.White
    BookGenreFilter.FICTION -> EditorialBlueAccent to Color.White
    BookGenreFilter.SCIENCE -> EditorialInkCharcoal to Color.White
    BookGenreFilter.HISTORY -> EditorialAmberAccent to EditorialInkCharcoal
    BookGenreFilter.COMPUTERS -> EditorialBlueAccent to Color.White
    BookGenreFilter.PSYCHOLOGY -> EditorialInkCharcoal to Color.White
    BookGenreFilter.JUVENILE -> EditorialAmberAccent to EditorialInkCharcoal
    BookGenreFilter.BIOGRAPHY -> EditorialBlueAccent to Color.White
    BookGenreFilter.BUSINESS -> EditorialInkCharcoal to Color.White
    BookGenreFilter.OFFLINE_SAVED -> EditorialBlueAccent to Color.White
  }

/**
 * Renders the Library Genres hub as a Mektep-style square tile grid (2 columns on phones,
 * 4 columns on tablets) with genre-specific illustrations, plus top language switcher pills.
 */
internal fun LazyListScope.libraryGenresGridItems(
  selectedLanguage: BookLanguageFilter,
  offlineSavedCount: Int,
  favoritesCount: Int = 0,
  gridColumns: Int,
  strings: AppStrings,
  onSelectLanguage: (BookLanguageFilter) -> Unit,
  onSelectGenre: (BookGenreFilter) -> Unit,
) {
  item(key = "library_lang_bar_hub", contentType = "library_lang_bar") {
    LanguageFilterRowCard(
      selectedLanguage = selectedLanguage,
      strings = strings,
      showRefresh = false,
      onSelectLanguage = onSelectLanguage,
      onRefreshBooks = {},
    )
  }

  val genreTiles =
    BookGenreFilter.entries.map { genre ->
      val (accent, onAccent) = bookGenreBadgeColors(genre)
      val badge =
        when (genre) {
          BookGenreFilter.TOP_100 -> "#100"
          BookGenreFilter.FAVORITES -> favoritesCount.toString()
          BookGenreFilter.OFFLINE_SAVED -> offlineSavedCount.toString()
          else -> null
        }
      LibraryGenreTileSpec(
        genre = genre,
        title = bookGenreLabel(genre, strings),
        badgeText = badge,
        icon = bookGenreIcon(genre),
        accentColor = accent,
        onAccentColor = onAccent,
        illustrationRes = bookGenreIllustrationRes(genre),
      )
    }

  val rows = genreTiles.chunked(gridColumns.coerceAtLeast(1))
  items(
    items = rows,
    key = { row -> "genre_row_${row.joinToString("_") { it.genre.name }}" },
    contentType = { "genre_tile_row" },
  ) { rowTiles ->
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      rowTiles.forEach { tile ->
        LibraryGenreSquareTile(
          tile = tile,
          onClick = { onSelectGenre(tile.genre) },
          modifier = Modifier.weight(1f),
        )
      }
      repeat((gridColumns - rowTiles.size).coerceAtLeast(0)) {
        Spacer(modifier = Modifier.weight(1f))
      }
    }
  }
}

@Composable
private fun LibraryGenreSquareTile(
  tile: LibraryGenreTileSpec,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier =
      modifier
        .aspectRatio(1f)
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(18.dp))
        .clickable(onClick = onClick)
        .testTag("library_genre_tile_${tile.genre.name.lowercase()}"),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.3.dp, MaterialTheme.colorScheme.outlineVariant),
    shape = RoundedCornerShape(18.dp),
    shadowElevation = 0.dp,
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      Image(
        painter = painterResource(id = tile.illustrationRes),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        alpha = 0.30f,
        modifier =
          Modifier.align(Alignment.CenterEnd)
            .fillMaxSize(0.76f)
            .padding(end = 6.dp, bottom = 6.dp),
      )

      Column(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier =
              Modifier.size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(tile.accentColor),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = tile.icon,
              contentDescription = tile.title,
              tint = tile.onAccentColor,
              modifier = Modifier.size(20.dp),
            )
          }

          if (!tile.badgeText.isNullOrBlank()) {
            Surface(
              color =
                if (tile.genre == BookGenreFilter.TOP_100) {
                  EditorialAmberAccent.copy(alpha = 0.25f)
                } else {
                  MaterialTheme.colorScheme.primaryContainer
                },
              shape = RoundedCornerShape(999.dp),
            ) {
              Text(
                text = tile.badgeText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
              )
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.Bottom,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = tile.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Icon(
            imageVector = Icons.Filled.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun LanguageFilterRowCard(
  selectedLanguage: BookLanguageFilter,
  strings: AppStrings,
  showRefresh: Boolean,
  onSelectLanguage: (BookLanguageFilter) -> Unit,
  onRefreshBooks: () -> Unit,
) {
  ElevatedCard(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
    modifier = Modifier.fillMaxWidth().testTag("library_header_card"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.weight(1f),
        ) {
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.size(40.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                contentDescription = strings.libraryTitle,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
              )
            }
          }
          Column {
            Text(
              text = strings.libraryTitle,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = strings.librarySubtitle,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        if (showRefresh) {
          IconButton(
            onClick = onRefreshBooks,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("library_refresh_btn"),
          ) {
            Icon(
              imageVector = Icons.Filled.Refresh,
              contentDescription = strings.refresh,
              tint = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        BookLanguageFilter.entries.forEach { langFilter ->
          val selected = langFilter == selectedLanguage
          FilterChip(
            selected = selected,
            onClick = { onSelectLanguage(langFilter) },
            leadingIcon =
              if (selected) {
                {
                  Icon(
                    imageVector = Icons.Filled.Translate,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                }
              } else {
                null
              },
            label = {
              Text(
                text = bookLanguageLabel(langFilter, strings),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
              )
            },
            modifier =
              Modifier.weight(1f)
                .minimumInteractiveComponentSize()
                .testTag("library_lang_${langFilter.apiCode}"),
          )
        }
      }
    }
  }
}

internal fun LazyListScope.libraryBooksItems(
  selectedLanguage: BookLanguageFilter,
  selectedGenre: BookGenreFilter,
  booksState: LibraryBooksUiState,
  savedOfflineIds: Set<String>,
  savingOfflineIds: Set<String>,
  isRegistered: Boolean = false,
  favoriteBookIds: Set<String> = emptySet(),
  finishedBookIds: Set<String> = emptySet(),
  bookmarkedPages: Map<String, Int> = emptyMap(),
  strings: AppStrings,
  onSelectLanguage: (BookLanguageFilter) -> Unit,
  onRefreshBooks: () -> Unit,
  onLoadMoreBooks: () -> Unit,
  onReadBook: (GoogleBookItem) -> Unit,
  onToggleSaveOffline: (GoogleBookItem) -> Unit,
  onToggleFavorite: (GoogleBookItem) -> Unit = {},
  onRequireRegistration: () -> Unit = {},
  onBookDetailClick: (GoogleBookItem) -> Unit,
) {
  if (selectedGenre == BookGenreFilter.FAVORITES && !isRegistered) {
    item(key = "library_favorites_auth_gate", contentType = "auth_gate") {
      Card(
        colors =
          CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
          ),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth().testTag("library_favorites_auth_card"),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(22.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.Favorite,
            contentDescription = null,
            tint = Color(0xFFD93848),
            modifier = Modifier.size(38.dp),
          )
          Text(
            text = strings.libraryAuthRequiredMsg,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
          )
          Button(
            onClick = onRequireRegistration,
            modifier =
              Modifier.fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("library_favorites_login_btn"),
          ) {
            Text(strings.lockedGoToAuthBtn)
          }
        }
      }
    }
    return
  }

  if (selectedGenre != BookGenreFilter.OFFLINE_SAVED && selectedGenre != BookGenreFilter.FAVORITES) {
    item(key = "library_genre_lang_header", contentType = "library_header") {
      LanguageFilterRowCard(
        selectedLanguage = selectedLanguage,
        strings = strings,
        showRefresh = true,
        onSelectLanguage = onSelectLanguage,
        onRefreshBooks = onRefreshBooks,
      )
    }
  }

  when (booksState) {
    LibraryBooksUiState.Loading -> {
      item(key = "library_loading", contentType = "library_loading") {
        Card(
          colors =
            CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            ),
          shape = MaterialTheme.shapes.large,
          modifier = Modifier.fillMaxWidth().testTag("library_loading_card"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 3.dp)
            Text(
              text = strings.libraryLoadingBooks,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    is LibraryBooksUiState.Error -> {
      item(key = "library_error", contentType = "library_error") {
        Card(
          colors =
            CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            ),
          shape = MaterialTheme.shapes.large,
          modifier = Modifier.fillMaxWidth().testTag("library_error_card"),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text = strings.libraryEmptyBooks,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
            )
            FilledTonalButton(
              onClick = onRefreshBooks,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("library_retry_btn"),
            ) {
              Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(strings.libraryRetryBtn)
            }
          }
        }
      }
    }

    is LibraryBooksUiState.Success -> {
      if (booksState.isLoadingMore) {
        item(key = "library_streaming_progress", contentType = "progress") {
          LinearProgressIndicator(
            modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)),
          )
        }
      }

      if (booksState.books.isEmpty()) {
        item(key = "library_empty", contentType = "library_empty") {
          Card(
            colors =
              CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
              ),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth().testTag("library_empty_card"),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(22.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector =
                  when (selectedGenre) {
                    BookGenreFilter.OFFLINE_SAVED -> Icons.Filled.CloudDone
                    BookGenreFilter.FAVORITES -> Icons.Filled.Favorite
                    else -> Icons.AutoMirrored.Filled.MenuBook
                  },
                contentDescription = null,
                tint =
                  if (selectedGenre == BookGenreFilter.FAVORITES) Color(0xFFD93848)
                  else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp),
              )
              Text(
                text =
                  when (selectedGenre) {
                    BookGenreFilter.OFFLINE_SAVED -> strings.libraryOfflineEmptyMsg
                    BookGenreFilter.FAVORITES -> strings.libraryFavoritesEmptyMsg
                    else -> strings.libraryEmptyBooks
                  },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
              )
              if (selectedGenre != BookGenreFilter.OFFLINE_SAVED &&
                selectedGenre != BookGenreFilter.FAVORITES
              ) {
                FilledTonalButton(
                  onClick = onRefreshBooks,
                  modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                  Text(strings.libraryRetryBtn)
                }
              }
            }
          }
        }
      } else {
        item(key = "library_count_bar", contentType = "count_bar") {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            val subtitleText =
              when (selectedGenre) {
                BookGenreFilter.OFFLINE_SAVED -> strings.libraryGenreOffline
                BookGenreFilter.FAVORITES -> strings.libraryGenreFavorites
                else -> "${bookGenreLabel(selectedGenre, strings)} • ${bookLanguageLabel(selectedLanguage, strings)}"
              }
            Text(
              text = subtitleText,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
            Surface(
              color = MaterialTheme.colorScheme.secondaryContainer,
              shape = RoundedCornerShape(999.dp),
            ) {
              Text(
                text = strings.libraryBooksCountBadge(booksState.books.size),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
          }
        }

        items(
          items = booksState.books,
          key = { "book_${it.id}" },
          contentType = { "google_book_card" },
        ) { book ->
          val isSaved = savedOfflineIds.contains(book.id)
          val isSaving = savingOfflineIds.contains(book.id)
          GoogleBookCard(
            book = book,
            strings = strings,
            isSavedOffline = isSaved,
            isSavingOffline = isSaving,
            isFavorite = favoriteBookIds.contains(book.id),
            isFinished = finishedBookIds.contains(book.id),
            bookmarkedPageIndex = bookmarkedPages[book.id],
            onReadClick = { onReadBook(book) },
            onToggleOfflineClick = { onToggleSaveOffline(book) },
            onToggleFavoriteClick = { onToggleFavorite(book) },
            onCardClick = { onBookDetailClick(book) },
          )
        }

        if (booksState.canLoadMore) {
          item(key = "library_load_more", contentType = "load_more") {
            FilledTonalButton(
              onClick = onLoadMoreBooks,
              enabled = !booksState.isLoadingMore,
              shape = MaterialTheme.shapes.large,
              modifier =
                Modifier.fillMaxWidth()
                  .minimumInteractiveComponentSize()
                  .testTag("library_load_more_btn"),
            ) {
              if (booksState.isLoadingMore) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(8.dp))
              }
              Text(strings.libraryLoadMoreBooksBtn)
            }
          }
        }
      }
    }
  }
}

@Composable
internal fun GoogleBookCard(
  book: GoogleBookItem,
  strings: AppStrings,
  isSavedOffline: Boolean = false,
  isSavingOffline: Boolean = false,
  isFavorite: Boolean = false,
  isFinished: Boolean = false,
  bookmarkedPageIndex: Int? = null,
  onReadClick: () -> Unit,
  onToggleOfflineClick: () -> Unit,
  onToggleFavoriteClick: (() -> Unit)? = null,
  onCardClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  ElevatedCard(
    modifier =
      modifier
        .fillMaxWidth()
        .minimumInteractiveComponentSize()
        .clip(MaterialTheme.shapes.large)
        .clickable(onClick = onCardClick)
        .testTag("book_card_${book.id}"),
    shape = MaterialTheme.shapes.large,
    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
      ) {
        BookCoverBox(
          thumbnailUrl = book.thumbnailUrl,
          contentDescription = book.title,
          rankNumber = book.rankNumber,
          modifier = Modifier.width(74.dp).height(108.dp),
        )

        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = book.title,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            if (onToggleFavoriteClick != null) {
              IconButton(
                onClick = onToggleFavoriteClick,
                modifier =
                  Modifier.minimumInteractiveComponentSize()
                    .testTag("favorite_book_btn_${book.id}"),
              ) {
                Icon(
                  imageVector =
                    if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                  contentDescription =
                    if (isFavorite) strings.libraryRemoveFavoriteBtn
                    else strings.libraryAddFavoriteBtn,
                  tint =
                    if (isFavorite) Color(0xFFD93848)
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          }

          Text(
            text =
              if (book.authors.isNotEmpty()) book.authors.joinToString(", ")
              else strings.libraryAuthorsUnknown,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (book.averageRating != null && book.averageRating > 0.0) {
              Surface(
                color = EditorialAmberAccent.copy(alpha = 0.2f),
                shape = RoundedCornerShape(6.dp),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = null,
                    tint = EditorialAmberAccent,
                    modifier = Modifier.size(13.dp),
                  )
                  Text(
                    text = String.format(Locale.US, "%.1f", book.averageRating),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            }

            if (book.publishedDate.isNotBlank()) {
              Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(6.dp),
              ) {
                Text(
                  text = book.publishedDate.take(4),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
              }
            }

            if (book.pageCount > 0) {
              Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(6.dp),
              ) {
                Text(
                  text = strings.libraryPagesBadge(book.pageCount),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
              }
            }
          }

          if (bookmarkedPageIndex != null || isFinished) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              if (bookmarkedPageIndex != null) {
                Surface(
                  color = MaterialTheme.colorScheme.secondaryContainer,
                  shape = RoundedCornerShape(6.dp),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Bookmark,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.onSecondaryContainer,
                      modifier = Modifier.size(12.dp),
                    )
                    Text(
                      text = strings.libraryBookmarkedBadge(bookmarkedPageIndex + 1),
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
                  shape = RoundedCornerShape(6.dp),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.CheckCircle,
                      contentDescription = null,
                      tint = Color(0xFF1B8A4E),
                      modifier = Modifier.size(12.dp),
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

          if (book.description.isNotBlank()) {
            Text(
              text = book.description,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      // Direct inline Read + Offline download bar (no paywall / external browser friction)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Button(
          onClick = onReadClick,
          shape = MaterialTheme.shapes.medium,
          modifier =
            Modifier.weight(1f)
              .minimumInteractiveComponentSize()
              .testTag("read_book_btn_${book.id}"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.MenuBook,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text =
              if (bookmarkedPageIndex != null) strings.libraryResumeFromBookmarkBtn(bookmarkedPageIndex + 1)
              else strings.libraryReaderReadBtn,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        OutlinedButton(
          onClick = onToggleOfflineClick,
          enabled = !isSavingOffline,
          shape = MaterialTheme.shapes.medium,
          modifier =
            Modifier.minimumInteractiveComponentSize()
              .testTag("offline_book_btn_${book.id}"),
        ) {
          if (isSavingOffline) {
            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
          } else {
            Icon(
              imageVector = if (isSavedOffline) Icons.Filled.CloudDone else Icons.Filled.CloudDownload,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(16.dp),
            )
          }
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text =
              if (isSavedOffline) strings.libraryOfflineSavedBadge
              else strings.libraryOfflineSaveBtn,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@Composable
private fun BookCoverBox(
  thumbnailUrl: String?,
  contentDescription: String,
  rankNumber: Int?,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  Box(
    modifier =
      modifier
        .clip(RoundedCornerShape(10.dp))
        .background(MaterialTheme.colorScheme.surfaceVariant),
    contentAlignment = Alignment.Center,
  ) {
    if (!thumbnailUrl.isNullOrBlank()) {
      val painter =
        rememberAsyncImagePainter(
          model =
            ImageRequest.Builder(context)
              .data(thumbnailUrl)
              .crossfade(true)
              .build(),
        )
      if (painter.state !is AsyncImagePainter.State.Success) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.MenuBook,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
          modifier = Modifier.size(28.dp),
        )
      }
      Image(
        painter = painter,
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    } else {
      Icon(
        imageVector = Icons.AutoMirrored.Filled.MenuBook,
        contentDescription = contentDescription,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(30.dp),
      )
    }

    if (rankNumber != null) {
      val isMedal = rankNumber <= 3
      Surface(
        color = if (isMedal) EditorialAmberAccent else EditorialInkCharcoal.copy(alpha = 0.86f),
        shape = RoundedCornerShape(bottomEnd = 8.dp),
        modifier = Modifier.align(Alignment.TopStart),
      ) {
        Text(
          text = "#$rankNumber",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = if (isMedal) EditorialInkCharcoal else Color.White,
          modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
      }
    }
  }
}

@Composable
internal fun GoogleBookDetailDialog(
  book: GoogleBookItem,
  isSavedOffline: Boolean,
  isSavingOffline: Boolean,
  isFavorite: Boolean = false,
  isFinished: Boolean = false,
  bookmarkedPageIndex: Int? = null,
  strings: AppStrings,
  onReadBook: (GoogleBookItem) -> Unit,
  onToggleSaveOffline: (GoogleBookItem) -> Unit,
  onToggleFavorite: ((GoogleBookItem) -> Unit)? = null,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = book.title,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        maxLines = 3,
        overflow = TextOverflow.Ellipsis,
      )
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.Top,
        ) {
          BookCoverBox(
            thumbnailUrl = book.thumbnailUrl,
            contentDescription = book.title,
            rankNumber = book.rankNumber,
            modifier = Modifier.width(84.dp).height(122.dp),
          )
          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text =
                if (book.authors.isNotEmpty()) book.authors.joinToString(", ")
                else strings.libraryAuthorsUnknown,
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.SemiBold,
            )
            if (book.publishedDate.isNotBlank()) {
              Text(
                text = book.publishedDate,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            if (book.pageCount > 0) {
              Text(
                text = strings.libraryPagesBadge(book.pageCount),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            if (book.categories.isNotEmpty()) {
              Text(
                text = book.categories.joinToString(" • "),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary,
              )
            }
            if (book.averageRating != null && book.averageRating > 0.0) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.Star,
                  contentDescription = null,
                  tint = EditorialAmberAccent,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text = String.format(Locale.US, "%.1f (%d)", book.averageRating, book.ratingsCount),
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
            if (bookmarkedPageIndex != null) {
              Text(
                text = strings.libraryBookmarkedBadge(bookmarkedPageIndex + 1),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
              )
            }
            if (isFinished) {
              Text(
                text = strings.libraryFinishedBadge,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF1B8A4E),
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }

        HorizontalDivider()

        Text(
          text = book.description.ifBlank { strings.libraryNoDescription },
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )

        if (onToggleFavorite != null) {
          FilledTonalButton(
            onClick = { onToggleFavorite(book) },
            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
          ) {
            Icon(
              imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
              contentDescription = null,
              tint = if (isFavorite) Color(0xFFD93848) else MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text =
                if (isFavorite) strings.libraryRemoveFavoriteBtn
                else strings.libraryAddFavoriteBtn,
            )
          }
        }

        FilledTonalButton(
          onClick = { onToggleSaveOffline(book) },
          enabled = !isSavingOffline,
          modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
        ) {
          if (isSavingOffline) {
            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
          } else {
            Icon(
              imageVector = if (isSavedOffline) Icons.Filled.CloudDone else Icons.Filled.CloudDownload,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
          }
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text =
              if (isSavedOffline) "${strings.libraryOfflineSavedBadge} (${strings.libraryOfflineRemoveBtn})"
              else strings.libraryOfflineSaveBtn,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onDismiss()
          onReadBook(book)
        },
        modifier = Modifier.minimumInteractiveComponentSize().testTag("book_detail_open_btn"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.MenuBook,
          contentDescription = null,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(strings.libraryOpenBookBtn)
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.minimumInteractiveComponentSize(),
      ) {
        Text(strings.closeMap)
      }
    },
  )
}

@Composable
internal fun LibraryBookSearchScreen(
  initialQuery: String,
  selectedLanguageFilter: BookLanguageFilter?,
  searchState: LibraryBooksUiState,
  savedOfflineIds: Set<String>,
  savingOfflineIds: Set<String>,
  favoriteBookIds: Set<String> = emptySet(),
  finishedBookIds: Set<String> = emptySet(),
  bookmarkedPages: Map<String, Int> = emptyMap(),
  strings: AppStrings,
  onQuerySearch: (String, BookLanguageFilter?) -> Unit,
  onSelectLanguageFilter: (BookLanguageFilter?) -> Unit,
  onReadBook: (GoogleBookItem) -> Unit,
  onToggleSaveOffline: (GoogleBookItem) -> Unit,
  onToggleFavorite: (GoogleBookItem) -> Unit = {},
  onBack: () -> Unit,
) {
  var queryText by remember { mutableStateOf(initialQuery) }
  var selectedBookForDetail by remember { mutableStateOf<GoogleBookItem?>(null) }
  val focusRequester = remember { FocusRequester() }

  LaunchedEffect(Unit) {
    focusRequester.requestFocus()
  }

  FullScreenPageScaffold(
    title = strings.librarySearchBooksTitle,
    backContentDescription = strings.entBackBtn,
    onBack = onBack,
    screenTestTag = "library_books_search_dialog",
    backButtonTestTag = "library_search_back_btn",
  ) {
    Column(
      modifier = Modifier.fillMaxSize().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      OutlinedTextField(
        value = queryText,
        onValueChange = { next ->
          queryText = next
          onQuerySearch(next, selectedLanguageFilter)
        },
        placeholder = {
          Text(
            text = strings.librarySearchBooksHint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
          if (queryText.isNotEmpty()) {
            IconButton(
              onClick = {
                queryText = ""
                onQuerySearch("", selectedLanguageFilter)
              },
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(Icons.Filled.Clear, contentDescription = strings.cancelAction)
            }
          }
        },
        singleLine = true,
        shape = MaterialTheme.shapes.large,
        modifier =
          Modifier.fillMaxWidth()
            .focusRequester(focusRequester)
            .testTag("library_book_search_input"),
      )

      LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        item(key = "lang_all") {
          FilterChip(
            selected = selectedLanguageFilter == null,
            onClick = { onSelectLanguageFilter(null) },
            label = { Text(strings.libraryLangAll) },
            modifier =
              Modifier.minimumInteractiveComponentSize().testTag("library_search_lang_all"),
          )
        }
        items(items = BookLanguageFilter.entries, key = { it.apiCode }) { langFilter ->
          FilterChip(
            selected = selectedLanguageFilter == langFilter,
            onClick = { onSelectLanguageFilter(langFilter) },
            label = { Text(bookLanguageLabel(langFilter, strings)) },
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .testTag("library_search_lang_${langFilter.apiCode}"),
          )
        }
      }

      if (queryText.isBlank()) {
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
          shape = MaterialTheme.shapes.large,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.MenuBook,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(34.dp),
            )
            Text(
              text = strings.librarySearchPromptTip,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      } else {
        when (searchState) {
          LibraryBooksUiState.Loading -> {
            Row(
              modifier = Modifier.fillMaxWidth().padding(16.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
              Text(strings.libraryLoadingBooks, style = MaterialTheme.typography.bodyMedium)
            }
          }

          is LibraryBooksUiState.Error -> {
            Column(
              modifier = Modifier.fillMaxWidth().padding(20.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(strings.libraryEmptyBooks, fontWeight = FontWeight.SemiBold)
              FilledTonalButton(
                onClick = { onQuerySearch(queryText, selectedLanguageFilter) },
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Text(strings.libraryRetryBtn)
              }
            }
          }

          is LibraryBooksUiState.Success -> {
            if (searchState.books.isEmpty()) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.SearchOff,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(36.dp),
                )
                Text(
                  text = strings.libraryEmptyBooks,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            } else {
              LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                items(
                  items = searchState.books,
                  key = { "search_book_${it.id}" },
                ) { book ->
                  GoogleBookCard(
                    book = book,
                    strings = strings,
                    isSavedOffline = savedOfflineIds.contains(book.id),
                    isSavingOffline = savingOfflineIds.contains(book.id),
                    isFavorite = favoriteBookIds.contains(book.id),
                    isFinished = finishedBookIds.contains(book.id),
                    bookmarkedPageIndex = bookmarkedPages[book.id],
                    onReadClick = { onReadBook(book) },
                    onToggleOfflineClick = { onToggleSaveOffline(book) },
                    onToggleFavoriteClick = { onToggleFavorite(book) },
                    onCardClick = { selectedBookForDetail = book },
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  selectedBookForDetail?.let { book ->
    GoogleBookDetailDialog(
      book = book,
      isSavedOffline = savedOfflineIds.contains(book.id),
      isSavingOffline = savingOfflineIds.contains(book.id),
      isFavorite = favoriteBookIds.contains(book.id),
      isFinished = finishedBookIds.contains(book.id),
      bookmarkedPageIndex = bookmarkedPages[book.id],
      strings = strings,
      onReadBook = onReadBook,
      onToggleSaveOffline = onToggleSaveOffline,
      onToggleFavorite = onToggleFavorite,
      onDismiss = { selectedBookForDetail = null },
    )
  }
}
