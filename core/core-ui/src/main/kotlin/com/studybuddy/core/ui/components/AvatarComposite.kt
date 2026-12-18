package com.studybuddy.core.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.studybuddy.core.domain.model.AvatarConfig
import com.studybuddy.core.domain.model.RewardCatalog
import com.studybuddy.core.ui.animation.isReducedMotionEnabled
import com.studybuddy.core.ui.avatar.AccessoryFit
import com.studybuddy.core.ui.avatar.AccessoryLayer
import com.studybuddy.core.ui.avatar.AvatarAccessoryDrawables
import com.studybuddy.core.ui.avatar.AvatarAnimator
import com.studybuddy.core.ui.avatar.AvatarCharacterDrawables
import com.studybuddy.core.ui.avatar.AvatarCharacterRegistry
import com.studybuddy.core.ui.avatar.CharacterRig
import com.studybuddy.core.ui.avatar.Headwear
import com.studybuddy.core.ui.avatar.Pose
import com.studybuddy.core.ui.avatar.drawCharacter
import com.studybuddy.core.ui.avatar.hatBack
import com.studybuddy.core.ui.avatar.hatFront
import com.studybuddy.core.ui.avatar.oval
import com.studybuddy.core.ui.theme.StudyBuddyTheme

/**
 * One fitted canvas for the room, dressing room, companion banners and shop previews.
 * All attached items live in local coordinates. Only the pet stays on the ground during a jump.
 */
@Composable
fun AvatarComposite(
    config: AvatarConfig,
    modifier: Modifier = Modifier,
    size: Dp = DEFAULT_AVATAR_SIZE,
    showGroundShadow: Boolean = true,
    showCalibrationGrid: Boolean = false,
    mood: CompanionMood = CompanionMood.IDLE,
    walking: Boolean = false,
    animated: Boolean = true,
) {
    val character = RewardCatalog.characters.firstOrNull { it.id == config.bodyId }
        ?: RewardCatalog.characters.first()
    val rig = CharacterRig.find(character.id)
    val ap = AvatarCharacterRegistry.getSpec(character.id).attachmentPoints
    val image = if (rig == null) {
        AvatarCharacterDrawables.getDrawableOrNull(character.id)?.let { painterResource(it) }
    } else {
        null
    }

    val faceAllowed = ap.supportsEyewear || !AvatarAccessoryDrawables.isEyewear(config.faceId)
    val face = if (faceAllowed) {
        accessory(
            config.faceId,
            if (rig != null) Offset(100f, 96f) else ap.faceAnchor * 200f,
            if (rig != null) 166f else 200f * ap.faceScale,
        )
    } else {
        null
    }
    val back = AvatarAccessoryDrawables.isBackLayerOutfit(config.outfitId)
    val outfit = accessory(
        config.outfitId,
        if (rig != null) Offset(100f, 141f) else ap.chestAnchor * 200f,
        if (rig != null) (if (back) 135f else 158f) else 200f * ap.chestScale,
    )
    val pet = accessory(config.petId, ap.petAnchor * 200f, 180f)
    val frame = remember(character.id, config.hatId, outfit?.bounds, face?.bounds) {
        AccessoryFit.calculate(character.id, config.hatId, outfit?.bounds, face?.bounds)
    }
    val description = remember(character, config) {
        listOfNotNull(
            character.name,
            frame.hat?.let { RewardCatalog.getItemById(it.itemId)?.name },
            face?.let { RewardCatalog.getItemById(config.faceId)?.name },
            outfit?.let { RewardCatalog.getItemById(config.outfitId)?.name },
            pet?.let { RewardCatalog.getItemById(config.petId)?.name },
        ).joinToString()
    }

    val motion = animated && !showCalibrationGrid && !isReducedMotionEnabled()
    val clock = if (motion) {
        rememberInfiniteTransition(label = "buddy").animateFloat(
            initialValue = 0f,
            targetValue = 12f,
            animationSpec = infiniteRepeatable(animation = tween(12_000, easing = LinearEasing)),
            label = "breathing",
        )
    } else {
        null
    }
    val reaction = remember { Animatable(1f) }
    val lastOutfit = remember { mutableStateOf(config) }
    LaunchedEffect(config, mood, motion) {
        val changed = lastOutfit.value != config
        lastOutfit.value = config
        if (motion && (changed || mood != CompanionMood.IDLE)) {
            reaction.snapTo(0f)
            reaction.animateTo(1f, tween(if (mood == CompanionMood.VICTORY) 800 else 570, easing = LinearEasing))
        } else {
            reaction.snapTo(1f)
        }
    }

    Canvas(modifier.size(size).semantics { contentDescription = description }) {
        val pose = AvatarAnimator.pose(
            seconds = if (motion) clock?.value ?: 0f else -1f,
            reaction = reaction.value,
            mood = mood,
            walking = walking,
        )
        val unit = this.size.minDimension / AccessoryFit.UNITS
        translate(center.x - 100f * unit, center.y - 100f * unit) {
            scale(unit, pivot = Offset.Zero) {
                if (showGroundShadow) {
                    oval(100f, 183f, 53f - pose.jump, 8f, Color(0x253D1D46))
                    pet?.let { oval(it.bounds.center.x, 185f, 23f, 5f, Color(0x253D1D46)) }
                }
                translate(frame.offset.x, frame.offset.y - pose.jump) {
                    scale(frame.scale, pivot = Offset.Zero) {
                        val feet = Offset(100f, frame.bounds.bottom)
                        scale(1f + pose.press, 1f - pose.press, feet) {
                            if (rig != null) {
                                if (back) outfit?.drawAt(this)
                                drawCharacter(
                                    rig,
                                    frame.hat,
                                    pose,
                                    hasOutfit = outfit != null,
                                    drawFaceItem = { face?.drawAt(this) },
                                    drawNeckItem = { if (!back) outfit?.drawAt(this) },
                                )
                            } else if (image != null) {
                                scale(1f, 1f + pose.breath * 0.008f, feet) {
                                    drawIllustration(frame, image, face, outfit, back, pose)
                                }
                            }
                        }
                        if (showCalibrationGrid) drawGrid(frame, rig != null, character.id)
                    }
                }
                if (pet != null) {
                    translate(0f, pose.swing * 1.6f) { pet.drawAt(this) }
                }
                if (pose.wave > 0f && mood != CompanionMood.ENCOURAGING) {
                    val shine = Color(0xFFFFDC63)
                    drawFourPointSparkle(Offset(23f, 61f - 13f * pose.wave), pose.wave * 10f, shine)
                    drawFourPointSparkle(Offset(178f, 51f - 10f * pose.wave), pose.wave * 13f, shine)
                    drawFourPointSparkle(Offset(164f, 23f - 5f * pose.wave), pose.wave * 6f, Color.White)
                }
            }
        }
    }
}

