package com.example.data

import android.content.Context
import com.example.model.BellPeriod
import com.example.model.ClassLessonItem
import com.example.model.ClassSchedule
import com.example.model.LessonTeacherSlot
import com.example.model.TeacherLessonItem
import com.example.model.TeacherSchedule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ClassScheduleBundle(
  val teachers: Map<Int, String>,
  val classes: List<ClassSchedule>,
)

class ClassScheduleRepository {

  suspend fun loadFromAssets(context: Context): List<ClassSchedule> =
    loadBundleFromAssets(context).classes

  suspend fun loadBundleFromAssets(context: Context): ClassScheduleBundle =
    withContext(Dispatchers.IO) {
      val raw =
        context.assets.open(ASSET_FILE_NAME).bufferedReader(Charsets.UTF_8).use { it.readText() }
      parseClassScheduleBundle(raw)
    }

  fun parseClassSchedulesJson(rawJson: String): List<ClassSchedule> =
    parseClassScheduleBundle(rawJson).classes

  fun parseClassScheduleBundle(rawJson: String): ClassScheduleBundle {
    if (rawJson.isBlank()) return ClassScheduleBundle(emptyMap(), emptyList())
    val root = JsonMiniParser(rawJson).parseObject() ?: return ClassScheduleBundle(emptyMap(), emptyList())

    val teachersMap = linkedMapOf<Int, String>()
    val rawTeachers = root["teachers"] as? Map<*, *>
    rawTeachers?.forEach { (k, v) ->
      val id = k?.toString()?.toIntOrNull()
      val name = v as? String
      if (id != null && !name.isNullOrBlank()) {
        teachersMap[id] = name.trim()
      }
    }

    val classesArray = root["classes"] as? List<*> ?: return ClassScheduleBundle(teachersMap, emptyList())
    val classes =
      classesArray.mapNotNull { entry ->
        val obj = entry as? Map<*, *> ?: return@mapNotNull null
        val className = obj["className"] as? String ?: return@mapNotNull null
        val shift = (obj["shift"] as? Number)?.toInt() ?: 1
        val homeroomTeacher = (obj["homeroomTeacher"] as? String).orEmpty()
        val homeroomRoom = (obj["homeroomRoom"] as? String).orEmpty()
        val rawDays = obj["days"] as? List<*> ?: emptyList<Any?>()

        val days =
          rawDays.map { dayEntry ->
            val lessonList = dayEntry as? List<*> ?: emptyList<Any?>()
            lessonList.mapNotNull { lessonEntry ->
              val lObj = lessonEntry as? Map<*, *> ?: return@mapNotNull null
              val lessonNumber = (lObj["lessonNumber"] as? Number)?.toInt() ?: return@mapNotNull null
              val timeRange = (lObj["timeRange"] as? String).orEmpty()
              val subject = (lObj["subject"] as? String).orEmpty()
              val rawSlots = lObj["slots"] as? List<*> ?: emptyList<Any?>()
              val slots =
                rawSlots.mapNotNull { slotEntry ->
                  val sObj = slotEntry as? Map<*, *> ?: return@mapNotNull null
                  val teacherId = (sObj["teacherId"] as? Number)?.toInt()
                  val teacherName = (sObj["teacherName"] as? String)?.takeIf { it.isNotBlank() }
                  val room = (sObj["room"] as? String)?.takeIf { it.isNotBlank() }
                  LessonTeacherSlot(
                    teacherId = teacherId,
                    teacherName = teacherName,
                    room = room,
                  )
                }
              ClassLessonItem(
                lessonNumber = lessonNumber,
                timeRange = timeRange,
                subject = subject,
                slots = slots,
              )
            }
          }

        ClassSchedule(
          className = className,
          shift = shift,
          homeroomTeacher = homeroomTeacher,
          homeroomRoom = homeroomRoom,
          days = days,
        )
      }

    return ClassScheduleBundle(teachers = teachersMap, classes = classes)
  }

