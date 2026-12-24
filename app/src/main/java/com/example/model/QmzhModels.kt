package com.example.model

import androidx.annotation.Keep
import androidx.compose.runtime.Immutable
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import java.util.Locale

enum class QmzhReviewStatus(val key: String) {
  PENDING("pending"),
  APPROVED("approved"),
  NEEDS_REVISION("needs_revision");

  companion object {
    fun fromKey(raw: String?): QmzhReviewStatus {
      val clean = raw?.trim()?.lowercase(Locale.ROOT).orEmpty()
      return entries.firstOrNull { it.key == clean || it.name.lowercase(Locale.ROOT) == clean }
        ?: PENDING
    }
  }
}

@Immutable
data class QmzhFieldCheck(
  val fieldKey: String,
  val valid: Boolean,
  val extractedValue: String = "",
  val errorMessage: String = "",
)

@Immutable
data class QmzhAiCheckResult(
  val teacherNameCheck: QmzhFieldCheck,
  val dateCheck: QmzhFieldCheck,
  val topicCheck: QmzhFieldCheck,
  val learningObjectiveCheck: QmzhFieldCheck,
  val lessonObjectiveCheck: QmzhFieldCheck,
  val className: String = "",
  val subject: String = "",
  val summaryError: String = "",
) {
  val allFiveChecks: List<QmzhFieldCheck>
    get() =
      listOf(
        teacherNameCheck,
        dateCheck,
        topicCheck,
        learningObjectiveCheck,
        lessonObjectiveCheck,
      )

  val isAllValid: Boolean
    get() =
      summaryError.isBlank() &&
        allFiveChecks.all { it.valid && it.extractedValue.isNotBlank() }

  val passedCount: Int
    get() = allFiveChecks.count { it.valid && it.extractedValue.isNotBlank() }

  val errorMessages: List<String>
    get() = buildList {
      if (summaryError.isNotBlank()) add(summaryError)
      allFiveChecks.forEach { check ->
        if (!check.valid || check.extractedValue.isBlank()) {
          if (check.errorMessage.isNotBlank()) add(check.errorMessage)
        }
      }
    }
}

@Immutable
data class QmzhSubmission(
  val id: String,
  val userId: String,
  val ownerName: String,
  val teacherName: String,
  val dateIso: String,
  val className: String,
  val subject: String,
  val topic: String,
  val learningObjective: String,
  val lessonObjective: String,
  val fileName: String,
  val mimeType: String,
  val fileExtension: String,
  val internalFilePath: String,
  val aiVerified: Boolean = true,
  val reviewStatus: QmzhReviewStatus = QmzhReviewStatus.PENDING,
  val zavuchComment: String = "",
  val syncedToCloud: Boolean = false,
  val createdAtMillis: Long = 0L,
  val updatedAtMillis: Long = 0L,
  val pdfFilePath: String = "",
  val trashed: Boolean = false,
  val trashedAtMillis: Long = 0L,
  val trashedBy: String = "",
)

@Keep
@IgnoreExtraProperties
data class QmzhCloudDoc(
  @DocumentId val id: String = "",
  val userId: String = "",
  val schoolCode: String = KuikenGeoDefaults.SCHOOL_CODE,
  val ownerName: String = "",
  val teacherName: String = "",
  val dateIso: String = "",
  val className: String = "",
  val subject: String = "",
  val topic: String = "",
  val learningObjective: String = "",
  val lessonObjective: String = "",
  val fileName: String = "",
  val mimeType: String = "",
  val fileExtension: String = "",
  val aiVerified: Boolean = true,
  val reviewStatus: String = QmzhReviewStatus.PENDING.key,
  val zavuchComment: String = "",
  val pdfBase64: String = "",
  val pdfFileName: String = "",
  val trashed: Boolean = false,
  val trashedAt: Timestamp? = null,
  val trashedBy: String = "",
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
)

sealed interface QmzhVerifyUiState {
  data object Idle : QmzhVerifyUiState

  data class Verifying(
    val fileName: String,
    val stageHint: String = "",
  ) : QmzhVerifyUiState

