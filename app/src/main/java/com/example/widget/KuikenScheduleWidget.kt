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
import androidx.datastore.preferences.core.stringPreferencesKey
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
import com.example.data.SchoolRepository
import com.example.data.UserPrefsRepository
import com.example.model.AppLanguage
import com.example.model.BellPeriod
import com.example.model.BellStatus
import com.example.model.LiveBellSummary
import com.example.model.SchoolShift
import com.example.ui.AppDestination
import com.example.ui.stringsFor
import java.util.Calendar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class KuikenScheduleWidgetReceiver : GlanceAppWidgetReceiver() {
  override val glanceAppWidget: GlanceAppWidget = KuikenScheduleWidget()
}

class KuikenScheduleWidget : GlanceAppWidget() {
  override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition
  override val sizeMode: SizeMode = SizeMode.Exact

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val appContext = context.applicationContext
    val prefsRepo = UserPrefsRepository(appContext)
    val schoolRepo = SchoolRepository()

    val initialLang = withContext(Dispatchers.IO) { prefsRepo.languageFlow.first() }
    val initialActiveUid = withContext(Dispatchers.IO) { prefsRepo.activeWidgetUserIdFlow.first() }
    val initialFirst = withContext(Dispatchers.IO) { prefsRepo.customFirstShiftFlow.first() }
    val initialSecond = withContext(Dispatchers.IO) { prefsRepo.customSecondShiftFlow.first() }

