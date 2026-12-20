package com.example.data

import com.example.model.BookGenreFilter
import com.example.model.BookLanguageFilter
import com.example.model.GoogleBookItem
import java.io.File
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

data class BooksFetchResult(
  val books: List<GoogleBookItem>,
  val totalItems: Int,
  val hasMore: Boolean,
  val errorMessage: String? = null,
)

class GoogleBooksRepository(
  private val client: OkHttpClient = createDefaultClient(),
  private val baseUrl: String = GOOGLE_BOOKS_API_BASE,
  private val openLibraryBaseUrl: String = OPEN_LIBRARY_API_BASE,
  private val gutendexBaseUrl: String = GUTENDEX_API_BASE,
  private val cacheDir: File? = null,
  private val enableCuratedFallback: Boolean = true,
) {
  private data class CachedGenreBatch(
    val books: List<GoogleBookItem>,
    val totalItems: Int,
    val hasMore: Boolean,
  )

  private val genreCache = ConcurrentHashMap<String, CachedGenreBatch>()
  private val rateLimitedUntilMs = AtomicLong(0L)

  suspend fun fetchBooksByCategory(
    language: BookLanguageFilter,
    genre: BookGenreFilter,
    forceRefresh: Boolean = false,
    onPartialLoaded: ((List<GoogleBookItem>) -> Unit)? = null,
  ): BooksFetchResult =
    withContext(Dispatchers.IO) {
      if (genre == BookGenreFilter.OFFLINE_SAVED || genre == BookGenreFilter.FAVORITES) {
        return@withContext BooksFetchResult(emptyList(), 0, hasMore = false)
      }
      val cacheKey = "${language.apiCode}_${genre.name}"
      if (!forceRefresh) {
        genreCache[cacheKey]?.let { cached ->
          return@withContext BooksFetchResult(
            books = cached.books,
            totalItems = cached.totalItems,
            hasMore = cached.hasMore,
          )
        }
      }

      // Immediately emit curated seed so the screen populates in milliseconds with zero lag
      if (enableCuratedFallback && baseUrl == GOOGLE_BOOKS_API_BASE) {
        val seed = LibraryCuratedCatalog.getBooks(language, genre)
        if (seed.isNotEmpty()) {
          onPartialLoaded?.invoke(seed)
        }
      }

      if (genre == BookGenreFilter.TOP_100) {
        val result = fetchTop100Books(language = language, onPartialLoaded = onPartialLoaded)
        if (result.books.isNotEmpty()) {
          genreCache[cacheKey] =
            CachedGenreBatch(
              books = result.books,
              totalItems = result.totalItems,
              hasMore = result.hasMore,
            )
        }
        return@withContext result
      }

      val result = fetchGenrePage(language = language, genre = genre, startIndex = 0)
      if (result.books.isNotEmpty()) {
        genreCache[cacheKey] =
          CachedGenreBatch(
            books = result.books,
            totalItems = result.totalItems,
            hasMore = result.hasMore,
          )
      }
      result
    }

  suspend fun fetchMoreBooksForGenre(
    language: BookLanguageFilter,
    genre: BookGenreFilter,
    existingBooks: List<GoogleBookItem>,
  ): BooksFetchResult =
    withContext(Dispatchers.IO) {
      if (genre == BookGenreFilter.OFFLINE_SAVED || genre == BookGenreFilter.FAVORITES) {
        return@withContext BooksFetchResult(existingBooks, existingBooks.size, hasMore = false)
      }
      if (genre == BookGenreFilter.TOP_100) {
        val remainingNeeded = (100 - existingBooks.size).coerceAtLeast(0)
        if (remainingNeeded == 0) {
          return@withContext BooksFetchResult(
            books = existingBooks,
            totalItems = existingBooks.size,
            hasMore = false,
          )
        }
        val nextStart = existingBooks.size
        val query = buildQuerySpec(language, BookGenreFilter.TOP_100).first()
        val page =
          if (!isRateLimited()) {
            executeVolumesQuery(query.q, query.langRestrict, startIndex = nextStart, maxResults = 40)
          } else {
            BooksFetchResult(emptyList(), 0, false, "HTTP 429")
          }
        val additionBooks =
          if (page.books.isNotEmpty()) {
            page.books
          } else {
            fetchFallbackBooks(language, genre, startIndex = existingBooks.size)
          }
        val merged = mergeUniqueBooks(existingBooks, additionBooks, withRank = true).take(100)
        val hasMore = merged.size < 100 && additionBooks.isNotEmpty()
        genreCache["${language.apiCode}_${genre.name}"] =
          CachedGenreBatch(merged, merged.size, hasMore)
        return@withContext BooksFetchResult(
          books = merged,
          totalItems = maxOf(page.totalItems, merged.size),
          hasMore = hasMore,
        )
      }

      val page = fetchGenrePage(language = language, genre = genre, startIndex = existingBooks.size)
      val merged = mergeUniqueBooks(existingBooks, page.books, withRank = false)
      val hasMore = page.books.size >= 15 && merged.size > existingBooks.size && merged.size < 120
      if (merged.size > existingBooks.size) {
        genreCache["${language.apiCode}_${genre.name}"] =
          CachedGenreBatch(merged, maxOf(page.totalItems, merged.size), hasMore)
      }
      BooksFetchResult(
        books = merged,
        totalItems = maxOf(page.totalItems, merged.size),
        hasMore = hasMore,
      )
    }

  suspend fun searchBooks(
    query: String,
    languageFilter: BookLanguageFilter?,
    startIndex: Int = 0,
    maxResults: Int = 40,
  ): BooksFetchResult =
    withContext(Dispatchers.IO) {
      val cleanQuery = query.trim()
      if (cleanQuery.isBlank()) {
        return@withContext BooksFetchResult(emptyList(), 0, hasMore = false)
      }
      val langCode = languageFilter?.apiCode
      var collected = emptyList<GoogleBookItem>()
      var reportedTotal = 0

      if (!isRateLimited()) {
        val primary =
          executeVolumesQuery(
            query = cleanQuery,
            langRestrict = langCode,
            startIndex = startIndex,
            maxResults = maxResults.coerceIn(1, 40),
          )
        collected = primary.books
        reportedTotal = primary.totalItems
        if ((languageFilter == BookLanguageFilter.KK || languageFilter == null) &&
          collected.size < 8 &&
          startIndex == 0 &&
          !isRateLimited()
        ) {
          val broad =
            executeVolumesQuery(
              query = cleanQuery,
              langRestrict = null,
              startIndex = 0,
              maxResults = 40,
            )
          collected = mergeUniqueBooks(collected, broad.books, withRank = false)
          reportedTotal = maxOf(reportedTotal, broad.totalItems)
        }
      }

      if (collected.size < 12 && startIndex == 0) {
        coroutineScope {
          val olDeferred = async { fetchOpenLibrarySearch(cleanQuery, languageFilter, limit = 24) }
          val gutDeferred =
            async {
              if (languageFilter != BookLanguageFilter.KK) {
                fetchGutendexSearch(cleanQuery, languageFilter)
              } else {
                emptyList()
              }
            }
          val curated =
            if (enableCuratedFallback) LibraryCuratedCatalog.searchCurated(cleanQuery, languageFilter)
            else emptyList()
          val ol = olDeferred.await()
          val gut = gutDeferred.await()
          val combinedFallback = mergeUniqueBooks(curated, ol + gut, withRank = false)
          collected = mergeUniqueBooks(collected, combinedFallback, withRank = false)
        }
      }

      // If searching across all languages, sort results KK -> RU -> EN
      val sorted =
        if (languageFilter == null) {
          prioritizeByPreferredLanguages(collected)
        } else if (languageFilter == BookLanguageFilter.KK) {
          prioritizeKazakhBooks(collected)
        } else {
          collected
        }

      BooksFetchResult(
        books = sorted,
        totalItems = maxOf(reportedTotal, sorted.size),
        hasMore = sorted.size >= 25,
        errorMessage = null,
      )
    }

  /**
   * Fetches full clean readable book text without HTML/JS code leakage.
   * Checks cached text, external full-text sources (Gutenberg/Archive/Wikisource), and enriches
   * partial excerpts with live Wikisource chapters whenever available.
   */
  suspend fun fetchReadableBookContent(book: GoogleBookItem): String =
    withContext(Dispatchers.IO) {
      val cachedTextFile =
        cacheDir?.let { File(it, "text_v2_${book.id.replace(Regex("[^a-zA-Z0-9._-]"), "_")}.txt") }
      if (cachedTextFile?.exists() == true) {
        val diskText = runCatching { cachedTextFile.readText(Charsets.UTF_8) }.getOrNull()
        val sanitizedDisk = diskText?.let { sanitizeBookReadableText(it) }
        if (!sanitizedDisk.isNullOrBlank()) return@withContext sanitizedDisk
      }

      val resolved = buildString {
        // 1. Direct full-text URL (Project Gutenberg / Internet Archive raw .txt)
        val directFullText = book.fullTextUrl?.let { url -> downloadPlainText(url) }
        if (!directFullText.isNullOrBlank() && directFullText.length > (book.inlineText?.length ?: 0)) {
          append(directFullText)
        }

        // 2. If still empty or short, check live Wikisource / Wikibooks (full chapters!)
        if (length < 2500) {
          val wikiExtract =
            fetchWikisourceWithSubpages(book.title, book.language)
              ?: fetchWikisourceWithSubpages(book.title.substringBefore("(").substringBefore(":"), book.language)
          if (!wikiExtract.isNullOrBlank() && wikiExtract.length > (book.inlineText?.length ?: 0)) {
            if (isNotEmpty()) append("\n\n")
            append(wikiExtract)
          }
        }

        // 3. If still empty or not curated, try Gutendex plain text lookup
        if (isBlank() && book.language != "kk") {
          val gutenbergText = findGutendexPlainText(book.title, book.language)
          if (!gutenbergText.isNullOrBlank()) {
            append(gutenbergText)
          }
        }

        // 4. Use built-in curated full prose if it is richer than external snippet or nothing loaded
        val curatedInline = book.inlineText?.let { sanitizeBookReadableText(it) }
        if (!curatedInline.isNullOrBlank() && curatedInline.length >= length) {
          clear()
          append(curatedInline)
        }

        // 5. Try Wikipedia full encyclopedic summary if still empty for biographies/history/science
        if (isBlank()) {
          val wikiSummary = fetchWikipediaFullExtract(book.title, book.language)
          if (!wikiSummary.isNullOrBlank()) {
            append(wikiSummary)
          }
        }

        // 6. Clean fallback with full synopsis (no HTML/code tags)
        if (isBlank()) {
          append(book.title)
          append("\n")
          if (book.authors.isNotEmpty()) {
            append(book.authors.joinToString(", "))
            append("\n")
          }
          if (book.publishedDate.isNotBlank() || book.pageCount > 0) {
            val meta =
              listOfNotNull(
                book.publishedDate.takeIf { it.isNotBlank() },
                book.pageCount.takeIf { it > 0 }?.let { "$it бет / стр." },
              ).joinToString(" • ")
            append(meta)
            append("\n")
          }
          append("\n")
          val richDescription =
            fetchGoogleVolumeDescriptionIfNeeded(book) ?: sanitizeBookReadableText(book.description)
          if (richDescription.isNotBlank()) {
            append(richDescription)
          } else {
            append("Бұл басылымның толық нұсқасын жоғарыдағы «Веб-нұсқа» батырмасы арқылы оқуға болады.")
          }
        }
      }.trim()

      if (cachedTextFile != null && resolved.isNotBlank()) {
        runCatching {
          cacheDir?.mkdirs()
          cachedTextFile.writeText(resolved, Charsets.UTF_8)
        }
      }
      resolved
    }

  private suspend fun fetchTop100Books(
    language: BookLanguageFilter,
    onPartialLoaded: ((List<GoogleBookItem>) -> Unit)?,
  ): BooksFetchResult {
    val specs = buildQuerySpec(language, BookGenreFilter.TOP_100)
    var collected = emptyList<GoogleBookItem>()
    var reportedTotal = 0
    val isCustomTestServer = baseUrl != GOOGLE_BOOKS_API_BASE

    if (!isRateLimited()) {
      for (spec in specs) {
        if (collected.size >= 100 || isRateLimited()) break
        val offsets =
          when {
            isCustomTestServer -> listOf(0, 40, 80)
            language == BookLanguageFilter.KK -> listOf(0, 40)
            else -> listOf(0, 40, 80)
          }
        for (offset in offsets) {
          if (collected.size >= 100 || isRateLimited()) break
          if (!isCustomTestServer && offset > 0) {
            delay(180L)
          }
          val page =
            executeVolumesQuery(
              query = spec.q,
              langRestrict = spec.langRestrict,
              startIndex = offset,
              maxResults = 40,
            )
          reportedTotal = maxOf(reportedTotal, page.totalItems)
          if (page.books.isEmpty()) break

          val itemsToAdd =
            if (language == BookLanguageFilter.KK && spec.langRestrict == null) {
              prioritizeKazakhBooks(page.books)
            } else {
              page.books
            }
          val prevSize = collected.size
          collected = mergeUniqueBooks(collected, itemsToAdd, withRank = true).take(100)
          if (collected.size > prevSize && collected.size < 100) {
            onPartialLoaded?.invoke(collected)
          }
        }
      }
    }

    if (collected.size < 20) {
      val fallback = fetchFallbackBooks(language, BookGenreFilter.TOP_100, startIndex = 0)
      val preferredSeed =
        if (language == BookLanguageFilter.KK && enableCuratedFallback) {
          LibraryCuratedCatalog.getBooks(language, BookGenreFilter.TOP_100) + collected
        } else {
          collected
        }
      collected =
        mergeUniqueBooks(
          existing = preferredSeed,
          additions = fallback,
          withRank = true,
        ).take(100)
      if (collected.isNotEmpty()) {
        onPartialLoaded?.invoke(collected)
      }
    }

    return BooksFetchResult(
      books = collected,
      totalItems = maxOf(reportedTotal, collected.size),
      hasMore = false,
      errorMessage = null,
    )
  }

  private suspend fun fetchGenrePage(
    language: BookLanguageFilter,
    genre: BookGenreFilter,
    startIndex: Int,
  ): BooksFetchResult {
    val specs = buildQuerySpec(language, genre)
    var collected = emptyList<GoogleBookItem>()
    var total = 0

    if (!isRateLimited()) {
      for (spec in specs) {
        if (isRateLimited()) break
        val page =
          executeVolumesQuery(
            query = spec.q,
            langRestrict = spec.langRestrict,
            startIndex = startIndex,
            maxResults = 40,
          )
        total = maxOf(total, page.totalItems)
        val additions =
          if (language == BookLanguageFilter.KK && spec.langRestrict == null) {
            prioritizeKazakhBooks(page.books)
          } else {
            page.books
          }
        collected = mergeUniqueBooks(collected, additions, withRank = false)
        if (collected.size >= 24) break
      }
    }

    if (collected.size < 12 && startIndex == 0) {
      val fallback = fetchFallbackBooks(language, genre, startIndex = 0)
      collected =
        if (language == BookLanguageFilter.KK) {
          mergeUniqueBooks(
            existing = LibraryCuratedCatalog.getBooks(language, genre) + collected,
            additions = fallback,
            withRank = false,
          )
        } else {
          mergeUniqueBooks(collected, fallback, withRank = false)
        }
    }

    return BooksFetchResult(
      books = collected,
      totalItems = maxOf(total, collected.size),
      hasMore = collected.size >= 20 && maxOf(total, collected.size) > startIndex + collected.size,
      errorMessage = null,
    )
  }

  private suspend fun fetchFallbackBooks(
    language: BookLanguageFilter,
    genre: BookGenreFilter,
    startIndex: Int,
  ): List<GoogleBookItem> = coroutineScope {
    val curated =
      if (enableCuratedFallback && startIndex == 0) {
        LibraryCuratedCatalog.getBooks(language, genre)
      } else {
        emptyList()
      }
    val queryTerm = openLibraryQueryFor(language, genre)
    val olDeferred =
      async {
        if (openLibraryBaseUrl.isNotBlank() && queryTerm.isNotBlank()) {
          fetchOpenLibrarySearch(
            query = queryTerm,
            languageFilter = language,
            limit = 25,
            offset = startIndex,
          )
        } else {
          emptyList()
        }
      }
    val gutDeferred =
      async {
        if (gutendexBaseUrl.isNotBlank() && language != BookLanguageFilter.KK && startIndex == 0) {
          fetchGutendexGenre(language, genre)
        } else {
          emptyList()
        }
      }
    mergeUniqueBooks(curated, olDeferred.await() + gutDeferred.await(), withRank = false)
  }

  private fun openLibraryQueryFor(
    language: BookLanguageFilter,
    genre: BookGenreFilter,
  ): String =
    when (language) {
      BookLanguageFilter.KK ->
        when (genre) {
          BookGenreFilter.TOP_100 -> "Kazakh literature Abai"
          BookGenreFilter.FICTION -> "Kazakh novel literature"
          BookGenreFilter.SCIENCE -> "physics mathematics Kazakhstan"
          BookGenreFilter.HISTORY -> "Kazakhstan history steppe"
          BookGenreFilter.COMPUTERS -> "programming algorithms Python"
          BookGenreFilter.PSYCHOLOGY -> "pedagogy psychology education"
          BookGenreFilter.JUVENILE -> "Kazakh fairy tales children"
          BookGenreFilter.BIOGRAPHY -> "Abai Kunanbayev biography"
          BookGenreFilter.BUSINESS -> "economics finance business"
          BookGenreFilter.FAVORITES,
          BookGenreFilter.OFFLINE_SAVED -> ""
        }
      BookLanguageFilter.RU ->
        when (genre) {
          BookGenreFilter.TOP_100 -> "русская классика роман"
          BookGenreFilter.FICTION -> "русский роман повесть"
          BookGenreFilter.SCIENCE -> "физика математика наука"
          BookGenreFilter.HISTORY -> "история мира"
          BookGenreFilter.COMPUTERS -> "программирование алгоритмы"
          BookGenreFilter.PSYCHOLOGY -> "психология педагогика"
          BookGenreFilter.JUVENILE -> "сказки детские книги"
          BookGenreFilter.BIOGRAPHY -> "биография мемуары"
          BookGenreFilter.BUSINESS -> "экономика бизнес"
          BookGenreFilter.FAVORITES,
          BookGenreFilter.OFFLINE_SAVED -> ""
        }
      BookLanguageFilter.EN ->
        when (genre) {
          BookGenreFilter.TOP_100 -> "classic literature world"
          BookGenreFilter.FICTION -> "subject:fiction"
          BookGenreFilter.SCIENCE -> "subject:science"
          BookGenreFilter.HISTORY -> "subject:history"
          BookGenreFilter.COMPUTERS -> "subject:programming algorithms"
          BookGenreFilter.PSYCHOLOGY -> "subject:psychology"
          BookGenreFilter.JUVENILE -> "subject:juvenile fiction"
          BookGenreFilter.BIOGRAPHY -> "subject:biography"
          BookGenreFilter.BUSINESS -> "subject:business economics"
          BookGenreFilter.FAVORITES,
          BookGenreFilter.OFFLINE_SAVED -> ""
        }
    }

  private fun fetchOpenLibrarySearch(
    query: String,
    languageFilter: BookLanguageFilter?,
    limit: Int = 25,
    offset: Int = 0,
  ): List<GoogleBookItem> {
    if (openLibraryBaseUrl.isBlank() || query.isBlank()) return emptyList()
    return try {
      val langParam =
        when (languageFilter) {
          BookLanguageFilter.KK -> "kaz"
          BookLanguageFilter.RU -> "rus"
          BookLanguageFilter.EN -> "eng"
          null -> null
        }
      val encodedQ = URLEncoder.encode(query, "UTF-8")
      val url =
        buildString {
          append("${openLibraryBaseUrl.trimEnd('/')}/search.json?q=$encodedQ")
          append("&limit=$limit&offset=$offset")
          append("&fields=key,title,author_name,first_publish_year,cover_i,ia,subject,number_of_pages_median,ratings_average,ratings_count,language")
          if (langParam != null && languageFilter != BookLanguageFilter.KK) {
            append("&language=$langParam")
          }
        }
      val req =
        Request.Builder()
          .url(url)
          .header("Accept", "application/json")
          .header("User-Agent", "KuikenMektepApp/1.0 (Android)")
          .get()
          .build()
      client.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) return emptyList()
        val body = resp.body?.string().orEmpty()
        parseOpenLibraryResponse(body)
      }
    } catch (_: Exception) {
      emptyList()
    }
  }

  internal fun parseOpenLibraryResponse(jsonText: String): List<GoogleBookItem> {
    if (jsonText.isBlank()) return emptyList()
    val root = runCatching { JsonMiniParser(jsonText).parseObject() }.getOrNull() ?: return emptyList()
    val docs = root["docs"] as? List<*> ?: return emptyList()
    val out = ArrayList<GoogleBookItem>(docs.size)
    for (entry in docs) {
      val doc = entry as? Map<*, *> ?: continue
      val key = (doc["key"] as? String)?.trim().orEmpty()
      val title = (doc["title"] as? String)?.trim().orEmpty()
      if (key.isBlank() || title.isBlank()) continue
      val authors =
        (doc["author_name"] as? List<*>)
          ?.mapNotNull { (it as? String)?.trim()?.takeIf { a -> a.isNotBlank() } }
          ?: emptyList()
      val year = (doc["first_publish_year"] as? Number)?.toInt()?.toString().orEmpty()
      val coverId = (doc["cover_i"] as? Number)?.toLong()
      val thumb = coverId?.let { "https://covers.openlibrary.org/b/id/$it-M.jpg" }
      val iaList =
        (doc["ia"] as? List<*>)?.mapNotNull { (it as? String)?.trim()?.takeIf { s -> s.isNotBlank() } }
          ?: emptyList()
      val iaId = iaList.firstOrNull()
      val subjects =
        (doc["subject"] as? List<*>)
          ?.mapNotNull { (it as? String)?.trim()?.takeIf { s -> s.isNotBlank() } }
          ?.take(3)
          ?: emptyList()
      val pageCount = (doc["number_of_pages_median"] as? Number)?.toInt() ?: 0
      val avgRating = (doc["ratings_average"] as? Number)?.toDouble()
      val ratingsCount = (doc["ratings_count"] as? Number)?.toInt() ?: 0
      val langs =
        (doc["language"] as? List<*>)?.mapNotNull { (it as? String)?.trim() } ?: emptyList()

      val workUrl = "https://openlibrary.org$key"
      val embedReaderUrl = iaId?.let { "https://archive.org/embed/$it" } ?: workUrl
      // Use /download/<ia>/<ia>_djvu.txt instead of /stream/ because /stream/ returns an HTML webpage with JS!
      val rawTextUrl = iaId?.let { "https://archive.org/download/$it/${it}_djvu.txt" }
      val safeId = "ol_${key.removePrefix("/works/").replace("/", "_")}"

      out.add(
        GoogleBookItem(
          id = safeId,
          title = title,
          authors = authors,
          description =
            if (subjects.isNotEmpty()) subjects.joinToString(" • ") else "Open Library — $title",
          thumbnailUrl = thumb,
          previewLink = embedReaderUrl,
          infoLink = workUrl,
          publishedDate = year,
          pageCount = pageCount,
          categories = subjects,
          averageRating = avgRating,
          ratingsCount = ratingsCount,
          language = langs.firstOrNull().orEmpty(),
          webReaderUrl = embedReaderUrl,
          fullTextUrl = rawTextUrl,
          sourceLabel = if (iaId != null) "Archive.org" else "Open Library",
        )
      )
    }
    return out
  }

  private fun fetchGutendexGenre(
    language: BookLanguageFilter,
    genre: BookGenreFilter,
  ): List<GoogleBookItem> {
    if (gutendexBaseUrl.isBlank()) return emptyList()
    val topic =
      when (genre) {
        BookGenreFilter.TOP_100 -> ""
        BookGenreFilter.FICTION -> "fiction"
        BookGenreFilter.SCIENCE -> "science"
        BookGenreFilter.HISTORY -> "history"
        BookGenreFilter.COMPUTERS -> "mathematics"
        BookGenreFilter.PSYCHOLOGY -> "psychology"
        BookGenreFilter.JUVENILE -> "children"
        BookGenreFilter.BIOGRAPHY -> "biography"
        BookGenreFilter.BUSINESS -> "economics"
        BookGenreFilter.FAVORITES,
        BookGenreFilter.OFFLINE_SAVED -> ""
      }
    return try {
      val langCode = if (language == BookLanguageFilter.RU) "ru" else "en"
      val url =
        buildString {
          append("${gutendexBaseUrl.trimEnd('/')}/books?languages=$langCode")
          if (topic.isNotBlank()) {
            append("&topic=${URLEncoder.encode(topic, "UTF-8")}")
          }
        }
      executeGutendexUrl(url)
    } catch (_: Exception) {
      emptyList()
    }
  }

  private fun fetchGutendexSearch(
    query: String,
    languageFilter: BookLanguageFilter?,
  ): List<GoogleBookItem> {
    if (gutendexBaseUrl.isBlank() || query.isBlank()) return emptyList()
    val langCode =
      when (languageFilter) {
        BookLanguageFilter.RU -> "ru"
        BookLanguageFilter.EN -> "en"
        BookLanguageFilter.KK -> return emptyList()
        null -> "ru,en"
      }
    val url =
      "${gutendexBaseUrl.trimEnd('/')}/books?languages=$langCode&search=${URLEncoder.encode(query, "UTF-8")}"
    return executeGutendexUrl(url)
  }

  private fun executeGutendexUrl(url: String): List<GoogleBookItem> =
    try {
      val req =
        Request.Builder()
          .url(url)
          .header("Accept", "application/json")
          .header("User-Agent", "KuikenMektepApp/1.0 (Android)")
          .get()
          .build()
      client.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) return emptyList()
        val body = resp.body?.string().orEmpty()
        parseGutendexResponse(body)
      }
    } catch (_: Exception) {
      emptyList()
    }

  internal fun parseGutendexResponse(jsonText: String): List<GoogleBookItem> {
    if (jsonText.isBlank()) return emptyList()
    val root = runCatching { JsonMiniParser(jsonText).parseObject() }.getOrNull() ?: return emptyList()
    val results = root["results"] as? List<*> ?: return emptyList()
    val out = ArrayList<GoogleBookItem>(results.size)
    for (entry in results) {
      val item = entry as? Map<*, *> ?: continue
      val idNum = (item["id"] as? Number)?.toInt() ?: continue
      val title = (item["title"] as? String)?.trim().orEmpty()
      if (title.isBlank()) continue
      val authors =
        (item["authors"] as? List<*>)
          ?.mapNotNull { authorObj ->
            ((authorObj as? Map<*, *>)?.get("name") as? String)?.trim()
          }
          ?: emptyList()
      val subjects =
        (item["subjects"] as? List<*>)
          ?.mapNotNull { (it as? String)?.trim() }
          ?.take(3)
          ?: emptyList()
      val formats = item["formats"] as? Map<*, *>
      val cover = normalizeHttpsLink(formats?.get("image/jpeg") as? String)
      val htmlUrl =
        normalizeHttpsLink(
          (formats?.get("text/html") as? String)
            ?: (formats?.get("text/html; charset=utf-8") as? String)
        ) ?: "https://www.gutenberg.org/ebooks/$idNum"
      val plainUrl =
        normalizeHttpsLink(
          (formats?.get("text/plain; charset=utf-8") as? String)
            ?: (formats?.get("text/plain; charset=us-ascii") as? String)
            ?: (formats?.get("text/plain") as? String)
        ) ?: "https://www.gutenberg.org/cache/epub/$idNum/pg$idNum.txt"
      val langs =
        (item["languages"] as? List<*>)?.mapNotNull { (it as? String)?.trim() } ?: emptyList()

      out.add(
        GoogleBookItem(
          id = "gut_$idNum",
          title = title,
          authors = authors,
          description = subjects.joinToString(" • ").ifBlank { "Full text available" },
          thumbnailUrl = cover,
          previewLink = htmlUrl,
          infoLink = "https://www.gutenberg.org/ebooks/$idNum",
          publishedDate = "",
          pageCount = 0,
          categories = subjects,
          averageRating = 4.7,
          ratingsCount = (item["download_count"] as? Number)?.toInt() ?: 0,
          language = langs.firstOrNull().orEmpty(),
          webReaderUrl = htmlUrl,
          fullTextUrl = plainUrl,
          sourceLabel = "Project Gutenberg",
        )
      )
    }
    return out
  }

  private fun findGutendexPlainText(title: String, language: String): String? {
    if (gutendexBaseUrl.isBlank() || title.isBlank() || language.equals("kk", ignoreCase = true)) {
      return null
    }
    val matches =
      fetchGutendexSearch(
        query = title.substringBefore(":").take(40),
        languageFilter = if (language.equals("ru", true)) BookLanguageFilter.RU else BookLanguageFilter.EN,
      )
    val plainUrl = matches.firstOrNull { !it.fullTextUrl.isNullOrBlank() }?.fullTextUrl ?: return null
    return downloadPlainText(plainUrl)
  }

  private fun downloadPlainText(url: String): String? =
    try {
      val req =
        Request.Builder()
          .url(url)
          .header("User-Agent", "KuikenMektepApp/1.0 (Android)")
          .get()
          .build()
      client.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) return null
        val contentType = resp.header("Content-Type").orEmpty().lowercase()
        val raw = resp.body?.string().orEmpty()
        if (raw.isBlank()) return null
        if (contentType.contains("application/json") || contentType.contains("application/pdf")) {
          return null
        }
        val cleaned = sanitizeBookReadableText(raw)
        if (cleaned.length < 150) return null
        if (cleaned.length > MAX_READABLE_TEXT_CHARS) {
          cleaned.substring(0, MAX_READABLE_TEXT_CHARS)
        } else {
          cleaned
        }
      }
    } catch (_: Exception) {
      null
    }

  private fun fetchWikisourceWithSubpages(title: String, language: String): String? {
    val cleanTitle = title.trim()
    if (cleanTitle.isBlank()) return null
    val wikiLang =
      when {
        language.equals("kk", ignoreCase = true) || KAZAKH_CHAR_REGEX.containsMatchIn(cleanTitle) -> "kk"
        language.equals("ru", ignoreCase = true) -> "ru"
        else -> "en"
      }
    val mainExtract = fetchSingleWikiExtract("https://$wikiLang.wikisource.org/w/api.php", cleanTitle)
    // If Wikisource page is long enough already, return it cleanly
    if (mainExtract != null && mainExtract.length >= 1200) {
      return mainExtract
    }

    // Check if Wikisource hosts chapter subpages (e.g. "Қара сөздер/1", "Қара сөздер/2"...)
    return try {
      val prefix = URLEncoder.encode("$cleanTitle/", "UTF-8")
      val listUrl =
        "https://$wikiLang.wikisource.org/w/api.php?action=query&list=allpages&apprefix=$prefix&aplimit=8&format=json"
      val listReq =
        Request.Builder()
          .url(listUrl)
          .header("User-Agent", "KuikenMektepApp/1.0 (Android)")
          .get()
          .build()
      val subTitles =
        client.newCall(listReq).execute().use { resp ->
          if (!resp.isSuccessful) emptyList()
          else {
            val root = runCatching { JsonMiniParser(resp.body?.string().orEmpty()).parseObject() }.getOrNull()
            val q = root?.get("query") as? Map<*, *>
            val allPages = q?.get("allpages") as? List<*> ?: emptyList<Any>()
            allPages.mapNotNull { ((it as? Map<*, *>)?.get("title") as? String)?.trim() }
          }
        }
      if (subTitles.isEmpty()) return mainExtract
      val combined =
        buildString {
          if (!mainExtract.isNullOrBlank()) {
            append(mainExtract)
          }
          for (subTitle in subTitles) {
            val subText = fetchSingleWikiExtract("https://$wikiLang.wikisource.org/w/api.php", subTitle)
            if (!subText.isNullOrBlank()) {
              if (isNotEmpty()) append("\n\n")
              append(subTitle.substringAfterLast('/'))
              append("\n")
              append(subText)
            }
          }
        }.trim()
      combined.takeIf { it.length >= 150 }
    } catch (_: Exception) {
      mainExtract
    }
  }

  private fun fetchWikipediaFullExtract(title: String, language: String): String? {
    val cleanTitle = title.trim()
    if (cleanTitle.isBlank()) return null
    val wikiLang =
      when {
        language.equals("kk", ignoreCase = true) || KAZAKH_CHAR_REGEX.containsMatchIn(cleanTitle) -> "kk"
        language.equals("ru", ignoreCase = true) -> "ru"
        else -> "en"
      }
    return fetchSingleWikiExtract("https://$wikiLang.wikipedia.org/w/api.php", cleanTitle)
  }

  private fun fetchSingleWikiExtract(apiBaseUrl: String, title: String): String? =
    try {
      val encoded = URLEncoder.encode(title, "UTF-8")
      val url = "$apiBaseUrl?action=query&prop=extracts&explaintext=1&redirects=1&format=json&titles=$encoded"
      val req =
        Request.Builder()
          .url(url)
          .header("User-Agent", "KuikenMektepApp/1.0 (Android)")
          .get()
          .build()
      client.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) return null
        val json = resp.body?.string().orEmpty()
        val root = runCatching { JsonMiniParser(json).parseObject() }.getOrNull() ?: return null
        val query = root["query"] as? Map<*, *> ?: return null
        val pages = query["pages"] as? Map<*, *> ?: return null
        for ((key, value) in pages) {
          if (key == "-1") continue
          val pageMap = value as? Map<*, *> ?: continue
          val extract = sanitizeBookReadableText((pageMap["extract"] as? String).orEmpty())
          if (extract.length >= 150) {
            return if (extract.length > MAX_READABLE_TEXT_CHARS) {
              extract.substring(0, MAX_READABLE_TEXT_CHARS)
            } else {
              extract
            }
          }
        }
        null
      }
    } catch (_: Exception) {
      null
    }

  private fun fetchGoogleVolumeDescriptionIfNeeded(book: GoogleBookItem): String? {
    if (isRateLimited()) return null
    if (book.id.startsWith("ol_") || book.id.startsWith("gut_") ||
      book.id.startsWith("kk_") || book.id.startsWith("en_") || book.id.startsWith("ru_")
    ) {
      return null
    }
    return try {
      val req =
        Request.Builder()
          .url("${baseUrl.trimEnd('/')}/volumes/${URLEncoder.encode(book.id, "UTF-8")}")
          .header("Accept", "application/json")
          .get()
          .build()
      client.newCall(req).execute().use { resp ->
        if (resp.code == 429) {
          markRateLimited()
          return null
        }
        if (!resp.isSuccessful) return null
        val root = runCatching { JsonMiniParser(resp.body?.string().orEmpty()).parseObject() }.getOrNull()
          ?: return null
        val volInfo = root["volumeInfo"] as? Map<*, *> ?: return null
        val desc = sanitizeBookReadableText((volInfo["description"] as? String).orEmpty())
        desc.takeIf { it.length > book.description.length }
      }
    } catch (_: Exception) {
      null
    }
  }

  private fun isRateLimited(): Boolean = System.currentTimeMillis() < rateLimitedUntilMs.get()

  private fun markRateLimited() {
    rateLimitedUntilMs.set(System.currentTimeMillis() + RATE_LIMIT_COOLDOWN_MS)
  }

  private data class QuerySpec(val q: String, val langRestrict: String?)

  private fun buildQuerySpec(
    language: BookLanguageFilter,
    genre: BookGenreFilter,
  ): List<QuerySpec> =
    when (language) {
      BookLanguageFilter.EN ->
        when (genre) {
          BookGenreFilter.TOP_100 ->
            listOf(
              QuerySpec("subject:fiction", "en"),
              QuerySpec("subject:science OR subject:history", "en"),
            )
          BookGenreFilter.FICTION -> listOf(QuerySpec("subject:fiction", "en"))
          BookGenreFilter.SCIENCE -> listOf(QuerySpec("subject:science", "en"))
          BookGenreFilter.HISTORY -> listOf(QuerySpec("subject:history", "en"))
          BookGenreFilter.COMPUTERS -> listOf(QuerySpec("subject:computers", "en"))
          BookGenreFilter.PSYCHOLOGY -> listOf(QuerySpec("subject:psychology", "en"))
          BookGenreFilter.JUVENILE -> listOf(QuerySpec("subject:juvenile+fiction", "en"))
          BookGenreFilter.BIOGRAPHY -> listOf(QuerySpec("subject:biography", "en"))
          BookGenreFilter.BUSINESS -> listOf(QuerySpec("subject:business+economics", "en"))
          BookGenreFilter.FAVORITES,
          BookGenreFilter.OFFLINE_SAVED -> emptyList()
        }
      BookLanguageFilter.RU ->
        when (genre) {
          BookGenreFilter.TOP_100 ->
            listOf(
              QuerySpec("литература OR роман OR история", "ru"),
              QuerySpec("subject:fiction", "ru"),
            )
          BookGenreFilter.FICTION ->
            listOf(QuerySpec("художественная литература роман", "ru"), QuerySpec("subject:fiction", "ru"))
          BookGenreFilter.SCIENCE ->
            listOf(QuerySpec("наука физика математика", "ru"), QuerySpec("subject:science", "ru"))
          BookGenreFilter.HISTORY ->
            listOf(QuerySpec("история цивилизация", "ru"), QuerySpec("subject:history", "ru"))
          BookGenreFilter.COMPUTERS ->
            listOf(QuerySpec("программирование алгоритмы", "ru"), QuerySpec("subject:computers", "ru"))
          BookGenreFilter.PSYCHOLOGY ->
            listOf(QuerySpec("психология саморазвитие", "ru"), QuerySpec("subject:psychology", "ru"))
          BookGenreFilter.JUVENILE ->
            listOf(QuerySpec("детская литература сказки", "ru"), QuerySpec("subject:juvenile", "ru"))
          BookGenreFilter.BIOGRAPHY ->
            listOf(QuerySpec("биография мемуары", "ru"), QuerySpec("subject:biography", "ru"))
          BookGenreFilter.BUSINESS ->
            listOf(QuerySpec("бизнес экономика финансы", "ru"), QuerySpec("subject:business", "ru"))
          BookGenreFilter.FAVORITES,
          BookGenreFilter.OFFLINE_SAVED -> emptyList()
        }
      BookLanguageFilter.KK ->
        when (genre) {
          BookGenreFilter.TOP_100 ->
            listOf(
              QuerySpec("қазақ әдебиеті", null),
              QuerySpec("қазақ OR абай OR әдебиет OR тарих", "kk"),
              QuerySpec("Абай жолы", null),
            )
          BookGenreFilter.FICTION ->
            listOf(QuerySpec("қазақ әдебиеті роман өлең", null), QuerySpec("әдебиет роман поэзия", "kk"))
          BookGenreFilter.SCIENCE ->
            listOf(QuerySpec("математика физика химия қазақша", null), QuerySpec("ғылым математика физика", "kk"))
          BookGenreFilter.HISTORY ->
            listOf(QuerySpec("Қазақстан тарихы шежіре", null), QuerySpec("тарих Қазақстан", "kk"))
          BookGenreFilter.COMPUTERS ->
            listOf(QuerySpec("информатика алгоритм қазақша", null), QuerySpec("информатика бағдарламалау", "kk"))
          BookGenreFilter.PSYCHOLOGY ->
            listOf(QuerySpec("психология тәрбие қазақша", null), QuerySpec("психология педагогика", "kk"))
          BookGenreFilter.JUVENILE ->
            listOf(QuerySpec("балалар ертегілері қазақша", null), QuerySpec("балалар ертегі", "kk"))
          BookGenreFilter.BIOGRAPHY ->
            listOf(QuerySpec("Абай Құнанбаев өмірбаяны", null), QuerySpec("өмірбаян тұлғалар", "kk"))
          BookGenreFilter.BUSINESS ->
            listOf(QuerySpec("экономика кәсіпкерлік қазақша", null), QuerySpec("экономика бизнес қаржы", "kk"))
          BookGenreFilter.FAVORITES,
          BookGenreFilter.OFFLINE_SAVED -> emptyList()
        }
    }

  private fun executeVolumesQuery(
    query: String,
    langRestrict: String?,
    startIndex: Int,
    maxResults: Int,
  ): BooksFetchResult {
    val cleanBase = baseUrl.trimEnd('/')
    val encodedQ = URLEncoder.encode(query, "UTF-8")
    val url =
      buildString {
        append("$cleanBase/volumes?q=$encodedQ")
        append("&printType=books")
        append("&orderBy=relevance")
        append("&startIndex=${startIndex.coerceAtLeast(0)}")
        append("&maxResults=${maxResults.coerceIn(1, 40)}")
        if (!langRestrict.isNullOrBlank()) {
          append("&langRestrict=${URLEncoder.encode(langRestrict, "UTF-8")}")
        }
      }

    return try {
      val request =
        Request.Builder()
          .url(url)
          .header("Accept", "application/json")
          .header("User-Agent", "KuikenMektepApp/1.0 (Android)")
          .get()
          .build()

      client.newCall(request).execute().use { response ->
        val body = response.body?.string().orEmpty()
        if (response.code == 429) {
          markRateLimited()
          return BooksFetchResult(
            books = emptyList(),
            totalItems = 0,
            hasMore = false,
            errorMessage = "HTTP 429",
          )
        }
        if (!response.isSuccessful) {
          return BooksFetchResult(
            books = emptyList(),
            totalItems = 0,
            hasMore = false,
            errorMessage = "HTTP ${response.code}",
          )
        }
        val parsed = parseVolumesResponse(body)
        BooksFetchResult(
          books = parsed.books,
          totalItems = parsed.totalItems,
          hasMore = parsed.books.size >= maxResults && parsed.totalItems > startIndex + parsed.books.size,
        )
      }
    } catch (e: Exception) {
      BooksFetchResult(
        books = emptyList(),
        totalItems = 0,
        hasMore = false,
        errorMessage = e.message ?: e.javaClass.simpleName,
      )
    }
  }

  internal data class ParsedVolumesResponse(
    val books: List<GoogleBookItem>,
    val totalItems: Int,
  )

  internal fun parseVolumesResponse(jsonText: String): ParsedVolumesResponse {
    if (jsonText.isBlank()) return ParsedVolumesResponse(emptyList(), 0)
    val root = runCatching { JsonMiniParser(jsonText).parseObject() }.getOrNull()
      ?: return ParsedVolumesResponse(emptyList(), 0)

    val totalItems = (root["totalItems"] as? Number)?.toInt() ?: 0
    val rawItems = root["items"] as? List<*> ?: return ParsedVolumesResponse(emptyList(), totalItems)

    val books = ArrayList<GoogleBookItem>(rawItems.size)
    for (entry in rawItems) {
      val obj = entry as? Map<*, *> ?: continue
      val id = (obj["id"] as? String)?.trim().orEmpty()
      val volumeInfo = obj["volumeInfo"] as? Map<*, *> ?: continue
      val title = (volumeInfo["title"] as? String)?.trim().orEmpty()
      if (id.isBlank() || title.isBlank()) continue

      val subtitle = (volumeInfo["subtitle"] as? String)?.trim().orEmpty()
      val fullTitle =
        if (subtitle.isNotBlank() && !title.contains(subtitle, ignoreCase = true)) {
          "$title: $subtitle"
        } else {
          title
        }

      val authors =
        (volumeInfo["authors"] as? List<*>)
          ?.mapNotNull { (it as? String)?.trim()?.takeIf { a -> a.isNotBlank() } }
          ?: emptyList()

      val rawDesc = (volumeInfo["description"] as? String)?.trim().orEmpty()
      val cleanDesc = sanitizeBookReadableText(rawDesc)

      val imageLinks = volumeInfo["imageLinks"] as? Map<*, *>
      val rawThumb =
        (imageLinks?.get("thumbnail") as? String)
          ?: (imageLinks?.get("smallThumbnail") as? String)
      val thumbnailUrl = normalizeGoogleBookThumbnail(rawThumb)

      val previewLink = normalizeHttpsLink(volumeInfo["previewLink"] as? String)
      val infoLink = normalizeHttpsLink(volumeInfo["infoLink"] as? String)
      val accessInfo = obj["accessInfo"] as? Map<*, *>
      val accessWebReader = normalizeHttpsLink(accessInfo?.get("webReaderLink") as? String)
      val epubInfo = accessInfo?.get("epub") as? Map<*, *>
      val pdfInfo = accessInfo?.get("pdf") as? Map<*, *>
      val epubDownload = normalizeHttpsLink(epubInfo?.get("downloadLink") as? String)
      val pdfDownload = normalizeHttpsLink(pdfInfo?.get("downloadLink") as? String)
      val embedReaderUrl =
        accessWebReader
          ?: previewLink
          ?: "https://books.google.com/books?id=${URLEncoder.encode(id, "UTF-8")}&printsec=frontcover&output=embed"

      val publishedDate = (volumeInfo["publishedDate"] as? String)?.trim().orEmpty()
      val pageCount = (volumeInfo["pageCount"] as? Number)?.toInt() ?: 0
      val categories =
        (volumeInfo["categories"] as? List<*>)
          ?.mapNotNull { (it as? String)?.trim()?.takeIf { c -> c.isNotBlank() } }
          ?: emptyList()
      val averageRating = (volumeInfo["averageRating"] as? Number)?.toDouble()
      val ratingsCount = (volumeInfo["ratingsCount"] as? Number)?.toInt() ?: 0
      val language = (volumeInfo["language"] as? String)?.trim().orEmpty()

      books.add(
        GoogleBookItem(
          id = id,
          title = fullTitle,
          authors = authors,
          description = cleanDesc,
          thumbnailUrl = thumbnailUrl,
          previewLink = previewLink,
          infoLink = infoLink,
          publishedDate = publishedDate,
          pageCount = pageCount,
          categories = categories,
          averageRating = averageRating,
          ratingsCount = ratingsCount,
          language = language,
          webReaderUrl = embedReaderUrl,
          fullTextUrl = epubDownload ?: pdfDownload,
          sourceLabel = "Google Books",
        )
      )
    }

    return ParsedVolumesResponse(books = books, totalItems = totalItems)
  }

  internal fun prioritizeByPreferredLanguages(items: List<GoogleBookItem>): List<GoogleBookItem> {
    if (items.isEmpty()) return emptyList()
    val kk = ArrayList<GoogleBookItem>()
    val ru = ArrayList<GoogleBookItem>()
    val enAndOther = ArrayList<GoogleBookItem>()
    for (item in items) {
      val isKk =
        item.language.equals("kk", true) ||
          item.language.equals("kaz", true) ||
          KAZAKH_CHAR_REGEX.containsMatchIn(item.title) ||
          KAZAKH_CHAR_REGEX.containsMatchIn(item.description)
      val isRu =
        !isKk &&
          (item.language.equals("ru", true) ||
            item.language.equals("rus", true) ||
            CYRILLIC_CHAR_REGEX.containsMatchIn(item.title))
      when {
        isKk -> kk.add(item)
        isRu -> ru.add(item)
        else -> enAndOther.add(item)
      }
    }
    return kk + ru + enAndOther
  }

  private fun prioritizeKazakhBooks(items: List<GoogleBookItem>): List<GoogleBookItem> {
    if (items.isEmpty()) return emptyList()
    val kkMatches =
      items.filter { book ->
        book.language.equals("kk", ignoreCase = true) ||
          KAZAKH_CHAR_REGEX.containsMatchIn(book.title) ||
          KAZAKH_CHAR_REGEX.containsMatchIn(book.description) ||
          book.authors.any { KAZAKH_CHAR_REGEX.containsMatchIn(it) }
      }
    val others = items.filterNot { candidate -> kkMatches.any { it.id == candidate.id } }
    return kkMatches + others
  }

  private fun mergeUniqueBooks(
    existing: List<GoogleBookItem>,
    additions: List<GoogleBookItem>,
    withRank: Boolean,
  ): List<GoogleBookItem> {
    val map = LinkedHashMap<String, GoogleBookItem>(existing.size + additions.size)
    for (item in existing) {
      map[item.id] = item
    }
    for (item in additions) {
      if (!map.containsKey(item.id)) {
        map[item.id] = item
      }
    }
    val list = map.values.toList()
    return if (withRank) {
      list.mapIndexed { idx, book -> book.copy(rankNumber = idx + 1) }
    } else {
      list.mapIndexed { _, book -> if (book.rankNumber != null) book.copy(rankNumber = null) else book }
    }
  }

  companion object {
    const val GOOGLE_BOOKS_API_BASE = "https://www.googleapis.com/books/v1"
    const val OPEN_LIBRARY_API_BASE = "https://openlibrary.org"
    const val GUTENDEX_API_BASE = "https://gutendex.com"
    private const val RATE_LIMIT_COOLDOWN_MS = 180_000L
    private const val MAX_READABLE_TEXT_CHARS = 1_800_000
    private val KAZAKH_CHAR_REGEX = Regex("[әғқңөұүһіӘҒҚҢӨҰҮҺІ]")
    private val CYRILLIC_CHAR_REGEX = Regex("[а-яА-ЯёЁ]")

    fun createDefaultClient(): OkHttpClient =
      OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .followRedirects(true)
        .build()

    internal fun normalizeGoogleBookThumbnail(rawUrl: String?): String? {
      if (rawUrl.isNullOrBlank()) return null
      var cleaned = rawUrl.trim().replace("&amp;", "&").replace("&edge=curl", "")
      if (cleaned.startsWith("http://", ignoreCase = true)) {
        cleaned = "https://" + cleaned.substring(7)
      }
      return cleaned
    }

    internal fun normalizeHttpsLink(rawUrl: String?): String? {
      if (rawUrl.isNullOrBlank()) return null
      val trimmed = rawUrl.trim()
      return if (trimmed.startsWith("http://", ignoreCase = true)) {
        "https://" + trimmed.substring(7)
      } else {
        trimmed
      }
    }

    /**
     * Strips raw HTML, XML, JS/CSS code blocks, HTML entities, and Project Gutenberg legal
     * header/footer boilerplate so readers only see clean book prose.
     */
    internal fun sanitizeBookReadableText(rawText: String): String {
      if (rawText.isBlank()) return ""
      var text =
        rawText
          .removePrefix("\uFEFF")
          .replace("\r\n", "\n")
          .replace(Regex("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F]"), "")

      val lowerPrefix = text.trimStart().take(400).lowercase()
      val looksLikeHtmlDocument =
        lowerPrefix.startsWith("<!doctype") ||
          lowerPrefix.startsWith("<html") ||
          lowerPrefix.startsWith("<?xml") ||
          lowerPrefix.contains("<head>") ||
          lowerPrefix.contains("<script")

      if (looksLikeHtmlDocument) {
        text =
          text
            .replace(Regex("(?is)<script[^>]*>.*?</script>"), " ")
            .replace(Regex("(?is)<style[^>]*>.*?</style>"), " ")
            .replace(Regex("(?is)<head[^>]*>.*?</head>"), " ")
            .replace(Regex("(?is)<nav[^>]*>.*?</nav>"), " ")
      }

      // Convert structural HTML tags into readable spacing and drop all remaining markup tags
      text =
        text
          .replace(Regex("(?is)<br\\s*/?>"), "\n")
          .replace(Regex("(?is)</(p|div|section|article|blockquote|li|h[1-6]|tr)>"), "\n\n")
          .replace(Regex("(?is)<[^>]+>"), " ")

      // Decode common named & numeric HTML entities
      text =
        text
          .replace("&nbsp;", " ")
          .replace("&amp;", "&")
          .replace("&lt;", "<")
          .replace("&gt;", ">")
          .replace("&quot;", "\"")
          .replace("&#39;", "'")
          .replace("&apos;", "'")
          .replace("&rsquo;", "’")
          .replace("&lsquo;", "‘")
          .replace("&rdquo;", "”")
          .replace("&ldquo;", "“")
          .replace("&mdash;", "—")
          .replace("&ndash;", "–")
          .replace("&hellip;", "…")
      text =
        Regex("&#(\\d+);").replace(text) { m ->
          val code = m.groupValues[1].toIntOrNull()
          if (code != null && code in 32..0x10FFFF) code.toChar().toString() else ""
        }
      text =
        Regex("&#x([0-9a-fA-F]+);").replace(text) { m ->
          val code = m.groupValues[1].toIntOrNull(16)
          if (code != null && code in 32..0x10FFFF) code.toChar().toString() else ""
        }

      // Strip Project Gutenberg license preamble & footer boilerplate so chapter prose begins immediately
      val startMarker =
        Regex("\\*\\*\\*\\s*START OF (?:THIS|THE) PROJECT GUTENBERG EBOOK[^*]*\\*\\*\\*", RegexOption.IGNORE_CASE)
          .find(text)
      if (startMarker != null && startMarker.range.last + 1 < text.length) {
        text = text.substring(startMarker.range.last + 1)
      }
      val endMarker =
        Regex("\\*\\*\\*\\s*END OF (?:THIS|THE) PROJECT GUTENBERG EBOOK[^*]*\\*\\*\\*", RegexOption.IGNORE_CASE)
          .find(text)
      if (endMarker != null && endMarker.range.first > 0) {
        text = text.substring(0, endMarker.range.first)
      }

      // Reject raw JS/CSS webpage shell leftovers if an endpoint returned code instead of prose
      val firstWindow = text.trimStart().take(1200)
      if (firstWindow.contains("function(") && firstWindow.contains("document.") ||
        firstWindow.contains("window.__") ||
        firstWindow.contains("archive.org") && firstWindow.contains("Wayback")
      ) {
        return ""
      }

      return text
        .replace(Regex("[ \\t]+\n"), "\n")
        .replace(Regex("[ \\t]{2,}"), " ")
        .replace(Regex("\n{3,}"), "\n\n")
        .trim()
    }
  }
}
