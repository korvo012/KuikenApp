package com.example.notifications

import android.Manifest
import android.app.AlarmManager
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
import com.example.data.SchoolRepository
import com.example.data.UserPrefsRepository
import com.example.model.AppLanguage
import com.example.model.BellPeriod
import com.example.model.TeacherSchedule
import com.example.ui.AppDestination
import java.util.Calendar
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ReminderEvent(
  val triggerAtMillis: Long,
  val startTimeText: String,
  val titleKk: String,
  val titleRu: String,
  val bodyKk: String,
  val bodyRu: String,
)

object LessonReminderScheduler {
  const val CHANNEL_ID = "kuiken_lesson_reminders"
  const val EXTRA_TITLE = "extra_reminder_title"
  const val EXTRA_BODY = "extra_reminder_body"
  private const val REQUEST_CODE = 202610
  private const val NOTIFICATION_ID = 7701

  fun createNotificationChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
      val channel =
        NotificationChannel(
            CHANNEL_ID,
            "Сабақ басталу еске салғышы (10 мин бұрын)",
            NotificationManager.IMPORTANCE_HIGH,
          )
          .apply {
            description = "Сабақ басталуға 10 минут қалғанда хабарлама жібереді"
            enableVibration(true)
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

  fun computeNextReminderEvent(
    nowMillis: Long,
    selectedTeacher: TeacherSchedule?,
    firstShift: List<BellPeriod>,
    secondShift: List<BellPeriod>,
    minutesBefore: Int = 10,
  ): ReminderEvent? {
    val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
    val leadMillis = minutesBefore * 60_000L

    for (dayOffset in 0..7) {
      val dayCal =
        (cal.clone() as Calendar).apply {
          add(Calendar.DAY_OF_YEAR, dayOffset)
        }
      val weekdayIndex =
        when (dayCal.get(Calendar.DAY_OF_WEEK)) {
          Calendar.MONDAY -> 0
          Calendar.TUESDAY -> 1
          Calendar.WEDNESDAY -> 2
          Calendar.THURSDAY -> 3
          Calendar.FRIDAY -> 4
          else -> null
        } ?: continue

      val candidates =
        if (selectedTeacher != null) {
          val lessons = selectedTeacher.days.getOrElse(weekdayIndex) { emptyList() }
          lessons.mapNotNull { lesson ->
            val start = parseStartHourMinute(lesson.timeRange) ?: return@mapNotNull null
            val startCal =
              (dayCal.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, start.first)
                set(Calendar.MINUTE, start.second)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
              }
            val triggerAt = startCal.timeInMillis - leadMillis
            val startStr = "%02d:%02d".format(start.first, start.second)
            val roomLabel = lesson.room?.let { " • $it" }.orEmpty()
            ReminderEvent(
              triggerAtMillis = triggerAt,
              startTimeText = startStr,
              titleKk = "$minutesBefore минуттан кейін сабақ басталады ($startStr)",
              titleRu = "Через $minutesBefore минут начнется урок ($startStr)",
              bodyKk = "${lesson.className} • ${lesson.subject}$roomLabel • ${selectedTeacher.teacherName}",
              bodyRu = "${lesson.className} • ${lesson.subject}$roomLabel • ${selectedTeacher.teacherName}",
            )
          }
        } else {
          (firstShift + secondShift).map { period ->
            val startCal =
              (dayCal.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, period.startHour)
                set(Calendar.MINUTE, period.startMinute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
              }
            val triggerAt = startCal.timeInMillis - leadMillis
            val startStr = "%02d:%02d".format(period.startHour, period.startMinute)
            val shiftKk = if (period.shift.name == "FIRST") "1-ауысым" else "2-ауысым"
            val shiftRu = if (period.shift.name == "FIRST") "1-смена" else "2-смена"
            ReminderEvent(
              triggerAtMillis = triggerAt,
              startTimeText = startStr,
              titleKk = "$minutesBefore минуттан кейін ${period.lessonNumber}-сабақ ($startStr)",
              titleRu = "Через $minutesBefore минут ${period.lessonNumber}-й урок ($startStr)",
              bodyKk = "$shiftKk • ${period.formattedRange()}",
              bodyRu = "$shiftRu • ${period.formattedRange()}",
            )
          }
        }

      val next = candidates.filter { it.triggerAtMillis > nowMillis + 2_000L }.minByOrNull { it.triggerAtMillis }
      if (next != null) return next
    }
    return null
  }

