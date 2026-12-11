package com.studybuddy.core.domain.model.mathlabs

import kotlin.random.Random

/** 12-hour analog clock time (`hour` in 1..12, `minute` in 0..59). */
data class ClockTime(
    val hour: Int,
    val minute: Int,
) {
    init {
        require(hour in 1..12) { "Hour $hour must be in 1..12" }
        require(minute in 0..59) { "Minute $minute must be in 0..59" }
    }

    val formatted: String
        get() = "$hour:${minute.toString().padStart(2, '0')}"

    val totalMinutesOnDial: Int
        get() = (hour % 12) * 60 + minute

    fun plusMinutes(deltaMinutes: Int): ClockTime {
        val normalized = Math.floorMod(totalMinutesOnDial + deltaMinutes, 12 * 60)
        val rawHour = normalized / 60
        val displayHour = if (rawHour == 0) 12 else rawHour
        val displayMinute = normalized % 60
        return ClockTime(displayHour, displayMinute)
    }
}

enum class ClockDifficulty {
    OCLOCK_HALF,
    QUARTER,
    FIVE_MIN,
    EXACT_MIN,
}

enum class ClockQuestionKind {
    READ_CLOCK,
    SET_CLOCK,
}

data class ClockQuestion(
    val kind: ClockQuestionKind,
    val target: ClockTime,
    val initialHandTime: ClockTime,
    val options: List<ClockTime>,
    val difficulty: ClockDifficulty,
)

/**
 * Pure-Kotlin generator for the Interactive Analog Clock Lab (Grades 2–4).
 * Supports both reading an analog face and setting the hour/minute hands to
 * match a digital time across 4 progressive difficulty levels.
 */
object ClockLabEngine {

    const val SESSION_LENGTH = 8

    fun generateSession(
        difficulty: ClockDifficulty = ClockDifficulty.FIVE_MIN,
        count: Int = SESSION_LENGTH,
        random: Random = Random.Default,
    ): List<ClockQuestion> = List(count) { index ->
        val kind = if (index % 2 == 0) ClockQuestionKind.READ_CLOCK else ClockQuestionKind.SET_CLOCK
        val target = randomTime(difficulty, random)
        val initialHand = if (kind == ClockQuestionKind.SET_CLOCK) {
            var candidate = ClockTime(hour = (1..12).random(random), minute = 0)
            if (candidate == target) {
                candidate = target.plusMinutes(60)
            }
            candidate
        } else {
            target
        }
        val options = if (kind == ClockQuestionKind.READ_CLOCK) {
            buildDistractors(target, difficulty, random)
        } else {
            emptyList()
        }
        ClockQuestion(
            kind = kind,
            target = target,
            initialHandTime = initialHand,
            options = options,
            difficulty = difficulty,
        )
    }

    private fun randomTime(
        difficulty: ClockDifficulty,
        random: Random,
    ): ClockTime {
        val hour = (1..12).random(random)
        val minute = when (difficulty) {
            ClockDifficulty.OCLOCK_HALF -> listOf(0, 30).random(random)
            ClockDifficulty.QUARTER -> listOf(0, 15, 30, 45).random(random)
            ClockDifficulty.FIVE_MIN -> (0..11).random(random) * 5
            ClockDifficulty.EXACT_MIN -> (0..59).random(random)
        }
        return ClockTime(hour, minute)
    }

    private fun buildDistractors(
        target: ClockTime,
        difficulty: ClockDifficulty,
        random: Random,
    ): List<ClockTime> {
        val distractors = linkedSetOf<ClockTime>()
        // Plausible traps: off by 1 hour, off by 5 or 15 or 30 minutes.
        val step = when (difficulty) {
            ClockDifficulty.OCLOCK_HALF -> 30
            ClockDifficulty.QUARTER -> 15
            ClockDifficulty.FIVE_MIN -> 5
            ClockDifficulty.EXACT_MIN -> 5
        }
        val candidates = listOf(
            target.plusMinutes(60),
            target.plusMinutes(-60),
            target.plusMinutes(step),
            target.plusMinutes(-step),
            target.plusMinutes(30),
        ).shuffled(random)
        for (candidate in candidates) {
            if (candidate != target) distractors.add(candidate)
            if (distractors.size == 3) break
        }
        while (distractors.size < 3) {
            val extra = randomTime(difficulty, random)
            if (extra != target) distractors.add(extra)
        }
        return (distractors.take(3) + target).shuffled(random)
    }
}
