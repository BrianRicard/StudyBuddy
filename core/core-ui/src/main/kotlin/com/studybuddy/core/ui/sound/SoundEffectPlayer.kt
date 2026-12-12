package com.studybuddy.core.ui.sound

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.SystemClock
import com.studybuddy.core.common.audio.LessonAudio
import com.studybuddy.core.domain.model.RewardCatalog
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

/**
 * Lightweight synthesized PCM audio player for all 5 catalog celebration sounds
 * (`sound_chime`, `sound_goose`, `sound_musical`, `sound_fanfare`, `sound_arcade`).
 *
 * Uses Android's [AudioTrack] with pure-Kotlin waveform synthesis so zero external
 * audio binaries are required and playback never blocks the UI thread.
 */
object SoundEffectPlayer {

    private const val SAMPLE_RATE = 22_050
    private const val TWO_PI = 2.0 * PI
    private const val MAX_AMP = 20_000.0
    private const val RELEASE_PADDING_MS = 120L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val policy = SoundPolicy()
    private var playback: Job? = null
    private val samples = lazy {
        buildMap {
            SoundCue.entries.forEach { put(it.name, it.synthesize(SAMPLE_RATE)) }
            RewardCatalog.sounds.forEach { put(it.id, synthesizePcm(it.id)) }
        }
    }

    /** Muting, pausing the app or starting a lesson prompt also silences the current clip. */
    @Synchronized
    fun setEnabled(enabled: Boolean) {
        if (enabled == policy.enabled) return
        policy.enabled = enabled
        if (enabled && !samples.isInitialized()) {
            scope.launch { samples.value }
        } else if (!enabled) {
            playback?.cancel()
        }
    }

    fun play(cue: SoundCue) = playClip(cue.name, isReward = false)

    fun play(soundId: String) = playClip(soundId, isReward = true)

    @Synchronized
    private fun playClip(
        key: String,
        isReward: Boolean,
    ) {
        if (LessonAudio.active.value || !policy.accept(key, isReward, SystemClock.elapsedRealtime())) return
        val previous = playback
        previous?.cancel()
        playback = scope.launch {
            previous?.join()
            // Some devices may not have a usable audio output. Feedback is always optional.
            runCatching {
                val bank = samples.value
                playSamples(bank[key] ?: bank.getValue("sound_chime"))
            }
        }
    }

    /**
     * Generates a 16-bit mono PCM waveform at [SAMPLE_RATE] Hz for any catalog sound ID.
     * Public/internal so unit tests can verify every catalog sound produces non-silent audio.
     */
    fun synthesizePcm(soundId: String): ShortArray {
        val clip = when (soundId) {
            "sound_goose" -> synthesizeGooseHonk()
            "sound_musical" -> synthesizeMusicalArpeggio()
            "sound_fanfare" -> synthesizeFanfare()
            "sound_arcade" -> synthesizeArcadeJingle()
            else -> synthesizeChime()
        }
        // Leave headroom, avoid sudden volume jumps in the shop and close the tail at zero.
        val peak = clip.maxOf { abs(it.toInt()) }.coerceAtLeast(1)
        val gain = (9_000f / peak).coerceAtMost(1f)
        val release = SAMPLE_RATE * 0.04f
        for (i in clip.indices) {
            val envelope = ((clip.lastIndex - i) / release).coerceAtMost(1f)
            clip[i] = (clip[i] * gain * envelope).toInt().toShort()
        }
        return clip
    }

    private suspend fun playSamples(samples: ShortArray) {
        val byteCount = samples.size * Short.SIZE_BYTES
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setBufferSizeInBytes(byteCount)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        try {
            track.write(samples, 0, samples.size)
            currentCoroutineContext().ensureActive()
            if (LessonAudio.active.value) return
            track.play()
            val durationMs = (samples.size * 1000L) / SAMPLE_RATE + RELEASE_PADDING_MS
            delay(durationMs)
        } finally {
            runCatching { track.stop() }
            track.release()
        }
    }

    /** Gentle crystalline bell chime (C6 + E6 + G6 shimmer). */
    private fun synthesizeChime(): ShortArray {
        val totalSamples = (SAMPLE_RATE * 0.65).toInt()
        return ShortArray(totalSamples) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val env1 = attackDecay(t, attack = 0.008, decay = 5.5)
            val env2 = if (t >= 0.11) attackDecay(t - 0.11, attack = 0.008, decay = 4.8) else 0.0
            val tone1 = (
                sin(TWO_PI * 1046.50 * t) * 0.65 +
                    sin(TWO_PI * 2093.00 * t) * 0.25 +
                    sin(TWO_PI * 3139.50 * t) * 0.10
                ) * env1
            val tone2 = (
                sin(TWO_PI * 1567.98 * t) * 0.70 +
                    sin(TWO_PI * 3135.96 * t) * 0.30
                ) * env2
            ((tone1 + tone2 * 0.8) * MAX_AMP * 0.65).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
    }

