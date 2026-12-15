package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.example.MainActivity
import com.example.R
import com.example.data.ClassScheduleRepository
import com.example.data.PersonalScheduleHelper
import com.example.data.SchoolRepository
import com.example.data.UserPrefsRepository
import com.example.model.AppLanguage
import com.example.model.TeacherLessonItem
import com.example.model.TeacherSchedule
import com.example.ui.AppDestination
import com.example.ui.stringsFor
import java.util.Calendar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class KuikenTeacherWidgetReceiver : GlanceAppWidgetReceiver() {
  override val glanceAppWidget: GlanceAppWidget = KuikenTeacherWidget()
}

class KuikenTeacherWidget : GlanceAppWidget() {
  override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition
  override val sizeMode: SizeMode = SizeMode.Exact

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val appContext = context.applicationContext
    val prefsRepo = UserPrefsRepository(appContext)
    val schoolRepo = SchoolRepository()
    val classRepo = ClassScheduleRepository()

    val initialLang = withContext(Dispatchers.IO) { prefsRepo.languageFlow.first() }
    val initialActiveUid = withContext(Dispatchers.IO) { prefsRepo.activeWidgetUserIdFlow.first() }
    val initialFirst = withContext(Dispatchers.IO) { prefsRepo.customFirstShiftFlow.first() }
    val initialSecond = withContext(Dispatchers.IO) { prefsRepo.customSecondShiftFlow.first() }
    val initialCustomTeachers = withContext(Dispatchers.IO) { prefsRepo.customTeachersFlow.first() }
    val initialSelectedTeacherId = withContext(Dispatchers.IO) { prefsRepo.selectedTeacherIdFlow.first() }
    val initialTempLessons = withContext(Dispatchers.IO) { prefsRepo.personalTempLessonsFlow.first() }
    val initialSwaps = withContext(Dispatchers.IO) { prefsRepo.personalLessonSwapsFlow.first() }

    val baseBundle = withContext(Dispatchers.IO) {
      runCatching { classRepo.loadBundleFromAssets(appContext) }.getOrNull()
    }

