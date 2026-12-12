package com.studybuddy.feature.reading.detail

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ReadingFluencyScorerTest {

    @Test
    fun `exact match awards 5 stars and 100 percent accuracy`() {
        val sentences = listOf(
            "Le renard roux saute dans la forêt.",
            "Il cherche des baies sucrées.",
        )
        val report = ReadingFluencyScorer.scoreSentences(
            sentences = sentences,
            transcribedText = "Le renard roux saute dans la foret il cherche des baies sucrees",
            durationSeconds = 6.0f,
        )

        assertEquals(100, report.accuracyPct)
        assertEquals(5, report.starRating)
        assertEquals(20, report.bonusStars)
        assertEquals(120, report.wordsPerMinute)
        assertTrue(report.practiceWords.isEmpty())
        assertEquals(FluencyWordStatus.CORRECT, report.statusAt(0, 0))
        assertEquals(FluencyWordStatus.CORRECT, report.statusAt(1, 4))
    }

    @Test
    fun `partial reading identifies practice words and ignores filler words`() {
        val sentences = listOf("The curious elephant wandered across the savanna.")
        val report = ReadingFluencyScorer.scoreSentences(
            sentences = sentences,
            transcribedText = "um the curious uh wandered across the",
            durationSeconds = 5.0f,
        )

        assertTrue(report.accuracyPct in 50..85)
        assertEquals(FluencyWordStatus.CORRECT, report.statusAt(0, 1))
        assertEquals(FluencyWordStatus.MISSED, report.statusAt(0, 2))
        assertTrue("elephant" in report.practiceWords)
        assertTrue("savanna" in report.practiceWords)
        assertTrue(report.starRating >= 2)
    }

    @Test
    fun `empty transcription still returns encouraging 1 star and practice suggestions`() {
        val sentences = listOf("Morning sunlight warmed the meadow.")
        val report = ReadingFluencyScorer.scoreSentences(
            sentences = sentences,
            transcribedText = "   ",
            durationSeconds = 3.0f,
        )

        assertEquals(0, report.accuracyPct)
        assertEquals(0, report.wordsPerMinute)
        assertEquals(1, report.starRating)
        assertEquals(5, report.bonusStars)
        assertTrue(report.practiceWords.isNotEmpty())
    }

    @Test
    fun `silent punctuation keeps word positions and written interjections count`() {
        val report = ReadingFluencyScorer.scoreSentences(
            sentences = listOf("Le renard dit : « Oh ! »"),
            transcribedText = "euh le renard dit oh",
            durationSeconds = 4f,
        )

        assertEquals(100, report.accuracyPct)
        assertEquals(60, report.wordsPerMinute)
        assertEquals(FluencyWordStatus.UNREAD, report.statusAt(0, 3))
        assertEquals(FluencyWordStatus.CORRECT, report.statusAt(0, 5))
        assertTrue(report.practiceWords.isEmpty())
    }
}
