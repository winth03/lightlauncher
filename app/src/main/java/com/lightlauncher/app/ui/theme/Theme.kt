package com.lightlauncher.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

private val LauncherColors = darkColorScheme(
    primary = White,
    onPrimary = Black,
    secondary = Color(0xFFB8C0C8),
    onSecondary = Black,
    tertiary = Color(0xFF7FB7D9),
    background = Black,
    onBackground = White,
    surface = CardSurface,
    onSurface = White,
    surfaceVariant = DimSurface,
    onSurfaceVariant = TextMuted,
    outline = DividerGray,
    error = DangerStrong,
    onError = White
)

/** Wallpaper-derived accent used for active, selected and primary states. */
val LocalAccent = staticCompositionLocalOf { White }

@Composable
fun LightLauncherTheme(
    accent: Color = White,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalAccent provides accent) {
        MaterialTheme(
            colorScheme = LauncherColors,
            typography = launcherTypography(),
            content = content
        )
    }
}
