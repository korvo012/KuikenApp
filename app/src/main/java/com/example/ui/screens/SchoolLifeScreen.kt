package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.TeacherProfileHelper
import com.example.model.AppLanguage
import com.example.model.ClubsModuleType
import com.example.model.SchoolLifeCategory
import com.example.model.SchoolLifeSection
import com.example.model.TeacherLessonItem
import com.example.model.TeacherSchedule
import com.example.model.TestAttemptRecord
import com.example.ui.AppStrings
import com.example.ui.MainUiState
import com.example.ui.theme.EditorialAmberAccent
import com.example.ui.theme.EditorialBlueAccent
import com.example.ui.theme.EditorialInkCharcoal
import com.example.ui.theme.LocalResponsiveUiSpec

private data class SchoolHubTileSpec(
  val id: String,
  val title: String,
  val badgeText: String?,
  val icon: ImageVector,
  val accentColor: Color,
  val onAccentColor: Color,
  @DrawableRes val illustrationRes: Int,
  val onClick: () -> Unit,
)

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
  isRegistered: Boolean = false,
  activeUserId: String = "",
  onSaveTestAttempt: (TestAttemptRecord) -> Unit = {},
  onClearTestHistory: (String) -> Unit = {},
  onRequireRegistration: () -> Unit = {},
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
        SchoolLifeCategory.ACHIEVEMENTS to strings.filterAchievements,
        SchoolLifeCategory.ADMINISTRATION to strings.filterAdmin,
        SchoolLifeCategory.SAFETY to strings.filterSafety,
        SchoolLifeCategory.DOCUMENTS to strings.filterDocs,
      )
    }

  var showTeachersTab by rememberSaveable { mutableStateOf(false) }
  var teacherSearchQuery by rememberSaveable { mutableStateOf("") }
  var selectedTeacherIdDetail by rememberSaveable { mutableStateOf<Int?>(null) }
  var teacherWeekdayIndex by rememberSaveable { mutableIntStateOf(uiState.selectedWeekdayIndex) }
  var isTeacherFullWeekMode by rememberSaveable { mutableStateOf(true) }

  var showSearchDialog by rememberSaveable { mutableStateOf(false) }
  var dialogSearchQuery by rememberSaveable { mutableStateOf("") }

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
      showTeachersTab -> {
        teacherSearchQuery = ""
        showTeachersTab = false
      }
      isFocusedCategory -> onFocusedBack()
    }
  }

  val focusedCategoryTitle =
    remember(uiState.selectedCategory, categories, uiState.filteredSchoolLife, lang) {
      uiState.filteredSchoolLife
        .firstOrNull { it.category == uiState.selectedCategory }
        ?.title
        ?.get(lang)
        ?: categories.firstOrNull { it.first == uiState.selectedCategory }?.second
        ?: strings.schoolLifeHeader
    }

  val hubTiles =
    remember(uiState.filteredSchoolLife, uiState.teacherSchedules.size, lang, strings) {
      val teachersTile =
        SchoolHubTileSpec(
          id = "teachers",
          title = strings.teachersTab,
          badgeText = uiState.teacherSchedules.size.toString(),
          icon = Icons.Filled.Groups,
          accentColor = EditorialBlueAccent,
          onAccentColor = Color.White,
          illustrationRes = R.drawable.ill_tile_teachers,
          onClick = {
            teacherSearchQuery = ""
            showTeachersTab = true
          },
        )
      val sectionTiles =
        uiState.filteredSchoolLife.map { section ->
          val (accent, onAccent) = categoryBadgeColors(section.category)
          SchoolHubTileSpec(
            id = section.id,
            title = section.title.get(lang),
            badgeText = null,
            icon = categoryIcon(section.category),
            accentColor = accent,
            onAccentColor = onAccent,
            illustrationRes = categoryIllustrationRes(section.category),
            onClick = {
              onQueryChange("")
              onSelectCategory(section.category)
            },
          )
        }
      listOf(teachersTile) + sectionTiles
    }

  val spec = LocalResponsiveUiSpec.current
  val gridColumns = if (spec.isTablet) 4 else 2
  val tileRows = remember(hubTiles, gridColumns) { hubTiles.chunked(gridColumns) }
  val showBottomRightSearchFab = selectedTeacherIdDetail == null && !isFocusedCategory

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 840.dp).fillMaxSize(),
      contentPadding =
        PaddingValues(
          start = spec.horizontalPadding,
          end = spec.horizontalPadding,
          top = 14.dp,
          bottom = if (showBottomRightSearchFab) 88.dp else 20.dp,
        ),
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
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      } else if (showTeachersTab) {
        if (selectedTeacherDetail == null) {
          item(key = "teachers_header", contentType = "header") {
            Row(
              modifier = Modifier.fillMaxWidth().testTag("teachers_header_row"),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              IconButton(
                onClick = {
                  teacherSearchQuery = ""
                  showTeachersTab = false
                },
                modifier =
                  Modifier.minimumInteractiveComponentSize().testTag("teachers_back_btn"),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                  contentDescription = strings.entBackBtn,
                )
              }
              Text(
                text = "${strings.teachersTab} (${uiState.teacherSchedules.size})",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      } else {
        item(key = "school_life_header", contentType = "header") {
          Text(
            text = strings.schoolLifeHeader,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 2.dp),
          )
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
      } else if (isFocusedCategory) {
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
            initiallyExpanded = true,
            collapsible = false,
            isRegistered = isRegistered,
            onEnterSection = { onSelectCategory(section.category) },
            onOpenPortal = { onOpenPortalUrl(section.portalUrl) },
            onOpenClubsModule = { moduleType -> activeClubsModule = moduleType },
            onRequireRegistration = onRequireRegistration,
          )
        }
      } else {
        items(
          items = tileRows,
          key = { row -> row.joinToString("_") { it.id } },
          contentType = { "square_tile_row" },
        ) { rowTiles ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            rowTiles.forEach { tile ->
              SchoolSquareTile(
                tile = tile,
                modifier = Modifier.weight(1f),
              )
            }
            repeat((gridColumns - rowTiles.size).coerceAtLeast(0)) {
              Spacer(modifier = Modifier.weight(1f))
            }
          }
        }
      }

      item(key = "school_life_bottom_spacer", contentType = "spacer") {
        Spacer(modifier = Modifier.height(12.dp))
      }
    }

    if (showBottomRightSearchFab) {
      FloatingActionButton(
        onClick = {
          dialogSearchQuery = if (showTeachersTab) teacherSearchQuery else ""
          showSearchDialog = true
        },
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        shape = CircleShape,
        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
        modifier =
          Modifier.align(Alignment.BottomEnd)
            .padding(end = spec.horizontalPadding, bottom = 18.dp)
            .minimumInteractiveComponentSize()
            .testTag("school_life_search_fab"),
      ) {
        Icon(
          imageVector = Icons.Filled.Search,
          contentDescription = strings.searchHint,
        )
      }
    }
  }

  if (showSearchDialog) {
    SchoolSearchDialog(
      query = dialogSearchQuery,
      onQueryChange = { dialogSearchQuery = it },
      sections = uiState.filteredSchoolLife,
      teachers = uiState.teacherSchedules,
      language = lang,
      strings = strings,
      onSelectTeachersCategory = {
        showSearchDialog = false
        teacherSearchQuery = dialogSearchQuery
        selectedTeacherIdDetail = null
        showTeachersTab = true
      },
      onSelectSection = { section ->
        showSearchDialog = false
        onQueryChange("")
        onSelectCategory(section.category)
      },
      onSelectTeacher = { teacher ->
        showSearchDialog = false
        showTeachersTab = true
        selectedTeacherIdDetail = teacher.teacherId
      },
      onDismiss = { showSearchDialog = false },
    )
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
      isRegistered = isRegistered,
      activeUserId = activeUserId,
      testHistory = uiState.testHistory,
      onSaveTestAttempt = onSaveTestAttempt,
      onClearTestHistory = onClearTestHistory,
      onRequireRegistration = {
        activeClubsModule = null
        onRequireRegistration()
      },
      onDismiss = { activeClubsModule = null },
    )
  }
}

