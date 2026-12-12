package com.studybuddy.core.ui.animation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.studybuddy.core.ui.components.drawFivePointStar
import com.studybuddy.core.ui.components.drawLightningBolt
import com.studybuddy.core.ui.components.drawMiniHeart
import com.studybuddy.core.ui.components.drawStylizedMapleLeaf
import com.studybuddy.core.ui.sound.SoundEffectPlayer
import com.studybuddy.core.ui.theme.LocalSelectedEffect
import com.studybuddy.core.ui.theme.LocalSelectedSound
import com.studybuddy.core.ui.theme.LocalSoundEnabled
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private const val PARTICLE_COUNT = 58
private const val CELEBRATION_DURATION_MS = 1_650

private val ConfettiColors = listOf(
    Color(0xFFFF6B6B),
    Color(0xFFFFD93D),
    Color(0xFF6BCB77),
    Color(0xFF4D96FF),
    Color(0xFFFF6BD6),
    Color(0xFFAB46D2),
)

private val StarColors = listOf(
    Color(0xFFFFD700),
    Color(0xFFFFA000),
    Color(0xFFFFF176),
    Color(0xFFFFCA28),
)

private val MapleColors = listOf(
    Color(0xFFD32F2F),
    Color(0xFFE65100),
    Color(0xFFF9A825),
    Color(0xFFC62828),
    Color(0xFFFF7043),
)

private val UnicornColors = listOf(
    Color(0xFFFF80AB),
    Color(0xFFEA80FC),
    Color(0xFF84FFFF),
    Color(0xFFFFE57F),
    Color(0xFFB9F6CA),
)

private val DragonColors = listOf(
    Color(0xFFFF1744),
    Color(0xFFFF6D00),
    Color(0xFFFFAB00),
    Color(0xFFFFEA00),
)

private val RainbowBands = listOf(
    Color(0xFFFF595E),
    Color(0xFFFF924C),
    Color(0xFFFFCA3A),
    Color(0xFF8AC926),
    Color(0xFF1982C4),
    Color(0xFF6A4C93),
)

private val FireworkBursts = listOf(
    Triple(Offset(0.26f, 0.30f), 0.00f, Color(0xFFFF5252)),
    Triple(Offset(0.74f, 0.26f), 0.16f, Color(0xFF40C4FF)),
    Triple(Offset(0.50f, 0.44f), 0.30f, Color(0xFFFFD740)),
    Triple(Offset(0.28f, 0.62f), 0.44f, Color(0xFFE040FB)),
    Triple(Offset(0.76f, 0.58f), 0.52f, Color(0xFF69F0AE)),
)
private val RockstarRings = listOf(Color(0xFF00E5FF), Color(0xFFFF4081), Color(0xFFFFEA00))

/** Brief entrance and trailing fade while particles keep travelling. */
internal fun celebrationAlpha(t: Float): Float = minOf(t / 0.08f, (1f - t) / 0.27f).coerceIn(0f, 1f)

private fun fall(t: Float): Float = t * (0.48f + t * 0.52f)

private fun rise(t: Float): Float = t * (1.54f - t * 0.54f)

private data class CelebrationParticle(
    val x: Float,
    val startY: Float,
    val size: Float,
    val aspect: Float,
    val colorIndex: Int,
    val speed: Float,
    val drift: Float,
    val rotationSpeed: Float,
    val initialRotation: Float,
    val seed: Float,
)

private fun createParticles(random: Random): List<CelebrationParticle> = List(PARTICLE_COUNT) {
    CelebrationParticle(
        x = random.nextFloat(),
        startY = random.nextFloat() * -0.35f,
        size = 7f + random.nextFloat() * 11f,
        aspect = 0.5f + random.nextFloat() * 0.45f,
        colorIndex = random.nextInt(12),
        speed = 0.65f + random.nextFloat() * 0.65f,
        drift = (random.nextFloat() - 0.5f) * 0.18f,
        rotationSpeed = 160f + random.nextFloat() * 320f,
        initialRotation = random.nextFloat() * 360f,
        seed = random.nextFloat(),
    )
}

/**
 * Full-screen celebration overlay rendering whichever of the 9 catalog celebration effects
 * is active (defaulting to [LocalSelectedEffect]) and optionally playing the active reward
 * sound effect (respecting [LocalSoundEnabled]).
 */