private fun DrawScope.drawIllustration(
    frame: AccessoryFit,
    image: Painter,
    face: Sprite?,
    outfit: Sprite?,
    back: Boolean,
    pose: Pose,
) {
    rotate(pose.tilt * 0.45f, Offset(100f, 100f)) {
        if (back) outfit?.drawAt(this)
        frame.drawHatLayer(this, rear = true)
        with(image) { draw(Size(200f, 200f)) }
        if (!back) outfit?.drawAt(this)
        face?.drawAt(this)
        frame.drawHatLayer(this, rear = false)
    }
}

private fun AccessoryFit.drawHatLayer(
    scope: DrawScope,
    rear: Boolean,
) {
    if (hat == null) return
    scope.translate(socket.x - Headwear.socket.x, socket.y - Headwear.socket.y) {
        scale(hatScale, pivot = Headwear.socket) {
            rotate(rotation, Headwear.socket) {
                if (rear) hatBack(hat) else hatFront(hat)
            }
        }
    }
}

private class Sprite(val painter: Painter, val bounds: Rect) {
    fun drawAt(scope: DrawScope) {
        scope.translate(bounds.left, bounds.top) {
            with(painter) { draw(bounds.size) }
        }
    }
}

@Composable
private fun accessory(
    id: String,
    anchor: Offset,
    span: Float,
): Sprite? {
    val spec = AvatarAccessoryDrawables.getSpecOrNull(id) ?: return null
    val painter = painterResource(spec.drawableRes)
    return remember(id, anchor, span, painter) {
        val width = span * spec.baseWidthFraction
        val height = width * painter.intrinsicSize.height / painter.intrinsicSize.width
        val x = anchor.x + span * spec.offsetXFraction - spec.pivotX * width
        val y = anchor.y + span * spec.offsetYFraction - spec.pivotY * height
        val topLeft = if (spec.layer == AccessoryLayer.PET) {
            Offset(x.coerceIn(4f, 196f - width), minOf(y, 187f - height))
        } else {
            Offset(x, y)
        }
        Sprite(painter, Rect(topLeft, Size(width, height)))
    }
}

private fun DrawScope.drawGrid(
    frame: AccessoryFit,
    rigged: Boolean,
    id: String,
) {
    val ap = AvatarCharacterRegistry.getSpec(id).attachmentPoints
    val grid = Color(0x55334155)
    for (step in 0..10) {
        val n = step * 20f
        drawLine(grid, Offset(n, 0f), Offset(n, 200f))
        drawLine(grid, Offset(0f, n), Offset(200f, n))
    }
    drawCircle(Color.Red, 4f, frame.socket)
    drawCircle(Color.Cyan, 4f, if (rigged) Offset(100f, 96f) else ap.faceAnchor * 200f)
    drawCircle(Color.Green, 4f, if (rigged) Offset(100f, 141f) else ap.chestAnchor * 200f)
}

private val DEFAULT_AVATAR_SIZE = 130.dp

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
