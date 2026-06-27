package com.mohdk.watched.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Dark-only, poster-forward app, so one brand scheme (no light theme, no dynamic color).
// Black covers every structural role; purple is reserved for `primary` so it only shows
// on the bits the user can interact with.
private val WatchedColorScheme = darkColorScheme(
    primary = Purple,
    onPrimary = Color.White,
    primaryContainer = PurpleDeep,
    onPrimaryContainer = PurpleSoft,

    secondary = PurpleBright,
    onSecondary = Color.White,
    // The nav-bar selected pill uses this. Keep it a dark surface so it stays subtle;
    // the selected icon/label carry the purple instead.
    secondaryContainer = SurfaceHigh,
    onSecondaryContainer = TextPrimary,

    background = Ink,
    onBackground = TextPrimary,
    surface = Surface,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceHighest,
    onSurfaceVariant = TextMuted,

    surfaceContainerLowest = Ink,
    surfaceContainerLow = SurfaceLow,
    surfaceContainer = Surface,
    surfaceContainerHigh = SurfaceHigh,
    surfaceContainerHighest = SurfaceHighest,

    outline = Outline,
    outlineVariant = Outline,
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
