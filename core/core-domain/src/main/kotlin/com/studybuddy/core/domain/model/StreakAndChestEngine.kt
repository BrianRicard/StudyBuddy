package com.studybuddy.core.domain.model

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/**
 * Result of computing the child's active study streak with Streak Freeze protection.
 *
 * @property streakDays Consecutive study days preserved (excluding the frozen rest day itself).
 * @property newlyConsumedFreezeDate ISO date string (`YYYY-MM-DD`) if a fresh freeze token must
 * be consumed and persisted right now; null if no new freeze consumption is needed.
 * @property protectedByFreeze True when yesterday's missed day is currently bridged by a freeze.
 */
data class StreakOutcome(
    val streakDays: Int,
    val newlyConsumedFreezeDate: String? = null,
    val protectedByFreeze: Boolean = false,
)

/**
 * Status of the Weekly Treasure Chest (study on 3 distinct days in the current Monday–Sunday week
 * to unlock a +50 ⭐ chest).
 */
data class WeeklyChestStatus(
    val weekKey: String,
    val activeDaysThisWeek: Int,
    val requiredDays: Int = StreakAndChestEngine.WEEKLY_CHEST_REQUIRED_DAYS,
    val isClaimed: Boolean = false,
) {
    val isReadyToClaim: Boolean
        get() = activeDaysThisWeek >= requiredDays && !isClaimed

    val clampedDays: Int
        get() = activeDaysThisWeek.coerceIn(0, requiredDays)
}

/**
 * Pure-Kotlin logic for Streak Freeze protection and the Weekly Treasure Chest.
 */
object StreakAndChestEngine {

    const val WEEKLY_CHEST_REQUIRED_DAYS = 3
    const val WEEKLY_CHEST_REWARD_STARS = 50
    const val STREAK_FREEZE_COST = 75
    const val MAX_STREAK_FREEZES = 3
    const val STARTER_STREAK_FREEZES = 1

    /**
     * Computes consecutive study days ending at [today], automatically bridging a single missed
     * yesterday using an already-recorded freeze date or an available freeze token.
     */
    fun calculateStreakWithFreeze(
        eventDates: Set<LocalDate>,
        today: LocalDate,
        freezeCount: Int,
        lastFreezeUsedDate: String?,
    ): StreakOutcome {
        if (eventDates.isEmpty()) return StreakOutcome(streakDays = 0)

        val yesterday = today.minus(DatePeriod(days = 1))
        val twoDaysAgo = today.minus(DatePeriod(days = 2))
        val yesterdayIso = yesterday.toString()

        // Case A: Child studied today.
        if (today in eventDates) {
            if (yesterday in eventDates) {
                return StreakOutcome(streakDays = countBackward(eventDates, today))
            }
            // Missed yesterday, but studied 2 days ago — bridge yesterday if freeze applies.
            if (twoDaysAgo in eventDates) {
                val alreadyFrozen = lastFreezeUsedDate == yesterdayIso
                if (alreadyFrozen) {
                    return StreakOutcome(
                        streakDays = 1 + countBackward(eventDates, twoDaysAgo),
                        protectedByFreeze = true,
                    )
                }
                if (freezeCount > 0) {
                    return StreakOutcome(
                        streakDays = 1 + countBackward(eventDates, twoDaysAgo),
                        newlyConsumedFreezeDate = yesterdayIso,
                        protectedByFreeze = true,
                    )
                }
            }
            return StreakOutcome(streakDays = 1)
        }

        // Case B: Child hasn't studied yet today, but studied yesterday — streak is live.
        if (yesterday in eventDates) {
            return StreakOutcome(streakDays = countBackward(eventDates, yesterday))
        }

        // Case C: Child missed yesterday AND hasn't studied yet today, but studied 2 days ago.
        if (twoDaysAgo in eventDates) {
            val alreadyFrozen = lastFreezeUsedDate == yesterdayIso
            if (alreadyFrozen) {
                return StreakOutcome(
                    streakDays = countBackward(eventDates, twoDaysAgo),
                    protectedByFreeze = true,
                )
            }
            if (freezeCount > 0) {
                return StreakOutcome(
                    streakDays = countBackward(eventDates, twoDaysAgo),
                    newlyConsumedFreezeDate = yesterdayIso,
                    protectedByFreeze = true,
                )
            }
        }

        return StreakOutcome(streakDays = 0)
    }

    /** Stable week key based on the Monday of [date]'s Monday–Sunday week. */
    fun weekKey(date: LocalDate): String {
        val monday = date.minus(DatePeriod(days = date.dayOfWeek.isoDayNumber - 1))
        return monday.toString()
    }

    /** Computes how many distinct days in [today]'s Monday–Sunday week have study activity. */
    fun calculateWeeklyChest(
        eventDates: Set<LocalDate>,
        today: LocalDate,
        claimedWeekKey: String?,
    ): WeeklyChestStatus {
        val monday = today.minus(DatePeriod(days = today.dayOfWeek.isoDayNumber - 1))
        val sunday = monday.plus(DatePeriod(days = 6))
        val key = monday.toString()
        val activeDays = eventDates.count { it in monday..sunday }
        return WeeklyChestStatus(
            weekKey = key,
            activeDaysThisWeek = activeDays,
            requiredDays = WEEKLY_CHEST_REQUIRED_DAYS,
            isClaimed = claimedWeekKey == key,
        )
    }

    private fun countBackward(
        eventDates: Set<LocalDate>,
        start: LocalDate,
    ): Int {
        var count = 0
        var cursor = start
        while (cursor in eventDates) {
            count++
            cursor = cursor.minus(DatePeriod(days = 1))
        }
        return count
    }
}
