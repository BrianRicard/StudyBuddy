package com.studybuddy.core.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import com.studybuddy.core.domain.model.AvatarConfig

val LocalThemeConfig = staticCompositionLocalOf { ThemeConfig.Sunset }
val LocalSelectedEffect = staticCompositionLocalOf { "effect_confetti" }
val LocalSelectedSound = staticCompositionLocalOf { "sound_chime" }
val LocalSoundEnabled = staticCompositionLocalOf { true }
val LocalAvatarConfig = compositionLocalOf { AvatarConfig.default() }

@Composable
fun StudyBuddyTheme(
    themeConfig: ThemeConfig = ThemeConfig.Sunset,
    accessibilityConfig: AccessibilityConfig = AccessibilityConfig(),
    selectedEffect: String = "effect_confetti",
    selectedSound: String = "sound_chime",
    soundEnabled: Boolean = true,
    avatarConfig: AvatarConfig = AvatarConfig.default(),
    content: @Composable () -> Unit,
) {
    val baseScheme = when (themeConfig) {
        ThemeConfig.Sunset -> SunsetColorScheme
        ThemeConfig.Ocean -> OceanColorScheme
        ThemeConfig.Forest -> ForestColorScheme
        ThemeConfig.Galaxy -> GalaxyColorScheme
        ThemeConfig.Candy -> CandyColorScheme
        ThemeConfig.Arctic -> ArcticColorScheme
        ThemeConfig.Maple -> MapleColorScheme
    }

    // Apply soft reading tint to light theme background when chosen, reducing white glare.
    val tintColor = accessibilityConfig.readingOverlayTint.paperColor
    val colorScheme = if (tintColor != null && themeConfig != ThemeConfig.Galaxy) {
        baseScheme.copy(background = tintColor)
    } else {
        baseScheme
    }

    val typography = studyBuddyTypography(dyslexiaFriendly = accessibilityConfig.dyslexiaMode)

    CompositionLocalProvider(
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
