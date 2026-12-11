package com.studybuddy.core.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.studybuddy.core.domain.model.AvatarConfig
import com.studybuddy.core.domain.model.RewardCatalog
import com.studybuddy.core.ui.avatar.AccessoryLayer
import com.studybuddy.core.ui.avatar.AccessoryVisualSpec
import com.studybuddy.core.ui.avatar.AvatarAccessoryDrawables
import com.studybuddy.core.ui.avatar.AvatarCharacterDrawables
import com.studybuddy.core.ui.avatar.AvatarCharacterRegistry
import com.studybuddy.core.ui.avatar.CreatureCanvas
import com.studybuddy.core.ui.theme.StudyBuddyTheme

/**
 * Renders a creature avatar with calibrated headroom and Z-layered illustrated accessories:
 *
 * 1. Ground shadow oval under the character (and companion pet when equipped)
 * 2. **Back-layer outfits** (Hero Cape, Super Suit, Science Coat) drawn *behind* the character
 * 3. **Character illustration** inside a calibrated inner rect that preserves top headroom for
 *    tall hats and side room for capes & pets
 * 4. **Neck-layer outfits** (Scarf, Bowtie, Medal, Tuxedo collar) at the chin-to-chest crease
 * 5. **Face accessories** — eyewear aligned across the measured eye span (skipped when the
 *    character has baked-in glasses) and cheek decals (compatible with all characters)
 * 6. **Hats** anchored by their bottom resting rim onto the scalp line (skipped for characters
 *    with baked-in headgear)
 * 7. **Pet companion** placed on the clearer side of the stage ground
 */
