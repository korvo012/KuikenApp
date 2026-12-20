package com.example.ui.screens

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.core.content.ContextCompat
import com.example.data.DailyLessonRunStatus
import com.example.data.DailyWidgetLessonEntry
import com.example.data.PersonalScheduleHelper
import com.example.model.BellPeriod
import com.example.model.PersonalLessonSwapOverride
import com.example.model.PersonalTempLesson
import com.example.model.ShortTermPlanItem
import com.example.model.TeacherSchedule
import com.example.ui.AppStrings
import com.example.ui.theme.LocalResponsiveUiSpec
import com.example.widget.KuikenDailyLessonWidgetReceiver
import java.util.Calendar

@Composable
internal fun PersonalScheduleTabContent(
  activeUserId: String,
  matchedTeacher: TeacherSchedule?,
  allTeachers: List<TeacherSchedule>,
  tempLessons: List<PersonalTempLesson>,
  userSwaps: List<PersonalLessonSwapOverride>,
  shortTermPlans: List<ShortTermPlanItem>,
  firstShiftPeriods: List<BellPeriod>,
  secondShiftPeriods: List<BellPeriod>,
  lockScreenWidgetEnabled: Boolean,
  strings: AppStrings,
  onSelectPersonalTeacher: (Int?) -> Unit,
  onToggleLockScreenWidget: (Boolean) -> Unit,
  onOpenTempScheduleTab: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val spec = LocalResponsiveUiSpec.current
  val nowCal = remember { Calendar.getInstance() }
  val todayWeekday =
    remember(nowCal) {
      PersonalScheduleHelper.weekdayIndexForIso(PersonalScheduleHelper.todayIso(nowCal))
    }
  var selectedWeekday by rememberSaveable {
    mutableIntStateOf(if (todayWeekday in 0..4) todayWeekday else 0)
  }
  var showTeacherPickerDialog by rememberSaveable { mutableStateOf(false) }

  val dayOffsetForSelectedWeekday =
    remember(todayWeekday, selectedWeekday) {
      if (todayWeekday in 0..4) selectedWeekday - todayWeekday else (7 - todayWeekday) + selectedWeekday
    }

  val userTemps =
    remember(tempLessons, activeUserId) {
      tempLessons.filter { it.userId == activeUserId }
    }

  val dailySummary =
    remember(
      matchedTeacher,
      userTemps,
      userSwaps,
      shortTermPlans,
      activeUserId,
      firstShiftPeriods,
      secondShiftPeriods,
      dayOffsetForSelectedWeekday,
    ) {
      PersonalScheduleHelper.buildDailyLessonsWithTopicsAndStatus(
        teacher = matchedTeacher,
        userTempLessons = userTemps,
        userSwaps = userSwaps,
        allShortTermPlans = shortTermPlans,
        userId = activeUserId,
        firstShiftPeriods = firstShiftPeriods,
        secondShiftPeriods = secondShiftPeriods,
        dayOffset = dayOffsetForSelectedWeekday,
        nowCalendar = Calendar.getInstance(),
      )
    }

  val notificationPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      if (granted) {
        onToggleLockScreenWidget(true)
      } else {
        Toast.makeText(context, strings.lockScreenWidgetPermissionNote, Toast.LENGTH_LONG).show()
      }
    }

  LazyColumn(
    modifier = modifier.fillMaxWidth().testTag("personal_schedule_tab_list"),
    contentPadding = PaddingValues(horizontal = spec.horizontalPadding, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // 1. Teacher Selection Card (Мұғалімдер тізімінен таңдау)
    item(key = "teacher_selector_card") {
      ElevatedCard(
        shape = MaterialTheme.shapes.large,
        colors =
          CardDefaults.elevatedCardColors(
            containerColor =
              if (matchedTeacher != null) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
              else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
          ),
        modifier = Modifier.fillMaxWidth().testTag("personal_teacher_card"),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(38.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Filled.Person,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onPrimary,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = matchedTeacher?.teacherName ?: strings.personalSchedulePickTeacherTitle,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              val subInfo =
                if (matchedTeacher != null) {
                  buildList {
                    matchedTeacher.homeroomClass?.takeIf { it.isNotBlank() }?.let {
                      add(strings.teacherHomeroomBadge(it))
                    }
                    val subjectsText =
                      matchedTeacher.taughtSubjects.take(2).joinToString(", ")
                    if (subjectsText.isNotBlank()) add(subjectsText)
                    add(strings.teacherHoursPerWeek(matchedTeacher.totalWeeklyLessons))
                  }.joinToString(" • ")
                } else {
                  strings.personalSchedulePickTeacherSubtitle
                }
              Text(
                text = subInfo,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Button(
              onClick = { showTeacherPickerDialog = true },
              modifier =
                Modifier.weight(1f)
                  .minimumInteractiveComponentSize()
                  .testTag("personal_pick_teacher_btn"),
            ) {
              Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text =
                  if (matchedTeacher != null) strings.personalScheduleChangeTeacherBtn
                  else strings.personalScheduleChooseTeacherBtn,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
              )
            }

            OutlinedButton(
              onClick = onOpenTempScheduleTab,
              modifier =
                Modifier.minimumInteractiveComponentSize().testTag("personal_go_temp_btn"),
            ) {
              Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = strings.profileTabTempSchedule,
                maxLines = 1,
                softWrap = false,
              )
            }
          }

          val activeTempCount =
            dailySummary.entries.count { it.item.isTemporary } +
              userTemps.count { !PersonalScheduleHelper.isExpiredBefore(PersonalScheduleHelper.todayIso(), it.endDateIso) }
                .takeIf { it > 0 && dailySummary.entries.none { e -> e.item.isTemporary } }
                .let { it ?: 0 }
          if (userTemps.isNotEmpty()) {
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.75f),
              modifier = Modifier.fillMaxWidth().testTag("personal_temp_merged_badge"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.SwapHoriz,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onTertiaryContainer,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text =
                    strings.personalScheduleTempMergedBadge(
                      activeTempCount.coerceAtLeast(userTemps.size)
                    ),
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
              }
            }
          }
        }
      }
    }

    // 2. Lock Screen + Daily Widget Pin Card
    item(key = "lock_screen_and_widget_card") {
      ElevatedCard(
        shape = MaterialTheme.shapes.large,
        colors =
          CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
          ),
        modifier = Modifier.fillMaxWidth().testTag("personal_lock_screen_card"),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Lock,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = strings.personalScheduleLockScreenCardTitle,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = strings.personalScheduleLockScreenCardSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = lockScreenWidgetEnabled,
              onCheckedChange = { wantEnable ->
                if (!wantEnable) {
                  onToggleLockScreenWidget(false)
                } else if (
                  Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(
                      context,
                      Manifest.permission.POST_NOTIFICATIONS,
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                  notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                  onToggleLockScreenWidget(true)
                }
              },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("personal_lock_screen_switch"),
            )
          }

          FilledTonalButton(
            onClick = {
              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val mgr = context.getSystemService(AppWidgetManager::class.java)
                val provider = ComponentName(context, KuikenDailyLessonWidgetReceiver::class.java)
                if (mgr != null && mgr.isRequestPinAppWidgetSupported) {
                  mgr.requestPinAppWidget(provider, null, null)
                } else {
                  Toast.makeText(context, strings.pinWidgetHint, Toast.LENGTH_LONG).show()
                }
              } else {
                Toast.makeText(context, strings.pinWidgetHint, Toast.LENGTH_LONG).show()
              }
            },
            modifier =
              Modifier.fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("personal_pin_daily_widget_btn"),
          ) {
            Icon(Icons.Filled.Widgets, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = strings.personalSchedulePinDailyWidgetBtn,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }

    // 3. Weekday Selector & Date Header
    item(key = "weekday_selector_row") {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = strings.personalScheduleTitle,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Surface(
            shape = RoundedCornerShape(8.dp),
            color =
              if (dayOffsetForSelectedWeekday == 0) MaterialTheme.colorScheme.primaryContainer
              else MaterialTheme.colorScheme.surfaceVariant,
          ) {
            Text(
              text =
                PersonalScheduleHelper.formatDisplayDate(dailySummary.targetDateIso) +
                  if (dayOffsetForSelectedWeekday == 0) " • ${strings.dailyWidgetTodayChip}" else "",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              color =
                if (dayOffsetForSelectedWeekday == 0) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
        }

        val chipColors =
          FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
          )
        LazyRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          items((0..4).toList(), key = { "wd_$it" }) { idx ->
            FilterChip(
              selected = selectedWeekday == idx,
              onClick = { selectedWeekday = idx },
              colors = chipColors,
              label = {
                Text(
                  text = strings.weekdayShortNames.getOrElse(idx) { "" },
                  maxLines = 1,
                  softWrap = false,
                )
              },
              modifier =
                Modifier.minimumInteractiveComponentSize().testTag("personal_wd_chip_$idx"),
            )
          }
        }
      }
    }

    // 4. Live Status Banner when viewing Today
    if (dayOffsetForSelectedWeekday == 0 && dailySummary.entries.isNotEmpty()) {
      item(key = "live_status_banner") {
        val active = dailySummary.activeEntry
        val next = dailySummary.nextEntry
        val bannerBg =
          when {
            active != null -> MaterialTheme.colorScheme.primary
            next != null -> MaterialTheme.colorScheme.primaryContainer
            else -> MaterialTheme.colorScheme.surfaceVariant
          }
        val bannerFg =
          when {
            active != null -> MaterialTheme.colorScheme.onPrimary
            next != null -> MaterialTheme.colorScheme.onPrimaryContainer
            else -> MaterialTheme.colorScheme.onSurfaceVariant
          }
        val text =
          when {
            active != null ->
              "▶ ${active.item.lesson.lessonNumber}. ${active.item.lesson.subject} — ${strings.dailyWidgetLessonRunning(active.minutesRemaining)}"
            next != null ->
              "⏳ ${strings.nextLessonPrefix}: ${next.item.lesson.lessonNumber}. ${next.item.lesson.subject} (${strings.dailyWidgetLessonUpcoming(next.minutesUntilStart)})"
            else -> "✓ ${strings.afterSchoolLabel} (${dailySummary.finishedCount}/${dailySummary.entries.size})"
          }
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = bannerBg,
          modifier = Modifier.fillMaxWidth().testTag("personal_live_status_banner"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector =
                when {
                  active != null -> Icons.Filled.PlayCircle
                  next != null -> Icons.Filled.Schedule
                  else -> Icons.Filled.CheckCircle
                },
              contentDescription = null,
              tint = bannerFg,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = text,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = bannerFg,
            )
          }
        }
      }
    }

    // 5. Daily Merged Lessons List + КТЖ Topic under each lesson
    if (dailySummary.entries.isEmpty() && dailySummary.unmatchedDayKtzhPlans.isEmpty()) {
      item(key = "empty_personal_lessons") {
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text =
                if (matchedTeacher == null) strings.personalSchedulePickTeacherSubtitle
                else strings.noLessonsDayMsg,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    } else {
      items(dailySummary.entries, key = { it.item.key }) { entry ->
        PersonalScheduleLessonWithTopicCard(
          entry = entry,
          isToday = dayOffsetForSelectedWeekday == 0,
          strings = strings,
        )
      }

      if (dailySummary.unmatchedDayKtzhPlans.isNotEmpty()) {
        item(key = "unmatched_ktzh_header") {
          Text(
            text = strings.kmzhUnmatchedWidgetSection,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 6.dp),
          )
        }
        items(dailySummary.unmatchedDayKtzhPlans, key = { "unmatched_ktzh_${it.id}" }) { plan ->
          val displayTitle =
            PersonalScheduleHelper.formatKtzhDisplayTitle(
              className = plan.className,
              subject = plan.subject,
              customTitle = plan.customTitle,
              unspecifiedClassLabel = strings.kmzhClassUnspecified,
            )
          ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            colors =
              CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
              ),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                if (plan.className.isNotBlank()) {
                  Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = RoundedCornerShape(6.dp),
                  ) {
                    Text(
                      text = PersonalScheduleHelper.formatKtzhClassLabelForTile(plan.className),
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onPrimary,
                      modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                  }
                }
                Text(
                  text = displayTitle,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Text(
                text = strings.dailyWidgetTopicPrefix(plan.topic),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
              )
            }
          }
        }
      }
    }
  }

  if (showTeacherPickerDialog) {
    TeacherFromListPickerDialog(
      allTeachers = allTeachers,
      currentTeacherId = matchedTeacher?.teacherId,
      strings = strings,
      onSelectTeacher = { tid ->
        onSelectPersonalTeacher(tid)
        showTeacherPickerDialog = false
      },
      onDismiss = { showTeacherPickerDialog = false },
    )
  }
}

