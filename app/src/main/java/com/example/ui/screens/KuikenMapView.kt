package com.example.ui.screens

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.model.KuikenGeoDefaults
import com.example.model.MapPin
import com.example.ui.AppStrings
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapType
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.sinh
import kotlin.math.tan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

enum class MapLayerMode {
  STREET,
  SATELLITE,
}

internal fun isLikelyGoogleMapsApiKey(rawKey: String): Boolean {
  val key = rawKey.trim()
  return key.startsWith("AIza") && key.length >= 30 && key.none { it.isWhitespace() }
}

internal object WebMercatorMath {
  fun lonToWorldX(lng: Double, zoom: Int): Double {
    val n = (1 shl zoom).toDouble()
    return ((lng + 180.0) / 360.0) * n
  }

  fun latToWorldY(lat: Double, zoom: Int): Double {
    val n = (1 shl zoom).toDouble()
    val clamped = lat.coerceIn(-85.05112878, 85.05112878)
    val rad = Math.toRadians(clamped)
    return (1.0 - ln(tan(rad) + 1.0 / cos(rad)) / PI) / 2.0 * n
  }

  fun worldXToLon(worldX: Double, zoom: Int): Double {
    val n = (1 shl zoom).toDouble()
    return (worldX / n) * 360.0 - 180.0
  }

  fun worldYToLat(worldY: Double, zoom: Int): Double {
    val n = (1 shl zoom).toDouble()
    val yNorm = PI * (1.0 - 2.0 * worldY / n)
    return Math.toDegrees(atan(sinh(yNorm))).coerceIn(-85.05112878, 85.05112878)
  }
}

internal object MapTileCache {
  private const val RETRY_COOLDOWN_MS = 8_000L

  private val client =
    OkHttpClient.Builder()
      .connectTimeout(5, TimeUnit.SECONDS)
      .readTimeout(6, TimeUnit.SECONDS)
      .followRedirects(true)
      .build()

  private val cache = LruCache<String, ImageBitmap>(128)
  private val cooldownUntilMs = ConcurrentHashMap<String, Long>()
  private val inFlightKeys = Collections.synchronizedSet(mutableSetOf<String>())

  fun getCached(key: String): ImageBitmap? = cache.get(key)

  fun clearCooldowns() {
    cooldownUntilMs.clear()
  }

  internal fun tileUrls(mode: MapLayerMode, zoom: Int, x: Int, y: Int): List<String> =
    when (mode) {
      MapLayerMode.STREET ->
        listOf(
          "https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/$zoom/$y/$x",
          "https://basemaps.cartocdn.com/rastertiles/voyager/$zoom/$x/$y.png",
          "https://tile.openstreetmap.org/$zoom/$x/$y.png",
        )
      MapLayerMode.SATELLITE ->
        listOf(
          "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/$zoom/$y/$x",
          "https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/$zoom/$y/$x",
        )
    }

  suspend fun fetchTile(mode: MapLayerMode, zoom: Int, x: Int, y: Int): Boolean {
    val key = "${mode.name}/$zoom/$x/$y"
    if (cache.get(key) != null) return false
    val blockedUntil = cooldownUntilMs[key] ?: 0L
    if (System.currentTimeMillis() < blockedUntil) return false
    if (!inFlightKeys.add(key)) return false

    return withContext(Dispatchers.IO) {
      try {
        for (url in tileUrls(mode, zoom, x, y)) {
          try {
            val request =
              Request.Builder()
                .url(url)
                .header(
                  "User-Agent",
                  "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36",
                )
                .header("Accept", "image/webp,image/png,image/jpeg,image/*;q=0.8")
                .build()
            client.newCall(request).execute().use { response ->
              if (!response.isSuccessful) return@use
              val bytes = response.body?.bytes() ?: return@use
              if (bytes.isEmpty()) return@use
              val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@use
              cache.put(key, bmp.asImageBitmap())
              cooldownUntilMs.remove(key)
              return@withContext true
            }
          } catch (_: Exception) {
            // Try next CDN provider
          }
        }
        cooldownUntilMs[key] = System.currentTimeMillis() + RETRY_COOLDOWN_MS
        false
      } finally {
        inFlightKeys.remove(key)
      }
    }
  }
}

