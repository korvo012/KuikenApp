package com.example.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.IconButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.CommunityRepository
import com.example.data.GoogleAuthHelper
import com.example.data.NewsSocialRepository
import com.example.ui.theme.KazakhOrnamentBackground
import com.example.ui.theme.LocalResponsiveUiSpec
import com.example.ui.theme.isKuikenDarkTheme
import com.example.ui.screens.ContactsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NewsFeedScreen
import com.example.ui.screens.PortalBrowserScreen
import com.example.ui.screens.ScheduleScreen
import com.example.ui.screens.SchoolLifeScreen
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf

private data class NavItemSpec(
  val destination: AppDestination,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

private fun safeAuthStateFlow(): Flow<FirebaseUser?> {
  val auth =
    try {
      Firebase.auth
    } catch (_: Throwable) {
      return flowOf(null)
    }
  return callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth -> trySend(firebaseAuth.currentUser) }
    auth.addAuthStateListener(listener)
    trySend(auth.currentUser)
    awaitClose { auth.removeAuthStateListener(listener) }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KuikenApp(
  uiState: MainUiState,
  viewModel: MainViewModel,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  val authFlow = remember { safeAuthStateFlow() }
  val currentUser by
    authFlow.collectAsStateWithLifecycle(
      initialValue =
        try {
          Firebase.auth.currentUser
        } catch (_: Throwable) {
          null
        }
    )

  LaunchedEffect(Unit) {
    GoogleAuthHelper.attemptAutoSignIn(
      context = context,
      credentialManager = credentialManager,
      onAuthSuccess = {},
      onUnauthenticated = {},
      scope = scope,
    )
  }

  val fbEvent by viewModel.facebookEvent.collectAsStateWithLifecycle()
  val strings = stringsFor(uiState.language)

  LaunchedEffect(fbEvent) {
    when (val ev = fbEvent) {
      is FacebookPublishEvent.PublishedDirect -> {
        Toast.makeText(context, strings.fbPublishedSuccessMsg, Toast.LENGTH_LONG).show()
        viewModel.consumeFacebookEvent()
      }
      is FacebookPublishEvent.OpenComposer -> {
        Toast.makeText(context, strings.fbComposerFallbackMsg, Toast.LENGTH_SHORT).show()
        IntentHelpers.shareToFacebook(
          context = context,
          postText = ev.formattedMessage,
          facebookPageUrl = ev.pageUrl,
          copiedToastMsg = strings.fbCopiedToastMsg,
          errorMsg = strings.noAppError,
        )
        viewModel.consumeFacebookEvent()
      }
      null -> Unit
    }
  }
  val navItems =
    remember(strings) {
      listOf(
        NavItemSpec(
          destination = AppDestination.HOME,
          label = strings.navHome,
          selectedIcon = Icons.Filled.Home,
          unselectedIcon = Icons.Outlined.Home,
          testTag = "nav_home",
        ),
        NavItemSpec(
          destination = AppDestination.SCHEDULE,
          label = strings.navSchedule,
          selectedIcon = Icons.Filled.Schedule,
          unselectedIcon = Icons.Outlined.Schedule,
          testTag = "nav_schedule",
        ),
        NavItemSpec(
          destination = AppDestination.SCHOOL_LIFE,
          label = strings.navSchoolLife,
          selectedIcon = Icons.Filled.School,
          unselectedIcon = Icons.Outlined.School,
          testTag = "nav_school_life",
        ),
        NavItemSpec(
          destination = AppDestination.PORTAL,
          label = strings.navPortal,
          selectedIcon = Icons.Filled.Public,
          unselectedIcon = Icons.Outlined.Public,
          testTag = "nav_portal",
        ),
        NavItemSpec(
          destination = AppDestination.CONTACTS,
          label = strings.navContacts,
          selectedIcon = Icons.Filled.Call,
          unselectedIcon = Icons.Outlined.Call,
          testTag = "nav_contacts",
        ),
      )
    }

  // Return to Home on system Back from secondary tabs
  BackHandler(enabled = uiState.activeDestination != AppDestination.HOME) {
    viewModel.selectDestination(AppDestination.HOME)
  }

  val spec = LocalResponsiveUiSpec.current
  val useRail = spec.isTablet
  val isDark = isKuikenDarkTheme(uiState.themePreference)

  KazakhOrnamentBackground(
    isDark = isDark,
    modifier = Modifier.fillMaxSize(),
  ) {
    Scaffold(
      containerColor = Color.Transparent,
      contentWindowInsets = WindowInsets.safeDrawing,
      topBar = {
        TopAppBar(
          colors =
            TopAppBarDefaults.topAppBarColors(
              containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
              titleContentColor = MaterialTheme.colorScheme.onSurface,
            ),
          title = {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (spec.isNarrowPhone) 8.dp else 10.dp),
          ) {
            Image(
              painter = painterResource(id = R.drawable.ic_kuiken_logo),
              contentDescription = strings.appTitle,
              contentScale = ContentScale.Crop,
              modifier =
                Modifier.size(if (spec.isNarrowPhone) 34.dp else 38.dp).clip(CircleShape),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = strings.appTitle,
                style =
                  if (spec.isNarrowPhone) MaterialTheme.typography.labelLarge
                  else MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = strings.schoolSubtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        },
        actions = {
          val isNewsActive = uiState.activeDestination == AppDestination.NEWS
          IconButton(
            onClick = { viewModel.openNewsFeed() },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("top_news_feed_btn"),
          ) {
            Icon(
              imageVector =
                if (isNewsActive) Icons.Filled.Newspaper else Icons.Outlined.Newspaper,
              contentDescription = strings.navNewsFeed,
              tint =
                if (isNewsActive) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Surface(
            modifier =
              Modifier.padding(end = if (spec.isNarrowPhone) 8.dp else 12.dp)
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(50))
                .clickable { viewModel.toggleLanguage() }
                .testTag("top_language_toggle"),
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(50),
          ) {
            Text(
              text = uiState.language.badge,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              maxLines = 1,
              softWrap = false,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            )
          }
        },
      )
    },
      bottomBar = {
        if (!useRail) {
          NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
          ) {
            navItems.forEach { item ->
              val selected = uiState.activeDestination == item.destination
              NavigationBarItem(
                selected = selected,
                onClick = { viewModel.selectDestination(item.destination) },
                icon = {
                  Icon(
                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                    contentDescription = item.label,
                  )
                },
                label = {
                  Text(
                    text = item.label,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                  )
                },
                modifier = Modifier.testTag(item.testTag),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (useRail) {
          NavigationRail(
            modifier = Modifier.fillMaxHeight(),
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
          ) {
            navItems.forEach { item ->
              val selected = uiState.activeDestination == item.destination
              NavigationRailItem(
                selected = selected,
                onClick = { viewModel.selectDestination(item.destination) },
                icon = {
                  Icon(
                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                    contentDescription = item.label,
                  )
                },
                label = {
                  Text(
                    text = item.label,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                  )
                },
                modifier = Modifier.testTag(item.testTag),
              )
            }
          }
        }

        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
          when (uiState.activeDestination) {
            AppDestination.HOME ->
              HomeScreen(
                uiState = uiState,
                liveBellFlow = viewModel.liveBellState,
                strings = strings,
                currentUser = currentUser,
                onSaveLocalRegistration = {
                  fullName,
                  phone,
                  login,
                  rawPassword,
                  email,
                  roleLabel,
                  areaName,
                  lat,
                  lng ->
                  viewModel.saveLocalRegistration(
                    fullName = fullName,
                    phone = phone,
                    login = login,
                    rawPassword = rawPassword,
                    email = email,
                    roleLabel = roleLabel,
                    areaName = areaName,
                    latitude = lat,
                    longitude = lng,
                  )
                },
                onLoginLocal = { login, pass -> viewModel.loginLocal(login, pass) },
                onClearLocalErrors = { viewModel.clearLocalErrors() },
                onLogoutLocal = { viewModel.logoutLocal() },
                onAuthChanged = {},
                onOpenPortal = { url -> viewModel.openPortalUrl(url) },
                onOpenNewsFeed = { viewModel.openNewsFeed() },
                onOpenSchedule = { viewModel.selectDestination(AppDestination.SCHEDULE) },
                onOpenSchoolLife = { cat -> viewModel.openSchoolLifeCategory(cat) },
                onOpenContacts = { viewModel.selectDestination(AppDestination.CONTACTS) },
              )
            AppDestination.NEWS -> {
              val signedInUser = currentUser
              val appContext = context.applicationContext
              val newsSocialVm: NewsSocialViewModel? =
                if (signedInUser != null) {
                  key(signedInUser.uid) {
                    viewModel(
                      key = "news_social_${signedInUser.uid}",
                      factory =
                        viewModelFactory {
                          initializer {
                            val db =
                              FirebaseFirestore.getInstance(
                                appContext.getString(R.string.firestore_database_id)
                              )
                            NewsSocialViewModel(
                              socialRepository = NewsSocialRepository(db = db),
                              communityRepository = CommunityRepository(db = db),
                              currentUserId = signedInUser.uid,
                            )
                          }
                        },
                    )
                  }
                } else {
                  null
                }

              val socialStream = newsSocialVm?.socialByNewsId?.collectAsStateWithLifecycle()?.value
              val profileStream = newsSocialVm?.currentUserProfile?.collectAsStateWithLifecycle()?.value
              val busyKeys = newsSocialVm?.busyNewsKeys?.collectAsStateWithLifecycle()?.value ?: emptySet()
              val isSubmittingComment =
                newsSocialVm?.isSubmittingComment?.collectAsStateWithLifecycle()?.value ?: false
              val socialActionError =
                newsSocialVm?.actionError?.collectAsStateWithLifecycle()?.value

              val socialMap =
                (socialStream as? FirestoreStreamState.Success)?.data ?: emptyMap()
              val streamError = (socialStream as? FirestoreStreamState.Error)?.message
              val combinedSocialError = socialActionError ?: streamError
              val userProfile = (profileStream as? FirestoreStreamState.Success)?.data
              val fallbackName =
                signedInUser?.displayName?.takeIf { it.isNotBlank() }
                  ?: signedInUser?.email?.substringBefore('@')?.takeIf { it.isNotBlank() }
                  ?: strings.newsSocialDefaultRole
              val resolvedDisplayName =
                userProfile?.fullName?.takeIf { it.isNotBlank() } ?: fallbackName
              val resolvedRoleLabel =
                userProfile?.roleLabel?.takeIf { it.isNotBlank() } ?: strings.newsSocialDefaultRole

              NewsFeedScreen(
                uiState = uiState,
                strings = strings,
                onBack = { viewModel.selectDestination(AppDestination.HOME) },
                onRefreshNews = { viewModel.refreshNews() },
                onUpsertNews = { item, publishFb -> viewModel.upsertNewsItem(item, publishFb) },
                onDeleteNews = { id -> viewModel.deleteNewsItem(id) },
                onResetNews = { viewModel.resetNewsToDefault() },
                onSaveFacebookConfig = { pid, tok -> viewModel.saveFacebookConfig(pid, tok) },
                onResetFacebookConfig = { viewModel.resetFacebookConfig() },
                onLoginLocal = { login, pass -> viewModel.loginLocal(login, pass) },
                onClearLocalErrors = { viewModel.clearLocalErrors() },
                onLogoutLocal = { viewModel.logoutLocal() },
                currentUser = signedInUser,
                userDisplayName = resolvedDisplayName,
                userRoleLabel = resolvedRoleLabel,
                socialMap = socialMap,
                socialError = combinedSocialError,
                busyLikeNewsKeys = busyKeys,
                isSubmittingComment = isSubmittingComment,
                onToggleLike = { newsKey, currentlyLiked ->
                  newsSocialVm?.toggleLike(newsKey, currentlyLiked, resolvedDisplayName)
                },
                onAddComment = { newsKey, text, onSuccess ->
                  newsSocialVm?.addComment(
                    newsKey = newsKey,
                    text = text,
                    fallbackDisplayName = resolvedDisplayName,
                    fallbackRoleLabel = resolvedRoleLabel,
                    onSuccess = onSuccess,
                  )
                },
                onUpdateComment = { commentId, newText, onSuccess ->
                  newsSocialVm?.updateComment(commentId, newText, onSuccess)
                },
                onDeleteComment = { commentId -> newsSocialVm?.deleteComment(commentId) },
                onDismissSocialError = { newsSocialVm?.clearActionError() },
                onLoadOlderNews = { viewModel.loadOlderNews() },
              )
            }
            AppDestination.SCHEDULE ->
              ScheduleScreen(
                uiState = uiState,
                periods = viewModel.getPeriodsForShift(uiState.selectedShift),
                strings = strings,
                onSelectShift = { shift -> viewModel.selectShift(shift) },
                onSelectClass = { className -> viewModel.selectClass(className) },
                onSelectWeekday = { idx -> viewModel.selectWeekday(idx) },
                onOpenPortalTimetable = { url -> viewModel.openPortalUrl(url) },
                onSaveBellPeriod = { period -> viewModel.saveBellPeriod(period) },
                onDeleteBellPeriod = { shift, num -> viewModel.deleteBellPeriod(shift, num) },
                onResetSchedule = { viewModel.resetScheduleToDefault() },
                onUpsertClassLesson = { cls, day, lesson ->
                  viewModel.upsertClassLesson(cls, day, lesson)
                },
                onDeleteClassLesson = { cls, day, num ->
                  viewModel.deleteClassLesson(cls, day, num)
                },
                onResetClassSchedules = { viewModel.resetClassSchedulesToDefault() },
                onSetLockScreenWidgetEnabled = { enabled ->
                  viewModel.setLockScreenWidgetEnabled(enabled)
                },
              )
            AppDestination.SCHOOL_LIFE ->
              SchoolLifeScreen(
                uiState = uiState,
                strings = strings,
                onSelectCategory = { cat -> viewModel.selectSchoolLifeCategory(cat) },
                onQueryChange = { q -> viewModel.updateSchoolLifeQuery(q) },
                onOpenPortalUrl = { url -> viewModel.openPortalUrl(url) },
                onSelectWidgetTeacher = { tid -> viewModel.selectWidgetTeacher(tid) },
                onSetRemindersEnabled = { enabled -> viewModel.setRemindersEnabled(enabled) },
                onUpsertTeacher = { tid, name, room, hr, phone, email, bio ->
                  viewModel.upsertTeacher(tid, name, room, hr, phone, email, bio)
                },
                onDeleteTeacher = { tid -> viewModel.deleteTeacher(tid) },
                onUpsertTeacherLesson = { tid, day, lesson ->
                  viewModel.upsertTeacherLesson(tid, day, lesson)
                },
                onDeleteTeacherLesson = { tid, day, lessonId ->
                  viewModel.deleteTeacherLesson(tid, day, lessonId)
                },
                onResetTeachers = { viewModel.resetTeachersToDefault() },
                onFocusedBack = { viewModel.exitFocusedSchoolLife() },
              )
            AppDestination.PORTAL ->
              PortalBrowserScreen(
                uiState = uiState,
                strings = strings,
              )
            AppDestination.CONTACTS ->
              ContactsScreen(
                uiState = uiState,
                strings = strings,
                onSetLanguage = { lang -> viewModel.setLanguage(lang) },
                onSetTheme = { pref -> viewModel.setThemePreference(pref) },
                onOpenPortalUrl = { url -> viewModel.openPortalUrl(url) },
                onLoginLocal = { login, pass -> viewModel.loginLocal(login, pass) },
                onClearLocalErrors = { viewModel.clearLocalErrors() },
                onLogoutLocal = { viewModel.logoutLocal() },
                onSaveFacebookConfig = { pid, tok -> viewModel.saveFacebookConfig(pid, tok) },
                onResetFacebookConfig = { viewModel.resetFacebookConfig() },
              )
          }
        }
      }
    }
  }
}
