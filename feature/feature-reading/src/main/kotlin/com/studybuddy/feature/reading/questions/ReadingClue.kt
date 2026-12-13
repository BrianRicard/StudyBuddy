package com.studybuddy.feature.reading.questions

import com.studybuddy.core.domain.model.ReadingPassage
import com.studybuddy.core.domain.model.ReadingQuestion
import com.studybuddy.core.domain.model.ReadingQuestionType

internal data class ReadingClue(val before: String?, val sentence: String, val after: String?)

/** Follow the same sentence boundaries as the reader and Find in Text.
 * Do not guess an index when the passage or question came from another source.
 */
internal fun ReadingPassage.clueFor(question: ReadingQuestion): ReadingClue? {
    if (isUserScanned || question.passageId != id) return null
    val index = question.evidenceSentenceIndex
    if (question.type == ReadingQuestionType.FIND_IN_TEXT && question.correctAnswer.toIntOrNull() != index) {
        return null
    }
    val sentences = ReadingPassage.splitSentences(passage)
    val sentence = sentences.getOrNull(index) ?: return null
    return ReadingClue(sentences.getOrNull(index - 1), sentence, sentences.getOrNull(index + 1))
}
