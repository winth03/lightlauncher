package com.lightlauncher.app.ui.widget

import android.os.SystemClock
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import coil.compose.AsyncImage
import com.lightlauncher.app.model.NowPlayingState
import com.lightlauncher.app.model.RadioState
import com.lightlauncher.app.ui.components.pressScale
import com.lightlauncher.app.ui.theme.LocalAccent
import com.lightlauncher.app.ui.theme.TabularNums
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private val MediaContent = Color.White
private val MediaSub = Color.White.copy(alpha = 0.68f)

@Composable
fun NowPlayingWidget(
    state: NowPlayingState?,
    radio: RadioState?,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onRadioSeekUp: () -> Unit,
    onRadioSeekDown: () -> Unit,
    onLaunchRadio: () -> Unit,
    onTapToOpenApp: () -> Unit,
    modifier: Modifier = Modifier,
    isEditing: Boolean = false
) {
    Box(modifier = modifier.fillMaxSize()) {
        if (radio != null) {
            RadioDeck(
                radio = radio,
                isPlaying = state?.isPlaying == true,
                isEditing = isEditing,
                onPlayPause = onPlayPause,
                onSeekUp = onRadioSeekUp,
                onSeekDown = onRadioSeekDown,
                onLaunchRadio = onLaunchRadio
            )
        } else {
            MediaDeck(
                state = state,
                isEditing = isEditing,
                onPlayPause = onPlayPause,
                onNext = onNext,
                onPrev = onPrev,
                onTapToOpenApp = onTapToOpenApp
            )
        }
    }
}

@Composable
private fun RadioDeck(
    radio: RadioState,
    isPlaying: Boolean,
    isEditing: Boolean,
    onPlayPause: () -> Unit,
    onSeekUp: () -> Unit,
    onSeekDown: () -> Unit,
    onLaunchRadio: () -> Unit
) {
    val accent = LocalAccent.current
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clickable(enabled = !isEditing, onClick = onLaunchRadio)
    ) {
        val minSide = min(maxWidth.value, maxHeight.value)
        val padH = (maxWidth.value * 0.055f).coerceIn(14f, 24f).dp
        val padV = (maxHeight.value * 0.055f).coerceIn(10f, 20f).dp
        val bigSize = min(maxWidth.value * 0.17f, maxHeight.value * 0.40f)
            .coerceIn(30f, 76f).sp
        val labelSize = max(11f, minSide * 0.075f).coerceAtMost(14f).sp
        val stationSize = max(13f, minSide * 0.085f).coerceAtMost(18f).sp
        val playSize = (minSide * 0.24f).coerceIn(38f, 50f).dp
        val controlSize = (playSize - 4.dp).coerceAtLeast(34.dp)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = padH, vertical = padV),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EqualizerBars(active = isPlaying, color = accent)
                Text(
                    text = radio.band,
                    color = accent,
                    fontSize = labelSize,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.6.sp,
                    maxLines = 1
                )
            }
            Text(
                text = radio.freq,
                color = MediaContent,
                fontSize = bigSize,
                fontWeight = FontWeight.Light,
                lineHeight = bigSize * 1.02f,
                letterSpacing = (bigSize.value * -0.035f).sp,
                style = LocalTextStyle.current.copy(fontFeatureSettings = TabularNums),
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = radio.stationName ?: if (radio.isAm) "kHz" else "MHz",
                color = MediaSub,
                fontSize = stationSize,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp)
            )
            Spacer(Modifier.height((minSide * 0.035f).coerceIn(6f, 12f).dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ControlButton(
                    icon = Icons.Rounded.SkipPrevious,
                    contentDescription = "Seek down",
                    enabled = !isEditing,
                    size = controlSize,
                    onClick = onSeekDown
                )
                PlayPauseButton(
                    playing = isPlaying,
                    enabled = !isEditing,
                    size = playSize,
                    onClick = onPlayPause
                )
                ControlButton(
                    icon = Icons.Rounded.SkipNext,
                    contentDescription = "Seek up",
                    enabled = !isEditing,
                    size = controlSize,
                    onClick = onSeekUp
                )
                ControlButton(
                    icon = Icons.Rounded.OpenInNew,
                    contentDescription = "Open radio app",
                    enabled = !isEditing,
                    size = controlSize,
                    onClick = onLaunchRadio
                )
            }
        }
    }
}

