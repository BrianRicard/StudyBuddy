package com.studybuddy.core.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.studybuddy.core.domain.model.AvatarConfig
import com.studybuddy.core.domain.model.RewardCatalog
import com.studybuddy.core.ui.animation.isReducedMotionEnabled
import com.studybuddy.core.ui.theme.LocalSelectedEffect
import com.studybuddy.core.ui.theme.LocalThemeConfig
import com.studybuddy.core.ui.theme.ThemeConfig
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Scenic themed stage uniting an avatar with the active [ThemeConfig] backdrop,
 * ambient [effectId] particles/aura, full headroom [AvatarComposite] (never clipped
 * by a circle), and the child's equipped achievement title ribbon.
 */
@Composable
fun ThemedAvatarStage(
    config: AvatarConfig,
    modifier: Modifier = Modifier,
    avatarSize: Dp = 148.dp,
    themeConfig: ThemeConfig = LocalThemeConfig.current,
    effectId: String = LocalSelectedEffect.current,
    showTitleBadge: Boolean = true,
    showAmbientEffect: Boolean = true,
    cornerRadius: Dp = 24.dp,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val borderColor = if (themeConfig == ThemeConfig.Galaxy) {
        Color(0xFF9D7BFF).copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    }

    Surface(
        modifier = modifier,
        shape = shape,
        border = BorderStroke(1.dp, borderColor),
        color = Color.Transparent,
    ) {
        Box(
            modifier = Modifier
                .clip(shape)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            ThemeBackdropCanvas(
                themeConfig = themeConfig,
                modifier = Modifier.matchParentSize(),
            )
            if (showAmbientEffect) {
                AvatarEffectLayer(
                    effectId = effectId,
                    modifier = Modifier.matchParentSize(),
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                AvatarComposite(
                    config = config,
                    size = avatarSize,
                    modifier = Modifier.drawBehind { drawPedestal(themeConfig) },
                )
                if (showTitleBadge && !config.equippedTitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    AvatarTitleBadge(
                        titleId = config.equippedTitle,
                        themeConfig = themeConfig,
                    )
                }
            }
        }
    }
}

/** Lit acrylic display stand under the fitting-room preview. */
private fun DrawScope.drawPedestal(theme: ThemeConfig) {
    val tint = when (theme) {
        ThemeConfig.Sunset -> Color(0xFFF79963)
        ThemeConfig.Ocean -> Color(0xFF37B5DE)
        ThemeConfig.Forest -> Color(0xFF44B39C)
        ThemeConfig.Arctic -> Color(0xFF87BCD8)
        ThemeConfig.Maple -> Color(0xFFDD584A)
        ThemeConfig.Candy -> Color(0xFFF179AC)
        ThemeConfig.Galaxy -> Color(0xFF9274EE)
    }
    val w = size.minDimension
    val top = Offset(center.x - w * 0.47f, center.y + w * 0.33f)
    val extent = Size(w * 0.94f, w * 0.145f)
    drawOval(Color(0x33411C4D), top.copy(y = top.y + w * 0.05f), extent)
    drawOval(tint, top.copy(y = top.y + w * 0.028f), extent)
    drawOval(Brush.verticalGradient(listOf(tint, Color.White), top.y, top.y + extent.height), top, extent)
    drawOval(Color.White.copy(alpha = 0.90f), top, extent, style = Stroke(w * 0.011f))
}

/**
 * Compact square themed portrait tile for HomeScreen so the avatar gets a scenic
 * theme backdrop and ambient effect with ZERO circular hat-chopping.
 */
@Composable
fun CompactThemedAvatarPortrait(
    config: AvatarConfig,
    modifier: Modifier = Modifier,
    avatarSize: Dp = 104.dp,
    themeConfig: ThemeConfig = LocalThemeConfig.current,
    effectId: String = LocalSelectedEffect.current,
    cornerRadius: Dp = 20.dp,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val borderColor = if (themeConfig == ThemeConfig.Galaxy) {
        Color(0xFF9D7BFF).copy(alpha = 0.55f)
    } else {
        Color.White.copy(alpha = 0.75f)
    }

    Surface(
        modifier = modifier,
        shape = shape,
        border = BorderStroke(1.5.dp, borderColor),
        shadowElevation = 2.dp,
        color = Color.Transparent,
    ) {
        Box(
            modifier = Modifier.clip(shape),
            contentAlignment = Alignment.Center,
        ) {
            ThemeBackdropCanvas(
                themeConfig = themeConfig,
                modifier = Modifier.matchParentSize(),
            )
            AvatarEffectLayer(
                effectId = effectId,
                modifier = Modifier.matchParentSize(),
            )
            AvatarComposite(
                config = config,
                size = avatarSize,
                modifier = Modifier.padding(4.dp),
            )
        }
    }
}

/**
 * Gleaming achievement title badge displaying the icon and name of [titleId]
 * from [RewardCatalog.titles]. Renders nothing when [titleId] is null or unknown.
 */
@Composable
fun AvatarTitleBadge(
    titleId: String?,
    modifier: Modifier = Modifier,
    themeConfig: ThemeConfig = LocalThemeConfig.current,
    compact: Boolean = false,
) {
    val titleItem = titleId?.let { id -> RewardCatalog.titles.firstOrNull { it.id == id } } ?: return
    val isDark = themeConfig == ThemeConfig.Galaxy
    val containerColor = if (isDark) {
        Color(0xFF282052).copy(alpha = 0.92f)
    } else {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
    }
    val borderColor = if (isDark) {
        Color(0xFFFBBF24).copy(alpha = 0.70f)
    } else {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.40f)
    }
    val textColor = if (isDark) {
        Color(0xFFFFF3C4)
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 8.dp else 12.dp,
                vertical = if (compact) 2.dp else 4.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(
                text = titleItem.icon,
                style = if (compact) {
                    MaterialTheme.typography.labelSmall
                } else {
                    MaterialTheme.typography.labelMedium
                },
            )
            Text(
                text = titleItem.name,
                style = if (compact) {
                    MaterialTheme.typography.labelSmall
                } else {
                    MaterialTheme.typography.labelMedium
                },
                fontWeight = FontWeight.Bold,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Scenic Theme preview banner used in the Rewards Shop Themes tab, optionally
 * placing the child's own [avatarConfig] inside the theme world!
 */
@Composable
fun ThemeScenicBanner(
    themeConfig: ThemeConfig,
    modifier: Modifier = Modifier,
    avatarConfig: AvatarConfig? = null,
    height: Dp = 88.dp,
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape),
        contentAlignment = Alignment.Center,
    ) {
        ThemeBackdropCanvas(
            themeConfig = themeConfig,
            modifier = Modifier.fillMaxSize(),
        )
        if (avatarConfig != null) {
            AvatarComposite(
                config = avatarConfig,
                size = height - 8.dp,
                showGroundShadow = true,
                animated = false,
            )
        }
    }
}

/**
 * Draws a bespoke storybook backdrop for every [ThemeConfig] so avatars feel rooted
 * inside each unlocked world.
 */
@Composable
fun ThemeBackdropCanvas(
    themeConfig: ThemeConfig,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        when (themeConfig) {
            ThemeConfig.Sunset -> drawSunsetBackdrop()
            ThemeConfig.Ocean -> drawOceanBackdrop()
            ThemeConfig.Forest -> drawForestBackdrop()
            ThemeConfig.Arctic -> drawArcticBackdrop()
            ThemeConfig.Maple -> drawMapleBackdrop()
            ThemeConfig.Candy -> drawCandyBackdrop()
            ThemeConfig.Galaxy -> drawGalaxyBackdrop()
        }
    }
}

