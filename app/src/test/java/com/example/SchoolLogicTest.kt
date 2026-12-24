package com.example

import com.example.data.ClassScheduleRepository
import com.example.data.LocalRegistrationRecord
import com.example.data.PdfCacheManager
import com.example.data.SchoolRepository
import com.example.data.UserPrefsRepository
import com.example.model.AppLanguage
import com.example.model.BellStatus
import com.example.model.SchoolShift
import com.example.notifications.LessonReminderScheduler
import com.example.ui.screens.formatDurationMmSs
import com.example.ui.stringsFor
import com.sun.net.httpserver.HttpServer
import java.io.File
import java.net.InetSocketAddress
import java.nio.file.Files
import java.util.Calendar
import java.util.Collections
import kotlinx.coroutines.runBlocking
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SchoolLogicTest {

  @Test
  fun bellClock_detectsActiveFirstShiftLesson() {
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
  fun bellClock_detectsBreakBetweenSecondShiftLessons() {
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
  fun bellClock_detectsWeekendOnSaturdayAndSunday() {
    val repo = SchoolRepository()
    val saturday =
      Calendar.getInstance().apply {
        set(Calendar.YEAR, 2026)
        set(Calendar.MONTH, Calendar.NOVEMBER)
        set(Calendar.DAY_OF_MONTH, 28) // Saturday
        set(Calendar.HOUR_OF_DAY, 10)
        set(Calendar.MINUTE, 0)
      }
    val satSummary = repo.computeLiveBellSummary(saturday)
    assertEquals(BellStatus.WEEKEND, satSummary.status)
    assertEquals(Calendar.SATURDAY, satSummary.dayOfWeek)

    val sunday =
      Calendar.getInstance().apply {
        set(Calendar.YEAR, 2026)
        set(Calendar.MONTH, Calendar.NOVEMBER)
        set(Calendar.DAY_OF_MONTH, 29) // Sunday
        set(Calendar.HOUR_OF_DAY, 15)
        set(Calendar.MINUTE, 0)
      }
    val sunSummary = repo.computeLiveBellSummary(sunday)
    assertEquals(BellStatus.WEEKEND, sunSummary.status)
    assertEquals(Calendar.SUNDAY, sunSummary.dayOfWeek)
  }

  @Test
  fun htmlParser_extractsNewsArticlesFromPortalMarkup() {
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
  fun facebookNewsParser_extractsGraphAndHtmlPostsAndFormatsPublishMessage() {
    val repo = SchoolRepository()
    val graphJson =
      """
      {
        "data": [
          {
            "id": "123456_7890",
            "message": "Күйкен мектебінде олимпиада жеңімпаздары марапатталды\nБарлық оқушыларды құттықтаймыз!",
            "created_time": "2026-11-28T09:15:00+0000",
            "permalink_url": "https://www.facebook.com/kuikenmektep/posts/7890",
            "full_picture": "https://scontent.xx.fbcdn.net/v/olympiad.jpg"
          }
        ]
      }
      """.trimIndent()

    val graphItems =
      repo.parseFacebookGraphJson(graphJson, "https://www.facebook.com/kuikenmektep/")
    assertEquals(1, graphItems.size)
    assertEquals(
      "Күйкен мектебінде олимпиада жеңімпаздары марапатталды",
      graphItems.first().title.kk,
    )
    assertEquals("2026-11-28", graphItems.first().dateLabel)
    assertEquals(
      "https://www.facebook.com/kuikenmektep/posts/7890",
      graphItems.first().articleUrl,
    )
    assertEquals("https://scontent.xx.fbcdn.net/v/olympiad.jpg", graphItems.first().imageUrl)
    assertTrue(graphItems.first().isLiveFromWeb)

    val mbasicHtml =
      """
      <html><body>
        <article>
          <p>Бейнеу ауданы Күйкен мектебінде спорттық жарыс жоғары деңгейде өтті.</p>
          <abbr>27 қараша</abbr>
          <img src="https://scontent.xx.fbcdn.net/v/sport.jpg" />
          <a href="/story.php?story_fbid=101&amp;id=202">Толығырақ</a>
        </article>
      </body></html>
      """.trimIndent()

    val htmlItems =
      repo.parseFacebookHtmlPosts(mbasicHtml, "https://www.facebook.com/kuikenmektep/")
    assertEquals(1, htmlItems.size)
    assertTrue(htmlItems.first().summary.kk.contains("спорттық жарыс"))
    assertEquals(
      "https://www.facebook.com/story.php?story_fbid=101&id=202",
      htmlItems.first().articleUrl,
    )
    assertEquals("27 қараша", htmlItems.first().dateLabel)

    val formatted = repo.formatFacebookPostMessage(graphItems.first(), AppLanguage.KK)
    assertTrue(formatted.contains("[Facebook]"))
    assertTrue(formatted.contains("#КүйкенМектебі"))
  }

  @Test
  fun bilingualStrings_coverKazakhAndRussian() {
    val kk = stringsFor(AppLanguage.KK)
    val ru = stringsFor(AppLanguage.RU)
    assertEquals("«Күйкен жалпы білім беретін мектеп» КММ", kk.appTitle)
    assertEquals("КГУ «Общеобразовательная школа Куйкен»", ru.appTitle)
    assertEquals("Бейнеу ауданы", kk.schoolSubtitle)
    assertEquals("Жиенов Коблан Нурниязович", kk.projectAuthorName)
    assertEquals("https://www.instagram.com/koblan_zhienov", kk.projectAuthorInstagramUrl)
    assertEquals("Бұрынғыларды ашу", kk.loadOlderNewsBtn)
    assertEquals("Показать более ранние", ru.loadOlderNewsBtn)
    assertTrue(kk.navSchedule.isNotBlank())
    assertTrue(ru.navSchedule.isNotBlank())
  }

  @Test
  fun youtubeHelperAndFacebookVideo_extractAndMergeProperly() {
    assertEquals(
      "dQw4w9WgXcQ",
      SchoolRepository.extractYoutubeVideoId("https://youtu.be/dQw4w9WgXcQ"),
    )
    assertEquals(
      "dQw4w9WgXcQ",
      SchoolRepository.extractYoutubeVideoId("https://www.youtube.com/watch?v=dQw4w9WgXcQ&t=5s"),
    )
    assertEquals(
      "dQw4w9WgXcQ",
      SchoolRepository.extractYoutubeVideoId("https://www.youtube.com/shorts/dQw4w9WgXcQ"),
    )
    assertEquals(
      "https://img.youtube.com/vi/dQw4w9WgXcQ/hqdefault.jpg",
      SchoolRepository.youtubeThumbnailUrl("https://youtu.be/dQw4w9WgXcQ"),
    )

    val repo = SchoolRepository()
    val graphWithYt =
      """
      {
        "data": [
          {
            "id": "999_111",
            "message": "Мектеп концерті видеосы https://youtu.be/dQw4w9WgXcQ",
            "created_time": "2026-11-30T10:00:00+0000",
            "permalink_url": "https://www.facebook.com/kuikenmektep/posts/111"
          }
        ]
      }
      """.trimIndent()
    val fbItems =
      repo.parseFacebookGraphJson(graphWithYt, "https://www.facebook.com/kuikenmektep/")
    assertEquals(1, fbItems.size)
    assertEquals("https://youtu.be/dQw4w9WgXcQ", fbItems.first().videoUrl)
    assertEquals(
      "https://img.youtube.com/vi/dQw4w9WgXcQ/hqdefault.jpg",
      fbItems.first().imageUrl,
    )

    val appPost =
      fbItems.first().copy(
        id = "custom_1001",
        articleUrl = "https://www.facebook.com/kuikenmektep/",
      )
    val merged = SchoolRepository.mergeAppAndFacebookNews(listOf(appPost), fbItems)
    assertEquals(2, merged.size)
  }

  @Test
  fun classAndTeacherSchedules_parseFromAssetsAndComputeTenMinuteReminder() {
    val jsonFile =
      listOf(
          File("src/main/assets/class_schedules.json"),
          File("app/src/main/assets/class_schedules.json"),
        )
        .first { it.exists() }

    val repo = ClassScheduleRepository()
    val schoolRepo = SchoolRepository()
    val bundle = repo.parseClassScheduleBundle(jsonFile.readText(Charsets.UTF_8))

    assertEquals(43, bundle.classes.size)
    assertEquals(117, bundle.teachers.size)
    assertTrue(bundle.classes.all { it.days.size == 5 })

    val class8B = bundle.classes.firstOrNull { it.className == "8 «Б»" }
    assertNotNull(class8B)
    assertEquals("Максимова Майра", class8B?.homeroomTeacher)

    val class11A = bundle.classes.firstOrNull { it.className == "11 «А»" }
    assertNotNull(class11A)
    val monLesson1 = class11A?.days?.firstOrNull()?.firstOrNull { it.lessonNumber == 1 }
    assertEquals("Ахметова Н", monLesson1?.slots?.get(0)?.teacherName)
    assertEquals("№34", monLesson1?.slots?.get(0)?.room)

    val teacherSchedules =
      repo.buildTeacherSchedules(bundle, schoolRepo.firstShiftPeriods, schoolRepo.secondShiftPeriods)
    assertEquals(117, teacherSchedules.size)

    val akhmetova = teacherSchedules.firstOrNull { it.teacherId == 29 }
    assertNotNull(akhmetova)
    assertEquals("Ахметова Н", akhmetova?.teacherName)
    assertEquals("№34", akhmetova?.defaultRoom)
    assertTrue((akhmetova?.days?.get(0)?.size ?: 0) >= 2)
    assertEquals("Жиенов К", bundle.teachers[37])
    assertTrue(bundle.teachers.values.none { it.contains("Жиенова") })

    // Test 10-minute before lesson reminder on Monday 07:35 -> expects 07:50 for 08:00 lesson
    val mondayMorning =
      Calendar.getInstance().apply {
        set(Calendar.YEAR, 2026)
        set(Calendar.MONTH, Calendar.NOVEMBER)
        set(Calendar.DAY_OF_MONTH, 23) // Monday
        set(Calendar.HOUR_OF_DAY, 7)
        set(Calendar.MINUTE, 35)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
      }
    val event =
      LessonReminderScheduler.computeNextReminderEvent(
        nowMillis = mondayMorning.timeInMillis,
        selectedTeacher = akhmetova,
        firstShift = schoolRepo.firstShiftPeriods,
        secondShift = schoolRepo.secondShiftPeriods,
        minutesBefore = 10,
      )
    assertNotNull(event)
    assertEquals("08:00", event?.startTimeText)
    val trigCal = Calendar.getInstance().apply { timeInMillis = event!!.triggerAtMillis }
    assertEquals(7, trigCal.get(Calendar.HOUR_OF_DAY))
    assertEquals(50, trigCal.get(Calendar.MINUTE))
  }

  @Test
  fun teacherProfile_resolvesBiographyContactsAndCustomEdits() {
    val jsonFile =
      listOf(
          File("src/main/assets/class_schedules.json"),
          File("app/src/main/assets/class_schedules.json"),
        )
        .first { it.exists() }

    val repo = ClassScheduleRepository()
    val schoolRepo = SchoolRepository()
    val bundle = repo.parseClassScheduleBundle(jsonFile.readText(Charsets.UTF_8))
    val teacherSchedules =
      repo.buildTeacherSchedules(bundle, schoolRepo.firstShiftPeriods, schoolRepo.secondShiftPeriods)

    val akhmetova = teacherSchedules.first { it.teacherId == 29 }
    assertTrue(akhmetova.taughtSubjects.isNotEmpty())
    assertTrue(akhmetova.taughtClasses.isNotEmpty())

    val bioKk = com.example.data.TeacherProfileHelper.resolvedBiography(akhmetova, AppLanguage.KK)
    val bioRu = com.example.data.TeacherProfileHelper.resolvedBiography(akhmetova, AppLanguage.RU)
    assertTrue(bioKk.contains(akhmetova.teacherName))
    assertTrue(bioRu.contains(akhmetova.teacherName))
    assertEquals("АН", com.example.data.TeacherProfileHelper.initials(akhmetova.teacherName))
    assertEquals(
      schoolRepo.schoolFacts.phoneDisplay,
      com.example.data.TeacherProfileHelper.resolvedPhone(akhmetova, schoolRepo.schoolFacts),
    )

    val edited =
      com.example.data.ScheduleMutationHelper.upsertTeacher(
        current = teacherSchedules,
        teacherId = akhmetova.teacherId,
        name = akhmetova.teacherName,
        defaultRoom = "№35",
        homeroomClass = akhmetova.homeroomClass,
        phone = "+7 701 555 44 33",
        email = "akhmetova@kuiken.edu.kz",
        biography = "Жоғары санатты пән мұғалімі.",
      )
    val updatedTeacher = edited.first { it.teacherId == akhmetova.teacherId }
    assertEquals("+7 701 555 44 33", com.example.data.TeacherProfileHelper.resolvedPhone(updatedTeacher, schoolRepo.schoolFacts))
    assertEquals("akhmetova@kuiken.edu.kz", com.example.data.TeacherProfileHelper.resolvedEmail(updatedTeacher, schoolRepo.schoolFacts))
    assertEquals("Жоғары санатты пән мұғалімі.", com.example.data.TeacherProfileHelper.resolvedBiography(updatedTeacher, AppLanguage.KK))
  }

  @Test
  fun mapsApiKeyValidation_rejectsPlaceholdersAndUuidKeys() {
    assertFalse(com.example.ui.screens.isLikelyGoogleMapsApiKey(""))
    assertFalse(com.example.ui.screens.isLikelyGoogleMapsApiKey("MY_MAPS_API_KEY"))
    assertFalse(com.example.ui.screens.isLikelyGoogleMapsApiKey("a66f3d50-45f8-4a67-aff8-4ca8c80f457c"))
    assertTrue(com.example.ui.screens.isLikelyGoogleMapsApiKey("AIzaSyDummyKeyForValidationCheck1234567890"))
  }

  @Test
  fun webMercatorMath_roundTripsSchoolCoordinates() {
    val lat = com.example.model.KuikenGeoDefaults.SCHOOL_LAT
    val lng = com.example.model.KuikenGeoDefaults.SCHOOL_LNG
    assertEquals(45.305234, lat, 0.000001)
    assertEquals(55.169442, lng, 0.000001)
    val zoom = 15
    val worldX = com.example.ui.screens.WebMercatorMath.lonToWorldX(lng, zoom)
    val worldY = com.example.ui.screens.WebMercatorMath.latToWorldY(lat, zoom)
    val backLng = com.example.ui.screens.WebMercatorMath.worldXToLon(worldX, zoom)
    val backLat = com.example.ui.screens.WebMercatorMath.worldYToLat(worldY, zoom)
    assertEquals(lng, backLng, 0.0001)
    assertEquals(lat, backLat, 0.0001)
  }

  @Test
  fun facebookScriptJsonParser_extractsPostsAndBaselineNewsIsPopulated() {
    val repo = SchoolRepository()
    assertTrue(repo.baselineNews.size >= 4)
    assertEquals("https://www.facebook.com/kuikenom/", SchoolRepository.defaultFacebookUrl())

    val modernScriptHtml =
      """
      <html><head>
      <meta content="Күйкен жалпы білім беретін мектебі. 520 likes · 12 talking about this." property="og:description" />
      </head><body>
      <script>
      {"node":{"comet_sections":{"content":{"story":{"message":{"__typename":"TextWithEntities","delight_ranges":[],"ranges":[],"text":"Күйкен мектебінде ғылыми жобалар байқауы сәтті өтті! https:\/\/youtu.be\/dQw4w9WgXcQ"},"permalink_url":"https:\/\/www.facebook.com\/kuikenom\/posts\/4455"}}}}}
      </script>
      </body></html>
      """.trimIndent()

    val parsed =
      repo.parseFacebookHtmlPosts(modernScriptHtml, "https://www.facebook.com/kuikenom/")
    assertEquals(1, parsed.size)
    assertTrue(parsed.first().summary.kk.contains("ғылыми жобалар"))
    assertEquals("https://youtu.be/dQw4w9WgXcQ", parsed.first().videoUrl)
    assertEquals(
      "https://www.facebook.com/kuikenom/posts/4455",
      parsed.first().articleUrl,
    )

    val pluginHtml =
      """
      <div class="_1dwg _1w_m _q7o userContentWrapper">
        <abbr data-utime="1795944600">30 қараша</abbr>
        <div class="_5pbx userContent" data-testid="post_message">
          <p>«Күйкен жалпы білім беретін мектеп» оқушылары облыстық олимпиадада жүлдегер атанды.</p>
        </div>
        <img src="https://scontent.xx.fbcdn.net/v/kuikenom_award.jpg" />
        <a href="/kuikenom/posts/9988">Толығырақ</a>
      </div>
      """.trimIndent()
    val pluginParsed =
      repo.parseFacebookHtmlPosts(pluginHtml, "https://www.facebook.com/kuikenom/")
    assertEquals(1, pluginParsed.size)
    assertTrue(pluginParsed.first().summary.kk.contains("облыстық олимпиадада"))
    assertEquals("https://www.facebook.com/kuikenom/posts/9988", pluginParsed.first().articleUrl)
    assertEquals("https://scontent.xx.fbcdn.net/v/kuikenom_award.jpg", pluginParsed.first().imageUrl)
  }

  @Test
  fun mapTileCache_providesMultiProviderFallbacksForStreetAndSatellite() {
    val streetUrls =
      com.example.ui.screens.MapTileCache.tileUrls(
        com.example.ui.screens.MapLayerMode.STREET,
        15,
        21412,
        11790,
      )
    assertTrue(streetUrls.size >= 3)
    assertTrue(streetUrls[0].contains("arcgisonline.com"))
    assertTrue(streetUrls[1].contains("cartocdn.com"))
    assertTrue(streetUrls[2].contains("openstreetmap.org"))

    val satUrls =
      com.example.ui.screens.MapTileCache.tileUrls(
        com.example.ui.screens.MapLayerMode.SATELLITE,
        15,
        21412,
        11790,
      )
    assertTrue(satUrls.size >= 2)
    assertTrue(satUrls[0].contains("World_Imagery"))
  }

  @Test
  fun rssAndAtomParser_extractsFeedItemsMediaAndYoutubeLinks() {
    val repo = SchoolRepository()
    val rssXml =
      """
      <?xml version="1.0" encoding="UTF-8"?>
      <rss version="2.0" xmlns:content="http://purl.org/rss/1.0/modules/content/">
        <channel>
          <title>Kuiken School</title>
          <item>
            <title><![CDATA[Күйкен мектебінде Абай оқулары өтті]]></title>
            <link>https://kuikenmektep.edu.kz/kk/abai-readings</link>
            <pubDate>Sat, 28 Nov 2026 09:00:00 +0500</pubDate>
            <category><![CDATA[Іс-шара]]></category>
            <enclosure url="/uploads/abai.jpg" type="image/jpeg" />
            <content:encoded><![CDATA[<p>Мектеп оқушылары Абай өлеңдерін жатқа оқыды. Видео: https://youtu.be/dQw4w9WgXcQ</p>]]></content:encoded>
          </item>
        </channel>
      </rss>
      """.trimIndent()

    val rssItems = repo.parseRssOrAtomFeed(rssXml, "https://kuikenmektep.edu.kz/kk/feed/")
    assertEquals(1, rssItems.size)
    assertEquals("Күйкен мектебінде Абай оқулары өтті", rssItems[0].title.kk)
    assertEquals("28 Nov 2026", rssItems[0].dateLabel)
    assertEquals("https://kuikenmektep.edu.kz/kk/abai-readings", rssItems[0].articleUrl)
    assertEquals("https://kuikenmektep.edu.kz/uploads/abai.jpg", rssItems[0].imageUrl)
    assertEquals("https://youtu.be/dQw4w9WgXcQ", rssItems[0].videoUrl)
    assertTrue(rssItems[0].isLiveFromWeb)

    val atomXml =
      """
      <?xml version="1.0" encoding="UTF-8"?>
      <feed xmlns="http://www.w3.org/2005/Atom" xmlns:media="http://search.yahoo.com/mrss/">
        <entry>
          <title>Робототехника үйірмесінің жаңа жетістігі</title>
          <link rel="alternate" href="https://kuikenmektep.edu.kz/kk/robotics-win" />
          <published>2026-11-29T12:00:00Z</published>
          <category term="Олимпиада" />
          <media:thumbnail url="https://kuikenmektep.edu.kz/img/robot.png" />
          <summary>Күйкен мектебінің командасы облыстық кезеңде жүлделі орын алды.</summary>
        </entry>
      </feed>
      """.trimIndent()

    val atomItems = repo.parseRssOrAtomFeed(atomXml, "https://kuikenmektep.edu.kz/atom.xml")
    assertEquals(1, atomItems.size)
    assertEquals("2026-11-29", atomItems[0].dateLabel)
    assertEquals("Олимпиада", atomItems[0].category.kk)
    assertEquals("https://kuikenmektep.edu.kz/img/robot.png", atomItems[0].imageUrl)
  }

  @Test
  fun wpJsonAndHtmlFeedDiscovery_extractPostsAndFeedLinks() {
    val repo = SchoolRepository()
    val htmlWithLink =
      """
      <html><head>
        <link rel="alternate" type="application/rss+xml" title="RSS" href="/kk/custom-news-feed/" />
      </head><body></body></html>
      """.trimIndent()
    val discovered = repo.discoverFeedLinksFromHtml(htmlWithLink, "https://kuikenmektep.edu.kz/kk/")
    assertEquals(listOf("https://kuikenmektep.edu.kz/kk/custom-news-feed/"), discovered)

    val wpJson =
      """
      [
        {
          "id": 42,
          "date": "2026-11-29T08:30:00",
          "link": "https://kuikenmektep.edu.kz/kk/stem-lab",
          "title": { "rendered": "STEM зертханасы ашылды" },
          "excerpt": { "rendered": "<p>Жаңа цифрлық кабинет оқушыларға есігін айқара ашты.</p>" },
          "_embedded": {
            "wp:featuredmedia": [
              { "source_url": "https://kuikenmektep.edu.kz/wp-content/uploads/stem.jpg" }
            ]
          }
        }
      ]
      """.trimIndent()
    val wpItems = repo.parseWpJsonPosts(wpJson, "https://kuikenmektep.edu.kz/")
    assertEquals(1, wpItems.size)
    assertEquals("STEM зертханасы ашылды", wpItems[0].title.kk)
    assertEquals("2026-11-29", wpItems[0].dateLabel)
    assertEquals("https://kuikenmektep.edu.kz/wp-content/uploads/stem.jpg", wpItems[0].imageUrl)
  }

  @Test
  fun newsRepository_logsRedactedHttpAndResolvesRssFallbackOverHttp() = runBlocking {
    val logs = Collections.synchronizedList(mutableListOf<String>())
    val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    try {
      server.createContext("/kuikenmektep/posts") { exchange ->
        val body =
          """{"error":{"message":"Invalid OAuth access token.","type":"OAuthException","code":190}}"""
            .toByteArray(Charsets.UTF_8)
        exchange.responseHeaders.add("Content-Type", "application/json")
        exchange.sendResponseHeaders(400, body.size.toLong())
        exchange.responseBody.use { it.write(body) }
      }
      server.createContext("/kuikenmektep/feed") { exchange ->
        val body =
          """{"error":{"message":"Invalid OAuth access token.","type":"OAuthException","code":190}}"""
            .toByteArray(Charsets.UTF_8)
        exchange.responseHeaders.add("Content-Type", "application/json")
        exchange.sendResponseHeaders(400, body.size.toLong())
        exchange.responseBody.use { it.write(body) }
      }
      server.createContext("/kk/feed/") { exchange ->
        val rss =
          """
          <?xml version="1.0" encoding="UTF-8"?>
          <rss version="2.0"><channel>
            <item>
              <title>Бейнеу ауданындағы үздік мектеп жаңалығы</title>
              <link>http://127.0.0.1/news/1</link>
              <pubDate>Sun, 29 Nov 2026 10:00:00 +0500</pubDate>
              <description>Мектеп оқушылары математика байқауында жеңімпаз атанды.</description>
            </item>
            <item>
              <title>Ата-аналар жиналысының кестесі жарияланды</title>
              <link>http://127.0.0.1/news/2</link>
              <pubDate>Sat, 28 Nov 2026 11:00:00 +0500</pubDate>
              <description>Барлық сыныптар бойынша кездесу уақыты бекітілді.</description>
            </item>
          </channel></rss>
          """.trimIndent().toByteArray(Charsets.UTF_8)
        exchange.responseHeaders.add("Content-Type", "application/rss+xml; charset=utf-8")
        exchange.sendResponseHeaders(200, rss.size.toLong())
        exchange.responseBody.use { it.write(rss) }
      }
      server.start()

      val baseUrl = "http://127.0.0.1:${server.address.port}"
      val sink: (String) -> Unit = { msg -> logs.add(msg) }
      val repo = SchoolRepository(client = SchoolRepository.createDefaultClient(sink), logSink = sink)

      val result =
        repo.fetchFacebookNews(
          language = AppLanguage.KK,
          pageIdOverride = "kuikenmektep",
          graphBaseOverride = baseUrl,
          siteBaseOverride = baseUrl,
          customRssOverride = "",
          skipPublicFacebook = true,
          graphTokenOverride = "SUPER_SECRET_TEST_TOKEN_999",
        )

      val diagDump = "diagnostics=${result.diagnostics} logs=$logs"
      assertTrue(diagDump, result.isLiveConnected)
      assertFalse(diagDump, result.isFacebookLive)
      assertEquals(diagDump, "RSS Feed", result.sourceName)
      assertEquals(diagDump, 2, result.items.size)
      assertTrue(diagDump, logs.any { it.contains("access_token=***REDACTED***") })
      assertFalse(diagDump, logs.any { it.contains("SUPER_SECRET_TEST_TOKEN_999") })
      val parsedErr =
        repo.parseFacebookGraphError(
          """{"error":{"message":"Invalid OAuth access token.","type":"OAuthException","code":190,"error_subcode":463}}"""
        )
      assertNotNull(parsedErr)
      assertTrue(parsedErr!!.contains("OAuthException code=190/463"))
      assertTrue(diagDump, result.diagnostics.any { it.contains("OAuthException") && it.contains("code=190") })
      assertTrue(diagDump, result.diagnostics.any { it.contains("RSS") && it.contains("HTTP 200") })
    } finally {
      server.stop(0)
    }
  }

  @Test
  fun newsRepository_retriesGraphMinimalFieldsOnCode100AndTargetsKuikenom() = runBlocking {
    val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    try {
      server.createContext("/kuikenom/posts") { exchange ->
        val query = exchange.requestURI.rawQuery.orEmpty()
        if (query.contains("attachments")) {
          val err =
            """{"error":{"message":"(#100) Tried accessing nonexisting field","type":"OAuthException","code":100}}"""
              .toByteArray(Charsets.UTF_8)
          exchange.responseHeaders.add("Content-Type", "application/json")
          exchange.sendResponseHeaders(400, err.size.toLong())
          exchange.responseBody.use { it.write(err) }
        } else {
          val ok =
            """
            {
              "data": [
                {
                  "id": "kuikenom_1",
                  "message": "Күйкен мектебі жаңалықтары: kuikenom парақшасынан тікелей жазба!",
                  "created_time": "2026-11-30T14:00:00+0000",
                  "permalink_url": "https://www.facebook.com/kuikenom/posts/101",
                  "full_picture": "https://scontent.xx.fbcdn.net/v/kuikenom1.jpg"
                }
              ]
            }
            """.trimIndent().toByteArray(Charsets.UTF_8)
          exchange.responseHeaders.add("Content-Type", "application/json")
          exchange.sendResponseHeaders(200, ok.size.toLong())
          exchange.responseBody.use { it.write(ok) }
        }
      }
      server.start()

      val baseUrl = "http://127.0.0.1:${server.address.port}"
      val repo = SchoolRepository(client = SchoolRepository.createDefaultClient())
      val result =
        repo.fetchFacebookNews(
          language = AppLanguage.KK,
          pageIdOverride = "kuikenom",
          graphBaseOverride = baseUrl,
          siteBaseOverride = baseUrl,
          customRssOverride = "",
          skipPublicFacebook = true,
          graphTokenOverride = "TEST_TOKEN",
        )
      assertTrue(result.isLiveConnected)
      assertTrue(result.isFacebookLive)
      assertEquals("Facebook Graph API", result.sourceName)
      assertEquals("kuikenom", result.pageId)
      assertEquals(1, result.items.size)
      assertEquals("https://www.facebook.com/kuikenom/posts/101", result.items.first().articleUrl)
    } finally {
      server.stop(0)
    }
  }

  @Test
  fun newsSorting_ordersNewestFirstAndExtractsRelayNativeMediaAndTimestamps() {
    val repo = SchoolRepository()

    // 1. Relay JSON with creation_time, multi-photo fbcdn, and native playable_url MP4 stream
    val relayHtml =
      """
      <html><body><script>
      {"node":{"creation_time":1795944600,"attachments":[{"media":{"image":{"uri":"https:\/\/scontent.xx.fbcdn.net\/v\/photo1.jpg"}},"playable_url_quality_hd":"https:\/\/video.xx.fbcdn.net\/v\/clip_hd.mp4"}],"story":{"message":{"text":"Күйкен мектебінде жаңа фото және бейне есеп жарияланды!"},"permalink_url":"https:\/\/www.facebook.com\/kuikenmektep\/posts\/8899"},"sub":[{"uri":"https:\/\/scontent.xx.fbcdn.net\/v\/photo2.jpg"}]}}
      </script></body></html>
      """.trimIndent()

    val relayPosts =
      repo.parseFacebookHtmlPosts(relayHtml, "https://www.facebook.com/kuikenmektep/")
    assertEquals(1, relayPosts.size)
    val post = relayPosts.first()
    assertEquals(1795944600L * 1000L, post.publishedAtMillis)
    assertEquals("https://video.xx.fbcdn.net/v/clip_hd.mp4", post.videoUrl)
    assertTrue(SchoolRepository.isDirectVideoStreamUrl(post.videoUrl))
    assertTrue(post.mediaUrls.contains("https://scontent.xx.fbcdn.net/v/photo1.jpg"))
    assertTrue(post.mediaUrls.contains("https://scontent.xx.fbcdn.net/v/photo2.jpg"))
    assertEquals(2, post.mediaUrls.size)

    // 2. Graph API multi-photo subattachments + ISO timestamp sorting
    val graphJson =
      """
      {
        "data": [
          {
            "id": "old_1",
            "message": "Ескі жаңалық мәтіні бар хабарландыру",
            "created_time": "2026-11-20T08:00:00+0000",
            "full_picture": "https://scontent.xx.fbcdn.net/v/old1.jpg"
          },
          {
            "id": "new_2",
            "message": "Жаңа оқиға: мектеп олимпиадасы",
            "created_time": "2026-11-29T15:30:00+0000",
            "full_picture": "https://scontent.xx.fbcdn.net/v/new1.jpg",
            "attachments": {
              "data": [
                {
                  "type": "album",
                  "subattachments": {
                    "data": [
                      { "media": { "image": { "src": "https://scontent.xx.fbcdn.net/v/new2.jpg" } } },
                      { "media": { "image": { "src": "https://scontent.xx.fbcdn.net/v/new3.jpg" } } }
                    ]
                  }
                }
              ]
            }
          }
        ]
      }
      """.trimIndent()
    val graphItems =
      repo.parseFacebookGraphJson(graphJson, "https://www.facebook.com/kuikenmektep/")
    assertEquals(2, graphItems.size)
    assertEquals(3, graphItems[1].mediaUrls.size)
    assertTrue(graphItems[1].publishedAtMillis > graphItems[0].publishedAtMillis)

    // 3. Merge + chronological sorting places newest timestamp first
    val customMiddle =
      com.example.model.SchoolNewsItem(
        id = "custom_mid",
        title = com.example.model.LocalizedText("Аралық жаңалық", "Промежуточная"),
        dateLabel = "25.11.2026 • 12:00",
        category = com.example.model.LocalizedText("Facebook", "Facebook"),
        summary = com.example.model.LocalizedText("Мазмұн", "Содержание"),
        imageUrl = null,
        articleUrl = "https://www.facebook.com/kuikenmektep/",
        isLiveFromWeb = false,
        publishedAtMillis = SchoolRepository.parseDateLabelToMillis("25.11.2026 • 12:00"),
      )
    val mergedSorted = SchoolRepository.mergeAppAndFacebookNews(listOf(customMiddle), graphItems)
    assertEquals(listOf("fb_new_2", "custom_mid", "fb_old_1"), mergedSorted.map { it.id })

    // 4. Site HTML parser extracts real <p> excerpt instead of stub placeholder
    val siteHtml =
      """
      <html><body>
        <article>
          <img src="/uploads/sport1.jpg" />
          <img src="/uploads/sport2.jpg" />
          <time datetime="2026-11-28T11:20:00">28.11.2026</time>
          <a href="/kk/news/sport-fest">«Тең мүмкіндіктер» спорт фестивалі өтті</a>
          <p>Мектеп оқушылары инклюзивті спорт жарысында жоғары нәтиже көрсетіп, марапатталды.</p>
        </article>
      </body></html>
      """.trimIndent()
    val htmlParsed = repo.parseHtmlNews(siteHtml, "https://kuikenmektep.edu.kz/")
    assertEquals(1, htmlParsed.size)
    assertTrue(htmlParsed[0].summary.kk.contains("инклюзивті спорт жарысында"))
    assertFalse(htmlParsed[0].summary.kk.contains("Толық мәтінді оқу үшін"))
    assertEquals(2, htmlParsed[0].mediaUrls.size)
    assertTrue(htmlParsed[0].publishedAtMillis > 0L)
  }

  @Test
  fun htmlImageExtractor_handlesLazySrcsetCssBackgroundAndSkipsJunk() {
    val repo = SchoolRepository()
    assertEquals("Наурызбай Сымбат", repo.schoolFacts.director)

    val html =
      """
      <div>
        <img src="https://kuikenmektep.edu.kz/wp-content/themes/school/logo.png" />
        <img src="data:image/gif;base64,R0lGODlhAQAB" />
        <img src="/wp-content/blank.png" data-src="/uploads/festival.jpg" />
        <img src="/wp-content/placeholder.jpg" />
        <img data-lazy-src="http://cdn.example.org/photos/event_main.jpg" />
        <img srcset="https://kuikenmektep.edu.kz/img/small.jpg 320w, https://kuikenmektep.edu.kz/img/large.jpg 1024w" />
        <div style="background-image:url(https\3a //scontent.xx.fbcdn.net/v/bg_photo.jpg)"></div>
      </div>
      """.trimIndent()

    val extracted = repo.extractHtmlImageUrls(html, "https://kuikenmektep.edu.kz/")
    assertFalse(extracted.any { it.contains("logo.png") })
    assertFalse(extracted.any { it.contains("blank.png") })
    assertFalse(extracted.any { it.contains("placeholder.jpg") })
    assertFalse(extracted.any { it.startsWith("data:") })
    assertTrue(extracted.contains("https://kuikenmektep.edu.kz/uploads/festival.jpg"))
    assertTrue(extracted.contains("https://cdn.example.org/photos/event_main.jpg"))
    assertTrue(extracted.contains("https://kuikenmektep.edu.kz/img/large.jpg"))
    assertTrue(extracted.contains("https://scontent.xx.fbcdn.net/v/bg_photo.jpg"))

    val fbOnly = repo.extractHtmlImageUrls(html, "https://www.facebook.com/kuikenmektep/", requireFbCdn = true)
    assertEquals(listOf("https://scontent.xx.fbcdn.net/v/bg_photo.jpg"), fbOnly)
  }

  @Test
  fun lockScreenNotifier_buildsLessonBreakAndWeekendSchedulesWithBoundaryRefresh() {
    val schoolRepo = SchoolRepository()
    val classRepo = ClassScheduleRepository()
    val jsonFile =
      listOf(
          File("src/main/assets/class_schedules.json"),
          File("app/src/main/assets/class_schedules.json"),
        )
        .first { it.exists() }
    val bundle = classRepo.parseClassScheduleBundle(jsonFile.readText(Charsets.UTF_8))
    val class11A = bundle.classes.first { it.className == "11 «А»" }

    // Active lesson 1 at Monday 08:15
    val activeCal =
      Calendar.getInstance().apply {
        set(Calendar.YEAR, 2026)
        set(Calendar.MONTH, Calendar.NOVEMBER)
        set(Calendar.DAY_OF_MONTH, 23)
        set(Calendar.HOUR_OF_DAY, 8)
        set(Calendar.MINUTE, 15)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
      }
    val activeContent =
      com.example.notifications.LockScreenScheduleNotifier.buildLockScreenContent(
        now = activeCal,
        language = AppLanguage.KK,
        selectedClass = class11A,
        firstShift = schoolRepo.firstShiftPeriods,
        secondShift = schoolRepo.secondShiftPeriods,
      )
    assertTrue(activeContent.title.contains("1."))
    assertTrue(activeContent.title.contains("25 мин қалды"))
    assertTrue(activeContent.summary.contains("11 «А»"))
    assertTrue(activeContent.bigText.contains("11 «А»"))
    assertTrue(activeContent.nextRefreshAtMillis > activeCal.timeInMillis)

    // Weekend notice in RU
    val weekendCal =
      Calendar.getInstance().apply {
        set(Calendar.YEAR, 2026)
        set(Calendar.MONTH, Calendar.NOVEMBER)
        set(Calendar.DAY_OF_MONTH, 29)
        set(Calendar.HOUR_OF_DAY, 11)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
      }
    val weekendContent =
      com.example.notifications.LockScreenScheduleNotifier.buildLockScreenContent(
        now = weekendCal,
        language = AppLanguage.RU,
        selectedClass = class11A,
        firstShift = schoolRepo.firstShiftPeriods,
        secondShift = schoolRepo.secondShiftPeriods,
      )
    assertTrue(weekendContent.title.contains("Выходной"))
    assertTrue(weekendContent.bigText.contains("Понедельник"))
  }

  @Test
  fun facebookPageSlugExtractor_handlesUrlsHandlesIdsAndOverrides() {
    assertEquals("kuikenom", SchoolRepository.extractFacebookPageSlug("kuikenom"))
    assertEquals(
      "kuikenom",
      SchoolRepository.extractFacebookPageSlug("https://www.facebook.com/kuikenom"),
    )
    assertEquals(
      "kuikenom",
      SchoolRepository.extractFacebookPageSlug("https://m.facebook.com/kuikenom/?ref=bookmarks"),
    )
    assertEquals(
      "kuikenom",
      SchoolRepository.extractFacebookPageSlug("@kuikenom"),
    )
    assertEquals(
      "965467713317070",
      SchoolRepository.extractFacebookPageSlug("https://www.facebook.com/profile.php?id=965467713317070"),
    )
    assertEquals(
      "custom_school_page",
      SchoolRepository.resolvedFacebookPageId("https://www.facebook.com/custom_school_page/"),
    )
    assertEquals(
      "https://www.facebook.com/custom_school_page/",
      SchoolRepository.defaultFacebookUrl("https://fb.com/custom_school_page"),
    )
  }

  @Test
  fun newsSocialKeyHelper_normalizesStableAndVolatileIds() {
    val baseline =
      com.example.model.SchoolNewsItem(
        id = "fb_baseline_1",
        title = com.example.model.LocalizedText("Тақырып", "Заголовок"),
        dateLabel = "2026-12-01",
        category = com.example.model.LocalizedText("Facebook", "Facebook"),
        summary = com.example.model.LocalizedText("Мәтін", "Текст"),
        imageUrl = null,
        articleUrl = "https://www.facebook.com/kuikenom/",
        isLiveFromWeb = false,
      )
    assertEquals("fb_baseline_1", com.example.data.NewsSocialRepository.newsKeyFor(baseline))

    val scraped1 =
      baseline.copy(
        id = "fb_post_0",
        articleUrl = "https://www.facebook.com/kuikenom/posts/pfbid02abc123",
      )
    val scraped2 =
      scraped1.copy(
        id = "fb_post_4",
      )
    val key1 = com.example.data.NewsSocialRepository.newsKeyFor(scraped1)
    val key2 = com.example.data.NewsSocialRepository.newsKeyFor(scraped2)
    assertEquals(key1, key2)
    assertTrue(com.example.data.NewsSocialRepository.isValidFirestoreId(key1))
  }

  @Test
  fun clubsModulesData_coversAllFourInAppSections() {
    val repo = SchoolRepository()
    val clubsSection =
      repo.schoolLifeSections.first { it.category == com.example.model.SchoolLifeCategory.CLUBS }
    val kkHighlights = clubsSection.highlights.map { it.kk }
    assertTrue(kkHighlights.contains("ҰБТ дайындық тесттер"))
    assertTrue(kkHighlights.contains("Олимпиадаға дайындық"))
    assertTrue(kkHighlights.contains("Үйірмелер кестесі"))
    assertTrue(kkHighlights.contains("ОЖСБ және PISA"))

    assertEquals(4, com.example.data.ClubsDataRepository.entSubjects.size)
    com.example.data.ClubsDataRepository.entSubjects.forEach { subj ->
      val qs =
        com.example.data.ClubsDataRepository.entQuestions.filter { it.subjectId == subj.id }
      assertTrue(qs.isNotEmpty())
      qs.forEach { q -> assertTrue(q.correctIndex in q.options.indices) }
    }
    assertTrue(com.example.data.ClubsDataRepository.olympiadTracks.isNotEmpty())
    assertTrue(com.example.data.ClubsDataRepository.clubsSchedule.isNotEmpty())
    assertTrue(com.example.data.ClubsDataRepository.pisaOjsbTasks.isNotEmpty())
    com.example.data.ClubsDataRepository.pisaOjsbTasks.forEach { task ->
      assertTrue(task.correctIndex in task.options.indices)
    }
  }

  @Test
  fun entBankAndOlympiadCatalog_verifyRealDatasetsAndZeroDuplicates() {
    val entFile =
      listOf(
          File("src/main/assets/ent_bank.json"),
          File("app/src/main/assets/ent_bank.json"),
        )
        .first { it.exists() }
    val sections =
      com.example.data.ClubsDataRepository.parseEntBankJson(entFile.readText(Charsets.UTF_8))

    assertTrue("Expected at least 10 ENT sections", sections.size >= 10)
    assertFalse(sections.first().isGeneral)
    assertTrue("Last ENT section must be General Test", sections.last().isGeneral)
    assertEquals("general", sections.last().id)
    assertTrue(sections.last().title.kk.contains("Жалпы тест"))

    sections.forEach { section ->
      assertEquals("Section ${section.id} must have 30 variants", 30, section.variants.size)
      val seenQuestions = HashSet<String>()
      section.variants.forEachIndexed { idx, variant ->
        assertEquals(idx + 1, variant.variantNumber)
        assertTrue(variant.questions.isNotEmpty())
        when (section.id) {
          "reading_lit", "math_lit" -> assertEquals(10, variant.questions.size)
          "history_kz" -> assertEquals(20, variant.questions.size)
          "general" -> assertEquals(20, variant.questions.size)
          else -> assertEquals(40, variant.questions.size)
        }
        variant.questions.forEachIndexed { qIdx, q ->
          val normalized = q.question.replace(Regex("\\s+"), " ").trim().lowercase()
          assertTrue(
            "Duplicate question in ${section.id}: ${q.question}",
            seenQuestions.add(normalized),
          )
          val isProfileMulti =
            section.id !in setOf("reading_lit", "math_lit", "history_kz", "general") &&
              qIdx in 30..34
          if (isProfileMulti) {
            assertEquals(6, q.options.size)
            assertTrue(q.isMultipleChoice)
            assertEquals(2, q.points)
            assertTrue(q.correctIndices.isNotEmpty())
            assertTrue(q.correctIndices.all { it in q.options.indices })
          } else {
            assertEquals(4, q.options.size)
            assertFalse(q.isMultipleChoice)
            assertEquals(1, q.points)
          }
          assertTrue(q.correctIndex in q.options.indices)
        }
      }
    }

    val stdV1 =
      com.example.data.ClubsDataRepository.buildGeneralEntVariant(
        sections = sections,
        track = com.example.model.EntGeneralTrack.STANDARD,
        pair = com.example.data.ClubsDataRepository.entProfilePairs.first(),
        variantNumber = 1,
      )
    assertEquals(120, stdV1.questions.size)
    assertEquals(130, stdV1.questions.sumOf { it.points })
    assertEquals(10, stdV1.questions.count { it.subjectId == "reading_lit" })
    assertEquals(10, stdV1.questions.count { it.subjectId == "math_lit" })
    assertEquals(20, stdV1.questions.count { it.subjectId == "history_kz" })
    assertEquals(40, stdV1.questions.count { it.subjectId == "math" })
    assertEquals(40, stdV1.questions.count { it.subjectId == "physics" })

    val creativeV30 =
      com.example.data.ClubsDataRepository.buildGeneralEntVariant(
        sections = sections,
        track = com.example.model.EntGeneralTrack.CREATIVE,
        pair = null,
        variantNumber = 30,
      )
    assertEquals(30, creativeV30.questions.size)
    assertEquals(30, creativeV30.questions.sumOf { it.points })
    assertEquals(10, creativeV30.questions.count { it.subjectId == "reading_lit" })
    assertEquals(20, creativeV30.questions.count { it.subjectId == "history_kz" })

    val multiQ = stdV1.questions.first { it.isMultipleChoice }
    val correctSet = multiQ.correctIndices.toSet()
    assertEquals(2, com.example.data.ClubsDataRepository.scoreQuestion(multiQ, correctSet))
    val oneLess = if (correctSet.size > 1) correctSet.drop(1).toSet() else correctSet + ((0..5).first { it !in correctSet })
    assertEquals(1, com.example.data.ClubsDataRepository.scoreQuestion(multiQ, oneLess))
    val wrongOnly = setOf((0..5).first { it !in correctSet })
    assertEquals(0, com.example.data.ClubsDataRepository.scoreQuestion(multiQ, wrongOnly))

    val catalog = com.example.data.OlympiadBooksCatalog.subjects
    assertTrue(catalog.size >= 8)
    catalog.forEach { subject ->
      assertTrue("${subject.id} must contain PDF books", subject.resources.isNotEmpty())
      val gradeKeys = subject.resources.map { it.gradeKey }.toSet()
      assertTrue("${subject.id} should be divided by grades", gradeKeys.size >= 2)
      subject.resources.forEach { book ->
        assertTrue(book.pdfUrl.startsWith("https://"))
        assertTrue(book.title.kk.isNotBlank())
        assertTrue(book.sourceLabel.isNotBlank())
      }
    }
  }

  @Test
  fun facebookParser_handlesNestedRelayRangesRelativeDatesAndWebFallback() = runBlocking {
    val repo = SchoolRepository()
    val fixedNow = 1796600000_000L // fixed epoch for deterministic relative date math

    // 1. Relative KK/RU/EN and yearless month+day dates preserve newest-first chronological ordering
    val justNow = SchoolRepository.parseDateLabelToMillis("қазір", fixedNow)
    val minsAgo = SchoolRepository.parseDateLabelToMillis("15 мин", fixedNow)
    val hoursAgo = SchoolRepository.parseDateLabelToMillis("3 сағ", fixedNow)
    val hoursAgoEn = SchoolRepository.parseDateLabelToMillis("5h", fixedNow)
    val yesterdayRu = SchoolRepository.parseDateLabelToMillis("Вчера в 14:30", fixedNow)
    val daysAgo = SchoolRepository.parseDateLabelToMillis("4 күн", fixedNow)
    val yearlessKk = SchoolRepository.parseDateLabelToMillis("6 желтоқсан", fixedNow)
    val yearlessEn = SchoolRepository.parseDateLabelToMillis("December 5", fixedNow)

    assertTrue(justNow > minsAgo)
    assertTrue(minsAgo > hoursAgo)
    assertTrue(hoursAgo > hoursAgoEn)
    assertTrue(hoursAgoEn > daysAgo)
    assertTrue(yesterdayRu > 0L)
    assertTrue(yearlessKk > yearlessEn && yearlessEn > 0L)

    // 2. Relay JSON where "message" contains deeply nested "ranges":[{"entity":{...}}] BEFORE "text"
    val nestedRelayHtml =
      """
      <html><body>
      <script type="application/json" data-sjs>
      {"require":[["ScheduledServerJS","handle",null,[{"__bbox":{"result":{"data":{"node":{"creation_time":1796590000,"permalink_url":"https:\/\/www.facebook.com\/kuikenom\/posts\/777001","attachments":[{"media":{"image":{"uri":"https:\/\/scontent.xx.fbcdn.net\/v\/nested_photo.jpg"}}}],"message":{"__typename":"TextWithEntities","ranges":[{"offset":0,"length":13,"entity":{"__typename":"Hashtag","id":"123","url":"https:\/\/www.facebook.com\/hashtag\/kuiken"}}],"text":"Жаңа оқу тоқсанындағы жеңістер мен жаңалықтар kuikenom парақшасында!"}}}}}}]]]}
      </script>
      </body></html>
      """.trimIndent()

    val nestedRelayItems =
      repo.parseFacebookHtmlPosts(nestedRelayHtml, "https://www.facebook.com/kuikenom/", fixedNow)
    assertEquals(1, nestedRelayItems.size)
    assertTrue(nestedRelayItems[0].summary.kk.contains("Жаңа оқу тоқсанындағы"))
    assertEquals(1796590000_000L, nestedRelayItems[0].publishedAtMillis)
    assertEquals("https://www.facebook.com/kuikenom/posts/777001", nestedRelayItems[0].articleUrl)
    assertEquals("https://scontent.xx.fbcdn.net/v/nested_photo.jpg", nestedRelayItems[0].imageUrl)

    // 3. DOM extraction handles nested <div> elements inside userContent/post_message & relative aria-label date
    val nestedDomHtml =
      """
      <div role="article">
        <a href="/kuikenom/posts/pfbid0999" aria-label="2h">2h</a>
        <div data-ad-preview="message">
          <div class="inner-wrap"><div>Мектебімізде республикалық дебат турнирінің іріктеу кезеңі сәтті өтті.</div></div>
        </div>
        <img src="https://scontent.xx.fbcdn.net/v/debate.jpg" />
      </div>
      """.trimIndent()

    val domParsed =
      repo.parseFacebookHtmlPosts(nestedDomHtml, "https://www.facebook.com/kuikenom/", fixedNow)
    assertEquals(1, domParsed.size)
    assertTrue(domParsed[0].summary.kk.contains("дебат турнирінің"))
    assertEquals("https://www.facebook.com/kuikenom/posts/pfbid0999", domParsed[0].articleUrl)
    assertEquals(fixedNow - 2L * 3_600_000L, domParsed[0].publishedAtMillis)

    // 4. Web fallback extractor populates isFacebookLive = true when plain HTTP hits login/JS wall
    val mockWallClient =
      okhttp3.OkHttpClient.Builder()
        .addInterceptor { chain ->
          val req = chain.request()
          okhttp3.Response.Builder()
            .request(req)
            .protocol(okhttp3.Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .body("<html><body>Log into Facebook</body></html>".toResponseBody(null))
            .build()
        }
        .build()
    val fallbackRepo = SchoolRepository(client = mockWallClient)
    val webResult =
      fallbackRepo.fetchFacebookNews(
        language = AppLanguage.KK,
        pageIdOverride = "kuikenom",
        graphBaseOverride = "https://graph.local.test",
        siteBaseOverride = "https://site.local.test",
        customRssOverride = "",
        skipPublicFacebook = false,
        graphTokenOverride = "",
        webFallbackFetcher = { targetPage, _ ->
          if (targetPage == "kuikenom") domParsed else emptyList()
        },
      )
    assertTrue(webResult.isLiveConnected)
    assertTrue(webResult.isFacebookLive)
    assertEquals("Facebook Live", webResult.sourceName)
    assertEquals(1, webResult.items.size)
    assertEquals("https://www.facebook.com/kuikenom/posts/pfbid0999", webResult.items.first().articleUrl)

    // 5. Combined DOM + Relay JSON extracts posts from BOTH DOM and Relay scripts in same HTML
    val combinedHtml = nestedDomHtml + "\n" + nestedRelayHtml
    val combinedParsed =
      repo.parseFacebookHtmlPosts(combinedHtml, "https://www.facebook.com/kuikenom/", fixedNow)
    assertEquals(2, combinedParsed.size)

    // 6. Without siteBaseOverride, failed Facebook returns emptyList (no May/site fallback)
    val offlineNoSite =
      fallbackRepo.fetchFacebookNews(
        language = AppLanguage.KK,
        pageIdOverride = "kuikenom",
        graphBaseOverride = "https://graph.local.test",
        siteBaseOverride = null,
        customRssOverride = null,
        skipPublicFacebook = false,
        graphTokenOverride = "",
        webFallbackFetcher = null,
      )
    assertFalse(offlineNoSite.isFacebookLive)
    assertTrue(offlineNoSite.items.isEmpty())

    // 7. Partial HTTP result (<6 posts) still merges & deduplicates with webFallbackFetcher
    val partialClient =
      okhttp3.OkHttpClient.Builder()
        .addInterceptor { chain ->
          okhttp3.Response.Builder()
            .request(chain.request())
            .protocol(okhttp3.Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .body(nestedDomHtml.toResponseBody(null))
            .build()
        }
        .build()
    val partialRepo = SchoolRepository(client = partialClient)
    val mergedPartialAndWeb =
      partialRepo.fetchFacebookNews(
        language = AppLanguage.KK,
        pageIdOverride = "kuikenom",
        graphBaseOverride = "https://graph.local.test",
        skipPublicFacebook = false,
        graphTokenOverride = "",
        webFallbackFetcher = { _, _ -> combinedParsed },
      )
    assertTrue(mergedPartialAndWeb.isFacebookLive)
    assertEquals(2, mergedPartialAndWeb.items.size)

    // 8. Graph API paging.next extracts next page URL and fetchNextFacebookGraphPage loads older posts
    val pageServer = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    try {
      val pageBase = "http://127.0.0.1:${pageServer.address.port}"
      pageServer.createContext("/kuikenom/posts") { exchange ->
        val query = exchange.requestURI.rawQuery.orEmpty()
        val payload =
          if (query.contains("cursor=page2")) {
            """
            {
              "data": [
                {
                  "id": "p_older_2",
                  "message": "Ертерек жарияланған фейсбук хабарландыруы №2",
                  "created_time": "2026-12-01T10:00:00+0000",
                  "permalink_url": "https://www.facebook.com/kuikenom/posts/202"
                }
              ]
            }
            """.trimIndent()
          } else {
            """
            {
              "data": [
                {
                  "id": "p_newest_1",
                  "message": "Ең жаңа фейсбук жарияланымы №1",
                  "created_time": "2026-12-06T12:00:00+0000",
                  "permalink_url": "https://www.facebook.com/kuikenom/posts/101"
                }
              ],
              "paging": {
                "next": "$pageBase/kuikenom/posts?cursor=page2"
              }
            }
            """.trimIndent()
          }.toByteArray(Charsets.UTF_8)
        exchange.responseHeaders.add("Content-Type", "application/json")
        exchange.sendResponseHeaders(200, payload.size.toLong())
        exchange.responseBody.use { it.write(payload) }
      }
      pageServer.start()

      val pagedRepo = SchoolRepository(client = SchoolRepository.createDefaultClient())
      val page1 =
        pagedRepo.fetchFacebookNews(
          language = AppLanguage.KK,
          pageIdOverride = "kuikenom",
          graphBaseOverride = pageBase,
          skipPublicFacebook = true,
          graphTokenOverride = "TEST_PAGE_TOKEN",
        )
      assertEquals(1, page1.items.size)
      assertNotNull(page1.nextPageUrl)
      val page2 = pagedRepo.fetchNextFacebookGraphPage(page1.nextPageUrl!!, "kuikenom")
      assertEquals(1, page2.items.size)
      assertEquals("https://www.facebook.com/kuikenom/posts/202", page2.items.first().articleUrl)
      val combinedAll = SchoolRepository.deduplicateFacebookItems(page1.items + page2.items)
      assertEquals(listOf("fb_p_newest_1", "fb_p_older_2"), combinedAll.map { it.id })
    } finally {
      pageServer.stop(0)
    }

    // 9. mbasic data-ft divs and BigPipe escaped __html blocks parse cleanly without Chromium
    val mbasicAndBigPipeHtml =
      """
      <html><body>
        <div data-ft="{&quot;top_level_post_id&quot;:&quot;5511&quot;}">
          <div><div><p>Күйкен мектебінде республикалық пән олимпиадасының жеңімпаздары марапатталды.</p></div></div>
          <abbr data-utime="1796200000">2 желтоқсан</abbr>
          <a href="/story.php?story_fbid=5511&id=100">Толығырақ</a>
        </div>
        <script>
          bigPipe.onPageletArrive({"content":{"pagelet":{"__html":"\u003Cdiv role=\"article\">\u003Cdiv data-testid=\"post_message\">\u003Cp>Ата-аналар жиналысы мен ашық есік күні сәтті ұйымдастырылды.\u003C\/p>\u003C\/div>\u003C\/div>"}}});
        </script>
      </body></html>
      """.trimIndent()
    val mbasicParsed =
      repo.parseFacebookHtmlPosts(mbasicAndBigPipeHtml, "https://www.facebook.com/kuikenom/", fixedNow)
    assertEquals(2, mbasicParsed.size)
    assertTrue(mbasicParsed.any { it.summary.kk.contains("пән олимпиадасының") })
    assertTrue(mbasicParsed.any { it.summary.kk.contains("ашық есік күні") })
  }

  @Test
  fun accountLookupAndMasking_supportsLoginEmailPhoneAndExcludesAdmin() {
    assertEquals("77011234567", UserPrefsRepository.normalizePhone("8 (701) 123-45-67"))
    assertEquals("77011234567", UserPrefsRepository.normalizePhone("+7 701 123 45 67"))
    assertEquals("ab***@mail.ru", UserPrefsRepository.maskEmail("abylai@mail.ru"))
    assertEquals("+7 *** ** 4567", UserPrefsRepository.maskPhone("+7 (701) 123-45-67"))

    val accounts =
      listOf(
        LocalRegistrationRecord(
          userId = "local_admin",
          fullName = "Admin",
          phone = "+7 (729) 325-07-34",
          login = "admin",
          passwordHash = "hash",
          email = "kuiken2010@mail.ru",
          roleLabel = "Әкімшілік",
          areaName = "Орталық",
          latitude = 0.0,
          longitude = 0.0,
          isLoggedIn = false,
          isAdmin = true,
        ),
        LocalRegistrationRecord(
          userId = "local_student1",
          fullName = "Айдана Ерлан",
          phone = "+7 701 555 88 99",
          login = "aidana_09",
          passwordHash = "hash1",
          email = "aidana@kuiken.kz",
          roleLabel = "Оқушы",
          areaName = "Шағырлы",
          latitude = 0.0,
          longitude = 0.0,
          isLoggedIn = false,
          isAdmin = false,
        ),
      )

    assertNull(UserPrefsRepository.findAccountByIdentifier(accounts, "admin"))
    assertNull(UserPrefsRepository.findAccountByIdentifier(accounts, "kuiken2010@mail.ru"))
    assertEquals(
      "local_student1",
      UserPrefsRepository.findAccountByIdentifier(accounts, "AIDANA_09")?.userId,
    )
    assertEquals(
      "local_student1",
      UserPrefsRepository.findAccountByIdentifier(accounts, "aidana@kuiken.kz")?.userId,
    )
    assertEquals(
      "local_student1",
      UserPrefsRepository.findAccountByIdentifier(accounts, "87015558899")?.userId,
    )
    assertEquals(
      "local_student1",
      UserPrefsRepository.findAccountByIdentifier(accounts, "+7 (701) 555-88-99")?.userId,
    )
    assertEquals("02:05", formatDurationMmSs(125))
    assertEquals("00:00", formatDurationMmSs(-3))
  }

  @Test
  fun pdfCacheManager_extractsDriveUrlsAndHandlesCookiesAndBomPrefix() = runBlocking {
    val driveId = "1AbCDefGhIjKlMnOpQrStUvWxYz123456"
    assertEquals(
      driveId,
      PdfCacheManager.extractDriveFileId("https://drive.google.com/file/d/$driveId/view?usp=sharing"),
    )
    val candidates =
      PdfCacheManager.buildCandidateUrls("https://drive.google.com/uc?export=download&id=$driveId")
    assertTrue(candidates.first().startsWith("https://drive.usercontent.google.com/download?id=$driveId"))

    val formHtml =
      """
      <html><body>
        <form id="download-form" action="https://drive.usercontent.google.com/download" method="get">
          <input type="hidden" name="id" value="$driveId" />
          <input type="hidden" name="export" value="download" />
          <input type="hidden" name="confirm" value="t" />
          <input type="hidden" name="uuid" value="xyz-987" />
        </form>
      </body></html>
      """.trimIndent()
    val followUp = PdfCacheManager.extractFollowUpUrl(formHtml, "https://drive.google.com/uc?id=$driveId")
    assertNotNull(followUp)
    assertTrue(followUp!!.contains("confirm=t"))
    assertTrue(followUp.contains("uuid=xyz-987"))

    val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    val tempDir = Files.createTempDirectory("pdf_cache_test").toFile()
    try {
      val baseUrl = "http://127.0.0.1:${server.address.port}"
      server.createContext("/start") { exchange ->
        val html =
          """
          <html><body>
            <form id="download-form" action="$baseUrl/final" method="get">
              <input type="hidden" name="confirm" value="t" />
              <input type="hidden" name="uuid" value="tok42" />
            </form>
          </body></html>
          """.trimIndent().toByteArray(Charsets.UTF_8)
        exchange.responseHeaders.add("Set-Cookie", "drive_confirm=ok42; Path=/")
        exchange.responseHeaders.add("Content-Type", "text/html; charset=utf-8")
        exchange.sendResponseHeaders(200, html.size.toLong())
        exchange.responseBody.use { it.write(html) }
      }
      server.createContext("/final") { exchange ->
        val cookieHeader = exchange.requestHeaders.getFirst("Cookie").orEmpty()
        val query = exchange.requestURI.rawQuery.orEmpty()
        if (!cookieHeader.contains("drive_confirm=ok42") || !query.contains("uuid=tok42")) {
          val err = "missing cookie or uuid".toByteArray()
          exchange.sendResponseHeaders(403, err.size.toLong())
          exchange.responseBody.use { it.write(err) }
          return@createContext
        }
        val bomAndPdf =
          ("\uFEFF%PDF-1.4\n1 0 obj\n<< /Type /Catalog >>\nendobj\ntrailer\n<< /Root 1 0 R >>\n%%EOF\n")
            .toByteArray(Charsets.UTF_8)
        exchange.responseHeaders.add("Content-Type", "application/pdf")
        exchange.sendResponseHeaders(200, bomAndPdf.size.toLong())
        exchange.responseBody.use { it.write(bomAndPdf) }
      }
      server.start()

      val target = File(tempDir, "olymp_sample.pdf")
      val result =
        PdfCacheManager.downloadToTargetFile(
          dest = target,
          pdfUrl = "$baseUrl/start",
          httpClient = PdfCacheManager.createDefaultClient(),
        )
      assertTrue(result.isSuccess)
      assertTrue(target.exists())
      val header = target.readBytes().take(5).toByteArray().toString(Charsets.US_ASCII)
      assertEquals("%PDF-", header)
    } finally {
      server.stop(0)
      tempDir.deleteRecursively()
    }
  }

  @Test
  fun schoolLifeSections_includeAchievementsAndExpectedCategories() {
    val repo = SchoolRepository()
    val categories = repo.schoolLifeSections.map { it.category }
    assertEquals(
      listOf(
        com.example.model.SchoolLifeCategory.CLUBS,
        com.example.model.SchoolLifeCategory.CANTEEN,
        com.example.model.SchoolLifeCategory.LIBRARY,
        com.example.model.SchoolLifeCategory.ACHIEVEMENTS,
        com.example.model.SchoolLifeCategory.ADMINISTRATION,
        com.example.model.SchoolLifeCategory.SAFETY,
        com.example.model.SchoolLifeCategory.DOCUMENTS,
      ),
      categories,
    )
    val achievements =
      repo.schoolLifeSections.first {
        it.category == com.example.model.SchoolLifeCategory.ACHIEVEMENTS
      }
    assertEquals("Мектеп жетістіктері", achievements.title.kk)
    assertEquals("Достижения школы", achievements.title.ru)
    assertTrue(achievements.highlights.size >= 3)
    assertTrue(stringsFor(AppLanguage.KK).filterAchievements.isNotBlank())
    assertTrue(stringsFor(AppLanguage.RU).filterAchievements.isNotBlank())
  }

  @Test
  fun teacherProfileIin_normalizesMasksAndMergesMatchingTeacherAccounts() {
    assertEquals("900101300112", com.example.data.TeacherProfileHelper.normalizeIin("900101-300112 abc"))
    assertTrue(com.example.data.TeacherProfileHelper.isValidIin("900101300112"))
    assertFalse(com.example.data.TeacherProfileHelper.isValidIin("90010130011"))
    assertEquals("900101••••••", com.example.data.TeacherProfileHelper.maskIin("900101300112"))

    val repo = ClassScheduleRepository()
    val schoolRepo = SchoolRepository()
    val jsonFile =
      listOf(
          File("src/main/assets/class_schedules.json"),
          File("app/src/main/assets/class_schedules.json"),
        )
        .first { it.exists() }
    val bundle = repo.parseClassScheduleBundle(jsonFile.readText(Charsets.UTF_8))
    val teachers =
      repo.buildTeacherSchedules(bundle, schoolRepo.firstShiftPeriods, schoolRepo.secondShiftPeriods)

    val akhmetova = teachers.first { it.teacherId == 29 }
    val withIin =
      com.example.data.ScheduleMutationHelper.upsertTeacher(
        current = teachers,
        teacherId = akhmetova.teacherId,
        name = akhmetova.teacherName,
        defaultRoom = akhmetova.defaultRoom,
        homeroomClass = akhmetova.homeroomClass,
        fullName = "Ахметова Нұргүл Болатқызы",
        experienceYears = "14",
        iin = "880512400321",
      )
    val editedTeacher = withIin.first { it.teacherId == 29 }
    assertEquals(
      "Ахметова Нұргүл Болатқызы",
      com.example.data.TeacherProfileHelper.resolvedFullName(editedTeacher),
    )
    assertEquals(
      "14 жыл",
      com.example.data.TeacherProfileHelper.resolvedExperience(editedTeacher, AppLanguage.KK),
    )
    assertEquals(
      "14 лет",
      com.example.data.TeacherProfileHelper.resolvedExperience(editedTeacher, AppLanguage.RU),
    )
    assertTrue(com.example.data.TeacherProfileHelper.hasDirectIin(editedTeacher))

    val teacherAccountMatchingIin =
      LocalRegistrationRecord(
        userId = "local_teacher_29",
        fullName = "Ахметова Нұргүл Болатқызы",
        phone = "+7 702 111 22 33",
        login = "nurgul_a",
        passwordHash = "hash",
        email = "nurgul@kuiken.edu.kz",
        roleLabel = "Мұғалім",
        areaName = "Бейнеу",
        latitude = 0.0,
        longitude = 0.0,
        isLoggedIn = true,
        teachingSubject = "Математика",
        iin = "880512400321",
        experienceYears = "15",
      )
    val (mergedList, matchedId) =
      com.example.data.ScheduleMutationHelper.linkOrCreateTeacherByAccount(
        withIin,
        teacherAccountMatchingIin,
      )
    assertEquals(29, matchedId)
    val mergedTeacher = mergedList.first { it.teacherId == 29 }
    assertEquals("local_teacher_29", mergedTeacher.linkedUserId)
    assertEquals("+7 702 111 22 33", mergedTeacher.phone)
    assertEquals("nurgul@kuiken.edu.kz", mergedTeacher.email)
    assertEquals("15", mergedTeacher.experienceYears)
    // Timetable slots preserved after merge
    assertTrue(mergedTeacher.totalWeeklyLessons > 0)

    val brandNewTeacherAccount =
      LocalRegistrationRecord(
        userId = "local_teacher_new",
        fullName = "Сәрсенов Ерлан Қайратұлы",
        phone = "+7 705 999 00 11",
        login = "erlan_s",
        passwordHash = "hash",
        email = "erlan@kuiken.edu.kz",
        roleLabel = "Мұғалім",
        areaName = "Шағырлы",
        latitude = 0.0,
        longitude = 0.0,
        isLoggedIn = true,
        teachingSubject = "Физика",
        iin = "950318300456",
        experienceYears = "6",
      )
    val (withNewTeacher, createdId) =
      com.example.data.ScheduleMutationHelper.linkOrCreateTeacherByAccount(
        mergedList,
        brandNewTeacherAccount,
      )
    assertNotNull(createdId)
    val createdTeacher = withNewTeacher.first { it.teacherId == createdId }
    assertEquals("Сәрсенов Ерлан Қайратұлы", com.example.data.TeacherProfileHelper.resolvedFullName(createdTeacher))
    assertEquals("950318300456", createdTeacher.iin)
    assertEquals("local_teacher_new", createdTeacher.linkedUserId)
  }

  @Test
  fun personalScheduleAndKmzh_testsTempIsolationConflictSwapsAndDailyFiltering() {
    val schoolRepo = SchoolRepository()
    val classRepo = ClassScheduleRepository()
    val jsonFile =
      listOf(
          File("src/main/assets/class_schedules.json"),
          File("app/src/main/assets/class_schedules.json"),
        )
        .first { it.exists() }
    val bundle = classRepo.parseClassScheduleBundle(jsonFile.readText(Charsets.UTF_8))
    val baseTeachers =
      classRepo.buildTeacherSchedules(bundle, schoolRepo.firstShiftPeriods, schoolRepo.secondShiftPeriods)
    val teacher29 = baseTeachers.first { it.teacherId == 29 }
    val monFirst = teacher29.days[0].first()
    val originalTeacherMonIds = teacher29.days[0].map { it.id to it.lessonNumber }
    val originalClass11A = bundle.classes.first { it.className == "11 «А»" }.days[0].toList()

    val uid = "teacher_uid_29"
    val activeTemp =
      com.example.model.PersonalTempLesson(
        id = "tmp_active",
        userId = uid,
        startDateIso = "2026-12-10",
        endDateIso = "2026-12-20",
        dayIndex = 0,
        lessonNumber = monFirst.lessonNumber,
        shift = monFirst.shift,
        timeRange = monFirst.timeRange,
        subject = "Ауысым сабағы (Физика)",
        className = "9 «Ә»",
        room = "№12",
      )
    val expiredTemp =
      com.example.model.PersonalTempLesson(
        id = "tmp_expired",
        userId = uid,
        startDateIso = "2026-12-01",
        endDateIso = "2026-12-05",
        dayIndex = 0,
        lessonNumber = 5,
        shift = 1,
        timeRange = "11:45–12:30",
        subject = "Ескі ауысым",
        className = "7 «А»",
        room = "№5",
      )

    val mergedWithConflict =
      com.example.data.PersonalScheduleHelper.buildMergedPersonalSchedule(
        teacher = teacher29,
        userTempLessons = listOf(activeTemp, expiredTemp),
        userSwaps = emptyList(),
        firstShiftPeriods = schoolRepo.firstShiftPeriods,
        secondShiftPeriods = schoolRepo.secondShiftPeriods,
        referenceDateIso = "2026-12-14",
      )
    assertEquals(1, mergedWithConflict.activeTempCount)
    assertTrue(mergedWithConflict.conflictCount >= 2)
    val mondayMerged = mergedWithConflict.days[0]
    assertTrue(mondayMerged.any { it.isTemporary && it.hasConflict })
    assertFalse(mondayMerged.any { it.key.contains("tmp_expired") })

    // Move colliding temp lesson to slot 6 on Tuesday (dayIndex = 1) -> zero conflicts & base untouched
    val collidingTempItem = mondayMerged.first { it.isTemporary }
    val swapsAfterMove =
      com.example.data.PersonalScheduleHelper.applyMoveOrSwap(
        userId = uid,
        currentSwaps = emptyList(),
        sourceItem = collidingTempItem,
        targetDayIndex = 1,
        targetLessonNumber = 6,
        targetShift = 1,
        occupyingItem = null,
      )
    val mergedAfterMove =
      com.example.data.PersonalScheduleHelper.buildMergedPersonalSchedule(
        teacher = teacher29,
        userTempLessons = listOf(activeTemp),
        userSwaps = swapsAfterMove,
        firstShiftPeriods = schoolRepo.firstShiftPeriods,
        secondShiftPeriods = schoolRepo.secondShiftPeriods,
        referenceDateIso = "2026-12-14",
      )
    assertEquals(0, mergedAfterMove.conflictCount)
    assertTrue(mergedAfterMove.hasPersonalMoves)
    assertTrue(
      mergedAfterMove.days[1].any {
        it.isTemporary && it.isPersonallyMoved && it.lesson.lessonNumber == 6
      }
    )
    // Shared teacher & class schedules remain 100% untouched
    assertEquals(originalTeacherMonIds, teacher29.days[0].map { it.id to it.lessonNumber })
    assertEquals(originalClass11A, bundle.classes.first { it.className == "11 «А»" }.days[0])

    // Swapping two lessons from different slots trades slots cleanly for that user only
    val otherDayItem = mergedWithConflict.days.drop(1).flatten().first { !it.isTemporary }
    val swapsTrade =
      com.example.data.PersonalScheduleHelper.applyMoveOrSwap(
        userId = uid,
        currentSwaps = emptyList(),
        sourceItem = collidingTempItem,
        targetDayIndex = otherDayItem.dayIndex,
        targetLessonNumber = otherDayItem.lesson.lessonNumber,
        targetShift = otherDayItem.lesson.shift,
        occupyingItem = otherDayItem,
      )
    assertEquals(2, swapsTrade.size)

    // Date range boundary & readable formatting checks
    assertTrue(com.example.data.PersonalScheduleHelper.isDateInRange("2026-12-10", "2026-12-10", "2026-12-20"))
    assertFalse(com.example.data.PersonalScheduleHelper.isDateInRange("2026-12-21", "2026-12-10", "2026-12-20"))
    assertEquals("14.12.2026", com.example.data.PersonalScheduleHelper.formatDisplayDate("2026-12-14"))

    val planToday =
      com.example.model.ShortTermPlanItem(
        id = "kmzh_1",
        userId = uid,
        dateIso = "2026-12-14",
        subject = "Математика",
        className = "11 «А»",
        topic = "Интегралдарды қолдану",
        objective = "Аудан есептеу",
        pdfFileName = "kmzh_11a.pdf",
        pdfInternalPath = "/tmp/kmzh_1.pdf",
        updatedAtMillis = 1000L,
      )
    val planTomorrow = planToday.copy(id = "kmzh_2", dateIso = "2026-12-15")
    val planOtherUser = planToday.copy(id = "kmzh_3", userId = "other_user")
    val allPlans = listOf(planToday, planTomorrow, planOtherUser)
    val todayFiltered =
      com.example.data.PersonalScheduleHelper.filterTodayKmzhPlans(allPlans, uid, "2026-12-14")
    assertEquals(listOf("kmzh_1"), todayFiltered.map { it.id })
    val upcomingFiltered =
      com.example.data.PersonalScheduleHelper.filterUpcomingKmzhPlans(allPlans, uid, "2026-12-14")
    assertEquals(listOf("kmzh_1", "kmzh_2"), upcomingFiltered.map { it.id })
    assertTrue(
      com.example.data.PersonalScheduleHelper.formatReadableTodayHeader(AppLanguage.KK, "2026-12-14")
        .contains("14.12.2026")
    )
  }

  @Test
  fun `teacher plus class substitution builder copies weekly lessons and auto-expires past range`() {
    val schoolRepo = SchoolRepository()
    val teacher =
      com.example.model.TeacherSchedule(
        teacherId = 77,
        teacherName = "Ахметов Б.",
        defaultRoom = "№21",
        homeroomClass = "8 «А»",
        days =
          listOf(
            listOf(
              com.example.model.TeacherLessonItem("t1", 2, "", 1, "8 «А»", "Алгебра", "№21"),
              com.example.model.TeacherLessonItem("t2", 3, "", 1, "9 «Б»", "Геометрия", "№21"),
            ),
            emptyList(),
            listOf(
              com.example.model.TeacherLessonItem("t3", 4, "", 1, "8 «А»", "Алгебра", "№21"),
            ),
            emptyList(),
            emptyList(),
          ),
      )

    val imported =
      com.example.data.PersonalScheduleHelper.buildTempLessonsFromTeacherClass(
        userId = "user_sub",
        teacher = teacher,
        className = "8 «А»",
        startDateIso = "2026-12-10",
        endDateIso = "2026-12-16",
        firstShiftPeriods = schoolRepo.firstShiftPeriods,
        secondShiftPeriods = schoolRepo.secondShiftPeriods,
        idPrefix = "test_imp",
      )
    assertEquals(2, imported.size)
    assertTrue(imported.all { it.className == "8 «А»" && it.subject == "Алгебра" })
    assertEquals(listOf(0, 2), imported.map { it.dayIndex })
    assertTrue(imported.all { it.timeRange.contains(":") })

    val (keptOn16, expiredOn16) =
      com.example.data.PersonalScheduleHelper.pruneExpiredTempLessons(imported, "2026-12-16")
    assertEquals(2, keptOn16.size)
    assertTrue(expiredOn16.isEmpty())

    val (keptOn17, expiredOn17) =
      com.example.data.PersonalScheduleHelper.pruneExpiredTempLessons(imported, "2026-12-17")
    assertTrue(keptOn17.isEmpty())
    assertEquals(2, expiredOn17.size)
  }

  @Test
  fun `kmzh date normalization and widget plan ordering prev next bounds work accurately`() {
    assertEquals(
      "2026-04-15",
      com.example.data.PersonalScheduleHelper.normalizeDateIsoOrFallback("2026-04-15", "2026-12-14"),
    )
    assertEquals(
      "2026-04-15",
      com.example.data.PersonalScheduleHelper.normalizeDateIsoOrFallback("15.04.2026", "2026-12-14"),
    )
    assertEquals(
      "2026-04-15",
      com.example.data.PersonalScheduleHelper.normalizeDateIsoOrFallback("15/04/2026", "2026-12-14"),
    )
    assertEquals(
      "2026-12-14",
      com.example.data.PersonalScheduleHelper.normalizeDateIsoOrFallback("not-a-date", "2026-12-14"),
    )

    val p1 =
      com.example.model.ShortTermPlanItem(
        id = "p1",
        userId = "u1",
        dateIso = "2026-12-10",
        subject = "Физика",
        className = "8 «А»",
        topic = "Жылу мөлшері",
        chapter = "Термодинамика",
      )
    val p2 = p1.copy(id = "p2", dateIso = "2026-12-14", topic = "Меншікті жылу сыйымдылығы")
    val p3 = p1.copy(id = "p3", dateIso = "2026-12-18", topic = "Отын энергиясы")
    val other = p1.copy(id = "other", userId = "u2", dateIso = "2026-12-14")

    val ordered =
      com.example.data.PersonalScheduleHelper.orderedKmzhPlansForWidget(
        listOf(p3, p1, other, p2),
        "u1",
      )
    assertEquals(listOf("p1", "p2", "p3"), ordered.map { it.id })
    assertEquals(1, com.example.data.PersonalScheduleHelper.defaultKmzhWidgetIndex(ordered, "2026-12-14"))
    assertEquals(2, com.example.data.PersonalScheduleHelper.defaultKmzhWidgetIndex(ordered, "2026-12-25"))
  }

  @Test
  fun `kmzh analyzer classifies UnknownException causes validates PDF header and formats user errors`() {
    assertTrue(com.example.data.KmzhPdfAiAnalyzer.hasPdfHeader("%PDF-1.7\n...".toByteArray()))
    assertTrue(com.example.data.KmzhPdfAiAnalyzer.hasPdfHeader("  \n%PDF-1.4".toByteArray()))
    assertFalse(com.example.data.KmzhPdfAiAnalyzer.hasPdfHeader("<html>not a pdf</html>".toByteArray()))

    fun makeUnknownException(cause: Throwable): com.google.firebase.ai.type.UnknownException {
      val ctor =
        com.google.firebase.ai.type.UnknownException::class.java.getConstructor(
          String::class.java,
          Throwable::class.java,
        )
      return ctor.newInstance("Something unexpected happened.", cause)
    }

    fun makeServerException(message: String): com.google.firebase.ai.type.ServerException {
      val ctor =
        com.google.firebase.ai.type.ServerException::class.java.getConstructor(
          String::class.java,
          Throwable::class.java,
        )
      return ctor.newInstance(message, null)
    }

    val streamErr = makeUnknownException(java.io.IOException("stream was reset: CANCEL"))
    assertTrue(com.example.data.KmzhPdfAiAnalyzer.isTransientAiFailure(streamErr))
    val friendlyStreamMsg =
      com.example.data.KmzhPdfAiAnalyzer.toUserFriendlyErrorMessage(streamErr, "fallback")
    assertFalse(friendlyStreamMsg.contains("Something unexpected happened"))
    assertTrue(friendlyStreamMsg.contains("IOException"))

    val offlineErr =
      makeUnknownException(java.net.UnknownHostException("generativelanguage.googleapis.com"))
    assertFalse(com.example.data.KmzhPdfAiAnalyzer.isTransientAiFailure(offlineErr))
    val offlineMsg =
      com.example.data.KmzhPdfAiAnalyzer.toUserFriendlyErrorMessage(offlineErr, "fallback")
    assertTrue(offlineMsg.contains("Интернет байланысы жоқ"))

    val socketTimeoutErr = makeUnknownException(java.net.SocketTimeoutException("timeout"))
    assertTrue(com.example.data.KmzhPdfAiAnalyzer.isTransientAiFailure(socketTimeoutErr))
    val timeoutMsg =
      com.example.data.KmzhPdfAiAnalyzer.toUserFriendlyErrorMessage(socketTimeoutErr, "fallback")
    assertTrue(timeoutMsg.contains("Уақыт асып кетті"))

    val appCheckErr = makeServerException("HTTP 403 App Check token invalid")
    assertFalse(com.example.data.KmzhPdfAiAnalyzer.isTransientAiFailure(appCheckErr))
    assertTrue(com.example.data.KmzhPdfAiAnalyzer.isAppCheckOrAuthFailure(appCheckErr))
  }

  @Test
  fun `ktzh table parser carries chapters parses diverse dates and preserves exact row ordering`() {
    val kk = stringsFor(AppLanguage.KK)
    val ru = stringsFor(AppLanguage.RU)
    assertEquals("КТЖ", kk.profileTabKmzh)
    assertTrue(kk.kmzhTitle.contains("КТЖ"))
    assertEquals("КТП", ru.profileTabKmzh)

    assertEquals(
      "2026-09-02",
      com.example.data.PersonalScheduleHelper.normalizeTableDateIso("02.09.2026 ж.", "2026-2027"),
    )
    assertEquals(
      "2026-09-02",
      com.example.data.PersonalScheduleHelper.normalizeTableDateIso("02.09.26", "2026-2027"),
    )
    assertEquals(
      "2026-09-02",
      com.example.data.PersonalScheduleHelper.normalizeTableDateIso("02.09", "2026-2027"),
    )
    assertEquals(
      "2027-01-14",
      com.example.data.PersonalScheduleHelper.normalizeTableDateIso("14.01", "2026-2027"),
    )
    assertEquals(
      "2026-09-05",
      com.example.data.PersonalScheduleHelper.normalizeTableDateIso("5 қыркүйек 2026", "2026-2027"),
    )
    assertEquals(
      "2026-10-10",
      com.example.data.PersonalScheduleHelper.normalizeTableDateIso("10.10.2026 - 12.10.2026", "2026-2027"),
    )
    assertEquals(
      "2026-09-02",
      com.example.data.PersonalScheduleHelper.normalizeTableDateIso("02-06.09.2026", "2026-2027"),
    )
    assertEquals(
      "",
      com.example.data.PersonalScheduleHelper.normalizeTableDateIso("", "2026-2027"),
    )
    assertEquals("—", com.example.data.PersonalScheduleHelper.formatDisplayDate(""))

    val sampleJson =
      """
      {
        "academicYear": "2026-2027",
        "chapter": "1-тарау. Кинематика",
        "subject": "Физика",
        "className": "9 «А»",
        "lessons": [
          {"rowNumber": 1, "dateIso": "02.09", "topic": "Сабақ 1", "objective": "Мақсат 1"},
          {"rowNumber": 2, "dateIso": "04.09.2026 ж.", "topic": "Сабақ 2", "objective": "Мақсат 2"},
          {"rowNumber": 3, "chapter": "2-тарау. Динамика", "dateIso": "12.01", "topic": "Сабақ 3", "objective": "Мақсат 3"},
          {"rowNumber": 4, "dateIso": "", "topic": "Сабақ 4", "objective": "Мақсат 4"}
        ]
      }
      """.trimIndent()

    val parsed =
      com.example.data.KmzhPdfAiAnalyzer.parseKmzhJsonResponse(
        jsonString = sampleJson,
        userId = "u_ktzh",
        pdfFileName = "ktzh_9a.pdf",
        pdfInternalPath = "/tmp/ktzh_9a.pdf",
        defaultSubject = "Физика",
        defaultTodayIso = "2026-12-15",
        nowMillis = 1000L,
      )

    assertEquals(4, parsed.size)
    assertEquals("ktzh_ai_1000_0000", parsed[0].id)
    assertEquals("ktzh_ai_1000_0003", parsed[3].id)
    assertEquals("2026-09-02", parsed[0].dateIso)
    assertEquals("2026-09-04", parsed[1].dateIso)
    assertEquals("2027-01-12", parsed[2].dateIso)
    assertEquals("", parsed[3].dateIso)
    assertEquals("1-тарау. Кинематика", parsed[1].chapter)
    assertEquals("2-тарау. Динамика", parsed[2].chapter)
    assertEquals("2-тарау. Динамика", parsed[3].chapter)

    val orderedForWidget =
      com.example.data.PersonalScheduleHelper.orderedKmzhPlansForWidget(parsed.reversed(), "u_ktzh")
    assertEquals(listOf(0, 1, 2, 3), orderedForWidget.map { com.example.data.PersonalScheduleHelper.extractPlanRowOrder(it) })
  }

  @Test
  fun `ktzh class grouping normalization and multi-class daily summary cover all scanned classes`() {
    assertEquals("5 «А»", com.example.data.PersonalScheduleHelper.normalizeClassNameLabel("5 а"))
    assertEquals("7-сынып", com.example.data.PersonalScheduleHelper.normalizeClassNameLabel("7 сынып"))
    assertEquals("10 «Б»", com.example.data.PersonalScheduleHelper.normalizeClassNameLabel("10Б"))
    assertEquals(
      "2026-09-02",
      com.example.data.PersonalScheduleHelper.normalizeTableDateIso("02.09-05.09", "2026-2027"),
    )
    assertEquals(
      "2026-09-02",
      com.example.data.PersonalScheduleHelper.normalizeTableDateIso("02.09-05.09.2026", "2026-2027"),
    )

    val uid = "teacher_multi"
    val plans =
      listOf(
        com.example.model.ShortTermPlanItem(
          id = "ktzh_b_0001",
          userId = uid,
          dateIso = "2026-12-16",
          subject = "Информатика",
          className = "10 «Б»",
          topic = "Алгоритм күрделілігі",
          objective = "10.3.1.1",
          chapter = "Алгоритмдеу",
          pdfFileName = "ktzh_10b.pdf",
          pdfInternalPath = "/tmp/10b.pdf",
        ),
        com.example.model.ShortTermPlanItem(
          id = "ktzh_a_0001",
          userId = uid,
          dateIso = "2026-12-16",
          subject = "Математика",
          className = "5 а",
          topic = "Жай бөлшектер",
          objective = "5.1.2.1",
          chapter = "Бөлшектер",
          pdfFileName = "ktzh_5a.pdf",
          pdfInternalPath = "/tmp/5a.pdf",
        ),
        com.example.model.ShortTermPlanItem(
          id = "ktzh_c_0001",
          userId = uid,
          dateIso = "2026-12-18",
          subject = "Алгебра",
          className = "7 сынып",
          topic = "Қысқаша көбейту",
          objective = "7.2.1.10",
          chapter = "Көпмүшелер",
          pdfFileName = "ktzh_7.pdf",
          pdfInternalPath = "/tmp/7.pdf",
        ),
      )

    val groups = com.example.data.PersonalScheduleHelper.groupKtzhByClassAndSubject(plans, uid)
    assertEquals(listOf("5 «А»", "7-сынып", "10 «Б»"), groups.map { it.className })

    val daily =
      com.example.data.PersonalScheduleHelper.buildDailySummaryByClass(groups, "2026-12-16")
    assertEquals(3, daily.size)
    assertEquals(listOf("Жай бөлшектер"), daily[0].todayLessons.map { it.topic })
    assertTrue(daily[1].todayLessons.isEmpty())
    assertEquals("Қысқаша көбейту", daily[1].nextLesson?.topic)
    assertEquals(listOf("Алгоритм күрделілігі"), daily[2].todayLessons.map { it.topic })

    val widgetDates =
      com.example.data.PersonalScheduleHelper.widgetSelectableKmzhDates(plans, uid, "2026-12-17")
    assertEquals(listOf("2026-12-16", "2026-12-17", "2026-12-18"), widgetDates)
    assertEquals(1, com.example.data.PersonalScheduleHelper.defaultKmzhDateIndex(widgetDates, "2026-12-17"))

    assertEquals(
      "7 сынып Алгебра",
      com.example.data.PersonalScheduleHelper.formatKtzhClassSubjectTitle("7-сынып", "Алгебра пәні"),
    )
    assertEquals(
      "7 «А» Информатика",
      com.example.data.PersonalScheduleHelper.formatKtzhClassSubjectTitle("7 а", "Пән: Информатика"),
    )
  }

  @Test
  fun `ktzh ai batch keeps document subject ignores header placeholder rows and deduplicates multi-row overlaps`() {
    val docJson =
      """
      {
        "academicYear": "2026-2027",
        "chapter": "1-бөлім",
        "subject": "Алгебра пәні",
        "className": "7 сыныбы",
        "lessons": [
          {"rowNumber": 0, "dateIso": "", "topic": "Сабақ тақырыбы", "objective": ""},
          {"rowNumber": 1, "dateIso": "02.09.2026", "topic": "Бүтін көрсеткішті дәреже", "objective": "7.1.2.1"},
          {"rowNumber": 2, "dateIso": "04.09.2026", "topic": "Қасиеттері", "objective": "7.1.2.2"},
          {"rowNumber": 3, "dateIso": "07.09.2026", "topic": "Стандарт түр", "objective": "7.1.2.3"}
        ]
      }
      """.trimIndent()

    val batchTop =
      com.example.data.KmzhPdfAiAnalyzer.parseKmzhBatch(
        jsonString = docJson,
        userId = "u1",
        pdfFileName = "7_algebra.pdf",
        pdfInternalPath = "/tmp/7_algebra.pdf",
        defaultSubject = "",
        defaultTodayIso = "2026-12-16",
        nowMillis = 5000L,
      )
    assertEquals("Алгебра", batchTop.subject)
    assertEquals("7-сынып", batchTop.className)
    assertEquals(3, batchTop.items.size)

    val bottomJson =
      """
      {
        "academicYear": "2026-2027",
        "chapter": "1-бөлім",
        "subject": "Алгебра",
        "className": "7-сынып",
        "lessons": [
          {"rowNumber": 2, "dateIso": "04.09.2026", "topic": "Қасиеттері", "objective": "7.1.2.2"},
          {"rowNumber": 3, "dateIso": "07.09.2026", "topic": "Стандарт түр", "objective": "7.1.2.3"},
          {"rowNumber": 4, "dateIso": "09.09.2026", "topic": "Есептер шығару", "objective": "7.1.2.4"}
        ]
      }
      """.trimIndent()

    val batchBottom =
      com.example.data.KmzhPdfAiAnalyzer.parseKmzhBatch(
        jsonString = bottomJson,
        userId = "u1",
        pdfFileName = "7_algebra.pdf",
        pdfInternalPath = "/tmp/7_algebra.pdf",
        defaultSubject = "",
        defaultTodayIso = "2026-12-16",
        nowMillis = 5000L,
      )

    val merged =
      com.example.data.KmzhPdfAiAnalyzer.mergeBatchesWithoutBoundaryDuplicates(
        batches = listOf(batchTop, batchBottom),
        nowMillis = 5000L,
      )
    assertEquals(
      listOf("Бүтін көрсеткішті дәреже", "Қасиеттері", "Стандарт түр", "Есептер шығару"),
      merged.map { it.topic },
    )
    assertEquals("Алгебра", merged.first().subject)
  }

  @Test
  fun googleBooksRepository_parsesVolumesNormalizesHttpsAndBuildsTop100() = runBlocking {
    val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    try {
      server.createContext("/volumes") { exchange ->
        val query = exchange.requestURI.rawQuery.orEmpty()
        val start = Regex("startIndex=(\\d+)").find(query)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        val maxRes = Regex("maxResults=(\\d+)").find(query)?.groupValues?.get(1)?.toIntOrNull() ?: 40
        val itemsJson =
          (0 until maxRes).joinToString(",") { offset ->
            val idx = start + offset
            """
            {
              "id": "gb_id_$idx",
              "volumeInfo": {
                "title": "Абай жолы $idx",
                "subtitle": "Роман-эпопея",
                "authors": ["Мұхтар Әуезов"],
                "description": "<p>Қазақ әдебиетінің классикалық туындысы №$idx.</p>",
                "publishedDate": "2024-05-10",
                "pageCount": 420,
                "categories": ["Fiction"],
                "averageRating": 4.9,
                "ratingsCount": 120,
                "language": "kk",
                "imageLinks": {
                  "thumbnail": "http://books.google.com/books/content?id=gb_id_$idx&edge=curl"
                },
                "previewLink": "http://books.google.com/books?id=gb_id_$idx",
                "infoLink": "http://books.google.com/books?id=gb_id_$idx&hl=kk"
              }
            }
            """.trimIndent()
          }
        val payload = """{"totalItems": 150, "items": [$itemsJson]}""".toByteArray(Charsets.UTF_8)
        exchange.responseHeaders.add("Content-Type", "application/json")
        exchange.sendResponseHeaders(200, payload.size.toLong())
        exchange.responseBody.use { it.write(payload) }
      }
      server.start()

      val baseUrl = "http://127.0.0.1:${server.address.port}"
      val booksRepo = com.example.data.GoogleBooksRepository(baseUrl = baseUrl)

      val top100 =
        booksRepo.fetchBooksByCategory(
          language = com.example.model.BookLanguageFilter.EN,
          genre = com.example.model.BookGenreFilter.TOP_100,
        )
      assertEquals(100, top100.books.size)
      assertEquals(1, top100.books.first().rankNumber)
      assertEquals(100, top100.books.last().rankNumber)
      assertEquals("Абай жолы 0: Роман-эпопея", top100.books.first().title)
      assertEquals("Мұхтар Әуезов", top100.books.first().authors.first())
      assertEquals(
        "https://books.google.com/books/content?id=gb_id_0",
        top100.books.first().thumbnailUrl,
      )
      assertEquals(
        "https://books.google.com/books?id=gb_id_0",
        top100.books.first().previewLink,
      )
      assertFalse(top100.books.first().description.contains("<p>"))

      val searchRes =
        booksRepo.searchBooks(
          query = "Абай",
          languageFilter = com.example.model.BookLanguageFilter.KK,
          startIndex = 0,
          maxResults = 15,
        )
      assertEquals(15, searchRes.books.size)
    } finally {
      server.stop(0)
    }
  }

  @Test
  fun newsFeedSupplement_guaranteesAtLeastEightInitialItemsAndArchivePagination() {
    val schoolRepo = SchoolRepository()
    assertTrue(schoolRepo.baselineNews.size >= 24)
    assertEquals(8, com.example.ui.MainViewModel.INITIAL_NEWS_PAGE_SIZE)
    assertEquals(8, com.example.ui.MainViewModel.NEWS_PAGE_STEP)

    val singleLiveFacebookPost =
      com.example.model.SchoolNewsItem(
        id = "fb_only_one",
        title = com.example.model.LocalizedText("Facebook жаңа хабарландыруы", "Новость Facebook"),
        dateLabel = "Facebook",
        category = com.example.model.LocalizedText("Facebook", "Facebook"),
        summary = com.example.model.LocalizedText("Бүгінгі мектеп оқиғасы", "Событие дня"),
        imageUrl = null,
        articleUrl = "https://www.facebook.com/kuikenom/posts/12345",
        isLiveFromWeb = true,
        publishedAtMillis = 0L,
      )

    val supplemented =
      com.example.ui.MainViewModel.supplementNewsFeedItems(
        primaryLiveItems = listOf(singleLiveFacebookPost),
        siteItems = emptyList(),
        archiveItems = schoolRepo.baselineNews,
        nowMillis = 2_000_000_000_000L,
      )

    assertTrue(supplemented.size >= 24)
    assertEquals("fb_only_one", supplemented.first().id)
    val initialVisible = supplemented.take(com.example.ui.MainViewModel.INITIAL_NEWS_PAGE_SIZE)
    assertEquals(8, initialVisible.size)
    val afterLoadOlder =
      supplemented.take(
        com.example.ui.MainViewModel.INITIAL_NEWS_PAGE_SIZE +
          com.example.ui.MainViewModel.NEWS_PAGE_STEP,
      )
    assertEquals(16, afterLoadOlder.size)
    assertTrue(supplemented.size > afterLoadOlder.size)
  }

  @Test
  fun googleBooksRepository_recoversFromHttp429UsingFallbacksAndReadableContent() = runBlocking {
    val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    try {
      server.createContext("/volumes") { exchange ->
        val err = """{"error":{"code":429,"message":"Rate Limit Exceeded"}}""".toByteArray(Charsets.UTF_8)
        exchange.responseHeaders.add("Content-Type", "application/json")
        exchange.sendResponseHeaders(429, err.size.toLong())
        exchange.responseBody.use { it.write(err) }
      }
      server.createContext("/search.json") { exchange ->
        val olJson =
          """
          {
            "docs": [
              {
                "key": "/works/OL999W",
                "title": "Abai Philosophy Notes",
                "author_name": ["Abai Kunanbayev"],
                "first_publish_year": 1909,
                "cover_i": 10521270,
                "ia": ["abai_notes_01"],
                "subject": ["Philosophy", "Ethics"],
                "number_of_pages_median": 180
              }
            ]
          }
          """.trimIndent().toByteArray(Charsets.UTF_8)
        exchange.responseHeaders.add("Content-Type", "application/json")
        exchange.sendResponseHeaders(200, olJson.size.toLong())
        exchange.responseBody.use { it.write(olJson) }
      }
      server.start()

      val baseUrl = "http://127.0.0.1:${server.address.port}"
      val booksRepo =
        com.example.data.GoogleBooksRepository(
          baseUrl = baseUrl,
          openLibraryBaseUrl = baseUrl,
          gutendexBaseUrl = "",
          enableCuratedFallback = true,
        )

      val kkFiction =
        booksRepo.fetchBooksByCategory(
          language = com.example.model.BookLanguageFilter.KK,
          genre = com.example.model.BookGenreFilter.FICTION,
        )
      assertNull(kkFiction.errorMessage)
      assertTrue(kkFiction.books.isNotEmpty())
      assertTrue(kkFiction.books.any { !it.inlineText.isNullOrBlank() })

      val firstBook = kkFiction.books.first { !it.inlineText.isNullOrBlank() }
      val content = booksRepo.fetchReadableBookContent(firstBook)
      assertTrue(content.length > 100)
      assertTrue(com.example.ui.screens.paginateBookText(content, targetCharsPerPage = 400).size >= 2)
    } finally {
      server.stop(0)
    }
  }

  @Test
  fun offlineBookRepository_savesReadsTracksProgressAndDeletes() = runBlocking {
    val tempDir = Files.createTempDirectory("offline_books_test").toFile()
    try {
      val offlineRepo = com.example.data.OfflineBookRepository(tempDir)
      assertTrue(offlineRepo.savedBooks.value.isEmpty())

      val sampleBook =
        com.example.model.GoogleBookItem(
          id = "kk_test_book_1",
          title = "Қара сөздер",
          authors = listOf("Абай Құнанбайұлы"),
          description = "Таңдамалы қара сөздер",
          thumbnailUrl = null,
          previewLink = "https://kk.wikisource.org/wiki/Abai",
          infoLink = "https://kk.wikisource.org/wiki/Abai",
          publishedDate = "1890",
          pageCount = 120,
          categories = listOf("FICTION"),
          averageRating = 5.0,
          ratingsCount = 500,
          language = "kk",
        )

      val savedText = "БІРІНШІ СӨЗ\n\nБілім-ғылым үйренбекке талап қылушыларға әуелі білмек керек."
      offlineRepo.saveBookForOffline(sampleBook, savedText)
      assertTrue(offlineRepo.isSaved("kk_test_book_1"))
      assertEquals(1, offlineRepo.savedBooks.value.size)

      val readBack = offlineRepo.readOfflineText("kk_test_book_1")
      assertEquals(savedText, readBack)

      offlineRepo.saveReadingPosition("kk_test_book_1", 3)
      assertEquals(3, offlineRepo.readingProgress.value["kk_test_book_1"])

      // Reload from disk in a fresh repository instance to verify persistence across restarts
      val reloadedRepo = com.example.data.OfflineBookRepository(tempDir)
      assertTrue(reloadedRepo.isSaved("kk_test_book_1"))
      assertEquals(3, reloadedRepo.readingProgress.value["kk_test_book_1"])
      assertEquals(savedText, reloadedRepo.readOfflineText("kk_test_book_1"))

      reloadedRepo.removeOfflineBook("kk_test_book_1")
      assertFalse(reloadedRepo.isSaved("kk_test_book_1"))
      assertNull(reloadedRepo.readOfflineText("kk_test_book_1"))
    } finally {
      tempDir.deleteRecursively()
    }
  }

  @Test
  fun googleBooksSanitizer_stripsHtmlJsGutenbergBoilerplateAndArchiveUsesDownloadTxt() {
    val dirtyHtmlBook =
      """
      <!doctype html>
      <html>
      <head><title>Sherlock</title><script>var secret=1; window.__state={};</script><style>.h{color:red}</style></head>
      <body>
      *** START OF THE PROJECT GUTENBERG EBOOK ADVENTURES OF SHERLOCK HOLMES ***
      <p>To Sherlock Holmes she is always <em>the</em> woman.&mdash;&ldquo;It was a dark night&rdquo;&#39;s tale.</p>
      <p>Chapter I &amp; II&hellip;</p>
      *** END OF THE PROJECT GUTENBERG EBOOK ADVENTURES OF SHERLOCK HOLMES ***
      <p>End Gutenberg License Footer</p>
      </body>
      </html>
      """.trimIndent()

    val clean = com.example.data.GoogleBooksRepository.sanitizeBookReadableText(dirtyHtmlBook)
    assertFalse(clean.contains("<script", ignoreCase = true))
    assertFalse(clean.contains("<html", ignoreCase = true))
    assertFalse(clean.contains("var secret", ignoreCase = true))
    assertFalse(clean.contains("START OF THE PROJECT GUTENBERG", ignoreCase = true))
    assertFalse(clean.contains("End Gutenberg License Footer", ignoreCase = true))
    assertTrue(clean.contains("To Sherlock Holmes she is always the woman."))
    assertTrue(clean.contains("—"))
    assertTrue(clean.contains("Chapter I & II…"))

    val repo = com.example.data.GoogleBooksRepository(enableCuratedFallback = false)
    val openLibraryJson =
      """
      {
        "docs": [
          {
            "key": "/works/OL42W",
            "title": "Treasure Island",
            "author_name": ["Robert Louis Stevenson"],
            "ia": ["treasure_island_ia"]
          }
        ]
      }
      """.trimIndent()
    val parsedOl = repo.parseOpenLibraryResponse(openLibraryJson)
    assertEquals(1, parsedOl.size)
    assertEquals(
      "https://archive.org/download/treasure_island_ia/treasure_island_ia_djvu.txt",
      parsedOl.first().fullTextUrl,
    )
  }

  @Test
  fun googleBooksRepository_prioritizesKazakhThenRussianThenEnglish() {
    val repo = com.example.data.GoogleBooksRepository(enableCuratedFallback = false)
    val enBook =
      com.example.model.GoogleBookItem(
        id = "en_1",
        title = "Pride and Prejudice",
        authors = listOf("Jane Austen"),
        description = "Classic English novel",
        thumbnailUrl = null,
        previewLink = null,
        infoLink = null,
        publishedDate = "1813",
        pageCount = 300,
        categories = listOf("FICTION"),
        averageRating = 4.9,
        ratingsCount = 100,
        language = "en",
      )
    val ruBook =
      enBook.copy(
        id = "ru_1",
        title = "Война и мир",
        authors = listOf("Лев Толстой"),
        description = "Роман эпопея",
        language = "ru",
      )
    val kkBook =
      enBook.copy(
        id = "kk_1",
        title = "Абай жолы",
        authors = listOf("Мұхтар Әуезов"),
        description = "Қазақ әдебиетінің классикасы",
        language = "kk",
      )

    val ordered = repo.prioritizeByPreferredLanguages(listOf(enBook, ruBook, kkBook))
    assertEquals(listOf("kk_1", "ru_1", "en_1"), ordered.map { it.id })
  }

  @Test
  fun offlineBookRepository_persistsPerUserFavoritesBookmarksAndFinishedBooks() = runBlocking {
    val tempDir = Files.createTempDirectory("user_library_test").toFile()
    try {
      val repo = com.example.data.OfflineBookRepository(tempDir)
      val book =
        com.example.model.GoogleBookItem(
          id = "kk_abai_book",
          title = "Қара сөздер",
          authors = listOf("Абай Құнанбайұлы"),
          description = "Таңдамалы жинақ",
          thumbnailUrl = null,
          previewLink = null,
          infoLink = null,
          publishedDate = "1909",
          pageCount = 150,
          categories = listOf("FICTION"),
          averageRating = 5.0,
          ratingsCount = 300,
          language = "kk",
          inlineText = "Бірінші бет мәтіні\n\nЕкінші бөлім",
        )

      repo.loadUserLibrarySync("user_a")
      assertTrue(repo.toggleFavorite("user_a", book))
      repo.saveBookmark("user_a", book, pageIndex = 4, totalPages = 12)
      repo.markBookFinished("user_a", book)

      val stateA = repo.userLibraryData.value
      assertEquals(1, stateA.favorites.size)
      assertEquals(4, stateA.bookmarks[book.id]?.pageIndex)
      assertEquals(12, stateA.bookmarks[book.id]?.totalPages)
      assertEquals(1, stateA.finishedBooks.size)

      // Switching to another user must keep data strictly isolated per user
      repo.loadUserLibrarySync("user_b")
      val stateB = repo.userLibraryData.value
      assertTrue(stateB.favorites.isEmpty())
      assertTrue(stateB.bookmarks.isEmpty())
      assertTrue(stateB.finishedBooks.isEmpty())

      // Reloading disk repository restores user_a's favorites, bookmark page, inlineText, and finished status
      val reloaded = com.example.data.OfflineBookRepository(tempDir)
      reloaded.loadUserLibrarySync("user_a")
      val restoredA = reloaded.userLibraryData.value
      assertEquals(1, restoredA.favorites.size)
      assertEquals(book.inlineText, restoredA.favorites.first().inlineText)
      assertEquals(4, restoredA.bookmarks[book.id]?.pageIndex)
      assertEquals(1, restoredA.finishedBooks.size)

      // Removing bookmark and un-favoriting works cleanly
      reloaded.removeBookmark("user_a", book.id)
      assertFalse(reloaded.userLibraryData.value.bookmarks.containsKey(book.id))
      assertFalse(reloaded.toggleFavorite("user_a", book))
      assertTrue(reloaded.userLibraryData.value.favorites.isEmpty())
    } finally {
      tempDir.deleteRecursively()
    }
  }

  @Test
  fun personalScheduleAndDailyKtzhWidget_resolveTeacherMergeTempTopicsAndLiveStatus() {
    val schoolRepo = SchoolRepository()
    val teacherA =
      com.example.model.TeacherSchedule(
        teacherId = 10,
        teacherName = "Жиенов К",
        defaultRoom = "№21",
        homeroomClass = "7 «А»",
        days =
          listOf(
            // Monday (dayIndex = 0)
            listOf(
              com.example.model.TeacherLessonItem(
                id = "mon_1",
                lessonNumber = 1,
                timeRange = "08:00 – 08:40",
                shift = 1,
                className = "7 «А»",
                subject = "Алгебра",
                room = "№21",
              ),
              com.example.model.TeacherLessonItem(
                id = "mon_2",
                lessonNumber = 2,
                timeRange = "08:45 – 09:25",
                shift = 1,
                className = "8 «Б»",
                subject = "Физика",
                room = "№14",
              ),
              com.example.model.TeacherLessonItem(
                id = "mon_3",
                lessonNumber = 3,
                timeRange = "09:30 – 10:10",
                shift = 1,
                className = "9 «А»",
                subject = "Геометрия",
                room = "№21",
              ),
            ),
            // Tuesday (dayIndex = 1)
            listOf(
              com.example.model.TeacherLessonItem(
                id = "tue_1",
                lessonNumber = 1,
                timeRange = "08:00 – 08:40",
                shift = 1,
                className = "7 «А»",
                subject = "Алгебра",
                room = "№21",
              ),
            ),
            emptyList(),
            emptyList(),
            emptyList(),
          ),
      )
    val teacherB = teacherA.copy(teacherId = 20, teacherName = "Ахметова Н")

    // Personal teacher picker map takes priority and round-trips serialization cleanly
    val serializedMap =
      com.example.data.PersonalScheduleHelper.serializePersonalTeacherMap(mapOf("u_teacher" to 10))
    val parsedMap = com.example.data.PersonalScheduleHelper.parsePersonalTeacherMap(serializedMap)
    assertEquals(10, parsedMap["u_teacher"])
    assertEquals(
      10,
      com.example.data.PersonalScheduleHelper.resolvePersonalTeacherId(
        teachers = listOf(teacherA, teacherB),
        userId = "u_teacher",
        personalTeacherByUser = parsedMap,
        cloudLinkedTeacherId = 20,
      ),
    )

    // Temp substitution lesson chosen in "Уақытша сабақ" active on Monday 2026-11-23
    val tempLesson =
      com.example.model.PersonalTempLesson(
        id = "tmp_mon_4",
        userId = "u_teacher",
        startDateIso = "2026-11-23",
        endDateIso = "2026-11-23",
        dayIndex = 0,
        lessonNumber = 4,
        shift = 1,
        timeRange = "10:20 – 11:00",
        subject = "Математика",
        className = "5 «А»",
        room = "№12",
      )

    val ktzhPlans =
      listOf(
        // Exact class match on Monday
        com.example.model.ShortTermPlanItem(
          id = "ktzh_mon_7a",
          userId = "u_teacher",
          dateIso = "2026-11-23",
          subject = "Алгебра",
          className = "7 «А»",
          topic = "Бүтін көрсеткішті дәреже (7 «А»)",
          objective = "7.1.2.1",
        ),
        // Grade-level fallback on Monday for 8-сынып (matches 8 «Б»)
        com.example.model.ShortTermPlanItem(
          id = "ktzh_mon_8_grade",
          userId = "u_teacher",
          dateIso = "2026-11-23",
          subject = "Физика",
          className = "8-сынып",
          topic = "Жылу мөлшері",
          objective = "8.3.2.1",
        ),
        // Topic on Tuesday (next day offset = +1)
        com.example.model.ShortTermPlanItem(
          id = "ktzh_tue_7a",
          userId = "u_teacher",
          dateIso = "2026-11-24",
          subject = "Алгебра",
          className = "7 «А»",
          topic = "Келесі күн тақырыбы: Дәреже қасиеттері",
          objective = "7.1.2.2",
        ),
      )

    // Monday 2026-11-23 at 09:00 -> lesson 1 PAST, lesson 2 ACTIVE (25 min left), lesson 3 & temp lesson 4 UPCOMING
    val mondayNow =
      Calendar.getInstance().apply {
        set(Calendar.YEAR, 2026)
        set(Calendar.MONTH, Calendar.NOVEMBER)
        set(Calendar.DAY_OF_MONTH, 23)
        set(Calendar.HOUR_OF_DAY, 9)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
      }

    val todaySummary =
      com.example.data.PersonalScheduleHelper.buildDailyLessonsWithTopicsAndStatus(
        teacher = teacherA,
        userTempLessons = listOf(tempLesson),
        userSwaps = emptyList(),
        allShortTermPlans = ktzhPlans,
        userId = "u_teacher",
        firstShiftPeriods = schoolRepo.firstShiftPeriods,
        secondShiftPeriods = schoolRepo.secondShiftPeriods,
        dayOffset = 0,
        nowCalendar = mondayNow,
      )
    assertFalse(todaySummary.isWeekend)
    assertEquals("2026-11-23", todaySummary.targetDateIso)
    assertEquals(4, todaySummary.entries.size)
    assertEquals(com.example.data.DailyLessonRunStatus.PAST, todaySummary.entries[0].runStatus)
    assertEquals(com.example.data.DailyLessonRunStatus.ACTIVE, todaySummary.entries[1].runStatus)
    assertEquals(25, todaySummary.entries[1].minutesRemaining)
    assertEquals(com.example.data.DailyLessonRunStatus.UPCOMING, todaySummary.entries[2].runStatus)
    assertEquals(30, todaySummary.entries[2].minutesUntilStart)
    assertTrue(todaySummary.entries[3].item.isTemporary)
    assertEquals("5 «А»", todaySummary.entries[3].item.lesson.className)
    assertEquals("Бүтін көрсеткішті дәреже (7 «А»)", todaySummary.entries[0].matchedTopics.first().topic)
    assertEquals("Жылу мөлшері", todaySummary.entries[1].matchedTopics.first().topic)

    // Next day (Tuesday 2026-11-24, dayOffset = +1) excludes Monday-only temp lesson and shows Tuesday КТЖ topic
    val tomorrowSummary =
      com.example.data.PersonalScheduleHelper.buildDailyLessonsWithTopicsAndStatus(
        teacher = teacherA,
        userTempLessons = listOf(tempLesson),
        userSwaps = emptyList(),
        allShortTermPlans = ktzhPlans,
        userId = "u_teacher",
        firstShiftPeriods = schoolRepo.firstShiftPeriods,
        secondShiftPeriods = schoolRepo.secondShiftPeriods,
        dayOffset = +1,
        nowCalendar = mondayNow,
      )
    assertEquals("2026-11-24", tomorrowSummary.targetDateIso)
    assertEquals(1, tomorrowSummary.entries.size)
    assertEquals(com.example.data.DailyLessonRunStatus.UPCOMING, tomorrowSummary.entries.first().runStatus)
    assertEquals(
      "Келесі күн тақырыбы: Дәреже қасиеттері",
      tomorrowSummary.entries.first().matchedTopics.first().topic,
    )

    // Previous day (Sunday 2026-11-22, dayOffset = -1) detects weekend cleanly
    val yesterdaySummary =
      com.example.data.PersonalScheduleHelper.buildDailyLessonsWithTopicsAndStatus(
        teacher = teacherA,
        userTempLessons = listOf(tempLesson),
        userSwaps = emptyList(),
        allShortTermPlans = ktzhPlans,
        userId = "u_teacher",
        firstShiftPeriods = schoolRepo.firstShiftPeriods,
        secondShiftPeriods = schoolRepo.secondShiftPeriods,
        dayOffset = -1,
        nowCalendar = mondayNow,
      )
    assertEquals("2026-11-22", yesterdaySummary.targetDateIso)
    assertTrue(yesterdaySummary.isWeekend)

    // Lock screen personal notification content includes live running lesson + КТЖ topic underneath + temp badge
    val lockContent =
      com.example.notifications.LockScreenScheduleNotifier.buildPersonalLockScreenContent(
        now = mondayNow,
        language = AppLanguage.KK,
        teacher = teacherA,
        userTempLessons = listOf(tempLesson),
        userSwaps = emptyList(),
        allShortTermPlans = ktzhPlans,
        userId = "u_teacher",
        firstShift = schoolRepo.firstShiftPeriods,
        secondShift = schoolRepo.secondShiftPeriods,
        dayOffset = 0,
      )
    assertTrue(lockContent.opensPersonalScheduleTab)
    assertTrue(lockContent.title.contains("8 «Б»"))
    assertTrue(lockContent.title.contains("Физика"))
    assertTrue(lockContent.title.contains("25 мин қалды"))
    assertTrue(lockContent.summary.contains("Жылу мөлшері"))
    assertTrue(lockContent.bigText.contains("Бүтін көрсеткішті дәреже (7 «А»)"))
    assertTrue(lockContent.bigText.contains("5 «А»"))
  }

  @Test
  fun ktzhRenameAndLinkClass_updatesGroupKeyMatchesLessonsAndAppearsInDailyWidget() {
    val schoolRepo = SchoolRepository()
    val teacher =
      com.example.model.TeacherSchedule(
        teacherId = 15,
        teacherName = "Жиенов К",
        defaultRoom = "№21",
        homeroomClass = "7 «А»",
        days =
          listOf(
            listOf(
              com.example.model.TeacherLessonItem(
                id = "mon_7a_alg",
                lessonNumber = 1,
                timeRange = "08:00 – 08:40",
                shift = 1,
                className = "7 «А»",
                subject = "Алгебра",
                room = "№21",
              ),
            ),
            emptyList(),
            emptyList(),
            emptyList(),
            emptyList(),
          ),
      )

    val rawPlans =
      listOf(
        // Generic scanned subject + missing class initially
        com.example.model.ShortTermPlanItem(
          id = "p_1",
          userId = "u_1",
          dateIso = "2026-11-23",
          subject = "Құжат",
          className = "",
          topic = "Рационал сандарды қосу",
          objective = "7.1.2.5",
        ),
        // Second unrelated КТЖ on the same date for a different class (must appear in unmatchedDayKtzhPlans)
        com.example.model.ShortTermPlanItem(
          id = "p_2",
          userId = "u_1",
          dateIso = "2026-11-23",
          subject = "Сынып сағаты",
          className = "8 «Б»",
          topic = "Қауіпсіздік ережелері",
          objective = "Тәрбие",
        ),
      )

    val updated =
      com.example.data.PersonalScheduleHelper.updateKtzhGroupMetadata(
        allPlans = rawPlans,
        userId = "u_1",
        targetIds = setOf("p_1"),
        newCustomTitle = "7А Алгебра (2-тоқсан)",
        newClassName = "7 а",
        newSubject = null,
        nowMillis = 9999L,
      )

    val p1 = updated.first { it.id == "p_1" }
    assertEquals("7А Алгебра (2-тоқсан)", p1.customTitle)
    assertEquals("7 «А»", p1.className)
    assertEquals("Құжат", p1.subject)

    val groups = com.example.data.PersonalScheduleHelper.groupKtzhByClassAndSubject(updated, "u_1")
    val g1 = groups.first { it.rows.any { r -> r.id == "p_1" } }
    assertEquals("7А Алгебра (2-тоқсан)", g1.customTitle)
    assertEquals(
      com.example.data.PersonalScheduleHelper.computeKtzhGroupKey("7 «А»", "Құжат", "7А Алгебра (2-тоқсан)"),
      g1.groupKey,
    )

    val mondayNow =
      Calendar.getInstance().apply {
        set(Calendar.YEAR, 2026)
        set(Calendar.MONTH, Calendar.NOVEMBER)
        set(Calendar.DAY_OF_MONTH, 23)
        set(Calendar.HOUR_OF_DAY, 8)
        set(Calendar.MINUTE, 10)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
      }

    val summary =
      com.example.data.PersonalScheduleHelper.buildDailyLessonsWithTopicsAndStatus(
        teacher = teacher,
        userTempLessons = emptyList(),
        userSwaps = emptyList(),
        allShortTermPlans = updated,
        userId = "u_1",
        firstShiftPeriods = schoolRepo.firstShiftPeriods,
        secondShiftPeriods = schoolRepo.secondShiftPeriods,
        dayOffset = 0,
        nowCalendar = mondayNow,
      )

    // Linked КТЖ matches 7 «А» Алгебра even with generic original subject
    assertEquals(1, summary.entries.size)
    assertEquals(1, summary.entries.first().matchedTopics.size)
    assertEquals("7А Алгебра (2-тоқсан)", summary.entries.first().matchedTopics.first().customTitle)
    assertEquals("Рационал сандарды қосу", summary.entries.first().matchedTopics.first().topic)

    // Unmatched linked КТЖ for another class still surfaces for the widget
    assertEquals(1, summary.unmatchedDayKtzhPlans.size)
    assertEquals("8 «Б»", summary.unmatchedDayKtzhPlans.first().className)
    assertEquals("Қауіпсіздік ережелері", summary.unmatchedDayKtzhPlans.first().topic)

    val lockContent =
      com.example.notifications.LockScreenScheduleNotifier.buildPersonalLockScreenContent(
        now = mondayNow,
        language = AppLanguage.KK,
        teacher = teacher,
        userTempLessons = emptyList(),
        userSwaps = emptyList(),
        allShortTermPlans = updated,
        userId = "u_1",
        firstShift = schoolRepo.firstShiftPeriods,
        secondShift = schoolRepo.secondShiftPeriods,
        dayOffset = 0,
      )
    assertTrue(lockContent.summary.contains("Рационал сандарды қосу"))
    assertFalse(lockContent.summary.contains("[7А Алгебра (2-тоқсан)]"))
    assertTrue(lockContent.bigText.contains("Рационал сандарды қосу"))
    assertFalse(lockContent.bigText.contains("[7А Алгебра (2-тоқсан)]"))
    assertTrue(lockContent.bigText.contains("Қауіпсіздік ережелері"))
  }

  @Test
  fun `qmzh docx parser, AI 5-field verification, teacher gate, and class folders work accurately`() {
    // 1. Portal tab renamed to ҚМЖ
    assertEquals("ҚМЖ", stringsFor(AppLanguage.KK).navPortal)
    assertEquals("ҚМЖ", stringsFor(AppLanguage.RU).navPortal)

    // 2. Teacher-only access gating
    assertTrue(com.example.model.QmzhAccessHelper.isTeacherAccount("Мұғалім", null, ""))
    assertTrue(com.example.model.QmzhAccessHelper.isTeacherAccount("Учитель математики", null, ""))
    assertTrue(com.example.model.QmzhAccessHelper.isTeacherAccount("Қызметкер", 12, ""))
    assertTrue(com.example.model.QmzhAccessHelper.isTeacherAccount("Қонақ", null, "Алгебра"))
    assertTrue(com.example.model.QmzhAccessHelper.isTeacherAccount("Әкімшілік", null, "", isAdmin = true))
    assertFalse(com.example.model.QmzhAccessHelper.isTeacherAccount("Оқушы", null, ""))
    assertFalse(com.example.model.QmzhAccessHelper.isTeacherAccount("Ата-ана", null, ""))
    assertFalse(com.example.model.QmzhAccessHelper.isTeacherAccount("", null, ""))

    // 3. Supported file extensions
    assertEquals("pdf", com.example.model.QmzhAccessHelper.normalizeFileExtension("lesson.PDF", null))
    assertEquals("docx", com.example.model.QmzhAccessHelper.normalizeFileExtension("plan.docx", null))
    assertEquals(
      "docx",
      com.example.model.QmzhAccessHelper.normalizeFileExtension(
        "upload_file",
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
      ),
    )
    assertEquals("doc", com.example.model.QmzhAccessHelper.normalizeFileExtension("old.doc", null))
    assertEquals("", com.example.model.QmzhAccessHelper.normalizeFileExtension("image.png", "image/png"))

    // 4. Pure-JVM .docx ZIP + XML extraction (headers + table cells + entities)
    val bos = java.io.ByteArrayOutputStream()
    java.util.zip.ZipOutputStream(bos).use { zos ->
      zos.putNextEntry(java.util.zip.ZipEntry("word/document.xml"))
      val xml =
        """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
          <w:body>
            <w:tbl>
              <w:tr>
                <w:tc><w:p><w:r><w:t>Педагогтің аты-жөні</w:t></w:r></w:p></w:tc>
                <w:tc><w:p><w:r><w:t>Серікова Айгүл</w:t></w:r></w:p></w:tc>
              </w:tr>
              <w:tr>
                <w:tc><w:p><w:r><w:t>Сабақ тақырыбы</w:t></w:r></w:p></w:tc>
                <w:tc><w:p><w:r><w:t xml:space="preserve">Көпмүшелер &amp; теңдеулер</w:t></w:r></w:p></w:tc>
              </w:tr>
            </w:tbl>
          </w:body>
        </w:document>
        """.trimIndent()
      zos.write(xml.toByteArray(Charsets.UTF_8))
      zos.closeEntry()
    }
    val extractedDocx =
      com.example.data.QmzhDocumentVerifier.extractDocxTextFromStream(bos.toByteArray().inputStream())
    assertTrue(extractedDocx.contains("Серікова Айгүл"))
    assertTrue(extractedDocx.contains("Көпмүшелер & теңдеулер"))
    assertTrue(extractedDocx.contains("|"))

    // 5. AI verification JSON parser: valid 5-field doc passes
    val validJson =
      """
      {
        "isLessonPlan": true,
        "className": "7А",
        "subject": "Алгебра пәні",
        "teacherName": {"valid": true, "value": "Серікова Айгүл", "error": ""},
        "date": {"valid": true, "value": "22.12.2026", "error": ""},
        "topic": {"valid": true, "value": "Көпмүшелерді көбейту", "error": ""},
        "learningObjective": {"valid": true, "value": "7.2.1.8 көпмүшелерді көбейту", "error": ""},
        "lessonObjective": {"valid": true, "value": "Көпмүшелерді көбейту ережесін меңгеру", "error": ""}
      }
      """.trimIndent()
    val passRes = com.example.data.QmzhDocumentVerifier.parseVerificationJson(validJson)
    assertTrue(passRes.isAllValid)
    assertEquals(5, passRes.passedCount)
    assertEquals("7 «А»", passRes.className)
    assertEquals("Алгебра", passRes.subject)
    assertEquals("2026-12-22", passRes.dateCheck.extractedValue)

    // 6. Placeholder or missing fields strictly rejected
    val invalidJson =
      """
      {
        "isLessonPlan": true,
        "className": "8 Б",
        "subject": "Физика",
        "teacherName": {"valid": true, "value": "_____", "error": ""},
        "date": {"valid": false, "value": "", "error": "Күні жазылмаған."},
        "topic": {"valid": true, "value": "Қысым", "error": ""},
        "learningObjective": {"valid": true, "value": "7.3.1.2 қысымды есептеу", "error": ""},
        "lessonObjective": {"valid": false, "value": "", "error": "Сабақ мақсаты жоқ."}
      }
      """.trimIndent()
    val failRes = com.example.data.QmzhDocumentVerifier.parseVerificationJson(invalidJson)
    assertFalse(failRes.isAllValid)
    assertEquals(2, failRes.passedCount)
    assertFalse(failRes.teacherNameCheck.valid)
    assertFalse(failRes.dateCheck.valid)
    assertFalse(failRes.lessonObjectiveCheck.valid)
    assertEquals(3, failRes.errorMessages.size)

    // 7. Serialization round-trip + class-folder grouping order (7 «А», 10 «Б», Unspecified)
    val s1 =
      com.example.model.QmzhSubmission(
        id = "q_1",
        userId = "u_t",
        ownerName = "Айгүл",
        teacherName = "Серікова Айгүл",
        dateIso = "2026-12-22",
        className = "10 «Б»",
        subject = "Алгебра",
        topic = "Туынды",
        learningObjective = "10.4.1.1",
        lessonObjective = "Туынды табу",
        fileName = "t1.docx",
        mimeType = "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        fileExtension = "docx",
        internalFilePath = "/tmp/t1.docx",
        reviewStatus = com.example.model.QmzhReviewStatus.APPROVED,
        zavuchComment = "Өте жақсы",
        syncedToCloud = true,
        createdAtMillis = 100L,
        updatedAtMillis = 200L,
      )
    val s2 = s1.copy(id = "q_2", className = "7 «А»", topic = "Дәреже", reviewStatus = com.example.model.QmzhReviewStatus.PENDING)
    val s3 = s1.copy(id = "q_3", className = "", topic = "Жалпы")

    val json = com.example.model.QmzhSerialization.serializeSubmissions(listOf(s1, s2, s3))
    val parsed = com.example.model.QmzhSerialization.parseSubmissions(json)
    assertEquals(3, parsed.size)
    assertEquals(com.example.model.QmzhReviewStatus.APPROVED, parsed[0].reviewStatus)
    assertEquals("Өте жақсы", parsed[0].zavuchComment)
    assertTrue(parsed[0].syncedToCloud)

    val folders = com.example.model.QmzhSerialization.groupByClassFolder(parsed, "Сынып көрсетілмеген")
    assertEquals(listOf("7 «А»", "10 «Б»", "Сынып көрсетілмеген"), folders.map { it.first })
  }

  @Test
  fun qmzhScheduleWindowAndPdfName_enforcePrevDay19AndFiveMinBeforeStart() {
    assertEquals("lesson_plan.pdf", com.example.data.QmzhPdfExporter.buildPdfFileName("lesson_plan.docx"))
    assertEquals("sabaq.pdf", com.example.data.QmzhPdfExporter.buildPdfFileName("sabaq.doc"))
    assertEquals("qmzh_plan.pdf", com.example.data.QmzhPdfExporter.buildPdfFileName("   "))

    // Lesson is on 2026-12-23 at 08:00 (480 min) -> window is [2026-12-22 19:00, 2026-12-23 07:55)
    val baseCal = Calendar.getInstance()
    val bounds =
      com.example.data.QmzhScheduleWindowHelper.computeWindowBoundsMillis(
        dateIso = "2026-12-23",
        startTotalMinutes = 8 * 60,
        baseCalendar = baseCal,
      )
    assertNotNull(bounds)
    val (openAt, closeAt) = bounds!!
    val openCal = Calendar.getInstance().apply { timeInMillis = openAt }
    val closeCal = Calendar.getInstance().apply { timeInMillis = closeAt }
    assertEquals(22, openCal.get(Calendar.DAY_OF_MONTH))
    assertEquals(19, openCal.get(Calendar.HOUR_OF_DAY))
    assertEquals(0, openCal.get(Calendar.MINUTE))
    assertEquals(23, closeCal.get(Calendar.DAY_OF_MONTH))
    assertEquals(7, closeCal.get(Calendar.HOUR_OF_DAY))
    assertEquals(55, closeCal.get(Calendar.MINUTE))

    val eval = com.example.data.QmzhScheduleWindowHelper::evaluateWindowStatus
    assertEquals(com.example.data.QmzhWindowStatus.UPCOMING, eval(openAt - 60_000L, openAt, closeAt, null))
    assertEquals(com.example.data.QmzhWindowStatus.OPEN, eval(openAt, openAt, closeAt, null))
    assertEquals(com.example.data.QmzhWindowStatus.OPEN, eval(closeAt - 1_000L, openAt, closeAt, null))
    assertEquals(com.example.data.QmzhWindowStatus.CLOSED, eval(closeAt, openAt, closeAt, null))

    val sampleSub =
      com.example.model.QmzhSubmission(
        id = "q_win",
        userId = "u_1",
        ownerName = "Мұғалім",
        teacherName = "Мұғалім",
        dateIso = "2026-12-23",
        className = "8 «А»",
        subject = "Алгебра",
        topic = "Теңдеулер",
        learningObjective = "8.2.1.1",
        lessonObjective = "Теңдеу шешу",
        fileName = "alg.docx",
        mimeType = "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        fileExtension = "docx",
        internalFilePath = "/tmp/alg.docx",
        pdfFilePath = "/tmp/alg_view.pdf",
        reviewStatus = com.example.model.QmzhReviewStatus.NEEDS_REVISION,
        zavuchComment = "Мақсатты нақтылаңыз",
        syncedToCloud = true,
        createdAtMillis = 1L,
        updatedAtMillis = 2L,
      )
    // NEEDS_REVISION allows re-upload while inside window
    assertEquals(com.example.data.QmzhWindowStatus.OPEN, eval(openAt + 60_000L, openAt, closeAt, sampleSub))
    // NEEDS_REVISION after window closes becomes SUBMITTED
    assertEquals(com.example.data.QmzhWindowStatus.SUBMITTED, eval(closeAt + 60_000L, openAt, closeAt, sampleSub))
    // APPROVED stays SUBMITTED even inside window
    val approvedSub = sampleSub.copy(reviewStatus = com.example.model.QmzhReviewStatus.APPROVED)
    assertEquals(com.example.data.QmzhWindowStatus.SUBMITTED, eval(openAt + 60_000L, openAt, closeAt, approvedSub))
    // Round-trip pdfFilePath in serialization
    val rt = com.example.model.QmzhSerialization.parseSubmissions(
      com.example.model.QmzhSerialization.serializeSubmissions(listOf(approvedSub))
    )
    assertEquals("/tmp/alg_view.pdf", rt.first().pdfFilePath)
  }
}



