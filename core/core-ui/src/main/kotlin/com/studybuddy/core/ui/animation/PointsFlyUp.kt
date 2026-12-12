package com.studybuddy.core.ui.animation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.studybuddy.core.ui.theme.PointsGold
import com.studybuddy.core.ui.theme.TEXT_MIN_RATIO
import com.studybuddy.core.ui.theme.ensureContrastWith

@Composable
fun PointsFlyUp(
    points: Int,
    modifier: Modifier = Modifier,
    onAnimationEnd: () -> Unit = {},
) {
    val reducedMotion = isReducedMotionEnabled()
    val progress = remember(points, reducedMotion) { Animatable(0f) }
    val surface = MaterialTheme.colorScheme.surface
    val textColor = remember(surface) { PointsGold.ensureContrastWith(surface, TEXT_MIN_RATIO) }

    LaunchedEffect(points, reducedMotion) {
        if (reducedMotion) {
            kotlinx.coroutines.delay(800)
        } else {
            progress.animateTo(1f, tween(durationMillis = 900))
        }
        onAnimationEnd()
    }

    Text(
        text = "+$points",
        style = MaterialTheme.typography.headlineSmall,
        color = textColor,
        modifier = modifier.graphicsLayer {
            val t = progress.value
            translationY = -64.dp.toPx() * t
            alpha = ((1f - t) / 0.20f).coerceIn(0f, 1f)
        },
    )
}
