package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.ThemePreference

@Immutable
data class ResponsiveUiSpec(
  val isNarrowPhone: Boolean = false,
  val isCompactWidth: Boolean = false,
  val isTablet: Boolean = false,
  val fontScale: Float = 1f,
  val horizontalPadding: Dp = 16.dp,
  val cardPadding: Dp = 16.dp,
  val itemSpacing: Dp = 14.dp,
)

val LocalResponsiveUiSpec = staticCompositionLocalOf { ResponsiveUiSpec() }

private val DarkColorScheme =
  darkColorScheme(
    primary = CobaltPrimaryDark,
    onPrimary = OnCobaltDark,
    primaryContainer = CobaltContainerDark,
    onPrimaryContainer = OnCobaltContainerDark,
    secondary = GoldSecondaryDark,
    onSecondary = OnGoldDark,
    secondaryContainer = GoldContainerDark,
    onSecondaryContainer = OnGoldContainerDark,
    tertiary = TealTertiaryDark,
    onTertiary = OnTealDark,
    tertiaryContainer = TealContainerDark,
    onTertiaryContainer = OnTealContainerDark,
    background = SurfaceDark,
    onBackground = OnSurfaceDark,
    surface = SurfaceDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    outline = OutlineDark,
  )

private val LightColorScheme =
  lightColorScheme(
    primary = CobaltPrimaryLight,
    onPrimary = OnCobaltLight,
    primaryContainer = CobaltContainerLight,
    onPrimaryContainer = OnCobaltContainerLight,
    secondary = GoldSecondaryLight,
    onSecondary = OnGoldLight,
    secondaryContainer = GoldContainerLight,
    onSecondaryContainer = OnGoldContainerLight,
    tertiary = TealTertiaryLight,
    onTertiary = OnTealLight,
    tertiaryContainer = TealContainerLight,
    onTertiaryContainer = OnTealContainerLight,
    background = SurfaceLight,
    onBackground = OnSurfaceLight,
    surface = SurfaceLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    outline = OutlineLight,
  )

val KuikenShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun KuikenMektepTheme(
  themePreference: ThemePreference = ThemePreference.SYSTEM,
  dynamicColor: Boolean = true,
  content: @Composable () -> Unit,
) {
  val darkTheme =
    when (themePreference) {
      ThemePreference.SYSTEM -> isSystemInDarkTheme()
      ThemePreference.LIGHT -> false
      ThemePreference.DARK -> true
    }

  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }
      darkTheme -> DarkColorScheme
      else -> LightColorScheme
    }

  BoxWithConstraints(propagateMinConstraints = true) {
    val availableWidth = if (constraints.hasBoundedWidth) maxWidth else 400.dp
    val spec =
      remember(availableWidth) {
        val proportionalScale = ((availableWidth.value / 400f).coerceIn(0.84f, 1.06f))
        // Round to 0.02 steps to prevent excessive typography object churn on tiny constraint diffs
        val smoothScale = kotlin.math.round(proportionalScale * 50f) / 50f
        when {
          availableWidth < 350.dp ->
            ResponsiveUiSpec(
              isNarrowPhone = true,
              isCompactWidth = true,
              fontScale = smoothScale,
              horizontalPadding = 12.dp,
              cardPadding = 12.dp,
              itemSpacing = 11.dp,
            )
          availableWidth < 390.dp ->
            ResponsiveUiSpec(
              isNarrowPhone = false,
              isCompactWidth = true,
              fontScale = smoothScale,
              horizontalPadding = 14.dp,
              cardPadding = 14.dp,
              itemSpacing = 12.dp,
            )
          availableWidth < 460.dp ->
            ResponsiveUiSpec(
              isNarrowPhone = false,
              isCompactWidth = false,
              fontScale = smoothScale,
              horizontalPadding = 16.dp,
              cardPadding = 15.dp,
              itemSpacing = 14.dp,
            )
          availableWidth < 600.dp ->
            ResponsiveUiSpec(
              isNarrowPhone = false,
              isCompactWidth = false,
              fontScale = smoothScale,
              horizontalPadding = 18.dp,
              cardPadding = 16.dp,
              itemSpacing = 15.dp,
            )
          else ->
            ResponsiveUiSpec(
              isTablet = true,
              fontScale = smoothScale,
              horizontalPadding = 24.dp,
              cardPadding = 18.dp,
              itemSpacing = 16.dp,
            )
        }
      }
    val scaledTypography = remember(spec.fontScale) { kuikenTypography(spec.fontScale) }

    CompositionLocalProvider(LocalResponsiveUiSpec provides spec) {
      MaterialTheme(
        colorScheme = colorScheme,
        typography = scaledTypography,
        shapes = KuikenShapes,
        content = content,
      )
    }
  }
}
