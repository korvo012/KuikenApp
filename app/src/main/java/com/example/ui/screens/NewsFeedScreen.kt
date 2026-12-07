package com.example.ui.screens

import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.credentials.CredentialManager
import coil.compose.AsyncImagePainter
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import coil.size.Precision
import coil.size.Scale
import coil.size.Size
import com.example.R
import com.example.data.GoogleAuthHelper
import com.example.data.NewsSocialRepository
import com.example.data.SchoolRepository
import com.example.model.AppLanguage
import com.example.model.LocalizedText
import com.example.model.NewsSocialSummary
import com.example.model.SchoolNewsItem
import com.example.ui.AppStrings
import com.example.ui.IntentHelpers
import com.example.ui.MainUiState
import com.example.ui.NewsUiState
import com.example.ui.theme.LocalResponsiveUiSpec
import com.google.firebase.auth.FirebaseUser

@Suppress("UNUSED_PARAMETER")
@Composable
fun NewsFeedScreen(
  uiState: MainUiState,
  strings: AppStrings,
  onBack: () -> Unit,
  onRefreshNews: () -> Unit,
  onUpsertNews: (SchoolNewsItem, Boolean) -> Unit,
  onDeleteNews: (String) -> Unit,
  onResetNews: () -> Unit,
  onSaveFacebookConfig: (String, String) -> Unit,
  onResetFacebookConfig: () -> Unit,
  onLoginLocal: (String, String) -> Unit,
  onClearLocalErrors: () -> Unit,
  onLogoutLocal: () -> Unit,
  modifier: Modifier = Modifier,
  currentUser: FirebaseUser? = null,
  userDisplayName: String = "",
  userRoleLabel: String = "",
  socialMap: Map<String, NewsSocialSummary> = emptyMap(),
  socialError: String? = null,
  busyLikeNewsKeys: Set<String> = emptySet(),
  isSubmittingComment: Boolean = false,
  onToggleLike: (String, Boolean) -> Unit = { _, _ -> },
  onAddComment: (String, String, () -> Unit) -> Unit = { _, _, _ -> },
  onUpdateComment: (String, String, () -> Unit) -> Unit = { _, _, _ -> },
  onDeleteComment: (String) -> Unit = {},
  onDismissSocialError: () -> Unit = {},
  onLoadOlderNews: () -> Unit = {},
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  val lang = uiState.language
  val spec = LocalResponsiveUiSpec.current

  var searchQuery by rememberSaveable { mutableStateOf("") }
  var editingNews by remember { mutableStateOf<SchoolNewsItem?>(null) }
  var showNewsDialog by remember { mutableStateOf(false) }
  var showFbConfigDialog by remember { mutableStateOf(false) }
  var selectedPost by remember { mutableStateOf<SchoolNewsItem?>(null) }
  var showSignInPromptDialog by remember { mutableStateOf(false) }
  var isGoogleSigningIn by remember { mutableStateOf(false) }
  var googleSignInError by remember { mutableStateOf<String?>(null) }

  fun triggerGoogleSignIn() {
    if (isGoogleSigningIn) return
    isGoogleSigningIn = true
    googleSignInError = null
    GoogleAuthHelper.onGoogleSignInClicked(
      context = context,
      credentialManager = credentialManager,
      onAuthSuccess = {
        isGoogleSigningIn = false
        showSignInPromptDialog = false
      },
      onAuthError = { err ->
        isGoogleSigningIn = false
        googleSignInError = err
      },
      scope = scope,
      onAuthCancelled = {
        isGoogleSigningIn = false
        googleSignInError = strings.newsSocialAuthCancelledMsg
      },
    )
  }

  fun openNewPostDialog() {
    val now = System.currentTimeMillis()
    editingNews =
      SchoolNewsItem(
        id = "custom_$now",
        title = LocalizedText("", ""),
        dateLabel = SchoolRepository.formatNewsTimestamp(now),
        category = LocalizedText("Facebook", "Facebook"),
        summary = LocalizedText("", ""),
        imageUrl = null,
        articleUrl = SchoolRepository.defaultFacebookUrl(),
        isLiveFromWeb = false,
        publishedAtMillis = now,
      )
    showNewsDialog = true
  }

  val newsState = uiState.newsState
  val allPosts =
    remember(newsState) {
      when (newsState) {
        is NewsUiState.Success -> newsState.items
        NewsUiState.Loading -> emptyList()
      }
    }

  val filteredPosts =
    remember(allPosts, searchQuery, lang) {
      val q = searchQuery.trim().lowercase()
      allPosts.filter { item ->
        q.isEmpty() ||
          item.title.get(lang).lowercase().contains(q) ||
          item.summary.get(lang).lowercase().contains(q) ||
          item.category.get(lang).lowercase().contains(q) ||
          SchoolRepository.displayPublishedTime(item).lowercase().contains(q)
      }
    }

  val displayedPosts =
    remember(filteredPosts, searchQuery, newsState) {
      if (searchQuery.isNotBlank()) {
        filteredPosts
      } else {
        val limit = (newsState as? NewsUiState.Success)?.visibleLimit ?: Int.MAX_VALUE
        filteredPosts.take(limit.coerceAtLeast(1))
      }
    }

  val isRefreshing = (newsState as? NewsUiState.Success)?.isRefreshing == true

  Box(
    modifier = modifier.fillMaxSize().testTag("news_feed_screen"),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 840.dp).fillMaxSize().testTag("news_feed_lazy_column"),
      contentPadding = PaddingValues(horizontal = spec.horizontalPadding, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item(key = "feed_header") {
        FacebookPageFeedBanner(
          schoolName = uiState.schoolFacts.shortName.get(lang),
          strings = strings,
          postCount = displayedPosts.size,
          isRefreshing = isRefreshing || newsState is NewsUiState.Loading,
          onBack = onBack,
          onRefresh = onRefreshNews,
        )
      }

      if (isRefreshing) {
        item(key = "refresh_bar") {
          LinearProgressIndicator(
            modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)),
          )
        }
      }

      val showFbFallbackNotice =
        !isRefreshing && newsState is NewsUiState.Success && !newsState.isFacebookLive
      if (showFbFallbackNotice) {
        item(key = "fb_fallback_notice") {
          Card(
            colors =
              CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
              ),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth().testTag("news_feed_fb_fallback_banner"),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.Public,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(20.dp),
                )
                Text(
                  text = strings.newsFeedOfflineNotice,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                  modifier = Modifier.weight(1f),
                )
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                OutlinedButton(
                  onClick = {
                    IntentHelpers.openUrlExternal(
                      context = context,
                      url = SchoolRepository.defaultFacebookUrl(uiState.facebookPageId),
                      errorMsg = strings.noAppError,
                    )
                  },
                  modifier =
                    Modifier.weight(1f)
                      .minimumInteractiveComponentSize()
                      .testTag("news_feed_open_fb_btn"),
                ) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = strings.openFacebookPageBtn,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                FilledTonalButton(
                  onClick = onRefreshNews,
                  modifier =
                    Modifier.minimumInteractiveComponentSize().testTag("news_feed_retry_fb_btn"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = strings.refresh,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                  )
                }
              }
            }
          }
        }
      }

      item(key = "feed_search_and_filters") {
        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          placeholder = {
            Text(
              text = strings.newsFeedSearchHint,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          },
          leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
          trailingIcon = {
            if (searchQuery.isNotEmpty()) {
              IconButton(
                onClick = { searchQuery = "" },
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(Icons.Filled.Clear, contentDescription = strings.cancelAction)
              }
            }
          },
          singleLine = true,
          shape = MaterialTheme.shapes.large,
          modifier = Modifier.fillMaxWidth().testTag("news_feed_search_input"),
        )
      }

      item(key = "feed_social_bar") {
        NewsSocialAuthBar(
          currentUser = currentUser,
          displayName = userDisplayName.ifBlank { strings.newsSocialDefaultRole },
          roleLabel = userRoleLabel,
          strings = strings,
          isSigningIn = isGoogleSigningIn,
          authError = googleSignInError ?: socialError,
          onDismissAuthError = {
            googleSignInError = null
            onDismissSocialError()
          },
          onSignInClick = { triggerGoogleSignIn() },
        )
      }

      if (uiState.isAdmin) {
        item(key = "feed_admin_bar") {
          LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            item {
              FilledTonalButton(
                onClick = { openNewPostDialog() },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("feed_admin_add_btn"),
              ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = strings.adminAddNewsBtn, style = MaterialTheme.typography.labelMedium)
              }
            }
            item {
              OutlinedButton(
                onClick = { showFbConfigDialog = true },
                modifier =
                  Modifier.minimumInteractiveComponentSize().testTag("feed_admin_fb_config_btn"),
              ) {
                Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = strings.fbConfigBtnShort, style = MaterialTheme.typography.labelMedium)
              }
            }
            if (uiState.hasCustomNews) {
              item {
                OutlinedButton(
                  onClick = onResetNews,
                  modifier =
                    Modifier.minimumInteractiveComponentSize().testTag("feed_admin_reset_btn"),
                ) {
                  Icon(
                    Icons.Filled.Restore,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = strings.adminResetNewsBtn,
                    style = MaterialTheme.typography.labelMedium,
                  )
                }
              }
            }
            item {
              AssistChip(
                onClick = onLogoutLocal,
                leadingIcon = {
                  Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                },
                label = { Text(text = strings.signOutBtn, style = MaterialTheme.typography.labelMedium) },
                modifier =
                  Modifier.minimumInteractiveComponentSize().testTag("feed_admin_logout_btn"),
              )
            }
          }
        }
      }

      when {
        newsState is NewsUiState.Loading -> {
          items(3, key = { "skeleton_$it" }) {
            Card(
              modifier = Modifier.fillMaxWidth().height(150.dp),
              colors =
                CardDefaults.cardColors(
                  containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                ),
              shape = MaterialTheme.shapes.large,
            ) {
              Row(
                modifier = Modifier.fillMaxSize().padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
              ) {
                CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 3.dp)
                Text(
                  text = strings.loadingNews,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
        filteredPosts.isEmpty() -> {
          item(key = "feed_empty") {
            Card(
              modifier = Modifier.fillMaxWidth(),
              colors =
                CardDefaults.cardColors(
                  containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                ),
              shape = MaterialTheme.shapes.large,
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.Newspaper,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(44.dp),
                )
                Text(
                  text = strings.newsFeedEmptyMsg,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (searchQuery.isNotEmpty()) {
                  OutlinedButton(
                    onClick = { searchQuery = "" },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                  ) {
                    Text(text = strings.newsFeedClearFilterBtn)
                  }
                }
              }
            }
          }
        }
        else -> {
          items(
            items = displayedPosts,
            key = { it.id },
            contentType = { "news_post" },
          ) { post ->
            val newsKey = remember(post.id, post.articleUrl) { NewsSocialRepository.newsKeyFor(post) }
            val summary = socialMap[newsKey] ?: NewsSocialSummary()
            NewsFeedPostCard(
              item = post,
              schoolName = uiState.schoolFacts.shortName.get(lang),
              language = lang,
              strings = strings,
              isAdmin = uiState.isAdmin,
              socialSummary = summary,
              isSignedIn = currentUser != null,
              isBusyLike = busyLikeNewsKeys.contains(newsKey),
              onToggleLike = {
                if (currentUser == null) {
                  showSignInPromptDialog = true
                } else {
                  onToggleLike(newsKey, summary.likedByMe)
                }
              },
              onOpenPost = { selectedPost = post },
              onSharePost = {
                IntentHelpers.shareUrl(
                  context = context,
                  title = post.title.get(lang),
                  url = post.videoUrl?.takeIf { it.isNotBlank() } ?: post.articleUrl,
                  errorMsg = strings.noAppError,
                )
              },
              onEdit = {
                editingNews = post
                showNewsDialog = true
              },
              onDelete = { onDeleteNews(post.id) },
            )
          }
          val successNewsState = newsState as? NewsUiState.Success
          if (
            successNewsState != null &&
              searchQuery.isBlank() &&
              displayedPosts.isNotEmpty() &&
              (successNewsState.hasMoreToLoad ||
                successNewsState.isLoadingMore ||
                filteredPosts.size > displayedPosts.size)
          ) {
            item(key = "feed_load_older_footer") {
              val isLoadingMore = successNewsState.isLoadingMore
              FilledTonalButton(
                onClick = { if (!isLoadingMore) onLoadOlderNews() },
                enabled = !isLoadingMore,
                shape = MaterialTheme.shapes.large,
                modifier =
                  Modifier.fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("news_feed_load_older_btn"),
              ) {
                if (isLoadingMore) {
                  CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = strings.loadingOlderNews,
                    style = MaterialTheme.typography.labelLarge,
                  )
                } else {
                  Icon(
                    imageVector = Icons.Filled.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = strings.loadOlderNewsBtn,
                    style = MaterialTheme.typography.labelLarge,
                  )
                }
              }
            }
          }
        }
      }

      item(key = "feed_bottom_spacer") {
        Spacer(modifier = Modifier.height(if (uiState.isAdmin) 76.dp else 12.dp))
      }
    }

    if (uiState.isAdmin) {
      FloatingActionButton(
        onClick = { openNewPostDialog() },
        modifier =
          Modifier.align(Alignment.BottomEnd)
            .padding(16.dp)
            .testTag("feed_fab_add_news"),
      ) {
        Icon(
          imageVector = Icons.Filled.Add,
          contentDescription = strings.adminAddNewsBtn,
        )
      }
    }
  }

  selectedPost?.let { post ->
    val newsKey = remember(post.id, post.articleUrl) { NewsSocialRepository.newsKeyFor(post) }
    val summary = socialMap[newsKey] ?: NewsSocialSummary()
    NewsPostDetailDialog(
      item = post,
      newsKey = newsKey,
      schoolName = uiState.schoolFacts.shortName.get(lang),
      language = lang,
      strings = strings,
      currentUser = currentUser,
      socialSummary = summary,
      isBusyLike = busyLikeNewsKeys.contains(newsKey),
      isSubmittingComment = isSubmittingComment,
      socialError = socialError,
      onToggleLike = { currentlyLiked ->
        if (currentUser == null) {
          showSignInPromptDialog = true
        } else {
          onToggleLike(newsKey, currentlyLiked)
        }
      },
      onRequireSignIn = { showSignInPromptDialog = true },
      onAddComment = { text, onSuccess -> onAddComment(newsKey, text, onSuccess) },
      onUpdateComment = onUpdateComment,
      onDeleteComment = onDeleteComment,
      onDismissSocialError = onDismissSocialError,
      onDismiss = { selectedPost = null },
    )
  }

  if (showSignInPromptDialog && currentUser == null) {
    NewsSocialSignInDialog(
      strings = strings,
      isSigningIn = isGoogleSigningIn,
      errorMsg = googleSignInError,
      onSignInClick = { triggerGoogleSignIn() },
      onDismiss = {
        showSignInPromptDialog = false
        googleSignInError = null
      },
    )
  }

  if (showNewsDialog && uiState.isAdmin && editingNews != null) {
    EditNewsItemDialog(
      initial = editingNews!!,
      strings = strings,
      onDismiss = { showNewsDialog = false },
      onSave = { updated, publishToFacebook ->
        onUpsertNews(updated, publishToFacebook)
        showNewsDialog = false
      },
    )
  }

  if (showFbConfigDialog && uiState.isAdmin) {
    FacebookAutoConfigDialog(
      uiState = uiState,
      strings = strings,
      onSaveConfig = onSaveFacebookConfig,
      onResetConfig = onResetFacebookConfig,
      onDismiss = { showFbConfigDialog = false },
    )
  }
}

