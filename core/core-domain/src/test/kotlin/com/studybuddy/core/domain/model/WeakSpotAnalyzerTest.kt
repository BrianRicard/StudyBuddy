package com.studybuddy.core.domain.model

import com.studybuddy.core.domain.model.conjugation.AtelierReview
import com.studybuddy.core.domain.model.conjugation.ConjugationPerson
import com.studybuddy.core.domain.model.conjugation.ConjugationTense
import com.studybuddy.core.domain.model.mathfacts.MathFactReview
import kotlinx.datetime.Instant
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class WeakSpotAnalyzerTest {

    private val now = Instant.fromEpochMilliseconds(1_750_000_000_000)

    @Test
    fun `returns empty list when everything is mastered or unstarted`() {
        val masteredMath = listOf(
            MathFactReview("7-8", "default", 7, 8, box = 5, dueAt = now, lapses = 0, updatedAt = now),
        )
        val masteredVerbs = listOf(
            AtelierReview(
                id = "etre-PRESENT-JE",
                profileId = "default",
                verbId = "etre",
                tense = ConjugationTense.PRESENT,
                person = ConjugationPerson.JE,
                box = 5,
                dueAt = now,
                lapses = 0,
                updatedAt = now,
            ),
        )
        val result = WeakSpotAnalyzer.analyze(
            mathFactReviews = masteredMath,
            wordGarden = WordGardenSummary(),
            atelierReviews = masteredVerbs,
        )
        assertTrue(result.isEmpty())
    }

    @Test
    fun `flags weak multiplication tables, tricky dictee seeds, and struggling french verbs`() {
        val mathReviews = listOf(
            MathFactReview("7-8", "default", 7, 8, box = 1, dueAt = now, lapses = 3, updatedAt = now),
            MathFactReview("8-6", "default", 8, 6, box = 2, dueAt = now, lapses = 1, updatedAt = now),
            MathFactReview("2-3", "default", 2, 3, box = 5, dueAt = now, lapses = 0, updatedAt = now),
        )
        val seedWord = DicteeWord(
            id = "w1",
            listId = "l1",
            word = "château",
            attempts = 3,
            correctCount = 0,
            mastered = false,
            lastAttemptAt = now,
        )
        val bloomingWord = DicteeWord(
            id = "w2",
            listId = "l1",
            word = "chat",
            attempts = 4,
            correctCount = 4,
            mastered = true,
            lastAttemptAt = now,
        )
        val wordGarden = WordGardenSummary(
            entries = listOf(
                WordGardenEntry(seedWord, "Semaine 1", "fr", WordGardenStage.SEED, isDue = true),
                WordGardenEntry(bloomingWord, "Semaine 1", "fr", WordGardenStage.BLOOMING, isDue = false),
            ),
        )
        val atelierReviews = listOf(
            AtelierReview(
                id = "aller-FUTUR-NOUS",
                profileId = "default",
                verbId = "aller",
                tense = ConjugationTense.FUTUR,
                person = ConjugationPerson.NOUS,
                box = 1,
                dueAt = now,
                lapses = 2,
                updatedAt = now,
            ),
        )

        val insights = WeakSpotAnalyzer.analyze(mathReviews, wordGarden, atelierReviews)

        assertEquals(3, insights.size)
        val mathInsight = insights.first { it.category == WeakSpotCategory.MATH_TABLES }
        assertEquals(LearningMode.SPEED_MATH, mathInsight.targetMode)
        assertEquals(listOf("×7", "×8"), mathInsight.focusItems)

        val dicteeInsight = insights.first { it.category == WeakSpotCategory.DICTEE_WORDS }
        assertEquals(LearningMode.DICTEE, dicteeInsight.targetMode)
        assertEquals(listOf("château"), dicteeInsight.focusItems)

        val verbInsight = insights.first { it.category == WeakSpotCategory.FRENCH_VERBS }
        assertEquals(LearningMode.VERB_QUEST, verbInsight.targetMode)
        assertEquals(listOf("aller (futur)"), verbInsight.focusItems)
    }
}
