package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.BellPeriod
import com.example.ui.AppStrings

@Composable
fun EditBellPeriodDialog(
  initial: BellPeriod,
  strings: AppStrings,
  onDismiss: () -> Unit,
  onSave: (BellPeriod) -> Unit,
) {
  var lessonNumText by remember(initial) { mutableStateOf(initial.lessonNumber.toString()) }
  var startText by remember(initial) {
    mutableStateOf("%02d:%02d".format(initial.startHour, initial.startMinute))
  }
  var endText by remember(initial) {
    mutableStateOf("%02d:%02d".format(initial.endHour, initial.endMinute))
  }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(text = strings.adminEditLessonTitle) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = lessonNumText,
          onValueChange = {
            lessonNumText = it
            errorMsg = null
          },
          label = { Text(strings.adminLessonNumLabel) },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("dialog_lesson_num"),
        )
        OutlinedTextField(
          value = startText,
          onValueChange = {
            startText = it
            errorMsg = null
          },
          label = { Text(strings.adminStartTimeLabel) },
          placeholder = { Text("08:00") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("dialog_lesson_start"),
        )
        OutlinedTextField(
          value = endText,
          onValueChange = {
            endText = it
            errorMsg = null
          },
          label = { Text(strings.adminEndTimeLabel) },
          placeholder = { Text("08:45") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("dialog_lesson_end"),
        )
        if (!errorMsg.isNullOrBlank()) {
          Text(
            text = errorMsg.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val num = lessonNumText.trim().toIntOrNull()?.takeIf { it in 1..15 }
          val start = parseTimePair(startText)
          val end = parseTimePair(endText)
          if (
            num == null ||
              start == null ||
              end == null ||
              (start.first * 60 + start.second) >= (end.first * 60 + end.second)
          ) {
            errorMsg = strings.adminTimeFormatError
          } else {
            onSave(
              BellPeriod(
                lessonNumber = num,
                startHour = start.first,
                startMinute = start.second,
                endHour = end.first,
                endMinute = end.second,
                shift = initial.shift,
              )
            )
          }
        },
        modifier = Modifier.testTag("dialog_lesson_save"),
      ) {
        Text(strings.saveAction)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(strings.cancelAction)
      }
    },
  )
}

private fun parseTimePair(raw: String): Pair<Int, Int>? {
  val parts = raw.trim().split(":", ".", "-")
  if (parts.size != 2) return null
  val h = parts[0].toIntOrNull() ?: return null
  val m = parts[1].toIntOrNull() ?: return null
  if (h !in 0..23 || m !in 0..59) return null
  return h to m
}
