package com.studybuddy.core.common.extensions

import java.text.Normalizer

/**
 * Accent-aware string comparison for dictée grading.
 *
 * @param target The correct word
 * @param strict If true, accents must match exactly. If false, base characters are compared.
 * @return true if the strings match under the given strictness
 */
fun String.matchesWord(
    target: String,
    strict: Boolean = false,
): Boolean {
    val answer = normalizedSpelling()
    val expected = target.normalizedSpelling()
    return if (strict) answer == expected else normalize(answer) == normalize(expected)
}

private val spellingSpaces = Regex("[\\s\\p{Zs}]+")
private val spellingApostrophes = Regex("[‘’ʼ]")
private val spellingHyphens = Regex("[‐‑–]")

/** Keyboards and dictation can change the typography, but separators still matter. */
fun String.normalizedSpelling(): String =
    Normalizer.normalize(trim().lowercase(), Normalizer.Form.NFC)
        .replace(spellingApostrophes, "'")
        .replace(spellingHyphens, "-")
        .replace(spellingSpaces, " ")

/**
 * Strips diacritical marks from a string using Unicode NFD normalization.
 */
fun String.stripAccents(): String = normalize(this)

private fun normalize(s: String): String = Normalizer.normalize(s, Normalizer.Form.NFD)
    .replace(Regex("[\\p{InCombiningDiacriticalMarks}]"), "")
    .lowercase()
    .trim()
