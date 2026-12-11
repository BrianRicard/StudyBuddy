package com.studybuddy.feature.conjugation.grammar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studybuddy.core.domain.model.LearningMode
import com.studybuddy.core.domain.model.PointSource
import com.studybuddy.core.domain.model.grammar.FrenchGrammarEngine
import com.studybuddy.core.domain.model.grammar.GrammarCardProgress
import com.studybuddy.core.domain.model.grammar.GrammarCategory
import com.studybuddy.core.domain.model.grammar.GrammarMasteryCodec
import com.studybuddy.core.domain.model.grammar.GrammarQuestion
import com.studybuddy.core.domain.repository.ActiveProfileProvider
import com.studybuddy.core.domain.repository.SettingsRepository
import com.studybuddy.core.domain.usecase.plan.RecordSessionUseCase
import com.studybuddy.core.domain.usecase.points.AwardPointsUseCase
import com.studybuddy.shared.tts.TtsManager
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class GrammarScreenPhase {
    HUB,
    PRACTICE,
    COMPLETE,
}

enum class GrammarAnswerState {
    UNANSWERED,
    CORRECT,
    INCORRECT,
}

data class GrammarCategorySummary(
    val category: GrammarCategory,
    val mastered: Int,
    val total: Int,
)

data class GrammarWorkshopState(
    val phase: GrammarScreenPhase = GrammarScreenPhase.HUB,
    val locale: String = "en",
    val activeCategory: GrammarCategory? = null,
    val progressMap: Map<String, GrammarCardProgress> = emptyMap(),
    val dueCount: Int = 0,
    val totalMastered: Int = 0,
    val totalQuestions: Int = FrenchGrammarEngine.allQuestions.size,
    val categorySummaries: List<GrammarCategorySummary> = emptyList(),
    val sessionQuestions: List<GrammarQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val selectedOption: String? = null,
    val answerState: GrammarAnswerState = GrammarAnswerState.UNANSWERED,
    val showTrickHint: Boolean = false,
    val correctCount: Int = 0,
    val streak: Int = 0,
    val sessionPoints: Int = 0,
) {
    val currentQuestion: GrammarQuestion?
        get() = sessionQuestions.getOrNull(currentIndex)

    val totalRounds: Int
        get() = sessionQuestions.size

    val isAnswered: Boolean
        get() = answerState != GrammarAnswerState.UNANSWERED
}

