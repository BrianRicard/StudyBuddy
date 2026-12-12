package com.studybuddy.core.common

private val wordBoundary = Regex("\\s+")

/** Ignore punctuation and hesitations, except when the author actually wrote the word. */
fun spokenWords(
    transcription: String,
    expected: List<String>,
    fillers: Set<String>,
): List<String> {
    // A recognizer may transcribe a contraction such as French “n'a” as “na” (a German filler).
    fun clean(word: String) = word.filter(Char::isLetterOrDigit).lowercase()
    val required = expected.mapTo(mutableSetOf(), ::clean)
    return transcription.split(wordBoundary)
        .map(::clean)
        .filter { it.isNotEmpty() && (it !in fillers || it in required) }
}
