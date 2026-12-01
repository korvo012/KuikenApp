package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Weekend
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.model.BellStatus
import com.example.model.ClassLessonItem
import com.example.model.ClassSchedule
import com.example.model.LiveBellSummary
import com.example.model.SchoolShift
import com.example.ui.AppStrings

fun LazyListScope.classTimetableItems(
  classSchedules: List<ClassSchedule>,
  grades: List<Int>,
  filteredClasses: List<ClassSchedule>,
  selectedClassName: String,
  selectedGradeFilter: Int?,
  selectedWeekdayIndex: Int,
  liveBell: LiveBellSummary,
  isAdmin: Boolean,
  hasCustomClassSchedule: Boolean,
  strings: AppStrings,
  onSelectGradeFilter: (Int?) -> Unit,
  onSelectClass: (String) -> Unit,
  onOpenClassPickerDialog: () -> Unit,
  onSelectWeekday: (Int) -> Unit,
  onOpenEditClassLesson: (String, Int, ClassLessonItem?) -> Unit,
  onDeleteClassLesson: (String, Int, Int) -> Unit,
  onResetClassSchedules: () -> Unit,
) {
  if (classSchedules.isEmpty()) return

  val activeSchedule =
    classSchedules.firstOrNull { it.className == selectedClassName } ?: classSchedules.first()

  val safeWeekday = selectedWeekdayIndex.coerceIn(0, 6)
  val isWeekendDay = safeWeekday >= 5
  val lessons = if (!isWeekendDay) activeSchedule.days.getOrElse(safeWeekday) { emptyList() } else emptyList()
  val activeShiftEnum = if (activeSchedule.shift == 1) SchoolShift.FIRST else SchoolShift.SECOND

  item(key = "top_class_dropdown_selector") {
    TopClassDropdownSelector(
      activeSchedule = activeSchedule,
      classesForDropdown = classSchedules,
      strings = strings,
      onSelectClass = { pickedClass ->
        val pickedGrade = classSchedules.firstOrNull { it.className == pickedClass }?.gradeNumber
        if (selectedGradeFilter != null && pickedGrade != selectedGradeFilter) {
          onSelectGradeFilter(pickedGrade)
        }
        onSelectClass(pickedClass)
      },
    )
  }

  item(key = "grade_filter_row") {
    LazyRow(
      modifier = Modifier.fillMaxWidth().testTag("grade_filter_row"),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      contentPadding = PaddingValues(vertical = 2.dp),
    ) {
      item {
        FilterChip(
          selected = selectedGradeFilter == null,
          onClick = { onSelectGradeFilter(null) },
          label = { Text(strings.allGradesLabel) },
          modifier = Modifier.minimumInteractiveComponentSize().testTag("grade_chip_all"),
        )
      }
      items(grades, key = { "grade_$it" }) { grade ->
        FilterChip(
          selected = selectedGradeFilter == grade,
          onClick = {
            onSelectGradeFilter(grade)
            val firstInGrade = classSchedules.firstOrNull { it.gradeNumber == grade }
            if (firstInGrade != null && activeSchedule.gradeNumber != grade) {
              onSelectClass(firstInGrade.className)
            }
          },
          label = { Text("$grade${strings.gradeShortSuffix}") },
          modifier = Modifier.minimumInteractiveComponentSize().testTag("grade_chip_$grade"),
        )
      }
    }
  }

  item(key = "class_chips_row") {
    LazyRow(
      modifier = Modifier.fillMaxWidth().testTag("class_chips_row"),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      items(filteredClasses, key = { it.className }) { cls ->
        val isSelected = cls.className == activeSchedule.className
        FilterChip(
          selected = isSelected,
          onClick = { onSelectClass(cls.className) },
          label = {
            Text(
              text = cls.className,
              fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
            )
          },
          colors =
            FilterChipDefaults.filterChipColors(
              selectedContainerColor = MaterialTheme.colorScheme.primary,
              selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
            ),
          modifier =
            Modifier.minimumInteractiveComponentSize().testTag("class_chip_${cls.className}"),
        )
      }
    }
  }

  item(key = "class_and_homeroom_card") {
    ClassAndHomeroomHeaderCard(
      schedule = activeSchedule,
      strings = strings,
      onOpenClassPickerDialog = onOpenClassPickerDialog,
    )
  }

  item(key = "weekday_selector") {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      LazyRow(
        modifier = Modifier.fillMaxWidth().testTag("weekday_segmented_row"),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        items(strings.weekdayShortNames.size, key = { "wd_$it" }) { index ->
          val shortName = strings.weekdayShortNames[index]
          val isSelected = safeWeekday == index
          val isSatOrSun = index >= 5
          FilterChip(
            selected = isSelected,
            onClick = { onSelectWeekday(index) },
            label = {
              Text(
                text = shortName,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
              )
            },
            colors =
              FilterChipDefaults.filterChipColors(
                selectedContainerColor =
                  if (isSatOrSun) MaterialTheme.colorScheme.secondary
                  else MaterialTheme.colorScheme.primary,
                selectedLabelColor =
                  if (isSatOrSun) MaterialTheme.colorScheme.onSecondary
                  else MaterialTheme.colorScheme.onPrimary,
              ),
            modifier = Modifier.minimumInteractiveComponentSize().testTag("weekday_btn_$index"),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = strings.weekdayFullNames.getOrElse(safeWeekday) { "" },
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f).padding(end = 8.dp),
        )
        Surface(
          color =
            if (isWeekendDay) MaterialTheme.colorScheme.tertiaryContainer
            else MaterialTheme.colorScheme.secondaryContainer,
          shape = RoundedCornerShape(50),
        ) {
          Text(
            text =
              if (isWeekendDay) strings.weekendShortBadge
              else strings.lessonCountLabel(lessons.size),
            style = MaterialTheme.typography.labelMedium,
            color =
              if (isWeekendDay) MaterialTheme.colorScheme.onTertiaryContainer
              else MaterialTheme.colorScheme.onSecondaryContainer,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }
    }
  }

  if (isAdmin && !isWeekendDay) {
    item(key = "admin_class_timetable_actions") {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilledTonalButton(
          onClick = { onOpenEditClassLesson(activeSchedule.className, activeSchedule.shift, null) },
          modifier =
            Modifier.weight(1f)
              .minimumInteractiveComponentSize()
              .testTag("admin_add_class_lesson_btn"),
        ) {
          Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = strings.adminAddClassLessonBtn,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        if (hasCustomClassSchedule) {
          OutlinedButton(
            onClick = onResetClassSchedules,
            modifier =
              Modifier.minimumInteractiveComponentSize().testTag("admin_reset_class_schedule_btn"),
          ) {
            Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = strings.adminResetClassScheduleBtn,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }

  if (isWeekendDay) {
    item(key = "class_weekend_notice") {
      val dayFull = strings.weekdayFullNames.getOrElse(safeWeekday) { "" }
      ElevatedCard(
        modifier = Modifier.fillMaxWidth().testTag("class_weekend_card"),
        colors =
          CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
          ),
        shape = MaterialTheme.shapes.large,
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Weekend,
              contentDescription = strings.weekendLabel,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(28.dp),
            )
            Column {
              Text(
                text = "$dayFull — ${strings.weekendLabel}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
              )
              Text(
                text = strings.weekendSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
              )
            }
          }
          FilledTonalButton(
            onClick = { onSelectWeekday(0) },
            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
          ) {
            Text(text = strings.goToMondayBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        }
      }
    }
  } else if (lessons.isEmpty()) {
    item(key = "empty_day_notice") {
      ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors =
          CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
          ),
      ) {
        Text(
          text = strings.noLessonsDayMsg,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(16.dp),
        )
      }
    }
  } else {
    items(
      items = lessons,
      key = { "${activeSchedule.className}_${safeWeekday}_${it.lessonNumber}" },
    ) { lesson ->
      val isLiveNow =
        liveBell.status == BellStatus.ACTIVE_LESSON &&
          liveBell.activeShift == activeShiftEnum &&
          liveBell.currentPeriod?.lessonNumber == lesson.lessonNumber

      ClassLessonCard(
        lesson = lesson,
        homeroomRoom = activeSchedule.homeroomRoom,
        isLiveNow = isLiveNow,
        isAdmin = isAdmin,
        strings = strings,
        onEdit = { onOpenEditClassLesson(activeSchedule.className, activeSchedule.shift, lesson) },
        onDelete = { onDeleteClassLesson(activeSchedule.className, safeWeekday, lesson.lessonNumber) },
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TopClassDropdownSelector(
  activeSchedule: ClassSchedule,
  classesForDropdown: List<ClassSchedule>,
  strings: AppStrings,
  onSelectClass: (String) -> Unit,
) {
  var expanded by remember { mutableStateOf(false) }

  ExposedDropdownMenuBox(
    expanded = expanded,
    onExpandedChange = { expanded = !expanded },
    modifier = Modifier.fillMaxWidth().testTag("class_dropdown_box"),
  ) {
    OutlinedTextField(
      value = "${activeSchedule.className}  •  ${activeSchedule.homeroomTeacher}",
      onValueChange = {},
      readOnly = true,
      singleLine = true,
      label = { Text(strings.selectClassLabel) },
      leadingIcon = {
        Icon(
          imageVector = Icons.Filled.Class,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
        )
      },
      trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
      colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
      modifier =
        Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable)
          .fillMaxWidth()
          .testTag("class_dropdown_field"),
    )

    ExposedDropdownMenu(
      expanded = expanded,
      onDismissRequest = { expanded = false },
      modifier = Modifier.heightIn(max = 360.dp).testTag("class_dropdown_menu"),
    ) {
      classesForDropdown.forEach { cls ->
        val isSelected = cls.className == activeSchedule.className
        val shiftText = if (cls.shift == 1) strings.shiftFirst else strings.shiftSecond
        DropdownMenuItem(
          text = {
            Column {
              Text(
                text = "${cls.className} ($shiftText)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
              )
              Text(
                text = "${cls.homeroomTeacher} • ${cls.homeroomRoom}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          },
          trailingIcon = {
            if (isSelected) {
              Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
            }
          },
          onClick = {
            onSelectClass(cls.className)
            expanded = false
          },
          modifier = Modifier.testTag("dropdown_class_${cls.className}"),
        )
      }
    }
  }
}

@Composable
private fun ClassAndHomeroomHeaderCard(
  schedule: ClassSchedule,
  strings: AppStrings,
  onOpenClassPickerDialog: () -> Unit,
) {
  val shiftLabel = if (schedule.shift == 1) strings.shiftFirst else strings.shiftSecond

  ElevatedCard(
    modifier = Modifier.fillMaxWidth().testTag("class_homeroom_card"),
    colors =
      CardDefaults.elevatedCardColors(
        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
      ),
    shape = MaterialTheme.shapes.large,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Surface(
        modifier =
          Modifier.minimumInteractiveComponentSize()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onOpenClassPickerDialog)
            .testTag("selected_class_picker_btn"),
        color = MaterialTheme.colorScheme.primary,
        shape = MaterialTheme.shapes.medium,
      ) {
        Column(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = strings.selectClassLabel,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f),
          )
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = schedule.className,
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onPrimary,
            )
            Icon(
              imageVector = Icons.Filled.ArrowDropDown,
              contentDescription = strings.selectClassLabel,
              tint = MaterialTheme.colorScheme.onPrimary,
              modifier = Modifier.size(20.dp),
            )
          }
          Text(
            text = shiftLabel,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
          )
        }
      }

      VerticalDivider(
        modifier = Modifier.height(62.dp),
        color = MaterialTheme.colorScheme.outlineVariant,
      )

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.School,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = strings.homeroomTeacherLabel,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Text(
          text = schedule.homeroomTeacher,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.testTag("homeroom_teacher_name"),
        )
        if (schedule.homeroomRoom.isNotBlank()) {
          Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(50),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.MeetingRoom,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp),
              )
              Text(
                text = "${strings.roomLabel} ${schedule.homeroomRoom}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ClassLessonCard(
  lesson: ClassLessonItem,
  homeroomRoom: String,
  isLiveNow: Boolean,
  isAdmin: Boolean,
  strings: AppStrings,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val containerColor =
    if (isLiveNow) MaterialTheme.colorScheme.primaryContainer
    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)

  ElevatedCard(
    modifier = Modifier.fillMaxWidth().testTag("class_lesson_card_${lesson.lessonNumber}"),
    colors = CardDefaults.elevatedCardColors(containerColor = containerColor),
    elevation = CardDefaults.elevatedCardElevation(defaultElevation = if (isLiveNow) 3.dp else 0.dp),
    shape = MaterialTheme.shapes.medium,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.Top,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier =
          Modifier.padding(top = 2.dp)
            .size(38.dp)
            .clip(CircleShape)
            .background(
              if (isLiveNow) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.surface
            ),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "${lesson.lessonNumber}",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
          color =
            if (isLiveNow) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.primary,
        )
      }

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.AccessTime,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = lesson.timeRange,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          Row(verticalAlignment = Alignment.CenterVertically) {
            if (isLiveNow) {
              Surface(
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(50),
              ) {
                Text(
                  text = strings.currentLessonTag,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onPrimary,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
              }
            }
            if (isAdmin) {
              IconButton(onClick = onEdit, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(Icons.Filled.Edit, contentDescription = strings.editAction, modifier = Modifier.size(18.dp))
              }
              IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(
                  Icons.Filled.Delete,
                  contentDescription = strings.deleteAction,
                  tint = MaterialTheme.colorScheme.error,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }
        }

        Text(
          text = lesson.subject,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
        )

        if (lesson.slots.isNotEmpty()) {
          HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
          )
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            lesson.slots.forEachIndexed { idx, slot ->
              val teacherDisplay = slot.teacherName ?: strings.homeroomTeacherLabel
              val effectiveRoom =
                slot.room
                  ?: homeroomRoom.takeIf {
                    lesson.slots.size == 1 && lesson.subject.contains("Сынып", ignoreCase = true)
                  }
              val prefix =
                if (lesson.slots.size > 1) "${strings.groupLabel(idx + 1)}: "
                else "${strings.teacherLabel}: "

              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  modifier = Modifier.weight(1f),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp),
                  )
                  Text(
                    text = "$prefix$teacherDisplay",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }

                if (!effectiveRoom.isNullOrBlank()) {
                  Spacer(modifier = Modifier.width(8.dp))
                  Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(8.dp),
                  ) {
                    Text(
                      text = effectiveRoom,
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.SemiBold,
                      color = MaterialTheme.colorScheme.onSecondaryContainer,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
