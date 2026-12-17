package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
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
  val containerWidthDp: Dp = 400.dp,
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
    surface = Color(0xFF171D29),
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    surfaceContainerLowest = Color(0xFF121721),
    surfaceContainerLow = Color(0xFF171D29),
    surfaceContainer = Color(0xFF1C2331),
    surfaceContainerHigh = Color(0xFF232B3C),
    surfaceContainerHighest = Color(0xFF2B3548),
    outline = OutlineDark,
    outlineVariant = Color(0xFF2A3447),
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
    surface = CardSurfaceLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAFBFD),
    surfaceContainer = Color(0xFFF4F7FC),
    surfaceContainerHigh = Color(0xFFEDF2FA),
    surfaceContainerHighest = Color(0xFFE4ECF7),
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight,
  )

val KuikenShapes =
  Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp),
  )

@Composable
fun isKuikenDarkTheme(themePreference: ThemePreference): Boolean =
  when (themePreference) {
    ThemePreference.SYSTEM -> isSystemInDarkTheme()
    ThemePreference.LIGHT -> false
    ThemePreference.DARK -> true
  }

@Composable
fun KuikenMektepTheme(
  themePreference: ThemePreference = ThemePreference.LIGHT,
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val darkTheme = isKuikenDarkTheme(themePreference)

  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }
      darkTheme -> DarkColorScheme
      else -> LightColorScheme
    }

  val density = LocalDensity.current
  var measuredWidthPx by remember { mutableIntStateOf(0) }
  val availableWidth =
    if (measuredWidthPx > 0) with(density) { measuredWidthPx.toDp() } else 400.dp

  val spec =
    remember(availableWidth) {
      val proportionalScale = ((availableWidth.value / 400f).coerceIn(0.84f, 1.06f))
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
            containerWidthDp = availableWidth,
          )
        availableWidth < 390.dp ->
          ResponsiveUiSpec(
            isNarrowPhone = false,
            isCompactWidth = true,
            fontScale = smoothScale,
            horizontalPadding = 14.dp,
            cardPadding = 14.dp,
            itemSpacing = 12.dp,
            containerWidthDp = availableWidth,
          )
        availableWidth < 460.dp ->
          ResponsiveUiSpec(
            isNarrowPhone = false,
            isCompactWidth = false,
            fontScale = smoothScale,
            horizontalPadding = 16.dp,
            cardPadding = 15.dp,
            itemSpacing = 14.dp,
            containerWidthDp = availableWidth,
          )
        availableWidth < 600.dp ->
          ResponsiveUiSpec(
            isNarrowPhone = false,
            isCompactWidth = false,
            fontScale = smoothScale,
            horizontalPadding = 18.dp,
            cardPadding = 16.dp,
            itemSpacing = 15.dp,
            containerWidthDp = availableWidth,
          )
        else ->
          ResponsiveUiSpec(
            isTablet = true,
            fontScale = smoothScale,
            horizontalPadding = 24.dp,
            cardPadding = 18.dp,
            itemSpacing = 16.dp,
            containerWidthDp = availableWidth,
          )
      }
    }
  val scaledTypography = remember(spec.fontScale) { kuikenTypography(spec.fontScale) }

  Box(
    modifier =
      Modifier.fillMaxSize().onSizeChanged { size ->
        if (size.width > 0 && size.width != measuredWidthPx) {
          measuredWidthPx = size.width
        }
      }
  ) {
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
