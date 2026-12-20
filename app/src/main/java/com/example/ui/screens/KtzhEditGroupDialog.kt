package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.KtzhClassGroup
import com.example.data.PersonalScheduleHelper
import com.example.ui.AppStrings

@Composable
internal fun KtzhEditGroupDialog(
  group: KtzhClassGroup,
  allClassNames: List<String>,
  strings: AppStrings,
  onSave: (newCustomTitle: String, newClassName: String, newSubject: String?) -> Unit,
  onDismiss: () -> Unit,
) {
  val initialDisplayTitle =
    remember(group, strings) {
      PersonalScheduleHelper.formatKtzhDisplayTitle(
        className = group.className,
        subject = group.subject,
        customTitle = group.customTitle,
        unspecifiedClassLabel = "",
      )
    }

  var titleInput by rememberSaveable(group.groupKey) { mutableStateOf(initialDisplayTitle) }
  var selectedClass by rememberSaveable(group.groupKey) { mutableStateOf(group.className) }
  var subjectInput by rememberSaveable(group.groupKey) { mutableStateOf(group.subject) }
  var classFilterQuery by rememberSaveable(group.groupKey) { mutableStateOf("") }

  val filteredSchoolClasses =
    remember(allClassNames, classFilterQuery) {
      val cleanQ = classFilterQuery.trim().lowercase()
      allClassNames
        .distinct()
        .filter { cls -> cleanQ.isEmpty() || cls.lowercase().contains(cleanQ) }
    }

  val chipColors =
    FilterChipDefaults.filterChipColors(
      selectedContainerColor = MaterialTheme.colorScheme.primary,
      selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
    )

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.Edit,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(20.dp),
        )
        Text(
          text = strings.kmzhEditGroupDialogTitle,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      }
    },
    text = {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .heightIn(max = 420.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedTextField(
          value = titleInput,
          onValueChange = { titleInput = it },
          label = { Text(strings.kmzhCustomTitleLabel) },
          placeholder = { Text(strings.kmzhCustomTitleHint) },
          singleLine = true,
          trailingIcon = {
            if (titleInput.isNotEmpty()) {
              IconButton(
                onClick = { titleInput = "" },
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(
                  imageVector = Icons.Filled.Close,
                  contentDescription = strings.cancelAction,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          },
          modifier = Modifier.fillMaxWidth().testTag("kmzh_rename_input"),
        )

        HorizontalDivider()

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.Class,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = strings.kmzhLinkClassLabel,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
          )
        }

        if (selectedClass.isNotBlank()) {
          Text(
            text = strings.kmzhLinkedClassBadge(selectedClass),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
          )
        }

        if (allClassNames.size > 6) {
          OutlinedTextField(
            value = classFilterQuery,
            onValueChange = { classFilterQuery = it },
            label = { Text(strings.selectClassLabel) },
            placeholder = { Text(strings.kmzhCustomClassPlaceholder) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("kmzh_class_search_input"),
          )
        }

        LazyRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          item(key = "no_class") {
            FilterChip(
              selected = selectedClass.isBlank(),
              onClick = { selectedClass = "" },
              colors = chipColors,
              label = { Text(strings.kmzhNoClassLinkedOption, maxLines = 1, softWrap = false) },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("kmzh_class_chip_none"),
            )
          }
          items(filteredSchoolClasses, key = { "cls_$it" }) { cls ->
            val isSelected =
              PersonalScheduleHelper.normalizeClassNameLabel(selectedClass)
                .equals(PersonalScheduleHelper.normalizeClassNameLabel(cls), ignoreCase = true)
            FilterChip(
              selected = isSelected,
              onClick = {
                selectedClass = cls
                classFilterQuery = ""
              },
              colors = chipColors,
              label = { Text(cls, maxLines = 1, softWrap = false) },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("kmzh_class_chip_$cls"),
            )
          }
        }

        OutlinedTextField(
          value = selectedClass,
          onValueChange = { selectedClass = it },
          label = { Text(strings.adminClassNameLabel) },
          placeholder = { Text(strings.kmzhCustomClassPlaceholder) },
          singleLine = true,
          trailingIcon = {
            if (selectedClass.isNotEmpty()) {
              IconButton(
                onClick = { selectedClass = "" },
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(
                  imageVector = Icons.Filled.Close,
                  contentDescription = strings.cancelAction,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          },
          modifier = Modifier.fillMaxWidth().testTag("kmzh_linked_class_input"),
        )

        OutlinedTextField(
          value = subjectInput,
          onValueChange = { subjectInput = it },
          label = { Text(strings.kmzhSubjectMatchLabel) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("kmzh_subject_match_input"),
        )

        Spacer(modifier = Modifier.height(2.dp))
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            titleInput.trim(),
            selectedClass.trim(),
            subjectInput.trim().takeIf { it.isNotBlank() },
          )
        },
        modifier =
          Modifier.minimumInteractiveComponentSize().testTag("confirm_edit_kmzh_group_btn"),
      ) {
        Text(strings.saveAction)
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("cancel_edit_kmzh_group_btn"),
      ) {
        Text(strings.cancelAction)
      }
    },
  )
}
