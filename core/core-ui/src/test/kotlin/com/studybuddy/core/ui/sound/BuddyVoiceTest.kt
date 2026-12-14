package com.studybuddy.core.ui.sound

import android.media.MediaPlayer
import com.studybuddy.core.common.audio.LessonAudio
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import java.util.Locale
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class BuddyVoiceTest {
    private class Clip {
        val prepared = slot<MediaPlayer.OnPreparedListener>()
        val completed = slot<MediaPlayer.OnCompletionListener>()
        val error = slot<MediaPlayer.OnErrorListener>()
        val player = mockk<MediaPlayer>(relaxed = true) {
            every { setOnPreparedListener(capture(prepared)) } returns Unit
            every { setOnCompletionListener(capture(completed)) } returns Unit
            every { setOnErrorListener(capture(error)) } returns Unit
        }
        fun ready() = prepared.captured.onPrepared(player)
    }

    private val opened = mutableListOf<String>()
    private val clips = mutableListOf<Clip>()
    private val speaking = mutableListOf<Boolean>()
    private var now = 0L
    private val voice = BuddyVoice(
        openPlayer = { path ->
            opened += path
            Clip().also { clips += it }.player
        },
        elapsedMillis = { now },
        onSpeakingChanged = { speaking += it },
    )

    @Test
    fun `only the equipped buddy can play a local clip and mute never opens media`() {
        voice.species = "fox"
        voice.play("fox", "read")
        voice.locale = Locale.CANADA_FRENCH
        voice.play("bunny", "read")
        listOf(null, "", "a".repeat(41), "read.ogg", "READ", "../read", "I love reading!").forEach {
            voice.play("fox", it)
        }
        voice.species = "../fox"
        voice.play("../fox", "read")
        voice.play(null, "read")
        assertTrue(opened.isEmpty())

        voice.species = "fox"
        voice.play("fox", "ask_daily_mix_0")
        val first = clips.single()
        first.ready()
        verify(exactly = 1) { first.player.start() }
        voice.locale = Locale.GERMANY
        verify(exactly = 1) { first.player.release() }
        voice.play("fox", "tip_2")
        assertEquals(
            listOf("clubhouse/voices/fox/fr/ask_daily_mix_0.ogg", "clubhouse/voices/fox/en/tip_2.ogg"),
            opened,
        )
    }

    @Test
    fun `navigation pause mute and switching species invalidate pending callbacks`() {
        voice.locale = Locale.ENGLISH
        voice.species = "hero_gecko"
        voice.play("hero_gecko", "read")
        voice.stop()
        voice.play("hero_gecko", "read")
        voice.species = "dog"
        voice.play("dog", "words")
        voice.locale = null
        voice.locale = Locale.FRENCH
        voice.play("dog", "words")
        voice.close()
        voice.close()
        voice.play("dog", "hello")
        assertEquals(4, clips.size)
        assertTrue(speaking.isEmpty())
        clips.forEach { clip ->
            clip.ready()
            verify(exactly = 0) { clip.player.start() }
            verify(exactly = 1) { clip.player.release() }
        }
    }

    @Test
    fun `old completions cannot interrupt a replacement and errors release once`() {
        voice.locale = Locale.US
        voice.species = "bunny"
        voice.play("bunny", "words")
        val first = clips.single()
        voice.play("bunny", "read")
        val next = clips.last()
        first.ready()
        first.completed.captured.onCompletion(first.player)
        verify(exactly = 0) { first.player.start() }
        verify(exactly = 1) { first.player.release() }
        next.ready()
        verify(exactly = 1) { next.player.start() }
        verify(exactly = 0) { next.player.release() }
        assertEquals(listOf(true), speaking)
        assertTrue(next.error.captured.onError(next.player, 1, 0))
        next.completed.captured.onCompletion(next.player)
        verify(exactly = 1) { next.player.release() }
        assertEquals(listOf(true, false), speaking)
    }

    @Test
    fun `only actual playback animates the mouth and each stop closes it once`() {
        voice.locale = Locale.US
        voice.species = "cat"
        fun start() {
            voice.play("cat", "read")
            clips.last().ready()
        }
        start()
        clips.last().completed.captured.onCompletion(clips.last().player)
        start()
        voice.locale = null
        voice.locale = Locale.US
        start()
        voice.stop()
        start()
        voice.close()
        voice.close()
        assertEquals(List(4) { listOf(true, false) }.flatten(), speaking)
    }

    @Test
    fun `failed player startup never animates the mouth`() {
        voice.locale = Locale.US
        voice.species = "owl"
        voice.play("owl", "story")
        val clip = clips.single()
        every { clip.player.start() } throws IllegalStateException()
        clip.ready()
        assertTrue(speaking.isEmpty())
        verify(exactly = 1) { clip.player.release() }
    }

    @Test
    fun `feedback is throttled and stale preparation is dropped`() {
        voice.locale = Locale.US
        voice.species = "panda"
        voice.play("panda", "buddy_high_five", feedback = true)
        clips.single().ready()
        now += 2_000
        voice.play("panda", "companion_cheering", feedback = true)
        assertEquals(1, clips.size)
        now += 4_000
        voice.play("panda", "buddy_finish", feedback = true)
        assertEquals(2, clips.size)
        now += 3_000
        val next = clips.last()
        next.ready()
        verify(exactly = 0) { next.player.start() }
        verify(exactly = 1) { next.player.release() }
    }

    @Test
    fun `lesson audio takes priority before and during preparation`() = runTest {
        voice.locale = Locale.CANADA_FRENCH
        voice.species = "moon_wolf"
        voice.play("moon_wolf", "companion_victory")
        LessonAudio.whileRecording {
            clips.single().ready()
            voice.play("moon_wolf", "read")
        }
        try {
            LessonAudio.setSpeaking(true)
            voice.play("moon_wolf", "buddy_try_again", feedback = true)
        } finally {
            LessonAudio.setSpeaking(false)
        }
        val clip = clips.single()
        assertTrue(speaking.isEmpty())
        verify(exactly = 0) { clip.player.start() }
        verify(exactly = 1) { clip.player.release() }
    }

    @Test
    fun `missing recordings leave the screen usable`() {
        val missing = BuddyVoice(openPlayer = { throw java.io.FileNotFoundException(it) }, elapsedMillis = { 123L })
        missing.locale = Locale.US
        missing.species = "bunny"
        missing.play("bunny", "unknown")
        missing.close()
    }
}
