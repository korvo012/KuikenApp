package com.example.model

import androidx.compose.runtime.Immutable

enum class ClubsModuleType {
  ENT_TESTS,
  OLYMPIAD,
  CLUBS_SCHEDULE,
  OJSB_PISA,
}

@Immutable
data class PrepSubject(
  val id: String,
  val title: LocalizedText,
  val subtitle: LocalizedText,
)

@Immutable
data class PrepQuizQuestion(
  val id: String,
  val subjectId: String,
  val question: LocalizedText,
  val options: List<LocalizedText>,
  val correctIndex: Int,
  val explanation: LocalizedText,
)

@Immutable
data class OlympiadTrack(
  val id: String,
  val subject: LocalizedText,
  val coach: String,
  val gradeRange: String,
  val scheduleSlot: LocalizedText,
  val room: String,
  val sampleTask: LocalizedText,
  val solutionHint: LocalizedText,
)

@Immutable
data class ClubTimetableEntry(
  val id: String,
  val clubName: LocalizedText,
  val leader: String,
  val dayIndex: Int, // 0 = Mon .. 4 = Fri, 5 = Sat
  val timeRange: String,
  val room: String,
  val grades: String,
  val direction: LocalizedText,
)

@Immutable
data class PisaOjsbTask(
  val id: String,
  val programTag: String, // "ОЖСБ" or "PISA"
  val literacyArea: LocalizedText,
  val title: LocalizedText,
  val passage: LocalizedText,
  val question: LocalizedText,
  val options: List<LocalizedText>,
  val correctIndex: Int,
  val explanation: LocalizedText,
)
