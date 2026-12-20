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
import com.example.data.DailyLessonRunStatus
import com.example.data.DailyWidgetScheduleSummary
import com.example.data.PersonalScheduleHelper
import com.example.data.SchoolRepository
import com.example.data.UserPrefsRepository
import com.example.model.AppLanguage
import com.example.model.TeacherSchedule
import com.example.ui.AppDestination
import com.example.ui.stringsFor
import java.util.Calendar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class KuikenDailyLessonWidgetReceiver : GlanceAppWidgetReceiver() {
  override val glanceAppWidget: GlanceAppWidget = KuikenDailyLessonWidget()
}

class KuikenDailyLessonWidget : GlanceAppWidget() {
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
    val initialLocalReg = withContext(Dispatchers.IO) { prefsRepo.localRegistrationFlow.first() }
    val initialTeacherMap = withContext(Dispatchers.IO) { prefsRepo.personalTeacherByUserFlow.first() }
    val initialTempLessons = withContext(Dispatchers.IO) { prefsRepo.personalTempLessonsFlow.first() }
    val initialSwaps = withContext(Dispatchers.IO) { prefsRepo.personalLessonSwapsFlow.first() }
    val initialPlans = withContext(Dispatchers.IO) { prefsRepo.shortTermPlansFlow.first() }

    val baseBundle =
      withContext(Dispatchers.IO) {
        runCatching { classRepo.loadBundleFromAssets(appContext) }.getOrNull()
      }

    provideContent {
      val widgetPrefs = currentState<Preferences>()
      val revision = widgetPrefs[KEY_REVISION] ?: 0
      val dayOffset = (widgetPrefs[KEY_DAY_OFFSET] ?: 0).coerceIn(-60, 60)

      val language by prefsRepo.languageFlow.collectAsState(initial = initialLang)
      val activeWidgetUid by
        prefsRepo.activeWidgetUserIdFlow.collectAsState(initial = initialActiveUid)
      val customFirst by prefsRepo.customFirstShiftFlow.collectAsState(initial = initialFirst)
      val customSecond by prefsRepo.customSecondShiftFlow.collectAsState(initial = initialSecond)
      val customTeachers by
        prefsRepo.customTeachersFlow.collectAsState(initial = initialCustomTeachers)
      val localReg by prefsRepo.localRegistrationFlow.collectAsState(initial = initialLocalReg)
      val personalTeacherMap by
        prefsRepo.personalTeacherByUserFlow.collectAsState(initial = initialTeacherMap)
      val allTempLessons by
        prefsRepo.personalTempLessonsFlow.collectAsState(initial = initialTempLessons)
      val allSwaps by prefsRepo.personalLessonSwapsFlow.collectAsState(initial = initialSwaps)
      val allPlans by prefsRepo.shortTermPlansFlow.collectAsState(initial = initialPlans)

      val firstShift = customFirst ?: schoolRepo.firstShiftPeriods
      val secondShift = customSecond ?: schoolRepo.secondShiftPeriods

      val teachers =
        remember(customTeachers, firstShift, secondShift, baseBundle) {
          customTeachers
            ?: baseBundle?.let { classRepo.buildTeacherSchedules(it, firstShift, secondShift) }
            ?: emptyList()
        }

      val uid = activeWidgetUid?.trim().orEmpty()
      val matchedReg = localReg?.takeIf { it.isLoggedIn && !it.isAdmin && it.userId == uid }
      val matchedTeacherId =
        remember(teachers, uid, personalTeacherMap, matchedReg) {
          PersonalScheduleHelper.resolvePersonalTeacherId(
            teachers = teachers,
            userId = uid,
            personalTeacherByUser = personalTeacherMap,
            cloudLinkedTeacherId = null,
            localLinkedTeacherId = matchedReg?.linkedTeacherId,
            resolvedIin = matchedReg?.iin.orEmpty(),
          )
        }
      val teacher =
        remember(teachers, matchedTeacherId) {
          matchedTeacherId?.let { tid -> teachers.firstOrNull { it.teacherId == tid } }
        }

      val nowCalendar = remember(revision) { Calendar.getInstance() }
      val summary =
        remember(
          teacher,
          allTempLessons,
          allSwaps,
          allPlans,
          uid,
          firstShift,
          secondShift,
          dayOffset,
          revision,
        ) {
          PersonalScheduleHelper.buildDailyLessonsWithTopicsAndStatus(
            teacher = teacher,
            userTempLessons = allTempLessons.filter { it.userId == uid },
            userSwaps = allSwaps.filter { it.userId == uid },
            allShortTermPlans = allPlans,
            userId = uid,
            firstShiftPeriods = firstShift,
            secondShiftPeriods = secondShift,
            dayOffset = dayOffset,
            nowCalendar = nowCalendar,
          )
        }

      val openPersonalScheduleIntent =
        Intent(context, MainActivity::class.java).apply {
          putExtra(MainActivity.EXTRA_START_DESTINATION, AppDestination.HOME.route)
          if (uid.isNotEmpty()) {
            putExtra(MainActivity.EXTRA_OPEN_PROFILE_TAB, 1)
          }
          flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

      GlanceTheme {
        DailyLessonWidgetContent(
          size = LocalSize.current,
          language = language,
          activeUserId = uid,
          teacher = teacher,
          summary = summary,
          openAppIntent = openPersonalScheduleIntent,
        )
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
        setTextViewText(android.R.id.text1, context.getString(R.string.widget_daily_lesson_name))
      }
    AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, fallback)
  }

