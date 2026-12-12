package com.studybuddy.core.ui.sound

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/** Short, pitched feedback. The longer celebration tunes remain selectable rewards. */
enum class SoundCue(
    private val notes: List<Double>,
    private val lengthMs: Int,
    private val gain: Double,
) {
    TAP(listOf(660.0), 65, 0.13),
    EQUIP(listOf(523.25, 784.0), 145, 0.18),
    CORRECT(listOf(659.25, 987.77), 215, 0.21),
    RETRY(listOf(392.0, 349.23), 190, 0.13),
    PURCHASE(listOf(523.25, 659.25, 784.0, 1046.50), 335, 0.23),
    ;

    // A soft mallet attack, a hint of the octave, and a short release to avoid clicks.
    internal fun synthesize(sampleRate: Int): ShortArray {
        val duration = lengthMs / 1000.0
        val step = duration / (notes.size + 0.6)
        return ShortArray(sampleRate * lengthMs / 1000) { i ->
            val t = i.toDouble() / sampleRate
            val release = ((duration - t) / 0.025).coerceAtMost(1.0)
            var sum = 0.0
            notes.forEachIndexed { index, frequency ->
                val age = t - index * step
                if (age >= 0.0) {
                    val phase = 2.0 * PI * frequency * age
                    val envelope = (age / 0.005).coerceAtMost(1.0) * exp(-age * 1.9 / step)
                    sum += (sin(phase) + 0.15 * sin(2 * phase)) * envelope
                }
            }
            (sum * release * gain * Short.MAX_VALUE).toInt().toShort()
        }
    }
}

/** Coalesce rapid taps and let a celebration take precedence over routine feedback. */
internal class SoundPolicy {
    private var lastKey: String? = null
    private var lastTimeMs = 0L
    private var rewardUntilMs = 0L
    var enabled = false
        set(value) {
            field = value
            if (!value) {
                lastKey = null
                rewardUntilMs = 0L
            }
        }

    fun accept(
        key: String,
        isReward: Boolean,
        nowMs: Long,
    ): Boolean {
        if (!enabled || (!isReward && nowMs < rewardUntilMs)) return false
        val minInterval = if (isReward) 350L else 90L
        if (key == lastKey && nowMs - lastTimeMs < minInterval) return false
        lastKey = key
        lastTimeMs = nowMs
        if (isReward) rewardUntilMs = nowMs + 850L
        return true
    }
}