@Composable
private fun PersonalScheduleLessonWithTopicCard(
  entry: DailyWidgetLessonEntry,
  isToday: Boolean,
  strings: AppStrings,
) {
  val item = entry.item
  val lesson = item.lesson
  val isActive = isToday && entry.runStatus == DailyLessonRunStatus.ACTIVE
  val cardBorder =
    if (isActive) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
    else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

  Surface(
    shape = MaterialTheme.shapes.medium,
    color =
      when {
        isActive -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        item.isTemporary -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f)
        else -> MaterialTheme.colorScheme.surface
      },
    border = cardBorder,
    modifier = Modifier.fillMaxWidth().testTag("personal_lesson_card_${lesson.lessonNumber}"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        val statusText =
          when (entry.runStatus) {
            DailyLessonRunStatus.ACTIVE -> strings.dailyWidgetLessonRunning(entry.minutesRemaining)
            DailyLessonRunStatus.PAST -> strings.dailyWidgetLessonFinished
            DailyLessonRunStatus.UPCOMING ->
              if (isToday && entry.minutesUntilStart in 1..60) {
                strings.dailyWidgetLessonUpcoming(entry.minutesUntilStart)
              } else {
                strings.dailyWidgetLessonUpcomingBadge
              }
          }
        val statusBg =
          when (entry.runStatus) {
            DailyLessonRunStatus.ACTIVE -> MaterialTheme.colorScheme.primary
            DailyLessonRunStatus.PAST -> MaterialTheme.colorScheme.secondaryContainer
            DailyLessonRunStatus.UPCOMING -> MaterialTheme.colorScheme.surfaceVariant
          }
        val statusFg =
          when (entry.runStatus) {
            DailyLessonRunStatus.ACTIVE -> MaterialTheme.colorScheme.onPrimary
            DailyLessonRunStatus.PAST -> MaterialTheme.colorScheme.onSecondaryContainer
            DailyLessonRunStatus.UPCOMING -> MaterialTheme.colorScheme.onSurfaceVariant
          }

        Surface(shape = RoundedCornerShape(6.dp), color = statusBg) {
          Text(
            text = statusText,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = statusFg,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
          )
        }

        Text(
          text = "${lesson.lessonNumber} • ${lesson.timeRange}",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.weight(1f),
        )

        if (item.isTemporary) {
          Surface(
            shape = RoundedCornerShape(6.dp),
            color = MaterialTheme.colorScheme.tertiaryContainer,
          ) {
            Text(
              text = strings.tempBadgeShort,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onTertiaryContainer,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
          }
        }
      }

      Text(
        text = "${lesson.className} • ${lesson.subject}",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      )

      val roomInfo = lesson.room?.takeIf { it.isNotBlank() }?.let { "${strings.roomLabel}: $it" }
      if (roomInfo != null) {
        Text(
          text = roomInfo,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      // КТЖ Topic directly under the subject
      Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
          verticalAlignment = Alignment.Top,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.MenuBook,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp).padding(top = 1.dp),
          )
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (entry.matchedTopics.isNotEmpty()) {
              Text(
                text = strings.dailyWidgetTopicPrefix(entry.matchedTopics.joinToString(" / ") { it.topic }),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              val obj = entry.matchedTopics.firstOrNull { it.objective.isNotBlank() }?.objective
              if (!obj.isNullOrBlank()) {
                Text(
                  text = obj,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            } else {
              Text(
                text = strings.dailyWidgetNoTopicLabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun TeacherFromListPickerDialog(
  allTeachers: List<TeacherSchedule>,
  currentTeacherId: Int?,
  strings: AppStrings,
  onSelectTeacher: (Int?) -> Unit,
  onDismiss: () -> Unit,
) {
  var query by rememberSaveable { mutableStateOf("") }
  val sortedFiltered =
    remember(allTeachers, query) {
      val cleanQ = query.trim().lowercase()
      allTeachers
        .sortedBy { it.teacherName.lowercase() }
        .filter { t ->
          cleanQ.isEmpty() ||
            t.teacherName.lowercase().contains(cleanQ) ||
            (t.fullName?.lowercase()?.contains(cleanQ) == true) ||
            t.taughtSubjects.any { it.lowercase().contains(cleanQ) } ||
            (t.homeroomClass?.lowercase()?.contains(cleanQ) == true)
        }
    }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(text = strings.personalScheduleDialogTitle) },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = query,
          onValueChange = { query = it },
          label = { Text(strings.tempSearchTeacherHint) },
          singleLine = true,
          leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
          modifier = Modifier.fillMaxWidth().testTag("personal_teacher_search_input"),
        )
        LazyColumn(
          modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          items(sortedFiltered, key = { it.teacherId }) { t ->
            val isSelected = t.teacherId == currentTeacherId
            Surface(
              shape = MaterialTheme.shapes.small,
              color =
                if (isSelected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
              modifier =
                Modifier.fillMaxWidth()
                  .minimumInteractiveComponentSize()
                  .clickable { onSelectTeacher(t.teacherId) }
                  .testTag("personal_teacher_option_${t.teacherId}"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = t.teacherName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                  )
                  val details =
                    listOfNotNull(
                      t.taughtSubjects.take(2).joinToString(", ").takeIf { it.isNotBlank() },
                      t.homeroomClass?.takeIf { it.isNotBlank() },
                    ).joinToString(" • ")
                  if (details.isNotBlank()) {
                    Text(
                      text = details,
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
                if (isSelected) {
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
        }
      }
    },
    confirmButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.minimumInteractiveComponentSize(),
      ) {
        Text(strings.closePostBtn)
      }
    },
  )
}
