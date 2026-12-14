package com.studybuddy.feature.home

import java.util.Locale
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class BuddySpeechTest {
    @Test
    fun `voice locale follows the room with a regional preference`() {
        assertEquals(Locale.CANADA_FRENCH, buddySpeechLocale("fr_CA", Locale.US))
        assertEquals(Locale.CANADA_FRENCH, buddySpeechLocale("system", Locale.CANADA_FRENCH))
        assertEquals(Locale.CANADA_FRENCH, buddySpeechLocale("fr", Locale.CANADA_FRENCH))
        assertEquals(Locale.FRANCE, buddySpeechLocale("fr-FR", Locale.CANADA_FRENCH))
        assertEquals(Locale.ENGLISH, buddySpeechLocale("de", Locale.CANADA_FRENCH))
    }
}
