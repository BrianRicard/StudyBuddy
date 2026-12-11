package com.studybuddy.feature.math.labs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studybuddy.core.domain.model.LearningMode
import com.studybuddy.core.domain.model.PointSource
import com.studybuddy.core.domain.model.mathlabs.ClockDifficulty
import com.studybuddy.core.domain.model.mathlabs.ClockLabEngine
import com.studybuddy.core.domain.model.mathlabs.ClockQuestion
import com.studybuddy.core.domain.model.mathlabs.ClockQuestionKind
import com.studybuddy.core.domain.model.mathlabs.ClockTime
import com.studybuddy.core.domain.usecase.plan.RecordSessionUseCase
import com.studybuddy.core.domain.usecase.points.AwardPointsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ClockLabState(
    val difficulty: ClockDifficulty = ClockDifficulty.FIVE_MIN,
    val questions: List<ClockQuestion> = emptyList(),
    val index: Int = 0,
    val editableTime: ClockTime = ClockTime(12, 0),
    val feedback: LabFeedback = LabFeedback.NONE,
    val correctCount: Int = 0,
    val streak: Int = 0,
    val sessionPoints: Int = 0,
    val isComplete: Boolean = false,
) {
    val currentQuestion: ClockQuestion? get() = questions.getOrNull(index)
    val totalRounds: Int get() = questions.size
    val isAnswered: Boolean get() = feedback != LabFeedback.NONE
    val displayedClockTime: ClockTime
        get() = when (currentQuestion?.kind) {
            ClockQuestionKind.SET_CLOCK -> editableTime
            else -> currentQuestion?.target ?: ClockTime(12, 0)
        }
}

sealed interface ClockLabIntent {
    data class SelectDifficulty(val difficulty: ClockDifficulty) : ClockLabIntent
    data class PickOption(val option: ClockTime) : ClockLabIntent
    data class AdjustMinutes(val deltaMinutes: Int) : ClockLabIntent
    data object SubmitSetClock : ClockLabIntent
    data object Next : ClockLabIntent
    data object PlayAgain : ClockLabIntent
}

@HiltViewModel
class ClockLabViewModel @Inject constructor(
    private val awardPointsUseCase: AwardPointsUseCase,
    private val recordSession: RecordSessionUseCase,
    private val activeProfile: com.studybuddy.core.domain.repository.ActiveProfileProvider =
        com.studybuddy.core.domain.repository.ActiveProfileProvider.Default,
) : ViewModel() {

    private val _state = MutableStateFlow(buildFreshState(ClockDifficulty.FIVE_MIN))
    val state: StateFlow<ClockLabState> = _state.asStateFlow()

    fun onIntent(intent: ClockLabIntent) {
        when (intent) {
            is ClockLabIntent.SelectDifficulty -> {
                _state.value = buildFreshState(intent.difficulty)
            }
            is ClockLabIntent.PickOption -> handlePickOption(intent.option)
            is ClockLabIntent.AdjustMinutes -> handleAdjustMinutes(intent.deltaMinutes)
            ClockLabIntent.SubmitSetClock -> handleSubmitSetClock()
            ClockLabIntent.Next -> handleNext()
            ClockLabIntent.PlayAgain -> {
                _state.value = buildFreshState(_state.value.difficulty)
            }
        }
    }

    private fun buildFreshState(difficulty: ClockDifficulty): ClockLabState {
        val questions = ClockLabEngine.generateSession(difficulty = difficulty)
        return ClockLabState(
            difficulty = difficulty,
            questions = questions,
            editableTime = questions.firstOrNull()?.initialHandTime ?: ClockTime(12, 0),
        )
    }

    private fun handlePickOption(option: ClockTime) {
        val current = _state.value
        if (current.isAnswered) return
        val q = current.currentQuestion ?: return
        if (q.kind != ClockQuestionKind.READ_CLOCK) return
        resolveRound(option == q.target)
    }

    private fun handleAdjustMinutes(deltaMinutes: Int) {
        val current = _state.value
        if (current.isAnswered) return
        if (current.currentQuestion?.kind != ClockQuestionKind.SET_CLOCK) return
        _state.update { it.copy(editableTime = it.editableTime.plusMinutes(deltaMinutes)) }
    }

    private fun handleSubmitSetClock() {
        val current = _state.value
        if (current.isAnswered) return
        val q = current.currentQuestion ?: return
        if (q.kind != ClockQuestionKind.SET_CLOCK) return
        resolveRound(current.editableTime == q.target)
    }

    private fun resolveRound(isCorrect: Boolean) {
        val earned = if (isCorrect) POINTS_PER_CORRECT else 0
        _state.update { current ->
            val nextStreak = if (isCorrect) current.streak + 1 else 0
            current.copy(
                feedback = if (isCorrect) LabFeedback.CORRECT else LabFeedback.INCORRECT,
                correctCount = current.correctCount + if (isCorrect) 1 else 0,
                streak = nextStreak,
                sessionPoints = current.sessionPoints + earned,
            )
        }
    }

    private fun handleNext() {
        val current = _state.value
        if (!current.isAnswered) return
        val nextIndex = current.index + 1
        if (nextIndex >= current.questions.size) {
            finishSession()
            return
        }
        val nextQ = current.questions[nextIndex]
        _state.update {
            it.copy(
                index = nextIndex,
                editableTime = nextQ.initialHandTime,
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
                reason = "Analog Clock Lab: ${current.correctCount}/${current.totalRounds}",
            )
            recordSession(profileId = profileId, mode = LearningMode.SPEED_MATH)
        }
    }

    private companion object {
        const val POINTS_PER_CORRECT = 10
        const val COMPLETION_BONUS = 20
    }
}
