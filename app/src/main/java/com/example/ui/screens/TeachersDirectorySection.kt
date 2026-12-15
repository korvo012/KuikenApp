package com.example.ui.screens

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import com.example.data.TeacherProfileHelper
import com.example.model.AppLanguage
import com.example.model.TeacherSchedule
import com.example.notifications.LessonReminderScheduler
import com.example.ui.AppStrings
import com.example.ui.MainUiState
import com.example.widget.KuikenTeacherWidgetReceiver

fun LazyListScope.teachersDirectoryItems(
  uiState: MainUiState,
  filteredTeachers: List<TeacherSchedule>,
  strings: AppStrings,
  teacherQuery: String,
  isRegistered: Boolean = false,
  onRequireRegistration: () -> Unit = {},
  onQueryChange: (String) -> Unit,
  onOpenTeacherProfile: (Int) -> Unit,
  onSelectWidgetTeacher: (Int?) -> Unit,
  onSetRemindersEnabled: (Boolean) -> Unit,
  onOpenEditTeacher: (TeacherSchedule?) -> Unit,
  onDeleteTeacher: (Int) -> Unit,
  onResetTeachers: () -> Unit,
) {
  item(key = "teacher_widget_reminder_card") {
    TeacherWidgetAndReminderCard(
      uiState = uiState,
      strings = strings,
      isRegistered = isRegistered,
      onRequireRegistration = onRequireRegistration,
      onSelectWidgetTeacher = onSelectWidgetTeacher,
      onSetRemindersEnabled = onSetRemindersEnabled,
    )
  }

  if (teacherQuery.isNotBlank()) {
    item(key = "teacher_active_query_pill") {
      Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth().testTag("teacher_active_query_pill"),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.Search,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = teacherQuery,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          IconButton(
            onClick = { onQueryChange("") },
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Icon(Icons.Filled.Close, contentDescription = strings.cancelAction)
          }
        }
      }
    }
  }

  if (uiState.isAdmin) {
    item(key = "admin_teacher_actions_row") {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilledTonalButton(
          onClick = { onOpenEditTeacher(null) },
          modifier =
            Modifier.weight(1f)
              .minimumInteractiveComponentSize()
              .testTag("admin_add_teacher_btn"),
        ) {
          Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(strings.adminAddTeacherBtn)
        }
        if (uiState.hasCustomTeachers) {
          OutlinedButton(
            onClick = onResetTeachers,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("admin_reset_teachers_btn"),
          ) {
            Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(strings.adminResetTeachersBtn)
          }
        }
      }
    }
  }

  item(key = "teachers_count_label") {
    Text(
      text = strings.teachersCountLabel(filteredTeachers.size),
      style = MaterialTheme.typography.labelLarge,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.padding(horizontal = 4.dp),
    )
  }

  items(
    items = filteredTeachers,
    key = { it.teacherId },
    contentType = { "teacher_row" },
  ) { teacher ->
    TeacherDirectoryRowCard(
      teacher = teacher,
      language = uiState.language,
      isWidgetSelected = uiState.selectedTeacherId == teacher.teacherId,
      isAdmin = uiState.isAdmin,
      strings = strings,
      onClick = { onOpenTeacherProfile(teacher.teacherId) },
      onEdit = { onOpenEditTeacher(teacher) },
      onDelete = { onDeleteTeacher(teacher.teacherId) },
    )
  }
}

private enum class PendingTeacherPickAction {
  NONE,
  ENABLE_REMINDER,
  PIN_WIDGET,
}