@Composable
fun CelebrationOverlay(
    visible: Boolean,
    modifier: Modifier = Modifier,
    effectId: String = LocalSelectedEffect.current,
    soundId: String? = LocalSelectedSound.current,
    playSound: Boolean = true,
    onDismiss: () -> Unit = {},
) {
    if (!visible) return

    val reducedMotion = isReducedMotionEnabled()
    val soundEnabled = LocalSoundEnabled.current
    val onFinished by rememberUpdatedState(onDismiss)
    var finished by remember(effectId) { mutableStateOf(false) }
    if (finished) return
    val progress = remember(effectId, reducedMotion) { Animatable(0f) }

    LaunchedEffect(effectId) {
        if (playSound && soundEnabled && !soundId.isNullOrBlank()) {
            SoundEffectPlayer.play(soundId)
        }
    }
    LaunchedEffect(effectId, reducedMotion) {
        if (reducedMotion) {
            kotlinx.coroutines.delay(800)
        } else {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = CELEBRATION_DURATION_MS, easing = LinearEasing),
            )
        }
        finished = true
        onFinished()
    }

    if (reducedMotion) return

    val scheme = MaterialTheme.colorScheme
    val palette = remember(scheme) { ConfettiColors + listOf(scheme.primary, scheme.secondary, scheme.tertiary) }
    val particles = remember(effectId) { createParticles(Random) }
    Canvas(modifier = modifier.fillMaxSize()) {
        val t = progress.value
        val alpha = celebrationAlpha(t)

        when (effectId) {
            "effect_stars" -> drawStarShower(particles, fall(t), alpha)
            "effect_fireworks" -> drawFireworksShow(t, alpha)
            "effect_rainbow" -> drawRainbowBurst(particles, rise(t), alpha)
            "effect_maple_storm" -> drawMapleStorm(particles, fall(t), alpha)
            "effect_rockstar" -> drawRockstarBurst(particles, rise(t), alpha)
            "effect_champion" -> drawChampionVictory(particles, rise(t), alpha)
            "effect_unicorn" -> drawUnicornDance(particles, rise(t), alpha)
            "effect_dragon" -> drawDragonFire(particles, rise(t), alpha)
            else -> drawConfettiShower(particles, fall(t), alpha, palette)
        }
    }
}

private fun DrawScope.drawConfettiShower(
    particles: List<CelebrationParticle>,
    t: Float,
    alpha: Float,
    palette: List<Color>,
) {
    particles.forEach { p ->
        val flutter = sin(t * 13f + p.seed * 6f)
        val px = (p.x + p.drift * t + flutter * 0.025f) * size.width
        val py = (p.startY + p.speed * t * 1.15f) * size.height
        if (py > -30f && py < size.height + 30f) {
            val w = p.size.dp.toPx() * (0.52f + flutter * 0.25f)
            val h = w * p.aspect
            val wobble = sin(t * 6f + p.initialRotation) * 28f
            rotate(degrees = p.initialRotation + p.rotationSpeed * t + wobble, pivot = Offset(px, py)) {
                drawRoundRect(
                    color = palette[p.colorIndex % palette.size].copy(alpha = alpha),
                    topLeft = Offset(px - w / 2f, py - h / 2f),
                    size = Size(w, h),
                    cornerRadius = CornerRadius(2.dp.toPx()),
                )
            }
        }
    }
}

private fun DrawScope.drawStarShower(
    particles: List<CelebrationParticle>,
    t: Float,
    alpha: Float,
) {
    particles.forEach { p ->
        val px = (p.x + p.drift * t) * size.width
        val py = (p.startY + p.speed * t * 1.2f) * size.height
        if (py > -40f && py < size.height + 40f) {
            val r = p.size.dp.toPx() * (0.80f + sin(t * 12f + p.seed * 6f) * 0.20f)
            rotate(degrees = p.initialRotation + p.rotationSpeed * 0.5f * t, pivot = Offset(px, py)) {
                drawFivePointStar(
                    center = Offset(px, py),
                    outerRadius = r,
                    color = StarColors[p.colorIndex % StarColors.size].copy(alpha = alpha),
                )
            }
        }
    }
}