  companion object {
    val KEY_REVISION = intPreferencesKey("kuiken_daily_lesson_widget_revision")
    val KEY_DAY_OFFSET = intPreferencesKey("kuiken_daily_lesson_widget_day_offset")

    suspend fun updateAllWidgets(context: Context, resetDayToToday: Boolean = false) {
      try {
        val appContext = context.applicationContext
        val widget = KuikenDailyLessonWidget()
        val ids =
          GlanceAppWidgetManager(appContext).getGlanceIds(KuikenDailyLessonWidget::class.java)
        for (glanceId in ids) {
          updateAppWidgetState(appContext, glanceId) { prefs ->
            prefs[KEY_REVISION] = (prefs[KEY_REVISION] ?: 0) + 1
            if (resetDayToToday) {
              prefs[KEY_DAY_OFFSET] = 0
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

class RefreshDailyLessonWidgetAction : ActionCallback {
  override suspend fun onAction(
    context: Context,
    glanceId: GlanceId,
    parameters: ActionParameters,
  ) {
    updateAppWidgetState(context, glanceId) { prefs ->
      prefs[KuikenDailyLessonWidget.KEY_REVISION] =
        (prefs[KuikenDailyLessonWidget.KEY_REVISION] ?: 0) + 1
    }
    KuikenDailyLessonWidget().update(context, glanceId)
  }
}

class PrevDailyLessonDayAction : ActionCallback {
  override suspend fun onAction(
    context: Context,
    glanceId: GlanceId,
    parameters: ActionParameters,
  ) {
    updateAppWidgetState(context, glanceId) { prefs ->
      val current = prefs[KuikenDailyLessonWidget.KEY_DAY_OFFSET] ?: 0
      prefs[KuikenDailyLessonWidget.KEY_DAY_OFFSET] = (current - 1).coerceIn(-60, 60)
      prefs[KuikenDailyLessonWidget.KEY_REVISION] =
        (prefs[KuikenDailyLessonWidget.KEY_REVISION] ?: 0) + 1
    }
    KuikenDailyLessonWidget().update(context, glanceId)
  }
}

class NextDailyLessonDayAction : ActionCallback {
  override suspend fun onAction(
    context: Context,
    glanceId: GlanceId,
    parameters: ActionParameters,
  ) {
    updateAppWidgetState(context, glanceId) { prefs ->
      val current = prefs[KuikenDailyLessonWidget.KEY_DAY_OFFSET] ?: 0
      prefs[KuikenDailyLessonWidget.KEY_DAY_OFFSET] = (current + 1).coerceIn(-60, 60)
      prefs[KuikenDailyLessonWidget.KEY_REVISION] =
        (prefs[KuikenDailyLessonWidget.KEY_REVISION] ?: 0) + 1
    }
    KuikenDailyLessonWidget().update(context, glanceId)
  }
}

class ResetDailyLessonTodayAction : ActionCallback {
  override suspend fun onAction(
    context: Context,
    glanceId: GlanceId,
    parameters: ActionParameters,
  ) {
    updateAppWidgetState(context, glanceId) { prefs ->
      prefs[KuikenDailyLessonWidget.KEY_DAY_OFFSET] = 0
      prefs[KuikenDailyLessonWidget.KEY_REVISION] =
        (prefs[KuikenDailyLessonWidget.KEY_REVISION] ?: 0) + 1
    }
    KuikenDailyLessonWidget().update(context, glanceId)
  }
}

@Composable
private fun DailyLessonWidgetContent(
  size: DpSize,
  language: AppLanguage,
  activeUserId: String,
  teacher: TeacherSchedule?,
  summary: DailyWidgetScheduleSummary,
  openAppIntent: Intent,
) {
  val strings = stringsFor(language)
  val openAction = actionStartActivity(openAppIntent)
  val isCompactHeight = size.height < 145.dp

  if (activeUserId.isEmpty()) {
    Column(
      modifier =
        GlanceModifier.fillMaxSize()
          .appWidgetBackground()
          .background(GlanceTheme.colors.widgetBackground)
          .cornerRadius(20.dp)
          .clickable(openAction)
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
    return
  }

  val headerTitle = teacher?.teacherName ?: strings.dailyWidgetTitle
  val readableDate =
    PersonalScheduleHelper.formatReadableTodayHeader(language, summary.targetDateIso)
  val headerSubtitle =
    if (summary.dayOffset == 0) "$readableDate • ${strings.dailyWidgetTodayChip}"
    else readableDate

  val liveBannerText =
    when {
      summary.dayOffset < 0 -> "${strings.dailyWidgetPastDayStatus} (${summary.entries.size})"
      summary.dayOffset > 0 ->
        if (summary.isWeekend) "${strings.weekendLabel} • ${strings.weekendShortBadge}"
        else strings.dailyWidgetFutureDayStatus(summary.entries.size)
      summary.isWeekend -> "${strings.weekendLabel} • ${strings.weekendSubtitle}"
      summary.activeEntry != null -> {
        val active = summary.activeEntry
        val unitLabel = if (language == AppLanguage.KK) "-сабақ" else "-урок"
        "▶ ${active.item.lesson.lessonNumber}$unitLabel (${active.item.lesson.subject}) • ${strings.dailyWidgetLessonRunning(active.minutesRemaining)}"
      }
      summary.nextEntry != null -> {
        val next = summary.nextEntry
        val unitLabel = if (language == AppLanguage.KK) "-сабақ" else "-урок"
        "⏳ ${strings.nextLessonPrefix}: ${next.item.lesson.lessonNumber}$unitLabel (${next.item.lesson.subject}) • ${strings.dailyWidgetLessonUpcoming(next.minutesUntilStart)}"
      }
      summary.entries.isNotEmpty() ->
        "✓ ${strings.afterSchoolLabel} (${summary.finishedCount}/${summary.entries.size})"
      else -> strings.noLessonsDayMsg
    }

  val bannerBg =
    when {
      summary.dayOffset == 0 && summary.activeEntry != null -> GlanceTheme.colors.primary
      summary.dayOffset == 0 && summary.nextEntry != null -> GlanceTheme.colors.primaryContainer
      else -> GlanceTheme.colors.surfaceVariant
    }
  val bannerTextColor =
    when {
      summary.dayOffset == 0 && summary.activeEntry != null -> GlanceTheme.colors.onPrimary
      summary.dayOffset == 0 && summary.nextEntry != null -> GlanceTheme.colors.onPrimaryContainer
      else -> GlanceTheme.colors.onSurfaceVariant
    }

  Column(
    modifier =
      GlanceModifier.fillMaxSize()
        .appWidgetBackground()
        .background(GlanceTheme.colors.widgetBackground)
        .cornerRadius(20.dp)
        .padding(12.dp)
  ) {
    // Header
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
          contentDescription = headerTitle,
          modifier = GlanceModifier.size(20.dp),
        )
        Spacer(modifier = GlanceModifier.width(6.dp))
        Column {
          Text(
            text = headerTitle,
            style =
              TextStyle(
                color = GlanceTheme.colors.onSurface,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
              ),
            maxLines = 1,
          )
          Text(
            text = headerSubtitle,
            style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 11.sp),
            maxLines = 1,
          )
        }
      }

      if (summary.dayOffset != 0) {
        Box(
          modifier =
            GlanceModifier.background(GlanceTheme.colors.primaryContainer)
              .cornerRadius(10.dp)
              .clickable(actionRunCallback<ResetDailyLessonTodayAction>())
              .padding(horizontal = 8.dp, vertical = 4.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = strings.dailyWidgetTodayChip,
            style =
              TextStyle(
                color = GlanceTheme.colors.onPrimaryContainer,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
              ),
            maxLines = 1,
          )
        }
        Spacer(modifier = GlanceModifier.width(4.dp))
      }

      Box(
        modifier =
          GlanceModifier.background(GlanceTheme.colors.surfaceVariant)
            .cornerRadius(12.dp)
            .clickable(actionRunCallback<RefreshDailyLessonWidgetAction>())
            .padding(6.dp),
        contentAlignment = Alignment.Center,
      ) {
        Image(
          provider = ImageProvider(R.drawable.ic_widget_refresh),
          contentDescription = strings.refresh,
          modifier = GlanceModifier.size(16.dp),
        )
      }
    }

    Spacer(modifier = GlanceModifier.height(6.dp))

    // Live Lesson Timing Banner directly on top
    Box(
      modifier =
        GlanceModifier.fillMaxWidth()
          .background(bannerBg)
          .cornerRadius(10.dp)
          .clickable(openAction)
          .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
      Text(
        text = liveBannerText,
        style =
          TextStyle(
            color = bannerTextColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
          ),
        maxLines = 2,
      )
    }

    Spacer(modifier = GlanceModifier.height(6.dp))

    // Day-specific Lesson List + KTЖ Topics underneath each subject
    if (teacher == null && summary.entries.isEmpty() && summary.unmatchedDayKtzhPlans.isEmpty()) {
      Box(
        modifier =
          GlanceModifier.fillMaxWidth()
            .defaultWeight()
            .background(GlanceTheme.colors.surfaceVariant)
            .cornerRadius(14.dp)
            .clickable(openAction)
            .padding(12.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = strings.dailyWidgetSelectTeacherHint,
          style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 12.sp),
          maxLines = 3,
        )
      }
    } else if (summary.isWeekend && summary.unmatchedDayKtzhPlans.isEmpty()) {
      Box(
        modifier =
          GlanceModifier.fillMaxWidth()
            .defaultWeight()
            .background(GlanceTheme.colors.surfaceVariant)
            .cornerRadius(14.dp)
            .clickable(openAction)
            .padding(12.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "${strings.weekendLabel} • ${strings.weekendSubtitle}",
          style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 12.sp),
          maxLines = 3,
        )
      }
    } else if (summary.entries.isEmpty() && summary.unmatchedDayKtzhPlans.isEmpty()) {
      Box(
        modifier =
          GlanceModifier.fillMaxWidth()
            .defaultWeight()
            .background(GlanceTheme.colors.surfaceVariant)
            .cornerRadius(14.dp)
            .clickable(openAction)
            .padding(12.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = strings.noLessonsDayMsg,
          style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 12.sp),
          maxLines = 2,
        )
      }
    } else {
      LazyColumn(modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
        items(summary.entries) { entry ->
          val lesson = entry.item.lesson
          val isActive = entry.runStatus == DailyLessonRunStatus.ACTIVE
          val isPast = entry.runStatus == DailyLessonRunStatus.PAST
          val rowBg =
            when {
              isActive -> GlanceTheme.colors.primaryContainer
              else -> GlanceTheme.colors.surfaceVariant
            }
          val primaryText =
            if (isActive) GlanceTheme.colors.onPrimaryContainer else GlanceTheme.colors.onSurface
          val secondaryText =
            if (isActive) GlanceTheme.colors.onPrimaryContainer else GlanceTheme.colors.onSurfaceVariant

          val statusLabel =
            when (entry.runStatus) {
              DailyLessonRunStatus.ACTIVE -> strings.dailyWidgetLessonRunning(entry.minutesRemaining)
              DailyLessonRunStatus.PAST -> strings.dailyWidgetLessonFinished
              DailyLessonRunStatus.UPCOMING ->
                if (summary.dayOffset == 0 && entry.minutesUntilStart in 1..60) {
                  strings.dailyWidgetLessonUpcoming(entry.minutesUntilStart)
                } else {
                  strings.dailyWidgetLessonUpcomingBadge
                }
            }
          val statusBadgeBg =
            when (entry.runStatus) {
              DailyLessonRunStatus.ACTIVE -> GlanceTheme.colors.primary
              DailyLessonRunStatus.PAST -> GlanceTheme.colors.secondaryContainer
              DailyLessonRunStatus.UPCOMING -> GlanceTheme.colors.surface
            }
          val statusBadgeFg =
            when (entry.runStatus) {
              DailyLessonRunStatus.ACTIVE -> GlanceTheme.colors.onPrimary
              DailyLessonRunStatus.PAST -> GlanceTheme.colors.onSecondaryContainer
              DailyLessonRunStatus.UPCOMING -> GlanceTheme.colors.onSurface
            }

          Column(modifier = GlanceModifier.fillMaxWidth().padding(bottom = 6.dp)) {
            Column(
              modifier =
                GlanceModifier.fillMaxWidth()
                  .background(rowBg)
                  .cornerRadius(12.dp)
                  .clickable(openAction)
                  .padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
              // Top metadata & live status line inside card
              Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Box(
                  modifier =
                    GlanceModifier.background(statusBadgeBg)
                      .cornerRadius(7.dp)
                      .padding(horizontal = 6.dp, vertical = 2.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = statusLabel,
                    style =
                      TextStyle(
                        color = statusBadgeFg,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                      ),
                    maxLines = 1,
                  )
                }
                Spacer(modifier = GlanceModifier.width(6.dp))
                val unitLabel = if (language == AppLanguage.KK) "-сабақ" else "-урок"
                val roomPart = lesson.room?.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()
                Text(
                  text = "${lesson.lessonNumber}$unitLabel • ${lesson.timeRange}$roomPart",
                  style = TextStyle(color = secondaryText, fontSize = 10.sp),
                  modifier = GlanceModifier.defaultWeight(),
                  maxLines = 1,
                )
                if (entry.item.isTemporary) {
                  Spacer(modifier = GlanceModifier.width(4.dp))
                  Box(
                    modifier =
                      GlanceModifier.background(GlanceTheme.colors.tertiaryContainer)
                        .cornerRadius(6.dp)
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                  ) {
                    Text(
                      text = strings.tempBadgeShort,
                      style =
                        TextStyle(
                          color = GlanceTheme.colors.onTertiaryContainer,
                          fontSize = 9.sp,
                          fontWeight = FontWeight.Bold,
                        ),
                      maxLines = 1,
                    )
                  }
                }
              }

              Spacer(modifier = GlanceModifier.height(3.dp))

              // Subject & Class line
              Text(
                text = "${lesson.className} • ${lesson.subject}",
                style =
                  TextStyle(
                    color = if (isPast) secondaryText else primaryText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                  ),
                maxLines = 1,
              )

              Spacer(modifier = GlanceModifier.height(2.dp))

              // КТЖ Topic directly underneath the subject
              if (entry.matchedTopics.isNotEmpty()) {
                val combinedTopics = entry.matchedTopics.joinToString(" / ") { it.topic }
                Text(
                  text = strings.dailyWidgetTopicPrefix(combinedTopics),
                  style =
                    TextStyle(
                      color = primaryText,
                      fontSize = 11.sp,
                      fontWeight = FontWeight.Medium,
                    ),
                  maxLines = if (isCompactHeight) 1 else 2,
                )
              } else if (!isCompactHeight) {
                Text(
                  text = strings.dailyWidgetNoTopicLabel,
                  style = TextStyle(color = secondaryText, fontSize = 10.sp),
                  maxLines = 1,
                )
              }
            }
          }
        }

        if (summary.unmatchedDayKtzhPlans.isNotEmpty()) {
          items(summary.unmatchedDayKtzhPlans) { plan ->
            val displayTitle =
              PersonalScheduleHelper.formatKtzhDisplayTitle(
                className = plan.className,
                subject = plan.subject,
                customTitle = plan.customTitle,
                unspecifiedClassLabel = strings.kmzhClassUnspecified,
              )
            val classBadge =
              PersonalScheduleHelper.formatKtzhClassLabelForTile(plan.className)
            Column(modifier = GlanceModifier.fillMaxWidth().padding(bottom = 6.dp)) {
              Column(
                modifier =
                  GlanceModifier.fillMaxWidth()
                    .background(GlanceTheme.colors.secondaryContainer)
                    .cornerRadius(12.dp)
                    .clickable(openAction)
                    .padding(horizontal = 10.dp, vertical = 7.dp)
              ) {
                Row(
                  modifier = GlanceModifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Box(
                    modifier =
                      GlanceModifier.background(GlanceTheme.colors.primary)
                        .cornerRadius(6.dp)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      text =
                        if (classBadge.isNotBlank()) "${strings.profileTabKmzh} • $classBadge"
                        else strings.profileTabKmzh,
                      style =
                        TextStyle(
                          color = GlanceTheme.colors.onPrimary,
                          fontSize = 9.sp,
                          fontWeight = FontWeight.Bold,
                        ),
                      maxLines = 1,
                    )
                  }
                  Spacer(modifier = GlanceModifier.width(6.dp))
                  Text(
                    text = displayTitle,
                    style =
                      TextStyle(
                        color = GlanceTheme.colors.onSecondaryContainer,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                      ),
                    modifier = GlanceModifier.defaultWeight(),
                    maxLines = 1,
                  )
                }
                Spacer(modifier = GlanceModifier.height(2.dp))
                Text(
                  text = strings.dailyWidgetTopicPrefix(plan.topic),
                  style =
                    TextStyle(
                      color = GlanceTheme.colors.onSecondaryContainer,
                      fontSize = 11.sp,
                      fontWeight = FontWeight.Medium,
                    ),
                  maxLines = if (isCompactHeight) 1 else 2,
                )
              }
            }
          }
        }
      }
    }

