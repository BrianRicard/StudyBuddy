package com.studybuddy.core.ui.components

import androidx.compose.runtime.mutableStateOf
import com.studybuddy.core.ui.R
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class PracticeCompanionTest {

    @Test
    fun `listening and answering stay calm even while on a streak`() {
        assertEquals(CompanionMood.IDLE, practiceCue(0, 7, null, 0, false).mood)
        assertEquals(PracticeCue(CompanionMood.IDLE, R.string.buddy_halfway), practiceCue(4, 7, null, 4, false))
        assertEquals(PracticeCue(CompanionMood.IDLE, R.string.buddy_last), practiceCue(6, 7, null, 6, false))
    }

    @Test
    fun `a wrong answer always gets support including on the final card`() {
        assertEquals(CompanionMood.ENCOURAGING, practiceCue(6, 7, false, 6, true).mood)
        assertEquals(CompanionMood.ENCOURAGING, practiceCue(0, 1, false, 0, false).mood)
    }

    @Test
    fun `cheers distinguish persistence streaks and the final answer`() {
        assertEquals(CompanionMood.CHEERING, practiceCue(0, 7, true, 1, false).mood)
        assertEquals(CompanionMood.STREAK_FIRE, practiceCue(2, 7, true, 3, false).mood)
        assertEquals(
            PracticeCue(CompanionMood.CHEERING, R.string.buddy_persistence),
            practiceCue(3, 7, true, 3, true),
        )
        assertEquals(CompanionMood.VICTORY, practiceCue(6, 7, true, 7, false).mood)
    }

    @Test
    fun `recorded lines match scored bubbles while questions remain silent`() {
        assertNull(practiceCue(0, 7, null, 0, false).voiceClip)
        assertEquals("buddy_try_again", practiceCue(0, 7, false, 0, false).voiceClip)
        assertEquals("buddy_high_five", practiceCue(0, 7, true, 1, false).voiceClip)
        assertEquals("companion_cheering", practiceCue(1, 7, true, 2, false).voiceClip)
        assertEquals("buddy_persistence", practiceCue(2, 7, true, 3, true).voiceClip)
        assertEquals("companion_streak_fire", practiceCue(2, 7, true, 3, false).voiceClip)
        assertEquals("buddy_finish", practiceCue(6, 7, true, 7, false).voiceClip)
    }

    @Test
    fun `practice captions follow the equipped species only for its recorded reactions`() {
        val companion = ClubhouseCompanion("A", 7, mutableStateOf(null))
        val retry = practiceCue(0, 7, false, 0, false).voiceClip
        val cheer = practiceCue(0, 7, true, 1, false).voiceClip
        assertNull(companion.caption(retry))
        val captions = listOf(
            Triple("bunny", R.string.buddy_try_again_bunny, R.string.buddy_high_five_bunny),
            Triple("fox", R.string.buddy_try_again_fox, R.string.buddy_high_five_fox),
            Triple("panda", R.string.buddy_try_again_panda, R.string.buddy_high_five_panda),
            Triple("cat", R.string.buddy_try_again_cat, R.string.buddy_high_five_cat),
            Triple("dog", R.string.buddy_try_again_dog, R.string.buddy_high_five_dog),
            Triple("owl", R.string.buddy_try_again_owl, R.string.buddy_high_five_owl),
            Triple("axolotl", R.string.buddy_try_again_axolotl, R.string.buddy_high_five_axolotl),
            Triple("hero_gecko", R.string.buddy_try_again_hero_gecko, R.string.buddy_high_five_hero_gecko),
            Triple("thunder_ram", R.string.buddy_try_again_thunder_ram, R.string.buddy_high_five_thunder_ram),
            Triple("royal_unicorn", R.string.buddy_try_again_royal_unicorn, R.string.buddy_high_five_royal_unicorn),
            Triple("moon_wolf", R.string.buddy_try_again_moon_wolf, R.string.buddy_high_five_moon_wolf),
            Triple("crystal_dragon", R.string.buddy_try_again_crystal_dragon, R.string.buddy_high_five_crystal_dragon),
        )
        for ((species, retryText, cheerText) in captions) {
            companion.equip("A", 7, species)
            assertEquals(retryText, companion.caption(retry))
            assertEquals(cheerText, companion.caption(cheer))
            assertNull(companion.caption(null))
            assertNull(companion.caption("buddy_finish"))
        }
    }

    @Test
    fun `only the active profile may select a known species`() {
        val selection = mutableStateOf<String?>(null)
        val companion = ClubhouseCompanion("A", 7, selection)
        assertNull(companion.portrait)
        companion.equip("A", 7, "fox")
        companion.equip("A", 7, null)
        companion.equip("A", 7, "fake_animal")
        companion.equip("B", 7, "owl")
        companion.equip("A", 8, "bunny")
        assertEquals("fox", selection.value)
        assertEquals(R.drawable.clubhouse_fox, companion.portrait)
        companion.equip("A", 7, "crystal_dragon")
        assertEquals("crystal_dragon", selection.value)
        assertEquals(R.drawable.clubhouse_crystal_dragon, companion.portrait)
    }
}