@Composable
private fun FacebookPageFeedBanner(
  schoolName: String,
  strings: AppStrings,
  postCount: Int,
  isRefreshing: Boolean,
  onBack: () -> Unit,
  onRefresh: () -> Unit,
) {
  val spec = LocalResponsiveUiSpec.current
  val primary = MaterialTheme.colorScheme.primary
  val tertiary = MaterialTheme.colorScheme.tertiary

  Card(
    shape = MaterialTheme.shapes.large,
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    modifier = Modifier.fillMaxWidth().testTag("news_feed_banner"),
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .background(
            Brush.linearGradient(
              colors = listOf(primary.copy(alpha = 0.92f), tertiary.copy(alpha = 0.85f))
            )
          )
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(spec.cardPadding),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            IconButton(
              onClick = onBack,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("news_feed_back_btn"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = strings.navHome,
                tint = Color.White,
              )
            }
            Image(
              painter = painterResource(id = R.drawable.ic_kuiken_logo),
              contentDescription = schoolName,
              contentScale = ContentScale.Crop,
              modifier = Modifier.size(40.dp).clip(CircleShape),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = strings.newsFeedHeader,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = schoolName,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.86f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          IconButton(
            onClick = onRefresh,
            enabled = !isRefreshing,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("news_feed_refresh_btn"),
          ) {
            if (isRefreshing) {
              CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = Color.White,
                strokeWidth = 2.dp,
              )
            } else {
              Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = strings.refresh,
                tint = Color.White,
              )
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.Start,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            color = Color.White.copy(alpha = 0.14f),
            shape = RoundedCornerShape(50),
          ) {
            Text(
              text = strings.newsFeedPostsCount(postCount),
              style = MaterialTheme.typography.labelSmall,
              color = Color.White,
              maxLines = 1,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun NewsFeedPostCard(
  item: SchoolNewsItem,
  schoolName: String,
  language: AppLanguage,
  strings: AppStrings,
  isAdmin: Boolean,
  socialSummary: NewsSocialSummary,
  isSignedIn: Boolean,
  isBusyLike: Boolean,
  onToggleLike: () -> Unit,
  onOpenPost: () -> Unit,
  onSharePost: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  var expanded by remember(item.id) { mutableStateOf(false) }
  val title = item.title.get(language)
  val body = item.summary.get(language)
  val isExpandable = body.length > 150

  ElevatedCard(
    shape = MaterialTheme.shapes.large,
    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
    modifier =
      Modifier.fillMaxWidth()
        .clip(MaterialTheme.shapes.large)
        .clickable(onClick = onOpenPost)
        .testTag("news_feed_post_${item.id}"),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      // Author / Source Header
      Row(
        modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Image(
            painter = painterResource(id = R.drawable.ic_kuiken_logo),
            contentDescription = schoolName,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(34.dp).clip(CircleShape),
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = schoolName,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            val timeDisplay =
              remember(item.dateLabel, item.publishedAtMillis) {
                SchoolRepository.displayPublishedTime(item)
              }
            if (timeDisplay.isNotBlank()) {
              Text(
                text = timeDisplay,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        Surface(
          color = MaterialTheme.colorScheme.secondaryContainer,
          shape = RoundedCornerShape(8.dp),
        ) {
          Text(
            text = item.category.get(language),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }

      val allPhotos =
        remember(item.imageUrl, item.mediaUrls, item.videoUrl) {
          (listOfNotNull(item.imageUrl) + item.mediaUrls)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .ifEmpty { listOfNotNull(SchoolRepository.youtubeThumbnailUrl(item.videoUrl)) }
        }
      val hasVideo = !item.videoUrl.isNullOrBlank()

      if (allPhotos.isNotEmpty()) {
        Spacer(modifier = Modifier.height(10.dp))
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .padding(horizontal = 14.dp)
              .height(205.dp)
              .clip(MaterialTheme.shapes.medium)
              .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
        ) {
          NewsPostPhoto(
            photoCandidates = allPhotos,
            contentDescription = title,
            fallbackLabel = strings.photoLoadFallbackLabel,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
          if (allPhotos.size > 1) {
            Surface(
              color = Color.Black.copy(alpha = 0.65f),
              shape = RoundedCornerShape(50),
              modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.PhotoLibrary,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(13.dp),
                )
                Text(
                  text = "${allPhotos.size}",
                  style = MaterialTheme.typography.labelSmall,
                  color = Color.White,
                )
              }
            }
          }
          if (hasVideo) {
            Surface(
              color = Color.Black.copy(alpha = 0.68f),
              shape = CircleShape,
              modifier = Modifier.align(Alignment.Center).size(52.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Filled.PlayArrow,
                  contentDescription = strings.watchYoutubeVideoBtn,
                  tint = Color.White,
                  modifier = Modifier.size(32.dp),
                )
              }
            }
          }
        }
      } else if (hasVideo) {
        Spacer(modifier = Modifier.height(10.dp))
        Surface(
          color = MaterialTheme.colorScheme.secondaryContainer,
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.PlayCircleFilled,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(28.dp),
            )
            Text(
              text = strings.watchYoutubeVideoBtn,
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
          }
        }
      }

      Column(
        modifier = Modifier.fillMaxWidth().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
        )

        if (body.isNotBlank() && !body.equals(title, ignoreCase = true)) {
          Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = if (expanded) Int.MAX_VALUE else 4,
            overflow = TextOverflow.Ellipsis,
          )
          if (isExpandable) {
            TextButton(
              onClick = { expanded = !expanded },
              contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Text(
                text = if (expanded) strings.newsFeedShowLess else strings.newsFeedReadMore,
                style = MaterialTheme.typography.labelLarge,
              )
            }
          }
        }

        NewsCardSocialCompactRow(
          summary = socialSummary,
          isSignedIn = isSignedIn,
          isBusyLike = isBusyLike,
          strings = strings,
          likeTestTag = "news_like_btn_${item.id}",
          commentTestTag = "news_comment_btn_${item.id}",
          onLikeClick = onToggleLike,
          onCommentClick = onOpenPost,
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Button(
            onClick = onOpenPost,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Icon(
              imageVector =
                if (hasVideo) Icons.Filled.PlayArrow else Icons.Filled.Newspaper,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = if (hasVideo) strings.watchYoutubeVideoBtn else strings.readPostInApp,
              style = MaterialTheme.typography.labelMedium,
            )
          }

          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = onSharePost,
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(
                imageVector = Icons.Filled.Share,
                contentDescription = strings.shareLink,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
              )
            }
            if (isAdmin) {
              IconButton(
                onClick = onEdit,
                modifier =
                  Modifier.minimumInteractiveComponentSize()
                    .testTag("feed_admin_edit_${item.id}"),
              ) {
                Icon(
                  imageVector = Icons.Filled.Edit,
                  contentDescription = strings.editAction,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(20.dp),
                )
              }
              IconButton(
                onClick = onDelete,
                modifier =
                  Modifier.minimumInteractiveComponentSize()
                    .testTag("feed_admin_delete_${item.id}"),
              ) {
                Icon(
                  imageVector = Icons.Filled.Delete,
                  contentDescription = strings.deleteAction,
                  tint = MaterialTheme.colorScheme.error,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
internal fun NewsPostDetailDialog(
  item: SchoolNewsItem,
  newsKey: String,
  schoolName: String,
  language: AppLanguage,
  strings: AppStrings,
  currentUser: FirebaseUser?,
  socialSummary: NewsSocialSummary,
  isBusyLike: Boolean,
  isSubmittingComment: Boolean,
  socialError: String?,
  onToggleLike: (Boolean) -> Unit,
  onRequireSignIn: () -> Unit,
  onAddComment: (String, () -> Unit) -> Unit,
  onUpdateComment: (String, String, () -> Unit) -> Unit,
  onDeleteComment: (String) -> Unit,
  onDismissSocialError: () -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val title = item.title.get(language)
  val body = item.summary.get(language)
  val videoUrl = item.videoUrl?.takeIf { it.isNotBlank() }
  val isDirectVideo = remember(videoUrl) { SchoolRepository.isDirectVideoStreamUrl(videoUrl) }
  val isYoutubeVideo = remember(videoUrl) { SchoolRepository.extractYoutubeVideoId(videoUrl) != null }
  val allPhotos =
    remember(item.imageUrl, item.mediaUrls, videoUrl) {
      (listOfNotNull(item.imageUrl) + item.mediaUrls)
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .distinct()
        .ifEmpty { listOfNotNull(SchoolRepository.youtubeThumbnailUrl(videoUrl)) }
    }
  var activePhotoIndex by remember(item.id) { mutableIntStateOf(0) }
  var viewerStartIndex by remember(item.id) { mutableStateOf<Int?>(null) }
  val timeDisplay =
    remember(item.dateLabel, item.publishedAtMillis) {
      SchoolRepository.displayPublishedTime(item)
    }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      shape = MaterialTheme.shapes.extraLarge,
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 4.dp,
      modifier =
        Modifier.fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 24.dp)
          .widthIn(max = 680.dp)
          .testTag("news_post_detail_dialog"),
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Image(
              painter = painterResource(id = R.drawable.ic_kuiken_logo),
              contentDescription = schoolName,
              contentScale = ContentScale.Crop,
              modifier = Modifier.size(36.dp).clip(CircleShape),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = schoolName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              if (timeDisplay.isNotBlank()) {
                Text(
                  text = timeDisplay,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("news_detail_close_btn"),
          ) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = strings.closePostBtn,
            )
          }
        }

        HorizontalDivider()

        Column(
          modifier =
            Modifier.weight(1f, fill = false)
              .verticalScroll(rememberScrollState())
              .padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = RoundedCornerShape(8.dp),
          ) {
            Text(
              text = item.category.get(language),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }

          Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )

          if (videoUrl != null && isDirectVideo) {
            InAppDirectVideoPlayer(
              videoUrl = videoUrl,
              modifier = Modifier.fillMaxWidth(),
            )
          } else if (allPhotos.isNotEmpty()) {
            val orderedCandidates =
              remember(allPhotos, activePhotoIndex) {
                val selected = allPhotos.getOrNull(activePhotoIndex)
                if (selected != null) listOf(selected) + allPhotos.filterIndexed { i, _ -> i != activePhotoIndex }
                else allPhotos
              }
            Box(
              modifier =
                Modifier.fillMaxWidth()
                  .height(240.dp)
                  .clip(MaterialTheme.shapes.medium)
                  .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                  .clickable {
                    if (videoUrl != null && isYoutubeVideo) {
                      IntentHelpers.openUrlExternal(context, videoUrl, strings.noAppError)
                    } else {
                      viewerStartIndex = activePhotoIndex
                    }
                  }
                  .testTag("news_detail_primary_photo")
            ) {
              NewsPostPhoto(
                photoCandidates = orderedCandidates,
                contentDescription = title,
                fallbackLabel = strings.photoLoadFallbackLabel,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
              )
              if (videoUrl != null && isYoutubeVideo) {
                Surface(
                  color = Color.Black.copy(alpha = 0.72f),
                  shape = CircleShape,
                  modifier = Modifier.align(Alignment.Center).size(60.dp),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = Icons.Filled.PlayArrow,
                      contentDescription = strings.watchYoutubeVideoBtn,
                      tint = Color.White,
                      modifier = Modifier.size(36.dp),
                    )
                  }
                }
              } else {
                Surface(
                  color = Color.Black.copy(alpha = 0.55f),
                  shape = RoundedCornerShape(50),
                  modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.ZoomIn,
                      contentDescription = null,
                      tint = Color.White,
                      modifier = Modifier.size(15.dp),
                    )
                    if (allPhotos.size > 1) {
                      Text(
                        text = "${activePhotoIndex + 1} / ${allPhotos.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                      )
                    }
                  }
                }
              }
            }
          }

          if (allPhotos.size > 1) {
            LazyRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.fillMaxWidth().testTag("news_detail_photo_strip"),
            ) {
              itemsIndexed(allPhotos) { index, photoUrl ->
                val isSelected = index == activePhotoIndex
                NewsPostPhoto(
                  photoCandidates = listOf(photoUrl),
                  contentDescription = "$title (${index + 1})",
                  fallbackLabel = "",
                  contentScale = ContentScale.Crop,
                  modifier =
                    Modifier.size(72.dp)
                      .clip(MaterialTheme.shapes.small)
                      .border(
                        width = if (isSelected) 2.dp else 1.dp,
                        color =
                          if (isSelected) MaterialTheme.colorScheme.primary
                          else MaterialTheme.colorScheme.outlineVariant,
                        shape = MaterialTheme.shapes.small,
                      )
                      .clickable {
                        activePhotoIndex = index
                      },
                )
              }
            }
          }

          if (videoUrl != null && !isDirectVideo) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              FilledTonalButton(
                onClick = { IntentHelpers.openUrlExternal(context, videoUrl, strings.noAppError) },
                modifier =
                  Modifier.weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("open_youtube_external_btn"),
              ) {
                Icon(Icons.Filled.SmartDisplay, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text =
                    if (isYoutubeVideo) strings.openInYoutubeBtn else strings.watchYoutubeVideoBtn,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }

          if (body.isNotBlank() && !body.equals(title, ignoreCase = true)) {
            Text(
              text = body,
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }

          NewsPostSocialSection(
            newsKey = newsKey,
            summary = socialSummary,
            currentUser = currentUser,
            isBusyLike = isBusyLike,
            isSubmittingComment = isSubmittingComment,
            socialError = socialError,
            strings = strings,
            onToggleLike = onToggleLike,
            onRequireSignIn = onRequireSignIn,
            onAddComment = onAddComment,
            onUpdateComment = onUpdateComment,
            onDeleteComment = onDeleteComment,
            onDismissSocialError = onDismissSocialError,
          )
        }

        HorizontalDivider()

        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(
            onClick = {
              IntentHelpers.shareUrl(
                context = context,
                title = title,
                url = videoUrl ?: item.articleUrl,
                errorMsg = strings.noAppError,
              )
            },
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Icon(
              imageVector = Icons.Filled.Share,
              contentDescription = strings.shareLink,
              tint = MaterialTheme.colorScheme.primary,
            )
          }
          Button(
            onClick = onDismiss,
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Text(text = strings.closePostBtn)
          }
        }
      }
    }
  }

  viewerStartIndex?.let { startIndex ->
    FullScreenPhotoViewerDialog(
      photos = allPhotos,
      initialIndex = startIndex,
      title = title,
      closeLabel = strings.closePostBtn,
      onDismiss = { viewerStartIndex = null },
    )
  }
}

