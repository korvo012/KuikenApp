package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import com.example.data.ClassScheduleRepository
import com.example.data.SchoolRepository
import com.example.data.UserPrefsRepository
import com.example.model.AppLanguage
import com.example.model.TeacherSchedule
import com.example.model.ThemePreference
import com.example.notifications.LessonReminderScheduler
import com.example.ui.stringsFor
import com.example.ui.theme.KuikenMektepTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class TeacherWidgetConfigureActivity : ComponentActivity() {

  @OptIn(ExperimentalMaterial3Api::class)
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setResult(RESULT_CANCELED)

    val appWidgetId =
      intent?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        ?: AppWidgetManager.INVALID_APPWIDGET_ID

    val appContext = applicationContext
    val prefsRepo = UserPrefsRepository(appContext)
    val schoolRepo = SchoolRepository()
    val classRepo = ClassScheduleRepository()

    setContent {
      val language by prefsRepo.languageFlow.collectAsState(initial = AppLanguage.KK)
      val themePref by prefsRepo.themePreferenceFlow.collectAsState(initial = ThemePreference.SYSTEM)
      val customFirst by prefsRepo.customFirstShiftFlow.collectAsState(initial = null)
      val customSecond by prefsRepo.customSecondShiftFlow.collectAsState(initial = null)
      val customTeachers by prefsRepo.customTeachersFlow.collectAsState(initial = null)
      val selectedTeacherId by prefsRepo.selectedTeacherIdFlow.collectAsState(initial = null)

      var assetTeachers by remember { mutableStateOf<List<TeacherSchedule>>(emptyList()) }
      val firstShift = customFirst ?: schoolRepo.firstShiftPeriods
      val secondShift = customSecond ?: schoolRepo.secondShiftPeriods

      LaunchedEffect(firstShift, secondShift) {
        assetTeachers =
          withContext(Dispatchers.IO) {
            runCatching {
              val bundle = classRepo.loadBundleFromAssets(appContext)
              classRepo.buildTeacherSchedules(bundle, firstShift, secondShift)
            }.getOrDefault(emptyList())
          }
      }

      val teachers = customTeachers ?: assetTeachers
      val strings = stringsFor(language)
      val scope = rememberCoroutineScope()
      var query by remember { mutableStateOf("") }
      val normalized = query.trim().lowercase()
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

      KuikenMektepTheme(themePreference = themePref) {
        Scaffold(
          contentWindowInsets = WindowInsets.safeDrawing,
          topBar = {
            TopAppBar(
              title = {
                Text(
                  text = strings.selectTeacherForWidgetLabel,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              },
              actions = {
                TextButton(
                  onClick = { finish() },
                  modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                  Text(strings.cancelAction)
                }
              },
            )
          },
        ) { innerPadding ->
          Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = strings.selectTeacherRequiredHint,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
              value = query,
              onValueChange = { query = it },
              placeholder = { Text(strings.teacherSearchHint) },
              leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
              trailingIcon = {
                if (query.isNotEmpty()) {
                  IconButton(
                    onClick = { query = "" },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                  ) {
                    Icon(Icons.Filled.Close, contentDescription = strings.cancelAction)
                  }
                }
              },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("configure_teacher_search"),
            )

            LazyColumn(
              modifier = Modifier.weight(1f).fillMaxWidth(),
              contentPadding = PaddingValues(bottom = 16.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              items(filtered, key = { it.teacherId }) { teacher ->
                val isSelected = teacher.teacherId == selectedTeacherId
                Surface(
                  modifier =
                    Modifier.fillMaxWidth()
                      .minimumInteractiveComponentSize()
                      .clip(MaterialTheme.shapes.medium)
                      .clickable {
                        scope.launch {
                          prefsRepo.setSelectedTeacherId(teacher.teacherId)
                          if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                            runCatching {
                              val glanceId = GlanceAppWidgetManager(appContext).getGlanceIdBy(appWidgetId)
                              updateAppWidgetState(appContext, glanceId) { prefs ->
                                prefs[KuikenTeacherWidget.KEY_TEACHER_ID] = teacher.teacherId
                                prefs[KuikenTeacherWidget.KEY_REVISION] =
                                  (prefs[KuikenTeacherWidget.KEY_REVISION] ?: 0) + 1
                              }
                              KuikenTeacherWidget().update(appContext, glanceId)
                            }
                          }
                          KuikenTeacherWidget.updateAllWidgets(
                            appContext,
                            forcedTeacherId = teacher.teacherId,
                          )
                          LessonReminderScheduler.scheduleFromPrefs(appContext)
                          val resultValue =
                            Intent().apply {
                              putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                            }
                          setResult(RESULT_OK, resultValue)
                          finish()
                        }
                      }
                      .testTag("configure_pick_teacher_${teacher.teacherId}"),
                  color =
                    if (isSelected) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                  shape = MaterialTheme.shapes.medium,
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = "${teacher.teacherId}. ${teacher.teacherName}",
                        style = MaterialTheme.typography.bodyLarge,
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
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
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
        }
      }
    }
  }
}
