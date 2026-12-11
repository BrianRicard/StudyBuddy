package com.studybuddy.core.domain.model.dailymix

import kotlin.random.Random
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DailyMixEngineTest {

    @Test
    fun `buildSession creates 8 interleaved cross-subject cards even with empty due pools`() {
        val cards = DailyMixEngine.buildSession(
            dueMathFacts = emptyList(),
            dueVerbIds = emptyList(),
            dueSpellingWords = emptyList(),
            grammarProgress = emptyMap(),
            locale = "en",
            todayEpochDay = 20_500L,
            random = Random(42),
        )

        assertEquals(DailyMixEngine.DEFAULT_MIX_SIZE, cards.size)
        val subjects = cards.map { it.subject }.toSet()
        assertEquals(DailyMixSubject.entries.toSet(), subjects)
        cards.forEach { card ->
            assertTrue(card.correctAnswer in card.options)
            assertTrue(card.options.size >= 2)
        }
    }

    @Test
    fun `buildSession prioritizes due math facts and due spelling words`() {
        val cards = DailyMixEngine.buildSession(
            dueMathFacts = listOf(7 to 8, 9 to 6),
            dueVerbIds = listOf("etre", "avoir"),
            dueSpellingWords = listOf("éléphant", "montagne"),
            grammarProgress = emptyMap(),
            locale = "fr",
            todayEpochDay = 20_500L,
            random = Random(7),
        )

        val mathPrompts = cards.filter { it.subject == DailyMixSubject.MATH }.map { it.prompt }
        assertTrue(mathPrompts.any { it.contains("7 × 8") })
        assertTrue(mathPrompts.any { it.contains("9 × 6") })

        val spellingAnswers = cards.filter { it.subject == DailyMixSubject.SPELLING }.map { it.correctAnswer }
        assertTrue("éléphant" in spellingAnswers)
        assertTrue("montagne" in spellingAnswers)
    }
}
