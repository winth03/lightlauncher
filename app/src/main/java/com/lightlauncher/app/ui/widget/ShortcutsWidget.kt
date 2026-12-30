package com.lightlauncher.app.ui.widget

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventTimeoutCancellationException
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.graphics.drawable.toBitmap
import com.lightlauncher.app.data.ShortcutConfig
import com.lightlauncher.app.data.normalizedShortcuts
import com.lightlauncher.app.model.AppInfo
import kotlinx.coroutines.delay

private data class OrderedShortcut(
    val key: String,
    val shortcut: ShortcutConfig
)

private fun orderedShortcuts(shortcuts: List<ShortcutConfig>): List<OrderedShortcut> {
    val counts = mutableMapOf<String, Int>()
    return shortcuts.map { shortcut ->
        val base = "${shortcut.packageName}|${shortcut.label}"
        val n = counts.getOrDefault(base, 0)
        counts[base] = n + 1
        OrderedShortcut("$base#$n", shortcut)
    }
}

/** App shortcuts. Tap to open; long-press an icon and drag to reorder, release to apply. */
@Composable
fun ShortcutsWidget(
    shortcuts: List<ShortcutConfig>,
    appInfoByPackage: Map<String, AppInfo>,
    isEditing: Boolean,
    onLaunch: (String) -> Unit,
    onReorder: (List<ShortcutConfig>) -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
    columns: Int = 0,
    rows: Int = 0
) {
    val apps = normalizedShortcuts(shortcuts)
    var entries by remember { mutableStateOf(orderedShortcuts(apps)) }
    var draggingKey by remember { mutableStateOf<String?>(null) }
    var dragPos by remember { mutableStateOf(Offset.Zero) }
    var orderChanged by remember { mutableStateOf(false) }
    var overTrash by remember { mutableStateOf(false) }
    var gridCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val gridState = rememberLazyGridState()
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(apps) {
        if (draggingKey == null) entries = orderedShortcuts(apps)
    }

    fun moveDraggedTo(pointer: Offset) {
        val key = draggingKey ?: return
        val from = entries.indexOfFirst { it.key == key }
        if (from < 0) return
        // The tile after the last shortcut is the trash while dragging
        overTrash = gridState.layoutInfo.visibleItemsInfo
            .firstOrNull { it.index == entries.size }
            ?.let {
                pointer.x >= it.offset.x && pointer.x <= it.offset.x + it.size.width &&
                        pointer.y >= it.offset.y && pointer.y <= it.offset.y + it.size.height
            } == true
        if (overTrash) return
        // Hit-test across every visible row/column, snapping to the nearest tile center
        // when the pointer sits in a gap between cells.
        var bestIndex = -1
        var bestDistance = Float.MAX_VALUE
        for (info in gridState.layoutInfo.visibleItemsInfo) {
            if (info.index !in entries.indices) continue
            val centerX = info.offset.x + info.size.width / 2f
            val centerY = info.offset.y + info.size.height / 2f
            val dx = pointer.x - centerX
            val dy = pointer.y - centerY
            val distance = dx * dx + dy * dy
            if (distance < bestDistance) {
                bestDistance = distance
                bestIndex = info.index
            }
        }
        if (bestIndex < 0 || bestIndex == from) return
        val next = entries.toMutableList()
        val moved = next.removeAt(from)
        next.add(bestIndex, moved)
        entries = next
        orderChanged = true
    }

    // Keep scrolling while a dragged shortcut is held near the top or bottom edge.
    LaunchedEffect(draggingKey) {
        if (draggingKey == null) return@LaunchedEffect
        val edge = with(density) { 48.dp.toPx() }
        while (draggingKey != null) {
            val height = gridCoords?.size?.height ?: 0
            if (height > 0) {
                val p = dragPos
                val speed = when {
                    p.y < edge -> -((edge - p.y) / edge).coerceIn(0.25f, 1f) * 20f
                    p.y > height - edge ->
                        ((p.y - (height - edge)) / edge).coerceIn(0.25f, 1f) * 20f
                    else -> 0f
                }
                if (speed != 0f) {
                    gridState.scrollBy(speed)
                    moveDraggedTo(dragPos)
                }
            }
            delay(16L)
        }
    }

    BoxWithConstraints(modifier = modifier.padding(8.dp)) {
        val tile = when {
            rows > 0 -> maxHeight / rows
            else -> 96.dp
        }
        val iconSize = minOf(tile * 0.55f, 72.dp)
        LazyVerticalGrid(
            state = gridState,
            columns = when {
                columns > 0 -> GridCells.Fixed(columns)
                else -> GridCells.Adaptive(96.dp)
            },
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { gridCoords = it },
            userScrollEnabled = !isEditing
        ) {
            itemsIndexed(entries, key = { _, entry -> entry.key }) { index, entry ->
                val shortcut = entry.shortcut
                val info = appInfoByPackage[shortcut.packageName]
                val bitmap = remember(info?.packageName, info?.icon) {
                    info?.icon?.let { runCatching { it.toBitmap(144, 144).asImageBitmap() }.getOrNull() }
                }
                val dragging = draggingKey == entry.key
                Column(
                    modifier = Modifier
                        .height(tile)
                        .graphicsLayer {
                            scaleX = if (dragging) 1.06f else 1f
                            scaleY = if (dragging) 1.06f else 1f
                            alpha = if (dragging) 0.92f else 1f
                        }
                        .zIndex(if (dragging) 1f else 0f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .then(
                                if (isEditing) {
                                    Modifier
                                } else {
                                    Modifier.shortcutIconGesture(
                                        onTap = { onLaunch(shortcut.packageName) },
                                        onLongPressStart = { localOffset, dragCoords ->
                                            val grid = gridCoords
                                            if (grid != null && dragCoords.isAttached) {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                val pos = grid.localPositionOf(dragCoords, localOffset)
                                                draggingKey = entry.key
                                                dragPos = pos
                                                orderChanged = false
                                                overTrash = false
                                            }
                                        },
                                        onDrag = { delta ->
                                            if (draggingKey != null) {
                                                dragPos += delta
                                                moveDraggedTo(dragPos)
                                            }
                                        },
                                        onEnd = {
                                            if (draggingKey != null) {
                                                val dropped = draggingKey
                                                draggingKey = null
                                                if (overTrash) {
                                                    entries = entries.filterNot { it.key == dropped }
                                                    overTrash = false
                                                    onReorder(entries.map { it.shortcut })
                                                } else if (orderChanged) {
                                                    onReorder(entries.map { it.shortcut })
                                                }
                                            }
                                            orderChanged = false
                                        },
                                        onCancel = {
                                            if (draggingKey != null) {
                                                draggingKey = null
                                                overTrash = false
                                                entries = orderedShortcuts(apps)
                                                orderChanged = false
                                            }
                                        }
                                    )
                                }
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (bitmap != null) Image(bitmap, null, Modifier.size(iconSize))
                        Text(
                            shortcut.label.ifEmpty { shortcut.packageName },
                            color = Color.White, fontSize = 13.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            item(key = "action-tile") {
                if (draggingKey == null) {
                    ActionTile(Icons.Rounded.Add, "Add shortcut", tile, !isEditing, onAdd)
                } else {
                    Box(
                        modifier = Modifier
                            .height(tile)
                            .fillMaxWidth()
                            .padding(4.dp)
                            .background(
                                Color(0xFFE5484D).copy(alpha = if (overTrash) 0.85f else 0.25f),
                                RoundedCornerShape(16.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Delete, "Drop here to remove", Modifier.size(36.dp), tint = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun Modifier.shortcutIconGesture(
    onTap: () -> Unit,
    onLongPressStart: (Offset, LayoutCoordinates) -> Unit,
    onDrag: (Offset) -> Unit,
    onEnd: () -> Unit,
    onCancel: () -> Unit
): Modifier {
    var coords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val tap by rememberUpdatedState(onTap)
    val longPressStart by rememberUpdatedState(onLongPressStart)
    val drag by rememberUpdatedState(onDrag)
    val end by rememberUpdatedState(onEnd)
    val cancel by rememberUpdatedState(onCancel)
    return this
        .onGloballyPositioned { coords = it }
        .pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                // Claim the down event so home edit-mode long-press handlers don't also fire.
                down.consume()
                val up = try {
                    withTimeout(viewConfiguration.longPressTimeoutMillis) {
                        waitForUpOrCancellation()
                    }
                } catch (_: PointerEventTimeoutCancellationException) {
                    val c = coords
                    if (c != null && c.isAttached) {
                        longPressStart(down.position, c)
                        val completed = drag(down.id) { change ->
                            val delta = change.positionChange()
                            change.consume()
                            drag(delta)
                        }
                        if (completed) end() else cancel()
                    }
                    return@awaitEachGesture
                }
                if (up != null) {
                    up.consume()
                    tap()
                }
            }
        }
}

@Composable
private fun ActionTile(icon: ImageVector, label: String, height: Dp, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier.height(height).fillMaxWidth().clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, label, Modifier.size(36.dp), tint = Color.White)
    }
}