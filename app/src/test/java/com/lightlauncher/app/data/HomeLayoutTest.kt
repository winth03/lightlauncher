package com.lightlauncher.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeLayoutTest {

    @Test
    fun defaultsUseSingleHomeWithThreeWidgets() {
        val defaults = defaultHomeWidgets()

        assertEquals(GRID_COLS, 6)
        assertEquals(GRID_ROWS, 4)
        assertEquals(3, defaults.size)
        assertEquals(
            listOf(WidgetType.CLOCK, WidgetType.NOW_PLAYING, WidgetType.SHORTCUTS),
            defaults.map { it.type }
        )
        assertTrue(defaults.all { it.spanX in 1..GRID_COLS && it.spanY in 1..GRID_ROWS })
        assertTrue(defaults.all { it.gridX + it.spanX <= GRID_COLS && it.gridY + it.spanY <= GRID_ROWS })
        assertTrue(defaultShortcuts().isEmpty())
        assertEquals(
            listOf("com.example.maps", "com.example.music"),
            normalizedShortcuts(
                listOf(
                    ShortcutConfig(),
                    ShortcutConfig(packageName = "com.example.maps", label = "Maps"),
                    ShortcutConfig(label = "Legacy empty slot"),
                    ShortcutConfig(packageName = "com.example.music", label = "Music")
                )
            ).map { it.packageName }
        )
    }

    @Test
    fun placementChecksBoundsAndOverlaps() {
        val widgets = listOf(
            HomeWidget("a", WidgetType.CLOCK, gridX = 0, gridY = 0, spanX = 2, spanY = 2)
        )

        assertTrue(isPlacementFree(widgets, 2, 0, 2, 2))
        assertFalse(isPlacementFree(widgets, 1, 1, 2, 2))
        assertFalse(isPlacementFree(widgets, 5, 0, 2, 1))
        assertFalse(isPlacementFree(widgets, 0, 3, 1, 2))
        assertFalse(isPlacementFree(widgets, -1, 0, 1, 1))
        assertTrue(isPlacementFree(widgets, 0, 0, 2, 2, ignoreInstanceId = "a"))
    }

    @Test
    fun addWidgetFallsBackToSmallerSizeWhenPreferredDoesNotFit() {
        // Fill rows 0-1 completely with three 2x2 widgets at columns 0, 2 and 4.
        val widgets = listOf(
            HomeWidget("a", WidgetType.CLOCK, 0, 0, 2, 2),
            HomeWidget("b", WidgetType.CLOCK, 2, 0, 2, 2),
            HomeWidget("c", WidgetType.CLOCK, 4, 0, 2, 2)
        )

        val placement = findWidgetPlacement(widgets, WidgetType.NOW_PLAYING)
        assertNotNull(placement)
        assertEquals(3, placement!!.spanX)
        assertEquals(2, placement.spanY)
        assertEquals(0, placement.gridX)
        assertEquals(2, placement.gridY)
    }

    @Test
    fun addWidgetReportsNoRoomWhenGridIsFull() {
        val widgets = buildList {
            for (row in 0 until GRID_ROWS) {
                for (col in 0 until GRID_COLS) {
                    add(
                        HomeWidget(
                            instanceId = "w-$col-$row",
                            type = WidgetType.CLOCK,
                            gridX = col,
                            gridY = row,
                            spanX = 1,
                            spanY = 1
                        )
                    )
                }
            }
        }

        assertNull(findWidgetPlacement(widgets, WidgetType.CLOCK))
    }

    @Test
    fun sanitizeDropsDuplicatesAndOverlapsAndClampsBounds() {
        val widgets = listOf(
            HomeWidget("a", WidgetType.CLOCK, gridX = 0, gridY = 0, spanX = 2, spanY = 2),
            HomeWidget("a", WidgetType.GATE, gridX = 2, gridY = 0, spanX = 2, spanY = 2),
            HomeWidget("b", WidgetType.NOW_PLAYING, gridX = 1, gridY = 1, spanX = 3, spanY = 2),
            HomeWidget("c", WidgetType.CLOCK, gridX = 9, gridY = 9, spanX = 20, spanY = 20)
        )

        val sanitized = sanitizeWidgets(widgets)

        assertEquals(1, sanitized.size)
        assertEquals("a", sanitized[0].instanceId)
    }

    @Test
    fun sanitizeClampsOutOfBoundsWidgetToGrid() {
        val sanitized = sanitizeWidgets(
            listOf(
                HomeWidget("a", WidgetType.CLOCK, gridX = 9, gridY = 9, spanX = 20, spanY = 20)
            )
        )

        assertEquals(1, sanitized.size)
        assertEquals(GRID_COLS, sanitized.single().spanX)
        assertEquals(GRID_ROWS, sanitized.single().spanY)
        assertEquals(0, sanitized.single().gridX)
        assertEquals(0, sanitized.single().gridY)
    }

    @Test
    fun legacyMigrationKeepsOnlySupportedVisibleWidgets() {
        val legacy = listOf(
            LegacyWidgetConfig("CLOCK", gridX = 0, gridY = 0, spanX = 1, spanY = 1),
            LegacyWidgetConfig("WEATHER", gridX = 1, gridY = 0, spanX = 1, spanY = 1),
            LegacyWidgetConfig("TELEMETRY", gridX = 2, gridY = 0, spanX = 1, spanY = 2),
            LegacyWidgetConfig("NOW_PLAYING", gridX = 0, gridY = 1, spanX = 2, spanY = 1),
            LegacyWidgetConfig("SPEEDOMETER", gridX = 2, gridY = 1, spanX = 1, spanY = 1, enabled = false)
        )

        val migrated = migrateLegacyLayout(
            legacy = legacy,
            showClock = true,
            showNowPlaying = true
        )

        assertEquals(listOf(WidgetType.CLOCK, WidgetType.NOW_PLAYING), migrated.map { it.type })
        assertEquals(0, migrated[0].gridX)
        assertEquals(0, migrated[0].gridY)
        assertEquals(2, migrated[0].spanX)
        assertEquals(2, migrated[0].spanY)
        assertEquals(0, migrated[1].gridX)
        assertEquals(2, migrated[1].gridY)
        assertEquals(4, migrated[1].spanX)
        assertEquals(2, migrated[1].spanY)
    }

    @Test
    fun legacyMigrationRespectsVisibilityFlags() {
        val legacy = listOf(
            LegacyWidgetConfig("CLOCK", 0, 0, 1, 1),
            LegacyWidgetConfig("NOW_PLAYING", 1, 0, 2, 1)
        )

        val migrated = migrateLegacyLayout(
            legacy = legacy,
            showClock = false,
            showNowPlaying = true
        )

        assertEquals(1, migrated.size)
        assertEquals(WidgetType.NOW_PLAYING, migrated.single().type)
    }

    @Test
    fun batteryWidgetFitsDefaultLayout() {
        val defaults = defaultHomeWidgets()
        assertEquals(WidgetPlacement(2, 0, 2, 1), findWidgetPlacement(defaults, WidgetType.BATTERY))
    }

    @Test
    fun decodeDropsRemovedWidgetTypesButKeepsTheRest() {
        val saved = """
            [
              {"instanceId":"clock-1","type":"CLOCK","gridX":0,"gridY":0,"spanX":2,"spanY":2},
              {"instanceId":"speed-1","type":"SPEEDOMETER","gridX":2,"gridY":0,"spanX":2,"spanY":2},
              {"instanceId":"gate-1","type":"GATE","gridX":4,"gridY":0,"spanX":2,"spanY":2},
              {"instanceId":"future-1","type":"HOLOGRAM","gridX":0,"gridY":2,"spanX":1,"spanY":1}
            ]
        """.trimIndent()

        val decoded = decodeHomeWidgets(saved)

        assertEquals(listOf("clock-1", "gate-1"), decoded.map { it.instanceId })
        assertEquals(listOf(WidgetType.CLOCK, WidgetType.GATE), decoded.map { it.type })
    }
}
