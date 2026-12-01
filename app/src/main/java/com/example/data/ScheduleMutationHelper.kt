package com.example.data

import com.example.model.BellPeriod
import com.example.model.ClassLessonItem
import com.example.model.ClassSchedule
import com.example.model.TeacherLessonItem
import com.example.model.TeacherSchedule
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ScheduleMutationHelper {

  fun syncClassTimes(
    classes: List<ClassSchedule>,
    firstShift: List<BellPeriod>,
    secondShift: List<BellPeriod>,
  ): List<ClassSchedule> {
    val firstMap = firstShift.associateBy { it.lessonNumber }
    val secondMap = secondShift.associateBy { it.lessonNumber }
    return classes.map { cls ->
      val map = if (cls.shift == 1) firstMap else secondMap
      cls.copy(
        days =
          cls.days.map { day ->
            day.map { lesson ->
              val updatedRange = map[lesson.lessonNumber]?.formattedRange() ?: lesson.timeRange
              if (updatedRange == lesson.timeRange) lesson else lesson.copy(timeRange = updatedRange)
            }
          }
      )
    }
  }

  fun syncTeacherTimes(
    teachers: List<TeacherSchedule>,
    firstShift: List<BellPeriod>,
    secondShift: List<BellPeriod>,
  ): List<TeacherSchedule> {
    val firstMap = firstShift.associateBy { it.lessonNumber }
    val secondMap = secondShift.associateBy { it.lessonNumber }
    return teachers.map { teacher ->
      teacher.copy(
        days =
          teacher.days.map { day ->
            day.map { lesson ->
              val map = if (lesson.shift == 1) firstMap else secondMap
              val updatedRange = map[lesson.lessonNumber]?.formattedRange() ?: lesson.timeRange
              if (updatedRange == lesson.timeRange) lesson else lesson.copy(timeRange = updatedRange)
            }
          }
      )
    }
  }

  fun upsertTeacher(
    current: List<TeacherSchedule>,
    teacherId: Int?,
    name: String,
    defaultRoom: String?,
    homeroomClass: String?,
    phone: String? = null,
    email: String? = null,
    biography: String? = null,
  ): List<TeacherSchedule> {
    val cleanName = name.trim()
    val cleanRoom = defaultRoom?.trim()?.takeIf { it.isNotBlank() }
    val cleanHr = homeroomClass?.trim()?.takeIf { it.isNotBlank() }
    val cleanPhone = phone?.trim()?.takeIf { it.isNotBlank() }
    val cleanEmail = email?.trim()?.takeIf { it.isNotBlank() }
    val cleanBio = biography?.trim()?.takeIf { it.isNotBlank() }
    val mutable = current.toMutableList()
    val idx = if (teacherId != null) mutable.indexOfFirst { it.teacherId == teacherId } else -1
    if (idx >= 0) {
      mutable[idx] =
        mutable[idx].copy(
          teacherName = cleanName,
          defaultRoom = cleanRoom,
          homeroomClass = cleanHr,
          phone = cleanPhone,
          email = cleanEmail,
          biography = cleanBio,
          isCustom = true,
        )
    } else {
      val nextId = ((mutable.maxOfOrNull { it.teacherId } ?: 117) + 1)
      mutable.add(
        TeacherSchedule(
          teacherId = nextId,
          teacherName = cleanName,
          defaultRoom = cleanRoom,
          homeroomClass = cleanHr,
          days = List(5) { emptyList() },
          isCustom = true,
          phone = cleanPhone,
          email = cleanEmail,
          biography = cleanBio,
        )
      )
    }
    return mutable.sortedBy { it.teacherId }
  }

  fun upsertTeacherLesson(
    current: List<TeacherSchedule>,
    teacherId: Int,
    weekdayIndex: Int,
    lesson: TeacherLessonItem,
  ): List<TeacherSchedule> {
    if (weekdayIndex !in 0..4) return current
    return current.map { teacher ->
      if (teacher.teacherId != teacherId) {
        teacher
      } else {
        val updatedDays =
          teacher.days.mapIndexed { dayIdx, dayList ->
            if (dayIdx != weekdayIndex) {
              dayList
            } else {
              val nextList = dayList.filterNot { it.id == lesson.id } + lesson
              nextList.sortedWith(compareBy<TeacherLessonItem> { it.shift }.thenBy { it.lessonNumber })
            }
          }
        teacher.copy(days = updatedDays, isCustom = true)
      }
    }
  }

  fun deleteTeacherLesson(
    current: List<TeacherSchedule>,
    teacherId: Int,
    weekdayIndex: Int,
    lessonId: String,
  ): List<TeacherSchedule> {
    if (weekdayIndex !in 0..4) return current
    return current.map { teacher ->
      if (teacher.teacherId != teacherId) {
        teacher
      } else {
        val updatedDays =
          teacher.days.mapIndexed { dayIdx, dayList ->
            if (dayIdx != weekdayIndex) dayList else dayList.filterNot { it.id == lessonId }
          }
        teacher.copy(days = updatedDays, isCustom = true)
      }
    }
  }

  fun upsertClassLesson(
    current: List<ClassSchedule>,
    className: String,
    weekdayIndex: Int,
    lesson: ClassLessonItem,
  ): List<ClassSchedule> {
    if (weekdayIndex !in 0..4) return current
    return current.map { cls ->
      if (cls.className != className) {
        cls
      } else {
        val updatedDays =
          cls.days.mapIndexed { dayIdx, dayList ->
            if (dayIdx != weekdayIndex) {
              dayList
            } else {
              val nextList = dayList.filterNot { it.lessonNumber == lesson.lessonNumber } + lesson
              nextList.sortedBy { it.lessonNumber }
            }
          }
        cls.copy(days = updatedDays)
      }
    }
  }

  fun deleteClassLesson(
    current: List<ClassSchedule>,
    className: String,
    weekdayIndex: Int,
    lessonNumber: Int,
  ): List<ClassSchedule> {
    if (weekdayIndex !in 0..4) return current
    return current.map { cls ->
      if (cls.className != className) {
        cls
      } else {
        val updatedDays =
          cls.days.mapIndexed { dayIdx, dayList ->
            if (dayIdx != weekdayIndex) dayList else dayList.filterNot { it.lessonNumber == lessonNumber }
          }
        cls.copy(days = updatedDays)
      }
    }
  }

  fun formatTriggerTimestamp(millis: Long): String =
    SimpleDateFormat("HH:mm (dd.MM)", Locale.getDefault()).format(Date(millis))
}
