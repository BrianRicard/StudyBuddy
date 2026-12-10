package com.studybuddy.core.ui.avatar

import androidx.annotation.DrawableRes
import com.studybuddy.core.ui.R

/**
 * Rendering layer for an accessory on [com.studybuddy.core.ui.components.AvatarComposite].
 */
enum class AccessoryLayer {
    /** Billowing capes and coats rendered BEHIND the character illustration. */
    BACK_OUTFIT,

    /** Compact scarves, bowties, medals, and formal collars at the neck crease. */
    NECK_OUTFIT,

    /** Glasses, shades, masks, and monocles aligned across the eyes. */
    EYEWEAR,

    /** Cheek/face stickers that work even on characters with baked-in glasses. */
    FACE_DECAL,

    /** Headwear resting on top of the scalp/crown anchor with headroom. */
    HAT,

    /** Companion pet positioned beside the avatar on the stage ground. */
    PET,
}

/**
 * Illustrated drawable + calibrated placement specification for an accessory.
 *
 * [pivotX]/[pivotY] define the point inside the sprite ([0f..1f]) that snaps onto
 * the character's anchor (for example, hats use [pivotY] ≈ 0.80–0.86 so their brim
 * sits on the scalp while tall hats rise into headroom; headphones use [pivotY] ≈ 0.18
 * so the headband arch rests on top while ear cups hug the sides of the head).
 */
data class AccessoryVisualSpec(
    @DrawableRes val drawableRes: Int,
    val layer: AccessoryLayer,
    val baseWidthFraction: Float,
    val pivotX: Float = 0.50f,
    val pivotY: Float = 0.50f,
    val offsetXFraction: Float = 0f,
    val offsetYFraction: Float = 0f,
)

/**
 * Maps every catalog accessory ID (hats, face items, outfits, pets) to its
 * style-matched illustrated PNG drawable and calibrated anchor specification.
 */
object AvatarAccessoryDrawables {