/**
 * Subtle looping ambient particle/aura layer behind and around the avatar for all 9
 * catalog celebration effects. Renders a calm static frame when reduced motion is enabled.
 */
@Composable
fun AvatarEffectLayer(
    effectId: String,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = isReducedMotionEnabled()
    val animated = if (reducedMotion) {
        null
    } else {
        rememberInfiniteTransition(label = "avatarAmbientEffect").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = AMBIENT_LOOP_MS, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "ambientPhase",
        )
    }

    Canvas(modifier = modifier) {
        val phase = animated?.value ?: 0.25f
        when (effectId) {
            "effect_stars" -> drawAmbientStars(phase)
            "effect_fireworks" -> drawAmbientFireworks(phase)
            "effect_rainbow" -> drawAmbientRainbow(phase)
            "effect_maple_storm" -> drawAmbientMapleLeaves(phase)
            "effect_rockstar" -> drawAmbientRockstar(phase)
            "effect_champion" -> drawAmbientChampion(phase)
            "effect_unicorn" -> drawAmbientUnicorn(phase)
            "effect_dragon" -> drawAmbientDragon(phase)
            else -> drawAmbientConfetti(phase)
        }
    }
}

// region Theme Backdrops

private fun DrawScope.drawSunsetBackdrop() {
    val w = size.width
    val h = size.height
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFFFB07C), Color(0xFFFFD8A8), Color(0xFFFFEFE0)),
        ),
    )
    // Glowing golden sun
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFF4B8), Color(0xFFFFC168).copy(alpha = 0.55f), Color.Transparent),
            center = Offset(w * 0.78f, h * 0.28f),
            radius = minOf(w, h) * 0.42f,
        ),
        radius = minOf(w, h) * 0.42f,
        center = Offset(w * 0.78f, h * 0.28f),
    )
    drawCircle(
        color = Color(0xFFFFEC9E),
        radius = minOf(w, h) * 0.14f,
        center = Offset(w * 0.78f, h * 0.28f),
    )
    // Soft pastel clouds
    drawCloud(Offset(w * 0.22f, h * 0.24f), minOf(w, h) * 0.16f, Color.White.copy(alpha = 0.65f))
    drawCloud(Offset(w * 0.62f, h * 0.18f), minOf(w, h) * 0.11f, Color.White.copy(alpha = 0.50f))
    // Rolling warm hills
    drawHill(h * 0.76f, h * 0.10f, Color(0xFFF39C7B).copy(alpha = 0.45f), shift = 0.25f)
    drawHill(h * 0.84f, h * 0.08f, Color(0xFFE87A5D).copy(alpha = 0.35f), shift = 0.70f)
}