    provideContent {
      val widgetPrefs = currentState<Preferences>()
      val revision = widgetPrefs[KEY_REVISION] ?: 0
      val widgetTeacherOverride = widgetPrefs[KEY_TEACHER_ID]

      val language by prefsRepo.languageFlow.collectAsState(initial = initialLang)
      val activeWidgetUid by prefsRepo.activeWidgetUserIdFlow.collectAsState(initial = initialActiveUid)
      val customFirst by prefsRepo.customFirstShiftFlow.collectAsState(initial = initialFirst)
      val customSecond by prefsRepo.customSecondShiftFlow.collectAsState(initial = initialSecond)
      val customTeachers by prefsRepo.customTeachersFlow.collectAsState(initial = initialCustomTeachers)
      val appSelectedTeacherId by
        prefsRepo.selectedTeacherIdFlow.collectAsState(initial = initialSelectedTeacherId)
      val allTempLessons by prefsRepo.personalTempLessonsFlow.collectAsState(initial = initialTempLessons)
      val allSwaps by prefsRepo.personalLessonSwapsFlow.collectAsState(initial = initialSwaps)

      val firstShift = customFirst ?: schoolRepo.firstShiftPeriods
      val secondShift = customSecond ?: schoolRepo.secondShiftPeriods

      val teachers =
        remember(customTeachers, firstShift, secondShift, baseBundle) {
          customTeachers
            ?: baseBundle?.let {
              classRepo.buildTeacherSchedules(it, firstShift, secondShift)
            }
            ?: emptyList()
        }

      val targetId = widgetTeacherOverride ?: appSelectedTeacherId
      val rawTeacher = targetId?.let { tid -> teachers.firstOrNull { it.teacherId == tid } }
      val uid = activeWidgetUid?.trim().orEmpty()
      val effectiveTeacher =
        remember(rawTeacher, uid, allTempLessons, allSwaps, firstShift, secondShift, revision) {
          if (rawTeacher != null && uid.isNotBlank() && rawTeacher.linkedUserId == uid) {
            val merged =
              PersonalScheduleHelper.buildMergedPersonalSchedule(
                teacher = rawTeacher,
                userTempLessons = allTempLessons.filter { it.userId == uid },
                userSwaps = allSwaps.filter { it.userId == uid },
                firstShiftPeriods = firstShift,
                secondShiftPeriods = secondShift,
              )
            rawTeacher.copy(days = merged.days.map { dayList -> dayList.map { it.lesson } })
          } else {
            rawTeacher
          }
        }

      val calendar = remember(revision) { Calendar.getInstance() }
      val openTeachersIntent =
        Intent(context, MainActivity::class.java).apply {
          putExtra(
            MainActivity.EXTRA_START_DESTINATION,
            if (uid.isEmpty()) AppDestination.HOME.route else AppDestination.SCHOOL_LIFE.route,
          )
          flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

      GlanceTheme {
        if (uid.isEmpty()) {
          val strings = stringsFor(language)
          Column(
            modifier =
              GlanceModifier.fillMaxSize()
                .appWidgetBackground()
                .background(GlanceTheme.colors.widgetBackground)
                .cornerRadius(20.dp)
                .clickable(actionStartActivity(openTeachersIntent))
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = strings.widgetAuthRequiredTitle,
              style =
                TextStyle(
                  color = GlanceTheme.colors.onSurface,
                  fontSize = 13.sp,
                  fontWeight = FontWeight.Bold,
                ),
              maxLines = 2,
            )
            Spacer(modifier = GlanceModifier.height(6.dp))
            Text(
              text = strings.widgetAuthRequiredMsg,
              style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 11.sp),
              maxLines = 3,
            )
          }
        } else {
          TeacherWidgetContent(
            size = LocalSize.current,
            language = language,
            calendar = calendar,
            teacher = effectiveTeacher,
            openAppIntent = openTeachersIntent,
          )
        }
      }
    }
  }

  override fun onCompositionError(
    context: Context,
    glanceId: GlanceId,
    appWidgetId: Int,
    throwable: Throwable,
  ) {
    val fallback =
      RemoteViews(context.packageName, android.R.layout.simple_list_item_1).apply {
        setTextViewText(android.R.id.text1, context.getString(R.string.widget_teacher_name))
      }
    AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, fallback)
  }

  companion object {
    val KEY_REVISION = intPreferencesKey("kuiken_teacher_widget_revision")
    val KEY_TEACHER_ID = intPreferencesKey("kuiken_teacher_widget_teacher_id")

    suspend fun updateAllWidgets(context: Context, forcedTeacherId: Int? = null) {
      try {
        val appContext = context.applicationContext
        val widget = KuikenTeacherWidget()
        val ids = GlanceAppWidgetManager(appContext).getGlanceIds(KuikenTeacherWidget::class.java)
        for (glanceId in ids) {
          updateAppWidgetState(appContext, glanceId) { prefs ->
            prefs[KEY_REVISION] = (prefs[KEY_REVISION] ?: 0) + 1
            if (forcedTeacherId != null) {
              prefs[KEY_TEACHER_ID] = forcedTeacherId
            }
          }
        }
        widget.updateAll(appContext)
      } catch (_: Throwable) {
        // Ignore in JVM tests
      }
    }
  }
}

class RefreshTeacherWidgetAction : ActionCallback {
  override suspend fun onAction(
    context: Context,
    glanceId: GlanceId,
    parameters: ActionParameters,
  ) {
    updateAppWidgetState(context, glanceId) { prefs ->
      prefs[KuikenTeacherWidget.KEY_REVISION] = (prefs[KuikenTeacherWidget.KEY_REVISION] ?: 0) + 1
    }
    KuikenTeacherWidget().update(context, glanceId)
  }
}