  data class Rejected(
    val fileName: String,
    val result: QmzhAiCheckResult,
  ) : QmzhVerifyUiState

  data class Saved(
    val submission: QmzhSubmission,
    val syncedToCloud: Boolean,
    val cloudNote: String = "",
  ) : QmzhVerifyUiState

  data class Error(
    val fileName: String,
    val message: String,
  ) : QmzhVerifyUiState
}

object QmzhAccessHelper {
  private val TEACHER_ROLE_KEYWORDS =
    listOf(
      "мұғалім",
      "мугалим",
      "учител",
      "педагог",
      "сынып жетекші",
      "классн",
      "тәлімгер",
      "әкімші",
      "админ",
      "завуч",
      "орынбасар",
      "директор",
      "teacher",
    )

  fun isTeacherAccount(
    roleLabel: String?,
    linkedTeacherId: Int?,
    teachingSubject: String?,
    isAdmin: Boolean = false,
  ): Boolean {
    if (isAdmin) return true
    if (linkedTeacherId != null && linkedTeacherId >= 0) return true
    if (!teachingSubject.isNullOrBlank()) return true
    val roleLower = roleLabel.orEmpty().trim().lowercase(Locale.ROOT)
    return roleLower.isNotBlank() && TEACHER_ROLE_KEYWORDS.any { roleLower.contains(it) }
  }

  fun normalizeFileExtension(fileName: String, mimeType: String?): String {
    val lowerName = fileName.trim().lowercase(Locale.ROOT)
    val lowerMime = mimeType.orEmpty().trim().lowercase(Locale.ROOT)
    return when {
      lowerName.endsWith(".pdf") || lowerMime == "application/pdf" -> "pdf"
      lowerName.endsWith(".docx") ||
        lowerMime.contains("wordprocessingml.document") -> "docx"
      lowerName.endsWith(".doc") || lowerMime == "application/msword" -> "doc"
      else -> ""
    }
  }

  fun isSupportedDocument(fileName: String, mimeType: String?): Boolean =
    normalizeFileExtension(fileName, mimeType) in setOf("pdf", "docx", "doc")

  fun mimeTypeForExtension(extension: String): String =
    when (extension.lowercase(Locale.ROOT)) {
      "pdf" -> "application/pdf"
      "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
      "doc" -> "application/msword"
      else -> "application/octet-stream"
    }
}

object QmzhSerialization {
  private val GRADE_NUM_REGEX = Regex("(\\d{1,2})")

  fun groupByClassFolder(
    submissions: List<QmzhSubmission>,
    unspecifiedClassLabel: String,
  ): List<Pair<String, List<QmzhSubmission>>> {
    if (submissions.isEmpty()) return emptyList()
    val grouped =
      submissions.groupBy { item ->
        item.className.trim().ifBlank { unspecifiedClassLabel }
      }
    return grouped.entries
      .sortedWith(
        compareBy<Map.Entry<String, List<QmzhSubmission>>>(
            { entry -> if (entry.key == unspecifiedClassLabel) 1 else 0 },
            { entry -> GRADE_NUM_REGEX.find(entry.key)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 99 },
            { entry -> entry.key.lowercase(Locale.ROOT) },
          )
      )
      .map { (folderName, list) ->
        folderName to list.sortedWith(compareByDescending<QmzhSubmission> { it.dateIso }.thenByDescending { it.updatedAtMillis })
      }
  }

