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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material3.IconButton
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
import com.example.data.ClubsDataRepository
import com.example.model.AppLanguage
import com.example.model.EntBankQuestion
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

internal fun formatLetters(indices: Collection<Int>): String =
  indices.distinct().sorted().joinToString(",") { ('A' + it).toString() }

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
        modifier =
          Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("locked_banner_auth_btn"),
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
internal fun EntBottomAnswerSheet(
  variant: EntBankVariant,
  selectedAnswers: Map<String, Set<Int>>,
  elapsedSeconds: Int,
  isRevealed: Boolean,
  isSaved: Boolean,
  strings: AppStrings,
  onJumpToQuestion: (Int) -> Unit,
  onFinishAndCheck: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var isExpanded by rememberSaveable(variant.variantNumber, variant.questions.size) {
    mutableStateOf(false)
  }

  val answeredCount =
    remember(variant, selectedAnswers.size, selectedAnswers.entries.toList()) {
      variant.questions.count { !selectedAnswers[it.id].isNullOrEmpty() }
    }
  val maxPoints = remember(variant) { variant.questions.sumOf { it.points.coerceAtLeast(1) } }
  val earnedPoints =
    remember(variant, selectedAnswers.size, selectedAnswers.entries.toList(), isRevealed) {
      if (!isRevealed) 0
      else variant.questions.sumOf { ClubsDataRepository.scoreQuestion(it, selectedAnswers[it.id].orEmpty()) }
    }

  Surface(
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 6.dp,
    shadowElevation = 8.dp,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
    shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
    modifier = modifier.fillMaxWidth().testTag("ent_bottom_answer_sheet"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
          Text(
            text = strings.entAnswerSheetTitle,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text =
              if (isRevealed) strings.entScorePointsLabel(earnedPoints, maxPoints)
              else strings.entAnswerSheetProgress(answeredCount, variant.questions.size),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color =
              if (isRevealed) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.onSurfaceVariant,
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
              text = formatDurationMmSs(elapsedSeconds),
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
          }
        }

        IconButton(
          onClick = { isExpanded = !isExpanded },
          modifier = Modifier.minimumInteractiveComponentSize().testTag("ent_sheet_expand_btn"),
        ) {
          Icon(
            imageVector = if (isExpanded) Icons.Filled.ExpandMore else Icons.Filled.ExpandLess,
            contentDescription = strings.entBottomSheetShowLabel,
          )
        }
      }

      if (!isExpanded) {
        LazyRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          itemsIndexed(variant.questions, key = { _, q -> "mini_${q.id}" }) { idx, q ->
            EntAnswerSheetChip(
              questionNumber = idx + 1,
              question = q,
              selectedIndices = selectedAnswers[q.id].orEmpty(),
              isRevealed = isRevealed,
              onClick = { onJumpToQuestion(idx) },
            )
          }
        }
      }

      AnimatedVisibility(visible = isExpanded) {
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .heightIn(max = 220.dp)
              .verticalScroll(rememberScrollState())
        ) {
          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            variant.questions.forEachIndexed { idx, q ->
              EntAnswerSheetChip(
                questionNumber = idx + 1,
                question = q,
                selectedIndices = selectedAnswers[q.id].orEmpty(),
                isRevealed = isRevealed,
                onClick = { onJumpToQuestion(idx) },
              )
            }
          }
        }
      }

      if (!isRevealed) {
        Button(
          onClick = onFinishAndCheck,
          shape = RoundedCornerShape(10.dp),
          modifier =
            Modifier.fillMaxWidth()
              .minimumInteractiveComponentSize()
              .testTag("ent_finish_check_btn"),
        ) {
          Text(strings.entFinishAndCheckBtn)
        }
      } else if (isSaved) {
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer,
          shape = RoundedCornerShape(8.dp),
          modifier = Modifier.fillMaxWidth().testTag("ent_attempt_saved_badge"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.CheckCircle,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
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
  }
}