@Composable
private fun InAppDirectVideoPlayer(
  videoUrl: String,
  modifier: Modifier = Modifier,
) {
  var isLoading by remember(videoUrl) { mutableStateOf(true) }
  var hasError by remember(videoUrl) { mutableStateOf(false) }
  var videoViewRef by remember(videoUrl) { mutableStateOf<VideoView?>(null) }

  DisposableEffect(videoUrl) {
    onDispose {
      runCatching { videoViewRef?.stopPlayback() }
    }
  }

  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .aspectRatio(16f / 9f)
        .clip(MaterialTheme.shapes.medium)
        .background(Color.Black)
        .testTag("in_app_video_player"),
    contentAlignment = Alignment.Center,
  ) {
    if (!hasError) {
      AndroidView(
        factory = { ctx ->
          VideoView(ctx).apply {
            val controller = MediaController(ctx)
            controller.setAnchorView(this)
            setMediaController(controller)
            setVideoURI(Uri.parse(videoUrl))
            setOnPreparedListener { mp ->
              isLoading = false
              mp.isLooping = false
              start()
            }
            setOnErrorListener { _, _, _ ->
              isLoading = false
              hasError = true
              true
            }
            videoViewRef = this
          }
        },
        modifier = Modifier.fillMaxSize(),
      )
    }

    if (isLoading && !hasError) {
      CircularProgressIndicator(
        color = Color.White,
        modifier = Modifier.size(36.dp),
      )
    }
    if (hasError) {
      Icon(
        imageVector = Icons.Filled.PlayCircleFilled,
        contentDescription = null,
        tint = Color.White.copy(alpha = 0.7f),
        modifier = Modifier.size(48.dp),
      )
    }
  }
}

