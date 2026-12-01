package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.ClassSchedule
import com.example.ui.AppStrings

@Composable
fun ClassPickerDialog(
  classSchedules: List<ClassSchedule>,
  selectedClassName: String,
  strings: AppStrings,
  onSelectClass: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val grouped = classSchedules.groupBy { it.gradeNumber }.toSortedMap()

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(text = strings.selectClassLabel) },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        grouped.forEach { (grade, classes) ->
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = "$grade${strings.gradeShortSuffix}",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Bold,
            )
            val rows = classes.chunked(3)
            rows.forEach { rowItems ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                rowItems.forEach { cls ->
                  val selected = cls.className == selectedClassName
                  Surface(
                    modifier =
                      Modifier.weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(MaterialTheme.shapes.small)
                        .clickable {
                          onSelectClass(cls.className)
                          onDismiss()
                        }
                        .testTag("dialog_class_${cls.className}"),
                    color =
                      if (selected) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.small,
                  ) {
                    Box(
                      modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                      contentAlignment = Alignment.Center,
                    ) {
                      Text(
                        text = cls.className,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color =
                          if (selected) MaterialTheme.colorScheme.onPrimary
                          else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                      )
                    }
                  }
                }
                repeat(3 - rowItems.size) {
                  Spacer(modifier = Modifier.weight(1f))
                }
              }
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) {
        Text(strings.cancelAction)
      }
    },
  )
}