@Composable
private fun MediaDeck(
    state: NowPlayingState?,
    isEditing: Boolean,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onTapToOpenApp: () -> Unit
) {
    val accent = LocalAccent.current
    val hasContent = state != null && state.title.isNotEmpty()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clickable(enabled = !isEditing && hasContent, onClick = onTapToOpenApp)
    ) {
        val minSide = min(maxWidth.value, maxHeight.value)
        val padH = (maxWidth.value * 0.055f).coerceIn(14f, 24f).dp
        val padV = (maxHeight.value * 0.055f).coerceIn(10f, 20f).dp
        val titleSize = (minSide * 0.19f).coerceIn(18f, 32f).sp
        val artistSize = (minSide * 0.095f).coerceIn(12f, 16f).sp
        val labelSize = max(11f, minSide * 0.07f).coerceAtMost(13f).sp
        val playSize = (minSide * 0.24f).coerceIn(38f, 52f).dp
        val controlSize = (playSize - 4.dp).coerceAtLeast(34.dp)
        val canWrapTitle = maxHeight > 190.dp && maxWidth > 220.dp

        if (!hasContent) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            listOf(
                                accent.copy(alpha = 0.22f),
                                Color.Black.copy(alpha = 0.24f)
                            )
                        )
                    )
            ) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = accent.copy(alpha = 0.20f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(padH)
                        .size((minSide * 0.38f).coerceIn(36f, 120f).dp)
                )
                // Media keys work even when no track details are available
                if (!isEditing && minSide > 150f) {
                    Row(Modifier.align(Alignment.BottomCenter).padding(bottom = padV)) {
                        IconButton(onClick = onPrev) {
                            Icon(Icons.Rounded.SkipPrevious, "Previous", tint = Color.White)
                        }
                        IconButton(onClick = onPlayPause) {
                            Icon(Icons.Rounded.PlayArrow, "Play or pause", tint = Color.White)
                        }
                        IconButton(onClick = onNext) {
                            Icon(Icons.Rounded.SkipNext, "Next", tint = Color.White)
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(horizontal = padH, vertical = padV),
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Nothing playing",
                        color = MediaContent,
                        fontSize = titleSize,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = titleSize * 1.12f,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Start playback in a media app",
                        color = MediaSub,
                        fontSize = artistSize,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            return@BoxWithConstraints
        }

        val playing = state!!
        val subtitle = listOf(playing.artist, playing.album)
            .filter { it.isNotBlank() }
            .joinToString(" • ")
            .ifEmpty { "Unknown artist" }
        val hasAlbumArt = playing.albumArt != null || !playing.artUri.isNullOrEmpty()
        val showProgress = playing.durationMs > 0L && maxHeight > 130.dp && maxWidth > 170.dp
        if (hasAlbumArt) {
            if (playing.albumArt != null) {
                AsyncImage(
                    model = playing.artUri ?: playing.albumArt,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    error = playing.albumArt?.let {
                        androidx.compose.ui.graphics.painter.BitmapPainter(it.asImageBitmap())
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                AsyncImage(
                    model = playing.artUri,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.18f),
                            0.42f to Color.Black.copy(alpha = 0.26f),
                            0.74f to Color.Black.copy(alpha = 0.66f),
                            1f to Color.Black.copy(alpha = 0.90f)
                        )
                    )
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            listOf(
                                accent.copy(alpha = 0.28f),
                                Color.Black.copy(alpha = 0.30f)
                            )
                        )
                    )
            ) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = accent.copy(alpha = 0.22f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(padH)
                        .size((minSide * 0.38f).coerceIn(36f, 120f).dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = padH, vertical = padV),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.Bottom
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EqualizerBars(active = playing.isPlaying, color = accent)
                Text(
                    text = if (playing.isPlaying) "Now playing" else "Paused",
                    color = accent,
                    fontSize = labelSize,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.2.sp,
                    maxLines = 1
                )
            }
            Spacer(Modifier.height(4.dp))
            Column(horizontalAlignment = Alignment.Start) {
                Text(
                    text = playing.title,
                    color = MediaContent,
                    fontSize = titleSize,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = titleSize * 1.12f,
                    letterSpacing = (-0.3).sp,
                    maxLines = if (canWrapTitle) 2 else 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    color = MediaSub,
                    fontSize = artistSize,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (showProgress) {
                Spacer(Modifier.height(8.dp))
                TrackProgress(
                    state = playing,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.height((minSide * 0.035f).coerceIn(6f, 12f).dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ControlButton(
                    icon = Icons.Rounded.SkipPrevious,
                    contentDescription = "Previous",
                    enabled = !isEditing,
                    size = controlSize,
                    onClick = onPrev
                )
                PlayPauseButton(
                    playing = playing.isPlaying,
                    enabled = !isEditing,
                    size = playSize,
                    onClick = onPlayPause
                )
                ControlButton(
                    icon = Icons.Rounded.SkipNext,
                    contentDescription = "Next",
                    enabled = !isEditing,
                    size = controlSize,
                    onClick = onNext
                )
            }
        }
    }
}

@Composable
private fun TrackProgress(
    state: NowPlayingState,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccent.current
    val lifecycleOwner = LocalLifecycleOwner.current
    // Read only inside the draw lambda so the 1 Hz clock invalidates drawing,
    // not composition or layout.
    val nowMs by produceState(
        initialValue = SystemClock.elapsedRealtime(),
        key1 = state.isPlaying,
        key2 = state.updatedAtMs,
        key3 = lifecycleOwner
    ) {
        if (!state.isPlaying) return@produceState
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                value = SystemClock.elapsedRealtime()
                delay(1_000L)
            }
        }
    }
    Canvas(modifier = modifier.height(3.dp)) {
        val elapsed = if (state.isPlaying) {
            ((nowMs - state.updatedAtMs).coerceAtLeast(0L) * state.playbackSpeed).toLong()
        } else 0L
        val pos = (state.positionMs + elapsed).coerceIn(0L, state.durationMs)
        val fraction = if (state.durationMs > 0L) {
            (pos.toFloat() / state.durationMs).coerceIn(0f, 1f)
        } else 0f
        val radius = CornerRadius(size.height / 2f, size.height / 2f)
        drawRoundRect(
            color = Color.White.copy(alpha = 0.22f),
            size = size,
            cornerRadius = radius
        )
        if (fraction > 0f) {
            drawRoundRect(
                color = accent,
                size = Size(size.width * fraction, size.height),
                cornerRadius = radius
            )
        }
    }
}

