package com.studybuddy.feature.home

import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.util.Locale
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test

class BuddySpeechTest {
    private val engine = mockk<TextToSpeech>(relaxed = true)
    private lateinit var finishInit: (Int) -> Unit
    private var now = 0L
    private val speech = BuddySpeech(
        createEngine = { finishInit = it; engine },
        elapsedMillis = { now },
    )

    private fun voice(tag: Locale, network: Boolean = false, installed: Boolean = true) = mockk<Voice> {
        every { locale } returns tag
        every { isNetworkConnectionRequired } returns network
        every { features } returns if (installed) emptySet() else setOf(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)
        every { quality } returns Voice.QUALITY_NORMAL
    }

    @Test
    fun `voice locale follows the room with a regional preference`() {
        assertEquals(Locale.CANADA_FRENCH, buddySpeechLocale("fr_CA", Locale.US))
        assertEquals(Locale.CANADA_FRENCH, buddySpeechLocale("system", Locale.CANADA_FRENCH))
        assertEquals(Locale.CANADA_FRENCH, buddySpeechLocale("fr", Locale.CANADA_FRENCH))
        assertEquals(Locale.FRANCE, buddySpeechLocale("fr-FR", Locale.CANADA_FRENCH))
        assertEquals(Locale.ENGLISH, buddySpeechLocale("de", Locale.CANADA_FRENCH))
    }

    @Test
    fun `muted or invalid requests never bind a speech service`() {
        speech.say("Shall we read?")
        speech.locale = Locale.ENGLISH
        speech.say(null)
        speech.say(" ")
        speech.say("x".repeat(161))
        assertFalse(::finishInit.isInitialized)
    }

    @Test
    fun `only the latest line is read with the matching local voice`() {
        val canadian = voice(Locale.CANADA_FRENCH)
        val french = voice(Locale.FRANCE)
        every { engine.voices } returns setOf(french, canadian)
        speech.locale = Locale.CANADA_FRENCH
        speech.say("On lit ?")
        speech.say("On fait des maths ?")
        finishInit(TextToSpeech.SUCCESS)
        verify(exactly = 1) { engine.setVoice(canadian) }
        verify(exactly = 1) { engine.speak("On fait des maths ?", TextToSpeech.QUEUE_FLUSH, null, any()) }
        verify(exactly = 1) { engine.speak(any(), any(), any(), any()) }
        speech.locale = null
        verify(exactly = 1) { engine.stop() }
    }

    @Test
    fun `a missing local voice stays silent until a same-language voice is available`() {
        val unavailable = setOf(
            voice(Locale.US),
            voice(Locale.CANADA_FRENCH, network = true),
            voice(Locale.CANADA_FRENCH, installed = false),
        )
        every { engine.voices } returns unavailable
        speech.locale = Locale.CANADA_FRENCH
        speech.say("On lit ?")
        finishInit(TextToSpeech.SUCCESS)
        verify(exactly = 0) { engine.setVoice(any()) }
        verify(exactly = 0) { engine.speak(any(), any(), any(), any()) }
        val local = voice(Locale.FRANCE)
        every { engine.voices } returns setOf(local)
        speech.say("On lit ?")
        verify { engine.setVoice(local) }
    }

    @Test
    fun `leaving a room before initialization prevents late speech and releases once`() {
        speech.locale = Locale.ENGLISH
        speech.say("Shall we read?")
        speech.close()
        finishInit(TextToSpeech.SUCCESS)
        speech.close()
        verify(exactly = 1) { engine.shutdown() }
        verify(exactly = 0) { engine.voices }
    }

    @Test
    fun `pause clears a pending line`() {
        speech.locale = Locale.ENGLISH
        speech.say("Shall we read?")
        speech.stop()
        finishInit(TextToSpeech.SUCCESS)
        verify(exactly = 0) { engine.voices }
    }

    @Test
    fun `slow initialization does not replay an outdated line`() {
        speech.locale = Locale.ENGLISH
        speech.say("Shall we read?")
        now += 5_000
        finishInit(TextToSpeech.SUCCESS)
        verify(exactly = 0) { engine.voices }
    }
}
