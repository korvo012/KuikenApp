package com.example.ui.screens

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Weekend
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.core.content.ContextCompat
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.BellPeriod
import com.example.model.BellStatus
import com.example.model.ClassLessonItem
import com.example.model.SchoolShift
import com.example.ui.AppStrings
import com.example.ui.MainUiState
import com.example.ui.theme.LocalResponsiveUiSpec
import com.example.widget.KuikenScheduleWidgetReceiver

@Composable
fun ScheduleScreen(
  uiState: MainUiState,
  periods: List<BellPeriod>,
  strings: AppStrings,
  onSelectShift: (SchoolShift) -> Unit,
  onSelectClass: (String) -> Unit,
  onSelectWeekday: (Int) -> Unit,
  onOpenPortalTimetable: (String) -> Unit,
  onSaveBellPeriod: (BellPeriod) -> Unit,
  onDeleteBellPeriod: (SchoolShift, Int) -> Unit,
  onResetSchedule: () -> Unit,
  onUpsertClassLesson: (String, Int, ClassLessonItem) -> Unit,
  onDeleteClassLesson: (String, Int, Int) -> Unit,
  onResetClassSchedules: () -> Unit,
  onSetLockScreenWidgetEnabled: (Boolean) -> Unit = {},
  isRegistered: Boolean = false,
  onRequireAuth: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val currentLessonNum =
    if (
      uiState.liveBell.status == BellStatus.ACTIVE_LESSON &&
        uiState.liveBell.activeShift == uiState.selectedShift
    ) {
      uiState.liveBell.currentPeriod?.lessonNumber
    } else {
      null
    }

  val context = LocalContext.current
  val canPinWidget =
    remember(context) {
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
        runCatching { AppWidgetManager.getInstance(context).isRequestPinAppWidgetSupported }
          .getOrDefault(false)
    }
  val notificationPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      if (granted) {
        onSetLockScreenWidgetEnabled(true)
      }
    }

  var showClassTimetable by remember { mutableStateOf(true) }
  var showClassPickerDialog by remember { mutableStateOf(false) }
  var editingPeriod by remember { mutableStateOf<BellPeriod?>(null) }
  var showEditDialog by remember { mutableStateOf(false) }
  var editingClassLessonTarget by remember { mutableStateOf<Triple<String, Int, ClassLessonItem?>?>(null) }

  val spec = LocalResponsiveUiSpec.current

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 840.dp).fillMaxSize(),
      contentPadding = PaddingValues(horizontal = spec.horizontalPadding, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = strings.scheduleHeader,
            style = MaterialTheme.typography.headlineSmall,
          )
          Text(
            text =
              if (showClassTimetable && uiState.classSchedules.isNotEmpty()) {
                strings.scheduleAcademicYearNote
              } else {
                strings.bellDurationNote
              },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      if (uiState.classSchedules.isNotEmpty()) {
        item {
          SingleChoiceSegmentedButtonRow(
            modifier = Modifier.fillMaxWidth().testTag("schedule_mode_segmented_row")
          ) {
            SegmentedButton(
              selected = showClassTimetable,
              onClick = { showClassTimetable = true },
              shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
              modifier = Modifier.minimumInteractiveComponentSize().testTag("tab_class_schedule"),
            ) {
              Text(
                text = strings.classScheduleTab,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
              )
            }
            SegmentedButton(
              selected = !showClassTimetable,
              onClick = { showClassTimetable = false },
              shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
              modifier = Modifier.minimumInteractiveComponentSize().testTag("tab_bell_schedule"),
            ) {
              Text(
                text = strings.bellScheduleTab,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }

      if (showClassTimetable && uiState.classSchedules.isNotEmpty()) {
        classTimetableItems(
          classSchedules = uiState.classSchedules,
          selectedClassName = uiState.selectedClassName,
          selectedWeekdayIndex = uiState.selectedWeekdayIndex,
          liveBell = uiState.liveBell,
          isAdmin = uiState.isAdmin,
          hasCustomClassSchedule = uiState.hasCustomClassSchedule,
          strings = strings,
          onOpenClassPickerDialog = { showClassPickerDialog = true },
          onSelectWeekday = onSelectWeekday,
          onOpenEditClassLesson = { clsName, shiftInt, lesson ->
            editingClassLessonTarget = Triple(clsName, shiftInt, lesson)
          },
          onDeleteClassLesson = onDeleteClassLesson,
          onResetClassSchedules = onResetClassSchedules,
        )
      } else {
        if (uiState.liveBell.status == BellStatus.WEEKEND) {
          item {
            ElevatedCard(
              modifier = Modifier.fillMaxWidth().testTag("bell_weekend_banner"),
              colors =
                CardDefaults.elevatedCardColors(
                  containerColor = MaterialTheme.colorScheme.secondaryContainer
                ),
              shape = MaterialTheme.shapes.medium,
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.Weekend,
                  contentDescription = strings.weekendLabel,
                  tint = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                Text(
                  text = strings.weekendBellBanner,
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.Medium,
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
              }
            }
          }
        }

        item {
          SingleChoiceSegmentedButtonRow(
            modifier = Modifier.fillMaxWidth().testTag("shift_segmented_row")
          ) {
            SegmentedButton(
              selected = uiState.selectedShift == SchoolShift.FIRST,
              onClick = { onSelectShift(SchoolShift.FIRST) },
              shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
              modifier = Modifier.minimumInteractiveComponentSize().testTag("shift_first_btn"),
            ) {
              Text(
                text = strings.shiftFirst,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
              )
            }
            SegmentedButton(
              selected = uiState.selectedShift == SchoolShift.SECOND,
              onClick = { onSelectShift(SchoolShift.SECOND) },
              shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
              modifier = Modifier.minimumInteractiveComponentSize().testTag("shift_second_btn"),
            ) {
              Text(
                text = strings.shiftSecond,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        if (uiState.isAdmin) {
          item {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              FilledTonalButton(
                onClick = {
                  val nextLesson = (periods.maxOfOrNull { it.lessonNumber } ?: 0) + 1
                  editingPeriod =
                    BellPeriod(
                      lessonNumber = nextLesson.coerceAtMost(12),
                      startHour = if (uiState.selectedShift == SchoolShift.FIRST) 8 else 14,
                      startMinute = 0,
                      endHour = if (uiState.selectedShift == SchoolShift.FIRST) 8 else 14,
                      endMinute = 45,
                      shift = uiState.selectedShift,
                    )
                  showEditDialog = true
                },
                modifier =
                  Modifier.weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("admin_add_lesson_btn"),
              ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = strings.adminAddLessonBtn)
              }
              if (uiState.hasCustomSchedule) {
                OutlinedButton(
                  onClick = onResetSchedule,
                  modifier =
                    Modifier.minimumInteractiveComponentSize().testTag("admin_reset_schedule_btn"),
                ) {
                  Icon(
                    Icons.Filled.Restore,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(text = strings.adminResetScheduleBtn)
                }
              }
            }
          }
        }

        items(periods, key = { "${it.shift}_${it.lessonNumber}" }) { period ->
          val isActive = period.lessonNumber == currentLessonNum
          BellPeriodRow(
            period = period,
            isActive = isActive,
            activeTag = strings.currentLessonTag,
            isAdmin = uiState.isAdmin,
            canDelete = periods.size > 1,
            editDescription = strings.editAction,
            deleteDescription = strings.deleteAction,
            onEdit = {
              editingPeriod = period
              showEditDialog = true
            },
            onDelete = { onDeleteBellPeriod(period.shift, period.lessonNumber) },
          )
        }

        item {
          Spacer(modifier = Modifier.height(4.dp))
          Button(
            onClick = { onOpenPortalTimetable(uiState.schoolFacts.websiteUrl) },
            modifier =
              Modifier.fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("open_live_timetable_btn"),
            shape = MaterialTheme.shapes.medium,
            contentPadding = PaddingValues(vertical = 14.dp),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.OpenInNew,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = strings.openLiveTimetable, style = MaterialTheme.typography.labelLarge)
          }
        }
      }

      if (!isRegistered) {
        item {
          ElevatedCard(
            modifier = Modifier.fillMaxWidth().testTag("schedule_widget_auth_locked_card"),
            colors =
              CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
              ),
            shape = MaterialTheme.shapes.medium,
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
                  color = MaterialTheme.colorScheme.primaryContainer,
                  shape = CircleShape,
                  modifier = Modifier.size(36.dp),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = Icons.Filled.Lock,
                      contentDescription = strings.widgetAuthRequiredTitle,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = strings.widgetAuthRequiredTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    text = strings.widgetAuthRequiredMsg,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              FilledTonalButton(
                onClick = onRequireAuth,
                modifier =
                  Modifier.fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("schedule_widget_auth_btn"),
              ) {
                Text(text = strings.lockedGoToAuthBtn, style = MaterialTheme.typography.labelLarge)
              }
            }
          }
        }
      } else {
        item {
          ElevatedCard(
            modifier = Modifier.fillMaxWidth().testTag("lock_screen_widget_card"),
            colors =
              CardDefaults.elevatedCardColors(
                containerColor =
                  if (uiState.lockScreenWidgetEnabled) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                  else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
              ),
            shape = MaterialTheme.shapes.medium,
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  modifier = Modifier.weight(1f).padding(end = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Surface(
                    color =
                      if (uiState.lockScreenWidgetEnabled) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.secondaryContainer,
                    shape = CircleShape,
                    modifier = Modifier.size(36.dp),
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint =
                          if (uiState.lockScreenWidgetEnabled) MaterialTheme.colorScheme.onPrimary
                          else MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(18.dp),
                      )
                    }
                  }
                  Column {
                    Text(
                      text = strings.lockScreenWidgetTitle,
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.SemiBold,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                      text = strings.lockScreenWidgetSubtitle,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                Switch(
                  checked = uiState.lockScreenWidgetEnabled,
                  onCheckedChange = { wantEnable ->
                    if (!wantEnable) {
                      onSetLockScreenWidgetEnabled(false)
                    } else if (
                      Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(
                          context,
                          Manifest.permission.POST_NOTIFICATIONS,
                        ) != PackageManager.PERMISSION_GRANTED
                    ) {
                      notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                      onSetLockScreenWidgetEnabled(true)
                    }
                  },
                  modifier = Modifier.testTag("lock_screen_widget_switch"),
                )
              }
              Text(
                text =
                  if (uiState.lockScreenWidgetEnabled) {
                    strings.lockScreenWidgetActiveNote(uiState.selectedClassName)
                  } else {
                    strings.lockScreenWidgetPermissionNote
                  },
                style = MaterialTheme.typography.labelSmall,
                color =
                  if (uiState.lockScreenWidgetEnabled) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        if (canPinWidget && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
          item {
            ElevatedCard(
              modifier = Modifier.fillMaxWidth().testTag("schedule_pin_widget_card"),
              colors =
                CardDefaults.elevatedCardColors(
                  containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                ),
              shape = MaterialTheme.shapes.medium,
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = strings.pinWidgetHint,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                FilledTonalButton(
                  onClick = {
                    val manager = AppWidgetManager.getInstance(context)
                    val provider = ComponentName(context, KuikenScheduleWidgetReceiver::class.java)
                    manager.requestPinAppWidget(provider, null, null)
                  },
                  modifier =
                    Modifier.fillMaxWidth()
                      .minimumInteractiveComponentSize()
                      .testTag("pin_schedule_widget_btn"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Widgets,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(text = strings.pinWidgetBtn, style = MaterialTheme.typography.labelLarge)
                }
              }
            }
          }
        }
      }

      item { Spacer(modifier = Modifier.height(12.dp)) }
    }
  }

  if (showClassPickerDialog && uiState.classSchedules.isNotEmpty()) {
    ClassPickerDialog(
      classSchedules = uiState.classSchedules,
      selectedClassName = uiState.selectedClassName,
      strings = strings,
      onSelectClass = onSelectClass,
      onDismiss = { showClassPickerDialog = false },
    )
  }

  if (showEditDialog && uiState.isAdmin && editingPeriod != null) {
    EditBellPeriodDialog(
      initial = editingPeriod!!,
      strings = strings,
      onDismiss = { showEditDialog = false },
      onSave = { updated ->
        onSaveBellPeriod(updated)
        showEditDialog = false
      },
    )
  }

  val classEditTarget = editingClassLessonTarget
  if (uiState.isAdmin && classEditTarget != null) {
    EditClassLessonDialog(
      initial = classEditTarget.third,
      classShift = classEditTarget.second,
      firstShiftPeriods = uiState.firstShiftPeriods,
      secondShiftPeriods = uiState.secondShiftPeriods,
      strings = strings,
      onDismiss = { editingClassLessonTarget = null },
      onSave = { updatedLesson ->
        onUpsertClassLesson(classEditTarget.first, uiState.selectedWeekdayIndex, updatedLesson)
        editingClassLessonTarget = null
      },
    )
  }
}

@Composable
private fun BellPeriodRow(
  period: BellPeriod,
  isActive: Boolean,
  activeTag: String,
  isAdmin: Boolean,
  canDelete: Boolean,
  editDescription: String,
  deleteDescription: String,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val containerColor =
    if (isActive) MaterialTheme.colorScheme.primaryContainer
    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
  val contentColor =
    if (isActive) MaterialTheme.colorScheme.onPrimaryContainer
    else MaterialTheme.colorScheme.onSurface

  val durationMin = (period.endTotalMinutes - period.startTotalMinutes).coerceAtLeast(1)

  ElevatedCard(
    modifier = Modifier.fillMaxWidth().testTag("bell_row_${period.lessonNumber}"),
    colors = CardDefaults.elevatedCardColors(containerColor = containerColor),
    elevation = CardDefaults.elevatedCardElevation(defaultElevation = if (isActive) 3.dp else 0.dp),
    shape = MaterialTheme.shapes.medium,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Box(
          modifier =
            Modifier.size(40.dp)
              .clip(CircleShape)
              .background(
                if (isActive) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surface
              ),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "${period.lessonNumber}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color =
              if (isActive) MaterialTheme.colorScheme.onPrimary
              else MaterialTheme.colorScheme.primary,
          )
        }
        Column {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = if (isActive) Icons.Filled.Notifications else Icons.Filled.AccessTime,
              contentDescription = null,
              tint = contentColor,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = period.formattedRange(),
              style = MaterialTheme.typography.titleMedium,
              color = contentColor,
            )
          }
          Text(
            text = "$durationMin мин",
            style = MaterialTheme.typography.bodySmall,
            color = contentColor.copy(alpha = 0.78f),
          )
        }
      }

      Row(verticalAlignment = Alignment.CenterVertically) {
        if (isActive) {
          Surface(
            color = MaterialTheme.colorScheme.primary,
            shape = RoundedCornerShape(50),
          ) {
            Text(
              text = activeTag,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onPrimary,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
          }
        }
        if (isAdmin) {
          IconButton(
            onClick = onEdit,
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .testTag("admin_edit_bell_${period.lessonNumber}"),
          ) {
            Icon(
              imageVector = Icons.Filled.Edit,
              contentDescription = editDescription,
              tint = MaterialTheme.colorScheme.primary,
            )
          }
          if (canDelete) {
            IconButton(
              onClick = onDelete,
              modifier =
                Modifier.minimumInteractiveComponentSize()
                  .testTag("admin_delete_bell_${period.lessonNumber}"),
            ) {
              Icon(
                imageVector = Icons.Filled.Delete,
                contentDescription = deleteDescription,
                tint = MaterialTheme.colorScheme.error,
              )
            }
          }
        }
      }
    }
  }
}
