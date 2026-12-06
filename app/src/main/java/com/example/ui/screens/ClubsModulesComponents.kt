package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Room
import androidx.compose.material.icons.filled.Schedule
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ClubsDataRepository
import com.example.model.AppLanguage
import com.example.model.ClubsModuleType
import com.example.model.OlympiadTrack
import com.example.model.PisaOjsbTask
import com.example.model.PrepQuizQuestion
import com.example.ui.AppStrings

private data class ClubsModuleCardSpec(
  val type: ClubsModuleType,
  val title: String,
  val subtitle: String,
  val icon: ImageVector,
  val testTag: String,
)

@Composable
internal fun ClubsFourModulesGrid(
  strings: AppStrings,
  onSelectModule: (ClubsModuleType) -> Unit,
  modifier: Modifier = Modifier,
) {
  val modules =
    listOf(
      ClubsModuleCardSpec(
        type = ClubsModuleType.ENT_TESTS,
        title = strings.clubsEntTestsTitle,
        subtitle = strings.clubsEntTestsSubtitle,
        icon = Icons.Filled.Quiz,
        testTag = "clubs_item_ent",
      ),
      ClubsModuleCardSpec(
        type = ClubsModuleType.OLYMPIAD,
        title = strings.clubsOlympiadTitle,
        subtitle = strings.clubsOlympiadSubtitle,
        icon = Icons.Filled.EmojiEvents,
        testTag = "clubs_item_olympiad",
      ),
      ClubsModuleCardSpec(
        type = ClubsModuleType.CLUBS_SCHEDULE,
        title = strings.clubsScheduleTitle,
        subtitle = strings.clubsScheduleSubtitle,
        icon = Icons.Filled.CalendarMonth,
        testTag = "clubs_item_schedule",
      ),
      ClubsModuleCardSpec(
        type = ClubsModuleType.OJSB_PISA,
        title = strings.clubsOjsbPisaTitle,
        subtitle = strings.clubsOjsbPisaSubtitle,
        icon = Icons.Filled.Assessment,
        testTag = "clubs_item_pisa",
      ),
    )

  Column(
    modifier = modifier.fillMaxWidth().padding(top = 4.dp).testTag("clubs_modules_grid"),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    modules.forEach { mod ->
      Surface(
        onClick = { onSelectModule(mod.type) },
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier =
          Modifier.fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag(mod.testTag),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.size(40.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = mod.icon,
                contentDescription = mod.title,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(22.dp),
              )
            }
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = mod.title,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = mod.subtitle,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Icon(
            imageVector = Icons.Filled.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
        }
      }
    }
  }
}

@Composable
internal fun ClubsModuleDialog(
  moduleType: ClubsModuleType,
  language: AppLanguage,
  strings: AppStrings,
  onDismiss: () -> Unit,
) {
  BackHandler(onBack = onDismiss)

  val headerTitle =
    when (moduleType) {
      ClubsModuleType.ENT_TESTS -> strings.clubsEntTestsTitle
      ClubsModuleType.OLYMPIAD -> strings.clubsOlympiadTitle
      ClubsModuleType.CLUBS_SCHEDULE -> strings.clubsScheduleTitle
      ClubsModuleType.OJSB_PISA -> strings.clubsOjsbPisaTitle
    }
  val headerSubtitle =
    when (moduleType) {
      ClubsModuleType.ENT_TESTS -> strings.clubsEntTestsSubtitle
      ClubsModuleType.OLYMPIAD -> strings.clubsOlympiadSubtitle
      ClubsModuleType.CLUBS_SCHEDULE -> strings.clubsScheduleSubtitle
      ClubsModuleType.OJSB_PISA -> strings.clubsOjsbPisaSubtitle
    }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      shape = MaterialTheme.shapes.extraLarge,
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 4.dp,
      modifier =
        Modifier.fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 20.dp)
          .widthIn(max = 720.dp)
          .testTag("clubs_module_dialog_${moduleType.name.lowercase()}"),
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = headerTitle,
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = headerSubtitle,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
          IconButton(
            onClick = onDismiss,
            modifier =
              Modifier.minimumInteractiveComponentSize().testTag("clubs_module_close_btn"),
          ) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = strings.closePostBtn,
            )
          }
        }

        HorizontalDivider()

        Box(modifier = Modifier.fillMaxWidth().weight(1f, fill = false)) {
          when (moduleType) {
            ClubsModuleType.ENT_TESTS ->
              EntPrepTestsContent(language = language, strings = strings)
            ClubsModuleType.OLYMPIAD ->
              OlympiadPrepContent(language = language, strings = strings)
            ClubsModuleType.CLUBS_SCHEDULE ->
              ClubsScheduleContent(language = language, strings = strings)
            ClubsModuleType.OJSB_PISA ->
              OjsbPisaPrepContent(language = language, strings = strings)
          }
        }
      }
    }
  }
}