private fun DrawScope.drawOceanBackdrop() {
    val w = size.width
    val h = size.height
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF8FD3FE), Color(0xFFBAE6FD), Color(0xFF60A5FA)),
        ),
    )
    // Sunlit water shafts
    for (i in 0..2) {
        val x = w * (0.20f + i * 0.28f)
        val path = Path().apply {
            moveTo(x, 0f)
            lineTo(x + w * 0.10f, 0f)
            lineTo(x - w * 0.06f, h * 0.75f)
            lineTo(x - w * 0.14f, h * 0.75f)
            close()
        }
        drawPath(path, Color.White.copy(alpha = 0.16f))
    }
    // Layered gentle ocean waves
    drawWave(h * 0.74f, h * 0.045f, Color(0xFF38BDF8).copy(alpha = 0.55f), phaseOffset = 0.0f)
    drawWave(h * 0.83f, h * 0.040f, Color(0xFF0284C7).copy(alpha = 0.40f), phaseOffset = 1.6f)
    // Floating translucent bubbles
    val bubbles = listOf(
        Triple(0.14f, 0.32f, 0.032f),
        Triple(0.19f, 0.46f, 0.020f),
        Triple(0.84f, 0.26f, 0.036f),
        Triple(0.88f, 0.42f, 0.022f),
        Triple(0.76f, 0.56f, 0.018f),
    )
    bubbles.forEach { (bx, by, br) ->
        val r = minOf(w, h) * br
        drawCircle(Color.White.copy(alpha = 0.35f), radius = r, center = Offset(w * bx, h * by))
        drawCircle(
            Color.White.copy(alpha = 0.7f),
            radius = r * 0.35f,
            center = Offset(w * bx - r * 0.3f, h * by - r * 0.3f),
        )
    }
}

private fun DrawScope.drawForestBackdrop() {
    val w = size.width
    val h = size.height
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFC7F2D4), Color(0xFFE3F9E5), Color(0xFFA7E3B5)),
        ),
    )
    // Soft sun glow
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFF9C4).copy(alpha = 0.85f), Color.Transparent),
            center = Offset(w * 0.20f, h * 0.18f),
            radius = minOf(w, h) * 0.45f,
        ),
        radius = minOf(w, h) * 0.45f,
        center = Offset(w * 0.20f, h * 0.18f),
    )
    // Stylized pine trees along flanks
    drawPineTree(w * 0.10f, h * 0.78f, minOf(w, h) * 0.26f, Color(0xFF4CAF50).copy(alpha = 0.42f))
    drawPineTree(w * 0.22f, h * 0.80f, minOf(w, h) * 0.18f, Color(0xFF2E7D32).copy(alpha = 0.32f))
    drawPineTree(w * 0.89f, h * 0.78f, minOf(w, h) * 0.28f, Color(0xFF4CAF50).copy(alpha = 0.42f))
    drawPineTree(w * 0.78f, h * 0.81f, minOf(w, h) * 0.19f, Color(0xFF2E7D32).copy(alpha = 0.32f))
    // Rolling meadow floor
    drawHill(h * 0.80f, h * 0.08f, Color(0xFF66BB6A).copy(alpha = 0.45f), shift = 0.40f)
}

