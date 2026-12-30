package com.lightlauncher.app.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.lightlauncher.app.ui.theme.wallpaperBrush
import com.lightlauncher.app.ui.theme.wallpaperPreset
import kotlin.math.max

/**
 * Draws a preset wallpaper with depth: the base linear gradient plus a
 * wallpaper-coloured radial glow, a secondary corner light and a soft vignette.
 */
@Composable
fun WallpaperArt(presetId: String, modifier: Modifier = Modifier) {
    val preset = wallpaperPreset(presetId)
    val base = wallpaperBrush(presetId)
    Box(
        modifier = modifier.drawBehind {
            drawRect(brush = base)
            val span = max(size.width, size.height)

            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(preset.glow.copy(alpha = 0.42f), Color.Transparent),
                    center = Offset(size.width * 0.70f, size.height * 0.20f),
                    radius = span * 0.70f
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(preset.colors.first().copy(alpha = 0.40f), Color.Transparent),
                    center = Offset(size.width * 0.08f, size.height * 0.95f),
                    radius = span * 0.60f
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    0f to Color.Transparent,
                    0.60f to Color.Transparent,
                    1f to Color.Black.copy(alpha = 0.38f),
                    center = Offset(size.width / 2f, size.height / 2f),
                    radius = span * 0.75f
                )
            )
        }
    )
}
