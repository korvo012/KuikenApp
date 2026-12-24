package com.example.data

import androidx.compose.runtime.Immutable
import com.example.model.AppLanguage
import com.example.model.BellPeriod
import com.example.model.PersonalLessonSwapOverride
import com.example.model.PersonalTempLesson
import com.example.model.ShortTermPlanItem
import com.example.model.TeacherLessonItem
import com.example.model.TeacherSchedule
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

@Immutable
data class MergedPersonalLesson(
  val key: String,
  val lesson: TeacherLessonItem,
  val dayIndex: Int,
  val isTemporary: Boolean,
  val isPersonallyMoved: Boolean,
  val hasConflict: Boolean,
  val conflictWithLabel: String? = null,
  val tempSource: PersonalTempLesson? = null,
  val originalDayIndex: Int = dayIndex,
  val originalLessonNumber: Int = lesson.lessonNumber,
  val originalShift: Int = lesson.shift,
)

@Immutable
data class MergedPersonalSchedule(
  val days: List<List<MergedPersonalLesson>>,
  val conflictCount: Int,
  val activeTempCount: Int,
  val hasPersonalMoves: Boolean,
)

@Immutable
data class KtzhClassGroup(
  val groupKey: String,
  val className: String,
  val subject: String,
  val chapterTitle: String,
  val pdfFiles: List<Pair<String, String>>,
  val rows: List<ShortTermPlanItem>,
  val customTitle: String = "",
)

@Immutable
data class KtzhDailySummaryItem(
  val groupKey: String,
  val className: String,
  val subject: String,
  val todayLessons: List<ShortTermPlanItem>,
  val nextLesson: ShortTermPlanItem?,
  val customTitle: String = "",
)

enum class DailyLessonRunStatus {
  PAST,
  ACTIVE,
  UPCOMING,
}

@Immutable
data class DailyWidgetLessonEntry(
  val item: MergedPersonalLesson,
  val matchedTopics: List<ShortTermPlanItem>,
  val runStatus: DailyLessonRunStatus,
  val startTotalMinutes: Int?,
  val endTotalMinutes: Int?,
  val minutesRemaining: Int,
  val minutesUntilStart: Int,
)

@Immutable
data class DailyWidgetScheduleSummary(
  val targetDateIso: String,
  val dayOffset: Int,
  val weekdayIndex: Int,
  val isWeekend: Boolean,
  val entries: List<DailyWidgetLessonEntry>,
  val activeEntry: DailyWidgetLessonEntry?,
  val nextEntry: DailyWidgetLessonEntry?,
  val finishedCount: Int,
  val remainingCount: Int,
  val unmatchedDayKtzhPlans: List<ShortTermPlanItem> = emptyList(),
)

object PersonalScheduleHelper {

  fun todayIso(calendar: Calendar = Calendar.getInstance()): String =
    formatCalendarIso(calendar)

