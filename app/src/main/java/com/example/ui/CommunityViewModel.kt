package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CommunityRepository
import com.example.model.MapPin
import com.example.model.UserDirectoryEntry
import com.example.model.UserRegistration
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface FirestoreStreamState<out T> {
  data object Loading : FirestoreStreamState<Nothing>

  data class Success<T>(val data: T) : FirestoreStreamState<T>

  data class Error(val message: String) : FirestoreStreamState<Nothing>
}

sealed interface RegistrationActionState {
  data object Idle : RegistrationActionState

  data object Saving : RegistrationActionState

  data object Saved : RegistrationActionState

  data class Error(val message: String) : RegistrationActionState
}

class CommunityViewModel(
  private val repository: CommunityRepository,
  private val currentUserId: String,
  private val isVerifiedCloudAdmin: Boolean = false,
) : ViewModel() {

  val currentUserProfile: StateFlow<FirestoreStreamState<UserRegistration?>> =
    repository
      .observeCurrentUserRegistration(currentUserId)
      .map<UserRegistration?, FirestoreStreamState<UserRegistration?>> {
        FirestoreStreamState.Success(it)
      }
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing current user registration", rootError)
        emit(FirestoreStreamState.Error(rootError.localizedMessage ?: "Failed to load profile"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = FirestoreStreamState.Loading,
      )

  val mapPins: StateFlow<FirestoreStreamState<List<MapPin>>> =
    repository
      .observeMapPins()
      .map<List<MapPin>, FirestoreStreamState<List<MapPin>>> { FirestoreStreamState.Success(it) }
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing map pins", rootError)
        emit(FirestoreStreamState.Error(rootError.localizedMessage ?: "Failed to load map pins"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = FirestoreStreamState.Loading,
      )

  val userDirectory: StateFlow<FirestoreStreamState<List<UserDirectoryEntry>>> =
    if (!isVerifiedCloudAdmin) {
      MutableStateFlow<FirestoreStreamState<List<UserDirectoryEntry>>>(
        FirestoreStreamState.Success(emptyList())
      ).asStateFlow()
    } else {
      repository
        .observeUserDirectory()
        .map<List<UserDirectoryEntry>, FirestoreStreamState<List<UserDirectoryEntry>>> {
          FirestoreStreamState.Success(it)
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val rootError = firestoreError ?: error
          Log.w(TAG, "Error observing user directory", rootError)
          emit(FirestoreStreamState.Error(rootError.localizedMessage ?: "Failed to load user directory"))
        }
        .stateIn(
          scope = viewModelScope,
          started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
          initialValue = FirestoreStreamState.Loading,
        )
    }

  private val _actionState = MutableStateFlow<RegistrationActionState>(RegistrationActionState.Idle)
  val actionState: StateFlow<RegistrationActionState> = _actionState.asStateFlow()

  fun saveRegistration(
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
    birthDate: String = "",
    gender: String = "",
    schoolClass: String = "",
    teachingSubject: String = "",
    iin: String = "",
    experienceYears: String = "",
    linkedTeacherId: Int? = null,
  ) {
    viewModelScope.launch {
      _actionState.value = RegistrationActionState.Saving
      val result =
        repository.saveRegistration(
          userId = currentUserId,
          fullName = fullName,
          login = login,
          phone = phone,
          email = email,
          rawPassword = rawPassword,
          existingPasswordHash = existingPasswordHash,
          roleLabel = roleLabel,
          areaName = areaName,
          baseLatitude = baseLatitude,
          baseLongitude = baseLongitude,
          birthDate = birthDate,
          gender = gender,
          schoolClass = schoolClass,
          teachingSubject = teachingSubject,
          iin = iin,
          experienceYears = experienceYears,
          linkedTeacherId = linkedTeacherId,
        )
      _actionState.value =
        if (result.isSuccess) {
          RegistrationActionState.Saved
        } else {
          RegistrationActionState.Error(
            result.exceptionOrNull()?.localizedMessage ?: "Failed to save registration"
          )
        }
    }
  }

  fun resetActionState() {
    _actionState.value = RegistrationActionState.Idle
  }

  fun deleteAllNonAdminCloudUsers(onComplete: (Result<Int>) -> Unit = {}) {
    if (!isVerifiedCloudAdmin) {
      onComplete(Result.success(0))
      return
    }
    viewModelScope.launch {
      val res = repository.deleteAllNonAdminCloudUsers()
      onComplete(res)
    }
  }

  private companion object {
    const val TAG = "CommunityVM"
    const val STOP_TIMEOUT_MILLIS = 5000L
  }
}