class CycleTeacherWidgetAction : ActionCallback {
  override suspend fun onAction(
    context: Context,
    glanceId: GlanceId,
    parameters: ActionParameters,
  ) {
    val appContext = context.applicationContext
    val prefsRepo = UserPrefsRepository(appContext)
    val schoolRepo = SchoolRepository()
    val classRepo = ClassScheduleRepository()

    val firstShift = prefsRepo.customFirstShiftFlow.first() ?: schoolRepo.firstShiftPeriods
    val secondShift = prefsRepo.customSecondShiftFlow.first() ?: schoolRepo.secondShiftPeriods
    val teachers =
      (prefsRepo.customTeachersFlow.first()
        ?: runCatching {
          classRepo.buildTeacherSchedules(
            classRepo.loadBundleFromAssets(appContext),
            firstShift,
            secondShift,
          )
        }.getOrDefault(emptyList()))
        .filter { it.totalWeeklyLessons > 0 }

    if (teachers.isNotEmpty()) {
      updateAppWidgetState(appContext, glanceId) { prefs ->
        val currentId = prefs[KuikenTeacherWidget.KEY_TEACHER_ID]
          ?: prefsRepo.selectedTeacherIdFlow.first()
        val idx = teachers.indexOfFirst { it.teacherId == currentId }
        val nextTeacher = teachers[if (idx < 0) 0 else (idx + 1) % teachers.size]
        prefs[KuikenTeacherWidget.KEY_TEACHER_ID] = nextTeacher.teacherId
        prefs[KuikenTeacherWidget.KEY_REVISION] =
          (prefs[KuikenTeacherWidget.KEY_REVISION] ?: 0) + 1
      }
    }
    KuikenTeacherWidget().update(appContext, glanceId)
  }
}

