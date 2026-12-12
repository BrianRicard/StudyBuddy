package com.studybuddy.feature.math.labs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studybuddy.core.domain.model.LearningMode
import com.studybuddy.core.domain.model.PointSource
import com.studybuddy.core.domain.model.mathlabs.WordProblem
import com.studybuddy.core.domain.model.mathlabs.WordProblemsEngine
import com.studybuddy.core.domain.repository.ActiveProfileProvider
import com.studybuddy.core.domain.repository.SettingsRepository
import com.studybuddy.core.domain.usecase.plan.RecordSessionUseCase
import com.studybuddy.core.domain.usecase.points.AwardPointsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class WordProblemsLabState(
    val locale: String = "en",
    val questions: List<WordProblem> = emptyList(),
    val index: Int = 0,
    val selectedOption: Int? = null,
    val showBarModelHint: Boolean = false,
    val feedback: LabFeedback = LabFeedback.NONE,
    val correctCount: Int = 0,
    val streak: Int = 0,
    val sessionPoints: Int = 0,
    val isComplete: Boolean = false,
) {
    val currentQuestion: WordProblem? get() = questions.getOrNull(index)
    val totalRounds: Int get() = questions.size
    val isAnswered: Boolean get() = feedback != LabFeedback.NONE
}

sealed interface WordProblemsLabIntent {
    data class PickAnswer(val value: Int) : WordProblemsLabIntent
    data object ToggleBarModelHint : WordProblemsLabIntent
    data object Next : WordProblemsLabIntent
    data object PlayAgain : WordProblemsLabIntent
}

@HiltViewModel
class WordProblemsLabViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val awardPointsUseCase: AwardPointsUseCase,
    private val recordSession: RecordSessionUseCase,
    private val activeProfile: ActiveProfileProvider = ActiveProfileProvider.Default,
) : ViewModel() {

    private val _state = MutableStateFlow(
        WordProblemsLabState(questions = WordProblemsEngine.generateSession()),
    )
    val state: StateFlow<WordProblemsLabState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            settingsRepository.getAppLocale().collect { locale ->
                _state.update { it.copy(locale = locale) }
            }
        }
    }

    fun onIntent(intent: WordProblemsLabIntent) {
        when (intent) {
            is WordProblemsLabIntent.PickAnswer -> handlePickAnswer(intent.value)
            WordProblemsLabIntent.ToggleBarModelHint -> {
                _state.update { it.copy(showBarModelHint = !it.showBarModelHint) }
            }
            WordProblemsLabIntent.Next -> handleNext()
            WordProblemsLabIntent.PlayAgain -> {
                val loc = _state.value.locale
                _state.value = WordProblemsLabState(
                    locale = loc,
                    questions = WordProblemsEngine.generateSession(),
                )
            }
        }
    }

    private fun handlePickAnswer(value: Int) {
        val current = _state.value
        if (current.isAnswered) return
        val q = current.currentQuestion ?: return
        val isCorrect = value == q.correctAnswer
        val earned = if (isCorrect) POINTS_PER_CORRECT else 0
        _state.update {
            it.copy(
                selectedOption = value,
                showBarModelHint = true,
                feedback = if (isCorrect) LabFeedback.CORRECT else LabFeedback.INCORRECT,
                correctCount = it.correctCount + if (isCorrect) 1 else 0,
                streak = if (isCorrect) it.streak + 1 else 0,
                sessionPoints = it.sessionPoints + earned,
            )
        }
    }

    private fun handleNext() {
        val current = _state.value
        if (!current.isAnswered) return
        if (current.index + 1 >= current.questions.size) {
            finishSession()
            return
        }
        _state.update {
            it.copy(
                index = it.index + 1,
                selectedOption = null,
                showBarModelHint = false,
                feedback = LabFeedback.NONE,
            )
        }
    }

    private fun finishSession() {
        val current = _state.value
        if (current.isComplete) return
        val totalAward = current.sessionPoints + COMPLETION_BONUS
        _state.update { it.copy(isComplete = true, sessionPoints = totalAward) }
        viewModelScope.launch {
            val profileId = activeProfile.currentProfileId()
            awardPointsUseCase(
                profileId = profileId,
                basePoints = totalAward,
                streak = 0,
                source = PointSource.MATH,
                reason = "Word Problems Lab: ${current.correctCount}/${current.totalRounds}",
            )
            recordSession(profileId = profileId, mode = LearningMode.WORD_PROBLEMS_LAB)
        }
    }

    private companion object {
        const val POINTS_PER_CORRECT = 10
        const val COMPLETION_BONUS = 20
    }
}