private fun DrawScope.drawArcticBackdrop() {
    val w = size.width
    val h = size.height
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFB3E5FC), Color(0xFFE0F7FA), Color(0xFFCCF2F4)),
        ),
    )
    // Shimmering aurora ribbons
    val auroraPath = Path().apply {
        moveTo(0f, h * 0.30f)
        cubicTo(w * 0.28f, h * 0.10f, w * 0.65f, h * 0.42f, w, h * 0.18f)
        lineTo(w, h * 0.34f)
        cubicTo(w * 0.65f, h * 0.54f, w * 0.28f, h * 0.24f, 0f, h * 0.42f)
        close()
    }
    drawPath(
        path = auroraPath,
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color(0xFF26C6DA).copy(alpha = 0.26f),
                Color(0xFF69F0AE).copy(alpha = 0.32f),
                Color(0xFFB388FF).copy(alpha = 0.25f),
            ),
        ),
    )
    // Snowy hills
    drawHill(h * 0.77f, h * 0.09f, Color.White.copy(alpha = 0.78f), shift = 0.25f)
    drawHill(h * 0.85f, h * 0.07f, Color(0xFFB2EBF2).copy(alpha = 0.60f), shift = 0.72f)
    // Crisp snow specks
    val flakes = listOf(
        Offset(0.14f, 0.20f),
        Offset(0.28f, 0.44f),
        Offset(0.74f, 0.22f),
        Offset(0.86f, 0.38f),
        Offset(0.62f, 0.15f),
        Offset(0.18f, 0.60f),
    )
    flakes.forEach { pt ->
        drawCircle(Color.White.copy(alpha = 0.85f), radius = minOf(w, h) * 0.016f, center = Offset(w * pt.x, h * pt.y))
    }
}

private fun DrawScope.drawMapleBackdrop() {
    val w = size.width
    val h = size.height
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFFFD180), Color(0xFFFFECB3), Color(0xFFFFCCBC)),
        ),
    )
    // Warm harvest sun glow
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFF8E1), Color(0xFFFFB74D).copy(alpha = 0.40f), Color.Transparent),
            center = Offset(w * 0.50f, h * 0.34f),
            radius = minOf(w, h) * 0.48f,
        ),
        radius = minOf(w, h) * 0.48f,
        center = Offset(w * 0.50f, h * 0.34f),
    )
    // Gentle autumn leaves on edges
    drawStylizedMapleLeaf(
        Offset(w * 0.14f, h * 0.26f),
        minOf(w, h) * 0.065f,
        Color(0xFFD32F2F).copy(alpha = 0.50f),
        -18f,
    )
    drawStylizedMapleLeaf(
        Offset(w * 0.86f, h * 0.22f),
        minOf(w, h) * 0.070f,
        Color(0xFFE65100).copy(alpha = 0.48f),
        22f,
    )
    drawStylizedMapleLeaf(
        Offset(w * 0.82f, h * 0.52f),
        minOf(w, h) * 0.050f,
        Color(0xFFF9A825).copy(alpha = 0.55f),
        -10f,
    )
    drawStylizedMapleLeaf(
        Offset(0.18f * w, 0.56f * h),
        minOf(w, h) * 0.050f,
        Color(0xFFC62828).copy(alpha = 0.42f),
        15f,
    )
    // Autumn hills
    drawHill(h * 0.78f, h * 0.09f, Color(0xFFEF6C00).copy(alpha = 0.30f), shift = 0.30f)
    drawHill(h * 0.85f, h * 0.07f, Color(0xFFC62828).copy(alpha = 0.25f), shift = 0.70f)
}

private fun DrawScope.drawCandyBackdrop() {
    val w = size.width
    val h = size.height
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFFFCCE5), Color(0xFFF3E5F5), Color(0xFFFFE4F0)),
        ),
    )
    // Cotton candy clouds
    drawCloud(Offset(w * 0.18f, h * 0.28f), minOf(w, h) * 0.17f, Color.White.copy(alpha = 0.75f))
    drawCloud(Offset(w * 0.82f, h * 0.24f), minOf(w, h) * 0.18f, Color.White.copy(alpha = 0.72f))
    // Pastel sparkles
    drawFourPointSparkle(Offset(w * 0.26f, h * 0.54f), minOf(w, h) * 0.036f, Color(0xFFEC407A).copy(alpha = 0.55f))
    drawFourPointSparkle(Offset(w * 0.74f, h * 0.48f), minOf(w, h) * 0.042f, Color(0xFFAB47BC).copy(alpha = 0.55f))
    drawFourPointSparkle(Offset(w * 0.52f, h * 0.14f), minOf(w, h) * 0.030f, Color(0xFFFFCA28).copy(alpha = 0.70f))
    // Frosting hills
    drawHill(h * 0.78f, h * 0.09f, Color(0xFFF48FB1).copy(alpha = 0.40f), shift = 0.30f)
    drawHill(h * 0.86f, h * 0.06f, Color(0xFFCE93D8).copy(alpha = 0.38f), shift = 0.75f)
}

