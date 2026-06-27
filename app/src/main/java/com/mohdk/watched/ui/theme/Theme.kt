package com.mohdk.watched.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Watched is a dark-only, poster-forward app, so there is a single brand color
 * scheme (no light theme, no dynamic color) — the black & purple identity should
 * look the same on every device.
 */
private val WatchedColorScheme = darkColorScheme(
    primary = Purple,
    onPrimary = Color.White,
    primaryContainer = PurpleDeep,
    onPrimaryContainer = PurpleSoft,
    secondary = PurpleBright,
    onSecondary = Color.White,
    background = Ink,
    onBackground = TextPrimary,
    surface = Surface,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextMuted,
    outline = Outline,
    error = Error,
    onError = Color.White,
)

@Composable
fun WatchedTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = WatchedColorScheme,
        typography = Typography,
        content = content,
    )
}
