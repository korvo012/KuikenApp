package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Weekend
import androidx.compose.material.icons.filled.WorkHistory
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.MergedPersonalLesson
import com.example.data.PersonalScheduleHelper
import com.example.data.TeacherProfileHelper
import com.example.model.BellStatus
import com.example.model.SchoolFacts
import com.example.model.TeacherLessonItem
import com.example.model.TeacherSchedule
import com.example.ui.AppStrings
import com.example.ui.IntentHelpers
import com.example.ui.MainUiState
import com.example.ui.theme.LocalResponsiveUiSpec

@Composable
fun TeacherProfileScreen(
  teacher: TeacherSchedule,
  uiState: MainUiState,
  strings: AppStrings,
  canEditTeacher: Boolean,
  selectedWeekdayIndex: Int,
  isFullWeekMode: Boolean,
  isRegistered: Boolean = false,
  isOwnTeacherProfile: Boolean = false,
  activeUserId: String = "",
  onRequireAuth: () -> Unit = {},
  onMoveOrSwapPersonalLesson: (
    sourceItem: MergedPersonalLesson,
    targetDayIndex: Int,
    targetLessonNumber: Int,
    targetShift: Int,
    occupying: MergedPersonalLesson?,
  ) -> Unit = { _, _, _, _, _ -> },
  onResetPersonalSwaps: () -> Unit = {},
  onBack: () -> Unit,
  onToggleScheduleMode: (Boolean) -> Unit,
  onSelectWeekday: (Int) -> Unit,
  onSelectWidgetTeacher: (Int) -> Unit,
  onEditTeacherProfile: (TeacherSchedule) -> Unit,
  onUpsertTeacherLesson: (Int, Int, TeacherLessonItem) -> Unit,
  onDeleteTeacherLesson: (Int, Int, String) -> Unit,
) {
  var showEditLessonDialog by remember { mutableStateOf(false) }
  var editingLessonDayIndex by remember { mutableIntStateOf(0) }
  var editingLessonItem by remember { mutableStateOf<TeacherLessonItem?>(null) }
  var slotPickerSource by remember { mutableStateOf<MergedPersonalLesson?>(null) }

  val personalMerged =
    remember(
      isOwnTeacherProfile,
      activeUserId,
      teacher,
      uiState.personalTempLessons,
      uiState.personalSwaps,
      uiState.firstShiftPeriods,
      uiState.secondShiftPeriods,
    ) {
      if (isOwnTeacherProfile && activeUserId.isNotBlank()) {
        PersonalScheduleHelper.buildMergedPersonalSchedule(
          teacher = teacher,
          userTempLessons = uiState.personalTempLessons.filter { it.userId == activeUserId },
          userSwaps = uiState.personalSwaps.filter { it.userId == activeUserId },
          firstShiftPeriods = uiState.firstShiftPeriods,
          secondShiftPeriods = uiState.secondShiftPeriods,
        )
      } else {
        null
      }
    }

  val displayFullName = TeacherProfileHelper.resolvedFullName(teacher)
  val roomSubtitle =
    teacher.defaultRoom?.takeIf { it.isNotBlank() }?.let { "${strings.roomLabel} $it" }

  FullScreenPageScaffold(
    title = displayFullName,
    subtitle = roomSubtitle,
    backContentDescription = strings.backToTeachersBtn,
    onBack = onBack,
    screenTestTag = "teacher_profile_screen",
    backButtonTestTag = "teacher_detail_back_btn",
    actions = {
      if (canEditTeacher) {
        IconButton(
          onClick = { onEditTeacherProfile(teacher) },
          modifier =
            Modifier.minimumInteractiveComponentSize().testTag("teacher_topbar_edit_btn"),
        ) {
          Icon(
            imageVector = Icons.Filled.Edit,
            contentDescription = strings.editAction,
            tint = MaterialTheme.colorScheme.primary,
          )
        }
      }
    },
  ) {
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item(key = "teacher_detail_header_${teacher.teacherId}") {
        TeacherProfileHeroCard(
          teacher = teacher,
          uiState = uiState,
          isSelectedForWidget = uiState.selectedTeacherId == teacher.teacherId,
          isRegistered = isRegistered,
          canEditTeacher = canEditTeacher,
          strings = strings,
          onRequireAuth = onRequireAuth,
          onPinToWidgetAndReminder = { onSelectWidgetTeacher(teacher.teacherId) },
          onEditTeacher = { onEditTeacherProfile(teacher) },
        )
      }

      item(key = "teacher_bio_${teacher.teacherId}") {
        TeacherBiographyCard(
          teacher = teacher,
          uiState = uiState,
          strings = strings,
        )
      }

      item(key = "teacher_contact_${teacher.teacherId}") {
        TeacherContactCard(
          teacher = teacher,
          facts = uiState.schoolFacts,
          uiState = uiState,
          strings = strings,
          canEditTeacher = canEditTeacher,
          onEditTeacher = { onEditTeacherProfile(teacher) },
        )
      }

      item(key = "teacher_schedule_header_${teacher.teacherId}") {
        TeacherFullScheduleControls(
          uiState = uiState,
          strings = strings,
          isFullWeekMode = isFullWeekMode,
          onToggleScheduleMode = onToggleScheduleMode,
        )
      }

      if (personalMerged != null && personalMerged.conflictCount > 0) {
        item(key = "teacher_personal_conflict_${teacher.teacherId}") {
          ElevatedCard(
            modifier = Modifier.fillMaxWidth().testTag("teacher_personal_conflict_card"),
            colors =
              CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.errorContainer
              ),
            shape = MaterialTheme.shapes.medium,
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalAlignment = Alignment.Top,
            ) {
              Icon(
                imageVector = Icons.Filled.Warning,
                contentDescription = strings.tempConflictBannerTitle,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(22.dp),
              )
              Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  text = strings.tempConflictBannerTitle,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onErrorContainer,
                )
                Text(
                  text = strings.tempConflictBannerMsg(personalMerged.conflictCount),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onErrorContainer,
                )
              }
            }
          }
        }
      }

      if (personalMerged != null && personalMerged.hasPersonalMoves) {
        item(key = "teacher_personal_reset_${teacher.teacherId}") {
          OutlinedButton(
            onClick = onResetPersonalSwaps,
            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("teacher_reset_swaps_btn"),
          ) {
            Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(strings.tempResetMovesBtn)
          }
        }
      }

  if (isFullWeekMode) {
    if (uiState.liveBell.status == BellStatus.WEEKEND) {
      item(key = "teacher_full_week_weekend_banner") {
        val todayIndex = selectedWeekdayIndex.coerceIn(5, 6)
        val todayName = strings.weekdayFullNames.getOrElse(todayIndex) { "" }
        ElevatedCard(
          modifier = Modifier.fillMaxWidth().testTag("teacher_weekend_card"),
          colors =
            CardDefaults.elevatedCardColors(
              containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
            ),
          shape = MaterialTheme.shapes.large,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Weekend,
              contentDescription = strings.weekendLabel,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(24.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "$todayName — ${strings.weekendLabel}",
                style = MaterialTheme.typography.titleSmall,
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
        }
      }
    }

    for (dayIndex in 0..4) {
      val dayName = strings.weekdayFullNames.getOrElse(dayIndex) { "" }
      val mergedDayLessons = personalMerged?.days?.getOrElse(dayIndex) { emptyList() }
      val dayLessons = teacher.days.getOrElse(dayIndex) { emptyList() }
      val countForHeader = mergedDayLessons?.size ?: dayLessons.size
      val isTodayHighlight =
        uiState.liveBell.status != BellStatus.WEEKEND && selectedWeekdayIndex == dayIndex

      item(key = "teacher_week_day_header_${teacher.teacherId}_$dayIndex") {
        TeacherWeekDayHeaderBar(
          dayIndex = dayIndex,
          dayName = dayName,
          lessonCount = countForHeader,
          isHighlighted = isTodayHighlight,
          isAdmin = uiState.isAdmin,
          strings = strings,
          onAddLesson = {
            editingLessonDayIndex = dayIndex
            editingLessonItem = null
            showEditLessonDialog = true
          },
        )
      }

      if (countForHeader == 0) {
        item(key = "teacher_week_day_empty_${teacher.teacherId}_$dayIndex") {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
            shape = MaterialTheme.shapes.medium,
          ) {
            Text(
              text = strings.noLessonsDayMsg,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            )
          }
        }
      } else if (mergedDayLessons != null) {
        items(mergedDayLessons, key = { "pm_full_${dayIndex}_${it.key}_${it.lesson.shift}_${it.lesson.lessonNumber}" }) { item ->
          MergedPersonalLessonCard(
            item = item,
            strings = strings,
            onMoveOrSwap = { slotPickerSource = item },
          )
        }
      } else {
        items(dayLessons, key = { "full_${dayIndex}_${it.id}" }) { lesson ->
          TeacherLessonRowCard(
            lesson = lesson,
            isAdmin = uiState.isAdmin,
            strings = strings,
            onEdit = {
              editingLessonDayIndex = dayIndex
              editingLessonItem = lesson
              showEditLessonDialog = true
            },
            onDelete = { onDeleteTeacherLesson(teacher.teacherId, dayIndex, lesson.id) },
          )
        }
      }
    }
  } else {
    val safeWeekday = selectedWeekdayIndex.coerceIn(0, 6)
    val isWeekendDay = safeWeekday >= 5
    val mergedDayLessons =
      if (!isWeekendDay && personalMerged != null) personalMerged.days.getOrElse(safeWeekday) { emptyList() }
      else null
    val dayLessons =
      if (!isWeekendDay) teacher.days.getOrElse(safeWeekday) { emptyList() } else emptyList()
    val effectiveDayCount = mergedDayLessons?.size ?: dayLessons.size

    item(key = "teacher_detail_weekdays") {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LazyRow(
          modifier = Modifier.fillMaxWidth().testTag("teacher_weekday_row"),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          items(strings.weekdayShortNames.size, key = { "twd_$it" }) { idx ->
            val shortName = strings.weekdayShortNames[idx]
            val isSelected = safeWeekday == idx
            val isSatOrSun = idx >= 5
            FilterChip(
              selected = isSelected,
              onClick = { onSelectWeekday(idx) },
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
              modifier = Modifier.minimumInteractiveComponentSize(),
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
                else strings.lessonCountLabel(effectiveDayCount),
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

    if (uiState.isAdmin && !isWeekendDay) {
      item(key = "admin_add_teacher_lesson_row") {
        FilledTonalButton(
          onClick = {
            editingLessonDayIndex = safeWeekday
            editingLessonItem = null
            showEditLessonDialog = true
          },
          modifier =
            Modifier.fillMaxWidth()
              .minimumInteractiveComponentSize()
              .testTag("admin_add_teacher_lesson_btn"),
        ) {
          Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = strings.adminAddTeacherLessonBtn,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }

    if (isWeekendDay) {
      item(key = "teacher_weekend_notice") {
        val dayFull = strings.weekdayFullNames.getOrElse(safeWeekday) { "" }
        ElevatedCard(
          modifier = Modifier.fillMaxWidth().testTag("teacher_weekend_card"),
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
    } else if (effectiveDayCount == 0) {
      item(key = "teacher_empty_day") {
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
    } else if (mergedDayLessons != null) {
      items(mergedDayLessons, key = { "pm_day_${it.key}_${it.lesson.shift}_${it.lesson.lessonNumber}" }) { item ->
        MergedPersonalLessonCard(
          item = item,
          strings = strings,
          onMoveOrSwap = { slotPickerSource = item },
        )
      }
    } else {
      items(dayLessons, key = { it.id }) { lesson ->
        TeacherLessonRowCard(
          lesson = lesson,
          isAdmin = uiState.isAdmin,
          strings = strings,
          onEdit = {
            editingLessonDayIndex = safeWeekday
            editingLessonItem = lesson
            showEditLessonDialog = true
          },
          onDelete = { onDeleteTeacherLesson(teacher.teacherId, safeWeekday, lesson.id) },
        )
      }
    }
  }
    }
  }

  if (showEditLessonDialog && uiState.isAdmin) {
    EditTeacherLessonDialog(
      initial = editingLessonItem,
      teacherDefaultRoom = teacher.defaultRoom,
      firstShiftPeriods = uiState.firstShiftPeriods,
      secondShiftPeriods = uiState.secondShiftPeriods,
      strings = strings,
      onDismiss = { showEditLessonDialog = false },
      onSave = { savedLesson ->
        onUpsertTeacherLesson(teacher.teacherId, editingLessonDayIndex, savedLesson)
        showEditLessonDialog = false
      },
    )
  }

  val pickingSource = slotPickerSource
  if (pickingSource != null && personalMerged != null) {
    PersonalSlotPickerDialog(
      sourceItem = pickingSource,
      mergedSchedule = personalMerged,
      firstShiftPeriods = uiState.firstShiftPeriods,
      secondShiftPeriods = uiState.secondShiftPeriods,
      strings = strings,
      onPickSlot = { targetDay, targetNum, targetShift, occupying ->
        onMoveOrSwapPersonalLesson(pickingSource, targetDay, targetNum, targetShift, occupying)
        slotPickerSource = null
      },
      onDismiss = { slotPickerSource = null },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TeacherProfileHeroCard(
  teacher: TeacherSchedule,
  uiState: MainUiState,
  isSelectedForWidget: Boolean,
  isRegistered: Boolean,
  canEditTeacher: Boolean,
  strings: AppStrings,
  onRequireAuth: () -> Unit,
  onPinToWidgetAndReminder: () -> Unit,
  onEditTeacher: () -> Unit,
) {
  val spec = LocalResponsiveUiSpec.current
  val displayFullName = TeacherProfileHelper.resolvedFullName(teacher)
  val initials = TeacherProfileHelper.initials(displayFullName)
  val experienceDisplay = TeacherProfileHelper.resolvedExperience(teacher, uiState.language)
  val subjects = teacher.taughtSubjects

  val heroBrush =
    Brush.linearGradient(
      colors =
        listOf(
          MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f),
          MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
        )
    )

  ElevatedCard(
    modifier = Modifier.fillMaxWidth().testTag("teacher_detail_header"),
    shape = MaterialTheme.shapes.large,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().background(heroBrush).padding(spec.cardPadding),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Surface(
          color = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f),
          shape = RoundedCornerShape(50),
        ) {
          Text(
            text = "#${teacher.teacherId}",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          if (!teacher.linkedUserId.isNullOrBlank()) {
            Surface(
              color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
              shape = RoundedCornerShape(50),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.VerifiedUser,
                  contentDescription = strings.iinMergedBadge,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(14.dp),
                )
                Text(
                  text = strings.iinMergedBadge,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.primary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
          if (canEditTeacher) {
            IconButton(
              onClick = onEditTeacher,
              modifier =
                Modifier.minimumInteractiveComponentSize().testTag("teacher_hero_edit_btn"),
            ) {
              Icon(Icons.Filled.Edit, contentDescription = strings.editAction)
            }
          }
        }
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Box(
          modifier =
            Modifier.size(if (spec.isNarrowPhone) 54.dp else 60.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.primary),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = initials,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onPrimary,
          )
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = displayFullName,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
          )
          if (displayFullName != teacher.teacherName) {
            Text(
              text = teacher.teacherName,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
            )
          }

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            if (!experienceDisplay.isNullOrBlank()) {
              TeacherBadgeChip(
                icon = Icons.Filled.WorkHistory,
                text = experienceDisplay,
              )
            }
            if (!teacher.defaultRoom.isNullOrBlank()) {
              TeacherBadgeChip(
                icon = Icons.Filled.MeetingRoom,
                text = "${strings.roomLabel} ${teacher.defaultRoom}",
              )
            }
            if (!teacher.homeroomClass.isNullOrBlank()) {
              TeacherBadgeChip(
                icon = Icons.Filled.School,
                text = strings.teacherHomeroomBadge(teacher.homeroomClass),
              )
            }
            TeacherBadgeChip(
              icon = Icons.Filled.Schedule,
              text = strings.teacherHoursPerWeek(teacher.totalWeeklyLessons),
            )
          }
        }
      }

      if (subjects.isNotEmpty()) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          subjects.forEach { subj ->
            Surface(
              color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
              shape = RoundedCornerShape(10.dp),
            ) {
              Text(
                text = subj,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              )
            }
          }
        }
      }

      if (isRegistered) {
        FilledTonalButton(
          onClick = onPinToWidgetAndReminder,
          modifier =
            Modifier.fillMaxWidth()
              .minimumInteractiveComponentSize()
              .testTag("select_teacher_for_widget_btn"),
        ) {
          if (isSelectedForWidget) {
            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = strings.activeWidgetTeacherBadge,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          } else {
            Icon(
              Icons.Filled.NotificationsActive,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = strings.setForWidgetReminderBtn,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      } else {
        OutlinedButton(
          onClick = onRequireAuth,
          modifier =
            Modifier.fillMaxWidth()
              .minimumInteractiveComponentSize()
              .testTag("select_teacher_for_widget_locked_btn"),
        ) {
          Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = strings.lockedGoToAuthBtn,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@Composable
private fun TeacherBadgeChip(icon: ImageVector, text: String) {
  Surface(
    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
    shape = RoundedCornerShape(8.dp),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(14.dp),
      )
      Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TeacherBiographyCard(
  teacher: TeacherSchedule,
  uiState: MainUiState,
  strings: AppStrings,
) {
  val spec = LocalResponsiveUiSpec.current
  val bioText = TeacherProfileHelper.resolvedBiography(teacher, uiState.language)
  val taughtClasses = teacher.taughtClasses

  ElevatedCard(
    modifier = Modifier.fillMaxWidth().testTag("teacher_bio_card"),
    colors =
      CardDefaults.elevatedCardColors(
        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.36f)
      ),
    shape = MaterialTheme.shapes.large,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(spec.cardPadding),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.Badge,
          contentDescription = strings.teacherBioTitle,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(20.dp),
        )
        Text(
          text = strings.teacherBioTitle,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
        )
      }

      Text(
        text = bioText,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )

      if (taughtClasses.isNotEmpty()) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
        Text(
          text = strings.teacherClassesLabel,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          fontWeight = FontWeight.SemiBold,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          taughtClasses.forEach { cls ->
            Surface(
              color = MaterialTheme.colorScheme.secondaryContainer,
              shape = RoundedCornerShape(8.dp),
            ) {
              Text(
                text = cls,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun TeacherContactCard(
  teacher: TeacherSchedule,
  facts: SchoolFacts,
  uiState: MainUiState,
  strings: AppStrings,
  canEditTeacher: Boolean,
  onEditTeacher: () -> Unit,
) {
  val context = LocalContext.current
  val spec = LocalResponsiveUiSpec.current

  val fullNameDisplay = TeacherProfileHelper.resolvedFullName(teacher)
  val experienceDisplay =
    TeacherProfileHelper.resolvedExperience(teacher, uiState.language)
      ?: strings.profileNotSpecified
  val phoneDisplay = TeacherProfileHelper.resolvedPhone(teacher, facts)
  val phoneDial = TeacherProfileHelper.resolvedPhoneDial(teacher, facts)
  val emailAddress = TeacherProfileHelper.resolvedEmail(teacher, facts)
  val phoneSubtitle =
    if (TeacherProfileHelper.hasDirectPhone(teacher)) strings.teacherDirectPhoneNote
    else strings.teacherReceptionPhoneNote
  val rawIin = TeacherProfileHelper.normalizeIin(teacher.iin.orEmpty())
  val iinDisplay =
    when {
      rawIin.length != 12 -> strings.profileNotSpecified
      canEditTeacher -> rawIin
      else -> TeacherProfileHelper.maskIin(rawIin)
    }
  val officeText =
    listOfNotNull(
      teacher.defaultRoom?.takeIf { it.isNotBlank() }?.let { "${strings.roomLabel} $it" },
      facts.address.get(uiState.language),
    ).joinToString(" • ")

  ElevatedCard(
    modifier = Modifier.fillMaxWidth().testTag("teacher_contact_card"),
    colors =
      CardDefaults.elevatedCardColors(
        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.36f)
      ),
    shape = MaterialTheme.shapes.large,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(spec.cardPadding),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.ContactPhone,
          contentDescription = strings.teacherContactTitle,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(20.dp),
        )
        Text(
          text = strings.teacherContactTitle,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
        )
      }

      TeacherContactRow(
        icon = Icons.Filled.Person,
        label = strings.teacherFullNameLabel,
        value = fullNameDisplay,
        onClick = {},
      )
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

      TeacherContactRow(
        icon = Icons.Filled.WorkHistory,
        label = strings.teacherExperienceLabel,
        value = experienceDisplay,
        onClick = {},
      )
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

      TeacherContactRow(
        icon = Icons.Filled.Call,
        label = phoneSubtitle,
        value = phoneDisplay,
        onClick = { IntentHelpers.dialPhone(context, phoneDial, strings.noAppError) },
      )
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

      TeacherContactRow(
        icon = Icons.Filled.Email,
        label = strings.emailAction,
        value = emailAddress,
        onClick = {
          IntentHelpers.sendEmail(
            context = context,
            email = emailAddress,
            subject = "${facts.shortName.get(uiState.language)} — $fullNameDisplay",
            errorMsg = strings.noAppError,
          )
        },
      )
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

      TeacherContactRow(
        icon = Icons.Filled.Fingerprint,
        label = strings.teacherIinLabel,
        value = iinDisplay,
        onClick = {},
      )
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

      TeacherContactRow(
        icon = Icons.Filled.LocationOn,
        label = strings.teacherSchoolOfficeLabel,
        value = officeText,
        onClick = { IntentHelpers.openGeoMap(context, facts.geoUri, strings.noAppError) },
      )

      if (!teacher.linkedUserId.isNullOrBlank()) {
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
          shape = RoundedCornerShape(8.dp),
          modifier = Modifier.fillMaxWidth().testTag("teacher_iin_merged_badge"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.VerifiedUser,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = strings.iinMergedBadge,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = { IntentHelpers.dialPhone(context, phoneDial, strings.noAppError) },
          modifier =
            Modifier.weight(1f)
              .minimumInteractiveComponentSize()
              .testTag("teacher_call_btn"),
        ) {
          Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = strings.callAction,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        FilledTonalButton(
          onClick = {
            IntentHelpers.sendEmail(
              context = context,
              email = emailAddress,
              subject = "${facts.shortName.get(uiState.language)} — $fullNameDisplay",
              errorMsg = strings.noAppError,
            )
          },
          modifier =
            Modifier.weight(1f)
              .minimumInteractiveComponentSize()
              .testTag("teacher_email_btn"),
        ) {
          Icon(Icons.Filled.Email, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = strings.emailAction,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      if (canEditTeacher) {
        FilledTonalButton(
          onClick = onEditTeacher,
          modifier =
            Modifier.fillMaxWidth()
              .minimumInteractiveComponentSize()
              .testTag("teacher_edit_profile_btn"),
        ) {
          Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = strings.fillOrEditTeacherProfileBtn,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@Composable
private fun TeacherContactRow(
  icon: ImageVector,
  label: String,
  value: String,
  onClick: () -> Unit,
) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .minimumInteractiveComponentSize()
        .clip(MaterialTheme.shapes.small)
        .clickable(onClick = onClick)
        .padding(vertical = 4.dp, horizontal = 2.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Surface(
      color = MaterialTheme.colorScheme.primaryContainer,
      shape = CircleShape,
      modifier = Modifier.size(36.dp),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = icon,
          contentDescription = label,
          tint = MaterialTheme.colorScheme.onPrimaryContainer,
          modifier = Modifier.size(18.dp),
        )
      }
    }
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}

@Composable
private fun TeacherFullScheduleControls(
  uiState: MainUiState,
  strings: AppStrings,
  isFullWeekMode: Boolean,
  onToggleScheduleMode: (Boolean) -> Unit,
) {
  Column(
    modifier = Modifier.fillMaxWidth().testTag("teacher_full_schedule_section"),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = Icons.Filled.CalendarMonth,
        contentDescription = strings.teacherFullScheduleTitle,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(20.dp),
      )
      Text(
        text = strings.teacherFullScheduleTitle,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.weight(1f),
      )
      if (uiState.liveBell.status == BellStatus.WEEKEND) {
        Surface(
          color = MaterialTheme.colorScheme.tertiaryContainer,
          shape = RoundedCornerShape(50),
        ) {
          Text(
            text = strings.weekendShortBadge,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onTertiaryContainer,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }
    }

    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
      SegmentedButton(
        selected = isFullWeekMode,
        onClick = { onToggleScheduleMode(true) },
        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
        modifier =
          Modifier.minimumInteractiveComponentSize().testTag("teacher_schedule_mode_full"),
      ) {
        Text(
          text = strings.scheduleModeFullWeek,
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Ellipsis,
        )
      }
      SegmentedButton(
        selected = !isFullWeekMode,
        onClick = { onToggleScheduleMode(false) },
        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
        modifier =
          Modifier.minimumInteractiveComponentSize().testTag("teacher_schedule_mode_day"),
      ) {
        Text(
          text = strings.scheduleModeByDay,
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun TeacherWeekDayHeaderBar(
  dayIndex: Int,
  dayName: String,
  lessonCount: Int,
  isHighlighted: Boolean,
  isAdmin: Boolean,
  strings: AppStrings,
  onAddLesson: () -> Unit,
) {
  Surface(
    color =
      if (isHighlighted) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
      else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.48f),
    shape = MaterialTheme.shapes.medium,
    modifier = Modifier.fillMaxWidth().padding(top = if (dayIndex == 0) 2.dp else 6.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = dayName,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color =
          if (isHighlighted) MaterialTheme.colorScheme.onPrimaryContainer
          else MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier.weight(1f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
        shape = RoundedCornerShape(50),
      ) {
        Text(
          text = strings.lessonCountLabel(lessonCount),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
          maxLines = 1,
          softWrap = false,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
      }
      if (isAdmin) {
        IconButton(
          onClick = onAddLesson,
          modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
          Icon(
            imageVector = Icons.Filled.Add,
            contentDescription = strings.adminAddTeacherLessonBtn,
            tint = MaterialTheme.colorScheme.primary,
          )
        }
      }
    }
  }
}

@Composable
private fun TeacherLessonRowCard(
  lesson: TeacherLessonItem,
  isAdmin: Boolean,
  strings: AppStrings,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  ElevatedCard(
    modifier = Modifier.fillMaxWidth().testTag("teacher_lesson_${lesson.id}"),
    colors =
      CardDefaults.elevatedCardColors(
        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
      ),
    shape = MaterialTheme.shapes.medium,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier = Modifier.size(36.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surface),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "${lesson.lessonNumber}",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.primary,
        )
      }

      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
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
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
        Text(
          text = "${lesson.className} • ${lesson.subject}",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }

      if (!lesson.room.isNullOrBlank()) {
        Surface(
          color = MaterialTheme.colorScheme.secondaryContainer,
          shape = RoundedCornerShape(8.dp),
        ) {
          Text(
            text = lesson.room,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }

      if (isAdmin) {
        IconButton(onClick = onEdit, modifier = Modifier.minimumInteractiveComponentSize()) {
          Icon(
            Icons.Filled.Edit,
            contentDescription = strings.editAction,
            modifier = Modifier.size(18.dp),
          )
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
}
