package com.studybuddy.core.ui.sound

import com.studybuddy.core.domain.model.RewardCatalog
import kotlin.math.abs
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SoundEffectPlayerTest {

    @Test
    fun `interaction cues are distinct short waveforms with soft edges and headroom`() {
        val waveforms = SoundCue.entries.map { it.synthesize(22_050) }
        assertEquals(SoundCue.entries.size, waveforms.map { it.contentHashCode() }.distinct().size)
        waveforms.forEach { samples ->
            assertTrue(samples.size in 1_000..8_000)
            assertTrue(samples.maxOf { abs(it.toInt()) } in 1_000..10_000)
            assertEquals(0, samples.first().toInt())
            assertTrue(abs(samples.last().toInt()) < 50)
        }
    }

    @Test
    fun `mute covers both shop previews and interaction cues and clears old throttles`() {
        val policy = SoundPolicy()
        assertFalse(policy.accept("sound_chime", true, 0))
        policy.enabled = true
        assertTrue(policy.accept("sound_chime", true, 20))
        policy.enabled = false
        assertFalse(policy.accept("sound_arcade", true, 30))
        assertFalse(policy.accept("EQUIP", false, 40))
        policy.enabled = true
        assertTrue(policy.accept("EQUIP", false, 50))
    }

    @Test
    fun `rapid taps coalesce and cannot interrupt a celebration`() {
        val policy = SoundPolicy().apply { enabled = true }
        assertTrue(policy.accept("TAP", false, 0))
        assertFalse(policy.accept("TAP", false, 30))
        assertTrue(policy.accept("sound_chime", true, 45))
        assertFalse(policy.accept("sound_chime", true, 60))
        assertFalse(policy.accept("CORRECT", false, 120))
        assertTrue(policy.accept("TAP", false, 950))
    }

    @Test
    fun `every catalog sound synthesizes non-empty non-silent audio`() {
        val waveforms = mutableMapOf<String, ShortArray>()
        RewardCatalog.sounds.forEach { sound ->
            val pcm = SoundEffectPlayer.synthesizePcm(sound.id)
            assertTrue(pcm.size > 4_000, "${sound.id} waveform too short: ${pcm.size}")
            val peak = pcm.maxOf { abs(it.toInt()) }
            assertTrue(peak > 1_000, "${sound.id} waveform appears silent (peak=$peak)")
            assertTrue(peak <= 9_000, "${sound.id} exceeds the reward sound level")
            assertEquals(0, pcm.last().toInt())
            waveforms[sound.id] = pcm
        }

        // Verify all 5 sounds produce distinct waveforms rather than falling back to the same tone
        val signatures = waveforms.values.map { it.take(500) }.toSet()
        assertTrue(signatures.size == RewardCatalog.sounds.size, "Expected all 5 catalog sounds to be distinct")
    }
}
