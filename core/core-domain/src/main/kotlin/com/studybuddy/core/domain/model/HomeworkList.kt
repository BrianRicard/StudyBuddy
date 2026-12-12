package com.studybuddy.core.domain.model

import java.text.Normalizer

fun isHomeworkLanguage(language: String): Boolean =
    language.substringBefore('-').substringBefore('_').equals("fr", ignoreCase = true)

/** The picker and the completed round use the same rule for duplicate spellings. */
fun isHomeworkList(words: List<DicteeWord>): Boolean = words.asSequence()
    .map { Normalizer.normalize(it.word.trim().lowercase(), Normalizer.Form.NFC) }
    .filter { it.isNotBlank() }
    .distinct()
    .take(3)
    .count() == 3
