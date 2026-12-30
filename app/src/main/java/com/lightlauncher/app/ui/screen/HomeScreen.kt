package com.lightlauncher.app.ui.screen

import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.rounded.Apps
import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoorFront
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventTimeoutCancellationException
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lightlauncher.app.data.AppSettings
import com.lightlauncher.app.data.ClockStyle
import com.lightlauncher.app.data.GRID_COLS
import com.lightlauncher.app.data.GRID_ROWS
import com.lightlauncher.app.data.HomeWidget
import com.lightlauncher.app.data.ShortcutConfig
import com.lightlauncher.app.data.WidgetType
import com.lightlauncher.app.data.findWidgetPlacement
import com.lightlauncher.app.data.isPlacementFree
import com.lightlauncher.app.model.GateDevice
import com.lightlauncher.app.model.GatePairingState
import com.lightlauncher.app.model.GatePairingStep
import com.lightlauncher.app.model.GateUiState
import com.lightlauncher.app.model.NowPlayingState
import com.lightlauncher.app.model.RadioState
import com.lightlauncher.app.ui.components.DialogHeading
import com.lightlauncher.app.ui.components.GateSetupDialog
import com.lightlauncher.app.ui.components.LauncherDialog
import com.lightlauncher.app.ui.components.WallpaperArt
import com.lightlauncher.app.ui.components.matteSurface
import com.lightlauncher.app.ui.components.pressScale
import com.lightlauncher.app.ui.theme.Danger
import com.lightlauncher.app.ui.theme.EditCardSurface
import com.lightlauncher.app.ui.theme.LocalAccent
import com.lightlauncher.app.ui.theme.MatteToolbarTint
import com.lightlauncher.app.ui.theme.MatteWidgetTint
import com.lightlauncher.app.ui.theme.Radii
import com.lightlauncher.app.ui.theme.TextMuted
import com.lightlauncher.app.ui.theme.wallpaperPresets
import com.lightlauncher.app.ui.widget.ClockWidget
import com.lightlauncher.app.ui.widget.GateWidget
import com.lightlauncher.app.ui.widget.NowPlayingWidget
import com.lightlauncher.app.util.hasWifiPermissions
import com.lightlauncher.app.util.requiredWifiPermissions
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private val GridGap = 10.dp
private val WidgetCorner = Radii.Card

private data class GridMetrics(val gap: Dp, val cellW: Dp, val cellH: Dp) {
    fun x(col: Int): Dp = gap + (cellW + gap) * col.toFloat()
    fun y(row: Int): Dp = gap + (cellH + gap) * row.toFloat()
    fun width(span: Int): Dp = cellW * span.toFloat() + gap * (span - 1).toFloat()
    fun height(span: Int): Dp = cellH * span.toFloat() + gap * (span - 1).toFloat()
}

/** Grid footprint shown as a tinted ghost while a widget is dragged or resized. */
private data class DropGhost(val col: Int, val row: Int, val spanX: Int, val spanY: Int)

private data class WidgetChoiceSpec(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val type: WidgetType
)

private fun proposedMove(
    widget: HomeWidget,
    widgets: List<HomeWidget>,
    offset: Offset,
    stepX: Float,
    stepY: Float
): Pair<Int, Int>? {
    if (stepX <= 0f || stepY <= 0f) return null
    val dx = (offset.x / stepX).roundToInt()
    val dy = (offset.y / stepY).roundToInt()
    val targetX = (widget.gridX + dx).coerceIn(0, GRID_COLS - widget.spanX)
    val targetY = (widget.gridY + dy).coerceIn(0, GRID_ROWS - widget.spanY)
    if (!isPlacementFree(widgets, targetX, targetY, widget.spanX, widget.spanY, widget.instanceId)) {
        return null
    }
    return targetX to targetY
}