@Composable
private fun EqualizerBars(
    active: Boolean,
    color: Color,
    modifier: Modifier = Modifier
) {
    val phase = 1f // static bars: no per-frame redraw
    Canvas(modifier = modifier.size(width = 20.dp, height = 16.dp)) {
        val bars = 3
        val gap = size.width * 0.16f
        val barW = (size.width - gap * (bars - 1)) / bars
        for (i in 0 until bars) {
            val amp = if (active) {
                0.25f + 0.75f * abs(sin(phase + i * 1.9f))
            } else {
                0.35f
            }
            val barH = size.height * amp
            drawRoundRect(
                color = color.copy(alpha = if (active) 0.95f else 0.45f),
                topLeft = Offset(i * (barW + gap), size.height - barH),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )
        }
    }
}

@Composable
private fun PlayPauseButton(
    playing: Boolean,
    enabled: Boolean,
    size: Dp,
    onClick: () -> Unit
) {
    val accent = LocalAccent.current
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(if (enabled) accent else Color.White.copy(alpha = 0.10f)),
        contentAlignment = Alignment.Center
    ) {
        IconButton(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier.size(size)
        ) {
            Icon(
                imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (playing) "Pause" else "Play",
                tint = if (enabled) Color.Black.copy(alpha = 0.88f) else Color.White.copy(alpha = 0.35f),
                modifier = Modifier.size(size * 0.54f)
            )
        }
    }
}

@Composable
private fun ControlButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    size: Dp,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(size)
            .pressScale(interactionSource, pressedScale = 0.90f)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.13f))
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                enabled = enabled,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White.copy(alpha = if (enabled) 0.92f else 0.35f),
            modifier = Modifier.size(size * 0.48f)
        )
    }
}