private fun DrawScope.drawGalaxyBackdrop() {
    val w = size.width
    val h = size.height
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF12102E), Color(0xFF221B54), Color(0xFF191D42)),
        ),
    )
    // Nebula glow clouds
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF9D7BFF).copy(alpha = 0.38f), Color.Transparent),
            center = Offset(w * 0.26f, h * 0.36f),
            radius = minOf(w, h) * 0.46f,
        ),
        radius = minOf(w, h) * 0.46f,
        center = Offset(w * 0.26f, h * 0.36f),
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF4FD1C5).copy(alpha = 0.28f), Color.Transparent),
            center = Offset(w * 0.78f, h * 0.52f),
            radius = minOf(w, h) * 0.40f,
        ),
        radius = minOf(w, h) * 0.40f,
        center = Offset(w * 0.78f, h * 0.52f),
    )
    // Crescent moon
    val moonCenter = Offset(w * 0.82f, h * 0.22f)
    val moonR = minOf(w, h) * 0.09f
    drawCircle(Color(0xFFFFF3B0), radius = moonR, center = moonCenter)
    drawCircle(
        Color(0xFF1B1643),
        radius = moonR * 0.82f,
        center = Offset(moonCenter.x + moonR * 0.38f, moonCenter.y - moonR * 0.16f),
    )
    // Crisp starfield
    val stars = listOf(
        Triple(0.12f, 0.18f, 0.022f),
        Triple(0.24f, 0.12f, 0.014f),
        Triple(0.42f, 0.16f, 0.018f),
        Triple(0.64f, 0.14f, 0.020f),
        Triple(0.16f, 0.50f, 0.016f),
        Triple(0.88f, 0.46f, 0.020f),
        Triple(0.74f, 0.64f, 0.014f),
        Triple(0.22f, 0.68f, 0.016f),
    )
    stars.forEach { (sx, sy, sr) ->
        drawFourPointSparkle(Offset(w * sx, h * sy), minOf(w, h) * sr * 1.4f, Color(0xFFFFF8D6).copy(alpha = 0.90f))
    }
    // Cosmic horizon hill
    drawHill(h * 0.82f, h * 0.07f, Color(0xFF33266B).copy(alpha = 0.75f), shift = 0.45f)
}

// endregion

// region Ambient Avatar Effects (9 catalog effects)

private fun DrawScope.drawAmbientConfetti(phase: Float) {
    val colors = listOf(
        Color(0xFFFF6B6B),
        Color(0xFFFFD93D),
        Color(0xFF6BCB77),
        Color(0xFF4D96FF),
        Color(0xFFFF6BD6),
    )
    val anchors = listOf(0.10f, 0.22f, 0.34f, 0.66f, 0.78f, 0.90f, 0.16f, 0.84f)
    anchors.forEachIndexed { idx, xFrac ->
        val yFrac = (phase + idx * 0.13f) % 1f
        val px = size.width * (xFrac + sin((phase * 2 + idx) * PI).toFloat() * 0.025f)
        val py = size.height * yFrac
        val angle = (phase * 360f + idx * 55f) % 360f
        rotate(angle, pivot = Offset(px, py)) {
            drawRoundRect(
                color = colors[idx % colors.size].copy(alpha = 0.70f),
                topLeft = Offset(px - 4.dp.toPx(), py - 2.dp.toPx()),
                size = Size(8.dp.toPx(), 4.dp.toPx()),
                cornerRadius = CornerRadius(2.dp.toPx()),
            )
        }
    }
}

private fun DrawScope.drawAmbientStars(phase: Float) {
    val pts = listOf(
        Offset(0.14f, 0.22f),
        Offset(0.86f, 0.20f),
        Offset(0.18f, 0.62f),
        Offset(0.82f, 0.58f),
        Offset(0.32f, 0.14f),
        Offset(0.68f, 0.14f),
    )
    val unit = minOf(size.width, size.height)
    pts.forEachIndexed { idx, p ->
        val pulse = 0.55f + 0.45f * sin(((phase + idx * 0.18f) * 2.0 * PI)).toFloat()
        val r = unit * (0.028f + 0.016f * pulse)
        drawFivePointStar(
            center = Offset(size.width * p.x, size.height * p.y),
            outerRadius = r,
            color = Color(0xFFFFD54F).copy(alpha = 0.45f + 0.45f * pulse),
        )
    }
}

