package com.studybuddy.core.ui.theme

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SyllableHighlighterTest {

    @Test
    fun `keeps short words intact`() {
        assertEquals(listOf("cat"), SyllableHighlighter.splitWord("cat"))
        assertEquals(listOf("les"), SyllableHighlighter.splitWord("les"))
    }

    @Test
    fun `preserves inseparable digraphs in English French and German`() {
        assertEquals(listOf("e", "le", "phant"), SyllableHighlighter.splitWord("elephant"))
        assertEquals(listOf("châ", "teau"), SyllableHighlighter.splitWord("château"))
        assertEquals(listOf("cho", "co", "lat"), SyllableHighlighter.splitWord("chocolat"))
        assertEquals(listOf("ta", "ble"), SyllableHighlighter.splitWord("table"))
        assertEquals(listOf("cham", "bre"), SyllableHighlighter.splitWord("chambre"))
        assertEquals(listOf("Schmet", "ter", "ling"), SyllableHighlighter.splitWord("Schmetterling"))
    }

    @Test
    fun `splits hyphenated compounds and formats with bullets`() {
        assertEquals(listOf("arc", "en", "ciel"), SyllableHighlighter.splitWord("arc-en-ciel"))
        assertEquals("châ \u2022 teau", SyllableHighlighter.formatWithBullets("château"))
    }
}