@Composable
private fun SchoolSquareTile(
  tile: SchoolHubTileSpec,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier =
      modifier
        .aspectRatio(1f)
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(18.dp))
        .clickable(onClick = tile.onClick)
        .testTag("school_tile_${tile.id}"),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.3.dp, MaterialTheme.colorScheme.outlineVariant),
    shape = RoundedCornerShape(18.dp),
    shadowElevation = 0.dp,
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      // Translucent topic illustration inside the tile
      Image(
        painter = painterResource(id = tile.illustrationRes),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        alpha = 0.24f,
        modifier =
          Modifier.align(Alignment.CenterEnd)
            .fillMaxSize(0.76f)
            .padding(end = 6.dp, bottom = 6.dp),
      )

      Column(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier =
              Modifier.size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(tile.accentColor),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = tile.icon,
              contentDescription = tile.title,
              tint = tile.onAccentColor,
              modifier = Modifier.size(20.dp),
            )
          }

          if (!tile.badgeText.isNullOrBlank()) {
            Surface(
              color = MaterialTheme.colorScheme.primaryContainer,
              shape = RoundedCornerShape(999.dp),
            ) {
              Text(
                text = tile.badgeText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
              )
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.Bottom,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = tile.title,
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

@Composable
private fun SchoolSearchDialog(
  query: String,
  onQueryChange: (String) -> Unit,
  sections: List<SchoolLifeSection>,
  teachers: List<TeacherSchedule>,
  language: AppLanguage,
  strings: AppStrings,
  onSelectTeachersCategory: () -> Unit,
  onSelectSection: (SchoolLifeSection) -> Unit,
  onSelectTeacher: (TeacherSchedule) -> Unit,
  onDismiss: () -> Unit,
) {
  val normalized = query.trim().lowercase()
  val matchesTeachersEntry =
    normalized.isEmpty() ||
      strings.teachersTab.lowercase().contains(normalized) ||
      "мұғалім".contains(normalized) ||
      "учител".contains(normalized)
  val matchingSections =
    remember(normalized, sections, language) {
      if (normalized.isEmpty()) {
        sections
      } else {
        sections.filter { section ->
          section.title.get(language).lowercase().contains(normalized) ||
            section.subtitle.get(language).lowercase().contains(normalized) ||
            section.description.get(language).lowercase().contains(normalized) ||
            section.highlights.any { it.get(language).lowercase().contains(normalized) }
        }
      }
    }
  val matchingTeachers =
    remember(normalized, teachers) {
      if (normalized.isEmpty()) {
        emptyList()
      } else {
        teachers
          .filter { teacher ->
            teacher.teacherName.lowercase().contains(normalized) ||
              (teacher.defaultRoom?.lowercase()?.contains(normalized) == true) ||
              (teacher.homeroomClass?.lowercase()?.contains(normalized) == true) ||
              teacher.days.any { day ->
                day.any {
                  it.subject.lowercase().contains(normalized) ||
                    it.className.lowercase().contains(normalized)
                }
              }
          }
          .take(25)
      }
    }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier =
        Modifier.fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 24.dp)
          .widthIn(max = 560.dp)
          .heightIn(max = 600.dp)
          .testTag("school_life_search_dialog"),
      shape = MaterialTheme.shapes.extraLarge,
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.3.dp, MaterialTheme.colorScheme.outlineVariant),
      tonalElevation = 4.dp,
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = strings.searchHint.substringBefore("(").trim(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Icon(Icons.Filled.Close, contentDescription = strings.cancelAction)
          }
        }

        OutlinedTextField(
          value = query,
          onValueChange = onQueryChange,
          modifier = Modifier.fillMaxWidth().testTag("school_life_search_input"),
          placeholder = { Text(strings.teacherSearchHint) },
          leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
          trailingIcon = {
            if (query.isNotEmpty()) {
              IconButton(
                onClick = { onQueryChange("") },
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(Icons.Filled.Close, contentDescription = strings.cancelAction)
              }
            }
          },
          singleLine = true,
          shape = MaterialTheme.shapes.medium,
        )

        LazyColumn(
          modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (matchesTeachersEntry) {
            item(key = "search_tile_teachers") {
              SearchResultRow(
                icon = Icons.Filled.Groups,
                title = "${strings.teachersTab} (${teachers.size})",
                subtitle = strings.teacherSearchHint,
                onClick = onSelectTeachersCategory,
                testTag = "search_result_teachers",
              )
            }
          }

          items(items = matchingSections, key = { "sec_${it.id}" }) { section ->
            SearchResultRow(
              icon = categoryIcon(section.category),
              title = section.title.get(language),
              subtitle = section.subtitle.get(language),
              onClick = { onSelectSection(section) },
              testTag = "search_result_${section.id}",
            )
          }

          if (matchingTeachers.isNotEmpty()) {
            item(key = "search_teachers_divider") {
              HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
              Text(
                text = strings.teachersTab,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 4.dp),
              )
            }
            items(items = matchingTeachers, key = { "tch_${it.teacherId}" }) { teacher ->
              val roomPart = teacher.defaultRoom?.let { " • $it" }.orEmpty()
              val subjPart = teacher.taughtSubjects.take(2).joinToString(", ")
              SearchResultRow(
                icon = Icons.Filled.Groups,
                title = "${teacher.teacherName}$roomPart",
                subtitle = subjPart.ifBlank { strings.lessonCountLabel(teacher.totalWeeklyLessons) },
                onClick = { onSelectTeacher(teacher) },
                testTag = "search_result_teacher_${teacher.teacherId}",
              )
            }
          }

          if (!matchesTeachersEntry && matchingSections.isEmpty() && matchingTeachers.isEmpty()) {
            item(key = "search_no_matches") {
              Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.SearchOff,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(36.dp),
                )
                Text(
                  text = strings.noMatchesTitle,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SearchResultRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  onClick: () -> Unit,
  testTag: String,
) {
  Surface(
    modifier =
      Modifier.fillMaxWidth()
        .minimumInteractiveComponentSize()
        .clip(MaterialTheme.shapes.medium)
        .clickable(onClick = onClick)
        .testTag(testTag),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    shape = MaterialTheme.shapes.medium,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(20.dp),
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (subtitle.isNotBlank()) {
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      Icon(
        imageVector = Icons.Filled.ChevronRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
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
  isRegistered: Boolean = false,
  onEnterSection: () -> Unit = {},
  onOpenPortal: () -> Unit,
  onOpenClubsModule: (ClubsModuleType) -> Unit,
  onRequireRegistration: () -> Unit = {},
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
            isRegistered = isRegistered,
            onSelectModule = onOpenClubsModule,
            onRequireRegistration = onRequireRegistration,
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
    SchoolLifeCategory.ACHIEVEMENTS -> Icons.Filled.EmojiEvents
    SchoolLifeCategory.SAFETY -> Icons.Filled.Shield
    SchoolLifeCategory.ADMINISTRATION -> Icons.Filled.AdminPanelSettings
    SchoolLifeCategory.DOCUMENTS,
    SchoolLifeCategory.ALL -> Icons.Filled.Description
  }

@DrawableRes
private fun categoryIllustrationRes(category: SchoolLifeCategory): Int =
  when (category) {
    SchoolLifeCategory.CLUBS -> R.drawable.ill_tile_clubs
    SchoolLifeCategory.CANTEEN -> R.drawable.ill_tile_canteen
    SchoolLifeCategory.LIBRARY -> R.drawable.ill_tile_library
    SchoolLifeCategory.ACHIEVEMENTS -> R.drawable.ill_tile_achievements
    SchoolLifeCategory.ADMINISTRATION -> R.drawable.ill_tile_admin
    SchoolLifeCategory.SAFETY -> R.drawable.ill_tile_safety
    SchoolLifeCategory.DOCUMENTS,
    SchoolLifeCategory.ALL -> R.drawable.ill_tile_documents
  }

private fun categoryBadgeColors(category: SchoolLifeCategory): Pair<Color, Color> =
  when (category) {
    SchoolLifeCategory.CLUBS -> EditorialBlueAccent to Color.White
    SchoolLifeCategory.CANTEEN -> EditorialAmberAccent to EditorialInkCharcoal
    SchoolLifeCategory.LIBRARY -> EditorialInkCharcoal to Color.White
    SchoolLifeCategory.ACHIEVEMENTS -> EditorialAmberAccent to EditorialInkCharcoal
    SchoolLifeCategory.ADMINISTRATION -> EditorialBlueAccent to Color.White
    SchoolLifeCategory.SAFETY -> EditorialInkCharcoal to Color.White
    SchoolLifeCategory.DOCUMENTS,
    SchoolLifeCategory.ALL -> EditorialBlueAccent to Color.White
  }
