package com.studybuddy.core.ui.avatar

import com.studybuddy.core.ui.components.CompanionMood
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/** One shared clock keeps the hat, ears, face and footfalls in phase without layout animation. */
internal data class Pose(
    val breath: Float = 0f,
    val blink: Float = 0f,
    val swing: Float = 0f,
    val step: Float = 0f,
    val jump: Float = 0f,
    val press: Float = 0f,
    val tilt: Float = 0f,
    val wave: Float = 0f,
    val happy: Boolean = false,
    val glance: Float = 0f,
)

internal object AvatarAnimator {
    fun pose(
        seconds: Float,
        reaction: Float,
        mood: CompanionMood,
        walking: Boolean,
    ): Pose {
        val happy = mood == CompanionMood.CHEERING || mood == CompanionMood.VICTORY ||
            mood == CompanionMood.STREAK_FIRE
        if (seconds < 0f) return Pose(happy = happy)

        // Periods divide the 12-second seamless loop. Only feedback triggers the jump.
        val cycle = (2 * PI * seconds).toFloat()
        val step = if (walking) sin(cycle * 2) else 0f
        val pulse = sin(reaction * PI.toFloat()).coerceAtLeast(0f)
        val hop = ((reaction - 0.17f) / 0.60f).coerceIn(0f, 1f)
        val nod = mood == CompanionMood.ENCOURAGING
        val jump = if (nod) 0f else 4 * hop * (1 - hop)
        val press = if (reaction < 0.17f) {
            sin(reaction * PI.toFloat() / 0.17f)
        } else {
            sin(((reaction - 0.77f) / 0.23f).coerceIn(0f, 1f) * PI.toFloat())
        }
        return Pose(
            breath = sin(cycle / 3f),
            blink = (1f - abs(seconds % 4 - 2.6f) / 0.11f).coerceAtLeast(0f),
            swing = sin(cycle / 2 + 0.2f),
            step = step,
            jump = jump * (if (happy) 10f else 5f) + 3f * abs(step),
            press = press * (if (nod) 0.015f else 0.05f),
            tilt = if (nod) -5f * pulse else 3f * pulse + step,
            wave = pulse * (if (nod) 0.25f else 1f),
            happy = happy,
            glance = if (walking) 0f else (sin(cycle / 6f) - 0.75f).coerceAtLeast(0f) * 6f,
        )
    }
}