    /** Playful Canadian goose double-honk with nasal formant harmonics. */
    private fun synthesizeGooseHonk(): ShortArray {
        val totalSamples = (SAMPLE_RATE * 0.62).toInt()
        return ShortArray(totalSamples) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val signal = when {
                t < 0.22 -> honkBurst(t, duration = 0.22, fStart = 320.0, fEnd = 245.0)
                t in 0.28..0.56 -> honkBurst(t - 0.28, duration = 0.28, fStart = 350.0, fEnd = 260.0)
                else -> 0.0
            }
            (signal * MAX_AMP * 0.72).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    private fun honkBurst(
        localT: Double,
        duration: Double,
        fStart: Double,
        fEnd: Double,
    ): Double {
        val norm = (localT / duration).coerceIn(0.0, 1.0)
        val freq = fStart + (fEnd - fStart) * norm
        val env = sin(PI * norm) * exp(-localT * 1.4)
        // Nasal harmonic stack mimicking a friendly cartoon honk
        val wave = sin(TWO_PI * freq * localT) * 0.45 +
            sin(TWO_PI * freq * 2.0 * localT) * 0.35 +
            sin(TWO_PI * freq * 3.0 * localT) * 0.28 +
            sin(TWO_PI * freq * 4.0 * localT) * 0.14
        return (wave / 1.22) * env
    }

    /** Bright cheerful major arpeggio: C5 -> E5 -> G5 -> C6. */
    private fun synthesizeMusicalArpeggio(): ShortArray {
        val notes = doubleArrayOf(523.25, 659.25, 783.99, 1046.50)
        val stepSec = 0.115
        val totalSec = stepSec * notes.size + 0.32
        val totalSamples = (SAMPLE_RATE * totalSec).toInt()
        return ShortArray(totalSamples) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            var sum = 0.0
            for (n in notes.indices) {
                val start = n * stepSec
                if (t >= start) {
                    val lt = t - start
                    val decay = if (n == notes.lastIndex) 4.2 else 8.0
                    val env = attackDecay(lt, attack = 0.006, decay = decay)
                    val f = notes[n]
                    sum += (sin(TWO_PI * f * lt) * 0.75 + sin(TWO_PI * f * 2.0 * lt) * 0.25) * env
                }
            }
            (sum * MAX_AMP * 0.55).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    /** Triumphant trumpet-like victory fanfare: G4 - C5 - E5 - G5! */
    private fun synthesizeFanfare(): ShortArray {
        val events = listOf(
            Triple(0.00, 0.11, 392.00),
            Triple(0.12, 0.11, 523.25),
            Triple(0.24, 0.11, 659.25),
            Triple(0.36, 0.44, 783.99),
        )
        val totalSamples = (SAMPLE_RATE * 0.85).toInt()
        return ShortArray(totalSamples) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            var sum = 0.0
            for ((start, dur, freq) in events) {
                if (t >= start && t <= start + dur) {
                    val lt = t - start
                    val release = if (lt > dur - 0.06) ((dur - lt) / 0.06).coerceAtLeast(0.0) else 1.0
                    val attack = (lt / 0.015).coerceAtMost(1.0)
                    val env = attack * release
                    val brass = sin(TWO_PI * freq * lt) * 0.55 +
                        sin(TWO_PI * freq * 2.0 * lt) * 0.28 +
                        sin(TWO_PI * freq * 3.0 * lt) * 0.14 +
                        sin(TWO_PI * freq * 4.0 * lt) * 0.06
                    sum += brass * env
                }
            }
            (sum * MAX_AMP * 0.65).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    /** Three odd harmonics suggest a retro square wave without harsh high-frequency aliases. */
    private fun synthesizeArcadeJingle(): ShortArray {
        val freqs = doubleArrayOf(659.25, 783.99, 1318.51, 1046.50, 1174.66, 1567.98)
        val stepSec = 0.075
        val totalSamples = (SAMPLE_RATE * (freqs.size * stepSec + 0.08)).toInt()
        return ShortArray(totalSamples) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val idx = (t / stepSec).toInt()
            val sample = if (idx in freqs.indices) {
                val lt = t - idx * stepSec
                val phase = TWO_PI * freqs[idx] * lt
                val env = attackDecay(lt, attack = 0.003, decay = 6.0) *
                    ((stepSec - lt) / 0.012).coerceIn(0.0, 1.0)
                (sin(phase) + sin(3 * phase) / 3 + sin(5 * phase) / 5) * env * 0.45
            } else {
                0.0
            }
            (sample * MAX_AMP).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    private fun attackDecay(
        t: Double,
        attack: Double,
        decay: Double,
    ): Double {
        if (t < 0.0) return 0.0
        val a = (t / attack).coerceAtMost(1.0)
        return a * exp(-t * decay)
    }
}
