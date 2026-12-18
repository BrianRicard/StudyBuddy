package com.studybuddy.feature.dictee.practice

import com.studybuddy.core.common.extensions.matchesWord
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
    val revisitingSkipped: Boolean = false,
    val version: Int = 1,
    // Each attempt updates mastery immediately. Even if that count changes,
    // keep the same sentence for a partially typed answer or a retry.
    val sentenceTurn: Int = 0,
) {
    @Serializable
    data class Word(val id: String, val spelling: String)

    @Serializable
    data class Answer(val text: String, val mode: InputMode, val accentStrict: Boolean = true)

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
            DicteeScorer.scoreWord(word.word, answer.text, language(word), answer.mode, answer.accentStrict)
        }
        val feedback = scores.getOrNull(index)
        // V1 saved skips as mistakes. They were never graded and are now deferred.
        val misses = if (version == 1) {
            val attempts = mistakes.filterNot { scores.getOrNull(it)?.childAnswer == "" }
            val incorrect = scores.indices.filter { !scores[it].isCorrect && scores[it].childAnswer.isNotBlank() }
            (attempts + incorrect).distinct()
        } else {
            mistakes
        }
        // A draft from before accepted variants may have counted a correct first
        // answer as a miss. Never erase a known retry or a new draft's history.
        val regraded = if (version < 3) {
            scores.indices.filter { i ->
                val answer = scores[i]
                !(i == index && retried) && answer.isCorrect &&
                    !answer.childAnswer.matchesWord(ordered[i].word, strict = answer.accentStrict)
            }
        } else {
            emptyList()
        }
        return state.copy(
            words = ordered,
            currentIndex = index,
            sentenceTurn = sentenceTurn,
            userInput = input,
            inputMode = mode,
            recognizedText = input.takeIf { mode == InputMode.HANDWRITING },
            revisitingSkipped = revisitingSkipped,
            sessionResults = scores,
            feedback = feedback,
            sessionState = if (feedback == null) DicteeSessionState.IDLE else DicteeSessionState.SCORED,
            retriedCurrentWord = retried,
            mistakes = misses - regraded.toSet(),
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
        sessionResults.map { DicteeCheckpoint.Answer(it.childAnswer, it.inputMode, it.accentStrict) },
        mistakes, retriedCurrentWord, hasListenedAtLeastOnce, streak, letterTiles, answerSlots, revisitingSkipped,
        version = 3,
        sentenceTurn = sentenceTurn,
    ),
)