@Composable
private fun EntAnswerSheetChip(
  questionNumber: Int,
  question: EntBankQuestion,
  selectedIndices: Set<Int>,
  isRevealed: Boolean,
  onClick: () -> Unit,
) {
  val isAnswered = selectedIndices.isNotEmpty()
  val earned = if (isRevealed) ClubsDataRepository.scoreQuestion(question, selectedIndices) else 0
  val maxPts = question.points.coerceAtLeast(1)
  val isFullCorrect = isRevealed && earned == maxPts
  val isPartial = isRevealed && earned in 1 until maxPts

  val selLetters = if (isAnswered) formatLetters(selectedIndices) else "–"
  val correctSet = question.correctIndices.ifEmpty { listOf(question.correctIndex) }
  val correctLetters = formatLetters(correctSet)

  val label =
    when {
      !isRevealed -> "$questionNumber: $selLetters"
      isFullCorrect -> "$questionNumber: $selLetters ✓"
      isPartial -> "$questionNumber: $selLetters ($earned/$maxPts)"
      !isAnswered -> "$questionNumber: –→$correctLetters"
      else -> "$questionNumber: $selLetters→$correctLetters ✗"
    }

  val bgColor =
    when {
      !isRevealed && isAnswered -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
      !isRevealed -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
      isFullCorrect -> MaterialTheme.colorScheme.primaryContainer
      isPartial -> MaterialTheme.colorScheme.tertiaryContainer
      else -> MaterialTheme.colorScheme.errorContainer
    }
  val fgColor =
    when {
      !isRevealed && isAnswered -> MaterialTheme.colorScheme.onPrimaryContainer
      !isRevealed -> MaterialTheme.colorScheme.onSurfaceVariant
      isFullCorrect -> MaterialTheme.colorScheme.onPrimaryContainer
      isPartial -> MaterialTheme.colorScheme.onTertiaryContainer
      else -> MaterialTheme.colorScheme.onErrorContainer
    }
  val borderColor =
    when {
      !isRevealed && isAnswered -> MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
      !isRevealed -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
      isFullCorrect -> MaterialTheme.colorScheme.primary
      isPartial -> MaterialTheme.colorScheme.tertiary
      else -> MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
    }

  Surface(
    onClick = onClick,
    color = bgColor,
    shape = RoundedCornerShape(8.dp),
    border = BorderStroke(width = 1.dp, color = borderColor),
    modifier = Modifier.testTag("ent_sheet_cell_$questionNumber"),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.SemiBold,
      color = fgColor,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
    )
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
            val maxPts = if (rec.maxScore > 0) rec.maxScore else rec.totalQuestions
            val earnedPts = if (rec.maxScore > 0) rec.earnedScore else rec.correctCount
            if (maxPts > 0) (earnedPts * 100) / maxPts else 0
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
  val maxPts = if (record.maxScore > 0) record.maxScore else record.totalQuestions
  val earnedPts = if (record.maxScore > 0) record.earnedScore else record.correctCount
  val pct = if (maxPts > 0) (earnedPts * 100) / maxPts else 0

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
            text = "$earnedPts/$maxPts ($pct%)",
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
              when {
                w.selectedSummaryText.isNotBlank() -> w.selectedSummaryText
                w.selectedOptionIndex >= 0 -> "${'A' + w.selectedOptionIndex}) ${w.selectedOptionText}"
                else -> strings.entHistoryNotAnswered
              }
            val rightLabel =
              if (w.correctSummaryText.isNotBlank()) w.correctSummaryText
              else "${'A' + w.correctOptionIndex}) ${w.correctOptionText}"
            Surface(
              color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
              shape = MaterialTheme.shapes.small,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.Top,
                ) {
                  Text(
                    text = "${w.questionNumber}. ${w.questionText}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f).padding(end = 6.dp),
                  )
                  if (w.maxPoints > 1) {
                    Text(
                      text = "${w.earnedPoints}/${w.maxPoints}",
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.tertiary,
                    )
                  }
                }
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
