package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CommunityRepository
import com.example.data.NewsSocialRepository
import com.example.model.NewsSocialSummary
import com.example.model.UserRegistration
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class NewsSocialViewModel(
  private val socialRepository: NewsSocialRepository,
  communityRepository: CommunityRepository,
  private val currentUserId: String,
) : ViewModel() {

  val currentUserProfile: StateFlow<FirestoreStreamState<UserRegistration?>> =
    communityRepository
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
        Log.w(TAG, "Error observing user profile in NewsSocialViewModel", rootError)
        emit(FirestoreStreamState.Error(rootError.localizedMessage ?: "Failed to load profile"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = FirestoreStreamState.Loading,
      )

  val socialByNewsId: StateFlow<FirestoreStreamState<Map<String, NewsSocialSummary>>> =
    combine(
        socialRepository.observeSchoolLikes(),
        socialRepository.observeSchoolComments(),
      ) { likes, comments ->
        val likesByNews = likes.groupBy { it.newsId }
        val commentsByNews = comments.groupBy { it.newsId }
        val allKeys = (likesByNews.keys + commentsByNews.keys).distinct()
        val mapped =
          allKeys.associateWith { key ->
            val postLikes = likesByNews[key].orEmpty()
            val postComments = commentsByNews[key].orEmpty()
            NewsSocialSummary(
              likeCount = postLikes.size,
              likedByMe = postLikes.any { it.userId == currentUserId },
              likedByNames = postLikes.mapNotNull { it.authorName.takeIf { n -> n.isNotBlank() } },
              comments = postComments,
            )
          }
        FirestoreStreamState.Success(mapped) as FirestoreStreamState<Map<String, NewsSocialSummary>>
      }
      .flowOn(Dispatchers.Default)
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing news social interactions", rootError)
        emit(FirestoreStreamState.Error(rootError.localizedMessage ?: "Failed to load likes/comments"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = FirestoreStreamState.Loading,
      )

  private val _busyNewsKeys = MutableStateFlow<Set<String>>(emptySet())
  val busyNewsKeys: StateFlow<Set<String>> = _busyNewsKeys.asStateFlow()

  private val _isSubmittingComment = MutableStateFlow(false)
  val isSubmittingComment: StateFlow<Boolean> = _isSubmittingComment.asStateFlow()

  private val _actionError = MutableStateFlow<String?>(null)
  val actionError: StateFlow<String?> = _actionError.asStateFlow()

  fun clearActionError() {
    _actionError.value = null
  }

  fun toggleLike(newsKey: String, currentlyLiked: Boolean, fallbackDisplayName: String) {
    if (_busyNewsKeys.value.contains(newsKey)) return
    val profile = (currentUserProfile.value as? FirestoreStreamState.Success)?.data
    val authorName =
      profile?.fullName?.takeIf { it.isNotBlank() }
        ?: fallbackDisplayName.ifBlank { "Қатысушы" }

    viewModelScope.launch {
      _busyNewsKeys.update { it + newsKey }
      _actionError.value = null
      val result =
        socialRepository.toggleLike(
          newsId = newsKey,
          currentlyLiked = currentlyLiked,
          authorName = authorName,
        )
      if (result.isFailure) {
        _actionError.value =
          result.exceptionOrNull()?.localizedMessage ?: "Лайк сақтау сәтсіз болды"
      }
      _busyNewsKeys.update { it - newsKey }
    }
  }

  fun addComment(
    newsKey: String,
    text: String,
    fallbackDisplayName: String,
    fallbackRoleLabel: String,
    onSuccess: () -> Unit = {},
  ) {
    val cleanText = text.trim()
    if (cleanText.isEmpty() || _isSubmittingComment.value) return
    val profile = (currentUserProfile.value as? FirestoreStreamState.Success)?.data
    val authorName =
      profile?.fullName?.takeIf { it.isNotBlank() }
        ?: fallbackDisplayName.ifBlank { "Қатысушы" }
    val authorRole =
      profile?.roleLabel?.takeIf { it.isNotBlank() }
        ?: fallbackRoleLabel.ifBlank { "Қатысушы" }

    viewModelScope.launch {
      _isSubmittingComment.value = true
      _actionError.value = null
      val result =
        socialRepository.addComment(
          newsId = newsKey,
          authorName = authorName,
          authorRole = authorRole,
          text = cleanText,
        )
      _isSubmittingComment.value = false
      if (result.isSuccess) {
        onSuccess()
      } else {
        _actionError.value =
          result.exceptionOrNull()?.localizedMessage ?: "Пікір жіберу сәтсіз болды"
      }
    }
  }

  fun updateComment(commentId: String, newText: String, onSuccess: () -> Unit = {}) {
    val cleanText = newText.trim()
    if (cleanText.isEmpty() || _isSubmittingComment.value) return
    viewModelScope.launch {
      _isSubmittingComment.value = true
      _actionError.value = null
      val result = socialRepository.updateComment(commentId, cleanText)
      _isSubmittingComment.value = false
      if (result.isSuccess) {
        onSuccess()
      } else {
        _actionError.value =
          result.exceptionOrNull()?.localizedMessage ?: "Пікірді өңдеу сәтсіз болды"
      }
    }
  }

  fun deleteComment(commentId: String) {
    viewModelScope.launch {
      _actionError.value = null
      val result = socialRepository.deleteComment(commentId)
      if (result.isFailure) {
        _actionError.value =
          result.exceptionOrNull()?.localizedMessage ?: "Пікірді өшіру сәтсіз болды"
      }
    }
  }

  private companion object {
    const val TAG = "NewsSocialVM"
    const val STOP_TIMEOUT_MILLIS = 5000L
  }
}
