package com.studybuddy.core.ui.sound

import com.studybuddy.core.domain.model.RewardCatalog
import kotlin.math.abs
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SoundEffectPlayerTest {

    @Test
    fun `every catalog sound synthesizes non-empty non-silent audio`() {
        val waveforms = mutableMapOf<String, ShortArray>()
        RewardCatalog.sounds.forEach { sound ->
            val pcm = SoundEffectPlayer.synthesizePcm(sound.id)
            assertTrue(pcm.size > 4_000, "${sound.id} waveform too short: ${pcm.size}")
            val peak = pcm.maxOf { abs(it.toInt()) }
            assertTrue(peak > 1_000, "${sound.id} waveform appears silent (peak=$peak)")
            waveforms[sound.id] = pcm
        }

        // Verify all 5 sounds produce distinct waveforms rather than falling back to the same tone
        val signatures = waveforms.values.map { it.take(500) }.toSet()
        assertTrue(signatures.size == RewardCatalog.sounds.size, "Expected all 5 catalog sounds to be distinct")
    }
}
