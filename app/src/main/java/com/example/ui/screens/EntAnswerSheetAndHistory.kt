package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.model.EntBankVariant
import com.example.model.TestAttemptRecord
import com.example.ui.AppStrings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal fun formatDurationMmSs(totalSeconds: Int): String {
  val safe = totalSeconds.coerceAtLeast(0)
  val mins = safe / 60
  val secs = safe % 60
  return "%02d:%02d".format(mins, secs)
}

@Composable
internal fun RegistrationRequiredDialog(
  strings: AppStrings,
  onGoToAuth: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    icon = {
      Icon(
        imageVector = Icons.Filled.Lock,
        contentDescription = strings.lockedRegistrationTitle,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(32.dp),
      )
    },
    title = {
      Text(
        text = strings.lockedRegistrationTitle,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Text(
        text = strings.lockedRegistrationMsg,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    },
    confirmButton = {
      Button(
        onClick = onGoToAuth,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("locked_dialog_auth_btn"),
      ) {
        Text(strings.lockedGoToAuthBtn)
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
internal fun RegistrationRequiredLockBanner(
  strings: AppStrings,
  onGoToAuth: () -> Unit,
  modifier: Modifier = Modifier,
) {
  ElevatedCard(
    shape = MaterialTheme.shapes.large,
    colors =
      CardDefaults.elevatedCardColors(
        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f)
      ),
    modifier = modifier.fillMaxWidth().testTag("locked_registration_banner"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Surface(
          color = MaterialTheme.colorScheme.primary,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.size(38.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Filled.Lock,
              contentDescription = strings.lockedRegistrationTitle,
              tint = MaterialTheme.colorScheme.onPrimary,
              modifier = Modifier.size(20.dp),
            )
          }
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = strings.lockedRegistrationTitle,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
          )
          Text(
            text = strings.lockedRegistrationMsg,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.86f),
          )
        }
      }
      Button(
        onClick = onGoToAuth,
        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("locked_banner_auth_btn"),
      ) {
        Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(strings.lockedGoToAuthBtn)
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EntAnswerSheetCard(
  variant: EntBankVariant,
  selectedAnswers: Map<String, Int>,
  elapsedSeconds: Int,
  isSaved: Boolean,
  strings: AppStrings,
  onSaveAttempt: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val answeredCount = remember(variant, selectedAnswers.size, selectedAnswers.keys) {
    variant.questions.count { selectedAnswers.containsKey(it.id) }
  }
  val correctCount = remember(variant, selectedAnswers.size, selectedAnswers.keys) {
    variant.questions.count { selectedAnswers[it.id] == it.correctIndex }
  }

  ElevatedCard(
    shape = MaterialTheme.shapes.large,
    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
    colors =
      CardDefaults.elevatedCardColors(
        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
      ),
    modifier = modifier.fillMaxWidth().testTag("ent_answer_sheet_card"),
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
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = strings.entAnswerSheetTitle,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = strings.entAnswerSheetProgress(answeredCount, variant.questions.size),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Surface(
          color = MaterialTheme.colorScheme.secondaryContainer,
          shape = RoundedCornerShape(8.dp),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Schedule,
              contentDescription = null,
              modifier = Modifier.size(14.dp),
              tint = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Text(
              text = strings.entTimerLabel(formatDurationMmSs(elapsedSeconds)),
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
          }
        }
      }

      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        variant.questions.forEachIndexed { idx, q ->
          val selectedIdx = selectedAnswers[q.id]
          val isAnswered = selectedIdx != null
          val isCorrect = selectedIdx == q.correctIndex
          val selectedLetter = selectedIdx?.let { ('A' + it).toString() } ?: "–"
          val correctLetter = ('A' + q.correctIndex).toString()
          val label =
            when {
              !isAnswered -> "${idx + 1}: –"
              isCorrect -> "${idx + 1}: $selectedLetter ✓"
              else -> "${idx + 1}: $selectedLetter→$correctLetter ✗"
            }

          val bgColor =
            when {
              !isAnswered -> MaterialTheme.colorScheme.surface
              isCorrect -> MaterialTheme.colorScheme.primaryContainer
              else -> MaterialTheme.colorScheme.errorContainer
            }
          val fgColor =
            when {
              !isAnswered -> MaterialTheme.colorScheme.onSurfaceVariant
              isCorrect -> MaterialTheme.colorScheme.onPrimaryContainer
              else -> MaterialTheme.colorScheme.onErrorContainer
            }

          Surface(
            color = bgColor,
            shape = RoundedCornerShape(8.dp),
            border =
              BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
              ),
          ) {
            Text(
              text = label,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              color = fgColor,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            )
          }
        }
      }

      HorizontalDivider()

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = strings.clubsScoreLabel(correctCount, variant.questions.size),
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
        )
        if (isSaved) {
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.testTag("ent_attempt_saved_badge"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = strings.entAttemptSavedBadge,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
            }
          }
        }
      }

      if (!isSaved) {
        Button(
          onClick = onSaveAttempt,
          enabled = answeredCount > 0,
          shape = RoundedCornerShape(10.dp),
          modifier =
            Modifier.fillMaxWidth()
              .minimumInteractiveComponentSize()
              .testTag("ent_save_attempt_btn"),
        ) {
          Text(strings.entSaveAttemptBtn)
        }
      }
    }
  }
}