@Composable
fun AvatarComposite(
    config: AvatarConfig,
    modifier: Modifier = Modifier,
    size: Dp = DEFAULT_AVATAR_SIZE,
    showGroundShadow: Boolean = true,
    showCalibrationGrid: Boolean = false,
) {
    val character = RewardCatalog.characters.firstOrNull { it.id == config.bodyId }
        ?: RewardCatalog.characters.first()
    val hat = RewardCatalog.hats.firstOrNull { it.id == config.hatId }
    val face = RewardCatalog.faceAccessories.firstOrNull { it.id == config.faceId }
    val outfit = RewardCatalog.outfits.firstOrNull { it.id == config.outfitId }
    val pet = RewardCatalog.pets.firstOrNull { it.id == config.petId }

    val spec = AvatarCharacterRegistry.getSpec(config.bodyId)
    val ap = spec.attachmentPoints

    val bodySize = size * BODY_SCALE
    val bodyLeft = size * BODY_LEFT_FRACTION
    val bodyTop = size * BODY_TOP_FRACTION

    fun toStageX(normX: Float): Dp = bodyLeft + bodySize * normX
    fun toStageY(normY: Float): Dp = bodyTop + bodySize * normY

    val outfitSpec = outfit?.takeIf { it.id != "outfit_none" }
        ?.let { AvatarAccessoryDrawables.getSpecOrNull(it.id) }
    val faceSpec = face?.takeIf { it.id != "face_none" }
        ?.let { AvatarAccessoryDrawables.getSpecOrNull(it.id) }
    val hatSpec = hat?.takeIf { it.id != "hat_none" }
        ?.let { AvatarAccessoryDrawables.getSpecOrNull(it.id) }
    val petSpec = pet?.takeIf { it.id != "pet_none" }
        ?.let { AvatarAccessoryDrawables.getSpecOrNull(it.id) }

    val semanticsModifier = modifier
        .size(size)
        .semantics {
            contentDescription = "Avatar: ${character.name}" +
                (hat?.takeIf { it.id != "hat_none" && ap.supportsHat }?.let { " wearing ${it.name}" } ?: "") +
                (face?.takeIf { it.id != "face_none" }?.let { " with ${it.name}" } ?: "") +
                (outfit?.takeIf { it.id != "outfit_none" }?.let { ", ${it.name}" } ?: "") +
                (pet?.takeIf { it.id != "pet_none" }?.let { " and ${it.name}" } ?: "")
        }

    Box(modifier = semanticsModifier) {
        // ── 0. Ground shadows ─────────────────────────────────────────────
        if (showGroundShadow) {
            Canvas(modifier = Modifier.size(size)) {
                val w = this.size.width
                val h = this.size.height
                drawOval(
                    color = Color.Black.copy(alpha = 0.12f),
                    topLeft = Offset(w * 0.24f, h * 0.87f),
                    size = Size(w * 0.52f, h * 0.08f),
                )
                if (petSpec != null) {
                    val petShadowW = w * 0.22f
                    val petShadowH = h * 0.045f
                    drawOval(
                        color = Color.Black.copy(alpha = 0.11f),
                        topLeft = Offset(
                            w * ap.petAnchor.x - petShadowW / 2f,
                            h * (ap.petAnchor.y + 0.09f) - petShadowH / 2f,
                        ),
                        size = Size(petShadowW, petShadowH),
                    )
                }
            }
        }

        // ── 1. Back-layer outfit (Hero Cape / Super Suit / Science Coat) ──
        if (outfitSpec != null && outfitSpec.layer == AccessoryLayer.BACK_OUTFIT) {
            PlacedAccessorySprite(
                spec = outfitSpec,
                anchorX = toStageX(ap.chestAnchor.x + outfitSpec.offsetXFraction * ap.chestScale),
                anchorY = toStageY(ap.chestAnchor.y + outfitSpec.offsetYFraction * ap.chestScale),
                targetWidth = bodySize * outfitSpec.baseWidthFraction * ap.chestScale,
            )
        }

        // ── 2. Character body inside calibrated headroom stage ────────────
        val bodyDrawable = AvatarCharacterDrawables.getDrawableOrNull(config.bodyId)
        if (bodyDrawable != null) {
            Image(
                painter = painterResource(bodyDrawable),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .offset(x = bodyLeft, y = bodyTop)
                    .size(bodySize),
            )
        } else {
            Box(modifier = Modifier.offset(x = bodyLeft, y = bodyTop)) {
                CreatureCanvas(spec = spec, size = bodySize)
            }
        }

        // ── 3. Neck-layer outfit (Scarf / Bowtie / Medal / Tuxedo collar) ─
        if (outfitSpec != null && outfitSpec.layer == AccessoryLayer.NECK_OUTFIT) {
            PlacedAccessorySprite(
                spec = outfitSpec,
                anchorX = toStageX(ap.chestAnchor.x + outfitSpec.offsetXFraction * ap.chestScale),
                anchorY = toStageY(ap.chestAnchor.y + outfitSpec.offsetYFraction * ap.chestScale),
                targetWidth = bodySize * outfitSpec.baseWidthFraction * ap.chestScale,
            )
        }

        // ── 4. Face accessory (eyewear or cheek decal) ────────────────────
        if (faceSpec != null) {
            val allowed = faceSpec.layer == AccessoryLayer.FACE_DECAL || ap.supportsEyewear
            if (allowed) {
                PlacedAccessorySprite(
                    spec = faceSpec,
                    anchorX = toStageX(ap.faceAnchor.x + faceSpec.offsetXFraction * ap.faceScale),
                    anchorY = toStageY(ap.faceAnchor.y + faceSpec.offsetYFraction * ap.faceScale),
                    targetWidth = bodySize * faceSpec.baseWidthFraction * ap.faceScale,
                )
            }
        }

        // ── 5. Hat (skipped for characters with baked-in headgear) ────────
        if (hatSpec != null && ap.supportsHat) {
            PlacedAccessorySprite(
                spec = hatSpec,
                anchorX = toStageX(ap.hatAnchor.x + hatSpec.offsetXFraction * ap.hatScale),
                anchorY = toStageY(ap.hatAnchor.y + hatSpec.offsetYFraction * ap.hatScale),
                targetWidth = bodySize * hatSpec.baseWidthFraction * ap.hatScale,
                rotation = ap.hatRotation,
            )
        }

        // ── 6. Pet companion ──────────────────────────────────────────────
        if (petSpec != null) {
            PlacedAccessorySprite(
                spec = petSpec,
                anchorX = size * ap.petAnchor.x,
                anchorY = size * ap.petAnchor.y,
                targetWidth = size * petSpec.baseWidthFraction,
            )
        }

        // ── 7. Optional 10x10 normalized attachment-point grid overlay ────
        if (showCalibrationGrid) {
            CalibrationGridOverlay(
                size = size,
                ap = ap,
            )
        }
    }
}

