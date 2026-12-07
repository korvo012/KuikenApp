package com.example.ui.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PaintingStyle
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Hardware-friendly backdrop displaying an airy light gradient layered with a pre-rasterized
 * seamless sky-blue Kazakh national ornament ("қошқар мүйіз" medallion + geometric lattice).
 *
 * The tile bitmap and ShaderBrush are allocated once via `remember`, so scrolling or animating
 * foreground content incurs zero Path allocations per frame.
 */
@Composable
fun KazakhOrnamentBackground(
  isDark: Boolean,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val density = LocalDensity.current
  val tileSizePx = remember(density) { with(density) { 172.dp.toPx() }.roundToInt().coerceIn(220, 480) }

  val ornamentBrush =
    remember(tileSizePx, isDark) {
      val bitmap = buildKazakhOrnamentTile(sizePx = tileSizePx, isDark = isDark)
      ShaderBrush(ImageShader(bitmap, TileMode.Repeated, TileMode.Repeated))
    }

  val baseGradient =
    remember(isDark) {
      if (isDark) {
        Brush.verticalGradient(
          colors = listOf(Color(0xFF0E1724), Color(0xFF112032), Color(0xFF0D1724))
        )
      } else {
        Brush.verticalGradient(
          colors = listOf(Color(0xFFFFFFFF), Color(0xFFF3FAFF), Color(0xFFEAF6FF))
        )
      }
    }

  Box(
    modifier =
      modifier.drawBehind {
        drawRect(brush = baseGradient)
        drawRect(brush = ornamentBrush)
      }
  ) {
    content()
  }
}

private fun buildKazakhOrnamentTile(sizePx: Int, isDark: Boolean): ImageBitmap {
  val bitmap = ImageBitmap(sizePx, sizePx)
  val canvas = Canvas(bitmap)
  val s = sizePx.toFloat()
  val half = s * 0.5f

  val primaryTint = if (isDark) SkyOrnamentDark else SkyOrnamentLight
  val softTint = if (isDark) SkyOrnamentDark else SkyOrnamentSoftLight

  val strokePaint =
    Paint().apply {
      isAntiAlias = true
      style = PaintingStyle.Stroke
      strokeWidth = (s * 0.017f).coerceIn(2.4f, 6.2f)
      strokeCap = StrokeCap.Round
      strokeJoin = StrokeJoin.Round
      color = primaryTint.copy(alpha = if (isDark) 0.095f else 0.135f)
    }

  val fillPaint =
    Paint().apply {
      isAntiAlias = true
      style = PaintingStyle.Fill
      color = softTint.copy(alpha = if (isDark) 0.035f else 0.055f)
    }

  val latticePaint =
    Paint().apply {
      isAntiAlias = true
      style = PaintingStyle.Stroke
      strokeWidth = (s * 0.008f).coerceIn(1.2f, 3f)
      strokeCap = StrokeCap.Round
      color = primaryTint.copy(alpha = if (isDark) 0.055f else 0.08f)
    }

  // Subtle diagonal diamond lattice framing the ornament tile
  val latticePath =
    Path().apply {
      moveTo(half, 0f)
      lineTo(s, half)
      lineTo(half, s)
      lineTo(0f, half)
      close()
    }
  canvas.drawPath(latticePath, latticePaint)

  // Central symmetrical "қошқар мүйіз" (four-petal curled horn medallion)
  drawKochkarMedallion(
    canvas = canvas,
    cx = half,
    cy = half,
    radius = s * 0.36f,
    strokePaint = strokePaint,
    fillPaint = fillPaint,
  )

  // Seamless corner medallions (split across the 4 corners so TileMode.Repeated tiles flawlessly)
  val cornerScale = s * 0.28f
  drawKochkarMedallion(canvas, 0f, 0f, cornerScale, strokePaint, fillPaint)
  drawKochkarMedallion(canvas, s, 0f, cornerScale, strokePaint, fillPaint)
  drawKochkarMedallion(canvas, 0f, s, cornerScale, strokePaint, fillPaint)
  drawKochkarMedallion(canvas, s, s, cornerScale, strokePaint, fillPaint)

  return bitmap
}

private fun drawKochkarMedallion(
  canvas: Canvas,
  cx: Float,
  cy: Float,
  radius: Float,
  strokePaint: Paint,
  fillPaint: Paint,
) {
  // Inner diamond rosette core
  val coreR = radius * 0.24f
  val corePath =
    Path().apply {
      moveTo(cx, cy - coreR)
      lineTo(cx + coreR, cy)
      lineTo(cx, cy + coreR)
      lineTo(cx - coreR, cy)
      close()
    }
  canvas.drawPath(corePath, fillPaint)
  canvas.drawPath(corePath, strokePaint)

  // 4-way symmetrical curled ram horns around (cx, cy)
  val dirs = arrayOf(
    0f to -1f, // Up
    1f to 0f, // Right
    0f to 1f, // Down
    -1f to 0f, // Left
  )

  for ((dx, dy) in dirs) {
    // Orthogonal vector for symmetrical left/right horn curls
    val px = -dy
    val py = dx

    fun p(forward: Float, side: Float): Offset =
      Offset(
        cx + (dx * forward + px * side) * radius,
        cy + (dy * forward + py * side) * radius,
      )

    // Stem + pair of symmetrical outward-curling spirals ("қошқар мүйіз")
    val hornPath =
      Path().apply {
        val base = p(0.24f, 0f)
        val neck = p(0.56f, 0f)
        moveTo(base.x, base.y)
        lineTo(neck.x, neck.y)

        // Left spiral curl
        val lCtrl1 = p(0.78f, -0.14f)
        val lCtrl2 = p(0.92f, -0.44f)
        val lPeak = p(0.72f, -0.58f)
        cubicTo(lCtrl1.x, lCtrl1.y, lCtrl2.x, lCtrl2.y, lPeak.x, lPeak.y)

        val lInCtrl1 = p(0.52f, -0.66f)
        val lInCtrl2 = p(0.42f, -0.46f)
        val lTip = p(0.55f, -0.34f)
        cubicTo(lInCtrl1.x, lInCtrl1.y, lInCtrl2.x, lInCtrl2.y, lTip.x, lTip.y)

        // Right spiral curl from neck
        moveTo(neck.x, neck.y)
        val rCtrl1 = p(0.78f, 0.14f)
        val rCtrl2 = p(0.92f, 0.44f)
        val rPeak = p(0.72f, 0.58f)
        cubicTo(rCtrl1.x, rCtrl1.y, rCtrl2.x, rCtrl2.y, rPeak.x, rPeak.y)

        val rInCtrl1 = p(0.52f, 0.66f)
        val rInCtrl2 = p(0.42f, 0.46f)
        val rTip = p(0.55f, 0.34f)
        cubicTo(rInCtrl1.x, rInCtrl1.y, rInCtrl2.x, rInCtrl2.y, rTip.x, rTip.y)
      }

    // Soft leaf petal accent inside each arm
    val petal =
      Path().apply {
        val b = p(0.26f, 0f)
        val tip = p(0.60f, 0f)
        val c1 = p(0.42f, -0.16f)
        val c2 = p(0.42f, 0.16f)
        moveTo(b.x, b.y)
        quadraticTo(c1.x, c1.y, tip.x, tip.y)
        quadraticTo(c2.x, c2.y, b.x, b.y)
        close()
      }

    canvas.drawPath(petal, fillPaint)
    canvas.drawPath(hornPath, strokePaint)
  }
}