@Composable
private fun TeacherWidgetAndReminderCard(
  uiState: MainUiState,
  strings: AppStrings,
  isRegistered: Boolean,
  onRequireRegistration: () -> Unit,
  onSelectWidgetTeacher: (Int?) -> Unit,
  onSetRemindersEnabled: (Boolean) -> Unit,
) {
  val context = LocalContext.current
  val canPinWidget =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
      runCatching { AppWidgetManager.getInstance(context).isRequestPinAppWidgetSupported }
        .getOrDefault(false)

  var showTeacherPicker by remember { mutableStateOf(false) }
  var pendingAction by remember { mutableStateOf(PendingTeacherPickAction.NONE) }

  val permissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      onSetRemindersEnabled(granted)
    }

  val triggerEnableReminder = {
    if (
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        !LessonReminderScheduler.hasNotificationPermission(context)
    ) {
      permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    } else {
      onSetRemindersEnabled(true)
    }
  }

  val launchPinTeacherWidget = {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = AppWidgetManager.getInstance(context)
      val provider = ComponentName(context, KuikenTeacherWidgetReceiver::class.java)
      manager.requestPinAppWidget(provider, null, null)
    }
  }

  val activeTeacher =
    uiState.selectedTeacherId?.let { tid ->
      uiState.teacherSchedules.firstOrNull { it.teacherId == tid }
    }

  ElevatedCard(
    modifier = Modifier.fillMaxWidth().testTag("teacher_widget_reminder_card"),
    colors =
      CardDefaults.elevatedCardColors(
        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.58f)
      ),
    shape = MaterialTheme.shapes.large,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.NotificationsActive,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(20.dp),
        )
        Text(
          text = strings.teacherWidgetCardTitle,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
      }

      // Prominent interactive Teacher Selector right inside the widget & reminder card
      Surface(
        modifier =
          Modifier.fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(MaterialTheme.shapes.medium)
            .clickable {
              pendingAction = PendingTeacherPickAction.NONE
              showTeacherPicker = true
            }
            .testTag("select_widget_teacher_field"),
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.Person,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = strings.selectTeacherForWidgetLabel,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text =
                if (activeTeacher != null) {
                  val roomPart = activeTeacher.defaultRoom?.let { " • $it" }.orEmpty()
                  "${activeTeacher.teacherName}$roomPart"
                } else {
                  strings.chooseTeacherPlaceholder
                },
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = if (activeTeacher != null) FontWeight.SemiBold else FontWeight.Normal,
              color =
                if (activeTeacher != null) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.primary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Icon(
            imageVector = Icons.Filled.ArrowDropDown,
            contentDescription = strings.selectTeacherForWidgetLabel,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = strings.reminderToggleTitle,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
          )
          val nextText = uiState.nextReminderText
          Text(
            text =
              when {
                activeTeacher == null -> strings.selectTeacherRequiredHint
                uiState.remindersEnabled && !nextText.isNullOrBlank() ->
                  strings.reminderNextSummary(nextText)
                else -> strings.reminderDisabledMsg
              },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
          checked = uiState.remindersEnabled,
          onCheckedChange = { wantEnable ->
            if (!wantEnable) {
              onSetRemindersEnabled(false)
            } else if (activeTeacher == null) {
              pendingAction = PendingTeacherPickAction.ENABLE_REMINDER
              showTeacherPicker = true
            } else {
              triggerEnableReminder()
            }
          },
          modifier = Modifier.testTag("lesson_reminder_switch"),
        )
      }

      if (canPinWidget && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        if (isRegistered) {
          FilledTonalButton(
            onClick = {
              if (activeTeacher == null) {
                pendingAction = PendingTeacherPickAction.PIN_WIDGET
                showTeacherPicker = true
              } else {
                launchPinTeacherWidget()
              }
            },
            modifier =
              Modifier.fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("pin_teacher_widget_btn"),
          ) {
            Icon(Icons.Filled.Widgets, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(strings.pinTeacherWidgetBtn)
          }
        } else {
          OutlinedButton(
            onClick = onRequireRegistration,
            modifier =
              Modifier.fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("pin_teacher_widget_locked_btn"),
          ) {
            Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "${strings.widgetAuthRequiredTitle} • ${strings.lockedGoToAuthBtn}",
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }

  if (showTeacherPicker) {
    TeacherPickerDialog(
      teachers = uiState.teacherSchedules,
      selectedTeacherId = uiState.selectedTeacherId,
      strings = strings,
      onSelectTeacher = { pickedId ->
        onSelectWidgetTeacher(pickedId)
        val actionToRun = pendingAction
        pendingAction = PendingTeacherPickAction.NONE
        showTeacherPicker = false
        when (actionToRun) {
          PendingTeacherPickAction.ENABLE_REMINDER -> triggerEnableReminder()
          PendingTeacherPickAction.PIN_WIDGET -> launchPinTeacherWidget()
          PendingTeacherPickAction.NONE -> Unit
        }
      },
      onDismiss = {
        pendingAction = PendingTeacherPickAction.NONE
        showTeacherPicker = false
      },
    )
  }
}

@Composable
private fun TeacherDirectoryRowCard(
  teacher: TeacherSchedule,
  language: AppLanguage,
  isWidgetSelected: Boolean,
  isAdmin: Boolean,
  strings: AppStrings,
  onClick: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val displayName = TeacherProfileHelper.resolvedFullName(teacher)
  val experienceDisplay = TeacherProfileHelper.resolvedExperience(teacher, language)

  ElevatedCard(
    modifier =
      Modifier.fillMaxWidth()
        .clip(MaterialTheme.shapes.medium)
        .clickable(onClick = onClick)
        .testTag("teacher_row_${teacher.teacherId}"),
    colors =
      CardDefaults.elevatedCardColors(
        containerColor =
          if (isWidgetSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
          else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
      ),
    shape = MaterialTheme.shapes.medium,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier =
          Modifier.size(40.dp)
            .clip(CircleShape)
            .background(
              if (isWidgetSelected) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.surface
            ),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = TeacherProfileHelper.initials(displayName),
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
          color =
            if (isWidgetSelected) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.primary,
        )
      }

      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
          text = displayName,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        val subjectsPreview =
          remember(teacher.teacherId, teacher.days) {
            teacher.taughtSubjects.take(2).joinToString(", ")
          }
        if (subjectsPreview.isNotBlank()) {
          Text(
            text = subjectsPreview,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = strings.lessonCountLabel(teacher.totalWeeklyLessons),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (!experienceDisplay.isNullOrBlank()) {
            Text(
              text = "• $experienceDisplay",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          } else if (!teacher.homeroomClass.isNullOrBlank()) {
            Text(
              text = "• ${strings.teacherHomeroomBadge(teacher.homeroomClass)}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      if (!teacher.defaultRoom.isNullOrBlank()) {
        Surface(
          color = MaterialTheme.colorScheme.secondaryContainer,
          shape = RoundedCornerShape(8.dp),
        ) {
          Text(
            text = teacher.defaultRoom,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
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
}
