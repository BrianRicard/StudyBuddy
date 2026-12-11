package com.studybuddy.core.ui.components

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class RsvpEngineTest {

    @Test
    fun `tokenize returns empty list for blank text`() {
        assertTrue(RsvpEngine.tokenize("   \n\t ").isEmpty())
    }

    @Test
    fun `tokenize splits paragraphs and marks punctuation pauses`() {
        val text = "Bonjour, l'ami! Voici un arbre extraordinaire.\n\nLa forêt est calme."
        val tokens = RsvpEngine.tokenize(text)

        assertEquals(10, tokens.size)
        assertEquals("Bonjour,", tokens[0].word)
        assertFalse(tokens[0].isSentenceEnd)
        assertTrue(tokens[0].delayMultiplier > 1.4f)

        assertEquals("l'ami!", tokens[1].word)
        assertTrue(tokens[1].isSentenceEnd)
        assertTrue(tokens[1].delayMultiplier >= 2.0f)

        val paragraphEnd = tokens[5]
        assertEquals("extraordinaire.", paragraphEnd.word)
        assertTrue(paragraphEnd.isSentenceEnd)
        assertTrue(paragraphEnd.isParagraphEnd)
        assertTrue(paragraphEnd.delayMultiplier > tokens[1].delayMultiplier)

        val finalWord = tokens.last()
        assertEquals("calme.", finalWord.word)
        assertTrue(finalWord.isSentenceEnd)
        assertFalse(finalWord.isParagraphEnd)
    }

    @Test
    fun `tokenizeLines adds line break and stanza pauses for poems`() {
        val lines = listOf(
            "Le soleil brille",
            "Dans le ciel bleu.",
            "",
            "Un oiseau chante",
        )
        val tokens = RsvpEngine.tokenizeLines(lines)

        assertEquals(10, tokens.size)
        // End of first line without punctuation gets poetic breath pause
        assertEquals("brille", tokens[2].word)
        assertTrue(tokens[2].delayMultiplier > 1.2f)
        assertFalse(tokens[2].isParagraphEnd)

        // End of stanza before blank line gets paragraph end pause
        assertEquals("bleu.", tokens[6].word)
        assertTrue(tokens[6].isSentenceEnd)
        assertTrue(tokens[6].isParagraphEnd)
    }

    @Test
    fun `computeOrpIndex aligns slightly left of center and skips leading quotes`() {
        assertEquals(0, RsvpEngine.computeOrpIndex("a"))
        assertEquals(1, RsvpEngine.computeOrpIndex("chat"))
        assertEquals(2, RsvpEngine.computeOrpIndex("maison"))
        assertEquals(3, RsvpEngine.computeOrpIndex("bibliothèque"))
        assertEquals(4, RsvpEngine.computeOrpIndex("extraordinaire"))
        // Leading opening quote skipped: core "Bonjour" (7 chars) has offset 2 -> index 1 + 2 = 3 ('n')
        assertEquals(3, RsvpEngine.computeOrpIndex("«Bonjour»"))
    }

    @Test
    fun `delayMs clamps WPM and scales with multiplier`() {
        val normal = RsvpToken(word = "cat", orpIndex = 1, delayMultiplier = 1.0f)
        val sentenceEnd = RsvpToken(word = "cat.", orpIndex = 1, delayMultiplier = 2.1f, isSentenceEnd = true)

        assertEquals(500L, RsvpEngine.delayMs(120, normal))
        assertEquals(1050L, RsvpEngine.delayMs(120, sentenceEnd))
        // Out-of-range WPM is clamped cleanly
        assertEquals(
            RsvpEngine.delayMs(RsvpEngine.MIN_WPM, normal),
            RsvpEngine.delayMs(10, normal),
        )
        assertEquals(
            RsvpEngine.delayMs(RsvpEngine.MAX_WPM, normal),
            RsvpEngine.delayMs(999, normal),
        )
    }

    @Test
    fun `estimatedRemainingSeconds decreases as index advances`() {
        val tokens = RsvpEngine.tokenize("One two three four five six seven eight nine ten.")
        val startSeconds = RsvpEngine.estimatedRemainingSeconds(tokens, 0, 120)
        val midSeconds = RsvpEngine.estimatedRemainingSeconds(tokens, 5, 120)
        val doneSeconds = RsvpEngine.estimatedRemainingSeconds(tokens, tokens.size, 120)

        assertTrue(startSeconds >= midSeconds)
        assertTrue(midSeconds >= 1)
        assertEquals(0, doneSeconds)
    }
}
