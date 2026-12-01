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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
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
import com.example.model.UserRegistration
import com.example.ui.AppStrings
import com.example.ui.CommunityViewModel
import com.example.ui.FirestoreStreamState
import com.example.ui.IntentHelpers
import com.example.ui.RegistrationActionState
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore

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
  onSaveLocalRegistration:
    (String, String, String, String, String, String, String, Double, Double) -> Unit,
  onLoginLocal: (String, String) -> Unit,
  onClearLocalErrors: () -> Unit,
  onLogoutLocal: () -> Unit,
  onAuthChanged: () -> Unit,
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
      onSaveLocalRegistration = onSaveLocalRegistration,
      onLoginLocal = onLoginLocal,
      onClearLocalErrors = onClearLocalErrors,
      onLogoutLocal = onLogoutLocal,
      credentialManager = credentialManager,
      onAuthChanged = onAuthChanged,
      modifier = modifier,
    )
  } else {
    // Authenticated state: keyed by uid so listeners dispose cleanly on account switch/sign-out
    key(currentUser.uid) {
      val communityViewModel: CommunityViewModel =
        viewModel(
          key = currentUser.uid,
          factory =
            viewModelFactory {
              initializer {
                val app =
                  checkNotNull(
                    this[androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]
                  )
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                CommunityViewModel(CommunityRepository(db), currentUser.uid)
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
        isAdmin = isAdmin,
        adminRegisteredUsers = adminRegisteredUsers,
        communityViewModel = communityViewModel,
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
  onSaveLocalRegistration:
    (String, String, String, String, String, String, String, Double, Double) -> Unit,
  onLoginLocal: (String, String) -> Unit,
  onClearLocalErrors: () -> Unit,
  onLogoutLocal: () -> Unit,
  credentialManager: CredentialManager,
  onAuthChanged: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  // Shared map displays Kuiken School + Google-authenticated users only.
  val visiblePins = remember { emptyList<MapPin>() }

  var focusLat by remember { mutableDoubleStateOf(KuikenGeoDefaults.SCHOOL_LAT) }
  var focusLng by remember { mutableDoubleStateOf(KuikenGeoDefaults.SCHOOL_LNG) }
  var focusNonce by remember { mutableLongStateOf(0L) }
  var showFullMap by remember { mutableStateOf(false) }
  var isSigningIn by remember { mutableStateOf(false) }
  var authError by remember { mutableStateOf<String?>(null) }
  var selectedAuthTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Register, 1 = Login
  var showDirectAuthPanel by rememberSaveable {
    mutableStateOf(localRegistration?.isLoggedIn == true || isAdmin)
  }
  var showLocalSavedBanner by remember { mutableStateOf(false) }

  LaunchedEffect(isAdmin, localRegistration?.isLoggedIn) {
    if (isAdmin) {
      selectedAuthTab = 1
      showDirectAuthPanel = true
    } else if (localRegistration?.isLoggedIn == true) {
      showDirectAuthPanel = true
    }
  }

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    MapHeaderRow(
      strings = strings,
      onExpand = { showFullMap = true },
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
      trailingAction = {
        if (localRegistration?.isLoggedIn == true) {
          IconButton(
            onClick = {
              showLocalSavedBanner = false
              onLogoutLocal()
            },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("local_logout_btn"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Logout,
              contentDescription = strings.signOutBtn,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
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
        cloudPins = emptyList(),
        onFocusPin = { lat, lng ->
          focusLat = lat
          focusLng = lng
          focusNonce = System.currentTimeMillis()
        },
      )
    }

    // Compact 2-option auth chooser: Google account or direct registration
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
              showDirectAuthPanel = !showDirectAuthPanel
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
              val seedRecord =
                if (localRegistration != null && !localRegistration.isAdmin) localRegistration else null
              RegistrationFormFields(
                language = language,
                strings = strings,
                seedKey = "local_${seedRecord?.userId ?: "new"}",
                initialName = seedRecord?.fullName.orEmpty(),
                initialPhone = seedRecord?.phone.orEmpty(),
                initialLogin = seedRecord?.login.orEmpty(),
                initialEmail = seedRecord?.email.orEmpty(),
                requirePasswordAlways = seedRecord == null,
                isSaving = false,
                savedSuccess =
                  localRegError == null &&
                    (showLocalSavedBanner || (seedRecord != null && seedRecord.isLoggedIn)),
                savedSuccessMessage = strings.localSavedNotice,
                externalError = localRegError,
                onAnyInputChange = {
                  showLocalSavedBanner = false
                  onClearLocalErrors()
                },
                onSubmit = { name, login, phone, email, password, role, areaLabel, lat, lng ->
                  onSaveLocalRegistration(
                    name,
                    phone,
                    login,
                    password,
                    email,
                    role,
                    areaLabel,
                    lat,
                    lng,
                  )
                  showLocalSavedBanner = true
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
              )
            }
          }
        }
      }
    }
  }

  if (showFullMap) {
    FullScreenMapDialog(
      schoolTitle = schoolTitle,
      schoolAddress = schoolAddress,
      pins = visiblePins,
      focusLat = focusLat,
      focusLng = focusLng,
      strings = strings,
      onOpenExternalMap = { IntentHelpers.openGeoMap(context, geoUri, strings.noAppError) },
      onDismiss = { showFullMap = false },
    )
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
        label = { Text(strings.loginLabel) },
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
  onSignOut: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val profileState by communityViewModel.currentUserProfile.collectAsStateWithLifecycle()
  val pinsState by communityViewModel.mapPins.collectAsStateWithLifecycle()
  val actionState by communityViewModel.actionState.collectAsStateWithLifecycle()

  val cloudPins = (pinsState as? FirestoreStreamState.Success)?.data ?: emptyList()
  // Only Google-authenticated users (cloudPins) appear on the shared map.
  val combinedPins = cloudPins
  val myProfile = (profileState as? FirestoreStreamState.Success)?.data

  var focusLat by remember { mutableDoubleStateOf(KuikenGeoDefaults.SCHOOL_LAT) }
  var focusLng by remember { mutableDoubleStateOf(KuikenGeoDefaults.SCHOOL_LNG) }
  var focusNonce by remember { mutableLongStateOf(0L) }
  var showFullMap by remember { mutableStateOf(false) }
  var showFormExpanded by rememberSaveable(currentUser.uid) { mutableStateOf(false) }

  LaunchedEffect(actionState, myProfile) {
    if (actionState is RegistrationActionState.Saved && myProfile != null) {
      focusLat = myProfile.latitude
      focusLng = myProfile.longitude
      focusNonce = System.currentTimeMillis()
    }
  }

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    MapHeaderRow(
      strings = strings,
      onExpand = { showFullMap = true },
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
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
          IconButton(
            onClick = onSignOut,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("sign_out_btn"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Logout,
              contentDescription = strings.signOutBtn,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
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
        cloudPins = cloudPins,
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
            requirePasswordAlways = myProfile == null,
            isSaving = actionState is RegistrationActionState.Saving,
            savedSuccess = actionState is RegistrationActionState.Saved,
            savedSuccessMessage = strings.registrationSavedMsg,
            externalError = (actionState as? RegistrationActionState.Error)?.message,
            onAnyInputChange = { communityViewModel.resetActionState() },
            onSubmit = { name, login, phone, email, password, role, areaLabel, lat, lng ->
              focusLat = lat
              focusLng = lng
              focusNonce = System.currentTimeMillis()
              communityViewModel.saveRegistration(
                fullName = name,
                login = login,
                phone = phone,
                email = email,
                rawPassword = password,
                existingPasswordHash = myProfile?.passwordHash,
                roleLabel = role,
                areaName = areaLabel,
                baseLatitude = lat,
                baseLongitude = lng,
              )
            },
          )
        }
      }
    }
  }

  if (showFullMap) {
    FullScreenMapDialog(
      schoolTitle = schoolTitle,
      schoolAddress = schoolAddress,
      pins = combinedPins,
      focusLat = focusLat,
      focusLng = focusLng,
      strings = strings,
      onOpenExternalMap = { IntentHelpers.openGeoMap(context, geoUri, strings.noAppError) },
      onDismiss = { showFullMap = false },
    )
  }
}

@Composable
private fun AdminRegisteredUsersCard(
  strings: AppStrings,
  localUsers: List<LocalRegistrationRecord>,
  cloudPins: List<MapPin>,
  onFocusPin: (Double, Double) -> Unit,
) {
  val context = LocalContext.current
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
          text = "${strings.adminUsersTitle} (${localUsers.size + cloudPins.size})",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onTertiaryContainer,
        )
      }

      if (localUsers.isEmpty() && cloudPins.isEmpty()) {
        Text(
          text = strings.adminNoUsersMsg,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f),
        )
      } else {
        localUsers.forEachIndexed { idx, user ->
          if (idx > 0) HorizontalDivider()
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                text = "${user.fullName} (@${user.login})",
                style = MaterialTheme.typography.titleSmall,
              )
              Text(
                text = "${user.roleLabel} • ${user.areaName}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = "${user.phone} • ${user.email}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            Row {
              IconButton(
                onClick = { onFocusPin(user.latitude, user.longitude) },
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(
                  imageVector = Icons.Filled.LocationOn,
                  contentDescription = strings.mapAction,
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
              IconButton(
                onClick = { IntentHelpers.dialPhone(context, user.phone, strings.noAppError) },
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

        cloudPins.forEach { pin ->
          HorizontalDivider()
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                text = "${pin.fullName} (@${pin.login}) • Cloud",
                style = MaterialTheme.typography.titleSmall,
              )
              Text(
                text = "${pin.roleLabel} • ${pin.areaName}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            IconButton(
              onClick = { onFocusPin(pin.latitude, pin.longitude) },
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(
                imageVector = Icons.Filled.LocationOn,
                contentDescription = strings.mapAction,
                tint = MaterialTheme.colorScheme.primary,
              )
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RegistrationFormFields(
  language: AppLanguage,
  strings: AppStrings,
  seedKey: String,
  initialName: String,
  initialPhone: String,
  initialLogin: String,
  initialEmail: String,
  requirePasswordAlways: Boolean,
  isSaving: Boolean,
  savedSuccess: Boolean,
  savedSuccessMessage: String,
  externalError: String?,
  onAnyInputChange: () -> Unit,
  onSubmit: (String, String, String, String, String, String, String, Double, Double) -> Unit,
) {
  var fullName by rememberSaveable(seedKey) { mutableStateOf(initialName) }
  var phone by rememberSaveable(seedKey) { mutableStateOf(initialPhone) }
  var login by rememberSaveable(seedKey) { mutableStateOf(initialLogin) }
  var password by rememberSaveable(seedKey) { mutableStateOf("") }
  var email by rememberSaveable(seedKey) { mutableStateOf(initialEmail) }
  var passwordVisible by rememberSaveable { mutableStateOf(false) }
  var selectedRoleIndex by rememberSaveable(seedKey) { mutableIntStateOf(0) }
  var selectedAreaIndex by rememberSaveable(seedKey) { mutableIntStateOf(0) }
  var validationError by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(initialName, initialPhone, initialLogin, initialEmail) {
    if (fullName.isBlank() && initialName.isNotBlank()) fullName = initialName
    if (phone.isBlank() && initialPhone.isNotBlank()) phone = initialPhone
    if (login.isBlank() && initialLogin.isNotBlank()) login = initialLogin
    if (email.isBlank() && initialEmail.isNotBlank()) email = initialEmail
  }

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
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("reg_fullname_input"),
    )

    OutlinedTextField(
      value = phone,
      onValueChange = {
        phone = it
        validationError = null
        onAnyInputChange()
      },
      label = { Text(strings.phoneLabel) },
      leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) },
      placeholder = { Text("+7 701 000 00 00") },
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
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
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("reg_email_input"),
    )

    Text(text = strings.roleSelectLabel, style = MaterialTheme.typography.labelLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      KuikenGeoDefaults.rolePresets.forEachIndexed { idx, role ->
        FilterChip(
          selected = selectedRoleIndex == idx,
          onClick = { selectedRoleIndex = idx },
          label = { Text(role.get(language)) },
          modifier = Modifier.minimumInteractiveComponentSize(),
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
        val validName = fullName.trim().length in 2..80
        val validPhone = phone.trim().length in 6..25
        val validLogin = login.trim().length in 3..40
        val validEmail = email.trim().length in 5..100 && email.contains("@")
        val validPass =
          if (requirePasswordAlways) password.trim().length >= 4
          else password.isBlank() || password.trim().length >= 4

        if (!validName || !validPhone || !validLogin || !validEmail || !validPass) {
          validationError = strings.validationErrorMsg
        } else {
          val safeRoleIdx = selectedRoleIndex.coerceIn(0, KuikenGeoDefaults.rolePresets.lastIndex)
          val safeAreaIdx = selectedAreaIndex.coerceIn(0, KuikenGeoDefaults.beyneuAreas.lastIndex)
          val roleLabel = KuikenGeoDefaults.rolePresets[safeRoleIdx].get(language)
          val area = KuikenGeoDefaults.beyneuAreas[safeAreaIdx]
          onSubmit(
            fullName.trim(),
            login.trim(),
            phone.trim(),
            email.trim(),
            password.trim(),
            roleLabel,
            area.label.get(language),
            area.latitude,
            area.longitude,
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
