package com.example.data

import com.example.model.BookBookmarkRecord
import com.example.model.FinishedBookRecord
import com.example.model.GoogleBookItem
import com.example.model.OfflineBookRecord
import com.example.model.UserBookLibraryData
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

class OfflineBookRepository(
  private val storageDir: File,
) {
  private val indexFile = File(storageDir, "offline_books_index.json")
  private val progressFile = File(storageDir, "reading_progress.json")

  private val _savedBooksFlow = MutableStateFlow<List<OfflineBookRecord>>(emptyList())
  val savedBooks: StateFlow<List<OfflineBookRecord>> = _savedBooksFlow.asStateFlow()

  private val _progressFlow = MutableStateFlow<Map<String, Int>>(emptyMap())
  val readingProgress: StateFlow<Map<String, Int>> = _progressFlow.asStateFlow()

  private val _activeUserIdFlow = MutableStateFlow("")
  private val _userLibraryDataFlow = MutableStateFlow(UserBookLibraryData())
  val userLibraryData: StateFlow<UserBookLibraryData> = _userLibraryDataFlow.asStateFlow()

  init {
    refreshIndexSync()
  }

  private fun ensureDir() {
    if (!storageDir.exists()) {
      storageDir.mkdirs()
    }
  }

  private fun safeFileName(bookId: String): String {
    val sanitized = bookId.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(80)
    return "book_${sanitized.ifBlank { "item" }}.txt"
  }

  private fun userLibraryFile(userId: String): File {
    val sanitized = userId.trim().replace(Regex("[^a-zA-Z0-9._-]"), "_").take(64)
    return File(storageDir, "user_${sanitized.ifBlank { "anon" }}_library.json")
  }

  @Synchronized
  fun refreshIndexSync() {
    ensureDir()
    _savedBooksFlow.value = readIndexFromDisk()
    _progressFlow.value = readProgressFromDisk()
    val uid = _activeUserIdFlow.value
    if (uid.isNotBlank()) {
      _userLibraryDataFlow.value = readUserLibraryFromDisk(uid)
    }
  }

  @Synchronized
  fun loadUserLibrarySync(userId: String) {
    ensureDir()
    val cleanUid = userId.trim()
    _activeUserIdFlow.value = cleanUid
    _userLibraryDataFlow.value =
      if (cleanUid.isBlank()) UserBookLibraryData()
      else readUserLibraryFromDisk(cleanUid)
  }

  suspend fun toggleFavorite(userId: String, book: GoogleBookItem): Boolean =
    withContext(Dispatchers.IO) {
      val cleanUid = userId.trim()
      if (cleanUid.isBlank()) return@withContext false
      ensureDir()
      var added = false
      val nextData =
        synchronized(this@OfflineBookRepository) {
          val cur = readUserLibraryFromDisk(cleanUid)
          val exists = cur.favorites.any { it.id == book.id }
          val nextFavs =
            if (exists) {
              added = false
              cur.favorites.filterNot { it.id == book.id }
            } else {
              added = true
              listOf(book) + cur.favorites.filterNot { it.id == book.id }
            }
          val updated = cur.copy(favorites = nextFavs)
          writeUserLibraryToDisk(cleanUid, updated)
          updated
        }
      if (_activeUserIdFlow.value == cleanUid) {
        _userLibraryDataFlow.value = nextData
      }
      added
    }

  suspend fun markBookFinished(userId: String, book: GoogleBookItem) =
    withContext(Dispatchers.IO) {
      val cleanUid = userId.trim()
      if (cleanUid.isBlank()) return@withContext
      ensureDir()
      val record = FinishedBookRecord(book = book, finishedAtMillis = System.currentTimeMillis())
      val nextData =
        synchronized(this@OfflineBookRepository) {
          val cur = readUserLibraryFromDisk(cleanUid)
          val nextFinished =
            listOf(record) + cur.finishedBooks.filterNot { it.book.id == book.id }
          val updated = cur.copy(finishedBooks = nextFinished)
          writeUserLibraryToDisk(cleanUid, updated)
          updated
        }
      if (_activeUserIdFlow.value == cleanUid) {
        _userLibraryDataFlow.value = nextData
      }
    }

  suspend fun saveBookmark(
    userId: String,
    book: GoogleBookItem,
    pageIndex: Int,
    totalPages: Int,
  ) =
    withContext(Dispatchers.IO) {
      val cleanUid = userId.trim()
      if (cleanUid.isBlank()) return@withContext
      ensureDir()
      val cleanPage = pageIndex.coerceAtLeast(0)
      val cleanTotal = totalPages.coerceAtLeast(1)
      val record =
        BookBookmarkRecord(
          book = book,
          pageIndex = cleanPage,
          totalPages = cleanTotal,
          updatedAtMillis = System.currentTimeMillis(),
        )
      val nextData =
        synchronized(this@OfflineBookRepository) {
          val cur = readUserLibraryFromDisk(cleanUid)
          val nextBookmarks = cur.bookmarks.toMutableMap()
          nextBookmarks[book.id] = record
          val updated = cur.copy(bookmarks = nextBookmarks)
          writeUserLibraryToDisk(cleanUid, updated)

          val prog = readProgressFromDisk().toMutableMap()
          prog[book.id] = cleanPage
          writeProgressToDisk(prog)
          _progressFlow.value = prog
          updated
        }
      if (_activeUserIdFlow.value == cleanUid) {
        _userLibraryDataFlow.value = nextData
      }
    }

  suspend fun removeBookmark(userId: String, bookId: String) =
    withContext(Dispatchers.IO) {
      val cleanUid = userId.trim()
      if (cleanUid.isBlank()) return@withContext
      ensureDir()
      val nextData =
        synchronized(this@OfflineBookRepository) {
          val cur = readUserLibraryFromDisk(cleanUid)
          val nextBookmarks = cur.bookmarks.toMutableMap().apply { remove(bookId) }
          val updated = cur.copy(bookmarks = nextBookmarks)
          writeUserLibraryToDisk(cleanUid, updated)
          updated
        }
      if (_activeUserIdFlow.value == cleanUid) {
        _userLibraryDataFlow.value = nextData
      }
    }

  suspend fun saveBookForOffline(
    book: GoogleBookItem,
    fullText: String,
  ): OfflineBookRecord =
    withContext(Dispatchers.IO) {
      ensureDir()
      val cleanText = fullText.trim()
      val textFile = File(storageDir, safeFileName(book.id))
      textFile.writeText(cleanText, Charsets.UTF_8)

      val record =
        OfflineBookRecord(
          book = book.copy(inlineText = null),
          textFilePath = textFile.absolutePath,
          savedAtMillis = System.currentTimeMillis(),
          charCount = cleanText.length,
        )

      val updated =
        synchronized(this@OfflineBookRepository) {
          val current = readIndexFromDisk().filterNot { it.book.id == book.id }
          val next = listOf(record) + current
          writeIndexToDisk(next)
          next
        }
      _savedBooksFlow.value = updated
      record
    }

  suspend fun removeOfflineBook(bookId: String) =
    withContext(Dispatchers.IO) {
      ensureDir()
      val updated =
        synchronized(this@OfflineBookRepository) {
          val current = readIndexFromDisk()
          val removed = current.firstOrNull { it.book.id == bookId }
          if (removed != null) {
            runCatching { File(removed.textFilePath).delete() }
          }
          val next = current.filterNot { it.book.id == bookId }
          writeIndexToDisk(next)
          next
        }
      _savedBooksFlow.value = updated
    }

  suspend fun readOfflineText(bookId: String): String? =
    withContext(Dispatchers.IO) {
      val record = _savedBooksFlow.value.firstOrNull { it.book.id == bookId }
      val file =
        if (record != null) File(record.textFilePath)
        else File(storageDir, safeFileName(bookId))
      if (!file.exists()) return@withContext null
      runCatching { file.readText(Charsets.UTF_8) }.getOrNull()?.takeIf { it.isNotBlank() }
    }

  suspend fun saveReadingPosition(bookId: String, pageIndex: Int) =
    withContext(Dispatchers.IO) {
      ensureDir()
      val next =
        synchronized(this@OfflineBookRepository) {
          val map = readProgressFromDisk().toMutableMap()
          map[bookId] = pageIndex.coerceAtLeast(0)
          writeProgressToDisk(map)
          map
        }
      _progressFlow.value = next
    }

  fun isSaved(bookId: String): Boolean = _savedBooksFlow.value.any { it.book.id == bookId }

  private fun parseBookFromMap(bookMap: Map<*, *>?): GoogleBookItem? {
    if (bookMap == null) return null
    val bookId = (bookMap["id"] as? String).orEmpty()
    val title = (bookMap["title"] as? String).orEmpty()
    if (bookId.isBlank() || title.isBlank()) return null

    val authors =
      (bookMap["authors"] as? List<*>)?.mapNotNull { (it as? String)?.trim() } ?: emptyList()
    val categories =
      (bookMap["categories"] as? List<*>)?.mapNotNull { (it as? String)?.trim() } ?: emptyList()
    val inlineText = (bookMap["inlineText"] as? String)?.takeIf { it.isNotBlank() }
    return GoogleBookItem(
      id = bookId,
      title = title,
      authors = authors,
      description = (bookMap["description"] as? String).orEmpty(),
      thumbnailUrl = (bookMap["thumbnailUrl"] as? String)?.takeIf { it.isNotBlank() },
      previewLink = (bookMap["previewLink"] as? String)?.takeIf { it.isNotBlank() },
      infoLink = (bookMap["infoLink"] as? String)?.takeIf { it.isNotBlank() },
      publishedDate = (bookMap["publishedDate"] as? String).orEmpty(),
      pageCount = (bookMap["pageCount"] as? Number)?.toInt() ?: 0,
      categories = categories,
      averageRating = (bookMap["averageRating"] as? Number)?.toDouble(),
      ratingsCount = (bookMap["ratingsCount"] as? Number)?.toInt() ?: 0,
      language = (bookMap["language"] as? String).orEmpty(),
      rankNumber = (bookMap["rankNumber"] as? Number)?.toInt(),
      webReaderUrl = (bookMap["webReaderUrl"] as? String)?.takeIf { it.isNotBlank() },
      fullTextUrl = (bookMap["fullTextUrl"] as? String)?.takeIf { it.isNotBlank() },
      inlineText = inlineText,
      sourceLabel = (bookMap["sourceLabel"] as? String).orEmpty().ifBlank { "Offline" },
    )
  }

  private fun bookToJson(b: GoogleBookItem): String =
    buildString {
      append("{")
      append("\"id\":${jsonStr(b.id)},")
      append("\"title\":${jsonStr(b.title)},")
      append("\"authors\":[${b.authors.joinToString(",") { jsonStr(it) }}],")
      append("\"description\":${jsonStr(b.description)},")
      append("\"thumbnailUrl\":${jsonStr(b.thumbnailUrl.orEmpty())},")
      append("\"previewLink\":${jsonStr(b.previewLink.orEmpty())},")
      append("\"infoLink\":${jsonStr(b.infoLink.orEmpty())},")
      append("\"publishedDate\":${jsonStr(b.publishedDate)},")
      append("\"pageCount\":${b.pageCount},")
      append("\"categories\":[${b.categories.joinToString(",") { jsonStr(it) }}],")
      append("\"averageRating\":${b.averageRating ?: "null"},")
      append("\"ratingsCount\":${b.ratingsCount},")
      append("\"language\":${jsonStr(b.language)},")
      append("\"rankNumber\":${b.rankNumber ?: "null"},")
      append("\"webReaderUrl\":${jsonStr(b.webReaderUrl.orEmpty())},")
      append("\"fullTextUrl\":${jsonStr(b.fullTextUrl.orEmpty())},")
      val compactInline = b.inlineText?.takeIf { it.length <= 120_000 }.orEmpty()
      append("\"inlineText\":${jsonStr(compactInline)},")
      append("\"sourceLabel\":${jsonStr(b.sourceLabel)}")
      append("}")
    }

  private fun readIndexFromDisk(): List<OfflineBookRecord> {
    if (!indexFile.exists()) return emptyList()
    val json = runCatching { indexFile.readText(Charsets.UTF_8) }.getOrNull() ?: return emptyList()
    if (json.isBlank()) return emptyList()
    val root = runCatching { JsonMiniParser(json).parseObject() }.getOrNull() ?: return emptyList()
    val rawRecords = root["records"] as? List<*> ?: return emptyList()
    return rawRecords.mapNotNull { entry ->
      val map = entry as? Map<*, *> ?: return@mapNotNull null
      val textPath = (map["textFilePath"] as? String).orEmpty()
      val savedAt = (map["savedAtMillis"] as? Number)?.toLong() ?: 0L
      val charCount = (map["charCount"] as? Number)?.toInt() ?: 0
      if (textPath.isBlank() || !File(textPath).exists()) return@mapNotNull null
      val book = parseBookFromMap(map["book"] as? Map<*, *>) ?: return@mapNotNull null
      OfflineBookRecord(
        book = book,
        textFilePath = textPath,
        savedAtMillis = savedAt,
        charCount = charCount,
      )
    }
  }

  private fun writeIndexToDisk(records: List<OfflineBookRecord>) {
    val entriesJson =
      records.joinToString(",") { rec ->
        buildString {
          append("{")
          append("\"textFilePath\":${jsonStr(rec.textFilePath)},")
          append("\"savedAtMillis\":${rec.savedAtMillis},")
          append("\"charCount\":${rec.charCount},")
          append("\"book\":${bookToJson(rec.book)}")
          append("}")
        }
      }
    indexFile.writeText("{\"records\":[$entriesJson]}", Charsets.UTF_8)
  }

  private fun readUserLibraryFromDisk(userId: String): UserBookLibraryData {
    val file = userLibraryFile(userId)
    if (!file.exists()) return UserBookLibraryData()
    val json = runCatching { file.readText(Charsets.UTF_8) }.getOrNull() ?: return UserBookLibraryData()
    if (json.isBlank()) return UserBookLibraryData()
    val root = runCatching { JsonMiniParser(json).parseObject() }.getOrNull() ?: return UserBookLibraryData()

    val favorites =
      (root["favorites"] as? List<*>)?.mapNotNull { parseBookFromMap(it as? Map<*, *>) } ?: emptyList()

    val finishedBooks =
      (root["finishedBooks"] as? List<*>)?.mapNotNull { entry ->
        val map = entry as? Map<*, *> ?: return@mapNotNull null
        val book = parseBookFromMap(map["book"] as? Map<*, *>) ?: return@mapNotNull null
        val finishedAt = (map["finishedAtMillis"] as? Number)?.toLong() ?: 0L
        FinishedBookRecord(book = book, finishedAtMillis = finishedAt)
      } ?: emptyList()

    val bookmarks = LinkedHashMap<String, BookBookmarkRecord>()
    (root["bookmarks"] as? List<*>)?.forEach { entry ->
      val map = entry as? Map<*, *> ?: return@forEach
      val book = parseBookFromMap(map["book"] as? Map<*, *>) ?: return@forEach
      val pageIdx = (map["pageIndex"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
      val totalPages = (map["totalPages"] as? Number)?.toInt()?.coerceAtLeast(1) ?: 1
      val updatedAt = (map["updatedAtMillis"] as? Number)?.toLong() ?: 0L
      bookmarks[book.id] =
        BookBookmarkRecord(
          book = book,
          pageIndex = pageIdx,
          totalPages = totalPages,
          updatedAtMillis = updatedAt,
        )
    }

    return UserBookLibraryData(
      favorites = favorites,
      finishedBooks = finishedBooks,
      bookmarks = bookmarks,
    )
  }

  private fun writeUserLibraryToDisk(userId: String, data: UserBookLibraryData) {
    val file = userLibraryFile(userId)
    val favJson = data.favorites.joinToString(",") { bookToJson(it) }
    val finJson =
      data.finishedBooks.joinToString(",") { fin ->
        "{\"finishedAtMillis\":${fin.finishedAtMillis},\"book\":${bookToJson(fin.book)}}"
      }
    val bmJson =
      data.bookmarks.values.joinToString(",") { bm ->
        "{\"pageIndex\":${bm.pageIndex},\"totalPages\":${bm.totalPages},\"updatedAtMillis\":${bm.updatedAtMillis},\"book\":${bookToJson(bm.book)}}"
      }
    val body = "{\"favorites\":[$favJson],\"finishedBooks\":[$finJson],\"bookmarks\":[$bmJson]}"
    file.writeText(body, Charsets.UTF_8)
  }

  private fun readProgressFromDisk(): Map<String, Int> {
    if (!progressFile.exists()) return emptyMap()
    val json = runCatching { progressFile.readText(Charsets.UTF_8) }.getOrNull() ?: return emptyMap()
    val root = runCatching { JsonMiniParser(json).parseObject() }.getOrNull() ?: return emptyMap()
    val map = LinkedHashMap<String, Int>()
    for ((k, v) in root) {
      val num = (v as? Number)?.toInt() ?: continue
      map[k] = num
    }
    return map
  }

  private fun writeProgressToDisk(map: Map<String, Int>) {
    val body = map.entries.joinToString(",") { (k, v) -> "${jsonStr(k)}:$v" }
    progressFile.writeText("{$body}", Charsets.UTF_8)
  }

  private fun jsonStr(value: String): String {
    val sb = StringBuilder(value.length + 2)
    sb.append('"')
    for (ch in value) {
      when (ch) {
        '"' -> sb.append("\\\"")
        '\\' -> sb.append("\\\\")
        '\n' -> sb.append("\\n")
        '\r' -> sb.append("\\r")
        '\t' -> sb.append("\\t")
        else -> {
          if (ch.code < 0x20) {
            sb.append("\\u%04x".format(ch.code))
          } else {
            sb.append(ch)
          }
        }
      }
    }
    sb.append('"')
    return sb.toString()
  }
}
