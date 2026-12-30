package com.lightlauncher.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lightlauncher.app.ui.theme.MatteWidgetTint

/**
 * Matte tinted surface: a flat translucent tint over the wallpaper. No
 * gradients, highlights or borders. Separation comes from tonal steps and an
 * optional soft shadow.
 */
@Composable
fun Modifier.matteSurface(
    shape: Shape,
    tint: Color = MatteWidgetTint,
    shadowElevation: Dp = 0.dp
): Modifier {
    val elevated = if (shadowElevation > 0.dp) {
        shadow(
            elevation = shadowElevation,
            shape = shape,
            clip = false,
            ambientColor = Color.Black.copy(alpha = 0.55f),
            spotColor = Color.Black.copy(alpha = 0.55f)
        )
    } else {
        this
    }
    return elevated.clip(shape).background(tint, shape)
}

/** Non-blurred matte fill for surfaces outside the main window (dialogs). */
fun Modifier.matteFill(
    shape: Shape,
    tint: Color,
    shadowElevation: Dp = 0.dp
): Modifier {
    val elevated = if (shadowElevation > 0.dp) {
        shadow(
            elevation = shadowElevation,
            shape = shape,
            clip = false,
            ambientColor = Color.Black.copy(alpha = 0.55f),
            spotColor = Color.Black.copy(alpha = 0.55f)
        )
    } else {
        this
    }
    return elevated.clip(shape).background(tint, shape)
}
