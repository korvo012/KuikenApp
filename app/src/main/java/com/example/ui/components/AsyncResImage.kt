package com.example.ui.components

import android.content.Context
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private object DownsampledDrawableCache {
  private val cache = LruCache<String, ImageBitmap>(16)

  fun get(key: String): ImageBitmap? = cache.get(key)

  fun decodeAndPut(context: Context, @DrawableRes resId: Int, targetMaxPx: Int, key: String): ImageBitmap? {
    cache.get(key)?.let { return it }
    return try {
      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      BitmapFactory.decodeResource(context.resources, resId, bounds)
      var sampleSize = 1
      val maxOrig = maxOf(bounds.outWidth, bounds.outHeight)
      if (maxOrig > targetMaxPx && targetMaxPx > 0) {
        while ((maxOrig / (sampleSize * 2)) >= targetMaxPx) {
          sampleSize *= 2
        }
      }
      val opts =
        BitmapFactory.Options().apply {
          inSampleSize = sampleSize
        }
      val bmp = BitmapFactory.decodeResource(context.resources, resId, opts) ?: return null
      bmp.asImageBitmap().also { cache.put(key, it) }
    } catch (_: Throwable) {
      null
    }
  }
}

@Composable
fun AsyncDrawableImage(
  @DrawableRes resId: Int,
  contentDescription: String?,
  targetMaxPx: Int,
  modifier: Modifier = Modifier,
  contentScale: ContentScale = ContentScale.Crop,
  placeholderColor: Color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
) {
  val context = LocalContext.current
  val cacheKey = "${resId}_$targetMaxPx"
  val cachedInitial = DownsampledDrawableCache.get(cacheKey)
  val bitmap by
    produceState(initialValue = cachedInitial, key1 = resId, key2 = targetMaxPx) {
      if (value == null) {
        value =
          withContext(Dispatchers.IO) {
            DownsampledDrawableCache.decodeAndPut(
              context = context.applicationContext,
              resId = resId,
              targetMaxPx = targetMaxPx,
              key = cacheKey,
            )
          }
      }
    }

  val loaded = bitmap
  if (loaded != null) {
    Image(
      bitmap = loaded,
      contentDescription = contentDescription,
      contentScale = contentScale,
      modifier = modifier,
    )
  } else {
    Box(modifier = modifier.background(placeholderColor))
  }
}