private fun DrawScope.drawAmbientFireworks(phase: Float) {
    val bursts = listOf(
        Triple(0.18f, 0.24f, Color(0xFFFF5252)),
        Triple(0.84f, 0.26f, Color(0xFF40C4FF)),
        Triple(0.78f, 0.62f, Color(0xFFFFD740)),
        Triple(0.20f, 0.62f, Color(0xFFE040FB)),
    )
    val unit = minOf(size.width, size.height)
    bursts.forEachIndexed { idx, (bx, by, color) ->
        val local = (phase + idx * 0.25f) % 1f
        val radius = unit * (0.04f + local * 0.11f)
        val alpha = (1f - local).coerceIn(0f, 1f) * 0.78f
        val center = Offset(size.width * bx, size.height * by)
        for (ray in 0 until 8) {
            val angle = ray * (PI / 4.0)
            val end = Offset(
                center.x + (cos(angle) * radius).toFloat(),
                center.y + (sin(angle) * radius).toFloat(),
            )
            drawLine(
                color = color.copy(alpha = alpha),
                start = Offset(
                    center.x + (cos(angle) * radius * 0.45f).toFloat(),
                    center.y + (sin(angle) * radius * 0.45f).toFloat(),
                ),
                end = end,
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
    }
}

private fun DrawScope.drawAmbientRainbow(phase: Float) {
    val bands = listOf(
        Color(0xFFFF595E),
        Color(0xFFFF924C),
        Color(0xFFFFCA3A),
        Color(0xFF8AC926),
        Color(0xFF1982C4),
        Color(0xFF6A4C93),
    )
    val w = size.width
    val h = size.height
    val baseRadius = minOf(w, h) * 0.46f
    val center = Offset(w * 0.5f, h * 0.78f)
    val bandWidth = minOf(w, h) * 0.026f
    bands.forEachIndexed { idx, color ->
        val r = baseRadius - idx * bandWidth
        if (r > 0f) {
            drawArc(
                color = color.copy(alpha = 0.28f),
                startAngle = 185f,
                sweepAngle = 170f,
                useCenter = false,
                topLeft = Offset(center.x - r, center.y - r),
                size = Size(r * 2f, r * 2f),
                style = Stroke(width = bandWidth, cap = StrokeCap.Round),
            )
        }
    }
    // Prismatic sparkles
    for (i in 0 until 5) {
        val pulse = 0.5f + 0.5f * sin((phase + i * 0.2f) * 2.0 * PI).toFloat()
        val angle = PI + (i + 1) * (PI / 6.0)
        val sx = center.x + (cos(angle) * baseRadius * 0.92f).toFloat()
        val sy = center.y + (sin(angle) * baseRadius * 0.92f).toFloat()
        drawFourPointSparkle(
            center = Offset(sx, sy),
            radius = minOf(w, h) * (0.025f + 0.015f * pulse),
            color = Color.White.copy(alpha = 0.45f + 0.45f * pulse),
        )
    }
}

private fun DrawScope.drawAmbientMapleLeaves(phase: Float) {
    val leafColors = listOf(Color(0xFFD32F2F), Color(0xFFE65100), Color(0xFFF9A825), Color(0xFFC62828))
    val xStarts = listOf(0.12f, 0.24f, 0.76f, 0.88f, 0.16f, 0.82f)
    val unit = minOf(size.width, size.height)
    xStarts.forEachIndexed { idx, xf ->
        val t = (phase + idx * 0.17f) % 1f
        val x = size.width * (xf + sin(t * 2.0 * PI + idx).toFloat() * 0.04f)
        val y = size.height * t
        drawStylizedMapleLeaf(
            center = Offset(x, y),
            radius = unit * 0.044f,
            color = leafColors[idx % leafColors.size].copy(alpha = 0.72f),
            rotationDeg = (t * 220f + idx * 45f) % 360f,
        )
    }
}

private fun DrawScope.drawAmbientRockstar(phase: Float) {
    val w = size.width
    val h = size.height
    val unit = minOf(w, h)
    val pulse = 0.5f + 0.5f * sin(phase * 2.0 * PI).toFloat()
    // Electric neon halo ring behind avatar
    drawCircle(
        color = Color(0xFF00E5FF).copy(alpha = 0.16f + 0.14f * pulse),
        radius = unit * (0.36f + 0.04f * pulse),
        center = Offset(w * 0.5f, h * 0.52f),
        style = Stroke(width = 2.5.dp.toPx()),
    )
    // Mini lightning bolts on flanks
    drawLightningBolt(Offset(w * 0.16f, h * 0.30f), unit * 0.09f, Color(0xFFFFEA00).copy(alpha = 0.85f))
    drawLightningBolt(Offset(w * 0.84f, h * 0.34f), unit * 0.09f, Color(0xFFFF4081).copy(alpha = 0.85f))
}

private fun DrawScope.drawAmbientChampion(phase: Float) {
    val w = size.width
    val h = size.height
    val unit = minOf(w, h)
    val center = Offset(w * 0.5f, h * 0.52f)
    // Soft rotating golden victory rays
    for (i in 0 until 8) {
        val angle = (i * 45f + phase * 45f) * (PI / 180.0)
        val start = Offset(
            center.x + (cos(angle) * unit * 0.24f).toFloat(),
            center.y + (sin(angle) * unit * 0.24f).toFloat(),
        )
        val end = Offset(
            center.x + (cos(angle) * unit * 0.44f).toFloat(),
            center.y + (sin(angle) * unit * 0.44f).toFloat(),
        )
        drawLine(
            color = Color(0xFFFFD700).copy(alpha = 0.28f),
            start = start,
            end = end,
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
    // Rising gold sparkles
    listOf(0.20f, 0.34f, 0.66f, 0.80f).forEachIndexed { idx, xf ->
        val t = (phase + idx * 0.24f) % 1f
        drawFourPointSparkle(
            center = Offset(w * xf, h * (0.85f - t * 0.68f)),
            radius = unit * 0.032f,
            color = Color(0xFFFFCA28).copy(alpha = (1f - t) * 0.85f),
        )
    }
}

private fun DrawScope.drawAmbientUnicorn(phase: Float) {
    val w = size.width
    val h = size.height
    val unit = minOf(w, h)
    val palette = listOf(Color(0xFFFF80AB), Color(0xFFEA80FC), Color(0xFF84FFFF), Color(0xFFFFE57F))
    val pts = listOf(0.15f, 0.26f, 0.74f, 0.85f, 0.20f, 0.80f)
    pts.forEachIndexed { idx, xf ->
        val t = (phase + idx * 0.16f) % 1f
        val cx = w * xf
        val cy = h * (0.84f - t * 0.66f)
        val alpha = sin(t * PI).toFloat().coerceIn(0f, 1f) * 0.85f
        if (idx % 2 == 0) {
            drawMiniHeart(Offset(cx, cy), unit * 0.038f, palette[idx % palette.size].copy(alpha = alpha))
        } else {
            drawFourPointSparkle(Offset(cx, cy), unit * 0.038f, palette[idx % palette.size].copy(alpha = alpha))
        }
    }
}

private fun DrawScope.drawAmbientDragon(phase: Float) {
    val w = size.width
    val h = size.height
    val unit = minOf(w, h)
    // Warm glowing fire aura at bottom
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFF6D00).copy(alpha = 0.28f), Color.Transparent),
            center = Offset(w * 0.5f, h * 0.86f),
            radius = unit * 0.50f,
        ),
        radius = unit * 0.50f,
        center = Offset(w * 0.5f, h * 0.86f),
    )
    // Rising fiery embers
    val colors = listOf(Color(0xFFFF3D00), Color(0xFFFF9100), Color(0xFFFFD600))
    listOf(0.14f, 0.26f, 0.38f, 0.62f, 0.74f, 0.86f).forEachIndexed { idx, xf ->
        val t = (phase + idx * 0.17f) % 1f
        val x = w * (xf + sin(t * 3.0 * PI + idx).toFloat() * 0.025f)
        val y = h * (0.92f - t * 0.74f)
        val r = unit * (0.024f * (1f - t * 0.5f))
        drawCircle(
            color = colors[idx % colors.size].copy(alpha = (1f - t) * 0.85f),
            radius = r,
            center = Offset(x, y),
        )
    }
}

