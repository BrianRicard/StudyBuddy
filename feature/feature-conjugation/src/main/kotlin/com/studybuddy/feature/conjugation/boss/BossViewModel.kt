package com.studybuddy.feature.conjugation.boss

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studybuddy.core.common.constants.PointValues
import com.studybuddy.core.domain.model.LearningMode
import com.studybuddy.core.domain.model.PointSource
import com.studybuddy.core.domain.model.conjugation.ConjugationPerson
import com.studybuddy.core.domain.model.conjugation.ConjugationStage
import com.studybuddy.core.domain.model.conjugation.ConjugationStages
import com.studybuddy.core.domain.model.conjugation.ConjugationStep
import com.studybuddy.core.domain.model.conjugation.ConjugationTense
import com.studybuddy.core.domain.model.conjugation.QuestChapter
import com.studybuddy.core.domain.repository.ConjugationRepository
import com.studybuddy.core.domain.usecase.plan.RecordSessionUseCase
import com.studybuddy.core.domain.usecase.points.AwardPointsUseCase
import com.studybuddy.shared.tts.TtsManager
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.Locale
import javax.inject.Inject
import kotlin.random.Random
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** A tappable word chip in the boss word bank. */
data class WordChip(
    val id: Int,
    val text: String,
    val isUsed: Boolean = false,
)

/** One rapid-fire shield-breaker strike in Phase 1 of the boss fight. */
data class BossShieldStrike(
    val person: ConjugationPerson,
    val tense: ConjugationTense,
    val prompt: String,
    val correctForm: String,
    val options: List<String>,
)

enum class BossPhase {
    INTRO,
    SHIELD_STRIKE,
    SHIELD_BROKEN,
    BUILD,
    SENTENCE_DONE,
    WON,
}

data class BossState(
    val stage: ConjugationStage? = null,
    val shieldStrikes: List<BossShieldStrike> = emptyList(),
    val shieldIndex: Int = 0,
    val wrongShieldOption: String? = null,
    val sentenceIndex: Int = 0,
    val bank: List<WordChip> = emptyList(),
    val builtWords: List<String> = emptyList(),
    val phase: BossPhase = BossPhase.INTRO,
    val mistakes: Int = 0,
    val shakeChipId: Int? = null,
    /** Bumped on every wrong tap so re-tapping the same chip re-triggers the shake. */
    val shakeEvent: Int = 0,
    val isSaving: Boolean = false,
) {
    val sentences: List<String> get() = stage?.bossSentences.orEmpty()
    val currentSentence: String? get() = sentences.getOrNull(sentenceIndex)
    val targetWords: List<String> get() = currentSentence?.split(" ").orEmpty()
    val totalWords: Int get() = sentences.sumOf { it.split(" ").size }
    val totalScoredChecks: Int get() = shieldStrikes.size + totalWords
    val currentShieldStrike: BossShieldStrike? get() = shieldStrikes.getOrNull(shieldIndex)
    val remainingShieldHearts: Int get() = (shieldStrikes.size - shieldIndex).coerceAtLeast(0)
    val isFinalStage: Boolean
        get() = stage != null &&
            (stage.order == 6 || stage.order == 12 || stage.order == ConjugationStages.all.size)
}

sealed interface BossIntent {
    data object PlayRap : BossIntent
    data object StartBuilding : BossIntent
    data class AnswerShield(val option: String) : BossIntent
    data object BeginRapPhase : BossIntent
    data class TapChip(val chipId: Int) : BossIntent
    data object NextSentence : BossIntent
    data object Finish : BossIntent
}

sealed interface BossEffect {
    data object Completed : BossEffect
}

