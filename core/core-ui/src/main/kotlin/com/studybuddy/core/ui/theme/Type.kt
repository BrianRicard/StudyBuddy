package com.studybuddy.core.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.studybuddy.core.ui.R

val HeadingFontFamily = FontFamily(
    Font(R.font.nunito, FontWeight.Normal),
    Font(R.font.nunito, FontWeight.Medium),
    Font(R.font.nunito, FontWeight.SemiBold),
    Font(R.font.nunito, FontWeight.Bold),
)

val BodyFontFamily = FontFamily(
    Font(R.font.dmsans, FontWeight.Normal),
    Font(R.font.dmsans, FontWeight.Medium),
)

/**
 * Generates the app typography. When [dyslexiaFriendly] is enabled, applies evidence-based
 * readability enhancements: generous letter spacing (+0.9–1.2sp), airy 1.6x line height,
 * slightly larger readable body sizes, clearer rounded glyphs (Nunito), and zero italics.
 */
fun studyBuddyTypography(dyslexiaFriendly: Boolean = false): Typography {
    if (!dyslexiaFriendly) return StudyBuddyTypography
    return Typography(
        displayLarge = TextStyle(
            fontFamily = HeadingFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 34.sp,
            lineHeight = 46.sp,
            letterSpacing = 1.0.sp,
            fontStyle = FontStyle.Normal,
        ),
        displayMedium = TextStyle(
            fontFamily = HeadingFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 30.sp,
            lineHeight = 42.sp,
            letterSpacing = 0.9.sp,
            fontStyle = FontStyle.Normal,
        ),
        displaySmall = TextStyle(
            fontFamily = HeadingFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 26.sp,
            lineHeight = 38.sp,
            letterSpacing = 0.9.sp,
            fontStyle = FontStyle.Normal,
        ),
        headlineLarge = TextStyle(
            fontFamily = HeadingFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            lineHeight = 36.sp,
            letterSpacing = 0.85.sp,
            fontStyle = FontStyle.Normal,
        ),
        headlineMedium = TextStyle(
            fontFamily = HeadingFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 22.sp,
            lineHeight = 34.sp,
            letterSpacing = 0.85.sp,
            fontStyle = FontStyle.Normal,
        ),
        headlineSmall = TextStyle(
            fontFamily = HeadingFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 20.sp,
            lineHeight = 30.sp,
            letterSpacing = 0.8.sp,
            fontStyle = FontStyle.Normal,
        ),
        titleLarge = TextStyle(
            fontFamily = HeadingFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 20.sp,
            lineHeight = 30.sp,
            letterSpacing = 0.85.sp,
            fontStyle = FontStyle.Normal,
        ),
        titleMedium = TextStyle(
            fontFamily = HeadingFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 18.sp,
            lineHeight = 28.sp,
            letterSpacing = 0.85.sp,
            fontStyle = FontStyle.Normal,
        ),
        titleSmall = TextStyle(
            fontFamily = HeadingFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            lineHeight = 26.sp,
            letterSpacing = 0.8.sp,
            fontStyle = FontStyle.Normal,
        ),
        bodyLarge = TextStyle(
            fontFamily = HeadingFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 19.sp,
            lineHeight = 32.sp,
            letterSpacing = 1.1.sp,
            fontStyle = FontStyle.Normal,
        ),
        bodyMedium = TextStyle(
            fontFamily = HeadingFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 16.sp,
            lineHeight = 27.sp,
            letterSpacing = 0.95.sp,
            fontStyle = FontStyle.Normal,
        ),
        bodySmall = TextStyle(
            fontFamily = HeadingFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            lineHeight = 22.sp,
            letterSpacing = 0.8.sp,
            fontStyle = FontStyle.Normal,
        ),
        labelLarge = TextStyle(
            fontFamily = HeadingFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            lineHeight = 24.sp,
            letterSpacing = 0.85.sp,
            fontStyle = FontStyle.Normal,
        ),
        labelMedium = TextStyle(
            fontFamily = HeadingFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            letterSpacing = 0.75.sp,
            fontStyle = FontStyle.Normal,
        ),
        labelSmall = TextStyle(
            fontFamily = HeadingFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            lineHeight = 18.sp,
            letterSpacing = 0.65.sp,
            fontStyle = FontStyle.Normal,
        ),
    )
}

val StudyBuddyTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = HeadingFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 40.sp,
    ),
    displayMedium = TextStyle(
        fontFamily = HeadingFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 36.sp,
    ),
    displaySmall = TextStyle(
        fontFamily = HeadingFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = HeadingFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = HeadingFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = HeadingFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = HeadingFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 14.sp,
    ),
)
