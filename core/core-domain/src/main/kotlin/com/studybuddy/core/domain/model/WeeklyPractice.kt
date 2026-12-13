package com.studybuddy.core.domain.model

import com.studybuddy.core.common.extensions.normalizedSpelling
import com.studybuddy.core.domain.model.mathfacts.MathFactsRoster

data class WeeklySubject(
    val mode: LearningMode,
    val correct: Int,
    val attempted: Int,
    val picks: List<PracticePick>,
)

data class PracticePick(val prompt: String, val sessions: Int, val mathAnswer: Int?)

// Only generate an answer for prompts from the tables roster, including inverse facts.
private val answers = buildMap {
    for (fact in MathFactsRoster.all) {
        put(fact.prompt, fact.product)
        put(fact.divisionPrompt, fact.multiplicand)
    }
}

/**
 * The ledger stores review prompts, including skipped or later corrected words.
 * Count sessions that flagged a prompt, never retries. Rows arrive oldest first,
 * so stable sorting keeps the most recent prompts first when counts are tied.
 */
fun weeklyPractice(sessions: List<PracticeSession>): List<WeeklySubject> =
    listOf(LearningMode.DICTEE, LearningMode.TABLES).mapNotNull { mode ->
        val attempts = sessions.filter { it.mode == mode && it.attempted > 0 }
        if (attempts.isEmpty()) return@mapNotNull null
        val picks = attempts.asReversed()
            .flatMap { session ->
                session.review.map { it.trim() }
                    .filter { if (mode == LearningMode.DICTEE) it.any(Char::isLetter) else it in answers }
                    .distinctBy { it.normalizedSpelling() }
            }
            .groupBy { it.normalizedSpelling() }
            .values.sortedByDescending { it.size }
            .take(2)
            .map { group ->
                val prompt = group.first()
                PracticePick(prompt, group.size, if (mode == LearningMode.TABLES) answers[prompt] else null)
            }
        WeeklySubject(mode, attempts.sumOf { it.correct }, attempts.sumOf { it.attempted }, picks)
    }

/** Offer only review that belongs to unfinished homework. A named assignment
 * never pulls in another list or table. All answers remain on the native side. */
fun DailyHomework.warmUp(sessions: List<PracticeSession>): List<PracticePick> {
    val relevant = sessions.filter { session ->
        val task = when (session.mode) {
            LearningMode.DICTEE -> dictee
            LearningMode.TABLES -> tables
            else -> return@filter false
        }
        task.done < task.target && (task.assignment == null || task.assignment == session.assignment)
    }
    val groups = weeklyPractice(relevant).map { it.picks }
    // Alternate spelling and maths when both have material.
    return (0 until (groups.maxOfOrNull { it.size } ?: 0)).flatMap { i ->
        groups.mapNotNull { it.getOrNull(i) }
    }
}