@Composable
private fun CalibrationGridOverlay(
    size: Dp,
    ap: com.studybuddy.core.ui.avatar.AvatarAttachmentPoints,
) {
    Canvas(modifier = Modifier.size(size)) {
        val bx = this.size.width * BODY_LEFT_FRACTION
        val by = this.size.height * BODY_TOP_FRACTION
        val bw = this.size.width * BODY_SCALE
        val bh = this.size.height * BODY_SCALE

        for (step in 0..GRID_DIVISIONS) {
            val frac = step / GRID_DIVISIONS.toFloat()
            val alpha = if (step == GRID_DIVISIONS / 2 || step == 0 || step == GRID_DIVISIONS) 0.45f else 0.22f
            val lineColor = Color(0xFF334155).copy(alpha = alpha)
            drawLine(
                color = lineColor,
                start = Offset(bx + bw * frac, by),
                end = Offset(bx + bw * frac, by + bh),
                strokeWidth = 1f,
            )
            drawLine(
                color = lineColor,
                start = Offset(bx, by + bh * frac),
                end = Offset(bx + bw, by + bh * frac),
                strokeWidth = 1f,
            )
        }

        val dotRadius = (this.size.minDimension * 0.022f).coerceAtLeast(3f)

        // Hat anchor (red) + hat width bar
        if (ap.supportsHat) {
            val hx = bx + bw * ap.hatAnchor.x
            val hy = by + bh * ap.hatAnchor.y
            val hw = bw * 0.46f * ap.hatScale / 2f
            drawLine(Color(0xFFEF4444), Offset(hx - hw, hy), Offset(hx + hw, hy), strokeWidth = 2.5f)
            drawCircle(Color(0xFFEF4444), radius = dotRadius, center = Offset(hx, hy))
        }

        // Face/Eye anchor (cyan) + eyewear width bar
        if (ap.supportsEyewear) {
            val fx = bx + bw * ap.faceAnchor.x
            val fy = by + bh * ap.faceAnchor.y
            val fw = bw * 0.54f * ap.faceScale / 2f
            drawLine(Color(0xFF06B6D4), Offset(fx - fw, fy), Offset(fx + fw, fy), strokeWidth = 2.5f)
            drawCircle(Color(0xFF06B6D4), radius = dotRadius, center = Offset(fx, fy))
        }

        // Chest/Neck anchor (green)
        val cx = bx + bw * ap.chestAnchor.x
        val cy = by + bh * ap.chestAnchor.y
        drawCircle(Color(0xFF22C55E), radius = dotRadius, center = Offset(cx, cy))

        // Pet anchor (amber)
        val px = this.size.width * ap.petAnchor.x
        val py = this.size.height * ap.petAnchor.y
        drawCircle(Color(0xFFF59E0B), radius = dotRadius, center = Offset(px, py))
    }
}

private const val GRID_DIVISIONS = 10

@Composable
private fun PlacedAccessorySprite(
    spec: AccessoryVisualSpec,
    anchorX: Dp,
    anchorY: Dp,
    targetWidth: Dp,
    rotation: Float = 0f,
) {
    val painter = painterResource(spec.drawableRes)
    val intrinsic = painter.intrinsicSize
    val aspect = if (intrinsic.width > 0f && intrinsic.height > 0f) {
        intrinsic.height / intrinsic.width
    } else {
        1f
    }
    val targetHeight = targetWidth * aspect
    val left = anchorX - targetWidth * spec.pivotX
    val top = anchorY - targetHeight * spec.pivotY

    Image(
        painter = painter,
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        modifier = Modifier
            .offset(x = left, y = top)
            .size(width = targetWidth, height = targetHeight)
            .graphicsLayer {
                rotationZ = rotation
                transformOrigin = TransformOrigin(spec.pivotX, spec.pivotY)
            },
    )
}

private val DEFAULT_AVATAR_SIZE = 130.dp

// Inner character stage box reserving 18% headroom for hats and 12% side margins for capes/pets.
private const val BODY_SCALE = 0.76f
private const val BODY_LEFT_FRACTION = 0.12f
private const val BODY_TOP_FRACTION = 0.18f

@Preview(showBackground = true)
@Composable
private fun AvatarCompositeFullPreview() {
    StudyBuddyTheme {
        AvatarComposite(
            config = AvatarConfig(
                bodyId = "cat",
                hatId = "hat_crown",
                faceId = "face_shades",
                outfitId = "outfit_cape",
                petId = "pet_chick",
            ),
            size = 150.dp,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun AvatarCompositeMoosePreview() {
    StudyBuddyTheme {
        AvatarComposite(
            config = AvatarConfig(
                bodyId = "moose",
                hatId = "hat_wizard",
                faceId = "face_monocle",
                outfitId = "outfit_scarf",
                petId = "pet_fish",
            ),
            size = 150.dp,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun AvatarCompositeSmallPreview() {
    StudyBuddyTheme {
        AvatarComposite(
            config = AvatarConfig.default(),
            size = 56.dp,
        )
    }
}
