package com.studybuddy.feature.conjugation.drill

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.mlkit.vision.digitalink.Ink
import com.studybuddy.core.common.constants.PointValues
import com.studybuddy.core.domain.model.LearningMode
import com.studybuddy.core.domain.model.PointSource
import com.studybuddy.core.domain.model.conjugation.AtelierCard
import com.studybuddy.core.domain.model.conjugation.ConjugationTense
import com.studybuddy.core.domain.repository.AtelierReviewRepository
import com.studybuddy.core.domain.usecase.conjugation.BuildDrillSessionUseCase
import com.studybuddy.core.domain.usecase.conjugation.CheckDrillAnswerUseCase
import com.studybuddy.core.domain.usecase.conjugation.DrillMode
import com.studybuddy.core.domain.usecase.conjugation.DrillVerdict
import com.studybuddy.core.domain.usecase.plan.RecordSessionUseCase
import com.studybuddy.core.domain.usecase.points.AwardPointsUseCase
import com.studybuddy.shared.ink.InkRecognitionManager
import com.studybuddy.shared.tts.TtsManager
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock

enum class DrillPhase { LOADING, DRILLING, RESULTS }

enum class DrillInputMode { KEYBOARD, STYLUS }

/**
 * The feedback ladder. Near-misses and hearing slips are free retries that
 * never climb it; only a truly wrong form moves Locate → Hint → Copy.
 */
sealed interface DrillFeedback {
    data object Idle : DrillFeedback

    /** Right letters, wrong accents — glow, free retry, full points. */
    data object AccentGlow : DrillFeedback

    /** Apostrophe/spacing slip — glow, free retry, full points. */
    data object ElisionGlow : DrillFeedback

    /** Right form, wrong person: a hearing slip; audio replays, free retry. */
    data object ListenAgain : DrillFeedback

    /** Attempt 1: show where it went wrong, not what is right. */
    data class Locate(val matchedPrefixLength: Int) : DrillFeedback

    /** Attempt 2: the skeleton with the tricky part blanked, plus a slow replay. */
    data class Hint(val skeleton: String) : DrillFeedback

    /** Attempt 3: reveal — write it once to plant it. */
    data class Copy(val correct: String) : DrillFeedback

    data class Correct(
        val pointsEarned: Int,
        val praiseSeed: Int,
    ) : DrillFeedback
}

/** One garden cell that grew this session (box went up). */
data class DrillGrowth(
    val verbInfinitive: String,
    val tense: ConjugationTense,
    val fromBox: Int,
    val toBox: Int,
)

data class DrillState(
    val phase: DrillPhase = DrillPhase.LOADING,
    val cards: List<AtelierCard> = emptyList(),
    /**
     * How many cards the session promised at the start. Requeued cards are
     * appended beyond this, so the progress counter never moves further away
     * from a child who is struggling.
     */
    val plannedTotal: Int = 0,
    val index: Int = 0,
    val input: String = "",
    val inputMode: DrillInputMode = DrillInputMode.KEYBOARD,
    val isRecognizingInk: Boolean = false,
    val inkFailed: Boolean = false,
    val isInkModelReady: Boolean = false,
    val feedback: DrillFeedback = DrillFeedback.Idle,
    val wrongAttempts: Int = 0,
    val combo: Int = 0,
    val comboPaused: Boolean = false,
    val sessionPoints: Int = 0,
    val firstTryCount: Int = 0,
    val resolvedCount: Int = 0,
    val growths: List<DrillGrowth> = emptyList(),
) {
    val currentCard: AtelierCard? get() = cards.getOrNull(index)
    val total: Int get() = cards.size
    val isCopyMode: Boolean get() = wrongAttempts >= 3 && !isResolved
    val isResolved: Boolean get() = feedback is DrillFeedback.Correct

    /**
     * True while re-writing a card that already stumbled earlier this session.
     * It was scored and rescheduled the first time round, so this lap is for
     * confidence only.
     */
    val isBonusLap: Boolean get() = index >= plannedTotal
}

