package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.ui.AppStrings
import com.example.ui.PasswordRecoveryUiState
import com.example.ui.RecoveryChannel
import com.example.ui.RecoveryStep

@Composable
internal fun PasswordRecoveryScreen(
  initialIdentifier: String,
  recoveryState: PasswordRecoveryUiState,
  strings: AppStrings,
  onStartRecovery: (String, RecoveryChannel) -> Unit,
  onSwitchChannel: (RecoveryChannel) -> Unit,
  onResendCode: () -> Unit,
  onVerifyCode: (String) -> Unit,
  onCompleteReset: (String, String) -> Unit,
  onBack: () -> Unit,
) {
  var identifierInput by rememberSaveable(initialIdentifier) {
    mutableStateOf(recoveryState.identifierInput.ifBlank { initialIdentifier })
  }
  var preferredChannel by rememberSaveable { mutableStateOf(recoveryState.channel) }
  var codeInput by rememberSaveable(recoveryState.inAppCodePreview) { mutableStateOf("") }
  var newPassword by rememberSaveable { mutableStateOf("") }
  var confirmPassword by rememberSaveable { mutableStateOf("") }
  var passVisible by rememberSaveable { mutableStateOf(false) }

  FullScreenPageScaffold(
    title = strings.recoveryTitle,
    backContentDescription = strings.cancelAction,
    onBack = onBack,
    screenTestTag = "password_recovery_screen",
    backButtonTestTag = "recovery_back_btn",
  ) {
    Column(
      modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      ElevatedCard(
        shape = MaterialTheme.shapes.large,
        colors =
          CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
          ),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          when (recoveryState.step) {
            RecoveryStep.FIND_ACCOUNT -> {
              Text(
                text = strings.recoveryStep1Hint,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              OutlinedTextField(
                value = identifierInput,
                onValueChange = { identifierInput = it },
                label = { Text(strings.recoveryIdentifierInputLabel) },
                leadingIcon = { Icon(Icons.Filled.AccountCircle, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("recovery_identifier_input"),
              )
              Text(
                text = strings.recoveryChooseChannelLabel,
                style = MaterialTheme.typography.labelLarge,
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                FilterChip(
                  selected = preferredChannel == RecoveryChannel.PHONE,
                  onClick = { preferredChannel = RecoveryChannel.PHONE },
                  leadingIcon = {
                    Icon(
                      Icons.Filled.Phone,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp),
                    )
                  },
                  label = { Text(strings.recoveryChannelPhone) },
                  modifier =
                    Modifier.weight(1f)
                      .minimumInteractiveComponentSize()
                      .testTag("recovery_channel_phone"),
                )
                FilterChip(
                  selected = preferredChannel == RecoveryChannel.EMAIL,
                  onClick = { preferredChannel = RecoveryChannel.EMAIL },
                  leadingIcon = {
                    Icon(
                      Icons.Filled.Email,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp),
                    )
                  },
                  label = { Text(strings.recoveryChannelEmail) },
                  modifier =
                    Modifier.weight(1f)
                      .minimumInteractiveComponentSize()
                      .testTag("recovery_channel_email"),
                )
              }
            }

            RecoveryStep.VERIFY_CODE -> {
              val targetDisplay =
                if (recoveryState.channel == RecoveryChannel.PHONE) recoveryState.maskedPhone
                else recoveryState.maskedEmail
              Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(12.dp),
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Text(
                    text = recoveryState.matchedFullName.orEmpty(),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                  )
                  if (targetDisplay.isNotBlank()) {
                    Text(
                      text = targetDisplay,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                  }
                }
              }

              if (recoveryState.hasPhone && recoveryState.hasEmail) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  FilterChip(
                    selected = recoveryState.channel == RecoveryChannel.PHONE,
                    onClick = { onSwitchChannel(RecoveryChannel.PHONE) },
                    leadingIcon = {
                      Icon(
                        Icons.Filled.Phone,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                      )
                    },
                    label = { Text(strings.recoveryChannelPhone) },
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                  )
                  FilterChip(
                    selected = recoveryState.channel == RecoveryChannel.EMAIL,
                    onClick = { onSwitchChannel(RecoveryChannel.EMAIL) },
                    leadingIcon = {
                      Icon(
                        Icons.Filled.Email,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                      )
                    },
                    label = { Text(strings.recoveryChannelEmail) },
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                  )
                }
              }

              val codePreview = recoveryState.inAppCodePreview
              if (!codePreview.isNullOrBlank()) {
                Surface(
                  color = MaterialTheme.colorScheme.primaryContainer,
                  shape = MaterialTheme.shapes.medium,
                  modifier = Modifier.fillMaxWidth().testTag("recovery_inapp_code_banner"),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Row(
                      modifier = Modifier.weight(1f),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Filled.Key,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                      )
                      Text(
                        text = strings.recoveryInAppCodeBanner(codePreview),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                      )
                    }
                    TextButton(
                      onClick = { codeInput = codePreview },
                      modifier =
                        Modifier.minimumInteractiveComponentSize()
                          .testTag("recovery_autofill_code_btn"),
                    ) {
                      Text(codePreview, fontWeight = FontWeight.Bold)
                    }
                  }
                }
              }

              OutlinedTextField(
                value = codeInput,
                onValueChange = { raw -> codeInput = raw.filter { it.isDigit() }.take(6) },
                label = { Text(strings.recoveryCodeLabel) },
                leadingIcon = { Icon(Icons.Filled.Pin, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("recovery_code_input"),
              )

              OutlinedButton(
                onClick = onResendCode,
                modifier =
                  Modifier.fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("recovery_resend_btn"),
              ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.recoveryResendCodeBtn)
              }
            }

            RecoveryStep.NEW_PASSWORD -> {
              OutlinedTextField(
                value = newPassword,
                onValueChange = { newPassword = it },
                label = { Text(strings.recoveryNewPasswordLabel) },
                leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                trailingIcon = {
                  IconButton(
                    onClick = { passVisible = !passVisible },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                  ) {
                    Icon(
                      imageVector =
                        if (passVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                      contentDescription = null,
                    )
                  }
                },
                visualTransformation =
                  if (passVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("recovery_new_pass_input"),
              )
              OutlinedTextField(
                value = confirmPassword,
                onValueChange = { confirmPassword = it },
                label = { Text(strings.recoveryConfirmPasswordLabel) },
                leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                visualTransformation =
                  if (passVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("recovery_confirm_pass_input"),
              )
            }

            RecoveryStep.SUCCESS -> {
              Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth().testTag("recovery_success_card"),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(14.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                  Text(
                    text = strings.recoverySuccessMsg,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                }
              }
            }
          }

          if (!recoveryState.errorMessage.isNullOrBlank()) {
            Text(
              text = recoveryState.errorMessage,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.error,
            )
          }

          when (recoveryState.step) {
            RecoveryStep.FIND_ACCOUNT -> {
              Button(
                onClick = { onStartRecovery(identifierInput, preferredChannel) },
                enabled = identifierInput.isNotBlank() && !recoveryState.isProcessing,
                modifier =
                  Modifier.fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("recovery_send_code_btn"),
              ) {
                if (recoveryState.isProcessing) {
                  CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                  Text(strings.recoverySendCodeBtn)
                }
              }
            }
            RecoveryStep.VERIFY_CODE -> {
              Button(
                onClick = { onVerifyCode(codeInput) },
                enabled = codeInput.length == 6,
                modifier =
                  Modifier.fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("recovery_verify_btn"),
              ) {
                Text(strings.recoveryVerifyCodeBtn)
              }
            }
            RecoveryStep.NEW_PASSWORD -> {
              Button(
                onClick = { onCompleteReset(newPassword, confirmPassword) },
                enabled =
                  newPassword.isNotBlank() &&
                    confirmPassword.isNotBlank() &&
                    !recoveryState.isProcessing,
                modifier =
                  Modifier.fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("recovery_submit_btn"),
              ) {
                Text(strings.recoveryResetSubmitBtn)
              }
            }
            RecoveryStep.SUCCESS -> {
              Button(
                onClick = onBack,
                modifier =
                  Modifier.fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("recovery_done_btn"),
              ) {
                Text(strings.closePostBtn)
              }
            }
          }
        }
      }
    }
  }
}
