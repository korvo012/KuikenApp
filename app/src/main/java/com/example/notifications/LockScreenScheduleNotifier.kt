package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.ClassScheduleRepository
import com.example.data.ScheduleMutationHelper
import com.example.data.SchoolRepository
import com.example.data.UserPrefsRepository
import com.example.model.AppLanguage
import com.example.model.BellPeriod
import com.example.model.BellStatus
import com.example.model.ClassSchedule
import com.example.model.SchoolShift
import com.example.ui.AppDestination
import com.example.ui.stringsFor
import java.util.Calendar
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class LockScreenScheduleContent(
  val title: String,
  val summary: String,
  val bigText: String,
  val nextRefreshAtMillis: Long,
)

object LockScreenScheduleNotifier {
  const val CHANNEL_ID = "kuiken_lock_screen_schedule"
  const val ACTION_REFRESH = "com.example.notifications.ACTION_REFRESH_LOCK_SCHEDULE"
  const val ACTION_DISABLE = "com.example.notifications.ACTION_DISABLE_LOCK_SCHEDULE"
  private const val NOTIFICATION_ID = 7702
  private const val ALARM_REQUEST_CODE = 202611
  private const val ACTION_REFRESH_CODE = 202612
  private const val ACTION_DISABLE_CODE = 202613
  private const val TAP_OPEN_CODE = 202614

