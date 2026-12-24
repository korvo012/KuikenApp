package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.model.QmzhAiCheckResult
import com.example.model.QmzhFieldCheck
import com.example.model.QmzhReviewStatus
import com.example.model.QmzhSubmission
import com.example.model.QmzhVerifyUiState
import com.example.ui.AppStrings
import java.io.File

import android.Manifest
import android.os.Build
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Schedule
import com.example.data.QmzhScheduleSlot
import com.example.data.QmzhScheduleWindowHelper
import com.example.data.QmzhWindowStatus
import com.example.notifications.QmzhReviewNotifier

internal fun openSavedQmzhDocument(
  context: Context,
  submission: QmzhSubmission,
  strings: AppStrings,
  onOpenLocalPdf: (filePath: String, title: String, subtitle: String) -> Unit,
) {
  val subtitle = listOf(submission.className, submission.dateIso).filter { it.isNotBlank() }.joinToString(" • ")
  val pdfCandidate = submission.pdfFilePath.takeIf { it.isNotBlank() }?.let { File(it) }
  if (pdfCandidate != null && pdfCandidate.exists()) {
    onOpenLocalPdf(
      pdfCandidate.absolutePath,
      submission.topic.ifBlank { submission.fileName },
      subtitle,
    )
    return
  }
  val file = File(submission.internalFilePath)
  if (!file.exists()) {
    Toast.makeText(context, "Файл табылмады.", Toast.LENGTH_SHORT).show()
    return
  }
  if (submission.fileExtension.equals("pdf", ignoreCase = true)) {
    onOpenLocalPdf(
      submission.internalFilePath,
      submission.topic.ifBlank { submission.fileName },
      subtitle,
    )
    return
  }
  runCatching {
    val uri =
      FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file,
      )
    val intent =
      Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, submission.mimeType.ifBlank { "application/octet-stream" })
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
    context.startActivity(Intent.createChooser(intent, strings.planner.qmzhOpenFileBtn))
  }.onFailure {
    Toast.makeText(context, strings.noAppError, Toast.LENGTH_SHORT).show()
  }
}

