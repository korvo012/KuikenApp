package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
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
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.GoogleAuthHelper
import com.example.data.LocalRegistrationRecord
import com.example.model.AppLanguage
import com.example.model.KuikenGeoDefaults
import com.example.model.RegistrationFormInput
import com.example.ui.AppStrings
import com.example.ui.theme.LocalResponsiveUiSpec
import java.util.Locale

@Composable
fun ProfileAuthScreen(
  language: AppLanguage,
  strings: AppStrings,
  localRegistration: LocalRegistrationRecord?,
  localLoginError: Boolean,
  localRegError: String?,
  isAdmin: Boolean,
  onSaveLocalRegistration: (RegistrationFormInput) -> Unit,
  onLoginLocal: (String, String) -> Unit,
  onClearLocalErrors: () -> Unit,
  onLogoutLocal: () -> Unit,
  onAuthChanged: () -> Unit,
  onResetPasswordRecovery: () -> Unit,
  onOpenPasswordRecovery: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  val spec = LocalResponsiveUiSpec.current

  var isSigningIn by remember { mutableStateOf(false) }
  var authError by remember { mutableStateOf<String?>(null) }
  val isSignedInLocally = isAdmin || localRegistration?.isLoggedIn == true
  var showRegisterOptions by rememberSaveable { mutableStateOf(false) }
  var showDirectRegForm by rememberSaveable { mutableStateOf(false) }

  FullScreenPageScaffold(
    title = strings.profileTitle,
    backContentDescription = strings.closePostBtn,
    onBack = onDismiss,
    screenTestTag = "profile_auth_screen",
    backButtonTestTag = "profile_auth_back_btn",
  ) {
    Column(
      modifier =
        Modifier.fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = spec.horizontalPadding, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // 1. Primary Login Card: Login input, Password input, Recover Password button, Login button
      ElevatedCard(
        modifier = Modifier.fillMaxWidth().testTag("direct_auth_card"),
        shape = MaterialTheme.shapes.large,
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = strings.loginBtn,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )

          DirectLoginCardContent(
            strings = strings,
            isLoggedIn = localRegistration?.isLoggedIn == true,
            loggedInName = localRegistration?.fullName.orEmpty(),
            loggedInLogin = localRegistration?.login.orEmpty(),
            isAdmin = isAdmin,
            loginError = localLoginError,
            onClearError = onClearLocalErrors,
            onLogin = { loginInput, passInput -> onLoginLocal(loginInput, passInput) },
            onLogout = { onLogoutLocal() },
            onResetPasswordRecovery = onResetPasswordRecovery,
            onOpenPasswordRecovery = onOpenPasswordRecovery,
          )
        }
      }

      // 2. "Тіркелу" button below Login -> expands "Google арқылы тіркелу" and "Былай тіркелу"
      OutlinedButton(
        onClick = {
          showRegisterOptions = !showRegisterOptions
          if (!showRegisterOptions) {
            showDirectRegForm = false
          }
          onClearLocalErrors()
        },
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        modifier =
          Modifier.fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("auth_register_menu_btn"),
      ) {
        Icon(
          Icons.Filled.PersonAdd,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = strings.authRegisterChoiceTitle,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
        )
      }

      AnimatedVisibility(visible = showRegisterOptions) {
        ElevatedCard(
          modifier = Modifier.fillMaxWidth().testTag("register_options_card"),
          shape = MaterialTheme.shapes.large,
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = strings.authRegisterChoiceTitle,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
            )

            if (!authError.isNullOrBlank()) {
              Text(
                text = authError.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
              )
            }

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
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
              modifier =
                Modifier.fillMaxWidth()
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
                Icon(
                  Icons.Filled.AccountCircle,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = strings.authRegisterViaGoogleBtn,
                  style = MaterialTheme.typography.labelLarge,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }

            FilledTonalButton(
              onClick = {
                showDirectRegForm = !showDirectRegForm
                onClearLocalErrors()
              },
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
              modifier =
                Modifier.fillMaxWidth()
                  .minimumInteractiveComponentSize()
                  .testTag("auth_option_direct_btn"),
            ) {
              Icon(
                Icons.Filled.PersonAdd,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = strings.authOptionDirectBtn,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }

            AnimatedVisibility(visible = showDirectRegForm) {
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HorizontalDivider()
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
                  savedSuccess = localRegError == null && isSignedInLocally,
                  savedSuccessMessage = strings.localSavedNotice,
                  externalError = localRegError,
                  onAnyInputChange = { onClearLocalErrors() },
                  onSubmit = { input -> onSaveLocalRegistration(input) },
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
internal fun DirectLoginCardContent(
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
          modifier =
            Modifier.minimumInteractiveComponentSize().testTag("direct_logged_in_logout_btn"),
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
      TextButton(
        onClick = {
          onResetPasswordRecovery()
          onOpenPasswordRecovery(loginInput)
        },
        modifier =
          Modifier.align(Alignment.End)
            .minimumInteractiveComponentSize()
            .testTag("forgot_password_btn"),
      ) {
        Text(text = strings.forgotPasswordBtn)
      }
      Button(
        onClick = { onLogin(loginInput, passwordInput) },
        enabled = loginInput.isNotBlank() && passwordInput.isNotBlank(),
        modifier =
          Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("direct_login_btn"),
      ) {
        Text(text = strings.loginBtn)
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
internal fun RegistrationFormFields(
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
  allowLoginEdit: Boolean = true,
  showPasswordField: Boolean = true,
  submitButtonText: String = strings.saveRegistrationBtn,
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

  var selectedGenderIndex by
    rememberSaveable(seedKey) { mutableIntStateOf(findGenderPresetIndex(initialGender)) }
  var selectedRoleIndex by
    rememberSaveable(seedKey) {
      mutableIntStateOf(findRolePresetIndex(initialRoleLabel).coerceAtLeast(0))
    }
  var selectedGrade by rememberSaveable(seedKey) { mutableStateOf(parsedInitClass.first) }
  var gradeMenuExpanded by remember { mutableStateOf(false) }
  var selectedClassLetter by rememberSaveable(seedKey) { mutableStateOf(parsedInitClass.second) }

  var selectedSubjectIndex by
    rememberSaveable(seedKey) {
      mutableIntStateOf(findSubjectPresetIndex(initialTeachingSubject))
    }
  var subjectMenuExpanded by remember { mutableStateOf(false) }
  var teacherIin by
    rememberSaveable(seedKey) { mutableStateOf(initialIin.filter { it.isDigit() }.take(12)) }
  var teacherExperience by rememberSaveable(seedKey) { mutableStateOf(initialExperienceYears) }

  var selectedAreaIndex by
    rememberSaveable(seedKey) {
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
    if (
      birthDay == null && birthMonth == null && birthYear == null && initialBirthDate.isNotBlank()
    ) {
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
  val cleanLogin = if (allowLoginEdit) login.trim() else initialLogin.trim()
  val isReservedLogin = allowLoginEdit && cleanLogin.equals("admin", ignoreCase = true)
  val validLogin = !allowLoginEdit || (cleanLogin.length in 3..40 && !isReservedLogin)
  val validPass =
    if (!showPasswordField) true
    else if (requirePasswordAlways) password.trim().length >= 4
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
  val validTeacherIin = !isTeacherRole || teacherIin.filter { it.isDigit() }.length == 12

  val monthNames =
    remember(language) {
      if (language == AppLanguage.KK) KuikenGeoDefaults.monthNamesKk
      else KuikenGeoDefaults.monthNamesRu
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
      value = if (allowLoginEdit) login else initialLogin,
      onValueChange = {
        if (allowLoginEdit) {
          login = it
          validationError = null
          onAnyInputChange()
        }
      },
      readOnly = !allowLoginEdit,
      enabled = allowLoginEdit,
      label = { Text(strings.loginLabel.let { if (allowLoginEdit) it else it.substringBefore(" (") }) },
      leadingIcon = {
        Icon(
          imageVector = if (allowLoginEdit) Icons.Filled.AccountCircle else Icons.Filled.Lock,
          contentDescription = null,
        )
      },
      isError = allowLoginEdit && attemptedSubmit && !validLogin,
      supportingText =
        if (!allowLoginEdit) {
          { Text(strings.profileEditLoginLockedHint) }
        } else if (attemptedSubmit && !validLogin) {
          { Text(if (isReservedLogin) strings.reservedAdminLoginError else strings.regLoginError) }
        } else null,
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("reg_login_input"),
    )

    if (showPasswordField) {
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
    }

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
          label = {
            Text(strings.birthMonthLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
          },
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
                    Icon(
                      Icons.Filled.Check,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                    )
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
              modifier =
                Modifier.minimumInteractiveComponentSize().testTag("reg_class_letter_$letter"),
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

    AnimatedVisibility(visible = isTeacherRole) {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = strings.teacherSubjectLabel, style = MaterialTheme.typography.labelLarge)
        val currentSubjectText =
          KuikenGeoDefaults.teacherSubjectPresets
            .getOrNull(selectedSubjectIndex)
            ?.get(language)
            .orEmpty()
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
            trailingIcon = {
              ExposedDropdownMenuDefaults.TrailingIcon(expanded = subjectMenuExpanded)
            },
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
                    fontWeight =
                      if (selectedSubjectIndex == idx) FontWeight.Bold else FontWeight.Normal,
                  )
                },
                trailingIcon = {
                  if (selectedSubjectIndex == idx) {
                    Icon(
                      Icons.Filled.Check,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                    )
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
          val formattedGender = KuikenGeoDefaults.genderPresets[selectedGenderIndex].get(language)
          val formattedClass =
            if (isStudentRole) "${selectedGrade!!} «${selectedClassLetter!!}»" else ""
          val formattedSubject =
            if (isTeacherRole)
              KuikenGeoDefaults.teacherSubjectPresets[selectedSubjectIndex].get(language)
            else ""
          val formattedIin = if (isTeacherRole) teacherIin.filter { it.isDigit() }.take(12) else ""
          val formattedExp = if (isTeacherRole) teacherExperience.trim() else ""

          onSubmit(
            RegistrationFormInput(
              fullName = fullName.trim(),
              login = cleanLogin,
              phone = formatKzPhoneForStorage(phone),
              email = cleanEmail,
              rawPassword = if (showPasswordField) password.trim() else "",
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
        Text(text = submitButtonText, fontWeight = FontWeight.SemiBold)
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
  val grade =
    Regex("^(\\d{1,2})").find(clean)?.groupValues?.getOrNull(1)?.toIntOrNull()?.takeIf {
      it in 1..11
    }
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
