package com.studybuddy.core.ui.ocr

import com.studybuddy.core.common.extensions.normalizedSpelling
import java.text.Normalizer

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
    private val columnBreak = Regex("""\t+| {2,}|(?<=\S) +(?=\d+ *[.):-])""")
    private val annotation = Regex(""" *\([^()\n]{1,32}\)""")
    private val listDelimiter = Regex("""[,;/|•·▪▫◦‣]""")
    private val leadingNumberOrBullet = Regex("""^(?:\d+ *[.)\-:] *|[-–—*]+ *)+""")
    private val trailingPunctuation = Regex("""[.:;!?]+$""")
    private val apostrophe = Regex(""" *['’‘ʼ] *""")
    private val hyphen = Regex(""" *[‐‑–-] *""")
    private val rectifiedSpelling = Regex("""(?<=[a-zà-ÿ]) *OR$""")
    private val space = Regex("""[\s\p{Zs}]+""")
    private val entry = Regex("""\p{L}+(?:[' -]\p{L}+)*""")
    private val heading = Regex(
        """^(?:unit[ée]|chapitre|orthographe|dict[ée]e|spelling|diktat|""" +
            """liste?|semaine|week|woche|mots|words|w[oö]rter|quiz|[ée]valuation)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val category = Regex(
        """^(?:(?:noms|adjectifs?|verbes?|d[ée]terminants?|autres? mots?)\s*)+$""",
        RegexOption.IGNORE_CASE,
    )
    private val studyNote = Regex(
        """(?:[àa] l'|au |[àa] tous les )(?:[ée]tude|indicatif|imparfait|""" +
            """infinitif|futur|conditionnel|participe|temps)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val label = Regex(
        """^(?:nom|pr[ée]nom|name|date|classe?|grade|test)(?:$|[ :])""",
        RegexOption.IGNORE_CASE,
    )

    fun extractWords(rawText: String): List<String> {
        val candidates = mutableListOf<String>()
        var inExercises = false
        for (line in rawText.lineSequence()) {
            val text = line.trim().replace('\u00a0', ' ').replace('\u202f', ' ')
            if (text.startsWith("Je regroupe des mots", ignoreCase = true)) inExercises = true
            if (text.startsWith("Unité", ignoreCase = true)) inExercises = false
            if (inExercises) continue
            // A grammatical annotation also marks the end of a cell when OCR joins columns.
            for (column in text.split(columnBreak)) {
                val normalized = normalize(column)
                if (label.containsMatchIn(normalized) && !annotation.containsMatchIn(normalized)) continue
                val vocabulary = normalized.split(studyNote, limit = 2).first()
                for (part in vocabulary.replace(annotation, "|").split(listDelimiter)) {
                    cleanCandidate(part)?.let(candidates::add)
                }
            }
        }
        return newWords(candidates)
    }

    /** Use the same comparison in preview and on import, leaving manually entered words intact. */
    fun newWords(
        words: List<String>,
        existing: List<String> = emptyList(),
    ): List<String> {
        val seen = existing.mapTo(mutableSetOf()) { it.normalizedSpelling() }
        return words.map(::normalize).filter { it.isNotEmpty() && seen.add(it.normalizedSpelling()) }
    }

    private fun normalize(value: String): String = Normalizer.normalize(value, Normalizer.Form.NFC)
        .trim()
        .replace(apostrophe, "'")
        .replace(hyphen, "-")
        .replace(space, " ")

    private fun cleanCandidate(raw: String): String? {
        val stripped = raw.trim()
            .replace(leadingNumberOrBullet, "")
            .replace(trailingPunctuation, "")
            // Some French spelling sheets mark accepted alternative spellings with superscript OR.
            .replace(rectifiedSpelling, "")
            .trim()
        if (stripped.length !in 2..48 || stripped.count { it == ' ' } >= 4) return null
        if (!entry.matches(stripped)) return null
        if (heading.containsMatchIn(stripped) || category.matches(stripped)) return null
        return stripped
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
