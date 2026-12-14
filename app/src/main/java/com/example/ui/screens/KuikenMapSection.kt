package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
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
import com.example.data.LocalRegistrationRecord
import com.example.model.AppLanguage
import com.example.model.KuikenGeoDefaults
import com.example.model.MapPin
import com.example.model.RegistrationFormInput
import com.example.model.UserDirectoryEntry
import com.example.model.UserRegistration
import com.example.ui.AppStrings
import com.example.ui.CommunityViewModel
import com.example.ui.FirestoreStreamState
import com.example.ui.IntentHelpers
import com.example.ui.PasswordRecoveryUiState
import com.example.ui.RecoveryChannel
import com.example.ui.RegistrationActionState
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Locale

@Composable
fun KuikenMapAndRegistrationSection(
  language: AppLanguage,
  strings: AppStrings,
  schoolTitle: String,
  schoolAddress: String,
  geoUri: String,
  currentUser: FirebaseUser?,
  localRegistration: LocalRegistrationRecord?,
  localLoginError: Boolean,
  localRegError: String?,
  isAdmin: Boolean,
  adminRegisteredUsers: List<LocalRegistrationRecord>,
  onSaveLocalRegistration: (RegistrationFormInput) -> Unit,
  onLoginLocal: (String, String) -> Unit,
  onClearLocalErrors: () -> Unit,
  onLogoutLocal: () -> Unit,
  onAuthChanged: () -> Unit,
  recoveryState: PasswordRecoveryUiState = PasswordRecoveryUiState(),
  authFocusNonce: Long = 0L,
  onStartPasswordRecovery: (String, RecoveryChannel) -> Unit = { _, _ -> },
  onSwitchRecoveryChannel: (RecoveryChannel) -> Unit = {},
  onResendRecoveryOtp: () -> Unit = {},
  onVerifyRecoveryOtp: (String) -> Unit = {},
  onCompletePasswordRecovery: (String, String) -> Unit = { _, _ -> },
  onResetPasswordRecovery: () -> Unit = {},
  onOpenUsersDatabase: () -> Unit = {},
  onOpenFullMap: (List<MapPin>, Double, Double) -> Unit = { _, _, _ -> },
  onOpenPasswordRecovery: (String) -> Unit = {},
  onSyncTeacherAfterGoogleSave: (RegistrationFormInput) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  if (currentUser == null) {
    UnauthenticatedMapAndDirectAuthContent(
      language = language,
      strings = strings,
      schoolTitle = schoolTitle,
      schoolAddress = schoolAddress,
      geoUri = geoUri,
      localRegistration = localRegistration,
      localLoginError = localLoginError,
      localRegError = localRegError,
      isAdmin = isAdmin,
      adminRegisteredUsers = adminRegisteredUsers,
      authFocusNonce = authFocusNonce,
      onResetPasswordRecovery = onResetPasswordRecovery,
      onSaveLocalRegistration = onSaveLocalRegistration,
      onLoginLocal = onLoginLocal,
      onClearLocalErrors = onClearLocalErrors,
      onLogoutLocal = onLogoutLocal,
      credentialManager = credentialManager,
      onAuthChanged = onAuthChanged,
      onOpenUsersDatabase = onOpenUsersDatabase,
      onOpenFullMap = onOpenFullMap,
      onOpenPasswordRecovery = onOpenPasswordRecovery,
      modifier = modifier,
    )
  } else {
    val isVerifiedCloudAdmin =
      currentUser.isEmailVerified &&
        currentUser.email.equals(KuikenGeoDefaults.ADMIN_EMAIL, ignoreCase = true)
    // Authenticated state: keyed by uid so listeners dispose cleanly on account switch/sign-out
    key(currentUser.uid) {
      val communityViewModel: CommunityViewModel =
        viewModel(
          key = "${currentUser.uid}_$isVerifiedCloudAdmin",
          factory =
            viewModelFactory {
              initializer {
                val app =
                  checkNotNull(
                    this[androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]
                  )
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                CommunityViewModel(
                  repository = CommunityRepository(db),
                  currentUserId = currentUser.uid,
                  isVerifiedCloudAdmin = isVerifiedCloudAdmin,
                )
              }
            },
        )

      AuthenticatedMapAndRegistrationContent(
        language = language,
        strings = strings,
        schoolTitle = schoolTitle,
        schoolAddress = schoolAddress,
        geoUri = geoUri,
        currentUser = currentUser,
        localRegistration = localRegistration,
        isAdmin = isAdmin || isVerifiedCloudAdmin,
        adminRegisteredUsers = adminRegisteredUsers,
        communityViewModel = communityViewModel,
        onOpenUsersDatabase = onOpenUsersDatabase,
        onOpenFullMap = onOpenFullMap,
        onSyncTeacherAfterGoogleSave = onSyncTeacherAfterGoogleSave,
        onSignOut = {
          GoogleAuthHelper.signOut(credentialManager, scope) { onAuthChanged() }
        },
        modifier = modifier,
      )
    }
  }
}

