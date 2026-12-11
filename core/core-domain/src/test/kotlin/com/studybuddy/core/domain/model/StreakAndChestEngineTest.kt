package com.studybuddy.core.domain.model

import kotlinx.datetime.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class StreakAndChestEngineTest {

    private val wednesday = LocalDate(2026, 4, 8) // ISO Wednesday

    @Test
    fun `empty events produce zero streak and zero weekly days`() {
        val outcome = StreakAndChestEngine.calculateStreakWithFreeze(
            eventDates = emptySet(),
            today = wednesday,
            freezeCount = 1,
            lastFreezeUsedDate = null,
        )
        assertEquals(0, outcome.streakDays)
        assertNull(outcome.newlyConsumedFreezeDate)
        assertFalse(outcome.protectedByFreeze)

        val chest = StreakAndChestEngine.calculateWeeklyChest(
            eventDates = emptySet(),
            today = wednesday,
            claimedWeekKey = null,
        )
        assertEquals(0, chest.activeDaysThisWeek)
        assertFalse(chest.isReadyToClaim)
    }

    @Test
    fun `consecutive days without gaps count normally without using a freeze`() {
        val dates = setOf(
            LocalDate(2026, 4, 6),
            LocalDate(2026, 4, 7),
            LocalDate(2026, 4, 8),
        )
        val outcome = StreakAndChestEngine.calculateStreakWithFreeze(
            eventDates = dates,
            today = wednesday,
            freezeCount = 2,
            lastFreezeUsedDate = null,
        )
        assertEquals(3, outcome.streakDays)
        assertNull(outcome.newlyConsumedFreezeDate)
        assertFalse(outcome.protectedByFreeze)
    }

    @Test
    fun `missing yesterday with a freeze available bridges streak and marks date to consume`() {
        val dates = setOf(
            LocalDate(2026, 4, 5),
            LocalDate(2026, 4, 6),
            // April 7 missed!
        )
        val outcome = StreakAndChestEngine.calculateStreakWithFreeze(
            eventDates = dates,
            today = wednesday,
            freezeCount = 1,
            lastFreezeUsedDate = null,
        )
        assertEquals(2, outcome.streakDays)
        assertEquals("2026-04-07", outcome.newlyConsumedFreezeDate)
        assertTrue(outcome.protectedByFreeze)
    }

    @Test
    fun `returning today after a frozen yesterday keeps the combined streak without double consuming`() {
        val dates = setOf(
            LocalDate(2026, 4, 5),
            LocalDate(2026, 4, 6),
            // April 7 already frozen
            LocalDate(2026, 4, 8),
        )
        val outcome = StreakAndChestEngine.calculateStreakWithFreeze(
            eventDates = dates,
            today = wednesday,
            freezeCount = 0,
            lastFreezeUsedDate = "2026-04-07",
        )
        assertEquals(3, outcome.streakDays)
        assertNull(outcome.newlyConsumedFreezeDate)
        assertTrue(outcome.protectedByFreeze)
    }

    @Test
    fun `missing yesterday without any freeze breaks the streak`() {
        val dates = setOf(LocalDate(2026, 4, 5), LocalDate(2026, 4, 6))
        val outcome = StreakAndChestEngine.calculateStreakWithFreeze(
            eventDates = dates,
            today = wednesday,
            freezeCount = 0,
            lastFreezeUsedDate = null,
        )
        assertEquals(0, outcome.streakDays)
        assertNull(outcome.newlyConsumedFreezeDate)
        assertFalse(outcome.protectedByFreeze)
    }

    @Test
    fun `weekly chest unlocks at 3 distinct study days in the current Monday-Sunday week`() {
        // Sunday April 5 is the PREVIOUS week and must not count toward April 6..12.
        val dates = setOf(
            LocalDate(2026, 4, 5),
            LocalDate(2026, 4, 6),
            LocalDate(2026, 4, 7),
        )
        val twoDays = StreakAndChestEngine.calculateWeeklyChest(
            eventDates = dates,
            today = wednesday,
            claimedWeekKey = null,
        )
        assertEquals("2026-04-06", twoDays.weekKey)
        assertEquals(2, twoDays.activeDaysThisWeek)
        assertFalse(twoDays.isReadyToClaim)

        val threeDays = StreakAndChestEngine.calculateWeeklyChest(
            eventDates = dates + wednesday,
            today = wednesday,
            claimedWeekKey = null,
        )
        assertEquals(3, threeDays.activeDaysThisWeek)
        assertTrue(threeDays.isReadyToClaim)

        val claimed = StreakAndChestEngine.calculateWeeklyChest(
            eventDates = dates + wednesday,
            today = wednesday,
            claimedWeekKey = "2026-04-06",
        )
        assertTrue(claimed.isClaimed)
        assertFalse(claimed.isReadyToClaim)
    }

    @Test
    fun `parent goal codec round-trips goals and handles malformed input safely`() {
        val goals = listOf(
            ParentGoal(id = "g1", title = "Pick Friday movie", targetStars = 300, emoji = "🎬", isRedeemed = false),
            ParentGoal(id = "g2", title = "Ice cream outing", targetStars = 150, emoji = "🍦", isRedeemed = true),
        )
        val encoded = ParentGoalCodec.encode(goals)
        val decoded = ParentGoalCodec.decode(encoded)
        assertEquals(goals, decoded)

        assertTrue(ParentGoalCodec.decode("not valid json").isEmpty())
        assertTrue(ParentGoalCodec.decode("[]").isEmpty())

        assertEquals(0.5f, goals[0].progressFor(150L), 0.001f)
        assertFalse(goals[0].isReachableWith(299L))
        assertTrue(goals[0].isReachableWith(300L))
        assertFalse(goals[1].isReachableWith(500L))
    }
}