  fun buildTeacherSchedules(
    bundle: ClassScheduleBundle,
    firstShiftPeriods: List<BellPeriod> = emptyList(),
    secondShiftPeriods: List<BellPeriod> = emptyList(),
  ): List<TeacherSchedule> {
    val teacherBuckets = linkedMapOf<Int, Array<MutableList<TeacherLessonItem>>>()
    val teacherNames = linkedMapOf<Int, String>().apply { putAll(bundle.teachers) }

    bundle.teachers.keys.sorted().forEach { id ->
      teacherBuckets[id] = Array(5) { mutableListOf() }
    }

    val firstShiftMap = firstShiftPeriods.associateBy { it.lessonNumber }
    val secondShiftMap = secondShiftPeriods.associateBy { it.lessonNumber }

    bundle.classes.forEach { cls ->
      val periodMap = if (cls.shift == 1) firstShiftMap else secondShiftMap
      cls.days.forEachIndexed { dayIndex, lessons ->
        if (dayIndex !in 0..4) return@forEachIndexed
        lessons.forEach { lesson ->
          val resolvedTime = periodMap[lesson.lessonNumber]?.formattedRange() ?: lesson.timeRange
          lesson.slots.forEachIndexed { slotIdx, slot ->
            val tid = slot.teacherId ?: return@forEachIndexed
            val tName = slot.teacherName ?: teacherNames[tid] ?: return@forEachIndexed
            teacherNames.putIfAbsent(tid, tName)
            val buckets = teacherBuckets.getOrPut(tid) { Array(5) { mutableListOf() } }
            val effectiveRoom =
              slot.room
                ?: cls.homeroomRoom.takeIf {
                  lesson.slots.size == 1 && lesson.subject.contains("Сынып", ignoreCase = true)
                }
            buckets[dayIndex].add(
              TeacherLessonItem(
                id = "${tid}_${dayIndex}_${cls.className}_${lesson.lessonNumber}_$slotIdx",
                lessonNumber = lesson.lessonNumber,
                timeRange = resolvedTime,
                shift = cls.shift,
                className = cls.className,
                subject = lesson.subject,
                room = effectiveRoom?.takeIf { it.isNotBlank() },
              )
            )
          }
        }
      }
    }

    return teacherBuckets.entries
      .sortedBy { it.key }
      .map { (tid, dayBuckets) ->
        val shortName = teacherNames[tid].orEmpty()
        val matchedHomeroom = findHomeroomClassForTeacher(shortName, bundle.classes)
        val sortedDays =
          dayBuckets.map { list ->
            list.sortedWith(compareBy<TeacherLessonItem> { it.shift }.thenBy { it.lessonNumber })
          }
        val roomCounts =
          sortedDays
            .flatten()
            .mapNotNull { it.room?.takeIf { r -> r.isNotBlank() } }
            .groupingBy { it }
            .eachCount()
        val topRoom =
          roomCounts.maxByOrNull { it.value }?.key
            ?: matchedHomeroom?.homeroomRoom?.takeIf { it.isNotBlank() }

        TeacherSchedule(
          teacherId = tid,
          teacherName = shortName,
          defaultRoom = topRoom,
          homeroomClass = matchedHomeroom?.className,
          days = sortedDays,
          isCustom = false,
        )
      }
  }

  private fun findHomeroomClassForTeacher(
    shortName: String,
    classes: List<ClassSchedule>,
  ): ClassSchedule? {
    val parts = shortName.trim().split(Regex("\\s+"))
    val surname = parts.firstOrNull()?.lowercase()?.takeIf { it.length >= 3 } ?: return null
    val initial = parts.getOrNull(1)?.firstOrNull()?.lowercaseChar()
    return classes.firstOrNull { cls ->
      val hrParts = cls.homeroomTeacher.trim().split(Regex("\\s+"))
      val hrSurname = hrParts.firstOrNull()?.lowercase() ?: ""
      val hrFirstInitial = hrParts.getOrNull(1)?.firstOrNull()?.lowercaseChar()
      hrSurname == surname && (initial == null || hrFirstInitial == null || hrFirstInitial == initial)
    }
  }

