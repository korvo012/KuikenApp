package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.data.OlympiadBooksCatalog
import com.example.data.PdfCacheManager
import com.example.model.AppLanguage
import com.example.model.OlympiadPdfResource
import com.example.model.OlympiadSubjectCatalog
import com.example.ui.AppStrings

@Composable
internal fun OlympiadPdfBooksContent(
  language: AppLanguage,
  strings: AppStrings,
  isRegistered: Boolean = true,
  onRequireRegistration: () -> Unit = {},
) {
  var selectedSubjectId by rememberSaveable { mutableStateOf<String?>(null) }
  var selectedGradeKey by rememberSaveable { mutableStateOf("ALL") }
  var viewingPdf by remember { mutableStateOf<OlympiadPdfResource?>(null) }
  var cacheRefreshNonce by remember { mutableIntStateOf(0) }
  var showLockedDialog by remember { mutableStateOf(false) }

  val activeSubject = remember(selectedSubjectId) {
    OlympiadBooksCatalog.subjects.firstOrNull { it.id == selectedSubjectId }
  }

  if (showLockedDialog) {
    RegistrationRequiredDialog(
      strings = strings,
      onGoToAuth = {
        showLockedDialog = false
        onRequireRegistration()
      },
      onDismiss = { showLockedDialog = false },
    )
  }

  if (viewingPdf != null) {
    InAppPdfViewerDialog(
      resource = viewingPdf!!,
      language = language,
      strings = strings,
      onCachedReady = { cacheRefreshNonce++ },
      onDismiss = { viewingPdf = null },
    )
  }

  if (activeSubject != null) {
    BackHandler {
      selectedSubjectId = null
      selectedGradeKey = "ALL"
    }
    OlympiadSubjectGradesPdfView(
      subject = activeSubject,
      selectedGradeKey = selectedGradeKey,
      cacheRefreshNonce = cacheRefreshNonce,
      isRegistered = isRegistered,
      language = language,
      strings = strings,
      onSelectGradeKey = { selectedGradeKey = it },
      onRequireRegistration = onRequireRegistration,
      onBack = {
        selectedSubjectId = null
        selectedGradeKey = "ALL"
      },
      onOpenPdf = { book ->
        if (!isRegistered) showLockedDialog = true else viewingPdf = book
      },
    )
  } else {
    OlympiadSubjectSectionsView(
      isRegistered = isRegistered,
      language = language,
      strings = strings,
      onRequireRegistration = onRequireRegistration,
      onSelectSubject = { sid ->
        if (!isRegistered) {
          showLockedDialog = true
        } else {
          selectedSubjectId = sid
          selectedGradeKey = "ALL"
        }
      },
    )
  }
}

@Composable
private fun OlympiadSubjectSectionsView(
  isRegistered: Boolean,
  language: AppLanguage,
  strings: AppStrings,
  onRequireRegistration: () -> Unit,
  onSelectSubject: (String) -> Unit,
) {
  LazyColumn(
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    if (!isRegistered) {
      item {
        RegistrationRequiredLockBanner(
          strings = strings,
          onGoToAuth = onRequireRegistration,
        )
      }
    }
    items(OlympiadBooksCatalog.subjects, key = { it.id }, contentType = { "olympiad_subject" }) { subject ->
      val gradeSummary = remember(subject, language) {
        val availableGrades =
          OlympiadBooksCatalog.gradeOrder.filter { gk ->
            subject.resources.any { it.gradeKey == gk }
          }
        availableGrades.joinToString(" • ") { OlympiadBooksCatalog.gradeLabel(it).get(language) }
      }

      Surface(
        onClick = { onSelectSubject(subject.id) },
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier =
          Modifier.fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("olympiad_subject_${subject.id}"),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.size(42.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(22.dp),
              )
            }
          }

          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
              text = subject.title.get(language),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = strings.olympiadResourcesCount(subject.resources.size),
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = gradeSummary,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }

          Icon(
            imageVector = if (!isRegistered) Icons.Filled.Lock else Icons.Filled.ChevronRight,
            contentDescription = if (!isRegistered) strings.lockedRegistrationTitle else null,
            tint = MaterialTheme.colorScheme.primary,
          )
        }
      }
    }
  }
}

