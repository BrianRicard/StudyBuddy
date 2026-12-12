package com.studybuddy.core.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.studybuddy.core.domain.model.AvatarConfig
import com.studybuddy.core.ui.avatar.AvatarAccessoryDrawables
import com.studybuddy.core.ui.avatar.AvatarCharacterDrawables
import com.studybuddy.core.ui.avatar.AvatarCharacterRegistry
import com.studybuddy.core.ui.avatar.CharacterRig
import com.studybuddy.core.ui.avatar.CreatureCanvas
import com.studybuddy.core.ui.avatar.Headwear
import com.studybuddy.core.ui.avatar.drawFaceAccessory
import com.studybuddy.core.ui.avatar.drawHat
import com.studybuddy.core.ui.avatar.drawOutfit
import com.studybuddy.core.ui.avatar.drawPet
import com.studybuddy.core.ui.avatar.hatBack
import com.studybuddy.core.ui.avatar.hatFront

/**
 * Renders a crisp preview of an accessory item using its illustrated sticker PNG
 * from [AvatarAccessoryDrawables], falling back to Canvas primitives only for
 * legacy/unknown IDs without a PNG asset.
 */
@Composable
fun AccessoryPreview(
    itemId: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
) {
    val visualSpec = AvatarAccessoryDrawables.getSpecOrNull(itemId)
    val hat = Headwear.resolve(itemId, "")
    if (hat != null) {
        Canvas(modifier.size(size)) {
            val factor = this.size.minDimension * 0.94f / maxOf(hat.width, hat.bottom - hat.top)
            translate(center.x - 100f, center.y - (hat.top + hat.bottom) / 2f) {
                scale(factor, pivot = androidx.compose.ui.geometry.Offset(100f, (hat.top + hat.bottom) / 2f)) {
                    hatBack(hat)
                    hatFront(hat)
                }
            }
        }
    } else if (visualSpec != null) {
        Image(
            painter = painterResource(id = visualSpec.drawableRes),
            contentDescription = itemId,
            contentScale = ContentScale.Fit,
            modifier = modifier.size(size),
        )
    } else {
        Canvas(modifier = modifier.size(size)) {
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val s = this.size.minDimension * 0.44f

            when {
                itemId.startsWith("hat_") && itemId != "hat_none" -> drawHat(itemId, cx, cy, s)
                itemId.startsWith("face_") && itemId != "face_none" -> drawFaceAccessory(itemId, cx, cy, s)
                itemId.startsWith("outfit_") && itemId != "outfit_none" -> drawOutfit(itemId, cx, cy, s)
                itemId.startsWith("pet_") && itemId != "pet_none" -> drawPet(itemId, cx, cy, s)
            }
        }
    }
}

/**
 * Renders a character body from its drawable resource, falling back to the
 * Canvas renderer for characters without a drawable asset yet.
 */
@Composable
fun CharacterPreview(
    characterId: String,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
) {
    val drawable = AvatarCharacterDrawables.getDrawableOrNull(characterId)
    if (CharacterRig.find(characterId) != null) {
        AvatarComposite(
            config = AvatarConfig.default().copy(bodyId = characterId),
            modifier = modifier,
            size = size,
            animated = false,
            showGroundShadow = false,
        )
    } else if (drawable != null) {
        Image(
            painter = painterResource(id = drawable),
            contentDescription = characterId,
            contentScale = ContentScale.Fit,
            modifier = modifier.size(size),
        )
    } else {
        CreatureCanvas(
            spec = AvatarCharacterRegistry.getSpec(characterId),
            modifier = modifier,
            size = size,
        )
    }
}
