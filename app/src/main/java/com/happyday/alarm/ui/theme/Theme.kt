package com.happyday.alarm.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.happyday.alarm.data.model.ThemeMode

val LocalHappyDayColors = staticCompositionLocalOf { DarkHappyDayColors }
val LocalHappyDayTypography = staticCompositionLocalOf<HappyDayTypography> {
    error("HappyDayTypography not provided")
}

object HappyDayTheme {
    val colors: HappyDayColors
        @Composable
        @ReadOnlyComposable
        get() = LocalHappyDayColors.current

    val typography: HappyDayTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalHappyDayTypography.current
}

@Composable
fun HappyDayTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val useDarkTheme = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colors = if (useDarkTheme) DarkHappyDayColors else LightHappyDayColors
    val context = LocalContext.current
    val customTypography = remember(context) { createHappyDayTypography(context) }

    val materialColorScheme = if (useDarkTheme) {
        darkColorScheme(
            primary = colors.brandAccent,
            onPrimary = colors.onBrandAccent,
            background = colors.background,
            onBackground = colors.textPrimary,
            surface = colors.surface,
            onSurface = colors.textPrimary,
            surfaceVariant = colors.surface,
            onSurfaceVariant = colors.textSecondary,
            outline = colors.border,
            error = colors.error
        )
    } else {
        lightColorScheme(
            primary = colors.brandAccent,
            onPrimary = colors.onBrandAccent,
            background = colors.background,
            onBackground = colors.textPrimary,
            surface = colors.surface,
            onSurface = colors.textPrimary,
            surfaceVariant = colors.surface,
            onSurfaceVariant = colors.textSecondary,
            outline = colors.border,
            error = colors.error
        )
    }

    val materialTypography = Typography(
        headlineLarge = customTypography.headingLarge,
        headlineMedium = customTypography.headingMedium,
        titleMedium = customTypography.headingCard,
        bodyLarge = customTypography.bodyLarge,
        bodyMedium = customTypography.bodyMedium,
        bodySmall = customTypography.bodySmall,
        labelMedium = customTypography.labelMono
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = colors.background.toArgb()
                window.navigationBarColor = colors.background.toArgb()
                val insetsController = WindowCompat.getInsetsController(window, view)
                insetsController.isAppearanceLightStatusBars = !useDarkTheme
                insetsController.isAppearanceLightNavigationBars = !useDarkTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalHappyDayColors provides colors,
        LocalHappyDayTypography provides customTypography
    ) {
        MaterialTheme(
            colorScheme = materialColorScheme,
            typography = materialTypography,
            content = content
        )
    }
}
