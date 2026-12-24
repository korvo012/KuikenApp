package com.example.notifications

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.model.QmzhReviewStatus

object QmzhReviewNotifier {
  const val CHANNEL_ID = "kuiken_qmzh_reviews"

  fun createNotificationChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
      val soundUri = runCatching { RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION) }.getOrNull()
      val audioAttrs =
        AudioAttributes.Builder()
          .setUsage(AudioAttributes.USAGE_NOTIFICATION)
          .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
          .build()
      val channel =
        NotificationChannel(
            CHANNEL_ID,
            "ҚМЖ тексеру хабарландырулары",
            NotificationManager.IMPORTANCE_HIGH,
          )
          .apply {
            description = "Завуч ҚМЖ-ны тексерген кезде дыбысты хабарландыру жібереді"
            enableVibration(true)
            setShowBadge(true)
            if (soundUri != null) {
              setSound(soundUri, audioAttrs)
            }
            lockscreenVisibility = Notification.VISIBILITY_PRIVATE
          }
      runCatching { manager?.createNotificationChannel(channel) }
    }
  }

  fun hasNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }

  fun notifyReviewed(
    context: Context,
    submissionId: String,
    topic: String,
    className: String,
    status: QmzhReviewStatus,
    comment: String,
  ) {
    if (status == QmzhReviewStatus.PENDING) return
    if (!hasNotificationPermission(context)) return
    createNotificationChannel(context)

    val title =
      when (status) {
        QmzhReviewStatus.APPROVED -> "ҚМЖ тексерілді ✓"
        QmzhReviewStatus.NEEDS_REVISION -> "ҚМЖ-да ескерту бар!"
        QmzhReviewStatus.PENDING -> return
      }
    val statusPhrase =
      when (status) {
        QmzhReviewStatus.APPROVED -> "Қабылданды"
        QmzhReviewStatus.NEEDS_REVISION -> "Түзету қажет"
        QmzhReviewStatus.PENDING -> return
      }
    val label = listOf(className, topic).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { "ҚМЖ" }
    val body =
      if (comment.isNotBlank()) "$label — $statusPhrase. Завуч пікірі: $comment"
      else "$label — $statusPhrase."

    val openIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra(MainActivity.EXTRA_OPEN_PROFILE_TAB, 4)
      }
    val notifId = 8800 + (submissionId.hashCode() and 0x0FFF)
    val pendingIntent =
      PendingIntent.getActivity(
        context,
        notifId,
        openIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
    val notification =
      NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_launcher_foreground)
        .setContentTitle(title)
        .setContentText(body)
        .setStyle(NotificationCompat.BigTextStyle().bigText(body))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setCategory(NotificationCompat.CATEGORY_MESSAGE)
        .setSound(soundUri)
        .setDefaults(NotificationCompat.DEFAULT_SOUND or NotificationCompat.DEFAULT_VIBRATE)
        .setAutoCancel(true)
        .setContentIntent(pendingIntent)
        .build()

    runCatching {
      NotificationManagerCompat.from(context).notify(notifId, notification)
    }
  }
}