@Composable
private fun FullScreenPhotoViewerDialog(
  photos: List<String>,
  initialIndex: Int,
  title: String,
  closeLabel: String,
  onDismiss: () -> Unit,
) {
  if (photos.isEmpty()) return
  val pagerState =
    rememberPagerState(
      initialPage = initialIndex.coerceIn(0, photos.lastIndex),
      pageCount = { photos.size },
    )

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(Color.Black)
          .testTag("full_screen_photo_viewer"),
    ) {
      HorizontalPager(
        state = pagerState,
        modifier = Modifier.fillMaxSize(),
      ) { page ->
        var scale by remember(page) { mutableFloatStateOf(1f) }
        var offset by remember(page) { mutableStateOf(Offset.Zero) }
        Box(
          modifier =
            Modifier.fillMaxSize()
              .pointerInput(page) {
                detectTapGestures(
                  onDoubleTap = {
                    if (scale > 1.05f) {
                      scale = 1f
                      offset = Offset.Zero
                    } else {
                      scale = 2.2f
                    }
                  }
                )
              }
              .pointerInput(page) {
                detectTransformGestures { _, pan, zoom, _ ->
                  val newScale = (scale * zoom).coerceIn(1f, 4f)
                  scale = newScale
                  offset = if (newScale > 1.02f) offset + pan else Offset.Zero
                }
              },
          contentAlignment = Alignment.Center,
        ) {
          NewsPostPhoto(
            photoCandidates = listOf(photos[page]),
            contentDescription = "$title (${page + 1})",
            fallbackLabel = title,
            contentScale = ContentScale.Fit,
            darkBackdrop = true,
            modifier =
              Modifier.fillMaxSize()
                .graphicsLayer(
                  scaleX = scale,
                  scaleY = scale,
                  translationX = offset.x,
                  translationY = offset.y,
                ),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 18.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          color = Color.Black.copy(alpha = 0.6f),
          shape = RoundedCornerShape(50),
        ) {
          Text(
            text = "${pagerState.currentPage + 1} / ${photos.size}",
            style = MaterialTheme.typography.labelLarge,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
          )
        }
        IconButton(
          onClick = onDismiss,
          modifier =
            Modifier.minimumInteractiveComponentSize()
              .clip(CircleShape)
              .background(Color.Black.copy(alpha = 0.6f))
              .testTag("photo_viewer_close_btn"),
        ) {
          Icon(
            imageVector = Icons.Filled.Close,
            contentDescription = closeLabel,
            tint = Color.White,
          )
        }
      }
    }
  }
}

