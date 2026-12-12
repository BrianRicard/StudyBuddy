package com.studybuddy.core.domain.model

import com.studybuddy.core.common.locale.SupportedLocale
import java.util.Locale
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class FrenchSpellingCluesTest {
    @Test
    fun `sound-alike words use different contexts and the voice fills the gap`() {
        val pairs = listOf(
            "leur" to "leurs", "an" to "en", "quelque" to "quelques",
            "seul" to "seule", "sel" to "sels", "tache" to "tâche",
        )
        for ((a, b) in pairs) {
            assertNotEquals(frenchSpellingClue(a), frenchSpellingClue(b))
            for (word in listOf(a, b)) {
                val clue = requireNotNull(frenchSpellingClue(word))
                assertTrue(clue.contains("___"))
                val prompt = frenchSpellingPrompt(word)
                assertTrue(prompt.startsWith(clue.replace("___", word)))
                assertTrue(prompt.endsWith(word))
            }
        }
        assertEquals(frenchSpellingClue("aujourd’hui"), frenchSpellingClue("aujourd'hui"))
        assertNull(frenchSpellingClue("zébu"))
        assertEquals("zébu", frenchSpellingPrompt("zébu"))
    }

    @Test
    fun `regional French imports keep the right language and voice`() {
        listOf("fr", "FR", "fr_CA", "fr-CA", "fr-FR").forEach { assertTrue(isHomeworkLanguage(it)) }
        assertFalse(isHomeworkLanguage("de-DE"))
        assertEquals("fr-CA", SupportedLocale.normalizedTag(" FR_ca "))
        assertEquals(Locale.CANADA_FRENCH, SupportedLocale.voiceLocale("fr_CA"))
        assertEquals(Locale.FRANCE, SupportedLocale.voiceLocale("fr-FR"))
        assertEquals(Locale.FRENCH, SupportedLocale.voiceLocale("FR"))
    }
}