private fun proposedResize(
    widget: HomeWidget,
    widgets: List<HomeWidget>,
    offset: Offset,
    stepX: Float,
    stepY: Float
): Pair<Int, Int>? {
    if (stepX <= 0f || stepY <= 0f) return null
    val dx = (offset.x / stepX).roundToInt()
    val dy = (offset.y / stepY).roundToInt()
    val targetW = (widget.spanX + dx).coerceIn(1, GRID_COLS - widget.gridX)
    val targetH = (widget.spanY + dy).coerceIn(1, GRID_ROWS - widget.gridY)
    if (!isPlacementFree(widgets, widget.gridX, widget.gridY, targetW, targetH, widget.instanceId)) {
        return null
    }
    return targetW to targetH
}

@Composable
fun HomeScreen(
    settings: AppSettings,
    nowPlaying: NowPlayingState?,
    radio: RadioState?,
    editMode: Boolean,
    revealRequests: Int,
    onEnterEditMode: () -> Unit,
    onExitEditMode: () -> Unit,
    onAddWidget: (WidgetType) -> Unit,
    onRemoveWidget: (String) -> Unit,
    onMoveWidget: (String, Int, Int) -> Unit,
    onResizeWidget: (String, Int, Int) -> Unit,
    onUpdateSettings: (AppSettings.() -> AppSettings) -> Unit,
    onSetWallpaperPreset: (String) -> Unit,
    onSetWallpaperImage: (String) -> Unit,
    onAssignRadio: () -> Unit,
    onClearRadio: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onRadioSeekUp: () -> Unit,
    onRadioSeekDown: () -> Unit,
    onLaunchRadio: () -> Unit,
    onTapNowPlaying: () -> Unit,
    gateState: GateUiState,
    gatePairing: GatePairingState,
    onGateCommand: (String) -> Unit,
    onBeginGatePairing: () -> Unit,
    onCancelGatePairing: () -> Unit,
    onRequestGateQr: (String) -> Unit,
    onChooseGateDevice: (GateDevice) -> Unit,
    onChooseGateSwitch: (String) -> Unit,
    onUnpairGate: () -> Unit,
    mediaConnected: Boolean,
    appInfoByPackage: Map<String, com.lightlauncher.app.model.AppInfo>,
    onLaunchShortcut: (String) -> Unit,
    onReorderShortcuts: (List<ShortcutConfig>) -> Unit,
    onAddShortcut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val accent = LocalAccent.current
    var showAddPicker by remember { mutableStateOf(false) }
    var showWallpaperSheet by remember { mutableStateOf(false) }
    var showGateSetup by remember { mutableStateOf(false) }
    var optionsWidgetId by remember { mutableStateOf<String?>(null) }

    // The edit toolbar covers the top row, so it steps aside until the next tap
    var toolbarVisible by remember { mutableStateOf(true) }
    var toolbarTaps by remember { mutableStateOf(0) }
    LaunchedEffect(editMode, toolbarTaps, revealRequests, showAddPicker, showWallpaperSheet) {
        toolbarVisible = true
        if (editMode && !showAddPicker && !showWallpaperSheet) {
            delay(3_000L)
            toolbarVisible = false
        }
    }
    LaunchedEffect(editMode) {
        if (!editMode) {
            showAddPicker = false
            showWallpaperSheet = false
            optionsWidgetId = null
            if (showGateSetup) {
                showGateSetup = false
                onCancelGatePairing()
            }
        }
    }

    LaunchedEffect(gatePairing.step) {
        if (gatePairing.step == GatePairingStep.Done) {
            showGateSetup = false
            onCancelGatePairing()
        }
    }

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri ?: return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        onSetWallpaperImage(uri.toString())
    }

    val openNotificationAccess: () -> Unit = {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
        Unit
    }

    Box(
        modifier = modifier.fillMaxSize()
    ) {
        // â”€â”€ Stage: 6Ã—4 grid â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(editMode) {
                    if (!editMode) {
                        detectTapGestures(onLongPress = { onEnterEditMode() })
                    }
                }
                .pointerInput(editMode) {
                    if (!editMode) return@pointerInput
                    awaitEachGesture {
                        // Final pass: buttons have already consumed their own taps,
                        // and drags have consumed their movement
                        var tap = true
                        val start = awaitFirstDown(
                            requireUnconsumed = false, pass = PointerEventPass.Final
                        )
                        if (start.isConsumed) tap = false
                        do {
                            val event = awaitPointerEvent(PointerEventPass.Final)
                            if (event.changes.any {
                                    it.isConsumed ||
                                            (it.position - start.position).getDistance() > viewConfiguration.touchSlop
                                }
                            ) tap = false
                        } while (event.changes.any { it.pressed })
                        if (tap) toolbarTaps++
                    }
                }
        ) {
            val metrics = GridMetrics(
                gap = GridGap,
                cellW = (maxWidth - GridGap * (GRID_COLS + 1).toFloat()) / GRID_COLS,
                cellH = (maxHeight - GridGap * (GRID_ROWS + 1).toFloat()) / GRID_ROWS
            )
            val density = LocalDensity.current
            val stepXPx = with(density) { (metrics.cellW + metrics.gap).toPx() }
            val stepYPx = with(density) { (metrics.cellH + metrics.gap).toPx() }
            val widgets = settings.homeWidgets

            var dragId by remember { mutableStateOf<String?>(null) }
            var dragOffset by remember { mutableStateOf(Offset.Zero) }
            var resizeId by remember { mutableStateOf<String?>(null) }
            var resizeOffset by remember { mutableStateOf(Offset.Zero) }

            val moving = dragId?.let { id -> widgets.find { it.instanceId == id } }
            val moveProposal = moving?.let { proposedMove(it, widgets, dragOffset, stepXPx, stepYPx) }
            val resizing = resizeId?.let { id -> widgets.find { it.instanceId == id } }
            val resizeProposal = resizing?.let { proposedResize(it, widgets, resizeOffset, stepXPx, stepYPx) }

            val ghost = when {
                moving != null && moveProposal != null ->
                    DropGhost(moveProposal.first, moveProposal.second, moving.spanX, moving.spanY)
                resizing != null && resizeProposal != null ->
                    DropGhost(resizing.gridX, resizing.gridY, resizeProposal.first, resizeProposal.second)
                else -> null
            }

            // Edit-mode cell overlay + snap target
            if (editMode) {
                for (row in 0 until GRID_ROWS) {
                    for (col in 0 until GRID_COLS) {
                        Box(
                            modifier = Modifier
                                .offset(x = metrics.x(col), y = metrics.y(row))
                                .size(metrics.cellW, metrics.cellH)
                                .border(
                                    width = 1.dp,
                                    color = Color.White.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(16.dp)
                                )
                        )
                    }
                }
                ghost?.let { target ->
                    Box(
                        modifier = Modifier
                            .offset(x = metrics.x(target.col), y = metrics.y(target.row))
                            .size(
                                width = metrics.width(target.spanX),
                                height = metrics.height(target.spanY)
                            )
                            .clip(RoundedCornerShape(16.dp))
                            .background(accent.copy(alpha = 0.16f))
                    )
                }
            }

            widgets.forEachIndexed { index, widget ->
                key(widget.instanceId) {
                    val currentPosition = if (dragId == widget.instanceId && moveProposal != null) {
                        moveProposal
                    } else {
                        widget.gridX to widget.gridY
                    }
                    val currentSpan = if (resizeId == widget.instanceId && resizeProposal != null) {
                        resizeProposal
                    } else {
                        widget.spanX to widget.spanY
                    }
                    val isActiveDrag = dragId == widget.instanceId || resizeId == widget.instanceId
                    val snapSpec = spring<Dp>(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                    val x by animateDpAsState(
                        targetValue = metrics.x(currentPosition.first),
                        animationSpec = snapSpec,
                        label = "widgetX"
                    )
                    val y by animateDpAsState(
                        targetValue = metrics.y(currentPosition.second),
                        animationSpec = snapSpec,
                        label = "widgetY"
                    )
                    val w by animateDpAsState(
                        targetValue = metrics.width(currentSpan.first),
                        animationSpec = snapSpec,
                        label = "widgetWidth"
                    )
                    val h by animateDpAsState(
                        targetValue = metrics.height(currentSpan.second),
                        animationSpec = snapSpec,
                        label = "widgetHeight"
                    )

                    WidgetCard(
                        widget = widget,
                        entranceIndex = index,
                        x = x,
                        y = y,
                        width = w,
                        height = h,
                        editMode = editMode,
                        active = isActiveDrag,
                        frameless = widget.type == WidgetType.CLOCK,
                        suppressLongPress = widget.type == WidgetType.SHORTCUTS,
                        onEnterEditMode = onEnterEditMode,
                        onRemove = { onRemoveWidget(widget.instanceId) },
                        onOpenOptions = { optionsWidgetId = widget.instanceId },
                        onDragModifier = Modifier.pointerInput(
                            editMode,
                            widget.instanceId,
                            widget.gridX,
                            widget.gridY,
                            widget.spanX,
                            widget.spanY,
                            widgets
                        ) {
                            if (editMode) {
                                detectDragGestures(
                                    onDragStart = {
                                        dragId = widget.instanceId
                                        dragOffset = Offset.Zero
                                    },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        dragOffset += amount
                                    },
                                    onDragEnd = {
                                        proposedMove(
                                            widget,
                                            widgets,
                                            dragOffset,
                                            stepXPx,
                                            stepYPx
                                        )?.let { (targetX, targetY) ->
                                            onMoveWidget(widget.instanceId, targetX, targetY)
                                        }
                                        dragId = null
                                        dragOffset = Offset.Zero
                                    },
                                    onDragCancel = {
                                        dragId = null
                                        dragOffset = Offset.Zero
                                    }
                                )
                            }
                        },
                        onResizeModifier = Modifier.pointerInput(
                            editMode,
                            widget.instanceId,
                            widget.gridX,
                            widget.gridY,
                            widget.spanX,
                            widget.spanY,
                            widgets
                        ) {
                            if (editMode) {
                                detectDragGestures(
                                    onDragStart = {
                                        resizeId = widget.instanceId
                                        resizeOffset = Offset.Zero
                                    },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        resizeOffset += amount
                                    },
                                    onDragEnd = {
                                        proposedResize(
                                            widget,
                                            widgets,
                                            resizeOffset,
                                            stepXPx,
                                            stepYPx
                                        )?.let { (targetW, targetH) ->
                                            onResizeWidget(widget.instanceId, targetW, targetH)
                                        }
                                        resizeId = null
                                        resizeOffset = Offset.Zero
                                    },
                                    onDragCancel = {
                                        resizeId = null
                                        resizeOffset = Offset.Zero
                                    }
                                )
                            }
                        }
                    ) {
                        when (widget.type) {
                            WidgetType.CLOCK -> ClockWidget(
                                style = settings.clockStyle,
                                modifier = Modifier.fillMaxSize()
                            )

                            WidgetType.NOW_PLAYING -> NowPlayingWidget(
                                state = nowPlaying,
                                radio = radio,
                                onPlayPause = onPlayPause,
                                onNext = onNext,
                                onPrev = onPrev,
                                onRadioSeekUp = onRadioSeekUp,
                                onRadioSeekDown = onRadioSeekDown,
                                onLaunchRadio = onLaunchRadio,
                                onTapToOpenApp = onTapNowPlaying,
                                modifier = Modifier.fillMaxSize(),
                                isEditing = editMode
                            )

                            WidgetType.GATE -> GateWidget(
                                state = gateState,
                                isEditing = editMode,
                                onCommand = onGateCommand,
                                modifier = Modifier.fillMaxSize()
                            )



                            WidgetType.BATTERY -> com.lightlauncher.app.ui.widget.BatteryWidget(
                                modifier = Modifier.fillMaxSize()
                            )
                            WidgetType.WIFI -> com.lightlauncher.app.ui.widget.WifiWidget(
                                modifier = Modifier.fillMaxSize(),
                                isEditing = editMode
                            )
                            WidgetType.SHORTCUTS -> com.lightlauncher.app.ui.widget.ShortcutsWidget(
                                shortcuts = settings.shortcuts,
                                appInfoByPackage = appInfoByPackage,
                                columns = settings.shortcutColumns,
                                rows = settings.shortcutRows,
                                isEditing = editMode,
                                onLaunch = onLaunchShortcut,
                                onReorder = onReorderShortcuts,
                                onAdd = onAddShortcut,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }

            // â”€â”€ In-edit floating toolbar â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
            if (editMode && toolbarVisible) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 10.dp)
                        .zIndex(10f)
                        .matteSurface(
                            shape = RoundedCornerShape(Radii.Tile),
                            tint = MatteToolbarTint,
                            shadowElevation = 14.dp
                        )
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ToolbarAction(
                        icon = Icons.Rounded.Check,
                        label = "Done",
                        emphasized = true,
                        onClick = onExitEditMode
                    )
                    ToolbarAction(
                        icon = Icons.Rounded.Add,
                        label = "Add widget",
                        onClick = { showAddPicker = true }
                    )
                    ToolbarAction(
                        icon = Icons.Rounded.Wallpaper,
                        label = "Wallpaper",
                        onClick = { showWallpaperSheet = true }
                    )
                }
            }
        }
    }

    if (showAddPicker && editMode) {
        AddWidgetDialog(
            widgets = settings.homeWidgets,
            onAdd = onAddWidget,
            onDismiss = { showAddPicker = false }
        )
    }

    if (showWallpaperSheet && editMode) {
        WallpaperDialog(
            settings = settings,
            onSelectPreset = { presetId ->
                onSetWallpaperPreset(presetId)
                showWallpaperSheet = false
            },
            onChooseImage = {
                showWallpaperSheet = false
                imagePicker.launch(arrayOf("image/*"))
            },
            onDismiss = { showWallpaperSheet = false }
        )
    }

    val optionsWidget = optionsWidgetId?.let { id ->
        settings.homeWidgets.find { it.instanceId == id }
    }
    if (optionsWidget != null) {
        WidgetOptionsDialog(
            widget = optionsWidget,
            settings = settings,
            gateState = gateState,
            notificationsConnected = mediaConnected,
            onUpdateSettings = onUpdateSettings,
            onAssignRadio = {
                optionsWidgetId = null
                onAssignRadio()
            },
            onClearRadio = onClearRadio,
            onPairGate = {
                optionsWidgetId = null
                onBeginGatePairing()
                showGateSetup = true
            },
            onUnpairGate = onUnpairGate,
            onOpenNotificationAccess = openNotificationAccess,
            onDismiss = { optionsWidgetId = null }
        )
    }

    if (showGateSetup) {
        GateSetupDialog(
            state = gatePairing,
            onRequestQr = onRequestGateQr,
            onChooseDevice = onChooseGateDevice,
            onChooseSwitch = onChooseGateSwitch,
            onRetry = onBeginGatePairing,
            onDismiss = {
                showGateSetup = false
                onCancelGatePairing()
            }
        )
    }
}

