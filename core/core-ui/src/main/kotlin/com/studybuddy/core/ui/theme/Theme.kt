package com.studybuddy.core.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.lerp
import com.studybuddy.core.domain.model.AvatarConfig
import com.studybuddy.core.ui.animation.LocalReducedMotion
import com.studybuddy.core.ui.animation.isReducedMotionEnabled

val LocalThemeConfig = staticCompositionLocalOf { ThemeConfig.Sunset }
val LocalSelectedEffect = staticCompositionLocalOf { "effect_confetti" }
val LocalSelectedSound = staticCompositionLocalOf { "sound_chime" }
val LocalSoundEnabled = staticCompositionLocalOf { true }
val LocalAvatarConfig = compositionLocalOf { AvatarConfig.default() }

/** Carry the theme hue into cards, sheets, and navigation instead of Material's default surfaces. */
internal fun ColorScheme.withTonalSurfaces(): ColorScheme = copy(
    surfaceContainerLowest = surface,
    surfaceContainerLow = lerp(surface, primaryContainer, 0.12f),
    surfaceContainer = lerp(surface, primaryContainer, 0.23f),
    surfaceContainerHigh = lerp(surface, primaryContainer, 0.35f),
    surfaceContainerHighest = lerp(surface, primaryContainer, 0.49f),
    surfaceTint = primary,
)

@Composable
fun StudyBuddyTheme(
    themeConfig: ThemeConfig = ThemeConfig.Sunset,
    accessibilityConfig: AccessibilityConfig = AccessibilityConfig(),
    selectedEffect: String = "effect_confetti",
    selectedSound: String = "sound_chime",
    soundEnabled: Boolean = true,
    avatarConfig: AvatarConfig = AvatarConfig.default(),
    clubhouse: Boolean = false,
    content: @Composable () -> Unit,
) {
    val baseScheme = when (themeConfig) {
        ThemeConfig.Sunset -> if (clubhouse) ClubhouseColorScheme else SunsetColorScheme
        ThemeConfig.Ocean -> OceanColorScheme
        ThemeConfig.Forest -> ForestColorScheme
        ThemeConfig.Galaxy -> GalaxyColorScheme
        ThemeConfig.Candy -> CandyColorScheme
        ThemeConfig.Arctic -> ArcticColorScheme
        ThemeConfig.Maple -> MapleColorScheme
    }

    // Apply soft reading tint to light theme background when chosen, reducing white glare.
    val tintColor = accessibilityConfig.readingOverlayTint.paperColor
    val colorScheme = remember(baseScheme, tintColor) {
        val tonal = baseScheme.withTonalSurfaces()
        if (tintColor != null && themeConfig != ThemeConfig.Galaxy) tonal.copy(background = tintColor) else tonal
    }

    val typography = studyBuddyTypography(dyslexiaFriendly = accessibilityConfig.dyslexiaMode)

    CompositionLocalProvider(
        LocalReducedMotion provides isReducedMotionEnabled(),
        LocalAccessibilityConfig provides accessibilityConfig,
        LocalThemeConfig provides themeConfig,
        LocalSelectedEffect provides selectedEffect,
        LocalSelectedSound provides selectedSound,
        LocalSoundEnabled provides soundEnabled,
        LocalAvatarConfig provides avatarConfig,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = StudyBuddyShapes,
            content = content,
        )
    }
}