@Composable
private fun EntPrepTestsContent(
  language: AppLanguage,
  strings: AppStrings,
) {
  var selectedSubjectId by rememberSaveable {
    mutableStateOf(ClubsDataRepository.entSubjects.first().id)
  }
  val selectedAnswers = remember { mutableStateMapOf<String, Int>() }

  val questions =
    remember(selectedSubjectId) {
      ClubsDataRepository.entQuestions.filter { it.subjectId == selectedSubjectId }
    }
  val correctCount =
    questions.count { q -> selectedAnswers[q.id] == q.correctIndex }

  LazyColumn(
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(ClubsDataRepository.entSubjects, key = { it.id }) { subject ->
          FilterChip(
            selected = subject.id == selectedSubjectId,
            onClick = { selectedSubjectId = subject.id },
            label = { Text(subject.title.get(language)) },
            modifier =
              Modifier.minimumInteractiveComponentSize().testTag("ent_subject_${subject.id}"),
          )
        }
      }
    }

    item {
      Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = strings.clubsScoreLabel(correctCount, questions.size),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
          )
          TextButton(
            onClick = { questions.forEach { selectedAnswers.remove(it.id) } },
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(text = strings.clubsResetQuizBtn)
          }
        }
      }
    }

    items(questions, key = { it.id }) { q ->
      EntQuestionCard(
        question = q,
        selectedOption = selectedAnswers[q.id],
        language = language,
        onSelectOption = { idx ->
          if (!selectedAnswers.containsKey(q.id)) {
            selectedAnswers[q.id] = idx
          }
        },
      )
    }
  }
}

