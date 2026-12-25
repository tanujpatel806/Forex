package com.example.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val FxDarkColorScheme = darkColorScheme(
    primary = FxEmerald,
    onPrimary = FxOnAccent,
    primaryContainer = FxEmeraldDark,
    onPrimaryContainer = FxTextPrimary,
    secondary = FxCyan,
    onSecondary = FxOnAccent,
    secondaryContainer = FxSurfaceHighlight,
    onSecondaryContainer = FxTextPrimary,
    tertiary = FxAmber,
    onTertiary = FxOnAccent,
    background = FxBackground,
    onBackground = FxTextPrimary,
    surface = FxSurface,
    onSurface = FxTextPrimary,
    surfaceVariant = FxSurfaceElevated,
    onSurfaceVariant = FxTextMuted,
    outline = FxBorder,
    outlineVariant = FxBorderStrong,
    error = FxRose,
    onError = FxBackground
)

@Composable
fun FxPulseTheme(content: @Composable () -> Unit) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = false
        }
    }

    MaterialTheme(
        colorScheme = FxDarkColorScheme,
        typography = FxTypography,
        content = content
    )
}
