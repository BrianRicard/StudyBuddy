package com.studybuddy.core.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

@Composable
fun StudyBuddyTheme(
    themeConfig: ThemeConfig = ThemeConfig.Sunset,
    accessibilityConfig: AccessibilityConfig = AccessibilityConfig(),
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

    CompositionLocalProvider(LocalAccessibilityConfig provides accessibilityConfig) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = StudyBuddyShapes,
            content = content,
        )
    }
}