  fun offsetDaysIso(offsetDays: Int, baseCalendar: Calendar = Calendar.getInstance()): String {
    val cal = (baseCalendar.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offsetDays) }
    return formatCalendarIso(cal)
  }

  fun formatCalendarIso(cal: Calendar): String =
    "%04d-%02d-%02d".format(
      Locale.US,
      cal.get(Calendar.YEAR),
      cal.get(Calendar.MONTH) + 1,
      cal.get(Calendar.DAY_OF_MONTH),
    )

  fun epochMillisToIso(millis: Long): String {
    val cal = Calendar.getInstance().apply { timeInMillis = millis }
    return formatCalendarIso(cal)
  }

  fun isoToEpochMillis(iso: String): Long? {
    val parts = parseIsoParts(iso) ?: return null
    val cal =
      Calendar.getInstance().apply {
        set(Calendar.YEAR, parts.first)
        set(Calendar.MONTH, parts.second - 1)
        set(Calendar.DAY_OF_MONTH, parts.third)
        set(Calendar.HOUR_OF_DAY, 12)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
      }
    return cal.timeInMillis
  }

  fun parseIsoParts(iso: String): Triple<Int, Int, Int>? {
    val clean = iso.trim()
    val parts = clean.split("-")
    if (parts.size != 3) return null
    val y = parts[0].toIntOrNull() ?: return null
    val m = parts[1].toIntOrNull() ?: return null
    val d = parts[2].toIntOrNull() ?: return null
    if (y !in 2000..2100 || m !in 1..12 || d !in 1..31) return null
    return Triple(y, m, d)
  }

  fun formatDisplayDate(iso: String): String {
    if (iso.isBlank()) return "—"
    val parts = parseIsoParts(iso) ?: return iso
    return "%02d.%02d.%04d".format(Locale.US, parts.third, parts.second, parts.first)
  }

  fun isDateInRange(dateIso: String, startDateIso: String, endDateIso: String): Boolean {
    val d = parseIsoParts(dateIso) ?: return false
    val s = parseIsoParts(startDateIso) ?: return false
    val e = parseIsoParts(endDateIso) ?: return false
    val dKey = d.first * 10000 + d.second * 100 + d.third
    val sKey = s.first * 10000 + s.second * 100 + s.third
    val eKey = e.first * 10000 + e.second * 100 + e.third
    val minKey = minOf(sKey, eKey)
    val maxKey = maxOf(sKey, eKey)
    return dKey in minKey..maxKey
  }

  fun isExpiredBefore(dateIso: String, endDateIso: String): Boolean {
    val d = parseIsoParts(dateIso) ?: return false
    val e = parseIsoParts(endDateIso) ?: return false
    val dKey = d.first * 10000 + d.second * 100 + d.third
    val eKey = e.first * 10000 + e.second * 100 + e.third
    return dKey > eKey
  }

  fun weekdayIndexForIso(iso: String): Int {
    val millis = isoToEpochMillis(iso) ?: return 0
    val cal = Calendar.getInstance().apply { timeInMillis = millis }
    return when (cal.get(Calendar.DAY_OF_WEEK)) {
      Calendar.MONDAY -> 0
      Calendar.TUESDAY -> 1
      Calendar.WEDNESDAY -> 2
      Calendar.THURSDAY -> 3
      Calendar.FRIDAY -> 4
      Calendar.SATURDAY -> 5
      else -> 6
    }
  }

  fun tempLessonKey(tempId: String): String = "temp_$tempId"

  fun resolvePeriodRange(
    shift: Int,
    lessonNumber: Int,
    firstShift: List<BellPeriod>,
    secondShift: List<BellPeriod>,
    fallback: String = "",
  ): String {
    val list = if (shift == 1) firstShift else secondShift
    return list.firstOrNull { it.lessonNumber == lessonNumber }?.formattedRange()
      ?: fallback.ifBlank { "%d-сабақ".format(lessonNumber) }
  }

  private fun parseTimeIntervalMinutes(range: String): Pair<Int, Int>? {
    val parts = range.split("–", "-", "—")
    if (parts.size < 2) return null
    val sHm = parts[0].trim().split(":", ".")
    val eHm = parts[1].trim().split(":", ".")
    val sH = sHm.getOrNull(0)?.toIntOrNull() ?: return null
    val sM = sHm.getOrNull(1)?.toIntOrNull() ?: return null
    val eH = eHm.getOrNull(0)?.toIntOrNull() ?: return null
    val eM = eHm.getOrNull(1)?.toIntOrNull() ?: return null
    val startMin = sH * 60 + sM
    val endMin = eH * 60 + eM
    return if (endMin > startMin) startMin to endMin else null
  }

  private fun lessonsCollide(a: MergedPersonalLesson, b: MergedPersonalLesson): Boolean {
    if (a.dayIndex != b.dayIndex) return false
    if (a.lesson.shift == b.lesson.shift && a.lesson.lessonNumber == b.lesson.lessonNumber) {
      return true
    }
    val intA = parseTimeIntervalMinutes(a.lesson.timeRange) ?: return false
    val intB = parseTimeIntervalMinutes(b.lesson.timeRange) ?: return false
    return intA.first < intB.second && intB.first < intA.second
  }

  /**
   * Builds a strictly personal merged weekly schedule for a user/teacher by combining:
   * - base regular teacher lessons (untouched globally),
   * - active temporary substitution lessons within [referenceDateIso], and
   * - personal move/swap overrides for this userId only.
   *
   * Never mutates [teacher] or any shared ClassSchedule.
   */
  fun buildMergedPersonalSchedule(
    teacher: TeacherSchedule?,
    userTempLessons: List<PersonalTempLesson>,
    userSwaps: List<PersonalLessonSwapOverride>,
    firstShiftPeriods: List<BellPeriod>,
    secondShiftPeriods: List<BellPeriod>,
    referenceDateIso: String = todayIso(),
  ): MergedPersonalSchedule {
    val swapByKey = userSwaps.associateBy { it.targetKey }
    val buckets = Array(5) { mutableListOf<MergedPersonalLesson>() }

    // 1. Add teacher's regular lessons with any personal move/swap applied
    teacher?.days?.forEachIndexed { origDay, dayLessons ->
      if (origDay !in 0..4) return@forEachIndexed
      dayLessons.forEach { regLesson ->
        val key = regLesson.id
        val override = swapByKey[key]
        val effDay = (override?.targetDayIndex ?: origDay).coerceIn(0, 4)
        val effNum = override?.targetLessonNumber ?: regLesson.lessonNumber
        val effShift = override?.targetShift ?: regLesson.shift
        val effTime =
          if (override != null) {
            resolvePeriodRange(
              shift = effShift,
              lessonNumber = effNum,
              firstShift = firstShiftPeriods,
              secondShift = secondShiftPeriods,
              fallback = regLesson.timeRange,
            )
          } else {
            regLesson.timeRange
          }
        val isMoved =
          override != null &&
            (effDay != origDay || effNum != regLesson.lessonNumber || effShift != regLesson.shift)
        buckets[effDay].add(
          MergedPersonalLesson(
            key = key,
            lesson =
              regLesson.copy(
                lessonNumber = effNum,
                shift = effShift,
                timeRange = effTime,
              ),
            dayIndex = effDay,
            isTemporary = false,
            isPersonallyMoved = isMoved,
            hasConflict = false,
            originalDayIndex = origDay,
            originalLessonNumber = regLesson.lessonNumber,
            originalShift = regLesson.shift,
          )
        )
      }
    }

    // 2. Overlay active temporary substitution lessons for referenceDateIso (exclude expired)
    val activeTemps =
      userTempLessons.filter {
        !isExpiredBefore(referenceDateIso, it.endDateIso) &&
          isDateInRange(referenceDateIso, it.startDateIso, it.endDateIso)
      }
    activeTemps.forEach { temp ->
      val key = tempLessonKey(temp.id)
      val origDay = temp.dayIndex.coerceIn(0, 4)
      val override = swapByKey[key]
      val effDay = (override?.targetDayIndex ?: origDay).coerceIn(0, 4)
      val effNum = override?.targetLessonNumber ?: temp.lessonNumber
      val effShift = override?.targetShift ?: temp.shift
      val effTime =
        resolvePeriodRange(
          shift = effShift,
          lessonNumber = effNum,
          firstShift = firstShiftPeriods,
          secondShift = secondShiftPeriods,
          fallback = temp.timeRange,
        )
      val isMoved =
        override != null &&
          (effDay != origDay || effNum != temp.lessonNumber || effShift != temp.shift)
      buckets[effDay].add(
        MergedPersonalLesson(
          key = key,
          lesson =
            TeacherLessonItem(
              id = key,
              lessonNumber = effNum,
              timeRange = effTime,
              shift = effShift,
              className = temp.className,
              subject = temp.subject,
              room = temp.room.takeIf { it.isNotBlank() },
            ),
          dayIndex = effDay,
          isTemporary = true,
          isPersonallyMoved = isMoved,
          hasConflict = false,
          tempSource = temp,
          originalDayIndex = origDay,
          originalLessonNumber = temp.lessonNumber,
          originalShift = temp.shift,
        )
      )
    }

    // 3. Detect collisions per weekday and sort cleanly
    var totalConflictItems = 0
    val resolvedDays =
      buckets.map { dayList ->
        val sorted =
          dayList.sortedWith(
            compareBy<MergedPersonalLesson> { it.lesson.shift }
              .thenBy { it.lesson.lessonNumber }
              .thenBy { if (it.isTemporary) 1 else 0 }
          )
        sorted.mapIndexed { idx, item ->
          val partner = sorted.firstOrNull { other -> other !== item && lessonsCollide(item, other) }
          if (partner != null) {
            totalConflictItems++
            item.copy(
              hasConflict = true,
              conflictWithLabel = "${partner.lesson.className} • ${partner.lesson.subject}",
            )
          } else {
            item
          }
        }
      }

    return MergedPersonalSchedule(
      days = resolvedDays,
      conflictCount = totalConflictItems,
      activeTempCount = activeTemps.size,
      hasPersonalMoves = resolvedDays.flatten().any { it.isPersonallyMoved },
    )
  }

  /**
   * Computes updated [PersonalLessonSwapOverride] list after moving [sourceItem] to
   * ([targetDayIndex], [targetLessonNumber], [targetShift]), and if [occupyingItem] exists at that
   * slot, swaps them cleanly in the user's personal overrides without touching general schedules.
   */
  fun applyMoveOrSwap(
    userId: String,
    currentSwaps: List<PersonalLessonSwapOverride>,
    sourceItem: MergedPersonalLesson,
    targetDayIndex: Int,
    targetLessonNumber: Int,
    targetShift: Int,
    occupyingItem: MergedPersonalLesson? = null,
  ): List<PersonalLessonSwapOverride> {
    val cleanDay = targetDayIndex.coerceIn(0, 4)
    val cleanNum = targetLessonNumber.coerceIn(1, 10)
    val cleanShift = if (targetShift == 2) 2 else 1

    val mutable =
      currentSwaps.filterNot {
        it.userId == userId &&
          (it.targetKey == sourceItem.key || (occupyingItem != null && it.targetKey == occupyingItem.key))
      }.toMutableList()

    if (
      cleanDay != sourceItem.originalDayIndex ||
        cleanNum != sourceItem.originalLessonNumber ||
        cleanShift != sourceItem.originalShift
    ) {
      mutable.add(
        PersonalLessonSwapOverride(
          id = "swap_${sourceItem.key}",
          userId = userId,
          targetKey = sourceItem.key,
          targetDayIndex = cleanDay,
          targetLessonNumber = cleanNum,
          targetShift = cleanShift,
        )
      )
    }

    if (occupyingItem != null && occupyingItem.key != sourceItem.key) {
      val destDay = sourceItem.dayIndex.coerceIn(0, 4)
      val destNum = sourceItem.lesson.lessonNumber
      val destShift = sourceItem.lesson.shift
      if (
        destDay != occupyingItem.originalDayIndex ||
          destNum != occupyingItem.originalLessonNumber ||
          destShift != occupyingItem.originalShift
      ) {
        mutable.add(
          PersonalLessonSwapOverride(
            id = "swap_${occupyingItem.key}",
            userId = userId,
            targetKey = occupyingItem.key,
            targetDayIndex = destDay,
            targetLessonNumber = destNum,
            targetShift = destShift,
          )
        )
      }
    }

    return mutable
  }

  fun filterTodayKmzhPlans(
    allPlans: List<ShortTermPlanItem>,
    userId: String,
    dateIso: String = todayIso(),
  ): List<ShortTermPlanItem> {
    if (userId.isBlank()) return emptyList()
    return allPlans
      .filter { it.userId == userId && it.dateIso == dateIso }
      .sortedByDescending { it.updatedAtMillis }
  }

  fun filterUpcomingKmzhPlans(
    allPlans: List<ShortTermPlanItem>,
    userId: String,
    fromDateIso: String = todayIso(),
  ): List<ShortTermPlanItem> {
    if (userId.isBlank()) return emptyList()
    val fromParts = parseIsoParts(fromDateIso) ?: return emptyList()
    val fromKey = fromParts.first * 10000 + fromParts.second * 100 + fromParts.third
    return allPlans
      .filter { item ->
        if (item.userId != userId) return@filter false
        val p = parseIsoParts(item.dateIso) ?: return@filter false
        (p.first * 10000 + p.second * 100 + p.third) >= fromKey
      }
      .sortedWith(compareBy<ShortTermPlanItem> { it.dateIso }.thenByDescending { it.updatedAtMillis })
  }

  fun pruneExpiredTempLessons(
    list: List<PersonalTempLesson>,
    todayIso: String = todayIso(),
  ): Pair<List<PersonalTempLesson>, Set<String>> {
    val kept = mutableListOf<PersonalTempLesson>()
    val expiredIds = mutableSetOf<String>()
    list.forEach { item ->
      if (isExpiredBefore(todayIso, item.endDateIso)) {
        expiredIds.add(item.id)
      } else {
        kept.add(item)
      }
    }
    return kept to expiredIds
  }

  fun buildTempLessonsFromTeacherClass(
    userId: String,
    teacher: TeacherSchedule,
    className: String,
    startDateIso: String,
    endDateIso: String,
    firstShiftPeriods: List<BellPeriod>,
    secondShiftPeriods: List<BellPeriod>,
    idPrefix: String = "tmp_${System.currentTimeMillis()}",
  ): List<PersonalTempLesson> {
    val targetClass = className.trim()
    if (userId.isBlank() || targetClass.isEmpty()) return emptyList()
    return buildList {
      teacher.days.take(5).forEachIndexed { dayIdx, dayLessons ->
        dayLessons.forEachIndexed { idx, lesson ->
          if (lesson.className.trim().equals(targetClass, ignoreCase = true)) {
            val resolvedRange =
              resolvePeriodRange(
                shift = lesson.shift,
                lessonNumber = lesson.lessonNumber,
                firstShift = firstShiftPeriods,
                secondShift = secondShiftPeriods,
                fallback = lesson.timeRange,
              )
            add(
              PersonalTempLesson(
                id = "${idPrefix}_${dayIdx}_${idx}_${lesson.lessonNumber}",
                userId = userId,
                startDateIso = startDateIso,
                endDateIso = endDateIso,
                dayIndex = dayIdx,
                lessonNumber = lesson.lessonNumber,
                shift = lesson.shift,
                timeRange = resolvedRange,
                subject = lesson.subject,
                className = lesson.className.trim(),
                room = lesson.room.orEmpty(),
              )
            )
          }
        }
      }
    }
  }

  private val YEAR_FOUR_DIGIT_REGEX = Regex("\\b(20\\d{2})\\b")
  private val ISO_IN_TEXT_REGEX = Regex("\\b(20\\d{2})-(\\d{1,2})-(\\d{1,2})\\b")
  private val DAY_RANGE_SAME_MONTH_REGEX =
    Regex("^\\s*(\\d{1,2})\\s*[-–—]\\s*\\d{1,2}\\s*[./]\\s*(\\d{1,2})(?:\\s*[./]\\s*(\\d{2,4}))?")
  private val DM_RANGE_NO_YEAR_REGEX =
    Regex("^\\s*(\\d{1,2})\\s*[./]\\s*(\\d{1,2})\\s*[-–—]\\s*\\d{1,2}\\s*[./]\\s*\\d{1,2}(?:\\s*[./]\\s*(\\d{2,4}))?")
  private val DMY_NUMERIC_REGEX =
    Regex("\\b(\\d{1,2})\\s*([./-])\\s*(\\d{1,2})\\s*\\2\\s*(\\d{2,4})\\b")
  private val DM_NO_YEAR_REGEX =
    Regex("\\b(\\d{1,2})\\s*[./]\\s*(\\d{1,2})(?!\\s*[./\\-]\\s*\\d)")
  private val TEXT_MONTH_DATE_REGEX =
    Regex(
      "(?i)(?:^|[\\s,(])(\\d{1,2})(?:\\s*[-–—]\\s*\\d{1,2})?[\\s.]+([а-яәіңғүұқөһёa-z]{3,})(?:[\\s.,]+(\\d{2,4}))?"
    )
  private val TRAILING_ROW_INDEX_REGEX = Regex("_(\\d{1,6})$")
  private val CLASS_GRADE_LETTER_REGEX =
    Regex(
      "^(\\d{1,2})\\s*[-«\"'(\\[]?\\s*([А-ЯӘІҢҒҮҰҚӨҺЁA-Z])\\s*[»\"')\\]]?(?:\\s*[-–]?\\s*(?:сынып|сыныбы|класс|кл\\.?|сын\\.?))?$",
      RegexOption.IGNORE_CASE,
    )
  private val CLASS_GRADE_ONLY_REGEX =
    Regex("^(\\d{1,2})(?:\\s*[-–]?\\s*(?:сынып|сыныбы|класс|кл\\.?|сын\\.?))?$", RegexOption.IGNORE_CASE)
  private val CLASS_LEADING_NUMBER_REGEX = Regex("(\\d{1,2})")

  fun inferAcademicYearPair(
    academicYearHint: String,
    referenceIso: String = todayIso(),
  ): Pair<Int, Int> {
    val years =
      YEAR_FOUR_DIGIT_REGEX.findAll(academicYearHint)
        .mapNotNull { it.groupValues[1].toIntOrNull() }
        .filter { it in 2000..2100 }
        .toList()
    if (years.size >= 2 && years[1] >= years[0]) {
      return years[0] to years[1]
    }
    if (years.size == 1) {
      return years[0] to years[0]
    }
    val refParts = parseIsoParts(referenceIso)
    if (refParts != null) {
      val (refY, refM, _) = refParts
      return if (refM >= 9) refY to (refY + 1) else (refY - 1) to refY
    }
    val curY = Calendar.getInstance().get(Calendar.YEAR)
    return curY to curY
  }

  private fun resolveAcademicYearForMonth(
    month: Int,
    academicYearHint: String,
    referenceIso: String,
  ): Int {
    val (yStart, yEnd) = inferAcademicYearPair(academicYearHint, referenceIso)
    return if (month >= 9) yStart else yEnd
  }

  private fun resolveTwoOrFourDigitYear(rawYear: Int): Int? =
    when (rawYear) {
      in 2000..2100 -> rawYear
      in 0..99 -> 2000 + rawYear
      else -> null
    }

  private fun monthNumberFromText(token: String): Int? {
    val low = token.trim().lowercase(Locale.ROOT)
    return when {
      low.startsWith("қаң") || low.startsWith("янв") -> 1
      low.startsWith("ақп") || low.startsWith("фев") -> 2
      low.startsWith("нау") || low.startsWith("мар") -> 3
      low.startsWith("сәу") || low.startsWith("апр") -> 4
      low.startsWith("мам") || low == "май" || low == "мая" || low.startsWith("мае") -> 5
      low.startsWith("мау") || low.startsWith("июн") -> 6
      low.startsWith("шіл") || low.startsWith("июл") -> 7
      low.startsWith("там") || low.startsWith("авг") -> 8
      low.startsWith("қыр") || low.startsWith("сен") -> 9
      low.startsWith("қаз") || low.startsWith("окт") -> 10
      low.startsWith("қар") || low.startsWith("ноя") -> 11
      low.startsWith("жел") || low.startsWith("дек") -> 12
      else -> null
    }
  }

  private fun formatValidatedIso(year: Int, month: Int, day: Int): String? {
    if (year !in 2000..2100 || month !in 1..12 || day !in 1..31) return null
    val maxDay =
      when (month) {
        2 -> if (year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)) 29 else 28
        4, 6, 9, 11 -> 30
        else -> 31
      }
    if (day > maxDay) return null
    return "%04d-%02d-%02d".format(Locale.US, year, month, day)
  }

  fun parseTableDateIsoOrNull(
    raw: String,
    academicYearHint: String = "",
    referenceIso: String = todayIso(),
  ): String? {
    val clean =
      raw
        .trim()
        .replace('\u00A0', ' ')
        .replace(Regex("(?i)\\s*(жыл|ж\\.|год|г\\.)"), "")
        .trim()
    if (clean.isEmpty() || clean in setOf("-", "—", "–", "жоқ", "нет", "n/a")) return null

    parseIsoParts(clean)?.let { (y, m, d) ->
      formatValidatedIso(y, m, d)?.let { return it }
    }

    ISO_IN_TEXT_REGEX.find(clean)?.let { match ->
      val y = match.groupValues[1].toIntOrNull()
      val m = match.groupValues[2].toIntOrNull()
      val d = match.groupValues[3].toIntOrNull()
      if (y != null && m != null && d != null) {
        formatValidatedIso(y, m, d)?.let { return it }
      }
    }

    DAY_RANGE_SAME_MONTH_REGEX.find(clean)?.let { match ->
      val d = match.groupValues[1].toIntOrNull()
      val m = match.groupValues[2].toIntOrNull()
      val yRaw = match.groupValues[3].toIntOrNull()
      if (d != null && m != null && m in 1..12) {
        val y =
          if (yRaw != null) resolveTwoOrFourDigitYear(yRaw)
          else resolveAcademicYearForMonth(m, academicYearHint, referenceIso)
        if (y != null) {
          formatValidatedIso(y, m, d)?.let { return it }
        }
      }
    }

    DM_RANGE_NO_YEAR_REGEX.find(clean)?.let { match ->
      val d = match.groupValues[1].toIntOrNull()
      val m = match.groupValues[2].toIntOrNull()
      val yRaw = match.groupValues[3].toIntOrNull()
      if (d != null && m != null && m in 1..12) {
        val y =
          if (yRaw != null) resolveTwoOrFourDigitYear(yRaw)
          else resolveAcademicYearForMonth(m, academicYearHint, referenceIso)
        if (y != null) {
          formatValidatedIso(y, m, d)?.let { return it }
        }
      }
    }

    DMY_NUMERIC_REGEX.find(clean)?.let { match ->
      val d = match.groupValues[1].toIntOrNull()
      val m = match.groupValues[3].toIntOrNull()
      val yRaw = match.groupValues[4].toIntOrNull()
      if (d != null && m != null && yRaw != null) {
        val y = resolveTwoOrFourDigitYear(yRaw)
        if (y != null) {
          formatValidatedIso(y, m, d)?.let { return it }
        }
      }
    }

    DM_NO_YEAR_REGEX.find(clean)?.let { match ->
      val d = match.groupValues[1].toIntOrNull()
      val m = match.groupValues[2].toIntOrNull()
      if (d != null && m != null && m in 1..12) {
        val y = resolveAcademicYearForMonth(m, academicYearHint, referenceIso)
        formatValidatedIso(y, m, d)?.let { return it }
      }
    }

    TEXT_MONTH_DATE_REGEX.find(clean)?.let { match ->
      val d = match.groupValues[1].toIntOrNull()
      val m = monthNumberFromText(match.groupValues[2])
      val yRaw = match.groupValues[3].toIntOrNull()
      if (d != null && m != null) {
        val y =
          if (yRaw != null) resolveTwoOrFourDigitYear(yRaw)
          else resolveAcademicYearForMonth(m, academicYearHint, referenceIso)
        if (y != null) {
          formatValidatedIso(y, m, d)?.let { return it }
        }
      }
    }

    return null
  }

  fun normalizeDateIsoOrFallback(
    raw: String,
    fallbackIso: String = todayIso(),
  ): String = parseTableDateIsoOrNull(raw, academicYearHint = "", referenceIso = fallbackIso) ?: fallbackIso

  fun normalizeTableDateIso(
    raw: String,
    academicYearHint: String = "",
    referenceIso: String = todayIso(),
  ): String = parseTableDateIsoOrNull(raw, academicYearHint = academicYearHint, referenceIso = referenceIso).orEmpty()

  fun extractPlanRowOrder(plan: ShortTermPlanItem): Int {
    val match = TRAILING_ROW_INDEX_REGEX.find(plan.id) ?: return Int.MAX_VALUE
    return match.groupValues[1].toIntOrNull() ?: Int.MAX_VALUE
  }

  fun normalizeClassNameLabel(raw: String): String {
    val clean = raw.trim().replace(Regex("\\s+"), " ")
    if (clean.isEmpty()) return ""
    CLASS_GRADE_LETTER_REGEX.matchEntire(clean)?.let { m ->
      val grade = m.groupValues[1]
      val letter = m.groupValues[2].uppercase(Locale.ROOT)
      return "$grade «$letter»"
    }
    CLASS_GRADE_ONLY_REGEX.matchEntire(clean)?.let { m ->
      return "${m.groupValues[1]}-сынып"
    }
    return clean
  }

  private fun extractClassSortGrade(className: String): Int =
    CLASS_LEADING_NUMBER_REGEX.find(className)?.groupValues?.get(1)?.toIntOrNull() ?: Int.MAX_VALUE

  private val SUBJECT_PREFIX_REGEX = Regex("(?iu)^(?:пән[іи]?|предмет)\\s*[:\\-–—]\\s*")
  private val SUBJECT_SUFFIX_REGEX = Regex("(?iu)\\s+(?:пәнінен|пәні|пән|бойынша)$")

  fun cleanKtzhSubjectLabel(raw: String): String {
    var clean = raw.trim().replace(Regex("\\s+"), " ")
    if (clean.isBlank()) return ""
    clean =
      clean
        .replace(SUBJECT_PREFIX_REGEX, "")
        .replace(SUBJECT_SUFFIX_REGEX, "")
        .trim()
        .trim(',', '.', ':', ';', '-', '«', '»', '"', '\'')
        .trim()
    return clean
  }

  fun formatKtzhClassLabelForTile(className: String): String {
    val norm = normalizeClassNameLabel(className)
    if (norm.isBlank()) return ""
    return norm.replace(Regex("^(\\d{1,2})-сынып$"), "$1 сынып")
  }

  fun formatKtzhClassSubjectTitle(
    className: String,
    subject: String,
    unspecifiedClassLabel: String = "",
  ): String {
    val cleanClass = formatKtzhClassLabelForTile(className).ifBlank { unspecifiedClassLabel.trim() }
    val cleanSubject = cleanKtzhSubjectLabel(subject)
    return listOf(cleanClass, cleanSubject).filter { it.isNotBlank() }.joinToString(" ")
  }

  fun formatKtzhDisplayTitle(
    className: String,
    subject: String,
    customTitle: String,
    unspecifiedClassLabel: String = "",
  ): String {
    val cleanCustom = customTitle.trim()
    if (cleanCustom.isNotBlank()) return cleanCustom
    return formatKtzhClassSubjectTitle(
      className = className,
      subject = subject,
      unspecifiedClassLabel = unspecifiedClassLabel,
    )
  }

  fun computeKtzhGroupKey(
    className: String,
    subject: String,
    customTitle: String,
    fallbackId: String = "",
  ): String {
    val normClass = normalizeClassNameLabel(className)
    val normKeySubject = cleanKtzhSubjectLabel(subject).ifBlank { subject.trim() }
    val normCustom = customTitle.trim().lowercase(Locale.ROOT)
    return if (normClass.isBlank() && normKeySubject.isBlank() && normCustom.isBlank()) {
      "file:$fallbackId"
    } else {
      "cls:${normClass.lowercase(Locale.ROOT)}|subj:${normKeySubject.lowercase(Locale.ROOT)}|title:$normCustom"
    }
  }

  fun updateKtzhGroupMetadata(
    allPlans: List<ShortTermPlanItem>,
    userId: String,
    targetIds: Set<String>,
    newCustomTitle: String,
    newClassName: String,
    newSubject: String? = null,
    nowMillis: Long = System.currentTimeMillis(),
  ): List<ShortTermPlanItem> {
    if (userId.isBlank() || targetIds.isEmpty()) return allPlans
    val cleanTitle = newCustomTitle.trim()
    val normalizedClass = normalizeClassNameLabel(newClassName)
    val cleanSubjectOverride = newSubject?.let { cleanKtzhSubjectLabel(it).ifBlank { it.trim() } }
    return allPlans.map { item ->
      if (item.userId == userId && item.id in targetIds) {
        item.copy(
          customTitle = cleanTitle,
          className = normalizedClass,
          subject =
            if (cleanSubjectOverride != null && cleanSubjectOverride.isNotBlank()) cleanSubjectOverride
            else item.subject,
          updatedAtMillis = nowMillis,
        )
      } else {
        item
      }
    }
  }

  fun groupKtzhByClassAndSubject(
    allPlans: List<ShortTermPlanItem>,
    userId: String,
  ): List<KtzhClassGroup> {
    if (userId.isBlank()) return emptyList()
    val owned = allPlans.filter { it.userId == userId }
    if (owned.isEmpty()) return emptyList()

    return owned
      .groupBy { item ->
        computeKtzhGroupKey(
          className = item.className,
          subject = item.subject,
          customTitle = item.customTitle,
          fallbackId = item.pdfInternalPath.ifBlank { item.id },
        )
      }
      .entries
      .map { (key, rows) ->
        val sortedRows =
          rows.sortedWith(
            compareBy<ShortTermPlanItem> { extractPlanRowOrder(it) }
              .thenBy { it.dateIso.ifBlank { "9999-99-99" } }
              .thenBy { it.id }
          )
        val displayClass =
          sortedRows
            .firstNotNullOfOrNull { normalizeClassNameLabel(it.className).takeIf { c -> c.isNotBlank() } }
            .orEmpty()
        val displaySubject =
          sortedRows
            .firstNotNullOfOrNull {
              cleanKtzhSubjectLabel(it.subject).ifBlank { it.subject.trim() }.takeIf { s -> s.isNotBlank() }
            }
            .orEmpty()
        val displayCustomTitle =
          sortedRows
            .firstNotNullOfOrNull { it.customTitle.trim().takeIf { t -> t.isNotBlank() } }
            .orEmpty()
        val firstChapter =
          sortedRows.firstNotNullOfOrNull { it.chapter.trim().takeIf { c -> c.isNotBlank() } }.orEmpty()
        val pdfFiles =
          sortedRows
            .filter { it.pdfInternalPath.isNotBlank() }
            .map { it.pdfInternalPath to it.pdfFileName.ifBlank { "КТЖ.pdf" } }
            .distinctBy { it.first }
        KtzhClassGroup(
          groupKey = key,
          className = displayClass,
          subject = displaySubject,
          chapterTitle = firstChapter,
          pdfFiles = pdfFiles,
          rows = sortedRows,
          customTitle = displayCustomTitle,
        )
      }
      .sortedWith(
        compareBy<KtzhClassGroup> { extractClassSortGrade(it.className) }
          .thenBy { it.className.lowercase(Locale.ROOT) }
          .thenBy { it.customTitle.ifBlank { it.subject }.lowercase(Locale.ROOT) }
      )
  }

  fun buildDailySummaryByClass(
    groups: List<KtzhClassGroup>,
    targetDateIso: String = todayIso(),
  ): List<KtzhDailySummaryItem> =
    groups.map { group ->
      val onDate = group.rows.filter { it.dateIso == targetDateIso }
      val next =
        if (onDate.isNotEmpty()) {
          null
        } else {
          group.rows.firstOrNull { it.dateIso.isNotBlank() && it.dateIso > targetDateIso }
            ?: group.rows.lastOrNull { it.dateIso.isNotBlank() }
            ?: group.rows.firstOrNull()
        }
      KtzhDailySummaryItem(
        groupKey = group.groupKey,
        className = group.className,
        subject = group.subject,
        todayLessons = onDate,
        nextLesson = next,
        customTitle = group.customTitle,
      )
    }

  fun orderedKmzhPlansForWidget(
    allPlans: List<ShortTermPlanItem>,
    userId: String,
  ): List<ShortTermPlanItem> {
    if (userId.isBlank()) return emptyList()
    return allPlans
      .filter { it.userId == userId }
      .sortedWith(
        compareBy<ShortTermPlanItem> { it.dateIso.ifBlank { "9999-99-99" } }
          .thenBy { extractPlanRowOrder(it) }
          .thenBy { it.id }
          .thenByDescending { it.updatedAtMillis }
      )
  }

  fun defaultKmzhWidgetIndex(
    orderedPlans: List<ShortTermPlanItem>,
    todayIso: String = todayIso(),
  ): Int {
    if (orderedPlans.isEmpty()) return 0
    val firstUpcoming = orderedPlans.indexOfFirst { it.dateIso.isNotBlank() && it.dateIso >= todayIso }
    if (firstUpcoming >= 0) return firstUpcoming
    val lastDated = orderedPlans.indexOfLast { it.dateIso.isNotBlank() }
    return if (lastDated >= 0) lastDated else 0
  }

  fun orderedKmzhDates(
    allPlans: List<ShortTermPlanItem>,
    userId: String,
  ): List<String> {
    if (userId.isBlank()) return emptyList()
    return allPlans
      .asSequence()
      .filter { it.userId == userId && it.dateIso.isNotBlank() }
      .map { it.dateIso }
      .distinct()
      .sorted()
      .toList()
  }

  fun widgetSelectableKmzhDates(
    allPlans: List<ShortTermPlanItem>,
    userId: String,
    todayIso: String = todayIso(),
  ): List<String> {
    if (userId.isBlank()) return emptyList()
    val owned = allPlans.filter { it.userId == userId }
    if (owned.isEmpty()) return emptyList()
    return (owned.asSequence().map { it.dateIso }.filter { it.isNotBlank() } + sequenceOf(todayIso))
      .distinct()
      .sorted()
      .toList()
  }

  fun defaultKmzhDateIndex(
    orderedDates: List<String>,
    todayIso: String = todayIso(),
  ): Int {
    if (orderedDates.isEmpty()) return -1
    val exactOrUpcoming = orderedDates.indexOfFirst { it >= todayIso }
    return if (exactOrUpcoming >= 0) exactOrUpcoming else orderedDates.lastIndex
  }

  fun formatReadableTodayHeader(language: AppLanguage, dateIso: String = todayIso()): String {
    val wd = weekdayIndexForIso(dateIso)
    val dayName =
      when (language) {
        AppLanguage.KK ->
          listOf("Дүйсенбі", "Сейсенбі", "Сәрсенбі", "Бейсенбі", "Жұма", "Сенбі", "Жексенбі")
            .getOrElse(wd) { "" }
        AppLanguage.RU ->
          listOf("Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота", "Воскресенье")
            .getOrElse(wd) { "" }
      }
    return "${formatDisplayDate(dateIso)} • $dayName"
  }

  fun serializeTempLessons(list: List<PersonalTempLesson>): String =
    JSONArray()
      .apply {
        list.forEach { item ->
          put(
            JSONObject().apply {
              put("id", item.id)
              put("userId", item.userId)
              put("startDateIso", item.startDateIso)
              put("endDateIso", item.endDateIso)
              put("dayIndex", item.dayIndex)
              put("lessonNumber", item.lessonNumber)
              put("shift", item.shift)
              put("timeRange", item.timeRange)
              put("subject", item.subject)
              put("className", item.className)
              put("room", item.room)
            }
          )
        }
      }
      .toString()

  fun parseTempLessons(raw: String?): List<PersonalTempLesson> {
    if (raw.isNullOrBlank()) return emptyList()
    return try {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val o = arr.getJSONObject(i)
          add(
            PersonalTempLesson(
              id = o.getString("id"),
              userId = o.optString("userId", ""),
              startDateIso = o.optString("startDateIso", ""),
              endDateIso = o.optString("endDateIso", ""),
              dayIndex = o.optInt("dayIndex", 0).coerceIn(0, 4),
              lessonNumber = o.optInt("lessonNumber", 1).coerceIn(1, 10),
              shift = if (o.optInt("shift", 1) == 2) 2 else 1,
              timeRange = o.optString("timeRange", ""),
              subject = o.optString("subject", ""),
              className = o.optString("className", ""),
              room = o.optString("room", ""),
            )
          )
        }
      }
    } catch (_: Exception) {
      emptyList()
    }
  }

  fun serializePersonalSwaps(list: List<PersonalLessonSwapOverride>): String =
    JSONArray()
      .apply {
        list.forEach { item ->
          put(
            JSONObject().apply {
              put("id", item.id)
              put("userId", item.userId)
              put("targetKey", item.targetKey)
              put("targetDayIndex", item.targetDayIndex)
              put("targetLessonNumber", item.targetLessonNumber)
              put("targetShift", item.targetShift)
            }
          )
        }
      }
      .toString()

  fun parsePersonalSwaps(raw: String?): List<PersonalLessonSwapOverride> {
    if (raw.isNullOrBlank()) return emptyList()
    return try {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val o = arr.getJSONObject(i)
          add(
            PersonalLessonSwapOverride(
              id = o.getString("id"),
              userId = o.optString("userId", ""),
              targetKey = o.getString("targetKey"),
              targetDayIndex = o.optInt("targetDayIndex", 0).coerceIn(0, 4),
              targetLessonNumber = o.optInt("targetLessonNumber", 1).coerceIn(1, 10),
              targetShift = if (o.optInt("targetShift", 1) == 2) 2 else 1,
            )
          )
        }
      }
    } catch (_: Exception) {
      emptyList()
    }
  }

  fun serializeShortTermPlans(list: List<ShortTermPlanItem>): String =
    JSONArray()
      .apply {
        list.forEach { item ->
          put(
            JSONObject().apply {
              put("id", item.id)
              put("userId", item.userId)
              put("dateIso", item.dateIso)
              put("subject", item.subject)
              put("className", item.className)
              put("topic", item.topic)
              put("objective", item.objective)
              put("chapter", item.chapter)
              put("pdfFileName", item.pdfFileName)
              put("pdfInternalPath", item.pdfInternalPath)
              put("updatedAtMillis", item.updatedAtMillis)
              put("customTitle", item.customTitle)
            }
          )
        }
      }
      .toString()

  fun parseShortTermPlans(raw: String?): List<ShortTermPlanItem> {
    if (raw.isNullOrBlank()) return emptyList()
    return try {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val o = arr.getJSONObject(i)
          add(
            ShortTermPlanItem(
              id = o.getString("id"),
              userId = o.optString("userId", ""),
              dateIso = o.optString("dateIso", ""),
              subject = o.optString("subject", ""),
              className = o.optString("className", ""),
              topic = o.optString("topic", ""),
              objective = o.optString("objective", ""),
              chapter = o.optString("chapter", ""),
              pdfFileName = o.optString("pdfFileName", ""),
              pdfInternalPath = o.optString("pdfInternalPath", ""),
              updatedAtMillis = o.optLong("updatedAtMillis", 0L),
              customTitle = o.optString("customTitle", ""),
            )
          )
        }
      }
    } catch (_: Exception) {
      emptyList()
    }
  }

  private val COMPACT_CLASS_SUFFIX_REGEX =
    Regex("(?iu)(?:сынып|сыныбы|класс|кл\\.?|сын\\.?)")

  internal fun compactClassToken(raw: String): String =
    raw
      .trim()
      .lowercase(Locale.ROOT)
      .replace(COMPACT_CLASS_SUFFIX_REGEX, "")
      .replace(Regex("[«»\"'()\\[\\]\\s\\-–—.]"), "")

  private val SUBJECT_EQUIVALENT_STEMS: List<Set<String>> =
    listOf(
      setOf("алгебра"),
      setOf("геометрия"),
      setOf("математика", "матем"),
      setOf("физика"),
      setOf("химия"),
      setOf("биология"),
      setOf("география"),
      setOf("информатика", "икт", "цифрлық сауаттылық"),
      setOf("қазақ тілі", "каз тілі", "қаз. тілі"),
      setOf("қазақ әдебиеті", "әдебиет", "қаз. әдебиеті"),
      setOf("орыс тілі", "русский язык", "орыс тілі мен әдебиеті"),
      setOf("ағылшын тілі", "ағылшын", "английский язык", "ш.тілі", "шет тілі"),
      setOf("қазақстан тарихы", "қ.тарих", "история казахстана"),
      setOf("дүниежүзі тарихы", "дүниежүзілік тарих", "д.тарих", "всемирная история"),
      setOf("дене шынықтыру", "дене", "физкультура"),
      setOf("көркем еңбек", "еңбек", "трудовое обучение"),
      setOf("жаһандық құзыреттілік", "жаһандық құзырет"),
      setOf("аәд", "нвп", "бастапқы әскери дайындық"),
    )

  private fun subjectsMatchForDailyTopic(lessonSubject: String, planSubject: String): Boolean {
    val sLesson = cleanKtzhSubjectLabel(lessonSubject).lowercase(Locale.ROOT)
    val sPlan = cleanKtzhSubjectLabel(planSubject).lowercase(Locale.ROOT)
    if (sLesson.isBlank() || sPlan.isBlank()) return false
    if (sLesson == sPlan) return true
    if (sLesson.length >= 4 && sPlan.length >= 4 && (sLesson.contains(sPlan) || sPlan.contains(sLesson))) {
      return true
    }
    return SUBJECT_EQUIVALENT_STEMS.any { group ->
      val matchLesson = group.any { stem -> sLesson == stem || sLesson.contains(stem) }
      val matchPlan = group.any { stem -> sPlan == stem || sPlan.contains(stem) }
      matchLesson && matchPlan
    }
  }

  fun resolvePersonalTeacherId(
    teachers: List<TeacherSchedule>,
    userId: String,
    personalTeacherByUser: Map<String, Int>,
    cloudLinkedTeacherId: Int? = null,
    localLinkedTeacherId: Int? = null,
    resolvedIin: String = "",
  ): Int? {
    if (teachers.isEmpty()) return null
    val explicitPersonalId = if (userId.isNotBlank()) personalTeacherByUser[userId] else null
    if (explicitPersonalId != null && teachers.any { it.teacherId == explicitPersonalId }) {
      return explicitPersonalId
    }
    val explicitRegId = cloudLinkedTeacherId ?: localLinkedTeacherId
    if (explicitRegId != null && teachers.any { it.teacherId == explicitRegId }) {
      return explicitRegId
    }
    if (userId.isNotBlank()) {
      teachers.firstOrNull { it.linkedUserId == userId }?.let { return it.teacherId }
    }
    val normIin = TeacherProfileHelper.normalizeIin(resolvedIin)
    if (normIin.length == 12) {
      teachers.firstOrNull { TeacherProfileHelper.normalizeIin(it.iin.orEmpty()) == normIin }
        ?.let { return it.teacherId }
    }
    return null
  }

  private val GENERIC_KTZH_SUBJECTS =
    setOf("құжат", "ктж", "жоспар", "пән", "документ", "ктп", "план", "предмет", "pdf")

  private fun isGenericSubjectLabel(raw: String): Boolean {
    val clean = cleanKtzhSubjectLabel(raw).lowercase(Locale.ROOT)
    return clean.isBlank() || clean in GENERIC_KTZH_SUBJECTS
  }

  /**
   * Finds КТЖ topics uploaded by [userId] on [targetDateIso] matching the lesson's [className] and
   * [subject] (or renamed [ShortTermPlanItem.customTitle]). Exact class-letter matches take
   * priority over grade-wide matches (e.g. "7 сынып").
   */
  fun findMatchingKtzhTopicsForLesson(
    allPlans: List<ShortTermPlanItem>,
    userId: String,
    targetDateIso: String,
    className: String,
    subject: String,
  ): List<ShortTermPlanItem> {
    if (userId.isBlank() || targetDateIso.isBlank()) return emptyList()
    val lessonCompact = compactClassToken(className)
    val lessonGrade = extractClassSortGrade(className).takeIf { it != Int.MAX_VALUE }

    val scored =
      allPlans.mapNotNull { plan ->
        if (plan.userId != userId || plan.dateIso != targetDateIso || plan.topic.isBlank()) {
          return@mapNotNull null
        }

        val planCompact = compactClassToken(plan.className)
        val planGrade = extractClassSortGrade(plan.className).takeIf { it != Int.MAX_VALUE }
        val exactClassMatch = lessonCompact.isNotBlank() && planCompact == lessonCompact

        val subjectMatched =
          subjectsMatchForDailyTopic(subject, plan.subject) ||
            (plan.customTitle.isNotBlank() && subjectsMatchForDailyTopic(subject, plan.customTitle))

        val classScore =
          when {
            subjectMatched && exactClassMatch -> 4
            !subjectMatched && exactClassMatch && isGenericSubjectLabel(plan.subject) -> 3
            subjectMatched &&
              lessonGrade != null &&
              planGrade != null &&
              planGrade == lessonGrade &&
              planCompact.all { it.isDigit() } -> 2
            subjectMatched && lessonGrade != null && planCompact.isBlank() -> 1
            else -> 0
          }
        if (classScore == 0) null else classScore to plan
      }

    if (scored.isEmpty()) return emptyList()
    val bestTier = scored.maxOf { it.first }
    return scored
      .filter { it.first == bestTier }
      .map { it.second }
      .distinctBy { it.topic.trim().lowercase(Locale.ROOT) }
  }

  fun buildDailyLessonsWithTopicsAndStatus(
    teacher: TeacherSchedule?,
    userTempLessons: List<PersonalTempLesson>,
    userSwaps: List<PersonalLessonSwapOverride>,
    allShortTermPlans: List<ShortTermPlanItem>,
    userId: String,
    firstShiftPeriods: List<BellPeriod>,
    secondShiftPeriods: List<BellPeriod>,
    dayOffset: Int = 0,
    nowCalendar: Calendar = Calendar.getInstance(),
  ): DailyWidgetScheduleSummary {
    val targetDateIso = offsetDaysIso(dayOffset, nowCalendar)
    val weekdayIdx = weekdayIndexForIso(targetDateIso)
    val isWeekend = weekdayIdx >= 5

    val dayOwnedPlans =
      if (userId.isBlank()) emptyList()
      else {
        allShortTermPlans
          .filter { it.userId == userId && it.dateIso == targetDateIso && it.topic.isNotBlank() }
          .distinctBy {
            listOf(
              compactClassToken(it.className),
              it.customTitle.ifBlank { it.subject }.trim().lowercase(Locale.ROOT),
              it.topic.trim().lowercase(Locale.ROOT),
            )
          }
      }

    if (isWeekend) {
      return DailyWidgetScheduleSummary(
        targetDateIso = targetDateIso,
        dayOffset = dayOffset,
        weekdayIndex = weekdayIdx,
        isWeekend = true,
        entries = emptyList(),
        activeEntry = null,
        nextEntry = null,
        finishedCount = 0,
        remainingCount = 0,
        unmatchedDayKtzhPlans = dayOwnedPlans,
      )
    }

    val merged =
      buildMergedPersonalSchedule(
        teacher = teacher,
        userTempLessons = userTempLessons,
        userSwaps = userSwaps,
        firstShiftPeriods = firstShiftPeriods,
        secondShiftPeriods = secondShiftPeriods,
        referenceDateIso = targetDateIso,
      )
    val dayItems = merged.days.getOrElse(weekdayIdx) { emptyList() }
    val nowMinutes =
      nowCalendar.get(Calendar.HOUR_OF_DAY) * 60 + nowCalendar.get(Calendar.MINUTE)
    val matchedIds = mutableSetOf<String>()

    val entries =
      dayItems.map { item ->
        val shiftList = if (item.lesson.shift == 2) secondShiftPeriods else firstShiftPeriods
        val fallbackPeriod = shiftList.firstOrNull { it.lessonNumber == item.lesson.lessonNumber }
        val interval =
          parseTimeIntervalMinutes(item.lesson.timeRange)
            ?: fallbackPeriod?.let { it.startTotalMinutes to it.endTotalMinutes }
        val startMin = interval?.first
        val endMin = interval?.second

        var minsRemaining = 0
        var minsUntilStart = 0
        val runStatus =
          when {
            dayOffset < 0 -> DailyLessonRunStatus.PAST
            dayOffset > 0 -> DailyLessonRunStatus.UPCOMING
            startMin != null && endMin != null -> {
              when {
                nowMinutes >= endMin -> DailyLessonRunStatus.PAST
                nowMinutes in startMin until endMin -> {
                  minsRemaining = (endMin - nowMinutes).coerceAtLeast(1)
                  DailyLessonRunStatus.ACTIVE
                }
                else -> {
                  minsUntilStart = (startMin - nowMinutes).coerceAtLeast(1)
                  DailyLessonRunStatus.UPCOMING
                }
              }
            }
            else -> DailyLessonRunStatus.UPCOMING
          }

        val topics =
          findMatchingKtzhTopicsForLesson(
            allPlans = allShortTermPlans,
            userId = userId,
            targetDateIso = targetDateIso,
            className = item.lesson.className,
            subject = item.lesson.subject,
          )
        topics.forEach { matchedIds.add(it.id) }

        DailyWidgetLessonEntry(
          item = item,
          matchedTopics = topics,
          runStatus = runStatus,
          startTotalMinutes = startMin,
          endTotalMinutes = endMin,
          minutesRemaining = minsRemaining,
          minutesUntilStart = minsUntilStart,
        )
      }

    val matchedTopicSignatures =
      entries
        .flatMap { it.matchedTopics }
        .map {
          listOf(
            compactClassToken(it.className),
            it.customTitle.ifBlank { it.subject }.trim().lowercase(Locale.ROOT),
            it.topic.trim().lowercase(Locale.ROOT),
          )
        }
        .toSet()

    val unmatchedPlans =
      dayOwnedPlans.filterNot { plan ->
        plan.id in matchedIds ||
          listOf(
            compactClassToken(plan.className),
            plan.customTitle.ifBlank { plan.subject }.trim().lowercase(Locale.ROOT),
            plan.topic.trim().lowercase(Locale.ROOT),
          ) in matchedTopicSignatures
      }

    val activeEntry = entries.firstOrNull { it.runStatus == DailyLessonRunStatus.ACTIVE }
    val nextEntry = entries.firstOrNull { it.runStatus == DailyLessonRunStatus.UPCOMING }
    val finishedCount = entries.count { it.runStatus == DailyLessonRunStatus.PAST }
    val remainingCount = entries.count { it.runStatus == DailyLessonRunStatus.UPCOMING }

    return DailyWidgetScheduleSummary(
      targetDateIso = targetDateIso,
      dayOffset = dayOffset,
      weekdayIndex = weekdayIdx,
      isWeekend = false,
      entries = entries,
      activeEntry = activeEntry,
      nextEntry = nextEntry,
      finishedCount = finishedCount,
      remainingCount = remainingCount,
      unmatchedDayKtzhPlans = unmatchedPlans,
    )
  }

  fun serializePersonalTeacherMap(map: Map<String, Int>): String {
    val entries =
      map.entries
        .filter { it.key.isNotBlank() && it.value > 0 }
        .joinToString(",") { (uid, tid) ->
          val escaped = uid.replace("\\", "\\\\").replace("\"", "\\\"")
          "\"$escaped\":$tid"
        }
    return "{$entries}"
  }

  private val JSON_MAP_ENTRY_REGEX = Regex("\"((?:\\\\.|[^\"\\\\])*)\"\\s*:\\s*(\\d+)")

  fun parsePersonalTeacherMap(raw: String?): Map<String, Int> {
    if (raw.isNullOrBlank()) return emptyMap()
    return buildMap {
      JSON_MAP_ENTRY_REGEX.findAll(raw).forEach { match ->
        val uid = match.groupValues[1].replace("\\\"", "\"").replace("\\\\", "\\")
        val tid = match.groupValues[2].toIntOrNull() ?: 0
        if (uid.isNotBlank() && tid > 0) put(uid, tid)
      }
    }
  }

  fun formatSavedTimestamp(millis: Long): String =
    SimpleDateFormat("dd.MM HH:mm", Locale.getDefault()).format(Date(millis))
}
