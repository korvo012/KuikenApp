package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.model.QmzhCloudDoc
import com.example.model.QmzhReviewStatus
import com.example.model.QmzhSerialization
import com.example.model.QmzhSubmission
import com.example.ui.AppStrings

@Composable
fun QmzhFoldersProfileTabContent(
  activeUserId: String,
  submissions: List<QmzhSubmission>,
  strings: AppStrings,
  onDeleteSubmission: (QmzhSubmission) -> Unit,
  onRestoreSubmission: (QmzhSubmission) -> Unit = {},
  onOpenLocalPdf: (filePath: String, title: String, subtitle: String) -> Unit,
  isZavuchAdmin: Boolean = false,
  isZavuchAccount: Boolean = false,
  isZavuchUnlocked: Boolean = false,
  hasCloudZavuchAuth: Boolean = false,
  canSyncToCloud: Boolean = false,
  onSyncToCloud: (QmzhSubmission) -> Unit = {},
  onUnlockZavuchPanel: (login: String, password: String) -> Boolean = { _, _ -> false },
  onLockZavuchPanel: () -> Unit = {},
  zavuchCloudDocs: List<QmzhCloudDoc> = emptyList(),
  zavuchError: String? = null,
  onSubmitZavuchReview: (submissionId: String, status: QmzhReviewStatus, comment: String) -> Unit = { _, _, _ -> },
  onDeleteZavuchCloudDoc: (submissionId: String) -> Unit = {},
  onRestoreZavuchCloudDoc: (submissionId: String) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val p = strings.planner
  val canShowZavuchTab = isZavuchAdmin || isZavuchAccount
  var selectedFolderName by rememberSaveable { mutableStateOf<String?>(null) }
  var pendingDelete by remember { mutableStateOf<QmzhSubmission?>(null) }
  // 0 = Active folders, 1 = Zavuch panel (if allowed), 2 = Teacher Trash (Себет)
  var subMode by rememberSaveable(isZavuchAccount) { mutableIntStateOf(if (isZavuchAccount) 1 else 0) }

  val ownSubmissions =
    remember(submissions, activeUserId) {
      if (activeUserId.isBlank()) emptyList()
      else submissions.filter { it.userId == activeUserId && !it.trashed }.distinctBy { it.id }
    }

  val trashedSubmissions =
    remember(submissions, activeUserId) {
      if (activeUserId.isBlank()) emptyList()
      else {
        submissions
          .filter { it.userId == activeUserId && it.trashed }
          .distinctBy { it.id }
          .sortedByDescending { it.trashedAtMillis.takeIf { t -> t > 0L } ?: it.updatedAtMillis }
      }
    }

  val folders =
    remember(ownSubmissions, p.kmzhClassUnspecified) {
      QmzhSerialization.groupByClassFolder(ownSubmissions, p.kmzhClassUnspecified)
    }

  val activeFolderItems =
    remember(folders, selectedFolderName) {
      selectedFolderName?.let { name -> folders.firstOrNull { it.first == name }?.second }
    }

  BackHandler(enabled = selectedFolderName != null && subMode == 0) {
    selectedFolderName = null
  }

  Column(modifier = modifier.fillMaxSize().testTag("profile_qmzh_folders_tab")) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      FilterChip(
        selected = subMode == 0,
        onClick = { subMode = 0 },
        label = { Text("Папкаларым (${ownSubmissions.size})") },
        modifier = Modifier.minimumInteractiveComponentSize().testTag("qmzh_mode_my_folders"),
      )
      FilterChip(
        selected = subMode == 2,
        onClick = { subMode = 2 },
        label = { Text("Себет (${trashedSubmissions.size})") },
        modifier = Modifier.minimumInteractiveComponentSize().testTag("qmzh_mode_trash"),
      )
      if (canShowZavuchTab) {
        FilterChip(
          selected = subMode == 1,
          onClick = { subMode = 1 },
          label = {
            val activeCloudCount = zavuchCloudDocs.count { !it.trashed }
            Text(
              if (isZavuchUnlocked || isZavuchAccount) "Завуч ($activeCloudCount)"
              else "Завуч"
            )
          },
          modifier = Modifier.minimumInteractiveComponentSize().testTag("qmzh_mode_zavuch_panel"),
        )
      }
    }

    if (canShowZavuchTab && subMode == 1) {
      if (!isZavuchUnlocked && !isZavuchAccount) {
        ZavuchLoginGate(
          onUnlock = onUnlockZavuchPanel,
          modifier = Modifier.fillMaxSize(),
        )
      } else {
        ZavuchQmzhPanelContent(
          cloudDocs = zavuchCloudDocs,
          errorMessage = zavuchError,
          hasCloudAuth = hasCloudZavuchAuth,
          strings = strings,
          onSubmitReview = onSubmitZavuchReview,
          onDeleteDoc = onDeleteZavuchCloudDoc,
          onRestoreDoc = onRestoreZavuchCloudDoc,
          onOpenLocalPdf = onOpenLocalPdf,
          onLockPanel = if (isZavuchAccount) null else onLockZavuchPanel,
          modifier = Modifier.fillMaxSize(),
        )
      }
    } else if (subMode == 2) {
      // Trash / Себет view — NO empty trash or permanent delete button.
      Column(
        modifier = Modifier.fillMaxSize().testTag("qmzh_teacher_trash_view"),
      ) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceContainerHigh,
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        ) {
          Text(
            text = "Себеттегі ҚМЖ құжаттары біржола өшірілмейді. Оларды кез келген уақытта қайта қалпына келтіруге болады.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(12.dp),
          )
        }
        if (trashedSubmissions.isEmpty()) {
          Box(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            contentAlignment = Alignment.Center,
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.DeleteOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(44.dp),
              )
              Text(
                text = "Себет бос",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "Себетке салынған ҚМЖ файлдары осында сақталады.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        } else {
          LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
          ) {
            items(trashedSubmissions, key = { it.id }) { item ->
              QmzhTrashedItemCard(
                item = item,
                strings = strings,
                onOpen = { openSavedQmzhDocument(context, item, strings, onOpenLocalPdf) },
                onRestore = { onRestoreSubmission(item) },
              )
            }
          }
        }
      }
    } else if (folders.isEmpty()) {
      Box(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        contentAlignment = Alignment.Center,
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.FolderOpen,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(48.dp),
          )
          Text(
            text = p.qmzhFoldersTitle,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = p.qmzhFoldersEmptyMsg,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    } else if (activeFolderItems == null) {
      Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text(
          text = p.qmzhFoldersTitle,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = p.qmzhFoldersSubtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(12.dp))
        LazyVerticalGrid(
          columns = GridCells.Adaptive(minSize = 152.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          contentPadding = PaddingValues(bottom = 24.dp),
          modifier = Modifier.fillMaxSize(),
        ) {
          items(folders, key = { it.first }) { (className, itemsInClass) ->
            ElevatedCard(
              onClick = { selectedFolderName = className },
              shape = RoundedCornerShape(18.dp),
              colors =
                CardDefaults.elevatedCardColors(
                  containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
              modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("qmzh_folder_${className}"),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.Folder,
                  contentDescription = className,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(36.dp),
                )
                Text(
                  text = className,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                val approvedCount = itemsInClass.count { it.reviewStatus == QmzhReviewStatus.APPROVED }
                Surface(
                  shape = RoundedCornerShape(8.dp),
                  color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                  Text(
                    text = p.qmzhFolderCountBadge(itemsInClass.size),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                  )
                }
                if (approvedCount > 0) {
                  Text(
                    text = "${p.qmzhStatusApproved}: $approvedCount",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
              }
            }
          }
        }
      }
    } else {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = { selectedFolderName = null },
          modifier = Modifier.minimumInteractiveComponentSize().testTag("qmzh_folder_back_btn"),
        ) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.closePostBtn)
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = selectedFolderName.orEmpty(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = p.qmzhFolderCountBadge(activeFolderItems.size),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      HorizontalDivider()
      LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
      ) {
        items(activeFolderItems.distinctBy { it.id }, key = { it.id }) { item ->
          QmzhFolderItemCard(
            item = item,
            strings = strings,
            canSyncToCloud = canSyncToCloud,
            onSyncToCloud = { onSyncToCloud(item) },
            onOpen = { openSavedQmzhDocument(context, item, strings, onOpenLocalPdf) },
            onRequestDelete = { pendingDelete = item },
          )
        }
      }
    }
  }

  pendingDelete?.let { target ->
    AlertDialog(
      onDismissRequest = { pendingDelete = null },
      title = { Text(p.qmzhDeleteConfirmTitle) },
      text = { Text(p.qmzhDeleteConfirmMsg(target.topic.ifBlank { target.fileName })) },
      confirmButton = {
        TextButton(
          onClick = {
            onDeleteSubmission(target)
            pendingDelete = null
          },
          modifier = Modifier.minimumInteractiveComponentSize().testTag("qmzh_confirm_delete_btn"),
        ) {
          Text(p.qmzhDeleteBtn, color = MaterialTheme.colorScheme.error)
        }
      },
      dismissButton = {
        TextButton(
          onClick = { pendingDelete = null },
          modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
          Text(strings.closePostBtn)
        }
      },
    )
  }
}

