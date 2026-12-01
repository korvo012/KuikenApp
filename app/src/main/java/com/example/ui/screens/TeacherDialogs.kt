package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.BellPeriod
import com.example.model.ClassLessonItem
import com.example.model.LessonTeacherSlot
import com.example.model.TeacherLessonItem
import com.example.model.TeacherSchedule
import com.example.ui.AppStrings

@Composable
fun EditTeacherDialog(
  initial: TeacherSchedule?,
  strings: AppStrings,
  onDismiss: () -> Unit,
  onSave:
    (
      name: String,
      room: String?,
      homeroomClass: String?,
      phone: String?,
      email: String?,
      biography: String?,
    ) -> Unit,
) {
  var name by remember(initial) { mutableStateOf(initial?.teacherName.orEmpty()) }
  var room by remember(initial) { mutableStateOf(initial?.defaultRoom.orEmpty()) }
  var homeroom by remember(initial) { mutableStateOf(initial?.homeroomClass.orEmpty()) }
  var phone by remember(initial) { mutableStateOf(initial?.phone.orEmpty()) }
  var email by remember(initial) { mutableStateOf(initial?.email.orEmpty()) }
  var biography by remember(initial) { mutableStateOf(initial?.biography.orEmpty()) }
  var hasError by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(text = strings.adminEditTeacherTitle) },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = name,
          onValueChange = {
            name = it
            hasError = false
          },
          label = { Text(strings.adminTeacherNameLabel) },
          isError = hasError,
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("dialog_teacher_name"),
        )
        OutlinedTextField(
          value = room,
          onValueChange = { room = it },
          label = { Text(strings.adminTeacherRoomLabel) },
          placeholder = { Text("№34") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("dialog_teacher_room"),
        )
        OutlinedTextField(
          value = homeroom,
          onValueChange = { homeroom = it },
          label = { Text(strings.adminHomeroomClassLabel) },
          placeholder = { Text("8 «Б»") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("dialog_teacher_homeroom"),
        )
        OutlinedTextField(
          value = phone,
          onValueChange = { phone = it },
          label = { Text(strings.adminTeacherPhoneLabel) },
          placeholder = { Text("+7 (729) 325-07-34") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("dialog_teacher_phone"),
        )
        OutlinedTextField(
          value = email,
          onValueChange = { email = it },
          label = { Text(strings.adminTeacherEmailLabel) },
          placeholder = { Text("kuiken2010@mail.ru") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("dialog_teacher_email"),
        )
        OutlinedTextField(
          value = biography,
          onValueChange = { biography = it },
          label = { Text(strings.adminTeacherBioLabel) },
          minLines = 2,
          maxLines = 4,
          modifier = Modifier.fillMaxWidth().testTag("dialog_teacher_bio"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (name.isBlank()) {
            hasError = true
          } else {
            onSave(
              name.trim(),
              room.trim().ifBlank { null },
              homeroom.trim().ifBlank { null },
              phone.trim().ifBlank { null },
              email.trim().ifBlank { null },
              biography.trim().ifBlank { null },
            )
          }
        },
        modifier = Modifier.testTag("dialog_teacher_save"),
      ) {
        Text(strings.saveAction)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(strings.cancelAction) }
    },
  )
}

@Composable
fun EditTeacherLessonDialog(
  initial: TeacherLessonItem?,
  teacherDefaultRoom: String?,
  firstShiftPeriods: List<BellPeriod>,
  secondShiftPeriods: List<BellPeriod>,
  strings: AppStrings,
  onDismiss: () -> Unit,
  onSave: (TeacherLessonItem) -> Unit,
) {
  var lessonNumText by remember(initial) { mutableStateOf((initial?.lessonNumber ?: 1).toString()) }
  var shift by remember(initial) { mutableIntStateOf(initial?.shift ?: 1) }
  var className by remember(initial) { mutableStateOf(initial?.className.orEmpty()) }
  var subject by remember(initial) { mutableStateOf(initial?.subject.orEmpty()) }
  var room by remember(initial) { mutableStateOf(initial?.room ?: teacherDefaultRoom.orEmpty()) }
  var hasError by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(text = strings.adminEditTeacherLessonTitle) },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(text = strings.adminShiftLabel, style = MaterialTheme.typography.labelMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(
            selected = shift == 1,
            onClick = { shift = 1 },
            label = { Text(strings.shiftFirst) },
          )
          FilterChip(
            selected = shift == 2,
            onClick = { shift = 2 },
            label = { Text(strings.shiftSecond) },
          )
        }
        OutlinedTextField(
          value = lessonNumText,
          onValueChange = {
            lessonNumText = it
            hasError = false
          },
          label = { Text(strings.adminLessonNumLabel) },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = className,
          onValueChange = {
            className = it
            hasError = false
          },
          label = { Text(strings.adminClassNameLabel) },
          placeholder = { Text("11 «А»") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = subject,
          onValueChange = {
            subject = it
            hasError = false
          },
          label = { Text(strings.adminSubjectLabel) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = room,
          onValueChange = { room = it },
          label = { Text(strings.adminTeacherRoomLabel) },
          placeholder = { Text("№34") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        if (hasError) {
          Text(
            text = strings.validationErrorMsg,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val num = lessonNumText.trim().toIntOrNull()?.takeIf { it in 1..10 }
          if (num == null || className.isBlank() || subject.isBlank()) {
            hasError = true
          } else {
            val periodList = if (shift == 1) firstShiftPeriods else secondShiftPeriods
            val resolvedTime =
              periodList.firstOrNull { it.lessonNumber == num }?.formattedRange()
                ?: initial?.timeRange?.takeIf { it.isNotBlank() }
                ?: "08:00 – 08:40"
            onSave(
              TeacherLessonItem(
                id = initial?.id ?: "custom_${System.currentTimeMillis()}",
                lessonNumber = num,
                timeRange = resolvedTime,
                shift = shift,
                className = className.trim(),
                subject = subject.trim(),
                room = room.trim().ifBlank { null },
              )
            )
          }
        }
      ) {
        Text(strings.saveAction)
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancelAction) } },
  )
}

@Composable
fun EditClassLessonDialog(
  initial: ClassLessonItem?,
  classShift: Int,
  firstShiftPeriods: List<BellPeriod>,
  secondShiftPeriods: List<BellPeriod>,
  strings: AppStrings,
  onDismiss: () -> Unit,
  onSave: (ClassLessonItem) -> Unit,
) {
  var lessonNumText by remember(initial) { mutableStateOf((initial?.lessonNumber ?: 1).toString()) }
  var subject by remember(initial) { mutableStateOf(initial?.subject.orEmpty()) }
  var teacherName by remember(initial) {
    mutableStateOf(initial?.slots?.firstOrNull()?.teacherName.orEmpty())
  }
  var room by remember(initial) { mutableStateOf(initial?.slots?.firstOrNull()?.room.orEmpty()) }
  var hasError by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(text = strings.adminEditClassLessonTitle) },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = lessonNumText,
          onValueChange = {
            lessonNumText = it
            hasError = false
          },
          label = { Text(strings.adminLessonNumLabel) },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = subject,
          onValueChange = {
            subject = it
            hasError = false
          },
          label = { Text(strings.adminSubjectLabel) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = teacherName,
          onValueChange = { teacherName = it },
          label = { Text(strings.adminTeacherNameLabel) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = room,
          onValueChange = { room = it },
          label = { Text(strings.adminTeacherRoomLabel) },
          placeholder = { Text("№34") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        if (hasError) {
          Text(
            text = strings.validationErrorMsg,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val num = lessonNumText.trim().toIntOrNull()?.takeIf { it in 1..10 }
          if (num == null || subject.isBlank()) {
            hasError = true
          } else {
            val periodList = if (classShift == 1) firstShiftPeriods else secondShiftPeriods
            val resolvedTime =
              periodList.firstOrNull { it.lessonNumber == num }?.formattedRange()
                ?: initial?.timeRange?.takeIf { it.isNotBlank() }
                ?: "08:00 – 08:40"
            val updatedSlots =
              if (initial != null && initial.slots.size > 1 && teacherName == initial.slots.first().teacherName) {
                initial.slots
              } else {
                listOf(
                  LessonTeacherSlot(
                    teacherId = initial?.slots?.firstOrNull()?.teacherId,
                    teacherName = teacherName.trim().ifBlank { null },
                    room = room.trim().ifBlank { null },
                  )
                )
              }
            onSave(
              ClassLessonItem(
                lessonNumber = num,
                timeRange = resolvedTime,
                subject = subject.trim(),
                slots = updatedSlots,
              )
            )
          }
        }
      ) {
        Text(strings.saveAction)
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancelAction) } },
  )
}

