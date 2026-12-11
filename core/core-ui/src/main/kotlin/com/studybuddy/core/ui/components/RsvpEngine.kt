package com.studybuddy.core.ui.components

import kotlin.math.ceil

/**
 * A single word prepared for Rapid Serial Visual Presentation (RSVP).
 *
 * @property word Display text of the word, including attached punctuation.
 * @property orpIndex 0-based index of the Optimal Recognition Point character to highlight.
 * @property delayMultiplier Multiplier applied to the base per-word interval for natural pacing.
 * @property isSentenceEnd True when the word ends a sentence (`.`, `!`, `?`, `…`).
 * @property isParagraphEnd True when the word finishes a paragraph or poem stanza.
 */
data class RsvpToken(
    val word: String,
    val orpIndex: Int,
    val delayMultiplier: Float,
    val isSentenceEnd: Boolean = false,
    val isParagraphEnd: Boolean = false,
)

/**
 * Child-friendly reading speed presets in words per minute (WPM).
 */
enum class RsvpSpeedPreset(val wpm: Int) {
    SLOW(90),
    STEADY(130),
    FAST(180),
    TURBO(250),
}

/**
 * Pure-Kotlin tokenizer and pacing calculator for one-word-at-a-time RSVP reading.
 *
 * Computes an Optimal Recognition Point (ORP) for each word and adds gentle breathing
 * pauses after punctuation, long words, line breaks, and paragraph breaks so young
 * readers stay focused without feeling rushed.
 */
object RsvpEngine {

    const val MIN_WPM = 60
    const val MAX_WPM = 350
    const val DEFAULT_WPM = 130
    const val WPM_STEP = 10
    const val REWIND_WORD_COUNT = 5

    private const val MS_PER_MINUTE = 60_000f
    private const val MIN_DELAY_MS = 80L
    private const val MAX_MULTIPLIER = 3.2f
    private const val SENTENCE_END_MULTIPLIER = 2.1f
    private const val CLAUSE_PAUSE_MULTIPLIER = 1.5f
    private const val POEM_LINE_BREAK_MULTIPLIER = 1.35f
    private const val PARAGRAPH_END_MULTIPLIER = 1.25f
    private const val VERY_LONG_WORD_MULTIPLIER = 1.25f
    private const val LONG_WORD_MULTIPLIER = 1.12f

    private val PARAGRAPH_SPLIT_REGEX = Regex("\\r?\\n\\s*\\r?\\n+")
    private val WHITESPACE_REGEX = Regex("\\s+")
    private val TRAILING_CLOSERS = setOf('"', '\'', '»', '”', '’', ')', ']', '}')
    private val SENTENCE_END_PUNCTUATION = setOf('.', '!', '?', '…')
    private val CLAUSE_PUNCTUATION = setOf(',', ';', ':', '—', '–')

    /**
     * Tokenizes prose text (e.g. a reading comprehension passage) into [RsvpToken]s.
     */
    fun tokenize(text: String): List<RsvpToken> {
        if (text.isBlank()) return emptyList()
        val paragraphs = text.trim()
            .split(PARAGRAPH_SPLIT_REGEX)
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val result = mutableListOf<RsvpToken>()
        paragraphs.forEachIndexed { paragraphIndex, paragraph ->
            val words = paragraph.split(WHITESPACE_REGEX).filter { it.isNotBlank() }
            val isLastParagraph = paragraphIndex == paragraphs.lastIndex
            words.forEachIndexed { wordIndex, word ->
                val isParagraphEnd = !isLastParagraph && wordIndex == words.lastIndex
                result.add(
                    buildToken(
                        word = word,
                        isParagraphEnd = isParagraphEnd,
                        isLineEnd = false,
                    ),
                )
            }
        }
        return result
    }

