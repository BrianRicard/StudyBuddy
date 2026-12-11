package com.studybuddy.core.ui.avatar

import com.studybuddy.core.domain.model.RewardCatalog
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class AvatarAttachmentPointsTest {

    @Test
    fun `every catalog character has valid in-bounds grid attachment points`() {
        for (character in RewardCatalog.characters) {
            val spec = AvatarCharacterRegistry.getSpec(character.id)
            assertTrue(
                spec.id == character.id,
                "Character ${character.id} fell back to ${spec.id} in AvatarCharacterRegistry",
            )
            val ap = spec.attachmentPoints

            // All anchors must sit inside the normalized 0..1 grid
            assertInUnitGrid("${character.id}.hatAnchor", ap.hatAnchor.x, ap.hatAnchor.y)
            assertInUnitGrid("${character.id}.faceAnchor", ap.faceAnchor.x, ap.faceAnchor.y)
            assertInUnitGrid("${character.id}.chestAnchor", ap.chestAnchor.x, ap.chestAnchor.y)
            assertInUnitGrid("${character.id}.petAnchor", ap.petAnchor.x, ap.petAnchor.y)

            // Anatomical vertical ordering: hat above eyes, eyes above chest
            assertTrue(
                ap.hatAnchor.y < ap.faceAnchor.y,
                "${character.id}: hatAnchor.y (${ap.hatAnchor.y}) must be above faceAnchor.y (${ap.faceAnchor.y})",
            )
            assertTrue(
                ap.faceAnchor.y < ap.chestAnchor.y,
                "${character.id}: faceAnchor.y (${ap.faceAnchor.y}) must be above chestAnchor.y (${ap.chestAnchor.y})",
            )

            // Reasonable scale bounds so accessories never overflow the avatar tile
            assertTrue(
                ap.hatScale in 0.40f..1.30f,
                "${character.id}: hatScale ${ap.hatScale} out of range",
            )
            assertTrue(
                ap.faceScale in 0.35f..1.25f,
                "${character.id}: faceScale ${ap.faceScale} out of range",
            )
            assertTrue(
                ap.chestScale in 0.40f..1.30f,
                "${character.id}: chestScale ${ap.chestScale} out of range",
            )
        }
    }

    @Test
    fun `every non-empty catalog accessory resolves to a drawable visual spec`() {
        val allAccessories = RewardCatalog.hats +
            RewardCatalog.faceAccessories +
            RewardCatalog.outfits +
            RewardCatalog.pets

        for (item in allAccessories) {
            if (item.id.endsWith("_none")) continue
            val visualSpec = AvatarAccessoryDrawables.getSpecOrNull(item.id)
            assertNotNull(
                visualSpec,
                "Accessory ${item.id} (${item.name}) is missing from AvatarAccessoryDrawables",
            )
        }
    }

    private fun assertInUnitGrid(
        label: String,
        x: Float,
        y: Float,
    ) {
        assertTrue(x in 0.0f..1.0f, "$label.x ($x) out of [0..1] grid")
        assertTrue(y in 0.0f..1.0f, "$label.y ($y) out of [0..1] grid")
    }
}
