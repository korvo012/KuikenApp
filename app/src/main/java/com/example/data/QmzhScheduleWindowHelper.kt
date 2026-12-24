package com.example.data

import androidx.compose.runtime.Immutable
import com.example.model.BellPeriod
import com.example.model.PersonalLessonSwapOverride
import com.example.model.PersonalTempLesson
import com.example.model.QmzhReviewStatus
import com.example.model.QmzhSubmission
import com.example.model.ShortTermPlanItem
import com.example.model.TeacherSchedule
import java.util.Calendar
import java.util.Locale

enum class QmzhWindowStatus {
  OPEN,
  UPCOMING,
  CLOSED,
  SUBMITTED,
}

@Immutable
data class QmzhScheduleSlot(
  val slotKey: String,
  val dateIso: String,
  val dayOffset: Int,
  val dayLabel: String,
  val lessonNumber: Int,
  val shift: Int,
  val timeRange: String,
  val className: String,
  val subject: String,
  val room: String,
  val openAtMillis: Long,
  val closeAtMillis: Long,
  val windowStatus: QmzhWindowStatus,
  val existingSubmission: QmzhSubmission? = null,
) {
  val canUploadNow: Boolean
    get() = windowStatus == QmzhWindowStatus.OPEN
}

object QmzhScheduleWindowHelper {
  const val OPEN_HOUR_PREVIOUS_DAY = 19
  const val OPEN_MINUTE_PREVIOUS_DAY = 0
  const val CLOSE_MINUTES_BEFORE_START = 5

  /**
   * Computes [openAtMillis, closeAtMillis] for a lesson on [dateIso] starting at [startTotalMinutes]:
   *  - Opens the previous day at 19:00 local time.
   *  - Closes 5 minutes before the lesson start time on [dateIso].
   */
  fun computeWindowBoundsMillis(
    dateIso: String,
    startTotalMinutes: Int,
    baseCalendar: Calendar = Calendar.getInstance(),
  ): Pair<Long, Long>? {
    val parts = PersonalScheduleHelper.parseIsoParts(dateIso) ?: return null
    val openCal =
      (baseCalendar.clone() as Calendar).apply {
        set(Calendar.YEAR, parts.first)
        set(Calendar.MONTH, parts.second - 1)
        set(Calendar.DAY_OF_MONTH, parts.third)
        add(Calendar.DAY_OF_YEAR, -1)
        set(Calendar.HOUR_OF_DAY, OPEN_HOUR_PREVIOUS_DAY)
        set(Calendar.MINUTE, OPEN_MINUTE_PREVIOUS_DAY)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
      }
    val closeHour = (startTotalMinutes / 60).coerceIn(0, 23)
    val closeMin = (startTotalMinutes % 60).coerceIn(0, 59)
    val closeCal =
      (baseCalendar.clone() as Calendar).apply {
        set(Calendar.YEAR, parts.first)
        set(Calendar.MONTH, parts.second - 1)
        set(Calendar.DAY_OF_MONTH, parts.third)
        set(Calendar.HOUR_OF_DAY, closeHour)
        set(Calendar.MINUTE, closeMin)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        add(Calendar.MINUTE, -CLOSE_MINUTES_BEFORE_START)
      }
    return openCal.timeInMillis to closeCal.timeInMillis
  }

  fun evaluateWindowStatus(
    nowMillis: Long,
    openAtMillis: Long,
    closeAtMillis: Long,
    existingSubmission: QmzhSubmission?,
  ): QmzhWindowStatus {
    val isInWindow = nowMillis in openAtMillis until closeAtMillis
    if (existingSubmission != null) {
      if (existingSubmission.reviewStatus == QmzhReviewStatus.NEEDS_REVISION && isInWindow) {
        return QmzhWindowStatus.OPEN
      }
      return QmzhWindowStatus.SUBMITTED
    }
    return when {
      nowMillis < openAtMillis -> QmzhWindowStatus.UPCOMING
      nowMillis >= closeAtMillis -> QmzhWindowStatus.CLOSED
      else -> QmzhWindowStatus.OPEN
    }
  }