@Composable
internal fun EntTestHistoryView(
  history: List<TestAttemptRecord>,
  activeUserId: String,
  language: AppLanguage,
  strings: AppStrings,
  onClearHistory: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val userHistory =
    remember(history, activeUserId) {
      if (activeUserId.isBlank()) emptyList()
      else history.filter { it.userId == activeUserId }
    }

  val avgPercent =
    remember(userHistory) {
      if (userHistory.isEmpty()) 0
      else {
        val totalPct =
          userHistory.sumOf { rec ->
            if (rec.totalQuestions > 0) (rec.correctCount * 100) / rec.totalQuestions else 0
          }
        totalPct / userHistory.size
      }
    }

  LazyColumn(
    modifier = modifier.testTag("ent_history_list"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    if (userHistory.isEmpty()) {
      item {
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
          shape = MaterialTheme.shapes.large,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.History,
              contentDescription = strings.entHistoryEmptyTitle,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(40.dp),
            )
            Text(
              text = strings.entHistoryEmptyTitle,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
            )
            Text(
              text = strings.entHistoryEmptyTip,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    } else {
      item {
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = strings.entHistorySummaryTitle(userHistory.size, avgPercent),
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.weight(1f),
            )
            TextButton(
              onClick = { onClearHistory(activeUserId) },
              modifier =
                Modifier.minimumInteractiveComponentSize().testTag("ent_history_clear_btn"),
            ) {
              Icon(
                imageVector = Icons.Filled.DeleteSweep,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(strings.entHistoryClearBtn)
            }
          }
        }
      }

      items(userHistory, key = { it.id }, contentType = { "history_record" }) { record ->
        EntTestHistoryCard(
          record = record,
          language = language,
          strings = strings,
        )
      }
    }
  }
}

@Composable
private fun EntTestHistoryCard(
  record: TestAttemptRecord,
  language: AppLanguage,
  strings: AppStrings,
) {
  var showWrongDetails by rememberSaveable(record.id) { mutableStateOf(false) }
  val title = if (language == AppLanguage.KK) record.sectionTitleKk else record.sectionTitleRu
  val formattedDate =
    remember(record.submittedAtMillis) {
      SimpleDateFormat("dd.MM.yyyy • HH:mm", Locale.getDefault())
        .format(Date(record.submittedAtMillis))
    }
  val pct =
    if (record.totalQuestions > 0) (record.correctCount * 100) / record.totalQuestions else 0

  ElevatedCard(
    shape = MaterialTheme.shapes.large,
    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp),
    modifier = Modifier.fillMaxWidth().testTag("ent_history_item_${record.id}"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
          Text(
            text = "$title • ${strings.entVariantTitle(record.variantNumber)}",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = formattedDate,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Surface(
          color =
            if (pct >= 70) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.secondaryContainer,
          shape = RoundedCornerShape(8.dp),
        ) {
          Text(
            text = "${record.correctCount}/${record.totalQuestions} ($pct%)",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color =
              if (pct >= 70) MaterialTheme.colorScheme.onPrimaryContainer
              else MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = strings.entHistoryTimeSpent(formatDurationMmSs(record.durationSeconds)),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (record.wrongQuestions.isEmpty()) {
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(6.dp),
          ) {
            Text(
              text = strings.entHistoryAllCorrect,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }
        } else {
          TextButton(
            onClick = { showWrongDetails = !showWrongDetails },
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Text(
              text = strings.entHistoryWrongCount(record.wrongQuestions.size),
              color = MaterialTheme.colorScheme.error,
              fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
              imageVector =
                if (showWrongDetails) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.error,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }

      AnimatedVisibility(visible = showWrongDetails && record.wrongQuestions.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          HorizontalDivider()
          record.wrongQuestions.forEach { w ->
            val yourLabel =
              if (w.selectedOptionIndex >= 0) {
                "${'A' + w.selectedOptionIndex}) ${w.selectedOptionText}"
              } else {
                strings.entHistoryNotAnswered
              }
            val rightLabel = "${'A' + w.correctOptionIndex}) ${w.correctOptionText}"
            Surface(
              color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
              shape = MaterialTheme.shapes.small,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
              ) {
                Text(
                  text = "${w.questionNumber}. ${w.questionText}",
                  style = MaterialTheme.typography.bodySmall,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = strings.entHistoryYourAnswer(yourLabel),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.error,
                )
                Text(
                  text = strings.entHistoryCorrectAnswer(rightLabel),
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }
        }
      }
    }
  }
}
