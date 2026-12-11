package com.studybuddy.core.ui.avatar

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color

/**
 * Per-creature visual specification: colours used when Canvas-drawing the creature,
 * plus the attachment point anchors for all accessory slots.
 */
data class CharacterSpec(
    val id: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val accentColor: Color,
    val attachmentPoints: AvatarAttachmentPoints,
)

/**
 * Registry of all playable creatures.
 *
 * Attachment point design guide:
 *   - hatAnchor   → top edge of head (y ≈ 0.05–0.15 for most creatures)
 *   - faceAnchor  → eye level        (y ≈ 0.25–0.40)
 *   - chestAnchor → neck / chest     (y ≈ 0.55–0.65)
 *   - petAnchor   → bottom-right companion position
 *
 * x = 0.5 means horizontally centred; shift left/right for asymmetric poses.
 */
object AvatarCharacterRegistry {

    private val allSpecs = listOf(

        // ── Original roster ────────────────────────────────────────────────

        CharacterSpec(
            id = "fox",
            primaryColor = Color(0xFFE07B39),
            secondaryColor = Color(0xFFF5CBA7),
            accentColor = Color(0xFF1A1A1A),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.51f, 0.22f),
                faceAnchor = Offset(0.51f, 0.43f),
                chestAnchor = Offset(0.51f, 0.58f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 0.95f,
                faceScale = 0.92f,
                chestScale = 0.83f,
            ),
        ),