@Composable
private fun EntQuestionCard(
  question: PrepQuizQuestion,
  selectedOption: Int?,
  language: AppLanguage,
  onSelectOption: (Int) -> Unit,
) {
  ElevatedCard(
    shape = MaterialTheme.shapes.large,
    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = question.question.get(language),
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
      )

      question.options.forEachIndexed { idx, opt ->
        val answered = selectedOption != null
        val isSelected = selectedOption == idx
        val isCorrect = idx == question.correctIndex

        val containerColor: Color =
          when {
            !answered -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            isCorrect -> MaterialTheme.colorScheme.primaryContainer
            isSelected -> MaterialTheme.colorScheme.errorContainer
            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
          }
        val contentColor: Color =
          when {
            !answered -> MaterialTheme.colorScheme.onSurface
            isCorrect -> MaterialTheme.colorScheme.onPrimaryContainer
            isSelected -> MaterialTheme.colorScheme.onErrorContainer
            else -> MaterialTheme.colorScheme.onSurfaceVariant
          }

        Surface(
          onClick = { onSelectOption(idx) },
          color = containerColor,
          shape = MaterialTheme.shapes.medium,
          modifier =
            Modifier.fillMaxWidth()
              .minimumInteractiveComponentSize()
              .testTag("ent_option_${question.id}_$idx"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "${'A' + idx}) ${opt.get(language)}",
              style = MaterialTheme.typography.bodyMedium,
              color = contentColor,
              modifier = Modifier.weight(1f),
            )
            if (answered && isCorrect) {
              Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
      }

      AnimatedVisibility(visible = selectedOption != null) {
        Surface(
          color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
          shape = MaterialTheme.shapes.small,
          modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        ) {
          Text(
            text = question.explanation.get(language),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(10.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun OlympiadPrepContent(
  language: AppLanguage,
  strings: AppStrings,
) {
  LazyColumn(
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    items(ClubsDataRepository.olympiadTracks, key = { it.id }) { track ->
      OlympiadTrackCard(track = track, language = language, strings = strings)
    }
  }
}

@Composable
private fun OlympiadTrackCard(
  track: OlympiadTrack,
  language: AppLanguage,
  strings: AppStrings,
) {
  var showSolution by rememberSaveable(track.id) { mutableStateOf(false) }

  ElevatedCard(
    shape = MaterialTheme.shapes.large,
    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp),
    modifier = Modifier.fillMaxWidth().testTag("olympiad_card_${track.id}"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = track.subject.get(language),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.weight(1f),
        )
        Surface(
          color = MaterialTheme.colorScheme.tertiaryContainer,
          shape = RoundedCornerShape(8.dp),
        ) {
          Text(
            text = "${track.gradeRange} ${strings.gradeShortSuffix}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.Person,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = "${strings.clubsCoachLabel}: ${track.coach}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.Room,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = "${strings.roomLabel} ${track.room}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.Schedule,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.secondary,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = track.scheduleSlot.get(language),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.secondary,
        )
      }

      Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = track.sampleTask.get(language),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          OutlinedButton(
            onClick = { showSolution = !showSolution },
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Icon(
              imageVector =
                if (showSolution) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text =
                if (showSolution) strings.clubsHideSolutionBtn else strings.clubsShowSolutionBtn
            )
          }
          AnimatedVisibility(visible = showSolution) {
            Surface(
              color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
              shape = MaterialTheme.shapes.small,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = track.solutionHint.get(language),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(10.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ClubsScheduleContent(
  language: AppLanguage,
  strings: AppStrings,
) {
  var selectedDay by rememberSaveable { mutableIntStateOf(-1) }
  val dayLabels = strings.weekdayShortNames
  val entries =
    remember(selectedDay) {
      if (selectedDay < 0) ClubsDataRepository.clubsSchedule
      else ClubsDataRepository.clubsSchedule.filter { it.dayIndex == selectedDay }
    }

  LazyColumn(
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
          FilterChip(
            selected = selectedDay == -1,
            onClick = { selectedDay = -1 },
            label = { Text(strings.filterAll) },
            modifier = Modifier.minimumInteractiveComponentSize(),
          )
        }
        items(dayLabels.indices.toList()) { dayIdx ->
          FilterChip(
            selected = selectedDay == dayIdx,
            onClick = { selectedDay = dayIdx },
            label = { Text(dayLabels[dayIdx]) },
            modifier = Modifier.minimumInteractiveComponentSize(),
          )
        }
      }
    }

    items(entries, key = { it.id }) { entry ->
      val dayName =
        strings.weekdayFullNames.getOrElse(entry.dayIndex) {
          dayLabels.getOrElse(entry.dayIndex) { "" }
        }
      ElevatedCard(
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth().testTag("club_schedule_card_${entry.id}"),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = entry.clubName.get(language),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier.weight(1f),
            )
            Surface(
              color = MaterialTheme.colorScheme.secondaryContainer,
              shape = RoundedCornerShape(8.dp),
            ) {
              Text(
                text = entry.direction.get(language),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              color = MaterialTheme.colorScheme.primaryContainer,
              shape = RoundedCornerShape(50),
            ) {
              Text(
                text = "$dayName • ${entry.timeRange}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
            Text(
              text = "${strings.roomLabel}: ${entry.room}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "${strings.clubsCoachLabel}: ${entry.leader}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = "${strings.clubsGradesLabel}: ${entry.grades}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun OjsbPisaPrepContent(
  language: AppLanguage,
  strings: AppStrings,
) {
  var selectedProgram by rememberSaveable { mutableStateOf("ALL") }
  val selectedAnswers = remember { mutableStateMapOf<String, Int>() }
  val filteredTasks =
    remember(selectedProgram) {
      if (selectedProgram == "ALL") ClubsDataRepository.pisaOjsbTasks
      else ClubsDataRepository.pisaOjsbTasks.filter { it.programTag == selectedProgram }
    }

  LazyColumn(
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val tabs = listOf("ALL" to strings.filterAll, "ОЖСБ" to "ОЖСБ", "PISA" to "PISA")
        items(tabs, key = { it.first }) { (tag, label) ->
          FilterChip(
            selected = selectedProgram == tag,
            onClick = { selectedProgram = tag },
            label = { Text(label) },
            modifier = Modifier.minimumInteractiveComponentSize(),
          )
        }
      }
    }

    items(filteredTasks, key = { it.id }) { task ->
      PisaOjsbTaskCard(
        task = task,
        selectedOption = selectedAnswers[task.id],
        language = language,
        onSelectOption = { idx ->
          if (!selectedAnswers.containsKey(task.id)) {
            selectedAnswers[task.id] = idx
          }
        },
      )
    }
  }
}

@Composable
private fun PisaOjsbTaskCard(
  task: PisaOjsbTask,
  selectedOption: Int?,
  language: AppLanguage,
  onSelectOption: (Int) -> Unit,
) {
  ElevatedCard(
    shape = MaterialTheme.shapes.large,
    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp),
    modifier = Modifier.fillMaxWidth().testTag("pisa_task_${task.id}"),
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
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer,
          shape = RoundedCornerShape(8.dp),
        ) {
          Text(
            text = task.programTag,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
        Text(
          text = task.literacyArea.get(language),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Text(
        text = task.title.get(language),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
      )

      Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = task.passage.get(language),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.padding(12.dp),
        )
      }

      Text(
        text = task.question.get(language),
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
      )

      task.options.forEachIndexed { idx, opt ->
        val answered = selectedOption != null
        val isSelected = selectedOption == idx
        val isCorrect = idx == task.correctIndex
        val containerColor =
          when {
            !answered -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
            isCorrect -> MaterialTheme.colorScheme.primaryContainer
            isSelected -> MaterialTheme.colorScheme.errorContainer
            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
          }
        val contentColor =
          when {
            !answered -> MaterialTheme.colorScheme.onSurface
            isCorrect -> MaterialTheme.colorScheme.onPrimaryContainer
            isSelected -> MaterialTheme.colorScheme.onErrorContainer
            else -> MaterialTheme.colorScheme.onSurfaceVariant
          }

        Surface(
          onClick = { onSelectOption(idx) },
          color = containerColor,
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "${'A' + idx}) ${opt.get(language)}",
              style = MaterialTheme.typography.bodyMedium,
              color = contentColor,
              modifier = Modifier.weight(1f),
            )
            if (answered && isCorrect) {
              Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
      }

      AnimatedVisibility(visible = selectedOption != null) {
        Surface(
          color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
          shape = MaterialTheme.shapes.small,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = task.explanation.get(language),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(10.dp),
          )
        }
      }
    }
  }
}
