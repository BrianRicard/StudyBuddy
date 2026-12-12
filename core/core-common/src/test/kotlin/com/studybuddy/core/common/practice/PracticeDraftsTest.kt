package com.studybuddy.core.common.practice

import android.content.SharedPreferences
import io.mockk.every
import io.mockk.mockk
import kotlin.time.Duration.Companion.days
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PracticeDraftsTest {
    private var instant = Instant.parse("2026-12-01T18:00:00Z")
    private val clock = object : Clock {
        override fun now() = instant
    }

    @Test
    fun `eligibility can change without modifying the exercise payload`() {
        val store = PracticeDrafts(clock)
        val key = PracticeKey("child", 4, store.today(), "dictee", "LIST", "unit-14")
        store.save(key, false, "word 2")
        assertNull(store.latest("child", 4, "dictee", "unit-14"))
        store.save(key, true, "word 2")
        assertEquals(key, store.latest("child", 4, "dictee", "unit-14"))
        store.save(key, false, "word 2")
        assertNull(store.latest("child", 4, "dictee", "unit-14"))
        assertEquals("word 2", store.load(key))
    }

    @Test
    fun `recreating the store recovers only exact exercises and expires yesterday's data`() {
        val disk = mutableMapOf<String, String>()
        val prefs = mockk<SharedPreferences>()
        val editor = mockk<SharedPreferences.Editor>(relaxed = true)
        every { prefs.edit() } returns editor
        every { prefs.all } answers { disk.toMap() }
        every { editor.putString(any(), any()) } answers {
            disk[firstArg()] = secondArg()
            editor
        }
        every { editor.clear() } answers {
            disk.clear()
            editor
        }
        every { editor.remove(any()) } answers {
            disk.remove(firstArg<String>())
            editor
        }
        val first = PracticeDrafts(clock, prefs)
        val key = PracticeKey("child", 4, first.today(), "tables", "TABLE", "8", "MULTIPLICATION")
        first.save(key, true, "card 4")
        first.save(key.copy(style = "DIVISION"), false, "card 6")

        val restored = PracticeDrafts(clock, prefs)
        assertEquals("card 4", restored.load(key))
        assertEquals("card 6", restored.load(key.copy(style = "DIVISION")))
        assertEquals(key, restored.latest("child", 4, "tables", "8"))
        assertNull(restored.latest("child", 4, "tables", "7"))
        assertNull(restored.latest("child", 5, "tables", null))
        assertNull(restored.latest("other", 4, "tables", "8"))
        assertNull(restored.latest("child", 4, "dictee", null))

        instant += 1.days
        assertNull(restored.load(key))
        assertTrue(disk.isEmpty())

        val newKey = key.copy(day = restored.today())
        restored.save(newKey, true, "another draft")
        restored.clearAll()
        assertNull(restored.load(newKey))
        assertNull(PracticeDrafts(clock, prefs).load(newKey))
        assertTrue(disk.isEmpty())
    }
}