@Composable
fun QmzhSubmitScreen(
  isTeacherAllowed: Boolean,
  isRegisteredUser: Boolean,
  ownerName: String,
  activeUserId: String,
  availableClasses: List<String>,
  scheduleSlots: List<QmzhScheduleSlot> = emptyList(),
  hasLinkedTeacherSchedule: Boolean = false,
  canSyncToCloud: Boolean = true,
  submissions: List<QmzhSubmission>,
  verifyState: QmzhVerifyUiState,
  strings: AppStrings,
  onUploadDocument: (sourceUri: Uri, overrideClassName: String, targetDateIso: String, targetSubject: String) -> Unit,
  onClearVerifyState: () -> Unit,
  onOpenProfileAuthOrAccount: () -> Unit,
  onOpenProfileFolders: () -> Unit,
  onOpenPersonalSchedule: () -> Unit = onOpenProfileAuthOrAccount,
  onOpenLocalPdf: (filePath: String, title: String, subtitle: String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val p = strings.planner
  var selectedClassOverride by rememberSaveable { mutableStateOf("") }
  var pendingSlotDateIso by rememberSaveable { mutableStateOf("") }
  var pendingSlotClass by rememberSaveable { mutableStateOf("") }
  var pendingSlotSubject by rememberSaveable { mutableStateOf("") }

  val notificationPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { /* handled gracefully */ }

  val ownSubmissions =
    remember(submissions, activeUserId) {
      if (activeUserId.isBlank()) emptyList()
      else {
        submissions
          .filter { it.userId == activeUserId && !it.trashed }
          .distinctBy { it.id }
          .sortedByDescending { it.updatedAtMillis }
      }
    }

  val trashedCount =
    remember(submissions, activeUserId) {
      if (activeUserId.isBlank()) 0
      else submissions.count { it.userId == activeUserId && it.trashed }
    }

  val uniqueClasses =
    remember(availableClasses) {
      availableClasses.filter { it.isNotBlank() }.distinct()
    }

  val uniqueScheduleSlots =
    remember(scheduleSlots) {
      scheduleSlots.distinctBy { it.slotKey }
    }

  val documentPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        val cls = pendingSlotClass.ifBlank { selectedClassOverride }
        onUploadDocument(uri, cls, pendingSlotDateIso, pendingSlotSubject)
        pendingSlotClass = ""
        pendingSlotDateIso = ""
        pendingSlotSubject = ""
      }
    }

  fun launchDocumentPickerSafely(dateIso: String, className: String, subject: String) {
    if (isTeacherAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      if (!QmzhReviewNotifier.hasNotificationPermission(context)) {
        runCatching { notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
      }
    }
    pendingSlotDateIso = dateIso
    pendingSlotClass = className
    pendingSlotSubject = subject
    runCatching {
      documentPickerLauncher.launch(
        arrayOf(
          "application/pdf",
          "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
          "application/msword",
        )
      )
    }.onFailure {
      Toast.makeText(context, strings.noAppError, Toast.LENGTH_SHORT).show()
    }
  }

  val hasOpenScheduleSlot = uniqueScheduleSlots.any { it.canUploadNow }

  Box(modifier = modifier.fillMaxSize().testTag("qmzh_submit_screen")) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 600.dp).align(Alignment.TopCenter),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Hero header
      item(key = "qmzh_header") {
        ElevatedCard(
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(52.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Filled.Assignment,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onPrimary,
                  modifier = Modifier.size(28.dp),
                )
              }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = p.qmzhTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
              Text(
                text = p.qmzhSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
              )
            }
          }
        }
      }

      if (!isTeacherAllowed) {
        item(key = "qmzh_teacher_lock") {
          ElevatedCard(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
            modifier = Modifier.fillMaxWidth().testTag("qmzh_teacher_only_card"),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(20.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = p.qmzhTeacherOnlyTitle,
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(40.dp),
              )
              Text(
                text = p.qmzhTeacherOnlyTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onErrorContainer,
              )
              Text(
                text = p.qmzhTeacherOnlyMsg,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.9f),
              )
              Spacer(modifier = Modifier.height(4.dp))
              Button(
                onClick = onOpenProfileAuthOrAccount,
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("qmzh_open_profile_btn"),
              ) {
                Text(p.qmzhOpenProfileBtn)
              }
            }
          }
        }
      } else {
        // Schedule-linked ҚМЖ submission windows (previous day 19:00 → 5 min before lesson)
        item(key = "qmzh_schedule_header") {
          ElevatedCard(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.Schedule,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSecondaryContainer,
                  modifier = Modifier.size(20.dp),
                )
                Text(
                  text = "Сабақ кестесі бойынша ҚМЖ",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
              }
              Text(
                text = "Ертеңгі сабақтың ҚМЖ-сын бүгін 19:00-ден бастап, сабақ басталуына 5 минут қалғанға дейін салуға болады.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.88f),
              )
            }
          }
        }

        if (!hasLinkedTeacherSchedule && uniqueScheduleSlots.isEmpty()) {
          item(key = "qmzh_schedule_link_hint") {
            ElevatedCard(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = "Жеке сабақ кестеңіз таңдалмаған. Күндегі сабақтар бойынша ҚМЖ уақытын көру үшін профильде өз аты-жөніңізді таңдаңыз.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                  onClick = onOpenPersonalSchedule,
                  modifier = Modifier.minimumInteractiveComponentSize().testTag("qmzh_link_schedule_btn"),
                ) {
                  Text("Сабақ кестесін таңдау")
                }
              }
            }
          }
        } else if (uniqueScheduleSlots.isNotEmpty()) {
          items(uniqueScheduleSlots, key = { it.slotKey }) { slot ->
            QmzhScheduleSlotCard(
              slot = slot,
              isVerifying = verifyState is QmzhVerifyUiState.Verifying,
              onUploadForSlot = {
                launchDocumentPickerSafely(
                  dateIso = slot.dateIso,
                  className = slot.className,
                  subject = slot.subject,
                )
              },
              onOpenSubmitted = { sub ->
                openSavedQmzhDocument(context, sub, strings, onOpenLocalPdf)
              },
            )
          }
        }

        // Teacher upload panel
        item(key = "qmzh_upload_card") {
          ElevatedCard(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              if (ownerName.isNotBlank()) {
                Text(
                  text = ownerName,
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
              Text(
                text = p.qmzhChecklistTitle,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
              )
              Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                RequiredFieldBullet(p.qmzhFieldTeacherName)
                RequiredFieldBullet(p.qmzhFieldDate)
                RequiredFieldBullet(p.qmzhFieldTopic)
                RequiredFieldBullet(p.qmzhFieldLearningObjective)
                RequiredFieldBullet(p.qmzhFieldLessonObjective)
              }

              if (uniqueClasses.isNotEmpty()) {
                HorizontalDivider()
                Text(
                  text = p.kmzhLinkClassLabel,
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  item(key = "auto_class") {
                    FilterChip(
                      selected = selectedClassOverride.isBlank(),
                      onClick = { selectedClassOverride = "" },
                      label = { Text("Авто (ЖИ)") },
                      modifier = Modifier.minimumInteractiveComponentSize().testTag("qmzh_class_auto_chip"),
                    )
                  }
                  items(uniqueClasses, key = { it }) { cls ->
                    FilterChip(
                      selected = selectedClassOverride == cls,
                      onClick = { selectedClassOverride = cls },
                      label = { Text(cls) },
                      modifier = Modifier.minimumInteractiveComponentSize(),
                    )
                  }
                }
              }

              val isVerifying = verifyState is QmzhVerifyUiState.Verifying
              val canUseFreeUpload = !hasLinkedTeacherSchedule || uniqueScheduleSlots.isEmpty() || hasOpenScheduleSlot
              Button(
                onClick = {
                  launchDocumentPickerSafely(dateIso = "", className = "", subject = "")
                },
                enabled = !isVerifying && canUseFreeUpload,
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("qmzh_upload_file_btn"),
              ) {
                Icon(Icons.Filled.UploadFile, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (canUseFreeUpload) p.qmzhUploadBtn else "ҚМЖ салу уақыты жабық (19:00-де ашылады)")
              }
              Text(
                text = "PDF, .docx, .doc (завучқа автоматты түрде PDF форматта көрсетіледі)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = p.qmzhZavuchWebNote,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        // Verification status card
        when (verifyState) {
          QmzhVerifyUiState.Idle -> Unit
          is QmzhVerifyUiState.Verifying -> {
            item(key = "qmzh_state_verifying") {
              ElevatedCard(
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth().testTag("qmzh_verifying_card"),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(18.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                  CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
                  Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                      text = verifyState.stageHint.ifBlank { p.qmzhCheckingTitle },
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                      text = verifyState.fileName,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
              }
            }
          }
          is QmzhVerifyUiState.Rejected -> {
            item(key = "qmzh_state_rejected") {
              QmzhRejectedCard(
                fileName = verifyState.fileName,
                result = verifyState.result,
                strings = strings,
                onDismiss = onClearVerifyState,
              )
            }
          }
          is QmzhVerifyUiState.Saved -> {
            item(key = "qmzh_state_saved") {
              val folderLabel = verifyState.submission.className.ifBlank { p.kmzhClassUnspecified }
              ElevatedCard(
                shape = RoundedCornerShape(18.dp),
                colors =
                  CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                  ),
                modifier = Modifier.fillMaxWidth().testTag("qmzh_saved_card"),
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(16.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                      Icons.Filled.CheckCircle,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                      text = p.qmzhSavedTitle,
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                  }
                  Text(
                    text = p.qmzhSavedMsg(folderLabel),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                  )
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                      imageVector = if (verifyState.syncedToCloud) Icons.Filled.CloudDone else Icons.Filled.Description,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp),
                      tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                      text =
                        verifyState.cloudNote.ifBlank {
                          if (verifyState.syncedToCloud) p.qmzhCloudSyncedBadge else p.qmzhLocalOnlyBadge
                        },
                      style = MaterialTheme.typography.labelMedium,
                      color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                  }
                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                      onClick = onOpenProfileFolders,
                      modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("qmzh_open_folders_btn"),
                    ) {
                      Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                      Spacer(modifier = Modifier.width(6.dp))
                      Text(p.qmzhOpenFoldersBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                  }
                }
              }
            }
          }
          is QmzhVerifyUiState.Error -> {
            item(key = "qmzh_state_error") {
              ElevatedCard(
                shape = RoundedCornerShape(18.dp),
                colors =
                  CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                  ),
                modifier = Modifier.fillMaxWidth().testTag("qmzh_error_card"),
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(16.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                      Icons.Filled.ErrorOutline,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.error,
                    )
                    Text(
                      text = verifyState.message,
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                  }
                  OutlinedButton(
                    onClick = onClearVerifyState,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                  ) {
                    Text(strings.closePostBtn)
                  }
                }
              }
            }
          }
        }

        // Shortcut to profile folders + recent uploads
        if (isRegisteredUser) {
          item(key = "qmzh_folders_shortcut") {
            OutlinedButton(
              onClick = onOpenProfileFolders,
              modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("qmzh_shortcut_folders_btn"),
            ) {
              Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                if (trashedCount > 0) "${p.qmzhFoldersTitle} (${ownSubmissions.size}) • Себет: $trashedCount"
                else "${p.qmzhFoldersTitle} (${ownSubmissions.size})"
              )
            }
          }
        }

        if (ownSubmissions.isNotEmpty()) {
          item(key = "qmzh_recent_header") {
            Text(
              text = p.qmzhRecentTitle,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier.padding(top = 4.dp),
            )
          }
          items(ownSubmissions.take(5), key = { it.id }) { item ->
            QmzhSubmissionPreviewRow(
              item = item,
              strings = strings,
              onOpen = { openSavedQmzhDocument(context, item, strings, onOpenLocalPdf) },
            )
          }
        }
      }

      item(key = "qmzh_bottom_space") { Spacer(modifier = Modifier.height(16.dp)) }
    }
  }
}

