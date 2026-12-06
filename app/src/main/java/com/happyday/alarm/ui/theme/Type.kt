package com.happyday.alarm.ui.theme

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

@Immutable
data class HappyDayTypography(
    val displayClock: TextStyle,
    val headingLarge: TextStyle,
    val headingMedium: TextStyle,
    val headingCard: TextStyle,
    val bodyLarge: TextStyle,
    val bodyMedium: TextStyle,
    val bodySmall: TextStyle,
    val labelMono: TextStyle,
    val buttonLabel: TextStyle
)

fun createHappyDayTypography(context: Context): HappyDayTypography {
    val availableFonts = runCatching {
        context.assets.list("fonts")?.toSet() ?: emptySet()
    }.getOrDefault(emptySet())

    val headingFamily = if (
        "PlusJakartaSans-Bold.ttf" in availableFonts &&
        "PlusJakartaSans-ExtraBold.ttf" in availableFonts
    ) {
        FontFamily(
            Font(
                path = "fonts/PlusJakartaSans-Bold.ttf",
                assetManager = context.assets,
                weight = FontWeight.Bold
            ),
            Font(
                path = "fonts/PlusJakartaSans-ExtraBold.ttf",
                assetManager = context.assets,
                weight = FontWeight.ExtraBold
            )
        )
    } else {
        FontFamily.SansSerif
    }

    val bodyFamily = if (
        "Inter-Regular.ttf" in availableFonts &&
        "Inter-Medium.ttf" in availableFonts
    ) {
        FontFamily(
            Font(
                path = "fonts/Inter-Regular.ttf",
                assetManager = context.assets,
                weight = FontWeight.Normal
            ),
            Font(
                path = "fonts/Inter-Medium.ttf",
                assetManager = context.assets,
                weight = FontWeight.Medium
            )
        )
    } else {
        FontFamily.SansSerif
    }

    val monoFamily = if ("JetBrainsMono-Medium.ttf" in availableFonts) {
        FontFamily(
            Font(
                path = "fonts/JetBrainsMono-Medium.ttf",
                assetManager = context.assets,
                weight = FontWeight.Medium
            )
        )
    } else {
        FontFamily.Monospace
    }

    return HappyDayTypography(
        displayClock = TextStyle(
            fontFamily = headingFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 56.sp,
            lineHeight = 62.sp,
            letterSpacing = (-0.02).em
        ),
        headingLarge = TextStyle(
            fontFamily = headingFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 26.sp,
            lineHeight = 32.sp,
            letterSpacing = (-0.02).em
        ),
        headingMedium = TextStyle(
            fontFamily = headingFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            lineHeight = 26.sp,
            letterSpacing = (-0.02).em
        ),
        headingCard = TextStyle(
            fontFamily = headingFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            lineHeight = 24.sp,
            letterSpacing = (-0.02).em
        ),
        bodyLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 16.sp,
            lineHeight = 24.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            lineHeight = 22.5.sp
        ),
        bodySmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            lineHeight = 19.5.sp
        ),
        labelMono = TextStyle(
            fontFamily = monoFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.06.em
        ),
        buttonLabel = TextStyle(
            fontFamily = headingFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            lineHeight = 20.sp,
            letterSpacing = (-0.01).em
        )
    )
}