/**
 * Catches long-press on the widget card even when child controls (open app, Wi-Fi settings,
 * playback buttons, ...) consume the initial down event. Normal taps are left untouched.
 */
@Composable
private fun Modifier.widgetEditLongPress(onLongPress: () -> Unit): Modifier {
    val longPress by rememberUpdatedState(onLongPress)
    return this.pointerInput(Unit) {
        awaitEachGesture {
            // Main-pass receive happens after child controls have seen the down event, so
            // consuming it here blocks the stage's edit gesture without stealing child taps.
            val down = awaitFirstDown(requireUnconsumed = false)
            down.consume()
            try {
                withTimeout(viewConfiguration.longPressTimeoutMillis) {
                    waitForUpOrCancellation()
                }
            } catch (_: PointerEventTimeoutCancellationException) {
                longPress()
                // Swallow the rest of the gesture in Initial so child tap actions cancel.
                do {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    event.changes.forEach { it.consume() }
                } while (event.changes.any { it.pressed })
            }
        }
    }
}

@Composable
private fun WidgetCard(
    widget: HomeWidget,
    entranceIndex: Int,
    x: Dp,
    y: Dp,
    width: Dp,
    height: Dp,
    editMode: Boolean,
    active: Boolean,
    frameless: Boolean,
    suppressLongPress: Boolean,
    onEnterEditMode: () -> Unit,
    onRemove: () -> Unit,
    onOpenOptions: () -> Unit,
    onDragModifier: Modifier,
    onResizeModifier: Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val accent = LocalAccent.current
    val shape = RoundedCornerShape(WidgetCorner)
    val scale by animateFloatAsState(
        targetValue = if (active) 1.03f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "widgetScale"
    )

    Box(
        modifier = Modifier
            .offset(x = x, y = y)
            .size(width, height)
            .zIndex(if (active) 2f else 0f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                when {
                    editMode -> Modifier
                        .clip(shape)
                        .background(EditCardSurface)
                        .dashedBorder(accent.copy(alpha = 0.7f), 2.dp, WidgetCorner)
                    frameless -> Modifier
                    else -> Modifier.matteSurface(
                        shape = shape,
                        tint = MatteWidgetTint,
                        shadowElevation = 12.dp
                    )
                }
            )
            .then(
                when {
                    editMode -> onDragModifier
                    suppressLongPress -> Modifier
                    else -> Modifier.widgetEditLongPress(onEnterEditMode)
                }
            )
    ) {
        content()
        if (editMode) {
            // Shields the widget's own controls, so tapping its surface counts as a plain tap
            Box(Modifier.matchParentSize().pointerInput(Unit) {})
            // Widget options
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.60f))
                    .clickable(onClick = onOpenOptions),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Widget options",
                    tint = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.size(17.dp)
                )
            }

            // Remove
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.60f))
                    .clickable(onClick = onRemove),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Remove ${widget.type.name.lowercase()}",
                    tint = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier.size(18.dp)
                )
            }

            // Resize
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.60f))
                    .then(onResizeModifier),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.OpenWith,
                    contentDescription = "Resize ${widget.type.name.lowercase()}",
                    tint = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

