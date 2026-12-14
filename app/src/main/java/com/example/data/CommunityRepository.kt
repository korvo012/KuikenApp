package com.example.data

import android.content.Context
import com.example.R
import com.example.model.KuikenGeoDefaults
import com.example.model.MapPin
import com.example.model.UserDirectoryEntry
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

  fun observeUserDirectory(): Flow<List<UserDirectoryEntry>> = flow {
    val user = auth.currentUser ?: throw IllegalStateException("Authentication required.")
    if (!user.isEmailVerified || !user.email.equals(KuikenGeoDefaults.ADMIN_EMAIL, ignoreCase = true)) {
      emit(emptyList())
      return@flow
    }
    val uid = user.uid
    val path = "user_directory"
    emitAll(
      db.collection(path)
        .whereEqualTo("schoolCode", KuikenGeoDefaults.SCHOOL_CODE)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            UserDirectoryEntry::class.java,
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
    birthDate: String = "",
    gender: String = "",
    schoolClass: String = "",
    teachingSubject: String = "",
    iin: String = "",
    experienceYears: String = "",
    linkedTeacherId: Int? = null,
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
      val cleanBirthDate = birthDate.trim()
      val cleanGender = gender.trim()
      val cleanClass = schoolClass.trim()
      val cleanSubject = teachingSubject.trim()
      val cleanIin = TeacherProfileHelper.normalizeIin(iin)
      val cleanExp = experienceYears.trim()

      require(cleanName.length in 2..80) { "Full name must be 2..80 chars" }
      require(cleanLogin.length in 3..40) { "Login must be 3..40 chars" }
      require(cleanPhone.length in 6..25) { "Phone must be 6..25 chars" }
      require(cleanEmail.length in 5..100 && cleanEmail.contains("@")) { "Invalid email" }
      require(cleanRole.length in 1..40) { "Invalid role" }
      require(cleanArea.length in 1..80) { "Invalid area" }
      require(cleanBirthDate.length <= 20) { "Invalid birthDate" }
      require(cleanGender.length <= 20) { "Invalid gender" }
      require(cleanClass.length <= 20) { "Invalid schoolClass" }
      require(cleanSubject.length <= 60) { "Invalid teachingSubject" }
      require(cleanIin.length <= 12) { "Invalid iin" }
      require(cleanExp.length <= 20) { "Invalid experienceYears" }

      // Prevent another user from claiming an already-registered login handle, phone, or email
      val existingPins =
        db.collection("map_pins")
          .whereEqualTo("schoolCode", KuikenGeoDefaults.SCHOOL_CODE)
          .whereEqualTo("visibleOnMap", true)
          .get()
          .await()
          .toObjects(MapPin::class.java)
      if (existingPins.any { it.userId != uid && it.login.equals(cleanLogin, ignoreCase = true) }) {
        return Result.failure(IllegalStateException("DUPLICATE_LOGIN"))
      }

      val normalizedPhone = UserPrefsRepository.normalizePhone(cleanPhone)
      val normalizedEmail = cleanEmail.lowercase()
      val phoneClaimId = claimDocId("phone", normalizedPhone)
      val emailClaimId = claimDocId("email", normalizedEmail)

      val phoneClaimRef = db.collection("registration_claims").document(phoneClaimId)
      val emailClaimRef = db.collection("registration_claims").document(emailClaimId)

      currentPath = phoneClaimRef.path
      val existingPhoneClaim = phoneClaimRef.get().await()
      if (existingPhoneClaim.exists() && existingPhoneClaim.getString("userId") != uid) {
        return Result.failure(IllegalStateException("DUPLICATE_PHONE"))
      }

      currentPath = emailClaimRef.path
      val existingEmailClaim = emailClaimRef.get().await()
      if (existingEmailClaim.exists() && existingEmailClaim.getString("userId") != uid) {
        return Result.failure(IllegalStateException("DUPLICATE_EMAIL"))
      }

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
      val dirRef = db.collection("user_directory").document(uid)

      val userSnap = userRef.get().await()
      val pinSnap = pinRef.get().await()
      val dirSnap = dirRef.get().await()

      val batch = db.batch()

      // Release previous claim docs if the signed-in user changed their own phone or email
      if (userSnap.exists()) {
        val oldNormPhone = UserPrefsRepository.normalizePhone(userSnap.getString("phone").orEmpty())
        if (oldNormPhone.isNotBlank() && oldNormPhone != normalizedPhone) {
          val oldPhoneRef = db.collection("registration_claims").document(claimDocId("phone", oldNormPhone))
          val oldPhoneSnap = oldPhoneRef.get().await()
          if (oldPhoneSnap.exists() && oldPhoneSnap.getString("userId") == uid) {
            batch.delete(oldPhoneRef)
          }
        }
        val oldNormEmail = userSnap.getString("email").orEmpty().trim().lowercase()
        if (oldNormEmail.isNotBlank() && oldNormEmail != normalizedEmail) {
          val oldEmailRef = db.collection("registration_claims").document(claimDocId("email", oldNormEmail))
          val oldEmailSnap = oldEmailRef.get().await()
          if (oldEmailSnap.exists() && oldEmailSnap.getString("userId") == uid) {
            batch.delete(oldEmailRef)
          }
        }
      }

      if (!existingPhoneClaim.exists()) {
        currentPath = phoneClaimRef.path
        batch.set(
          phoneClaimRef,
          mapOf(
            "userId" to uid,
            "claimType" to "phone",
            "schoolCode" to KuikenGeoDefaults.SCHOOL_CODE,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      } else {
        currentPath = phoneClaimRef.path
        batch.update(
          phoneClaimRef,
          mapOf("updatedAt" to FieldValue.serverTimestamp()),
        )
      }

      if (!existingEmailClaim.exists()) {
        currentPath = emailClaimRef.path
        batch.set(
          emailClaimRef,
          mapOf(
            "userId" to uid,
            "claimType" to "email",
            "schoolCode" to KuikenGeoDefaults.SCHOOL_CODE,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      } else {
        currentPath = emailClaimRef.path
        batch.update(
          emailClaimRef,
          mapOf("updatedAt" to FieldValue.serverTimestamp()),
        )
      }

      if (!userSnap.exists()) {
        currentPath = userRef.path
        val userCreateMap =
          mutableMapOf<String, Any>(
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
            "birthDate" to cleanBirthDate,
            "gender" to cleanGender,
            "schoolClass" to cleanClass,
            "teachingSubject" to cleanSubject,
            "iin" to cleanIin,
            "experienceYears" to cleanExp,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        if (linkedTeacherId != null && linkedTeacherId >= 0) {
          userCreateMap["linkedTeacherId"] = linkedTeacherId
        }
        batch.set(userRef, userCreateMap)
      } else {
        currentPath = userRef.path
        val userUpdateMap =
          mutableMapOf<String, Any>(
            "fullName" to cleanName,
            "login" to cleanLogin,
            "phone" to cleanPhone,
            "email" to cleanEmail,
            "passwordHash" to finalHash,
            "roleLabel" to cleanRole,
            "areaName" to cleanArea,
            "latitude" to finalLat,
            "longitude" to finalLng,
            "birthDate" to cleanBirthDate,
            "gender" to cleanGender,
            "schoolClass" to cleanClass,
            "teachingSubject" to cleanSubject,
            "iin" to cleanIin,
            "experienceYears" to cleanExp,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        if (linkedTeacherId != null && linkedTeacherId >= 0) {
          userUpdateMap["linkedTeacherId"] = linkedTeacherId
        }
        batch.update(userRef, userUpdateMap)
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

      if (!dirSnap.exists()) {
        currentPath = dirRef.path
        val dirCreateMap =
          mutableMapOf<String, Any>(
            "userId" to uid,
            "fullName" to cleanName,
            "login" to cleanLogin,
            "phone" to cleanPhone,
            "email" to cleanEmail,
            "roleLabel" to cleanRole,
            "areaName" to cleanArea,
            "schoolCode" to KuikenGeoDefaults.SCHOOL_CODE,
            "authMethod" to "google",
            "birthDate" to cleanBirthDate,
            "gender" to cleanGender,
            "schoolClass" to cleanClass,
            "teachingSubject" to cleanSubject,
            "iin" to cleanIin,
            "experienceYears" to cleanExp,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        if (linkedTeacherId != null && linkedTeacherId >= 0) {
          dirCreateMap["linkedTeacherId"] = linkedTeacherId
        }
        batch.set(dirRef, dirCreateMap)
      } else {
        currentPath = dirRef.path
        val dirUpdateMap =
          mutableMapOf<String, Any>(
            "fullName" to cleanName,
            "login" to cleanLogin,
            "phone" to cleanPhone,
            "email" to cleanEmail,
            "roleLabel" to cleanRole,
            "areaName" to cleanArea,
            "authMethod" to "google",
            "birthDate" to cleanBirthDate,
            "gender" to cleanGender,
            "schoolClass" to cleanClass,
            "teachingSubject" to cleanSubject,
            "iin" to cleanIin,
            "experienceYears" to cleanExp,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        if (linkedTeacherId != null && linkedTeacherId >= 0) {
          dirUpdateMap["linkedTeacherId"] = linkedTeacherId
        }
        batch.update(dirRef, dirUpdateMap)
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

  suspend fun deleteAllNonAdminCloudUsers(): Result<Int> {
    var currentPath = "user_directory"
    return try {
      val user = auth.currentUser ?: throw IllegalStateException("Authentication required.")
      check(user.isEmailVerified && user.email.equals(KuikenGeoDefaults.ADMIN_EMAIL, ignoreCase = true)) {
        "Only verified school admin can delete registered cloud users."
      }
      val adminUid = user.uid

      currentPath = "user_directory"
      val dirDocs =
        db.collection("user_directory")
          .whereEqualTo("schoolCode", KuikenGeoDefaults.SCHOOL_CODE)
          .get()
          .await()
          .documents

      currentPath = "map_pins"
      val pinDocs =
        db.collection("map_pins")
          .whereEqualTo("schoolCode", KuikenGeoDefaults.SCHOOL_CODE)
          .whereEqualTo("visibleOnMap", true)
          .get()
          .await()
          .documents

      currentPath = "registration_claims"
      val claimDocs =
        db.collection("registration_claims")
          .whereEqualTo("schoolCode", KuikenGeoDefaults.SCHOOL_CODE)
          .get()
          .await()
          .documents

      val targetUserIds =
        (dirDocs.map { it.id } + pinDocs.map { it.id })
          .filter { it.isNotBlank() && it != adminUid }
          .distinct()

      // Commit user doc deletions in batches (3 collections per user -> <= 120 users per 360-op batch)
      targetUserIds.chunked(120).forEach { chunk ->
        val batch = db.batch()
        chunk.forEach { targetUid ->
          batch.delete(db.collection("user_directory").document(targetUid))
          batch.delete(db.collection("map_pins").document(targetUid))
          batch.delete(db.collection("users").document(targetUid))
        }
        batch.commit().await()
      }

      val targetClaimRefs =
        claimDocs
          .filter { doc ->
            val ownerUid = doc.getString("userId")
            ownerUid.isNullOrBlank() || ownerUid != adminUid
          }
          .map { it.reference }

      targetClaimRefs.chunked(300).forEach { chunk ->
        val batch = db.batch()
        chunk.forEach { ref -> batch.delete(ref) }
        batch.commit().await()
      }

      Result.success(targetUserIds.size)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, currentPath)
      Result.failure(e)
    }
  }

  private fun claimDocId(claimType: String, normalizedValue: String): String =
    "${claimType}_${sha256Hex("${KuikenGeoDefaults.SCHOOL_CODE}:claim:$claimType:$normalizedValue")}"

  private fun sha256Hex(input: String): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }
  }

  private fun deterministicOffset(uid: String, axis: Int): Double {
    val hash = abs(uid.hashCode() + axis * 7919) % 100
    return ((hash - 50) / 100.0) * 0.0018
  }
}
