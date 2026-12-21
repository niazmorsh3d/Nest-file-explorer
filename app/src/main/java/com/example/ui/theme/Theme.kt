package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.data.AppThemeMode

val LocalAppPalette = staticCompositionLocalOf { DarkScreenshotPalette }

private val DarkColorScheme = darkColorScheme(
  primary = CyanAccent,
  onPrimary = Color(0xFF0D1B24),
  primaryContainer = Color(0xFF253746),
  onPrimaryContainer = Color(0xFFD2EAF5),
  secondary = CyanGlow,
  onSecondary = Color(0xFF0D1B24),
  secondaryContainer = Color(0xFF242D3B),
  onSecondaryContainer = Color(0xFFDCE7F2),
  tertiary = Color(0xFF7CB7D8),
  background = DarkBgMid,
  onBackground = Color(0xFFDCE3EC),
  surface = DarkBgMid,
  onSurface = Color(0xFFDCE3EC),
  surfaceVariant = DarkCardSurface,
  onSurfaceVariant = Color(0xFF9AA6B5),
  surfaceContainerLowest = DarkBgBottom,
  surfaceContainerLow = DarkCardSurface,
  surfaceContainer = DarkCardSurfaceAlt,
  surfaceContainerHigh = Color(0xFF2E3746),
  outline = DarkCardBorder,
  outlineVariant = Color(0xFF2C3543),
  error = Color(0xFFE58A8A),
)

private val GrayColorScheme = darkColorScheme(
  primary = Color(0xFF38E0FF),
  onPrimary = Color(0xFF0A1418),
  primaryContainer = Color(0xFF355460),
  onPrimaryContainer = Color(0xFFD6F7FF),
  secondary = Color(0xFF6EEBFF),
  onSecondary = Color(0xFF0A1418),
  secondaryContainer = Color(0xFF4B5460),
  onSecondaryContainer = Color(0xFFE2F4FA),
  tertiary = Color(0xFF7CC6E8),
  background = Color(0xFF3C424A),
  onBackground = Color(0xFFF3F6F9),
  surface = Color(0xFF3C424A),
  onSurface = Color(0xFFF3F6F9),
  surfaceVariant = Color(0xFF4A515B),
  onSurfaceVariant = Color(0xFFC4CBD4),
  surfaceContainerLowest = Color(0xFF343940),
  surfaceContainerLow = Color(0xFF4A515B),
  surfaceContainer = Color(0xFF545B66),
  surfaceContainerHigh = Color(0xFF5D6570),
  outline = Color(0xFF636B77),
  outlineVariant = Color(0xFF5B636F),
  error = Color(0xFFFCA5A5),
)

private val LightColorScheme = lightColorScheme(
  primary = CyanAccentLightMode,
  onPrimary = Color.White,
  primaryContainer = Color(0xFFD6F4FC),
  onPrimaryContainer = Color(0xFF003644),
  secondary = Color(0xFF0284C7),
  onSecondary = Color.White,
  secondaryContainer = Color(0xFFE0F2FE),
  onSecondaryContainer = Color(0xFF0C2D48),
  tertiary = Color(0xFF0EA5E9),
  background = LightBgBottom,
  onBackground = Color(0xFF0F172A),
  surface = LightBgBottom,
  onSurface = Color(0xFF0F172A),
  surfaceVariant = LightCardSurfaceAlt,
  onSurfaceVariant = Color(0xFF5B6B7A),
  surfaceContainerLowest = Color(0xFFFFFFFF),
  surfaceContainerLow = Color(0xFFF6FAFD),
  surfaceContainer = Color(0xFFEEF5FA),
  surfaceContainerHigh = Color(0xFFE4EFF6),
  outline = LightCardBorder,
  outlineVariant = Color(0xFFE2ECF2),
  error = Color(0xFFDC2626),
)

