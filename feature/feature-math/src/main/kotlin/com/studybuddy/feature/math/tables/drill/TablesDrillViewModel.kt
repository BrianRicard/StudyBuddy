package com.studybuddy.feature.math.tables.drill

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studybuddy.core.common.constants.PointValues
import com.studybuddy.core.common.practice.PracticeDrafts
import com.studybuddy.core.common.practice.PracticeKey
import com.studybuddy.core.domain.model.LearningMode
import com.studybuddy.core.domain.model.PointSource
import com.studybuddy.core.domain.model.mathfacts.FactDrillStyle
import com.studybuddy.core.domain.model.mathfacts.MathFact
import com.studybuddy.core.domain.model.mathfacts.TablesCard
import com.studybuddy.core.domain.model.srs.LeitnerSchedule
import com.studybuddy.core.domain.repository.MathFactsReviewRepository
import com.studybuddy.core.domain.repository.ProfileRepository
import com.studybuddy.core.domain.usecase.mathfacts.BuildTablesSessionUseCase
import com.studybuddy.core.domain.usecase.mathfacts.CheckTablesAnswerUseCase
import com.studybuddy.core.domain.usecase.mathfacts.TablesMode
import com.studybuddy.core.domain.usecase.mathfacts.TablesVerdict
import com.studybuddy.core.domain.usecase.plan.RecordSessionUseCase
import com.studybuddy.core.domain.usecase.points.AwardPointsUseCase
import com.studybuddy.shared.tts.TtsManager
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.Clock
import kotlinx.serialization.json.Json

enum class TablesDrillPhase { LOADING, DRILLING, RESULTS, ERROR }

/**
 * The gentle ladder. A wrong answer never scolds: it offers another go, then
 * a strategy, then the answer itself to copy once.
 */
sealed interface TablesFeedback {
    data object Idle : TablesFeedback

    /** Attempt 1: "Presque !" — a free retry with no help yet. */
    data object Nudge : TablesFeedback

    /**
     * Attempt 2: the neighbouring fact, the way CE2 teaches it —
     * "7 × 7 = 49… alors 7 × 8 ?" (add one more row).
     */
    data class Strategy(
        val neighbor: MathFact,
        val neighborProduct: Int,
    ) : TablesFeedback

    /**
     * Attempt 2 for inverse division facts: connects division back to its
     * multiplication family ("Think: 7 × ? = 56").
     */
    data class DivisionStrategy(
        val table: Int,
        val product: Int,
    ) : TablesFeedback

    /** Attempt 3: reveal the answer and let the child type it once. */
    data class Copy(val answer: Int) : TablesFeedback

    data class Correct(
        val pointsEarned: Int,
        val praiseSeed: Int,
    ) : TablesFeedback
}

/** One fact that climbed a Leitner box this session. */
data class TablesGrowth(
    val fact: MathFact,
    val fromBox: Int,
    val toBox: Int,
)

data class TablesDrillState(
    val phase: TablesDrillPhase = TablesDrillPhase.LOADING,
    val style: FactDrillStyle = FactDrillStyle.MULTIPLICATION,
    val cards: List<TablesCard> = emptyList(),
    /** Parallel flag list indicating whether card `i` asks the inverse division fact. */
    val cardIsDivision: List<Boolean> = emptyList(),
    /**
     * How many cards the session promised at the start. Requeued facts are
     * appended beyond this, so the progress counter never moves further away
     * from a child who is struggling.
     */
    val plannedTotal: Int = 0,
    val index: Int = 0,
    val input: String = "",
    val feedback: TablesFeedback = TablesFeedback.Idle,
    val wrongAttempts: Int = 0,
    val combo: Int = 0,
    val comboPaused: Boolean = false,
    val sessionPoints: Int = 0,
    val firstTryCount: Int = 0,
    val resolvedCount: Int = 0,
    val growths: List<TablesGrowth> = emptyList(),
    val mistakes: List<String> = emptyList(),
    val resumed: Boolean = false,
    val homeworkCredit: Boolean? = null,
    val previouslyMissed: Set<MathFact> = emptySet(),
) {
    val currentCard: TablesCard? get() = cards.getOrNull(index)
    val isCurrentDivision: Boolean get() = cardIsDivision.getOrElse(index) { false }
    val currentPrompt: String
        get() {
            val fact = currentCard?.fact ?: return ""
            return if (isCurrentDivision) fact.divisionPrompt else fact.prompt
        }
    val total: Int get() = cards.size
    // Keep the first attempt (including the bonus lap) unaided.
    internal val coachingBoard: FactBoard?
        get() {
            val fact = currentCard?.fact ?: return null
            if (isResolved || wrongAttempts == 0) return null
            return FactBoard.start(fact, isCurrentDivision, isBonusLap || fact in previouslyMissed)
        }
    val isCopyMode: Boolean get() = feedback is TablesFeedback.Copy
    val isResolved: Boolean get() = feedback is TablesFeedback.Correct

    /**
     * True while re-answering a fact that already stumbled earlier this
     * session. It was scored and rescheduled the first time round, so this lap
     * is for confidence only.
     */
    val isBonusLap: Boolean get() = index >= plannedTotal
}