@Composable
fun TeacherPickerDialog(
  teachers: List<TeacherSchedule>,
  selectedTeacherId: Int?,
  strings: AppStrings,
  onSelectTeacher: (Int) -> Unit,
  onDismiss: () -> Unit,
) {
  var searchQuery by remember { mutableStateOf("") }
  val normalized = searchQuery.trim().lowercase()
  val filtered =
    remember(teachers, normalized) {
      teachers.filter { t ->
        if (normalized.isEmpty()) true
        else {
          t.teacherName.lowercase().contains(normalized) ||
            (t.defaultRoom?.lowercase()?.contains(normalized) == true) ||
            (t.homeroomClass?.lowercase()?.contains(normalized) == true) ||
            t.teacherId.toString() == normalized
        }
      }
    }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(text = strings.selectTeacherForWidgetLabel) },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = strings.selectTeacherRequiredHint,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          placeholder = { Text(strings.teacherSearchHint) },
          leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
          trailingIcon = {
            if (searchQuery.isNotEmpty()) {
              IconButton(
                onClick = { searchQuery = "" },
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(Icons.Filled.Close, contentDescription = strings.cancelAction)
              }
            }
          },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("picker_teacher_search"),
        )

        LazyColumn(
          modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          items(filtered, key = { it.teacherId }) { teacher ->
            val isSelected = teacher.teacherId == selectedTeacherId
            Surface(
              modifier =
                Modifier.fillMaxWidth()
                  .minimumInteractiveComponentSize()
                  .clip(MaterialTheme.shapes.small)
                  .clickable { onSelectTeacher(teacher.teacherId) }
                  .testTag("pick_teacher_${teacher.teacherId}"),
              color =
                if (isSelected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
              shape = MaterialTheme.shapes.small,
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "${teacher.teacherId}. ${teacher.teacherName}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  val subtitleParts =
                    listOfNotNull(
                      strings.lessonCountLabel(teacher.totalWeeklyLessons),
                      teacher.homeroomClass?.let { strings.teacherHomeroomBadge(it) },
                    )
                  Text(
                    text = subtitleParts.joinToString(" • "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                  )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                  if (!teacher.defaultRoom.isNullOrBlank()) {
                    Surface(
                      color = MaterialTheme.colorScheme.secondaryContainer,
                      shape = RoundedCornerShape(6.dp),
                    ) {
                      Text(
                        text = teacher.defaultRoom,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                      )
                    }
                  }
                  if (isSelected) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                      imageVector = Icons.Filled.Check,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                    )
                  }
                }
              }
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text(strings.cancelAction) }
    },
  )
}