@Composable
private fun QmzhTrashedItemCard(
  item: QmzhSubmission,
  strings: AppStrings,
  onOpen: () -> Unit,
  onRestore: () -> Unit,
) {
  val p = strings.planner
  ElevatedCard(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    modifier = Modifier.fillMaxWidth().testTag("qmzh_trashed_card_${item.id}"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
          Text(
            text =
              when (item.trashedBy) {
                "zavuch" -> "Себетте (завуч салды)"
                else -> "Себетте"
              },
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
        Text(
          text = item.fileExtension.uppercase(),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Text(
        text = item.topic.ifBlank { item.fileName },
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text =
          listOf(
              item.className.ifBlank { p.kmzhClassUnspecified },
              item.dateIso,
              item.subject,
            )
            .filter { it.isNotBlank() }
            .joinToString(" • "),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = onOpen,
          modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
          Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("PDF")
        }
        Button(
          onClick = onRestore,
          modifier =
            Modifier.weight(1f)
              .minimumInteractiveComponentSize()
              .testTag("qmzh_restore_btn_${item.id}"),
        ) {
          Icon(Icons.Filled.RestoreFromTrash, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Қалпына келтіру")
        }
      }
    }
  }
}

@Composable
private fun QmzhFolderItemCard(
  item: QmzhSubmission,
  strings: AppStrings,
  canSyncToCloud: Boolean,
  onSyncToCloud: () -> Unit,
  onOpen: () -> Unit,
  onRequestDelete: () -> Unit,
) {
  val p = strings.planner
  val statusLabel =
    when (item.reviewStatus) {
      QmzhReviewStatus.APPROVED -> "Тексерілді ✓"
      QmzhReviewStatus.NEEDS_REVISION -> p.qmzhStatusNeedsRevision
      QmzhReviewStatus.PENDING -> p.qmzhStatusPending
    }
  val statusContainer =
    when (item.reviewStatus) {
      QmzhReviewStatus.APPROVED -> MaterialTheme.colorScheme.primaryContainer
      QmzhReviewStatus.NEEDS_REVISION -> MaterialTheme.colorScheme.errorContainer
      QmzhReviewStatus.PENDING -> MaterialTheme.colorScheme.surfaceVariant
    }

  ElevatedCard(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Surface(shape = RoundedCornerShape(8.dp), color = statusContainer) {
          Text(
            text = statusLabel,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
          if (item.aiVerified) {
            Icon(
              Icons.Filled.CheckCircle,
              contentDescription = p.qmzhAiVerifiedBadge,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(16.dp),
            )
          }
          if (item.syncedToCloud) {
            Icon(
              Icons.Filled.CloudDone,
              contentDescription = p.qmzhCloudSyncedBadge,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(16.dp),
            )
          }
          Text(
            text = item.fileExtension.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Text(
        text = item.topic.ifBlank { item.fileName },
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = listOf(item.teacherName, item.dateIso, item.subject).filter { it.isNotBlank() }.joinToString(" • "),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (item.learningObjective.isNotBlank()) {
        Text(
          text = "${p.qmzhFieldLearningObjective}: ${item.learningObjective}",
          style = MaterialTheme.typography.bodySmall,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
      if (item.lessonObjective.isNotBlank()) {
        Text(
          text = "${p.qmzhFieldLessonObjective}: ${item.lessonObjective}",
          style = MaterialTheme.typography.bodySmall,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
      if (item.zavuchComment.isNotBlank()) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.surfaceContainerHighest,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = "${p.qmzhZavuchCommentLabel} ${item.zavuchComment}",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(8.dp),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = onOpen,
          modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
        ) {
          Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(p.qmzhOpenFileBtn)
        }
        if (!item.syncedToCloud && canSyncToCloud) {
          OutlinedButton(
            onClick = onSyncToCloud,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("qmzh_sync_cloud_btn_${item.id}"),
          ) {
            Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Бұлтқа жіберу")
          }
        }
        IconButton(
          onClick = onRequestDelete,
          modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
          Icon(
            Icons.Filled.DeleteOutline,
            contentDescription = p.qmzhDeleteBtn,
            tint = MaterialTheme.colorScheme.error,
          )
        }
      }
    }
  }
}
