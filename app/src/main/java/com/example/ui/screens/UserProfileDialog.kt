package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Wc
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.TeacherProfileHelper
import com.example.model.UserRegistration
import com.example.ui.AppStrings
import com.example.ui.MainUiState
import com.example.ui.PasswordChangeUiState
import com.google.firebase.auth.FirebaseUser

@Composable
fun UserProfileScreen(
  uiState: MainUiState,
  currentUser: FirebaseUser?,
  cloudProfile: UserRegistration?,
  strings: AppStrings,
  activeUserId: String,
  passwordChangeState: PasswordChangeUiState,
  onChangeLocalPassword: (String, String, String, String) -> Unit,
  onResetPasswordChangeState: () -> Unit,
  onClearTestHistory: (String) -> Unit,
  onSignOut: () -> Unit,
  onOpenTeacherProfile: (Int) -> Unit = {},
  onDismiss: () -> Unit,
) {
  DisposableEffect(Unit) {
    onDispose { onResetPasswordChangeState() }
  }

  var selectedTab by rememberSaveable { mutableIntStateOf(0) }
  val localReg = uiState.localRegistration?.takeIf { it.isLoggedIn }
  val isLocalEditableAccount = localReg != null && !uiState.isAdmin

  val userResultsCount =
    remember(uiState.testHistory, activeUserId) {
      if (activeUserId.isBlank()) 0
      else uiState.testHistory.count { it.userId == activeUserId }
    }

  val resolvedName =
    remember(cloudProfile, currentUser, localReg, uiState.isAdmin, strings) {
      cloudProfile?.fullName?.takeIf { it.isNotBlank() }
        ?: currentUser?.displayName?.takeIf { it.isNotBlank() }
        ?: localReg?.fullName?.takeIf { it.isNotBlank() }
        ?: if (uiState.isAdmin) strings.profileAuthMethodAdmin else strings.profileNotSpecified
    }

  val resolvedLogin =
    remember(cloudProfile, localReg, uiState.isAdmin, strings) {
      cloudProfile?.login?.takeIf { it.isNotBlank() }
        ?: localReg?.login?.takeIf { it.isNotBlank() }
        ?: if (uiState.isAdmin) "admin" else strings.profileNotSpecified
    }

  val resolvedPhone =
    remember(cloudProfile, currentUser, localReg, strings) {
      cloudProfile?.phone?.takeIf { it.isNotBlank() }
        ?: currentUser?.phoneNumber?.takeIf { it.isNotBlank() }
        ?: localReg?.phone?.takeIf { it.isNotBlank() }
        ?: strings.profileNotSpecified
    }

  val resolvedEmail =
    remember(cloudProfile, currentUser, localReg, strings) {
      cloudProfile?.email?.takeIf { it.isNotBlank() }
        ?: currentUser?.email?.takeIf { it.isNotBlank() }
        ?: localReg?.email?.takeIf { it.isNotBlank() }
        ?: strings.profileNotSpecified
    }

  val resolvedRole =
    remember(cloudProfile, localReg, uiState.isAdmin, strings) {
      cloudProfile?.roleLabel?.takeIf { it.isNotBlank() }
        ?: localReg?.roleLabel?.takeIf { it.isNotBlank() }
        ?: if (uiState.isAdmin) strings.profileAuthMethodAdmin else strings.profileNotSpecified
    }

  val resolvedArea =
    remember(cloudProfile, localReg, strings) {
      cloudProfile?.areaName?.takeIf { it.isNotBlank() }
        ?: localReg?.areaName?.takeIf { it.isNotBlank() }
        ?: strings.profileNotSpecified
    }

  val resolvedBirthDate =
    remember(cloudProfile, localReg, strings) {
      cloudProfile?.birthDate?.takeIf { it.isNotBlank() }
        ?: localReg?.birthDate?.takeIf { it.isNotBlank() }
        ?: strings.profileNotSpecified
    }

  val resolvedGender =
    remember(cloudProfile, localReg, strings) {
      cloudProfile?.gender?.takeIf { it.isNotBlank() }
        ?: localReg?.gender?.takeIf { it.isNotBlank() }
        ?: strings.profileNotSpecified
    }

  val resolvedSchoolClass =
    remember(cloudProfile, localReg) {
      cloudProfile?.schoolClass?.takeIf { it.isNotBlank() }
        ?: localReg?.schoolClass?.takeIf { it.isNotBlank() }
        ?: ""
    }

  val resolvedTeachingSubject =
    remember(cloudProfile, localReg) {
      cloudProfile?.teachingSubject?.takeIf { it.isNotBlank() }
        ?: localReg?.teachingSubject?.takeIf { it.isNotBlank() }
        ?: ""
    }

  val resolvedIin =
    remember(cloudProfile, localReg) {
      TeacherProfileHelper.normalizeIin(
        cloudProfile?.iin?.takeIf { it.isNotBlank() }
          ?: localReg?.iin.orEmpty()
      )
    }

  val resolvedExperience =
    remember(cloudProfile, localReg) {
      cloudProfile?.experienceYears?.takeIf { it.isNotBlank() }
        ?: localReg?.experienceYears?.takeIf { it.isNotBlank() }
        ?: ""
    }

  val matchedTeacherId =
    remember(
      uiState.teacherSchedules,
      activeUserId,
      cloudProfile,
      localReg,
      resolvedIin,
    ) {
      val explicitId = cloudProfile?.linkedTeacherId ?: localReg?.linkedTeacherId
      when {
        explicitId != null && uiState.teacherSchedules.any { it.teacherId == explicitId } -> explicitId
        activeUserId.isNotBlank() ->
          uiState.teacherSchedules.firstOrNull { it.linkedUserId == activeUserId }?.teacherId
            ?: if (resolvedIin.length == 12) {
              uiState.teacherSchedules.firstOrNull {
                TeacherProfileHelper.normalizeIin(it.iin.orEmpty()) == resolvedIin
              }?.teacherId
            } else null
        resolvedIin.length == 12 ->
          uiState.teacherSchedules.firstOrNull {
            TeacherProfileHelper.normalizeIin(it.iin.orEmpty()) == resolvedIin
          }?.teacherId
        else -> null
      }
    }

  val isIinMerged =
    resolvedIin.length == 12 &&
      (matchedTeacherId != null ||
        localReg?.linkedTeacherId != null ||
        cloudProfile?.linkedTeacherId != null)

  val authMethodText =
    when {
      currentUser != null -> strings.profileAuthMethodGoogle
      uiState.isAdmin -> strings.profileAuthMethodAdmin
      else -> strings.profileAuthMethodLocal
    }

  val avatarInitials =
    remember(resolvedName) {
      val parts = resolvedName.trim().split(" ").filter { it.isNotBlank() }
      when {
        parts.size >= 2 -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
        parts.size == 1 && parts[0].isNotEmpty() -> parts[0].first().uppercaseChar().toString()
        else -> "К"
      }
    }

  FullScreenPageScaffold(
    title = strings.profileTitle,
    backContentDescription = strings.closePostBtn,
    onBack = onDismiss,
    screenTestTag = "user_profile_dialog",
    backButtonTestTag = "profile_close_btn",
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      // Segmented Tabs
      SingleChoiceSegmentedButtonRow(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
      ) {
        SegmentedButton(
          selected = selectedTab == 0,
          onClick = { selectedTab = 0 },
          shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
          modifier = Modifier.minimumInteractiveComponentSize().testTag("tab_profile_info"),
        ) {
          Text(
            text = strings.profileTabInfo,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
          )
        }
        SegmentedButton(
          selected = selectedTab == 1,
          onClick = { selectedTab = 1 },
          shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
          modifier = Modifier.minimumInteractiveComponentSize().testTag("tab_profile_results"),
        ) {
          Text(
            text = strings.profileTabResults(userResultsCount),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      HorizontalDivider()

      if (selectedTab == 0) {
        ProfileInfoTabContent(
          avatarInitials = avatarInitials,
          resolvedName = resolvedName,
          resolvedLogin = resolvedLogin,
          resolvedPhone = resolvedPhone,
          resolvedEmail = resolvedEmail,
          resolvedRole = resolvedRole,
          resolvedArea = resolvedArea,
          resolvedBirthDate = resolvedBirthDate,
          resolvedGender = resolvedGender,
          resolvedSchoolClass = resolvedSchoolClass,
          resolvedTeachingSubject = resolvedTeachingSubject,
          resolvedIin = resolvedIin,
          resolvedExperience = resolvedExperience,
          matchedTeacherId = matchedTeacherId,
          isIinMerged = isIinMerged,
          authMethodText = authMethodText,
          isAdmin = uiState.isAdmin,
          isGoogleUser = currentUser != null,
          isLocalEditableAccount = isLocalEditableAccount,
          localUserId = localReg?.userId.orEmpty(),
          strings = strings,
          passwordChangeState = passwordChangeState,
          onChangeLocalPassword = onChangeLocalPassword,
          onResetPasswordChangeState = onResetPasswordChangeState,
          onOpenTeacherProfile = onOpenTeacherProfile,
          onSignOut = {
            onSignOut()
            onDismiss()
          },
          modifier = Modifier.fillMaxWidth().weight(1f),
        )
      } else {
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .weight(1f)
              .testTag("profile_results_container"),
        ) {
          EntTestHistoryView(
            history = uiState.testHistory,
            activeUserId = activeUserId,
            language = uiState.language,
            strings = strings,
            onClearHistory = onClearTestHistory,
            modifier = Modifier.fillMaxSize(),
          )
        }
      }
    }
  }
}

@Composable
private fun ProfileInfoTabContent(
  avatarInitials: String,
  resolvedName: String,
  resolvedLogin: String,
  resolvedPhone: String,
  resolvedEmail: String,
  resolvedRole: String,
  resolvedArea: String,
  resolvedBirthDate: String,
  resolvedGender: String,
  resolvedSchoolClass: String,
  resolvedTeachingSubject: String,
  resolvedIin: String,
  resolvedExperience: String,
  matchedTeacherId: Int?,
  isIinMerged: Boolean,
  authMethodText: String,
  isAdmin: Boolean,
  isGoogleUser: Boolean,
  isLocalEditableAccount: Boolean,
  localUserId: String,
  strings: AppStrings,
  passwordChangeState: PasswordChangeUiState,
  onChangeLocalPassword: (String, String, String, String) -> Unit,
  onResetPasswordChangeState: () -> Unit,
  onOpenTeacherProfile: (Int) -> Unit,
  onSignOut: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var currentPass by rememberSaveable { mutableStateOf("") }
  var newPass by rememberSaveable { mutableStateOf("") }
  var confirmPass by rememberSaveable { mutableStateOf("") }
  var showCurrentPass by remember { mutableStateOf(false) }
  var showNewPass by remember { mutableStateOf(false) }
  var showConfirmPass by remember { mutableStateOf(false) }

  LaunchedEffect(passwordChangeState.successMessage) {
    if (passwordChangeState.successMessage != null) {
      currentPass = ""
      newPass = ""
      confirmPass = ""
    }
  }

  Column(
    modifier = modifier.verticalScroll(rememberScrollState()).padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Summary Banner
    Surface(
      shape = MaterialTheme.shapes.large,
      color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .background(
              Brush.horizontalGradient(
                listOf(
                  MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f),
                  MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                )
              )
            )
            .padding(16.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Box(
            contentAlignment = Alignment.Center,
            modifier =
              Modifier.size(54.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
          ) {
            Text(
              text = avatarInitials,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onPrimary,
            )
          }
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
              text = resolvedName,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
            val subtitleHandle =
              when {
                resolvedLogin != strings.profileNotSpecified -> "@$resolvedLogin"
                resolvedEmail != strings.profileNotSpecified -> resolvedEmail
                else -> authMethodText
              }
            Text(
              text = subtitleHandle,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Surface(
              color = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f),
              shape = RoundedCornerShape(50),
            ) {
              Text(
                text = authMethodText,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
              )
            }
          }
        }
      }
    }

    // All User Data Section
    ElevatedCard(
      shape = MaterialTheme.shapes.large,
      colors =
        CardDefaults.elevatedCardColors(
          containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
        ),
      modifier = Modifier.fillMaxWidth().testTag("profile_all_data_card"),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = strings.profileDataSectionTitle,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
        )
        ProfileDataRow(
          icon = Icons.Filled.Person,
          label = strings.fullNameLabel,
          value = resolvedName,
        )
        ProfileDataRow(
          icon = Icons.Filled.AlternateEmail,
          label = strings.loginLabel.substringBefore(" ("),
          value = resolvedLogin,
        )
        ProfileDataRow(
          icon = Icons.Filled.Phone,
          label = strings.phoneLabel,
          value = resolvedPhone,
        )
        ProfileDataRow(
          icon = Icons.Filled.Email,
          label = strings.emailInputLabel,
          value = resolvedEmail,
        )
        ProfileDataRow(
          icon = Icons.Filled.Badge,
          label = strings.roleSelectLabel,
          value = resolvedRole,
        )
        if (resolvedSchoolClass.isNotBlank()) {
          ProfileDataRow(
            icon = Icons.Filled.Class,
            label = strings.gradeNumberLabel,
            value = resolvedSchoolClass,
          )
        }
        if (resolvedTeachingSubject.isNotBlank()) {
          ProfileDataRow(
            icon = Icons.AutoMirrored.Filled.MenuBook,
            label = strings.teacherSubjectLabel.substringBefore(" ("),
            value = resolvedTeachingSubject,
          )
        }
        if (resolvedExperience.isNotBlank()) {
          ProfileDataRow(
            icon = Icons.Filled.School,
            label = strings.teacherExperienceLabel,
            value = resolvedExperience,
          )
        }
        if (resolvedIin.isNotBlank()) {
          ProfileDataRow(
            icon = Icons.Filled.Badge,
            label = strings.teacherIinLabel,
            value = resolvedIin,
          )
        }
        if (isIinMerged) {
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth().testTag("profile_iin_merged_badge"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.VerifiedUser,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = strings.iinMergedBadge,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
            }
          }
        }
        if (matchedTeacherId != null) {
          FilledTonalButton(
            onClick = { onOpenTeacherProfile(matchedTeacherId) },
            modifier =
              Modifier.fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("profile_open_teacher_btn"),
          ) {
            Icon(Icons.Filled.Person, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = strings.openMyTeacherProfileBtn)
          }
        }
        ProfileDataRow(
          icon = Icons.Filled.CalendarMonth,
          label = strings.birthDateLabel.substringBefore(" ("),
          value = resolvedBirthDate,
        )
        ProfileDataRow(
          icon = Icons.Filled.Wc,
          label = strings.genderLabel,
          value = resolvedGender,
        )
        ProfileDataRow(
          icon = Icons.Filled.LocationOn,
          label = strings.areaSelectLabel,
          value = resolvedArea,
        )
        ProfileDataRow(
          icon = Icons.Filled.VerifiedUser,
          label = strings.profileAuthMethodLabel,
          value = authMethodText,
        )
      }
    }

    // Change Password Section
    ElevatedCard(
      shape = MaterialTheme.shapes.large,
      colors =
        CardDefaults.elevatedCardColors(
          containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
        ),
      modifier = Modifier.fillMaxWidth().testTag("profile_password_card"),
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
            imageVector = Icons.Filled.Key,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = strings.profileChangePasswordTitle,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
          )
        }

        if (isLocalEditableAccount) {
          OutlinedTextField(
            value = currentPass,
            onValueChange = {
              currentPass = it
              if (passwordChangeState.errorMessage != null || passwordChangeState.successMessage != null) {
                onResetPasswordChangeState()
              }
            },
            label = { Text(strings.profileCurrentPasswordLabel) },
            singleLine = true,
            visualTransformation =
              if (showCurrentPass) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            trailingIcon = {
              IconButton(
                onClick = { showCurrentPass = !showCurrentPass },
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(
                  imageVector =
                    if (showCurrentPass) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                  contentDescription = strings.profileCurrentPasswordLabel,
                )
              }
            },
            modifier = Modifier.fillMaxWidth().testTag("profile_current_password_input"),
          )

          OutlinedTextField(
            value = newPass,
            onValueChange = {
              newPass = it
              if (passwordChangeState.errorMessage != null || passwordChangeState.successMessage != null) {
                onResetPasswordChangeState()
              }
            },
            label = { Text(strings.profileNewPasswordLabel) },
            singleLine = true,
            visualTransformation =
              if (showNewPass) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            trailingIcon = {
              IconButton(
                onClick = { showNewPass = !showNewPass },
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(
                  imageVector =
                    if (showNewPass) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                  contentDescription = strings.profileNewPasswordLabel,
                )
              }
            },
            modifier = Modifier.fillMaxWidth().testTag("profile_new_password_input"),
          )

          OutlinedTextField(
            value = confirmPass,
            onValueChange = {
              confirmPass = it
              if (passwordChangeState.errorMessage != null || passwordChangeState.successMessage != null) {
                onResetPasswordChangeState()
              }
            },
            label = { Text(strings.profileConfirmPasswordLabel) },
            singleLine = true,
            visualTransformation =
              if (showConfirmPass) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            trailingIcon = {
              IconButton(
                onClick = { showConfirmPass = !showConfirmPass },
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(
                  imageVector =
                    if (showConfirmPass) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                  contentDescription = strings.profileConfirmPasswordLabel,
                )
              }
            },
            modifier = Modifier.fillMaxWidth().testTag("profile_confirm_password_input"),
          )

          passwordChangeState.errorMessage?.let { err ->
            Surface(
              color = MaterialTheme.colorScheme.errorContainer,
              shape = MaterialTheme.shapes.small,
              modifier = Modifier.fillMaxWidth().testTag("profile_password_error"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.ErrorOutline,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onErrorContainer,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = err,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onErrorContainer,
                )
              }
            }
          }

          passwordChangeState.successMessage?.let { okMsg ->
            Surface(
              color = MaterialTheme.colorScheme.primaryContainer,
              shape = MaterialTheme.shapes.small,
              modifier = Modifier.fillMaxWidth().testTag("profile_password_success"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.CheckCircle,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = okMsg,
                  style = MaterialTheme.typography.bodySmall,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
              }
            }
          }

          Button(
            onClick = {
              onChangeLocalPassword(localUserId, currentPass, newPass, confirmPass)
            },
            enabled =
              !passwordChangeState.isProcessing &&
                currentPass.isNotBlank() &&
                newPass.isNotBlank() &&
                confirmPass.isNotBlank(),
            modifier =
              Modifier.fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("profile_change_password_btn"),
          ) {
            if (passwordChangeState.isProcessing) {
              CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
              )
              Spacer(modifier = Modifier.width(8.dp))
            }
            Text(strings.profileChangePasswordBtn)
          }
        } else {
          val note =
            when {
              isAdmin -> strings.profileAdminPasswordNote
              isGoogleUser -> strings.profileGooglePasswordNote
              else -> strings.profileGooglePasswordNote
            }
          Text(
            text = note,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    // Sign out button
    OutlinedButton(
      onClick = onSignOut,
      colors =
        ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
      modifier =
        Modifier.fillMaxWidth()
          .minimumInteractiveComponentSize()
          .testTag("profile_sign_out_btn"),
    ) {
      Icon(
        imageVector = Icons.AutoMirrored.Filled.Logout,
        contentDescription = null,
        modifier = Modifier.size(18.dp),
      )
      Spacer(modifier = Modifier.width(8.dp))
      Text(strings.signOutBtn)
    }
  }
}

@Composable
private fun ProfileDataRow(
  icon: ImageVector,
  label: String,
  value: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.Top,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = label,
      tint = MaterialTheme.colorScheme.primary,
      modifier = Modifier.size(18.dp).padding(top = 2.dp),
    )
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
      )
    }
  }
}
