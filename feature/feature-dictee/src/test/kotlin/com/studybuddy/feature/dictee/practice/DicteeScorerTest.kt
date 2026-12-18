package com.studybuddy.feature.dictee.practice

import com.studybuddy.core.domain.model.InputMode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

class DicteeScorerTest {

    @Test
    fun `strict grading accepts typographic apostrophes and canonical accents`() {
        assertTrue(DicteeScorer.scoreWord("aujourd’hui", "aujourd'hui", "fr").isCorrect)
        assertTrue(DicteeScorer.scoreWord("café", "cafe\u0301", "fr").isCorrect)
    }

    @Test
    fun `optional accents accept missing accents while strict grading points out the letter`() {
        val lenient = DicteeScorer.scoreWord("école", "ecole", "fr", accentStrict = false)
        assertTrue(lenient.isCorrect)
        assertTrue(lenient.scoredLetters.all { it.status == LetterStatus.CORRECT })
        assertEquals(5, lenient.starRating)
        val partial = DicteeScorer.scoreWord("école", "ecol", "fr", accentStrict = false)
        assertEquals(4, partial.starRating)
        assertFalse(partial.isCorrect)
        val strict = DicteeScorer.scoreWord("école", "ecole", "fr", accentStrict = true)
        assertFalse(strict.isCorrect)
        assertEquals(LetterStatus.ACCENT_WRONG, strict.scoredLetters.first().status)
    }

    @Test
    fun `one letter wrong in a long word earns partial feedback only`() {
        val word = "anticonstitutionnellement"
        val grade = DicteeScorer.scoreWord(word, word.dropLast(1), "fr", accentStrict = false)
        assertTrue(grade.similarity > 0.95f)
        assertFalse(grade.isCorrect)
        assertEquals(4, grade.starRating)
    }

    @Test
    fun `perfect match returns 5 stars and isCorrect true`() {
        val result = DicteeScorer.scoreWord("maison", "maison", "fr")
        assertEquals(5, result.starRating)
        assertTrue(result.isCorrect)
        assertEquals(1f, result.similarity)
    }

    @Test
    fun `case insensitive match is still correct`() {
        val result = DicteeScorer.scoreWord("Chat", "chat", "fr")
        assertEquals(5, result.starRating)
        assertTrue(result.isCorrect)
    }

    @Test
    fun `one letter off returns 4 stars`() {
        val result = DicteeScorer.scoreWord("maison", "maisen", "fr")
        assertEquals(4, result.starRating)
        assertFalse(result.isCorrect)
    }

    @Test
    fun `accent difference marked as ACCENT_WRONG`() {
        val letters = DicteeScorer.alignCharacters("école", "ecole")
        val accentLetters = letters.filter { it.status == LetterStatus.ACCENT_WRONG }
        assertTrue(accentLetters.isNotEmpty())
    }

    @Test
    fun `missing letter marked as MISSING`() {
        val letters = DicteeScorer.alignCharacters("chat", "cha")
        val missingLetters = letters.filter { it.status == LetterStatus.MISSING }
        assertEquals(1, missingLetters.size)
        assertEquals('t', missingLetters[0].referenceCharacter)
    }

    @Test
    fun `extra letter marked as EXTRA`() {
        val letters = DicteeScorer.alignCharacters("chat", "chats")
        val extraLetters = letters.filter { it.status == LetterStatus.EXTRA }
        assertEquals(1, extraLetters.size)
        assertEquals('s', extraLetters[0].character)
    }

    @Test
    fun `completely wrong word returns 1 star`() {
        val result = DicteeScorer.scoreWord("papillon", "xyz", "fr")
        assertEquals(1, result.starRating)
        assertFalse(result.isCorrect)
    }

    @Test
    fun `empty answer returns 1 star`() {
        val result = DicteeScorer.scoreWord("maison", "", "fr")
        assertEquals(1, result.starRating)
        assertFalse(result.isCorrect)
    }

    @ParameterizedTest
    @CsvSource(
        "1.0, 5",
        "0.95, 4",
        "0.80, 4",
        "0.60, 3",
        "0.35, 2",
        "0.10, 1",
        "0.0, 1",
    )
    fun `calculateStars returns correct star count`(
        similarity: Float,
        expectedStars: Int,
    ) {
        assertEquals(expectedStars, DicteeScorer.calculateStars(similarity))
    }