    private val specs: Map<String, AccessoryVisualSpec> = mapOf(
        // ── Hats ─────────────────────────────────────────────────────────────
        "hat_tophat" to AccessoryVisualSpec(
            drawableRes = R.drawable.acc_hat_tophat,
            layer = AccessoryLayer.HAT,
            baseWidthFraction = 0.46f,
            pivotY = 0.85f,
        ),
        "hat_party" to AccessoryVisualSpec(
            drawableRes = R.drawable.acc_hat_party,
            layer = AccessoryLayer.HAT,
            baseWidthFraction = 0.38f,
            pivotY = 0.88f,
        ),
        "hat_cap" to AccessoryVisualSpec(
            drawableRes = R.drawable.acc_hat_cap,
            layer = AccessoryLayer.HAT,
            baseWidthFraction = 0.50f,
            pivotY = 0.78f,
        ),
        "hat_beanie" to AccessoryVisualSpec(
            drawableRes = R.drawable.acc_hat_beanie,
            layer = AccessoryLayer.HAT,
            baseWidthFraction = 0.46f,
            pivotY = 0.84f,
        ),
        "hat_cat_ears" to AccessoryVisualSpec(
            drawableRes = R.drawable.acc_hat_cat_ears,
            layer = AccessoryLayer.HAT,
            baseWidthFraction = 0.56f,
            pivotY = 0.34f,
        ),
        "hat_beret" to AccessoryVisualSpec(
            drawableRes = R.drawable.acc_hat_beret,
            layer = AccessoryLayer.HAT,
            baseWidthFraction = 0.50f,
            pivotY = 0.80f,
        ),
        "hat_flower" to AccessoryVisualSpec(
            drawableRes = R.drawable.acc_hat_flower,
            layer = AccessoryLayer.HAT,
            baseWidthFraction = 0.56f,
            pivotY = 0.70f,
        ),
        "hat_headphones" to AccessoryVisualSpec(
            drawableRes = R.drawable.acc_hat_headphones,
            layer = AccessoryLayer.HAT,
            baseWidthFraction = 0.68f,
            pivotY = 0.18f,
        ),
        "hat_crown" to AccessoryVisualSpec(
            drawableRes = R.drawable.acc_hat_crown,
            layer = AccessoryLayer.HAT,
            baseWidthFraction = 0.46f,
            pivotY = 0.84f,
        ),
        "hat_explorer" to AccessoryVisualSpec(
            drawableRes = R.drawable.acc_hat_explorer,
            layer = AccessoryLayer.HAT,
            baseWidthFraction = 0.54f,
            pivotY = 0.80f,
        ),
        "hat_tiara" to AccessoryVisualSpec(
            drawableRes = R.drawable.acc_hat_tiara,
            layer = AccessoryLayer.HAT,
            baseWidthFraction = 0.48f,
            pivotY = 0.82f,
        ),
        "hat_graduation" to AccessoryVisualSpec(
            drawableRes = R.drawable.acc_hat_graduation,
            layer = AccessoryLayer.HAT,
            baseWidthFraction = 0.54f,
            pivotY = 0.78f,
        ),
        "hat_wizard" to AccessoryVisualSpec(
            drawableRes = R.drawable.acc_hat_wizard,
            layer = AccessoryLayer.HAT,
            baseWidthFraction = 0.56f,
            pivotY = 0.82f,
        ),
        "hat_maple_crown" to AccessoryVisualSpec(
            drawableRes = R.drawable.acc_hat_maple_crown,
            layer = AccessoryLayer.HAT,
            baseWidthFraction = 0.54f,
            pivotY = 0.76f,
        ),

        // ── Face Accessories ─────────────────────────────────────────────────
        "face_shades" to AccessoryVisualSpec(
            drawableRes = R.drawable.acc_face_shades,
            layer = AccessoryLayer.EYEWEAR,
            baseWidthFraction = 0.54f,
        ),
        "face_glasses" to AccessoryVisualSpec(
            drawableRes = R.drawable.acc_face_glasses,
            layer = AccessoryLayer.EYEWEAR,
            baseWidthFraction = 0.54f,
        ),
        "face_heart" to AccessoryVisualSpec(
            drawableRes = R.drawable.acc_face_heart,
            layer = AccessoryLayer.EYEWEAR,
            baseWidthFraction = 0.54f,
        ),
        "face_mask" to AccessoryVisualSpec(
            drawableRes = R.drawable.acc_face_mask,
            layer = AccessoryLayer.EYEWEAR,
            baseWidthFraction = 0.56f,
        ),
        "face_monocle" to AccessoryVisualSpec(
            drawableRes = R.drawable.acc_face_monocle,
            layer = AccessoryLayer.EYEWEAR,
            baseWidthFraction = 0.24f,
            pivotX = 0.42f,
            pivotY = 0.36f,
            offsetXFraction = 0.14f,
        ),
        "face_star" to AccessoryVisualSpec(
            drawableRes = R.drawable.acc_face_star,
            layer = AccessoryLayer.FACE_DECAL,
            baseWidthFraction = 0.13f,
            offsetXFraction = 0.17f,
            offsetYFraction = 0.08f,
        ),
        "face_maple_blush" to AccessoryVisualSpec(
            drawableRes = R.drawable.acc_face_maple_blush,
            layer = AccessoryLayer.FACE_DECAL,
            baseWidthFraction = 0.52f,
            offsetYFraction = 0.10f,
        ),

        // ── Outfits (Back-layer capes/coats + Neck-crease collars/badges) ────
        "outfit_cape" to AccessoryVisualSpec(
            drawableRes = R.drawable.acc_outfit_cape,
            layer = AccessoryLayer.BACK_OUTFIT,
            baseWidthFraction = 1.04f,
            pivotY = 0.20f,
            offsetYFraction = -0.12f,
        ),
        "outfit_superhero" to AccessoryVisualSpec(
            drawableRes = R.drawable.acc_outfit_superhero,
            layer = AccessoryLayer.BACK_OUTFIT,
            baseWidthFraction = 1.08f,
            pivotY = 0.22f,
            offsetYFraction = -0.12f,
        ),
        "outfit_lab_coat" to AccessoryVisualSpec(
            drawableRes = R.drawable.acc_outfit_lab_coat,
            layer = AccessoryLayer.BACK_OUTFIT,
            baseWidthFraction = 0.94f,
            pivotY = 0.22f,
            offsetYFraction = -0.10f,
        ),
        "outfit_scarf" to AccessoryVisualSpec(
            drawableRes = R.drawable.acc_outfit_scarf,
            layer = AccessoryLayer.NECK_OUTFIT,
            baseWidthFraction = 0.40f,
            pivotY = 0.36f,
        ),
        "outfit_bowtie" to AccessoryVisualSpec(
            drawableRes = R.drawable.acc_outfit_bowtie,
            layer = AccessoryLayer.NECK_OUTFIT,
            baseWidthFraction = 0.24f,
            pivotY = 0.45f,
        ),
        "outfit_medal" to AccessoryVisualSpec(
            drawableRes = R.drawable.acc_outfit_medal,
            layer = AccessoryLayer.NECK_OUTFIT,
            baseWidthFraction = 0.22f,
            pivotY = 0.18f,
        ),
        "outfit_tuxedo" to AccessoryVisualSpec(
            drawableRes = R.drawable.acc_outfit_tuxedo,
            layer = AccessoryLayer.NECK_OUTFIT,
            baseWidthFraction = 0.32f,
            pivotY = 0.28f,
        ),

        // ── Pets ─────────────────────────────────────────────────────────────
        "pet_chick" to AccessoryVisualSpec(
            drawableRes = R.drawable.acc_pet_chick,
            layer = AccessoryLayer.PET,
            baseWidthFraction = 0.28f,
            pivotY = 0.56f,
        ),
        "pet_hamster" to AccessoryVisualSpec(
            drawableRes = R.drawable.acc_pet_hamster,
            layer = AccessoryLayer.PET,
            baseWidthFraction = 0.27f,
            pivotY = 0.56f,
        ),
        "pet_ladybug" to AccessoryVisualSpec(
            drawableRes = R.drawable.acc_pet_ladybug,
            layer = AccessoryLayer.PET,
            baseWidthFraction = 0.28f,
            pivotY = 0.56f,
        ),
        "pet_fish" to AccessoryVisualSpec(
            drawableRes = R.drawable.acc_pet_fish,
            layer = AccessoryLayer.PET,
            baseWidthFraction = 0.29f,
            pivotY = 0.52f,
        ),
        "pet_raccoon" to AccessoryVisualSpec(
            drawableRes = R.drawable.acc_pet_raccoon,
            layer = AccessoryLayer.PET,
            baseWidthFraction = 0.30f,
            pivotY = 0.56f,
        ),
        "pet_polar_bear" to AccessoryVisualSpec(
            drawableRes = R.drawable.acc_pet_polar_bear,
            layer = AccessoryLayer.PET,
            baseWidthFraction = 0.29f,
            pivotY = 0.56f,
        ),
        "pet_narwhal" to AccessoryVisualSpec(
            drawableRes = R.drawable.acc_pet_narwhal,
            layer = AccessoryLayer.PET,
            baseWidthFraction = 0.30f,
            pivotY = 0.54f,
        ),
    )

    fun getSpecOrNull(itemId: String): AccessoryVisualSpec? = specs[itemId]

    fun isEyewear(itemId: String): Boolean = specs[itemId]?.layer == AccessoryLayer.EYEWEAR

    fun isBackLayerOutfit(itemId: String): Boolean = specs[itemId]?.layer == AccessoryLayer.BACK_OUTFIT
}
