package com.example.data

import android.content.Context
import com.example.R
import com.example.model.KuikenGeoDefaults
import com.example.model.QmzhCloudDoc
import com.example.model.QmzhReviewStatus
import com.example.model.QmzhSubmission
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class QmzhCloudRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    db =
      FirebaseFirestore.getInstance(
        context.applicationContext.getString(R.string.firestore_database_id)
      )
  )

  private fun currentUidOrNull(): String? =
    auth.currentUser?.uid?.takeIf { it.isNotBlank() }

  private fun requireUserId(): String =
    currentUidOrNull()
      ?: throw IllegalStateException("ҚМЖ бұлтқа сақтау үшін Google аккаунтпен кіру қажет.")

  fun observeOwnSubmissions(): Flow<List<QmzhCloudDoc>> = flow {
    val uid = currentUidOrNull() ?: run {
      emit(emptyList())
      return@flow
    }
    val path = COLLECTION_QMZH
    emitAll(
      db.collection(path)
        .whereEqualTo("schoolCode", KuikenGeoDefaults.SCHOOL_CODE)
        .whereEqualTo("userId", uid)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            QmzhCloudDoc::class.java,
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

  suspend fun uploadSubmission(
    submission: QmzhSubmission,
    pdfBase64: String = "",
    pdfFileName: String = "",
  ): Result<Unit> {
    var docPath = COLLECTION_QMZH
    return try {
      val uid = requireUserId()
      val safeId = submission.id.trim().take(120)
      require(isValidFirestoreId(safeId)) { "Invalid ҚМЖ document ID" }
      val docRef = db.collection(COLLECTION_QMZH).document(safeId)
      docPath = docRef.path

      val payload =
        mutableMapOf<String, Any>(
          "userId" to uid,
          "schoolCode" to KuikenGeoDefaults.SCHOOL_CODE,
          "ownerName" to submission.ownerName.trim().ifBlank { submission.teacherName.trim() }.ifBlank { "Мұғалім" }.take(120),
          "teacherName" to submission.teacherName.trim().ifBlank { submission.ownerName.trim() }.ifBlank { "Мұғалім" }.take(120),
          "dateIso" to submission.dateIso.trim().ifBlank { PersonalScheduleHelper.todayIso() }.take(32),
          "className" to submission.className.trim().take(40),
          "subject" to submission.subject.trim().take(80),
          "topic" to submission.topic.trim().ifBlank { submission.fileName.trim() }.ifBlank { "ҚМЖ" }.take(300),
          "learningObjective" to submission.learningObjective.trim().ifBlank { "—" }.take(1000),
          "lessonObjective" to submission.lessonObjective.trim().ifBlank { "—" }.take(1000),
          "fileName" to submission.fileName.trim().ifBlank { "qmzh.pdf" }.take(200),
          "mimeType" to submission.mimeType.trim().take(120),
          "fileExtension" to submission.fileExtension.trim().lowercase().take(10),
          "aiVerified" to submission.aiVerified,
          "reviewStatus" to QmzhReviewStatus.PENDING.key,
          "zavuchComment" to "",
          "trashed" to false,
          "trashedBy" to "",
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      if (pdfBase64.isNotBlank() && pdfBase64.length <= 840_000) {
        payload["pdfBase64"] = pdfBase64
        payload["pdfFileName"] =
          pdfFileName.trim().ifBlank { QmzhPdfExporter.buildPdfFileName(submission.fileName) }.take(200)
      }
      docRef.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  fun observeAllSchoolSubmissions(): Flow<List<QmzhCloudDoc>> = flow {
    val uid = currentUidOrNull() ?: run {
      emit(emptyList())
      return@flow
    }
    val path = COLLECTION_QMZH
    emitAll(
      db.collection(path)
        .whereEqualTo("schoolCode", KuikenGeoDefaults.SCHOOL_CODE)
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(
              QmzhCloudDoc::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
            .sortedWith(
              compareByDescending<QmzhCloudDoc> { it.dateIso }
                .thenByDescending { it.updatedAt?.toDate()?.time ?: 0L }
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

  suspend fun updateZavuchReview(
    submissionId: String,
    status: QmzhReviewStatus,
    comment: String,
  ): Result<Unit> {
    var docPath = COLLECTION_QMZH
    return try {
      requireUserId()
      val safeId = submissionId.trim().take(120)
      require(isValidFirestoreId(safeId)) { "Invalid ҚМЖ document ID" }
      val docRef = db.collection(COLLECTION_QMZH).document(safeId)
      docPath = docRef.path
      docRef.update(
        mapOf(
          "reviewStatus" to status.key,
          "zavuchComment" to comment.trim().take(1000),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun moveToTrash(
    submissionId: String,
    trashedBy: String,
  ): Result<Unit> {
    var docPath = COLLECTION_QMZH
    return try {
      requireUserId()
      val safeId = submissionId.trim().take(120)
      require(isValidFirestoreId(safeId)) { "Invalid ҚМЖ document ID" }
      val docRef = db.collection(COLLECTION_QMZH).document(safeId)
      docPath = docRef.path
      val safeActor = trashedBy.trim().ifBlank { "teacher" }.take(40)
      docRef.update(
        mapOf(
          "trashed" to true,
          "trashedAt" to FieldValue.serverTimestamp(),
          "trashedBy" to safeActor,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun restoreFromTrash(submissionId: String): Result<Unit> {
    var docPath = COLLECTION_QMZH
    return try {
      requireUserId()
      val safeId = submissionId.trim().take(120)
      require(isValidFirestoreId(safeId)) { "Invalid ҚМЖ document ID" }
      val docRef = db.collection(COLLECTION_QMZH).document(safeId)
      docPath = docRef.path
      docRef.update(
        mapOf(
          "trashed" to false,
          "trashedAt" to null,
          "trashedBy" to "",
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  companion object {
    const val COLLECTION_QMZH = "qmzh_submissions"
    private val ID_REGEX = Regex("^[a-zA-Z0-9_\\-]+$")

    fun isValidFirestoreId(id: String): Boolean =
      id.length in 1..128 && ID_REGEX.matches(id)
  }
}