// endregion

// region Shared Vector Helpers

private fun DrawScope.drawCloud(
    center: Offset,
    width: Float,
    color: Color,
) {
    val r = width * 0.28f
    drawCircle(color, radius = r, center = Offset(center.x - r * 0.8f, center.y))
    drawCircle(color, radius = r * 1.2f, center = Offset(center.x, center.y - r * 0.25f))
    drawCircle(color, radius = r * 0.9f, center = Offset(center.x + r * 0.9f, center.y + r * 0.05f))
}

private fun DrawScope.drawHill(
    baseY: Float,
    amplitude: Float,
    color: Color,
    shift: Float,
) {
    val w = size.width
    val h = size.height
    val path = Path().apply {
        moveTo(0f, baseY)
        quadraticTo(w * shift, baseY - amplitude, w, baseY + amplitude * 0.25f)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(path, color)
}

private fun DrawScope.drawWave(
    baseY: Float,
    amplitude: Float,
    color: Color,
    phaseOffset: Float,
) {
    val w = size.width
    val h = size.height
    val path = Path().apply {
        moveTo(0f, baseY)
        val steps = 20
        for (i in 0..steps) {
            val x = w * i / steps
            val y = baseY + sin(i * 0.65 + phaseOffset).toFloat() * amplitude
            lineTo(x, y)
        }
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(path, color)
}

private fun DrawScope.drawPineTree(
    baseX: Float,
    baseY: Float,
    height: Float,
    color: Color,
) {
    val halfW = height * 0.36f
    val path = Path().apply {
        moveTo(baseX, baseY - height)
        lineTo(baseX - halfW, baseY)
        lineTo(baseX + halfW, baseY)
        close()
    }
    drawPath(path, color)
}

internal fun DrawScope.drawFourPointSparkle(
    center: Offset,
    radius: Float,
    color: Color,
) {
    val inner = radius * 0.28f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + inner, center.y - inner)
        lineTo(center.x + radius, center.y)
        lineTo(center.x + inner, center.y + inner)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - inner, center.y + inner)
        lineTo(center.x - radius, center.y)
        lineTo(center.x - inner, center.y - inner)
        close()
    }
    drawPath(path, color)
}

