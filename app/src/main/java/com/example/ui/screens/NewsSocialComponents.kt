package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.NewsSocialRepository
import com.example.model.NewsComment
import com.example.model.NewsSocialSummary
import com.example.ui.AppStrings
import com.google.firebase.auth.FirebaseUser
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val COMMENT_DATE_FORMATTER = SimpleDateFormat("dd.MM HH:mm", Locale.getDefault())

private fun formatCommentTimestamp(comment: NewsComment, justNowLabel: String): String {
  val date: Date = comment.createdAt?.toDate() ?: return justNowLabel
  return synchronized(COMMENT_DATE_FORMATTER) { COMMENT_DATE_FORMATTER.format(date) }
}

@Composable
internal fun NewsSocialAuthBar(
  currentUser: FirebaseUser?,
  displayName: String,
  roleLabel: String,
  strings: AppStrings,
  isSigningIn: Boolean,
  authError: String?,
  onDismissAuthError: () -> Unit,
  onSignInClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  if (currentUser == null) {
    Card(
      shape = MaterialTheme.shapes.large,
      colors =
        CardDefaults.cardColors(
          containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
        ),
      modifier = modifier.fillMaxWidth().testTag("news_social_auth_card"),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.LockOpen,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = strings.newsSocialSignInBannerTitle,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Text(
              text = strings.newsSocialSignInBannerSubtitle,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
            )
          }
        }
        if (!authError.isNullOrBlank()) {
          Surface(
            color = MaterialTheme.colorScheme.errorContainer,
            shape = MaterialTheme.shapes.small,
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = authError,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.weight(1f),
              )
              IconButton(
                onClick = onDismissAuthError,
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(
                  imageVector = Icons.Filled.Close,
                  contentDescription = strings.closePostBtn,
                  tint = MaterialTheme.colorScheme.onErrorContainer,
                  modifier = Modifier.size(16.dp),
                )
              }
            }
          }
        }
        Button(
          onClick = onSignInClick,
          enabled = !isSigningIn,
          modifier =
            Modifier.fillMaxWidth()
              .minimumInteractiveComponentSize()
              .testTag("news_social_sign_in_btn"),
        ) {
          if (isSigningIn) {
            CircularProgressIndicator(
              modifier = Modifier.size(16.dp),
              strokeWidth = 2.dp,
              color = MaterialTheme.colorScheme.onPrimary,
            )
            Spacer(modifier = Modifier.width(8.dp))
          }
          Text(
            text = strings.signInWithGoogleBtn,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  } else {
    Surface(
      shape = MaterialTheme.shapes.medium,
      color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
      modifier = modifier.fillMaxWidth().testTag("news_social_signed_in_pill"),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.VerifiedUser,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp),
        )
        val badgeText =
          if (roleLabel.isNotBlank()) "$displayName ($roleLabel)" else displayName
        Text(
          text = strings.newsSocialSignedInAs(badgeText),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onPrimaryContainer,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}

@Composable
internal fun NewsCardSocialCompactRow(
  summary: NewsSocialSummary,
  isSignedIn: Boolean,
  isBusyLike: Boolean,
  strings: AppStrings,
  likeTestTag: String,
  commentTestTag: String,
  onLikeClick: () -> Unit,
  onCommentClick: () -> Unit,
) {
  val likedColor = Color(0xFFD32F2F)
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Surface(
      onClick = { if (!isBusyLike) onLikeClick() },
      shape = RoundedCornerShape(50),
      color =
        if (summary.likedByMe) likedColor.copy(alpha = 0.12f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
      modifier = Modifier.minimumInteractiveComponentSize().testTag(likeTestTag),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        if (isBusyLike) {
          CircularProgressIndicator(
            modifier = Modifier.size(16.dp),
            strokeWidth = 2.dp,
            color = likedColor,
          )
        } else {
          Icon(
            imageVector =
              if (summary.likedByMe) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
            contentDescription = strings.newsSocialLikeLabel,
            tint =
              if (summary.likedByMe) likedColor else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
        }
        if (isSignedIn || summary.likeCount > 0) {
          Text(
            text = "${summary.likeCount}",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (summary.likedByMe) FontWeight.Bold else FontWeight.Medium,
            color =
              if (summary.likedByMe) likedColor else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    Surface(
      onClick = onCommentClick,
      shape = RoundedCornerShape(50),
      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
      modifier = Modifier.minimumInteractiveComponentSize().testTag(commentTestTag),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Icon(
          imageVector = Icons.Outlined.ChatBubbleOutline,
          contentDescription = strings.newsSocialCommentsLabel,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(18.dp),
        )
        if (isSignedIn || summary.comments.isNotEmpty()) {
          Text(
            text = "${summary.comments.size}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
internal fun NewsSocialSignInDialog(
  strings: AppStrings,
  isSigningIn: Boolean,
  errorMsg: String?,
  onSignInClick: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(text = strings.newsSocialSignInBannerTitle) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = strings.newsSocialSignInRequiredMsg,
          style = MaterialTheme.typography.bodyMedium,
        )
        if (!errorMsg.isNullOrBlank()) {
          Text(
            text = errorMsg,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = onSignInClick,
        enabled = !isSigningIn,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("news_signin_dialog_btn"),
      ) {
        if (isSigningIn) {
          CircularProgressIndicator(
            modifier = Modifier.size(16.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.onPrimary,
          )
          Spacer(modifier = Modifier.width(6.dp))
        }
        Text(text = strings.signInWithGoogleBtn)
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier =
          Modifier.minimumInteractiveComponentSize().testTag("news_signin_dialog_cancel_btn"),
      ) {
        Text(text = strings.cancelAction)
      }
    },
  )
}

@Composable
internal fun NewsPostSocialSection(
  newsKey: String,
  summary: NewsSocialSummary,
  currentUser: FirebaseUser?,
  isBusyLike: Boolean,
  isSubmittingComment: Boolean,
  socialError: String?,
  strings: AppStrings,
  onToggleLike: (currentlyLiked: Boolean) -> Unit,
  onRequireSignIn: () -> Unit,
  onAddComment: (text: String, onSuccess: () -> Unit) -> Unit,
  onUpdateComment: (commentId: String, newText: String, onSuccess: () -> Unit) -> Unit,
  onDeleteComment: (commentId: String) -> Unit,
  onDismissSocialError: () -> Unit,
) {
  val likedColor = Color(0xFFD32F2F)
  var commentDraft by rememberSaveable(newsKey) { mutableStateOf("") }
  var editingComment by remember { mutableStateOf<NewsComment?>(null) }
  var deletingComment by remember { mutableStateOf<NewsComment?>(null) }

  HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

  Column(
    modifier = Modifier.fillMaxWidth().testTag("news_detail_social_section"),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // Interactive Like action bar + liked summary
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      FilledTonalButton(
        onClick = {
          if (currentUser == null) onRequireSignIn()
          else if (!isBusyLike) onToggleLike(summary.likedByMe)
        },
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        modifier = Modifier.minimumInteractiveComponentSize().testTag("news_detail_like_btn"),
      ) {
        if (isBusyLike) {
          CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
        } else {
          Icon(
            imageVector =
              if (summary.likedByMe) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
            contentDescription = strings.newsSocialLikeLabel,
            tint = if (summary.likedByMe) likedColor else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text =
            if (summary.likeCount > 0) "${strings.newsSocialLikeLabel} (${summary.likeCount})"
            else strings.newsSocialLikeLabel,
          color = if (summary.likedByMe) likedColor else MaterialTheme.colorScheme.onSecondaryContainer,
        )
      }

      if (summary.likeCount > 0) {
        val namesPreview =
          remember(summary.likedByNames, summary.likeCount) {
            val top = summary.likedByNames.distinct().take(2)
            if (top.isEmpty()) strings.newsSocialLikedByPrefix(summary.likeCount)
            else if (summary.likeCount > top.size) {
              "${top.joinToString(", ")} +${summary.likeCount - top.size}"
            } else {
              top.joinToString(", ")
            }
          }
        Text(
          text = namesPreview,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.padding(start = 8.dp).weight(1f, fill = false),
        )
      }
    }

    if (!socialError.isNullOrBlank()) {
      Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = MaterialTheme.shapes.small,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = socialError,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.weight(1f),
          )
          IconButton(
            onClick = onDismissSocialError,
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = strings.closePostBtn,
              tint = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.size(16.dp),
            )
          }
        }
      }
    }

    Text(
      text =
        if (currentUser != null) "${strings.newsSocialCommentsLabel} (${summary.comments.size})"
        else strings.newsSocialCommentsLabel,
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.SemiBold,
    )

    if (currentUser == null) {
      Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = strings.newsSocialSignInRequiredMsg,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          OutlinedButton(
            onClick = onRequireSignIn,
            modifier =
              Modifier.fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("news_detail_signin_btn"),
          ) {
            Text(text = strings.signInWithGoogleBtn)
          }
        }
      }
    } else {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = commentDraft,
          onValueChange = { next ->
            if (next.length <= NewsSocialRepository.MAX_COMMENT_LENGTH) {
              commentDraft = next
            }
          },
          placeholder = { Text(text = strings.newsSocialCommentHint) },
          supportingText = {
            Text(
              text = "${commentDraft.length}/${NewsSocialRepository.MAX_COMMENT_LENGTH}",
              style = MaterialTheme.typography.labelSmall,
            )
          },
          maxLines = 4,
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier.weight(1f).testTag("news_comment_input"),
        )
        FilledTonalIconButton(
          onClick = {
            val trimmed = commentDraft.trim()
            if (trimmed.isNotEmpty() && !isSubmittingComment) {
              onAddComment(trimmed) { commentDraft = "" }
            }
          },
          enabled = commentDraft.trim().isNotEmpty() && !isSubmittingComment,
          modifier =
            Modifier.padding(bottom = 16.dp)
              .minimumInteractiveComponentSize()
              .testTag("news_comment_send_btn"),
        ) {
          if (isSubmittingComment) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
          } else {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Send,
              contentDescription = strings.newsSocialSendCommentBtn,
            )
          }
        }
      }

      if (summary.comments.isEmpty()) {
        Text(
          text = strings.newsSocialNoCommentsMsg,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(vertical = 4.dp),
        )
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          summary.comments.forEach { comment ->
            val isMine = comment.userId == currentUser.uid
            NewsCommentCard(
              comment = comment,
              isMine = isMine,
              strings = strings,
              onEditClick = { editingComment = comment },
              onDeleteClick = { deletingComment = comment },
            )
          }
        }
      }
    }
  }

  editingComment?.let { comment ->
    var editedText by rememberSaveable(comment.id) { mutableStateOf(comment.text) }
    AlertDialog(
      onDismissRequest = { editingComment = null },
      title = { Text(text = strings.newsSocialEditCommentTitle) },
      text = {
        OutlinedTextField(
          value = editedText,
          onValueChange = { next ->
            if (next.length <= NewsSocialRepository.MAX_COMMENT_LENGTH) {
              editedText = next
            }
          },
          supportingText = {
            Text("${editedText.length}/${NewsSocialRepository.MAX_COMMENT_LENGTH}")
          },
          maxLines = 5,
          modifier = Modifier.fillMaxWidth().testTag("news_edit_comment_input"),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            val clean = editedText.trim()
            if (clean.isNotEmpty()) {
              onUpdateComment(comment.id, clean) { editingComment = null }
            }
          },
          enabled = editedText.trim().isNotEmpty() && !isSubmittingComment,
          modifier =
            Modifier.minimumInteractiveComponentSize().testTag("news_edit_comment_save_btn"),
        ) {
          Text(text = strings.saveAction)
        }
      },
      dismissButton = {
        TextButton(
          onClick = { editingComment = null },
          modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
          Text(text = strings.cancelAction)
        }
      },
    )
  }

  deletingComment?.let { comment ->
    AlertDialog(
      onDismissRequest = { deletingComment = null },
      title = { Text(text = strings.newsSocialDeleteConfirmTitle) },
      text = {
        Text(
          text = comment.text,
          maxLines = 3,
          overflow = TextOverflow.Ellipsis,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onDeleteComment(comment.id)
            deletingComment = null
          },
          modifier =
            Modifier.minimumInteractiveComponentSize().testTag("news_delete_comment_confirm_btn"),
        ) {
          Text(text = strings.deleteAction)
        }
      },
      dismissButton = {
        TextButton(
          onClick = { deletingComment = null },
          modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
          Text(text = strings.cancelAction)
        }
      },
    )
  }
}

