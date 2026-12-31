package com.lightlauncher.app.data

import com.google.gson.Gson
import com.google.gson.JsonParser
import java.util.UUID

enum class ClockStyle { DIGITAL, ANALOG }
enum class WidgetType { CLOCK, NOW_PLAYING, GATE, BATTERY, WIFI, SHORTCUTS }

data class ShortcutConfig(
    val packageName: String = "",
    val label: String = ""
)

const val GRID_COLS = 6
const val GRID_ROWS = 4
const val DEFAULT_WALLPAPER_ID = "dusk"

data class HomeWidget(
    val instanceId: String,
    val type: WidgetType,
    val gridX: Int,
    val gridY: Int,
    val spanX: Int = 2,
    val spanY: Int = 2
)

data class AppSettings(
    val clockStyle: ClockStyle = ClockStyle.DIGITAL,
    // Shortcut widget grid, 0 = fit automatically
    val shortcutColumns: Int = 0,
    val shortcutRows: Int = 0,
    val homeWidgets: List<HomeWidget> = defaultHomeWidgets(),
    val shortcuts: List<ShortcutConfig> = defaultShortcuts(),
    val wallpaperPreset: String = DEFAULT_WALLPAPER_ID,
    val wallpaperUri: String = "",
    val radioPackage: String = "",
    val onboardingCompleted: Boolean = false
)

fun defaultShortcuts(): List<ShortcutConfig> = emptyList()

/** Keeps only real shortcuts so the bottom bar grows one slot at a time. */
fun normalizedShortcuts(shortcuts: List<ShortcutConfig>): List<ShortcutConfig> =
    shortcuts.filter { it.packageName.isNotEmpty() }

fun defaultHomeWidgets(): List<HomeWidget> = listOf(
    HomeWidget("clock-1", WidgetType.CLOCK, gridX = 0, gridY = 0, spanX = 3, spanY = 2),
    HomeWidget("shortcuts-1", WidgetType.SHORTCUTS, gridX = 3, gridY = 0, spanX = 3, spanY = 4),
    HomeWidget("wifi-1", WidgetType.WIFI, gridX = 0, gridY = 2, spanX = 3, spanY = 1),
    HomeWidget("now-playing-1", WidgetType.NOW_PLAYING, gridX = 0, gridY = 3, spanX = 3, spanY = 1)
)

fun newWidgetId(): String = UUID.randomUUID().toString()

/** Preferred size first, then progressively smaller fallbacks (mirrors the mockup). */
fun widgetSizeCandidates(type: WidgetType): List<Pair<Int, Int>> = when (type) {
    WidgetType.CLOCK -> listOf(2 to 2, 2 to 1, 1 to 1)
    WidgetType.NOW_PLAYING -> listOf(3 to 2, 2 to 2, 2 to 1, 1 to 1)
    WidgetType.GATE -> listOf(3 to 2, 2 to 2, 2 to 1)
    WidgetType.BATTERY -> listOf(2 to 1, 2 to 2, 1 to 1)
    WidgetType.WIFI -> listOf(2 to 1, 2 to 2, 1 to 1)
    WidgetType.SHORTCUTS -> listOf(3 to 2, 6 to 1, 3 to 1, 2 to 1)
}

data class WidgetPlacement(val gridX: Int, val gridY: Int, val spanX: Int, val spanY: Int)

private fun widgetsOverlap(
    x: Int,
    y: Int,
    spanX: Int,
    spanY: Int,
    other: HomeWidget
): Boolean =
    x < other.gridX + other.spanX && x + spanX > other.gridX &&
            y < other.gridY + other.spanY && y + spanY > other.gridY

fun isPlacementFree(
    widgets: List<HomeWidget>,
    gridX: Int,
    gridY: Int,
    spanX: Int,
    spanY: Int,
    ignoreInstanceId: String? = null
): Boolean {
    if (gridX < 0 || gridY < 0 || spanX < 1 || spanY < 1) return false
    if (gridX + spanX > GRID_COLS || gridY + spanY > GRID_ROWS) return false
    return widgets.none { widget ->
        widget.instanceId != ignoreInstanceId &&
                widgetsOverlap(gridX, gridY, spanX, spanY, widget)
    }
}

