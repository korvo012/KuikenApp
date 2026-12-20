package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.BookBookmarkRecord
import com.example.model.FinishedBookRecord
import com.example.model.GoogleBookItem
import com.example.model.UserBookLibraryData
import com.example.ui.AppStrings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun ProfileLibraryTabContent(
  userLibraryData: UserBookLibraryData,
  savedOfflineIds: Set<String>,
  strings: AppStrings,
  onReadBook: (GoogleBookItem) -> Unit,
  onRemoveFavorite: (GoogleBookItem) -> Unit,
  onRemoveBookmark: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val sortedBookmarks =
    remember(userLibraryData.bookmarks) {
      userLibraryData.bookmarks.values.sortedByDescending { it.updatedAtMillis }
    }
  val finishedIds =
    remember(userLibraryData.finishedBooks) {
      userLibraryData.finishedBooks.map { it.book.id }.toSet()
    }
  val dateFormatter =
    remember { SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()) }

  LazyColumn(
    modifier = modifier.fillMaxSize().testTag("profile_library_tab_content"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // 1. Favorites («Таңдаулы»)
    item(key = "header_favorites") {
      ProfileLibrarySectionHeader(
        icon = Icons.Filled.Favorite,
        iconTint = Color(0xFFD93848),
        title = "${strings.libraryGenreFavorites} (${userLibraryData.favorites.size})",
        modifier = Modifier.testTag("profile_favorites_section"),
      )
    }

    if (userLibraryData.favorites.isEmpty()) {
      item(key = "empty_favorites") {
        ProfileLibraryEmptyCard(
          message = strings.profileFavoritesEmptyMsg,
          testTag = "profile_favorites_empty",
        )
      }
    } else {
      items(
        items = userLibraryData.favorites,
        key = { "prof_fav_${it.id}" },
      ) { book ->
        ProfileFavoriteBookCard(
          book = book,
          isSavedOffline = savedOfflineIds.contains(book.id),
          isFinished = finishedIds.contains(book.id),
          bookmarkedPageIndex = userLibraryData.bookmarks[book.id]?.pageIndex,
          strings = strings,
          onReadClick = { onReadBook(book) },
          onRemoveFavorite = { onRemoveFavorite(book) },
        )
      }
    }

    // 2. Bookmarks («Закладкалар»)
    item(key = "header_bookmarks") {
      Spacer(modifier = Modifier.height(4.dp))
      ProfileLibrarySectionHeader(
        icon = Icons.Filled.Bookmark,
        iconTint = MaterialTheme.colorScheme.primary,
        title = "${strings.profileBookmarksTitle} (${sortedBookmarks.size})",
        modifier = Modifier.testTag("profile_bookmarks_section"),
      )
    }

    if (sortedBookmarks.isEmpty()) {
      item(key = "empty_bookmarks") {
        ProfileLibraryEmptyCard(
          message = strings.profileBookmarksEmptyMsg,
          testTag = "profile_bookmarks_empty",
        )
      }
    } else {
      items(
        items = sortedBookmarks,
        key = { "prof_bm_${it.book.id}" },
      ) { bookmark ->
        ProfileBookmarkCard(
          bookmark = bookmark,
          isSavedOffline = savedOfflineIds.contains(bookmark.book.id),
          strings = strings,
          onResumeClick = { onReadBook(bookmark.book) },
          onRemoveClick = { onRemoveBookmark(bookmark.book.id) },
        )
      }
    }

    // 3. Finished books («Оқып болған кітаптар»)
    item(key = "header_finished") {
      Spacer(modifier = Modifier.height(4.dp))
      ProfileLibrarySectionHeader(
        icon = Icons.Filled.CheckCircle,
        iconTint = Color(0xFF1B8A4E),
        title = "${strings.profileFinishedBooksTitle} (${userLibraryData.finishedBooks.size})",
        modifier = Modifier.testTag("profile_finished_section"),
      )
    }

    if (userLibraryData.finishedBooks.isEmpty()) {
      item(key = "empty_finished") {
        ProfileLibraryEmptyCard(
          message = strings.profileFinishedEmptyMsg,
          testTag = "profile_finished_empty",
        )
      }
    } else {
      items(
        items = userLibraryData.finishedBooks,
        key = { "prof_fin_${it.book.id}" },
      ) { finished ->
        ProfileFinishedBookCard(
          record = finished,
          dateText = dateFormatter.format(Date(finished.finishedAtMillis)),
          strings = strings,
          onReadClick = { onReadBook(finished.book) },
        )
      }
    }
  }
}

@Composable
private fun ProfileLibrarySectionHeader(
  icon: ImageVector,
  iconTint: Color,
  title: String,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.fillMaxWidth().padding(vertical = 2.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = iconTint,
      modifier = Modifier.size(20.dp),
    )
    Text(
      text = title,
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}

@Composable
private fun ProfileLibraryEmptyCard(
  message: String,
  testTag: String,
) {
  Card(
    colors =
      CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
      ),
    shape = MaterialTheme.shapes.medium,
    modifier = Modifier.fillMaxWidth().testTag(testTag),
  ) {
    Text(
      text = message,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.padding(14.dp),
    )
  }
}

