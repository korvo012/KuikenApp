package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

object IntentHelpers {
  fun dialPhone(context: Context, phone: String, errorMsg: String) {
    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
    launchSafe(context, intent, errorMsg)
  }

  fun sendEmail(context: Context, email: String, subject: String, errorMsg: String) {
    val intent =
      Intent(Intent.ACTION_SENDTO).apply {
        data = Uri.parse("mailto:")
        putExtra(Intent.EXTRA_EMAIL, arrayOf(email))
        putExtra(Intent.EXTRA_SUBJECT, subject)
      }
    launchSafe(context, intent, errorMsg)
  }

  fun openGeoMap(context: Context, geoUri: String, errorMsg: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(geoUri))
    if (!tryStart(context, intent)) {
      val fallback =
        Intent(
          Intent.ACTION_VIEW,
          Uri.parse("https://maps.google.com/?q=45.305234,55.169442"),
        )
      launchSafe(context, fallback, errorMsg)
    }
  }

  fun openUrlExternal(context: Context, url: String, errorMsg: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
    launchSafe(context, intent, errorMsg)
  }

  fun shareUrl(context: Context, title: String, url: String, errorMsg: String) {
    val sendIntent =
      Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, "$title\n$url")
      }
    val chooser = Intent.createChooser(sendIntent, title)
    launchSafe(context, chooser, errorMsg)
  }

  fun shareToFacebook(
    context: Context,
    postText: String,
    facebookPageUrl: String,
    copiedToastMsg: String,
    errorMsg: String,
  ) {
    runCatching {
      val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
      clipboard?.setPrimaryClip(ClipData.newPlainText("Kuiken School News", postText))
      Toast.makeText(context, copiedToastMsg, Toast.LENGTH_LONG).show()
    }

    val fbPackages = listOf("com.facebook.katana", "com.facebook.lite")
    for (pkg in fbPackages) {
      val directIntent =
        Intent(Intent.ACTION_SEND).apply {
          type = "text/plain"
          setPackage(pkg)
          putExtra(Intent.EXTRA_TEXT, postText)
        }
      if (tryStart(context, directIntent)) return
    }

    val sendIntent =
      Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, postText)
      }
    val chooser = Intent.createChooser(sendIntent, "Facebook")
    if (!tryStart(context, chooser)) {
      openUrlExternal(context, facebookPageUrl, errorMsg)
    }
  }

  private fun tryStart(context: Context, intent: Intent): Boolean =
    try {
      context.startActivity(intent)
      true
    } catch (_: Exception) {
      false
    }

  private fun launchSafe(context: Context, intent: Intent, errorMsg: String) {
    if (!tryStart(context, intent)) {
      Toast.makeText(context, errorMsg, Toast.LENGTH_SHORT).show()
    }
  }
}
