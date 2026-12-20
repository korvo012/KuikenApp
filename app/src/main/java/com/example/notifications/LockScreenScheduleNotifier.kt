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
import com.example.data.DailyLessonRunStatus
import com.example.data.PersonalScheduleHelper
import com.example.data.ScheduleMutationHelper
import com.example.data.SchoolRepository
import com.example.data.UserPrefsRepository
import com.example.model.AppLanguage
import com.example.model.BellPeriod
import com.example.model.BellStatus
import com.example.model.ClassSchedule
import com.example.model.PersonalLessonSwapOverride
import com.example.model.PersonalTempLesson
import com.example.model.SchoolShift
import com.example.model.ShortTermPlanItem
import com.example.model.TeacherSchedule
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
  val opensPersonalScheduleTab: Boolean = false,
)

object LockScreenScheduleNotifier {
  const val CHANNEL_ID = "kuiken_lock_screen_schedule"
  const val ACTION_REFRESH = "com.example.notifications.ACTION_REFRESH_LOCK_SCHEDULE"
  const val ACTION_DISABLE = "com.example.notifications.ACTION_DISABLE_LOCK_SCHEDULE"
  const val ACTION_PREV_DAY = "com.example.notifications.ACTION_PREV_DAY_LOCK_SCHEDULE"
  const val ACTION_NEXT_DAY = "com.example.notifications.ACTION_NEXT_DAY_LOCK_SCHEDULE"
  private const val NOTIFICATION_ID = 7702
  private const val ALARM_REQUEST_CODE = 202611
  private const val ACTION_REFRESH_CODE = 202612
  private const val ACTION_DISABLE_CODE = 202613
  private const val TAP_OPEN_CODE = 202614
  private const val ACTION_PREV_DAY_CODE = 202615
  private const val ACTION_NEXT_DAY_CODE = 202616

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

