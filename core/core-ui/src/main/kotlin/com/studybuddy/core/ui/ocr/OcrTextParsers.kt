package com.studybuddy.core.ui.ocr

/**
 * Structured poem fields parsed from raw OCR text.
 */
data class ParsedOcrPoem(
    val title: String,
    val author: String,
    val body: String,
)

/**
 * Pure-Kotlin parser that extracts clean spelling words from raw OCR text scanned off
 * weekly school dictée / spelling sheets (EN, FR, DE).
 */
object DicteeOcrParser {

    private const val MAX_WORDS_PER_ENTRY = 4
    private const val MIN_LETTER_COUNT = 2
    private const val MAX_ENTRY_LENGTH = 48

    private val TWO_COLUMN_NUMBERED_SPLIT = Regex("(?<=\\S)\\s{2,}(?=\\d+\\s*[.):\\-])")
    private val LIST_DELIMITER_REGEX = Regex("[,;|•·▪▫◦‣]")
    private val LEADING_NUMBER_OR_BULLET = Regex("^\\s*(?:\\d+\\s*[.)\\-:]\\s*|[-–—*]+\\s*)+")
    private val TRAILING_NOISE_PUNCT = Regex("[.:;!?]+$")
    private val MULTI_SPACE = Regex("\\s+")
    private val DATE_OR_PURE_NUMBER = Regex("^[\\d/\\-.\\s]+$")
    private val HEADER_PREFIXES = listOf(
        "nom", "prénom", "prenom", "name", "date", "classe", "class", "grade",
        "dictée", "dictee", "spelling", "diktat", "liste", "list",
        "semaine", "week", "woche", "mots", "words", "wörter", "worter",
        "test", "quiz", "évaluation", "evaluation",
    )

    fun extractWords(rawText: String): List<String> {
        if (rawText.isBlank()) return emptyList()

        val seen = mutableSetOf<String>()
        val results = mutableListOf<String>()

        rawText.lines().forEach { rawLine ->
            val trimmedLine = rawLine.trim()
            if (trimmedLine.isEmpty()) return@forEach

            // Handle two-column numbered sheets like "1. bonjour   6. fenêtre"
            val columnParts = trimmedLine.split(TWO_COLUMN_NUMBERED_SPLIT)
            columnParts.forEach { colPart ->
                // Split comma/bullet separated entries on the same line
                val segments = colPart.split(LIST_DELIMITER_REGEX)
                segments.forEach { segment ->
                    val candidate = cleanCandidate(segment)
                    if (candidate != null) {
                        val key = candidate.lowercase()
                        if (seen.add(key)) {
                            results.add(candidate)
                        }
                    }
                }
            }
        }
        return results
    }

    private fun cleanCandidate(raw: String): String? {
        val stripped = raw
            .replace(LEADING_NUMBER_OR_BULLET, "")
            .replace(TRAILING_NOISE_PUNCT, "")
            .replace(MULTI_SPACE, " ")
            .trim()

        if (stripped.isEmpty() || stripped.length > MAX_ENTRY_LENGTH) return null
        if (DATE_OR_PURE_NUMBER.matches(stripped)) return null

        val letterCount = stripped.count { it.isLetter() }
        if (letterCount < MIN_LETTER_COUNT) return null

        val lower = stripped.lowercase()
        if (isLikelyHeaderLine(lower)) return null

        val wordTokens = stripped.split(' ').filter { it.isNotEmpty() }
        if (wordTokens.size > MAX_WORDS_PER_ENTRY) return null

        return stripped
    }

    private fun isLikelyHeaderLine(lower: String): Boolean {
        if (lower.contains(':')) return true
        val firstToken = lower.substringBefore(' ').trim { !it.isLetter() }
        if (firstToken in HEADER_PREFIXES) {
            val hasDigits = lower.any { it.isDigit() }
            val hasMultipleWords = lower.contains(' ')
            if (hasDigits || hasMultipleWords || firstToken in setOf("nom", "name", "date", "dictée", "dictee")) {
                return true
            }
        }
        return false
    }
}

/**
 * Pure-Kotlin parser that cleans OCR text from a printed poem page into title,
 * optional author attribution, and stanza-preserving verse lines.
 */
object PoemOcrParser {

    private const val MAX_TITLE_WORDS = 7
    private const val MAX_AUTHOR_WORDS = 5
    private val AUTHOR_PREFIX_REGEX = Regex("^(?:[—–\\-]\\s*|by\\s+|par\\s+|von\\s+)(.+)$", RegexOption.IGNORE_CASE)
    private val PAGE_NUMBER_REGEX = Regex("^(?:page\\s*)?\\d+$", RegexOption.IGNORE_CASE)

