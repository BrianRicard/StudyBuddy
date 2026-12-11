package com.studybuddy.core.ui.ocr

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class OcrTextParsersTest {

    @Test
    fun `DicteeOcrParser strips numbering bullets headers and preserves accents and multi-word items`() {
        val raw = """
            Dictée semaine 4
            Nom: Léo
            Date: 14/03/2026
            1. l'école
            2) arc-en-ciel
            - fenêtre
            • aujourd'hui
            5. au revoir
            1. L'ÉCOLE
        """.trimIndent()

        val words = DicteeOcrParser.extractWords(raw)

        assertEquals(
            listOf("l'école", "arc-en-ciel", "fenêtre", "aujourd'hui", "au revoir"),
            words,
        )
    }

    @Test
    fun `DicteeOcrParser splits two-column numbered sheets and comma lists`() {
        val raw = """
            1. der Hund    4. die Katze
            2. das Haus    5. der Baum
            Schmetterling, freundlich, März
        """.trimIndent()

        val words = DicteeOcrParser.extractWords(raw)

        assertEquals(
            listOf("der Hund", "die Katze", "das Haus", "der Baum", "Schmetterling", "freundlich", "März"),
            words,
        )
    }

    @Test
    fun `DicteeOcrParser skips long teacher instruction sentences and pure numbers`() {
        val raw = """
            Please practice writing every word three times before Friday.
            42
            12/10/2026
            butterfly
            adventure
        """.trimIndent()

        val words = DicteeOcrParser.extractWords(raw)

        assertEquals(listOf("butterfly", "adventure"), words)
    }

    @Test
    fun `PoemOcrParser extracts title author and preserves stanza breaks`() {
        val raw = """
            Le Corbeau et le Renard

            Maître Corbeau, sur un arbre perché,
            Tenait en son bec un fromage.

            Maître Renard, par l'odeur alléché,
            Lui tint à peu près ce langage.

            — Jean de La Fontaine
            12
        """.trimIndent()

        val parsed = PoemOcrParser.extractPoem(raw)

        assertEquals("Le Corbeau et le Renard", parsed.title)
        assertEquals("Jean de La Fontaine", parsed.author)
        assertTrue(parsed.body.contains("Maître Corbeau, sur un arbre perché,"))
        assertTrue(parsed.body.contains("\n\nMaître Renard"))
    }

    @Test
    fun `PoemOcrParser keeps all lines in body when no blank line separates title`() {
        val raw = """
            Roses are red,
            Violets are blue,
            Sugar is sweet.
        """.trimIndent()

        val parsed = PoemOcrParser.extractPoem(raw)

        assertEquals("", parsed.title)
        assertEquals("", parsed.author)
        assertEquals(3, parsed.body.lines().size)
    }

    @Test
    fun `ReadingOcrParser extracts title rejoins hyphenated wraps unwraps lines and drops page numbers`() {
        val raw = """
            The Great Forest Adventure

            12
            Once upon a time, a little squir-
            rel climbed the tallest oak tree
            in the quiet meadow.

            Page 13
            He discovered a sparkly acorn
            hidden beneath the leaves.
            - 14 -
        """.trimIndent()

        val parsed = ReadingOcrParser.extractReading(raw)

        assertEquals("The Great Forest Adventure", parsed.title)
        assertTrue(parsed.body.contains("squirrel climbed the tallest oak tree in the quiet meadow."))
        assertTrue(parsed.body.contains("\n\nHe discovered a sparkly acorn hidden beneath the leaves."))
        assertTrue(!parsed.body.contains("12"))
        assertTrue(!parsed.body.contains("Page 13"))
        assertEquals(25, parsed.wordCount)
    }

    @Test
    fun `ReadingOcrParser keeps single paragraph without splitting sentence as title`() {
        val raw = """
            Le petit renard court vite dans
            la forêt enchantée.
        """.trimIndent()

        val parsed = ReadingOcrParser.extractReading(raw)

        assertEquals("", parsed.title)
        assertEquals("Le petit renard court vite dans la forêt enchantée.", parsed.body)
        assertEquals(9, parsed.wordCount)
    }
}