@Composable
private fun TeacherWidgetContent(
  size: DpSize,
  language: AppLanguage,
  calendar: Calendar,
  teacher: TeacherSchedule?,
  openAppIntent: Intent,
) {
  val isCompactHeight = size.height < 165.dp
  val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
  val weekdayIdx =
    when (dayOfWeek) {
      Calendar.MONDAY -> 0
      Calendar.TUESDAY -> 1
      Calendar.WEDNESDAY -> 2
      Calendar.THURSDAY -> 3
      Calendar.FRIDAY -> 4
      Calendar.SATURDAY -> 5
      else -> 6
    }
  val isWeekend = dayOfWeek == Calendar.SATURDAY || dayOfWeek == Calendar.SUNDAY
  val dayLabel = teacherWeekdayLabel(weekdayIdx, language)
  val nextMondayLabel = teacherWeekdayLabel(0, language)
  val todayLessons =
    if (!isWeekend && teacher != null) teacher.days.getOrElse(weekdayIdx) { emptyList() }
    else emptyList()

  val nowMinutes = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
  val nextLesson =
    if (!isWeekend) {
      todayLessons.firstOrNull { lesson ->
        val endMin = parseMinuteOfDay(lesson.timeRange, end = true)
        endMin == null || endMin > nowMinutes
      }
    } else null

  val openAction = actionStartActivity(openAppIntent)

  Column(
    modifier =
      GlanceModifier.fillMaxSize()
        .appWidgetBackground()
        .background(GlanceTheme.colors.widgetBackground)
        .cornerRadius(20.dp)
        .padding(12.dp)
  ) {
    Row(
      modifier = GlanceModifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        modifier = GlanceModifier.defaultWeight().clickable(openAction),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Image(
          provider = ImageProvider(R.drawable.ic_widget_schedule),
          contentDescription = null,
          modifier = GlanceModifier.size(20.dp),
        )
        Spacer(modifier = GlanceModifier.width(6.dp))
        Column {
          Text(
            text = teacher?.teacherName ?: if (language == AppLanguage.KK) "Мұғалімдер" else "Учителя",
            style =
              TextStyle(
                color = GlanceTheme.colors.onSurface,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
              ),
            maxLines = 1,
          )
          Text(
            text =
              buildString {
                append(dayLabel)
                val defRoom = teacher?.defaultRoom
                if (!defRoom.isNullOrBlank()) {
                  append(" • ")
                  append(defRoom)
                }
              },
            style =
              TextStyle(
                color = GlanceTheme.colors.onSurfaceVariant,
                fontSize = 11.sp,
              ),
            maxLines = 1,
          )
        }
      }

      // Next teacher quick switch
      Box(
        modifier =
          GlanceModifier.background(GlanceTheme.colors.secondaryContainer)
            .cornerRadius(12.dp)
            .clickable(actionRunCallback<CycleTeacherWidgetAction>())
            .padding(horizontal = 8.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = if (language == AppLanguage.KK) "Ауыстыру" else "Сменить",
          style =
            TextStyle(
              color = GlanceTheme.colors.onSecondaryContainer,
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
            ),
          maxLines = 1,
        )
      }

      Spacer(modifier = GlanceModifier.width(6.dp))

      Box(
        modifier =
          GlanceModifier.background(GlanceTheme.colors.surfaceVariant)
            .cornerRadius(12.dp)
            .clickable(actionRunCallback<RefreshTeacherWidgetAction>())
            .padding(6.dp),
        contentAlignment = Alignment.Center,
      ) {
        Image(
          provider = ImageProvider(R.drawable.ic_widget_refresh),
          contentDescription = "Refresh",
          modifier = GlanceModifier.size(16.dp),
        )
      }
    }

    Spacer(modifier = GlanceModifier.height(8.dp))

    // Banner showing upcoming/current lesson and room
    val bannerBg =
      if (isWeekend) GlanceTheme.colors.tertiaryContainer else GlanceTheme.colors.primaryContainer
    val bannerFg =
      if (isWeekend) GlanceTheme.colors.onTertiaryContainer
      else GlanceTheme.colors.onPrimaryContainer

    Column(
      modifier =
        GlanceModifier.fillMaxWidth()
          .background(bannerBg)
          .cornerRadius(14.dp)
          .clickable(openAction)
          .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
      val headline =
        when {
          teacher == null ->
            if (language == AppLanguage.KK) "Мұғалім таңдалмаған"
            else "Учитель не выбран"
          isWeekend ->
            if (language == AppLanguage.KK) "Демалыс күні • $dayLabel"
            else "Выходной • $dayLabel"
          nextLesson != null -> {
            val roomPart = nextLesson.room?.let { " • $it" }.orEmpty()
            "${nextLesson.className} • ${nextLesson.subject}$roomPart"
          }
          todayLessons.isEmpty() ->
            if (language == AppLanguage.KK) "Бүгін сабақ жоқ" else "Сегодня уроков нет"
          else ->
            if (language == AppLanguage.KK) "Бүгінгі сабақтар аяқталды"
            else "Уроки на сегодня завершены"
        }

      val detail =
        when {
          teacher == null ->
            if (language == AppLanguage.KK) "Мұғалімді таңдау үшін басыңыз"
            else "Нажмите, чтобы выбрать учителя"
          isWeekend ->
            if (language == AppLanguage.KK) "Сабақ жоқ • Келесі: $nextMondayLabel"
            else "Уроков нет • Далее: $nextMondayLabel"
          nextLesson != null -> nextLesson.timeRange
          teacher.homeroomClass != null ->
            if (language == AppLanguage.KK) "Сынып жетекшісі: ${teacher.homeroomClass}"
            else "Кл. руководитель: ${teacher.homeroomClass}"
          else ->
            if (language == AppLanguage.KK) "Күйкен мектебі • Мұғалім кестесі"
            else "Школа Куйкен • Расписание"
        }

      Text(
        text = headline,
        style =
          TextStyle(
            color = bannerFg,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
          ),
        maxLines = 1,
      )
      Spacer(modifier = GlanceModifier.height(2.dp))
      Text(
        text = detail,
        style = TextStyle(color = bannerFg, fontSize = 11.sp),
        maxLines = 1,
      )
    }

    if (!isCompactHeight) {
      Spacer(modifier = GlanceModifier.height(8.dp))
      if (teacher == null) {
        Box(
          modifier = GlanceModifier.fillMaxSize().clickable(openAction),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text =
              if (language == AppLanguage.KK) "«Мектеп → Мұғалімдер» бөлімінен мұғалімді таңдаңыз"
              else "Выберите учителя в разделе «Школа → Учителя»",
            style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 12.sp),
          )
        }
      } else if (isWeekend) {
        Box(
          modifier =
            GlanceModifier.fillMaxSize()
              .background(GlanceTheme.colors.surfaceVariant)
              .cornerRadius(14.dp)
              .clickable(openAction)
              .padding(12.dp),
          contentAlignment = Alignment.Center,
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text =
                if (language == AppLanguage.KK) "Бүгін ($dayLabel) — Демалыс күні"
                else "Сегодня ($dayLabel) — Выходной",
              style =
                TextStyle(
                  color = GlanceTheme.colors.onSurface,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold,
                ),
              maxLines = 1,
            )
            Spacer(modifier = GlanceModifier.height(4.dp))
            Text(
              text =
                if (language == AppLanguage.KK) "Сенбі және жексенбі күндері сабақ жоқ"
                else "В субботу и воскресенье занятий нет",
              style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 11.sp),
              maxLines = 2,
            )
          }
        }
      } else if (todayLessons.isEmpty()) {
        Box(
          modifier = GlanceModifier.fillMaxSize().clickable(openAction),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text =
              if (language == AppLanguage.KK) "Бұл күнге сабақ белгіленбеген"
              else "На этот день уроков нет",
            style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 12.sp),
          )
        }
      } else {
        LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
          items(items = todayLessons, itemId = { it.id.hashCode().toLong() }) { lesson ->
            Column(modifier = GlanceModifier.fillMaxWidth()) {
              TeacherWidgetLessonRow(lesson = lesson, onClick = openAction)
              Spacer(modifier = GlanceModifier.height(4.dp))
            }
          }
        }
      }
    }
  }
}