sealed interface GrammarWorkshopIntent {
    data class StartSession(val category: GrammarCategory?) : GrammarWorkshopIntent
    data class PickOption(val option: String) : GrammarWorkshopIntent
    data object RevealTrick : GrammarWorkshopIntent
    data object SpeakCurrentSentence : GrammarWorkshopIntent
    data object NextQuestion : GrammarWorkshopIntent
    data object PlayAgain : GrammarWorkshopIntent
    data object ReturnToHub : GrammarWorkshopIntent
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@HiltViewModel
class GrammarWorkshopViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val awardPointsUseCase: AwardPointsUseCase,
    private val recordSession: RecordSessionUseCase,
    private val ttsManager: TtsManager,
    private val activeProfile: ActiveProfileProvider = ActiveProfileProvider.Default,
) : ViewModel() {

    private val _state = MutableStateFlow(GrammarWorkshopState())
    val state: StateFlow<GrammarWorkshopState> = _state.asStateFlow()

    init {
        observeLocale()
        observeGrammarProgress()
    }

    fun onIntent(intent: GrammarWorkshopIntent) {
        when (intent) {
            is GrammarWorkshopIntent.StartSession -> startSession(intent.category)
            is GrammarWorkshopIntent.PickOption -> handlePickOption(intent.option)
            GrammarWorkshopIntent.RevealTrick -> _state.update { it.copy(showTrickHint = true) }
            GrammarWorkshopIntent.SpeakCurrentSentence -> speakCurrentSentence()
            GrammarWorkshopIntent.NextQuestion -> handleNext()
            GrammarWorkshopIntent.PlayAgain -> startSession(_state.value.activeCategory)
            GrammarWorkshopIntent.ReturnToHub -> {
                ttsManager.stop()
                _state.update { it.copy(phase = GrammarScreenPhase.HUB) }
            }
        }
    }

    private fun observeLocale() {
        viewModelScope.launch {
            settingsRepository.getAppLocale().collect { locale ->
                _state.update { it.copy(locale = locale) }
            }
        }
    }

    private fun observeGrammarProgress() {
        viewModelScope.launch {
            activeProfile.observeActiveProfileId()
                .flatMapLatest { profileId -> settingsRepository.getGrammarProgressJson(profileId) }
                .collect { rawJson ->
                    val map = GrammarMasteryCodec.decode(rawJson)
                    val today = currentEpochDay()
                    val summaries = GrammarCategory.entries.map { cat ->
                        GrammarCategorySummary(
                            category = cat,
                            mastered = FrenchGrammarEngine.countMastered(map, cat),
                            total = FrenchGrammarEngine.questionsFor(cat).size,
                        )
                    }
                    _state.update { current ->
                        current.copy(
                            progressMap = map,
                            dueCount = FrenchGrammarEngine.countDueCards(map, today),
                            totalMastered = FrenchGrammarEngine.countMastered(map),
                            categorySummaries = summaries,
                        )
                    }
                }
        }
    }

    private fun startSession(category: GrammarCategory?) {
        ttsManager.stop()
        val questions = FrenchGrammarEngine.selectSession(
            category = category,
            progressMap = _state.value.progressMap,
            todayEpochDay = currentEpochDay(),
            count = FrenchGrammarEngine.DEFAULT_SESSION_SIZE,
        )
        _state.update { current ->
            current.copy(
                phase = GrammarScreenPhase.PRACTICE,
                activeCategory = category,
                sessionQuestions = questions,
                currentIndex = 0,
                selectedOption = null,
                answerState = GrammarAnswerState.UNANSWERED,
                showTrickHint = false,
                correctCount = 0,
                streak = 0,
                sessionPoints = 0,
            )
        }
    }

    private fun handlePickOption(option: String) {
        val current = _state.value
        if (current.isAnswered) return
        val question = current.currentQuestion ?: return
        val isCorrect = option == question.correctAnswer
        val earned = if (isCorrect) POINTS_PER_CORRECT else 0

        val updatedCard = FrenchGrammarEngine.recordAnswer(
            current = current.progressMap[question.id],
            questionId = question.id,
            isCorrect = isCorrect,
            todayEpochDay = currentEpochDay(),
        )
        val updatedMap = current.progressMap + (question.id to updatedCard)

        _state.update { state ->
            state.copy(
                progressMap = updatedMap,
                selectedOption = option,
                answerState = if (isCorrect) GrammarAnswerState.CORRECT else GrammarAnswerState.INCORRECT,
                showTrickHint = true,
                correctCount = state.correctCount + if (isCorrect) 1 else 0,
                streak = if (isCorrect) state.streak + 1 else 0,
                sessionPoints = state.sessionPoints + earned,
            )
        }

        viewModelScope.launch {
            val profileId = activeProfile.currentProfileId()
            settingsRepository.setGrammarProgressJson(
                profileId = profileId,
                json = GrammarMasteryCodec.encode(updatedMap.values),
            )
        }
    }

    private fun speakCurrentSentence() {
        val question = _state.value.currentQuestion ?: return
        ttsManager.speak(question.fullSentence, Locale.FRENCH, speed = 0.88f)
    }

    private fun handleNext() {
        val current = _state.value
        if (!current.isAnswered) return
        ttsManager.stop()
        if (current.currentIndex + 1 >= current.sessionQuestions.size) {
            finishSession()
            return
        }
        _state.update {
            it.copy(
                currentIndex = it.currentIndex + 1,
                selectedOption = null,
                answerState = GrammarAnswerState.UNANSWERED,
                showTrickHint = false,
            )
        }
    }

    private fun finishSession() {
        val current = _state.value
        if (current.phase == GrammarScreenPhase.COMPLETE) return
        val totalAward = current.sessionPoints + COMPLETION_BONUS
        _state.update {
            it.copy(
                phase = GrammarScreenPhase.COMPLETE,
                sessionPoints = totalAward,
            )
        }
        viewModelScope.launch {
            val profileId = activeProfile.currentProfileId()
            awardPointsUseCase(
                profileId = profileId,
                basePoints = totalAward,
                streak = 0,
                source = PointSource.CONJUGATION,
                reason = "French Grammar Workshop: ${current.correctCount}/${current.totalRounds}",
            )
            recordSession(profileId = profileId, mode = LearningMode.VERB_QUEST)
        }
    }

    override fun onCleared() {
        super.onCleared()
        ttsManager.stop()
    }

    private fun currentEpochDay(): Long = System.currentTimeMillis() / MILLIS_PER_DAY

    private companion object {
        const val POINTS_PER_CORRECT = 10
        const val COMPLETION_BONUS = 20
        const val MILLIS_PER_DAY = 86_400_000L
    }
}