    /**
     * Tokenizes poem lines into [RsvpToken]s, preserving poetic pauses at line ends and
     * blank-line stanza boundaries.
     */
    fun tokenizeLines(lines: List<String>): List<RsvpToken> {
        if (lines.isEmpty()) return emptyList()
        val result = mutableListOf<RsvpToken>()
        lines.forEachIndexed { lineIndex, rawLine ->
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) return@forEachIndexed
            val words = trimmed.split(WHITESPACE_REGEX).filter { it.isNotBlank() }
            val nextLineBlank = lineIndex + 1 < lines.size && lines[lineIndex + 1].isBlank()
            val hasMoreLines = lines.drop(lineIndex + 1).any { it.isNotBlank() }

            words.forEachIndexed { wordIndex, word ->
                val isEndOfLine = wordIndex == words.lastIndex
                result.add(
                    buildToken(
                        word = word,
                        isParagraphEnd = isEndOfLine && nextLineBlank && hasMoreLines,
                        isLineEnd = isEndOfLine && !nextLineBlank && hasMoreLines,
                    ),
                )
            }
        }
        return result
    }

    /**
     * Computes the Optimal Recognition Point index (slightly left of center) inside [word].
     */
    fun computeOrpIndex(word: String): Int {
        if (word.isEmpty()) return 0
        val firstCore = word.indexOfFirst { it.isLetterOrDigit() }
        if (firstCore < 0) return 0
        val lastCore = word.indexOfLast { it.isLetterOrDigit() }
        val coreLength = (lastCore - firstCore + 1).coerceAtLeast(1)
        val offset = when {
            coreLength <= 1 -> 0
            coreLength <= 5 -> 1
            coreLength <= 9 -> 2
            coreLength <= 13 -> 3
            else -> 4
        }
        return (firstCore + offset).coerceIn(0, word.lastIndex)
    }

    /**
     * Calculates display duration in milliseconds for [token] at the requested [wpm].
     */
    fun delayMs(
        wpm: Int,
        token: RsvpToken,
    ): Long {
        val clampedWpm = wpm.coerceIn(MIN_WPM, MAX_WPM)
        val baseMs = MS_PER_MINUTE / clampedWpm
        return (baseMs * token.delayMultiplier).toLong().coerceAtLeast(MIN_DELAY_MS)
    }

    /**
     * Estimates remaining reading time in whole seconds starting at [currentIndex].
     */
    fun estimatedRemainingSeconds(
        tokens: List<RsvpToken>,
        currentIndex: Int,
        wpm: Int,
    ): Int {
        if (tokens.isEmpty() || currentIndex >= tokens.size) return 0
        val start = currentIndex.coerceAtLeast(0)
        var totalMs = 0L
        for (i in start until tokens.size) {
            totalMs += delayMs(wpm, tokens[i])
        }
        return ceil(totalMs / 1000.0).toInt().coerceAtLeast(1)
    }

    private fun buildToken(
        word: String,
        isParagraphEnd: Boolean,
        isLineEnd: Boolean,
    ): RsvpToken {
        val significantEndChar = findSignificantEndingChar(word)
        val isSentenceEnd = significantEndChar in SENTENCE_END_PUNCTUATION
        val isClausePause = !isSentenceEnd && significantEndChar in CLAUSE_PUNCTUATION

        var multiplier = 1.0f
        if (isSentenceEnd) {
            multiplier *= SENTENCE_END_MULTIPLIER
        } else if (isClausePause) {
            multiplier *= CLAUSE_PAUSE_MULTIPLIER
        } else if (isLineEnd) {
            multiplier *= POEM_LINE_BREAK_MULTIPLIER
        }

        if (isParagraphEnd) {
            multiplier *= PARAGRAPH_END_MULTIPLIER
        }

        val letterCount = word.count { it.isLetterOrDigit() }
        if (letterCount >= 10) {
            multiplier *= VERY_LONG_WORD_MULTIPLIER
        } else if (letterCount >= 7) {
            multiplier *= LONG_WORD_MULTIPLIER
        }

        return RsvpToken(
            word = word,
            orpIndex = computeOrpIndex(word),
            delayMultiplier = multiplier.coerceIn(1.0f, MAX_MULTIPLIER),
            isSentenceEnd = isSentenceEnd,
            isParagraphEnd = isParagraphEnd,
        )
    }

    private fun findSignificantEndingChar(word: String): Char? {
        var idx = word.lastIndex
        while (idx >= 0 && word[idx] in TRAILING_CLOSERS) {
            idx--
        }
        return if (idx >= 0) word[idx] else null
    }
}