@HiltViewModel
class BossViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val conjugationRepository: ConjugationRepository,
    private val awardPointsUseCase: AwardPointsUseCase,
    private val recordSession: RecordSessionUseCase,
    private val ttsManager: TtsManager,
    private val activeProfile: com.studybuddy.core.domain.repository.ActiveProfileProvider =
        com.studybuddy.core.domain.repository.ActiveProfileProvider.Default,
) : ViewModel() {

    private val stageId: String = checkNotNull(savedStateHandle["stageId"])
    private val random = Random(System.currentTimeMillis())

    private val initialStage = ConjugationStages.byId(stageId)
    private val _state = MutableStateFlow(
        BossState(
            stage = initialStage,
            shieldStrikes = initialStage?.let { buildShieldStrikes(it) }.orEmpty(),
        ),
    )
    val state: StateFlow<BossState> = _state.asStateFlow()

    private val _effects = MutableSharedFlow<BossEffect>()
    val effects: SharedFlow<BossEffect> = _effects.asSharedFlow()

    fun onIntent(intent: BossIntent) {
        when (intent) {
            is BossIntent.PlayRap -> playRap()
            is BossIntent.StartBuilding -> startBossFight()
            is BossIntent.AnswerShield -> answerShield(intent.option)
            is BossIntent.BeginRapPhase -> beginRapPhase()
            is BossIntent.TapChip -> tapChip(intent.chipId)
            is BossIntent.NextSentence -> nextSentence()
            is BossIntent.Finish -> finish()
        }
    }

    private fun playRap() {
        val sentence = _state.value.currentSentence ?: return
        ttsManager.speak(sentence, Locale.FRENCH)
    }

    private fun startBossFight() {
        val current = _state.value
        if (current.phase != BossPhase.INTRO) return
        if (current.shieldStrikes.isNotEmpty()) {
            _state.update { it.copy(phase = BossPhase.SHIELD_STRIKE, wrongShieldOption = null) }
        } else {
            beginRapPhase()
        }
    }

    private fun answerShield(option: String) {
        val current = _state.value
        if (current.phase != BossPhase.SHIELD_STRIKE) return
        val strike = current.currentShieldStrike ?: return
        val stage = current.stage ?: return

        if (option == strike.correctForm) {
            ttsManager.speak(stage.verb.display(strike.tense, strike.person), Locale.FRENCH)
            val nextIndex = current.shieldIndex + 1
            if (nextIndex >= current.shieldStrikes.size) {
                _state.update {
                    it.copy(
                        shieldIndex = nextIndex,
                        wrongShieldOption = null,
                        phase = BossPhase.SHIELD_BROKEN,
                    )
                }
            } else {
                _state.update {
                    it.copy(
                        shieldIndex = nextIndex,
                        wrongShieldOption = null,
                    )
                }
            }
        } else {
            _state.update {
                it.copy(
                    mistakes = it.mistakes + 1,
                    wrongShieldOption = option,
                    shakeEvent = it.shakeEvent + 1,
                )
            }
        }
    }

    private fun beginRapPhase() {
        val current = _state.value
        if (current.phase != BossPhase.SHIELD_BROKEN && current.phase != BossPhase.INTRO) return
        _state.update {
            it.copy(
                phase = BossPhase.BUILD,
                bank = buildWordBank(it.targetWords, it.stage),
            )
        }
        playRap()
    }

    private fun buildWordBank(
        words: List<String>,
        stage: ConjugationStage?,
    ): List<WordChip> {
        val bankWords = words.toMutableList()
        // Chapters 2 & 3 add one decoy conjugated form so learners pick the right form carefully.
        if (stage != null && stage.chapter != QuestChapter.CHAPTER_1_PRESENT) {
            val decoy = stage.verb.tenses.getValue(stage.tense).values
                .firstOrNull { candidate ->
                    !candidate.contains(' ') &&
                        words.none { it.equals(candidate, ignoreCase = true) }
                }
            if (decoy != null) {
                bankWords.add(decoy)
            }
        }
        return bankWords.mapIndexed { index, word -> WordChip(id = index, text = word) }.shuffled(random)
    }

    private fun tapChip(chipId: Int) {
        val current = _state.value
        if (current.phase != BossPhase.BUILD) return
        val chip = current.bank.firstOrNull { it.id == chipId && !it.isUsed } ?: return
        val expected = current.targetWords.getOrNull(current.builtWords.size) ?: return

        if (chip.text == expected) {
            val built = current.builtWords + chip.text
            val bank = current.bank.map { if (it.id == chipId) it.copy(isUsed = true) else it }
            val sentenceDone = built.size == current.targetWords.size
            _state.update {
                it.copy(
                    builtWords = built,
                    bank = bank,
                    shakeChipId = null,
                    phase = if (sentenceDone) BossPhase.SENTENCE_DONE else BossPhase.BUILD,
                )
            }
            if (sentenceDone) {
                // Replay the full line as a little victory echo.
                current.currentSentence?.let { ttsManager.speak(it, Locale.FRENCH) }
            }
        } else {
            // Gentle nudge only: the chip shakes, nothing is lost.
            _state.update {
                it.copy(
                    mistakes = it.mistakes + 1,
                    shakeChipId = chipId,
                    shakeEvent = it.shakeEvent + 1,
                )
            }
        }
    }

    private fun nextSentence() {
        val current = _state.value
        if (current.phase != BossPhase.SENTENCE_DONE) return
        val nextIndex = current.sentenceIndex + 1
        if (nextIndex < current.sentences.size) {
            _state.update {
                it.copy(
                    sentenceIndex = nextIndex,
                    builtWords = emptyList(),
                    phase = BossPhase.BUILD,
                    shakeChipId = null,
                )
            }
            // Recompute the bank for the new sentence, then rap it.
            _state.update { it.copy(bank = buildWordBank(it.targetWords, it.stage)) }
            playRap()
        } else {
            _state.update { it.copy(phase = BossPhase.WON) }
        }
    }

    private fun finish() {
        val current = _state.value
        if (current.phase != BossPhase.WON || current.isSaving) return
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val activeId = activeProfile.currentProfileId()
            val total = current.totalScoredChecks
            val correct = (total - current.mistakes).coerceAtLeast(0)
            val outcome = conjugationRepository.recordStepResult(
                profileId = activeId,
                stageId = stageId,
                step = ConjugationStep.BOSS,
                correct = correct,
                total = total,
            )
            awardPointsUseCase(
                profileId = activeId,
                basePoints = PointValues.CONJUGATION_BOSS_WIN,
                streak = 0,
                source = PointSource.CONJUGATION,
                reason = "Conjugation boss beaten: $stageId",
            )
            // The boss is the last step, so its first completion completes the stage.
            if (outcome.firstCompletion) {
                awardPointsUseCase(
                    profileId = activeId,
                    basePoints = PointValues.CONJUGATION_STAGE_COMPLETE,
                    streak = 0,
                    source = PointSource.CONJUGATION,
                    reason = "Conjugation stage complete: $stageId",
                )
            }
            // Beating the boss is a Verb Quest session as far as a parent's plan is concerned.
            recordSession(profileId = activeId, mode = LearningMode.VERB_QUEST)
            _effects.emit(BossEffect.Completed)
        }
    }

    private fun buildShieldStrikes(stage: ConjugationStage): List<BossShieldStrike> {
        val persons = ConjugationPerson.entries.shuffled(random).take(SHIELD_HEARTS)
        val verb = stage.verb
        val tense = stage.tense
        return persons.map { person ->
            val correct = verb.form(tense, person)
            val distractors = mutableListOf<String>()
            if (stage.chapter != QuestChapter.CHAPTER_1_PRESENT) {
                ConjugationTense.entries
                    .filter { it != tense }
                    .map { verb.form(it, person) }
                    .distinct()
                    .filter { it != correct }
                    .shuffled(random)
                    .firstOrNull()
                    ?.let { distractors.add(it) }
            }
            val sameTense = verb.tenses.getValue(tense).values
                .distinct()
                .filter { it != correct && it !in distractors }
                .shuffled(random)
            for (candidate in sameTense) {
                if (distractors.size >= SHIELD_OPTION_COUNT - 1) break
                distractors.add(candidate)
            }
            if (distractors.size < SHIELD_OPTION_COUNT - 1) {
                verb.tenses.values.flatMap { it.values }
                    .distinct()
                    .filter { it != correct && it !in distractors }
                    .shuffled(random)
                    .take(SHIELD_OPTION_COUNT - 1 - distractors.size)
                    .forEach { distractors.add(it) }
            }
            val prompt = stage.buildContextSentence(person) ?: run {
                val pronoun = if (verb.display(tense, person).startsWith("j'")) "j'" else person.pronoun
                if (pronoun.endsWith("'")) "${pronoun}___" else "$pronoun ___"
            }
            BossShieldStrike(
                person = person,
                tense = tense,
                prompt = prompt,
                correctForm = correct,
                options = (distractors.take(SHIELD_OPTION_COUNT - 1) + correct).shuffled(random),
            )
        }
    }

    override fun onCleared() {
        ttsManager.stop()
        super.onCleared()
    }

    companion object {
        const val SHIELD_HEARTS = 3
        private const val SHIELD_OPTION_COUNT = 4
    }
}