        CharacterSpec(
            id = "cat",
            primaryColor = Color(0xFF9E9E9E),
            secondaryColor = Color(0xFFF8BBD0),
            accentColor = Color(0xFF1A1A1A),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.50f, 0.22f),
                faceAnchor = Offset(0.50f, 0.42f),
                chestAnchor = Offset(0.50f, 0.57f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 0.95f,
                faceScale = 0.92f,
                chestScale = 0.91f,
            ),
        ),

        CharacterSpec(
            id = "unicorn",
            primaryColor = Color(0xFFF8F8FF),
            secondaryColor = Color(0xFFCE93D8),
            accentColor = Color(0xFFFFD700),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.46f, 0.24f),
                faceAnchor = Offset(0.49f, 0.48f),
                chestAnchor = Offset(0.48f, 0.67f),
                petAnchor = Offset(0.84f, 0.82f),
                hatRotation = -8f,
                hatScale = 0.76f,
                faceScale = 0.82f,
                chestScale = 0.90f,
            ),
        ),

        CharacterSpec(
            id = "panda",
            primaryColor = Color(0xFFF5F5F5),
            secondaryColor = Color(0xFF212121),
            accentColor = Color(0xFF424242),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.50f, 0.16f),
                faceAnchor = Offset(0.50f, 0.38f),
                chestAnchor = Offset(0.50f, 0.61f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 0.98f,
                faceScale = 0.96f,
                chestScale = 0.98f,
            ),
        ),

        CharacterSpec(
            id = "butterfly",
            primaryColor = Color(0xFFFF6F00),
            secondaryColor = Color(0xFFFFF176),
            accentColor = Color(0xFF1A1A1A),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.50f, 0.30f),
                faceAnchor = Offset(0.50f, 0.48f),
                chestAnchor = Offset(0.50f, 0.67f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 0.72f,
                faceScale = 0.68f,
                chestScale = 0.85f,
            ),
        ),

        CharacterSpec(
            id = "bunny",
            primaryColor = Color(0xFFECEFF1),
            secondaryColor = Color(0xFFF8BBD0),
            accentColor = Color(0xFF1A1A1A),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.49f, 0.30f),
                faceAnchor = Offset(0.49f, 0.45f),
                chestAnchor = Offset(0.49f, 0.64f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 0.72f,
                faceScale = 0.78f,
                chestScale = 0.90f,
            ),
        ),

        CharacterSpec(
            id = "owl",
            primaryColor = Color(0xFF795548),
            secondaryColor = Color(0xFFFFCC02),
            accentColor = Color(0xFFFF8F00),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.42f, 0.21f),
                faceAnchor = Offset(0.42f, 0.40f),
                chestAnchor = Offset(0.42f, 0.58f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 0.92f,
                faceScale = 0.95f,
                chestScale = 0.93f,
            ),
        ),

        CharacterSpec(
            id = "dragon",
            primaryColor = Color(0xFF388E3C),
            secondaryColor = Color(0xFFB71C1C),
            accentColor = Color(0xFFFFD700),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.41f, 0.19f),
                faceAnchor = Offset(0.41f, 0.42f),
                chestAnchor = Offset(0.41f, 0.58f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 0.92f,
                faceScale = 0.92f,
                chestScale = 0.93f,
            ),
        ),

        // ── New Canadian creatures ──────────────────────────────────────────

        CharacterSpec(
            id = "dog",
            primaryColor = Color(0xFFB5834A),
            secondaryColor = Color(0xFFE8C99A),
            accentColor = Color(0xFF6D4C41),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.48f, 0.21f),
                faceAnchor = Offset(0.48f, 0.36f),
                chestAnchor = Offset(0.48f, 0.55f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 0.95f,
                faceScale = 0.88f,
                chestScale = 0.93f,
            ),
        ),

        CharacterSpec(
            id = "bear",
            primaryColor = Color(0xFF8D6E63),
            secondaryColor = Color(0xFFD7B89C),
            accentColor = Color(0xFF4E342E),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.50f, 0.15f),
                faceAnchor = Offset(0.50f, 0.39f),
                chestAnchor = Offset(0.50f, 0.56f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 0.98f,
                faceScale = 0.94f,
                chestScale = 0.90f,
            ),
        ),

        CharacterSpec(
            id = "blue_monster",
            primaryColor = Color(0xFF1976D2),
            secondaryColor = Color(0xFF64B5F6),
            accentColor = Color(0xFFFFFF00),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.50f, 0.22f),
                faceAnchor = Offset(0.50f, 0.45f),
                chestAnchor = Offset(0.50f, 0.62f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 1.00f,
                faceScale = 1.02f,
                chestScale = 0.93f,
            ),
        ),

        CharacterSpec(
            id = "shrimp",
            primaryColor = Color(0xFFFF8A65),
            secondaryColor = Color(0xFFFFCCBC),
            accentColor = Color(0xFFE64A19),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.46f, 0.36f),
                faceAnchor = Offset(0.48f, 0.51f),
                chestAnchor = Offset(0.46f, 0.67f),
                petAnchor = Offset(0.16f, 0.82f),
                hatRotation = -10f,
                hatScale = 0.60f,
                faceScale = 0.58f,
                chestScale = 0.80f,
            ),
        ),

        CharacterSpec(
            id = "shark",
            primaryColor = Color(0xFF546E7A),
            secondaryColor = Color(0xFFECEFF1),
            accentColor = Color(0xFF263238),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.42f, 0.30f),
                faceAnchor = Offset(0.34f, 0.46f),
                chestAnchor = Offset(0.42f, 0.70f),
                petAnchor = Offset(0.16f, 0.82f),
                hatRotation = -8f,
                hatScale = 0.72f,
                faceScale = 0.62f,
                chestScale = 0.90f,
            ),
        ),

        CharacterSpec(
            id = "octopus",
            primaryColor = Color(0xFF7B1FA2),
            secondaryColor = Color(0xFFCE93D8),
            accentColor = Color(0xFFFF6F00),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.50f, 0.14f),
                faceAnchor = Offset(0.50f, 0.43f),
                chestAnchor = Offset(0.50f, 0.58f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 0.98f,
                faceScale = 0.88f,
                chestScale = 0.93f,
            ),
        ),

        CharacterSpec(
            id = "moose",
            primaryColor = Color(0xFF5D4037),
            secondaryColor = Color(0xFF8D6E63),
            accentColor = Color(0xFF3E2723),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.50f, 0.29f),
                faceAnchor = Offset(0.50f, 0.43f),
                chestAnchor = Offset(0.50f, 0.65f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 0.72f,
                faceScale = 0.78f,
                chestScale = 0.95f,
            ),
        ),

        CharacterSpec(
            id = "canada_goose",
            primaryColor = Color(0xFF795548),
            secondaryColor = Color(0xFF212121),
            accentColor = Color(0xFFF5F5F5),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.61f, 0.14f),
                faceAnchor = Offset(0.64f, 0.27f),
                chestAnchor = Offset(0.55f, 0.53f),
                petAnchor = Offset(0.16f, 0.82f),
                hatRotation = 6f,
                hatScale = 0.62f,
                faceScale = 0.42f,
                chestScale = 0.85f,
            ),
        ),

        CharacterSpec(
            id = "turkey",
            primaryColor = Color(0xFF6D4C41),
            secondaryColor = Color(0xFFD32F2F),
            accentColor = Color(0xFFFF8F00),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.49f, 0.18f),
                faceAnchor = Offset(0.48f, 0.34f),
                chestAnchor = Offset(0.49f, 0.53f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 0.64f,
                faceScale = 0.54f,
                chestScale = 0.90f,
            ),
        ),

        CharacterSpec(
            id = "squirrel",
            primaryColor = Color(0xFFA1622F),
            secondaryColor = Color(0xFFD4956A),
            accentColor = Color(0xFF6D3B1E),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.39f, 0.21f),
                faceAnchor = Offset(0.39f, 0.44f),
                chestAnchor = Offset(0.39f, 0.59f),
                petAnchor = Offset(0.16f, 0.82f),
                hatScale = 0.88f,
                faceScale = 0.84f,
                chestScale = 0.93f,
            ),
        ),

        // ── Verb Quest creatures ────────────────────────────────────────────

        CharacterSpec(
            id = "frog",
            primaryColor = Color(0xFF66BB6A),
            secondaryColor = Color(0xFFC8E6C9),
            accentColor = Color(0xFF2E7D32),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.50f, 0.17f),
                faceAnchor = Offset(0.50f, 0.22f),
                chestAnchor = Offset(0.50f, 0.59f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 0.82f,
                faceScale = 1.08f,
                chestScale = 0.95f,
            ),
        ),

        CharacterSpec(
            id = "snail",
            primaryColor = Color(0xFFBCAAA4),
            secondaryColor = Color(0xFFFF8A65),
            accentColor = Color(0xFF5D4037),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.41f, 0.32f),
                faceAnchor = Offset(0.39f, 0.58f),
                chestAnchor = Offset(0.44f, 0.73f),
                petAnchor = Offset(0.16f, 0.82f),
                hatRotation = -6f,
                hatScale = 0.82f,
                faceScale = 0.70f,
                chestScale = 0.85f,
            ),
        ),

        CharacterSpec(
            id = "ladybug",
            primaryColor = Color(0xFFE53935),
            secondaryColor = Color(0xFF212121),
            accentColor = Color(0xFFF5F5F5),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.50f, 0.16f),
                faceAnchor = Offset(0.50f, 0.41f),
                chestAnchor = Offset(0.50f, 0.59f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 0.90f,
                chestScale = 0.94f,
            ),
        ),

        CharacterSpec(
            id = "lion",
            primaryColor = Color(0xFFFFB74D),
            secondaryColor = Color(0xFFE65100),
            accentColor = Color(0xFF4E342E),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.50f, 0.11f),
                faceAnchor = Offset(0.50f, 0.37f),
                chestAnchor = Offset(0.50f, 0.59f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 0.92f,
                faceScale = 0.82f,
            ),
        ),

        // ── Generated hero roster (Flux PNG art) ────────────────────────────

        CharacterSpec(
            id = "hockey_duck",
            primaryColor = Color(0xFFFFD54F),
            secondaryColor = Color(0xFF1E5AA8),
            accentColor = Color(0xFFD32F2F),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.54f, 0.04f),
                faceAnchor = Offset(0.51f, 0.38f),
                chestAnchor = Offset(0.54f, 0.57f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 0.99f,
                faceScale = 0.88f,
                chestScale = 0.85f,
                supportsHat = false,
            ),
        ),

        CharacterSpec(
            id = "business_demon",
            primaryColor = Color(0xFFC62828),
            secondaryColor = Color(0xFF9E9E9E),
            accentColor = Color(0xFF1E5AA8),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.50f, 0.09f),
                faceAnchor = Offset(0.50f, 0.34f),
                chestAnchor = Offset(0.50f, 0.54f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 0.90f,
                faceScale = 0.92f,
                chestScale = 0.84f,
            ),
        ),

        CharacterSpec(
            id = "hero_gecko",
            primaryColor = Color(0xFFB0BEC5),
            secondaryColor = Color(0xFFD32F2F),
            accentColor = Color(0xFF66BB6A),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.50f, 0.08f),
                faceAnchor = Offset(0.50f, 0.25f),
                chestAnchor = Offset(0.50f, 0.57f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 0.90f,
                faceScale = 0.86f,
                chestScale = 0.95f,
            ),
        ),

        CharacterSpec(
            id = "atomic_tardigrade",
            primaryColor = Color(0xFF8FBCB4),
            secondaryColor = Color(0xFF9CFF57),
            accentColor = Color(0xFF2E7D32),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.50f, 0.07f),
                faceAnchor = Offset(0.50f, 0.28f),
                chestAnchor = Offset(0.50f, 0.55f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 0.96f,
                faceScale = 0.94f,
                chestScale = 0.92f,
            ),
        ),

        CharacterSpec(
            id = "gadget_octopus",
            primaryColor = Color(0xFFB39DDB),
            secondaryColor = Color(0xFFD7CCC8),
            accentColor = Color(0xFF5D4037),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.50f, 0.05f),
                faceAnchor = Offset(0.50f, 0.35f),
                chestAnchor = Offset(0.50f, 0.54f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 0.98f,
                faceScale = 1.20f,
                chestScale = 1.04f,
                supportsEyewear = false,
            ),
        ),

        CharacterSpec(
            id = "arcade_goose",
            primaryColor = Color(0xFF795548),
            secondaryColor = Color(0xFF212121),
            accentColor = Color(0xFFD32F2F),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.44f, 0.05f),
                faceAnchor = Offset(0.47f, 0.34f),
                chestAnchor = Offset(0.44f, 0.52f),
                petAnchor = Offset(0.16f, 0.82f),
                hatScale = 1.05f,
                chestScale = 0.87f,
                supportsHat = false,
            ),
        ),

        // ── Epic skins ──────────────────────────────────────────────────────

        CharacterSpec(
            id = "cyberpunk_bunny",
            primaryColor = Color(0xFFECEFF1),
            secondaryColor = Color(0xFF00E5FF),
            accentColor = Color(0xFFE91E8C),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.49f, 0.10f),
                faceAnchor = Offset(0.50f, 0.44f),
                chestAnchor = Offset(0.50f, 0.73f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 1.09f,
                faceScale = 0.82f,
                chestScale = 0.80f,
                supportsHat = false,
            ),
        ),

        CharacterSpec(
            id = "engineer_cat",
            primaryColor = Color(0xFF9E9E9E),
            secondaryColor = Color(0xFFFF9800),
            accentColor = Color(0xFF1A1A1A),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.48f, 0.04f),
                faceAnchor = Offset(0.50f, 0.39f),
                chestAnchor = Offset(0.48f, 0.57f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 1.12f,
                faceScale = 0.94f,
                chestScale = 0.83f,
                supportsHat = false,
            ),
        ),

        CharacterSpec(
            id = "samurai_fox",
            primaryColor = Color(0xFFE07B39),
            secondaryColor = Color(0xFFC62828),
            accentColor = Color(0xFFFFD700),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.53f, 0.20f),
                faceAnchor = Offset(0.50f, 0.46f),
                chestAnchor = Offset(0.50f, 0.62f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 0.83f,
                faceScale = 0.74f,
                chestScale = 0.80f,
                supportsHat = false,
            ),
        ),

        CharacterSpec(
            id = "pirate_panda",
            primaryColor = Color(0xFFF5F5F5),
            secondaryColor = Color(0xFF212121),
            accentColor = Color(0xFFFFD700),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.50f, 0.08f),
                faceAnchor = Offset(0.50f, 0.41f),
                chestAnchor = Offset(0.50f, 0.65f),
                petAnchor = Offset(0.84f, 0.82f),
                faceScale = 0.92f,
                chestScale = 0.95f,
                supportsHat = false,
            ),
        ),

        CharacterSpec(
            id = "ninja_squirrel",
            primaryColor = Color(0xFF37474F),
            secondaryColor = Color(0xFFA1622F),
            accentColor = Color(0xFFD32F2F),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.43f, 0.14f),
                faceAnchor = Offset(0.46f, 0.42f),
                chestAnchor = Offset(0.49f, 0.61f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 0.90f,
                faceScale = 0.76f,
                chestScale = 0.80f,
                supportsHat = false,
            ),
        ),

        CharacterSpec(
            id = "dj_hedgehog",
            primaryColor = Color(0xFF795548),
            secondaryColor = Color(0xFFF8BBD0),
            accentColor = Color(0xFFB2DFDB),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.49f, 0.07f),
                faceAnchor = Offset(0.50f, 0.42f),
                chestAnchor = Offset(0.49f, 0.61f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 1.12f,
                faceScale = 0.92f,
                chestScale = 1.01f,
                supportsHat = false,
            ),
        ),

        // ── Legendary skins ─────────────────────────────────────────────────

        CharacterSpec(
            id = "elder_dragon",
            primaryColor = Color(0xFF7E57C2),
            secondaryColor = Color(0xFFD4A843),
            accentColor = Color(0xFFF5F5F5),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.50f, 0.09f),
                faceAnchor = Offset(0.50f, 0.36f),
                chestAnchor = Offset(0.50f, 0.55f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 0.94f,
                faceScale = 0.96f,
                chestScale = 0.88f,
            ),
        ),

        CharacterSpec(
            id = "wizard_owl",
            primaryColor = Color(0xFF4A148C),
            secondaryColor = Color(0xFFCE93D8),
            accentColor = Color(0xFF00E5FF),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.47f, 0.13f),
                faceAnchor = Offset(0.50f, 0.48f),
                chestAnchor = Offset(0.50f, 0.66f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 0.86f,
                faceScale = 0.72f,
                chestScale = 0.80f,
                supportsEyewear = false,
                supportsHat = false,
            ),
        ),

        CharacterSpec(
            id = "royal_unicorn",
            primaryColor = Color(0xFFF8F8FF),
            secondaryColor = Color(0xFFFFD700),
            accentColor = Color(0xFFF8BBD0),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.54f, 0.09f),
                faceAnchor = Offset(0.51f, 0.48f),
                chestAnchor = Offset(0.54f, 0.65f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 1.12f,
                faceScale = 0.92f,
                chestScale = 0.80f,
                supportsHat = false,
            ),
        ),

        CharacterSpec(
            id = "robot_dog",
            primaryColor = Color(0xFFCFD8DC),
            secondaryColor = Color(0xFF00E5FF),
            accentColor = Color(0xFF607D8B),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.50f, 0.18f),
                faceAnchor = Offset(0.50f, 0.41f),
                chestAnchor = Offset(0.50f, 0.57f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 0.92f,
                faceScale = 0.92f,
                chestScale = 0.99f,
            ),
        ),

        CharacterSpec(
            id = "phoenix_butterfly",
            primaryColor = Color(0xFFFFC107),
            secondaryColor = Color(0xFFFF5722),
            accentColor = Color(0xFFD32F2F),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.50f, 0.24f),
                faceAnchor = Offset(0.50f, 0.47f),
                chestAnchor = Offset(0.50f, 0.64f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 0.82f,
                faceScale = 0.80f,
                chestScale = 0.88f,
            ),
        ),

        CharacterSpec(
            id = "steampunk_hamster",
            primaryColor = Color(0xFFE8C99A),
            secondaryColor = Color(0xFF6D4C41),
            accentColor = Color(0xFFBF8040),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.50f, 0.07f),
                faceAnchor = Offset(0.50f, 0.38f),
                chestAnchor = Offset(0.50f, 0.60f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 1.12f,
                faceScale = 0.86f,
                chestScale = 0.80f,
                supportsHat = false,
            ),
        ),

        CharacterSpec(
            id = "space_penguin",
            primaryColor = Color(0xFFECEFF1),
            secondaryColor = Color(0xFFEF6C00),
            accentColor = Color(0xFF81D4FA),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.50f, 0.04f),
                faceAnchor = Offset(0.50f, 0.40f),
                chestAnchor = Offset(0.50f, 0.60f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 1.12f,
                faceScale = 0.88f,
                chestScale = 0.82f,
                supportsHat = false,
            ),
        ),
        // ── New expanded roster (Flux-generated PNGs, batch 3) ──────────────

        CharacterSpec(
            id = "raccoon",
            primaryColor = Color(0xFF9E9E9E),
            secondaryColor = Color(0xFF424242),
            accentColor = Color(0xFF1A1A1A),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.48f, 0.13f),
                faceAnchor = Offset(0.48f, 0.35f),
                chestAnchor = Offset(0.48f, 0.62f),
                petAnchor = Offset(0.16f, 0.82f),
                hatScale = 0.90f,
                faceScale = 0.94f,
                chestScale = 0.95f,
            ),
        ),

        CharacterSpec(
            id = "koala",
            primaryColor = Color(0xFF9E9E9E),
            secondaryColor = Color(0xFFECEFF1),
            accentColor = Color(0xFF212121),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.50f, 0.09f),
                faceAnchor = Offset(0.50f, 0.37f),
                chestAnchor = Offset(0.50f, 0.53f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 0.96f,
                faceScale = 0.96f,
                chestScale = 1.05f,
            ),
        ),

        CharacterSpec(
            id = "otter",
            primaryColor = Color(0xFF795548),
            secondaryColor = Color(0xFFD7B89C),
            accentColor = Color(0xFF3E2723),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.50f, 0.07f),
                faceAnchor = Offset(0.50f, 0.32f),
                chestAnchor = Offset(0.50f, 0.48f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 0.96f,
                faceScale = 0.94f,
                chestScale = 0.87f,
            ),
        ),

        CharacterSpec(
            id = "sloth",
            primaryColor = Color(0xFFD7CCC8),
            secondaryColor = Color(0xFF8D6E63),
            accentColor = Color(0xFF5D4037),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.50f, 0.10f),
                faceAnchor = Offset(0.50f, 0.34f),
                chestAnchor = Offset(0.50f, 0.55f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 0.95f,
                faceScale = 0.90f,
                chestScale = 0.95f,
            ),
        ),

        CharacterSpec(
            id = "hedgehog",
            primaryColor = Color(0xFF8D6E63),
            secondaryColor = Color(0xFFFFCCBC),
            accentColor = Color(0xFF4E342E),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.50f, 0.09f),
                faceAnchor = Offset(0.50f, 0.41f),
                chestAnchor = Offset(0.50f, 0.58f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 0.96f,
                chestScale = 0.94f,
            ),
        ),

        CharacterSpec(
            id = "flamingo",
            primaryColor = Color(0xFFF48FB1),
            secondaryColor = Color(0xFFE91E8C),
            accentColor = Color(0xFF212121),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.50f, 0.07f),
                faceAnchor = Offset(0.49f, 0.22f),
                chestAnchor = Offset(0.50f, 0.50f),
                petAnchor = Offset(0.16f, 0.82f),
                hatScale = 0.70f,
                faceScale = 0.54f,
                chestScale = 0.80f,
            ),
        ),

        CharacterSpec(
            id = "red_panda",
            primaryColor = Color(0xFFBF5A3E),
            secondaryColor = Color(0xFFFFF3C7),
            accentColor = Color(0xFF3E2723),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.50f, 0.12f),
                faceAnchor = Offset(0.50f, 0.37f),
                chestAnchor = Offset(0.50f, 0.56f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 0.96f,
                faceScale = 0.92f,
                chestScale = 0.80f,
            ),
        ),

        CharacterSpec(
            id = "narwhal",
            primaryColor = Color(0xFF78909C),
            secondaryColor = Color(0xFFCFD8DC),
            accentColor = Color(0xFFFFF3C7),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.47f, 0.07f),
                faceAnchor = Offset(0.48f, 0.50f),
                chestAnchor = Offset(0.47f, 0.67f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 1.12f,
                faceScale = 0.98f,
                chestScale = 1.05f,
                supportsHat = false,
            ),
        ),

        CharacterSpec(
            id = "axolotl",
            primaryColor = Color(0xFFFCE4EC),
            secondaryColor = Color(0xFFF48FB1),
            accentColor = Color(0xFF6A1B4D),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.50f, 0.14f),
                faceAnchor = Offset(0.50f, 0.38f),
                chestAnchor = Offset(0.50f, 0.57f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 0.96f,
                faceScale = 0.94f,
                chestScale = 1.05f,
            ),
        ),

        CharacterSpec(
            id = "peacock",
            primaryColor = Color(0xFF5C7C99),
            secondaryColor = Color(0xFF4CAF9E),
            accentColor = Color(0xFFE0708C),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.50f, 0.36f),
                faceAnchor = Offset(0.50f, 0.52f),
                chestAnchor = Offset(0.50f, 0.67f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 0.58f,
                faceScale = 0.56f,
                chestScale = 0.90f,
            ),
        ),

        CharacterSpec(
            id = "arctic_fox",
            primaryColor = Color(0xFFECEFF1),
            secondaryColor = Color(0xFFCFD8DC),
            accentColor = Color(0xFF1A1A1A),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.44f, 0.10f),
                faceAnchor = Offset(0.44f, 0.39f),
                chestAnchor = Offset(0.44f, 0.57f),
                petAnchor = Offset(0.16f, 0.82f),
                faceScale = 0.86f,
                chestScale = 0.90f,
            ),
        ),

        CharacterSpec(
            id = "dolphin",
            primaryColor = Color(0xFF78909C),
            secondaryColor = Color(0xFFECEFF1),
            accentColor = Color(0xFF37474F),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.48f, 0.07f),
                faceAnchor = Offset(0.48f, 0.41f),
                chestAnchor = Offset(0.48f, 0.59f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 0.92f,
                faceScale = 0.92f,
                chestScale = 0.92f,
            ),
        ),

        // ── Epic skins (batch 3) ────────────────────────────────────────────

        CharacterSpec(
            id = "astronaut_koala",
            primaryColor = Color(0xFF9E9E9E),
            secondaryColor = Color(0xFFF5F5F5),
            accentColor = Color(0xFFB3E5FC),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.50f, 0.04f),
                faceAnchor = Offset(0.50f, 0.37f),
                chestAnchor = Offset(0.50f, 0.56f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 1.10f,
                faceScale = 0.92f,
                chestScale = 0.94f,
                supportsHat = false,
            ),
        ),

        CharacterSpec(
            id = "chef_raccoon",
            primaryColor = Color(0xFF9E9E9E),
            secondaryColor = Color(0xFFF5F5F5),
            accentColor = Color(0xFF6D4C41),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.48f, 0.04f),
                faceAnchor = Offset(0.49f, 0.42f),
                chestAnchor = Offset(0.48f, 0.64f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 0.90f,
                faceScale = 0.86f,
                chestScale = 0.80f,
                supportsHat = false,
            ),
        ),

        CharacterSpec(
            id = "explorer_sloth",
            primaryColor = Color(0xFFD7CCC8),
            secondaryColor = Color(0xFF9E9159),
            accentColor = Color(0xFF5D4037),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.48f, 0.12f),
                faceAnchor = Offset(0.48f, 0.37f),
                chestAnchor = Offset(0.48f, 0.57f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 0.95f,
                faceScale = 0.86f,
                chestScale = 0.95f,
                supportsHat = false,
            ),
        ),

        CharacterSpec(
            id = "knight_hedgehog",
            primaryColor = Color(0xFF8D6E63),
            secondaryColor = Color(0xFFB0BEC5),
            accentColor = Color(0xFFFFCCBC),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.50f, 0.05f),
                faceAnchor = Offset(0.50f, 0.41f),
                chestAnchor = Offset(0.50f, 0.60f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 1.12f,
                faceScale = 0.90f,
                chestScale = 0.97f,
                supportsHat = false,
            ),
        ),

        CharacterSpec(
            id = "pilot_narwhal",
            primaryColor = Color(0xFFCFD8DC),
            secondaryColor = Color(0xFF6D4C41),
            accentColor = Color(0xFFB3E5FC),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.50f, 0.07f),
                faceAnchor = Offset(0.50f, 0.44f),
                chestAnchor = Offset(0.50f, 0.63f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 1.08f,
                faceScale = 0.78f,
                chestScale = 0.80f,
                supportsHat = false,
            ),
        ),

        CharacterSpec(
            id = "artist_flamingo",
            primaryColor = Color(0xFFF48FB1),
            secondaryColor = Color(0xFFFFD54F),
            accentColor = Color(0xFF212121),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.55f, 0.08f),
                faceAnchor = Offset(0.54f, 0.29f),
                chestAnchor = Offset(0.51f, 0.52f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 0.72f,
                faceScale = 0.50f,
                chestScale = 0.80f,
                supportsHat = false,
            ),
        ),

        CharacterSpec(
            id = "scientist_axolotl",
            primaryColor = Color(0xFFFCE4EC),
            secondaryColor = Color(0xFFF5F5F5),
            accentColor = Color(0xFF212121),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.50f, 0.12f),
                faceAnchor = Offset(0.50f, 0.37f),
                chestAnchor = Offset(0.50f, 0.56f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 0.96f,
                faceScale = 1.11f,
                chestScale = 0.99f,
                supportsEyewear = false,
            ),
        ),

        // ── Legendary creatures (batch 3, new mythics) ──────────────────────

        CharacterSpec(
            id = "crystal_stag",
            primaryColor = Color(0xFF3F51B5),
            secondaryColor = Color(0xFFB3E5FC),
            accentColor = Color(0xFFE1F5FE),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.50f, 0.21f),
                faceAnchor = Offset(0.50f, 0.42f),
                chestAnchor = Offset(0.50f, 0.62f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 0.74f,
                faceScale = 0.78f,
                chestScale = 0.90f,
            ),
        ),

        CharacterSpec(
            id = "thunder_ram",
            primaryColor = Color(0xFF9E9E9E),
            secondaryColor = Color(0xFFD4AF37),
            accentColor = Color(0xFF424242),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.50f, 0.09f),
                faceAnchor = Offset(0.50f, 0.46f),
                chestAnchor = Offset(0.50f, 0.62f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 0.94f,
                faceScale = 0.90f,
                chestScale = 1.03f,
            ),
        ),

        CharacterSpec(
            id = "moon_wolf",
            primaryColor = Color(0xFFB0BEC5),
            secondaryColor = Color(0xFFB3E5FC),
            accentColor = Color(0xFF546E7A),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.53f, 0.14f),
                faceAnchor = Offset(0.53f, 0.41f),
                chestAnchor = Offset(0.53f, 0.60f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 0.96f,
                faceScale = 0.92f,
                chestScale = 0.94f,
            ),
        ),

        CharacterSpec(
            id = "golden_griffin",
            primaryColor = Color(0xFFE8C468),
            secondaryColor = Color(0xFFFFF3C7),
            accentColor = Color(0xFFB08040),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.52f, 0.08f),
                faceAnchor = Offset(0.52f, 0.35f),
                chestAnchor = Offset(0.52f, 0.52f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 0.96f,
                faceScale = 0.92f,
                chestScale = 0.87f,
            ),
        ),

        CharacterSpec(
            id = "abyss_kraken",
            primaryColor = Color(0xFF5E4B8B),
            secondaryColor = Color(0xFF7E57C2),
            accentColor = Color(0xFF64FFDA),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.50f, 0.09f),
                faceAnchor = Offset(0.50f, 0.40f),
                chestAnchor = Offset(0.50f, 0.55f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 0.94f,
                faceScale = 0.88f,
                chestScale = 1.05f,
            ),
        ),

        CharacterSpec(
            id = "mythic_pegasus",
            primaryColor = Color(0xFFF8F8FF),
            secondaryColor = Color(0xFFCE93D8),
            accentColor = Color(0xFFFFD700),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.50f, 0.10f),
                faceAnchor = Offset(0.50f, 0.45f),
                chestAnchor = Offset(0.50f, 0.60f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 0.94f,
                faceScale = 0.90f,
                chestScale = 0.94f,
            ),
        ),

        // ── Curated Star Squad roster (ages 8-9) ────────────────────────────

        CharacterSpec(
            id = "tide_otter",
            primaryColor = Color(0xFF8D6E63),
            secondaryColor = Color(0xFF26A69A),
            accentColor = Color(0xFFFFCA28),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.53f, 0.15f),
                faceAnchor = Offset(0.57f, 0.36f),
                chestAnchor = Offset(0.53f, 0.54f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 0.76f,
                faceScale = 0.68f,
                chestScale = 0.85f,
                supportsHat = false,
            ),
        ),

        CharacterSpec(
            id = "scholar_owl",
            primaryColor = Color(0xFF7E57C2),
            secondaryColor = Color(0xFFFFD54F),
            accentColor = Color(0xFF4E342E),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.50f, 0.14f),
                faceAnchor = Offset(0.50f, 0.36f),
                chestAnchor = Offset(0.50f, 0.53f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 0.84f,
                faceScale = 0.80f,
                chestScale = 0.90f,
            ),
        ),

        CharacterSpec(
            id = "snow_leopard",
            primaryColor = Color(0xFFE0F7FA),
            secondaryColor = Color(0xFF78909C),
            accentColor = Color(0xFF26C6DA),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.46f, 0.18f),
                faceAnchor = Offset(0.46f, 0.35f),
                chestAnchor = Offset(0.45f, 0.53f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 0.82f,
                faceScale = 0.76f,
                chestScale = 0.85f,
            ),
        ),

        CharacterSpec(
            id = "skater_fox",
            primaryColor = Color(0xFFFF7043),
            secondaryColor = Color(0xFF26C6DA),
            accentColor = Color(0xFFFFCA28),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.50f, 0.18f),
                faceAnchor = Offset(0.50f, 0.35f),
                chestAnchor = Offset(0.50f, 0.53f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 0.76f,
                faceScale = 0.70f,
                chestScale = 0.85f,
            ),
        ),

        CharacterSpec(
            id = "cosmic_cat",
            primaryColor = Color(0xFF5E35B1),
            secondaryColor = Color(0xFFFFD54F),
            accentColor = Color(0xFF26C6DA),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.58f, 0.22f),
                faceAnchor = Offset(0.58f, 0.42f),
                chestAnchor = Offset(0.55f, 0.58f),
                petAnchor = Offset(0.84f, 0.82f),
                hatRotation = 4f,
                hatScale = 0.86f,
                faceScale = 0.82f,
                chestScale = 0.85f,
            ),
        ),

        CharacterSpec(
            id = "crystal_dragon",
            primaryColor = Color(0xFFAB47BC),
            secondaryColor = Color(0xFF4DD0E1),
            accentColor = Color(0xFFFFD54F),
            attachmentPoints = AvatarAttachmentPoints(
                hatAnchor = Offset(0.50f, 0.20f),
                faceAnchor = Offset(0.50f, 0.38f),
                chestAnchor = Offset(0.49f, 0.54f),
                petAnchor = Offset(0.84f, 0.82f),
                hatScale = 0.80f,
                faceScale = 0.78f,
                chestScale = 0.90f,
            ),
        ),
    )

    private val specsById: Map<String, CharacterSpec> = allSpecs.associateBy { it.id }

    fun getSpec(characterId: String): CharacterSpec = specsById[characterId] ?: specsById["fox"]!!
}
