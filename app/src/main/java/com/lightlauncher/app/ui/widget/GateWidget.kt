package com.lightlauncher.app.ui.widget

import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lightlauncher.app.model.GateLink
import com.lightlauncher.app.model.GateUiState
import com.lightlauncher.app.ui.components.pressScale
import com.lightlauncher.app.ui.theme.GateClosePeach
import com.lightlauncher.app.ui.theme.GateErrorRed
import com.lightlauncher.app.ui.theme.GateOpenBlue
import com.lightlauncher.app.ui.theme.GateStopRed
import com.lightlauncher.app.ui.theme.Success
import com.lightlauncher.app.ui.theme.TabularNums
import com.lightlauncher.app.ui.theme.WarningAmber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.min

private val GateContent = Color.White
private val GateSub = Color.White.copy(alpha = 0.68f)
private val GateOnline = Success
private val GateWarn = WarningAmber
private val GateError = GateErrorRed
private val GateOpenColor = GateOpenBlue
private val GateStopColor = GateStopRed
private val GateCloseColor = GateClosePeach

private enum class GateAction(val id: String, val label: String, val color: Color) {
    OPEN("open", "Open", GateOpenColor),
    STOP("stop", "Stop", GateStopColor),
    CLOSE("close", "Close", GateCloseColor)
}

@Composable
fun GateWidget(
    state: GateUiState,
    isEditing: Boolean,
    onCommand: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        if (!state.paired) {
            UnpairedGate(compact = maxHeight < 112.dp || maxWidth < 230.dp)
            return@BoxWithConstraints
        }
        val compact = maxHeight < 118.dp || maxWidth < 230.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (compact) 6.dp else 10.dp, vertical = if (compact) 5.dp else 8.dp)
        ) {
            GateStatusRow(state = state, compact = compact)
            Spacer(Modifier.height(if (compact) 4.dp else 6.dp))
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 7.dp)
            ) {
                GateAction.entries.forEach { action ->
                    GateButton(
                        action = action,
                        compact = compact,
                        enabled = !isEditing,
                        busy = state.activeCommand == action.id,
                        onClick = { onCommand(action.id) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }
        }
    }
}

@Composable
private fun GateStatusRow(state: GateUiState, compact: Boolean) {
    val (text, color) = gateStatus(state)
    val labelSize = if (compact) 11.sp else 13.sp
    val online = color == GateOnline
    val pulse = 1f
    Row(
        modifier = Modifier, verticalAlignment = Alignment.CenterVertically
    ) {
        Canvas(modifier = Modifier.size(if (compact) 12.dp else 15.dp)) {
            if (online) {
                drawCircle(
                    color = color.copy(alpha = 0.18f * pulse),
                    radius = size.minDimension * 0.50f
                )
                drawCircle(
                    color = color.copy(alpha = 0.55f * pulse),
                    radius = size.minDimension * 0.40f,
                    style = Stroke(1.dp.toPx())
                )
            }
            drawCircle(
                color = color.copy(alpha = if (online) pulse else 1f),
                radius = size.minDimension * 0.28f
            )
        }
        Spacer(Modifier.width(if (compact) 4.dp else 5.dp))
        Text(
            text = text,
            color = if (state.message != null) GateContent.copy(alpha = 0.9f) else GateSub,
            fontSize = labelSize,
            style = LocalTextStyle.current.copy(fontFeatureSettings = TabularNums),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun UnpairedGate(compact: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = null,
            tint = GateContent.copy(alpha = 0.35f),
            modifier = Modifier.size(if (compact) 16.dp else 22.dp)
        )
        if (compact) {
            Spacer(Modifier.height(3.dp))
            Text("Not paired", color = GateSub, fontSize = 11.sp, maxLines = 1)
        } else {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Not paired",
                color = GateContent.copy(alpha = 0.85f),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = "Open widget options to pair",
                color = GateSub,
                fontSize = 12.sp,
                maxLines = 1,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun GateButton(
    action: GateAction,
    compact: Boolean,
    enabled: Boolean,
    busy: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(if (compact) 14.dp else 22.dp)
    val dimming = when {
        !enabled -> 0.35f
        busy -> 0.5f
        else -> 1f
    }
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .shadow(
                elevation = if (compact) 4.dp else 8.dp,
                shape = shape,
                clip = false,
                ambientColor = Color.Black.copy(alpha = 0.45f),
                spotColor = Color.Black.copy(alpha = 0.45f)
            )
            .pressScale(interactionSource, pressedScale = 0.94f)
            .clip(shape)
            .background(action.color.copy(alpha = 0.20f))
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                enabled = enabled,
                onClick = onClick
            )
            .alpha(dimming),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            GateIcon(
                action = action,
                size = if (compact) 22.dp else 30.dp
            )
            if (!compact) {
                Spacer(Modifier.height(5.dp))
                Text(
                    text = action.label,
                    color = GateContent,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun GateIcon(action: GateAction, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val s = this.size.minDimension / 24f
        val stroke = Stroke(
            width = 1.8f * s,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
        when (action) {
            GateAction.OPEN -> {
                val path = Path().apply {
                    moveTo(4f * s, 16f * s)
                    lineTo(12f * s, 8f * s)
                    lineTo(20f * s, 16f * s)
                }
                drawPath(path, color = action.color, style = stroke)
            }
            GateAction.CLOSE -> {
                val path = Path().apply {
                    moveTo(4f * s, 8f * s)
                    lineTo(12f * s, 16f * s)
                    lineTo(20f * s, 8f * s)
                }
                drawPath(path, color = action.color, style = stroke)
            }
            GateAction.STOP -> {
                drawRect(
                    color = action.color,
                    topLeft = Offset(6f * s, 6f * s),
                    size = Size(12f * s, 12f * s)
                )
            }
        }
    }
}

private fun gateStatus(state: GateUiState): Pair<String, Color> {
    state.message?.let { message ->
        val color = when {
            message.startsWith("✓") -> GateOnline
            message.startsWith("✗") -> GateError
            else -> GateContent.copy(alpha = 0.85f)
        }
        return message to color
    }
    return when (val link = state.link) {
        GateLink.Idle, GateLink.Checking -> "Checking…" to GateSub
        GateLink.Online -> "Gate online · ${clock(state.lastCheckedMillis)}" to GateOnline
        GateLink.ControllerOffline ->
            "Controller offline · ${clock(state.lastCheckedMillis)}" to GateWarn
        GateLink.Connected -> "Connected · ${clock(state.lastCheckedMillis)}" to GateOnline
        is GateLink.Error -> link.message to GateError
    }
}

private fun clock(millis: Long): String {
    if (millis <= 0L) return "--:--"
    return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(millis))
}
