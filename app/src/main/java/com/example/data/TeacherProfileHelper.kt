package com.example.data

import com.example.model.AppLanguage
import com.example.model.SchoolFacts
import com.example.model.TeacherSchedule

object TeacherProfileHelper {

  fun initials(teacherName: String): String {
    val parts = teacherName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
      parts.isEmpty() -> "М"
      parts.size == 1 -> parts[0].take(2).uppercase()
      else -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
    }
  }

  fun resolvedFullName(teacher: TeacherSchedule): String =
    teacher.fullName?.takeIf { it.isNotBlank() } ?: teacher.teacherName

  fun normalizeIin(raw: String): String = raw.filter { it.isDigit() }.take(12)

  fun isValidIin(raw: String): Boolean = normalizeIin(raw).length == 12

  fun maskIin(raw: String): String {
    val clean = normalizeIin(raw)
    return if (clean.length == 12) "${clean.take(6)}••••••" else ""
  }

  fun resolvedExperience(teacher: TeacherSchedule, language: AppLanguage): String? {
    val raw = teacher.experienceYears?.trim()?.takeIf { it.isNotBlank() } ?: return null
    val digitsOnly = raw.all { it.isDigit() }
    return if (digitsOnly) {
      when (language) {
        AppLanguage.KK -> "$raw жыл"
        AppLanguage.RU -> "$raw лет"
      }
    } else {
      raw
    }
  }

  fun resolvedPhone(teacher: TeacherSchedule, facts: SchoolFacts): String =
    teacher.phone?.takeIf { it.isNotBlank() } ?: facts.phoneDisplay

  fun resolvedPhoneDial(teacher: TeacherSchedule, facts: SchoolFacts): String =
    teacher.phone?.takeIf { it.isNotBlank() } ?: facts.phoneDial

  fun resolvedEmail(teacher: TeacherSchedule, facts: SchoolFacts): String =
    teacher.email?.takeIf { it.isNotBlank() } ?: facts.email

  fun hasDirectPhone(teacher: TeacherSchedule): Boolean = !teacher.phone.isNullOrBlank()

  fun hasDirectEmail(teacher: TeacherSchedule): Boolean = !teacher.email.isNullOrBlank()

  fun hasDirectIin(teacher: TeacherSchedule): Boolean = normalizeIin(teacher.iin.orEmpty()).length == 12

  fun resolvedBiography(teacher: TeacherSchedule, language: AppLanguage): String {
    teacher.biography?.takeIf { it.isNotBlank() }?.let { return it.trim() }

    val subjects = teacher.taughtSubjects
    val classes = teacher.taughtClasses
    val shifts = teacher.taughtShifts

    return when (language) {
      AppLanguage.KK -> buildKazakhBiography(teacher, subjects, classes, shifts)
      AppLanguage.RU -> buildRussianBiography(teacher, subjects, classes, shifts)
    }
  }

  private fun buildKazakhBiography(
    teacher: TeacherSchedule,
    subjects: List<String>,
    classes: List<String>,
    shifts: List<Int>,
  ): String = buildString {
    if (subjects.isNotEmpty()) {
      val subjSummary = subjects.take(4).joinToString(", ")
      append("${teacher.teacherName} — Күйкен жалпы білім беретін мектебінде $subjSummary пәндерінен сабақ беретін педагог. ")
    } else {
      append("${teacher.teacherName} — Күйкен жалпы білім беретін мектебінің педагогикалық ұжымының мүшесі. ")
    }

    if (teacher.totalWeeklyLessons > 0 && classes.isNotEmpty()) {
      val shiftLabel =
        when {
          shifts == listOf(1) -> "1-ауысымда"
          shifts == listOf(2) -> "2-ауысымда"
          else -> "1 және 2-ауысымда"
        }
      val clsPreview = classes.take(5).joinToString(", ") + if (classes.size > 5) " т.б." else ""
      append(
        "Апталық жүктемесі ${teacher.totalWeeklyLessons} сағат, $shiftLabel ${classes.size} сыныпта ($clsPreview) сабақ жүргізеді. "
      )
    }

    val room = teacher.defaultRoom?.takeIf { it.isNotBlank() }
    val homeroom = teacher.homeroomClass?.takeIf { it.isNotBlank() }
    when {
      homeroom != null && room != null ->
        append("$homeroom сыныбының сынып жетекшісі, негізгі оқу кабинеті — $room.")
      homeroom != null ->
        append("$homeroom сыныбының сынып жетекшісі қызметін атқарады.")
      room != null ->
        append("Негізгі бекітілген оқу кабинеті — $room.")
    }
  }.trim()

  private fun buildRussianBiography(
    teacher: TeacherSchedule,
    subjects: List<String>,
    classes: List<String>,
    shifts: List<Int>,
  ): String = buildString {
    if (subjects.isNotEmpty()) {
      val subjSummary = subjects.take(4).joinToString(", ")
      append("${teacher.teacherName} — преподаватель общеобразовательной школы Куйкен по дисциплинам: $subjSummary. ")
    } else {
      append("${teacher.teacherName} — педагог общеобразовательной школы Куйкен. ")
    }

    if (teacher.totalWeeklyLessons > 0 && classes.isNotEmpty()) {
      val shiftLabel =
        when {
          shifts == listOf(1) -> "в 1-ю смену"
          shifts == listOf(2) -> "во 2-ю смену"
          else -> "в 1-ю и 2-ю смены"
        }
      val clsPreview = classes.take(5).joinToString(", ") + if (classes.size > 5) " и др." else ""
      append(
        "Недельная нагрузка составляет ${teacher.totalWeeklyLessons} ч., ведет занятия $shiftLabel в ${classes.size} классах ($clsPreview). "
      )
    }

    val room = teacher.defaultRoom?.takeIf { it.isNotBlank() }
    val homeroom = teacher.homeroomClass?.takeIf { it.isNotBlank() }
    when {
      homeroom != null && room != null ->
        append("Классный руководитель $homeroom класса, основной учебный кабинет — $room.")
      homeroom != null ->
        append("Является классным руководителем $homeroom класса.")
      room != null ->
        append("Основной закрепленный кабинет — $room.")
    }
  }.trim()
}