@Composable
private fun UnauthenticatedMapAndDirectAuthContent(
  language: AppLanguage,
  strings: AppStrings,
  schoolTitle: String,
  schoolAddress: String,
  geoUri: String,
  localRegistration: LocalRegistrationRecord?,
  localLoginError: Boolean,
  localRegError: String?,
  isAdmin: Boolean,
  adminRegisteredUsers: List<LocalRegistrationRecord>,
  onSaveLocalRegistration: (RegistrationFormInput) -> Unit,
  onLoginLocal: (String, String) -> Unit,
  onClearLocalErrors: () -> Unit,
  onLogoutLocal: () -> Unit,
  credentialManager: CredentialManager,
  onAuthChanged: () -> Unit,
  authFocusNonce: Long,
  onResetPasswordRecovery: () -> Unit,
  onOpenUsersDatabase: () -> Unit,
  onOpenFullMap: (List<MapPin>, Double, Double) -> Unit,
  onOpenPasswordRecovery: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  // Shared map displays Kuiken School + Google-authenticated users only.
  val visiblePins = remember { emptyList<MapPin>() }

  var focusLat by remember { mutableDoubleStateOf(KuikenGeoDefaults.SCHOOL_LAT) }
  var focusLng by remember { mutableDoubleStateOf(KuikenGeoDefaults.SCHOOL_LNG) }
  var focusNonce by remember { mutableLongStateOf(0L) }
  var isSigningIn by remember { mutableStateOf(false) }
  var authError by remember { mutableStateOf<String?>(null) }
  val isSignedInLocally = isAdmin || localRegistration?.isLoggedIn == true
  var selectedAuthTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Register, 1 = Login
  var showDirectAuthPanel by rememberSaveable { mutableStateOf(false) }

  LaunchedEffect(isSignedInLocally) {
    if (isSignedInLocally) {
      showDirectAuthPanel = false
    }
  }

  LaunchedEffect(authFocusNonce) {
    if (authFocusNonce > 0L && !isSignedInLocally) {
      showDirectAuthPanel = true
    }
  }

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    MapHeaderRow(
      strings = strings,
      onExpand = { onOpenFullMap(visiblePins, focusLat, focusLng) },
      onOpenExternalMap = { IntentHelpers.openGeoMap(context, geoUri, strings.noAppError) },
    )

    SafeMapCard(
      schoolTitle = schoolTitle,
      schoolAddress = schoolAddress,
      pins = visiblePins,
      focusLat = focusLat,
      focusLng = focusLng,
      focusNonce = focusNonce,
      strings = strings,
      modifier = Modifier.fillMaxWidth().height(290.dp),
    )

    RegisteredPinsStrip(
      strings = strings,
      pins = visiblePins,
      errorMessage = null,
      trailingAction = {},
      onFocusPin = { lat, lng ->
        focusLat = lat
        focusLng = lng
        focusNonce = System.currentTimeMillis()
      },
    )

    if (isAdmin) {
      AdminRegisteredUsersCard(
        strings = strings,
        localUsers = adminRegisteredUsers,
        cloudDirectory = emptyList(),
        cloudPins = emptyList(),
        onOpenUsersDatabase = onOpenUsersDatabase,
        onFocusPin = { lat, lng ->
          focusLat = lat
          focusLng = lng
          focusNonce = System.currentTimeMillis()
        },
      )
    }

    if (!isSignedInLocally) {
      // Compact 2-option auth chooser + Login button (hidden once logged in as admin or any user)
      ElevatedCard(
        modifier = Modifier.fillMaxWidth().testTag("direct_auth_card"),
        shape = MaterialTheme.shapes.large,
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = strings.authOptionsTitle,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
            )
            Text(
              text = strings.authOptionsSubtitle,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          if (!authError.isNullOrBlank()) {
            Text(
              text = authError.orEmpty(),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.error,
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Button(
              onClick = {
                isSigningIn = true
                authError = null
                GoogleAuthHelper.onGoogleSignInClicked(
                  context = context,
                  credentialManager = credentialManager,
                  onAuthSuccess = {
                    isSigningIn = false
                    onAuthChanged()
                  },
                  onAuthError = { msg ->
                    isSigningIn = false
                    authError = msg
                  },
                  scope = scope,
                  onAuthCancelled = { isSigningIn = false },
                )
              },
              enabled = !isSigningIn,
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
              modifier =
                Modifier.weight(1f)
                  .minimumInteractiveComponentSize()
                  .testTag("google_sign_in_btn"),
            ) {
              if (isSigningIn) {
                CircularProgressIndicator(
                  modifier = Modifier.size(18.dp),
                  strokeWidth = 2.dp,
                  color = MaterialTheme.colorScheme.onPrimary,
                )
              } else {
                Icon(Icons.Filled.AccountCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = strings.authOptionGoogleBtn,
                  style = MaterialTheme.typography.labelLarge,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }

            FilledTonalButton(
              onClick = {
                if (showDirectAuthPanel && selectedAuthTab == 0) {
                  showDirectAuthPanel = false
                } else {
                  selectedAuthTab = 0
                  showDirectAuthPanel = true
                }
                onClearLocalErrors()
              },
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
              modifier =
                Modifier.weight(1f)
                  .minimumInteractiveComponentSize()
                  .testTag("auth_option_direct_btn"),
            ) {
              Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = strings.authOptionDirectBtn,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          OutlinedButton(
            onClick = {
              if (showDirectAuthPanel && selectedAuthTab == 1) {
                showDirectAuthPanel = false
              } else {
                selectedAuthTab = 1
                showDirectAuthPanel = true
              }
              onClearLocalErrors()
            },
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            modifier =
              Modifier.fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("auth_option_login_btn"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Login,
              contentDescription = strings.loginBtn,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = strings.loginBtn,
              style = MaterialTheme.typography.labelLarge,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          AnimatedVisibility(visible = showDirectAuthPanel) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              HorizontalDivider()
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                FilterChip(
                  selected = selectedAuthTab == 0,
                  onClick = {
                    selectedAuthTab = 0
                    onClearLocalErrors()
                  },
                  leadingIcon = {
                    Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                  },
                  label = { Text(text = strings.directRegisterTab) },
                  modifier = Modifier.minimumInteractiveComponentSize().testTag("tab_direct_register"),
                )
                FilterChip(
                  selected = selectedAuthTab == 1,
                  onClick = {
                    selectedAuthTab = 1
                    onClearLocalErrors()
                  },
                  leadingIcon = {
                    Icon(
                      Icons.AutoMirrored.Filled.Login,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp),
                    )
                  },
                  label = { Text(text = strings.directLoginTab) },
                  modifier = Modifier.minimumInteractiveComponentSize().testTag("tab_direct_login"),
                )
              }

              if (selectedAuthTab == 0) {
                RegistrationFormFields(
                  language = language,
                  strings = strings,
                  seedKey = "local_new_register",
                  initialName = "",
                  initialPhone = "+7",
                  initialLogin = "",
                  initialEmail = "",
                  requirePasswordAlways = true,
                  isSaving = false,
                  savedSuccess = localRegError == null && localRegistration?.isLoggedIn == true,
                  savedSuccessMessage = strings.localSavedNotice,
                  externalError = localRegError,
                  onAnyInputChange = {
                    onClearLocalErrors()
                  },
                  onSubmit = { input ->
                    onSaveLocalRegistration(input)
                  },
                )
              } else {
                DirectLoginCardContent(
                  strings = strings,
                  isLoggedIn = localRegistration?.isLoggedIn == true,
                  loggedInName = localRegistration?.fullName.orEmpty(),
                  loggedInLogin = localRegistration?.login.orEmpty(),
                  isAdmin = isAdmin,
                  loginError = localLoginError,
                  onClearError = onClearLocalErrors,
                  onLogin = { loginInput, passInput ->
                    onLoginLocal(loginInput, passInput)
                  },
                  onLogout = {
                    onLogoutLocal()
                  },
                  onResetPasswordRecovery = onResetPasswordRecovery,
                  onOpenPasswordRecovery = onOpenPasswordRecovery,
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
private fun DirectLoginCardContent(
  strings: AppStrings,
  isLoggedIn: Boolean,
  loggedInName: String,
  loggedInLogin: String,
  isAdmin: Boolean,
  loginError: Boolean,
  onClearError: () -> Unit,
  onLogin: (String, String) -> Unit,
  onLogout: () -> Unit,
  onResetPasswordRecovery: () -> Unit,
  onOpenPasswordRecovery: (String) -> Unit,
) {
  var loginInput by rememberSaveable { mutableStateOf("") }
  var passwordInput by rememberSaveable { mutableStateOf("") }
  var passwordVisible by rememberSaveable { mutableStateOf(false) }

  if (isLoggedIn) {
    Surface(
      color =
        if (isAdmin) MaterialTheme.colorScheme.tertiaryContainer
        else MaterialTheme.colorScheme.primaryContainer,
      shape = MaterialTheme.shapes.medium,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = loggedInName,
            style = MaterialTheme.typography.titleSmall,
            color =
              if (isAdmin) MaterialTheme.colorScheme.onTertiaryContainer
              else MaterialTheme.colorScheme.onPrimaryContainer,
          )
          Text(
            text = "@$loggedInLogin",
            style = MaterialTheme.typography.bodySmall,
            color =
              (if (isAdmin) MaterialTheme.colorScheme.onTertiaryContainer
              else MaterialTheme.colorScheme.onPrimaryContainer)
                .copy(alpha = 0.82f),
          )
        }
        OutlinedButton(
          onClick = onLogout,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("direct_logged_in_logout_btn"),
        ) {
          Text(text = strings.signOutBtn)
        }
      }
    }
  } else {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      OutlinedTextField(
        value = loginInput,
        onValueChange = {
          loginInput = it
          onClearError()
        },
        label = { Text(strings.loginIdentifierLabel) },
        leadingIcon = { Icon(Icons.Filled.AccountCircle, contentDescription = null) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("direct_login_input"),
      )
      OutlinedTextField(
        value = passwordInput,
        onValueChange = {
          passwordInput = it
          onClearError()
        },
        label = { Text(strings.passwordLabel) },
        leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
        trailingIcon = {
          IconButton(
            onClick = { passwordVisible = !passwordVisible },
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Icon(
              imageVector =
                if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
              contentDescription = null,
            )
          }
        },
        visualTransformation =
          if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("direct_login_pass_input"),
      )
      if (loginError) {
        Text(
          text = strings.loginFailedMsg,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.error,
        )
      }
      Button(
        onClick = { onLogin(loginInput, passwordInput) },
        enabled = loginInput.isNotBlank() && passwordInput.isNotBlank(),
        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("direct_login_btn"),
      ) {
        Text(text = strings.loginBtn)
      }
      TextButton(
        onClick = {
          onResetPasswordRecovery()
          onOpenPasswordRecovery(loginInput)
        },
        modifier = Modifier.align(Alignment.End).minimumInteractiveComponentSize().testTag("forgot_password_btn"),
      ) {
        Text(text = strings.forgotPasswordBtn)
      }
    }
  }
}

@Composable
private fun AuthenticatedMapAndRegistrationContent(
  language: AppLanguage,
  strings: AppStrings,
  schoolTitle: String,
  schoolAddress: String,
  geoUri: String,
  currentUser: FirebaseUser,
  localRegistration: LocalRegistrationRecord?,
  isAdmin: Boolean,
  adminRegisteredUsers: List<LocalRegistrationRecord>,
  communityViewModel: CommunityViewModel,
  onOpenUsersDatabase: () -> Unit,
  onOpenFullMap: (List<MapPin>, Double, Double) -> Unit,
  onSyncTeacherAfterGoogleSave: (RegistrationFormInput) -> Unit,
  onSignOut: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val profileState by communityViewModel.currentUserProfile.collectAsStateWithLifecycle()
  val pinsState by communityViewModel.mapPins.collectAsStateWithLifecycle()
  val directoryState by communityViewModel.userDirectory.collectAsStateWithLifecycle()
  val actionState by communityViewModel.actionState.collectAsStateWithLifecycle()

  val cloudPins = (pinsState as? FirestoreStreamState.Success)?.data ?: emptyList()
  val cloudDirectory = (directoryState as? FirestoreStreamState.Success)?.data ?: emptyList()
  // Only Google-authenticated users (cloudPins) appear on the shared map.
  val combinedPins = cloudPins
  val myProfile = (profileState as? FirestoreStreamState.Success)?.data

  var focusLat by remember { mutableDoubleStateOf(KuikenGeoDefaults.SCHOOL_LAT) }
  var focusLng by remember { mutableDoubleStateOf(KuikenGeoDefaults.SCHOOL_LNG) }
  var focusNonce by remember { mutableLongStateOf(0L) }
  var showFormExpanded by rememberSaveable(currentUser.uid) { mutableStateOf(false) }
  var pendingSyncInput by remember { mutableStateOf<RegistrationFormInput?>(null) }

  LaunchedEffect(actionState, myProfile) {
    if (actionState is RegistrationActionState.Saved) {
      pendingSyncInput?.let { savedInput ->
        onSyncTeacherAfterGoogleSave(savedInput)
        pendingSyncInput = null
      }
      if (myProfile != null) {
        focusLat = myProfile.latitude
        focusLng = myProfile.longitude
        focusNonce = System.currentTimeMillis()
      }
    } else if (actionState is RegistrationActionState.Error) {
      pendingSyncInput = null
    }
  }

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    MapHeaderRow(
      strings = strings,
      onExpand = { onOpenFullMap(combinedPins, focusLat, focusLng) },
      onOpenExternalMap = { IntentHelpers.openGeoMap(context, geoUri, strings.noAppError) },
    )

    SafeMapCard(
      schoolTitle = schoolTitle,
      schoolAddress = schoolAddress,
      pins = combinedPins,
      focusLat = focusLat,
      focusLng = focusLng,
      focusNonce = focusNonce,
      strings = strings,
      modifier = Modifier.fillMaxWidth().height(290.dp),
    )

    RegisteredPinsStrip(
      strings = strings,
      pins = combinedPins,
      errorMessage = (pinsState as? FirestoreStreamState.Error)?.message,
      trailingAction = {
        AssistChip(
          onClick = { showFormExpanded = !showFormExpanded },
          leadingIcon = {
            Icon(
              imageVector = if (myProfile == null) Icons.Filled.PersonAdd else Icons.Filled.Edit,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
          },
          label = {
            Text(
              text = if (myProfile == null) strings.registerTitle else strings.editProfileTitle,
              style = MaterialTheme.typography.labelMedium,
            )
          },
          modifier =
            Modifier.minimumInteractiveComponentSize().testTag("toggle_register_form_btn"),
        )
      },
      onFocusPin = { lat, lng ->
        focusLat = lat
        focusLng = lng
        focusNonce = System.currentTimeMillis()
      },
    )

    if (isAdmin) {
      AdminRegisteredUsersCard(
        strings = strings,
        localUsers = adminRegisteredUsers,
        cloudDirectory = cloudDirectory,
        cloudPins = cloudPins,
        onOpenUsersDatabase = onOpenUsersDatabase,
        onFocusPin = { lat, lng ->
          focusLat = lat
          focusLng = lng
          focusNonce = System.currentTimeMillis()
        },
      )
    }

    AnimatedVisibility(visible = showFormExpanded) {
      ElevatedCard(
        modifier = Modifier.fillMaxWidth().testTag("registration_form_card"),
        shape = MaterialTheme.shapes.large,
        colors =
          CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
          ),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = if (myProfile == null) strings.registerTitle else strings.editProfileTitle,
            style = MaterialTheme.typography.titleMedium,
          )

          val cloudErrorMsg =
            (actionState as? RegistrationActionState.Error)?.message?.let { rawErr ->
              when {
                rawErr.contains("DUPLICATE_LOGIN") -> strings.duplicateLoginError
                rawErr.contains("DUPLICATE_PHONE") -> strings.duplicatePhoneError
                rawErr.contains("DUPLICATE_EMAIL") -> strings.duplicateEmailError
                else -> rawErr
              }
            }
          RegistrationFormFields(
            language = language,
            strings = strings,
            seedKey = currentUser.uid,
            initialName =
              myProfile?.fullName
                ?: localRegistration?.takeUnless { it.isAdmin }?.fullName
                ?: currentUser.displayName.orEmpty(),
            initialPhone =
              myProfile?.phone
                ?: localRegistration?.takeUnless { it.isAdmin }?.phone.orEmpty(),
            initialLogin =
              myProfile?.login
                ?: localRegistration?.takeUnless { it.isAdmin }?.login.orEmpty(),
            initialEmail =
              myProfile?.email
                ?: localRegistration?.takeUnless { it.isAdmin }?.email
                ?: currentUser.email.orEmpty(),
            initialRoleLabel =
              myProfile?.roleLabel
                ?: localRegistration?.takeUnless { it.isAdmin }?.roleLabel.orEmpty(),
            initialAreaName =
              myProfile?.areaName
                ?: localRegistration?.takeUnless { it.isAdmin }?.areaName.orEmpty(),
            initialBirthDate =
              myProfile?.birthDate
                ?: localRegistration?.takeUnless { it.isAdmin }?.birthDate.orEmpty(),
            initialGender =
              myProfile?.gender
                ?: localRegistration?.takeUnless { it.isAdmin }?.gender.orEmpty(),
            initialSchoolClass =
              myProfile?.schoolClass
                ?: localRegistration?.takeUnless { it.isAdmin }?.schoolClass.orEmpty(),
            initialTeachingSubject =
              myProfile?.teachingSubject
                ?: localRegistration?.takeUnless { it.isAdmin }?.teachingSubject.orEmpty(),
            initialIin =
              myProfile?.iin
                ?: localRegistration?.takeUnless { it.isAdmin }?.iin.orEmpty(),
            initialExperienceYears =
              myProfile?.experienceYears
                ?: localRegistration?.takeUnless { it.isAdmin }?.experienceYears.orEmpty(),
            requirePasswordAlways = myProfile == null,
            isSaving = actionState is RegistrationActionState.Saving,
            savedSuccess = actionState is RegistrationActionState.Saved,
            savedSuccessMessage = strings.registrationSavedMsg,
            externalError = cloudErrorMsg,
            onAnyInputChange = { communityViewModel.resetActionState() },
            onSubmit = { input ->
              focusLat = input.latitude
              focusLng = input.longitude
              focusNonce = System.currentTimeMillis()
              pendingSyncInput = input
              communityViewModel.saveRegistration(
                fullName = input.fullName,
                login = input.login,
                phone = input.phone,
                email = input.email,
                rawPassword = input.rawPassword,
                existingPasswordHash = myProfile?.passwordHash,
                roleLabel = input.roleLabel,
                areaName = input.areaName,
                baseLatitude = input.latitude,
                baseLongitude = input.longitude,
                birthDate = input.birthDate,
                gender = input.gender,
                schoolClass = input.schoolClass,
                teachingSubject = input.teachingSubject,
                iin = input.iin,
                experienceYears = input.experienceYears,
                linkedTeacherId = myProfile?.linkedTeacherId ?: localRegistration?.linkedTeacherId,
              )
            },
          )
        }
      }
    }
  }
}

@Composable
private fun AdminRegisteredUsersCard(
  strings: AppStrings,
  localUsers: List<LocalRegistrationRecord>,
  cloudDirectory: List<UserDirectoryEntry>,
  cloudPins: List<MapPin>,
  onOpenUsersDatabase: () -> Unit,
  onFocusPin: (Double, Double) -> Unit,
) {
  val context = LocalContext.current
  val mergedRows =
    remember(localUsers, cloudDirectory, cloudPins) {
      buildMergedUsersDatabaseRows(localUsers, cloudDirectory, cloudPins)
    }
  val pinLookup =
    remember(cloudPins) {
      cloudPins.associateBy { it.userId.ifBlank { it.id } }
    }
  val localLookup =
    remember(localUsers) {
      localUsers.associateBy { it.userId }
    }

  ElevatedCard(
    modifier = Modifier.fillMaxWidth().testTag("admin_registered_users_card"),
    colors =
      CardDefaults.elevatedCardColors(
        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
      ),
    shape = MaterialTheme.shapes.large,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.AdminPanelSettings,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onTertiaryContainer,
        )
        Text(
          text = "${strings.adminUsersTitle} (${mergedRows.size})",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onTertiaryContainer,
        )
      }

      Button(
        onClick = onOpenUsersDatabase,
        modifier =
          Modifier.fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("open_users_database_btn"),
      ) {
        Icon(
          imageVector = Icons.Filled.TableChart,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = strings.usersDbOpenBtn)
      }

      if (mergedRows.isEmpty()) {
        Text(
          text = strings.adminNoUsersMsg,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f),
        )
      } else {
        mergedRows.take(5).forEachIndexed { idx, row ->
          if (idx > 0) HorizontalDivider()
          val coords =
            if (row.isCloud) pinLookup[row.userId]?.let { it.latitude to it.longitude }
            else localLookup[row.userId]?.let { it.latitude to it.longitude }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                text =
                  if (row.isCloud) "${row.fullName} (@${row.login}) • Cloud"
                  else "${row.fullName} (@${row.login})",
                style = MaterialTheme.typography.titleSmall,
              )
              Text(
                text = "${row.roleLabel} • ${row.areaName}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              if (row.phone.isNotBlank() || row.email.isNotBlank()) {
                Text(
                  text = listOf(row.phone, row.email).filter { it.isNotBlank() }.joinToString(" • "),
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }
            Row {
              if (coords != null) {
                IconButton(
                  onClick = { onFocusPin(coords.first, coords.second) },
                  modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                  Icon(
                    imageVector = Icons.Filled.LocationOn,
                    contentDescription = strings.mapAction,
                    tint = MaterialTheme.colorScheme.primary,
                  )
                }
              }
              if (row.phone.isNotBlank()) {
                IconButton(
                  onClick = { IntentHelpers.dialPhone(context, row.phone, strings.noAppError) },
                  modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Call,
                    contentDescription = strings.callAction,
                    tint = MaterialTheme.colorScheme.tertiary,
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

@Composable
private fun RegisteredPinsStrip(
  strings: AppStrings,
  pins: List<MapPin>,
  errorMessage: String?,
  trailingAction: @Composable () -> Unit,
  onFocusPin: (Double, Double) -> Unit,
) {
  ElevatedCard(
    modifier = Modifier.fillMaxWidth().testTag("registered_users_card"),
    shape = MaterialTheme.shapes.large,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "${strings.registeredUsersTitle} (${pins.size})",
          style = MaterialTheme.typography.titleSmall,
        )
        trailingAction()
      }

      if (!errorMessage.isNullOrBlank()) {
        Text(
          text = errorMessage,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.error,
        )
      } else if (pins.isEmpty()) {
        Text(
          text = strings.mapGoogleOnlyNote,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          item {
            AssistChip(
              onClick = { onFocusPin(KuikenGeoDefaults.SCHOOL_LAT, KuikenGeoDefaults.SCHOOL_LNG) },
              leadingIcon = {
                Icon(
                  imageVector = Icons.Filled.School,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(16.dp),
                )
              },
              label = { Text(text = strings.appTitle, maxLines = 1) },
              modifier = Modifier.minimumInteractiveComponentSize(),
            )
          }
          items(pins, key = { it.userId }) { pin ->
            AssistChip(
              onClick = { onFocusPin(pin.latitude, pin.longitude) },
              leadingIcon = {
                Icon(
                  imageVector = Icons.Filled.LocationOn,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.tertiary,
                  modifier = Modifier.size(16.dp),
                )
              },
              label = {
                Text(
                  text = "${pin.fullName} (@${pin.login})",
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("pin_chip_${pin.userId}"),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun MapHeaderRow(
  strings: AppStrings,
  onExpand: () -> Unit,
  onOpenExternalMap: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
      Text(text = strings.mapSectionTitle, style = MaterialTheme.typography.titleMedium)
      Text(
        text = strings.mapSectionSubtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
      IconButton(
        onClick = onExpand,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("expand_map_btn"),
      ) {
        Icon(
          imageVector = Icons.Filled.Fullscreen,
          contentDescription = strings.expandMap,
          tint = MaterialTheme.colorScheme.primary,
        )
      }
      IconButton(
        onClick = onOpenExternalMap,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("external_map_btn"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.OpenInNew,
          contentDescription = strings.openInGoogleMaps,
          tint = MaterialTheme.colorScheme.primary,
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun RegistrationFormFields(
  language: AppLanguage,
  strings: AppStrings,
  seedKey: String,
  initialName: String,
  initialPhone: String,
  initialLogin: String,
  initialEmail: String,
  initialRoleLabel: String = "",
  initialAreaName: String = "",
  initialBirthDate: String = "",
  initialGender: String = "",
  initialSchoolClass: String = "",
  initialTeachingSubject: String = "",
  initialIin: String = "",
  initialExperienceYears: String = "",
  requirePasswordAlways: Boolean,
  isSaving: Boolean,
  savedSuccess: Boolean,
  savedSuccessMessage: String,
  externalError: String?,
  onAnyInputChange: () -> Unit,
  onSubmit: (RegistrationFormInput) -> Unit,
) {
  val parsedInitDate = remember(initialBirthDate) { parseBirthDateParts(initialBirthDate) }
  val parsedInitClass = remember(initialSchoolClass) { parseSchoolClassParts(initialSchoolClass) }

  var fullName by rememberSaveable(seedKey) { mutableStateOf(initialName) }
  var phone by rememberSaveable(seedKey) { mutableStateOf(normalizeKzPhoneText(initialPhone)) }
  var phoneSelection by remember(seedKey) { mutableStateOf(TextRange(phone.length)) }
  var login by rememberSaveable(seedKey) { mutableStateOf(initialLogin) }
  var password by rememberSaveable(seedKey) { mutableStateOf("") }
  var email by rememberSaveable(seedKey) { mutableStateOf(initialEmail) }
  var passwordVisible by rememberSaveable { mutableStateOf(false) }

  var birthDay by rememberSaveable(seedKey) { mutableStateOf(parsedInitDate.first) }
  var birthMonth by rememberSaveable(seedKey) { mutableStateOf(parsedInitDate.second) }
  var birthYear by rememberSaveable(seedKey) { mutableStateOf(parsedInitDate.third) }
  var dayMenuExpanded by remember { mutableStateOf(false) }
  var monthMenuExpanded by remember { mutableStateOf(false) }
  var yearMenuExpanded by remember { mutableStateOf(false) }

  var selectedGenderIndex by rememberSaveable(seedKey) {
    mutableIntStateOf(findGenderPresetIndex(initialGender))
  }
  var selectedRoleIndex by rememberSaveable(seedKey) {
    mutableIntStateOf(findRolePresetIndex(initialRoleLabel).coerceAtLeast(0))
  }
  var selectedGrade by rememberSaveable(seedKey) { mutableStateOf(parsedInitClass.first) }
  var gradeMenuExpanded by remember { mutableStateOf(false) }
  var selectedClassLetter by rememberSaveable(seedKey) { mutableStateOf(parsedInitClass.second) }

  var selectedSubjectIndex by rememberSaveable(seedKey) {
    mutableIntStateOf(findSubjectPresetIndex(initialTeachingSubject))
  }
  var subjectMenuExpanded by remember { mutableStateOf(false) }
  var teacherIin by rememberSaveable(seedKey) { mutableStateOf(initialIin.filter { it.isDigit() }.take(12)) }
  var teacherExperience by rememberSaveable(seedKey) { mutableStateOf(initialExperienceYears) }

  var selectedAreaIndex by rememberSaveable(seedKey) {
    mutableIntStateOf(findAreaPresetIndex(initialAreaName).coerceAtLeast(0))
  }
  var attemptedSubmit by remember(seedKey) { mutableStateOf(false) }
  var validationError by remember(seedKey) { mutableStateOf<String?>(null) }
  val phoneTransformation = remember { KzPhoneVisualTransformation() }

  LaunchedEffect(
    initialName,
    initialPhone,
    initialLogin,
    initialEmail,
    initialBirthDate,
    initialGender,
    initialSchoolClass,
    initialTeachingSubject,
    initialIin,
    initialExperienceYears,
    initialRoleLabel,
    initialAreaName,
  ) {
    if (fullName.isBlank() && initialName.isNotBlank()) fullName = initialName
    if (phone == "+7" && initialPhone.isNotBlank() && initialPhone != "+7") {
      val norm = normalizeKzPhoneText(initialPhone)
      phone = norm
      phoneSelection = TextRange(norm.length)
    }
    if (login.isBlank() && initialLogin.isNotBlank()) login = initialLogin
    if (email.isBlank() && initialEmail.isNotBlank()) email = initialEmail
    if (birthDay == null && birthMonth == null && birthYear == null && initialBirthDate.isNotBlank()) {
      val d = parseBirthDateParts(initialBirthDate)
      birthDay = d.first
      birthMonth = d.second
      birthYear = d.third
    }
    if (selectedGenderIndex < 0 && initialGender.isNotBlank()) {
      selectedGenderIndex = findGenderPresetIndex(initialGender)
    }
    if (initialRoleLabel.isNotBlank()) {
      val roleIdx = findRolePresetIndex(initialRoleLabel)
      if (roleIdx >= 0) selectedRoleIndex = roleIdx
    }
    if (selectedGrade == null && selectedClassLetter == null && initialSchoolClass.isNotBlank()) {
      val cls = parseSchoolClassParts(initialSchoolClass)
      selectedGrade = cls.first
      selectedClassLetter = cls.second
    }
    if (selectedSubjectIndex < 0 && initialTeachingSubject.isNotBlank()) {
      selectedSubjectIndex = findSubjectPresetIndex(initialTeachingSubject)
    }
    if (teacherIin.isBlank() && initialIin.isNotBlank()) {
      teacherIin = initialIin.filter { it.isDigit() }.take(12)
    }
    if (teacherExperience.isBlank() && initialExperienceYears.isNotBlank()) {
      teacherExperience = initialExperienceYears
    }
    if (initialAreaName.isNotBlank()) {
      val areaIdx = findAreaPresetIndex(initialAreaName)
      if (areaIdx >= 0) selectedAreaIndex = areaIdx
    }
  }

  val isStudentRole = selectedRoleIndex == 0
  val isTeacherRole = selectedRoleIndex == 2

  val validName = fullName.trim().length in 2..80
  val phoneDigitsCount = phone.count { it.isDigit() }
  val validPhone = phoneDigitsCount in 10..15
  val cleanLogin = login.trim()
  val isReservedLogin = cleanLogin.equals("admin", ignoreCase = true)
  val validLogin = cleanLogin.length in 3..40 && !isReservedLogin
  val validPass =
    if (requirePasswordAlways) password.trim().length >= 4
    else password.isBlank() || password.trim().length >= 4
  val cleanEmail = email.trim()
  val validEmail =
    cleanEmail.length in 5..100 &&
      cleanEmail.contains("@") &&
      !cleanEmail.startsWith("@") &&
      !cleanEmail.endsWith("@") &&
      cleanEmail.substringAfter("@").let { domain ->
        domain.contains(".") && !domain.startsWith(".") && !domain.endsWith(".")
      }
  val validBirthDate = birthDay != null && birthMonth != null && birthYear != null
  val validGender = selectedGenderIndex in KuikenGeoDefaults.genderPresets.indices
  val validStudentClass =
    !isStudentRole || (selectedGrade != null && !selectedClassLetter.isNullOrBlank())
  val validTeacherSubject =
    !isTeacherRole || selectedSubjectIndex in KuikenGeoDefaults.teacherSubjectPresets.indices
  val validTeacherIin =
    !isTeacherRole || teacherIin.filter { it.isDigit() }.length == 12

  val monthNames =
    remember(language) {
      if (language == AppLanguage.KK) KuikenGeoDefaults.monthNamesKk else KuikenGeoDefaults.monthNamesRu
    }
  val birthYears = remember { (2021 downTo 1950).toList() }
  val maxDaysInSelectedMonth = remember(birthMonth, birthYear) { daysInMonth(birthYear, birthMonth) }
  val availableDays = remember(maxDaysInSelectedMonth) { (1..maxDaysInSelectedMonth).toList() }

  val phoneFieldValue =
    TextFieldValue(
      text = phone,
      selection =
        TextRange(
          phoneSelection.start.coerceIn(0, phone.length),
          phoneSelection.end.coerceIn(0, phone.length),
        ),
    )

  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    OutlinedTextField(
      value = fullName,
      onValueChange = {
        fullName = it
        validationError = null
        onAnyInputChange()
      },
      label = { Text(strings.fullNameLabel) },
      leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
      isError = attemptedSubmit && !validName,
      supportingText =
        if (attemptedSubmit && !validName) {
          { Text(strings.regNameError) }
        } else null,
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("reg_fullname_input"),
    )

    OutlinedTextField(
      value = phoneFieldValue,
      onValueChange = { incoming ->
        val updated = onKzPhoneValueChange(phoneFieldValue, incoming)
        phone = updated.text
        phoneSelection = updated.selection
        validationError = null
        onAnyInputChange()
      },
      label = { Text(strings.phoneLabel) },
      leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) },
      placeholder = { Text("+7 701 000 00 00") },
      visualTransformation = phoneTransformation,
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
      isError = attemptedSubmit && !validPhone,
      supportingText =
        if (attemptedSubmit && !validPhone) {
          { Text(strings.regPhoneError) }
        } else null,
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("reg_phone_input"),
    )

    OutlinedTextField(
      value = login,
      onValueChange = {
        login = it
        validationError = null
        onAnyInputChange()
      },
      label = { Text(strings.loginLabel) },
      leadingIcon = { Icon(Icons.Filled.AccountCircle, contentDescription = null) },
      isError = attemptedSubmit && !validLogin,
      supportingText =
        if (attemptedSubmit && !validLogin) {
          { Text(if (isReservedLogin) strings.reservedAdminLoginError else strings.regLoginError) }
        } else null,
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("reg_login_input"),
    )

    OutlinedTextField(
      value = password,
      onValueChange = {
        password = it
        validationError = null
        onAnyInputChange()
      },
      label = { Text(strings.passwordLabel) },
      leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
      trailingIcon = {
        IconButton(
          onClick = { passwordVisible = !passwordVisible },
          modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
          Icon(
            imageVector =
              if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
            contentDescription = null,
          )
        }
      },
      visualTransformation =
        if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
      isError = attemptedSubmit && !validPass,
      supportingText =
        if (attemptedSubmit && !validPass) {
          { Text(strings.regPasswordError) }
        } else null,
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("reg_password_input"),
    )

    OutlinedTextField(
      value = email,
      onValueChange = {
        email = it
        validationError = null
        onAnyInputChange()
      },
      label = { Text(strings.emailInputLabel) },
      leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
      placeholder = { Text("name@mail.ru") },
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
      isError = attemptedSubmit && !validEmail,
      supportingText =
        if (attemptedSubmit && !validEmail) {
          { Text(strings.regEmailError) }
        } else null,
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("reg_email_input"),
    )

    // Date of Birth (tap-only Day / Month / Year dropdowns, no manual keyboard typing)
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = Icons.Filled.CalendarMonth,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(18.dp),
      )
      Text(text = strings.birthDateLabel, style = MaterialTheme.typography.labelLarge)
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      ExposedDropdownMenuBox(
        expanded = dayMenuExpanded,
        onExpandedChange = { dayMenuExpanded = !dayMenuExpanded },
        modifier = Modifier.weight(0.27f).testTag("reg_birth_day_box"),
      ) {
        OutlinedTextField(
          value = birthDay?.let { String.format(Locale.US, "%02d", it) }.orEmpty(),
          onValueChange = {},
          readOnly = true,
          singleLine = true,
          label = { Text(strings.birthDayLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
          trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dayMenuExpanded) },
          isError = attemptedSubmit && birthDay == null,
          colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
          modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
        )
        ExposedDropdownMenu(
          expanded = dayMenuExpanded,
          onDismissRequest = { dayMenuExpanded = false },
          modifier = Modifier.heightIn(max = 280.dp),
        ) {
          availableDays.forEach { d ->
            val label = String.format(Locale.US, "%02d", d)
            DropdownMenuItem(
              text = {
                Text(
                  text = label,
                  fontWeight = if (birthDay == d) FontWeight.Bold else FontWeight.Normal,
                )
              },
              onClick = {
                birthDay = d
                dayMenuExpanded = false
                validationError = null
                onAnyInputChange()
              },
            )
          }
        }
      }

      ExposedDropdownMenuBox(
        expanded = monthMenuExpanded,
        onExpandedChange = { monthMenuExpanded = !monthMenuExpanded },
        modifier = Modifier.weight(0.41f).testTag("reg_birth_month_box"),
      ) {
        OutlinedTextField(
          value = birthMonth?.let { monthNames.getOrNull(it - 1) }.orEmpty(),
          onValueChange = {},
          readOnly = true,
          singleLine = true,
          label = { Text(strings.birthMonthLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
          trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = monthMenuExpanded) },
          isError = attemptedSubmit && birthMonth == null,
          colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
          modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
        )
        ExposedDropdownMenu(
          expanded = monthMenuExpanded,
          onDismissRequest = { monthMenuExpanded = false },
          modifier = Modifier.heightIn(max = 280.dp),
        ) {
          monthNames.forEachIndexed { idx, mName ->
            val monthNum = idx + 1
            DropdownMenuItem(
              text = {
                Text(
                  text = mName,
                  fontWeight = if (birthMonth == monthNum) FontWeight.Bold else FontWeight.Normal,
                )
              },
              onClick = {
                birthMonth = monthNum
                val maxD = daysInMonth(birthYear, monthNum)
                if ((birthDay ?: 0) > maxD) birthDay = maxD
                monthMenuExpanded = false
                validationError = null
                onAnyInputChange()
              },
            )
          }
        }
      }

      ExposedDropdownMenuBox(
        expanded = yearMenuExpanded,
        onExpandedChange = { yearMenuExpanded = !yearMenuExpanded },
        modifier = Modifier.weight(0.32f).testTag("reg_birth_year_box"),
      ) {
        OutlinedTextField(
          value = birthYear?.toString().orEmpty(),
          onValueChange = {},
          readOnly = true,
          singleLine = true,
          label = { Text(strings.birthYearLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
          trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = yearMenuExpanded) },
          isError = attemptedSubmit && birthYear == null,
          colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
          modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
        )
        ExposedDropdownMenu(
          expanded = yearMenuExpanded,
          onDismissRequest = { yearMenuExpanded = false },
          modifier = Modifier.heightIn(max = 280.dp),
        ) {
          birthYears.forEach { y ->
            DropdownMenuItem(
              text = {
                Text(
                  text = y.toString(),
                  fontWeight = if (birthYear == y) FontWeight.Bold else FontWeight.Normal,
                )
              },
              onClick = {
                birthYear = y
                val maxD = daysInMonth(y, birthMonth)
                if ((birthDay ?: 0) > maxD) birthDay = maxD
                yearMenuExpanded = false
                validationError = null
                onAnyInputChange()
              },
            )
          }
        }
      }
    }
    if (attemptedSubmit && !validBirthDate) {
      Text(
        text = strings.regBirthDateError,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
      )
    }

    // Gender (tap-only chips, no manual keyboard typing)
    Text(text = strings.genderLabel, style = MaterialTheme.typography.labelLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      KuikenGeoDefaults.genderPresets.forEachIndexed { idx, genderOpt ->
        FilterChip(
          selected = selectedGenderIndex == idx,
          onClick = {
            selectedGenderIndex = idx
            validationError = null
            onAnyInputChange()
          },
          label = { Text(genderOpt.get(language)) },
          modifier = Modifier.minimumInteractiveComponentSize().testTag("reg_gender_chip_$idx"),
        )
      }
    }
    if (attemptedSubmit && !validGender) {
      Text(
        text = strings.regGenderError,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
      )
    }

    Text(text = strings.roleSelectLabel, style = MaterialTheme.typography.labelLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      KuikenGeoDefaults.rolePresets.forEachIndexed { idx, role ->
        FilterChip(
          selected = selectedRoleIndex == idx,
          onClick = {
            selectedRoleIndex = idx
            validationError = null
            onAnyInputChange()
          },
          label = { Text(role.get(language)) },
          modifier = Modifier.minimumInteractiveComponentSize().testTag("reg_role_chip_$idx"),
        )
      }
    }

    // Student class picker (tap-only Grade dropdown + Letter chips)
    AnimatedVisibility(visible = isStudentRole) {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = strings.studentClassLabel, style = MaterialTheme.typography.labelLarge)
        ExposedDropdownMenuBox(
          expanded = gradeMenuExpanded,
          onExpandedChange = { gradeMenuExpanded = !gradeMenuExpanded },
          modifier = Modifier.fillMaxWidth().testTag("reg_grade_box"),
        ) {
          OutlinedTextField(
            value = selectedGrade?.let { "$it${strings.gradeShortSuffix}" }.orEmpty(),
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text(strings.gradeNumberLabel) },
            leadingIcon = { Icon(Icons.Filled.Class, contentDescription = null) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = gradeMenuExpanded) },
            isError = attemptedSubmit && selectedGrade == null,
            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
          )
          ExposedDropdownMenu(
            expanded = gradeMenuExpanded,
            onDismissRequest = { gradeMenuExpanded = false },
            modifier = Modifier.heightIn(max = 300.dp),
          ) {
            KuikenGeoDefaults.gradeNumbers.forEach { grade ->
              DropdownMenuItem(
                text = {
                  Text(
                    text = "$grade${strings.gradeShortSuffix}",
                    fontWeight = if (selectedGrade == grade) FontWeight.Bold else FontWeight.Normal,
                  )
                },
                trailingIcon = {
                  if (selectedGrade == grade) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                  }
                },
                onClick = {
                  selectedGrade = grade
                  gradeMenuExpanded = false
                  validationError = null
                  onAnyInputChange()
                },
              )
            }
          }
        }

        Text(text = strings.classLetterLabel, style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          KuikenGeoDefaults.classLetters.forEach { letter ->
            FilterChip(
              selected = selectedClassLetter == letter,
              onClick = {
                selectedClassLetter = letter
                validationError = null
                onAnyInputChange()
              },
              label = { Text(letter, fontWeight = FontWeight.SemiBold) },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("reg_class_letter_$letter"),
            )
          }
        }
        if (attemptedSubmit && !validStudentClass) {
          Text(
            text = strings.regClassError,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        }
      }
    }

    // Teacher subject picker (tap-only Subject dropdown)
    AnimatedVisibility(visible = isTeacherRole) {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = strings.teacherSubjectLabel, style = MaterialTheme.typography.labelLarge)
        val currentSubjectText =
          KuikenGeoDefaults.teacherSubjectPresets.getOrNull(selectedSubjectIndex)?.get(language).orEmpty()
        ExposedDropdownMenuBox(
          expanded = subjectMenuExpanded,
          onExpandedChange = { subjectMenuExpanded = !subjectMenuExpanded },
          modifier = Modifier.fillMaxWidth().testTag("reg_subject_box"),
        ) {
          OutlinedTextField(
            value = currentSubjectText,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text(strings.selectSubjectHint) },
            leadingIcon = { Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = subjectMenuExpanded) },
            isError = attemptedSubmit && !validTeacherSubject,
            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
          )
          ExposedDropdownMenu(
            expanded = subjectMenuExpanded,
            onDismissRequest = { subjectMenuExpanded = false },
            modifier = Modifier.heightIn(max = 320.dp),
          ) {
            KuikenGeoDefaults.teacherSubjectPresets.forEachIndexed { idx, subjectItem ->
              DropdownMenuItem(
                text = {
                  Text(
                    text = subjectItem.get(language),
                    fontWeight = if (selectedSubjectIndex == idx) FontWeight.Bold else FontWeight.Normal,
                  )
                },
                trailingIcon = {
                  if (selectedSubjectIndex == idx) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                  }
                },
                onClick = {
                  selectedSubjectIndex = idx
                  subjectMenuExpanded = false
                  validationError = null
                  onAnyInputChange()
                },
              )
            }
          }
        }
        if (attemptedSubmit && !validTeacherSubject) {
          Text(
            text = strings.regSubjectError,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        }
        OutlinedTextField(
          value = teacherIin,
          onValueChange = { incoming ->
            teacherIin = incoming.filter { it.isDigit() }.take(12)
            validationError = null
            onAnyInputChange()
          },
          label = { Text(strings.iinLabel) },
          placeholder = { Text("900101300112") },
          leadingIcon = { Icon(Icons.Filled.Badge, contentDescription = null) },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          isError = attemptedSubmit && !validTeacherIin,
          supportingText =
            if (attemptedSubmit && !validTeacherIin) {
              { Text(strings.regIinError) }
            } else null,
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("reg_iin_input"),
        )
        OutlinedTextField(
          value = teacherExperience,
          onValueChange = {
            teacherExperience = it.take(20)
            validationError = null
            onAnyInputChange()
          },
          label = { Text(strings.teacherExperienceLabel) },
          placeholder = { Text(strings.teacherExperiencePlaceholder) },
          leadingIcon = { Icon(Icons.Filled.School, contentDescription = null) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("reg_experience_input"),
        )
      }
    }

    Text(text = strings.areaSelectLabel, style = MaterialTheme.typography.labelLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      KuikenGeoDefaults.beyneuAreas.forEachIndexed { idx, area ->
        FilterChip(
          selected = selectedAreaIndex == idx,
          onClick = { selectedAreaIndex = idx },
          label = { Text(area.label.get(language), maxLines = 1) },
          modifier = Modifier.minimumInteractiveComponentSize(),
        )
      }
    }

    val errMsg = validationError ?: externalError
    if (!errMsg.isNullOrBlank()) {
      Text(
        text = errMsg,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
      )
    }

    if (savedSuccess) {
      Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = MaterialTheme.shapes.small,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = savedSuccessMessage,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
          )
        }
      }
    }

    Button(
      onClick = {
        attemptedSubmit = true
        val specificError =
          when {
            !validName -> strings.regNameError
            !validPhone -> strings.regPhoneError
            isReservedLogin -> strings.reservedAdminLoginError
            !validLogin -> strings.regLoginError
            !validPass -> strings.regPasswordError
            !validEmail -> strings.regEmailError
            !validBirthDate -> strings.regBirthDateError
            !validGender -> strings.regGenderError
            !validStudentClass -> strings.regClassError
            !validTeacherSubject -> strings.regSubjectError
            !validTeacherIin -> strings.regIinError
            else -> null
          }

        if (specificError != null) {
          validationError = specificError
        } else {
          attemptedSubmit = false
          validationError = null
          val safeRoleIdx = selectedRoleIndex.coerceIn(0, KuikenGeoDefaults.rolePresets.lastIndex)
          val safeAreaIdx = selectedAreaIndex.coerceIn(0, KuikenGeoDefaults.beyneuAreas.lastIndex)
          val roleLabel = KuikenGeoDefaults.rolePresets[safeRoleIdx].get(language)
          val area = KuikenGeoDefaults.beyneuAreas[safeAreaIdx]
          val formattedBirthDate =
            String.format(Locale.US, "%02d.%02d.%04d", birthDay!!, birthMonth!!, birthYear!!)
          val formattedGender =
            KuikenGeoDefaults.genderPresets[selectedGenderIndex].get(language)
          val formattedClass =
            if (isStudentRole) "${selectedGrade!!} «${selectedClassLetter!!}»" else ""
          val formattedSubject =
            if (isTeacherRole) KuikenGeoDefaults.teacherSubjectPresets[selectedSubjectIndex].get(language)
            else ""
          val formattedIin = if (isTeacherRole) teacherIin.filter { it.isDigit() }.take(12) else ""
          val formattedExp = if (isTeacherRole) teacherExperience.trim() else ""

          onSubmit(
            RegistrationFormInput(
              fullName = fullName.trim(),
              login = cleanLogin,
              phone = formatKzPhoneForStorage(phone),
              email = cleanEmail,
              rawPassword = password.trim(),
              roleLabel = roleLabel,
              areaName = area.label.get(language),
              latitude = area.latitude,
              longitude = area.longitude,
              birthDate = formattedBirthDate,
              gender = formattedGender,
              schoolClass = formattedClass,
              teachingSubject = formattedSubject,
              iin = formattedIin,
              experienceYears = formattedExp,
            )
          )
        }
      },
      enabled = !isSaving,
      modifier =
        Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("reg_submit_btn"),
      contentPadding = PaddingValues(vertical = 12.dp),
    ) {
      if (isSaving) {
        CircularProgressIndicator(
          modifier = Modifier.size(20.dp),
          color = MaterialTheme.colorScheme.onPrimary,
          strokeWidth = 2.dp,
        )
      } else {
        Text(text = strings.saveRegistrationBtn, fontWeight = FontWeight.SemiBold)
      }
    }
  }
}

private fun daysInMonth(year: Int?, month: Int?): Int =
  when (month) {
    2 -> {
      val y = year ?: 2008
      val isLeap = (y % 4 == 0 && y % 100 != 0) || (y % 400 == 0)
      if (isLeap) 29 else 28
    }
    4, 6, 9, 11 -> 30
    else -> 31
  }

private fun parseBirthDateParts(raw: String): Triple<Int?, Int?, Int?> {
  val parts = raw.trim().split('.')
  if (parts.size != 3) return Triple(null, null, null)
  val d = parts[0].toIntOrNull()?.takeIf { it in 1..31 }
  val m = parts[1].toIntOrNull()?.takeIf { it in 1..12 }
  val y = parts[2].toIntOrNull()?.takeIf { it in 1950..2021 }
  return Triple(d, m, y)
}

private fun parseSchoolClassParts(raw: String): Pair<Int?, String?> {
  val clean = raw.trim()
  if (clean.isEmpty()) return null to null
  val grade = Regex("^(\\d{1,2})").find(clean)?.groupValues?.getOrNull(1)?.toIntOrNull()?.takeIf { it in 1..11 }
  val letter = KuikenGeoDefaults.classLetters.firstOrNull { clean.contains(it) }
  return grade to letter
}

private fun findGenderPresetIndex(raw: String): Int {
  val clean = raw.trim()
  if (clean.isEmpty()) return -1
  return KuikenGeoDefaults.genderPresets.indexOfFirst {
    it.kk.equals(clean, ignoreCase = true) || it.ru.equals(clean, ignoreCase = true)
  }
}

private fun findRolePresetIndex(raw: String): Int {
  val clean = raw.trim()
  if (clean.isEmpty()) return -1
  return KuikenGeoDefaults.rolePresets.indexOfFirst {
    it.kk.equals(clean, ignoreCase = true) || it.ru.equals(clean, ignoreCase = true)
  }
}

private fun findAreaPresetIndex(raw: String): Int {
  val clean = raw.trim()
  if (clean.isEmpty()) return -1
  return KuikenGeoDefaults.beyneuAreas.indexOfFirst {
    it.label.kk.equals(clean, ignoreCase = true) || it.label.ru.equals(clean, ignoreCase = true)
  }
}

private fun findSubjectPresetIndex(raw: String): Int {
  val clean = raw.trim()
  if (clean.isEmpty()) return -1
  return KuikenGeoDefaults.teacherSubjectPresets.indexOfFirst {
    it.kk.equals(clean, ignoreCase = true) || it.ru.equals(clean, ignoreCase = true)
  }
}

internal fun normalizeKzPhoneText(raw: String): String {
  val trimmed = raw.trim()
  if (trimmed.isEmpty() || trimmed == "+" || trimmed == "+7") return "+7"
  if (trimmed.startsWith("+7")) {
    val digitsAfter = trimmed.drop(2).filter { it.isDigit() }.take(10)
    return "+7$digitsAfter"
  }
  val digits = trimmed.filter { it.isDigit() }
  if (digits.isEmpty()) return "+7"
  val nationalDigits =
    when {
      trimmed.startsWith("+") && digits.startsWith("7") -> digits.drop(1)
      digits.length >= 11 && (digits.startsWith("8") || digits.startsWith("7")) -> digits.drop(1)
      else -> digits
    }.take(10)
  return "+7$nationalDigits"
}

internal fun formatKzPhoneForStorage(raw: String): String {
  val norm = normalizeKzPhoneText(raw)
  val d = norm.drop(2)
  if (d.isEmpty()) return "+7"
  return buildString {
    append("+7")
    d.forEachIndexed { idx, ch ->
      if (idx == 0 || idx == 3 || idx == 6 || idx == 8) append(' ')
      append(ch)
    }
  }
}

internal fun onKzPhoneValueChange(
  previous: TextFieldValue,
  incoming: TextFieldValue,
): TextFieldValue {
  val prevDigits = previous.text.drop(2)
  val rawIn = incoming.text
  val nextNormalized =
    if (prevDigits.isEmpty() && rawIn.length == 3 && !rawIn.startsWith("+7")) {
      val addedChar =
        rawIn.firstOrNull { ch ->
          ch.isDigit() && rawIn.count { it == ch } > previous.text.count { it == ch }
        }
          ?: rawIn.firstOrNull { it.isDigit() && it != '7' }
          ?: '7'
      "+7$addedChar"
    } else {
      normalizeKzPhoneText(rawIn)
    }
  val newCursor =
    if (nextNormalized == previous.text) {
      incoming.selection.end.coerceIn(2, nextNormalized.length)
    } else if (nextNormalized.length > previous.text.length) {
      val addedLen = nextNormalized.length - previous.text.length
      if (previous.selection.end >= previous.text.length) nextNormalized.length
      else (previous.selection.start + addedLen).coerceIn(2, nextNormalized.length)
    } else {
      incoming.selection.end.coerceIn(2, nextNormalized.length)
    }
  return TextFieldValue(text = nextNormalized, selection = TextRange(newCursor))
}

internal class KzPhoneVisualTransformation : VisualTransformation {
  override fun filter(text: AnnotatedString): TransformedText {
    val raw = text.text
    if (!raw.startsWith("+7")) {
      return TransformedText(text, OffsetMapping.Identity)
    }
    val out = StringBuilder()
    val origToTrans = IntArray(raw.length + 1)
    val transToOrigList = ArrayList<Int>(raw.length + 6)
    val breakPositions = intArrayOf(2, 5, 8, 10)

    for (i in 0 until raw.length) {
      if (i in breakPositions) {
        out.append(' ')
        transToOrigList.add(i)
      }
      origToTrans[i] = out.length
      out.append(raw[i])
      transToOrigList.add(i)
    }
    origToTrans[raw.length] = out.length
    transToOrigList.add(raw.length)

    val transformedStr = out.toString()
    val mapping =
      object : OffsetMapping {
        override fun originalToTransformed(offset: Int): Int =
          origToTrans[offset.coerceIn(0, raw.length)]

        override fun transformedToOriginal(offset: Int): Int =
          transToOrigList[offset.coerceIn(0, transformedStr.length)]
      }
    return TransformedText(AnnotatedString(transformedStr), mapping)
  }
}

private fun LocalRegistrationRecord.toMapPin(): MapPin =
  MapPin(
    id = userId,
    userId = userId,
    fullName = fullName,
    login = login,
    roleLabel = roleLabel,
    areaName = areaName,
    schoolCode = KuikenGeoDefaults.SCHOOL_CODE,
    visibleOnMap = true,
    latitude = latitude,
    longitude = longitude,
  )
