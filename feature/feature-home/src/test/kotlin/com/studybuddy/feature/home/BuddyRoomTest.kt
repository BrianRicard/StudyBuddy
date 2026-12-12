package com.studybuddy.feature.home

import androidx.compose.ui.geometry.Offset
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class BuddyRoomTest {
    @Test
    fun `second tap skips only the current walk`() {
        val first = Walk.toFurniture(Furniture.BED, null)
        assertFalse(first.skip)
        assertTrue(Walk.toFurniture(Furniture.BED, first).skip)
        val changed = Walk.toFurniture(Furniture.DESK, first)
        assertFalse(changed.skip)
        assertEquals(Furniture.DESK, changed.furniture)
        assertEquals(Furniture.DESK.destination, changed.destination)
    }

    @Test
    fun `uncovered furniture and floor use the same coordinates as their signs`() {
        for (item in Furniture.entries) {
            val first = Walk.fromBackground(item.bounds.center, null)
            assertEquals(item, first.furniture)
            assertTrue(Walk.fromBackground(item.bounds.center, first).skip)
        }
        assertNull(Walk.fromBackground(Offset(0.18f, 0.94f), null).furniture)
    }

    @Test
    fun `floor taps move the avatar safely without opening an activity`() {
        val left = Walk.acrossFloor(Offset.Zero)
        val right = Walk.acrossFloor(Offset(1f, 1f))
        assertEquals(Offset(0.2f, 0.71f), left.destination)
        assertEquals(Offset(0.8f, 0.94f), right.destination)
        val tap = Offset(0.55f, 0.78f)
        assertEquals(tap, Walk.acrossFloor(tap).destination)
        assertNull(left.furniture)
        assertNull(right.furniture)
    }
}
