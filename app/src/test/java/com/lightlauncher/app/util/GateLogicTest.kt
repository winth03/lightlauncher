package com.lightlauncher.app.util

import com.lightlauncher.app.data.GRID_COLS
import com.lightlauncher.app.data.GRID_ROWS
import com.lightlauncher.app.data.HomeWidget
import com.lightlauncher.app.data.WidgetType
import com.lightlauncher.app.data.findWidgetPlacement
import com.lightlauncher.app.data.widgetSizeCandidates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GateLogicTest {

    @Test
    fun gateSizeCandidatesNeverOfferOneByOne() {
        val candidates = widgetSizeCandidates(WidgetType.GATE)
        assertEquals(listOf(3 to 2, 2 to 2, 2 to 1), candidates)
        assertTrue(candidates.none { it == (1 to 1) })
    }

    @Test
    fun gateFallsBackToTwoByTwoWhenThreeByTwoDoesNotFit() {
        val widgets = listOf(
            HomeWidget("blocker", WidgetType.CLOCK, gridX = 0, gridY = 0, spanX = 4, spanY = 4)
        )

        val placement = findWidgetPlacement(widgets, WidgetType.GATE)

        assertEquals(4, placement!!.gridX)
        assertEquals(0, placement.gridY)
        assertEquals(2, placement.spanX)
        assertEquals(2, placement.spanY)
    }

    @Test
    fun gateFallsBackToTwoByOneOnLastRow() {
        val widgets = buildList {
            // Rows 0-1 fully occupied.
            add(HomeWidget("a", WidgetType.CLOCK, 0, 0, 2, 2))
            add(HomeWidget("b", WidgetType.CLOCK, 2, 0, 2, 2))
            add(HomeWidget("c", WidgetType.CLOCK, 4, 0, 2, 2))
            // Row 2 fully occupied.
            for (col in 0 until GRID_COLS) {
                add(HomeWidget("r2-$col", WidgetType.CLOCK, col, 2, 1, 1))
            }
            // Row 3: only columns 4-5 free.
            add(HomeWidget("r3-a", WidgetType.CLOCK, 0, 3, 2, 1))
            add(HomeWidget("r3-b", WidgetType.CLOCK, 2, 3, 2, 1))
        }

        val placement = findWidgetPlacement(widgets, WidgetType.GATE)

        assertEquals(4, placement!!.gridX)
        assertEquals(3, placement.gridY)
        assertEquals(2, placement.spanX)
        assertEquals(1, placement.spanY)
    }

    @Test
    fun gatePlacementIsNullWhenGridIsFull() {
        val widgets = buildList {
            for (row in 0 until GRID_ROWS) {
                for (col in 0 until GRID_COLS) {
                    add(HomeWidget("w-$col-$row", WidgetType.CLOCK, col, row, 1, 1))
                }
            }
        }

        assertNull(findWidgetPlacement(widgets, WidgetType.GATE))
    }

    @Test
    fun pickGateDpRequiresOpenStopCloseAndPrefersControl() {
        val functions = listOf(
            "switch_1" to "[\"true\",\"false\"]",
            "percent_control" to "[\"open\",\"close\"]",
            "control" to "[\"open\",\"stop\",\"close\"]",
            "alternative" to "[\"open\",\"stop\",\"close\"]"
        )

        assertEquals("control", pickGateDp(functions))
        assertEquals("alternative", pickGateDp(functions.drop(3)))
        assertNull(pickGateDp(functions.take(2)))
    }

    @Test
    fun gateSwitchCodesOnlyKeepsNumberedSwitches() {
        val codes = listOf("switch_1", "switch_2", "switch_3", "switch", "countdown_1", "switch_10")

        assertEquals(listOf("switch_1", "switch_2", "switch_3", "switch_10"), gateSwitchCodes(codes))
    }
}