    provideContent {
      val widgetPrefs = currentState<Preferences>()
      val revision = widgetPrefs[KEY_REVISION] ?: 0
      val shiftOverride = widgetPrefs[KEY_SHIFT_MODE]

      val language by prefsRepo.languageFlow.collectAsState(initial = initialLang)
      val activeWidgetUid by prefsRepo.activeWidgetUserIdFlow.collectAsState(initial = initialActiveUid)
      val customFirst by prefsRepo.customFirstShiftFlow.collectAsState(initial = initialFirst)
      val customSecond by prefsRepo.customSecondShiftFlow.collectAsState(initial = initialSecond)

      val firstShift = customFirst ?: schoolRepo.firstShiftPeriods
      val secondShift = customSecond ?: schoolRepo.secondShiftPeriods

      val calendar = remember(revision) { Calendar.getInstance() }
      val liveBell =
        remember(revision, firstShift, secondShift) {
          schoolRepo.computeLiveBellSummary(
            now = calendar,
            isOnlineTime = false,
            firstShift = firstShift,
            secondShift = secondShift,
          )
        }

      val displayedShift =
        when (shiftOverride) {
          SHIFT_FIRST -> SchoolShift.FIRST
          SHIFT_SECOND -> SchoolShift.SECOND
          else -> liveBell.activeShift
        }
      val displayedPeriods =
        (if (displayedShift == SchoolShift.FIRST) firstShift else secondShift)
          .sortedBy { it.lessonNumber }

      val openScheduleIntent =
        Intent(context, MainActivity::class.java).apply {
          putExtra(
            MainActivity.EXTRA_START_DESTINATION,
            if (activeWidgetUid.isNullOrBlank()) AppDestination.HOME.route
            else AppDestination.SCHEDULE.route,
          )
          flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

      GlanceTheme {
        if (activeWidgetUid.isNullOrBlank()) {
          val strings = stringsFor(language)
          Column(
            modifier =
              GlanceModifier.fillMaxSize()
                .appWidgetBackground()
                .background(GlanceTheme.colors.widgetBackground)
                .cornerRadius(20.dp)
                .clickable(actionStartActivity(openScheduleIntent))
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
          ScheduleWidgetContent(
            size = LocalSize.current,
            language = language,
            calendar = calendar,
            liveBell = liveBell,
            displayedShift = displayedShift,
            periods = displayedPeriods,
            openScheduleIntent = openScheduleIntent,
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
        setTextViewText(
          android.R.id.text1,
          context.getString(R.string.widget_schedule_name),
        )
      }
    AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, fallback)
  }

  companion object {
    val KEY_REVISION = intPreferencesKey("kuiken_widget_revision")
    val KEY_SHIFT_MODE = stringPreferencesKey("kuiken_widget_shift_mode")
    const val SHIFT_FIRST = "FIRST"
    const val SHIFT_SECOND = "SECOND"

    suspend fun updateAllWidgets(context: Context) {
      try {
        val appContext = context.applicationContext
        val widget = KuikenScheduleWidget()
        val ids = GlanceAppWidgetManager(appContext).getGlanceIds(KuikenScheduleWidget::class.java)
        for (glanceId in ids) {
          updateAppWidgetState(appContext, glanceId) { prefs ->
            prefs[KEY_REVISION] = (prefs[KEY_REVISION] ?: 0) + 1
          }
        }
        widget.updateAll(appContext)
      } catch (_: Throwable) {
        // Ignore if widget host/manager is unavailable in unit tests
      }
    }
  }
}

class RefreshScheduleWidgetAction : ActionCallback {
  override suspend fun onAction(
    context: Context,
    glanceId: GlanceId,
    parameters: ActionParameters,
  ) {
    updateAppWidgetState(context, glanceId) { prefs ->
      prefs[KuikenScheduleWidget.KEY_REVISION] =
        (prefs[KuikenScheduleWidget.KEY_REVISION] ?: 0) + 1
    }
    KuikenScheduleWidget().update(context, glanceId)
  }
}

class ToggleWidgetShiftAction : ActionCallback {
  override suspend fun onAction(
    context: Context,
    glanceId: GlanceId,
    parameters: ActionParameters,
  ) {
    updateAppWidgetState(context, glanceId) { prefs ->
      val current = prefs[KuikenScheduleWidget.KEY_SHIFT_MODE]
      val next =
        when (current) {
          KuikenScheduleWidget.SHIFT_FIRST -> KuikenScheduleWidget.SHIFT_SECOND
          KuikenScheduleWidget.SHIFT_SECOND -> KuikenScheduleWidget.SHIFT_FIRST
          else -> {
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            val minute = Calendar.getInstance().get(Calendar.MINUTE)
            val autoIsFirst = (hour * 60 + minute) < (13 * 60 + 25)
            if (autoIsFirst) KuikenScheduleWidget.SHIFT_SECOND else KuikenScheduleWidget.SHIFT_FIRST
          }
        }
      prefs[KuikenScheduleWidget.KEY_SHIFT_MODE] = next
      prefs[KuikenScheduleWidget.KEY_REVISION] =
        (prefs[KuikenScheduleWidget.KEY_REVISION] ?: 0) + 1
    }
    KuikenScheduleWidget().update(context, glanceId)
  }
}

@Composable
private fun ScheduleWidgetContent(
  size: DpSize,
  language: AppLanguage,
  calendar: Calendar,
  liveBell: LiveBellSummary,
  displayedShift: SchoolShift,
  periods: List<BellPeriod>,
  openScheduleIntent: Intent,
) {
  val strings = stringsFor(language)
  val isCompactHeight = size.height < 165.dp
  val isCompactWidth = size.width < 220.dp

  val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
  val dayName = weekdayLabel(dayOfWeek, language)
  val isWeekend = dayOfWeek == Calendar.SATURDAY || dayOfWeek == Calendar.SUNDAY
  val shiftLabel =
    if (displayedShift == SchoolShift.FIRST) strings.shiftFirst else strings.shiftSecond

  val activeLessonNum =
    if (
      !isWeekend &&
        liveBell.status == BellStatus.ACTIVE_LESSON &&
        liveBell.activeShift == displayedShift
    ) {
      liveBell.currentPeriod?.lessonNumber
    } else {
      null
    }

  val statusHeadline =
    when {
      isWeekend -> "${strings.weekendLabel} • $dayName"
      liveBell.status == BellStatus.ACTIVE_LESSON ->
        "${strings.currentPrefix}: ${liveBell.currentPeriod?.lessonNumber ?: 1}-${strings.lessonLabel}"
      liveBell.status == BellStatus.BREAK ->
        "${strings.breakLabel} • ${strings.nextLessonPrefix}: ${liveBell.nextPeriod?.lessonNumber ?: ""}"
      liveBell.status == BellStatus.BEFORE_SCHOOL ->
        "${strings.beforeSchoolLabel} • ${liveBell.nextPeriod?.lessonNumber ?: 1}"
      else -> strings.afterSchoolLabel
    }

  val statusDetail =
    when {
      isWeekend -> strings.weekendSubtitle
      liveBell.status == BellStatus.ACTIVE_LESSON -> {
        val range = liveBell.currentPeriod?.formattedRange().orEmpty()
        if (liveBell.minutesRemaining > 0) {
          "$range • ${strings.minutesLeft(liveBell.minutesRemaining)}"
        } else {
          range
        }
      }
      liveBell.status == BellStatus.BREAK || liveBell.status == BellStatus.BEFORE_SCHOOL -> {
        val nextRange = liveBell.nextPeriod?.formattedRange().orEmpty()
        if (liveBell.minutesRemaining > 0 && nextRange.isNotEmpty()) {
          "$nextRange • ${strings.minutesLeft(liveBell.minutesRemaining)}"
        } else {
          nextRange
        }
      }
      else ->
        if (language == AppLanguage.KK) "Бүгінгі сабақ кестесі • $dayName"
        else "Расписание на сегодня • $dayName"
    }

  val openAction = actionStartActivity(openScheduleIntent)

  Column(
    modifier =
      GlanceModifier.fillMaxSize()
        .appWidgetBackground()
        .background(GlanceTheme.colors.widgetBackground)
        .cornerRadius(20.dp)
        .padding(12.dp)
  ) {
    // Header bar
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
          contentDescription = strings.appTitle,
          modifier = GlanceModifier.size(20.dp),
        )
        Spacer(modifier = GlanceModifier.width(6.dp))
        Column {
          Text(
            text = if (isCompactWidth) strings.navSchedule else strings.appTitle,
            style =
              TextStyle(
                color = GlanceTheme.colors.onSurface,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
              ),
            maxLines = 1,
          )
          if (!isCompactHeight) {
            Text(
              text =
                when {
                  isWeekend -> "$dayName • ${strings.weekendShortBadge}"
                  language == AppLanguage.KK -> "$dayName • Бүгінгі кесте"
                  else -> "$dayName • На сегодня"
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
      }

      // Shift switch chip
      Box(
        modifier =
          GlanceModifier.background(GlanceTheme.colors.secondaryContainer)
            .cornerRadius(12.dp)
            .clickable(actionRunCallback<ToggleWidgetShiftAction>())
            .padding(horizontal = 8.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = shiftLabel,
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

      // Refresh button
      Box(
        modifier =
          GlanceModifier.background(GlanceTheme.colors.surfaceVariant)
            .cornerRadius(12.dp)
            .clickable(actionRunCallback<RefreshScheduleWidgetAction>())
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

    Spacer(modifier = GlanceModifier.height(8.dp))

    // Live bell status banner
    Column(
      modifier =
        GlanceModifier.fillMaxWidth()
          .background(
            if (liveBell.status == BellStatus.ACTIVE_LESSON && !isWeekend)
              GlanceTheme.colors.primaryContainer
            else GlanceTheme.colors.tertiaryContainer
          )
          .cornerRadius(14.dp)
          .clickable(openAction)
          .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
      val bannerTextColor =
        if (liveBell.status == BellStatus.ACTIVE_LESSON && !isWeekend)
          GlanceTheme.colors.onPrimaryContainer
        else GlanceTheme.colors.onTertiaryContainer

      Text(
        text = statusHeadline,
        style =
          TextStyle(
            color = bannerTextColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
          ),
        maxLines = 1,
      )
      Spacer(modifier = GlanceModifier.height(2.dp))
      Text(
        text = statusDetail,
        style = TextStyle(color = bannerTextColor, fontSize = 11.sp),
        maxLines = 1,
      )
    }

    if (!isCompactHeight) {
      Spacer(modifier = GlanceModifier.height(8.dp))

      if (isWeekend) {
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
              text = "$dayName — ${strings.weekendLabel}",
              style =
                TextStyle(
                  color = GlanceTheme.colors.onSurface,
                  fontSize = 13.sp,
                  fontWeight = FontWeight.Bold,
                ),
              maxLines = 1,
            )
            Spacer(modifier = GlanceModifier.height(4.dp))
            Text(
              text = strings.weekendSubtitle,
              style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 11.sp),
              maxLines = 2,
            )
          }
        }
      } else {
        // Scrollable today's bell periods list
        LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
          items(items = periods, itemId = { it.lessonNumber.toLong() }) { period ->
            val isActive = period.lessonNumber == activeLessonNum
            Column(modifier = GlanceModifier.fillMaxWidth()) {
              WidgetPeriodRow(
                period = period,
                language = language,
                isActive = isActive,
                activeTag = strings.currentLessonTag,
                onClick = openAction,
              )
              Spacer(modifier = GlanceModifier.height(4.dp))
            }
          }
        }
      }
    }
  }
}

@Composable
private fun WidgetPeriodRow(
  period: BellPeriod,
  language: AppLanguage,
  isActive: Boolean,
  activeTag: String,
  onClick: androidx.glance.action.Action,
) {
  val rowBg =
    if (isActive) GlanceTheme.colors.primaryContainer else GlanceTheme.colors.surfaceVariant
  val textColor =
    if (isActive) GlanceTheme.colors.onPrimaryContainer else GlanceTheme.colors.onSurface
  val lessonSuffix = if (language == AppLanguage.KK) "-сабақ" else "-урок"

  Row(
    modifier =
      GlanceModifier.fillMaxWidth()
        .background(rowBg)
        .cornerRadius(10.dp)
        .clickable(onClick)
        .padding(horizontal = 10.dp, vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier =
        GlanceModifier.size(24.dp)
          .background(
            if (isActive) GlanceTheme.colors.primary else GlanceTheme.colors.secondaryContainer
          )
          .cornerRadius(12.dp),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = "${period.lessonNumber}",
        style =
          TextStyle(
            color =
              if (isActive) GlanceTheme.colors.onPrimary
              else GlanceTheme.colors.onSecondaryContainer,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
          ),
      )
    }

    Spacer(modifier = GlanceModifier.width(8.dp))

    Text(
      text = "${period.lessonNumber}$lessonSuffix",
      style =
        TextStyle(
          color = textColor,
          fontSize = 12.sp,
          fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
        ),
      modifier = GlanceModifier.defaultWeight(),
      maxLines = 1,
    )

    Text(
      text = if (isActive) "${period.formattedRange()} • $activeTag" else period.formattedRange(),
      style =
        TextStyle(
          color = textColor,
          fontSize = 12.sp,
          fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
        ),
      maxLines = 1,
    )
  }
}

private fun weekdayLabel(dayOfWeek: Int, language: AppLanguage): String =
  when (language) {
    AppLanguage.KK ->
      when (dayOfWeek) {
        Calendar.MONDAY -> "Дүйсенбі"
        Calendar.TUESDAY -> "Сейсенбі"
        Calendar.WEDNESDAY -> "Сәрсенбі"
        Calendar.THURSDAY -> "Бейсенбі"
        Calendar.FRIDAY -> "Жұма"
        Calendar.SATURDAY -> "Сенбі"
        else -> "Жексенбі"
      }
    AppLanguage.RU ->
      when (dayOfWeek) {
        Calendar.MONDAY -> "Понедельник"
        Calendar.TUESDAY -> "Вторник"
        Calendar.WEDNESDAY -> "Среда"
        Calendar.THURSDAY -> "Четверг"
        Calendar.FRIDAY -> "Пятница"
        Calendar.SATURDAY -> "Суббота"
        else -> "Воскресенье"
      }
  }