  fun createNotificationChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
      val channel =
        NotificationChannel(
            CHANNEL_ID,
            "Құлыптау экранындағы сабақ кестесі",
            NotificationManager.IMPORTANCE_LOW,
          )
          .apply {
            description = "Телефон құлыпталған кезде бүгінгі сабақ кестесін көрсетеді"
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setShowBadge(false)
            enableVibration(false)
            setSound(null, null)
          }
      manager?.createNotificationChannel(channel)
    }
  }

  fun hasNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }

  fun buildLockScreenContent(
    now: Calendar,
    language: AppLanguage,
    selectedClass: ClassSchedule?,
    firstShift: List<BellPeriod>,
    secondShift: List<BellPeriod>,
  ): LockScreenScheduleContent {
    val strings = stringsFor(language)
    val dayOfWeek = now.get(Calendar.DAY_OF_WEEK)
    val weekdayIndex =
      when (dayOfWeek) {
        Calendar.MONDAY -> 0
        Calendar.TUESDAY -> 1
        Calendar.WEDNESDAY -> 2
        Calendar.THURSDAY -> 3
        Calendar.FRIDAY -> 4
        Calendar.SATURDAY -> 5
        else -> 6
      }
    val dayName = strings.weekdayFullNames.getOrElse(weekdayIndex) { strings.weekdayFullNames.first() }
    val totalMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
    val isWeekend = weekdayIndex >= 5

    val shift =
      when {
        selectedClass != null ->
          if (selectedClass.shift == 2) SchoolShift.SECOND else SchoolShift.FIRST
        totalMinutes < 13 * 60 + 25 -> SchoolShift.FIRST
        else -> SchoolShift.SECOND
      }
    val shiftPeriods =
      (if (shift == SchoolShift.FIRST) firstShift else secondShift).sortedBy { it.lessonNumber }
    val shiftLabel = if (shift == SchoolShift.FIRST) strings.shiftFirst else strings.shiftSecond
    val classLabel = selectedClass?.className ?: shiftLabel

    val nextRefreshAtMillis =
      computeNextBoundaryMillis(
        now = now,
        isWeekend = isWeekend,
        periods = shiftPeriods,
      )

    if (isWeekend) {
      val title = "${strings.weekendLabel} • $dayName"
      val summary = "$classLabel • ${strings.weekendSubtitle}"
      val mondayHint =
        if (language == AppLanguage.KK) "Келесі оқу күні: Дүйсенбі"
        else "Следующий учебный день: Понедельник"
      return LockScreenScheduleContent(
        title = title,
        summary = summary,
        bigText = "$summary\n$mondayHint",
        nextRefreshAtMillis = nextRefreshAtMillis,
      )
    }

    val dayLessons =
      selectedClass?.days?.getOrElse(weekdayIndex) { emptyList() }?.sortedBy { it.lessonNumber }
        .orEmpty()

    val activePeriod =
      shiftPeriods.firstOrNull { totalMinutes in it.startTotalMinutes until it.endTotalMinutes }
    val nextPeriod = shiftPeriods.firstOrNull { it.startTotalMinutes > totalMinutes }
    val prevPeriod = shiftPeriods.lastOrNull { it.endTotalMinutes <= totalMinutes }

    val status =
      when {
        activePeriod != null -> BellStatus.ACTIVE_LESSON
        nextPeriod != null && prevPeriod != null -> BellStatus.BREAK
        nextPeriod != null -> BellStatus.BEFORE_SCHOOL
        else -> BellStatus.AFTER_SCHOOL
      }

    val activeLesson =
      activePeriod?.let { ap -> dayLessons.firstOrNull { it.lessonNumber == ap.lessonNumber } }
    val nextLesson =
      nextPeriod?.let { np -> dayLessons.firstOrNull { it.lessonNumber == np.lessonNumber } }

    fun lessonTitlePart(num: Int, subject: String?, room: String?): String {
      val unitLabel =
        if (language == AppLanguage.KK) "$num-сабақ" else "$num-урок"
      val roomText = room?.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
      return if (!subject.isNullOrBlank()) "$num. $subject$roomText" else unitLabel
    }

    val title =
      when (status) {
        BellStatus.ACTIVE_LESSON -> {
          val p = activePeriod!!
          val remaining = (p.endTotalMinutes - totalMinutes).coerceAtLeast(1)
          val room = activeLesson?.slots?.firstOrNull { !it.room.isNullOrBlank() }?.room
          val label = lessonTitlePart(p.lessonNumber, activeLesson?.subject, room)
          "${strings.currentPrefix}: $label • ${strings.minutesLeft(remaining)}"
        }
        BellStatus.BREAK -> {
          val np = nextPeriod!!
          val remaining = (np.startTotalMinutes - totalMinutes).coerceAtLeast(1)
          val room = nextLesson?.slots?.firstOrNull { !it.room.isNullOrBlank() }?.room
          val label = lessonTitlePart(np.lessonNumber, nextLesson?.subject, room)
          "${strings.breakLabel} • ${strings.nextLessonPrefix}: $label (${strings.minutesLeft(remaining)})"
        }
        BellStatus.BEFORE_SCHOOL -> {
          val np = nextPeriod!!
          val remaining = (np.startTotalMinutes - totalMinutes).coerceAtLeast(1)
          val room = nextLesson?.slots?.firstOrNull { !it.room.isNullOrBlank() }?.room
          val label = lessonTitlePart(np.lessonNumber, nextLesson?.subject, room)
          "${strings.beforeSchoolLabel} • $label (${strings.minutesLeft(remaining)})"
        }
        else -> "$classLabel • ${strings.afterSchoolLabel}"
      }

    val summary =
      when (status) {
        BellStatus.ACTIVE_LESSON -> {
          val range = activePeriod!!.formattedRange()
          val nextStr =
            if (nextLesson != null) " • ${strings.nextLessonPrefix}: ${nextLesson.subject}"
            else if (nextPeriod != null) " • ${strings.nextLessonPrefix}: ${nextPeriod.lessonNumber}"
            else ""
          "$classLabel ($dayName) • $range$nextStr"
        }
        BellStatus.BREAK,
        BellStatus.BEFORE_SCHOOL -> {
          val nextRange = nextPeriod!!.formattedRange()
          "$classLabel ($dayName) • $nextRange"
        }
        else -> {
          val countText = strings.lessonCountLabel(dayLessons.size.takeIf { it > 0 } ?: shiftPeriods.size)
          "$classLabel • $dayName • $countText"
        }
      }

    val bigLines = buildList {
      add("$classLabel • $dayName • $shiftLabel")
      if (dayLessons.isNotEmpty()) {
        dayLessons.forEach { lesson ->
          val marker = if (activePeriod?.lessonNumber == lesson.lessonNumber) "▶ " else "• "
          val room =
            lesson.slots.mapNotNull { it.room?.takeIf { r -> r.isNotBlank() } }.distinct().joinToString("/")
          val roomTag = if (room.isNotBlank()) " ($room)" else ""
          add("$marker${lesson.lessonNumber}. ${lesson.timeRange} — ${lesson.subject}$roomTag")
        }
      } else {
        shiftPeriods.forEach { period ->
          val marker = if (activePeriod?.lessonNumber == period.lessonNumber) "▶ " else "• "
          val unitLabel = if (language == AppLanguage.KK) "-сабақ" else "-урок"
          add("$marker${period.lessonNumber}$unitLabel: ${period.formattedRange()}")
        }
      }
    }

    return LockScreenScheduleContent(
      title = title,
      summary = summary,
      bigText = bigLines.joinToString("\n"),
      nextRefreshAtMillis = nextRefreshAtMillis,
    )
  }

  internal fun computeNextBoundaryMillis(
    now: Calendar,
    isWeekend: Boolean,
    periods: List<BellPeriod>,
  ): Long {
    val nowMs = now.timeInMillis
    val baseDay =
      (now.clone() as Calendar).apply {
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
      }

    if (!isWeekend) {
      val boundaries = mutableListOf<Long>()
      periods.forEach { p ->
        val startCal =
          (baseDay.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, p.startHour)
            set(Calendar.MINUTE, p.startMinute)
          }
        val endCal =
          (baseDay.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, p.endHour)
            set(Calendar.MINUTE, p.endMinute)
          }
        boundaries.add(startCal.timeInMillis + 2_000L)
        boundaries.add(endCal.timeInMillis + 2_000L)
      }
      val nextBoundary = boundaries.filter { it > nowMs + 1_000L }.minOrNull()
      if (nextBoundary != null) return nextBoundary
    }

    val nextDayMidnight =
      (baseDay.clone() as Calendar).apply {
        add(Calendar.DAY_OF_YEAR, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 1)
      }
    return nextDayMidnight.timeInMillis
  }

  suspend fun refreshFromPrefs(context: Context) {
    withContext(Dispatchers.IO) {
      val appContext = context.applicationContext
      val prefs = UserPrefsRepository(appContext)
      val enabled = prefs.lockScreenWidgetEnabledFlow.first()
      if (!enabled || !hasNotificationPermission(appContext)) {
        cancel(appContext)
        return@withContext
      }

      val schoolRepo = SchoolRepository()
      val classRepo = ClassScheduleRepository()
      val lang = prefs.languageFlow.first()
      val firstShift = prefs.customFirstShiftFlow.first() ?: schoolRepo.firstShiftPeriods
      val secondShift = prefs.customSecondShiftFlow.first() ?: schoolRepo.secondShiftPeriods
      val customClasses = prefs.customClassSchedulesFlow.first()
      val rawClasses =
        customClasses
          ?: runCatching { classRepo.loadBundleFromAssets(appContext).classes }
            .getOrDefault(emptyList())
      val syncedClasses = ScheduleMutationHelper.syncClassTimes(rawClasses, firstShift, secondShift)
      val selectedClassName = prefs.selectedClassNameFlow.first()
      val selectedClass =
        selectedClassName?.let { name -> syncedClasses.firstOrNull { it.className == name } }
          ?: syncedClasses.firstOrNull()

      val content =
        buildLockScreenContent(
          now = Calendar.getInstance(),
          language = lang,
          selectedClass = selectedClass,
          firstShift = firstShift,
          secondShift = secondShift,
        )
      postNotification(appContext, content, lang)
      scheduleNextRefresh(appContext, content.nextRefreshAtMillis)
    }
  }

  private fun postNotification(
    context: Context,
    content: LockScreenScheduleContent,
    language: AppLanguage,
  ) {
    if (!hasNotificationPermission(context)) return
    createNotificationChannel(context)

    val tapIntent =
      Intent(context, MainActivity::class.java).apply {
        putExtra(MainActivity.EXTRA_START_DESTINATION, AppDestination.SCHEDULE.route)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    val tapPendingIntent =
      PendingIntent.getActivity(
        context,
        TAP_OPEN_CODE,
        tapIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val refreshIntent =
      Intent(context, LockScreenScheduleReceiver::class.java).apply { action = ACTION_REFRESH }
    val refreshPendingIntent =
      PendingIntent.getBroadcast(
        context,
        ACTION_REFRESH_CODE,
        refreshIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val disableIntent =
      Intent(context, LockScreenScheduleReceiver::class.java).apply { action = ACTION_DISABLE }
    val disablePendingIntent =
      PendingIntent.getBroadcast(
        context,
        ACTION_DISABLE_CODE,
        disableIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val refreshLabel = if (language == AppLanguage.KK) "Жаңарту" else "Обновить"
    val hideLabel = if (language == AppLanguage.KK) "Өшіру" else "Скрыть"

    val notification =
      NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_widget_schedule)
        .setContentTitle(content.title)
        .setContentText(content.summary)
        .setStyle(NotificationCompat.BigTextStyle().bigText(content.bigText))
        .setPriority(NotificationCompat.PRIORITY_LOW)
        .setCategory(NotificationCompat.CATEGORY_STATUS)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setOngoing(true)
        .setOnlyAlertOnce(true)
        .setShowWhen(false)
        .setContentIntent(tapPendingIntent)
        .addAction(0, refreshLabel, refreshPendingIntent)
        .addAction(0, hideLabel, disablePendingIntent)
        .build()

    NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
  }

  private fun scheduleNextRefresh(context: Context, triggerAtMillis: Long) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val intent =
      Intent(context, LockScreenScheduleReceiver::class.java).apply { action = ACTION_REFRESH }
    val pendingIntent =
      PendingIntent.getBroadcast(
        context,
        ALARM_REQUEST_CODE,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val canExact =
      Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
    if (canExact) {
      alarmManager.setExactAndAllowWhileIdle(
        AlarmManager.RTC_WAKEUP,
        triggerAtMillis,
        pendingIntent,
      )
    } else {
      alarmManager.setAndAllowWhileIdle(
        AlarmManager.RTC_WAKEUP,
        triggerAtMillis,
        pendingIntent,
      )
    }
  }

  fun cancel(context: Context) {
    NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val intent =
      Intent(context, LockScreenScheduleReceiver::class.java).apply { action = ACTION_REFRESH }
    val pendingIntent =
      PendingIntent.getBroadcast(
        context,
        ALARM_REQUEST_CODE,
        intent,
        PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
      )
    if (pendingIntent != null) {
      alarmManager.cancel(pendingIntent)
      pendingIntent.cancel()
    }
  }
}

class LockScreenScheduleReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent?) {
    val action = intent?.action
    val appContext = context.applicationContext
    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        if (action == LockScreenScheduleNotifier.ACTION_DISABLE) {
          UserPrefsRepository(appContext).setLockScreenWidgetEnabled(false)
          LockScreenScheduleNotifier.cancel(appContext)
        } else {
          LockScreenScheduleNotifier.refreshFromPrefs(appContext)
        }
      } finally {
        pendingResult.finish()
      }
    }
  }
}