internal fun DrawScope.drawFivePointStar(
    center: Offset,
    outerRadius: Float,
    color: Color,
) {
    val innerRadius = outerRadius * 0.44f
    val path = Path()
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val angle = -PI / 2.0 + i * (PI / 5.0)
        val x = center.x + (cos(angle) * r).toFloat()
        val y = center.y + (sin(angle) * r).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color)
}

internal fun DrawScope.drawStylizedMapleLeaf(
    center: Offset,
    radius: Float,
    color: Color,
    rotationDeg: Float = 0f,
) {
    rotate(rotationDeg, pivot = center) {
        val path = Path().apply {
            moveTo(center.x, center.y - radius)
            lineTo(center.x + radius * 0.22f, center.y - radius * 0.35f)
            lineTo(center.x + radius * 0.85f, center.y - radius * 0.45f)
            lineTo(center.x + radius * 0.55f, center.y + radius * 0.05f)
            lineTo(center.x + radius * 0.78f, center.y + radius * 0.35f)
            lineTo(center.x + radius * 0.18f, center.y + radius * 0.42f)
            lineTo(center.x + radius * 0.08f, center.y + radius * 0.90f)
            lineTo(center.x - radius * 0.08f, center.y + radius * 0.90f)
            lineTo(center.x - radius * 0.18f, center.y + radius * 0.42f)
            lineTo(center.x - radius * 0.78f, center.y + radius * 0.35f)
            lineTo(center.x - radius * 0.55f, center.y + radius * 0.05f)
            lineTo(center.x - radius * 0.85f, center.y - radius * 0.45f)
            lineTo(center.x - radius * 0.22f, center.y - radius * 0.35f)
            close()
        }
        drawPath(path, color)
    }
}

internal fun DrawScope.drawMiniHeart(
    center: Offset,
    radius: Float,
    color: Color,
) {
    val path = Path().apply {
        moveTo(center.x, center.y + radius * 0.85f)
        cubicTo(
            center.x - radius * 1.2f,
            center.y + radius * 0.1f,
            center.x - radius * 0.95f,
            center.y - radius * 0.95f,
            center.x,
            center.y - radius * 0.25f,
        )
        cubicTo(
            center.x + radius * 0.95f,
            center.y - radius * 0.95f,
            center.x + radius * 1.2f,
            center.y + radius * 0.1f,
            center.x,
            center.y + radius * 0.85f,
        )
        close()
    }
    drawPath(path, color)
}

internal fun DrawScope.drawLightningBolt(
    center: Offset,
    height: Float,
    color: Color,
) {
    val w = height * 0.48f
    val path = Path().apply {
        moveTo(center.x + w * 0.15f, center.y - height * 0.5f)
        lineTo(center.x - w * 0.5f, center.y + height * 0.05f)
        lineTo(center.x + w * 0.05f, center.y + height * 0.05f)
        lineTo(center.x - w * 0.15f, center.y + height * 0.5f)
        lineTo(center.x + w * 0.5f, center.y - height * 0.08f)
        lineTo(center.x - w * 0.02f, center.y - height * 0.08f)
        close()
    }
    drawPath(path, color)
}

// endregion

private const val AMBIENT_LOOP_MS = 4_200