@Composable
fun SafeMapCard(
  schoolTitle: String,
  schoolAddress: String,
  pins: List<MapPin>,
  focusLat: Double,
  focusLng: Double,
  focusNonce: Long,
  strings: AppStrings,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val hasValidMapsKey = remember { isLikelyGoogleMapsApiKey(BuildConfig.MAPS_API_KEY) }
  val playServicesOk =
    remember(context) {
      try {
        GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context) ==
          ConnectionResult.SUCCESS
      } catch (_: Throwable) {
        false
      }
    }
  var layerMode by remember { mutableStateOf(MapLayerMode.STREET) }

  Card(
    modifier = modifier.testTag("kuiken_map_card"),
    shape = MaterialTheme.shapes.large,
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      if (hasValidMapsKey && playServicesOk) {
        NativeGoogleMapView(
          schoolTitle = schoolTitle,
          schoolAddress = schoolAddress,
          pins = pins,
          focusLat = focusLat,
          focusLng = focusLng,
          focusNonce = focusNonce,
          layerMode = layerMode,
          modifier = Modifier.fillMaxSize(),
        )
      } else {
        NativeComposeTileMapView(
          schoolTitle = schoolTitle,
          schoolAddress = schoolAddress,
          pins = pins,
          focusLat = focusLat,
          focusLng = focusLng,
          focusNonce = focusNonce,
          layerMode = layerMode,
          strings = strings,
          modifier = Modifier.fillMaxSize(),
        )
      }

      // Live status badge (top-start)
      Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        shape = RoundedCornerShape(50),
        tonalElevation = 2.dp,
        modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Surface(
            color = Color(0xFF16A34A),
            shape = CircleShape,
            modifier = Modifier.size(8.dp),
          ) {}
          Text(
            text = "${strings.liveMapBadge} (${pins.size})",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }

      // Layer switch chip (top-end)
      Surface(
        onClick = {
          layerMode =
            if (layerMode == MapLayerMode.STREET) MapLayerMode.SATELLITE else MapLayerMode.STREET
        },
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        shape = RoundedCornerShape(50),
        tonalElevation = 2.dp,
        modifier =
          Modifier.align(Alignment.TopEnd)
            .padding(10.dp)
            .testTag("map_layer_toggle_btn"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          Icon(
            imageVector =
              if (layerMode == MapLayerMode.STREET) Icons.Filled.Layers else Icons.Filled.Map,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(15.dp),
          )
          Text(
            text =
              if (layerMode == MapLayerMode.STREET) strings.satelliteLayerLabel
              else strings.streetLayerLabel,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }

      // Exact coordinate chip (bottom-start)
      Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.align(Alignment.BottomStart).padding(8.dp),
      ) {
        Text(
          text = strings.schoolCoordsLabel,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
      }
    }
  }
}

@Composable
private fun NativeGoogleMapView(
  schoolTitle: String,
  schoolAddress: String,
  pins: List<MapPin>,
  focusLat: Double,
  focusLng: Double,
  focusNonce: Long,
  layerMode: MapLayerMode,
  modifier: Modifier = Modifier,
) {
  val schoolLatLng = remember { LatLng(KuikenGeoDefaults.SCHOOL_LAT, KuikenGeoDefaults.SCHOOL_LNG) }
  val cameraPositionState =
    rememberCameraPositionState {
      position = CameraPosition.fromLatLngZoom(schoolLatLng, 15.2f)
    }

  LaunchedEffect(focusNonce) {
    if (focusNonce > 0L) {
      cameraPositionState.animate(
        CameraUpdateFactory.newLatLngZoom(LatLng(focusLat, focusLng), 16.0f)
      )
    }
  }

  GoogleMap(
    modifier = modifier,
    cameraPositionState = cameraPositionState,
    properties =
      MapProperties(
        mapType = if (layerMode == MapLayerMode.SATELLITE) MapType.HYBRID else MapType.NORMAL
      ),
    uiSettings =
      MapUiSettings(
        zoomControlsEnabled = true,
        compassEnabled = true,
        myLocationButtonEnabled = false,
      ),
  ) {
    val schoolMarkerState = remember { MarkerState(position = schoolLatLng) }
    Marker(
      state = schoolMarkerState,
      title = schoolTitle,
      snippet = schoolAddress,
      icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE),
    )

    pins.forEach { pin ->
      key(pin.userId) {
        val pinLatLng = LatLng(pin.latitude, pin.longitude)
        val pinState =
          remember(pin.userId, pin.latitude, pin.longitude) { MarkerState(position = pinLatLng) }
        Marker(
          state = pinState,
          title = pin.fullName,
          snippet = "@${pin.login} • ${pin.roleLabel} • ${pin.areaName}",
          icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_ORANGE),
        )
      }
    }
  }
}

