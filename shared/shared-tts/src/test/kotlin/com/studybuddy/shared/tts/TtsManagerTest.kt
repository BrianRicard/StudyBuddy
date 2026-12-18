package com.studybuddy.shared.tts

import java.util.Locale
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class TtsManagerTest {

    @Test
    fun `regional voice falls back to French without selecting English`() {
        val calls = mutableListOf<Locale>()
        val available = selectSpeechLanguage(Locale.CANADA_FRENCH) { locale ->
            calls += locale
            if (locale == Locale.FRENCH) 0 else -2
        }
        assertTrue(available)
        assertEquals(listOf(Locale.CANADA_FRENCH, Locale.FRENCH), calls)
        assertFalse(selectSpeechLanguage(Locale.FRANCE) { -1 })
        calls.clear()
        assertTrue(
            selectSpeechLanguage(Locale.CANADA_FRENCH) {
                calls += it
                1
            },
        )
        assertEquals(listOf(Locale.CANADA_FRENCH), calls)
    }

    @Test
    fun `initial state is Initializing`() {
        // TtsManager wraps Android APIs that can't be unit tested without mocking,
        // so we test the state model directly
        val state: TtsState = TtsState.Initializing
        assertTrue(state is TtsState.Initializing)
    }

    @Test
    fun `TtsState Ready is correct type`() {
        val state: TtsState = TtsState.Ready
        assertTrue(state is TtsState.Ready)
    }

    @Test
    fun `TtsState Speaking holds text`() {
        val state: TtsState = TtsState.Speaking("bonjour")
        assertTrue(state is TtsState.Speaking)
        assertEquals("bonjour", (state as TtsState.Speaking).text)
    }

    @Test
    fun `TtsState Error holds message`() {
        val state: TtsState = TtsState.Error("init failed")
        assertTrue(state is TtsState.Error)
        assertEquals("init failed", (state as TtsState.Error).message)
    }

    @Test
    fun `DownloadProgress calculates percent correctly`() {
        val progress = DownloadProgress(locale = "fr", bytesDownloaded = 50, totalBytes = 100)
        assertEquals(0.5f, progress.progressPercent)
    }

    @Test
    fun `DownloadProgress percent is zero when totalBytes is zero`() {
        val progress = DownloadProgress(locale = "fr")
        assertEquals(0f, progress.progressPercent)
    }

    @Test
    fun `speed constants have correct values`() {
        assertEquals(1.0f, TtsManager.SPEED_NORMAL)
        assertEquals(0.7f, TtsManager.SPEED_SLOW)
    }
}