@Composable
private fun RequiredFieldBullet(label: String) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Icon(
      imageVector = Icons.Filled.CheckCircle,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.primary,
      modifier = Modifier.size(16.dp),
    )
    Text(text = label, style = MaterialTheme.typography.bodySmall)
  }
}

@Composable
private fun QmzhRejectedCard(
  fileName: String,
  result: QmzhAiCheckResult,
  strings: AppStrings,
  onDismiss: () -> Unit,
) {
  val p = strings.planner
  val labels =
    listOf(
      p.qmzhFieldTeacherName to result.teacherNameCheck,
      p.qmzhFieldDate to result.dateCheck,
      p.qmzhFieldTopic to result.topicCheck,
      p.qmzhFieldLearningObjective to result.learningObjectiveCheck,
      p.qmzhFieldLessonObjective to result.lessonObjectiveCheck,
    )
  ElevatedCard(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
    modifier = Modifier.fillMaxWidth().testTag("qmzh_rejected_card"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Filled.Cancel, contentDescription = null, tint = MaterialTheme.colorScheme.error)
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = p.qmzhRejectedTitle,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onErrorContainer,
          )
          Text(
            text = fileName,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      if (result.summaryError.isNotBlank()) {
        Text(
          text = result.summaryError,
          style = MaterialTheme.typography.bodySmall,
          fontWeight = FontWeight.Medium,
          color = MaterialTheme.colorScheme.error,
        )
      }
      Text(
        text = p.qmzhRejectedMsg,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onErrorContainer,
      )
      labels.forEach { (fieldLabel, check) ->
        QmzhCheckResultRow(fieldLabel = fieldLabel, check = check)
      }
      OutlinedButton(
        onClick = onDismiss,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("qmzh_dismiss_rejected_btn"),
      ) {
        Text(strings.closePostBtn)
      }
    }
  }
}

