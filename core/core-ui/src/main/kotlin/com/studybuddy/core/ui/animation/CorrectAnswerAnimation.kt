package com.studybuddy.core.ui.animation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.studybuddy.core.ui.sound.SoundCue
import com.studybuddy.core.ui.sound.SoundEffectPlayer
import com.studybuddy.core.ui.theme.CorrectGreen

@Composable
fun CorrectAnswerAnimation(
    isCorrect: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val reducedMotion = isReducedMotionEnabled()

    val pop = remember { Animatable(1f) }
    LaunchedEffect(isCorrect) {
        if (isCorrect) SoundEffectPlayer.play(SoundCue.CORRECT)
    }
    LaunchedEffect(isCorrect, reducedMotion) {
        pop.snapTo(1f)
        if (isCorrect && !reducedMotion) {
            pop.animateTo(1.038f, tween(95))
            pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
        }
    }

    val bgColor by animateColorAsState(
        targetValue = if (isCorrect) {
            CorrectGreen.copy(alpha = 0.1f)
        } else {
            androidx.compose.ui.graphics.Color.Transparent
        },
        label = "correctBg",
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pop.value
                scaleY = pop.value
            }
            .background(bgColor, RoundedCornerShape(16.dp)),
    ) {
        content()
    }
}
