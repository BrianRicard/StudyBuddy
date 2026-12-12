package com.studybuddy.feature.dictee.practice

import com.studybuddy.core.domain.model.DicteeWord
import com.studybuddy.core.domain.model.InputMode
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Rebind the original exercise order to current mastery records. Edits invalidate a draft. */
@Serializable
internal data class DicteeCheckpoint(
    val words: List<Word>,
    val index: Int,
    val input: String,
    val mode: InputMode,
    val answers: List<Answer>,
    val mistakes: List<Int>,
    val retried: Boolean,
    val listened: Boolean,
    val streak: Int,
    val tiles: List<LetterTile>,
    val slots: List<Char?>,
) {
    @Serializable
    data class Word(val id: String, val spelling: String)

    @Serializable
    data class Answer(val text: String, val mode: InputMode)

    fun restore(
        state: DicteePracticeState,
        available: List<DicteeWord>,
        language: (DicteeWord) -> String,
    ): DicteePracticeState {
        require(index in words.indices && answers.size in index..index + 1)
        val byId = available.associateBy { it.id }
        val ordered = words.map { stored -> byId.getValue(stored.id).also { require(it.word == stored.spelling) } }
        val scores = answers.mapIndexed { i, answer ->
            val word = ordered[i]
            DicteeScorer.scoreWord(word.word, answer.text, language(word), answer.mode)
        }
        val feedback = scores.getOrNull(index)
        return state.copy(
            words = ordered,
            currentIndex = index,
            userInput = input,
            inputMode = mode,
            sessionResults = scores,
            feedback = feedback,
            sessionState = if (feedback == null) DicteeSessionState.IDLE else DicteeSessionState.SCORED,
            retriedCurrentWord = retried,
            mistakes = mistakes,
            hasListenedAtLeastOnce = listened,
            streak = streak,
            letterTiles = tiles,
            answerSlots = slots,
            resumed = true,
        )
    }
}

internal fun DicteePracticeState.snapshot(): String = Json.encodeToString(
    DicteeCheckpoint(
        words.map { DicteeCheckpoint.Word(it.id, it.word) },
        currentIndex, userInput, inputMode,
        sessionResults.map { DicteeCheckpoint.Answer(it.childAnswer, it.inputMode) },
        mistakes, retriedCurrentWord, hasListenedAtLeastOnce, streak, letterTiles, answerSlots,
    ),
)
