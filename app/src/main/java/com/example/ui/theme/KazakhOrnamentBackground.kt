package com.example.ui.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

/**
 * Clean editorial-education graphic backdrop inspired by geometric academic posters:
 * crisp pure-white canvas (or deep ink slate in dark mode) layered with bold electric-blue
 * geometric circles, subtle warm-amber botanical leaves, rotated open diamonds, and minimalist
 * analog-clock wire art.
 */
@Composable
fun EditorialEduBackground(
  isDark: Boolean,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val baseGradient =
    remember(isDark) {
      if (isDark) {
        Brush.verticalGradient(
          colors = listOf(Color(0xFF121721), Color(0xFF151C29), Color(0xFF111620))
        )
      } else {
        Brush.verticalGradient(
          colors = listOf(EditorialPaperWhite, Color(0xFFFCFDFF), EditorialPaperTint)
        )
      }
    }

  val blueAccent = if (isDark) EditorialBlueDarkAccent else EditorialBlueAccent
  val amberAccent = if (isDark) EditorialAmberDarkAccent else EditorialAmberAccent
  val inkAccent = if (isDark) Color(0xFFCBD5E1) else EditorialInkCharcoal

  Box(
    modifier =
      modifier.drawBehind {
        drawRect(brush = baseGradient)

        val w = size.width
        val h = size.height
        val unit = minOf(w, h)
        val strokeThin = (unit * 0.0038f).coerceIn(1.5f, 3.2f)

        // Top-left signature electric royal-blue geometric circle
        drawCircle(
          color = blueAccent.copy(alpha = if (isDark) 0.14f else 0.10f),
          radius = unit * 0.34f,
          center = Offset(x = w * 0.04f, y = h * 0.14f),
        )
        drawCircle(
          color = blueAccent.copy(alpha = if (isDark) 0.18f else 0.14f),
          radius = unit * 0.15f,
          center = Offset(x = w * 0.09f, y = h * 0.11f),
        )

        // Mid-right soft electric-blue circle accent
        drawCircle(
          color = blueAccent.copy(alpha = if (isDark) 0.09f else 0.065f),
          radius = unit * 0.22f,
          center = Offset(x = w * 0.96f, y = h * 0.56f),
        )

        // Bottom-left warm golden-amber circle glow
        drawCircle(
          color = amberAccent.copy(alpha = if (isDark) 0.11f else 0.12f),
          radius = unit * 0.20f,
          center = Offset(x = w * 0.03f, y = h * 0.84f),
        )

        // Upper-right minimalist analog clock outline (signature template motif)
        drawMinimalClock(
          center = Offset(x = w * 0.86f, y = h * 0.17f),
          radius = unit * 0.068f,
          color = inkAccent.copy(alpha = if (isDark) 0.14f else 0.13f),
          strokeWidth = strokeThin,
        )

        // Lower-left subtle wireframe clock
        drawMinimalClock(
          center = Offset(x = w * 0.14f, y = h * 0.72f),
          radius = unit * 0.05f,
          color = inkAccent.copy(alpha = if (isDark) 0.10f else 0.09f),
          strokeWidth = strokeThin * 0.9f,
        )

        // Scattered hollow rotated diamonds ("◇") from the story templates
        val diamondColor = inkAccent.copy(alpha = if (isDark) 0.16f else 0.15f)
        drawOpenDiamond(Offset(w * 0.28f, h * 0.23f), unit * 0.022f, diamondColor, strokeThin)
        drawOpenDiamond(Offset(w * 0.34f, h * 0.26f), unit * 0.015f, diamondColor, strokeThin)
        drawOpenDiamond(Offset(w * 0.78f, h * 0.39f), unit * 0.020f, diamondColor, strokeThin)
        drawOpenDiamond(Offset(w * 0.22f, h * 0.52f), unit * 0.018f, diamondColor, strokeThin)
        drawOpenDiamond(Offset(w * 0.72f, h * 0.79f), unit * 0.024f, diamondColor, strokeThin)
        drawOpenDiamond(Offset(w * 0.65f, h * 0.83f), unit * 0.016f, diamondColor, strokeThin)

        // Golden amber botanical leaf sprigs in lower-right & mid-left margins
        drawBotanicalSprig(
          anchor = Offset(w * 0.92f, h * 0.86f),
          scale = unit * 0.11f,
          color = amberAccent.copy(alpha = if (isDark) 0.20f else 0.24f),
          flipX = true,
        )
        drawBotanicalSprig(
          anchor = Offset(w * 0.06f, h * 0.44f),
          scale = unit * 0.075f,
          color = amberAccent.copy(alpha = if (isDark) 0.16f else 0.20f),
          flipX = false,
        )

        // Crisp subtle horizontal editorial hairline rules
        val lineColor = inkAccent.copy(alpha = if (isDark) 0.07f else 0.06f)
        drawLine(
          color = lineColor,
          start = Offset(w * 0.06f, h * 0.35f),
          end = Offset(w * 0.28f, h * 0.35f),
          strokeWidth = strokeThin,
        )
        drawLine(
          color = lineColor,
          start = Offset(w * 0.74f, h * 0.67f),
          end = Offset(w * 0.94f, h * 0.67f),
          strokeWidth = strokeThin,
        )
      }
  ) {
    content()
  }
}