sealed interface TablesDrillIntent {
    /** A keypad digit. The custom pad means no IME and no stray characters. */
    data class Digit(val digit: Int) : TablesDrillIntent
    data object Backspace : TablesDrillIntent
    data object Submit : TablesDrillIntent
    data object Replay : TablesDrillIntent
    data object Next : TablesDrillIntent
    data object PlayAgain : TablesDrillIntent
}

@HiltViewModel
class TablesDrillViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val buildSession: BuildTablesSessionUseCase,
    private val checkAnswer: CheckTablesAnswerUseCase,
    private val reviewRepository: MathFactsReviewRepository,
    private val awardPointsUseCase: AwardPointsUseCase,
    private val ttsManager: TtsManager,
    private val recordSession: RecordSessionUseCase,
    private val drafts: PracticeDrafts = PracticeDrafts(),
    private val profiles: ProfileRepository? = null,
    private val activeProfile: com.studybuddy.core.domain.repository.ActiveProfileProvider =
        com.studybuddy.core.domain.repository.ActiveProfileProvider.Default,
) : ViewModel() {

    // The route is a public nav destination, so a bad argument must surface as
    // a friendly screen rather than an exception in the ViewModel constructor.
    private val mode: TablesMode? =
        savedStateHandle.get<String>("mode")?.let { raw -> TablesMode.entries.firstOrNull { it.name == raw } }
    private val table: Int? = savedStateHandle.get<String>("table")?.toIntOrNull()
    private val drillStyle: FactDrillStyle =
        savedStateHandle.get<String>("style")
            ?.let { raw -> FactDrillStyle.entries.firstOrNull { it.name == raw } }
            ?: FactDrillStyle.MULTIPLICATION

    private val _state = MutableStateFlow(TablesDrillState(style = drillStyle))
    val state: StateFlow<TablesDrillState> = _state.asStateFlow()

    /** Facts already requeued once, so a card never loops the session twice. */
    private val requeuedFacts = mutableSetOf<MathFact>()

    // A profile switch while a drill is open must not credit the next child.
    private lateinit var sessionProfileId: String
    private var key: PracticeKey? = null

    private fun checkpoint() {
        val slot = key ?: return
        val current = state.value
        if (current.phase != TablesDrillPhase.DRILLING) return
        if (current.resolvedCount == 0 && current.wrongAttempts == 0 && current.input.isEmpty()) return
        drafts.save(slot, current.cardIsDivision.any { !it }, current.snapshot())
    }

    init {
        loadSession()
    }

    fun onIntent(intent: TablesDrillIntent) {
        when (intent) {
            is TablesDrillIntent.Digit -> appendDigit(intent.digit)
            TablesDrillIntent.Backspace -> _state.update {
                if (it.isResolved) it else it.copy(input = it.input.dropLast(1))
            }

            TablesDrillIntent.Submit -> submit()
            TablesDrillIntent.Replay -> replay()
            TablesDrillIntent.Next -> next()
            TablesDrillIntent.PlayAgain -> {
                if (state.value.phase == TablesDrillPhase.RESULTS && state.value.homeworkCredit == null) return
                key?.let(drafts::clear)
                requeuedFacts.clear()
                _state.value = TablesDrillState(style = drillStyle)
                loadSession()
            }
        }
        checkpoint()
    }

    private fun appendDigit(digit: Int) {
        _state.update {
            // Products top out at 144, so three digits is already generous.
            if (it.isResolved || it.input.length >= MAX_INPUT_LENGTH) it else it.copy(input = it.input + digit)
        }
    }

    private fun loadSession() {
        val drillMode = mode ?: run {
            _state.update { it.copy(phase = TablesDrillPhase.ERROR) }
            return
        }
        viewModelScope.launch {
            // The session builder rejects unknown tables and the repository can
            // fail; either way the child gets a way out, not a crash.
            sessionProfileId = activeProfile.currentProfileId()
            val createdAt = profiles?.getProfile(sessionProfileId)?.first()?.createdAt?.toEpochMilliseconds() ?: 0L
            val slot = PracticeKey(
                sessionProfileId, createdAt, drafts.today(), "tables", drillMode.name,
                table?.takeIf { drillMode == TablesMode.TABLE }?.toString(), drillStyle.name,
            )
            key = slot
            // Fall back to the standard strategy when review history is unavailable.
            val previous = reviewRepository.getReviews(sessionProfileId)
                .catch { emit(emptyList()) }
                .firstOrNull().orEmpty()
                .filter { it.profileId == sessionProfileId && it.lapses > 0 && it.box < LeitnerSchedule.MAX_BOX }
                .mapTo(mutableSetOf()) { it.fact }
            drafts.load(slot)?.let { raw ->
                val restored = runCatching { Json.decodeFromString<TablesCheckpoint>(raw).restore(drillStyle) }
                    .getOrNull()
                if (restored != null) {
                    requeuedFacts.addAll(restored.cards.drop(restored.plannedTotal).map { it.fact })
                    _state.value = restored.copy(previouslyMissed = previous)
                    if (!restored.isResolved) replay()
                    return@launch
                }
                drafts.clear(slot)
            }
            val cards = runCatching {
                buildSession(
                    mode = drillMode,
                    profileId = sessionProfileId,
                    now = Clock.System.now(),
                    table = table,
                )
            }.getOrDefault(emptyList())

            if (cards.isEmpty()) {
                _state.update { it.copy(phase = TablesDrillPhase.ERROR) }
                return@launch
            }
            val divisionFlags = cards.indices.map { idx ->
                when (drillStyle) {
                    FactDrillStyle.MULTIPLICATION -> false
                    FactDrillStyle.DIVISION -> true
                    FactDrillStyle.FACT_FAMILIES -> idx % 2 == 1
                }
            }
            _state.update {
                it.copy(
                    phase = TablesDrillPhase.DRILLING,
                    cards = cards,
                    cardIsDivision = divisionFlags,
                    plannedTotal = cards.size,
                    previouslyMissed = previous,
                )
            }
            speakCurrent()
        }
    }

    private fun submit() {
        val current = _state.value
        val card = current.currentCard ?: return
        if (current.isResolved || current.input.isBlank()) return

        val isDivision = current.isCurrentDivision
        if (isDivision) {
            val expected = card.fact.multiplicand
            val answered = current.input.trim().toIntOrNull()
            if (answered == expected) {
                resolve(card, isDivision = true)
            } else if (current.isCopyMode) {
                _state.update { it.copy(input = "", feedback = TablesFeedback.Copy(expected)) }
            } else {
                climbLadder(card.fact, expected, isDivision = true)
            }
        } else {
            val result = checkAnswer(current.input, card.fact)
            when (result.verdict) {
                TablesVerdict.CORRECT -> resolve(card, isDivision = false)
                TablesVerdict.WRONG ->
                    if (current.isCopyMode) {
                        // Still copying: keep the answer on screen, never penalise again.
                        _state.update { it.copy(input = "", feedback = TablesFeedback.Copy(result.expected)) }
                    } else {
                        climbLadder(card.fact, result.expected, isDivision = false)
                    }
            }
        }
    }

    private fun climbLadder(
        fact: MathFact,
        expected: Int,
        isDivision: Boolean,
    ) {
        val attempts = _state.value.wrongAttempts + 1
        val neighbor = fact.hintNeighbor
        val feedback = when {
            attempts == 1 -> TablesFeedback.Nudge
            attempts == 2 && isDivision -> {
                speakDivisionStrategy(fact)
                TablesFeedback.DivisionStrategy(table = fact.table, product = fact.product)
            }
            // ×1 facts have no smaller neighbour, so they skip straight to the reveal.
            attempts == 2 && neighbor != null -> {
                speakStrategy(neighbor, fact)
                TablesFeedback.Strategy(neighbor = neighbor, neighborProduct = neighbor.product)
            }

            else -> TablesFeedback.Copy(expected)
        }
        _state.update {
            it.copy(
                wrongAttempts = attempts,
                mistakes = (it.mistakes + it.currentPrompt).distinct(),
                feedback = feedback,
                // Clear the wrong number so the child starts the next try fresh.
                input = "",
            )
        }
    }

    private fun resolve(
        card: TablesCard,
        isDivision: Boolean,
    ) {
        val current = _state.value
        val firstTry = current.wrongAttempts == 0
        val viaCopy = current.isCopyMode
        val bonusLap = current.isBonusLap
        val points = when {
            // Paying again here would make stumbling worth more than knowing it.
            bonusLap -> 0
            firstTry -> PointValues.MATH_FACTS_FIRST_TRY
            viaCopy -> PointValues.MATH_FACTS_COPY
            else -> PointValues.MATH_FACTS_RETRY
        }
        val expectedAnswer = if (isDivision) card.fact.multiplicand else card.fact.product

        speakAnswer(card.fact, isDivision)
        _state.update {
            it.copy(
                feedback = TablesFeedback.Correct(pointsEarned = points, praiseSeed = it.resolvedCount),
                input = expectedAnswer.toString(),
                sessionPoints = it.sessionPoints + points,
                firstTryCount = it.firstTryCount + if (firstTry && !bonusLap) 1 else 0,
                resolvedCount = it.resolvedCount + 1,
                combo = if (firstTry) it.combo + 1 else it.combo,
                comboPaused = !firstTry,
            )
        }

        // Re-recording would undo the lapse the child just earned: the fact
        // would be demoted and promoted back within the same minute, and
        // spaced repetition needs the spacing.
        if (bonusLap) return

        // A stumbled fact quietly returns near the end, so the last thing the
        // child does with it is answer it unaided.
        if (!firstTry && requeuedFacts.add(card.fact)) {
            _state.update {
                it.copy(
                    cards = it.cards + card,
                    cardIsDivision = it.cardIsDivision + isDivision,
                )
            }
        }

        val activeId = sessionProfileId
        // Saving an answer must survive an immediate Back tap.
        viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            withContext(NonCancellable) { saveAnswer(activeId, card, firstTry, isDivision, points) }
        }
    }

    private suspend fun saveAnswer(
        activeId: String,
        card: TablesCard,
        firstTry: Boolean,
        isDivision: Boolean,
        points: Int,
    ) {
        val outcome = reviewRepository.recordAnswer(
            profileId = activeId,
            table = card.fact.table,
            multiplicand = card.fact.multiplicand,
            correct = firstTry,
            now = Clock.System.now(),
        )
        val fromBox = outcome.previousBox ?: 0
        if (outcome.review.box > fromBox) {
            _state.update {
                it.copy(
                    growths = it.growths + TablesGrowth(
                        fact = card.fact,
                        fromBox = fromBox,
                        toBox = outcome.review.box,
                    ),
                )
            }
        }
        val promptLabel = if (isDivision) card.fact.divisionPrompt else card.fact.prompt
        awardPointsUseCase(
            profileId = activeId,
            basePoints = points,
            streak = 0,
            source = PointSource.MATH,
            reason = "Tables drill: $promptLabel",
        )
    }

    private fun next() {
        val current = _state.value
        // Without the phase guard a fast double-tap on the last card runs
        // finish() twice and awards the session bonus again.
        if (current.phase != TablesDrillPhase.DRILLING || !current.isResolved) return
        if (current.index + 1 >= current.cards.size) {
            finish()
            return
        }
        _state.update {
            it.copy(
                index = it.index + 1,
                input = "",
                feedback = TablesFeedback.Idle,
                wrongAttempts = 0,
            )
        }
        speakCurrent()
    }

    private fun finish() {
        if (_state.value.phase == TablesDrillPhase.RESULTS) return
        _state.update {
            it.copy(
                phase = TablesDrillPhase.RESULTS,
                sessionPoints = it.sessionPoints + PointValues.MATH_FACTS_SESSION_COMPLETE,
            )
        }
        val completed = state.value
        val slot = requireNotNull(key)
        drafts.clear(slot)
        viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            withContext(NonCancellable) {
                val counted = recordSession.practice(
                    profileId = slot.profileId,
                    mode = LearningMode.TABLES,
                    assignment = slot.target,
                    correct = completed.firstTryCount,
                    attempted = completed.plannedTotal,
                    review = completed.mistakes,
                    eligible = completed.cardIsDivision.any { !it } && slot.day == drafts.today(),
                )
                awardPointsUseCase(
                    profileId = slot.profileId,
                    basePoints = PointValues.MATH_FACTS_SESSION_COMPLETE,
                    streak = 0,
                    source = PointSource.MATH,
                    reason = "Tables drill session complete (${mode?.name})",
                )
                _state.update { it.copy(homeworkCredit = counted) }
            }
        }
    }

    /**
     * Replays whatever the child is currently being asked to work with. On the
     * strategy rung that is the add-a-row scaffold, not the bare question —
     * the child who needs it is exactly the one who needs to hear it twice.
     */
    private fun replay() {
        val current = _state.value
        val fact = current.currentCard?.fact ?: return
        when (val feedback = current.feedback) {
            is TablesFeedback.Strategy -> speakStrategy(feedback.neighbor, fact)
            is TablesFeedback.DivisionStrategy -> speakDivisionStrategy(fact)
            is TablesFeedback.Copy -> speakAnswer(fact, current.isCurrentDivision)
            else -> speakCurrent()
        }
    }

    private fun speakCurrent() {
        val current = _state.value
        val fact = current.currentCard?.fact ?: return
        val text = if (current.isCurrentDivision) {
            "${fact.divisionSpokenPrompt} ?"
        } else {
            "${fact.spokenPrompt} ?"
        }
        ttsManager.speak(text, Locale.FRENCH)
    }

    private fun speakDivisionStrategy(fact: MathFact) {
        ttsManager.speak(
            "${fact.table} fois combien égale ${fact.product} ?",
            Locale.FRENCH,
            speed = SLOW_SPEECH_RATE,
        )
    }

    /** « sept fois sept, quarante-neuf… alors sept fois huit ? » */
    private fun speakStrategy(
        neighbor: MathFact,
        fact: MathFact,
    ) {
        ttsManager.speak(
            "${neighbor.spokenPrompt}, ${neighbor.product}… alors ${fact.spokenPrompt} ?",
            Locale.FRENCH,
            speed = SLOW_SPEECH_RATE,
        )
    }

    private fun speakAnswer(
        fact: MathFact,
        isDivision: Boolean,
    ) {
        val text = if (isDivision) {
            "${fact.divisionSpokenPrompt}, ${fact.multiplicand}"
        } else {
            "${fact.spokenPrompt}, ${fact.product}"
        }
        ttsManager.speak(text, Locale.FRENCH)
    }

    override fun onCleared() {
        ttsManager.stop()
        super.onCleared()
    }

    private companion object {
        const val SLOW_SPEECH_RATE = 0.7f
        const val MAX_INPUT_LENGTH = 3
    }
}
