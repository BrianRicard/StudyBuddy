package com.studybuddy.core.domain.model.grammar

import kotlin.random.Random
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class FrenchGrammarEngineTest {

    @Test
    fun `curriculum bank has 90 unique valid questions across all three categories`() {
        val all = FrenchGrammarEngine.allQuestions
        assertEquals(90, all.size)
        assertEquals(all.size, all.map { it.id }.toSet().size)

        GrammarCategory.entries.forEach { cat ->
            assertTrue(FrenchGrammarEngine.questionsFor(cat).size >= 24)
        }

        all.forEach { q ->
            assertTrue(q.sentenceWithBlank.contains("___"), "Missing blank in ${q.id}")
            assertTrue(q.correctAnswer in q.options, "Answer not in options for ${q.id}")
            assertTrue(q.trickHintFr.isNotBlank(), "Empty FR trick in ${q.id}")
            assertTrue(q.trickHintEn.isNotBlank(), "Empty EN trick in ${q.id}")
            assertTrue(q.trickHintDe.isNotBlank(), "Empty DE trick in ${q.id}")
            assertTrue(!q.fullSentence.contains("___"), "Blank still present in fullSentence for ${q.id}")
        }
    }

    @Test
    fun `Leitner answer recording advances box on correct and resets to box 0 on miss`() {
        val today = 20_000L
        val first = FrenchGrammarEngine.recordAnswer(null, "hom_a_1", isCorrect = true, todayEpochDay = today)
        assertEquals(1, first.box)
        assertEquals(today + 1, first.nextReviewEpochDay)
        assertEquals(1, first.correctStreak)

        val second = FrenchGrammarEngine.recordAnswer(first, "hom_a_1", isCorrect = true, todayEpochDay = today + 1)
        assertEquals(2, second.box)
        assertEquals(today + 4, second.nextReviewEpochDay)
        assertEquals(2, second.correctStreak)

        val missed = FrenchGrammarEngine.recordAnswer(second, "hom_a_1", isCorrect = false, todayEpochDay = today + 4)
        assertEquals(0, missed.box)
        assertEquals(today + 4, missed.nextReviewEpochDay)
        assertEquals(0, missed.correctStreak)
    }

    @Test
    fun `selectSession prioritizes due cards ahead of unseen and future scheduled cards`() {
        val today = 20_000L
        val progress = mapOf(
            "hom_a_1" to GrammarCardProgress("hom_a_1", box = 0, nextReviewEpochDay = today, correctStreak = 0),
            "hom_a_2" to GrammarCardProgress("hom_a_2", box = 3, nextReviewEpochDay = today + 7, correctStreak = 3),
        )
        val session = FrenchGrammarEngine.selectSession(
            category = GrammarCategory.HOMOPHONES,
            progressMap = progress,
            todayEpochDay = today,
            count = 5,
        )
        assertEquals(5, session.size)
        assertEquals("hom_a_1", session.first().id)
        assertEquals(1, FrenchGrammarEngine.countDueCards(progress, today))
        assertEquals(1, FrenchGrammarEngine.countMastered(progress, GrammarCategory.HOMOPHONES))
    }

    @Test
    fun `GrammarMasteryCodec round-trips progress map cleanly`() {
        val entries = listOf(
            GrammarCardProgress("hom_a_1", box = 2, nextReviewEpochDay = 20_123L, correctStreak = 2),
            GrammarCardProgress("plu_4", box = 4, nextReviewEpochDay = 20_140L, correctStreak = 5),
        )
        val encoded = GrammarMasteryCodec.encode(entries)
        val decoded = GrammarMasteryCodec.decode(encoded)
        assertEquals(2, decoded.size)
        assertEquals(entries[0], decoded["hom_a_1"])
        assertEquals(entries[1], decoded["plu_4"])
        assertEquals(emptyMap<String, GrammarCardProgress>(), GrammarMasteryCodec.decode("malformed"))
    }

    @Test
    fun `session options use all three answer positions without modifying the bank`() {
        val category = GrammarCategory.PLURALS_AGREEMENT
        val bank = FrenchGrammarEngine.questionsFor(category)
        val original = bank.associate { it.id to it.options.toList() }
        val session = FrenchGrammarEngine.selectSession(category, emptyMap(), 42L, bank.size, Random(42))

        assertEquals(setOf(0, 1, 2), session.map { it.options.indexOf(it.correctAnswer) }.toSet())
        session.forEach { question ->
            assertEquals(original.getValue(question.id).sorted(), question.options.sorted())
        }
        assertEquals(original, FrenchGrammarEngine.questionsFor(category).associate { it.id to it.options })
    }

    @Test
    fun `ces and ses have pointing or ownership clues and localized tips`() {
        val cards = FrenchGrammarEngine.allQuestions.filter { it.id.startsWith("hom_ces_") }
        assertEquals(6, cards.size)
        cards.forEach { card ->
            val hints = if (card.correctAnswer.equals("ces", ignoreCase = true)) {
                listOf("-ci", "-là")
            } else {
                listOf("propres", "les yeux du hibou")
            }
            assertTrue(hints.any { it in card.sentenceWithBlank }, card.id)
            assertEquals(card.trickHintFr, card.trickForLocale("fr_CA"))
        }
    }
}
