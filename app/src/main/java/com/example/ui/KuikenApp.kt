package com.example.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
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
import com.example.data.QmzhCloudRepository
import com.example.data.TeacherProfileHelper
import com.example.model.KuikenGeoDefaults
import com.example.model.MapPin
import com.example.model.QmzhAccessHelper
import com.example.model.SchoolLifeCategory
import com.example.model.SchoolNewsItem
import com.example.model.UserDirectoryEntry
import com.example.model.UserRegistration
import com.example.ui.components.AsyncDrawableImage
import com.example.ui.theme.KazakhOrnamentBackground
import com.example.ui.theme.LocalResponsiveUiSpec
import com.example.ui.theme.isKuikenDarkTheme
import com.example.ui.screens.BookReaderScreen
import com.example.ui.screens.ClubsModuleScreen
import com.example.ui.screens.ContactsScreen
import com.example.ui.screens.EditTeacherProfileScreen
import com.example.ui.screens.FacebookAutoConfigScreen
import com.example.ui.screens.FullScreenMapScreen
import com.example.ui.screens.FullScreenPage
import com.example.ui.screens.FullScreenPhotoViewerScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InAppPdfViewerScreen
import com.example.ui.screens.LibraryBookSearchScreen
import com.example.ui.screens.LocalPdfFileViewerScreen
import com.example.ui.screens.NewsFeedScreen
import com.example.ui.screens.NewsPostDetailScreen
import com.example.ui.screens.PasswordRecoveryScreen
import com.example.ui.screens.ProfileAuthScreen
import com.example.ui.screens.QmzhSubmitScreen
import com.example.ui.screens.ScheduleScreen
import com.example.ui.screens.SchoolLifeScreen
import com.example.ui.screens.SchoolSearchScreen
import com.example.ui.screens.TeacherProfileScreen
import com.example.ui.screens.UserProfileScreen
import com.example.ui.screens.UsersDatabaseScreen
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.withContext