  fun serializeSubmissions(items: List<QmzhSubmission>): String {
    val sb = StringBuilder()
    sb.append('[')
    items.forEachIndexed { idx, item ->
      if (idx > 0) sb.append(',')
      sb.append('{')
      appendStringField(sb, "id", item.id, true)
      appendStringField(sb, "userId", item.userId)
      appendStringField(sb, "ownerName", item.ownerName)
      appendStringField(sb, "teacherName", item.teacherName)
      appendStringField(sb, "dateIso", item.dateIso)
      appendStringField(sb, "className", item.className)
      appendStringField(sb, "subject", item.subject)
      appendStringField(sb, "topic", item.topic)
      appendStringField(sb, "learningObjective", item.learningObjective)
      appendStringField(sb, "lessonObjective", item.lessonObjective)
      appendStringField(sb, "fileName", item.fileName)
      appendStringField(sb, "mimeType", item.mimeType)
      appendStringField(sb, "fileExtension", item.fileExtension)
      appendStringField(sb, "internalFilePath", item.internalFilePath)
      sb.append(",\"aiVerified\":").append(if (item.aiVerified) "true" else "false")
      appendStringField(sb, "reviewStatus", item.reviewStatus.key)
      appendStringField(sb, "zavuchComment", item.zavuchComment)
      sb.append(",\"syncedToCloud\":").append(if (item.syncedToCloud) "true" else "false")
      sb.append(",\"createdAtMillis\":").append(item.createdAtMillis)
      sb.append(",\"updatedAtMillis\":").append(item.updatedAtMillis)
      appendStringField(sb, "pdfFilePath", item.pdfFilePath)
      sb.append(",\"trashed\":").append(if (item.trashed) "true" else "false")
      sb.append(",\"trashedAtMillis\":").append(item.trashedAtMillis)
      appendStringField(sb, "trashedBy", item.trashedBy)
      sb.append('}')
    }
    sb.append(']')
    return sb.toString()
  }

  fun parseSubmissions(rawJson: String?): List<QmzhSubmission> {
    if (rawJson.isNullOrBlank()) return emptyList()
    return runCatching {
      val arr = PureJsonReader(rawJson).parseArray() ?: return emptyList()
      arr.mapNotNull { elem ->
        val obj = elem as? Map<*, *> ?: return@mapNotNull null
        val id = (obj["id"] as? String).orEmpty().trim()
        val userId = (obj["userId"] as? String).orEmpty().trim()
        if (id.isBlank() || userId.isBlank()) return@mapNotNull null
        QmzhSubmission(
          id = id,
          userId = userId,
          ownerName = (obj["ownerName"] as? String).orEmpty(),
          teacherName = (obj["teacherName"] as? String).orEmpty(),
          dateIso = (obj["dateIso"] as? String).orEmpty(),
          className = (obj["className"] as? String).orEmpty(),
          subject = (obj["subject"] as? String).orEmpty(),
          topic = (obj["topic"] as? String).orEmpty(),
          learningObjective = (obj["learningObjective"] as? String).orEmpty(),
          lessonObjective = (obj["lessonObjective"] as? String).orEmpty(),
          fileName = (obj["fileName"] as? String).orEmpty(),
          mimeType = (obj["mimeType"] as? String).orEmpty(),
          fileExtension = (obj["fileExtension"] as? String).orEmpty(),
          internalFilePath = (obj["internalFilePath"] as? String).orEmpty(),
          aiVerified = (obj["aiVerified"] as? Boolean) ?: true,
          reviewStatus = QmzhReviewStatus.fromKey(obj["reviewStatus"] as? String),
          zavuchComment = (obj["zavuchComment"] as? String).orEmpty(),
          syncedToCloud = (obj["syncedToCloud"] as? Boolean) ?: false,
          createdAtMillis = (obj["createdAtMillis"] as? Number)?.toLong() ?: 0L,
          updatedAtMillis = (obj["updatedAtMillis"] as? Number)?.toLong() ?: 0L,
          pdfFilePath = (obj["pdfFilePath"] as? String).orEmpty(),
          trashed = (obj["trashed"] as? Boolean) ?: false,
          trashedAtMillis = (obj["trashedAtMillis"] as? Number)?.toLong() ?: 0L,
          trashedBy = (obj["trashedBy"] as? String).orEmpty(),
        )
      }
    }.getOrDefault(emptyList())
  }

  private fun appendStringField(
    sb: StringBuilder,
    key: String,
    value: String,
    first: Boolean = false,
  ) {
    if (!first) sb.append(',')
    sb.append('"').append(escapeJson(key)).append("\":\"").append(escapeJson(value)).append('"')
  }