@Composable
private fun TeacherWidgetLessonRow(
  lesson: TeacherLessonItem,
  onClick: androidx.glance.action.Action,
) {
  Row(
    modifier =
      GlanceModifier.fillMaxWidth()
        .background(GlanceTheme.colors.surfaceVariant)
        .cornerRadius(10.dp)
        .clickable(onClick)
        .padding(horizontal = 10.dp, vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier =
        GlanceModifier.size(22.dp)
          .background(GlanceTheme.colors.primary)
          .cornerRadius(11.dp),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = "${lesson.lessonNumber}",
        style =
          TextStyle(
            color = GlanceTheme.colors.onPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
          ),
      )
    }

    Spacer(modifier = GlanceModifier.width(8.dp))

    Column(modifier = GlanceModifier.defaultWeight()) {
      Text(
        text = "${lesson.className} • ${lesson.subject}",
        style =
          TextStyle(
            color = GlanceTheme.colors.onSurface,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
          ),
        maxLines = 1,
      )
      Text(
        text = lesson.timeRange,
        style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 10.sp),
        maxLines = 1,
      )
    }

    val roomText = lesson.room?.takeIf { it.isNotBlank() } ?: "—"
    Spacer(modifier = GlanceModifier.width(6.dp))
    Box(
      modifier =
        GlanceModifier.background(GlanceTheme.colors.secondaryContainer)
          .cornerRadius(8.dp)
          .padding(horizontal = 8.dp, vertical = 4.dp),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = roomText,
        style =
          TextStyle(
            color = GlanceTheme.colors.onSecondaryContainer,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
          ),
        maxLines = 1,
      )
    }
  }
}

private fun parseMinuteOfDay(range: String, end: Boolean): Int? {
  val parts = range.split("–", "-", "—")
  val target = (if (end) parts.getOrNull(1) else parts.getOrNull(0))?.trim() ?: return null
  val hm = target.split(":", ".")
  val h = hm.getOrNull(0)?.toIntOrNull() ?: return null
  val m = hm.getOrNull(1)?.toIntOrNull() ?: return null
  return h * 60 + m
}

private fun teacherWeekdayLabel(weekdayIdx: Int, language: AppLanguage): String =
  when (language) {
    AppLanguage.KK ->
      listOf("Дүйсенбі", "Сейсенбі", "Сәрсенбі", "Бейсенбі", "Жұма", "Сенбі", "Жексенбі")
        .getOrElse(weekdayIdx) { "Дүйсенбі" }
    AppLanguage.RU ->
      listOf("Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота", "Воскресенье")
        .getOrElse(weekdayIdx) { "Понедельник" }
  }
