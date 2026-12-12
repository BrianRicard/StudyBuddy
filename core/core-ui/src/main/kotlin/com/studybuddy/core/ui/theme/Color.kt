package com.studybuddy.core.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Sunset (Default — warm coral & sunlit sand, crisp containers for 8-9 yr old appeal)
private val SunsetPrimary = Color(0xFFC24226)
private val SunsetSecondary = Color(0xFF007777)
private val SunsetTertiary = Color(0xFFF2A900)
private val SunsetBackground = Color(0xFFFAF7F2)
private val SunsetSurface = Color(0xFFFFFFFF)
private val SunsetOnPrimary = Color(0xFFFFFFFF)
private val SunsetOnBackground = Color(0xFF23252F)

val SunsetColorScheme = lightColorScheme(
    primary = SunsetPrimary,
    onPrimary = SunsetOnPrimary,
    primaryContainer = Color(0xFFFFE5DC),
    onPrimaryContainer = Color(0xFF5A1B0E),
    secondary = SunsetSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD9F3F2),
    onSecondaryContainer = Color(0xFF0A4747),
    tertiary = SunsetTertiary,
    onTertiary = Color(0xFF2A1C00),
    tertiaryContainer = Color(0xFFFFF0C7),
    onTertiaryContainer = Color(0xFF533900),
    background = SunsetBackground,
    onBackground = SunsetOnBackground,
    surface = SunsetSurface,
    onSurface = SunsetOnBackground,
    surfaceVariant = Color(0xFFF3ECE3),
    onSurfaceVariant = Color(0xFF5B5F6E),
    outline = Color(0xFFD6CEC2),
    outlineVariant = Color(0xFFE9E2D7),
)

// Match the default native lessons to the Clubhouse's paper, plum and golden stars.
val ClubhouseColorScheme = SunsetColorScheme.copy(
    primary = Color(0xFF6C51D4),
    primaryContainer = Color(0xFFEDE7FF),
    onPrimaryContainer = Color(0xFF3D2B86),
    tertiary = Color(0xFFFFBF22),
    background = Color(0xFFFFFAF2),
    onBackground = Color(0xFF332C54),
    surface = Color(0xFFFFFEFB),
    onSurface = Color(0xFF332C54),
    surfaceVariant = Color(0xFFF4F1FA),
    onSurfaceVariant = Color(0xFF605977),
    outline = Color(0xFFA39ABF),
    outlineVariant = Color(0xFFEBE7F3),
)

// Ocean
private val OceanPrimary = Color(0xFF2563EB)
private val OceanSecondary = Color(0xFF036F9D)
private val OceanTertiary = Color(0xFFF59E0B)
private val OceanBackground = Color(0xFFF2F7FD)

val OceanColorScheme = lightColorScheme(
    primary = OceanPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = OceanSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF0C4A6E),
    tertiary = OceanTertiary,
    onTertiary = Color(0xFF2B1900),
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF78350F),
    background = OceanBackground,
    onBackground = Color(0xFF172554),
    surface = Color.White,
    onSurface = Color(0xFF172554),
    surfaceVariant = Color(0xFFE7EFFA),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0),
)

// Forest
private val ForestPrimary = Color(0xFF2E7D32)
private val ForestSecondary = Color(0xFF00766B)
private val ForestTertiary = Color(0xFFE68A00)
private val ForestBackground = Color(0xFFF3F8F1)

val ForestColorScheme = lightColorScheme(
    primary = ForestPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8F0D9),
    onPrimaryContainer = Color(0xFF123B15),
    secondary = ForestSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD4F1EC),
    onSecondaryContainer = Color(0xFF004038),
    tertiary = ForestTertiary,
    onTertiary = Color(0xFF301B00),
    tertiaryContainer = Color(0xFFFFECC7),
    onTertiaryContainer = Color(0xFF523000),
    background = ForestBackground,
    onBackground = Color(0xFF1B3A1E),
    surface = Color.White,
    onSurface = Color(0xFF1B3A1E),
    surfaceVariant = Color(0xFFE7F0E5),
    onSurfaceVariant = Color(0xFF4B604D),
    outline = Color(0xFFC8D7C5),
    outlineVariant = Color(0xFFDDE8DB),
)

// Galaxy (Dark Starlight)
private val GalaxyPrimary = Color(0xFF9D7BFF)
private val GalaxySecondary = Color(0xFF4FD1C5)
private val GalaxyTertiary = Color(0xFFFBBF24)
private val GalaxyBackground = Color(0xFF141628)