@Composable
private fun OlympiadSubjectGradesPdfView(
  subject: OlympiadSubjectCatalog,
  selectedGradeKey: String,
  cacheRefreshNonce: Int,
  isRegistered: Boolean,
  language: AppLanguage,
  strings: AppStrings,
  onSelectGradeKey: (String) -> Unit,
  onRequireRegistration: () -> Unit,
  onBack: () -> Unit,
  onOpenPdf: (OlympiadPdfResource) -> Unit,
) {
  val context = LocalContext.current
  val availableGrades = remember(subject) {
    OlympiadBooksCatalog.gradeOrder.filter { gk -> subject.resources.any { it.gradeKey == gk } }
  }
  val visibleGrades = remember(availableGrades, selectedGradeKey) {
    if (selectedGradeKey == "ALL") availableGrades
    else availableGrades.filter { it == selectedGradeKey }
  }

  LazyColumn(
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        IconButton(
          onClick = onBack,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("olympiad_back_btn"),
        ) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.entBackBtn)
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = subject.title.get(language),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = subject.subtitle.get(language),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }

    if (!isRegistered) {
      item {
        RegistrationRequiredLockBanner(
          strings = strings,
          onGoToAuth = onRequireRegistration,
        )
      }
    }

    item {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
          FilterChip(
            selected = selectedGradeKey == "ALL",
            onClick = { onSelectGradeKey("ALL") },
            label = { Text(strings.filterAll) },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("olympiad_grade_all"),
          )
        }
        items(availableGrades, key = { it }) { gradeKey ->
          FilterChip(
            selected = selectedGradeKey == gradeKey,
            onClick = { onSelectGradeKey(gradeKey) },
            label = { Text(OlympiadBooksCatalog.gradeLabel(gradeKey).get(language)) },
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .testTag("olympiad_grade_$gradeKey"),
          )
        }
      }
    }

    visibleGrades.forEach { gradeKey ->
      val booksInGrade = subject.resources.filter { it.gradeKey == gradeKey }
      item(key = "hdr_$gradeKey", contentType = "grade_header") {
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        ) {
          Text(
            text = OlympiadBooksCatalog.gradeLabel(gradeKey).get(language),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
          )
        }
      }

      items(booksInGrade, key = { it.id }, contentType = { "pdf_book_card" }) { book ->
        val isCached =
          remember(book.id, cacheRefreshNonce) { PdfCacheManager.isPdfCached(context, book.id) }
        OlympiadPdfBookCard(
          book = book,
          isCached = isCached,
          isLocked = !isRegistered,
          language = language,
          strings = strings,
          onOpenPdf = { onOpenPdf(book) },
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OlympiadPdfBookCard(
  book: OlympiadPdfResource,
  isCached: Boolean,
  isLocked: Boolean,
  language: AppLanguage,
  strings: AppStrings,
  onOpenPdf: () -> Unit,
) {
  ElevatedCard(
    shape = MaterialTheme.shapes.large,
    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp),
    modifier = Modifier.fillMaxWidth().testTag("olympiad_pdf_card_${book.id}"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Surface(
          color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
          shape = MaterialTheme.shapes.small,
          modifier = Modifier.size(40.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Filled.PictureAsPdf,
              contentDescription = "PDF",
              tint = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.size(22.dp),
            )
          }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = book.title.get(language),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Surface(
              color = MaterialTheme.colorScheme.secondaryContainer,
              shape = RoundedCornerShape(6.dp),
            ) {
              Text(
                text = book.kindLabel.get(language),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
            Surface(
              color = MaterialTheme.colorScheme.surfaceVariant,
              shape = RoundedCornerShape(6.dp),
            ) {
              Text(
                text = "${book.sourceLabel} • ${book.fileSizeLabel}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
            if (isCached) {
              Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(6.dp),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(12.dp),
                  )
                  Spacer(modifier = Modifier.width(3.dp))
                  Text(
                    text = strings.olympiadPdfCachedBadge,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                }
              }
            }
          }
        }
      }

      Button(
        onClick = onOpenPdf,
        shape = RoundedCornerShape(10.dp),
        modifier =
          Modifier.fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("open_pdf_btn_${book.id}"),
      ) {
        Icon(
          imageVector = if (isLocked) Icons.Filled.Lock else Icons.Filled.PictureAsPdf,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = if (isLocked) strings.lockedGoToAuthBtn else strings.olympiadOpenPdfBtn)
      }
    }
  }
}
