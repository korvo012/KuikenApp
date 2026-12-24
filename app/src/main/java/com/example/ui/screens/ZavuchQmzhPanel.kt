package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import android.widget.Toast
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.example.data.QmzhPdfExporter
import com.example.data.UserPrefsRepository
import com.example.model.QmzhCloudDoc
import com.example.model.QmzhReviewStatus
import com.example.ui.AppStrings
import kotlinx.coroutines.launch

@Composable
fun ZavuchLoginGate(
  onUnlock: (login: String, password: String) -> Boolean,
  modifier: Modifier = Modifier,
) {
  var loginInput by rememberSaveable { mutableStateOf(UserPrefsRepository.ZAVUCH_LOGIN) }
  var passwordInput by rememberSaveable { mutableStateOf("") }
  var passwordVisible by rememberSaveable { mutableStateOf(false) }
  var errorText by rememberSaveable { mutableStateOf<String?>(null) }

  Box(
    modifier = modifier.fillMaxSize().padding(20.dp).testTag("zavuch_login_gate"),
    contentAlignment = Alignment.Center,
  ) {
    ElevatedCard(
      shape = RoundedCornerShape(22.dp),
      colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Icon(
          imageVector = Icons.Filled.Lock,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(40.dp),
        )
        Text(
          text = "Завуч панеліне кіру",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "ҚМЖ тексеру панелін ашу үшін бөлек логин мен құпия сөзді енгізіңіз.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = loginInput,
          onValueChange = {
            loginInput = it
            errorText = null
          },
          label = { Text("Логин") },
          placeholder = { Text(UserPrefsRepository.ZAVUCH_LOGIN) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("zavuch_gate_login_input"),
        )
        OutlinedTextField(
          value = passwordInput,
          onValueChange = {
            passwordInput = it
            errorText = null
          },
          label = { Text("Құпия сөз") },
          singleLine = true,
          visualTransformation =
            if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
          trailingIcon = {
            IconButton(
              onClick = { passwordVisible = !passwordVisible },
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(
                imageVector =
                  if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                contentDescription = if (passwordVisible) "Жасыру" else "Көрсету",
              )
            }
          },
          modifier = Modifier.fillMaxWidth().testTag("zavuch_gate_password_input"),
        )
        if (!errorText.isNullOrBlank()) {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = errorText.orEmpty(),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.padding(10.dp),
            )
          }
        }
        Button(
          onClick = {
            val ok = onUnlock(loginInput, passwordInput)
            if (ok) {
              passwordInput = ""
              errorText = null
            } else {
              errorText = "Логин немесе құпия сөз қате."
            }
          },
          enabled = loginInput.isNotBlank() && passwordInput.isNotBlank(),
          modifier =
            Modifier.fillMaxWidth()
              .minimumInteractiveComponentSize()
              .testTag("zavuch_gate_submit_btn"),
        ) {
          Text("Кіру")
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ZavuchQmzhPanelContent(
  cloudDocs: List<QmzhCloudDoc>,
  errorMessage: String?,
  hasCloudAuth: Boolean = true,
  strings: AppStrings,
  onSubmitReview: (submissionId: String, status: QmzhReviewStatus, comment: String) -> Unit,
  onDeleteDoc: (submissionId: String) -> Unit,
  onRestoreDoc: (submissionId: String) -> Unit = {},
  onOpenLocalPdf: (filePath: String, title: String, subtitle: String) -> Unit = { _, _, _ -> },
  onLockPanel: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val p = strings.planner
  var searchQuery by rememberSaveable { mutableStateOf("") }
  var selectedStatusKey by rememberSaveable { mutableStateOf("all") }
  var activeDoc by remember { mutableStateOf<QmzhCloudDoc?>(null) }
  var pendingDeleteDoc by remember { mutableStateOf<QmzhCloudDoc?>(null) }

  val activeDocs = remember(cloudDocs) { cloudDocs.filter { !it.trashed } }
  val trashedDocs = remember(cloudDocs) { cloudDocs.filter { it.trashed } }

  val totalCount = activeDocs.size
  val pendingCount =
    remember(activeDocs) {
      activeDocs.count { QmzhReviewStatus.fromKey(it.reviewStatus) == QmzhReviewStatus.PENDING }
    }
  val approvedCount =
    remember(activeDocs) {
      activeDocs.count { QmzhReviewStatus.fromKey(it.reviewStatus) == QmzhReviewStatus.APPROVED }
    }
  val revisionCount =
    remember(activeDocs) {
      activeDocs.count { QmzhReviewStatus.fromKey(it.reviewStatus) == QmzhReviewStatus.NEEDS_REVISION }
    }
  val trashCount = trashedDocs.size

  val isTrashMode = selectedStatusKey == "trash"
  val filteredDocs =
    remember(activeDocs, trashedDocs, searchQuery, selectedStatusKey) {
      val q = searchQuery.trim().lowercase()
      val source = if (selectedStatusKey == "trash") trashedDocs else activeDocs
      source.filter { doc ->
        val status = QmzhReviewStatus.fromKey(doc.reviewStatus)
        val statusOk =
          selectedStatusKey == "trash" ||
            selectedStatusKey == "all" ||
            status.key == selectedStatusKey
        val searchOk =
          q.isBlank() ||
            listOf(
                doc.teacherName,
                doc.ownerName,
                doc.className,
                doc.subject,
                doc.topic,
                doc.fileName,
              )
              .any { it.lowercase().contains(q) }
        statusOk && searchOk
      }
    }

  Column(
    modifier = modifier.fillMaxSize().testTag("zavuch_qmzh_panel"),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Surface(
      shape = RoundedCornerShape(16.dp),
      color = MaterialTheme.colorScheme.secondaryContainer,
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
          ) {
            Icon(
              imageVector = Icons.Filled.AdminPanelSettings,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text = "Завуч тексеру панелі",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
          }
          if (onLockPanel != null) {
            TextButton(
              onClick = onLockPanel,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("zavuch_lock_panel_btn"),
            ) {
              Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Құлыптау")
            }
          }
        }
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          ZavuchStatBadge("Барлығы: $totalCount")
          ZavuchStatBadge("${p.qmzhStatusPending}: $pendingCount")
          ZavuchStatBadge("${p.qmzhStatusApproved}: $approvedCount")
          ZavuchStatBadge("${p.qmzhStatusNeedsRevision}: $revisionCount")
          ZavuchStatBadge("Себет: $trashCount")
        }
      }
    }

    if (!hasCloudAuth) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
      ) {
        Text(
          text =
            "Барлық мұғалімдер жіберген бұлттық ҚМЖ-ны жүктеп, шешімді сақтау үшін расталған Google аккаунтымен (zhulaeva.arukhan@mangystauedu.kz) қосылыңыз.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onTertiaryContainer,
          modifier = Modifier.padding(10.dp),
        )
      }
    }

    if (!errorMessage.isNullOrBlank()) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
      ) {
        Text(
          text = errorMessage,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onErrorContainer,
          modifier = Modifier.padding(10.dp),
        )
      }
    }

    OutlinedTextField(
      value = searchQuery,
      onValueChange = { searchQuery = it },
      singleLine = true,
      leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
      placeholder = { Text("Мұғалім, сынып, пән, тақырып бойынша іздеу...") },
      modifier =
        Modifier.fillMaxWidth()
          .padding(horizontal = 16.dp)
          .testTag("zavuch_qmzh_search_input"),
    )

    FlowRow(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      val filterOptions =
        listOf(
          "all" to "Барлығы",
          QmzhReviewStatus.PENDING.key to p.qmzhStatusPending,
          QmzhReviewStatus.APPROVED.key to p.qmzhStatusApproved,
          QmzhReviewStatus.NEEDS_REVISION.key to p.qmzhStatusNeedsRevision,
          "trash" to "Себет ($trashCount)",
        )
      filterOptions.forEach { (key, label) ->
        FilterChip(
          selected = selectedStatusKey == key,
          onClick = { selectedStatusKey = key },
          label = { Text(label) },
          modifier = Modifier.minimumInteractiveComponentSize().testTag("zavuch_filter_$key"),
        )
      }
    }

    if (isTrashMode) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
      ) {
        Text(
          text = "Себеттегі ҚМЖ біржола өшірілмейді. Қажет болса кез келген уақытта қалпына келтіруге болады.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(10.dp),
        )
      }
    }

    if (filteredDocs.isEmpty()) {
      Box(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = if (isTrashMode) "Себет бос." else "Тексеруге арналған ҚМЖ табылмады.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    } else {
      LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize(),
      ) {
        items(filteredDocs.distinctBy { it.id }, key = { it.id }) { doc ->
          ZavuchDocCard(
            doc = doc,
            strings = strings,
            onOpenPdfClick = {
              scope.launch {
                val res = QmzhPdfExporter.decodeCloudDocToCachePdf(context, doc)
                res.onSuccess { file ->
                  onOpenLocalPdf(
                    file.absolutePath,
                    doc.topic.ifBlank { doc.pdfFileName.ifBlank { doc.fileName } },
                    listOf(doc.teacherName.ifBlank { doc.ownerName }, doc.className, doc.dateIso)
                      .filter { it.isNotBlank() }
                      .joinToString(" • "),
                  )
                }.onFailure { err ->
                  Toast.makeText(
                    context,
                    err.localizedMessage ?: "PDF ашу мүмкін болмады",
                    Toast.LENGTH_SHORT,
                  ).show()
                }
              }
            },
            onReviewClick = { activeDoc = doc },
            onDeleteClick = { pendingDeleteDoc = doc },
            onRestoreClick = { onRestoreDoc(doc.id) },
          )
        }
      }
    }
  }

  activeDoc?.let { target ->
    ZavuchReviewDialog(
      doc = target,
      strings = strings,
      onOpenPdf = {
        scope.launch {
          val res = QmzhPdfExporter.decodeCloudDocToCachePdf(context, target)
          res.onSuccess { file ->
            onOpenLocalPdf(
              file.absolutePath,
              target.topic.ifBlank { target.pdfFileName.ifBlank { target.fileName } },
              listOf(target.teacherName.ifBlank { target.ownerName }, target.className, target.dateIso)
                .filter { it.isNotBlank() }
                .joinToString(" • "),
            )
          }.onFailure { err ->
            Toast.makeText(
              context,
              err.localizedMessage ?: "PDF ашу мүмкін болмады",
              Toast.LENGTH_SHORT,
            ).show()
          }
        }
      },
      onDismiss = { activeDoc = null },
      onSave = { status, comment ->
        onSubmitReview(target.id, status, comment)
        activeDoc = null
      },
    )
  }

  pendingDeleteDoc?.let { target ->
    AlertDialog(
      onDismissRequest = { pendingDeleteDoc = null },
      title = { Text(p.qmzhDeleteConfirmTitle) },
      text = { Text(p.qmzhDeleteConfirmMsg(target.topic.ifBlank { target.fileName })) },
      confirmButton = {
        TextButton(
          onClick = {
            onDeleteDoc(target.id)
            pendingDeleteDoc = null
          },
          modifier = Modifier.minimumInteractiveComponentSize().testTag("zavuch_confirm_delete_btn"),
        ) {
          Text(p.qmzhDeleteBtn, color = MaterialTheme.colorScheme.error)
        }
      },
      dismissButton = {
        TextButton(
          onClick = { pendingDeleteDoc = null },
          modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
          Text(strings.closePostBtn)
        }
      },
    )
  }
}