val GalaxyColorScheme = darkColorScheme(
    primary = GalaxyPrimary,
    onPrimary = Color(0xFF150A33),
    primaryContainer = Color(0xFF33266B),
    onPrimaryContainer = Color(0xFFEBE4FF),
    secondary = GalaxySecondary,
    onSecondary = Color(0xFF062926),
    secondaryContainer = Color(0xFF164346),
    onSecondaryContainer = Color(0xFFCCFBF1),
    tertiary = GalaxyTertiary,
    onTertiary = Color(0xFF2B1C00),
    tertiaryContainer = Color(0xFF4F3B0F),
    onTertiaryContainer = Color(0xFFFEF3C7),
    background = GalaxyBackground,
    onBackground = Color(0xFFF1F3FA),
    surface = Color(0xFF1D213B),
    onSurface = Color(0xFFF1F3FA),
    surfaceVariant = Color(0xFF272C4B),
    onSurfaceVariant = Color(0xFFB5BCD6),
    outline = Color(0xFF474E75),
    outlineVariant = Color(0xFF323859),
)

// Candy
private val CandyPrimary = Color(0xFFD81B60)
private val CandySecondary = Color(0xFF8E24AA)
private val CandyTertiary = Color(0xFFFFA000)
private val CandyBackground = Color(0xFFFFF5F8)

val CandyColorScheme = lightColorScheme(
    primary = CandyPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFCE4EC),
    onPrimaryContainer = Color(0xFF6A0B30),
    secondary = CandySecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF3E5F5),
    onSecondaryContainer = Color(0xFF4A148C),
    tertiary = CandyTertiary,
    onTertiary = Color(0xFF2A1800),
    tertiaryContainer = Color(0xFFFFF3CD),
    onTertiaryContainer = Color(0xFF5D3A00),
    background = CandyBackground,
    onBackground = Color(0xFF3A1226),
    surface = Color.White,
    onSurface = Color(0xFF3A1226),
    surfaceVariant = Color(0xFFF9E6EE),
    onSurfaceVariant = Color(0xFF6E4B5B),
    outline = Color(0xFFE4C5D3),
    outlineVariant = Color(0xFFF2DCE6),
)

// Arctic
private val ArcticPrimary = Color(0xFF007482)
private val ArcticSecondary = Color(0xFF006BAA)
private val ArcticTertiary = Color(0xFFFFB300)
private val ArcticBackground = Color(0xFFF0FAFB)

val ArcticColorScheme = lightColorScheme(
    primary = ArcticPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD3F2F5),
    onPrimaryContainer = Color(0xFF003B42),
    secondary = ArcticSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD8EFFC),
    onSecondaryContainer = Color(0xFF013F63),
    tertiary = ArcticTertiary,
    onTertiary = Color(0xFF2A1D00),
    tertiaryContainer = Color(0xFFFFF1C9),
    onTertiaryContainer = Color(0xFF573B00),
    background = ArcticBackground,
    onBackground = Color(0xFF0D3840),
    surface = Color.White,
    onSurface = Color(0xFF0D3840),
    surfaceVariant = Color(0xFFE0F1F4),
    onSurfaceVariant = Color(0xFF45646B),
    outline = Color(0xFFBBD7DC),
    outlineVariant = Color(0xFFD6E9EC),
)

// Maple (Warm Autumn Crimson & Birch Cream)
private val MaplePrimary = Color(0xFFC62828)
private val MapleSecondary = Color(0xFFA95604)
private val MapleTertiary = Color(0xFF2E7D32)
private val MapleBackground = Color(0xFFFFF8F2)

val MapleColorScheme = lightColorScheme(
    primary = MaplePrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE0DC),
    onPrimaryContainer = Color(0xFF5E0D0D),
    secondary = MapleSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFEF0D1),
    onSecondaryContainer = Color(0xFF633200),
    tertiary = MapleTertiary,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDCEFD9),
    onTertiaryContainer = Color(0xFF143E16),
    background = MapleBackground,
    onBackground = Color(0xFF331B14),
    surface = Color.White,
    onSurface = Color(0xFF331B14),
    surfaceVariant = Color(0xFFF6EAE1),
    onSurfaceVariant = Color(0xFF695047),
    outline = Color(0xFFDEC8BC),
    outlineVariant = Color(0xFFEDE0D7),
)

// Subject hues — one per learning mode, deliberately fixed rather than theme-derived:
// a child learns "purple means Dictée", and that should not move when she buys a new
// theme. Never use these raw; run them through `subjectPalette()`, which mixes the
// ground and corrects the hue against the theme actually in use.
val SubjectDictee = Color(0xFF6C5CE7)
val SubjectMath = Color(0xFF0FA3A3)
val SubjectVerbs = Color(0xFF7B4DD8)
val SubjectPoems = Color(0xFFE8467C)
val SubjectReading = Color(0xFFF2921D)
val SubjectArcade = Color(0xFF2D7DD2)

// Shared colors
val CorrectGreen = Color(0xFF2E9E5B)
val IncorrectRed = Color(0xFFE05A5A)
val TimeoutAmber = Color(0xFFF2992E)
val StreakOrange = Color(0xFFFF8C1A)
val PointsGold = Color(0xFFF5B700)
