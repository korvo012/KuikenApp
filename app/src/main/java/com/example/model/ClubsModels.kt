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
data class EntBankQuestion(
  val id: String,
  val question: String,
  val options: List<String>,
  val correctIndex: Int,
  val correctIndices: List<Int> = listOf(correctIndex),
  val isMultipleChoice: Boolean = false,
  val points: Int = 1,
  val subjectId: String = "",
  val subjectTitleKk: String = "",
  val subjectTitleRu: String = "",
)

@Immutable
data class EntBankVariant(
  val variantNumber: Int,
  val questions: List<EntBankQuestion>,
)

@Immutable
data class EntBankSection(
  val id: String,
  val title: LocalizedText,
  val subtitle: LocalizedText,
  val isGeneral: Boolean,
  val variants: List<EntBankVariant>,
)

enum class EntGeneralTrack {
  STANDARD,
  CREATIVE,
}

@Immutable
data class EntProfilePair(
  val id: String,
  val firstSubjectId: String,
  val secondSubjectId: String,
  val title: LocalizedText,
)

@Immutable
data class OlympiadPdfResource(
  val id: String,
  val subjectId: String,
  val gradeKey: String,
  val gradeLabel: LocalizedText,
  val title: LocalizedText,
  val sourceLabel: String,
  val kindLabel: LocalizedText,
  val pdfUrl: String,
  val fileSizeLabel: String,
)

@Immutable
data class OlympiadSubjectCatalog(
  val id: String,
  val title: LocalizedText,
  val subtitle: LocalizedText,
  val resources: List<OlympiadPdfResource>,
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

@Immutable
data class TestWrongQuestionRecord(
  val questionNumber: Int,
  val questionText: String,
  val selectedOptionIndex: Int,
  val selectedOptionText: String,
  val correctOptionIndex: Int,
  val correctOptionText: String,
  val selectedSummaryText: String = "",
  val correctSummaryText: String = "",
  val earnedPoints: Int = 0,
  val maxPoints: Int = 1,
)

@Immutable
data class TestAttemptRecord(
  val id: String,
  val userId: String,
  val sectionId: String,
  val sectionTitleKk: String,
  val sectionTitleRu: String,
  val variantNumber: Int,
  val totalQuestions: Int,
  val answeredCount: Int,
  val correctCount: Int,
  val wrongQuestions: List<TestWrongQuestionRecord>,
  val durationSeconds: Int,
  val submittedAtMillis: Long,
  val earnedScore: Int = correctCount,
  val maxScore: Int = totalQuestions,
)