    Spacer(modifier = GlanceModifier.height(6.dp))

    // Day Navigation Controls (Prev / Count or Today / Next)
    Row(
      modifier = GlanceModifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier =
          GlanceModifier.background(GlanceTheme.colors.secondaryContainer)
            .cornerRadius(10.dp)
            .clickable(actionRunCallback<PrevDailyLessonDayAction>())
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "« ${strings.dailyWidgetPrevDayBtn}",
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
          GlanceModifier.defaultWeight().clickable(actionRunCallback<ResetDailyLessonTodayAction>()),
        contentAlignment = Alignment.Center,
      ) {
        val centerText =
          if (summary.dayOffset == 0) {
            strings.lessonCountLabel(summary.entries.size)
          } else {
            PersonalScheduleHelper.formatDisplayDate(summary.targetDateIso)
          }
        Text(
          text = centerText,
          style =
            TextStyle(
              color = GlanceTheme.colors.onSurfaceVariant,
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
            ),
          maxLines = 1,
        )
      }

      Spacer(modifier = GlanceModifier.width(6.dp))

      Box(
        modifier =
          GlanceModifier.background(GlanceTheme.colors.secondaryContainer)
            .cornerRadius(10.dp)
            .clickable(actionRunCallback<NextDailyLessonDayAction>())
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "${strings.dailyWidgetNextDayBtn} »",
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
}
