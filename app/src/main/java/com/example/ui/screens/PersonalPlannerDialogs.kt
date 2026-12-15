package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.MergedPersonalLesson
import com.example.data.MergedPersonalSchedule
import com.example.data.PersonalScheduleHelper
import com.example.model.BellPeriod
import com.example.model.PersonalTempLesson
import com.example.model.TeacherSchedule
import com.example.ui.AppStrings

@Composable
internal fun PersonalSlotPickerDialog(
  sourceItem: MergedPersonalLesson,
  mergedSchedule: MergedPersonalSchedule,
  firstShiftPeriods: List<BellPeriod>,
  secondShiftPeriods: List<BellPeriod>,
  strings: AppStrings,
  onPickSlot: (targetDayIndex: Int, targetLessonNumber: Int, targetShift: Int, occupying: MergedPersonalLesson?) -> Unit,
  onDismiss: () -> Unit,
) {
  BackHandler(onBack = onDismiss)

  var selectedDay by remember { mutableIntStateOf(sourceItem.dayIndex.coerceIn(0, 4)) }
  var selectedShift by remember { mutableIntStateOf(sourceItem.lesson.shift.let { if (it == 2) 2 else 1 }) }

  val periods =
    remember(selectedShift, firstShiftPeriods, secondShiftPeriods) {
      val list = if (selectedShift == 2) secondShiftPeriods else firstShiftPeriods
      if (list.isNotEmpty()) list.sortedBy { it.lessonNumber }
      else (1..7).map { n -> BellPeriod(n, 8 + n - 1, 0, 8 + n - 1, 40, com.example.model.SchoolShift.FIRST) }
    }
  val dayItems = mergedSchedule.days.getOrElse(selectedDay) { emptyList() }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = strings.tempChooseSlotTitle,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = "${sourceItem.lesson.className} • ${sourceItem.lesson.subject}",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.SemiBold,
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(5) { dayIdx ->
            FilterChip(
              selected = selectedDay == dayIdx,
              onClick = { selectedDay = dayIdx },
              label = { Text(strings.weekdayShortNames.getOrElse(dayIdx) { "" }) },
              modifier = Modifier.minimumInteractiveComponentSize(),
            )
          }
        }

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          SegmentedButton(
            selected = selectedShift == 1,
            onClick = { selectedShift = 1 },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Text(strings.shiftFirst, maxLines = 1, softWrap = false)
          }
          SegmentedButton(
            selected = selectedShift == 2,
            onClick = { selectedShift = 2 },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Text(strings.shiftSecond, maxLines = 1, softWrap = false)
          }
        }

        LazyColumn(
          modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          items(periods, key = { "${selectedShift}_${it.lessonNumber}" }) { p ->
            val occupying =
              dayItems.firstOrNull {
                it.key != sourceItem.key &&
                  it.lesson.shift == selectedShift &&
                  it.lesson.lessonNumber == p.lessonNumber
              }
            val isCurrentSlot =
              sourceItem.dayIndex == selectedDay &&
                sourceItem.lesson.shift == selectedShift &&
                sourceItem.lesson.lessonNumber == p.lessonNumber

            Surface(
              modifier =
                Modifier.fillMaxWidth()
                  .minimumInteractiveComponentSize()
                  .clip(MaterialTheme.shapes.medium)
                  .clickable(enabled = !isCurrentSlot) {
                    onPickSlot(selectedDay, p.lessonNumber, selectedShift, occupying)
                  },
              color =
                when {
                  isCurrentSlot -> MaterialTheme.colorScheme.primaryContainer
                  occupying != null -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                  else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                },
              shape = MaterialTheme.shapes.medium,
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = "${p.lessonNumber}. ${p.formattedRange()}",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.width(105.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text =
                      when {
                        isCurrentSlot -> "${sourceItem.lesson.className} • ${sourceItem.lesson.subject}"
                        occupying != null ->
                          strings.tempSwapWithLabel("${occupying.lesson.className} • ${occupying.lesson.subject}")
                        else -> strings.tempEmptySlotLabel
                      },
                    style = MaterialTheme.typography.bodySmall,
                    color =
                      if (occupying != null) MaterialTheme.colorScheme.onSecondaryContainer
                      else MaterialTheme.colorScheme.primary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                if (!isCurrentSlot) {
                  Icon(
                    imageVector = Icons.Filled.SwapHoriz,
                    contentDescription = strings.tempMoveSwapBtn,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
        Text(strings.cancelAction)
      }
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun ImportTempTeacherClassDialog(
  allTeachers: List<TeacherSchedule>,
  firstShiftPeriods: List<BellPeriod>,
  secondShiftPeriods: List<BellPeriod>,
  strings: AppStrings,
  onConfirmImport: (
    teacherId: Int,
    className: String,
    startDateIso: String,
    endDateIso: String,
  ) -> Unit,
  onDismiss: () -> Unit,
) {
  BackHandler(onBack = onDismiss)

  val eligibleTeachers =
    remember(allTeachers) { allTeachers.filter { it.taughtClasses.isNotEmpty() } }
  var searchQuery by remember { mutableStateOf("") }
  val filteredTeachers =
    remember(eligibleTeachers, searchQuery) {
      val q = searchQuery.trim().lowercase()
      if (q.isEmpty()) eligibleTeachers
      else eligibleTeachers.filter { t ->
        t.teacherName.lowercase().contains(q) ||
          (t.fullName?.lowercase()?.contains(q) == true) ||
          t.taughtSubjects.any { it.lowercase().contains(q) }
      }
    }

  var selectedTeacherId by remember { mutableStateOf(eligibleTeachers.firstOrNull()?.teacherId) }
  val selectedTeacher =
    remember(eligibleTeachers, selectedTeacherId) {
      eligibleTeachers.firstOrNull { it.teacherId == selectedTeacherId }
    }
  val teacherClasses = remember(selectedTeacher) { selectedTeacher?.taughtClasses.orEmpty() }
  var selectedClass by remember(selectedTeacherId) { mutableStateOf(teacherClasses.firstOrNull().orEmpty()) }

  val defaultToday = remember { PersonalScheduleHelper.todayIso() }
  val defaultWeekLater = remember { PersonalScheduleHelper.offsetDaysIso(6) }
  var startDateIso by remember { mutableStateOf(defaultToday) }
  var endDateIso by remember { mutableStateOf(defaultWeekLater) }
  var pickingDateFor by remember { mutableStateOf<String?>(null) }

  val previewLessons =
    remember(selectedTeacher, selectedClass, startDateIso, endDateIso, firstShiftPeriods, secondShiftPeriods) {
      if (selectedTeacher == null || selectedClass.isBlank()) emptyList()
      else {
        PersonalScheduleHelper.buildTempLessonsFromTeacherClass(
          userId = "preview",
          teacher = selectedTeacher,
          className = selectedClass,
          startDateIso = startDateIso,
          endDateIso = endDateIso,
          firstShiftPeriods = firstShiftPeriods,
          secondShiftPeriods = secondShiftPeriods,
        )
      }
    }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = strings.editTempLessonTitle,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().heightIn(max = 480.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = strings.tempSelectTeacherLabel,
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.SemiBold,
        )
        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          label = { Text(strings.tempSearchTeacherHint) },
          leadingIcon = { Icon(Icons.Filled.PersonSearch, contentDescription = null) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("temp_teacher_search_input"),
        )

        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp, max = 148.dp),
        ) {
          LazyColumn(
            modifier = Modifier.fillMaxWidth().padding(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            items(filteredTeachers, key = { it.teacherId }) { teacher ->
              val isSelected = teacher.teacherId == selectedTeacherId
              Surface(
                color =
                  if (isSelected) MaterialTheme.colorScheme.primaryContainer
                  else MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(10.dp),
                modifier =
                  Modifier.fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable {
                      selectedTeacherId = teacher.teacherId
                      selectedClass = teacher.taughtClasses.firstOrNull().orEmpty()
                    }
                    .testTag("temp_teacher_pick_${teacher.teacherId}"),
              ) {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp)) {
                  Text(
                    text = teacher.fullName?.takeIf { it.isNotBlank() } ?: teacher.teacherName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  val subs = teacher.taughtSubjects.joinToString(", ")
                  if (subs.isNotBlank()) {
                    Text(
                      text = subs,
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
              }
            }
          }
        }

        Text(
          text = strings.tempSelectClassLabel,
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.SemiBold,
        )
        if (teacherClasses.isEmpty()) {
          Text(
            text = strings.tempNoClassesForTeacherMsg,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(teacherClasses) { cls ->
              FilterChip(
                selected = selectedClass == cls,
                onClick = { selectedClass = cls },
                label = { Text(cls, maxLines = 1, softWrap = false) },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("temp_class_chip_$cls"),
              )
            }
          }
        }

        if (previewLessons.isNotEmpty()) {
          Surface(
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(10.dp),
              verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              Text(
                text = strings.tempTeacherLessonsPreview(previewLessons.size),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
              )
              previewLessons.take(5).forEach { pl ->
                val dayShort = strings.weekdayShortNames.getOrElse(pl.dayIndex) { "" }
                Text(
                  text = "• $dayShort ${pl.lessonNumber}-сабақ (${pl.timeRange}) — ${pl.subject}",
                  style = MaterialTheme.typography.bodySmall,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }

        HorizontalDivider()

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = { pickingDateFor = "start" },
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
          ) {
            Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Column {
              Text(strings.tempStartDateLabel, style = MaterialTheme.typography.labelSmall)
              Text(PersonalScheduleHelper.formatDisplayDate(startDateIso), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
            }
          }
          OutlinedButton(
            onClick = { pickingDateFor = "end" },
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
          ) {
            Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Column {
              Text(strings.tempEndDateLabel, style = MaterialTheme.typography.labelSmall)
              Text(PersonalScheduleHelper.formatDisplayDate(endDateIso), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
            }
          }
        }

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          FilterChip(
            selected = false,
            onClick = {
              startDateIso = PersonalScheduleHelper.todayIso()
              endDateIso = PersonalScheduleHelper.offsetDaysIso(6)
            },
            label = { Text(strings.tempQuickWeekBtn) },
          )
          FilterChip(
            selected = false,
            onClick = {
              startDateIso = PersonalScheduleHelper.todayIso()
              endDateIso = PersonalScheduleHelper.offsetDaysIso(13)
            },
            label = { Text(strings.tempQuickTwoWeeksBtn) },
          )
          FilterChip(
            selected = false,
            onClick = {
              startDateIso = PersonalScheduleHelper.todayIso()
              endDateIso = PersonalScheduleHelper.offsetDaysIso(29)
            },
            label = { Text(strings.tempQuickMonthBtn) },
          )
        }

        Text(
          text = strings.tempAutoExpireNote,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
        Text(strings.cancelAction)
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val tid = selectedTeacher?.teacherId ?: return@Button
          onConfirmImport(tid, selectedClass, startDateIso, endDateIso)
        },
        enabled = selectedTeacher != null && selectedClass.isNotBlank() && previewLessons.isNotEmpty(),
        modifier = Modifier.minimumInteractiveComponentSize().testTag("confirm_import_temp_teacher_class_btn"),
      ) {
        Text(strings.tempImportLessonsBtn)
      }
    },
  )

  if (pickingDateFor != null) {
    val currentIso = if (pickingDateFor == "start") startDateIso else endDateIso
    IsoDatePickerDialog(
      initialIso = currentIso,
      confirmLabel = strings.saveAction,
      dismissLabel = strings.cancelAction,
      onSelectIso = { picked ->
        if (pickingDateFor == "start") {
          startDateIso = picked
          if (PersonalScheduleHelper.isExpiredBefore(picked, endDateIso)) {
            endDateIso = picked
          }
        } else {
          endDateIso = picked
          if (PersonalScheduleHelper.isExpiredBefore(startDateIso, picked)) {
            startDateIso = picked
          }
        }
        pickingDateFor = null
      },
      onDismiss = { pickingDateFor = null },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun AddEditTempLessonDialog(
  initial: PersonalTempLesson?,
  firstShiftPeriods: List<BellPeriod>,
  secondShiftPeriods: List<BellPeriod>,
  knownClassNames: List<String>,
  strings: AppStrings,
  onSave: (
    startDateIso: String,
    endDateIso: String,
    dayIndex: Int,
    lessonNumber: Int,
    shift: Int,
    subject: String,
    className: String,
    room: String,
  ) -> Unit,
  onDismiss: () -> Unit,
) {
  BackHandler(onBack = onDismiss)

  val defaultToday = remember { PersonalScheduleHelper.todayIso() }
  val defaultWeekLater = remember { PersonalScheduleHelper.offsetDaysIso(6) }

  var startDateIso by remember { mutableStateOf(initial?.startDateIso ?: defaultToday) }
  var endDateIso by remember { mutableStateOf(initial?.endDateIso ?: defaultWeekLater) }
  var dayIndex by remember { mutableIntStateOf((initial?.dayIndex ?: 0).coerceIn(0, 4)) }
  var shift by remember { mutableIntStateOf(initial?.shift?.let { if (it == 2) 2 else 1 } ?: 1) }
  var lessonNumber by remember { mutableIntStateOf((initial?.lessonNumber ?: 1).coerceIn(1, 8)) }
  var subject by remember { mutableStateOf(initial?.subject ?: "") }
  var className by remember { mutableStateOf(initial?.className ?: knownClassNames.firstOrNull().orEmpty()) }
  var room by remember { mutableStateOf(initial?.room ?: "") }

  var pickingDateFor by remember { mutableStateOf<String?>(null) } // "start" or "end"

  val activePeriods = if (shift == 2) secondShiftPeriods else firstShiftPeriods
  val maxLesson = activePeriods.maxOfOrNull { it.lessonNumber }?.coerceIn(5, 10) ?: 8

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = strings.editTempLessonTitle,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = { pickingDateFor = "start" },
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
          ) {
            Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Column {
              Text(strings.tempStartDateLabel, style = MaterialTheme.typography.labelSmall)
              Text(PersonalScheduleHelper.formatDisplayDate(startDateIso), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
            }
          }
          OutlinedButton(
            onClick = { pickingDateFor = "end" },
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
          ) {
            Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Column {
              Text(strings.tempEndDateLabel, style = MaterialTheme.typography.labelSmall)
              Text(PersonalScheduleHelper.formatDisplayDate(endDateIso), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
            }
          }
        }

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          FilterChip(
            selected = false,
            onClick = {
              startDateIso = PersonalScheduleHelper.todayIso()
              endDateIso = PersonalScheduleHelper.offsetDaysIso(6)
            },
            label = { Text(strings.tempQuickWeekBtn) },
          )
          FilterChip(
            selected = false,
            onClick = {
              startDateIso = PersonalScheduleHelper.todayIso()
              endDateIso = PersonalScheduleHelper.offsetDaysIso(13)
            },
            label = { Text(strings.tempQuickTwoWeeksBtn) },
          )
          FilterChip(
            selected = false,
            onClick = {
              startDateIso = PersonalScheduleHelper.todayIso()
              endDateIso = PersonalScheduleHelper.offsetDaysIso(29)
            },
            label = { Text(strings.tempQuickMonthBtn) },
          )
        }

        Text(
          text = strings.adminWeekdayLabel,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(5) { idx ->
            FilterChip(
              selected = dayIndex == idx,
              onClick = { dayIndex = idx },
              label = { Text(strings.weekdayShortNames.getOrElse(idx) { "" }) },
              modifier = Modifier.minimumInteractiveComponentSize(),
            )
          }
        }

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          SegmentedButton(
            selected = shift == 1,
            onClick = { shift = 1 },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Text(strings.shiftFirst, maxLines = 1, softWrap = false)
          }
          SegmentedButton(
            selected = shift == 2,
            onClick = { shift = 2 },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Text(strings.shiftSecond, maxLines = 1, softWrap = false)
          }
        }

        Text(
          text = strings.adminLessonNumLabel,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items((1..maxLesson).toList()) { num ->
            val range =
              activePeriods.firstOrNull { it.lessonNumber == num }?.formattedRange().orEmpty()
            FilterChip(
              selected = lessonNumber == num,
              onClick = { lessonNumber = num },
              label = {
                Text(if (range.isNotBlank()) "$num ($range)" else "$num", maxLines = 1)
              },
              modifier = Modifier.minimumInteractiveComponentSize(),
            )
          }
        }

        OutlinedTextField(
          value = subject,
          onValueChange = { subject = it },
          label = { Text(strings.adminSubjectLabel) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("temp_lesson_subject_input"),
        )

        OutlinedTextField(
          value = className,
          onValueChange = { className = it },
          label = { Text(strings.adminClassNameLabel) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("temp_lesson_class_input"),
        )

        OutlinedTextField(
          value = room,
          onValueChange = { room = it },
          label = { Text(strings.roomLabel) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("temp_lesson_room_input"),
        )
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
        Text(strings.cancelAction)
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(startDateIso, endDateIso, dayIndex, lessonNumber, shift, subject, className, room)
        },
        enabled = subject.trim().isNotBlank() && className.trim().isNotBlank(),
        modifier = Modifier.minimumInteractiveComponentSize().testTag("save_temp_lesson_btn"),
      ) {
        Text(strings.saveAction)
      }
    },
  )

  if (pickingDateFor != null) {
    val currentIso = if (pickingDateFor == "start") startDateIso else endDateIso
    IsoDatePickerDialog(
      initialIso = currentIso,
      confirmLabel = strings.saveAction,
      dismissLabel = strings.cancelAction,
      onSelectIso = { picked ->
        if (pickingDateFor == "start") {
          startDateIso = picked
          if (PersonalScheduleHelper.isExpiredBefore(picked, endDateIso)) {
            endDateIso = picked
          }
        } else {
          endDateIso = picked
          if (PersonalScheduleHelper.isExpiredBefore(startDateIso, picked)) {
            startDateIso = picked
          }
        }
        pickingDateFor = null
      },
      onDismiss = { pickingDateFor = null },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IsoDatePickerDialog(
  initialIso: String,
  confirmLabel: String,
  dismissLabel: String,
  onSelectIso: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val initialMillis = remember(initialIso) { PersonalScheduleHelper.isoToEpochMillis(initialIso) }
  val state = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
  DatePickerDialog(
    onDismissRequest = onDismiss,
    confirmButton = {
      TextButton(
        onClick = {
          val millis = state.selectedDateMillis
          if (millis != null) {
            onSelectIso(PersonalScheduleHelper.epochMillisToIso(millis))
          } else {
            onDismiss()
          }
        },
        modifier = Modifier.minimumInteractiveComponentSize(),
      ) {
        Text(confirmLabel)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
        Text(dismissLabel)
      }
    },
  ) {
    DatePicker(state = state)
  }
}