@Composable
private fun NewsCommentCard(
  comment: NewsComment,
  isMine: Boolean,
  strings: AppStrings,
  onEditClick: () -> Unit,
  onDeleteClick: () -> Unit,
) {
  Surface(
    color =
      if (isMine) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
      else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    shape = MaterialTheme.shapes.medium,
    modifier = Modifier.fillMaxWidth().testTag("news_comment_card_${comment.id}"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          val initial =
            comment.authorName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
          Box(
            modifier =
              Modifier.size(30.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = initial,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = comment.authorName,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              if (comment.authorRole.isNotBlank()) {
                Surface(
                  color = MaterialTheme.colorScheme.secondaryContainer,
                  shape = RoundedCornerShape(6.dp),
                ) {
                  Text(
                    text = comment.authorRole,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                  )
                }
              }
            }
            Text(
              text = formatCommentTimestamp(comment, strings.newsSocialJustNow),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        if (isMine) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = onEditClick,
              modifier =
                Modifier.minimumInteractiveComponentSize()
                  .testTag("news_comment_edit_${comment.id}"),
            ) {
              Icon(
                imageVector = Icons.Filled.Edit,
                contentDescription = strings.editAction,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
            }
            IconButton(
              onClick = onDeleteClick,
              modifier =
                Modifier.minimumInteractiveComponentSize()
                  .testTag("news_comment_delete_${comment.id}"),
            ) {
              Icon(
                imageVector = Icons.Filled.Delete,
                contentDescription = strings.deleteAction,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
      }

      Text(
        text = comment.text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}
