package com.studybuddy.core.domain.model

import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlinx.datetime.Instant
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DicteeWordGardenTest {

    private val now = Instant.parse("2026-04-10T12:00:00Z")

    private val listFr = DicteeList(
        id = "list-fr",
        profileId = "default",
        title = "Semaine 1",
        language = "fr",
        createdAt = now - 10.days,
        updatedAt = now - 1.days,
    )

    @Test
    fun `a miss then a successful retry keep both observations and stay due for practice`() {
        val original = DicteeWord("w1", "list-fr", "école")
        val missed = DicteeWordGardenScheduler.recordAttempt(original, false, now - 1.hours)
        val corrected = DicteeWordGardenScheduler.recordAttempt(missed, true, now)
        assertEquals(2, corrected.attempts)
        assertEquals(1, corrected.correctCount)
        assertEquals(now, corrected.lastAttemptAt)
        assertFalse(corrected.mastered)
        assertEquals(WordGardenStage.SEED, DicteeWordGardenScheduler.classifyStage(corrected))
        // The legacy flag could remain true after the miss, even at 1/2.
        assertEquals(WordGardenStage.SEED, DicteeWordGardenScheduler.classifyStage(corrected.copy(mastered = true)))
    }

    @Test
    fun `each new attempt recomputes mastery even if the previous row was mastered`() {
        var word = DicteeWord("w1", "list-fr", "chat")
        for (stage in listOf(WordGardenStage.SPROUT, WordGardenStage.GROWING, WordGardenStage.BLOOMING)) {
            word = DicteeWordGardenScheduler.recordAttempt(word, true, now)
            assertEquals(stage, DicteeWordGardenScheduler.classifyStage(word))
        }
        assertTrue(word.mastered)
        word = DicteeWordGardenScheduler.recordAttempt(word, true, now)
        word = DicteeWordGardenScheduler.recordAttempt(word, false, now)
        assertEquals(4, word.correctCount)
        assertEquals(5, word.attempts)
        assertFalse(word.mastered)
        assertTrue(DicteeWordGardenScheduler.recordAttempt(word, true, now).mastered)
    }

    @Test
    fun `unattempted words are ignored and missed words are immediately due as seeds`() {
        val unattempted = DicteeWord(id = "w0", listId = "list-fr", word = "neuf", attempts = 0)
        val missed = DicteeWord(
            id = "w1",
            listId = "list-fr",
            word = "fenêtre",
            attempts = 2,
            correctCount = 0,
            lastAttemptAt = now - 1.hours,
        )

        val summary = DicteeWordGardenScheduler.buildSummary(
            lists = listOf(listFr),
            words = listOf(unattempted, missed),
            now = now,
        )

        assertEquals(1, summary.trackedCount)
        assertEquals(1, summary.dueCount)
        assertEquals(WordGardenStage.SEED, summary.dueEntries.first().stage)
        assertEquals("fenêtre", summary.dueEntries.first().word.word)
    }

    @Test
    fun `leitner intervals respect 1d sprout 3d growing and 7d blooming cadence`() {
        val sproutRecent = DicteeWord(
            id = "w1",
            listId = "list-fr",
            word = "chat",
            attempts = 1,
            correctCount = 1,
            lastAttemptAt = now - 12.hours,
        )
        val sproutDue = DicteeWord(
            id = "w2",
            listId = "list-fr",
            word = "chien",
            attempts = 1,
            correctCount = 1,
            lastAttemptAt = now - 2.days,
        )
        val growingRecent = DicteeWord(
            id = "w3",
            listId = "list-fr",
            word = "maison",
            attempts = 2,
            correctCount = 2,
            lastAttemptAt = now - 2.days,
        )
        val bloomingDue = DicteeWord(
            id = "w4",
            listId = "list-fr",
            word = "soleil",
            mastered = true,
            attempts = 4,
            correctCount = 4,
            lastAttemptAt = now - 8.days,
        )

        val summary = DicteeWordGardenScheduler.buildSummary(
            lists = listOf(listFr),
            words = listOf(sproutRecent, sproutDue, growingRecent, bloomingDue),
            now = now,
        )

        assertEquals(4, summary.trackedCount)
        assertEquals(1, summary.bloomingCount)
        assertEquals(2, summary.dueCount)
        // Due sprout comes before due blooming refresher
        assertEquals(listOf("chien", "soleil"), summary.dueEntries.map { it.word.word })
        assertFalse(summary.entries.first { it.word.id == "w1" }.isDue)
        assertFalse(summary.entries.first { it.word.id == "w3" }.isDue)
        assertTrue(summary.entries.first { it.word.id == "w4" }.isDue)
    }
}
