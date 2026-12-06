package com.example.data

import android.content.Context
import com.example.R
import com.example.model.KuikenGeoDefaults
import com.example.model.NewsComment
import com.example.model.NewsLike
import com.example.model.SchoolNewsItem
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import java.security.MessageDigest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class NewsSocialRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    db =
      FirebaseFirestore.getInstance(
        context.applicationContext.getString(R.string.firestore_database_id)
      )
  )

  private fun requireUserId(): String =
    auth.currentUser?.uid?.takeIf { it.isNotBlank() }
      ?: throw IllegalStateException("User must be signed in with Google before interacting.")

  fun observeSchoolLikes(): Flow<List<NewsLike>> = flow {
    val uid = requireUserId()
    val path = COLLECTION_LIKES
    emitAll(
      db.collection(path)
        .whereEqualTo("schoolCode", KuikenGeoDefaults.SCHOOL_CODE)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            NewsLike::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          )
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  fun observeSchoolComments(): Flow<List<NewsComment>> = flow {
    val uid = requireUserId()
    val path = COLLECTION_COMMENTS
    emitAll(
      db.collection(path)
        .whereEqualTo("schoolCode", KuikenGeoDefaults.SCHOOL_CODE)
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(
              NewsComment::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
            .sortedByDescending { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  suspend fun toggleLike(
    newsId: String,
    currentlyLiked: Boolean,
    authorName: String,
  ): Result<Unit> {
    var docPath = COLLECTION_LIKES
    return try {
      val uid = requireUserId()
      val cleanNewsId = newsId.trim()
      require(isValidFirestoreId(cleanNewsId) && cleanNewsId.length <= 80) {
        "Invalid news ID"
      }
      val cleanAuthor = authorName.trim().ifBlank { "Қатысушы" }.take(80)
      val likeDocId = "${cleanNewsId}__${uid}"
      val docRef = db.collection(COLLECTION_LIKES).document(likeDocId)
      docPath = docRef.path

      if (currentlyLiked) {
        docRef.delete().await()
      } else {
        docRef
          .set(
            mapOf(
              "userId" to uid,
              "newsId" to cleanNewsId,
              "schoolCode" to KuikenGeoDefaults.SCHOOL_CODE,
              "authorName" to cleanAuthor,
              "createdAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(
        e,
        if (currentlyLiked) OperationType.DELETE else OperationType.CREATE,
        docPath,
      )
      Result.failure(e)
    }
  }

  suspend fun addComment(
    newsId: String,
    authorName: String,
    authorRole: String,
    text: String,
  ): Result<Unit> {
    var docPath = COLLECTION_COMMENTS
    return try {
      val uid = requireUserId()
      val cleanNewsId = newsId.trim()
      require(isValidFirestoreId(cleanNewsId) && cleanNewsId.length <= 80) {
        "Invalid news ID"
      }
      val cleanText = text.trim()
      require(cleanText.length in 1..MAX_COMMENT_LENGTH) {
        "Comment length must be 1..$MAX_COMMENT_LENGTH chars"
      }
      val cleanName = authorName.trim().ifBlank { "Қатысушы" }.take(80)
      val cleanRole = authorRole.trim().ifBlank { "Қатысушы" }.take(40)

      val docRef = db.collection(COLLECTION_COMMENTS).document()
      docPath = docRef.path
      docRef
        .set(
          mapOf(
            "newsId" to cleanNewsId,
            "userId" to uid,
            "schoolCode" to KuikenGeoDefaults.SCHOOL_CODE,
            "authorName" to cleanName,
            "authorRole" to cleanRole,
            "text" to cleanText,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateComment(commentId: String, newText: String): Result<Unit> {
    var docPath = "$COLLECTION_COMMENTS/$commentId"
    return try {
      requireUserId()
      val cleanCommentId = commentId.trim()
      require(isValidFirestoreId(cleanCommentId)) { "Invalid comment ID" }
      val cleanText = newText.trim()
      require(cleanText.length in 1..MAX_COMMENT_LENGTH) {
        "Comment length must be 1..$MAX_COMMENT_LENGTH chars"
      }
      val docRef = db.collection(COLLECTION_COMMENTS).document(cleanCommentId)
      docPath = docRef.path
      docRef
        .update(
          mapOf(
            "text" to cleanText,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteComment(commentId: String): Result<Unit> {
    var docPath = "$COLLECTION_COMMENTS/$commentId"
    return try {
      requireUserId()
      val cleanCommentId = commentId.trim()
      require(isValidFirestoreId(cleanCommentId)) { "Invalid comment ID" }
      val docRef = db.collection(COLLECTION_COMMENTS).document(cleanCommentId)
      docPath = docRef.path
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  companion object {
    const val COLLECTION_LIKES = "news_likes"
    const val COLLECTION_COMMENTS = "news_comments"
    const val MAX_COMMENT_LENGTH = 500
    private val VALID_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]+$")

    fun isValidFirestoreId(id: String): Boolean =
      id.length in 1..128 && VALID_ID_REGEX.matches(id)

    fun newsKeyFor(item: SchoolNewsItem): String {
      val rawId = item.id.trim()
      val isVolatileIndexId =
        rawId.startsWith("fb_post_") ||
          rawId.startsWith("fb_json_") ||
          rawId.startsWith("fb_og_") ||
          rawId.startsWith("live_art_") ||
          rawId.startsWith("live_link_") ||
          rawId.startsWith("rss_")

      if (!isVolatileIndexId && rawId.isNotBlank()) {
        val sanitized = rawId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").trim('_').take(80)
        if (sanitized.isNotBlank() && isValidFirestoreId(sanitized)) {
          return sanitized
        }
      }

      val cleanUrl = item.articleUrl.trim().trimEnd('/')
      val lowerUrl = cleanUrl.lowercase()
      val isRootUrl =
        cleanUrl.isBlank() ||
          lowerUrl == "https://www.facebook.com/kuikenom" ||
          lowerUrl == "https://www.facebook.com/kuikenmektep" ||
          lowerUrl == "https://kuikenmektep.edu.kz" ||
          lowerUrl == "https://mektep.edu.kz"

      val seed =
        if (!isRootUrl) cleanUrl
        else "${item.title.kk.trim().lowercase()}|${item.dateLabel.trim()}"

      return "post_${sha256Hex(seed).take(24)}"
    }

    private fun sha256Hex(input: String): String {
      val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
      return digest.joinToString("") { "%02x".format(it) }
    }
  }
}
