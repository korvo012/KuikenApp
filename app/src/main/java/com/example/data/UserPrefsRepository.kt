package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppLanguage
import com.example.model.BellPeriod
import com.example.model.ClassLessonItem
import com.example.model.ClassSchedule
import com.example.model.KuikenGeoDefaults
import com.example.model.LessonTeacherSlot
import com.example.model.LocalizedText
import com.example.model.SchoolNewsItem
import com.example.model.SchoolShift
import com.example.model.TeacherLessonItem
import com.example.model.TeacherSchedule
import android.net.Uri
import android.provider.OpenableColumns
import com.example.model.PersonalLessonSwapOverride
import com.example.model.PersonalTempLesson
import com.example.model.QmzhAccessHelper
import com.example.model.QmzhReviewStatus
import com.example.model.QmzhSerialization
import com.example.model.QmzhSubmission
import com.example.model.ShortTermPlanItem
import com.example.model.TestAttemptRecord
import com.example.model.TestWrongQuestionRecord
import com.example.model.ThemePreference
import java.io.File
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "kuiken_prefs")

data class LocalRegistrationRecord(
  val userId: String,
  val fullName: String,
  val phone: String,
  val login: String,
  val passwordHash: String,
  val email: String,
  val roleLabel: String,
  val areaName: String,
  val latitude: Double,
  val longitude: Double,
  val isLoggedIn: Boolean,
  val isAdmin: Boolean = false,
  val createdAtMillis: Long = 0L,
  val updatedAtMillis: Long = 0L,
  val passwordUpdatedAtMillis: Long = 0L,
  val birthDate: String = "",
  val gender: String = "",
  val schoolClass: String = "",
  val teachingSubject: String = "",
  val iin: String = "",
  val experienceYears: String = "",
  val linkedTeacherId: Int? = null,
)