private fun DrawScope.drawFireworksShow(
    t: Float,
    alpha: Float,
) {
    val maxR = minOf(size.width, size.height) * 0.24f
    FireworkBursts.forEach { (normCenter, startT, baseColor) ->
        val local = ((t - startT) / 0.55f).coerceIn(0f, 1f)
        if (local > 0f && local < 1f) {
            val center = Offset(size.width * normCenter.x, size.height * normCenter.y)
            val burstAlpha = sin(local * PI).toFloat().coerceIn(0f, 1f) * alpha
            val radius = maxR * (0.08f + rise(local) * 0.92f)
            val sparkCount = 14
            for (i in 0 until sparkCount) {
                val angle = i * (2.0 * PI / sparkCount)
                val inner = radius * 0.45f
                val gravity = local * local * maxR * 0.25f
                val start = Offset(
                    center.x + (cos(angle) * inner).toFloat(),
                    center.y + (sin(angle) * inner).toFloat() + gravity * 0.4f,
                )
                val end = Offset(
                    center.x + (cos(angle) * radius).toFloat(),
                    center.y + (sin(angle) * radius).toFloat() + gravity,
                )
                drawLine(
                    color = baseColor.copy(alpha = burstAlpha),
                    start = start,
                    end = end,
                    strokeWidth = 3.5.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                drawCircle(
                    color = Color.White.copy(alpha = burstAlpha * 0.9f),
                    radius = 2.5.dp.toPx(),
                    center = end,
                )
            }
        }
    }
}

private fun DrawScope.drawRainbowBurst(
    particles: List<CelebrationParticle>,
    t: Float,
    alpha: Float,
) {
    val sweep = (t * 1.4f).coerceAtMost(1f) * 180f
    val arcCenter = Offset(size.width * 0.5f, size.height * 0.68f)
    val outerRadius = minOf(size.width, size.height) * 0.46f
    val strokeW = minOf(size.width, size.height) * 0.032f

    RainbowBands.forEachIndexed { idx, color ->
        val r = outerRadius - idx * strokeW
        if (r > 0f) {
            drawArc(
                color = color.copy(alpha = alpha * 0.72f),
                startAngle = 180f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = Offset(arcCenter.x - r, arcCenter.y - r),
                size = Size(r * 2f, r * 2f),
                style = Stroke(width = strokeW, cap = StrokeCap.Round),
            )
        }
    }
    repeat(30) { index ->
        val p = particles[index]
        val px = p.x * size.width
        val py = (0.78f - p.speed * t * 0.65f) * size.height
        val color = RainbowBands[p.colorIndex % RainbowBands.size]
        drawFivePointStar(
            center = Offset(px, py),
            outerRadius = p.size.dp.toPx() * 0.6f,
            color = color.copy(alpha = alpha * 0.85f),
        )
    }
}

private fun DrawScope.drawMapleStorm(
    particles: List<CelebrationParticle>,
    t: Float,
    alpha: Float,
) {
    particles.forEach { p ->
        val sway = sin((t * 4.5 + p.seed * 6.0) * PI).toFloat() * 0.08f
        val px = (p.x + p.drift * 1.8f * t + sway) * size.width
        val py = (p.startY + p.speed * t * 1.15f) * size.height
        if (py > -40f && py < size.height + 40f) {
            drawStylizedMapleLeaf(
                center = Offset(px, py),
                radius = p.size.dp.toPx() * 1.05f,
                color = MapleColors[p.colorIndex % MapleColors.size].copy(alpha = alpha),
                rotationDeg = p.initialRotation + p.rotationSpeed * 0.7f * t,
            )
        }
    }
}

private fun DrawScope.drawRockstarBurst(
    particles: List<CelebrationParticle>,
    t: Float,
    alpha: Float,
) {
    val center = Offset(size.width * 0.5f, size.height * 0.46f)
    val maxR = minOf(size.width, size.height) * 0.45f
    RockstarRings.forEachIndexed { idx, color ->
        val ringT = (t * 1.3f - idx * 0.14f).coerceIn(0f, 1f)
        if (ringT > 0f) {
            drawCircle(
                color = color.copy(alpha = (1f - ringT) * alpha * 0.75f),
                radius = maxR * ringT,
                center = center,
                style = Stroke(width = 4.dp.toPx()),
            )
        }
    }
    repeat(28) { idx ->
        val p = particles[idx]
        val angle = idx * (2.0 * PI / 28.0)
        val dist = maxR * (0.12f + t * (0.65f + p.seed * 0.55f))
        val cx = center.x + (cos(angle) * dist).toFloat()
        val cy = center.y + (sin(angle) * dist).toFloat()
        if (idx % 2 == 0) {
            drawLightningBolt(
                center = Offset(cx, cy),
                height = p.size.dp.toPx() * 1.6f,
                color = Color(0xFFFFEA00).copy(alpha = alpha),
            )
        } else {
            drawFivePointStar(
                center = Offset(cx, cy),
                outerRadius = p.size.dp.toPx() * 0.85f,
                color = if (idx % 3 == 0) {
                    Color(
                        0xFFFF4081,
                    ).copy(alpha = alpha)
                } else {
                    Color(0xFF00E5FF).copy(alpha = alpha)
                },
            )
        }
    }
}

private fun DrawScope.drawChampionVictory(
    particles: List<CelebrationParticle>,
    t: Float,
    alpha: Float,
) {
    val center = Offset(size.width * 0.5f, size.height * 0.45f)
    val maxR = minOf(size.width, size.height) * 0.48f
    // Radiant golden trophy rays
    for (i in 0 until 12) {
        val angle = (i * 30f + t * 40f) * (PI / 180.0)
        val inner = maxR * 0.20f
        val outer = maxR * (0.45f + t * 0.55f)
        drawLine(
            color = Color(0xFFFFD700).copy(alpha = alpha * 0.45f),
            start = Offset(center.x + (cos(angle) * inner).toFloat(), center.y + (sin(angle) * inner).toFloat()),
            end = Offset(center.x + (cos(angle) * outer).toFloat(), center.y + (sin(angle) * outer).toFloat()),
            strokeWidth = 5.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
    // Ascending golden victory stars & sparkles
    particles.forEach { p ->
        val px = (p.x + p.drift * t) * size.width
        val py = (1.08f - p.speed * t * 1.15f) * size.height
        if (py > -30f && py < size.height + 30f) {
            drawFivePointStar(
                center = Offset(px, py),
                outerRadius = p.size.dp.toPx() * 0.8f,
                color = StarColors[p.colorIndex % StarColors.size].copy(alpha = alpha),
            )
        }
    }
}

private fun DrawScope.drawUnicornDance(
    particles: List<CelebrationParticle>,
    t: Float,
    alpha: Float,
) {
    particles.forEachIndexed { idx, p ->
        val sway = sin((t * 4.0 + p.seed * 6.0) * PI).toFloat() * 0.06f
        val px = (p.x + sway) * size.width
        val py = (1.10f - p.speed * t * 1.15f) * size.height
        if (py > -30f && py < size.height + 30f) {
            val color = UnicornColors[p.colorIndex % UnicornColors.size].copy(alpha = alpha)
            if (idx % 2 == 0) {
                drawMiniHeart(Offset(px, py), p.size.dp.toPx() * 0.85f, color)
            } else {
                drawFivePointStar(Offset(px, py), p.size.dp.toPx() * 0.80f, color)
            }
        }
    }
}

private fun DrawScope.drawDragonFire(
    particles: List<CelebrationParticle>,
    t: Float,
    alpha: Float,
) {
    // Blazing warm fire glow from the bottom
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                Color(0xFFFF6D00).copy(alpha = alpha * 0.22f * sin(t * PI).toFloat()),
                Color(0xFFFF1744).copy(alpha = alpha * 0.36f * sin(t * PI).toFloat()),
            ),
            startY = size.height * 0.45f,
            endY = size.height,
        ),
    )
    particles.forEach { p ->
        val swirl = sin((t * 6.0 + p.seed * 8.0) * PI).toFloat() * 0.045f
        val px = (p.x + swirl) * size.width
        val py = (1.06f - p.speed * t * 1.25f) * size.height
        if (py > -30f && py < size.height + 30f) {
            val r = p.size.dp.toPx() * (0.95f - t * 0.35f).coerceAtLeast(0.3f)
            val color = DragonColors[p.colorIndex % DragonColors.size]
            drawCircle(
                color = color.copy(alpha = alpha * 0.90f),
                radius = r,
                center = Offset(px, py),
            )
            drawCircle(
                color = Color(0xFFFFF59D).copy(alpha = alpha * 0.70f),
                radius = r * 0.45f,
                center = Offset(px, py - r * 0.15f),
            )
        }
    }
}