  private fun escapeJson(raw: String): String {
    val out = StringBuilder(raw.length)
    for (ch in raw) {
      when (ch) {
        '"' -> out.append("\\\"")
        '\\' -> out.append("\\\\")
        '\n' -> out.append("\\n")
        '\r' -> out.append("\\r")
        '\t' -> out.append("\\t")
        '\b' -> out.append("\\b")
        '\u000C' -> out.append("\\f")
        else -> {
          if (ch.code < 0x20) {
            out.append("\\u%04x".format(Locale.US, ch.code))
          } else {
            out.append(ch)
          }
        }
      }
    }
    return out.toString()
  }

  private class PureJsonReader(private val src: String) {
    private var idx = 0

    fun parseArray(): List<Any?>? {
      skipWs()
      if (idx >= src.length || src[idx] != '[') return null
      idx++
      val list = mutableListOf<Any?>()
      skipWs()
      if (idx < src.length && src[idx] == ']') {
        idx++
        return list
      }
      while (idx < src.length) {
        list += parseValue()
        skipWs()
        if (idx >= src.length) break
        when (src[idx]) {
          ',' -> idx++
          ']' -> {
            idx++
            return list
          }
          else -> return null
        }
      }
      return list
    }

    private fun parseObject(): Map<String, Any?>? {
      skipWs()
      if (idx >= src.length || src[idx] != '{') return null
      idx++
      val map = LinkedHashMap<String, Any?>()
      skipWs()
      if (idx < src.length && src[idx] == '}') {
        idx++
        return map
      }
      while (idx < src.length) {
        skipWs()
        val key = parseString() ?: return null
        skipWs()
        if (idx >= src.length || src[idx] != ':') return null
        idx++
        map[key] = parseValue()
        skipWs()
        if (idx >= src.length) break
        when (src[idx]) {
          ',' -> idx++
          '}' -> {
            idx++
            return map
          }
          else -> return null
        }
      }
      return map
    }

    private fun parseValue(): Any? {
      skipWs()
      if (idx >= src.length) return null
      return when (src[idx]) {
        '"' -> parseString()
        '{' -> parseObject()
        '[' -> parseArray()
        't' -> if (src.startsWith("true", idx)) { idx += 4; true } else null
        'f' -> if (src.startsWith("false", idx)) { idx += 5; false } else null
        'n' -> if (src.startsWith("null", idx)) { idx += 4; null } else null
        else -> parseNumber()
      }
    }

    private fun parseString(): String? {
      skipWs()
      if (idx >= src.length || src[idx] != '"') return null
      idx++
      val sb = StringBuilder()
      while (idx < src.length) {
        val ch = src[idx++]
        if (ch == '"') return sb.toString()
        if (ch == '\\' && idx < src.length) {
          when (val esc = src[idx++]) {
            '"' -> sb.append('"')
            '\\' -> sb.append('\\')
            '/' -> sb.append('/')
            'b' -> sb.append('\b')
            'f' -> sb.append('\u000C')
            'n' -> sb.append('\n')
            'r' -> sb.append('\r')
            't' -> sb.append('\t')
            'u' -> {
              if (idx + 4 <= src.length) {
                val hex = src.substring(idx, idx + 4)
                sb.append(hex.toIntOrNull(16)?.toChar() ?: '?')
                idx += 4
              }
            }
            else -> sb.append(esc)
          }
        } else {
          sb.append(ch)
        }
      }
      return null
    }

    private fun parseNumber(): Number? {
      val start = idx
      if (idx < src.length && src[idx] == '-') idx++
      while (idx < src.length && (src[idx].isDigit() || src[idx] == '.' || src[idx] == 'e' || src[idx] == 'E' || src[idx] == '+' || src[idx] == '-')) {
        if ((src[idx] == '+' || src[idx] == '-') && idx > start && src[idx - 1] != 'e' && src[idx - 1] != 'E') break
        idx++
      }
      val token = src.substring(start, idx)
      return token.toLongOrNull() ?: token.toDoubleOrNull()
    }

    private fun skipWs() {
      while (idx < src.length && src[idx].isWhitespace()) idx++
    }
  }
}
