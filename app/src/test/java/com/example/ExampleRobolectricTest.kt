package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.SchoolRepository
import com.example.model.AppLanguage
import com.example.model.BellStatus
import com.example.model.SchoolShift
import com.example.ui.stringsFor
import java.util.Calendar
import org.junit.Assert.assertEquals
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
        set(Calendar.HOUR_OF_DAY, 8)
        set(Calendar.MINUTE, 15)
      }
    val summary = repo.computeLiveBellSummary(cal)
    assertEquals(BellStatus.ACTIVE_LESSON, summary.status)
    assertEquals(SchoolShift.FIRST, summary.activeShift)
    assertEquals(1, summary.currentPeriod?.lessonNumber)
    assertEquals(30, summary.minutesRemaining)
  }

  @Test
  fun `bell clock detects break between second shift lessons`() {
    val repo = SchoolRepository()
    val cal =
      Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 14)
        set(Calendar.MINUTE, 47)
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
    assertEquals("Күйкен мектебі", kk.appTitle)
    assertEquals("Школа Куйкен", ru.appTitle)
  }
}