  fun buildUpcomingSlots(
    teacher: TeacherSchedule?,
    userId: String,
    userTempLessons: List<PersonalTempLesson>,
    userSwaps: List<PersonalLessonSwapOverride>,
    allShortTermPlans: List<ShortTermPlanItem>,
    firstShiftPeriods: List<BellPeriod>,
    secondShiftPeriods: List<BellPeriod>,
    submissions: List<QmzhSubmission>,
    nowCalendar: Calendar = Calendar.getInstance(),
  ): List<QmzhScheduleSlot> {
    if (teacher == null && userTempLessons.none { it.userId == userId }) {
      return emptyList()
    }
    val nowMillis = nowCalendar.timeInMillis
    val ownSubmissions =
      if (userId.isBlank()) emptyList()
      else submissions.filter { it.userId == userId && !it.trashed }

    val result = mutableListOf<QmzhScheduleSlot>()
    for (dayOffset in listOf(0, 1)) {
      val summary =
        PersonalScheduleHelper.buildDailyLessonsWithTopicsAndStatus(
          teacher = teacher,
          userTempLessons = userTempLessons,
          userSwaps = userSwaps,
          allShortTermPlans = allShortTermPlans,
          userId = userId,
          firstShiftPeriods = firstShiftPeriods,
          secondShiftPeriods = secondShiftPeriods,
          dayOffset = dayOffset,
          nowCalendar = nowCalendar,
        )
      if (summary.isWeekend || summary.entries.isEmpty()) continue
      val dayLabel = if (dayOffset == 0) "Бүгін" else "Ертең"

      summary.entries.forEachIndexed { entryIdx, entry ->
        val lesson = entry.item.lesson
        val startMin = entry.startTotalMinutes ?: return@forEachIndexed
        val bounds =
          computeWindowBoundsMillis(
            dateIso = summary.targetDateIso,
            startTotalMinutes = startMin,
            baseCalendar = nowCalendar,
          ) ?: return@forEachIndexed

        val matchedSub = findMatchingSubmission(ownSubmissions, summary.targetDateIso, lesson.className, lesson.subject)
        val status = evaluateWindowStatus(nowMillis, bounds.first, bounds.second, matchedSub)

        result +=
          QmzhScheduleSlot(
            slotKey = "${summary.targetDateIso}_${lesson.shift}_${lesson.lessonNumber}_${lesson.className}_${entryIdx}",
            dateIso = summary.targetDateIso,
            dayOffset = dayOffset,
            dayLabel = dayLabel,
            lessonNumber = lesson.lessonNumber,
            shift = lesson.shift,
            timeRange = lesson.timeRange,
            className = lesson.className,
            subject = lesson.subject,
            room = lesson.room.orEmpty(),
            openAtMillis = bounds.first,
            closeAtMillis = bounds.second,
            windowStatus = status,
            existingSubmission = matchedSub,
          )
      }
    }
    return result
  }

  private fun findMatchingSubmission(
    ownSubmissions: List<QmzhSubmission>,
    dateIso: String,
    className: String,
    subject: String,
  ): QmzhSubmission? {
    val targetClass = PersonalScheduleHelper.compactClassToken(className)
    val targetSubject = subject.trim().lowercase(Locale.ROOT)
    return ownSubmissions
      .filter { it.dateIso == dateIso }
      .sortedByDescending { it.updatedAtMillis }
      .firstOrNull { sub ->
        val subClass = PersonalScheduleHelper.compactClassToken(sub.className)
        val subSubject = sub.subject.trim().lowercase(Locale.ROOT)
        val classMatches = targetClass.isBlank() || subClass.isBlank() || subClass == targetClass
        val subjectMatches =
          targetSubject.isBlank() ||
            subSubject.isBlank() ||
            subSubject.contains(targetSubject) ||
            targetSubject.contains(subSubject)
        classMatches && subjectMatches
      }
  }

  fun formatWindowHint(slot: QmzhScheduleSlot): String {
    val openCal = Calendar.getInstance().apply { timeInMillis = slot.openAtMillis }
    val closeCal = Calendar.getInstance().apply { timeInMillis = slot.closeAtMillis }
    val openTime = "%02d:%02d".format(Locale.US, openCal.get(Calendar.HOUR_OF_DAY), openCal.get(Calendar.MINUTE))
    val closeTime = "%02d:%02d".format(Locale.US, closeCal.get(Calendar.HOUR_OF_DAY), closeCal.get(Calendar.MINUTE))
    return when (slot.windowStatus) {
      QmzhWindowStatus.OPEN -> {
        if (slot.existingSubmission?.reviewStatus == QmzhReviewStatus.NEEDS_REVISION) {
          "Түзетуге қайта жүктеу ашық ($closeTime-ке дейін)"
        } else {
          "$closeTime-ке дейін ашық (сабаққа 5 мин қалғанша)"
        }
      }
      QmzhWindowStatus.UPCOMING -> "Бүгін $openTime-де ашылады"
      QmzhWindowStatus.CLOSED -> "Уақыты өтті ($closeTime-те жабылды)"
      QmzhWindowStatus.SUBMITTED -> {
        when (slot.existingSubmission?.reviewStatus) {
          QmzhReviewStatus.APPROVED -> "Тексерілді ✓ (Қабылданды)"
          QmzhReviewStatus.NEEDS_REVISION -> "Ескерту бар (мерзімі аяқталды)"
          else -> "Тапсырылды — тексеруде"
        }
      }
    }
  }
}