  suspend fun scheduleFromPrefs(context: Context): ReminderEvent? =
    withContext(Dispatchers.IO) {
      val appContext = context.applicationContext
      val prefs = UserPrefsRepository(appContext)
      val enabled = prefs.remindersEnabledFlow.first()
      if (!enabled || !hasNotificationPermission(appContext)) {
        cancelReminder(appContext)
        return@withContext null
      }

      val schoolRepo = SchoolRepository()
      val classRepo = ClassScheduleRepository()
      val lang = prefs.languageFlow.first()
      val firstShift = prefs.customFirstShiftFlow.first() ?: schoolRepo.firstShiftPeriods
      val secondShift = prefs.customSecondShiftFlow.first() ?: schoolRepo.secondShiftPeriods
      val customTeachers = prefs.customTeachersFlow.first()
      val teachers =
        customTeachers
          ?: runCatching {
            classRepo.buildTeacherSchedules(
              classRepo.loadBundleFromAssets(appContext),
              firstShift,
              secondShift,
            )
          }.getOrDefault(emptyList())

      val selectedTeacherId = prefs.selectedTeacherIdFlow.first()
      val selectedTeacher = selectedTeacherId?.let { tid -> teachers.firstOrNull { it.teacherId == tid } }

      val nextEvent =
        computeNextReminderEvent(
          nowMillis = System.currentTimeMillis(),
          selectedTeacher = selectedTeacher,
          firstShift = firstShift,
          secondShift = secondShift,
          minutesBefore = 10,
        ) ?: return@withContext null

      scheduleAlarm(appContext, nextEvent, lang)
      nextEvent
    }

  private fun scheduleAlarm(context: Context, event: ReminderEvent, language: AppLanguage) {
    createNotificationChannel(context)
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val intent =
      Intent(context, LessonReminderReceiver::class.java).apply {
        putExtra(EXTRA_TITLE, if (language == AppLanguage.KK) event.titleKk else event.titleRu)
        putExtra(EXTRA_BODY, if (language == AppLanguage.KK) event.bodyKk else event.bodyRu)
      }
    val pendingIntent =
      PendingIntent.getBroadcast(
        context,
        REQUEST_CODE,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val canExact =
      Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
    if (canExact) {
      alarmManager.setExactAndAllowWhileIdle(
        AlarmManager.RTC_WAKEUP,
        event.triggerAtMillis,
        pendingIntent,
      )
    } else {
      alarmManager.setAndAllowWhileIdle(
        AlarmManager.RTC_WAKEUP,
        event.triggerAtMillis,
        pendingIntent,
      )
    }
  }

  fun cancelReminder(context: Context) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val intent = Intent(context, LessonReminderReceiver::class.java)
    val pendingIntent =
      PendingIntent.getBroadcast(
        context,
        REQUEST_CODE,
        intent,
        PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
      )
    if (pendingIntent != null) {
      alarmManager.cancel(pendingIntent)
      pendingIntent.cancel()
    }
  }

  fun showImmediateNotification(context: Context, title: String, body: String) {
    if (!hasNotificationPermission(context)) return
    createNotificationChannel(context)
    val tapIntent =
      Intent(context, MainActivity::class.java).apply {
        putExtra(MainActivity.EXTRA_START_DESTINATION, AppDestination.SCHOOL_LIFE.route)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    val tapPendingIntent =
      PendingIntent.getActivity(
        context,
        REQUEST_CODE + 1,
        tapIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val notification =
      NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_widget_schedule)
        .setContentTitle(title)
        .setContentText(body)
        .setStyle(NotificationCompat.BigTextStyle().bigText(body))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setAutoCancel(true)
        .setContentIntent(tapPendingIntent)
        .build()

    NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
  }

  internal fun parseStartHourMinute(timeRange: String): Pair<Int, Int>? {
    val startPart = timeRange.split("–", "-", "—").firstOrNull()?.trim() ?: return null
    val parts = startPart.split(":", ".")
    if (parts.size != 2) return null
    val h = parts[0].toIntOrNull() ?: return null
    val m = parts[1].toIntOrNull() ?: return null
    if (h !in 0..23 || m !in 0..59) return null
    return h to m
  }
}

class LessonReminderReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent?) {
    val title =
      intent?.getStringExtra(LessonReminderScheduler.EXTRA_TITLE)
        ?: "10 минуттан кейін сабақ басталады"
    val body =
      intent?.getStringExtra(LessonReminderScheduler.EXTRA_BODY)
        ?: "Күйкен мектебі • Сабақ кестесін тексеріңіз"

    LessonReminderScheduler.showImmediateNotification(context, title, body)

    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        LessonReminderScheduler.scheduleFromPrefs(context.applicationContext)
      } finally {
        pendingResult.finish()
      }
    }
  }
}