private fun Modifier.dashedBorder(color: Color, width: Dp, radius: Dp): Modifier = drawBehind {
    val strokeWidth = width.toPx()
    val inset = strokeWidth / 2f
    drawRoundRect(
        color = color,
        topLeft = Offset(inset, inset),
        size = Size(size.width - strokeWidth, size.height - strokeWidth),
        cornerRadius = CornerRadius(radius.toPx(), radius.toPx()),
        style = Stroke(
            width = strokeWidth,
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12.dp.toPx(), 7.dp.toPx()))
        )
    )
}

@Composable
private fun ToolbarAction(
    icon: ImageVector,
    label: String,
    emphasized: Boolean = false,
    onClick: () -> Unit
) {
    val accent = LocalAccent.current
    val interactionSource = remember { MutableInteractionSource() }
    val content = if (emphasized) Color.Black else Color.White
    Row(
        modifier = Modifier
            .pressScale(interactionSource, pressedScale = 0.94f)
            .clip(RoundedCornerShape(Radii.Small))
            .background(if (emphasized) accent else Color.White.copy(alpha = 0.09f))
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            color = content,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun AddWidgetDialog(
    widgets: List<HomeWidget>,
    onAdd: (WidgetType) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var message by remember { mutableStateOf<String?>(null) }
    val wifiPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { }

    LauncherDialog(
        onDismiss = onDismiss,
        minWidth = 380.dp,
        maxWidth = 560.dp,
        scrollable = true
    ) {
        DialogHeading("Add widget")
        Spacer(Modifier.height(16.dp))

        val choose: (WidgetType) -> Unit = { type ->
            if (findWidgetPlacement(widgets, type) == null) {
                message = "No room for this widget"
            } else {
                if (type == WidgetType.WIFI && !hasWifiPermissions(context)) {
                    runCatching { wifiPermissionLauncher.launch(requiredWifiPermissions()) }
                }
                onAdd(type)
                onDismiss()
            }
        }
        val choices = listOf(
            WidgetChoiceSpec(Icons.Rounded.AccessTime, "Clock", "Time & date", WidgetType.CLOCK),
            WidgetChoiceSpec(Icons.Rounded.MusicNote, "Now Playing", "Music & radio", WidgetType.NOW_PLAYING),
            WidgetChoiceSpec(Icons.Rounded.DoorFront, "Gate", "Gate controls", WidgetType.GATE),
            WidgetChoiceSpec(Icons.Rounded.BatteryFull, "Battery", "Car voltage", WidgetType.BATTERY),
            WidgetChoiceSpec(Icons.Rounded.Wifi, "Wi-Fi", "Network status", WidgetType.WIFI),
            WidgetChoiceSpec(Icons.Rounded.Apps, "Shortcuts", "Your apps", WidgetType.SHORTCUTS)
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            choices.chunked(3).forEach { rowChoices ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowChoices.forEach { choice ->
                        WidgetChoice(
                            icon = choice.icon,
                            title = choice.title,
                            subtitle = choice.subtitle,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        ) {
                            choose(choice.type)
                        }
                    }
                }
            }
        }

        message?.let { text ->
            Spacer(Modifier.height(12.dp))
            Text(
                text = text,
                color = Danger,
                fontSize = 13.sp,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
        }

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextMuted, fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun WidgetChoice(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val accent = LocalAccent.current
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(Radii.Tile)
    Column(
        modifier = modifier
            .pressScale(interactionSource, pressedScale = 0.95f)
            .clip(shape)
            .background(Color.White.copy(alpha = 0.07f))
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick
            )
            .padding(horizontal = 10.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = accent, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = title,
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            lineHeight = 17.sp,
            maxLines = 2,
            textAlign = TextAlign.Center,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = subtitle,
            color = TextMuted,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            maxLines = 2,
            textAlign = TextAlign.Center,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun WallpaperDialog(
    settings: AppSettings,
    onSelectPreset: (String) -> Unit,
    onChooseImage: () -> Unit,
    onDismiss: () -> Unit
) {
    val hasImage = settings.wallpaperUri.isNotEmpty()
    val accent = LocalAccent.current

    LauncherDialog(
        onDismiss = onDismiss,
        minWidth = 440.dp,
        maxWidth = 660.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DialogHeading("Wallpaper")
            Spacer(Modifier.weight(1f))
            Text(
                text = if (hasImage) "Custom image active" else "Pick a preset or your own photo",
                color = TextMuted,
                fontSize = 12.sp
            )
        }
        Spacer(Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            wallpaperPresets.forEach { preset ->
                val selected = !hasImage && settings.wallpaperPreset == preset.id
                val shape = RoundedCornerShape(Radii.Tile)
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(shape)
                            .clickable { onSelectPreset(preset.id) }
                    ) {
                        WallpaperArt(
                            presetId = preset.id,
                            modifier = Modifier.matchParentSize()
                        )
                        if (selected) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(accent),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = Color.Black,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = preset.label,
                        color = if (selected) accent else TextMuted,
                        fontSize = 13.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
        Spacer(Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onChooseImage,
                shape = RoundedCornerShape(Radii.Small),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = Color.Black
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Icon(
                    Icons.Rounded.Image,
                    null,
                    tint = Color.Black,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("Choose image", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextMuted, fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun WidgetOptionsDialog(
    widget: HomeWidget,
    settings: AppSettings,
    gateState: GateUiState,
    notificationsConnected: Boolean,
    onUpdateSettings: (AppSettings.() -> AppSettings) -> Unit,
    onAssignRadio: () -> Unit,
    onClearRadio: () -> Unit,
    onPairGate: () -> Unit,
    onUnpairGate: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onDismiss: () -> Unit
) {
    val title = when (widget.type) {
        WidgetType.CLOCK -> "Clock options"
        WidgetType.NOW_PLAYING -> "Now Playing options"
        WidgetType.GATE -> "Gate options"
        WidgetType.SHORTCUTS -> "Shortcut options"
        WidgetType.BATTERY -> "Battery options"
        WidgetType.WIFI -> "Wi-Fi options"
    }
    val accent = LocalAccent.current

    LauncherDialog(
        onDismiss = onDismiss,
        minWidth = 340.dp,
        maxWidth = 460.dp
    ) {
        DialogHeading(title)
        Spacer(Modifier.height(16.dp))

        when (widget.type) {
            WidgetType.CLOCK -> {
                OptionRow(
                    label = "Digital",
                    selected = settings.clockStyle == ClockStyle.DIGITAL
                ) {
                    onUpdateSettings { copy(clockStyle = ClockStyle.DIGITAL) }
                    onDismiss()
                }
                OptionRow(
                    label = "Analog",
                    selected = settings.clockStyle == ClockStyle.ANALOG
                ) {
                    onUpdateSettings { copy(clockStyle = ClockStyle.ANALOG) }
                    onDismiss()
                }
            }

            WidgetType.NOW_PLAYING -> {
                Text(
                    text = "Radio app",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextMuted
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = settings.radioPackage.ifEmpty { "No radio app assigned" },
                    color = if (settings.radioPackage.isEmpty()) TextMuted else Color.White.copy(alpha = 0.92f),
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onAssignRadio,
                        shape = RoundedCornerShape(Radii.Small),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent.copy(alpha = 0.18f),
                            contentColor = accent
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Radio,
                            null,
                            tint = accent,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (settings.radioPackage.isEmpty()) "Assign radio app" else "Change radio app",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    if (settings.radioPackage.isNotEmpty()) {
                        TextButton(onClick = onClearRadio) {
                            Text("Clear", color = Danger, fontSize = 13.sp)
                        }
                    }
                }
            }

            WidgetType.GATE -> {
                Text(
                    text = "Gate",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextMuted
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (gateState.paired) {
                        gateState.deviceName.ifEmpty { "Paired gate" }
                    } else {
                        "No gate paired"
                    },
                    color = if (gateState.paired) Color.White.copy(alpha = 0.92f) else TextMuted,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onPairGate,
                        shape = RoundedCornerShape(Radii.Small),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent.copy(alpha = 0.18f),
                            contentColor = accent
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            Icons.Rounded.DoorFront,
                            null,
                            tint = accent,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (gateState.paired) "Change gate" else "Pair gate",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    if (gateState.paired) {
                        TextButton(onClick = onUnpairGate) {
                            Text("Unpair", color = Danger, fontSize = 13.sp)
                        }
                    }
                }
            }



            WidgetType.BATTERY -> Unit
            WidgetType.WIFI -> com.lightlauncher.app.ui.widget.WifiOptions()
            WidgetType.SHORTCUTS -> {
                GridSizeRow("Columns", settings.shortcutColumns, 8) { n ->
                    onUpdateSettings { copy(shortcutColumns = n) }
                }
                GridSizeRow("Rows", settings.shortcutRows, 4) { n ->
                    onUpdateSettings { copy(shortcutRows = n) }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onDismiss) {
                Text("Close", color = TextMuted, fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun OptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val accent = LocalAccent.current
    val shape = RoundedCornerShape(Radii.Item)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(shape)
            .background(if (selected) accent.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.06f))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.weight(1f)
        )
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Selected",
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun GridSizeRow(label: String, selected: Int, max: Int, onSelect: (Int) -> Unit) {
    Text(label, color = Color.White, fontSize = 14.sp)
    Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
        for (n in 0..max) {
            TextButton(onClick = { onSelect(n) }) {
                Text(
                    if (n == 0) "Auto" else "$n",
                    color = if (n == selected) LocalAccent.current else Color.White.copy(alpha = 0.5f),
                    fontSize = 18.sp
                )
            }
        }
    }
}