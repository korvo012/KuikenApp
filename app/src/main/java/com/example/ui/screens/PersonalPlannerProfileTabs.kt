package com.example.ui.screens

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.KmzhAiScanState
import com.example.data.KtzhClassGroup
import com.example.data.MergedPersonalLesson
import com.example.data.PersonalScheduleHelper
import com.example.model.BellPeriod
import com.example.model.PersonalLessonSwapOverride
import com.example.model.PersonalTempLesson
import com.example.model.ShortTermPlanItem
import com.example.model.TeacherSchedule
import com.example.ui.AppStrings
import com.example.ui.theme.EditorialAmberAccent
import com.example.ui.theme.EditorialBlueAccent
import com.example.ui.theme.EditorialInkCharcoal
import com.example.ui.theme.LocalResponsiveUiSpec
import com.example.widget.KuikenKmzhWidgetReceiver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun TempScheduleTabContent(
  activeUserId: String,
  matchedTeacher: TeacherSchedule?,
  allTeachers: List<TeacherSchedule>,
  allClassNames: List<String>,
  tempLessons: List<PersonalTempLesson>,
  userSwaps: List<PersonalLessonSwapOverride>,
  firstShiftPeriods: List<BellPeriod>,
  secondShiftPeriods: List<BellPeriod>,
  strings: AppStrings,
  onImportTeacherClass: (
    teacherId: Int,
    className: String,
    startDateIso: String,
    endDateIso: String,
  ) -> Unit,
  onUpsertTempLesson: (
    existingId: String?,
    startDateIso: String,
    endDateIso: String,
    dayIndex: Int,
    lessonNumber: Int,
    shift: Int,
    subject: String,
    className: String,
    room: String,
  ) -> Unit,
  onDeleteTempLesson: (String) -> Unit,
  onMoveOrSwapPersonalLesson: (
    sourceItem: MergedPersonalLesson,
    targetDayIndex: Int,
    targetLessonNumber: Int,
    targetShift: Int,
    occupying: MergedPersonalLesson?,
  ) -> Unit,
  onResetPersonalSwaps: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val todayIso = remember { PersonalScheduleHelper.todayIso() }
  val defaultWeekday = remember(todayIso) { PersonalScheduleHelper.weekdayIndexForIso(todayIso).coerceIn(0, 4) }
  var selectedWeekday by rememberSaveable { mutableIntStateOf(defaultWeekday) }
  var showImportDialog by remember { mutableStateOf(false) }
  var editingTempLesson by remember { mutableStateOf<PersonalTempLesson?>(null) }
  var slotPickerSource by remember { mutableStateOf<MergedPersonalLesson?>(null) }

  val userTempLessons =
    remember(tempLessons, activeUserId, todayIso) {
      tempLessons.filter {
        it.userId == activeUserId && !PersonalScheduleHelper.isExpiredBefore(todayIso, it.endDateIso)
      }
    }
  val mergedSchedule =
    remember(matchedTeacher, userTempLessons, userSwaps, firstShiftPeriods, secondShiftPeriods, todayIso) {
      PersonalScheduleHelper.buildMergedPersonalSchedule(
        teacher = matchedTeacher,
        userTempLessons = userTempLessons,
        userSwaps = userSwaps,
        firstShiftPeriods = firstShiftPeriods,
        secondShiftPeriods = secondShiftPeriods,
        referenceDateIso = todayIso,
      )
    }
  val dayMergedLessons = mergedSchedule.days.getOrElse(selectedWeekday) { emptyList() }

  LazyColumn(
    modifier = modifier.fillMaxSize().testTag("profile_temp_schedule_list"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item(key = "temp_isolation_info") {
      Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(12.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.Top,
        ) {
          Icon(
            imageVector = Icons.Filled.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
          )
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = strings.tempScheduleTitle,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = strings.tempScheduleIsolationNote,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Text(
              text = strings.tempAutoExpireNote,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
            )
            if (matchedTeacher == null) {
              Text(
                text = strings.tempNoTeacherLinkedHint,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }

    if (mergedSchedule.conflictCount > 0) {
      item(key = "temp_conflict_warning") {
        ElevatedCard(
          modifier = Modifier.fillMaxWidth().testTag("temp_conflict_warning_card"),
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
                text = strings.tempConflictBannerMsg(mergedSchedule.conflictCount),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
              )
            }
          }
        }
      }
    }

    item(key = "temp_actions_row") {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Button(
          onClick = { showImportDialog = true },
          modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("add_temp_lesson_btn"),
        ) {
          Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(strings.addTempLessonBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (mergedSchedule.hasPersonalMoves) {
          OutlinedButton(
            onClick = onResetPersonalSwaps,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("reset_personal_swaps_btn"),
          ) {
            Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(strings.tempResetMovesBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        }
      }
    }

    item(key = "temp_weekday_chips") {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(5) { dayIdx ->
          val dayConflicts = mergedSchedule.days[dayIdx].count { it.hasConflict }
          val dayCount = mergedSchedule.days[dayIdx].size
          val short = strings.weekdayShortNames.getOrElse(dayIdx) { "" }
          val suffix = if (dayConflicts > 0) " (!)" else if (dayCount > 0) " ($dayCount)" else ""
          FilterChip(
            selected = selectedWeekday == dayIdx,
            onClick = { selectedWeekday = dayIdx },
            label = { Text("$short$suffix") },
            modifier = Modifier.minimumInteractiveComponentSize(),
          )
        }
      }
    }

    if (dayMergedLessons.isEmpty()) {
      item(key = "temp_day_empty") {
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier.fillMaxWidth(),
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
      items(dayMergedLessons, key = { "merged_${it.key}_${it.lesson.shift}_${it.lesson.lessonNumber}" }) { item ->
        MergedPersonalLessonCard(
          item = item,
          strings = strings,
          onMoveOrSwap = { slotPickerSource = item },
        )
      }
    }

    if (userTempLessons.isNotEmpty()) {
      item(key = "temp_added_section_header") {
        HorizontalDivider(modifier = Modifier.padding(top = 4.dp))
        Text(
          text = "${strings.tempListSectionTitle} (${userTempLessons.size})",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier.padding(top = 6.dp),
        )
      }

      items(userTempLessons, key = { "temp_raw_${it.id}" }) { temp ->
        val isActive = PersonalScheduleHelper.isDateInRange(todayIso, temp.startDateIso, temp.endDateIso)
        val dayName = strings.weekdayShortNames.getOrElse(temp.dayIndex) { "" }
        ElevatedCard(
          modifier = Modifier.fillMaxWidth().testTag("temp_lesson_card_${temp.id}"),
          colors =
            CardDefaults.elevatedCardColors(
              containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
            ),
          shape = MaterialTheme.shapes.medium,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Surface(
                  color =
                    if (isActive) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant,
                  shape = RoundedCornerShape(50),
                ) {
                  Text(
                    text = if (isActive) strings.tempActiveBadge else strings.tempInactiveBadge,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color =
                      if (isActive) MaterialTheme.colorScheme.onPrimaryContainer
                      else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                  )
                }
                Text(
                  text = "$dayName • ${temp.lessonNumber}. ${temp.timeRange}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Text(
                text = "${temp.className} • ${temp.subject}" +
                  if (temp.room.isNotBlank()) " (${temp.room})" else "",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text =
                  strings.tempDateRangeSummary(
                    PersonalScheduleHelper.formatDisplayDate(temp.startDateIso),
                    PersonalScheduleHelper.formatDisplayDate(temp.endDateIso),
                  ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            IconButton(
              onClick = { editingTempLesson = temp },
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(Icons.Filled.Edit, contentDescription = strings.editAction)
            }
            IconButton(
              onClick = { onDeleteTempLesson(temp.id) },
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(
                Icons.Filled.Delete,
                contentDescription = strings.deleteAction,
                tint = MaterialTheme.colorScheme.error,
              )
            }
          }
        }
      }
    }

    item { Spacer(modifier = Modifier.height(12.dp)) }
  }

  if (showImportDialog) {
    ImportTempTeacherClassDialog(
      allTeachers = allTeachers,
      firstShiftPeriods = firstShiftPeriods,
      secondShiftPeriods = secondShiftPeriods,
      strings = strings,
      onConfirmImport = { tid, cls, startIso, endIso ->
        onImportTeacherClass(tid, cls, startIso, endIso)
        showImportDialog = false
      },
      onDismiss = { showImportDialog = false },
    )
  }

  val editingItem = editingTempLesson
  if (editingItem != null) {
    AddEditTempLessonDialog(
      initial = editingItem,
      firstShiftPeriods = firstShiftPeriods,
      secondShiftPeriods = secondShiftPeriods,
      knownClassNames = allClassNames,
      strings = strings,
      onSave = { startIso, endIso, dayIdx, num, shiftInt, subj, cls, rm ->
        onUpsertTempLesson(editingItem.id, startIso, endIso, dayIdx, num, shiftInt, subj, cls, rm)
        editingTempLesson = null
      },
      onDismiss = { editingTempLesson = null },
    )
  }

  val pickingSource = slotPickerSource
  if (pickingSource != null) {
    PersonalSlotPickerDialog(
      sourceItem = pickingSource,
      mergedSchedule = mergedSchedule,
      firstShiftPeriods = firstShiftPeriods,
      secondShiftPeriods = secondShiftPeriods,
      strings = strings,
      onPickSlot = { targetDay, targetNum, targetShift, occupying ->
        onMoveOrSwapPersonalLesson(pickingSource, targetDay, targetNum, targetShift, occupying)
        slotPickerSource = null
      },
      onDismiss = { slotPickerSource = null },
    )
  }
}

@Composable
internal fun MergedPersonalLessonCard(
  item: MergedPersonalLesson,
  strings: AppStrings,
  onMoveOrSwap: () -> Unit,
) {
  val border =
    when {
      item.hasConflict -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.error)
      item.isTemporary -> BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
      else -> null
    }
  val bgColor =
    when {
      item.hasConflict -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
      item.isTemporary -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
      else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
    }

  Surface(
    color = bgColor,
    shape = MaterialTheme.shapes.medium,
    border = border,
    modifier = Modifier.fillMaxWidth().testTag("merged_lesson_${item.key}"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.Schedule,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = "${item.lesson.lessonNumber}. ${item.lesson.timeRange}",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
          )
          if (item.isTemporary) {
            Surface(
              color = MaterialTheme.colorScheme.primary,
              shape = RoundedCornerShape(50),
            ) {
              Text(
                text = strings.tempBadgeShort,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
              )
            }
          }
          if (item.isPersonallyMoved) {
            Surface(
              color = MaterialTheme.colorScheme.tertiaryContainer,
              shape = RoundedCornerShape(50),
            ) {
              Text(
                text = strings.tempMovedBadge,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
              )
            }
          }
        }
        item.lesson.room?.takeIf { it.isNotBlank() }?.let { rm ->
          Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = RoundedCornerShape(8.dp),
          ) {
            Text(
              text = rm,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }
        }
      }

      Text(
        text = "${item.lesson.className} • ${item.lesson.subject}",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
      )

      if (item.hasConflict && !item.conflictWithLabel.isNullOrBlank()) {
        Text(
          text = "⚠ ${item.conflictWithLabel}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.error,
          fontWeight = FontWeight.SemiBold,
        )
      }

      OutlinedButton(
        onClick = onMoveOrSwap,
        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("move_swap_btn_${item.key}"),
      ) {
        Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(strings.tempMoveSwapBtn)
      }
    }
  }
}

@Composable
internal fun KmzhPlansTabContent(
  activeUserId: String,
  defaultSubject: String,
  allClassNames: List<String> = emptyList(),
  allPlans: List<ShortTermPlanItem>,
  scanState: KmzhAiScanState,
  strings: AppStrings,
  onUploadPdf: (sourcePdfUri: Uri, defaultSubject: String) -> Unit,
  onDismissScanState: () -> Unit,
  onDeletePlan: (String) -> Unit,
  onDeletePlanGroup: (List<String>) -> Unit = {},
  onUpdatePlanGroup: (
    ids: List<String>,
    newCustomTitle: String,
    newClassName: String,
    newSubject: String?,
  ) -> Unit = { _, _, _, _ -> },
  onOpenPdfFile: (filePath: String, title: String, subtitle: String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val canPinWidget by
    produceState(initialValue = false, context) {
      value =
        withContext(Dispatchers.IO) {
          Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            runCatching { AppWidgetManager.getInstance(context).isRequestPinAppWidgetSupported }
              .getOrDefault(false)
        }
    }

  val pdfUploadLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        onUploadPdf(uri, defaultSubject)
      }
    }

  val todayIso = remember { PersonalScheduleHelper.todayIso() }
  var filterTodayOnly by rememberSaveable { mutableStateOf(false) }
  var selectedGroupKey by rememberSaveable { mutableStateOf<String?>(null) }

  val classGroups =
    remember(allPlans, activeUserId) {
      PersonalScheduleHelper.groupKtzhByClassAndSubject(allPlans, activeUserId)
    }
  val activeGroup =
    remember(classGroups, selectedGroupKey) {
      selectedGroupKey?.let { key -> classGroups.firstOrNull { it.groupKey == key } }
    }
  val dailySummaries =
    remember(classGroups, todayIso) {
      PersonalScheduleHelper.buildDailySummaryByClass(classGroups, todayIso)
    }
  val summaryByGroupKey =
    remember(dailySummaries) { dailySummaries.associateBy { it.groupKey } }

  var detailTodayOnly by rememberSaveable(activeGroup?.groupKey) { mutableStateOf(false) }
  var pendingDeleteGroup by remember { mutableStateOf<KtzhClassGroup?>(null) }
  var pendingEditGroup by remember { mutableStateOf<KtzhClassGroup?>(null) }
  val listState = rememberLazyListState()

  BackHandler(enabled = activeGroup != null) {
    selectedGroupKey = null
  }

  pendingEditGroup?.let { target ->
    KtzhEditGroupDialog(
      group = target,
      allClassNames = allClassNames,
      strings = strings,
      onSave = { newCustomTitle, newClassName, newSubject ->
        val updatedSubject = newSubject ?: target.subject
        onUpdatePlanGroup(
          target.rows.map { it.id },
          newCustomTitle,
          newClassName,
          newSubject,
        )
        if (selectedGroupKey == target.groupKey) {
          selectedGroupKey =
            PersonalScheduleHelper.computeKtzhGroupKey(
              className = newClassName,
              subject = updatedSubject,
              customTitle = newCustomTitle,
              fallbackId = target.pdfFiles.firstOrNull()?.first ?: target.rows.firstOrNull()?.id.orEmpty(),
            )
        }
        pendingEditGroup = null
      },
      onDismiss = { pendingEditGroup = null },
    )
  }

  pendingDeleteGroup?.let { target ->
    val displayTitle =
      PersonalScheduleHelper.formatKtzhDisplayTitle(
        className = target.className,
        subject = target.subject,
        customTitle = target.customTitle,
        unspecifiedClassLabel = strings.kmzhClassUnspecified,
      )
    AlertDialog(
      onDismissRequest = { pendingDeleteGroup = null },
      title = { Text(strings.kmzhRemoveClassConfirmTitle) },
      text = {
        Text(strings.kmzhRemoveClassConfirmMsg(displayTitle, target.rows.size))
      },
      confirmButton = {
        Button(
          onClick = {
            onDeletePlanGroup(target.rows.map { it.id })
            if (selectedGroupKey == target.groupKey) {
              selectedGroupKey = null
            }
            pendingDeleteGroup = null
          },
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.error,
              contentColor = MaterialTheme.colorScheme.onError,
            ),
          modifier = Modifier.minimumInteractiveComponentSize().testTag("confirm_delete_kmzh_group_btn"),
        ) {
          Text(strings.kmzhRemoveClassBtn)
        }
      },
      dismissButton = {
        TextButton(
          onClick = { pendingDeleteGroup = null },
          modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
          Text(strings.cancelAction)
        }
      },
    )
  }

  val spec = LocalResponsiveUiSpec.current
  val gridColumns = if (spec.isTablet) 4 else 2

  if (activeGroup != null) {
    val activeTitle =
      PersonalScheduleHelper.formatKtzhDisplayTitle(
        className = activeGroup.className,
        subject = activeGroup.subject,
        customTitle = activeGroup.customTitle,
        unspecifiedClassLabel = strings.kmzhClassUnspecified,
      )
    val detailRows =
      remember(activeGroup.rows, detailTodayOnly, todayIso) {
        if (detailTodayOnly) activeGroup.rows.filter { it.dateIso == todayIso } else activeGroup.rows
      }

    LazyColumn(
      modifier = modifier.fillMaxSize().testTag("kmzh_class_detail_list"),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      item(key = "kmzh_detail_header") {
        Row(
          modifier = Modifier.fillMaxWidth().testTag("kmzh_class_detail_header"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          IconButton(
            onClick = { selectedGroupKey = null },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("kmzh_class_back_btn"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = strings.entBackBtn,
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = activeTitle,
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
            val metaText =
              if (activeGroup.customTitle.isNotBlank() && activeGroup.className.isNotBlank()) {
                "${strings.kmzhLinkedClassBadge(activeGroup.className)} • ${strings.kmzhLessonsCountBadge(activeGroup.rows.size)}"
              } else {
                strings.kmzhLessonsCountBadge(activeGroup.rows.size)
              }
            Text(
              text = metaText,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          IconButton(
            onClick = { pendingEditGroup = activeGroup },
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .testTag("edit_kmzh_group_detail_btn"),
          ) {
            Icon(
              imageVector = Icons.Filled.Edit,
              contentDescription = strings.kmzhEditGroupBtn,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
          }
          IconButton(
            onClick = { pendingDeleteGroup = activeGroup },
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .testTag("delete_kmzh_group_${activeGroup.groupKey.hashCode()}"),
          ) {
            Icon(
              imageVector = Icons.Filled.Delete,
              contentDescription = strings.kmzhRemoveClassBtn,
              tint = MaterialTheme.colorScheme.error,
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }

      item(key = "kmzh_detail_filters") {
        LazyRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          item(key = "filter_all") {
            FilterChip(
              selected = !detailTodayOnly,
              onClick = { detailTodayOnly = false },
              label = { Text(strings.kmzhAllFilterChip, maxLines = 1, softWrap = false) },
              modifier = Modifier.minimumInteractiveComponentSize(),
            )
          }
          item(key = "filter_today") {
            FilterChip(
              selected = detailTodayOnly,
              onClick = { detailTodayOnly = true },
              label = { Text(strings.kmzhTodayFilterChip, maxLines = 1, softWrap = false) },
              modifier = Modifier.minimumInteractiveComponentSize(),
            )
          }
          item(key = "link_class_chip") {
            FilterChip(
              selected = activeGroup.className.isNotBlank(),
              onClick = { pendingEditGroup = activeGroup },
              leadingIcon = {
                Icon(
                  imageVector = Icons.Filled.Edit,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
              },
              label = {
                Text(
                  text =
                    if (activeGroup.className.isNotBlank()) {
                      "${strings.kmzhEditGroupBtn} • ${activeGroup.className}"
                    } else {
                      "${strings.kmzhEditGroupBtn} / ${strings.selectClassLabel}"
                    },
                  maxLines = 1,
                  softWrap = false,
                )
              },
              modifier =
                Modifier.minimumInteractiveComponentSize()
                  .testTag("kmzh_detail_link_class_chip"),
            )
          }
        }
      }

      if (activeGroup.chapterTitle.isNotBlank() && !detailTodayOnly) {
        item(key = "kmzh_detail_chapter_banner") {
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
              verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              Text(
                text = strings.kmzhChapterLabel.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = activeGroup.chapterTitle,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
            }
          }
        }
      }

      if (detailRows.isEmpty()) {
        item(key = "kmzh_detail_today_empty") {
          val upcoming = summaryByGroupKey[activeGroup.groupKey]?.nextLesson
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = strings.kmzhNoLessonToday,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              if (upcoming != null) {
                Text(
                  text =
                    strings.kmzhNextTopicLabel(
                      PersonalScheduleHelper.formatDisplayDate(upcoming.dateIso),
                      upcoming.topic,
                    ),
                  style = MaterialTheme.typography.bodySmall,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }
        }
      } else {
        item(key = "kmzh_detail_table_header") {
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = strings.kmzhTableDateHeader,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.width(74.dp),
              )
              Text(
                text = "${strings.kmzhTableTopicHeader} / ${strings.kmzhTableObjectiveHeader}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
              )
            }
          }
        }

        itemsIndexed(
          items = detailRows,
          key = { _, plan -> "kmzh_row_${activeGroup.groupKey}_${plan.id}" },
          contentType = { _, _ -> "ktzh_row" },
        ) { idx, plan ->
          val prevChapter = if (idx == 0) activeGroup.chapterTitle else detailRows[idx - 1].chapter
          val showChapterDivider =
            plan.chapter.isNotBlank() &&
              (idx > 0 && !plan.chapter.equals(prevChapter, ignoreCase = true) ||
                (idx == 0 && detailTodayOnly))
          val isToday = plan.dateIso == todayIso
          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            if (showChapterDivider) {
              Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = "${strings.kmzhChapterLabel}: ${plan.chapter}",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
              }
            }
            Surface(
              color =
                if (isToday) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
              shape = RoundedCornerShape(10.dp),
              border =
                if (isToday) BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                else BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier.fillMaxWidth().testTag("kmzh_card_${plan.id}"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top,
              ) {
                Column(modifier = Modifier.width(74.dp)) {
                  Text(
                    text = PersonalScheduleHelper.formatDisplayDate(plan.dateIso),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color =
                      if (isToday) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    text = "${idx + 1}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Column(
                  modifier = Modifier.weight(1f),
                  verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                  Text(
                    text = plan.topic,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                  )
                  if (plan.objective.isNotBlank()) {
                    Text(
                      text = plan.objective,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                IconButton(
                  onClick = { onDeletePlan(plan.id) },
                  modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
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
      }

      if (activeGroup.pdfFiles.isNotEmpty()) {
        item(key = "kmzh_detail_pdf_footer") {
          Column(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            activeGroup.pdfFiles.forEach { (pdfPath, pdfName) ->
              FilledTonalButton(
                onClick = {
                  onOpenPdfFile(
                    pdfPath,
                    pdfName.ifBlank { activeTitle },
                    activeTitle,
                  )
                },
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
              ) {
                Icon(
                  Icons.Filled.PictureAsPdf,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = strings.kmzhPdfGroupTitle(pdfName.ifBlank { "PDF" }),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }

      item { Spacer(modifier = Modifier.height(12.dp)) }
    }
    return
  }

  val groupTileRows = remember(classGroups, gridColumns) { classGroups.chunked(gridColumns) }
  val accentCycle = remember { listOf(EditorialBlueAccent, EditorialAmberAccent, EditorialInkCharcoal) }

  LazyColumn(
    state = listState,
    modifier = modifier.fillMaxSize().testTag("profile_kmzh_list"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item(key = "kmzh_widget_card") {
      ElevatedCard(
        modifier = Modifier.fillMaxWidth().testTag("kmzh_pin_widget_card"),
        colors =
          CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
          ),
        shape = MaterialTheme.shapes.large,
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.CalendarToday,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text = strings.kmzhPinWidgetCardTitle,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
          }
          Text(
            text = strings.kmzhPinWidgetCardSubtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
          )
          if (canPinWidget && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            FilledTonalButton(
              onClick = {
                val manager = AppWidgetManager.getInstance(context)
                val provider = ComponentName(context, KuikenKmzhWidgetReceiver::class.java)
                manager.requestPinAppWidget(provider, null, null)
              },
              modifier =
                Modifier.fillMaxWidth()
                  .minimumInteractiveComponentSize()
                  .testTag("pin_kmzh_widget_btn"),
            ) {
              Icon(Icons.Filled.Widgets, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text(strings.kmzhPinWidgetBtn)
            }
          }
        }
      }
    }

    item(key = "kmzh_upload_controls") {
      val isScanning = scanState is KmzhAiScanState.Scanning
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
          onClick = { pdfUploadLauncher.launch(arrayOf("application/pdf")) },
          enabled = !isScanning,
          modifier =
            Modifier.fillMaxWidth()
              .minimumInteractiveComponentSize()
              .testTag("upload_kmzh_pdf_ai_btn"),
        ) {
          if (isScanning) {
            CircularProgressIndicator(
              modifier = Modifier.size(18.dp),
              strokeWidth = 2.dp,
              color = MaterialTheme.colorScheme.onPrimary,
            )
          } else {
            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
          }
          Spacer(modifier = Modifier.width(8.dp))
          Text(strings.kmzhUploadPdfAiBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }

        when (scanState) {
          is KmzhAiScanState.Scanning -> {
            Surface(
              color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
              shape = MaterialTheme.shapes.medium,
              modifier = Modifier.fillMaxWidth().testTag("kmzh_ai_scanning_banner"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.5.dp)
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text =
                      strings.kmzhAiScanningProgressMsg(
                        scanState.currentPage,
                        scanState.totalPages,
                        scanState.extractedCount,
                      ),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                  )
                  Text(
                    text = scanState.fileName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }
          is KmzhAiScanState.Success -> {
            Surface(
              color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f),
              shape = MaterialTheme.shapes.medium,
              modifier = Modifier.fillMaxWidth().testTag("kmzh_ai_success_banner"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.CheckCircle,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(20.dp),
                )
                Text(
                  text = strings.kmzhAiSuccessMsg(scanState.itemCount),
                  style = MaterialTheme.typography.bodySmall,
                  fontWeight = FontWeight.SemiBold,
                  modifier = Modifier.weight(1f),
                )
                IconButton(
                  onClick = onDismissScanState,
                  modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                  Icon(Icons.Filled.Close, contentDescription = strings.closePostBtn)
                }
              }
            }
          }
          is KmzhAiScanState.Error -> {
            Surface(
              color = MaterialTheme.colorScheme.errorContainer,
              shape = MaterialTheme.shapes.medium,
              modifier = Modifier.fillMaxWidth().testTag("kmzh_ai_error_banner"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.ErrorOutline,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.error,
                  modifier = Modifier.size(20.dp),
                )
                Text(
                  text = scanState.message,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onErrorContainer,
                  modifier = Modifier.weight(1f),
                )
                IconButton(
                  onClick = onDismissScanState,
                  modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                  Icon(Icons.Filled.Close, contentDescription = strings.closePostBtn)
                }
              }
            }
          }
          KmzhAiScanState.Idle -> Unit
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          FilterChip(
            selected = !filterTodayOnly,
            onClick = { filterTodayOnly = false },
            label = { Text(strings.kmzhAllFilterChip) },
            modifier = Modifier.minimumInteractiveComponentSize(),
          )
          FilterChip(
            selected = filterTodayOnly,
            onClick = { filterTodayOnly = true },
            label = { Text(strings.kmzhTodayFilterChip) },
            modifier = Modifier.minimumInteractiveComponentSize(),
          )
          if (classGroups.isNotEmpty()) {
            Spacer(modifier = Modifier.weight(1f))
            Surface(
              color = MaterialTheme.colorScheme.secondaryContainer,
              shape = RoundedCornerShape(10.dp),
            ) {
              Text(
                text = strings.kmzhClassCountChip(classGroups.size),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              )
            }
          }
        }
      }
    }

    if (classGroups.isEmpty()) {
      item(key = "kmzh_empty") {
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = strings.kmzhEmptyMsg,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp),
          )
        }
      }
    } else {
      if (!filterTodayOnly) {
        item(key = "kmzh_classes_grid_header") {
          Text(
            text = strings.kmzhClassesGridTitle,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }

        itemsIndexed(
          items = groupTileRows,
          key = { _, row -> "ktzh_grid_row_" + row.joinToString("_") { it.groupKey } },
          contentType = { _, _ -> "ktzh_square_tile_row" },
        ) { rowIndex, rowGroups ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            rowGroups.forEachIndexed { colIndex, group ->
              val flatIdx = rowIndex * gridColumns + colIndex
              val accent = accentCycle[flatIdx % accentCycle.size]
              val tileTitle =
                PersonalScheduleHelper.formatKtzhDisplayTitle(
                  className = group.className,
                  subject = group.subject,
                  customTitle = group.customTitle,
                  unspecifiedClassLabel = strings.kmzhClassUnspecified,
                )
              val summary = summaryByGroupKey[group.groupKey]
              val previewSubtitle =
                summary?.todayLessons?.firstOrNull()?.topic?.takeIf { it.isNotBlank() }
                  ?: group.chapterTitle
              KtzhClassSquareTile(
                group = group,
                title = tileTitle,
                linkedClassLabel =
                  if (group.customTitle.isNotBlank()) {
                    PersonalScheduleHelper.formatKtzhClassLabelForTile(group.className)
                  } else {
                    ""
                  },
                lessonCountBadge = strings.kmzhLessonsCountBadge(group.rows.size),
                subtitlePreview = previewSubtitle,
                accentColor = accent,
                editLabel = strings.kmzhEditGroupBtn,
                removeLabel = strings.kmzhRemoveClassBtn,
                onClick = { selectedGroupKey = group.groupKey },
                onEditClick = { pendingEditGroup = group },
                onDeleteClick = { pendingDeleteGroup = group },
                modifier = Modifier.weight(1f),
              )
            }
            repeat((gridColumns - rowGroups.size).coerceAtLeast(0)) {
              Spacer(modifier = Modifier.weight(1f))
            }
          }
        }
      }

      // Multi-class Today Topics Overview (shows today's topic for EVERY scanned class)
      item(key = "kmzh_today_overview_header") {
        Surface(
          color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier.fillMaxWidth().testTag("kmzh_today_overview_card"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.weight(1f),
            ) {
              Icon(
                imageVector = Icons.Filled.CalendarToday,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = strings.kmzhTodayAllClassesHeader(dailySummaries.size),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
              )
            }
            Text(
              text = PersonalScheduleHelper.formatDisplayDate(todayIso),
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }

      items(
        items = dailySummaries,
        key = { "today_summary_${it.groupKey}" },
        contentType = { "ktzh_today_summary" },
      ) { summary ->
        val hasToday = summary.todayLessons.isNotEmpty()
        val classSubjectTitle =
          PersonalScheduleHelper.formatKtzhDisplayTitle(
            className = summary.className,
            subject = summary.subject,
            customTitle = summary.customTitle,
            unspecifiedClassLabel = strings.kmzhClassUnspecified,
          )
        val badgeTitle =
          if (summary.customTitle.isNotBlank() && summary.className.isNotBlank()) {
            "$classSubjectTitle • ${PersonalScheduleHelper.formatKtzhClassLabelForTile(summary.className)}"
          } else {
            classSubjectTitle
          }
        Surface(
          color =
            if (hasToday) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
          shape = MaterialTheme.shapes.medium,
          border =
            if (hasToday) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
            else BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier =
            Modifier.fillMaxWidth()
              .clickable { selectedGroupKey = summary.groupKey }
              .testTag("today_summary_card_${summary.groupKey.hashCode()}"),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Surface(
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.weight(1f, fill = false),
              ) {
                Text(
                  text = badgeTitle,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
              }
              if (hasToday) {
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                  color = MaterialTheme.colorScheme.primaryContainer,
                  shape = RoundedCornerShape(8.dp),
                ) {
                  Text(
                    text = strings.kmzhTodayBadge,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                  )
                }
              }
            }

            if (hasToday) {
              summary.todayLessons.forEachIndexed { idx, lesson ->
                if (idx > 0) {
                  HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                }
                if (lesson.chapter.isNotBlank()) {
                  Text(
                    text = "${strings.kmzhChapterLabel}: ${lesson.chapter}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
                Text(
                  text = lesson.topic,
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                if (lesson.objective.isNotBlank()) {
                  Text(
                    text = lesson.objective,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            } else {
              Text(
                text = strings.kmzhNoLessonToday,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              summary.nextLesson?.let { upcoming ->
                Text(
                  text =
                    strings.kmzhNextTopicLabel(
                      PersonalScheduleHelper.formatDisplayDate(upcoming.dateIso),
                      upcoming.topic,
                    ),
                  style = MaterialTheme.typography.bodySmall,
                  fontWeight = FontWeight.Medium,
                  color = MaterialTheme.colorScheme.primary,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }
    }

    item { Spacer(modifier = Modifier.height(12.dp)) }
  }
}

@Composable
private fun KtzhClassSquareTile(
  group: KtzhClassGroup,
  title: String,
  linkedClassLabel: String,
  lessonCountBadge: String,
  subtitlePreview: String,
  accentColor: Color,
  editLabel: String,
  removeLabel: String,
  onClick: () -> Unit,
  onEditClick: () -> Unit,
  onDeleteClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier =
      modifier
        .aspectRatio(0.96f)
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(18.dp))
        .clickable(onClick = onClick)
        .testTag("kmzh_group_${group.groupKey.hashCode()}"),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.3.dp, MaterialTheme.colorScheme.outlineVariant),
    shape = RoundedCornerShape(18.dp),
    shadowElevation = 0.dp,
  ) {
    Column(
      modifier = Modifier.fillMaxSize().padding(10.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            Modifier.size(32.dp)
              .clip(RoundedCornerShape(9.dp))
              .background(accentColor),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.MenuBook,
            contentDescription = title,
            tint = Color.White,
            modifier = Modifier.size(18.dp),
          )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = onEditClick,
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .testTag("edit_kmzh_group_${group.groupKey.hashCode()}"),
          ) {
            Icon(
              imageVector = Icons.Filled.Edit,
              contentDescription = editLabel,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
          }
          IconButton(
            onClick = onDeleteClick,
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .testTag("delete_kmzh_group_${group.groupKey.hashCode()}"),
          ) {
            Icon(
              imageVector = Icons.Filled.Delete,
              contentDescription = removeLabel,
              tint = MaterialTheme.colorScheme.error,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(4.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(999.dp),
          ) {
            Text(
              text = lessonCountBadge,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              maxLines = 1,
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            )
          }
          if (linkedClassLabel.isNotBlank()) {
            Surface(
              color = MaterialTheme.colorScheme.secondaryContainer,
              shape = RoundedCornerShape(999.dp),
            ) {
              Text(
                text = linkedClassLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
              )
            }
          }
        }
        if (subtitlePreview.isNotBlank()) {
          Text(
            text = subtitlePreview,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.Bottom,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Icon(
            imageVector = Icons.Filled.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}