@Composable
private fun ProfileFavoriteBookCard(
  book: GoogleBookItem,
  isSavedOffline: Boolean,
  isFinished: Boolean,
  bookmarkedPageIndex: Int?,
  strings: AppStrings,
  onReadClick: () -> Unit,
  onRemoveFavorite: () -> Unit,
) {
  ElevatedCard(
    shape = MaterialTheme.shapes.large,
    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp),
    modifier =
      Modifier.fillMaxWidth()
        .clip(MaterialTheme.shapes.large)
        .clickable(onClick = onReadClick)
        .testTag("profile_favorite_card_${book.id}"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = book.title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = book.authors.joinToString(", ").ifBlank { strings.libraryAuthorsUnknown },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        IconButton(
          onClick = onRemoveFavorite,
          modifier =
            Modifier.minimumInteractiveComponentSize()
              .testTag("profile_unfavorite_btn_${book.id}"),
        ) {
          Icon(
            imageVector = Icons.Filled.Favorite,
            contentDescription = strings.libraryRemoveFavoriteBtn,
            tint = Color(0xFFD93848),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Button(
          onClick = onReadClick,
          modifier =
            Modifier.weight(1f)
              .minimumInteractiveComponentSize()
              .testTag("profile_favorite_read_btn_${book.id}"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.MenuBook,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text =
              if (bookmarkedPageIndex != null) {
                strings.libraryResumeFromBookmarkBtn(bookmarkedPageIndex + 1)
              } else {
                strings.libraryReaderReadBtn
              },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        if (isSavedOffline) {
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(8.dp),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.CloudDone,
                contentDescription = strings.libraryOfflineSavedBadge,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp),
              )
              Text(
                text = strings.libraryOfflineSavedBadge,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
        }
        if (isFinished) {
          Surface(
            color = Color(0xFF1B8A4E).copy(alpha = 0.16f),
            shape = RoundedCornerShape(8.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.CheckCircle,
              contentDescription = strings.libraryFinishedBadge,
              tint = Color(0xFF1B8A4E),
              modifier = Modifier.padding(6.dp).size(16.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ProfileBookmarkCard(
  bookmark: BookBookmarkRecord,
  isSavedOffline: Boolean,
  strings: AppStrings,
  onResumeClick: () -> Unit,
  onRemoveClick: () -> Unit,
) {
  ElevatedCard(
    shape = MaterialTheme.shapes.large,
    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp),
    modifier =
      Modifier.fillMaxWidth()
        .clip(MaterialTheme.shapes.large)
        .clickable(onClick = onResumeClick)
        .testTag("profile_bookmark_card_${bookmark.book.id}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = Icons.Filled.Bookmark,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(24.dp),
      )
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = bookmark.book.title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = RoundedCornerShape(6.dp),
          ) {
            Text(
              text =
                if (bookmark.totalPages > 0) {
                  "${strings.libraryBookmarkedBadge(bookmark.pageIndex + 1)} / ${bookmark.totalPages}"
                } else {
                  strings.libraryBookmarkedBadge(bookmark.pageIndex + 1)
                },
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }
          if (isSavedOffline) {
            Icon(
              imageVector = Icons.Filled.CloudDone,
              contentDescription = strings.libraryOfflineSavedBadge,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(16.dp),
            )
          }
        }
      }
      IconButton(
        onClick = onRemoveClick,
        modifier =
          Modifier.minimumInteractiveComponentSize()
            .testTag("profile_remove_bookmark_btn_${bookmark.book.id}"),
      ) {
        Icon(
          imageVector = Icons.Filled.DeleteOutline,
          contentDescription = strings.libraryOfflineRemoveBtn,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun ProfileFinishedBookCard(
  record: FinishedBookRecord,
  dateText: String,
  strings: AppStrings,
  onReadClick: () -> Unit,
) {
  Surface(
    shape = MaterialTheme.shapes.large,
    color = Color(0xFF1B8A4E).copy(alpha = 0.08f),
    border = BorderStroke(1.dp, Color(0xFF1B8A4E).copy(alpha = 0.28f)),
    modifier =
      Modifier.fillMaxWidth()
        .minimumInteractiveComponentSize()
        .clip(MaterialTheme.shapes.large)
        .clickable(onClick = onReadClick)
        .testTag("profile_finished_card_${record.book.id}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = Icons.Filled.CheckCircle,
        contentDescription = strings.libraryFinishedBadge,
        tint = Color(0xFF1B8A4E),
        modifier = Modifier.size(24.dp),
      )
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = record.book.title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text =
            "${record.book.authors.joinToString(", ").ifBlank { strings.libraryAuthorsUnknown }} • $dateText",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Surface(
        color = Color(0xFF1B8A4E).copy(alpha = 0.16f),
        shape = RoundedCornerShape(999.dp),
      ) {
        Text(
          text = strings.libraryFinishedBadge,
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = Color(0xFF1B8A4E),
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
      }
    }
  }
}
