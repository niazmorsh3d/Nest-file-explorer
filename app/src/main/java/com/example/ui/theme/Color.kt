package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Comfortable Low-Eye-Strain Dark Palette (Warm Charcoal-Slate)
val DarkBgTopGlow = Color(0xFF1E232C)
val DarkBgMid = Color(0xFF171B22)
val DarkBgBottom = Color(0xFF14181E)
val DarkCardSurface = Color(0xFF202630)
val DarkCardSurfaceAlt = Color(0xFF272E3B)
val DarkCardBorder = Color(0xFF333D4D)
val DarkSearchSurface = Color(0xFF212833)
val DarkBottomBar = Color(0xFF1A1F27)

// Light Mode Palette (Crisp White / Light Theme when system is Light)
val LightBgTop = Color(0xFFF3F8FB)
val LightBgBottom = Color(0xFFFFFFFF)
val LightCardSurface = Color(0xFFFFFFFF)
val LightCardSurfaceAlt = Color(0xFFF0F6FA)
val LightCardBorder = Color(0xFFD8E5EE)
val LightSearchSurface = Color(0xFFEEF4F8)
val LightBottomBar = Color(0xFFFFFFFF)

// Calm Muted Teal-Sky Accent Colors (No Neon Glare)
val CyanAccent = Color(0xFF6BB8D9)
val CyanAccentLightMode = Color(0xFF0088AD)
val CyanGlow = Color(0xFF8ECAE4)
val CyanTrackDark = Color(0xFF2D3644)
val CyanTrackLight = Color(0xFFD9EAF2)

@Immutable
data class AppPalette(
  val isDark: Boolean,
  val bgTopGlow: Color,
  val bgMid: Color,
  val bgBottom: Color,
  val cardSurface: Color,
  val cardSurfaceAlt: Color,
  val cardBorder: Color,
  val searchSurface: Color,
  val bottomBarBg: Color,
  val accentCyan: Color,
  val accentGlow: Color,
  val folderColor: Color,
  val progressTrack: Color,
  val iconBoxBg: Color,
  val textPrimary: Color,
  val textSecondary: Color,
  val divider: Color,
)

val DarkScreenshotPalette = AppPalette(
  isDark = true,
  bgTopGlow = DarkBgTopGlow,
  bgMid = DarkBgMid,
  bgBottom = DarkBgBottom,
  cardSurface = DarkCardSurface,
  cardSurfaceAlt = DarkCardSurfaceAlt,
  cardBorder = DarkCardBorder,
  searchSurface = DarkSearchSurface,
  bottomBarBg = DarkBottomBar,
  accentCyan = CyanAccent,
  accentGlow = CyanGlow,
  folderColor = CyanAccent,
  progressTrack = CyanTrackDark,
  iconBoxBg = Color(0xFF293240),
  textPrimary = Color(0xFFDCE3EC),
  textSecondary = Color(0xFF9AA6B5),
  divider = Color(0xFF2C3543),
)

val GrayPalette = AppPalette(
  isDark = true,
  bgTopGlow = Color(0xFF454B54),
  bgMid = Color(0xFF3C424A),
  bgBottom = Color(0xFF343940),
  cardSurface = Color(0xFF4A515B),
  cardSurfaceAlt = Color(0xFF545B66),
  cardBorder = Color(0xFF636B77),
  searchSurface = Color(0xFF454C55),
  bottomBarBg = Color(0xFF353A42),
  accentCyan = Color(0xFF38E0FF),
  accentGlow = Color(0xFF6EEBFF),
  folderColor = Color(0xFF38E0FF),
  progressTrack = Color(0xFF606874),
  iconBoxBg = Color(0xFF525965),
  textPrimary = Color(0xFFF3F6F9),
  textSecondary = Color(0xFFC4CBD4),
  divider = Color(0xFF5B636F),
)

val LightSystemPalette = AppPalette(
  isDark = false,
  bgTopGlow = LightBgTop,
  bgMid = Color(0xFFF9FCFE),
  bgBottom = LightBgBottom,
  cardSurface = LightCardSurface,
  cardSurfaceAlt = LightCardSurfaceAlt,
  cardBorder = LightCardBorder,
  searchSurface = LightSearchSurface,
  bottomBarBg = LightBottomBar,
  accentCyan = CyanAccentLightMode,
  accentGlow = Color(0xFF00C4F0),
  folderColor = CyanAccentLightMode,
  progressTrack = CyanTrackLight,
  iconBoxBg = Color(0xFFE5F6FB),
  textPrimary = Color(0xFF0F172A),
  textSecondary = Color(0xFF5B6B7A),
  divider = Color(0xFFE2ECF2),
)
