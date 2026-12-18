package com.studybuddy.feature.reading.detail

import com.studybuddy.core.common.PronunciationChecker
import com.studybuddy.core.common.spokenWords
import kotlin.math.roundToInt

/**
 * Per-word feedback status from an offline read-aloud fluency session.
 */
enum class FluencyWordStatus {
    UNREAD,
    CORRECT,
    CLOSE,
    MISSED,
}

/**
 * Word-level alignment result mapped back to its sentence and position in the passage.
 */
data class FluencyWord(
    val sentenceIndex: Int,
    val wordIndex: Int,
    val text: String,
    val status: FluencyWordStatus = FluencyWordStatus.UNREAD,
)

/**
 * Child-friendly summary of an offline read-aloud fluency recording.
 */
data class FluencyReport(
    val words: List<FluencyWord>,
    val accuracyPct: Int,
    val wordsPerMinute: Int,
    val starRating: Int,
    val bonusStars: Int,
    val practiceWords: List<String>,
) {
    private val statusLookup: Map<Pair<Int, Int>, FluencyWordStatus> =
        words.associate { (it.sentenceIndex to it.wordIndex) to it.status }

    fun statusAt(
        sentenceIndex: Int,
        wordIndex: Int,
    ): FluencyWordStatus = statusLookup[sentenceIndex to wordIndex] ?: FluencyWordStatus.UNREAD
}

/**
 * Evaluates a child's read-aloud whisper transcription against a reading passage.
 *
 * Uses dynamic programming word alignment with forgiving thresholds suited to children's
 * voices so feedback highlights progress gently and suggests a few practice words.
 */
object ReadingFluencyScorer {

    private const val CORRECT_THRESHOLD = 0.70f
    private const val CLOSE_THRESHOLD = 0.45f
    private const val MAX_PRACTICE_WORDS = 8
    private const val MIN_DURATION_SECONDS = 1.0f
    private const val MAX_WPM = 300

    private val WHITESPACE_REGEX = Regex("\\s+")
    private val NON_LETTER_EDGES = Regex("^[^\\p{L}\\p{N}]+|[^\\p{L}\\p{N}]+$")

    private val FILLER_WORDS = setOf(
        "um", "uh", "uhm", "euh", "eh", "ah", "oh", "hm", "hmm",
        "ben", "bah", "ähm", "äh",
    )

    private val SHORT_ARTICLES = setOf(
        "a", "an", "the", "le", "la", "l", "les", "un", "une", "de", "du", "des",
        "der", "die", "das", "ein", "eine",
    )

    fun scoreSentences(
        sentences: List<String>,
        transcribedText: String,
        durationSeconds: Float,
    ): FluencyReport {
        val expectedWords = flattenSentences(sentences)
        if (expectedWords.isEmpty()) {
            return FluencyReport(
                words = emptyList(),
                accuracyPct = 0,
                wordsPerMinute = 0,
                starRating = 1,
                bonusStars = computeBonusStars(1),
                practiceWords = emptyList(),
            )
        }

        val expectedTexts = expectedWords.map { it.text }
        val spokenWords = spokenWords(transcribedText, expectedTexts, FILLER_WORDS)

        if (spokenWords.isEmpty()) {
            val missedWords = expectedWords.map { it.copy(status = FluencyWordStatus.MISSED) }
            return FluencyReport(
                words = missedWords,
                accuracyPct = 0,
                wordsPerMinute = 0,
                starRating = 1,
                bonusStars = computeBonusStars(1),
                practiceWords = extractPracticeWords(missedWords),
            )
        }

        val alignment = alignWords(expectedTexts, spokenWords)
        val scoredWords = expectedWords.mapIndexed { idx, word ->
            val matchedIndex = alignment[idx]
            val status = if (matchedIndex < 0) {
                FluencyWordStatus.MISSED
            } else {
                classifyWord(word.text, spokenWords[matchedIndex])
            }
            word.copy(status = status)
        }

        val correctCount = scoredWords.count { it.status == FluencyWordStatus.CORRECT }
        val closeCount = scoredWords.count { it.status == FluencyWordStatus.CLOSE }
        val weightedCorrect = correctCount + (closeCount * 0.5f)
        val accuracyRatio = (weightedCorrect / expectedWords.size).coerceIn(0f, 1f)
        val accuracyPct = (accuracyRatio * 100f).roundToInt()

        val effectiveSeconds = durationSeconds.coerceAtLeast(MIN_DURATION_SECONDS)
        val spokenAttempted = spokenWords.size.coerceAtMost(expectedWords.size + 10)
        val wpm = ((spokenAttempted * 60f) / effectiveSeconds).roundToInt().coerceIn(0, MAX_WPM)

        val starRating = computeStarRating(accuracyRatio)
        val bonusStars = computeBonusStars(starRating)

        return FluencyReport(
            words = scoredWords,
            accuracyPct = accuracyPct,
            wordsPerMinute = wpm,
            starRating = starRating,
            bonusStars = bonusStars,
            practiceWords = extractPracticeWords(scoredWords),
        )
    }