/** Compatibility alias used by KuikenApp. */
@Composable
fun KazakhOrnamentBackground(
  isDark: Boolean,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  EditorialEduBackground(isDark = isDark, modifier = modifier, content = content)
}

private fun DrawScope.drawMinimalClock(
  center: Offset,
  radius: Float,
  color: Color,
  strokeWidth: Float,
) {
  drawCircle(
    color = color,
    radius = radius,
    center = center,
    style = Stroke(width = strokeWidth),
  )
  drawCircle(
    color = color.copy(alpha = color.alpha * 0.65f),
    radius = radius * 0.82f,
    center = center,
    style = Stroke(width = strokeWidth * 0.7f),
  )
  // Clock hands (12:15 style matching the poster)
  drawLine(
    color = color,
    start = center,
    end = Offset(center.x, center.y - radius * 0.56f),
    strokeWidth = strokeWidth,
    cap = StrokeCap.Round,
  )
  drawLine(
    color = color,
    start = center,
    end = Offset(center.x + radius * 0.42f, center.y + radius * 0.12f),
    strokeWidth = strokeWidth,
    cap = StrokeCap.Round,
  )
}

private fun DrawScope.drawOpenDiamond(
  center: Offset,
  radius: Float,
  color: Color,
  strokeWidth: Float,
) {
  val path =
    Path().apply {
      moveTo(center.x, center.y - radius)
      lineTo(center.x + radius, center.y)
      lineTo(center.x, center.y + radius)
      lineTo(center.x - radius, center.y)
      close()
    }
  drawPath(
    path = path,
    color = color,
    style = Stroke(width = strokeWidth, join = StrokeJoin.Round),
  )
}

private fun DrawScope.drawBotanicalSprig(
  anchor: Offset,
  scale: Float,
  color: Color,
  flipX: Boolean,
) {
  val dir = if (flipX) -1f else 1f
  val stem =
    Path().apply {
      moveTo(anchor.x, anchor.y)
      quadraticTo(
        anchor.x + dir * scale * 0.25f,
        anchor.y - scale * 0.55f,
        anchor.x + dir * scale * 0.52f,
        anchor.y - scale * 0.95f,
      )
    }
  drawPath(
    path = stem,
    color = color,
    style = Stroke(width = (scale * 0.045f).coerceIn(1.5f, 3.5f), cap = StrokeCap.Round),
  )

  val leafOffsets = listOf(0.28f, 0.54f, 0.78f)
  for ((idx, t) in leafOffsets.withIndex()) {
    val bx = anchor.x + dir * scale * (t * 0.5f)
    val by = anchor.y - scale * (t * 0.92f)
    val leafLen = scale * (0.30f - idx * 0.04f)
    val sideSign = if (idx % 2 == 0) 1f else -0.7f
    val leaf =
      Path().apply {
        moveTo(bx, by)
        quadraticTo(
          bx + dir * sideSign * leafLen * 0.65f,
          by - leafLen * 0.55f,
          bx + dir * sideSign * leafLen,
          by - leafLen * 0.15f,
        )
        quadraticTo(
          bx + dir * sideSign * leafLen * 0.45f,
          by + leafLen * 0.22f,
          bx,
          by,
        )
        close()
      }
    drawPath(path = leaf, color = color)
  }
}
