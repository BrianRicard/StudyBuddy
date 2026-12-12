package com.studybuddy.core.ui.modifier

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.studybuddy.core.ui.animation.isReducedMotionEnabled
import com.studybuddy.core.ui.sound.SoundCue
import com.studybuddy.core.ui.sound.SoundEffectPlayer

fun Modifier.shake(trigger: Boolean): Modifier = shake(eventKey = 1, active = trigger)

/**
 * Event-keyed variant: shakes whenever [eventKey] changes while [active] is
 * true, so repeated triggers on the same element (same boolean state) still
 * animate every time.
 */
fun Modifier.shake(
    eventKey: Int,
    active: Boolean,
): Modifier = composed {
    val reducedMotion = isReducedMotionEnabled()
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(eventKey, active) {
        if (active && eventKey > 0) SoundEffectPlayer.play(SoundCue.RETRY)
    }
    LaunchedEffect(eventKey, active, reducedMotion) {
        shakeOffset.snapTo(0f)
        if (active && eventKey > 0 && !reducedMotion) {
            shakeOffset.animateTo(
                0f,
                keyframes {
                    durationMillis = 260
                    -5f at 45
                    4f at 115
                    -2f at 180
                    1f at 225
                },
            )
        }
    }

    graphicsLayer { translationX = shakeOffset.value.dp.toPx() }
}
