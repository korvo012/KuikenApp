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
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.getAppWidgetState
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
import com.example.data.PersonalScheduleHelper
import com.example.data.UserPrefsRepository
import com.example.model.AppLanguage
import com.example.model.ShortTermPlanItem
import com.example.ui.AppDestination
import com.example.ui.stringsFor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class KuikenKmzhWidgetReceiver : GlanceAppWidgetReceiver() {
  override val glanceAppWidget: GlanceAppWidget = KuikenKmzhWidget()
}

class KuikenKmzhWidget : GlanceAppWidget() {
  override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition
  override val sizeMode: SizeMode = SizeMode.Exact

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val appContext = context.applicationContext
    val prefsRepo = UserPrefsRepository(appContext)

    val initialLang = withContext(Dispatchers.IO) { prefsRepo.languageFlow.first() }
    val initialActiveUid = withContext(Dispatchers.IO) { prefsRepo.activeWidgetUserIdFlow.first() }
    val initialPlans = withContext(Dispatchers.IO) { prefsRepo.shortTermPlansFlow.first() }

    provideContent {
      val widgetPrefs = currentState<Preferences>()
      val revision = widgetPrefs[KEY_REVISION] ?: 0
      val savedPlanIndex = widgetPrefs[KEY_PLAN_INDEX] ?: -1

      val language by prefsRepo.languageFlow.collectAsState(initial = initialLang)
      val activeUserId by prefsRepo.activeWidgetUserIdFlow.collectAsState(initial = initialActiveUid)
      val allPlans by prefsRepo.shortTermPlansFlow.collectAsState(initial = initialPlans)

      val todayIso = remember(revision) { PersonalScheduleHelper.todayIso() }
      val openKmzhIntent =
        Intent(context, MainActivity::class.java).apply {
          putExtra(MainActivity.EXTRA_START_DESTINATION, AppDestination.HOME.route)
          if (!activeUserId.isNullOrBlank()) {
            putExtra(MainActivity.EXTRA_OPEN_PROFILE_TAB, 2)
          }
          flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

      GlanceTheme {
        KmzhWidgetContent(
          size = LocalSize.current,
          language = language,
          activeUserId = activeUserId,
          todayIso = todayIso,
          savedPlanIndex = savedPlanIndex,
          allPlans = allPlans,
          openKmzhIntent = openKmzhIntent,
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
        setTextViewText(android.R.id.text1, context.getString(R.string.widget_kmzh_name))
      }
    AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, fallback)
  }

  companion object {
    val KEY_REVISION = intPreferencesKey("kuiken_kmzh_widget_revision")
    val KEY_PLAN_INDEX = intPreferencesKey("kuiken_kmzh_widget_index")

    suspend fun updateAllWidgets(context: Context) {
      try {
        val appContext = context.applicationContext
        val widget = KuikenKmzhWidget()
        val ids = GlanceAppWidgetManager(appContext).getGlanceIds(KuikenKmzhWidget::class.java)
        for (glanceId in ids) {
          updateAppWidgetState(appContext, glanceId) { prefs ->
            prefs[KEY_REVISION] = (prefs[KEY_REVISION] ?: 0) + 1
            prefs[KEY_PLAN_INDEX] = -1
          }
        }
        widget.updateAll(appContext)
      } catch (_: Throwable) {
        // Ignore in JVM tests
      }
    }
  }
}

class RefreshKmzhWidgetAction : ActionCallback {
  override suspend fun onAction(
    context: Context,
    glanceId: GlanceId,
    parameters: ActionParameters,
  ) {
    updateAppWidgetState(context, glanceId) { prefs ->
      prefs[KuikenKmzhWidget.KEY_REVISION] = (prefs[KuikenKmzhWidget.KEY_REVISION] ?: 0) + 1
      prefs[KuikenKmzhWidget.KEY_PLAN_INDEX] = -1
    }
    KuikenKmzhWidget().update(context, glanceId)
  }
}

class PrevKmzhPlanAction : ActionCallback {
  override suspend fun onAction(
    context: Context,
    glanceId: GlanceId,
    parameters: ActionParameters,
  ) {
    stepKmzhWidgetPlan(context, glanceId, delta = -1)
  }
}

class NextKmzhPlanAction : ActionCallback {
  override suspend fun onAction(
    context: Context,
    glanceId: GlanceId,
    parameters: ActionParameters,
  ) {
    stepKmzhWidgetPlan(context, glanceId, delta = +1)
  }
}

private suspend fun stepKmzhWidgetPlan(
  context: Context,
  glanceId: GlanceId,
  delta: Int,
) {
  val appContext = context.applicationContext
  val prefsRepo = UserPrefsRepository(appContext)
  val uid = withContext(Dispatchers.IO) { prefsRepo.activeWidgetUserIdFlow.first() }.orEmpty()
  val allPlans = withContext(Dispatchers.IO) { prefsRepo.shortTermPlansFlow.first() }
  val ordered = PersonalScheduleHelper.orderedKmzhPlansForWidget(allPlans, uid)
  if (ordered.isEmpty()) return

  val todayIso = PersonalScheduleHelper.todayIso()
  val currentState =
    getAppWidgetState(appContext, PreferencesGlanceStateDefinition, glanceId)
  val storedIdx = currentState[KuikenKmzhWidget.KEY_PLAN_INDEX] ?: -1
  val currentIdx =
    if (storedIdx in ordered.indices) storedIdx
    else PersonalScheduleHelper.defaultKmzhWidgetIndex(ordered, todayIso)

  val nextIdx = ((currentIdx + delta) % ordered.size + ordered.size) % ordered.size
  updateAppWidgetState(appContext, glanceId) { prefs ->
    prefs[KuikenKmzhWidget.KEY_PLAN_INDEX] = nextIdx
    prefs[KuikenKmzhWidget.KEY_REVISION] = (prefs[KuikenKmzhWidget.KEY_REVISION] ?: 0) + 1
  }
  KuikenKmzhWidget().update(appContext, glanceId)
}

@Composable
private fun KmzhWidgetContent(
  size: DpSize,
  language: AppLanguage,
  activeUserId: String?,
  todayIso: String,
  savedPlanIndex: Int,
  allPlans: List<ShortTermPlanItem>,
  openKmzhIntent: Intent,
) {
  val strings = stringsFor(language)
  val openAction = actionStartActivity(openKmzhIntent)
  val isCompactHeight = size.height < 145.dp

  val uid = activeUserId?.trim().orEmpty()
  if (uid.isEmpty()) {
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

  val orderedPlans = PersonalScheduleHelper.orderedKmzhPlansForWidget(allPlans, uid)
  val effectiveIndex =
    when {
      orderedPlans.isEmpty() -> -1
      savedPlanIndex in orderedPlans.indices -> savedPlanIndex
      else -> PersonalScheduleHelper.defaultKmzhWidgetIndex(orderedPlans, todayIso)
    }
  val currentPlan = orderedPlans.getOrNull(effectiveIndex)
  val headerSubtitle = PersonalScheduleHelper.formatReadableTodayHeader(language, todayIso)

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
          contentDescription = strings.kmzhTodayWidgetHeader,
          modifier = GlanceModifier.size(20.dp),
        )
        Spacer(modifier = GlanceModifier.width(6.dp))
        Column {
          Text(
            text = strings.kmzhTodayWidgetHeader,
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

      Box(
        modifier =
          GlanceModifier.background(GlanceTheme.colors.surfaceVariant)
            .cornerRadius(12.dp)
            .clickable(actionRunCallback<RefreshKmzhWidgetAction>())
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

    if (currentPlan == null) {
      Box(
        modifier =
          GlanceModifier.fillMaxSize()
            .background(GlanceTheme.colors.surfaceVariant)
            .cornerRadius(14.dp)
            .clickable(openAction)
            .padding(12.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = strings.kmzhEmptyMsg,
          style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 12.sp),
          maxLines = 3,
        )
      }
    } else {
      val isToday = currentPlan.dateIso == todayIso
      val cardBg =
        if (isToday) GlanceTheme.colors.primaryContainer else GlanceTheme.colors.surfaceVariant
      val textColor =
        if (isToday) GlanceTheme.colors.onPrimaryContainer else GlanceTheme.colors.onSurface
      val formattedDate = PersonalScheduleHelper.formatDisplayDate(currentPlan.dateIso)

      Column(
        modifier =
          GlanceModifier.fillMaxWidth()
            .defaultWeight()
            .background(cardBg)
            .cornerRadius(14.dp)
            .clickable(openAction)
            .padding(horizontal = 10.dp, vertical = 8.dp)
      ) {
        Row(
          modifier = GlanceModifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier =
              GlanceModifier.background(GlanceTheme.colors.primary)
                .cornerRadius(8.dp)
                .padding(horizontal = 6.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = formattedDate,
              style =
                TextStyle(
                  color = GlanceTheme.colors.onPrimary,
                  fontSize = 10.sp,
                  fontWeight = FontWeight.Bold,
                ),
              maxLines = 1,
            )
          }
          Spacer(modifier = GlanceModifier.width(6.dp))
          val metaText =
            listOf(currentPlan.chapter, currentPlan.subject, currentPlan.className)
              .filter { it.isNotBlank() }
              .joinToString(" • ")
          Text(
            text = metaText,
            style =
              TextStyle(
                color = textColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
              ),
            modifier = GlanceModifier.defaultWeight(),
            maxLines = 1,
          )
          if (currentPlan.pdfInternalPath.isNotBlank()) {
            Spacer(modifier = GlanceModifier.width(4.dp))
            Box(
              modifier =
                GlanceModifier.background(GlanceTheme.colors.secondaryContainer)
                  .cornerRadius(8.dp)
                  .padding(horizontal = 5.dp, vertical = 2.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "PDF ✓",
                style =
                  TextStyle(
                    color = GlanceTheme.colors.onSecondaryContainer,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                  ),
                maxLines = 1,
              )
            }
          }
        }

        Spacer(modifier = GlanceModifier.height(4.dp))
        Text(
          text = currentPlan.topic,
          style =
            TextStyle(
              color = textColor,
              fontSize = if (isCompactHeight) 12.sp else 13.sp,
              fontWeight = FontWeight.Bold,
            ),
          maxLines = if (isCompactHeight) 2 else 3,
        )

        if (!isCompactHeight && currentPlan.objective.isNotBlank()) {
          Spacer(modifier = GlanceModifier.height(3.dp))
          Text(
            text = currentPlan.objective,
            style = TextStyle(color = textColor, fontSize = 11.sp),
            maxLines = 2,
          )
        }
      }

      Spacer(modifier = GlanceModifier.height(6.dp))

      Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            GlanceModifier.background(GlanceTheme.colors.secondaryContainer)
              .cornerRadius(10.dp)
              .clickable(actionRunCallback<PrevKmzhPlanAction>())
              .padding(horizontal = 10.dp, vertical = 6.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "« ${strings.widgetPrevBtn}",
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
          modifier = GlanceModifier.defaultWeight(),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "${effectiveIndex + 1} / ${orderedPlans.size}",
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
              .clickable(actionRunCallback<NextKmzhPlanAction>())
              .padding(horizontal = 10.dp, vertical = 6.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "${strings.widgetNextBtn} »",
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
}