fun firstFreePosition(
    widgets: List<HomeWidget>,
    spanX: Int,
    spanY: Int,
    ignoreInstanceId: String? = null
): Pair<Int, Int>? {
    for (row in 0 until GRID_ROWS) {
        for (col in 0 until GRID_COLS) {
            if (isPlacementFree(widgets, col, row, spanX, spanY, ignoreInstanceId)) {
                return col to row
            }
        }
    }
    return null
}

fun findWidgetPlacement(widgets: List<HomeWidget>, type: WidgetType): WidgetPlacement? {
    for ((spanX, spanY) in widgetSizeCandidates(type)) {
        val pos = firstFreePosition(widgets, spanX, spanY) ?: continue
        return WidgetPlacement(pos.first, pos.second, spanX, spanY)
    }
    return null
}

/** Legacy 3×2 widget record used only when migrating saved preferences. */
data class LegacyWidgetConfig(
    val id: String = "",
    val gridX: Int = 0,
    val gridY: Int = 0,
    val spanX: Int = 1,
    val spanY: Int = 1,
    val enabled: Boolean = true
)

/**
 * Converts the old 3×2 layout into the single 6×4 home page. Only Clock and
 * Now Playing survive; every other legacy widget type is discarded.
 */
fun migrateLegacyLayout(
    legacy: List<LegacyWidgetConfig>,
    showClock: Boolean,
    showNowPlaying: Boolean
): List<HomeWidget> {
    val supports = mapOf(
        "CLOCK" to (WidgetType.CLOCK to showClock),
        "NOW_PLAYING" to (WidgetType.NOW_PLAYING to showNowPlaying)
    )
    val result = mutableListOf<HomeWidget>()
    legacy.forEachIndexed { index, old ->
        val (type, visible) = supports[old.id] ?: return@forEachIndexed
        if (!old.enabled || !visible) return@forEachIndexed

        val spanX = (old.spanX * 2).coerceIn(1, GRID_COLS)
        val spanY = (old.spanY * 2).coerceIn(1, GRID_ROWS)
        val x = (old.gridX * 2).coerceIn(0, GRID_COLS - spanX)
        val y = (old.gridY * 2).coerceIn(0, GRID_ROWS - spanY)
        if (!isPlacementFree(result, x, y, spanX, spanY)) return@forEachIndexed

        result += HomeWidget(
            instanceId = "migrated-$index-${type.name.lowercase()}",
            type = type,
            gridX = x,
            gridY = y,
            spanX = spanX,
            spanY = spanY
        )
    }
    return result
}

/**
 * Decodes persisted home widgets, dropping entries whose type no longer exists
 * (e.g. the removed Speedometer) before Gson sees them so saved layouts survive.
 */
fun decodeHomeWidgets(json: String): List<HomeWidget> {
    val gson = Gson()
    val root = runCatching { JsonParser.parseString(json) }.getOrNull() ?: return emptyList()
    if (!root.isJsonArray) return emptyList()
    val knownTypes = WidgetType.entries.map { it.name }.toSet()
    val result = mutableListOf<HomeWidget>()
    root.asJsonArray.forEach { element ->
        if (!element.isJsonObject) return@forEach
        val type = element.asJsonObject.get("type")
            ?.takeIf { it.isJsonPrimitive }?.asString
        if (type == null || type !in knownTypes) return@forEach
        runCatching { gson.fromJson(element, HomeWidget::class.java) }
            .getOrNull()
            ?.let { result += it }
    }
    return runCatching { sanitizeWidgets(result) }.getOrDefault(emptyList())
}

/** Drops duplicate ids, out-of-bounds entries and overlaps from persisted data. */
fun sanitizeWidgets(widgets: List<HomeWidget>): List<HomeWidget> {
    val ids = mutableSetOf<String>()
    val result = mutableListOf<HomeWidget>()
    widgets.forEach { widget ->
        if (!ids.add(widget.instanceId)) return@forEach
        val spanX = widget.spanX.coerceIn(1, GRID_COLS)
        val spanY = widget.spanY.coerceIn(1, GRID_ROWS)
        val x = widget.gridX.coerceIn(0, GRID_COLS - spanX)
        val y = widget.gridY.coerceIn(0, GRID_ROWS - spanY)
        if (isPlacementFree(result, x, y, spanX, spanY)) {
            result += widget.copy(gridX = x, gridY = y, spanX = spanX, spanY = spanY)
        }
    }
    return result
}