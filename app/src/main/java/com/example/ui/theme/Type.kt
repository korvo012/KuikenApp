package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val MontserratFontFamily =
  FontFamily(
    Font(R.font.montserrat, FontWeight.Normal),
    Font(R.font.montserrat, FontWeight.Medium),
    Font(R.font.montserrat, FontWeight.SemiBold),
    Font(R.font.montserrat, FontWeight.Bold),
  )

val InterFontFamily =
  FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold),
  )

fun kuikenTypography(scale: Float = 1f): Typography {
  fun scaled(baseSp: Float) = (baseSp * scale).sp

  return Typography(
    displayLarge =
      TextStyle(
        fontFamily = MontserratFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = scaled(32f),
        lineHeight = scaled(39f),
        letterSpacing = (-0.25).sp,
      ),
    displayMedium =
      TextStyle(
        fontFamily = MontserratFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = scaled(26f),
        lineHeight = scaled(32f),
        letterSpacing = (-0.2).sp,
      ),
    displaySmall =
      TextStyle(
        fontFamily = MontserratFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = scaled(22f),
        lineHeight = scaled(28f),
        letterSpacing = (-0.15).sp,
      ),
    headlineLarge =
      TextStyle(
        fontFamily = MontserratFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = scaled(20.5f),
        lineHeight = scaled(26f),
        letterSpacing = (-0.1).sp,
      ),
    headlineMedium =
      TextStyle(
        fontFamily = MontserratFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = scaled(18.5f),
        lineHeight = scaled(24f),
        letterSpacing = (-0.05).sp,
      ),
    headlineSmall =
      TextStyle(
        fontFamily = MontserratFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = scaled(16.5f),
        lineHeight = scaled(22f),
      ),
    titleLarge =
      TextStyle(
        fontFamily = MontserratFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = scaled(15.5f),
        lineHeight = scaled(21f),
      ),
    titleMedium =
      TextStyle(
        fontFamily = MontserratFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = scaled(14.2f),
        lineHeight = scaled(19.5f),
        letterSpacing = 0.05.sp,
        fontFeatureSettings = "tnum",
      ),
    titleSmall =
      TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = scaled(13.2f),
        lineHeight = scaled(18f),
        letterSpacing = 0.05.sp,
        fontFeatureSettings = "tnum",
      ),
    bodyLarge =
      TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = scaled(14f),
        lineHeight = scaled(20.5f),
        letterSpacing = 0.1.sp,
      ),
    bodyMedium =
      TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = scaled(12.8f),
        lineHeight = scaled(18.5f),
        letterSpacing = 0.12.sp,
      ),
    bodySmall =
      TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = scaled(11.5f),
        lineHeight = scaled(16f),
        letterSpacing = 0.15.sp,
      ),
    labelLarge =
      TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = scaled(12.4f),
        lineHeight = scaled(17f),
        letterSpacing = 0.08.sp,
        fontFeatureSettings = "tnum",
      ),
    labelMedium =
      TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = scaled(11f),
        lineHeight = scaled(15f),
        letterSpacing = 0.2.sp,
        fontFeatureSettings = "tnum",
      ),
    labelSmall =
      TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = scaled(10f),
        lineHeight = scaled(13.5f),
        letterSpacing = 0.2.sp,
        fontFeatureSettings = "tnum",
      ),
  )
}

val KuikenTypography = kuikenTypography(1f)
