package com.example.model

import androidx.compose.runtime.Immutable

@Immutable
data class PersonalTempLesson(
  val id: String,
  val userId: String,
  val startDateIso: String, // yyyy-MM-dd
  val endDateIso: String,   // yyyy-MM-dd
  val dayIndex: Int,        // 0 = Mon .. 4 = Fri
  val lessonNumber: Int,
  val shift: Int,
  val timeRange: String,
  val subject: String,
  val className: String,
  val room: String = "",
)

@Immutable
data class PersonalLessonSwapOverride(
  val id: String,
  val userId: String,
  val targetKey: String, // regular lesson.id OR "temp_<tempId>"
  val targetDayIndex: Int,
  val targetLessonNumber: Int,
  val targetShift: Int,
)

@Immutable
data class ShortTermPlanItem(
  val id: String,
  val userId: String,
  val dateIso: String, // yyyy-MM-dd
  val subject: String,
  val className: String,
  val topic: String,
  val objective: String = "",
  val chapter: String = "",
  val pdfFileName: String = "",
  val pdfInternalPath: String = "",
  val updatedAtMillis: Long = 0L,
  val customTitle: String = "",
)