@Composable
fun NovaFilesTheme(
  themeMode: AppThemeMode = AppThemeMode.SYSTEM,
  customThemeColorArgb: Long? = null,
  customFolderColorArgb: Long? = null,
  customBackgroundColorArgb: Long? = null,
  systemDarkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val customBg = customBackgroundColorArgb?.let { Color(it or 0xFF000000L) }
  val isDark = if (customBg != null) {
    customBg.luminance() <= 0.45f
  } else {
    when (themeMode) {
      AppThemeMode.GRAY -> true
      AppThemeMode.LIGHT -> false
      AppThemeMode.SYSTEM -> systemDarkTheme
    }
  }

  val baseColorScheme = if (customBg != null) {
    if (isDark) DarkColorScheme else LightColorScheme
  } else {
    when (themeMode) {
      AppThemeMode.GRAY -> GrayColorScheme
      AppThemeMode.LIGHT -> LightColorScheme
      AppThemeMode.SYSTEM -> if (systemDarkTheme) DarkColorScheme else LightColorScheme
    }
  }

  val rawPalette = if (customBg != null) {
    val bgIsLight = !isDark
    val defaultAccent = if (bgIsLight) CyanAccentLightMode else CyanAccent
    AppPalette(
      isDark = isDark,
      bgTopGlow = if (bgIsLight) lerp(customBg, Color.Black, 0.03f) else lerp(customBg, Color.White, 0.05f),
      bgMid = customBg,
      bgBottom = if (bgIsLight) lerp(customBg, Color.Black, 0.05f) else lerp(customBg, Color.Black, 0.16f),
      cardSurface = if (bgIsLight) lerp(customBg, Color.White, 0.58f) else lerp(customBg, Color.White, 0.07f),
      cardSurfaceAlt = if (bgIsLight) lerp(customBg, Color.White, 0.74f) else lerp(customBg, Color.White, 0.13f),
      cardBorder = if (bgIsLight) lerp(customBg, Color.Black, 0.15f) else lerp(customBg, Color.White, 0.16f),
      searchSurface = if (bgIsLight) lerp(customBg, Color.Black, 0.04f) else lerp(customBg, Color.White, 0.05f),
      bottomBarBg = if (bgIsLight) lerp(customBg, Color.White, 0.66f) else lerp(customBg, Color.Black, 0.14f),
      accentCyan = defaultAccent,
      accentGlow = if (bgIsLight) Color(0xFF00C4F0) else CyanGlow,
      folderColor = defaultAccent,
      progressTrack = if (bgIsLight) lerp(customBg, Color.Black, 0.12f) else lerp(customBg, Color.White, 0.14f),
      iconBoxBg = if (bgIsLight) lerp(customBg, Color.Black, 0.06f) else lerp(customBg, Color.White, 0.10f),
      textPrimary = if (bgIsLight) Color(0xFF0F172A) else Color(0xFFF3F6F9),
      textSecondary = if (bgIsLight) Color(0xFF475569) else Color(0xFFB8C4CE),
      divider = if (bgIsLight) lerp(customBg, Color.Black, 0.10f) else lerp(customBg, Color.White, 0.12f),
    )
  } else {
    when (themeMode) {
      AppThemeMode.GRAY -> GrayPalette
      AppThemeMode.LIGHT -> LightSystemPalette
      AppThemeMode.SYSTEM -> if (systemDarkTheme) DarkScreenshotPalette else LightSystemPalette
    }
  }

  val resolvedAccent = customThemeColorArgb?.let { Color(it or 0xFF000000L) } ?: rawPalette.accentCyan
  val resolvedGlow = if (customThemeColorArgb != null) {
    lerp(resolvedAccent, Color.White, 0.25f)
  } else {
    rawPalette.accentGlow
  }
  val resolvedFolder = customFolderColorArgb?.let { Color(it or 0xFF000000L) } ?: resolvedAccent

  val palette = rawPalette.copy(
    accentCyan = resolvedAccent,
    accentGlow = resolvedGlow,
    folderColor = resolvedFolder,
  )

  val onAccent = if (resolvedAccent.luminance() > 0.45f) Color(0xFF0A1418) else Color.White
  val colorScheme = baseColorScheme.copy(
    primary = resolvedAccent,
    onPrimary = onAccent,
    secondary = resolvedGlow,
    onSecondary = onAccent,
    primaryContainer = lerp(palette.cardSurface, resolvedAccent, 0.24f),
    onPrimaryContainer = palette.textPrimary,
    tertiary = resolvedAccent,
    background = palette.bgMid,
    onBackground = palette.textPrimary,
    surface = palette.bgMid,
    onSurface = palette.textPrimary,
    surfaceVariant = palette.cardSurface,
    onSurfaceVariant = palette.textSecondary,
    surfaceContainerLowest = palette.bgBottom,
    surfaceContainerLow = palette.cardSurface,
    surfaceContainer = palette.cardSurfaceAlt,
    surfaceContainerHigh = palette.iconBoxBg,
    outline = palette.cardBorder,
    outlineVariant = palette.divider,
  )

  val view = LocalView.current

  if (!view.isInEditMode) {
    SideEffect {
      val window = (view.context as? Activity)?.window
      if (window != null) {
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !isDark
        controller.isAppearanceLightNavigationBars = !isDark
      }
    }
  }

  CompositionLocalProvider(LocalAppPalette provides palette) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = Typography,
      content = content,
    )
  }
}