  fun buildPersonalLockScreenContent(
    now: Calendar,
    language: AppLanguage,
    teacher: TeacherSchedule?,
    userTempLessons: List<PersonalTempLesson>,
    userSwaps: List<PersonalLessonSwapOverride>,
    allShortTermPlans: List<ShortTermPlanItem>,
    userId: String,
    firstShift: List<BellPeriod>,
    secondShift: List<BellPeriod>,
    dayOffset: Int = 0,
  ): LockScreenScheduleContent {
    val strings = stringsFor(language)
    val summary =
      PersonalScheduleHelper.buildDailyLessonsWithTopicsAndStatus(
        teacher = teacher,
        userTempLessons = userTempLessons,
        userSwaps = userSwaps,
        allShortTermPlans = allShortTermPlans,
        userId = userId,
        firstShiftPeriods = firstShift,
        secondShiftPeriods = secondShift,
        dayOffset = dayOffset,
        nowCalendar = now,
      )
    val readableDate =
      PersonalScheduleHelper.formatReadableTodayHeader(language, summary.targetDateIso)
    val ownerLabel = teacher?.teacherName ?: strings.dailyWidgetTitle
    val unitLabel = if (language == AppLanguage.KK) "-сабақ" else "-урок"

    val usedShifts = summary.entries.map { it.item.lesson.shift }.toSet()
    val relevantPeriods =
      buildList {
        if (1 in usedShifts || usedShifts.isEmpty()) addAll(firstShift)
        if (2 in usedShifts) addAll(secondShift)
      }
    val nextRefreshAtMillis =
      computeNextBoundaryMillis(
        now = now,
        isWeekend = summary.isWeekend || dayOffset != 0,
        periods = relevantPeriods,
      )

    if (summary.isWeekend) {
      val dayTag = if (dayOffset == 0) " (${strings.dailyWidgetTodayChip})" else ""
      val title = "${strings.weekendLabel} • $readableDate$dayTag"
      val line = "$ownerLabel • ${strings.weekendSubtitle}"
      return LockScreenScheduleContent(
        title = title,
        summary = line,
        bigText = line,
        nextRefreshAtMillis = nextRefreshAtMillis,
        opensPersonalScheduleTab = true,
      )
    }

    val title =
      when {
        dayOffset < 0 -> "$readableDate • ${strings.dailyWidgetPastDayStatus}"
        dayOffset > 0 -> "$readableDate • ${strings.dailyWidgetFutureDayStatus(summary.entries.size)}"
        summary.activeEntry != null -> {
          val active = summary.activeEntry
          "▶ ${active.item.lesson.lessonNumber}$unitLabel: ${active.item.lesson.className} ${active.item.lesson.subject} • ${strings.dailyWidgetLessonRunning(active.minutesRemaining)}"
        }
        summary.nextEntry != null -> {
          val next = summary.nextEntry
          "⏳ ${strings.nextLessonPrefix}: ${next.item.lesson.lessonNumber}$unitLabel (${next.item.lesson.className} ${next.item.lesson.subject}) • ${strings.dailyWidgetLessonUpcoming(next.minutesUntilStart)}"
        }
        summary.entries.isNotEmpty() ->
          "$ownerLabel • ${strings.afterSchoolLabel} ($readableDate)"
        else -> "$ownerLabel • $readableDate"
      }

    val activeOrNextTopic =
      summary.activeEntry?.matchedTopics?.firstOrNull()?.topic
        ?: summary.nextEntry?.matchedTopics?.firstOrNull()?.topic
        ?: summary.unmatchedDayKtzhPlans.firstOrNull()?.topic
    val subLine =
      when {
        !activeOrNextTopic.isNullOrBlank() -> strings.dailyWidgetTopicPrefix(activeOrNextTopic)
        summary.entries.isNotEmpty() -> "$ownerLabel • ${strings.lessonCountLabel(summary.entries.size)}"
        else -> strings.noLessonsDayMsg
      }

    val bigLines = buildList {
      val todaySuffix = if (dayOffset == 0) " • ${strings.dailyWidgetTodayChip}" else ""
      add("$ownerLabel • $readableDate$todaySuffix")
      if (summary.entries.isEmpty() && summary.unmatchedDayKtzhPlans.isEmpty()) {
        add(strings.noLessonsDayMsg)
      } else {
        summary.entries.forEach { entry ->
          val l = entry.item.lesson
          val statusBadge =
            when (entry.runStatus) {
              DailyLessonRunStatus.ACTIVE -> "▶ ${strings.dailyWidgetLessonRunning(entry.minutesRemaining)}"
              DailyLessonRunStatus.PAST -> "✓ ${strings.dailyWidgetLessonFinished}"
              DailyLessonRunStatus.UPCOMING ->
                if (dayOffset == 0 && entry.minutesUntilStart in 1..60) {
                  "⏳ ${strings.dailyWidgetLessonUpcoming(entry.minutesUntilStart)}"
                } else {
                  "•"
                }
            }
          val roomPart = l.room?.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
          val tempPart = if (entry.item.isTemporary) " [${strings.tempBadgeShort}]" else ""
          add("$statusBadge | ${l.lessonNumber}$unitLabel (${l.timeRange}) — ${l.className} • ${l.subject}$roomPart$tempPart")
          val topicText =
            if (entry.matchedTopics.isNotEmpty()) {
              strings.dailyWidgetTopicPrefix(entry.matchedTopics.joinToString(" / ") { it.topic })
            } else {
              strings.dailyWidgetNoTopicLabel
            }
          add("   $topicText")
        }
        summary.unmatchedDayKtzhPlans.forEach { plan ->
          val displayTitle =
            PersonalScheduleHelper.formatKtzhDisplayTitle(
              className = plan.className,
              subject = plan.subject,
              customTitle = plan.customTitle,
              unspecifiedClassLabel = strings.kmzhClassUnspecified,
            )
          val clsTag = plan.className.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()
          add("📘 $displayTitle$clsTag")
          add("   ${strings.dailyWidgetTopicPrefix(plan.topic)}")
        }
      }
    }

    return LockScreenScheduleContent(
      title = title,
      summary = subLine,
      bigText = bigLines.joinToString("\n"),
      nextRefreshAtMillis = nextRefreshAtMillis,
      opensPersonalScheduleTab = true,
    )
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
      val baseBundle = runCatching { classRepo.loadBundleFromAssets(appContext) }.getOrNull()

      val activeUid = prefs.activeWidgetUserIdFlow.first()?.trim().orEmpty()
      val customTeachers = prefs.customTeachersFlow.first()
      val teachers =
        customTeachers
          ?: baseBundle?.let { classRepo.buildTeacherSchedules(it, firstShift, secondShift) }
          ?: emptyList()
      val localReg = prefs.localRegistrationFlow.first()
      val matchedReg = localReg?.takeIf { it.isLoggedIn && !it.isAdmin && it.userId == activeUid }
      val teacherMap = prefs.personalTeacherByUserFlow.first()
      val personalTeacherId =
        PersonalScheduleHelper.resolvePersonalTeacherId(
          teachers = teachers,
          userId = activeUid,
          personalTeacherByUser = teacherMap,
          cloudLinkedTeacherId = null,
          localLinkedTeacherId = matchedReg?.linkedTeacherId,
          resolvedIin = matchedReg?.iin.orEmpty(),
        )
      val personalTeacher =
        personalTeacherId?.let { tid -> teachers.firstOrNull { it.teacherId == tid } }
      val userTempLessons =
        if (activeUid.isNotBlank()) prefs.personalTempLessonsFlow.first().filter { it.userId == activeUid }
        else emptyList()

      val plans = prefs.shortTermPlansFlow.first()
      val userHasPlans = activeUid.isNotBlank() && plans.any { it.userId == activeUid }

      val content =
        if (activeUid.isNotBlank() && (personalTeacher != null || userTempLessons.isNotEmpty() || userHasPlans)) {
          val dayOffset = prefs.lockScreenDayOffsetFlow.first()
          val swaps = prefs.personalLessonSwapsFlow.first().filter { it.userId == activeUid }
          buildPersonalLockScreenContent(
            now = Calendar.getInstance(),
            language = lang,
            teacher = personalTeacher,
            userTempLessons = userTempLessons,
            userSwaps = swaps,
            allShortTermPlans = plans,
            userId = activeUid,
            firstShift = firstShift,
            secondShift = secondShift,
            dayOffset = dayOffset,
          )
        } else {
          val customClasses = prefs.customClassSchedulesFlow.first()
          val rawClasses = customClasses ?: baseBundle?.classes.orEmpty()
          val syncedClasses = ScheduleMutationHelper.syncClassTimes(rawClasses, firstShift, secondShift)
          val selectedClassName = prefs.selectedClassNameFlow.first()
          val selectedClass =
            selectedClassName?.let { name -> syncedClasses.firstOrNull { it.className == name } }
              ?: syncedClasses.firstOrNull()
          buildLockScreenContent(
            now = Calendar.getInstance(),
            language = lang,
            selectedClass = selectedClass,
            firstShift = firstShift,
            secondShift = secondShift,
          )
        }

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
        putExtra(
          MainActivity.EXTRA_START_DESTINATION,
          if (content.opensPersonalScheduleTab) AppDestination.HOME.route
          else AppDestination.SCHEDULE.route,
        )
        if (content.opensPersonalScheduleTab) {
          putExtra(MainActivity.EXTRA_OPEN_PROFILE_TAB, 1)
        }
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    val tapPendingIntent =
      PendingIntent.getActivity(
        context,
        TAP_OPEN_CODE,
        tapIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val strings = stringsFor(language)
    val prevIntent =
      Intent(context, LockScreenScheduleReceiver::class.java).apply { action = ACTION_PREV_DAY }
    val prevPendingIntent =
      PendingIntent.getBroadcast(
        context,
        ACTION_PREV_DAY_CODE,
        prevIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val nextIntent =
      Intent(context, LockScreenScheduleReceiver::class.java).apply { action = ACTION_NEXT_DAY }
    val nextPendingIntent =
      PendingIntent.getBroadcast(
        context,
        ACTION_NEXT_DAY_CODE,
        nextIntent,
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

    val refreshIntent =
      Intent(context, LockScreenScheduleReceiver::class.java).apply { action = ACTION_REFRESH }
    val refreshPendingIntent =
      PendingIntent.getBroadcast(
        context,
        ACTION_REFRESH_CODE,
        refreshIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val hideLabel = if (language == AppLanguage.KK) "Өшіру" else "Скрыть"

    val builder =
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

    if (content.opensPersonalScheduleTab) {
      builder
        .addAction(0, "« ${strings.dailyWidgetPrevDayBtn}", prevPendingIntent)
        .addAction(0, "${strings.dailyWidgetNextDayBtn} »", nextPendingIntent)
        .addAction(0, hideLabel, disablePendingIntent)
    } else {
      val refreshLabel = strings.refresh
      builder
        .addAction(0, refreshLabel, refreshPendingIntent)
        .addAction(0, hideLabel, disablePendingIntent)
    }

    NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, builder.build())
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
        val prefs = UserPrefsRepository(appContext)
        when (action) {
          LockScreenScheduleNotifier.ACTION_DISABLE -> {
            prefs.setLockScreenWidgetEnabled(false)
            LockScreenScheduleNotifier.cancel(appContext)
          }
          LockScreenScheduleNotifier.ACTION_PREV_DAY -> {
            prefs.stepLockScreenDayOffset(-1)
            LockScreenScheduleNotifier.refreshFromPrefs(appContext)
          }
          LockScreenScheduleNotifier.ACTION_NEXT_DAY -> {
            prefs.stepLockScreenDayOffset(+1)
            LockScreenScheduleNotifier.refreshFromPrefs(appContext)
          }
          else -> {
            LockScreenScheduleNotifier.refreshFromPrefs(appContext)
          }
        }
      } finally {
        pendingResult.finish()
      }
    }
  }
}