@Composable
private fun ZavuchStatBadge(text: String) {
  Surface(
    shape = RoundedCornerShape(8.dp),
    color = MaterialTheme.colorScheme.surface,
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.SemiBold,
      color = MaterialTheme.colorScheme.onSurface,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
    )
  }
}

@Composable
private fun ZavuchDocCard(
  doc: QmzhCloudDoc,
  strings: AppStrings,
  onOpenPdfClick: () -> Unit,
  onReviewClick: () -> Unit,
  onDeleteClick: () -> Unit,
  onRestoreClick: () -> Unit,
) {
  val p = strings.planner
  val status = QmzhReviewStatus.fromKey(doc.reviewStatus)
  val statusLabel =
    if (doc.trashed) {
      if (doc.trashedBy == "teacher") "Себетте (мұғалім салды)" else "Себетте"
    } else {
      when (status) {
        QmzhReviewStatus.APPROVED -> "Тексерілді ✓"
        QmzhReviewStatus.NEEDS_REVISION -> p.qmzhStatusNeedsRevision
        QmzhReviewStatus.PENDING -> p.qmzhStatusPending
      }
    }
  val statusBg =
    if (doc.trashed) {
      MaterialTheme.colorScheme.surfaceVariant
    } else {
      when (status) {
        QmzhReviewStatus.APPROVED -> MaterialTheme.colorScheme.primaryContainer
        QmzhReviewStatus.NEEDS_REVISION -> MaterialTheme.colorScheme.errorContainer
        QmzhReviewStatus.PENDING -> MaterialTheme.colorScheme.surfaceVariant
      }
    }

  ElevatedCard(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    modifier = Modifier.fillMaxWidth().testTag("zavuch_doc_card_${doc.id}"),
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
        Surface(shape = RoundedCornerShape(8.dp), color = statusBg) {
          Text(
            text = statusLabel,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (doc.aiVerified) {
            Icon(
              Icons.Filled.CheckCircle,
              contentDescription = p.qmzhAiVerifiedBadge,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(16.dp),
            )
          }
          Text(
            text = doc.fileExtension.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Text(
        text = doc.topic.ifBlank { doc.fileName },
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text =
          listOf(
              doc.teacherName.ifBlank { doc.ownerName },
              doc.className.ifBlank { p.kmzhClassUnspecified },
              doc.subject,
              doc.dateIso,
            )
            .filter { it.isNotBlank() }
            .joinToString(" • "),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (doc.learningObjective.isNotBlank()) {
        Text(
          text = "${p.qmzhFieldLearningObjective}: ${doc.learningObjective}",
          style = MaterialTheme.typography.bodySmall,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
      if (doc.lessonObjective.isNotBlank()) {
        Text(
          text = "${p.qmzhFieldLessonObjective}: ${doc.lessonObjective}",
          style = MaterialTheme.typography.bodySmall,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
      if (doc.zavuchComment.isNotBlank()) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.surfaceContainerHighest,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = "${p.qmzhZavuchCommentLabel} ${doc.zavuchComment}",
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
          onClick = onOpenPdfClick,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("zavuch_pdf_btn_${doc.id}"),
        ) {
          Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("PDF")
        }
        if (doc.trashed) {
          Button(
            onClick = onRestoreClick,
            modifier =
              Modifier.weight(1f)
                .minimumInteractiveComponentSize()
                .testTag("zavuch_restore_btn_${doc.id}"),
          ) {
            Icon(Icons.Filled.RestoreFromTrash, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Қалпына келтіру")
          }
        } else {
          OutlinedButton(
            onClick = onReviewClick,
            modifier =
              Modifier.weight(1f)
                .minimumInteractiveComponentSize()
                .testTag("zavuch_review_btn_${doc.id}"),
          ) {
            Icon(Icons.Filled.RateReview, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Тексеру")
          }
          IconButton(
            onClick = onDeleteClick,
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ZavuchReviewDialog(
  doc: QmzhCloudDoc,
  strings: AppStrings,
  onOpenPdf: () -> Unit,
  onDismiss: () -> Unit,
  onSave: (status: QmzhReviewStatus, comment: String) -> Unit,
) {
  val p = strings.planner
  var selectedStatus by remember(doc.id) { mutableStateOf(QmzhReviewStatus.fromKey(doc.reviewStatus)) }
  var comment by remember(doc.id) { mutableStateOf(doc.zavuchComment) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = "ҚМЖ тексеру", fontWeight = FontWeight.Bold)
        Text(
          text =
            listOf(doc.className, doc.subject, doc.dateIso)
              .filter { it.isNotBlank() }
              .joinToString(" • "),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = onOpenPdf,
          modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("zavuch_dialog_open_pdf_btn"),
        ) {
          Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("ҚМЖ-ны PDF форматында ашу")
        }
        ReviewFieldLine(p.qmzhFieldTeacherName, doc.teacherName.ifBlank { doc.ownerName })
        ReviewFieldLine(p.qmzhFieldDate, doc.dateIso)
        ReviewFieldLine(p.qmzhFieldTopic, doc.topic)
        ReviewFieldLine(p.qmzhFieldLearningObjective, doc.learningObjective)
        ReviewFieldLine(p.qmzhFieldLessonObjective, doc.lessonObjective)
        ReviewFieldLine("Файл", "${doc.fileName} (${doc.fileExtension.uppercase()})")
        HorizontalDivider()
        Text("Мәртебе:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf(
            QmzhReviewStatus.PENDING to p.qmzhStatusPending,
            QmzhReviewStatus.APPROVED to p.qmzhStatusApproved,
            QmzhReviewStatus.NEEDS_REVISION to p.qmzhStatusNeedsRevision,
          ).forEach { (status, label) ->
            FilterChip(
              selected = selectedStatus == status,
              onClick = { selectedStatus = status },
              label = { Text(label) },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("zavuch_status_${status.key}"),
            )
          }
        }
        Spacer(modifier = Modifier.height(2.dp))
        OutlinedTextField(
          value = comment,
          onValueChange = { comment = it.take(1000) },
          label = { Text("Завуч пікірі / ескертуі") },
          minLines = 3,
          maxLines = 5,
          modifier = Modifier.fillMaxWidth().testTag("zavuch_comment_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(selectedStatus, comment.trim()) },
        modifier = Modifier.minimumInteractiveComponentSize().testTag("zavuch_save_review_btn"),
      ) {
        Text("Сақтау")
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.minimumInteractiveComponentSize(),
      ) {
        Text(strings.closePostBtn)
      }
    },
  )
}

@Composable
private fun ReviewFieldLine(label: String, value: String) {
  Column(modifier = Modifier.fillMaxWidth()) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = value.ifBlank { "—" },
      style = MaterialTheme.typography.bodySmall,
      fontWeight = FontWeight.Medium,
    )
  }
}
