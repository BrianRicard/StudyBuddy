package com.studybuddy.core.domain.model

import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlinx.datetime.Instant

/**
 * Leitner spaced-repetition mastery stage for a spelling word in the Word Garden.
 */
enum class WordGardenStage(
    val reviewInterval: Duration,
    val urgencyRank: Int,
) {
    /** Recently missed or low accuracy — needs watering right away. */
    SEED(reviewInterval = 0.hours, urgencyRank = 0),

    /** Early progress — review again after 1 day. */
    SPROUT(reviewInterval = 1.days, urgencyRank = 1),

    /** Getting strong — review again after 3 days. */
    GROWING(reviewInterval = 3.days, urgencyRank = 2),

    /** Mastered — gentle long-term refresher every 7 days. */
    BLOOMING(reviewInterval = 7.days, urgencyRank = 3),
}

/**
 * A single word tracked inside the Dictée Word Garden with its computed Leitner status.
 */
data class WordGardenEntry(
    val word: DicteeWord,
    val listTitle: String,
    val language: String,
    val stage: WordGardenStage,
    val isDue: Boolean,
)

/**
 * Snapshot of a child's Dictée Word Garden across all their spelling lists.
 */
data class WordGardenSummary(
    val entries: List<WordGardenEntry> = emptyList(),
) {
    val trackedCount: Int get() = entries.size
    val bloomingCount: Int get() = entries.count { it.stage == WordGardenStage.BLOOMING }
    val dueEntries: List<WordGardenEntry> get() = entries.filter { it.isDue }
    val dueCount: Int get() = dueEntries.size
}

/**
 * Pure-Kotlin Leitner scheduler computing spaced-repetition stages and due priority
 * directly from persisted [DicteeWord] history.
 */
object DicteeWordGardenScheduler {

    const val MAX_SESSION_WORDS = 12
    private const val SEED_ACCURACY_THRESHOLD = 0.60f

    // One success sprouts, two grow, then a consistently correct word can bloom.
    const val MASTERY_MIN_ATTEMPTS = 3
    const val MASTERY_PERCENT = 80

    fun qualifiesForMastery(
        attempts: Int,
        correct: Int,
    ) = attempts >= MASTERY_MIN_ATTEMPTS && correct in 0..attempts &&
        correct.toLong() * 100 >= attempts.toLong() * MASTERY_PERCENT

    fun recordAttempt(
        word: DicteeWord,
        correct: Boolean,
        now: Instant,
    ): DicteeWord {
        val attempts = word.attempts + 1
        val successes = word.correctCount + if (correct) 1 else 0
        return word.copy(
            attempts = attempts,
            correctCount = successes,
            mastered = correct && qualifiesForMastery(attempts, successes),
            lastAttemptAt = now,
        )
    }

    fun classifyStage(word: DicteeWord): WordGardenStage {
        if (word.mastered && qualifiesForMastery(word.attempts, word.correctCount)) return WordGardenStage.BLOOMING
        val accuracy = if (word.attempts > 0) word.correctCount.toFloat() / word.attempts else 0f
        return when {
            word.correctCount == 0 || accuracy < SEED_ACCURACY_THRESHOLD -> WordGardenStage.SEED
            word.correctCount == 1 -> WordGardenStage.SPROUT
            else -> WordGardenStage.GROWING
        }
    }

    fun isWordDue(
        word: DicteeWord,
        stage: WordGardenStage,
        now: Instant,
    ): Boolean {
        if (stage == WordGardenStage.SEED) return true
        val last = word.lastAttemptAt ?: return true
        return (now - last) >= stage.reviewInterval
    }

    fun buildSummary(
        lists: List<DicteeList>,
        words: List<DicteeWord>,
        now: Instant,
    ): WordGardenSummary {
        val listById = lists.associateBy { it.id }
        val entries = words
            .filter { it.attempts > 0 }
            .mapNotNull { word ->
                val parentList = listById[word.listId] ?: return@mapNotNull null
                val stage = classifyStage(word)
                val due = isWordDue(word, stage, now)
                WordGardenEntry(
                    word = word,
                    listTitle = parentList.title,
                    language = parentList.language,
                    stage = stage,
                    isDue = due,
                )
            }
            .sortedWith(
                compareByDescending<WordGardenEntry> { it.isDue }
                    .thenBy { it.stage.urgencyRank }
                    .thenBy { it.word.lastAttemptAt?.toEpochMilliseconds() ?: 0L },
            )
        return WordGardenSummary(entries = entries)
    }
}
