package com.studybuddy.core.ui.avatar

import androidx.compose.ui.geometry.Offset

/**
 * Fractional anchor positions for each accessory slot, calibrated directly against
 * each character's actual illustration pixels.
 *
 * - [hatAnchor], [faceAnchor], and [chestAnchor] are in the character image's own
 *   normalized [0f..1f] coordinate space (top-left = (0,0), bottom-right = (1,1)).
 * - [petAnchor] is in the overall avatar stage's [0f..1f] space so companion pets
 *   sit beside the character without clipping into tails or props.
 */
data class AvatarAttachmentPoints(
    /** Center-top scalp/crown resting line — hats anchor their bottom rim here. */
    val hatAnchor: Offset,

    /** Exact eye-line midpoint — glasses, shades, masks, and monocles center here. */
    val faceAnchor: Offset,

    /** Chin-to-chest neck crease — scarves, bowties, medals, and cape collars anchor here. */
    val chestAnchor: Offset,

    /** Companion position in stage space — bottom-right or bottom-left depending on silhouette. */
    val petAnchor: Offset,

    /** Rotation to apply to hats (degrees) for tilted or angled heads. */
    val hatRotation: Float = 0f,

    /** Scale multiplier for hat width relative to the character's head width. */
    val hatScale: Float = 1.0f,

    /** Scale multiplier for face accessories based on measured inter-ocular span. */
    val faceScale: Float = 1.0f,

    /** Scale multiplier for neck outfits and back capes relative to body width. */
    val chestScale: Float = 1.0f,

    /**
     * False for characters whose art already includes baked-in headgear (helmets,
     * hats, crowns, headphones, or central forehead goggles/horns) so equipped hats
     * don't awkwardly stack on top.
     */
    val supportsHat: Boolean = true,

    /**
     * False for characters whose art already includes baked-in eyeglasses over their
     * eyes (e.g. Gadget Octopus, Scientist Axolotl). Cheek decals like Star Sticker
     * and Maple Blush still render on these characters.
     */
    val supportsEyewear: Boolean = true,
)