  companion object {
    const val ASSET_FILE_NAME = "class_schedules.json"
  }
}

internal class JsonMiniParser(private val src: String) {
  private var pos = 0

  fun parseObject(): Map<String, Any?>? {
    skipWhitespace()
    if (pos >= src.length || src[pos] != '{') return null
    return readObject()
  }

  fun parseArray(): List<Any?>? {
    skipWhitespace()
    if (pos >= src.length || src[pos] != '[') return null
    return readArray()
  }

  private fun readValue(): Any? {
    skipWhitespace()
    if (pos >= src.length) return null
    return when (src[pos]) {
      '{' -> readObject()
      '[' -> readArray()
      '"' -> readString()
      't' -> readLiteral("true", true)
      'f' -> readLiteral("false", false)
      'n' -> readLiteral("null", null)
      else -> readNumber()
    }
  }

  private fun readObject(): Map<String, Any?> {
    pos++ // '{'
    val map = LinkedHashMap<String, Any?>()
    skipWhitespace()
    if (pos < src.length && src[pos] == '}') {
      pos++
      return map
    }
    while (pos < src.length) {
      skipWhitespace()
      val key = readString()
      skipWhitespace()
      if (pos < src.length && src[pos] == ':') pos++
      val value = readValue()
      map[key] = value
      skipWhitespace()
      if (pos < src.length && src[pos] == ',') {
        pos++
      } else {
        if (pos < src.length && src[pos] == '}') pos++
        break
      }
    }
    return map
  }

  private fun readArray(): List<Any?> {
    pos++ // '['
    val list = ArrayList<Any?>()
    skipWhitespace()
    if (pos < src.length && src[pos] == ']') {
      pos++
      return list
    }
    while (pos < src.length) {
      list.add(readValue())
      skipWhitespace()
      if (pos < src.length && src[pos] == ',') {
        pos++
      } else {
        if (pos < src.length && src[pos] == ']') pos++
        break
      }
    }
    return list
  }

  private fun readString(): String {
    pos++ // '"'
    val sb = StringBuilder()
    while (pos < src.length) {
      val ch = src[pos++]
      when (ch) {
        '"' -> return sb.toString()
        '\\' -> {
          if (pos >= src.length) break
          when (val esc = src[pos++]) {
            '"', '\\', '/' -> sb.append(esc)
            'b' -> sb.append('\b')
            'f' -> sb.append('\u000C')
            'n' -> sb.append('\n')
            'r' -> sb.append('\r')
            't' -> sb.append('\t')
            'u' -> {
              if (pos + 4 <= src.length) {
                val hex = src.substring(pos, pos + 4).toIntOrNull(16)
                if (hex != null) sb.append(hex.toChar())
                pos += 4
              }
            }
            else -> sb.append(esc)
          }
        }
        else -> sb.append(ch)
      }
    }
    return sb.toString()
  }

  private fun readLiteral(expected: String, result: Any?): Any? {
    if (src.startsWith(expected, pos)) {
      pos += expected.length
    } else {
      pos++
    }
    return result
  }

  private fun readNumber(): Number? {
    val start = pos
    while (pos < src.length) {
      val ch = src[pos]
      if (ch in '0'..'9' || ch == '-' || ch == '+' || ch == '.' || ch == 'e' || ch == 'E') {
        pos++
      } else {
        break
      }
    }
    val token = src.substring(start, pos)
    return token.toLongOrNull() ?: token.toDoubleOrNull()
  }

  private fun skipWhitespace() {
    while (pos < src.length && src[pos].isWhitespace()) {
      pos++
    }
  }
}