@Composable
private fun QmzhCheckResultRow(fieldLabel: String, check: QmzhFieldCheck) {
  val ok = check.valid && check.extractedValue.isNotBlank()
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surface,
    border =
      BorderStroke(
        width = 1.dp,
        color = if (ok) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f) else MaterialTheme.colorScheme.error.copy(alpha = 0.6f),
      ),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(10.dp),
      verticalAlignment = Alignment.Top,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = if (ok) Icons.Filled.CheckCircle else Icons.Filled.Cancel,
        contentDescription = null,
        tint = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
        modifier = Modifier.size(18.dp).padding(top = 1.dp),
      )
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = fieldLabel,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
        )
        Text(
          text = if (ok) check.extractedValue else check.errorMessage.ifBlank { "Толтырылмаған" },
          style = MaterialTheme.typography.bodySmall,
          color = if (ok) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
          maxLines = 3,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun QmzhScheduleSlotCard(
  slot: QmzhScheduleSlot,
  isVerifying: Boolean,
  onUploadForSlot: () -> Unit,
  onOpenSubmitted: (QmzhSubmission) -> Unit,
) {
  val existing = slot.existingSubmission
  val badgeColor =
    when (slot.windowStatus) {
      QmzhWindowStatus.OPEN -> MaterialTheme.colorScheme.primaryContainer
      QmzhWindowStatus.UPCOMING -> MaterialTheme.colorScheme.tertiaryContainer
      QmzhWindowStatus.CLOSED -> MaterialTheme.colorScheme.surfaceVariant
      QmzhWindowStatus.SUBMITTED ->
        if (existing?.reviewStatus == QmzhReviewStatus.APPROVED) MaterialTheme.colorScheme.primaryContainer
        else if (existing?.reviewStatus == QmzhReviewStatus.NEEDS_REVISION) MaterialTheme.colorScheme.errorContainer
        else MaterialTheme.colorScheme.secondaryContainer
    }
  val badgeText =
    when (slot.windowStatus) {
      QmzhWindowStatus.OPEN ->
        if (existing?.reviewStatus == QmzhReviewStatus.NEEDS_REVISION) "Қайта жүктеу"
        else "Ашық"
      QmzhWindowStatus.UPCOMING -> "Күтілуде"
      QmzhWindowStatus.CLOSED -> "Жабылды"
      QmzhWindowStatus.SUBMITTED ->
        when (existing?.reviewStatus) {
          QmzhReviewStatus.APPROVED -> "Тексерілді ✓"
          QmzhReviewStatus.NEEDS_REVISION -> "Ескерту бар"
          else -> "Тексеруде"
        }
    }

  ElevatedCard(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    modifier = Modifier.fillMaxWidth().testTag("qmzh_slot_${slot.slotKey}"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "${slot.dayLabel} • ${slot.lessonNumber}-сабақ (${slot.timeRange})",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Surface(shape = RoundedCornerShape(8.dp), color = badgeColor) {
          Text(
            text = badgeText,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          )
        }
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = listOf(slot.className, slot.subject).filter { it.isNotBlank() }.joinToString(" • "),
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.weight(1f),
        )
        if (existing?.reviewStatus == QmzhReviewStatus.APPROVED) {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
          ) {
            Text(
              text = "Тексерілді ✓",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }
        } else if (existing?.reviewStatus == QmzhReviewStatus.NEEDS_REVISION) {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.errorContainer,
          ) {
            Text(
              text = "Ескерту бар",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }
        }
      }
      Text(
        text = QmzhScheduleWindowHelper.formatWindowHint(slot),
        style = MaterialTheme.typography.bodySmall,
        color =
          if (slot.canUploadNow) MaterialTheme.colorScheme.primary
          else MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (existing?.zavuchComment?.isNotBlank() == true) {
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = MaterialTheme.colorScheme.surfaceContainerHighest,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = "Завуч пікірі: ${existing.zavuchComment}",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(8.dp),
          )
        }
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (slot.canUploadNow) {
          Button(
            onClick = onUploadForSlot,
            enabled = !isVerifying,
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
          ) {
            Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              if (existing?.reviewStatus == QmzhReviewStatus.NEEDS_REVISION) "Қайта салу"
              else "ҚМЖ салу"
            )
          }
        }
        if (existing != null) {
          OutlinedButton(
            onClick = { onOpenSubmitted(existing) },
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("PDF")
          }
        }
      }
    }
  }
}

