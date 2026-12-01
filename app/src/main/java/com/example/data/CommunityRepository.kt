package com.example.data

import android.content.Context
import com.example.R
import com.example.model.KuikenGeoDefaults
import com.example.model.MapPin
import com.example.model.UserRegistration
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import java.security.MessageDigest
import kotlin.math.abs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CommunityRepository(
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
    auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

  fun observeCurrentUserRegistration(userId: String): Flow<UserRegistration?> = flow {
    val uid = requireUserId()
    if (uid != userId || uid.isBlank()) {
      throw IllegalStateException("Authenticated UID mismatch.")
    }
    val docRef = db.collection("users").document(uid)
    emitAll(
      docRef
        .snapshots()
        .map { snapshot ->
          if (snapshot.exists()) {
            snapshot.toObject(
              UserRegistration::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
          } else {
            null
          }
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
          }
          throw error
        }
    )
  }

  fun observeMapPins(): Flow<List<MapPin>> = flow {
    val uid = requireUserId()
    val path = "map_pins"
    emitAll(
      db.collection(path)
        .whereEqualTo("schoolCode", KuikenGeoDefaults.SCHOOL_CODE)
        .whereEqualTo("visibleOnMap", true)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            MapPin::class.java,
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

  suspend fun saveRegistration(
    userId: String,
    fullName: String,
    login: String,
    phone: String,
    email: String,
    rawPassword: String,
    existingPasswordHash: String?,
    roleLabel: String,
    areaName: String,
    baseLatitude: Double,
    baseLongitude: Double,
    visibleOnMap: Boolean = true,
  ): Result<Unit> {
    var currentPath = "users/$userId"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user changed; refusing cross-user write." }

      val cleanName = fullName.trim()
      val cleanLogin = login.trim()
      val cleanPhone = phone.trim()
      val cleanEmail = email.trim()
      val cleanRole = roleLabel.trim()
      val cleanArea = areaName.trim()

      require(cleanName.length in 2..80) { "Full name must be 2..80 chars" }
      require(cleanLogin.length in 3..40) { "Login must be 3..40 chars" }
      require(cleanPhone.length in 6..25) { "Phone must be 6..25 chars" }
      require(cleanEmail.length in 5..100 && cleanEmail.contains("@")) { "Invalid email" }
      require(cleanRole.length in 1..40) { "Invalid role" }
      require(cleanArea.length in 1..80) { "Invalid area" }

      val finalHash =
        if (rawPassword.isNotBlank()) {
          sha256Hex("$uid:${rawPassword.trim()}")
        } else {
          require(!existingPasswordHash.isNullOrBlank() && existingPasswordHash.length == 64) {
            "Password required"
          }
          existingPasswordHash
        }

      // Apply tiny deterministic spread based on UID hash so markers in the same area remain distinct
      val spreadLat = deterministicOffset(uid, 0)
      val spreadLng = deterministicOffset(uid, 1)
      val finalLat = (baseLatitude + spreadLat).coerceIn(-89.9, 89.9)
      val finalLng = (baseLongitude + spreadLng).coerceIn(-179.9, 179.9)

      val userRef = db.collection("users").document(uid)
      val pinRef = db.collection("map_pins").document(uid)

      val userSnap = userRef.get().await()
      val pinSnap = pinRef.get().await()

      val batch = db.batch()

      if (!userSnap.exists()) {
        currentPath = userRef.path
        batch.set(
          userRef,
          mapOf(
            "userId" to uid,
            "fullName" to cleanName,
            "login" to cleanLogin,
            "phone" to cleanPhone,
            "email" to cleanEmail,
            "passwordHash" to finalHash,
            "roleLabel" to cleanRole,
            "areaName" to cleanArea,
            "latitude" to finalLat,
            "longitude" to finalLng,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      } else {
        currentPath = userRef.path
        batch.update(
          userRef,
          mapOf(
            "fullName" to cleanName,
            "login" to cleanLogin,
            "phone" to cleanPhone,
            "email" to cleanEmail,
            "passwordHash" to finalHash,
            "roleLabel" to cleanRole,
            "areaName" to cleanArea,
            "latitude" to finalLat,
            "longitude" to finalLng,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }

      if (!pinSnap.exists()) {
        currentPath = pinRef.path
        batch.set(
          pinRef,
          mapOf(
            "userId" to uid,
            "fullName" to cleanName,
            "login" to cleanLogin,
            "roleLabel" to cleanRole,
            "areaName" to cleanArea,
            "schoolCode" to KuikenGeoDefaults.SCHOOL_CODE,
            "visibleOnMap" to visibleOnMap,
            "latitude" to finalLat,
            "longitude" to finalLng,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      } else {
        currentPath = pinRef.path
        batch.update(
          pinRef,
          mapOf(
            "fullName" to cleanName,
            "login" to cleanLogin,
            "roleLabel" to cleanRole,
            "areaName" to cleanArea,
            "visibleOnMap" to visibleOnMap,
            "latitude" to finalLat,
            "longitude" to finalLng,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }

      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, currentPath)
      Result.failure(e)
    }
  }

  private fun sha256Hex(input: String): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }
  }

  private fun deterministicOffset(uid: String, axis: Int): Double {
    val hash = abs(uid.hashCode() + axis * 7919) % 100
    return ((hash - 50) / 100.0) * 0.0018
  }
}
