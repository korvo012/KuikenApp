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
    Font(R.font.montserrat, FontWeight.ExtraBold),
  )

val PoppinsFontFamily =
  FontFamily(
    Font(R.font.poppins, FontWeight.Normal),
    Font(R.font.poppins, FontWeight.Medium),
    Font(R.font.poppins, FontWeight.SemiBold),
    Font(R.font.poppins, FontWeight.Bold),
  )

fun kuikenTypography(scale: Float = 1f): Typography {
  fun scaled(baseSp: Float) = (baseSp * scale).sp

  return Typography(
    displayLarge =
      TextStyle(
        fontFamily = MontserratFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = scaled(33f),
        lineHeight = scaled(38f),
        letterSpacing = (-0.5).sp,
      ),
    displayMedium =
      TextStyle(
        fontFamily = MontserratFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = scaled(27f),
        lineHeight = scaled(32f),
        letterSpacing = (-0.4).sp,
      ),
    displaySmall =
      TextStyle(
        fontFamily = MontserratFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = scaled(23f),
        lineHeight = scaled(28f),
        letterSpacing = (-0.3).sp,
      ),
    headlineLarge =
      TextStyle(
        fontFamily = MontserratFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = scaled(21f),
        lineHeight = scaled(26f),
        letterSpacing = (-0.25).sp,
      ),
    headlineMedium =
      TextStyle(
        fontFamily = MontserratFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = scaled(19f),
        lineHeight = scaled(24f),
        letterSpacing = (-0.2).sp,
      ),
    headlineSmall =
      TextStyle(
        fontFamily = MontserratFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = scaled(17f),
        lineHeight = scaled(22f),
        letterSpacing = (-0.15).sp,
      ),
    titleLarge =
      TextStyle(
        fontFamily = MontserratFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = scaled(16f),
        lineHeight = scaled(21.5f),
        letterSpacing = (-0.1).sp,
      ),
    titleMedium =
      TextStyle(
        fontFamily = MontserratFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = scaled(14.5f),
        lineHeight = scaled(20f),
        letterSpacing = 0.05.sp,
        fontFeatureSettings = "tnum",
      ),
    titleSmall =
      TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = scaled(13.4f),
        lineHeight = scaled(18.5f),
        letterSpacing = 0.1.sp,
        fontFeatureSettings = "tnum",
      ),
    bodyLarge =
      TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = scaled(14f),
        lineHeight = scaled(20.5f),
        letterSpacing = 0.1.sp,
      ),
    bodyMedium =
      TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = scaled(12.8f),
        lineHeight = scaled(18.5f),
        letterSpacing = 0.12.sp,
      ),
    bodySmall =
      TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = scaled(11.5f),
        lineHeight = scaled(16.5f),
        letterSpacing = 0.15.sp,
      ),
    labelLarge =
      TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = scaled(12.5f),
        lineHeight = scaled(17f),
        letterSpacing = 0.3.sp,
        fontFeatureSettings = "tnum",
      ),
    labelMedium =
      TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = scaled(11.2f),
        lineHeight = scaled(15f),
        letterSpacing = 0.35.sp,
        fontFeatureSettings = "tnum",
      ),
    labelSmall =
      TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = scaled(10f),
        lineHeight = scaled(13.5f),
        letterSpacing = 0.35.sp,
        fontFeatureSettings = "tnum",
      ),
  )
}

val KuikenTypography = kuikenTypography(1f)