    @Test
    fun `normalizedLevenshtein returns 1 for identical strings`() {
        assertEquals(1f, DicteeScorer.normalizedLevenshtein("abc", "abc"))
    }

    @Test
    fun `normalizedLevenshtein returns 0 for completely different strings`() {
        assertEquals(0f, DicteeScorer.normalizedLevenshtein("abc", "xyz"))
    }

    @Test
    fun `normalizedLevenshtein handles empty strings`() {
        assertEquals(1f, DicteeScorer.normalizedLevenshtein("", ""))
        assertEquals(0f, DicteeScorer.normalizedLevenshtein("abc", ""))
    }

    @Test
    fun `inputMode is preserved in score result`() {
        val result = DicteeScorer.scoreWord("chat", "chat", "fr", InputMode.HANDWRITING)
        assertEquals(InputMode.HANDWRITING, result.inputMode)
    }

    @Test
    fun `alignment handles papillon with missing l`() {
        val letters = DicteeScorer.alignCharacters("papillon", "papiyon")
        // Should have some WRONG and/or MISSING letters
        val nonCorrect = letters.filter { it.status != LetterStatus.CORRECT }
        assertTrue(nonCorrect.isNotEmpty())
    }

    @Test
    fun `whitespace is trimmed before scoring`() {
        val result = DicteeScorer.scoreWord("chat", "  chat  ", "fr")
        assertTrue(result.isCorrect)
    }

    @Test
    fun `keyboard punctuation is flexible but the separator must be right`() {
        for ((word, answer) in listOf(
            "d’abord" to "D'ABORD",
            "quelqu’un" to "quelquʼun",
            "quelqu’une" to "quelqu'une",
            "quelques-uns" to "quelques‑uns",
            "quelques-unes" to "quelques‐unes",
            "sans que" to "sans  que",
        )) {
            val result = DicteeScorer.scoreWord(word, answer, "fr-CA", accentStrict = true)
            assertTrue(result.isCorrect, answer)
            assertEquals(5, result.starRating)
        }
        for ((word, answer) in listOf(
            "d’abord" to "dabord",
            "quelqu’un" to "quelqu un",
            "quelques-uns" to "quelques uns",
            "quelques-unes" to "quelques-uns",
            "sans que" to "sansque",
        )) {
            assertFalse(DicteeScorer.scoreWord(word, answer, "fr-CA", accentStrict = false).isCorrect, answer)
        }
    }

    @Test
    fun `a valid French variant earns full credit and shows the submitted letters without a correction`() {
        for ((first, second) in listOf(
            "boîte" to "boite",
            "clé" to "clef",
            "fraîche" to "fraiche",
            "paraître" to "paraitre",
            "août" to "aout",
        )) {
            for ((target, answer) in listOf(first to second, second to first)) {
                for (strict in listOf(false, true)) {
                    val result = DicteeScorer.scoreWord(target, answer.uppercase(), "fr_CA", accentStrict = strict)
                    assertTrue(result.isCorrect)
                    assertEquals(1f, result.similarity)
                    assertEquals(5, result.starRating)
                    assertEquals(answer, result.referenceWord)
                    assertEquals(answer.length, result.scoredLetters.size)
                    assertTrue(result.scoredLetters.all { it.status == LetterStatus.CORRECT })
                    assertTrue(result.spellingClues(true).isEmpty())
                }
                assertFalse(DicteeScorer.scoreWord(target, answer, "en-CA").isCorrect)
            }
        }
        assertFalse(DicteeScorer.scoreWord("clé", "cle", "fr").isCorrect)
        assertFalse(DicteeScorer.scoreWord("clef", "cle", "fr").isCorrect)
        assertTrue(DicteeScorer.scoreWord("clef", "cle", "fr", accentStrict = false).isCorrect)
        assertFalse(DicteeScorer.scoreWord("tache", "tâche", "fr").isCorrect)
        assertFalse(DicteeScorer.scoreWord("clé", "clef", "de", accentStrict = false).isCorrect)
        assertFalse(DicteeScorer.scoreWord("mètre", "mettre", "fr").isCorrect)
        assertFalse(DicteeScorer.scoreWord("âge", "age", "fr").isCorrect)
    }
}
