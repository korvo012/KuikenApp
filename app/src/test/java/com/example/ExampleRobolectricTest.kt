package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.LocalRegistrationRecord
import com.example.data.SchoolRepository
import com.example.data.UserPrefsRepository
import com.example.model.AppLanguage
import com.example.model.BellStatus
import com.example.model.MapPin
import com.example.model.SchoolShift
import com.example.model.TestAttemptRecord
import com.example.model.TestWrongQuestionRecord
import com.example.model.UserDirectoryEntry
import com.example.ui.screens.buildMergedUsersDatabaseRows
import com.example.ui.screens.buildUsersDatabaseCsv
import com.example.ui.stringsFor
import com.google.firebase.Timestamp
import java.util.Date
import java.util.Calendar
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.example.ui.screens.KzPhoneVisualTransformation
import com.example.ui.screens.formatKzPhoneForStorage
import com.example.ui.screens.normalizeKzPhoneText
import com.example.ui.screens.onKzPhoneValueChange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `app name matches localized school title`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Күйкен мектебі", appName)
  }

  @Test
  fun `bell clock detects active first shift lesson`() {
    val repo = SchoolRepository()
    val cal =
      Calendar.getInstance().apply {
        set(Calendar.YEAR, 2026)
        set(Calendar.MONTH, Calendar.NOVEMBER)
        set(Calendar.DAY_OF_MONTH, 23) // Monday
        set(Calendar.HOUR_OF_DAY, 8)
        set(Calendar.MINUTE, 15)
      }
    val summary = repo.computeLiveBellSummary(cal)
    assertEquals(BellStatus.ACTIVE_LESSON, summary.status)
    assertEquals(SchoolShift.FIRST, summary.activeShift)
    assertEquals(1, summary.currentPeriod?.lessonNumber)
    assertEquals(25, summary.minutesRemaining)
  }

  @Test
  fun `bell clock detects break between second shift lessons`() {
    val repo = SchoolRepository()
    val cal =
      Calendar.getInstance().apply {
        set(Calendar.YEAR, 2026)
        set(Calendar.MONTH, Calendar.NOVEMBER)
        set(Calendar.DAY_OF_MONTH, 23) // Monday
        set(Calendar.HOUR_OF_DAY, 14)
        set(Calendar.MINUTE, 12)
      }
    val summary = repo.computeLiveBellSummary(cal)
    assertEquals(BellStatus.BREAK, summary.status)
    assertEquals(SchoolShift.SECOND, summary.activeShift)
    assertEquals(2, summary.nextPeriod?.lessonNumber)
    assertEquals(3, summary.minutesRemaining)
  }

  @Test
  fun `html parser extracts news articles from school portal markup`() {
    val repo = SchoolRepository()
    val sampleHtml =
      """
      <html><body>
        <article>
          <img src="/uploads/event1.jpg" />
          <span>25.11.2026</span>
          <a href="/kk/news/bilim-kuni">Күйкен мектебінде Білім күніне арналған салтанатты жиын өтті</a>
        </article>
      </body></html>
      """.trimIndent()
    val items = repo.parseHtmlNews(sampleHtml, "https://kuikenmektep.edu.kz/")
    assertEquals(1, items.size)
    assertEquals("https://kuikenmektep.edu.kz/kk/news/bilim-kuni", items.first().articleUrl)
    assertEquals("https://kuikenmektep.edu.kz/uploads/event1.jpg", items.first().imageUrl)
    assertTrue(items.first().isLiveFromWeb)
  }

  @Test
  fun `bilingual strings cover Kazakh and Russian`() {
    val kk = stringsFor(AppLanguage.KK)
    val ru = stringsFor(AppLanguage.RU)
    assertEquals("«Күйкен жалпы білім беретін мектеп» КММ", kk.appTitle)
    assertEquals("КГУ «Общеобразовательная школа Куйкен»", ru.appTitle)
  }

  @Test
  fun `test history serialization and recovery flows work end to end`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefsRepo = UserPrefsRepository(context)

    val attempt =
      TestAttemptRecord(
        id = "attempt_1",
        userId = "local_student_test",
        sectionId = "math_literacy",
        sectionTitleKk = "Математикалық сауаттылық",
        sectionTitleRu = "Математическая грамотность",
        variantNumber = 3,
        totalQuestions = 15,
        answeredCount = 15,
        correctCount = 13,
        wrongQuestions =
          listOf(
            TestWrongQuestionRecord(
              questionNumber = 4,
              questionText = "2 + 2 * 2 = ?",
              selectedOptionIndex = 0,
              selectedOptionText = "8",
              correctOptionIndex = 1,
              correctOptionText = "6",
            )
          ),
        durationSeconds = 345,
        submittedAtMillis = 1796600000000L,
      )

    val json = UserPrefsRepository.serializeTestHistory(listOf(attempt))
    val parsed = UserPrefsRepository.parseTestHistory(json)
    assertEquals(1, parsed.size)
    assertEquals(attempt, parsed.first())

    val reg =
      prefsRepo.saveLocalRegistration(
        fullName = "Ерлан Нұрлан",
        phone = "+7 702 111 22 33",
        login = "erlan_otp",
        rawPassword = "oldpass12",
        email = "erlan@kuiken.kz",
        roleLabel = "Оқушы",
        areaName = "Шағырлы",
        latitude = 43.0,
        longitude = 51.0,
      )
    assertTrue(reg.isSuccess)
    prefsRepo.logoutLocal()

    assertTrue(prefsRepo.loginLocal("87021112233", "oldpass12"))
    prefsRepo.logoutLocal()

    val found = prefsRepo.findLocalAccountForRecovery("erlan@kuiken.kz")
    assertNotNull(found)
    val resetRes = prefsRepo.resetLocalAccountPassword(found!!.userId, "newpass99")
    assertTrue(resetRes.isSuccess)
    assertFalse(prefsRepo.loginLocal("erlan_otp", "oldpass12"))
    assertTrue(prefsRepo.loginLocal("erlan_otp", "newpass99"))

    prefsRepo.addTestAttempt(attempt)
    assertTrue(prefsRepo.testHistoryFlow.first().any { it.id == "attempt_1" })
    prefsRepo.clearTestHistory("local_student_test")
    assertFalse(prefsRepo.testHistoryFlow.first().any { it.id == "attempt_1" })
  }

  @Test
  fun `admin login is blocked while non-admin account is signed in`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefsRepo = UserPrefsRepository(context)

    val reg =
      prefsRepo.saveLocalRegistration(
        fullName = "Айдана Серік",
        phone = "+7 701 333 44 55",
        login = "aidana_user",
        rawPassword = "userpass1",
        email = "aidana@kuiken.kz",
        roleLabel = "Оқушы",
        areaName = "Бейнеу",
        latitude = 45.3,
        longitude = 55.1,
      )
    assertTrue(reg.isSuccess)
    assertFalse(prefsRepo.isAdminFlow.first())

    assertFalse(prefsRepo.loginLocal(UserPrefsRepository.ADMIN_LOGIN, "anypass"))
    assertFalse(prefsRepo.isAdminFlow.first())
    assertEquals("aidana_user", prefsRepo.localRegistrationFlow.first()?.login)
  }

  @Test
  fun `changing local account password verifies current password`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefsRepo = UserPrefsRepository(context)

    val reg =
      prefsRepo.saveLocalRegistration(
        fullName = "Нұрбек Әли",
        phone = "+7 705 555 66 77",
        login = "nurbek_user",
        rawPassword = "initpass1",
        email = "nurbek@kuiken.kz",
        roleLabel = "Оқушы",
        areaName = "Бейнеу",
        latitude = 45.3,
        longitude = 55.1,
      )
    val record = reg.getOrThrow()

    val wrongRes = prefsRepo.changeLocalAccountPassword(record.userId, "wrongpass", "changed99")
    assertTrue(wrongRes.isFailure)
    assertEquals("WRONG_CURRENT_PASSWORD", wrongRes.exceptionOrNull()?.message)

    val okRes = prefsRepo.changeLocalAccountPassword(record.userId, "initpass1", "changed99")
    assertTrue(okRes.isSuccess)

    prefsRepo.logoutLocal()
    assertFalse(prefsRepo.loginLocal("nurbek_user", "initpass1"))
    assertTrue(prefsRepo.loginLocal("nurbek_user", "changed99"))
  }

  @Test
  fun `users database merge and csv export exclude passwords and escape formulas`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefsRepo = UserPrefsRepository(context)

    val reg =
      prefsRepo.saveLocalRegistration(
        fullName = "=SUM(A1:A2) Алия",
        phone = "+7 707 888 99 00",
        login = "aliya_db",
        rawPassword = "secretPassValue1",
        email = "aliya@kuiken.kz",
        roleLabel = "Ата-ана",
        areaName = "Бейнеу",
        latitude = 45.3,
        longitude = 55.1,
      )
    val localRec = reg.getOrThrow()
    assertTrue(localRec.createdAtMillis > 0L)

    val changedRec =
      prefsRepo.changeLocalAccountPassword(localRec.userId, "secretPassValue1", "newSecretPass2")
        .getOrThrow()
    assertTrue(changedRec.passwordUpdatedAtMillis >= localRec.createdAtMillis)

    val cloudEntry =
      UserDirectoryEntry(
        id = "uid_cloud_1",
        userId = "uid_cloud_1",
        fullName = "Дәурен Марат",
        login = "dauren_g",
        phone = "+7 701 222 33 44",
        email = "dauren@kuiken.kz",
        roleLabel = "Мұғалім",
        areaName = "Орталық",
        createdAt = Timestamp(Date(1796600000000L)),
        updatedAt = Timestamp(Date(1796603600000L)),
      )
    val duplicateCloudPin =
      MapPin(
        id = "uid_cloud_1",
        userId = "uid_cloud_1",
        fullName = "Дәурен Марат",
        login = "dauren_g",
      )
    val extraPinOnly =
      MapPin(
        id = "uid_pin_2",
        userId = "uid_pin_2",
        fullName = "Сәуле Болат",
        login = "saule_p",
        roleLabel = "Оқушы",
        areaName = "Шағырлы",
      )

    val merged =
      buildMergedUsersDatabaseRows(
        localUsers = listOf(changedRec),
        cloudDirectory = listOf(cloudEntry),
        cloudPins = listOf(duplicateCloudPin, extraPinOnly),
      )

    // Cloud entry deduplicated with pin, extra pin included, local user included
    assertEquals(3, merged.size)
    assertTrue(merged.any { it.userId == "uid_cloud_1" && it.isCloud })
    assertTrue(merged.any { it.userId == "uid_pin_2" && it.isCloud })
    assertTrue(merged.any { it.userId == localRec.userId && !it.isCloud && it.passwordUpdatedAtMillis > 0L })

    val csv = buildUsersDatabaseCsv(merged, stringsFor(AppLanguage.KK))
    assertTrue(csv.startsWith("\uFEFF"))
    assertTrue(csv.contains("\"'=SUM(A1:A2) Алия\""))
    assertTrue(csv.contains("dauren@kuiken.kz"))
    assertFalse(csv.contains("secretPassValue1"))
    assertFalse(csv.contains("newSecretPass2"))
    assertFalse(csv.contains(changedRec.passwordHash))
    assertFalse(csv.contains("passwordHash", ignoreCase = true))
  }

  @Test
  fun `kazakh phone prefix +7 normalizes formats and maps offsets safely`() {
    assertEquals("+7", normalizeKzPhoneText(""))
    assertEquals("+7", normalizeKzPhoneText("+"))
    assertEquals("+7", normalizeKzPhoneText("+7"))
    assertEquals("+77012345678", normalizeKzPhoneText("87012345678"))
    assertEquals("+77012345678", normalizeKzPhoneText("+7 (701) 234-56-78"))
    assertEquals("+77012345678", normalizeKzPhoneText("7012345678"))
    assertEquals("+7 701 234 56 78", formatKzPhoneForStorage("+77012345678"))

    val initVal = TextFieldValue("+7", TextRange(2))
    val typedBeforePrefix = onKzPhoneValueChange(initVal, TextFieldValue("7+7", TextRange(1)))
    assertEquals("+77", typedBeforePrefix.text)
    assertEquals(3, typedBeforePrefix.selection.end)

    val deletedPrefix = onKzPhoneValueChange(initVal, TextFieldValue("+", TextRange(1)))
    assertEquals("+7", deletedPrefix.text)
    assertEquals(2, deletedPrefix.selection.end)

    val transform = KzPhoneVisualTransformation()
    val samples = listOf("+7", "+77", "+7701", "+7701234", "+770123456", "+77012345678")
    samples.forEach { sample ->
      val result = transform.filter(AnnotatedString(sample))
      val transLen = result.text.length
      var prevTrans = -1
      for (origOffset in 0..sample.length) {
        val mapped = result.offsetMapping.originalToTransformed(origOffset)
        assertTrue(mapped in 0..transLen)
        assertTrue(mapped >= prevTrans)
        prevTrans = mapped
      }
      var prevOrig = -1
      for (transOffset in 0..transLen) {
        val mapped = result.offsetMapping.transformedToOriginal(transOffset)
        assertTrue(mapped in 0..sample.length)
        assertTrue(mapped >= prevOrig)
        prevOrig = mapped
      }
    }
  }

  @Test
  fun `duplicate phone email and login registrations are rejected while new fields persist`() =
    runBlocking {
      val context = ApplicationProvider.getApplicationContext<Context>()
      val prefsRepo = UserPrefsRepository(context)

      val firstStudent =
        prefsRepo.saveLocalRegistration(
          fullName = "Аружан Талғат",
          phone = "+7 701 444 55 66",
          login = "aruzhan_11a",
          rawPassword = "pass1234",
          email = "Aruzhan@Kuiken.KZ",
          roleLabel = "Оқушы",
          areaName = "Бейнеу орталығы",
          latitude = 45.31,
          longitude = 55.20,
          birthDate = "14.05.2009",
          gender = "Әйел",
          schoolClass = "11 «А»",
          teachingSubject = "",
        )
      assertTrue(firstStudent.isSuccess)
      val savedStudent = firstStudent.getOrThrow()
      assertEquals("14.05.2009", savedStudent.birthDate)
      assertEquals("Әйел", savedStudent.gender)
      assertEquals("11 «А»", savedStudent.schoolClass)

      // Duplicate login must fail
      val dupLogin =
        prefsRepo.saveLocalRegistration(
          fullName = "Басқа Адам",
          phone = "+7 702 999 88 77",
          login = "ARUZHAN_11A",
          rawPassword = "pass9999",
          email = "other1@kuiken.kz",
          roleLabel = "Оқушы",
          areaName = "Бейнеу",
          latitude = 45.31,
          longitude = 55.20,
        )
      assertTrue(dupLogin.isFailure)
      assertEquals("DUPLICATE_LOGIN", dupLogin.exceptionOrNull()?.message)

      // Duplicate phone (different formatting 8...) must fail
      val dupPhone =
        prefsRepo.saveLocalRegistration(
          fullName = "Басқа Адам 2",
          phone = "87014445566",
          login = "unique_login_2",
          rawPassword = "pass9999",
          email = "other2@kuiken.kz",
          roleLabel = "Оқушы",
          areaName = "Бейнеу",
          latitude = 45.31,
          longitude = 55.20,
        )
      assertTrue(dupPhone.isFailure)
      assertEquals("DUPLICATE_PHONE", dupPhone.exceptionOrNull()?.message)

      // Duplicate email (case-insensitive) must fail
      val dupEmail =
        prefsRepo.saveLocalRegistration(
          fullName = "Басқа Адам 3",
          phone = "+7 777 123 45 67",
          login = "unique_login_3",
          rawPassword = "pass9999",
          email = "aruzhan@kuiken.kz",
          roleLabel = "Оқушы",
          areaName = "Бейнеу",
          latitude = 45.31,
          longitude = 55.20,
        )
      assertTrue(dupEmail.isFailure)
      assertEquals("DUPLICATE_EMAIL", dupEmail.exceptionOrNull()?.message)

      // Unique teacher registration succeeds and exports birthDate, gender, teachingSubject to CSV
      val teacherRes =
        prefsRepo.saveLocalRegistration(
          fullName = "Болат Марат",
          phone = "+7 708 111 00 22",
          login = "bolat_phys",
          rawPassword = "teachPass1",
          email = "bolat@kuiken.kz",
          roleLabel = "Мұғалім",
          areaName = "Шығыс Бейнеу",
          latitude = 45.32,
          longitude = 55.21,
          birthDate = "02.11.1986",
          gender = "Ер",
          schoolClass = "",
          teachingSubject = "Физика",
        )
      assertTrue(teacherRes.isSuccess)
      val teacherRec = teacherRes.getOrThrow()
      assertEquals("Физика", teacherRec.teachingSubject)

      val merged =
        buildMergedUsersDatabaseRows(
          localUsers = listOf(savedStudent, teacherRec),
          cloudDirectory = emptyList(),
          cloudPins = emptyList(),
        )
      val csv = buildUsersDatabaseCsv(merged, stringsFor(AppLanguage.KK))
      assertTrue(csv.contains("14.05.2009"))
      assertTrue(csv.contains("11 «А»"))
      assertTrue(csv.contains("02.11.1986"))
      assertTrue(csv.contains("Физика"))
      assertFalse(csv.contains("teachPass1"))
    }

  @Test
  fun `manual delete and upgrade purge clear non-admin logins while preserving admin and allowing new registrations`() =
    runBlocking {
      val context = ApplicationProvider.getApplicationContext<Context>()
      val prefsRepo = UserPrefsRepository(context)
      prefsRepo.deleteAllNonAdminLocalAccounts()

      prefsRepo.saveLocalRegistration(
        fullName = "Талғат Серік",
        phone = "+7 701 777 11 22",
        login = "talgat_old",
        rawPassword = "pass1111",
        email = "talgat@kuiken.kz",
        roleLabel = "Оқушы",
        areaName = "Бейнеу",
        latitude = 45.31,
        longitude = 55.20,
        birthDate = "10.02.2009",
        gender = "Ер",
        schoolClass = "10 «А»",
      ).getOrThrow()

      prefsRepo.saveLocalRegistration(
        fullName = "Мадина Асан",
        phone = "7028883344",
        login = "madina_old",
        rawPassword = "pass2222",
        email = "madina@kuiken.kz",
        roleLabel = "Ата-ана",
        areaName = "Бейнеу",
        latitude = 45.31,
        longitude = 55.20,
        birthDate = "12.04.1985",
        gender = "Әйел",
      ).getOrThrow()

      assertEquals(2, prefsRepo.allLocalAccountsFlow.first().size)

      // 10-digit/8-digit phone variation matches existing normalized phone
      assertEquals("77028883344", UserPrefsRepository.normalizePhone("7028883344"))
      assertEquals("77028883344", UserPrefsRepository.normalizePhone("87028883344"))
      assertEquals("77028883344", UserPrefsRepository.normalizePhone("+7 702 888 33 44"))

      // Delete all non-admin logins cleanly
      prefsRepo.deleteAllNonAdminLocalAccounts()
      assertTrue(prefsRepo.allLocalAccountsFlow.first().isEmpty())
      assertEquals(null, prefsRepo.localRegistrationFlow.first())
      assertFalse(prefsRepo.loginLocal("talgat_old", "pass1111"))

      // Built-in admin login remains reserved and unblocked after non-admin wipe
      val reservedAdminRes =
        prefsRepo.saveLocalRegistration(
          fullName = "Fake Admin",
          phone = "+7 701 000 00 01",
          login = UserPrefsRepository.ADMIN_LOGIN,
          rawPassword = "pass0000",
          email = "fake@kuiken.kz",
          roleLabel = "Оқушы",
          areaName = "Бейнеу",
          latitude = 45.31,
          longitude = 55.20,
        )
      assertTrue(reservedAdminRes.isFailure)
      assertEquals("RESERVED_ADMIN_LOGIN", reservedAdminRes.exceptionOrNull()?.message)

      // Built-in admin email cannot be claimed by regular registrations
      val adminEmailRes =
        prefsRepo.saveLocalRegistration(
          fullName = "Fake Admin Email",
          phone = "+7 701 000 00 02",
          login = "not_admin_1",
          rawPassword = "pass0000",
          email = com.example.model.KuikenGeoDefaults.ADMIN_EMAIL,
          roleLabel = "Оқушы",
          areaName = "Бейнеу",
          latitude = 45.31,
          longitude = 55.20,
        )
      assertTrue(adminEmailRes.isFailure)
      assertEquals("DUPLICATE_EMAIL", adminEmailRes.exceptionOrNull()?.message)

      // Calling one-time upgrade purge again does not error or break fresh state
      prefsRepo.purgeNonAdminAccountsOnUpgradeIfNeeded()
      assertTrue(prefsRepo.allLocalAccountsFlow.first().isEmpty())

      // Previously wiped phone/email is cleared with the old login, while any newly registered phone/email blocks duplicates
      val freshReg =
        prefsRepo.saveLocalRegistration(
          fullName = "Талғат Жаңа",
          phone = "+7 701 777 11 22",
          login = "talgat_new",
          rawPassword = "pass3333",
          email = "talgat@kuiken.kz",
          roleLabel = "Оқушы",
          areaName = "Бейнеу",
          latitude = 45.31,
          longitude = 55.20,
          birthDate = "10.02.2009",
          gender = "Ер",
          schoolClass = "10 «А»",
        )
      assertTrue(freshReg.isSuccess)
      assertEquals(1, prefsRepo.allLocalAccountsFlow.first().size)

      val dup10Digit =
        prefsRepo.saveLocalRegistration(
          fullName = "Басқа Адам",
          phone = "7017771122",
          login = "another_user",
          rawPassword = "pass4444",
          email = "another@kuiken.kz",
          roleLabel = "Оқушы",
          areaName = "Бейнеу",
          latitude = 45.31,
          longitude = 55.20,
        )
      assertTrue(dup10Digit.isFailure)
      assertEquals("DUPLICATE_PHONE", dup10Digit.exceptionOrNull()?.message)

      val dupEmailAfterWipe =
        prefsRepo.saveLocalRegistration(
          fullName = "Үшінші Адам",
          phone = "+7 709 123 45 67",
          login = "third_user",
          rawPassword = "pass5555",
          email = "TALGAT@kuiken.kz",
          roleLabel = "Оқушы",
          areaName = "Бейнеу",
          latitude = 45.31,
          longitude = 55.20,
        )
      assertTrue(dupEmailAfterWipe.isFailure)
      assertEquals("DUPLICATE_EMAIL", dupEmailAfterWipe.exceptionOrNull()?.message)
    }

  @Test
  fun `student registered class matches class schedule catalog automatically`() {
    val classes =
      listOf(
        com.example.model.ClassSchedule(
          className = "5 «А»",
          shift = 1,
          homeroomTeacher = "Teacher 5A",
          homeroomRoom = "№10",
          days = emptyList(),
        ),
        com.example.model.ClassSchedule(
          className = "8 «Ә»",
          shift = 2,
          homeroomTeacher = "Teacher 8AE",
          homeroomRoom = "№18",
          days = emptyList(),
        ),
        com.example.model.ClassSchedule(
          className = "11 «А»",
          shift = 1,
          homeroomTeacher = "Teacher 11A",
          homeroomRoom = "№34",
          days = emptyList(),
        ),
      )

    assertEquals("11 «А»", com.example.ui.MainViewModel.findMatchingScheduleClassName("11 «А»", classes))
    assertEquals("8 «Ә»", com.example.ui.MainViewModel.findMatchingScheduleClassName("8ә", classes))
    assertEquals("5 «А»", com.example.ui.MainViewModel.findMatchingScheduleClassName(" 5 а ", classes))
    assertEquals(null, com.example.ui.MainViewModel.findMatchingScheduleClassName("2 «А»", classes))
  }

  @Test
  fun `kmzh ai json parsing and chapter datastore persistence preserve fields safely`() =
    kotlinx.coroutines.runBlocking {
      val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
      val prefsRepo = UserPrefsRepository(context)
      val uid = "teacher_kmzh_ai_test"
      val samplePdf = java.io.File(context.filesDir, "shared_plan.pdf").apply {
        writeText("%PDF-1.4 sample")
      }

      val rawAiJson =
        """
        {
          "chapter": "3-тарау. Кинематика негіздері",
          "subject": "Физика",
          "className": "9 «А»",
          "lessons": [
            {
              "dateIso": "15.12.2026",
              "topic": "Түзусызықты теңайнымалы қозғалыс",
              "objective": "9.2.1.5 үдеу формуласын қолдану"
            },
            {
              "chapter": "3-тарау. Қайталау",
              "dateIso": "2026-12-17",
              "topic": "Еркін түсу үдеуі",
              "objective": "9.2.1.6 еркін түсу есептерін шығару"
            }
          ]
        }
        """.trimIndent()

      val parsedPlans =
        com.example.data.KmzhPdfAiAnalyzer.parseKmzhJsonResponse(
          jsonString = rawAiJson,
          userId = uid,
          pdfFileName = "physics_9a.pdf",
          pdfInternalPath = samplePdf.absolutePath,
          defaultSubject = "Физика",
          defaultTodayIso = "2026-12-14",
          nowMillis = 12345L,
        )
      assertEquals(2, parsedPlans.size)
      assertEquals("3-тарау. Кинематика негіздері", parsedPlans[0].chapter)
      assertEquals("2026-12-15", parsedPlans[0].dateIso)
      assertEquals("Түзусызықты теңайнымалы қозғалыс", parsedPlans[0].topic)
      assertEquals("9.2.1.5 үдеу формуласын қолдану", parsedPlans[0].objective)
      assertEquals("3-тарау. Қайталау", parsedPlans[1].chapter)

      prefsRepo.upsertShortTermPlansBatch(parsedPlans)
      val saved = prefsRepo.shortTermPlansFlow.first().filter { it.userId == uid }
      assertEquals(2, saved.size)

      // Deleting one row from a multi-row PDF must NOT delete the shared PDF file on disk
      prefsRepo.deleteShortTermPlan(parsedPlans[0].id)
      assertTrue(samplePdf.exists())

      // Deleting the last row referencing the PDF cleans up the file
      prefsRepo.deleteShortTermPlan(parsedPlans[1].id)
      assertFalse(samplePdf.exists())
    }

  @Test
  fun `expired temporary lessons and orphan swaps are pruned from datastore`() =
    kotlinx.coroutines.runBlocking {
      val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
      val prefsRepo = UserPrefsRepository(context)
      val uid = "teacher_prune_test"
      val expired =
        com.example.model.PersonalTempLesson(
          id = "tmp_old",
          userId = uid,
          startDateIso = "2026-12-01",
          endDateIso = "2026-12-07",
          dayIndex = 0,
          lessonNumber = 1,
          shift = 1,
          timeRange = "08:00 – 08:40",
          subject = "Тарих",
          className = "7 «А»",
        )
      val active = expired.copy(id = "tmp_active", startDateIso = "2026-12-10", endDateIso = "2026-12-20", dayIndex = 1)
      prefsRepo.upsertPersonalTempLessonsBatch(listOf(expired, active))
      prefsRepo.savePersonalSwaps(
        uid,
        listOf(
          com.example.model.PersonalLessonSwapOverride("swap_old", uid, "temp_tmp_old", 2, 3, 1)
        ),
      )

      val removed = prefsRepo.pruneExpiredPersonalTempLessons("2026-12-14")
      assertTrue(removed)
      val remainingTemps = prefsRepo.personalTempLessonsFlow.first().filter { it.userId == uid }
      assertEquals(listOf("tmp_active"), remainingTemps.map { it.id })
      val remainingSwaps = prefsRepo.personalLessonSwapsFlow.first().filter { it.userId == uid }
      assertTrue(remainingSwaps.isEmpty())
    }

  @Test
  fun `zavuch panel unlock persists across reads and clears on logout`() =
    kotlinx.coroutines.runBlocking {
      val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
      val prefsRepo = UserPrefsRepository(context)
      assertFalse(prefsRepo.zavuchPanelUnlockedFlow.first())
      prefsRepo.setZavuchPanelUnlocked(true)
      assertTrue(prefsRepo.zavuchPanelUnlockedFlow.first())
      prefsRepo.logoutLocal()
      assertFalse(prefsRepo.zavuchPanelUnlockedFlow.first())
    }

  @Test
  fun `qmzh schedule slots keep unique keys even with duplicate temp lesson entries`() =
    kotlinx.coroutines.runBlocking {
      val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
      val classRepo = com.example.data.ClassScheduleRepository()
      val schoolRepo = SchoolRepository()
      val bundle = classRepo.loadBundleFromAssets(context)
    val teachers =
      classRepo.buildTeacherSchedules(
        bundle,
        schoolRepo.firstShiftPeriods,
        schoolRepo.secondShiftPeriods,
      )
    val targetTeacher = teachers.first()
    val monday =
      Calendar.getInstance().apply {
        set(Calendar.YEAR, 2026)
        set(Calendar.MONTH, Calendar.DECEMBER)
        set(Calendar.DAY_OF_MONTH, 21) // Monday
        set(Calendar.HOUR_OF_DAY, 20)
        set(Calendar.MINUTE, 0)
      }
    val dupTemps =
      listOf(
        com.example.model.PersonalTempLesson(
          id = "dup1",
          userId = "u_t1",
          startDateIso = "2026-12-21",
          endDateIso = "2026-12-27",
          dayIndex = 0,
          lessonNumber = 1,
          shift = 1,
          timeRange = "08:00 – 08:40",
          subject = "Алгебра",
          className = "8 «А»",
        ),
        com.example.model.PersonalTempLesson(
          id = "dup2",
          userId = "u_t1",
          startDateIso = "2026-12-21",
          endDateIso = "2026-12-27",
          dayIndex = 0,
          lessonNumber = 1,
          shift = 1,
          timeRange = "08:00 – 08:40",
          subject = "Геометрия",
          className = "8 «А»",
        ),
      )
    val slots =
      com.example.data.QmzhScheduleWindowHelper.buildUpcomingSlots(
        teacher = targetTeacher,
        userId = "u_t1",
        userTempLessons = dupTemps,
        userSwaps = emptyList(),
        allShortTermPlans = emptyList(),
        firstShiftPeriods = schoolRepo.firstShiftPeriods,
        secondShiftPeriods = schoolRepo.secondShiftPeriods,
        submissions = emptyList(),
        nowCalendar = monday,
      )
    assertEquals(slots.size, slots.map { it.slotKey }.toSet().size)
    // Also verify zero crashes across all 117 real teachers
    teachers.forEach { t ->
      val tSlots =
        com.example.data.QmzhScheduleWindowHelper.buildUpcomingSlots(
          teacher = t,
          userId = "u_${t.teacherId}",
          userTempLessons = emptyList(),
          userSwaps = emptyList(),
          allShortTermPlans = emptyList(),
          firstShiftPeriods = schoolRepo.firstShiftPeriods,
          secondShiftPeriods = schoolRepo.secondShiftPeriods,
          submissions = emptyList(),
          nowCalendar = monday,
        )
      assertEquals(tSlots.size, tSlots.map { it.slotKey }.toSet().size)
    }
  }
}
