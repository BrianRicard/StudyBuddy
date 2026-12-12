package com.studybuddy.core.domain.model

import com.studybuddy.core.common.extensions.normalizedSpelling
import com.studybuddy.core.common.locale.SupportedLocale

fun isHomeworkLanguage(language: String): Boolean =
    SupportedLocale.fromCode(language) == SupportedLocale.FRENCH

/** The picker and the completed round use the same rule for duplicate spellings. */
fun isHomeworkList(words: List<DicteeWord>): Boolean = words.asSequence()
    .map { it.word.normalizedSpelling() }
    .filter { it.isNotBlank() }
    .distinct()
    .take(3)
    .count() == 3
