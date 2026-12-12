package com.studybuddy.core.ui.avatar

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.studybuddy.core.domain.model.RewardCatalog
import com.studybuddy.core.ui.components.CompanionMood
import kotlin.math.cos
import kotlin.math.sin
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class AccessoryFitTest {
    @Test
    fun `all catalog hats stay within the canvas on every supported head including at peak jump`() {
        val hats = RewardCatalog.hats.filterNot { it.id == "hat_none" }
        assertEquals(14, hats.size)
        assertEquals(72, RewardCatalog.characters.size)
        for (body in RewardCatalog.characters) {
            val anchors = AvatarCharacterRegistry.getSpec(body.id).attachmentPoints
            for (item in hats) {
                val label = "${body.id} wearing ${item.id}"
                val fit = AccessoryFit.calculate(body.id, item.id)
                if (!anchors.supportsHat) {
                    assertNull(fit.hat, label)
                    continue
                }
                val hat = requireNotNull(fit.hat) { label }
                assertEquals(item.id, hat.itemId)
                val angle = Math.toRadians(fit.rotation.toDouble()).toFloat()
                for (x in listOf(-hat.width / 2, hat.width / 2)) {
                    for (y in listOf(hat.top - 60, hat.bottom - 60)) {
                        val corner = Offset(x * cos(angle) - y * sin(angle), x * sin(angle) + y * cos(angle))
                        val point = fit.map(fit.socket + corner * fit.hatScale)
                        assertTrue(point.x in 10f..190f, label)
                        assertTrue(point.y - 13f >= 8f && point.y <= 187f, label)
                    }
                }
            }
        }
    }

    @Test
    fun `large clothing and off center decals also reserve space`() {
        val outfit = Rect(-20f, 10f, 220f, 237f)
        val face = Rect(160f, 64f, 257f, 100f)
        val fit = AccessoryFit.calculate("moose", "hat_party", outfit, face)
        assertTrue(fit.map(outfit.topLeft).x >= 0f)
        assertTrue(fit.map(outfit.bottomRight).y <= 187f)
        assertTrue(fit.map(face.bottomRight).x <= 200f)
    }

    @Test
    fun `every pilot has removable headwear and chef gets original look when removed`() {
        assertEquals(6, CharacterRig.entries.size)
        for (rig in CharacterRig.entries) {
            assertEquals(Headwear.CAP, AccessoryFit.calculate(rig.bodyId, "hat_cap").hat)
            val expected = if (rig == CharacterRig.CHEF) Headwear.CHEF else null
            assertEquals(expected, AccessoryFit.calculate(rig.bodyId, "hat_none").hat)
        }
    }

    @Test
    fun `motion disabled preserves the facial expression and stops all movement`() {
        assertEquals(Pose(happy = true), AvatarAnimator.pose(-1f, 0.5f, CompanionMood.VICTORY, true))
        assertEquals(Pose(), AvatarAnimator.pose(-1f, 0.5f, CompanionMood.IDLE, true))
    }

    @Test
    fun `celebration settles and encouragement never jumps`() {
        val victory = AvatarAnimator.pose(1f, 0.5f, CompanionMood.VICTORY, false)
        assertTrue(victory.jump > 9f && victory.happy)
        assertEquals(0f, AvatarAnimator.pose(1f, 1f, CompanionMood.VICTORY, false).jump)
        val nod = AvatarAnimator.pose(1f, 0.5f, CompanionMood.ENCOURAGING, false)
        assertEquals(0f, nod.jump)
        assertFalse(nod.happy)
        assertTrue(nod.tilt < 0f)
    }
}
