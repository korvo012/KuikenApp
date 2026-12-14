package com.example.model

import androidx.compose.runtime.Immutable

enum class AppLanguage(val code: String, val badge: String) {
  KK("kk", "ҚАЗ"),
  RU("ru", "РУС"),
}

enum class ThemePreference(val key: String) {
  SYSTEM("system"),
  LIGHT("light"),
  DARK("dark"),
}

@Immutable
data class LocalizedText(val kk: String, val ru: String) {
  fun get(language: AppLanguage): String =
    when (language) {
      AppLanguage.KK -> kk
      AppLanguage.RU -> ru
    }
}

enum class SchoolShift {
  FIRST,
  SECOND,
}

enum class BellStatus {
  ACTIVE_LESSON,
  BREAK,
  BEFORE_SCHOOL,
  AFTER_SCHOOL,
  WEEKEND,
}

@Immutable
data class BellPeriod(
  val lessonNumber: Int,
  val startHour: Int,
  val startMinute: Int,
  val endHour: Int,
  val endMinute: Int,
  val shift: SchoolShift,
) {
  val startTotalMinutes: Int
    get() = startHour * 60 + startMinute

  val endTotalMinutes: Int
    get() = endHour * 60 + endMinute

  fun formattedRange(): String = "%02d:%02d – %02d:%02d".format(startHour, startMinute, endHour, endMinute)
}

@Immutable
data class LiveBellSummary(
  val status: BellStatus,
  val activeShift: SchoolShift,
  val currentPeriod: BellPeriod?,
  val nextPeriod: BellPeriod?,
  val minutesRemaining: Int,
  val progressFraction: Float,
  val currentTimeFormatted: String,
  val isOnlineTime: Boolean = false,
  val dayOfWeek: Int = java.util.Calendar.MONDAY,
)

@Immutable
data class SchoolNewsItem(
  val id: String,
  val title: LocalizedText,
  val dateLabel: String,
  val category: LocalizedText,
  val summary: LocalizedText,
  val imageUrl: String?,
  val articleUrl: String,
  val isLiveFromWeb: Boolean,
  val videoUrl: String? = null,
  val publishedAtMillis: Long = 0L,
  val mediaUrls: List<String> = emptyList(),
)

enum class SchoolLifeCategory {
  ALL,
  CLUBS,
  CANTEEN,
  LIBRARY,
  ACHIEVEMENTS,
  SAFETY,
  ADMINISTRATION,
  DOCUMENTS,
}

@Immutable
data class SchoolLifeSection(
  val id: String,
  val category: SchoolLifeCategory,
  val title: LocalizedText,
  val subtitle: LocalizedText,
  val description: LocalizedText,
  val highlights: List<LocalizedText>,
  val portalUrl: String,
)

@Immutable
data class PortalQuickLink(
  val id: String,
  val title: LocalizedText,
  val subtitle: LocalizedText,
  val url: String,
)

@Immutable
data class SchoolFacts(
  val shortName: LocalizedText,
  val fullName: LocalizedText,
  val department: LocalizedText,
  val director: String,
  val address: LocalizedText,
  val phoneDisplay: String,
  val phoneDial: String,
  val email: String,
  val instagramHandle: String,
  val instagramUrl: String,
  val websiteUrl: String,
  val studentCapacity: Int,
  val floors: Int,
  val totalAreaSqM: String,
  val landAreaHa: String,
  val geoUri: String,
)

@Immutable
data class LessonTeacherSlot(
  val teacherId: Int?,
  val teacherName: String?,
  val room: String?,
)

@Immutable
data class ClassLessonItem(
  val lessonNumber: Int,
  val timeRange: String,
  val subject: String,
  val slots: List<LessonTeacherSlot>,
)

@Immutable
data class ClassSchedule(
  val className: String,
  val shift: Int,
  val homeroomTeacher: String,
  val homeroomRoom: String,
  val days: List<List<ClassLessonItem>>,
) {
  val gradeNumber: Int
    get() = className.takeWhile { it.isDigit() }.toIntOrNull() ?: 0
}

@Immutable
data class TeacherLessonItem(
  val id: String,
  val lessonNumber: Int,
  val timeRange: String,
  val shift: Int,
  val className: String,
  val subject: String,
  val room: String?,
)

@Immutable
data class TeacherSchedule(
  val teacherId: Int,
  val teacherName: String,
  val defaultRoom: String?,
  val homeroomClass: String?,
  val days: List<List<TeacherLessonItem>>,
  val isCustom: Boolean = false,
  val phone: String? = null,
  val email: String? = null,
  val biography: String? = null,
  val fullName: String? = null,
  val experienceYears: String? = null,
  val iin: String? = null,
  val linkedUserId: String? = null,
) {
  val totalWeeklyLessons: Int
    get() = days.sumOf { it.size }

  val taughtSubjects: List<String>
    get() =
      days
        .flatten()
        .map { it.subject.trim() }
        .filter { it.isNotBlank() }
        .distinct()

  val taughtClasses: List<String>
    get() =
      days
        .flatten()
        .map { it.className.trim() }
        .filter { it.isNotBlank() }
        .distinct()

  val taughtShifts: List<Int>
    get() = days.flatten().map { it.shift }.distinct().sorted()
}


