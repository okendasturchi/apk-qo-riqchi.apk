package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Telegram Midnight Dark Tokens
val DarkBackground = Color(0xFF0E1621)
val DarkSurface = Color(0xFF17212B)
val DarkSurfaceElevated = Color(0xFF202B36)
val DarkPrimary = Color(0xFF3B9EFF)
val DarkPrimaryHover = Color(0xFF2B89E6)
val DarkSuccess = Color(0xFF34C759)
val DarkWarning = Color(0xFFFF9F0A)
val DarkHighRisk = Color(0xFFFF6B2C)
val DarkDanger = Color(0xFFFF453A)
val DarkTextPrimary = Color(0xFFF5F7FA)
val DarkTextSecondary = Color(0xFF8E9AA9)
val DarkBorder = Color(0xFF24303F)
val DarkInfo = Color(0xFF38BDF8)
val DarkUnknown = Color(0xFF64748B)

// iOS / Telegram Clean Light Tokens
val LightBackground = Color(0xFFF2F4F8)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceElevated = Color(0xFFE9EEF6)
val LightPrimary = Color(0xFF2481CC)
val LightPrimaryHover = Color(0xFF1B6FB5)
val LightSuccess = Color(0xFF22B05B)
val LightWarning = Color(0xFFF59E0B)
val LightHighRisk = Color(0xFFFF6B2C)
val LightDanger = Color(0xFFEF4444)
val LightTextPrimary = Color(0xFF0F172A)
val LightTextSecondary = Color(0xFF6B7280)
val LightBorder = Color(0xFFE5E7EB)
val LightInfo = Color(0xFF0EA5E9)
val LightUnknown = Color(0xFF64748B)

@Immutable
data class SecurityColorPalette(
  val isDark: Boolean,
  val background: Color,
  val surface: Color,
  val surfaceElevated: Color,
  val primary: Color,
  val primaryHover: Color,
  val success: Color,
  val warning: Color,
  val highRisk: Color,
  val danger: Color,
  val info: Color,
  val unknown: Color,
  val textPrimary: Color,
  val textSecondary: Color,
  val border: Color
)

val DarkSecurityPalette =
  SecurityColorPalette(
    isDark = true,
    background = DarkBackground,
    surface = DarkSurface,
    surfaceElevated = DarkSurfaceElevated,
    primary = DarkPrimary,
    primaryHover = DarkPrimaryHover,
    success = DarkSuccess,
    warning = DarkWarning,
    highRisk = DarkHighRisk,
    danger = DarkDanger,
    info = DarkInfo,
    unknown = DarkUnknown,
    textPrimary = DarkTextPrimary,
    textSecondary = DarkTextSecondary,
    border = DarkBorder
  )

val LightSecurityPalette =
  SecurityColorPalette(
    isDark = false,
    background = LightBackground,
    surface = LightSurface,
    surfaceElevated = LightSurfaceElevated,
    primary = LightPrimary,
    primaryHover = LightPrimaryHover,
    success = LightSuccess,
    warning = LightWarning,
    highRisk = LightHighRisk,
    danger = LightDanger,
    info = LightInfo,
    unknown = LightUnknown,
    textPrimary = LightTextPrimary,
    textSecondary = LightTextSecondary,
    border = LightBorder
  )

val LocalSecurityColors = staticCompositionLocalOf { LightSecurityPalette }
