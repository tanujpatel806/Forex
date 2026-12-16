package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val CameoHolidayDarkColorScheme = darkColorScheme(
    primary = HolidayEmerald,
    onPrimary = WinterNightBg,
    primaryContainer = HolidayEmeraldDark,
    onPrimaryContainer = HolidayEmeraldLight,
    secondary = HolidayGold,
    onSecondary = WinterNightBg,
    secondaryContainer = ColorTokens.GoldContainer,
    onSecondaryContainer = HolidayGoldText,
    tertiary = HolidayCrimson,
    onTertiary = SnowWhite,
    tertiaryContainer = HolidayCrimsonDeep,
    onTertiaryContainer = SnowWhite,
    background = WinterNightBg,
    onBackground = SnowWhite,
    surface = SlateSurface,
    onSurface = SnowWhite,
    surfaceVariant = SlateSurfaceElevated,
    onSurfaceVariant = SlateMutedText,
    outline = SlateBorder,
    error = HolidayRose,
    onError = SnowWhite
)

private object ColorTokens {
    val GoldContainer = androidx.compose.ui.graphics.Color(0xFF3F2B07)
}

@Composable
fun CameoHolidayTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CameoHolidayDarkColorScheme,
        typography = CameoTypography,
        content = content
    )
}