    private fun flattenSentences(sentences: List<String>): List<FluencyWord> {
        val list = mutableListOf<FluencyWord>()
        sentences.forEachIndexed { sentenceIndex, sentence ->
            sentence.split(WHITESPACE_REGEX)
                .filter { it.isNotBlank() }
                .forEachIndexed word@{ wordIndex, token ->
                    // Filter after indexing so highlighting still matches the displayed sentence.
                    if (token.none(Char::isLetterOrDigit)) return@word
                    list.add(
                        FluencyWord(
                            sentenceIndex = sentenceIndex,
                            wordIndex = wordIndex,
                            text = token,
                        ),
                    )
                }
        }
        return list
    }

    private fun classifyWord(
        expected: String,
        spoken: String,
    ): FluencyWordStatus {
        val sim = PronunciationChecker.similarity(expected, spoken)
        val cleanExpected = cleanWord(expected).lowercase()
        val isShortArticle = cleanExpected in SHORT_ARTICLES
        return when {
            sim >= CORRECT_THRESHOLD -> FluencyWordStatus.CORRECT
            isShortArticle && sim >= CLOSE_THRESHOLD -> FluencyWordStatus.CORRECT
            sim >= CLOSE_THRESHOLD -> FluencyWordStatus.CLOSE
            else -> FluencyWordStatus.MISSED
        }
    }

    private fun alignWords(
        expected: List<String>,
        spoken: List<String>,
    ): IntArray {
        val n = expected.size
        val m = spoken.size
        val dp = Array(n + 1) { FloatArray(m + 1) { Float.MAX_VALUE } }
        val from = Array(n + 1) { IntArray(m + 1) { -1 } }

        dp[0][0] = 0f
        for (j in 1..m) dp[0][j] = 0f

        for (i in 1..n) {
            dp[i][0] = i.toFloat()
            for (j in 1..m) {
                val skipCost = dp[i - 1][j] + 1.0f
                if (skipCost < dp[i][j]) {
                    dp[i][j] = skipCost
                    from[i][j] = -1
                }

                val extraCost = dp[i][j - 1]
                if (extraCost < dp[i][j]) {
                    dp[i][j] = extraCost
                    from[i][j] = from[i][j - 1]
                }

                val sim = PronunciationChecker.similarity(expected[i - 1], spoken[j - 1])
                val matchCost = dp[i - 1][j - 1] + (1.0f - sim)
                if (matchCost < dp[i][j]) {
                    dp[i][j] = matchCost
                    from[i][j] = j - 1
                }
            }
        }

        val alignment = IntArray(n) { -1 }
        var bestJ = 0
        var bestCost = dp[n][0]
        for (jj in 1..m) {
            if (dp[n][jj] <= bestCost) {
                bestCost = dp[n][jj]
                bestJ = jj
            }
        }

        var i = n
        var j = bestJ
        while (i > 0 && j >= 0) {
            val matchedJ = from[i][j]
            if (matchedJ >= 0 && (j == 0 || dp[i][j] != dp[i][j - 1])) {
                alignment[i - 1] = matchedJ
                i--
                j = matchedJ
            } else if (j > 0 && dp[i][j] == dp[i][j - 1]) {
                j--
            } else {
                i--
            }
        }
        return alignment
    }

    private fun extractPracticeWords(words: List<FluencyWord>): List<String> {
        val seen = mutableSetOf<String>()
        val practice = mutableListOf<String>()
        for (word in words) {
            if (word.status == FluencyWordStatus.CLOSE || word.status == FluencyWordStatus.MISSED) {
                val cleaned = cleanWord(word.text)
                val key = cleaned.lowercase()
                if (cleaned.length >= 3 && key !in SHORT_ARTICLES && seen.add(key)) {
                    practice.add(cleaned)
                    if (practice.size >= MAX_PRACTICE_WORDS) break
                }
            }
        }
        return practice
    }

    private fun cleanWord(word: String): String = word.replace(NON_LETTER_EDGES, "")

    private fun computeStarRating(accuracy: Float): Int = when {
        accuracy >= 0.90f -> 5
        accuracy >= 0.75f -> 4
        accuracy >= 0.60f -> 3
        accuracy >= 0.40f -> 2
        else -> 1
    }

    private fun computeBonusStars(starRating: Int): Int = when (starRating) {
        5 -> 6
        4 -> 4
        3 -> 2
        else -> 1
    }
}
