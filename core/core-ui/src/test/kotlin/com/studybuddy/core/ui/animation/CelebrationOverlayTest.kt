package com.studybuddy.core.ui.animation

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CelebrationOverlayTest {
    @Test
    fun `particles fade before flight ends and never exceed valid opacity`() {
        assertEquals(0f, celebrationAlpha(0f))
        assertEquals(1f, celebrationAlpha(0.5f))
        assertTrue(celebrationAlpha(0.80f) > celebrationAlpha(0.95f))
        assertEquals(0f, celebrationAlpha(1f))
        assertTrue((0..100).all { celebrationAlpha(it / 100f) in 0f..1f })
    }
}