    fun extractPoem(rawText: String): ParsedOcrPoem {
        val normalizedLines = rawText
            .replace("\r\n", "\n")
            .lines()
            .map { it.trim() }
            .filterNot { PAGE_NUMBER_REGEX.matches(it) }

        // Collapse consecutive blank lines to single stanza separator
        val collapsed = mutableListOf<String>()
        for (line in normalizedLines) {
            if (line.isEmpty()) {
                if (collapsed.isNotEmpty() && collapsed.last().isNotEmpty()) {
                    collapsed.add("")
                }
            } else {
                collapsed.add(line)
            }
        }
        while (collapsed.isNotEmpty() && collapsed.last().isEmpty()) {
            collapsed.removeAt(collapsed.lastIndex)
        }

        if (collapsed.isEmpty()) {
            return ParsedOcrPoem(title = "", author = "", body = "")
        }

        val working = collapsed.toMutableList()
        var title = ""
        var author = ""

        // Extract standalone title from first line if followed by a blank line or looks like a title
        val firstNonBlankCount = working.count { it.isNotEmpty() }
        if (firstNonBlankCount >= 3) {
            val firstLine = working.first()
            val followedByBlank = working.size > 1 && working[1].isEmpty()
            val firstWordCount = firstLine.split(Regex("\\s+")).size
            val looksLikeTitle = firstWordCount <= MAX_TITLE_WORDS &&
                !firstLine.endsWith(",") &&
                !firstLine.endsWith(";") &&
                (followedByBlank || firstLine.all { !it.isLowerCase() || it.isWhitespace() })
            if (looksLikeTitle) {
                title = firstLine
                working.removeAt(0)
                while (working.isNotEmpty() && working.first().isEmpty()) {
                    working.removeAt(0)
                }
            }
        }

        // Check if last line is an author attribution ("— Victor Hugo", "by Emily Dickinson", etc.)
        if (working.size >= 2) {
            val lastLine = working.last()
            val authorMatch = AUTHOR_PREFIX_REGEX.matchEntire(lastLine)
            if (authorMatch != null) {
                val candidateAuthor = authorMatch.groupValues[1].trim()
                if (candidateAuthor.isNotEmpty() &&
                    candidateAuthor.split(Regex("\\s+")).size <= MAX_AUTHOR_WORDS
                ) {
                    author = candidateAuthor
                    working.removeAt(working.lastIndex)
                    while (working.isNotEmpty() && working.last().isEmpty()) {
                        working.removeAt(working.lastIndex)
                    }
                }
            }
        }

        return ParsedOcrPoem(
            title = title,
            author = author,
            body = working.joinToString("\n"),
        )
    }
}

/**
 * Structured reading passage parsed from raw OCR text scanned off a book page or worksheet.
 */
data class ParsedOcrReading(
    val title: String,
    val body: String,
    val wordCount: Int,
)

/**
 * Pure-Kotlin parser that transforms raw OCR output from a printed book page or school
 * worksheet into a clean, unwrapped reading passage suitable for RSVP, Focus Ruler,
 * Syllable Highlighting, and Read-Aloud TTS.
 */
object ReadingOcrParser {

    private const val MAX_TITLE_WORDS = 9
    private val PAGE_NUMBER_REGEX = Regex("^(?:[-–—]\\s*)?(?:page\\s*)?\\d+(?:\\s*[-–—])?$", RegexOption.IGNORE_CASE)
    private val MULTI_SPACE = Regex("[ \\t]+")

    fun extractReading(rawText: String): ParsedOcrReading {
        if (rawText.isBlank()) {
            return ParsedOcrReading(title = "", body = "", wordCount = 0)
        }

        val rawBlocks = rawText
            .replace("\r\n", "\n")
            .split(Regex("\\n\\s*\\n+"))
            .map { block -> cleanParagraphBlock(block) }
            .filter { it.isNotEmpty() }

        if (rawBlocks.isEmpty()) {
            return ParsedOcrReading(title = "", body = "", wordCount = 0)
        }

        val working = rawBlocks.toMutableList()
        var title = ""

        if (working.size >= 2) {
            val firstBlock = working.first()
            val firstWords = countWords(firstBlock)
            val endsLikeSentence = firstBlock.endsWith(".") ||
                firstBlock.endsWith(",") ||
                firstBlock.endsWith(";")
            if (firstWords in 1..MAX_TITLE_WORDS && !endsLikeSentence) {
                title = firstBlock
                working.removeAt(0)
            }
        }

        val body = working.joinToString("\n\n")
        return ParsedOcrReading(
            title = title,
            body = body,
            wordCount = countWords(body),
        )
    }

    fun countWords(text: String): Int = text.trim()
        .split(Regex("\\s+"))
        .count { token -> token.any { it.isLetterOrDigit() } }

    private fun cleanParagraphBlock(block: String): String {
        val lines = block.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !PAGE_NUMBER_REGEX.matches(it) }

        if (lines.isEmpty()) return ""

        val joined = StringBuilder()
        lines.forEachIndexed { index, line ->
            if (index == 0) {
                joined.append(line)
            } else {
                val prev = joined.toString()
                val endsWithHyphenatedWord = prev.length >= 2 &&
                    prev.last() == '-' &&
                    prev[prev.lastIndex - 1].isLetter() &&
                    line.first().isLetter()
                if (endsWithHyphenatedWord) {
                    joined.deleteCharAt(joined.lastIndex)
                    joined.append(line)
                } else {
                    joined.append(' ')
                    joined.append(line)
                }
            }
        }
        return joined.toString().replace(MULTI_SPACE, " ").trim()
    }
}
