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

  fun normalizeDateIsoOrFallback(
    raw: String,
    fallbackIso: String = todayIso(),
  ): String {
    val clean = raw.trim()
    if (clean.isEmpty()) return fallbackIso
    parseIsoParts(clean)?.let { (y, m, d) ->
      return "%04d-%02d-%02d".format(Locale.US, y, m, d)
    }
    val tokens = clean.split(".", "/", "-")
    if (tokens.size == 3) {
      val a = tokens[0].trim().toIntOrNull()
      val b = tokens[1].trim().toIntOrNull()
      val c = tokens[2].trim().toIntOrNull()
      if (a != null && b != null && c != null) {
        if (a in 2000..2100 && b in 1..12 && c in 1..31) {
          return "%04d-%02d-%02d".format(Locale.US, a, b, c)
        }
        if (c in 2000..2100 && b in 1..12 && a in 1..31) {
          return "%04d-%02d-%02d".format(Locale.US, c, b, a)
        }
      }
    }
    return fallbackIso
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
          .thenBy { it.chapter }
          .thenByDescending { it.updatedAtMillis }
      )
  }

  fun defaultKmzhWidgetIndex(
    orderedPlans: List<ShortTermPlanItem>,
    todayIso: String = todayIso(),
  ): Int {
    if (orderedPlans.isEmpty()) return 0
    val firstUpcoming = orderedPlans.indexOfFirst { it.dateIso >= todayIso }
    return if (firstUpcoming >= 0) firstUpcoming else (orderedPlans.size - 1).coerceAtLeast(0)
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
            )
          )
        }
      }
    } catch (_: Exception) {
      emptyList()
    }
  }

  fun formatSavedTimestamp(millis: Long): String =
    SimpleDateFormat("dd.MM HH:mm", Locale.getDefault()).format(Date(millis))
}
