package com.studybuddy.core.domain.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class AchievementEvaluatorTest {

    @Test
    fun `empty stats return 16 locked stickers`() {
        val stickers = AchievementEvaluator.evaluate(AchievementStats())
        assertEquals(AchievementEvaluator.TOTAL_STICKERS, stickers.size)
        assertTrue(stickers.none { it.isUnlocked })
        assertTrue(stickers.all { it.progressCurrent == 0 })
    }

    @Test
    fun `earning milestones unlocks exact matching stickers and clamps progress`() {
        val stats = AchievementStats(
            totalStars = 300,
            dayStreak = 7,
            totalSessions = 12,
            tablesMastered = 4,
            dicteeSetsPracticed = 3,
            wordGardenMastered = 10,
            verbStagesCompleted = 2,
            atelierVerbsMastered = 15,
            grammarMastered = 10,
            readingsCompleted = 3,
        )
        val byId = AchievementEvaluator.evaluate(stats).associateBy { it.badge.id }

        assertTrue(byId.getValue("first_star").isUnlocked)
        assertTrue(byId.getValue("stars_250").isUnlocked)
        assertFalse(byId.getValue("stars_1000").isUnlocked)
        assertEquals(300, byId.getValue("stars_1000").progressCurrent)

        assertTrue(byId.getValue("streak_3").isUnlocked)
        assertTrue(byId.getValue("streak_7").isUnlocked)
        assertFalse(byId.getValue("streak_14").isUnlocked)

        assertTrue(byId.getValue("sessions_10").isUnlocked)
        assertFalse(byId.getValue("sessions_50").isUnlocked)

        assertTrue(byId.getValue("tables_3").isUnlocked)
        assertFalse(byId.getValue("tables_8").isUnlocked)

        assertTrue(byId.getValue("dictee_3").isUnlocked)
        assertTrue(byId.getValue("words_10").isUnlocked)
        assertFalse(byId.getValue("verbs_3").isUnlocked)
        assertTrue(byId.getValue("atelier_10").isUnlocked)
        assertEquals(10, byId.getValue("atelier_10").progressCurrent)
        assertTrue(byId.getValue("grammar_10").isUnlocked)
        assertTrue(byId.getValue("reading_3").isUnlocked)
    }
}
