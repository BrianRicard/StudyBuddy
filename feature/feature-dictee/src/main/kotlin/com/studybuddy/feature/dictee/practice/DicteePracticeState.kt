package com.studybuddy.feature.dictee.practice

import androidx.annotation.StringRes
import com.google.mlkit.vision.digitalink.Ink
import com.studybuddy.core.domain.model.DicteeWord
import com.studybuddy.core.domain.model.InputMode
import com.studybuddy.core.domain.model.frenchSpellingClue
import com.studybuddy.core.domain.model.frenchSpellingVariant
import com.studybuddy.core.domain.model.isHomeworkList
import kotlinx.serialization.Serializable

/**
 * Session state machine — mirrors the Poems section flow rhythm.
 */
enum class DicteeSessionState {
    /** Word loaded, waiting for child to tap Listen. */
    IDLE,

    /** Audio is playing — speaker button pulses. */
    LISTENING,

    /** Child is typing or selecting tiles. */
    TYPING,

    /** Child is writing on the canvas. */
    HANDWRITING,

    /** Brief processing animation after Check is tapped. */
    CHECKING,

    /** Results displayed with letter-level feedback + stars. */
    SCORED,
}

data class DicteePracticeState(
    val listTitle: String = "",
    val isChallengeMode: Boolean = false,
    val words: List<DicteeWord> = emptyList(),
    val currentIndex: Int = 0,
    val sessionState: DicteeSessionState = DicteeSessionState.IDLE,
    val userInput: String = "",
    val inputMode: InputMode = InputMode.KEYBOARD,
    val feedback: DicteeWordScore? = null,
    val retriedCurrentWord: Boolean = false,
    val sessionResults: List<DicteeWordScore> = emptyList(),
    val sessionScore: Int = 0,
    val mistakes: List<Int> = emptyList(),
    val resumed: Boolean = false,
    val revisitingSkipped: Boolean = false,
    val sentenceTurn: Int = 0,
    val speechUnavailable: Boolean = false,
    val french: Boolean = true,
    val currentWordFrench: Boolean = true,
    val isReview: Boolean = false,
    val homeworkCredit: Boolean? = null,
    val streak: Int = 0,
    val isPlaying: Boolean = false,
    val hasListenedAtLeastOnce: Boolean = false,
    val hintVisible: Boolean = false,
    val replayCount: Int = 0,

    // Handwriting-specific
    val recognizedText: String? = null,
    val recognitionPending: Boolean = false,
    @StringRes val recognitionErrorResId: Int? = null,
    val isInkModelReady: Boolean = false,

    // Letter tile-specific
    val letterTiles: List<LetterTile> = emptyList(),
    val answerSlots: List<Char?> = emptyList(),
) {
    val currentWord: DicteeWord? get() = words.getOrNull(currentIndex)
    val spellingClue: String? get() = currentWord?.takeIf { currentWordFrench }
        ?.let { frenchSpellingClue(it.word, sentenceTurn) }
    internal val hasAnotherSentence: Boolean get() = currentWord?.let {
        currentWordFrench && spellingClue != frenchSpellingClue(it.word, sentenceTurn + 1)
    } == true
    internal val alternateSpelling: String? get() =
        if (currentWordFrench) currentWord?.word?.let(::frenchSpellingVariant) else null
    val progress: Float get() = if (words.isEmpty()) 0f else currentIndex.toFloat() / words.size
    val isComplete: Boolean get() = words.isNotEmpty() && currentIndex >= words.size
    val attemptedEveryWord: Boolean get() = words.isNotEmpty() && sessionResults.size == words.size &&
        sessionResults.all { it.childAnswer.isNotBlank() }
    val totalWords: Int get() = words.size
    val homeworkList: Boolean get() = !isReview && french && isHomeworkList(words)
    val mayFinishAsPractice: Boolean get() = revisitingSkipped && currentIndex == words.lastIndex
    val canAnswer: Boolean get() = hasListenedAtLeastOnce || speechUnavailable
    val isInputEnabled: Boolean get() = canAnswer &&
        sessionState != DicteeSessionState.CHECKING &&
        sessionState != DicteeSessionState.SCORED
    internal fun outcome(index: Int): SpellingOutcome = when {
        sessionResults[index].childAnswer.isBlank() -> SpellingOutcome.SKIPPED
        !sessionResults[index].isCorrect -> SpellingOutcome.LEARNING
        index in mistakes -> SpellingOutcome.CORRECTED
        else -> SpellingOutcome.FIRST_TRY
    }

    internal val trickyWords: List<DicteeWord> get() = sessionResults.indices
        .filter { outcome(it) != SpellingOutcome.FIRST_TRY }
        .map { words[it] }

    val averageStars: Int get() {
        if (sessionResults.none { it.childAnswer.isNotBlank() }) return 0
        val avg = sessionResults.map { it.starRating }.average()
        return kotlin.math.ceil(avg).toInt().coerceIn(1, 5)
    }
}

internal enum class SpellingOutcome { FIRST_TRY, CORRECTED, LEARNING, SKIPPED }

@Serializable
data class LetterTile(
    val letter: Char,
    val originalIndex: Int,
    val isUsed: Boolean = false,
)

sealed interface DicteePracticeIntent {
    data object ReviewTrickyWords : DicteePracticeIntent
    data object ReturnToSummary : DicteePracticeIntent
    data object PlayWord : DicteePracticeIntent
    data object PlayWordSlow : DicteePracticeIntent
    data object AnotherSentence : DicteePracticeIntent
    data class UpdateInput(val text: String) : DicteePracticeIntent
    data class SwitchInputMode(val mode: InputMode) : DicteePracticeIntent
    data object ShowHint : DicteePracticeIntent
    data object CheckAnswer : DicteePracticeIntent
    data object NextWord : DicteePracticeIntent
    data object RetryWord : DicteePracticeIntent
    data object SkipWord : DicteePracticeIntent
    data object FinishAsPractice : DicteePracticeIntent
    data class HandwritingRecognized(val text: String) : DicteePracticeIntent
    data class RecognizeInk(val ink: Ink) : DicteePracticeIntent

    // Letter tile intents
    data class TapTile(val tileIndex: Int) : DicteePracticeIntent
    data class RemoveFromSlot(val slotIndex: Int) : DicteePracticeIntent
}

sealed interface DicteePracticeEffect {
    data class WordScored(val correct: Boolean) : DicteePracticeEffect
    data class ShowPoints(val points: Int) : DicteePracticeEffect
    data object NavigateToResults : DicteePracticeEffect
}
