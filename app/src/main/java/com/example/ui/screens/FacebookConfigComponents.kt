package com.example.ui.screens

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.SchoolRepository
import com.example.ui.AppStrings
import com.example.ui.IntentHelpers
import com.example.ui.MainUiState
import com.example.ui.NewsUiState

private const val GRAPH_API_EXPLORER_URL = "https://developers.facebook.com/tools/explorer/"

private fun readClipboardText(context: Context): String {
  return runCatching {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    val clip = clipboard?.primaryClip
    if (clip != null && clip.itemCount > 0) {
      clip.getItemAt(0).coerceToText(context)?.toString()?.trim().orEmpty()
    } else {
      ""
    }
  }.getOrDefault("")
}

@Composable
fun FacebookAutoConfigSection(
  uiState: MainUiState,
  strings: AppStrings,
  onSaveConfig: (pageIdInput: String, tokenInput: String) -> Unit,
  onResetConfig: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var pageInput by remember(uiState.facebookPageId) { mutableStateOf(uiState.facebookPageId) }
  var tokenInput by remember(uiState.adminFacebookToken) { mutableStateOf(uiState.adminFacebookToken) }
  var tokenVisible by remember { mutableStateOf(false) }

  val newsState = uiState.newsState
  val isRefreshing =
    newsState is NewsUiState.Loading || (newsState as? NewsUiState.Success)?.isRefreshing == true
  val isFacebookLive = (newsState as? NewsUiState.Success)?.isFacebookLive == true
  val livePostsCount = (newsState as? NewsUiState.Success)?.items?.size ?: 0
  val liveSourceName =
    (newsState as? NewsUiState.Success)?.sourceName?.takeIf { it.isNotBlank() } ?: "Facebook"
  val graphDiag =
    (newsState as? NewsUiState.Success)?.diagnostics?.firstOrNull {
      it.startsWith("GraphAPI", ignoreCase = true) ||
        it.startsWith("FB ", ignoreCase = true)
    }

  val parsedSlugPreview =
    remember(pageInput) {
      SchoolRepository.extractFacebookPageSlug(pageInput).ifBlank { pageInput.trim() }
    }

  Column(
    modifier = modifier.fillMaxWidth().testTag("fb_auto_config_section"),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = Icons.Filled.Public,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(20.dp),
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = strings.fbAutoConfigTitle,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
        )
        Text(
          text = strings.fbAutoConfigSubtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    // Live connection status indicator
    Surface(
      color =
        when {
          isFacebookLive -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
          isRefreshing -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
          else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
        },
      shape = MaterialTheme.shapes.medium,
      modifier = Modifier.fillMaxWidth().testTag("fb_config_status_pill"),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        when {
          isRefreshing ->
            CircularProgressIndicator(
              modifier = Modifier.size(16.dp),
              strokeWidth = 2.dp,
            )
          isFacebookLive ->
            Icon(
              imageVector = Icons.Filled.CheckCircle,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
          else ->
            Icon(
              imageVector = Icons.Filled.Info,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(18.dp),
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text =
              when {
                isRefreshing -> "${strings.refresh}..."
                isFacebookLive -> strings.fbStatusConnected(liveSourceName, livePostsCount)
                !graphDiag.isNullOrBlank() -> graphDiag
                else -> strings.fbStatusDisconnected
              },
            style = MaterialTheme.typography.labelMedium,
            color =
              if (isFacebookLive) MaterialTheme.colorScheme.onPrimaryContainer
              else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
          if (!isRefreshing && isFacebookLive && !graphDiag.isNullOrBlank() && liveSourceName != "Facebook Graph API") {
            Text(
              text = graphDiag,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }

    OutlinedButton(
      onClick = {
        IntentHelpers.openUrlExternal(
          context = context,
          url = GRAPH_API_EXPLORER_URL,
          errorMsg = strings.noAppError,
        )
      },
      modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("fb_open_explorer_btn"),
    ) {
      Icon(
        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
        contentDescription = null,
        modifier = Modifier.size(18.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(text = strings.fbOpenExplorerBtn)
    }

    OutlinedTextField(
      value = pageInput,
      onValueChange = { pageInput = it },
      label = { Text(text = strings.fbPageIdLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
      supportingText =
        if (parsedSlugPreview.isNotBlank() && parsedSlugPreview != pageInput.trim()) {
          { Text(text = "ID: $parsedSlugPreview") }
        } else {
          null
        },
      trailingIcon = {
        Row(verticalAlignment = Alignment.CenterVertically) {
          if (pageInput.isNotBlank()) {
            IconButton(
              onClick = { pageInput = "" },
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(Icons.Filled.Close, contentDescription = strings.cancelAction)
            }
          }
          IconButton(
            onClick = {
              val pasted = readClipboardText(context)
              if (pasted.isNotBlank()) pageInput = pasted
            },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("fb_paste_page_btn"),
          ) {
            Icon(Icons.Filled.ContentPaste, contentDescription = strings.fbPasteBtn)
          }
        }
      },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("fb_config_page_input"),
    )

    OutlinedTextField(
      value = tokenInput,
      onValueChange = { tokenInput = it },
      label = { Text(text = strings.fbTokenLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
      placeholder = {
        Text(
          text =
            if (uiState.hasSecretsFacebookToken && tokenInput.isBlank()) strings.fbTokenSecretsActive
            else strings.fbTokenPlaceholder,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      },
      supportingText =
        if (uiState.hasSecretsFacebookToken && tokenInput.isBlank()) {
          { Text(text = strings.fbTokenSecretsActive, color = MaterialTheme.colorScheme.primary) }
        } else {
          null
        },
      visualTransformation =
        if (tokenVisible) VisualTransformation.None else PasswordVisualTransformation(),
      trailingIcon = {
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = { tokenVisible = !tokenVisible },
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Icon(
              imageVector =
                if (tokenVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
              contentDescription = null,
            )
          }
          IconButton(
            onClick = {
              val pasted = readClipboardText(context)
              if (pasted.isNotBlank()) tokenInput = pasted
            },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("fb_paste_token_btn"),
          ) {
            Icon(Icons.Filled.ContentPaste, contentDescription = strings.fbPasteBtn)
          }
        }
      },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("fb_config_token_input"),
    )

    Button(
      onClick = { onSaveConfig(pageInput.trim(), tokenInput.trim()) },
      enabled = (pageInput.isNotBlank() || tokenInput.isNotBlank()) && !isRefreshing,
      modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("fb_config_save_btn"),
    ) {
      if (isRefreshing) {
        CircularProgressIndicator(
          modifier = Modifier.size(16.dp),
          strokeWidth = 2.dp,
          color = MaterialTheme.colorScheme.onPrimary,
        )
      } else {
        Icon(
          imageVector = Icons.Filled.Sync,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
      }
      Spacer(modifier = Modifier.width(6.dp))
      Text(text = strings.fbSaveAndSyncBtn)
    }

    if (uiState.hasCustomFacebookConfig) {
      TextButton(
        onClick = onResetConfig,
        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("fb_config_reset_btn"),
      ) {
        Icon(
          imageVector = Icons.Filled.Restore,
          contentDescription = null,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = strings.fbResetConfigBtn)
      }
    }
  }
}

@Composable
fun FacebookAutoConfigDialog(
  uiState: MainUiState,
  strings: AppStrings,
  onSaveConfig: (pageIdInput: String, tokenInput: String) -> Unit,
  onResetConfig: () -> Unit,
  onDismiss: () -> Unit,
) {
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier =
        Modifier.widthIn(max = 560.dp)
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 20.dp),
      shape = MaterialTheme.shapes.extraLarge,
      tonalElevation = 6.dp,
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        FacebookAutoConfigSection(
          uiState = uiState,
          strings = strings,
          onSaveConfig = onSaveConfig,
          onResetConfig = onResetConfig,
        )
        HorizontalDivider()
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
        ) {
          TextButton(
            onClick = onDismiss,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("fb_config_close_btn"),
          ) {
            Text(text = strings.closePostBtn)
          }
        }
      }
    }
  }
}