@Composable
private fun NativeComposeTileMapView(
  schoolTitle: String,
  schoolAddress: String,
  pins: List<MapPin>,
  focusLat: Double,
  focusLng: Double,
  focusNonce: Long,
  layerMode: MapLayerMode,
  strings: AppStrings,
  modifier: Modifier = Modifier,
) {
  var centerLat by remember { mutableDoubleStateOf(KuikenGeoDefaults.SCHOOL_LAT) }
  var centerLng by remember { mutableDoubleStateOf(KuikenGeoDefaults.SCHOOL_LNG) }
  var zoom by remember { mutableIntStateOf(15) }
  var pinchRatio by remember { mutableFloatStateOf(1f) }
  var canvasSize by remember { mutableStateOf(IntSize.Zero) }
  var tileVersion by remember { mutableIntStateOf(0) }
  var retryNonce by remember { mutableIntStateOf(0) }
  var activeFetchCount by remember { mutableIntStateOf(0) }
  var selectedLabel by remember(schoolTitle, schoolAddress) {
    mutableStateOf("$schoolTitle • $schoolAddress")
  }

  val tileScope = rememberCoroutineScope()
  val tilePx = with(LocalDensity.current) { 256.dp.toPx() }
  val schoolPinColor = Color(0xFF1A4B8C)
  val userPinColor = Color(0xFFEA580C)
  val isSatellite = layerMode == MapLayerMode.SATELLITE
  val fallbackBg =
    if (isSatellite) Color(0xFF1E293B) else Color(0xFFEEF2F6)
  val roadPrimaryColor =
    if (isSatellite) Color(0xFF64748B).copy(alpha = 0.36f) else Color(0xFFFDFDFE)
  val roadOutlineColor =
    if (isSatellite) Color(0xFF334155).copy(alpha = 0.5f) else Color(0xFFCBD5E1)
  val campusColor =
    if (isSatellite) Color(0xFF0F766E).copy(alpha = 0.35f) else Color(0xFFD1FAE5)
  val buildingColor =
    if (isSatellite) Color(0xFF3B82F6).copy(alpha = 0.45f) else Color(0xFFBFDBFE)
  val gridColor =
    if (isSatellite) Color.White.copy(alpha = 0.12f) else Color(0xFFCBD5E1).copy(alpha = 0.45f)

  LaunchedEffect(focusNonce, focusLat, focusLng) {
    if (focusNonce > 0L) {
      centerLat = focusLat
      centerLng = focusLng
      zoom = zoom.coerceAtLeast(15)
      val matchedPin =
        pins.firstOrNull { hypot(it.latitude - focusLat, it.longitude - focusLng) < 0.0005 }
      selectedLabel =
        if (matchedPin != null) {
          "${matchedPin.fullName} (@${matchedPin.login}) • ${matchedPin.roleLabel} • ${matchedPin.areaName}"
        } else {
          "$schoolTitle • $schoolAddress"
        }
    }
  }

  // Trigger persistent tile fetches on tileScope so panning never cancels in-flight downloads.
  LaunchedEffect(centerLat, centerLng, zoom, layerMode, canvasSize, retryNonce) {
    if (canvasSize.width <= 0 || canvasSize.height <= 0) return@LaunchedEffect
    val n = 1 shl zoom
    val cX = WebMercatorMath.lonToWorldX(centerLng, zoom)
    val cY = WebMercatorMath.latToWorldY(centerLat, zoom)
    val halfTilesX = canvasSize.width / (2f * tilePx)
    val halfTilesY = canvasSize.height / (2f * tilePx)

    val minX = floor(cX - halfTilesX).toInt()
    val maxX = floor(cX + halfTilesX).toInt()
    val minY = floor(cY - halfTilesY).toInt().coerceIn(0, n - 1)
    val maxY = floor(cY + halfTilesY).toInt().coerceIn(0, n - 1)

    for (tx in minX..maxX) {
      val wrappedX = ((tx % n) + n) % n
      for (ty in minY..maxY) {
        val key = "${layerMode.name}/$zoom/$wrappedX/$ty"
        if (MapTileCache.getCached(key) == null) {
          tileScope.launch {
            activeFetchCount++
            try {
              if (MapTileCache.fetchTile(layerMode, zoom, wrappedX, ty)) {
                tileVersion++
              }
            } finally {
              activeFetchCount = (activeFetchCount - 1).coerceAtLeast(0)
            }
          }
        }
      }
    }
  }

  Box(modifier = modifier) {
    val reusableHighwayPath = remember { Path() }
    Canvas(
      modifier =
        Modifier.fillMaxSize()
          .onSizeChanged { canvasSize = it }
          .pointerInput(zoom, tilePx) {
            detectTransformGestures { _, pan, zoomChange, _ ->
              if (pan != Offset.Zero) {
                val cX = WebMercatorMath.lonToWorldX(centerLng, zoom) - (pan.x / tilePx)
                val cY = WebMercatorMath.latToWorldY(centerLat, zoom) - (pan.y / tilePx)
                val n = (1 shl zoom).toDouble()
                centerLng = WebMercatorMath.worldXToLon(((cX % n) + n) % n, zoom)
                centerLat = WebMercatorMath.worldYToLat(cY.coerceIn(0.0, n), zoom)
              }
              if (zoomChange != 1f) {
                val updatedRatio = pinchRatio * zoomChange
                if (updatedRatio >= 1.65f && zoom < 18) {
                  zoom++
                  pinchRatio = 1f
                } else if (updatedRatio <= 0.6f && zoom > 10) {
                  zoom--
                  pinchRatio = 1f
                } else {
                  pinchRatio = updatedRatio.coerceIn(0.55f, 1.75f)
                }
              }
            }
          }
          .pointerInput(zoom, tilePx) {
            detectDragGestures { change, dragAmount ->
              change.consume()
              val cX = WebMercatorMath.lonToWorldX(centerLng, zoom) - (dragAmount.x / tilePx)
              val cY = WebMercatorMath.latToWorldY(centerLat, zoom) - (dragAmount.y / tilePx)
              val n = (1 shl zoom).toDouble()
              centerLng = WebMercatorMath.worldXToLon(((cX % n) + n) % n, zoom)
              centerLat = WebMercatorMath.worldYToLat(cY.coerceIn(0.0, n), zoom)
            }
          }
          .pointerInput(pins, centerLat, centerLng, zoom, tilePx, schoolTitle, schoolAddress) {
            detectTapGestures { tapOffset ->
              val w = size.width.toFloat()
              val h = size.height.toFloat()
              val cX = WebMercatorMath.lonToWorldX(centerLng, zoom)
              val cY = WebMercatorMath.latToWorldY(centerLat, zoom)

              fun toScreen(lat: Double, lng: Double): Offset =
                Offset(
                  x = w / 2f + ((WebMercatorMath.lonToWorldX(lng, zoom) - cX) * tilePx).toFloat(),
                  y = h / 2f + ((WebMercatorMath.latToWorldY(lat, zoom) - cY) * tilePx).toFloat(),
                )

              val hitPin =
                pins.firstOrNull { pin ->
                  val pt = toScreen(pin.latitude, pin.longitude)
                  hypot(pt.x - tapOffset.x, pt.y - tapOffset.y) <= 44f
                }
              if (hitPin != null) {
                selectedLabel =
                  "${hitPin.fullName} (@${hitPin.login}) • ${hitPin.roleLabel} • ${hitPin.areaName}"
              } else {
                val schoolPt = toScreen(KuikenGeoDefaults.SCHOOL_LAT, KuikenGeoDefaults.SCHOOL_LNG)
                if (hypot(schoolPt.x - tapOffset.x, schoolPt.y - tapOffset.y) <= 52f) {
                  selectedLabel = "$schoolTitle • $schoolAddress"
                }
              }
            }
          }
    ) {
      // Read tileVersion so Canvas redraws immediately as raster tiles arrive
      @Suppress("UNUSED_VARIABLE")
      val currentTileRev = tileVersion

      drawRect(fallbackBg)

      val n = 1 shl zoom
      val cX = WebMercatorMath.lonToWorldX(centerLng, zoom)
      val cY = WebMercatorMath.latToWorldY(centerLat, zoom)

      fun latLngToScreen(lat: Double, lng: Double): Offset =
        Offset(
          x = size.width / 2f + ((WebMercatorMath.lonToWorldX(lng, zoom) - cX) * tilePx).toFloat(),
          y = size.height / 2f + ((WebMercatorMath.latToWorldY(lat, zoom) - cY) * tilePx).toFloat(),
        )

      // Vector backdrop of Beyneu / Kuiken school campus so panning always moves real geometry
      drawBeyneuVectorBackdrop(
        schoolPt = latLngToScreen(KuikenGeoDefaults.SCHOOL_LAT, KuikenGeoDefaults.SCHOOL_LNG),
        zoom = zoom,
        campusColor = campusColor,
        buildingColor = buildingColor,
        roadOutlineColor = roadOutlineColor,
        roadPrimaryColor = roadPrimaryColor,
        reusablePath = reusableHighwayPath,
      )

      val halfTilesX = size.width / (2f * tilePx)
      val halfTilesY = size.height / (2f * tilePx)

      val minX = floor(cX - halfTilesX).toInt()
      val maxX = floor(cX + halfTilesX).toInt()
      val minY = floor(cY - halfTilesY).toInt().coerceIn(0, n - 1)
      val maxY = floor(cY + halfTilesY).toInt().coerceIn(0, n - 1)

      val drawSize = IntSize(tilePx.roundToInt() + 1, tilePx.roundToInt() + 1)

      for (tx in minX..maxX) {
        val wrappedX = ((tx % n) + n) % n
        val dstX = (size.width / 2f + ((tx - cX) * tilePx)).roundToInt()
        for (ty in minY..maxY) {
          val dstY = (size.height / 2f + ((ty - cY) * tilePx)).roundToInt()
          val tileBitmap = MapTileCache.getCached("${layerMode.name}/$zoom/$wrappedX/$ty")
          if (tileBitmap != null) {
            drawImage(
              image = tileBitmap,
              dstOffset = IntOffset(dstX, dstY),
              dstSize = drawSize,
            )
          } else {
            drawRect(
              color = gridColor,
              topLeft = Offset(dstX.toFloat(), dstY.toFloat()),
              size = Size(tilePx, tilePx),
              style = Stroke(width = 1f),
            )
          }
        }
      }

      // Draw registered user pins
      pins.forEach { pin ->
        val pt = latLngToScreen(pin.latitude, pin.longitude)
        drawCircle(color = Color.White, radius = 15f, center = pt)
        drawCircle(color = userPinColor, radius = 11f, center = pt)
      }

      // Draw primary Kuiken school pin
      val schoolPt = latLngToScreen(KuikenGeoDefaults.SCHOOL_LAT, KuikenGeoDefaults.SCHOOL_LNG)
      drawCircle(color = schoolPinColor.copy(alpha = 0.24f), radius = 34f, center = schoolPt)
      drawCircle(color = Color.White, radius = 18f, center = schoolPt)
      drawCircle(color = schoolPinColor, radius = 13f, center = schoolPt)
    }

    // Selected pin / school callout pill (just below live status badge)
    Surface(
      color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
      shape = RoundedCornerShape(12.dp),
      tonalElevation = 2.dp,
      modifier =
        Modifier.align(Alignment.TopStart)
          .padding(start = 10.dp, end = 10.dp, top = 48.dp),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (activeFetchCount > 0) {
          CircularProgressIndicator(
            modifier = Modifier.size(14.dp),
            strokeWidth = 2.dp,
          )
        }
        Text(
          text = selectedLabel,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    // Zoom, Reload & Recenter Controls (bottom-end)
    Surface(
      color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
      shape = RoundedCornerShape(14.dp),
      tonalElevation = 3.dp,
      modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(
          onClick = { zoom = (zoom + 1).coerceAtMost(18) },
          modifier = Modifier.size(38.dp).testTag("map_zoom_in_btn"),
        ) {
          Icon(
            imageVector = Icons.Filled.Add,
            contentDescription = "Zoom in",
            modifier = Modifier.size(18.dp),
          )
        }
        IconButton(
          onClick = { zoom = (zoom - 1).coerceAtLeast(10) },
          modifier = Modifier.size(38.dp).testTag("map_zoom_out_btn"),
        ) {
          Icon(
            imageVector = Icons.Filled.Remove,
            contentDescription = "Zoom out",
            modifier = Modifier.size(18.dp),
          )
        }
        IconButton(
          onClick = {
            MapTileCache.clearCooldowns()
            retryNonce++
          },
          modifier = Modifier.size(38.dp).testTag("map_reload_tiles_btn"),
        ) {
          Icon(
            imageVector = Icons.Filled.Refresh,
            contentDescription = strings.mapReloadTilesBtn,
            modifier = Modifier.size(18.dp),
          )
        }
        IconButton(
          onClick = {
            centerLat = KuikenGeoDefaults.SCHOOL_LAT
            centerLng = KuikenGeoDefaults.SCHOOL_LNG
            zoom = 15
            pinchRatio = 1f
            selectedLabel = "$schoolTitle • $schoolAddress"
          },
          modifier = Modifier.size(38.dp).testTag("map_recenter_btn"),
        ) {
          Icon(
            imageVector = Icons.Filled.MyLocation,
            contentDescription = schoolTitle,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}

private fun DrawScope.drawBeyneuVectorBackdrop(
  schoolPt: Offset,
  zoom: Int,
  campusColor: Color,
  buildingColor: Color,
  roadOutlineColor: Color,
  roadPrimaryColor: Color,
  reusablePath: Path,
) {
  val scale = (1 shl (zoom - 15).coerceIn(-3, 3)).toFloat()
  val unit = 56f * scale.coerceIn(0.25f, 4f)

  // School campus grounds & U-shaped Kuiken school building footprint
  drawRoundRect(
    color = campusColor,
    topLeft = Offset(schoolPt.x - unit * 1.1f, schoolPt.y - unit * 0.9f),
    size = Size(unit * 2.2f, unit * 1.8f),
    cornerRadius = CornerRadius(14f, 14f),
  )
  drawRoundRect(
    color = buildingColor,
    topLeft = Offset(schoolPt.x - unit * 0.52f, schoolPt.y - unit * 0.36f),
    size = Size(unit * 1.04f, unit * 0.72f),
    cornerRadius = CornerRadius(8f, 8f),
  )

  // Beyneu local streets around Shagyry 1
  val h1Y = schoolPt.y + unit * 1.15f
  val h2Y = schoolPt.y - unit * 1.15f
  val v1X = schoolPt.x - unit * 1.45f
  val v2X = schoolPt.x + unit * 1.45f
  reusablePath.rewind()
  reusablePath.moveTo(schoolPt.x - unit * 7f, schoolPt.y + unit * 2.9f)
  reusablePath.lineTo(schoolPt.x + unit * 7f, schoolPt.y - unit * 3.1f)

  drawPath(
    path = reusablePath,
    color = roadOutlineColor,
    style = Stroke(width = 16f, cap = StrokeCap.Round),
  )
  drawPath(
    path = reusablePath,
    color = roadPrimaryColor,
    style = Stroke(width = 12f, cap = StrokeCap.Round),
  )

  fun drawStreetSegment(start: Offset, end: Offset) {
    drawLine(color = roadOutlineColor, start = start, end = end, strokeWidth = 10f, cap = StrokeCap.Round)
    drawLine(color = roadPrimaryColor, start = start, end = end, strokeWidth = 7f, cap = StrokeCap.Round)
  }

  drawStreetSegment(Offset(schoolPt.x - unit * 6f, h1Y), Offset(schoolPt.x + unit * 6f, h1Y))
  drawStreetSegment(Offset(schoolPt.x - unit * 6f, h2Y), Offset(schoolPt.x + unit * 6f, h2Y))
  drawStreetSegment(Offset(v1X, schoolPt.y - unit * 5f), Offset(v1X, schoolPt.y + unit * 5f))
  drawStreetSegment(Offset(v2X, schoolPt.y - unit * 5f), Offset(v2X, schoolPt.y + unit * 5f))
}

@Composable
fun FullScreenMapDialog(
  schoolTitle: String,
  schoolAddress: String,
  pins: List<MapPin>,
  focusLat: Double,
  focusLng: Double,
  strings: AppStrings,
  onOpenExternalMap: (() -> Unit)? = null,
  onDismiss: () -> Unit,
) {
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(modifier = Modifier.fillMaxSize()) {
      Column(modifier = Modifier.fillMaxSize()) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = strings.mapSectionTitle,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f).padding(end = 8.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            if (onOpenExternalMap != null) {
              IconButton(
                onClick = onOpenExternalMap,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("fullscreen_external_map_btn"),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                  contentDescription = strings.openInGoogleMaps,
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
            }
            OutlinedButton(
              onClick = onDismiss,
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(Icons.Filled.Close, contentDescription = strings.closeMap, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(text = strings.closeMap)
            }
          }
        }
        SafeMapCard(
          schoolTitle = schoolTitle,
          schoolAddress = schoolAddress,
          pins = pins,
          focusLat = focusLat,
          focusLng = focusLng,
          focusNonce = 1L,
          strings = strings,
          modifier = Modifier.weight(1f).fillMaxWidth().padding(12.dp),
        )
      }
    }
  }
}
