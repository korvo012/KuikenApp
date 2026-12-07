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
import com.example.model.ThemePreference
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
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
)

class UserPrefsRepository(private val context: Context) {
  companion object {
    const val ADMIN_USER_ID = "local_admin"
    const val ADMIN_LOGIN = "admin"
    private const val ADMIN_PASSWORD_SHA256 =
      "c69f2271d0da4b51de5d44c732864046a14f2ecdef8157aa3e6a724d1b709d03"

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
    context.dataStore.data.map { prefs -> readAllAccountsFromPrefs(prefs) }.flowOn(Dispatchers.Default)

  val localRegistrationFlow: Flow<LocalRegistrationRecord?> =
    context.dataStore.data
      .map { prefs ->
        val activeUid = prefs[Keys.ACTIVE_LOCAL_UID]
        val accounts = readAllAccountsFromPrefs(prefs)
        if (!activeUid.isNullOrBlank()) {
          if (activeUid == ADMIN_USER_ID) {
            return@map builtInAdminRecord(isLoggedIn = true)
          }
          return@map accounts.firstOrNull { it.userId == activeUid }?.copy(isLoggedIn = true)
        }
        val legacy = prefs[Keys.LOCAL_REG]?.let { parseRecord(it) }
        if (legacy != null && legacy.isLoggedIn) legacy else accounts.lastOrNull()?.copy(isLoggedIn = false)
      }
      .flowOn(Dispatchers.Default)

  val isAdminFlow: Flow<Boolean> =
    context.dataStore.data.map { prefs -> prefs[Keys.ACTIVE_LOCAL_UID] == ADMIN_USER_ID }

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
    context.dataStore.edit { prefs -> prefs[Keys.LOCK_SCREEN_WIDGET_ENABLED] = enabled }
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
  ): Result<LocalRegistrationRecord> {
    val cleanLogin = login.trim()
    if (cleanLogin.equals(ADMIN_LOGIN, ignoreCase = true)) {
      return Result.failure(IllegalArgumentException("Reserved admin login"))
    }
    val existingList = allLocalAccountsFlow.first().toMutableList()
    val targetId = "local_${cleanLogin.lowercase()}"
    val existing = existingList.firstOrNull { it.userId == targetId }
    val passHash =
      if (rawPassword.isNotBlank()) hashPassword(cleanLogin, rawPassword.trim())
      else existing?.passwordHash ?: hashPassword(cleanLogin, "0000")
    val record =
      LocalRegistrationRecord(
        userId = targetId,
        fullName = fullName.trim(),
        phone = phone.trim(),
        login = cleanLogin,
        passwordHash = passHash,
        email = email.trim(),
        roleLabel = roleLabel.trim(),
        areaName = areaName.trim(),
        latitude = latitude,
        longitude = longitude,
        isLoggedIn = true,
        isAdmin = false,
      )
    existingList.removeAll { it.userId == targetId }
    existingList.add(record)

    context.dataStore.edit { prefs ->
      prefs[Keys.LOCAL_ACCOUNTS] = serializeAccounts(existingList)
      prefs[Keys.LOCAL_REG] = serializeRecord(record)
      prefs[Keys.ACTIVE_LOCAL_UID] = record.userId
    }
    return Result.success(record)
  }

  suspend fun loginLocal(login: String, rawPassword: String): Boolean {
    val cleanLogin = login.trim()
    val cleanPass = rawPassword.trim()
    if (
      cleanLogin.equals(ADMIN_LOGIN, ignoreCase = true) &&
        hashPassword(ADMIN_LOGIN, cleanPass) == ADMIN_PASSWORD_SHA256
    ) {
      context.dataStore.edit { prefs -> prefs[Keys.ACTIVE_LOCAL_UID] = ADMIN_USER_ID }
      return true
    }

    val accounts = allLocalAccountsFlow.first()
    val matched =
      accounts.firstOrNull { acc ->
        acc.login.equals(cleanLogin, ignoreCase = true) &&
          acc.passwordHash == hashPassword(acc.login, cleanPass)
      } ?: return false

    context.dataStore.edit { prefs ->
      prefs[Keys.ACTIVE_LOCAL_UID] = matched.userId
      prefs[Keys.LOCAL_REG] = serializeRecord(matched.copy(isLoggedIn = true))
    }
    return true
  }

  suspend fun logoutLocal() {
    context.dataStore.edit { prefs ->
      prefs.remove(Keys.ACTIVE_LOCAL_UID)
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
