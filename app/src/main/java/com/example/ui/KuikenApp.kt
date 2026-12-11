package com.example.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Public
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
import com.example.model.KuikenGeoDefaults
import com.example.model.MapPin
import com.example.model.UserDirectoryEntry
import com.example.model.UserRegistration
import com.example.ui.theme.KazakhOrnamentBackground
import com.example.ui.theme.LocalResponsiveUiSpec
import com.example.ui.theme.isKuikenDarkTheme
import com.example.ui.screens.ContactsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NewsFeedScreen
import com.example.ui.screens.PortalBrowserScreen
import com.example.ui.screens.ScheduleScreen
import com.example.ui.screens.SchoolLifeScreen
import com.example.ui.screens.UserProfileDialog
import com.example.ui.screens.UsersDatabaseDialog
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

  val fbEvent by viewModel.facebookEvent.collectAsStateWithLifecycle()
  val recoveryState by viewModel.recoveryState.collectAsStateWithLifecycle()
  val passwordChangeState by viewModel.passwordChangeState.collectAsStateWithLifecycle()
  val cloudNonAdminPurgeDone by viewModel.cloudNonAdminPurgeDone.collectAsStateWithLifecycle()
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
  var showProfileDialog by rememberSaveable { mutableStateOf(false) }
  var showUsersDatabaseDialog by rememberSaveable { mutableStateOf(false) }
  var isDeletingAllUsers by rememberSaveable { mutableStateOf(false) }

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
  val cloudDirState =
    if (showUsersDatabaseDialog && isVerifiedCloudAdmin) {
      sharedCommunityVm?.userDirectory?.collectAsStateWithLifecycle()?.value
    } else {
      null
    }
  val cloudDirectory: List<UserDirectoryEntry> =
    (cloudDirState as? FirestoreStreamState.Success)?.data ?: emptyList()
  val cloudPinsState =
    if (showUsersDatabaseDialog && isVerifiedCloudAdmin) {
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

  LaunchedEffect(signedInGoogleUser?.uid, isVerifiedCloudAdmin, cloudNonAdminPurgeDone) {
    if (isVerifiedCloudAdmin && cloudNonAdminPurgeDone == false && sharedCommunityVm != null) {
      sharedCommunityVm.deleteAllNonAdminCloudUsers { res ->
        if (res.isSuccess) {
          viewModel.markCloudNonAdminPurgeDone()
        }
      }
    }
  }

  LaunchedEffect(isRegisteredUser, canAccessUsersDatabase) {
    if (!isRegisteredUser) {
      showProfileDialog = false
    }
    if (!canAccessUsersDatabase) {
      showUsersDatabaseDialog = false
    }
  }

  val signOutAll: () -> Unit = {
    if (currentUser != null) {
      GoogleAuthHelper.signOut(credentialManager, scope) {}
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
                  Image(
                    painter = painterResource(id = R.drawable.ic_kuiken_logo),
                    contentDescription = strings.appTitle,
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

              if (isRegisteredUser) {
                Surface(
                  modifier =
                    Modifier.padding(end = if (spec.isNarrowPhone) 8.dp else 12.dp)
                      .minimumInteractiveComponentSize()
                      .clip(RoundedCornerShape(50))
                      .clickable { showProfileDialog = true }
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
                IconButton(
                  onClick = { viewModel.navigateToHomeAuth() },
                  modifier =
                    Modifier.padding(end = if (spec.isNarrowPhone) 4.dp else 8.dp)
                      .minimumInteractiveComponentSize()
                      .testTag("top_profile_btn"),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.AccountCircle,
                    contentDescription = strings.profileTitle,
                    tint = MaterialTheme.colorScheme.primary,
                  )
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
                  )
                },
                onLoginLocal = { login, pass -> viewModel.loginLocal(login, pass) },
                onClearLocalErrors = { viewModel.clearLocalErrors() },
                onLogoutLocal = { viewModel.logoutLocal() },
                onSignOutAll = signOutAll,
                onAuthChanged = {},
                onOpenPortal = { url -> viewModel.openPortalUrl(url) },
                onOpenNewsFeed = { viewModel.openNewsFeed() },
                onOpenSchedule = { viewModel.selectDestination(AppDestination.SCHEDULE) },
                onOpenSchoolLife = { cat -> viewModel.openSchoolLifeCategory(cat) },
                onOpenContacts = { viewModel.selectDestination(AppDestination.CONTACTS) },
                recoveryState = recoveryState,
                onStartPasswordRecovery = { id, ch -> viewModel.startPasswordRecovery(id, ch) },
                onSwitchRecoveryChannel = { ch -> viewModel.switchRecoveryChannel(ch) },
                onResendRecoveryOtp = { viewModel.resendRecoveryOtp() },
                onVerifyRecoveryOtp = { code -> viewModel.verifyRecoveryOtp(code) },
                onCompletePasswordRecovery = { p1, p2 -> viewModel.completePasswordRecovery(p1, p2) },
                onResetPasswordRecovery = { viewModel.resetPasswordRecoveryState() },
                onOpenUsersDatabase = { showUsersDatabaseDialog = true },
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
                isRegistered = isRegisteredUser,
                activeUserId = activeUserId,
                onSaveTestAttempt = { attempt -> viewModel.saveTestAttempt(attempt) },
                onClearTestHistory = { uid -> viewModel.clearTestHistory(uid) },
                onRequireRegistration = { viewModel.navigateToHomeAuth() },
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
                isNonAdminSignedIn = isNonAdminSignedIn,
                isVerifiedCloudAdmin = isVerifiedCloudAdmin,
                onOpenUsersDatabase = { showUsersDatabaseDialog = true },
              )
          }
        }
      }
    }

    if (showProfileDialog && isRegisteredUser) {
      UserProfileDialog(
        uiState = uiState,
        currentUser = signedInGoogleUser,
        cloudProfile = cloudProfile,
        strings = strings,
        activeUserId = activeUserId,
        passwordChangeState = passwordChangeState,
        onChangeLocalPassword = { uid, cur, newP, confP ->
          viewModel.changeLocalPassword(uid, cur, newP, confP)
        },
        onResetPasswordChangeState = { viewModel.resetPasswordChangeState() },
        onClearTestHistory = { uid -> viewModel.clearTestHistory(uid) },
        onSignOut = signOutAll,
        onDismiss = { showProfileDialog = false },
      )
    }

    if (showUsersDatabaseDialog && canAccessUsersDatabase) {
      UsersDatabaseDialog(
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
        onDismiss = { showUsersDatabaseDialog = false },
      )
    }
  }
}
