package com.happyday.alarm.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

object HappyDayPalette {
    val BrandAccent = Color(0xFFFF6B35)
    val OnBrandAccent = Color(0xFF191919)

    val Success = Color(0xFF10B981)
    val Warning = Color(0xFFF59E0B)
    val Error = Color(0xFFEF4444)

    // Dark Mode Tokens (Default)
    val DarkBackground = Color(0xFF191919)
    val DarkSurface = Color(0xFF22262E)
    val DarkBorder = Color(0xFF323842)
    val DarkTextPrimary = Color(0xFFF3F6F8)
    val DarkTextSecondary = Color(0xFF9AA5B4)
    val DarkLink = Color(0xFF70B5F9)

    // Light Mode Tokens
    val LightBackground = Color(0xFFFFFFFF)
    val LightSurface = Color(0xFFF3F6F8)
    val LightBorder = Color(0xFFE0E4E8)
    val LightTextPrimary = Color(0xFF191919)
    val LightTextSecondary = Color(0xFF5E6C84)
    val LightLink = Color(0xFF0A66C2)
}

@Immutable
data class HappyDayColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val link: Color,
    val brandAccent: Color,
    val onBrandAccent: Color,
    val success: Color,
    val warning: Color,
    val error: Color
)

val DarkHappyDayColors = HappyDayColors(
    isDark = true,
    background = HappyDayPalette.DarkBackground,
    surface = HappyDayPalette.DarkSurface,
    border = HappyDayPalette.DarkBorder,
    textPrimary = HappyDayPalette.DarkTextPrimary,
    textSecondary = HappyDayPalette.DarkTextSecondary,
    link = HappyDayPalette.DarkLink,
    brandAccent = HappyDayPalette.BrandAccent,
    onBrandAccent = HappyDayPalette.OnBrandAccent,
    success = HappyDayPalette.Success,
    warning = HappyDayPalette.Warning,
    error = HappyDayPalette.Error
)

val LightHappyDayColors = HappyDayColors(
    isDark = false,
    background = HappyDayPalette.LightBackground,
    surface = HappyDayPalette.LightSurface,
    border = HappyDayPalette.LightBorder,
    textPrimary = HappyDayPalette.LightTextPrimary,
    textSecondary = HappyDayPalette.LightTextSecondary,
    link = HappyDayPalette.LightLink,
    brandAccent = HappyDayPalette.BrandAccent,
    onBrandAccent = HappyDayPalette.OnBrandAccent,
    success = HappyDayPalette.Success,
    warning = HappyDayPalette.Warning,
    error = HappyDayPalette.Error
)
