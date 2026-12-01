package com.example

import android.app.Application
import android.os.Build
import android.util.Log
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import java.util.concurrent.TimeUnit
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody

class KuikenApplication : Application(), ImageLoaderFactory {
  override fun newImageLoader(): ImageLoader {
    val headerInterceptor = Interceptor { chain ->
      val original = chain.request()
      val host = original.url.host.lowercase()
      val referer =
        when {
          host.contains("fbcdn") || host.contains("facebook") -> "https://www.facebook.com/"
          host.contains("kuikenmektep") -> "https://kuikenmektep.edu.kz/"
          else -> "${original.url.scheme}://${original.url.host}/"
        }
      val req =
        original
          .newBuilder()
          .header(
            "User-Agent",
            "Mozilla/5.0 (Linux; Android ${Build.VERSION.RELEASE}; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36",
          )
          .header("Accept", "image/avif,image/webp,image/apng,image/*,*/*;q=0.8")
          .header("Referer", referer)
          .build()
      try {
        val response = chain.proceed(req)
        val contentType = response.header("Content-Type")?.lowercase().orEmpty()
        if (
          response.isSuccessful &&
            (contentType.contains("text/html") ||
              contentType.contains("application/xhtml") ||
              contentType.contains("application/json"))
        ) {
          Log.w("KuikenImageLoader", "Non-image Content-Type ($contentType) for ${original.url}")
          response.close()
          return@Interceptor Response.Builder()
            .request(req)
            .protocol(Protocol.HTTP_1_1)
            .code(415)
            .message("Unsupported Media Type")
            .body("".toResponseBody("text/plain".toMediaType()))
            .build()
        }
        if (!response.isSuccessful) {
          Log.w("KuikenImageLoader", "Image HTTP ${response.code} for ${original.url}")
        }
        response
      } catch (e: Exception) {
        Log.w("KuikenImageLoader", "Image fetch failed for ${original.url}: ${e.message}")
        throw e
      }
    }

    val okHttpClient =
      OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .addInterceptor(headerInterceptor)
        .build()

    return ImageLoader.Builder(this)
      .okHttpClient(okHttpClient)
      .memoryCache { MemoryCache.Builder(this).maxSizePercent(0.25).build() }
      .diskCache {
        DiskCache.Builder()
          .directory(cacheDir.resolve("image_cache"))
          .maxSizePercent(0.03)
          .build()
      }
      .crossfade(true)
      .build()
  }
}