@Composable
private fun QmzhSubmissionPreviewRow(
  item: QmzhSubmission,
  strings: AppStrings,
  onOpen: () -> Unit,
) {
  val p = strings.planner
  val statusText =
    when (item.reviewStatus) {
      QmzhReviewStatus.APPROVED -> "Тексерілді ✓"
      QmzhReviewStatus.NEEDS_REVISION -> p.qmzhStatusNeedsRevision
      QmzhReviewStatus.PENDING -> p.qmzhStatusPending
    }
  Surface(
    onClick = onOpen,
    shape = RoundedCornerShape(16.dp),
    tonalElevation = 1.dp,
    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          imageVector =
            if (item.pdfFilePath.isNotBlank() || item.fileExtension.equals("pdf", ignoreCase = true)) {
              Icons.Filled.PictureAsPdf
            } else {
              Icons.AutoMirrored.Filled.InsertDriveFile
            },
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = item.topic.ifBlank { item.fileName },
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text =
              listOf(
                item.className.ifBlank { p.kmzhClassUnspecified },
                item.dateIso,
                "PDF",
              ).filter { it.isNotBlank() }.joinToString(" • "),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Surface(
          shape = RoundedCornerShape(10.dp),
          color =
            when (item.reviewStatus) {
              QmzhReviewStatus.APPROVED -> MaterialTheme.colorScheme.primaryContainer
              QmzhReviewStatus.NEEDS_REVISION -> MaterialTheme.colorScheme.errorContainer
              QmzhReviewStatus.PENDING -> MaterialTheme.colorScheme.surfaceVariant
            },
        ) {
          Text(
            text = statusText,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }
      if (item.zavuchComment.isNotBlank()) {
        Text(
          text = "Завуч пікірі: ${item.zavuchComment}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}
