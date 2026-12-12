package com.studybuddy.core.ui.avatar

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import kotlin.math.cos
import kotlin.math.sin

/** A single stable fit for the full animation, including brim rotation, jump and landing. */
internal data class AccessoryFit(
    val scale: Float,
    val offset: Offset,
    val hat: Headwear?,
    val socket: Offset,
    val hatScale: Float,
    val rotation: Float,
    val bounds: Rect,
) {
    fun map(point: Offset): Offset = offset + point * scale

    companion object {
        const val UNITS = 200f

        fun calculate(
            bodyId: String,
            hatId: String,
            outfit: Rect? = null,
            face: Rect? = null,
        ): AccessoryFit {
            val rigged = CharacterRig.find(bodyId) != null
            val ap = AvatarCharacterRegistry.getSpec(bodyId).attachmentPoints
            val hat = Headwear.resolve(hatId, bodyId)?.takeIf { ap.supportsHat }
            val socket = if (rigged) Headwear.socket else ap.hatAnchor * UNITS
            val hatScale = if (rigged) 1f else ap.hatScale
            val rotation = if (rigged) 0f else ap.hatRotation
            val body = if (rigged) {
                Rect(6f, if (bodyId == "bunny") -2f else 13f, 194f, 188f)
            } else {
                Rect(0f, 0f, UNITS, UNITS)
            }
            var bounds = body
            if (hat != null) {
                val radius = hat.width * 0.5f
                val radians = rotation * (Math.PI / 180.0).toFloat()
                val c = cos(radians) * hatScale
                val s = sin(radians) * hatScale
                for (y in listOf(hat.top - Headwear.socket.y, hat.bottom - Headwear.socket.y)) {
                    for (x in listOf(-radius, radius)) {
                        val point = socket + Offset(c * x - s * y, s * x + c * y)
                        bounds = bounds.union(Rect(point, Size.Zero))
                    }
                }
            }
            if (outfit != null) bounds = bounds.union(outfit)
            if (face != null) bounds = bounds.union(face)
            val scale = minOf(178f / bounds.width, 164f / bounds.height)
            val offset = Offset(100f - bounds.center.x * scale, 186f - bounds.bottom * scale)
            return AccessoryFit(scale, offset, hat, socket, hatScale, rotation, bounds)
        }

        private fun Rect.union(other: Rect) = Rect(
            minOf(left, other.left),
            minOf(top, other.top),
            maxOf(right, other.right),
            maxOf(bottom, other.bottom),
        )
    }
}
