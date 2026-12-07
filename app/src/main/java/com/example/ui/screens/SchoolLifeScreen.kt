package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.model.ClubsModuleType
import com.example.model.SchoolLifeCategory
import com.example.model.SchoolLifeSection
import com.example.model.TeacherLessonItem
import com.example.model.TeacherSchedule
import com.example.ui.AppStrings
import com.example.ui.MainUiState
import com.example.ui.theme.LocalResponsiveUiSpec

@Composable
fun SchoolLifeScreen(
  uiState: MainUiState,
  strings: AppStrings,
  onSelectCategory: (SchoolLifeCategory) -> Unit,
  onQueryChange: (String) -> Unit,
  onOpenPortalUrl: (String) -> Unit,
  onSelectWidgetTeacher: (Int?) -> Unit,
  onSetRemindersEnabled: (Boolean) -> Unit,
  onUpsertTeacher: (Int?, String, String?, String?, String?, String?, String?) -> Unit,
  onDeleteTeacher: (Int) -> Unit,
  onUpsertTeacherLesson: (Int, Int, TeacherLessonItem) -> Unit,
  onDeleteTeacherLesson: (Int, Int, String) -> Unit,
  onResetTeachers: () -> Unit,
  onFocusedBack: () -> Unit = { onSelectCategory(SchoolLifeCategory.ALL) },
  modifier: Modifier = Modifier,
) {
  val lang = uiState.language
  val categories =
    remember(strings) {
      listOf(
        SchoolLifeCategory.ALL to strings.filterAll,
        SchoolLifeCategory.CLUBS to strings.filterClubs,
        SchoolLifeCategory.CANTEEN to strings.filterCanteen,
        SchoolLifeCategory.LIBRARY to strings.filterLibrary,
        SchoolLifeCategory.SAFETY to strings.filterSafety,
        SchoolLifeCategory.ADMINISTRATION to strings.filterAdmin,
        SchoolLifeCategory.DOCUMENTS to strings.filterDocs,
      )
    }

  var showTeachersTab by rememberSaveable { mutableStateOf(false) }
  var teacherSearchQuery by rememberSaveable { mutableStateOf("") }
  var selectedTeacherIdDetail by rememberSaveable { mutableStateOf<Int?>(null) }
  var teacherWeekdayIndex by rememberSaveable { mutableIntStateOf(uiState.selectedWeekdayIndex) }
  var isTeacherFullWeekMode by rememberSaveable { mutableStateOf(true) }

  var showEditTeacherDialog by remember { mutableStateOf(false) }
  var editingTeacher by remember { mutableStateOf<TeacherSchedule?>(null) }

  var showEditLessonDialog by remember { mutableStateOf(false) }
  var editingLessonTeacherId by remember { mutableStateOf<Int?>(null) }
  var editingLessonDayIndex by remember { mutableIntStateOf(0) }
  var editingLessonItem by remember { mutableStateOf<TeacherLessonItem?>(null) }
  var activeClubsModule by rememberSaveable { mutableStateOf<ClubsModuleType?>(null) }

  val selectedTeacherDetail =
    remember(selectedTeacherIdDetail, uiState.teacherSchedules) {
      selectedTeacherIdDetail?.let { tid ->
        uiState.teacherSchedules.firstOrNull { it.teacherId == tid }
      }
    }

  val filteredTeachers =
    remember(teacherSearchQuery, uiState.teacherSchedules) {
      val normalized = teacherSearchQuery.trim().lowercase()
      if (normalized.isEmpty()) {
        uiState.teacherSchedules
      } else {
        uiState.teacherSchedules.filter { teacher ->
          teacher.teacherName.lowercase().contains(normalized) ||
            (teacher.defaultRoom?.lowercase()?.contains(normalized) == true) ||
            (teacher.homeroomClass?.lowercase()?.contains(normalized) == true) ||
            teacher.teacherId.toString() == normalized ||
            teacher.days.any { day ->
              day.any {
                it.subject.lowercase().contains(normalized) ||
                  it.className.lowercase().contains(normalized)
              }
            }
        }
      }
    }

  LaunchedEffect(uiState.selectedCategory) {
    if (uiState.selectedCategory != SchoolLifeCategory.ALL) {
      showTeachersTab = false
      selectedTeacherIdDetail = null
    }
  }

  val isFocusedCategory = uiState.selectedCategory != SchoolLifeCategory.ALL && !showTeachersTab

  BackHandler(enabled = selectedTeacherIdDetail != null || showTeachersTab || isFocusedCategory) {
    when {
      selectedTeacherIdDetail != null -> selectedTeacherIdDetail = null
      showTeachersTab -> showTeachersTab = false
      isFocusedCategory -> onFocusedBack()
    }
  }

  val focusedCategoryTitle =
    remember(uiState.selectedCategory, categories) {
      categories.firstOrNull { it.first == uiState.selectedCategory }?.second
        ?: strings.schoolLifeHeader
    }

  val spec = LocalResponsiveUiSpec.current

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 840.dp).fillMaxSize(),
      contentPadding = PaddingValues(horizontal = spec.horizontalPadding, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      if (isFocusedCategory) {
        item(key = "focused_category_header", contentType = "header") {
          Row(
            modifier = Modifier.fillMaxWidth().testTag("school_life_focused_header"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            IconButton(
              onClick = onFocusedBack,
              modifier =
                Modifier.minimumInteractiveComponentSize()
                  .testTag("school_life_focused_back_btn"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = strings.entBackBtn,
              )
            }
            Text(
              text = focusedCategoryTitle,
              style = MaterialTheme.typography.headlineSmall,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      } else {
        item(key = "school_life_header", contentType = "header") {
          Text(
            text = strings.schoolLifeHeader,
            style = MaterialTheme.typography.headlineSmall,
          )
        }

        item(key = "school_life_mode_row", contentType = "segmented") {
          SingleChoiceSegmentedButtonRow(
            modifier = Modifier.fillMaxWidth().testTag("school_life_mode_row")
          ) {
            SegmentedButton(
              selected = !showTeachersTab,
              onClick = { showTeachersTab = false },
              shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
              modifier =
                Modifier.minimumInteractiveComponentSize().testTag("tab_school_sections"),
            ) {
              Text(
                text = strings.schoolSectionsTab,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
              )
            }
            SegmentedButton(
              selected = showTeachersTab,
              onClick = { showTeachersTab = true },
              shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
              modifier = Modifier.minimumInteractiveComponentSize().testTag("tab_teachers"),
            ) {
              Text(
                text = "${strings.teachersTab} (${uiState.teacherSchedules.size})",
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }

      if (showTeachersTab) {
        teachersDirectoryItems(
          uiState = uiState,
          filteredTeachers = filteredTeachers,
          strings = strings,
          teacherQuery = teacherSearchQuery,
          selectedTeacherDetail = selectedTeacherDetail,
          selectedWeekdayIndex = teacherWeekdayIndex,
          isFullWeekMode = isTeacherFullWeekMode,
          onQueryChange = { teacherSearchQuery = it },
          onSelectTeacherDetail = { tid -> selectedTeacherIdDetail = tid },
          onToggleScheduleMode = { fullWeek -> isTeacherFullWeekMode = fullWeek },
          onSelectWeekday = { idx -> teacherWeekdayIndex = idx },
          onSelectWidgetTeacher = onSelectWidgetTeacher,
          onSetRemindersEnabled = onSetRemindersEnabled,
          onOpenEditTeacher = { t ->
            editingTeacher = t
            showEditTeacherDialog = true
          },
          onDeleteTeacher = { tid ->
            if (selectedTeacherIdDetail == tid) selectedTeacherIdDetail = null
            onDeleteTeacher(tid)
          },
          onOpenEditTeacherLesson = { tid, dayIdx, lesson ->
            editingLessonTeacherId = tid
            editingLessonDayIndex = dayIdx
            editingLessonItem = lesson
            showEditLessonDialog = true
          },
          onDeleteTeacherLesson = { tid, dayIdx, lessonId ->
            onDeleteTeacherLesson(tid, dayIdx, lessonId)
          },
          onResetTeachers = onResetTeachers,
        )
      } else {
        if (!isFocusedCategory) {
          item(key = "school_life_search", contentType = "search") {
            OutlinedTextField(
              value = uiState.schoolLifeQuery,
              onValueChange = onQueryChange,
              modifier = Modifier.fillMaxWidth().testTag("school_life_search_input"),
              placeholder = { Text(strings.searchHint) },
              leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
              trailingIcon = {
                if (uiState.schoolLifeQuery.isNotEmpty()) {
                  IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                  ) {
                    Icon(Icons.Filled.Close, contentDescription = "Clear")
                  }
                }
              },
              singleLine = true,
              shape = MaterialTheme.shapes.medium,
            )
          }

          item(key = "school_life_chips", contentType = "chips") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items(categories, key = { it.first.name }) { (category, label) ->
                FilterChip(
                  selected = uiState.selectedCategory == category,
                  onClick = { onSelectCategory(category) },
                  label = { Text(label) },
                  modifier =
                    Modifier.minimumInteractiveComponentSize()
                      .testTag("filter_chip_${category.name.lowercase()}"),
                )
              }
            }
          }
        }

        if (uiState.filteredSchoolLife.isEmpty()) {
          item(key = "school_life_empty", contentType = "empty") {
            Surface(
              modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
              shape = MaterialTheme.shapes.large,
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.SearchOff,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(44.dp),
                )
                Text(text = strings.noMatchesTitle, style = MaterialTheme.typography.titleMedium)
                Text(
                  text = strings.noMatchesTip,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        } else {
          items(
            items = uiState.filteredSchoolLife,
            key = { it.id },
            contentType = { "section_card" },
          ) { section ->
            SchoolLifeSectionCard(
              section = section,
              language = lang,
              strings = strings,
              openSiteLabel = strings.openSectionOnSite,
              initiallyExpanded =
                isFocusedCategory || uiState.schoolLifeQuery.isNotBlank(),
              collapsible = !isFocusedCategory,
              onEnterSection = { onSelectCategory(section.category) },
              onOpenPortal = { onOpenPortalUrl(section.portalUrl) },
              onOpenClubsModule = { moduleType -> activeClubsModule = moduleType },
            )
          }
        }
      }

      item(key = "school_life_bottom_spacer", contentType = "spacer") {
        Spacer(modifier = Modifier.height(12.dp))
      }
    }
  }

  if (showEditTeacherDialog && uiState.isAdmin) {
    EditTeacherDialog(
      initial = editingTeacher,
      strings = strings,
      onDismiss = { showEditTeacherDialog = false },
      onSave = { name, room, homeroom, phone, email, bio ->
        onUpsertTeacher(editingTeacher?.teacherId, name, room, homeroom, phone, email, bio)
        showEditTeacherDialog = false
      },
    )
  }

  if (showEditLessonDialog && uiState.isAdmin && editingLessonTeacherId != null) {
    val tid = editingLessonTeacherId!!
    val teacherRoom = uiState.teacherSchedules.firstOrNull { it.teacherId == tid }?.defaultRoom
    EditTeacherLessonDialog(
      initial = editingLessonItem,
      teacherDefaultRoom = teacherRoom,
      firstShiftPeriods = uiState.firstShiftPeriods,
      secondShiftPeriods = uiState.secondShiftPeriods,
      strings = strings,
      onDismiss = { showEditLessonDialog = false },
      onSave = { updatedLesson ->
        onUpsertTeacherLesson(tid, editingLessonDayIndex, updatedLesson)
        showEditLessonDialog = false
      },
    )
  }

  activeClubsModule?.let { moduleType ->
    ClubsModuleDialog(
      moduleType = moduleType,
      language = lang,
      strings = strings,
      onDismiss = { activeClubsModule = null },
    )
  }
}

@Composable
private fun SchoolLifeSectionCard(
  section: SchoolLifeSection,
  language: AppLanguage,
  strings: AppStrings,
  openSiteLabel: String,
  initiallyExpanded: Boolean,
  collapsible: Boolean = true,
  onEnterSection: () -> Unit = {},
  onOpenPortal: () -> Unit,
  onOpenClubsModule: (ClubsModuleType) -> Unit,
) {
  val isExpanded = if (!collapsible) true else initiallyExpanded

  ElevatedCard(
    modifier =
      Modifier.fillMaxWidth()
        .clip(MaterialTheme.shapes.large)
        .then(if (collapsible) Modifier.clickable(onClick = onEnterSection) else Modifier)
        .testTag("school_life_card_${section.id}"),
    shape = MaterialTheme.shapes.large,
    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer,
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier.size(46.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = categoryIcon(section.category),
              contentDescription = section.title.get(language),
              tint = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.size(24.dp),
            )
          }
        }

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = section.title.get(language),
            style = MaterialTheme.typography.titleMedium,
          )
          Text(
            text = section.subtitle.get(language),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        if (collapsible) {
          Icon(
            imageVector = Icons.Filled.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Text(
        text = section.description.get(language),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )

      AnimatedVisibility(visible = isExpanded) {
        if (section.category == SchoolLifeCategory.CLUBS) {
          ClubsFourModulesGrid(
            strings = strings,
            onSelectModule = onOpenClubsModule,
          )
        } else {
          Column(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            section.highlights.forEach { bullet ->
              Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.CheckCircle,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp).padding(top = 2.dp),
                )
                Text(
                  text = bullet.get(language),
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            Spacer(modifier = Modifier.height(4.dp))
            FilledTonalButton(
              onClick = onOpenPortal,
              modifier =
                Modifier.fillMaxWidth()
                  .minimumInteractiveComponentSize()
                  .testTag("open_portal_${section.id}"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(text = openSiteLabel)
            }
          }
        }
      }
    }
  }
}

private fun categoryIcon(category: SchoolLifeCategory): ImageVector =
  when (category) {
    SchoolLifeCategory.CLUBS -> Icons.Filled.Palette
    SchoolLifeCategory.CANTEEN -> Icons.Filled.Restaurant
    SchoolLifeCategory.LIBRARY -> Icons.AutoMirrored.Filled.MenuBook
    SchoolLifeCategory.SAFETY -> Icons.Filled.Shield
    SchoolLifeCategory.ADMINISTRATION -> Icons.Filled.AdminPanelSettings
    SchoolLifeCategory.DOCUMENTS,
    SchoolLifeCategory.ALL -> Icons.Filled.Description
  }