sealed interface DrillIntent {
    data class InputChanged(val value: String) : DrillIntent
    data class SetInputMode(val mode: DrillInputMode) : DrillIntent
    data class RecognizeInk(val ink: Ink) : DrillIntent
    data object Submit : DrillIntent
    data object Replay : DrillIntent
    data object Next : DrillIntent
    data object PlayAgain : DrillIntent
}

@HiltViewModel
class DrillViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val buildSession: BuildDrillSessionUseCase,
    private val checkAnswer: CheckDrillAnswerUseCase,
    private val reviewRepository: AtelierReviewRepository,
    private val awardPointsUseCase: AwardPointsUseCase,
    private val recordSession: RecordSessionUseCase,
    private val ttsManager: TtsManager,
    private val inkRecognitionManager: InkRecognitionManager,
    private val activeProfile: com.studybuddy.core.domain.repository.ActiveProfileProvider =
        com.studybuddy.core.domain.repository.ActiveProfileProvider.Default,
) : ViewModel() {

    private val mode: DrillMode = DrillMode.valueOf(checkNotNull(savedStateHandle["mode"]))
    private val verbId: String? = savedStateHandle["verbId"]
    private val tense: ConjugationTense? =
        savedStateHandle.get<String>("tense")?.let { ConjugationTense.valueOf(it) }

    private val _state = MutableStateFlow(DrillState())
    val state: StateFlow<DrillState> = _state.asStateFlow()

    // Recognition can finish out of order, even after switching tools, clearing or advancing.
    private var inkRequest = 0L

    /** Cards already requeued once — a card never loops the session twice. */
    private val requeuedKeys = mutableSetOf<Triple<String, ConjugationTense, String>>()

    init {
        prepareInkRecognizer()
        loadSession()
    }

    /**
     * The Atelier is French-only, so the handwriting recognizer is set up for
     * French up front. Without this the recognizer stays null and every stylus
     * submission fails with "could not read it", no matter how it was written.
     */
    private fun prepareInkRecognizer() {
        viewModelScope.launch {
            val ready = inkRecognitionManager.ensureModelReady(INK_LANGUAGE_TAG)
            if (ready) {
                inkRecognitionManager.initialize(INK_LANGUAGE_TAG)
            }
            _state.update { it.copy(isInkModelReady = ready) }
        }
    }

    fun onIntent(intent: DrillIntent) {
        when (intent) {
            is DrillIntent.InputChanged -> {
                if (_state.value.isResolved) return
                inkRequest++
                _state.update { it.copy(input = intent.value, inkFailed = false, isRecognizingInk = false) }
            }

            is DrillIntent.SetInputMode -> {
                if (_state.value.inputMode == intent.mode || _state.value.isResolved) return
                inkRequest++
                _state.update {
                    it.copy(inputMode = intent.mode, input = "", inkFailed = false, isRecognizingInk = false)
                }
            }

            is DrillIntent.RecognizeInk -> recognizeInk(intent.ink)
            DrillIntent.Submit -> submit()
            DrillIntent.Replay -> speakCurrent()
            DrillIntent.Next -> next()
            DrillIntent.PlayAgain -> {
                requeuedKeys.clear()
                inkRequest++
                val old = _state.value
                _state.value = DrillState(inputMode = old.inputMode, isInkModelReady = old.isInkModelReady)
                if (!old.isInkModelReady) prepareInkRecognizer()
                loadSession()
            }
        }
    }

    private fun loadSession() {
        viewModelScope.launch {
            val cards = buildSession(
                mode = mode,
                profileId = activeProfile.currentProfileId(),
                now = Clock.System.now(),
                verbId = verbId,
                tense = tense,
            )
            _state.update {
                it.copy(phase = DrillPhase.DRILLING, cards = cards, plannedTotal = cards.size)
            }
            speakCurrent()
        }
    }

    private fun submit() {
        val current = _state.value
        val card = current.currentCard ?: return
        if (current.isResolved || current.isRecognizingInk || current.input.isBlank()) return

        if (current.isCopyMode) {
            submitCopy(card)
            return
        }

        val result = checkAnswer(current.input, card)
        when (result.verdict) {
            DrillVerdict.CORRECT -> resolve(card, result.expected)
            DrillVerdict.ACCENT_MISS -> _state.update { it.copy(feedback = DrillFeedback.AccentGlow) }
            DrillVerdict.ELISION_MISS -> _state.update { it.copy(feedback = DrillFeedback.ElisionGlow) }
            DrillVerdict.WRONG_PRONOUN -> {
                _state.update { it.copy(feedback = DrillFeedback.ListenAgain) }
                speakCurrent()
            }

            DrillVerdict.WRONG -> climbLadder(result.expected, result.matchedPrefixLength)
        }
    }

    private fun climbLadder(
        expected: String,
        matchedPrefixLength: Int,
    ) {
        val attempts = _state.value.wrongAttempts + 1
        val feedback = when {
            attempts == 1 -> DrillFeedback.Locate(matchedPrefixLength)
            attempts == 2 -> {
                speakCurrent(slow = true)
                val card = _state.value.currentCard ?: return
                val prefix = card.cue.withSubject("")
                val typedLength = if (_state.value.input.trimStart().lowercase().replace(
                        '’',
                        '\'',
                    ).startsWith(prefix)
                ) {
                    matchedPrefixLength - prefix.length
                } else {
                    matchedPrefixLength
                }
                DrillFeedback.Hint(prefix + skeleton(expected, typedLength))
            }

            else -> DrillFeedback.Copy(expected)
        }
        _state.update {
            it.copy(
                wrongAttempts = attempts,
                feedback = feedback,
                // The reveal asks the child to write it fresh.
                input = if (feedback is DrillFeedback.Copy) "" else it.input,
            )
        }
    }

    private fun submitCopy(card: AtelierCard) {
        val result = checkAnswer(_state.value.input, card)
        when (result.verdict) {
            DrillVerdict.CORRECT -> resolve(card, result.expected)
            DrillVerdict.ACCENT_MISS -> _state.update { it.copy(feedback = DrillFeedback.AccentGlow) }
            DrillVerdict.ELISION_MISS -> _state.update { it.copy(feedback = DrillFeedback.ElisionGlow) }
            // Still copying: keep the model answer on screen, no further penalty.
            else -> _state.update { it.copy(feedback = DrillFeedback.Copy(card.cue.answer)) }
        }
    }

    private fun resolve(
        card: AtelierCard,
        answer: String,
    ) {
        val current = _state.value
        val firstTry = current.wrongAttempts == 0
        val viaCopy = current.isCopyMode
        val bonusLap = current.isBonusLap
        val base = when {
            // Paying again here would make stumbling worth more than knowing it.
            bonusLap -> 0
            firstTry -> PointValues.CONJUGATION_DRILL_FIRST_TRY
            viaCopy -> PointValues.CONJUGATION_DRILL_COPY
            else -> PointValues.CONJUGATION_DRILL_RETRY
        }
        val stylusBonus = if (!bonusLap && current.inputMode == DrillInputMode.STYLUS && !viaCopy) {
            PointValues.CONJUGATION_DRILL_STYLUS_BONUS
        } else {
            0
        }
        val points = base + stylusBonus

        inkRequest++
        ttsManager.speak(card.cue.withSubject(answer), Locale.FRENCH)
        _state.update {
            it.copy(
                feedback = DrillFeedback.Correct(
                    pointsEarned = points,
                    praiseSeed = it.resolvedCount,
                ),
                input = answer,
                sessionPoints = it.sessionPoints + points,
                firstTryCount = it.firstTryCount + if (firstTry && !bonusLap) 1 else 0,
                resolvedCount = it.resolvedCount + 1,
                combo = if (firstTry) it.combo + 1 else it.combo,
                comboPaused = !firstTry,
            )
        }

        // Re-recording would undo the lapse the child just earned: the card
        // would be demoted and promoted back within the same minute, and
        // spaced repetition needs the spacing.
        if (bonusLap) return

        // A stumbled card silently returns near the end of the session, so the
        // last thing the child does with it is write it right, unaided.
        if (!firstTry) {
            val key = Triple(card.verb.id, card.tense, card.person.name)
            if (requeuedKeys.add(key)) {
                _state.update { it.copy(cards = it.cards + card) }
            }
        }

        viewModelScope.launch {
            val activeId = activeProfile.currentProfileId()
            val outcome = reviewRepository.recordAnswer(
                profileId = activeId,
                verbId = card.verb.id,
                tense = card.tense,
                person = card.person,
                correct = firstTry,
                now = Clock.System.now(),
            )
            val fromBox = outcome.previousBox ?: 0
            if (outcome.review.box > fromBox) {
                _state.update {
                    it.copy(
                        growths = it.growths + DrillGrowth(
                            verbInfinitive = card.verb.infinitive,
                            tense = card.tense,
                            fromBox = fromBox,
                            toBox = outcome.review.box,
                        ),
                    )
                }
            }
            awardPointsUseCase(
                profileId = activeId,
                basePoints = points,
                streak = 0,
                source = PointSource.CONJUGATION,
                reason = "Atelier drill: ${card.verb.id}/${card.tense.name}/${card.person.name}",
            )
        }
    }

    private fun next() {
        val current = _state.value
        // Without the phase guard a fast double-tap on the last card runs
        // finish() twice and awards the session bonus again.
        if (current.phase != DrillPhase.DRILLING || !current.isResolved) return
        inkRequest++
        if (current.index + 1 >= current.cards.size) {
            finish()
            return
        }
        _state.update {
            it.copy(
                index = it.index + 1,
                input = "",
                feedback = DrillFeedback.Idle,
                wrongAttempts = 0,
                inkFailed = false,
            )
        }
        speakCurrent()
    }

    private fun finish() {
        if (_state.value.phase == DrillPhase.RESULTS) return
        _state.update { it.copy(phase = DrillPhase.RESULTS) }
        viewModelScope.launch {
            val activeId = activeProfile.currentProfileId()
            awardPointsUseCase(
                profileId = activeId,
                basePoints = PointValues.CONJUGATION_DRILL_SESSION_COMPLETE,
                streak = 0,
                source = PointSource.CONJUGATION,
                reason = "Atelier drill session complete (${mode.name})",
            )
            recordSession(profileId = activeId, mode = LearningMode.ATELIER)
        }
        _state.update {
            it.copy(sessionPoints = it.sessionPoints + PointValues.CONJUGATION_DRILL_SESSION_COMPLETE)
        }
    }

    private fun recognizeInk(ink: Ink) {
        val current = _state.value
        if (current.phase != DrillPhase.DRILLING || current.isResolved ||
            current.inputMode != DrillInputMode.STYLUS
        ) {
            return
        }
        val request = ++inkRequest
        _state.update { it.copy(isRecognizingInk = true, inkFailed = false) }
        viewModelScope.launch {
            val result = inkRecognitionManager.recognize(ink)
            if (request != inkRequest) return@launch
            _state.update {
                it.copy(
                    isRecognizingInk = false,
                    input = result.getOrNull()?.lowercase().orEmpty(),
                    inkFailed = result.isFailure,
                )
            }
        }
    }

    private fun speakCurrent(slow: Boolean = false) {
        val state = _state.value
        val card = state.currentCard ?: return
        val text = if (state.isResolved) {
            card.cue.withSubject(state.input)
        } else {
            card.spokenClue
        }
        if (slow) {
            ttsManager.speak(text, Locale.FRENCH, speed = SLOW_SPEECH_RATE)
        } else {
            ttsManager.speak(text, Locale.FRENCH)
        }
    }

    /** Keep at least one letter hidden, including single-letter forms like "a". */
    private fun skeleton(
        expected: String,
        matchedPrefixLength: Int,
    ): String {
        val keep = maxOf(matchedPrefixLength, 1).coerceAtMost(expected.lastIndex)
        return expected.mapIndexed { i, c -> if (i < keep || c == ' ') c else '_' }.joinToString("")
    }

    override fun onCleared() {
        ttsManager.stop()
        super.onCleared()
    }

    companion object {
        const val SLOW_SPEECH_RATE = 0.7f

        /** French-only handwriting model — same tag the dictée feature uses. */
        const val INK_LANGUAGE_TAG = "fr"
    }
}
