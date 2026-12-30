package com.lightlauncher.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.lightlauncher.app.data.AppSettings
import com.lightlauncher.app.ui.theme.AppBackground

/**
 * Full-window launcher backdrop. Drawn once behind the main pane and the
 * bottom bar so the wallpaper extends continuously to the bottom edge.
 */
@Composable
fun LauncherBackground(
    settings: AppSettings,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AppBackground)
    ) {
        if (settings.wallpaperUri.isNotEmpty()) {
            AsyncImage(
                model = settings.wallpaperUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Vignette keeps widgets and the dock legible without washing out the photo.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.40f),
                            0.34f to Color.Transparent,
                            0.62f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.62f)
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.28f),
                                Color.Transparent,
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.28f)
                            )
                        )
                    )
            )
        } else {
            WallpaperArt(
                presetId = settings.wallpaperPreset,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
