package com.studybuddy.core.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle

/**
 * Low-glare pastel background tints that reduce visual crowding and white-screen glare
 * for readers with dyslexia or visual stress.
 */
enum class ReadingOverlayTint(
    val id: String,
    val displayName: String,
    val paperColor: Color?,
    val rulerHighlightColor: Color,
) {
    NONE(
        id = "none",
        displayName = "Default",
        paperColor = null,
        rulerHighlightColor = Color(0xFFFFF59D).copy(alpha = 0.45f),
    ),
    CREAM(
        id = "cream",
        displayName = "Warm Cream",
        paperColor = Color(0xFFFDF6E3),
        rulerHighlightColor = Color(0xFFFFE082).copy(alpha = 0.50f),
    ),
    MINT(
        id = "mint",
        displayName = "Soft Mint",
        paperColor = Color(0xFFEDF7F1),
        rulerHighlightColor = Color(0xFFA5D6A7).copy(alpha = 0.45f),
    ),
    SKY(
        id = "sky",
        displayName = "Calm Sky",
        paperColor = Color(0xFFEEF5FC),
        rulerHighlightColor = Color(0xFF90CAF9).copy(alpha = 0.45f),
    ),
    PEACH(
        id = "peach",
        displayName = "Soft Peach",
        paperColor = Color(0xFFFDF0E6),
        rulerHighlightColor = Color(0xFFFFCC80).copy(alpha = 0.48f),
    ),
    ;

    companion object {
        fun fromId(id: String): ReadingOverlayTint = entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: NONE
    }
}

/**
 * App-wide accessibility configuration tailored for learners with dyslexia and dysgraphia.
 */
data class AccessibilityConfig(
    val dyslexiaMode: Boolean = false,
    val readingOverlayTint: ReadingOverlayTint = ReadingOverlayTint.NONE,
    val readingRulerEnabled: Boolean = false,
    val syllableHighlightEnabled: Boolean = false,
    val slowReadAloud: Boolean = false,
    val dysgraphiaMode: Boolean = false,
) {
    val ttsRate: Float
        get() = if (slowReadAloud) 0.72f else 1.0f
}

val LocalAccessibilityConfig = staticCompositionLocalOf { AccessibilityConfig() }

/**
 * Splits words into readable syllable-like chunks and alternates calm, high-contrast ink colors
 * (deep navy & forest teal) to help dyslexic learners decode multi-syllable words without visual crowding.
 */
object SyllableHighlighter {
    private val vowels = setOf(
        'a', 'e', 'i', 'o', 'u', 'y',
        'à', 'â', 'ä', 'é', 'è', 'ê', 'ë', 'î', 'ï', 'ô', 'ö', 'ù', 'û', 'ü', 'œ', 'æ',
    )

    private val inseparableDigraphs = setOf(
        "ch", "ph", "th", "sh", "gn", "qu", "ck", "wh",
        "bl", "br", "cl", "cr", "dr", "fl", "fr", "gl", "gr", "pl", "pr", "tr", "vr",
    )

    private val PrimaryChunkInk = Color(0xFF1B3A5C)
    private val AlternateChunkInk = Color(0xFF0E7C7B)

    fun splitWord(word: String): List<String> {
        if (word.length <= 3) return listOf(word)

        // Split hyphenated compounds cleanly into their parts (e.g. "arc-en-ciel")
        if (word.contains('-') && word.length > 3) {
            val parts = word.split('-')
            if (parts.all { it.isNotEmpty() }) {
                return parts.flatMap { part -> splitSimpleWord(part) }
            }
        }
        return splitSimpleWord(word)
    }

    fun formatWithBullets(word: String): String = splitWord(word).joinToString(" \u2022 ")

    private fun splitSimpleWord(word: String): List<String> {
        if (word.length <= 3) return listOf(word)
        val lower = word.lowercase()
        val chunks = mutableListOf<String>()
        var start = 0
        var i = 0
        while (i < word.length) {
            if (lower[i] in vowels) {
                // Consume consecutive vowels (diphthong/vowel cluster)
                while (i + 1 < word.length && lower[i + 1] in vowels) {
                    i++
                }
                // Count following consonants before next vowel
                var nextVowel = i + 1
                while (nextVowel < word.length && lower[nextVowel] !in vowels && word[nextVowel].isLetter()) {
                    nextVowel++
                }
                if (nextVowel < word.length && lower[nextVowel] in vowels) {
                    val consonantStart = i + 1
                    val consonantCount = nextVowel - consonantStart
                    val splitAt = computeConsonantSplit(lower, consonantStart, consonantCount)
                    if (splitAt > start && splitAt < word.length) {
                        chunks.add(word.substring(start, splitAt))
                        start = splitAt
                        i = splitAt
                        continue
                    }
                }
            }
            i++
        }
        if (start < word.length) {
            chunks.add(word.substring(start))
        }
        return if (chunks.isEmpty()) listOf(word) else chunks
    }

    private fun computeConsonantSplit(
        lower: String,
        consonantStart: Int,
        consonantCount: Int,
    ): Int {
        if (consonantCount <= 1) return consonantStart
        val cluster = lower.substring(consonantStart, consonantStart + consonantCount)
        if (consonantCount == 2 && cluster in inseparableDigraphs) {
            return consonantStart
        }
        if (consonantCount == 3 && cluster == "sch") {
            return consonantStart
        }
        if (consonantCount >= 3) {
            val tailTwo = cluster.takeLast(2)
            if (tailTwo in inseparableDigraphs) {
                return consonantStart + consonantCount - 2
            }
        }
        return consonantStart + (consonantCount / 2)
    }

    fun formatLine(
        text: String,
        primaryColor: Color = PrimaryChunkInk,
        alternateColor: Color = AlternateChunkInk,
    ): AnnotatedString = buildAnnotatedString {
        val tokens = text.split(Regex("(?<=\\s)|(?=\\s)"))
        tokens.forEach { token ->
            if (token.isBlank()) {
                append(token)
            } else {
                val syllables = splitWord(token)
                syllables.forEachIndexed { idx, chunk ->
                    withStyle(
                        SpanStyle(
                            color = if (idx % 2 == 0) primaryColor else alternateColor,
                            fontWeight = if (idx % 2 == 0) FontWeight.Medium else FontWeight.SemiBold,
                        ),
                    ) {
                        append(chunk)
                    }
                }
            }
        }
    }
}
