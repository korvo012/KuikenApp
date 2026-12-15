package com.example.ui.screens

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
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
import androidx.compose.material3.Button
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
import com.example.data.KmzhAiScanState
import com.example.data.MergedPersonalLesson
import com.example.data.PersonalScheduleHelper
import com.example.model.BellPeriod
import com.example.model.PersonalLessonSwapOverride
import com.example.model.PersonalTempLesson
import com.example.model.ShortTermPlanItem
import com.example.model.TeacherSchedule
import com.example.ui.AppStrings
import com.example.widget.KuikenKmzhWidgetReceiver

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

private data class KmzhScheduleGroup(
  val groupKey: String,
  val pdfFileName: String,
  val pdfInternalPath: String,
  val chapterTitle: String,
  val subject: String,
  val className: String,
  val rows: List<ShortTermPlanItem>,
)

@Composable
internal fun KmzhPlansTabContent(
  activeUserId: String,
  defaultSubject: String,
  allPlans: List<ShortTermPlanItem>,
  scanState: KmzhAiScanState,
  strings: AppStrings,
  onUploadPdf: (sourcePdfUri: Uri, defaultSubject: String) -> Unit,
  onDismissScanState: () -> Unit,
  onDeletePlan: (String) -> Unit,
  onOpenPdfFile: (filePath: String, title: String, subtitle: String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val canPinWidget =
    remember(context) {
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
        runCatching { AppWidgetManager.getInstance(context).isRequestPinAppWidgetSupported }
          .getOrDefault(false)
    }

  val pdfUploadLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        onUploadPdf(uri, defaultSubject)
      }
    }

  val todayIso = remember { PersonalScheduleHelper.todayIso() }
  var filterTodayOnly by rememberSaveable { mutableStateOf(false) }

  val groupedSchedules =
    remember(allPlans, activeUserId, filterTodayOnly, todayIso) {
      val owned =
        allPlans
          .filter { it.userId == activeUserId }
          .let { list -> if (filterTodayOnly) list.filter { it.dateIso == todayIso } else list }
      owned
        .groupBy { it.pdfInternalPath.ifBlank { it.id } }
        .entries
        .sortedByDescending { entry -> entry.value.maxOfOrNull { it.updatedAtMillis } ?: 0L }
        .map { (key, rows) ->
          val sortedRows =
            rows.sortedWith(
              compareBy<ShortTermPlanItem> { PersonalScheduleHelper.extractPlanRowOrder(it) }
                .thenBy { it.dateIso.ifBlank { "9999-99-99" } }
                .thenBy { it.id }
            )
          val first = sortedRows.first()
          val chapter =
            sortedRows.firstOrNull { it.chapter.isNotBlank() }?.chapter.orEmpty()
          KmzhScheduleGroup(
            groupKey = key,
            pdfFileName = first.pdfFileName,
            pdfInternalPath = first.pdfInternalPath,
            chapterTitle = chapter,
            subject = sortedRows.firstOrNull { it.subject.isNotBlank() }?.subject.orEmpty(),
            className = sortedRows.firstOrNull { it.className.isNotBlank() }?.className.orEmpty(),
            rows = sortedRows,
          )
        }
    }

  LazyColumn(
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
                    text = strings.kmzhAiScanningMsg,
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

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
        }
      }
    }

    if (groupedSchedules.isEmpty()) {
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
      items(groupedSchedules, key = { it.groupKey }) { group ->
        ElevatedCard(
          modifier = Modifier.fillMaxWidth().testTag("kmzh_group_${group.groupKey.hashCode()}"),
          colors =
            CardDefaults.elevatedCardColors(
              containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            ),
          shape = MaterialTheme.shapes.large,
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            // Chapter (Тарау) prominently at the top of the schedule
            if (group.chapterTitle.isNotBlank()) {
              Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                  Text(
                    text = strings.kmzhChapterLabel.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                  )
                  Text(
                    text = group.chapterTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                }
              }
            }

            if (group.subject.isNotBlank() || group.className.isNotBlank()) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = listOf(group.subject, group.className).filter { it.isNotBlank() }.joinToString(" • "),
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.weight(1f),
                )
                Surface(
                  color = MaterialTheme.colorScheme.secondaryContainer,
                  shape = RoundedCornerShape(8.dp),
                ) {
                  Text(
                    text = "${group.rows.size}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                  )
                }
              }
            }

            // Table column header
            Surface(
              color = MaterialTheme.colorScheme.surface,
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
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

            group.rows.forEachIndexed { idx, plan ->
              val prevChapter = if (idx == 0) group.chapterTitle else group.rows[idx - 1].chapter
              if (plan.chapter.isNotBlank() && idx > 0 && !plan.chapter.equals(prevChapter, ignoreCase = true)) {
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
              val isToday = plan.dateIso == todayIso
              Surface(
                color =
                  if (isToday) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                  else MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                shape = RoundedCornerShape(10.dp),
                border =
                  if (isToday) BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                  else null,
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

            if (group.pdfInternalPath.isNotBlank()) {
              FilledTonalButton(
                onClick = {
                  onOpenPdfFile(
                    group.pdfInternalPath,
                    group.pdfFileName.ifBlank { group.chapterTitle },
                    listOf(group.chapterTitle, group.subject).filter { it.isNotBlank() }.joinToString(" • "),
                  )
                },
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
              ) {
                Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = strings.kmzhPdfGroupTitle(group.pdfFileName.ifBlank { "PDF" }),
                  maxLines = 1,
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