class UserPrefsRepository(private val context: Context) {
  companion object {
    const val ADMIN_USER_ID = "local_admin"
    const val ADMIN_LOGIN = "admin"
    private const val ADMIN_PASSWORD_SHA256 =
      "c69f2271d0da4b51de5d44c732864046a14f2ecdef8157aa3e6a724d1b709d03"

    const val ZAVUCH_USER_ID = "local_zavuch"
    const val ZAVUCH_LOGIN = "zavuch@admin"
    private const val ZAVUCH_PASSWORD_SHA256 =
      "ad29b9975e2eb7322dcf18ea38f4a7483b5f91b345ef56c1e28456927571f034"

    fun verifyZavuchCredentials(login: String, rawPassword: String): Boolean {
      val cleanLogin = login.trim().lowercase()
      val cleanPass = rawPassword.trim()
      if (cleanLogin != ZAVUCH_LOGIN.lowercase() || cleanPass.isEmpty()) return false
      val input = "$cleanLogin:$cleanPass"
      val computedHex =
        MessageDigest.getInstance("SHA-256")
          .digest(input.toByteArray(Charsets.UTF_8))
          .joinToString("") { "%02x".format(it) }
      return MessageDigest.isEqual(
        computedHex.toByteArray(Charsets.UTF_8),
        ZAVUCH_PASSWORD_SHA256.toByteArray(Charsets.UTF_8),
      )
    }

    private fun builtInAdminRecord(isLoggedIn: Boolean): LocalRegistrationRecord =
      LocalRegistrationRecord(
        userId = ADMIN_USER_ID,
        fullName = "Мектеп әкімшісі (Admin)",
        phone = "+7 (729) 325-07-34",
        login = ADMIN_LOGIN,
        passwordHash = ADMIN_PASSWORD_SHA256,
        email = "kuiken2010@mail.ru",
        roleLabel = "Әкімшілік",
        areaName = "Шағырлы көшесі (Мектеп маңы)",
        latitude = KuikenGeoDefaults.SCHOOL_LAT,
        longitude = KuikenGeoDefaults.SCHOOL_LNG,
        isLoggedIn = isLoggedIn,
        isAdmin = true,
      )

    private fun builtInZavuchRecord(isLoggedIn: Boolean): LocalRegistrationRecord =
      LocalRegistrationRecord(
        userId = ZAVUCH_USER_ID,
        fullName = "Оқу ісі меңгерушісі (Завуч)",
        phone = "+7 (729) 325-07-34",
        login = ZAVUCH_LOGIN,
        passwordHash = ZAVUCH_PASSWORD_SHA256,
        email = ZAVUCH_LOGIN,
        roleLabel = "Завуч",
        areaName = "Шағырлы көшесі (Мектеп маңы)",
        latitude = KuikenGeoDefaults.SCHOOL_LAT,
        longitude = KuikenGeoDefaults.SCHOOL_LNG,
        isLoggedIn = isLoggedIn,
        isAdmin = false,
      )

    fun normalizePhone(raw: String): String {
      val digits = raw.filter { it.isDigit() }
      return when {
        digits.length == 11 && digits.startsWith("8") -> "7" + digits.drop(1)
        digits.length == 10 -> "7$digits"
        else -> digits
      }
    }

    fun maskEmail(email: String): String {
      val trimmed = email.trim()
      val atIdx = trimmed.indexOf('@')
      if (atIdx <= 0) return ""
      val local = trimmed.substring(0, atIdx)
      val domain = trimmed.substring(atIdx)
      val prefix = local.take(2)
      return "$prefix***$domain"
    }

    fun maskPhone(phone: String): String {
      val digits = phone.filter { it.isDigit() }
      if (digits.length < 4) return ""
      val tail = digits.takeLast(4)
      val lead = if (digits.length >= 10) "+${digits.first()} ***" else "***"
      return "$lead ** $tail"
    }

    fun findAccountByIdentifier(
      accounts: List<LocalRegistrationRecord>,
      identifier: String,
    ): LocalRegistrationRecord? {
      val clean = identifier.trim()
      if (clean.isBlank() ||
        clean.equals(ADMIN_LOGIN, ignoreCase = true) ||
        clean.equals(ZAVUCH_LOGIN, ignoreCase = true)
      ) {
        return null
      }
      val normPhone = normalizePhone(clean)
      return accounts.firstOrNull { acc ->
        if (acc.userId == ADMIN_USER_ID ||
          acc.userId == ZAVUCH_USER_ID ||
          acc.isAdmin ||
          acc.login.equals(ADMIN_LOGIN, ignoreCase = true) ||
          acc.login.equals(ZAVUCH_LOGIN, ignoreCase = true)
        ) {
          return@firstOrNull false
        }
        acc.login.equals(clean, ignoreCase = true) ||
          (acc.email.isNotBlank() && acc.email.equals(clean, ignoreCase = true)) ||
          (normPhone.length >= 7 && normalizePhone(acc.phone) == normPhone) ||
          (clean.filter { it.isDigit() }.length == 12 &&
            TeacherProfileHelper.normalizeIin(acc.iin) == clean.filter { it.isDigit() })
      }
    }

    /**
     * Pure merge function when two accounts share the same valid 12-digit IIN (ЖСН).
     * Combines non-blank contact/profile fields while preserving the primary account userId.
     */
    fun mergeTwoLocalRecordsByIin(
      existing: LocalRegistrationRecord,
      incoming: LocalRegistrationRecord,
    ): LocalRegistrationRecord {
      val cleanIin =
        TeacherProfileHelper.normalizeIin(incoming.iin)
          .takeIf { it.length == 12 }
          ?: TeacherProfileHelper.normalizeIin(existing.iin)
      val mergedSubject =
        incoming.teachingSubject.trim().ifBlank { existing.teachingSubject.trim() }
      val mergedRole =
        when {
          incoming.roleLabel.contains("Мұғалім", ignoreCase = true) ||
            incoming.roleLabel.contains("Учител", ignoreCase = true) -> incoming.roleLabel.trim()
          existing.roleLabel.isNotBlank() -> existing.roleLabel.trim()
          else -> incoming.roleLabel.trim()
        }
      return existing.copy(
        fullName = incoming.fullName.trim().ifBlank { existing.fullName },
        phone = incoming.phone.trim().ifBlank { existing.phone },
        login = existing.login.ifBlank { incoming.login },
        passwordHash = existing.passwordHash.ifBlank { incoming.passwordHash },
        email = incoming.email.trim().ifBlank { existing.email },
        roleLabel = mergedRole,
        areaName = incoming.areaName.trim().ifBlank { existing.areaName },
        latitude = if (incoming.latitude != 0.0) incoming.latitude else existing.latitude,
        longitude = if (incoming.longitude != 0.0) incoming.longitude else existing.longitude,
        isLoggedIn = true,
        updatedAtMillis = maxOf(existing.updatedAtMillis, incoming.updatedAtMillis),
        passwordUpdatedAtMillis =
          maxOf(existing.passwordUpdatedAtMillis, incoming.passwordUpdatedAtMillis),
        birthDate = incoming.birthDate.trim().ifBlank { existing.birthDate },
        gender = incoming.gender.trim().ifBlank { existing.gender },
        schoolClass = incoming.schoolClass.trim().ifBlank { existing.schoolClass },
        teachingSubject = mergedSubject,
        iin = cleanIin,
        experienceYears = incoming.experienceYears.trim().ifBlank { existing.experienceYears },
        linkedTeacherId = incoming.linkedTeacherId ?: existing.linkedTeacherId,
      )
    }

    fun serializeTestHistory(list: List<TestAttemptRecord>): String =
      JSONArray()
        .apply {
          list.forEach { r ->
            put(
              JSONObject().apply {
                put("id", r.id)
                put("userId", r.userId)
                put("sectionId", r.sectionId)
                put("sectionTitleKk", r.sectionTitleKk)
                put("sectionTitleRu", r.sectionTitleRu)
                put("variantNumber", r.variantNumber)
                put("totalQuestions", r.totalQuestions)
                put("answeredCount", r.answeredCount)
                put("correctCount", r.correctCount)
                put("earnedScore", r.earnedScore)
                put("maxScore", r.maxScore)
                put("durationSeconds", r.durationSeconds)
                put("submittedAtMillis", r.submittedAtMillis)
                put(
                  "wrongQuestions",
                  JSONArray().apply {
                    r.wrongQuestions.forEach { w ->
                      put(
                        JSONObject().apply {
                          put("questionNumber", w.questionNumber)
                          put("questionText", w.questionText)
                          put("selectedOptionIndex", w.selectedOptionIndex)
                          put("selectedOptionText", w.selectedOptionText)
                          put("correctOptionIndex", w.correctOptionIndex)
                          put("correctOptionText", w.correctOptionText)
                          put("selectedSummaryText", w.selectedSummaryText)
                          put("correctSummaryText", w.correctSummaryText)
                          put("earnedPoints", w.earnedPoints)
                          put("maxPoints", w.maxPoints)
                        }
                      )
                    }
                  },
                )
              }
            )
          }
        }
        .toString()

    fun parseTestHistory(raw: String?): List<TestAttemptRecord> {
      if (raw.isNullOrBlank()) return emptyList()
      return try {
        val arr = JSONArray(raw)
        buildList {
          for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val wrongArr = o.optJSONArray("wrongQuestions")
            val wrongList =
              if (wrongArr != null) {
                buildList {
                  for (j in 0 until wrongArr.length()) {
                    val wo = wrongArr.getJSONObject(j)
                    add(
                      TestWrongQuestionRecord(
                        questionNumber = wo.optInt("questionNumber", j + 1),
                        questionText = wo.optString("questionText", ""),
                        selectedOptionIndex = wo.optInt("selectedOptionIndex", -1),
                        selectedOptionText = wo.optString("selectedOptionText", ""),
                        correctOptionIndex = wo.optInt("correctOptionIndex", 0),
                        correctOptionText = wo.optString("correctOptionText", ""),
                        selectedSummaryText = wo.optString("selectedSummaryText", ""),
                        correctSummaryText = wo.optString("correctSummaryText", ""),
                        earnedPoints = wo.optInt("earnedPoints", 0),
                        maxPoints = wo.optInt("maxPoints", 1),
                      )
                    )
                  }
                }
              } else {
                emptyList()
              }
            val totalQs = o.optInt("totalQuestions", 0)
            val correctCnt = o.optInt("correctCount", 0)
            add(
              TestAttemptRecord(
                id = o.getString("id"),
                userId = o.optString("userId", ""),
                sectionId = o.optString("sectionId", ""),
                sectionTitleKk = o.optString("sectionTitleKk", ""),
                sectionTitleRu = o.optString("sectionTitleRu", ""),
                variantNumber = o.optInt("variantNumber", 1),
                totalQuestions = totalQs,
                answeredCount = o.optInt("answeredCount", 0),
                correctCount = correctCnt,
                wrongQuestions = wrongList,
                durationSeconds = o.optInt("durationSeconds", 0),
                submittedAtMillis = o.optLong("submittedAtMillis", 0L),
                earnedScore = o.optInt("earnedScore", correctCnt),
                maxScore = o.optInt("maxScore", totalQs),
              )
            )
          }
        }
      } catch (_: Exception) {
        emptyList()
      }
    }
  }

  private object Keys {
    val LANGUAGE = stringPreferencesKey("app_language")
    val THEME = stringPreferencesKey("theme_preference")
    val LOCAL_REG = stringPreferencesKey("local_registration_json")
    val LOCAL_ACCOUNTS = stringPreferencesKey("local_accounts_json")
    val ACTIVE_LOCAL_UID = stringPreferencesKey("active_local_uid")
    val CUSTOM_FIRST_SHIFT = stringPreferencesKey("custom_first_shift_json")
    val CUSTOM_SECOND_SHIFT = stringPreferencesKey("custom_second_shift_json")
    val CUSTOM_NEWS = stringPreferencesKey("custom_news_json")
    val CUSTOM_TEACHERS = stringPreferencesKey("custom_teachers_json")
    val CUSTOM_CLASS_SCHEDULES = stringPreferencesKey("custom_class_schedules_json")
    val REMINDERS_ENABLED = booleanPreferencesKey("lesson_reminders_enabled")
    val SELECTED_TEACHER_ID = intPreferencesKey("selected_widget_teacher_id")
    val LOCK_SCREEN_WIDGET_ENABLED = booleanPreferencesKey("lock_screen_widget_enabled")
    val SELECTED_CLASS_NAME = stringPreferencesKey("selected_class_name")
    val CUSTOM_FACEBOOK_PAGE_ID = stringPreferencesKey("custom_facebook_page_id")
    val CUSTOM_FACEBOOK_TOKEN = stringPreferencesKey("custom_facebook_token")
    val TEST_HISTORY_JSON = stringPreferencesKey("test_history_json")
    val NON_ADMIN_PURGE_V1 = booleanPreferencesKey("non_admin_purge_v1_done")
    val CLOUD_NON_ADMIN_PURGE_V1 = booleanPreferencesKey("cloud_non_admin_purge_v1_done")
    val ACTIVE_WIDGET_USER_ID = stringPreferencesKey("active_widget_user_id")
    val PERSONAL_TEMP_LESSONS_JSON = stringPreferencesKey("personal_temp_lessons_json")
    val PERSONAL_SWAPS_JSON = stringPreferencesKey("personal_swaps_json")
    val KMZH_PLANS_JSON = stringPreferencesKey("kmzh_plans_json")
    val PERSONAL_TEACHER_MAP_JSON = stringPreferencesKey("personal_teacher_by_user_json")
    val LOCK_SCREEN_DAY_OFFSET = intPreferencesKey("lock_screen_day_offset")
    val QMZH_SUBMISSIONS_JSON = stringPreferencesKey("qmzh_submissions_json")
    val QMZH_NOTIFIED_REVIEWS_JSON = stringPreferencesKey("qmzh_notified_reviews_json")
    val QMZH_RESET_V1_DONE = booleanPreferencesKey("qmzh_reset_v1_done")
    val ZAVUCH_PANEL_UNLOCKED = booleanPreferencesKey("zavuch_panel_unlocked")
  }

  val languageFlow: Flow<AppLanguage> =
    context.dataStore.data.map { prefs ->
      when (prefs[Keys.LANGUAGE]) {
        AppLanguage.RU.code -> AppLanguage.RU
        else -> AppLanguage.KK
      }
    }

  val themePreferenceFlow: Flow<ThemePreference> =
    context.dataStore.data.map { prefs ->
      when (prefs[Keys.THEME]) {
        ThemePreference.SYSTEM.key -> ThemePreference.SYSTEM
        ThemePreference.DARK.key -> ThemePreference.DARK
        else -> ThemePreference.LIGHT
      }
    }

  val allLocalAccountsFlow: Flow<List<LocalRegistrationRecord>> =
    context.dataStore.data
      .map { prefs ->
        if (prefs[Keys.NON_ADMIN_PURGE_V1] != true) {
          emptyList()
        } else {
          readAllAccountsFromPrefs(prefs)
        }
      }
      .flowOn(Dispatchers.Default)

  val localRegistrationFlow: Flow<LocalRegistrationRecord?> =
    context.dataStore.data
      .map { prefs ->
        val activeUid = prefs[Keys.ACTIVE_LOCAL_UID]
        if (activeUid == ADMIN_USER_ID) {
          return@map builtInAdminRecord(isLoggedIn = true)
        }
        if (activeUid == ZAVUCH_USER_ID) {
          return@map builtInZavuchRecord(isLoggedIn = true)
        }
        if (prefs[Keys.NON_ADMIN_PURGE_V1] != true) {
          return@map null
        }
        val accounts = readAllAccountsFromPrefs(prefs)
        if (!activeUid.isNullOrBlank()) {
          return@map accounts.firstOrNull { it.userId == activeUid }?.copy(isLoggedIn = true)
        }
        val legacy = prefs[Keys.LOCAL_REG]?.let { parseRecord(it) }
        if (legacy != null && legacy.isLoggedIn) legacy else accounts.lastOrNull()?.copy(isLoggedIn = false)
      }
      .flowOn(Dispatchers.Default)

  val isAdminFlow: Flow<Boolean> =
    context.dataStore.data.map { prefs -> prefs[Keys.ACTIVE_LOCAL_UID] == ADMIN_USER_ID }

  val isZavuchAccountFlow: Flow<Boolean> =
    context.dataStore.data.map { prefs -> prefs[Keys.ACTIVE_LOCAL_UID] == ZAVUCH_USER_ID }

  val zavuchPanelUnlockedFlow: Flow<Boolean> =
    context.dataStore.data.map { prefs ->
      prefs[Keys.ZAVUCH_PANEL_UNLOCKED] == true || prefs[Keys.ACTIVE_LOCAL_UID] == ZAVUCH_USER_ID
    }

  suspend fun setZavuchPanelUnlocked(unlocked: Boolean) {
    context.dataStore.edit { prefs ->
      if (unlocked) {
        prefs[Keys.ZAVUCH_PANEL_UNLOCKED] = true
      } else {
        prefs.remove(Keys.ZAVUCH_PANEL_UNLOCKED)
      }
    }
  }

  val isCloudNonAdminPurgeDoneFlow: Flow<Boolean> =
    context.dataStore.data.map { prefs -> prefs[Keys.CLOUD_NON_ADMIN_PURGE_V1] == true }

  val customFirstShiftFlow: Flow<List<BellPeriod>?> =
    context.dataStore.data
      .map { prefs -> prefs[Keys.CUSTOM_FIRST_SHIFT]?.let { parseBellList(it, SchoolShift.FIRST) } }
      .flowOn(Dispatchers.Default)

  val customSecondShiftFlow: Flow<List<BellPeriod>?> =
    context.dataStore.data
      .map { prefs -> prefs[Keys.CUSTOM_SECOND_SHIFT]?.let { parseBellList(it, SchoolShift.SECOND) } }
      .flowOn(Dispatchers.Default)

  val customNewsFlow: Flow<List<SchoolNewsItem>?> =
    context.dataStore.data
      .map { prefs -> prefs[Keys.CUSTOM_NEWS]?.let { parseNewsList(it) } }
      .flowOn(Dispatchers.Default)

  val customTeachersFlow: Flow<List<TeacherSchedule>?> =
    context.dataStore.data
      .map { prefs -> prefs[Keys.CUSTOM_TEACHERS]?.let { parseTeacherScheduleList(it) } }
      .flowOn(Dispatchers.Default)

  val customClassSchedulesFlow: Flow<List<ClassSchedule>?> =
    context.dataStore.data
      .map { prefs -> prefs[Keys.CUSTOM_CLASS_SCHEDULES]?.let { parseClassScheduleList(it) } }
      .flowOn(Dispatchers.Default)

  val remindersEnabledFlow: Flow<Boolean> =
    context.dataStore.data.map { prefs -> prefs[Keys.REMINDERS_ENABLED] ?: false }

  val selectedTeacherIdFlow: Flow<Int?> =
    context.dataStore.data.map { prefs ->
      val v = prefs[Keys.SELECTED_TEACHER_ID]
      if (v != null && v > 0) v else null
    }

  val lockScreenWidgetEnabledFlow: Flow<Boolean> =
    context.dataStore.data.map { prefs -> prefs[Keys.LOCK_SCREEN_WIDGET_ENABLED] ?: false }

  val selectedClassNameFlow: Flow<String?> =
    context.dataStore.data.map { prefs -> prefs[Keys.SELECTED_CLASS_NAME]?.takeIf { it.isNotBlank() } }

  val customFacebookPageIdFlow: Flow<String> =
    context.dataStore.data.map { prefs -> prefs[Keys.CUSTOM_FACEBOOK_PAGE_ID].orEmpty() }

  val customFacebookTokenFlow: Flow<String> =
    context.dataStore.data.map { prefs -> prefs[Keys.CUSTOM_FACEBOOK_TOKEN].orEmpty() }

  val testHistoryFlow: Flow<List<TestAttemptRecord>> =
    context.dataStore.data
      .map { prefs -> parseTestHistory(prefs[Keys.TEST_HISTORY_JSON]) }
      .flowOn(Dispatchers.Default)

  val activeWidgetUserIdFlow: Flow<String?> =
    context.dataStore.data.map { prefs ->
      prefs[Keys.ACTIVE_WIDGET_USER_ID]?.takeIf { it.isNotBlank() }
        ?: prefs[Keys.ACTIVE_LOCAL_UID]?.takeIf { it.isNotBlank() }
    }

  val personalTempLessonsFlow: Flow<List<PersonalTempLesson>> =
    context.dataStore.data
      .map { prefs -> PersonalScheduleHelper.parseTempLessons(prefs[Keys.PERSONAL_TEMP_LESSONS_JSON]) }
      .flowOn(Dispatchers.Default)

  val personalLessonSwapsFlow: Flow<List<PersonalLessonSwapOverride>> =
    context.dataStore.data
      .map { prefs -> PersonalScheduleHelper.parsePersonalSwaps(prefs[Keys.PERSONAL_SWAPS_JSON]) }
      .flowOn(Dispatchers.Default)

  val shortTermPlansFlow: Flow<List<ShortTermPlanItem>> =
    context.dataStore.data
      .map { prefs -> PersonalScheduleHelper.parseShortTermPlans(prefs[Keys.KMZH_PLANS_JSON]) }
      .flowOn(Dispatchers.Default)

  val personalTeacherByUserFlow: Flow<Map<String, Int>> =
    context.dataStore.data
      .map { prefs -> PersonalScheduleHelper.parsePersonalTeacherMap(prefs[Keys.PERSONAL_TEACHER_MAP_JSON]) }
      .flowOn(Dispatchers.Default)

  val lockScreenDayOffsetFlow: Flow<Int> =
    context.dataStore.data.map { prefs -> prefs[Keys.LOCK_SCREEN_DAY_OFFSET] ?: 0 }

  val qmzhSubmissionsFlow: Flow<List<QmzhSubmission>> =
    context.dataStore.data
      .map { prefs -> QmzhSerialization.parseSubmissions(prefs[Keys.QMZH_SUBMISSIONS_JSON]) }
      .flowOn(Dispatchers.Default)

  suspend fun setLanguage(language: AppLanguage) {
    context.dataStore.edit { prefs -> prefs[Keys.LANGUAGE] = language.code }
  }

  suspend fun setThemePreference(preference: ThemePreference) {
    context.dataStore.edit { prefs -> prefs[Keys.THEME] = preference.key }
  }

  suspend fun setRemindersEnabled(enabled: Boolean) {
    context.dataStore.edit { prefs -> prefs[Keys.REMINDERS_ENABLED] = enabled }
  }

  suspend fun setLockScreenWidgetEnabled(enabled: Boolean) {
    context.dataStore.edit { prefs ->
      prefs[Keys.LOCK_SCREEN_WIDGET_ENABLED] = enabled
      if (!enabled) prefs[Keys.LOCK_SCREEN_DAY_OFFSET] = 0
    }
  }

  suspend fun stepLockScreenDayOffset(delta: Int): Int {
    var updated = 0
    context.dataStore.edit { prefs ->
      val current = prefs[Keys.LOCK_SCREEN_DAY_OFFSET] ?: 0
      updated = (current + delta).coerceIn(-60, 60)
      prefs[Keys.LOCK_SCREEN_DAY_OFFSET] = updated
    }
    return updated
  }

  suspend fun resetLockScreenDayOffset() {
    context.dataStore.edit { prefs -> prefs[Keys.LOCK_SCREEN_DAY_OFFSET] = 0 }
  }

  suspend fun setPersonalTeacherForUser(userId: String, teacherId: Int?) {
    val cleanUid = userId.trim()
    if (cleanUid.isBlank()) return
    context.dataStore.edit { prefs ->
      val map =
        PersonalScheduleHelper.parsePersonalTeacherMap(prefs[Keys.PERSONAL_TEACHER_MAP_JSON])
          .toMutableMap()
      if (teacherId == null || teacherId <= 0) {
        map.remove(cleanUid)
      } else {
        map[cleanUid] = teacherId
        prefs[Keys.SELECTED_TEACHER_ID] = teacherId
      }
      prefs[Keys.PERSONAL_TEACHER_MAP_JSON] =
        PersonalScheduleHelper.serializePersonalTeacherMap(map)

      // Also update linkedTeacherId on matching local registration account if present
      val accounts = readAllAccountsFromPrefs(prefs).toMutableList()
      val idx = accounts.indexOfFirst { it.userId == cleanUid }
      if (idx >= 0) {
        val updatedAcc = accounts[idx].copy(linkedTeacherId = teacherId)
        accounts[idx] = updatedAcc
        prefs[Keys.LOCAL_ACCOUNTS] = serializeAccounts(accounts)
        if (prefs[Keys.ACTIVE_LOCAL_UID] == cleanUid) {
          prefs[Keys.LOCAL_REG] = serializeRecord(updatedAcc)
        }
      }
    }
  }

  suspend fun setSelectedClassName(className: String) {
    val trimmed = className.trim()
    if (trimmed.isBlank()) return
    context.dataStore.edit { prefs -> prefs[Keys.SELECTED_CLASS_NAME] = trimmed }
  }

  suspend fun setSelectedTeacherId(teacherId: Int?) {
    context.dataStore.edit { prefs ->
      if (teacherId == null) prefs.remove(Keys.SELECTED_TEACHER_ID)
      else prefs[Keys.SELECTED_TEACHER_ID] = teacherId
    }
  }

  suspend fun saveFacebookCredentials(pageIdInput: String, tokenInput: String) {
    val cleanPageId =
      SchoolRepository.extractFacebookPageSlug(pageIdInput).ifBlank { pageIdInput.trim() }
    val cleanToken = tokenInput.trim()
    context.dataStore.edit { prefs ->
      if (cleanPageId.isNotBlank()) prefs[Keys.CUSTOM_FACEBOOK_PAGE_ID] = cleanPageId
      else prefs.remove(Keys.CUSTOM_FACEBOOK_PAGE_ID)

      if (cleanToken.isNotBlank()) prefs[Keys.CUSTOM_FACEBOOK_TOKEN] = cleanToken
      else prefs.remove(Keys.CUSTOM_FACEBOOK_TOKEN)
    }
  }

  suspend fun clearFacebookCredentials() {
    context.dataStore.edit { prefs ->
      prefs.remove(Keys.CUSTOM_FACEBOOK_PAGE_ID)
      prefs.remove(Keys.CUSTOM_FACEBOOK_TOKEN)
    }
  }

  suspend fun saveLocalRegistration(
    fullName: String,
    phone: String,
    login: String,
    rawPassword: String,
    email: String,
    roleLabel: String,
    areaName: String,
    latitude: Double,
    longitude: Double,
    birthDate: String = "",
    gender: String = "",
    schoolClass: String = "",
    teachingSubject: String = "",
    iin: String = "",
    experienceYears: String = "",
    linkedTeacherId: Int? = null,
    onMergedNotice: ((Boolean) -> Unit)? = null,
  ): Result<LocalRegistrationRecord> {
    val cleanLogin = login.trim()
    val cleanEmail = email.trim()
    val normPhone = normalizePhone(phone)
    val cleanIin = TeacherProfileHelper.normalizeIin(iin)
    if (cleanLogin.equals(ADMIN_LOGIN, ignoreCase = true) ||
      cleanLogin.equals(ZAVUCH_LOGIN, ignoreCase = true)
    ) {
      return Result.failure(IllegalArgumentException("RESERVED_ADMIN_LOGIN"))
    }
    val existingList = allLocalAccountsFlow.first().toMutableList()
    val iinMatchIdx =
      if (cleanIin.length == 12) {
        existingList.indexOfFirst { TeacherProfileHelper.normalizeIin(it.iin) == cleanIin }
      } else {
        -1
      }
    val matchedExisting = if (iinMatchIdx >= 0) existingList[iinMatchIdx] else null

    // Only reject duplicate login/phone/email if owned by a DIFFERENT account (not the JSN-matched account)
    if (
      existingList.any {
        it.userId != matchedExisting?.userId && it.login.equals(cleanLogin, ignoreCase = true)
      }
    ) {
      return Result.failure(IllegalStateException("DUPLICATE_LOGIN"))
    }
    if (
      normPhone.length >= 7 &&
        existingList.any {
          it.userId != matchedExisting?.userId && normalizePhone(it.phone) == normPhone
        }
    ) {
      return Result.failure(IllegalStateException("DUPLICATE_PHONE"))
    }
    if (
      cleanEmail.isNotBlank() &&
        (cleanEmail.equals(KuikenGeoDefaults.ADMIN_EMAIL, ignoreCase = true) ||
          cleanEmail.equals("kuiken2010@mail.ru", ignoreCase = true) ||
          existingList.any {
            it.userId != matchedExisting?.userId && it.email.trim().equals(cleanEmail, ignoreCase = true)
          })
    ) {
      return Result.failure(IllegalStateException("DUPLICATE_EMAIL"))
    }

    val now = System.currentTimeMillis()
    val incomingRecord =
      LocalRegistrationRecord(
        userId = matchedExisting?.userId ?: "local_${cleanLogin.lowercase()}",
        fullName = fullName.trim(),
        phone = phone.trim(),
        login = cleanLogin,
        passwordHash =
          if (rawPassword.isNotBlank()) hashPassword(cleanLogin, rawPassword.trim())
          else matchedExisting?.passwordHash.orEmpty(),
        email = cleanEmail,
        roleLabel = roleLabel.trim(),
        areaName = areaName.trim(),
        latitude = latitude,
        longitude = longitude,
        isLoggedIn = true,
        isAdmin = false,
        createdAtMillis = matchedExisting?.createdAtMillis ?: now,
        updatedAtMillis = now,
        passwordUpdatedAtMillis =
          if (rawPassword.isNotBlank() && matchedExisting != null) now
          else matchedExisting?.passwordUpdatedAtMillis ?: 0L,
        birthDate = birthDate.trim(),
        gender = gender.trim(),
        schoolClass = schoolClass.trim(),
        teachingSubject = teachingSubject.trim(),
        iin = cleanIin,
        experienceYears = experienceYears.trim(),
        linkedTeacherId = linkedTeacherId,
      )

    val finalRecord: LocalRegistrationRecord
    val didMerge: Boolean
    if (matchedExisting != null) {
      val mergedBase = mergeTwoLocalRecordsByIin(matchedExisting, incomingRecord)
      // Update passwordHash & login if user entered a new login/password during merge
      finalRecord =
        if (rawPassword.isNotBlank()) {
          mergedBase.copy(
            login = cleanLogin,
            passwordHash = hashPassword(cleanLogin, rawPassword.trim()),
            passwordUpdatedAtMillis = now,
          )
        } else {
          mergedBase
        }
      existingList[iinMatchIdx] = finalRecord
      didMerge = true
    } else {
      finalRecord = incomingRecord
      existingList.add(finalRecord)
      didMerge = false
    }

    context.dataStore.edit { prefs ->
      prefs[Keys.NON_ADMIN_PURGE_V1] = true
      prefs[Keys.LOCAL_ACCOUNTS] = serializeAccounts(existingList)
      prefs[Keys.LOCAL_REG] = serializeRecord(finalRecord)
      prefs[Keys.ACTIVE_LOCAL_UID] = finalRecord.userId
    }
    onMergedNotice?.invoke(didMerge)
    return Result.success(finalRecord)
  }

  suspend fun updateExistingLocalProfile(
    userId: String,
    fullName: String,
    phone: String,
    email: String,
    roleLabel: String,
    areaName: String,
    latitude: Double,
    longitude: Double,
    birthDate: String,
    gender: String,
    schoolClass: String,
    teachingSubject: String,
    iin: String,
    experienceYears: String,
  ): Result<LocalRegistrationRecord> {
    val cleanEmail = email.trim()
    val normPhone = normalizePhone(phone)
    val cleanIin = TeacherProfileHelper.normalizeIin(iin)
    val existingList = allLocalAccountsFlow.first().toMutableList()
    val idx = existingList.indexOfFirst { it.userId == userId }
    if (idx < 0) {
      return Result.failure(IllegalStateException("ACCOUNT_NOT_FOUND"))
    }
    val existing = existingList[idx]

    if (
      normPhone.length >= 7 &&
        existingList.any {
          it.userId != existing.userId && normalizePhone(it.phone) == normPhone
        }
    ) {
      return Result.failure(IllegalStateException("DUPLICATE_PHONE"))
    }
    if (
      cleanEmail.isNotBlank() &&
        (cleanEmail.equals(KuikenGeoDefaults.ADMIN_EMAIL, ignoreCase = true) ||
          cleanEmail.equals("kuiken2010@mail.ru", ignoreCase = true) ||
          existingList.any {
            it.userId != existing.userId &&
              it.email.trim().equals(cleanEmail, ignoreCase = true)
          })
    ) {
      return Result.failure(IllegalStateException("DUPLICATE_EMAIL"))
    }

    val updated =
      existing.copy(
        fullName = fullName.trim(),
        phone = phone.trim(),
        // Registered login is strictly preserved and cannot be modified
        login = existing.login,
        email = cleanEmail,
        roleLabel = roleLabel.trim(),
        areaName = areaName.trim(),
        latitude = latitude,
        longitude = longitude,
        birthDate = birthDate.trim(),
        gender = gender.trim(),
        schoolClass = schoolClass.trim(),
        teachingSubject = teachingSubject.trim(),
        iin = cleanIin,
        experienceYears = experienceYears.trim(),
        updatedAtMillis = System.currentTimeMillis(),
      )
    existingList[idx] = updated

    context.dataStore.edit { prefs ->
      prefs[Keys.LOCAL_ACCOUNTS] = serializeAccounts(existingList)
      if (prefs[Keys.ACTIVE_LOCAL_UID] == updated.userId) {
        prefs[Keys.LOCAL_REG] = serializeRecord(updated)
      }
    }
    return Result.success(updated)
  }

  /**
   * Merges any duplicate local accounts sharing the same valid 12-digit IIN, re-attributing test history,
   * and binds linkedTeacherId onto matching local account(s).
   */
  suspend fun linkAndMergeAccountsByIin(
    iin: String,
    teacherId: Int,
    teacherFullName: String? = null,
    teacherPhone: String? = null,
    teacherEmail: String? = null,
    teacherExperience: String? = null,
  ): Boolean {
    val cleanIin = TeacherProfileHelper.normalizeIin(iin)
    if (cleanIin.length != 12) return false
    var mergedHappened = false
    context.dataStore.edit { prefs ->
      val all = readAllAccountsFromPrefs(prefs).toMutableList()
      val matching =
        all.filter {
          TeacherProfileHelper.normalizeIin(it.iin) == cleanIin || it.linkedTeacherId == teacherId
        }
      if (matching.isEmpty()) return@edit

      val primary =
        matching.firstOrNull { it.userId == prefs[Keys.ACTIVE_LOCAL_UID] } ?: matching.first()
      var unified = primary
      matching.forEach { other ->
        if (other.userId != primary.userId) {
          unified = mergeTwoLocalRecordsByIin(unified, other)
          mergedHappened = true
        }
      }
      unified =
        unified.copy(
          fullName = teacherFullName?.takeIf { it.isNotBlank() } ?: unified.fullName,
          phone = teacherPhone?.takeIf { it.isNotBlank() } ?: unified.phone,
          email = teacherEmail?.takeIf { it.isNotBlank() } ?: unified.email,
          experienceYears = teacherExperience?.takeIf { it.isNotBlank() } ?: unified.experienceYears,
          iin = cleanIin,
          linkedTeacherId = teacherId,
          updatedAtMillis = System.currentTimeMillis(),
        )

      val removedIds = matching.map { it.userId }.filter { it != unified.userId }.toSet()
      val remaining = all.filterNot { it.userId in removedIds }.map {
        if (it.userId == unified.userId) unified else it
      }

      if (removedIds.isNotEmpty()) {
        val currentHistory = parseTestHistory(prefs[Keys.TEST_HISTORY_JSON])
        val migratedHistory =
          currentHistory.map { rec ->
            if (rec.userId in removedIds) rec.copy(userId = unified.userId) else rec
          }
        prefs[Keys.TEST_HISTORY_JSON] = serializeTestHistory(migratedHistory)
      }

      prefs[Keys.LOCAL_ACCOUNTS] = serializeAccounts(remaining)
      val activeUid = prefs[Keys.ACTIVE_LOCAL_UID]
      if (activeUid == unified.userId || (activeUid != null && activeUid in removedIds)) {
        prefs[Keys.ACTIVE_LOCAL_UID] = unified.userId
        prefs[Keys.LOCAL_REG] = serializeRecord(unified.copy(isLoggedIn = true))
      }
    }
    return mergedHappened
  }

  suspend fun updateLocalAccountTeacherFields(
    userId: String,
    iin: String,
    experienceYears: String,
    linkedTeacherId: Int?,
  ) {
    context.dataStore.edit { prefs ->
      val all = readAllAccountsFromPrefs(prefs).toMutableList()
      val idx = all.indexOfFirst { it.userId == userId }
      if (idx < 0) return@edit
      val cur = all[idx]
      val updated =
        cur.copy(
          iin = TeacherProfileHelper.normalizeIin(iin).ifBlank { cur.iin },
          experienceYears = experienceYears.trim().ifBlank { cur.experienceYears },
          linkedTeacherId = linkedTeacherId ?: cur.linkedTeacherId,
          updatedAtMillis = System.currentTimeMillis(),
        )
      all[idx] = updated
      prefs[Keys.LOCAL_ACCOUNTS] = serializeAccounts(all)
      if (prefs[Keys.ACTIVE_LOCAL_UID] == userId) {
        prefs[Keys.LOCAL_REG] = serializeRecord(updated.copy(isLoggedIn = true))
      }
    }
  }

  suspend fun purgeNonAdminAccountsOnUpgradeIfNeeded() {
    context.dataStore.edit { prefs ->
      if (prefs[Keys.NON_ADMIN_PURGE_V1] == true) return@edit
      clearNonAdminPrefsInPlace(prefs)
      prefs[Keys.NON_ADMIN_PURGE_V1] = true
    }
  }

  suspend fun deleteAllNonAdminLocalAccounts() {
    context.dataStore.edit { prefs ->
      clearNonAdminPrefsInPlace(prefs)
      prefs[Keys.NON_ADMIN_PURGE_V1] = true
    }
  }

  suspend fun markCloudNonAdminPurgeDone() {
    context.dataStore.edit { prefs ->
      prefs[Keys.CLOUD_NON_ADMIN_PURGE_V1] = true
    }
  }

  private fun clearNonAdminPrefsInPlace(prefs: androidx.datastore.preferences.core.MutablePreferences) {
    prefs.remove(Keys.LOCAL_ACCOUNTS)
    val legacy = prefs[Keys.LOCAL_REG]?.let { parseRecord(it) }
    if (legacy == null || !legacy.isAdmin) {
      prefs.remove(Keys.LOCAL_REG)
    }
    val activeUid = prefs[Keys.ACTIVE_LOCAL_UID]
    if (!activeUid.isNullOrBlank() && activeUid != ADMIN_USER_ID) {
      prefs.remove(Keys.ACTIVE_LOCAL_UID)
    }
  }

  suspend fun loginLocal(login: String, rawPassword: String): Boolean {
    val cleanLogin = login.trim()
    val cleanPass = rawPassword.trim()
    if (cleanLogin.equals(ADMIN_LOGIN, ignoreCase = true)) {
      val prefsSnapshot = context.dataStore.data.first()
      val purged = prefsSnapshot[Keys.NON_ADMIN_PURGE_V1] == true
      val activeUid = prefsSnapshot[Keys.ACTIVE_LOCAL_UID]
      val legacyActive =
        purged &&
          prefsSnapshot[Keys.LOCAL_REG]?.let { parseRecord(it) }?.let { it.isLoggedIn && !it.isAdmin } == true
      if ((!activeUid.isNullOrBlank() && activeUid != ADMIN_USER_ID) || legacyActive) {
        return false
      }
      if (hashPassword(ADMIN_LOGIN, cleanPass) == ADMIN_PASSWORD_SHA256) {
        context.dataStore.edit { prefs -> prefs[Keys.ACTIVE_LOCAL_UID] = ADMIN_USER_ID }
        return true
      }
      return false
    }
    if (cleanLogin.equals(ZAVUCH_LOGIN, ignoreCase = true)) {
      if (verifyZavuchCredentials(cleanLogin, cleanPass)) {
        context.dataStore.edit { prefs -> prefs[Keys.ACTIVE_LOCAL_UID] = ZAVUCH_USER_ID }
        return true
      }
      return false
    }

    val accounts = allLocalAccountsFlow.first()
    val matched =
      findAccountByIdentifier(accounts, cleanLogin)?.takeIf { acc ->
        acc.passwordHash == hashPassword(acc.login, cleanPass)
      } ?: return false

    context.dataStore.edit { prefs ->
      prefs[Keys.ACTIVE_LOCAL_UID] = matched.userId
      prefs[Keys.LOCAL_REG] = serializeRecord(matched.copy(isLoggedIn = true))
    }
    return true
  }

  suspend fun findLocalAccountForRecovery(identifier: String): LocalRegistrationRecord? {
    val accounts = allLocalAccountsFlow.first()
    return findAccountByIdentifier(accounts, identifier)
  }

  suspend fun resetLocalAccountPassword(
    userId: String,
    newRawPassword: String,
  ): Result<LocalRegistrationRecord> {
    val cleanPass = newRawPassword.trim()
    if (userId == ADMIN_USER_ID || userId == ZAVUCH_USER_ID || cleanPass.length < 4) {
      return Result.failure(IllegalArgumentException("Cannot reset password"))
    }
    val existingList = allLocalAccountsFlow.first().toMutableList()
    val targetIdx = existingList.indexOfFirst { it.userId == userId }
    if (targetIdx < 0) {
      return Result.failure(IllegalArgumentException("Account not found"))
    }
    val existing = existingList[targetIdx]
    if (existing.isAdmin ||
      existing.login.equals(ADMIN_LOGIN, ignoreCase = true) ||
      existing.login.equals(ZAVUCH_LOGIN, ignoreCase = true)
    ) {
      return Result.failure(IllegalArgumentException("Admin password reset disallowed"))
    }
    val now = System.currentTimeMillis()
    val updated =
      existing.copy(
        passwordHash = hashPassword(existing.login, cleanPass),
        isLoggedIn = true,
        updatedAtMillis = now,
        passwordUpdatedAtMillis = now,
      )
    existingList[targetIdx] = updated
    context.dataStore.edit { prefs ->
      prefs[Keys.LOCAL_ACCOUNTS] = serializeAccounts(existingList)
      prefs[Keys.LOCAL_REG] = serializeRecord(updated)
      prefs[Keys.ACTIVE_LOCAL_UID] = updated.userId
    }
    return Result.success(updated)
  }

  suspend fun changeLocalAccountPassword(
    userId: String,
    currentRawPassword: String,
    newRawPassword: String,
  ): Result<LocalRegistrationRecord> {
    val cleanCurrent = currentRawPassword.trim()
    val cleanNew = newRawPassword.trim()
    if (userId == ADMIN_USER_ID || userId == ZAVUCH_USER_ID || cleanNew.length < 4) {
      return Result.failure(IllegalArgumentException("INVALID_NEW_PASSWORD"))
    }
    val existingList = allLocalAccountsFlow.first().toMutableList()
    val targetIdx = existingList.indexOfFirst { it.userId == userId }
    if (targetIdx < 0) {
      return Result.failure(IllegalArgumentException("ACCOUNT_NOT_FOUND"))
    }
    val existing = existingList[targetIdx]
    if (existing.isAdmin ||
      existing.login.equals(ADMIN_LOGIN, ignoreCase = true) ||
      existing.login.equals(ZAVUCH_LOGIN, ignoreCase = true)
    ) {
      return Result.failure(IllegalArgumentException("ADMIN_DISALLOWED"))
    }
    if (existing.passwordHash != hashPassword(existing.login, cleanCurrent)) {
      return Result.failure(IllegalStateException("WRONG_CURRENT_PASSWORD"))
    }
    val now = System.currentTimeMillis()
    val updated =
      existing.copy(
        passwordHash = hashPassword(existing.login, cleanNew),
        isLoggedIn = true,
        updatedAtMillis = now,
        passwordUpdatedAtMillis = now,
      )
    existingList[targetIdx] = updated
    context.dataStore.edit { prefs ->
      prefs[Keys.LOCAL_ACCOUNTS] = serializeAccounts(existingList)
      prefs[Keys.LOCAL_REG] = serializeRecord(updated)
      prefs[Keys.ACTIVE_LOCAL_UID] = updated.userId
    }
    return Result.success(updated)
  }

  suspend fun addTestAttempt(attempt: TestAttemptRecord) {
    context.dataStore.edit { prefs ->
      val current = parseTestHistory(prefs[Keys.TEST_HISTORY_JSON]).toMutableList()
      current.removeAll { it.id == attempt.id }
      current.add(0, attempt)
      val capped = if (current.size > 200) current.take(200) else current
      prefs[Keys.TEST_HISTORY_JSON] = serializeTestHistory(capped)
    }
  }

  suspend fun clearTestHistory(userId: String) {
    context.dataStore.edit { prefs ->
      val remaining = parseTestHistory(prefs[Keys.TEST_HISTORY_JSON]).filterNot { it.userId == userId }
      prefs[Keys.TEST_HISTORY_JSON] = serializeTestHistory(remaining)
    }
  }

  suspend fun setActiveWidgetUserId(userId: String?) {
    context.dataStore.edit { prefs ->
      val clean = userId?.trim()?.takeIf { it.isNotBlank() }
      if (clean == null) prefs.remove(Keys.ACTIVE_WIDGET_USER_ID)
      else prefs[Keys.ACTIVE_WIDGET_USER_ID] = clean
    }
  }

  suspend fun upsertPersonalTempLesson(lesson: PersonalTempLesson) {
    context.dataStore.edit { prefs ->
      val list = PersonalScheduleHelper.parseTempLessons(prefs[Keys.PERSONAL_TEMP_LESSONS_JSON]).toMutableList()
      val idx = list.indexOfFirst { it.id == lesson.id }
      if (idx >= 0) list[idx] = lesson else list.add(0, lesson)
      prefs[Keys.PERSONAL_TEMP_LESSONS_JSON] = PersonalScheduleHelper.serializeTempLessons(list)
    }
  }

  suspend fun upsertPersonalTempLessonsBatch(lessons: List<PersonalTempLesson>) {
    if (lessons.isEmpty()) return
    context.dataStore.edit { prefs ->
      val list = PersonalScheduleHelper.parseTempLessons(prefs[Keys.PERSONAL_TEMP_LESSONS_JSON]).toMutableList()
      lessons.forEach { incoming ->
        val existingIdx =
          list.indexOfFirst {
            it.id == incoming.id ||
              (it.userId == incoming.userId &&
                it.dayIndex == incoming.dayIndex &&
                it.lessonNumber == incoming.lessonNumber &&
                it.shift == incoming.shift &&
                it.subject.equals(incoming.subject, ignoreCase = true) &&
                it.className.equals(incoming.className, ignoreCase = true))
          }
        if (existingIdx >= 0) {
          list[existingIdx] = incoming.copy(id = list[existingIdx].id)
        } else {
          list.add(0, incoming)
        }
      }
      prefs[Keys.PERSONAL_TEMP_LESSONS_JSON] = PersonalScheduleHelper.serializeTempLessons(list)
    }
  }

  suspend fun pruneExpiredPersonalTempLessons(
    todayIso: String = PersonalScheduleHelper.todayIso(),
  ): Boolean {
    var removedAny = false
    context.dataStore.edit { prefs ->
      val current = PersonalScheduleHelper.parseTempLessons(prefs[Keys.PERSONAL_TEMP_LESSONS_JSON])
      if (current.isEmpty()) return@edit
      val (kept, expiredIds) = PersonalScheduleHelper.pruneExpiredTempLessons(current, todayIso)
      if (expiredIds.isNotEmpty()) {
        removedAny = true
        prefs[Keys.PERSONAL_TEMP_LESSONS_JSON] = PersonalScheduleHelper.serializeTempLessons(kept)
        val expiredTempKeys = expiredIds.map { PersonalScheduleHelper.tempLessonKey(it) }.toSet()
        val remainingSwaps =
          PersonalScheduleHelper.parsePersonalSwaps(prefs[Keys.PERSONAL_SWAPS_JSON])
            .filterNot { it.targetKey in expiredTempKeys }
        prefs[Keys.PERSONAL_SWAPS_JSON] = PersonalScheduleHelper.serializePersonalSwaps(remainingSwaps)
      }
    }
    return removedAny
  }

  suspend fun deletePersonalTempLesson(id: String) {
    context.dataStore.edit { prefs ->
      val list =
        PersonalScheduleHelper.parseTempLessons(prefs[Keys.PERSONAL_TEMP_LESSONS_JSON])
          .filterNot { it.id == id }
      prefs[Keys.PERSONAL_TEMP_LESSONS_JSON] = PersonalScheduleHelper.serializeTempLessons(list)

      val tempKey = PersonalScheduleHelper.tempLessonKey(id)
      val remainingSwaps =
        PersonalScheduleHelper.parsePersonalSwaps(prefs[Keys.PERSONAL_SWAPS_JSON])
          .filterNot { it.targetKey == tempKey }
      prefs[Keys.PERSONAL_SWAPS_JSON] = PersonalScheduleHelper.serializePersonalSwaps(remainingSwaps)
    }
  }

  suspend fun savePersonalSwaps(userId: String, userSwaps: List<PersonalLessonSwapOverride>) {
    context.dataStore.edit { prefs ->
      val others =
        PersonalScheduleHelper.parsePersonalSwaps(prefs[Keys.PERSONAL_SWAPS_JSON])
          .filterNot { it.userId == userId }
      prefs[Keys.PERSONAL_SWAPS_JSON] =
        PersonalScheduleHelper.serializePersonalSwaps(others + userSwaps)
    }
  }

  suspend fun resetPersonalSwapsForUser(userId: String) {
    context.dataStore.edit { prefs ->
      val remaining =
        PersonalScheduleHelper.parsePersonalSwaps(prefs[Keys.PERSONAL_SWAPS_JSON])
          .filterNot { it.userId == userId }
      prefs[Keys.PERSONAL_SWAPS_JSON] = PersonalScheduleHelper.serializePersonalSwaps(remaining)
    }
  }

  suspend fun upsertShortTermPlan(plan: ShortTermPlanItem) {
    context.dataStore.edit { prefs ->
      val list = PersonalScheduleHelper.parseShortTermPlans(prefs[Keys.KMZH_PLANS_JSON]).toMutableList()
      val idx = list.indexOfFirst { it.id == plan.id }
      if (idx >= 0) {
        val oldPath = list[idx].pdfInternalPath
        if (oldPath.isNotBlank() && oldPath != plan.pdfInternalPath) {
          runCatching { File(oldPath).delete() }
        }
        list[idx] = plan
      } else {
        list.add(0, plan)
      }
      prefs[Keys.KMZH_PLANS_JSON] = PersonalScheduleHelper.serializeShortTermPlans(list)
    }
  }

  suspend fun upsertShortTermPlansBatch(plans: List<ShortTermPlanItem>) {
    if (plans.isEmpty()) return
    context.dataStore.edit { prefs ->
      val current = PersonalScheduleHelper.parseShortTermPlans(prefs[Keys.KMZH_PLANS_JSON])
      val incomingKeys =
        plans
          .filter { it.userId.isNotBlank() && it.pdfFileName.isNotBlank() }
          .map { it.userId to it.pdfFileName.trim().lowercase() }
          .toSet()
      val newPaths = plans.mapNotNull { it.pdfInternalPath.takeIf { p -> p.isNotBlank() } }.toSet()
      val replacedOldPaths =
        current
          .filter { item ->
            item.pdfFileName.isNotBlank() &&
              (item.userId to item.pdfFileName.trim().lowercase()) in incomingKeys &&
              item.pdfInternalPath.isNotBlank() &&
              item.pdfInternalPath !in newPaths
          }
          .map { it.pdfInternalPath }
          .toSet()
      val list =
        current
          .filterNot { item ->
            item.pdfFileName.isNotBlank() &&
              (item.userId to item.pdfFileName.trim().lowercase()) in incomingKeys
          }
          .toMutableList()
      plans.reversed().forEach { plan ->
        val idx = list.indexOfFirst { it.id == plan.id }
        if (idx >= 0) list[idx] = plan else list.add(0, plan)
      }
      replacedOldPaths.forEach { oldPath ->
        if (list.none { it.pdfInternalPath == oldPath }) {
          runCatching { File(oldPath).delete() }
        }
      }
      prefs[Keys.KMZH_PLANS_JSON] = PersonalScheduleHelper.serializeShortTermPlans(list)
    }
  }

  suspend fun deleteShortTermPlan(id: String) {
    context.dataStore.edit { prefs ->
      val list = PersonalScheduleHelper.parseShortTermPlans(prefs[Keys.KMZH_PLANS_JSON])
      val target = list.firstOrNull { it.id == id }
      val remaining = list.filterNot { it.id == id }
      val pathToCheck = target?.pdfInternalPath.orEmpty()
      if (pathToCheck.isNotBlank() && remaining.none { it.pdfInternalPath == pathToCheck }) {
        runCatching { File(pathToCheck).delete() }
      }
      prefs[Keys.KMZH_PLANS_JSON] = PersonalScheduleHelper.serializeShortTermPlans(remaining)
    }
  }

  suspend fun deleteShortTermPlanGroup(userId: String, ids: Set<String>) {
    if (ids.isEmpty()) return
    context.dataStore.edit { prefs ->
      val list = PersonalScheduleHelper.parseShortTermPlans(prefs[Keys.KMZH_PLANS_JSON])
      val removedPaths =
        list
          .filter { it.userId == userId && it.id in ids && it.pdfInternalPath.isNotBlank() }
          .map { it.pdfInternalPath }
          .toSet()
      val remaining = list.filterNot { it.userId == userId && it.id in ids }
      removedPaths.forEach { path ->
        if (remaining.none { it.pdfInternalPath == path }) {
          runCatching { File(path).delete() }
        }
      }
      prefs[Keys.KMZH_PLANS_JSON] = PersonalScheduleHelper.serializeShortTermPlans(remaining)
    }
  }

  suspend fun updateShortTermPlanGroup(
    userId: String,
    ids: Set<String>,
    newCustomTitle: String,
    newClassName: String,
    newSubject: String? = null,
  ) {
    if (userId.isBlank() || ids.isEmpty()) return
    context.dataStore.edit { prefs ->
      val current = PersonalScheduleHelper.parseShortTermPlans(prefs[Keys.KMZH_PLANS_JSON])
      val updated =
        PersonalScheduleHelper.updateKtzhGroupMetadata(
          allPlans = current,
          userId = userId,
          targetIds = ids,
          newCustomTitle = newCustomTitle,
          newClassName = newClassName,
          newSubject = newSubject,
        )
      prefs[Keys.KMZH_PLANS_JSON] = PersonalScheduleHelper.serializeShortTermPlans(updated)
    }
  }

  suspend fun copyPdfToInternalStorage(planId: String, sourceUri: Uri): Result<Pair<String, String>> =
    withContext(Dispatchers.IO) {
      runCatching {
        val cr = context.contentResolver
        var displayName = "kmzh_${planId}.pdf"
        cr.query(sourceUri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
          if (cursor.moveToFirst()) {
            val colIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (colIdx >= 0) {
              val rawName = cursor.getString(colIdx)?.trim()
              if (!rawName.isNullOrBlank()) {
                displayName = if (rawName.lowercase().endsWith(".pdf")) rawName else "$rawName.pdf"
              }
            }
          }
        }
        val dir = File(context.filesDir, "kmzh_pdfs").apply { mkdirs() }
        val safeId = planId.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.ifBlank {
          "kmzh_${System.currentTimeMillis()}"
        }
        val outFile = File(dir, "${safeId}_${System.currentTimeMillis()}.pdf")
        cr.openInputStream(sourceUri)?.use { input ->
          outFile.outputStream().use { output -> input.copyTo(output) }
        } ?: error("Cannot open selected PDF stream")
        if (!outFile.exists() || outFile.length() == 0L) {
          runCatching { outFile.delete() }
          error("Empty PDF file")
        }
        displayName to outFile.absolutePath
      }
    }

  suspend fun copyQmzhFileToInternalStorage(
    submissionId: String,
    sourceUri: Uri,
  ): Result<Triple<String, String, String>> =
    withContext(Dispatchers.IO) {
      runCatching {
        val cr = context.contentResolver
        val rawMime = cr.getType(sourceUri)?.trim().orEmpty()
        var displayName = ""
        cr.query(sourceUri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
          if (cursor.moveToFirst()) {
            val colIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (colIdx >= 0) {
              displayName = cursor.getString(colIdx)?.trim().orEmpty()
            }
          }
        }
        val ext = QmzhAccessHelper.normalizeFileExtension(displayName, rawMime)
        if (ext.isBlank()) {
          error("Тек PDF, .docx немесе .doc форматтары қабылданады.")
        }
        val finalName =
          displayName.ifBlank { "qmzh_${submissionId}.$ext" }.let { n ->
            if (n.lowercase().endsWith(".$ext")) n else "$n.$ext"
          }
        val dir = File(context.filesDir, "qmzh_docs").apply { mkdirs() }
        val safeId =
          submissionId.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.ifBlank {
            "qmzh_${System.currentTimeMillis()}"
          }
        val outFile = File(dir, "${safeId}.$ext")
        val maxBytes = 20L * 1024L * 1024L
        var copiedTotal = 0L
        cr.openInputStream(sourceUri)?.use { input ->
          outFile.outputStream().use { output ->
            val buf = ByteArray(16 * 1024)
            while (true) {
              val read = input.read(buf)
              if (read <= 0) break
              copiedTotal += read
              if (copiedTotal > maxBytes) {
                runCatching { outFile.delete() }
                error("Файл өлшемі 20 МБ-тан аспауы керек.")
              }
              output.write(buf, 0, read)
            }
          }
        } ?: error("Құжатты оқу мүмкін болмады.")
        if (!outFile.exists() || outFile.length() == 0L) {
          runCatching { outFile.delete() }
          error("Таңдалған файл бос.")
        }
        // Returns Triple(displayName, internalFilePath, extension)
        Triple(finalName, outFile.absolutePath, ext)
      }
    }

  suspend fun upsertQmzhSubmission(submission: QmzhSubmission) {
    context.dataStore.edit { prefs ->
      val current = QmzhSerialization.parseSubmissions(prefs[Keys.QMZH_SUBMISSIONS_JSON]).toMutableList()
      val existingIdx = current.indexOfFirst { it.id == submission.id }
      if (existingIdx >= 0) {
        current[existingIdx] = submission
      } else {
        current.add(0, submission)
      }
      prefs[Keys.QMZH_SUBMISSIONS_JSON] = QmzhSerialization.serializeSubmissions(current)
    }
  }

  suspend fun runOneTimeQmzhCleanupIfNeeded() {
    var shouldClearFiles = false
    context.dataStore.edit { prefs ->
      if (prefs[Keys.QMZH_RESET_V1_DONE] == true) return@edit
      prefs[Keys.QMZH_SUBMISSIONS_JSON] = "[]"
      prefs[Keys.QMZH_NOTIFIED_REVIEWS_JSON] = "[]"
      prefs[Keys.QMZH_RESET_V1_DONE] = true
      shouldClearFiles = true
    }
    if (shouldClearFiles) {
      withContext(Dispatchers.IO) {
        listOf(
          File(context.filesDir, "qmzh_docs"),
          File(context.cacheDir, "qmzh_preview"),
        ).forEach { dir ->
          if (dir.exists() && dir.isDirectory) {
            dir.listFiles()?.forEach { file ->
              runCatching { file.deleteRecursively() }
            }
          }
        }
      }
    }
  }

  suspend fun moveQmzhToTrash(submissionId: String, trashedBy: String): QmzhSubmission? {
    var moved: QmzhSubmission? = null
    val now = System.currentTimeMillis()
    val safeActor = trashedBy.trim().ifBlank { "teacher" }
    context.dataStore.edit { prefs ->
      val current = QmzhSerialization.parseSubmissions(prefs[Keys.QMZH_SUBMISSIONS_JSON])
      val updated =
        current.map { item ->
          if (item.id == submissionId) {
            val next =
              item.copy(
                trashed = true,
                trashedAtMillis = now,
                trashedBy = safeActor,
                updatedAtMillis = now,
              )
            moved = next
            next
          } else {
            item
          }
        }
      if (moved != null) {
        prefs[Keys.QMZH_SUBMISSIONS_JSON] = QmzhSerialization.serializeSubmissions(updated)
      }
    }
    return moved
  }

  suspend fun restoreQmzhFromTrash(submissionId: String): QmzhSubmission? {
    var restored: QmzhSubmission? = null
    val now = System.currentTimeMillis()
    context.dataStore.edit { prefs ->
      val current = QmzhSerialization.parseSubmissions(prefs[Keys.QMZH_SUBMISSIONS_JSON])
      val updated =
        current.map { item ->
          if (item.id == submissionId) {
            val next =
              item.copy(
                trashed = false,
                trashedAtMillis = 0L,
                trashedBy = "",
                updatedAtMillis = now,
              )
            restored = next
            next
          } else {
            item
          }
        }
      if (restored != null) {
        prefs[Keys.QMZH_SUBMISSIONS_JSON] = QmzhSerialization.serializeSubmissions(updated)
      }
    }
    return restored
  }

  suspend fun mergeQmzhCloudReviews(
    userId: String,
    cloudUpdates: Map<String, QmzhCloudSyncPatch>,
  ): List<QmzhSubmission> {
    if (userId.isBlank() || cloudUpdates.isEmpty()) return emptyList()
    val newlyReviewed = mutableListOf<QmzhSubmission>()
    context.dataStore.edit { prefs ->
      val current = QmzhSerialization.parseSubmissions(prefs[Keys.QMZH_SUBMISSIONS_JSON])
      val notifiedSet =
        runCatching {
          val arr = JSONArray(prefs[Keys.QMZH_NOTIFIED_REVIEWS_JSON] ?: "[]")
          buildSet {
            for (i in 0 until arr.length()) add(arr.optString(i))
          }
        }.getOrDefault(emptySet()).toMutableSet()

      var changed = false
      var notifiedChanged = false
      val merged =
        current.map { item ->
          val patch = cloudUpdates[item.id]
          if (item.userId == userId && patch != null) {
            val reviewChanged =
              item.reviewStatus != patch.status || item.zavuchComment != patch.comment
            val trashChanged =
              item.trashed != patch.trashed || item.trashedBy != patch.trashedBy
            val updated =
              if (reviewChanged || trashChanged || !item.syncedToCloud) {
                changed = true
                item.copy(
                  reviewStatus = patch.status,
                  zavuchComment = patch.comment,
                  trashed = patch.trashed,
                  trashedAtMillis =
                    if (patch.trashed) {
                      patch.trashedAtMillis.takeIf { it > 0L } ?: item.trashedAtMillis.takeIf { it > 0L } ?: System.currentTimeMillis()
                    } else 0L,
                  trashedBy = if (patch.trashed) patch.trashedBy else "",
                  syncedToCloud = true,
                )
              } else {
                item
              }
            if (!patch.trashed && patch.status != QmzhReviewStatus.PENDING) {
              val notifyKey = "${item.id}|${patch.status.key}|${patch.comment.trim().hashCode()}"
              if (notifiedSet.add(notifyKey)) {
                notifiedChanged = true
                newlyReviewed += updated
              }
            }
            updated
          } else {
            item
          }
        }
      if (changed) {
        prefs[Keys.QMZH_SUBMISSIONS_JSON] = QmzhSerialization.serializeSubmissions(merged)
      }
      if (notifiedChanged) {
        val capped = notifiedSet.toList().takeLast(300)
        prefs[Keys.QMZH_NOTIFIED_REVIEWS_JSON] = JSONArray(capped).toString()
      }
    }
    return newlyReviewed
  }

  data class QmzhCloudSyncPatch(
    val status: QmzhReviewStatus,
    val comment: String,
    val trashed: Boolean,
    val trashedAtMillis: Long,
    val trashedBy: String,
  )

  suspend fun logoutLocal() {
    context.dataStore.edit { prefs ->
      prefs.remove(Keys.ACTIVE_LOCAL_UID)
      prefs.remove(Keys.ACTIVE_WIDGET_USER_ID)
      prefs.remove(Keys.ZAVUCH_PANEL_UNLOCKED)
      val legacy = prefs[Keys.LOCAL_REG]?.let { parseRecord(it) }
      if (legacy != null) {
        prefs[Keys.LOCAL_REG] = serializeRecord(legacy.copy(isLoggedIn = false))
      }
    }
  }

  suspend fun saveCustomSchedule(shift: SchoolShift, periods: List<BellPeriod>) {
    val key = if (shift == SchoolShift.FIRST) Keys.CUSTOM_FIRST_SHIFT else Keys.CUSTOM_SECOND_SHIFT
    val sorted = periods.sortedBy { it.lessonNumber }
    context.dataStore.edit { prefs -> prefs[key] = serializeBellList(sorted) }
  }

  suspend fun resetCustomSchedule() {
    context.dataStore.edit { prefs ->
      prefs.remove(Keys.CUSTOM_FIRST_SHIFT)
      prefs.remove(Keys.CUSTOM_SECOND_SHIFT)
    }
  }

  suspend fun saveCustomNews(items: List<SchoolNewsItem>) {
    context.dataStore.edit { prefs -> prefs[Keys.CUSTOM_NEWS] = serializeNewsList(items) }
  }

  suspend fun resetCustomNews() {
    context.dataStore.edit { prefs -> prefs.remove(Keys.CUSTOM_NEWS) }
  }

  suspend fun saveCustomTeachers(teachers: List<TeacherSchedule>) {
    context.dataStore.edit { prefs -> prefs[Keys.CUSTOM_TEACHERS] = serializeTeacherScheduleList(teachers) }
  }

  suspend fun resetCustomTeachers() {
    context.dataStore.edit { prefs -> prefs.remove(Keys.CUSTOM_TEACHERS) }
  }

  suspend fun saveCustomClassSchedules(classes: List<ClassSchedule>) {
    context.dataStore.edit { prefs -> prefs[Keys.CUSTOM_CLASS_SCHEDULES] = serializeClassScheduleList(classes) }
  }

  suspend fun resetCustomClassSchedules() {
    context.dataStore.edit { prefs -> prefs.remove(Keys.CUSTOM_CLASS_SCHEDULES) }
  }

  private fun readAllAccountsFromPrefs(prefs: Preferences): List<LocalRegistrationRecord> {
    val rawList = prefs[Keys.LOCAL_ACCOUNTS]
    val list =
      if (!rawList.isNullOrBlank()) parseAccounts(rawList).toMutableList()
      else mutableListOf()
    val legacy = prefs[Keys.LOCAL_REG]?.let { parseRecord(it) }
    if (legacy != null && list.none { it.userId == legacy.userId } && !legacy.isAdmin) {
      list.add(legacy)
    }
    return list
  }

  private fun hashPassword(login: String, rawPass: String): String {
    val input = "${login.lowercase()}:$rawPass"
    val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }
  }

  private fun serializeAccounts(list: List<LocalRegistrationRecord>): String =
    JSONArray().apply { list.forEach { put(JSONObject(serializeRecord(it))) } }.toString()

  private fun parseAccounts(raw: String): List<LocalRegistrationRecord> =
    try {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          parseRecord(arr.getJSONObject(i).toString())?.let { add(it) }
        }
      }
    } catch (_: Exception) {
      emptyList()
    }

  private fun serializeRecord(record: LocalRegistrationRecord): String =
    JSONObject()
      .apply {
        put("userId", record.userId)
        put("fullName", record.fullName)
        put("phone", record.phone)
        put("login", record.login)
        put("passwordHash", record.passwordHash)
        put("email", record.email)
        put("roleLabel", record.roleLabel)
        put("areaName", record.areaName)
        put("latitude", record.latitude)
        put("longitude", record.longitude)
        put("isLoggedIn", record.isLoggedIn)
        put("createdAtMillis", record.createdAtMillis)
        put("updatedAtMillis", record.updatedAtMillis)
        put("passwordUpdatedAtMillis", record.passwordUpdatedAtMillis)
        put("birthDate", record.birthDate)
        put("gender", record.gender)
        put("schoolClass", record.schoolClass)
        put("teachingSubject", record.teachingSubject)
        put("iin", record.iin)
        put("experienceYears", record.experienceYears)
        if (record.linkedTeacherId != null) put("linkedTeacherId", record.linkedTeacherId)
      }
      .toString()

  private fun parseRecord(raw: String): LocalRegistrationRecord? =
    try {
      val json = JSONObject(raw)
      LocalRegistrationRecord(
        userId = json.getString("userId"),
        fullName = json.getString("fullName"),
        phone = json.getString("phone"),
        login = json.getString("login"),
        passwordHash = json.getString("passwordHash"),
        email = json.getString("email"),
        roleLabel = json.getString("roleLabel"),
        areaName = json.getString("areaName"),
        latitude = json.getDouble("latitude"),
        longitude = json.getDouble("longitude"),
        isLoggedIn = json.optBoolean("isLoggedIn", true),
        isAdmin = false,
        createdAtMillis = json.optLong("createdAtMillis", 0L),
        updatedAtMillis = json.optLong("updatedAtMillis", 0L),
        passwordUpdatedAtMillis = json.optLong("passwordUpdatedAtMillis", 0L),
        birthDate = json.optString("birthDate", ""),
        gender = json.optString("gender", ""),
        schoolClass = json.optString("schoolClass", ""),
        teachingSubject = json.optString("teachingSubject", ""),
        iin = json.optString("iin", ""),
        experienceYears = json.optString("experienceYears", ""),
        linkedTeacherId = if (json.has("linkedTeacherId")) json.optInt("linkedTeacherId").takeIf { it > 0 } else null,
      )
    } catch (_: Exception) {
      null
    }

  private fun serializeBellList(periods: List<BellPeriod>): String =
    JSONArray()
      .apply {
        periods.forEach { p ->
          put(
            JSONObject().apply {
              put("lessonNumber", p.lessonNumber)
              put("startHour", p.startHour)
              put("startMinute", p.startMinute)
              put("endHour", p.endHour)
              put("endMinute", p.endMinute)
            }
          )
        }
      }
      .toString()

  private fun parseBellList(raw: String, shift: SchoolShift): List<BellPeriod>? =
    try {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val o = arr.getJSONObject(i)
          add(
            BellPeriod(
              lessonNumber = o.getInt("lessonNumber"),
              startHour = o.getInt("startHour"),
              startMinute = o.getInt("startMinute"),
              endHour = o.getInt("endHour"),
              endMinute = o.getInt("endMinute"),
              shift = shift,
            )
          )
        }
      }
    } catch (_: Exception) {
      null
    }

  private fun serializeNewsList(items: List<SchoolNewsItem>): String =
    JSONArray()
      .apply {
        items.forEach { item ->
          put(
            JSONObject().apply {
              put("id", item.id)
              put("titleKk", item.title.kk)
              put("titleRu", item.title.ru)
              put("dateLabel", item.dateLabel)
              put("catKk", item.category.kk)
              put("catRu", item.category.ru)
              put("sumKk", item.summary.kk)
              put("sumRu", item.summary.ru)
              put("articleUrl", item.articleUrl)
              put("imageUrl", item.imageUrl ?: "")
              put("videoUrl", item.videoUrl ?: "")
              put("publishedAtMillis", item.publishedAtMillis)
              put("mediaUrls", JSONArray(item.mediaUrls))
            }
          )
        }
      }
      .toString()

  private fun parseNewsList(raw: String): List<SchoolNewsItem>? =
    try {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val o = arr.getJSONObject(i)
          val img = o.optString("imageUrl", "").takeIf { it.isNotBlank() }
          val vid = o.optString("videoUrl", "").takeIf { it.isNotBlank() }
          val pubMs = o.optLong("publishedAtMillis", 0L)
          val mediaArr = o.optJSONArray("mediaUrls")
          val mediaList =
            if (mediaArr != null) {
              buildList {
                for (m in 0 until mediaArr.length()) {
                  val u = mediaArr.optString(m, "").trim()
                  if (u.isNotBlank()) add(u)
                }
              }
            } else {
              emptyList()
            }
          add(
            SchoolNewsItem(
              id = o.getString("id"),
              title = LocalizedText(kk = o.getString("titleKk"), ru = o.getString("titleRu")),
              dateLabel = o.optString("dateLabel", "2026"),
              category = LocalizedText(kk = o.optString("catKk", "Жаңалық"), ru = o.optString("catRu", "Новость")),
              summary = LocalizedText(kk = o.optString("sumKk", ""), ru = o.optString("sumRu", "")),
              imageUrl = img,
              articleUrl = o.optString("articleUrl", SchoolRepository.BASE_URL),
              isLiveFromWeb = false,
              videoUrl = vid,
              publishedAtMillis = pubMs,
              mediaUrls = mediaList,
            )
          )
        }
      }
    } catch (_: Exception) {
      null
    }

  private fun serializeTeacherScheduleList(list: List<TeacherSchedule>): String =
    JSONArray()
      .apply {
        list.forEach { t ->
          put(
            JSONObject().apply {
              put("teacherId", t.teacherId)
              put("teacherName", t.teacherName)
              put("defaultRoom", t.defaultRoom ?: "")
              put("homeroomClass", t.homeroomClass ?: "")
              put("isCustom", t.isCustom)
              put("phone", t.phone ?: "")
              put("email", t.email ?: "")
              put("biography", t.biography ?: "")
              put("fullName", t.fullName ?: "")
              put("experienceYears", t.experienceYears ?: "")
              put("iin", t.iin ?: "")
              if (t.linkedUserId != null) put("linkedUserId", t.linkedUserId)
              put(
                "days",
                JSONArray().apply {
                  t.days.forEach { dayList ->
                    put(
                      JSONArray().apply {
                        dayList.forEach { l ->
                          put(
                            JSONObject().apply {
                              put("id", l.id)
                              put("lessonNumber", l.lessonNumber)
                              put("timeRange", l.timeRange)
                              put("shift", l.shift)
                              put("className", l.className)
                              put("subject", l.subject)
                              put("room", l.room ?: "")
                            }
                          )
                        }
                      }
                    )
                  }
                },
              )
            }
          )
        }
      }
      .toString()

  private fun parseTeacherScheduleList(raw: String): List<TeacherSchedule>? =
    try {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val o = arr.getJSONObject(i)
          val daysArr = o.getJSONArray("days")
          val days =
            buildList {
              for (d in 0 until daysArr.length()) {
                val lArr = daysArr.getJSONArray(d)
                add(
                  buildList {
                    for (j in 0 until lArr.length()) {
                      val lo = lArr.getJSONObject(j)
                      add(
                        TeacherLessonItem(
                          id = lo.optString("id", "t_${d}_${j}"),
                          lessonNumber = lo.getInt("lessonNumber"),
                          timeRange = lo.getString("timeRange"),
                          shift = lo.optInt("shift", 1),
                          className = lo.getString("className"),
                          subject = lo.getString("subject"),
                          room = lo.optString("room", "").takeIf { it.isNotBlank() },
                        )
                      )
                    }
                  }
                )
              }
            }
          add(
            TeacherSchedule(
              teacherId = o.getInt("teacherId"),
              teacherName = o.getString("teacherName"),
              defaultRoom = o.optString("defaultRoom", "").takeIf { it.isNotBlank() },
              homeroomClass = o.optString("homeroomClass", "").takeIf { it.isNotBlank() },
              days = days,
              isCustom = o.optBoolean("isCustom", false),
              phone = o.optString("phone", "").takeIf { it.isNotBlank() },
              email = o.optString("email", "").takeIf { it.isNotBlank() },
              biography = o.optString("biography", "").takeIf { it.isNotBlank() },
              fullName = o.optString("fullName", "").takeIf { it.isNotBlank() },
              experienceYears = o.optString("experienceYears", "").takeIf { it.isNotBlank() },
              iin = o.optString("iin", "").takeIf { it.isNotBlank() },
              linkedUserId = o.optString("linkedUserId", "").takeIf { it.isNotBlank() },
            )
          )
        }
      }
    } catch (_: Exception) {
      null
    }

  private fun serializeClassScheduleList(list: List<ClassSchedule>): String =
    JSONArray()
      .apply {
        list.forEach { c ->
          put(
            JSONObject().apply {
              put("className", c.className)
              put("shift", c.shift)
              put("homeroomTeacher", c.homeroomTeacher)
              put("homeroomRoom", c.homeroomRoom)
              put(
                "days",
                JSONArray().apply {
                  c.days.forEach { day ->
                    put(
                      JSONArray().apply {
                        day.forEach { l ->
                          put(
                            JSONObject().apply {
                              put("lessonNumber", l.lessonNumber)
                              put("timeRange", l.timeRange)
                              put("subject", l.subject)
                              put(
                                "slots",
                                JSONArray().apply {
                                  l.slots.forEach { s ->
                                    put(
                                      JSONObject().apply {
                                        if (s.teacherId != null) put("teacherId", s.teacherId)
                                        put("teacherName", s.teacherName ?: "")
                                        put("room", s.room ?: "")
                                      }
                                    )
                                  }
                                },
                              )
                            }
                          )
                        }
                      }
                    )
                  }
                },
              )
            }
          )
        }
      }
      .toString()

  private fun parseClassScheduleList(raw: String): List<ClassSchedule>? =
    try {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val o = arr.getJSONObject(i)
          val daysArr = o.getJSONArray("days")
          val days =
            buildList {
              for (d in 0 until daysArr.length()) {
                val lArr = daysArr.getJSONArray(d)
                add(
                  buildList {
                    for (j in 0 until lArr.length()) {
                      val lo = lArr.getJSONObject(j)
                      val sArr = lo.getJSONArray("slots")
                      val slots =
                        buildList {
                          for (k in 0 until sArr.length()) {
                            val so = sArr.getJSONObject(k)
                            add(
                              LessonTeacherSlot(
                                teacherId = if (so.has("teacherId")) so.getInt("teacherId") else null,
                                teacherName = so.optString("teacherName", "").takeIf { it.isNotBlank() },
                                room = so.optString("room", "").takeIf { it.isNotBlank() },
                              )
                            )
                          }
                        }
                      add(
                        ClassLessonItem(
                          lessonNumber = lo.getInt("lessonNumber"),
                          timeRange = lo.getString("timeRange"),
                          subject = lo.getString("subject"),
                          slots = slots,
                        )
                      )
                    }
                  }
                )
              }
            }
          add(
            ClassSchedule(
              className = o.getString("className"),
              shift = o.optInt("shift", 1),
              homeroomTeacher = o.optString("homeroomTeacher", ""),
              homeroomRoom = o.optString("homeroomRoom", ""),
              days = days,
            )
          )
        }
      }
    } catch (_: Exception) {
      null
    }
}