@Composable
private fun NewsPostPhoto(
  photoCandidates: List<String>,
  contentDescription: String,
  fallbackLabel: String,
  contentScale: ContentScale,
  modifier: Modifier = Modifier,
  darkBackdrop: Boolean = false,
) {
  val context = LocalContext.current
  var candidateIndex by remember(photoCandidates) { mutableIntStateOf(0) }
  val activeUrl = photoCandidates.getOrNull(candidateIndex)

  if (activeUrl == null) {
    Box(
      modifier =
        modifier.background(
          if (darkBackdrop) Color.Black
          else MaterialTheme.colorScheme.surfaceVariant
        ),
      contentAlignment = Alignment.Center,
    ) {
      Image(
        painter = painterResource(id = R.drawable.img_school_hero),
        contentDescription = contentDescription,
        contentScale = contentScale,
        modifier = Modifier.fillMaxSize(),
      )
      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(Color.Black.copy(alpha = if (darkBackdrop) 0.35f else 0.28f))
      )
      if (fallbackLabel.isNotBlank()) {
        Surface(
          color = Color.Black.copy(alpha = 0.56f),
          shape = RoundedCornerShape(50),
          modifier = Modifier.align(Alignment.BottomStart).padding(10.dp),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Photo,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(13.dp),
            )
            Text(
              text = fallbackLabel,
              style = MaterialTheme.typography.labelSmall,
              color = Color.White,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
    return
  }

  val request =
    remember(activeUrl, context, darkBackdrop) {
      ImageRequest.Builder(context)
        .data(activeUrl)
        .apply {
          if (!darkBackdrop) {
            size(Size(960, 640))
            precision(Precision.INEXACT)
            scale(Scale.FILL)
          }
        }
        .crossfade(120)
        .build()
    }

  val painter = rememberAsyncImagePainter(model = request)
  val state = painter.state

  Box(modifier = modifier, contentAlignment = Alignment.Center) {
    Image(
      painter = painter,
      contentDescription = contentDescription,
      contentScale = contentScale,
      modifier = Modifier.fillMaxSize(),
    )

    when (state) {
      is AsyncImagePainter.State.Loading,
      is AsyncImagePainter.State.Empty -> {
        Box(
          modifier =
            Modifier.fillMaxSize()
              .background(
                if (darkBackdrop) Color.Black
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
              ),
          contentAlignment = Alignment.Center,
        ) {
          CircularProgressIndicator(
            modifier = Modifier.size(28.dp),
            strokeWidth = 2.5.dp,
            color = if (darkBackdrop) Color.White else MaterialTheme.colorScheme.primary,
          )
        }
      }
      is AsyncImagePainter.State.Error -> {
        LaunchedEffect(activeUrl, candidateIndex) {
          candidateIndex += 1
        }
        Box(
          modifier =
            Modifier.fillMaxSize()
              .background(
                if (darkBackdrop) Color.Black
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
              )
        )
      }
      is AsyncImagePainter.State.Success -> {
        val drawable = state.result.drawable
        val isTinyPlaceholder =
          (drawable.intrinsicWidth in 0..32) || (drawable.intrinsicHeight in 0..32)
        if (isTinyPlaceholder) {
          LaunchedEffect(activeUrl, candidateIndex) {
            candidateIndex += 1
          }
          Box(
            modifier =
              Modifier.fillMaxSize()
                .background(
                  if (darkBackdrop) Color.Black
                  else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                ),
            contentAlignment = Alignment.Center,
          ) {
            CircularProgressIndicator(
              modifier = Modifier.size(24.dp),
              strokeWidth = 2.dp,
              color = if (darkBackdrop) Color.White else MaterialTheme.colorScheme.primary,
            )
          }
        }
      }
    }
  }
}
