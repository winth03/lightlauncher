package com.lightlauncher.app.ui.theme

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.lightlauncher.app.data.DEFAULT_WALLPAPER_ID

data class WallpaperPreset(
    val id: String,
    val label: String,
    val colors: List<Color>,
    val stops: List<Float>? = null,
    /** Restrained accent pulled from the scene, used for UI highlights. */
    val accent: Color,
    /** Radial light source that gives the flat gradient some depth. */
    val glow: Color
)

/** Accent used while a custom wallpaper image is active. */
val CustomWallpaperAccent = Color(0xFFA8C7E8)

val wallpaperPresets: List<WallpaperPreset> = listOf(
    WallpaperPreset(
        id = "dusk",
        label = "Dusk",
        colors = listOf(0xFF1C3B57, 0xFFA86F70, 0xFF20262F, 0xFF0C1015).map(::Color),
        stops = listOf(0f, 0.55f, 0.56f, 1f),
        accent = Color(0xFFF5B79F),
        glow = Color(0xFFE79A7E)
    ),
    WallpaperPreset(
        id = "forest",
        label = "Forest",
        colors = listOf(0xFF0B3B3A, 0xFF2F7D6D, 0xFF0A1F22).map(::Color),
        stops = listOf(0f, 0.5f, 1f),
        accent = Color(0xFF7BE0C3),
        glow = Color(0xFF4FC3A6)
    ),
    WallpaperPreset(
        id = "midnight",
        label = "Midnight",
        colors = listOf(0xFF05070F, 0xFF1B2450, 0xFF05070F).map(::Color),
        stops = listOf(0f, 0.7f, 1f),
        accent = Color(0xFF9BB8FF),
        glow = Color(0xFF4A63D8)
    )
)

fun wallpaperPreset(id: String): WallpaperPreset =
    wallpaperPresets.firstOrNull { it.id == id }
        ?: wallpaperPresets.first { it.id == DEFAULT_WALLPAPER_ID }

fun wallpaperAccent(presetId: String, hasCustomImage: Boolean): Color =
    if (hasCustomImage) CustomWallpaperAccent else wallpaperPreset(presetId).accent

fun wallpaperBrush(id: String): Brush {
    val preset = wallpaperPreset(id)
    val stops = preset.stops
    return if (stops != null) {
        Brush.linearGradient(
            *stops.zip(preset.colors).toTypedArray(),
            start = Offset.Zero,
            end = Offset.Infinite
        )
    } else {
        Brush.linearGradient(colors = preset.colors)
    }
}