private data class NavItemSpec(
  val destination: AppDestination,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

private data class AuthStateSnapshot(
  val user: FirebaseUser? = null,
  val isLoaded: Boolean = false,
)

private fun safeAuthStateFlow(): Flow<AuthStateSnapshot> =
  callbackFlow {
    val auth =
      withContext(Dispatchers.IO) {
        try {
          Firebase.auth
        } catch (_: Throwable) {
          null
        }
      }
    if (auth == null) {
      trySend(AuthStateSnapshot(user = null, isLoaded = true))
      close()
      return@callbackFlow
    }
    val listener =
      FirebaseAuth.AuthStateListener { firebaseAuth ->
        trySend(AuthStateSnapshot(user = firebaseAuth.currentUser, isLoaded = true))
      }
    auth.addAuthStateListener(listener)
    trySend(AuthStateSnapshot(user = auth.currentUser, isLoaded = true))
    awaitClose { auth.removeAuthStateListener(listener) }
  }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KuikenApp(
  uiState: MainUiState,
  viewModel: MainViewModel,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManagerDelegate =
    remember(context) { lazy(LazyThreadSafetyMode.NONE) { CredentialManager.create(context) } }
  val authFlow = remember { safeAuthStateFlow() }
  val authSnapshot by authFlow.collectAsStateWithLifecycle(initialValue = AuthStateSnapshot())
  val currentUser = authSnapshot.user

  val fbEvent by viewModel.facebookEvent.collectAsStateWithLifecycle()
  val recoveryState by viewModel.recoveryState.collectAsStateWithLifecycle()
  val passwordChangeState by viewModel.passwordChangeState.collectAsStateWithLifecycle()
  val profileEditState by viewModel.profileEditState.collectAsStateWithLifecycle()
  val cloudNonAdminPurgeDone by viewModel.cloudNonAdminPurgeDone.collectAsStateWithLifecycle()
  val iinMergeMessage by viewModel.iinMergeMessage.collectAsStateWithLifecycle()
  val kmzhScanState by viewModel.kmzhScanState.collectAsStateWithLifecycle()
  val qmzhSubmissions by viewModel.qmzhSubmissions.collectAsStateWithLifecycle()
  val qmzhVerifyState by viewModel.qmzhVerifyState.collectAsStateWithLifecycle()
  val isZavuchAccount by viewModel.isZavuchAccount.collectAsStateWithLifecycle()
  val isZavuchPanelUnlocked by viewModel.zavuchPanelUnlocked.collectAsStateWithLifecycle()
  val libraryLanguage by viewModel.libraryLanguage.collectAsStateWithLifecycle()
  val libraryGenre by viewModel.libraryGenre.collectAsStateWithLifecycle()
  val libraryBooksState by viewModel.libraryBooksState.collectAsStateWithLifecycle()
  val librarySearchQuery by viewModel.librarySearchQuery.collectAsStateWithLifecycle()
  val librarySearchLanguage by viewModel.librarySearchLanguage.collectAsStateWithLifecycle()
  val librarySearchState by viewModel.librarySearchState.collectAsStateWithLifecycle()
  val offlineSavedBooks by viewModel.offlineSavedBooks.collectAsStateWithLifecycle()
  val savedOfflineBookIds =
    remember(offlineSavedBooks) { offlineSavedBooks.map { it.book.id }.toSet() }
  val savingOfflineBookIds by viewModel.savingOfflineBookIds.collectAsStateWithLifecycle()
  val bookReadingProgress by viewModel.bookReadingProgress.collectAsStateWithLifecycle()
  val userBookLibraryData by viewModel.userBookLibraryData.collectAsStateWithLifecycle()
  val favoriteBookIds =
    remember(userBookLibraryData.favorites) {
      userBookLibraryData.favorites.map { it.id }.toSet()
    }
  val finishedBookIds =
    remember(userBookLibraryData.finishedBooks) {
      userBookLibraryData.finishedBooks.map { it.book.id }.toSet()
    }
  val bookmarkedPages =
    remember(userBookLibraryData.bookmarks) {
      userBookLibraryData.bookmarks.mapValues { it.value.pageIndex }
    }
  val readerBookText by viewModel.readerBookText.collectAsStateWithLifecycle()
  val isReaderTextLoading by viewModel.isReaderTextLoading.collectAsStateWithLifecycle()
  val strings = stringsFor(uiState.language)
  val isRegisteredUser =
    currentUser != null || uiState.isAdmin || uiState.localRegistration?.isLoggedIn == true
  val isNonAdminSignedIn =
    currentUser != null || (uiState.localRegistration?.isLoggedIn == true && !uiState.isAdmin)
  val isVerifiedCloudAdmin =
    currentUser?.isEmailVerified == true &&
      currentUser?.email.equals(KuikenGeoDefaults.ADMIN_EMAIL, ignoreCase = true)
  val canAccessUsersDatabase = uiState.isAdmin || isVerifiedCloudAdmin
  val activeUserId =
    currentUser?.uid
      ?: uiState.localRegistration?.takeIf { it.isLoggedIn }?.userId.orEmpty()
  val effectiveBookUserId =
    if (isRegisteredUser) activeUserId.ifBlank { if (uiState.isAdmin) "local_admin" else "" }
    else ""

  // Observe own ҚМЖ submissions across ALL tabs so sound notifications arrive immediately when Zavuch reviews.
  LaunchedEffect(currentUser?.uid, uiState.localRegistration?.userId) {
    val uid = currentUser?.uid ?: return@LaunchedEffect
    val localUid = uiState.localRegistration?.userId.orEmpty()
    viewModel.syncPendingLocalQmzhToCloud(googleUid = uid, localUserId = localUid)
    try {
      QmzhCloudRepository(context.applicationContext)
        .observeOwnSubmissions()
        .catch { error ->
          if (error is CancellationException) throw error
          android.util.Log.w("KuikenApp", "QMZH review stream failed", error)
        }
        .collect { docs ->
          viewModel.syncQmzhCloudReviews(uid, docs)
        }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      android.util.Log.w("KuikenApp", "QMZH repository init failed", e)
    }
  }

  val fullScreenStack = remember { mutableStateListOf<FullScreenPage>() }
  fun pushPage(page: FullScreenPage) {
    fullScreenStack.add(page)
  }
  fun popPage() {
    if (fullScreenStack.isNotEmpty()) {
      fullScreenStack.removeAt(fullScreenStack.lastIndex)
    }
  }

  var isDeletingAllUsers by rememberSaveable { mutableStateOf(false) }
  var pdfCacheRefreshNonce by remember { mutableIntStateOf(0) }
  var showTeachersTab by rememberSaveable { mutableStateOf(false) }
  var teacherSearchQuery by rememberSaveable { mutableStateOf("") }
  var teacherWeekdayIndex by rememberSaveable { mutableIntStateOf(uiState.selectedWeekdayIndex) }
  var isTeacherFullWeekMode by rememberSaveable { mutableStateOf(true) }

  val signedInGoogleUser = currentUser
  val sharedCommunityVm: CommunityViewModel? =
    if (signedInGoogleUser != null) {
      val appContext = context.applicationContext
      key("${signedInGoogleUser.uid}_$isVerifiedCloudAdmin") {
        viewModel(
          key = "app_community_${signedInGoogleUser.uid}_$isVerifiedCloudAdmin",
          factory =
            viewModelFactory {
              initializer {
                val db =
                  FirebaseFirestore.getInstance(
                    appContext.getString(R.string.firestore_database_id)
                  )
                CommunityViewModel(
                  repository = CommunityRepository(db = db),
                  currentUserId = signedInGoogleUser.uid,
                  isVerifiedCloudAdmin = isVerifiedCloudAdmin,
                )
              }
            },
        )
      }
    } else {
      null
    }
  val cloudProfileState =
    sharedCommunityVm?.currentUserProfile?.collectAsStateWithLifecycle()?.value
  val cloudProfile: UserRegistration? =
    (cloudProfileState as? FirestoreStreamState.Success)?.data
  val isShowingUsersDb = fullScreenStack.lastOrNull() is FullScreenPage.UsersDatabase
  val cloudDirState =
    if (isShowingUsersDb && isVerifiedCloudAdmin) {
      sharedCommunityVm?.userDirectory?.collectAsStateWithLifecycle()?.value
    } else {
      null
    }
  val cloudDirectory: List<UserDirectoryEntry> =
    (cloudDirState as? FirestoreStreamState.Success)?.data ?: emptyList()
  val cloudPinsState =
    if (isShowingUsersDb && isVerifiedCloudAdmin) {
      sharedCommunityVm?.mapPins?.collectAsStateWithLifecycle()?.value
    } else {
      null
    }
  val cloudPins: List<MapPin> =
    (cloudPinsState as? FirestoreStreamState.Success)?.data ?: emptyList()

  val resolvedStudentClass =
    cloudProfile?.schoolClass?.takeIf { it.isNotBlank() }
      ?: uiState.localRegistration?.takeIf { it.isLoggedIn && !it.isAdmin }?.schoolClass.orEmpty()

  LaunchedEffect(activeUserId, resolvedStudentClass, uiState.classSchedules.isEmpty()) {
    if (resolvedStudentClass.isNotBlank() && uiState.classSchedules.isNotEmpty()) {
      viewModel.applyStudentClassScheduleIfPresent(resolvedStudentClass)
    }
  }

  LaunchedEffect(iinMergeMessage) {
    iinMergeMessage?.let { msg ->
      Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
      viewModel.dismissIinMergeMessage()
    }
  }

  LaunchedEffect(signedInGoogleUser?.uid, isVerifiedCloudAdmin, cloudNonAdminPurgeDone) {
    if (isVerifiedCloudAdmin && cloudNonAdminPurgeDone == false && sharedCommunityVm != null) {
      sharedCommunityVm.deleteAllNonAdminCloudUsers { res ->
        if (res.isSuccess) {
          viewModel.markCloudNonAdminPurgeDone()
        }
      }
    }
  }

  val requestedProfileTab by viewModel.requestedProfileTab.collectAsStateWithLifecycle()

  LaunchedEffect(
    uiState.hasLoadedInitialPrefs,
    authSnapshot.isLoaded,
    activeUserId,
    isRegisteredUser,
  ) {
    if (!uiState.hasLoadedInitialPrefs || !authSnapshot.isLoaded) return@LaunchedEffect
    val widgetUid =
      if (isRegisteredUser) activeUserId.ifBlank { if (uiState.isAdmin) "local_admin" else "" }
      else ""
    viewModel.syncActiveWidgetUserId(widgetUid.takeIf { it.isNotBlank() })
    viewModel.syncBookUserSession(widgetUid)
  }

  LaunchedEffect(requestedProfileTab, isRegisteredUser) {
    val tab = requestedProfileTab ?: return@LaunchedEffect
    viewModel.consumeRequestedProfileTab()
    fullScreenStack.removeAll { it is FullScreenPage.Profile }
    pushPage(FullScreenPage.Profile(tab))
  }

  LaunchedEffect(isRegisteredUser, canAccessUsersDatabase) {
    if (!isRegisteredUser) {
      fullScreenStack.removeAll { it is FullScreenPage.LocalPdfViewer }
    }
    if (!canAccessUsersDatabase) {
      fullScreenStack.removeAll {
        it is FullScreenPage.UsersDatabase || it is FullScreenPage.FacebookConfig
      }
    }
  }

  val signOutAll: () -> Unit = {
    if (currentUser != null) {
      GoogleAuthHelper.signOut(credentialManagerDelegate.value, scope) {}
    }
    if (uiState.isAdmin || uiState.localRegistration?.isLoggedIn == true) {
      viewModel.logoutLocal()
    }
  }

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
          selectedIcon = Icons.Filled.Assignment,
          unselectedIcon = Icons.Outlined.Assignment,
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
  BackHandler(
    enabled = fullScreenStack.isEmpty() && uiState.activeDestination != AppDestination.HOME
  ) {
    viewModel.selectDestination(AppDestination.HOME)
  }

  val isNewsActiveOrDetail =
    uiState.activeDestination == AppDestination.NEWS ||
      fullScreenStack.any { it is FullScreenPage.NewsDetail }
  val sharedNewsSocialVm: NewsSocialViewModel? =
    if (signedInGoogleUser != null && isNewsActiveOrDetail) {
      val appContext = context.applicationContext
      key(signedInGoogleUser.uid) {
        viewModel(
          key = "news_social_${signedInGoogleUser.uid}",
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
                  currentUserId = signedInGoogleUser.uid,
                )
              }
            },
        )
      }
    } else {
      null
    }
  val sharedSocialStream =
    sharedNewsSocialVm?.socialByNewsId?.collectAsStateWithLifecycle()?.value
  val sharedSocialProfileStream =
    sharedNewsSocialVm?.currentUserProfile?.collectAsStateWithLifecycle()?.value
  val sharedBusyKeys =
    sharedNewsSocialVm?.busyNewsKeys?.collectAsStateWithLifecycle()?.value ?: emptySet()
  val sharedIsSubmittingComment =
    sharedNewsSocialVm?.isSubmittingComment?.collectAsStateWithLifecycle()?.value ?: false
  val sharedSocialActionError =
    sharedNewsSocialVm?.actionError?.collectAsStateWithLifecycle()?.value
  val sharedSocialMap =
    (sharedSocialStream as? FirestoreStreamState.Success)?.data ?: emptyMap()
  val sharedSocialError =
    sharedSocialActionError ?: (sharedSocialStream as? FirestoreStreamState.Error)?.message
  val sharedNewsUserProfile =
    (sharedSocialProfileStream as? FirestoreStreamState.Success)?.data
  val fallbackNewsName =
    signedInGoogleUser?.displayName?.takeIf { it.isNotBlank() }
      ?: signedInGoogleUser?.email?.substringBefore('@')?.takeIf { it.isNotBlank() }
      ?: strings.newsSocialDefaultRole
  val resolvedNewsDisplayName =
    sharedNewsUserProfile?.fullName?.takeIf { it.isNotBlank() } ?: fallbackNewsName
  val resolvedNewsRoleLabel =
    sharedNewsUserProfile?.roleLabel?.takeIf { it.isNotBlank() } ?: strings.newsSocialDefaultRole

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
        Column {
          TopAppBar(
            colors =
              TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                titleContentColor = MaterialTheme.colorScheme.onSurface,
              ),
            title = {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (spec.isNarrowPhone) 8.dp else 10.dp),
              ) {
                Surface(
                  shape = CircleShape,
                  border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                  color = MaterialTheme.colorScheme.surface,
                ) {
                  AsyncDrawableImage(
                    resId = R.drawable.ic_kuiken_logo,
                    contentDescription = strings.appTitle,
                    targetMaxPx = 128,
                    contentScale = ContentScale.Crop,
                    modifier =
                      Modifier.size(if (spec.isNarrowPhone) 34.dp else 38.dp).clip(CircleShape),
                  )
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = strings.appTitle,
                    style =
                      if (spec.isNarrowPhone) MaterialTheme.typography.titleSmall
                      else MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = strings.schoolSubtitle.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            },
            actions = {
              Surface(
                modifier =
                  Modifier.padding(end = 6.dp)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { viewModel.toggleLanguage() }
                    .testTag("top_language_toggle"),
                color = MaterialTheme.colorScheme.secondary,
                shape = RoundedCornerShape(8.dp),
              ) {
                Text(
                  text = uiState.language.badge,
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSecondary,
                  maxLines = 1,
                  softWrap = false,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                )
              }

              val openProfileAction = {
                if (fullScreenStack.lastOrNull() !is FullScreenPage.Profile) {
                  fullScreenStack.removeAll { it is FullScreenPage.Profile }
                  pushPage(FullScreenPage.Profile())
                }
              }
              if (isRegisteredUser) {
                Surface(
                  modifier =
                    Modifier.padding(end = if (spec.isNarrowPhone) 8.dp else 12.dp)
                      .minimumInteractiveComponentSize()
                      .clip(RoundedCornerShape(50))
                      .clickable(onClick = openProfileAction)
                      .testTag("top_profile_btn"),
                  color = MaterialTheme.colorScheme.primary,
                  shape = RoundedCornerShape(50),
                ) {
                  Row(
                    modifier =
                      Modifier.padding(
                        horizontal = if (spec.isNarrowPhone) 10.dp else 12.dp,
                        vertical = 7.dp,
                      ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Person,
                      contentDescription = strings.profileTitle,
                      tint = MaterialTheme.colorScheme.onPrimary,
                      modifier = Modifier.size(18.dp),
                    )
                    if (!spec.isNarrowPhone) {
                      Text(
                        text = strings.profileTabInfo,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary,
                        maxLines = 1,
                        softWrap = false,
                      )
                    }
                  }
                }
              } else {
                Surface(
                  modifier =
                    Modifier.padding(end = if (spec.isNarrowPhone) 8.dp else 12.dp)
                      .minimumInteractiveComponentSize()
                      .clip(RoundedCornerShape(50))
                      .clickable(onClick = openProfileAction)
                      .testTag("top_profile_btn"),
                  color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                  shape = RoundedCornerShape(50),
                ) {
                  Row(
                    modifier =
                      Modifier.padding(
                        horizontal = if (spec.isNarrowPhone) 10.dp else 12.dp,
                        vertical = 7.dp,
                      ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Outlined.AccountCircle,
                      contentDescription = strings.profileTitle,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(18.dp),
                    )
                    if (!spec.isNarrowPhone) {
                      Text(
                        text = strings.profileTabInfo,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        softWrap = false,
                      )
                    }
                  }
                }
              }
            },
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
      },
      bottomBar = {
        if (!useRail) {
          Column {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            NavigationBar(
              containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            ) {
              val navColors =
                NavigationBarItemDefaults.colors(
                  selectedIconColor = MaterialTheme.colorScheme.primary,
                  selectedTextColor = MaterialTheme.colorScheme.primary,
                  indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                  unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                  unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              navItems.forEach { item ->
                val selected = uiState.activeDestination == item.destination
                NavigationBarItem(
                  selected = selected,
                  onClick = { viewModel.selectDestination(item.destination) },
                  colors = navColors,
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
                      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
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
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (useRail) {
          NavigationRail(
            modifier = Modifier.fillMaxHeight(),
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
          ) {
            val railColors =
              NavigationRailItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.primary,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            navItems.forEach { item ->
              val selected = uiState.activeDestination == item.destination
              NavigationRailItem(
                selected = selected,
                onClick = { viewModel.selectDestination(item.destination) },
                colors = railColors,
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
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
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
                onSignOutAll = signOutAll,
                onOpenPortal = { url ->
                  IntentHelpers.openUrlExternal(
                    context = context,
                    url = url.ifBlank { com.example.data.SchoolRepository.PORTAL_URL },
                    errorMsg = strings.noAppError,
                  )
                },
                onOpenNewsFeed = { viewModel.openNewsFeed() },
                onOpenSchedule = { viewModel.selectDestination(AppDestination.SCHEDULE) },
                onOpenSchoolLife = { cat -> viewModel.openSchoolLifeCategory(cat) },
                onOpenContacts = { viewModel.selectDestination(AppDestination.CONTACTS) },
                onOpenFullMap = { pins, lat, lng ->
                  pushPage(
                    FullScreenPage.MapViewer(
                      schoolTitle = uiState.schoolFacts.shortName.get(uiState.language),
                      schoolAddress = uiState.schoolFacts.address.get(uiState.language),
                      geoUri = uiState.schoolFacts.geoUri,
                      pins = pins,
                      focusLat = lat,
                      focusLng = lng,
                    )
                  )
                },
              )
            AppDestination.NEWS -> {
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
                currentUser = signedInGoogleUser,
                userDisplayName = resolvedNewsDisplayName,
                userRoleLabel = resolvedNewsRoleLabel,
                socialMap = sharedSocialMap,
                socialError = sharedSocialError,
                busyLikeNewsKeys = sharedBusyKeys,
                isSubmittingComment = sharedIsSubmittingComment,
                onToggleLike = { newsKey, currentlyLiked ->
                  sharedNewsSocialVm?.toggleLike(newsKey, currentlyLiked, resolvedNewsDisplayName)
                },
                onAddComment = { newsKey, text, onSuccess ->
                  sharedNewsSocialVm?.addComment(
                    newsKey = newsKey,
                    text = text,
                    fallbackDisplayName = resolvedNewsDisplayName,
                    fallbackRoleLabel = resolvedNewsRoleLabel,
                    onSuccess = onSuccess,
                  )
                },
                onUpdateComment = { commentId, newText, onSuccess ->
                  sharedNewsSocialVm?.updateComment(commentId, newText, onSuccess)
                },
                onDeleteComment = { commentId -> sharedNewsSocialVm?.deleteComment(commentId) },
                onDismissSocialError = { sharedNewsSocialVm?.clearActionError() },
                onLoadOlderNews = { viewModel.loadOlderNews() },
                onOpenNewsDetail = { post -> pushPage(FullScreenPage.NewsDetail(post)) },
              )
            }
            AppDestination.SCHEDULE ->
              ScheduleScreen(
                uiState = uiState,
                periods = viewModel.getPeriodsForShift(uiState.selectedShift),
                strings = strings,
                isRegistered = isRegisteredUser,
                onRequireAuth = {
                  fullScreenStack.removeAll { it is FullScreenPage.Profile }
                  pushPage(FullScreenPage.Profile())
                },
                onSelectShift = { shift -> viewModel.selectShift(shift) },
                onSelectClass = { className -> viewModel.selectClass(className) },
                onSelectWeekday = { idx -> viewModel.selectWeekday(idx) },
                onOpenPortalTimetable = { url ->
                  IntentHelpers.openUrlExternal(
                    context = context,
                    url = url.ifBlank { com.example.data.SchoolRepository.PORTAL_URL },
                    errorMsg = strings.noAppError,
                  )
                },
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
                showTeachersTab = showTeachersTab,
                onSetShowTeachersTab = { showTeachersTab = it },
                teacherSearchQuery = teacherSearchQuery,
                onTeacherQueryChange = { teacherSearchQuery = it },
                onSelectCategory = { cat -> viewModel.selectSchoolLifeCategory(cat) },
                onQueryChange = { q -> viewModel.updateSchoolLifeQuery(q) },
                onOpenPortalUrl = { url ->
                  IntentHelpers.openUrlExternal(
                    context = context,
                    url = url.ifBlank { com.example.data.SchoolRepository.PORTAL_URL },
                    errorMsg = strings.noAppError,
                  )
                },
                onSelectWidgetTeacher = { tid -> viewModel.selectWidgetTeacher(tid) },
                onSetRemindersEnabled = { enabled -> viewModel.setRemindersEnabled(enabled) },
                onOpenTeacherProfile = { tid -> pushPage(FullScreenPage.TeacherProfile(tid)) },
                onOpenEditTeacher = { teacher ->
                  pushPage(FullScreenPage.EditTeacher(teacher?.teacherId))
                },
                onDeleteTeacher = { tid -> viewModel.deleteTeacher(tid) },
                onResetTeachers = { viewModel.resetTeachersToDefault() },
                onOpenSchoolSearch = { q -> pushPage(FullScreenPage.SchoolSearch(q)) },
                onOpenClubsModule = { moduleType ->
                  pushPage(FullScreenPage.ClubsModule(moduleType))
                },
                onFocusedBack = { viewModel.exitFocusedSchoolLife() },
                isRegistered = isRegisteredUser,
                onRequireRegistration = {
                  fullScreenStack.removeAll { it is FullScreenPage.Profile }
                  pushPage(FullScreenPage.Profile())
                },
                libraryLanguage = libraryLanguage,
                libraryGenre = libraryGenre,
                libraryBooksState = libraryBooksState,
                savedOfflineBookIds = savedOfflineBookIds,
                savingOfflineBookIds = savingOfflineBookIds,
                favoriteBookIds = favoriteBookIds,
                finishedBookIds = finishedBookIds,
                bookmarkedPages = bookmarkedPages,
                onEnsureLibraryLoaded = { viewModel.ensureLibraryLoaded() },
                onSelectLibraryLanguage = { langFilter -> viewModel.selectLibraryLanguage(langFilter) },
                onSelectLibraryGenre = { genre -> viewModel.selectLibraryGenre(genre) },
                onRefreshLibraryBooks = { viewModel.refreshLibraryBooks() },
                onLoadMoreLibraryBooks = { viewModel.loadMoreLibraryBooks() },
                onReadBook = { book -> pushPage(FullScreenPage.BookReader(book)) },
                onToggleSaveOfflineBook = { book -> viewModel.toggleSaveBookOffline(book) },
                onToggleFavoriteBook = { book ->
                  if (isRegisteredUser && effectiveBookUserId.isNotBlank()) {
                    viewModel.toggleFavoriteBook(book)
                  } else {
                    Toast.makeText(context, strings.libraryAuthRequiredMsg, Toast.LENGTH_SHORT).show()
                    fullScreenStack.removeAll { it is FullScreenPage.Profile }
                    pushPage(FullScreenPage.Profile())
                  }
                },
                onOpenLibrarySearch = { pushPage(FullScreenPage.LibraryBookSearch()) },
              )
            AppDestination.PORTAL -> {
              val localReg = uiState.localRegistration?.takeIf { it.isLoggedIn }
              val effectiveUid =
                activeUserId.ifBlank { if (uiState.isAdmin) "local_admin" else "" }
              val qmzhRoleLabel =
                cloudProfile?.roleLabel?.takeIf { it.isNotBlank() }
                  ?: localReg?.roleLabel
              val qmzhLinkedTeacherId =
                cloudProfile?.linkedTeacherId
                  ?: localReg?.linkedTeacherId
                  ?: uiState.personalTeacherByUser[effectiveUid]
              val qmzhSubject =
                cloudProfile?.teachingSubject?.takeIf { it.isNotBlank() }
                  ?: localReg?.teachingSubject
              val qmzhOwnerName =
                cloudProfile?.fullName?.takeIf { it.isNotBlank() }
                  ?: signedInGoogleUser?.displayName?.takeIf { it.isNotBlank() }
                  ?: localReg?.fullName?.takeIf { it.isNotBlank() }
                  ?: ""
              val isTeacherAllowed =
                isRegisteredUser &&
                  QmzhAccessHelper.isTeacherAccount(
                    roleLabel = qmzhRoleLabel,
                    linkedTeacherId = qmzhLinkedTeacherId,
                    teachingSubject = qmzhSubject,
                    isAdmin = uiState.isAdmin || isVerifiedCloudAdmin,
                  )
              val linkedTeacherSchedule =
                remember(uiState.teacherSchedules, qmzhLinkedTeacherId) {
                  qmzhLinkedTeacherId?.let { tid ->
                    uiState.teacherSchedules.firstOrNull { it.teacherId == tid }
                  }
                }
              val qmzhScheduleSlots =
                remember(
                  linkedTeacherSchedule,
                  effectiveUid,
                  uiState.personalTempLessons,
                  uiState.personalSwaps,
                  uiState.shortTermPlans,
                  uiState.firstShiftPeriods,
                  uiState.secondShiftPeriods,
                  qmzhSubmissions,
                ) {
                  runCatching {
                    com.example.data.QmzhScheduleWindowHelper.buildUpcomingSlots(
                      teacher = linkedTeacherSchedule,
                      userId = effectiveUid,
                      userTempLessons = uiState.personalTempLessons,
                      userSwaps = uiState.personalSwaps,
                      allShortTermPlans = uiState.shortTermPlans,
                      firstShiftPeriods = uiState.firstShiftPeriods,
                      secondShiftPeriods = uiState.secondShiftPeriods,
                      submissions = qmzhSubmissions,
                    )
                  }.onFailure { err ->
                    android.util.Log.w("KuikenApp", "Failed building ҚМЖ schedule slots", err)
                  }.getOrDefault(emptyList())
                }
              QmzhSubmitScreen(
                isTeacherAllowed = isTeacherAllowed,
                isRegisteredUser = isRegisteredUser,
                ownerName = qmzhOwnerName,
                activeUserId = effectiveUid,
                availableClasses = remember(uiState.classSchedules) { uiState.classSchedules.map { it.className }.distinct() },
                scheduleSlots = qmzhScheduleSlots,
                hasLinkedTeacherSchedule = linkedTeacherSchedule != null,
                canSyncToCloud = signedInGoogleUser != null,
                submissions = qmzhSubmissions,
                verifyState = qmzhVerifyState,
                strings = strings,
                onUploadDocument = { uri, overrideClass, targetDateIso, targetSubject ->
                  viewModel.verifyAndUploadQmzh(
                    userId = effectiveUid,
                    ownerName = qmzhOwnerName,
                    sourceUri = uri,
                    canSyncCloud = signedInGoogleUser != null,
                    overrideClassName = overrideClass,
                    targetDateIso = targetDateIso,
                    targetSubject = targetSubject,
                  )
                },
                onClearVerifyState = { viewModel.clearQmzhVerifyState() },
                onOpenProfileAuthOrAccount = {
                  fullScreenStack.removeAll { it is FullScreenPage.Profile }
                  pushPage(FullScreenPage.Profile(0))
                },
                onOpenProfileFolders = {
                  fullScreenStack.removeAll { it is FullScreenPage.Profile }
                  pushPage(FullScreenPage.Profile(4))
                },
                onOpenPersonalSchedule = {
                  fullScreenStack.removeAll { it is FullScreenPage.Profile }
                  pushPage(FullScreenPage.Profile(1))
                },
                onOpenLocalPdf = { path, title, sub ->
                  pushPage(FullScreenPage.LocalPdfViewer(path, title, sub))
                },
              )
            }
            AppDestination.CONTACTS ->
              ContactsScreen(
                uiState = uiState,
                strings = strings,
                onSetLanguage = { lang -> viewModel.setLanguage(lang) },
                onSetTheme = { pref -> viewModel.setThemePreference(pref) },
                onOpenPortalUrl = { url ->
                  IntentHelpers.openUrlExternal(
                    context = context,
                    url = url.ifBlank { com.example.data.SchoolRepository.PORTAL_URL },
                    errorMsg = strings.noAppError,
                  )
                },
                onLoginLocal = { login, pass -> viewModel.loginLocal(login, pass) },
                onClearLocalErrors = { viewModel.clearLocalErrors() },
                onLogoutLocal = { viewModel.logoutLocal() },
                onSaveFacebookConfig = { pid, tok -> viewModel.saveFacebookConfig(pid, tok) },
                onResetFacebookConfig = { viewModel.resetFacebookConfig() },
                isNonAdminSignedIn = isNonAdminSignedIn,
                isVerifiedCloudAdmin = isVerifiedCloudAdmin,
                onOpenUsersDatabase = { pushPage(FullScreenPage.UsersDatabase) },
                onOpenFullMap = {
                  pushPage(
                    FullScreenPage.MapViewer(
                      schoolTitle = uiState.schoolFacts.shortName.get(uiState.language),
                      schoolAddress = uiState.schoolFacts.address.get(uiState.language),
                      geoUri = uiState.schoolFacts.geoUri,
                      pins = emptyList(),
                      focusLat = KuikenGeoDefaults.SCHOOL_LAT,
                      focusLng = KuikenGeoDefaults.SCHOOL_LNG,
                    )
                  )
                },
              )
          }
        }
      }
    }

    fullScreenStack.lastOrNull()?.let { activePage ->
      val pageContainerModifier =
        if (activePage is FullScreenPage.PhotoViewer) {
          Modifier.fillMaxSize().pointerInput(Unit) {}
        } else {
          Modifier.fillMaxSize().pointerInput(Unit) {}
        }
      KazakhOrnamentBackground(
        isDark = isDark,
        modifier = pageContainerModifier,
      ) {
        when (activePage) {
          is FullScreenPage.Profile -> {
            if (isRegisteredUser) {
              val effectiveUid = activeUserId.ifBlank { if (uiState.isAdmin) "local_admin" else "" }
              var zavuchCloudDocs by remember { mutableStateOf<List<com.example.model.QmzhCloudDoc>>(emptyList()) }
              var zavuchError by remember { mutableStateOf<String?>(null) }
              LaunchedEffect(signedInGoogleUser?.uid, isVerifiedCloudAdmin, isZavuchPanelUnlocked) {
                if (!isVerifiedCloudAdmin || !isZavuchPanelUnlocked || signedInGoogleUser == null) {
                  zavuchCloudDocs = emptyList()
                  zavuchError = null
                  return@LaunchedEffect
                }
                zavuchError = null
                try {
                  QmzhCloudRepository(context.applicationContext)
                    .observeAllSchoolSubmissions()
                    .catch { error ->
                      if (error is CancellationException) throw error
                      zavuchError = error.localizedMessage ?: "Бұлттан оқу қатесі"
                    }
                    .collect { docs ->
                      zavuchCloudDocs = docs
                    }
                } catch (e: CancellationException) {
                  throw e
                } catch (e: Exception) {
                  zavuchError = e.localizedMessage ?: "Бұлттан оқу қатесі"
                }
              }
              UserProfileScreen(
                uiState = uiState,
                currentUser = signedInGoogleUser,
                cloudProfile = cloudProfile,
                communityViewModel = sharedCommunityVm,
                strings = strings,
                activeUserId = effectiveUid,
                canAccessUsersDatabase = canAccessUsersDatabase,
                passwordChangeState = passwordChangeState,
                profileEditState = profileEditState,
                kmzhScanState = kmzhScanState,
                initialTab = activePage.initialTab,
                onChangeLocalPassword = { uid, cur, newP, confP ->
                  viewModel.changeLocalPassword(uid, cur, newP, confP)
                },
                onResetPasswordChangeState = { viewModel.resetPasswordChangeState() },
                onUpdateLocalProfile = { uid, input -> viewModel.updateLocalProfile(uid, input) },
                onResetProfileEditState = { viewModel.resetProfileEditState() },
                onClearTestHistory = { uid -> viewModel.clearTestHistory(uid) },
                onSignOut = signOutAll,
                onOpenTeacherProfile = { tid -> pushPage(FullScreenPage.TeacherProfile(tid)) },
                onOpenUsersDatabase = { pushPage(FullScreenPage.UsersDatabase) },
                onSyncTeacherAfterGoogleSave = { input ->
                  val uid = signedInGoogleUser?.uid
                  if (!uid.isNullOrBlank()) {
                    viewModel.syncTeacherProfileForGoogleAccount(
                      firebaseUid = uid,
                      fullName = input.fullName,
                      phone = input.phone,
                      email = input.email,
                      roleLabel = input.roleLabel,
                      teachingSubject = input.teachingSubject,
                      iin = input.iin,
                      experienceYears = input.experienceYears,
                    )
                  }
                },
                onUpsertTempLesson = { existingId, startIso, endIso, dayIdx, num, shiftInt, subj, cls, rm ->
                  viewModel.upsertPersonalTempLesson(
                    userId = effectiveUid,
                    existingId = existingId,
                    startDateIso = startIso,
                    endDateIso = endIso,
                    dayIndex = dayIdx,
                    lessonNumber = num,
                    shift = shiftInt,
                    subject = subj,
                    className = cls,
                    room = rm,
                  )
                },
                onImportTempTeacherClass = { teacherId, className, startIso, endIso ->
                  viewModel.importTempTeacherClassSchedule(
                    userId = effectiveUid,
                    teacherId = teacherId,
                    className = className,
                    startDateIso = startIso,
                    endDateIso = endIso,
                  )
                },
                onDeleteTempLesson = { id -> viewModel.deletePersonalTempLesson(id) },
                onMoveOrSwapPersonalLesson = { src, dayIdx, num, shiftInt, occ ->
                  viewModel.moveOrSwapPersonalLesson(
                    userId = effectiveUid,
                    sourceItem = src,
                    targetDayIndex = dayIdx,
                    targetLessonNumber = num,
                    targetShift = shiftInt,
                    occupyingItem = occ,
                  )
                },
                onResetPersonalSwaps = { viewModel.resetPersonalSwaps(effectiveUid) },
                onUploadKmzhPdf = { pdfUri, defaultSubject ->
                  viewModel.scanAndSaveKmzhPdf(
                    userId = effectiveUid,
                    sourcePdfUri = pdfUri,
                    defaultSubject = defaultSubject,
                  )
                },
                onDismissKmzhScanState = { viewModel.clearKmzhScanState() },
                onDeleteKmzhPlan = { id -> viewModel.deleteShortTermPlan(id) },
                onDeleteKmzhGroup = { ids -> viewModel.deleteShortTermPlanGroup(effectiveUid, ids) },
                onUpdateKmzhGroup = { ids, newTitle, newClassName, newSubject ->
                  viewModel.updateShortTermPlanGroup(
                    userId = effectiveUid,
                    ids = ids,
                    newCustomTitle = newTitle,
                    newClassName = newClassName,
                    newSubject = newSubject,
                  )
                },
                onOpenLocalPdf = { path, title, sub ->
                  pushPage(FullScreenPage.LocalPdfViewer(path, title, sub))
                },
                userBookLibraryData = userBookLibraryData,
                savedOfflineBookIds = savedOfflineBookIds,
                onOpenBook = { book -> pushPage(FullScreenPage.BookReader(book)) },
                onToggleFavoriteBook = { book -> viewModel.toggleFavoriteBook(book) },
                onRemoveBookBookmark = { bookId -> viewModel.removeBookBookmark(bookId) },
                onSelectPersonalTeacher = { tid -> viewModel.selectPersonalTeacher(effectiveUid, tid) },
                onToggleLockScreenWidget = { enabled -> viewModel.setLockScreenWidgetEnabled(enabled) },
                qmzhSubmissions = qmzhSubmissions,
                onDeleteQmzhSubmission = { sub ->
                  viewModel.moveQmzhToTrash(
                    submissionId = sub.id,
                    syncedToCloud = sub.syncedToCloud,
                    canSyncCloud = signedInGoogleUser != null,
                  ) { res ->
                    val msg =
                      if (res.isSuccess) "ҚМЖ себетке салынды"
                      else "Телефонда себетке салынды (бұлт қатесі)"
                    android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
                  }
                },
                onRestoreQmzhSubmission = { sub ->
                  viewModel.restoreQmzhFromTrash(
                    submissionId = sub.id,
                    syncedToCloud = sub.syncedToCloud,
                    canSyncCloud = signedInGoogleUser != null,
                  ) { res ->
                    val msg =
                      if (res.isSuccess) "ҚМЖ қалпына келтірілді"
                      else "Телефонда қалпына келтірілді (бұлт қатесі)"
                    android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
                  }
                },
                isZavuchAdmin = isVerifiedCloudAdmin,
                isZavuchAccount = isZavuchAccount,
                isZavuchUnlocked = isZavuchPanelUnlocked,
                hasCloudZavuchAuth = isVerifiedCloudAdmin && signedInGoogleUser != null,
                canSyncQmzhToCloud = signedInGoogleUser != null,
                onSyncQmzhToCloud = { sub ->
                  viewModel.uploadSingleQmzhToCloud(sub) { res ->
                    val msg =
                      if (res.isSuccess) "ҚМЖ бұлтқа жіберілді"
                      else res.exceptionOrNull()?.localizedMessage ?: "Бұлтқа жіберу қатесі"
                    android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
                  }
                },
                onUnlockZavuchPanel = { login, password ->
                  viewModel.unlockZavuchPanel(login, password)
                },
                onLockZavuchPanel = { viewModel.lockZavuchPanel() },
                zavuchCloudDocs = zavuchCloudDocs,
                zavuchError = zavuchError,
                onSubmitZavuchReview = { submissionId, status, comment ->
                  viewModel.reviewSchoolQmzh(submissionId, status, comment) { res ->
                    if (res.isSuccess) {
                      android.widget.Toast.makeText(
                        context,
                        "Шешім сәтті сақталды",
                        android.widget.Toast.LENGTH_SHORT,
                      ).show()
                    } else {
                      android.widget.Toast.makeText(
                        context,
                        res.exceptionOrNull()?.localizedMessage ?: "Сақтау қатесі",
                        android.widget.Toast.LENGTH_LONG,
                      ).show()
                    }
                  }
                },
                onDeleteZavuchCloudDoc = { submissionId ->
                  viewModel.trashCloudQmzhAsZavuch(submissionId) { res ->
                    if (res.isSuccess) {
                      android.widget.Toast.makeText(
                        context,
                        "ҚМЖ себетке салынды",
                        android.widget.Toast.LENGTH_SHORT,
                      ).show()
                    } else {
                      android.widget.Toast.makeText(
                        context,
                        res.exceptionOrNull()?.localizedMessage ?: "Себетке салу қатесі",
                        android.widget.Toast.LENGTH_LONG,
                      ).show()
                    }
                  }
                },
                onRestoreZavuchCloudDoc = { submissionId ->
                  viewModel.restoreCloudQmzhAsZavuch(submissionId) { res ->
                    if (res.isSuccess) {
                      android.widget.Toast.makeText(
                        context,
                        "ҚМЖ қалпына келтірілді",
                        android.widget.Toast.LENGTH_SHORT,
                      ).show()
                    } else {
                      android.widget.Toast.makeText(
                        context,
                        res.exceptionOrNull()?.localizedMessage ?: "Қалпына келтіру қатесі",
                        android.widget.Toast.LENGTH_LONG,
                      ).show()
                    }
                  }
                },
                onDismiss = ::popPage,
              )
            } else {
              ProfileAuthScreen(
                language = uiState.language,
                strings = strings,
                localRegistration = uiState.localRegistration,
                localLoginError = uiState.localLoginError,
                localRegError = uiState.localRegError,
                isAdmin = uiState.isAdmin,
                onSaveLocalRegistration = { input ->
                  viewModel.saveLocalRegistration(
                    fullName = input.fullName,
                    phone = input.phone,
                    login = input.login,
                    rawPassword = input.rawPassword,
                    email = input.email,
                    roleLabel = input.roleLabel,
                    areaName = input.areaName,
                    latitude = input.latitude,
                    longitude = input.longitude,
                    birthDate = input.birthDate,
                    gender = input.gender,
                    schoolClass = input.schoolClass,
                    teachingSubject = input.teachingSubject,
                    iin = input.iin,
                    experienceYears = input.experienceYears,
                  )
                },
                onLoginLocal = { login, pass -> viewModel.loginLocal(login, pass) },
                onClearLocalErrors = { viewModel.clearLocalErrors() },
                onLogoutLocal = { viewModel.logoutLocal() },
                onAuthChanged = {},
                onResetPasswordRecovery = { viewModel.resetPasswordRecoveryState() },
                onOpenPasswordRecovery = { initialId ->
                  pushPage(FullScreenPage.PasswordRecovery(initialId))
                },
                onDismiss = ::popPage,
              )
            }
          }
          FullScreenPage.UsersDatabase -> {
            if (canAccessUsersDatabase) {
              UsersDatabaseScreen(
                strings = strings,
                localUsers = uiState.adminRegisteredUsers,
                cloudDirectory = cloudDirectory,
                cloudPins = cloudPins,
                isDeletingUsers = isDeletingAllUsers,
                onDeleteAllNonAdminUsers = {
                  viewModel.deleteAllNonAdminLocalAccounts()
                  if (isVerifiedCloudAdmin && sharedCommunityVm != null) {
                    isDeletingAllUsers = true
                    sharedCommunityVm.deleteAllNonAdminCloudUsers { res ->
                      isDeletingAllUsers = false
                      if (res.isSuccess) {
                        viewModel.markCloudNonAdminPurgeDone()
                        Toast.makeText(context, strings.usersDbDeletedAllMsg, Toast.LENGTH_SHORT).show()
                      } else {
                        Toast.makeText(context, strings.usersDbExportErrorMsg, Toast.LENGTH_SHORT).show()
                      }
                    }
                  } else {
                    Toast.makeText(context, strings.usersDbDeletedAllMsg, Toast.LENGTH_SHORT).show()
                  }
                },
                onDismiss = ::popPage,
              )
            }
          }
          is FullScreenPage.TeacherProfile -> {
            val teacher =
              uiState.teacherSchedules.firstOrNull { it.teacherId == activePage.teacherId }
            if (teacher != null) {
              val canEditTeacher = viewModel.canEditTeacherProfile(teacher, activeUserId)
              val normalizedAccountIin =
                TeacherProfileHelper.normalizeIin(
                  cloudProfile?.iin ?: uiState.localRegistration?.iin.orEmpty()
                )
              val isOwnTeacher =
                isRegisteredUser &&
                  activeUserId.isNotBlank() &&
                  (teacher.linkedUserId == activeUserId ||
                    uiState.localRegistration?.linkedTeacherId == teacher.teacherId ||
                    cloudProfile?.linkedTeacherId == teacher.teacherId ||
                    (normalizedAccountIin.length == 12 &&
                      TeacherProfileHelper.normalizeIin(teacher.iin.orEmpty()) == normalizedAccountIin))
              TeacherProfileScreen(
                teacher = teacher,
                uiState = uiState,
                strings = strings,
                canEditTeacher = canEditTeacher,
                selectedWeekdayIndex = teacherWeekdayIndex,
                isFullWeekMode = isTeacherFullWeekMode,
                isRegistered = isRegisteredUser,
                isOwnTeacherProfile = isOwnTeacher,
                activeUserId = activeUserId,
                onRequireAuth = {
                  fullScreenStack.removeAll { it is FullScreenPage.Profile }
                  pushPage(FullScreenPage.Profile())
                },
                onMoveOrSwapPersonalLesson = { src, dayIdx, num, shiftInt, occ ->
                  viewModel.moveOrSwapPersonalLesson(
                    userId = activeUserId,
                    sourceItem = src,
                    targetDayIndex = dayIdx,
                    targetLessonNumber = num,
                    targetShift = shiftInt,
                    occupyingItem = occ,
                  )
                },
                onResetPersonalSwaps = { viewModel.resetPersonalSwaps(activeUserId) },
                onBack = ::popPage,
                onToggleScheduleMode = { full -> isTeacherFullWeekMode = full },
                onSelectWeekday = { idx -> teacherWeekdayIndex = idx },
                onSelectWidgetTeacher = { tid -> viewModel.selectWidgetTeacher(tid) },
                onEditTeacherProfile = { t ->
                  pushPage(FullScreenPage.EditTeacher(t.teacherId))
                },
                onUpsertTeacherLesson = { tid, day, lesson ->
                  viewModel.upsertTeacherLesson(tid, day, lesson)
                },
                onDeleteTeacherLesson = { tid, day, lessonId ->
                  viewModel.deleteTeacherLesson(tid, day, lessonId)
                },
              )
            } else {
              LaunchedEffect(activePage) { popPage() }
            }
          }
          is FullScreenPage.EditTeacher -> {
            val initialTeacher =
              activePage.teacherId?.let { tid ->
                uiState.teacherSchedules.firstOrNull { it.teacherId == tid }
              }
            val authorized =
              uiState.isAdmin ||
                (initialTeacher != null &&
                  viewModel.canEditTeacherProfile(initialTeacher, activeUserId))
            if (authorized) {
              EditTeacherProfileScreen(
                initial = initialTeacher,
                strings = strings,
                onBack = ::popPage,
                onSave = { name, room, hr, phone, email, bio, fullName, experienceYears, iin ->
                  viewModel.upsertTeacher(
                    teacherId = initialTeacher?.teacherId,
                    name = name,
                    defaultRoom = room,
                    homeroomClass = hr,
                    phone = phone,
                    email = email,
                    biography = bio,
                    fullName = fullName,
                    experienceYears = experienceYears,
                    iin = iin,
                    activeUserId = activeUserId,
                  )
                  popPage()
                },
              )
            } else {
              LaunchedEffect(activePage) { popPage() }
            }
          }
          is FullScreenPage.SchoolSearch -> {
            SchoolSearchScreen(
              initialQuery = activePage.initialQuery,
              sections = uiState.schoolLifeSections,
              teachers = uiState.teacherSchedules,
              language = uiState.language,
              strings = strings,
              onSelectTeachersCategory = {
                popPage()
                viewModel.selectSchoolLifeCategory(SchoolLifeCategory.ALL)
                viewModel.updateSchoolLifeQuery("")
                showTeachersTab = true
              },
              onSelectSection = { sec ->
                popPage()
                showTeachersTab = false
                viewModel.updateSchoolLifeQuery("")
                viewModel.selectSchoolLifeCategory(sec.category)
              },
              onSelectTeacher = { teacher ->
                popPage()
                showTeachersTab = true
                pushPage(FullScreenPage.TeacherProfile(teacher.teacherId))
              },
              onBack = ::popPage,
            )
          }
          is FullScreenPage.LibraryBookSearch -> {
            LibraryBookSearchScreen(
              initialQuery = activePage.initialQuery.ifBlank { librarySearchQuery },
              selectedLanguageFilter = librarySearchLanguage,
              searchState = librarySearchState,
              savedOfflineIds = savedOfflineBookIds,
              savingOfflineIds = savingOfflineBookIds,
              favoriteBookIds = if (isRegisteredUser) favoriteBookIds else emptySet(),
              finishedBookIds = if (isRegisteredUser) finishedBookIds else emptySet(),
              bookmarkedPages = if (isRegisteredUser) bookmarkedPages else emptyMap(),
              strings = strings,
              onQuerySearch = { q, langFilter -> viewModel.searchLibraryBooks(q, langFilter) },
              onSelectLanguageFilter = { langFilter -> viewModel.setLibrarySearchLanguage(langFilter) },
              onReadBook = { book -> pushPage(FullScreenPage.BookReader(book)) },
              onToggleSaveOffline = { book -> viewModel.toggleSaveBookOffline(book) },
              onToggleFavorite = { book ->
                if (isRegisteredUser && effectiveBookUserId.isNotBlank()) {
                  viewModel.toggleFavoriteBook(book)
                } else {
                  Toast.makeText(context, strings.libraryAuthRequiredMsg, Toast.LENGTH_SHORT).show()
                  fullScreenStack.removeAll { it is FullScreenPage.Profile }
                  pushPage(FullScreenPage.Profile())
                }
              },
              onBack = ::popPage,
            )
          }
          is FullScreenPage.BookReader -> {
            LaunchedEffect(activePage.book.id) {
              viewModel.prepareBookForReader(activePage.book)
            }
            val savedBookmarkForBook =
              if (isRegisteredUser) userBookLibraryData.bookmarks[activePage.book.id] else null
            BookReaderScreen(
              book = activePage.book,
              readableText = readerBookText,
              isLoadingText = isReaderTextLoading,
              isSavedOffline = savedOfflineBookIds.contains(activePage.book.id),
              isSavingOffline = savingOfflineBookIds.contains(activePage.book.id),
              initialPageIndex =
                savedBookmarkForBook?.pageIndex
                  ?: (bookReadingProgress[activePage.book.id] ?: 0),
              strings = strings,
              isRegistered = isRegisteredUser,
              isFavorite = isRegisteredUser && favoriteBookIds.contains(activePage.book.id),
              isFinished = isRegisteredUser && finishedBookIds.contains(activePage.book.id),
              savedBookmark = savedBookmarkForBook,
              onToggleFavorite = { viewModel.toggleFavoriteBook(activePage.book) },
              onSaveBookmark = { pageIdx, total ->
                viewModel.saveBookBookmark(activePage.book, pageIdx, total)
              },
              onRemoveBookmark = { viewModel.removeBookBookmark(activePage.book.id) },
              onFinishBook = { viewModel.markBookFinished(activePage.book) },
              onRequireRegistration = {
                fullScreenStack.removeAll { it is FullScreenPage.Profile }
                pushPage(FullScreenPage.Profile())
              },
              onSaveOffline = { viewModel.toggleSaveBookOffline(activePage.book) },
              onRemoveOffline = { viewModel.toggleSaveBookOffline(activePage.book) },
              onPageChanged = { pageIdx -> viewModel.saveBookReadingPage(activePage.book.id, pageIdx) },
              onBack = ::popPage,
            )
          }
          is FullScreenPage.ClubsModule -> {
            ClubsModuleScreen(
              moduleType = activePage.moduleType,
              language = uiState.language,
              strings = strings,
              isRegistered = isRegisteredUser,
              activeUserId = activeUserId,
              testHistory = uiState.testHistory,
              pdfCacheRefreshNonce = pdfCacheRefreshNonce,
              onSaveTestAttempt = { attempt -> viewModel.saveTestAttempt(attempt) },
              onClearTestHistory = { uid -> viewModel.clearTestHistory(uid) },
              onOpenPdfResource = { res -> pushPage(FullScreenPage.PdfViewer(res)) },
              onRequireRegistration = {
                fullScreenStack.removeAll { it is FullScreenPage.Profile }
                pushPage(FullScreenPage.Profile())
              },
              onDismiss = ::popPage,
            )
          }
          is FullScreenPage.PdfViewer -> {
            InAppPdfViewerScreen(
              resource = activePage.resource,
              language = uiState.language,
              strings = strings,
              onCachedReady = { pdfCacheRefreshNonce++ },
              onBack = ::popPage,
            )
          }
          is FullScreenPage.LocalPdfViewer -> {
            LocalPdfFileViewerScreen(
              filePath = activePage.filePath,
              title = activePage.title,
              subtitle = activePage.subtitle,
              strings = strings,
              onBack = ::popPage,
            )
          }
          is FullScreenPage.NewsDetail -> {
            val newsKey =
              remember(activePage.item.id, activePage.item.articleUrl) {
                NewsSocialRepository.newsKeyFor(activePage.item)
              }
            val summary = sharedSocialMap[newsKey] ?: com.example.model.NewsSocialSummary()
            NewsPostDetailScreen(
              item = activePage.item,
              newsKey = newsKey,
              schoolName = uiState.schoolFacts.shortName.get(uiState.language),
              language = uiState.language,
              strings = strings,
              currentUser = signedInGoogleUser,
              socialSummary = summary,
              isBusyLike = sharedBusyKeys.contains(newsKey),
              isSubmittingComment = sharedIsSubmittingComment,
              socialError = sharedSocialError,
              onToggleLike = { currentlyLiked ->
                sharedNewsSocialVm?.toggleLike(newsKey, currentlyLiked, resolvedNewsDisplayName)
              },
              onAddComment = { text, onSuccess ->
                sharedNewsSocialVm?.addComment(
                  newsKey = newsKey,
                  text = text,
                  fallbackDisplayName = resolvedNewsDisplayName,
                  fallbackRoleLabel = resolvedNewsRoleLabel,
                  onSuccess = onSuccess,
                )
              },
              onUpdateComment = { commentId, newText, onSuccess ->
                sharedNewsSocialVm?.updateComment(commentId, newText, onSuccess)
              },
              onDeleteComment = { commentId -> sharedNewsSocialVm?.deleteComment(commentId) },
              onDismissSocialError = { sharedNewsSocialVm?.clearActionError() },
              onOpenPhotoViewer = { photos, idx, photoTitle ->
                pushPage(FullScreenPage.PhotoViewer(photos, idx, photoTitle))
              },
              onBack = ::popPage,
            )
          }
          is FullScreenPage.PhotoViewer -> {
            FullScreenPhotoViewerScreen(
              photos = activePage.photos,
              initialIndex = activePage.initialIndex,
              title = activePage.title,
              closeLabel = strings.closePostBtn,
              onDismiss = ::popPage,
            )
          }
          is FullScreenPage.MapViewer -> {
            FullScreenMapScreen(
              schoolTitle = activePage.schoolTitle,
              schoolAddress = activePage.schoolAddress,
              pins = activePage.pins,
              focusLat = activePage.focusLat,
              focusLng = activePage.focusLng,
              strings = strings,
              onOpenExternalMap = {
                IntentHelpers.openGeoMap(context, activePage.geoUri, strings.noAppError)
              },
              onBack = ::popPage,
            )
          }
          FullScreenPage.FacebookConfig -> {
            if (uiState.isAdmin) {
              FacebookAutoConfigScreen(
                uiState = uiState,
                strings = strings,
                onSaveConfig = { pid, tok -> viewModel.saveFacebookConfig(pid, tok) },
                onResetConfig = { viewModel.resetFacebookConfig() },
                onBack = ::popPage,
              )
            } else {
              LaunchedEffect(activePage) { popPage() }
            }
          }
          is FullScreenPage.PasswordRecovery -> {
            PasswordRecoveryScreen(
              initialIdentifier = activePage.initialIdentifier,
              recoveryState = recoveryState,
              strings = strings,
              onStartRecovery = { id, ch -> viewModel.startPasswordRecovery(id, ch) },
              onSwitchChannel = { ch -> viewModel.switchRecoveryChannel(ch) },
              onResendCode = { viewModel.resendRecoveryOtp() },
              onVerifyCode = { code -> viewModel.verifyRecoveryOtp(code) },
              onCompleteReset = { p1, p2 -> viewModel.completePasswordRecovery(p1, p2) },
              onBack = {
                viewModel.resetPasswordRecoveryState()
                popPage()
              },
            )
          }
        }
      }
    }
  }
}
