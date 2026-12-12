package com.studybuddy.feature.math.labs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studybuddy.core.domain.model.LearningMode
import com.studybuddy.core.domain.model.PointSource
import com.studybuddy.core.domain.model.mathlabs.AngleType
import com.studybuddy.core.domain.model.mathlabs.GeometryMeasurementEngine
import com.studybuddy.core.domain.model.mathlabs.GeometryQuestion
import com.studybuddy.core.domain.repository.ActiveProfileProvider
import com.studybuddy.core.domain.usecase.plan.RecordSessionUseCase
import com.studybuddy.core.domain.usecase.points.AwardPointsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GeometryLabState(
    val questions: List<GeometryQuestion> = emptyList(),
    val index: Int = 0,
    val feedback: LabFeedback = LabFeedback.NONE,
    val correctCount: Int = 0,
    val streak: Int = 0,
    val sessionPoints: Int = 0,
    val isComplete: Boolean = false,
) {
    val currentQuestion: GeometryQuestion? get() = questions.getOrNull(index)
    val totalRounds: Int get() = questions.size
    val isAnswered: Boolean get() = feedback != LabFeedback.NONE
}

sealed interface GeometryLabIntent {
    data class PickNumber(val value: Int) : GeometryLabIntent
    data class PickAngle(val angleType: AngleType) : GeometryLabIntent
    data class PickSymmetry(val isSymmetrical: Boolean) : GeometryLabIntent
    data object Next : GeometryLabIntent
    data object PlayAgain : GeometryLabIntent
}

@HiltViewModel
class GeometryLabViewModel @Inject constructor(
    private val awardPointsUseCase: AwardPointsUseCase,
    private val recordSession: RecordSessionUseCase,
    private val activeProfile: ActiveProfileProvider = ActiveProfileProvider.Default,
) : ViewModel() {

    private val _state = MutableStateFlow(
        GeometryLabState(questions = GeometryMeasurementEngine.generateSession()),
    )
    val state: StateFlow<GeometryLabState> = _state.asStateFlow()

    fun onIntent(intent: GeometryLabIntent) {
        when (intent) {
            is GeometryLabIntent.PickNumber -> handlePickNumber(intent.value)
            is GeometryLabIntent.PickAngle -> handlePickAngle(intent.angleType)
            is GeometryLabIntent.PickSymmetry -> handlePickSymmetry(intent.isSymmetrical)
            GeometryLabIntent.Next -> handleNext()
            GeometryLabIntent.PlayAgain -> {
                _state.value = GeometryLabState(questions = GeometryMeasurementEngine.generateSession())
            }
        }
    }

    private fun handlePickNumber(value: Int) {
        val current = _state.value
        if (current.isAnswered) return
        val isCorrect = when (val q = current.currentQuestion) {
            is GeometryQuestion.AreaPerimeter -> value == q.correctAnswer
            is GeometryQuestion.MetricConversion -> value == q.correctAnswer
            else -> return
        }
        resolveRound(isCorrect)
    }

    private fun handlePickAngle(angleType: AngleType) {
        val current = _state.value
        if (current.isAnswered) return
        val q = current.currentQuestion as? GeometryQuestion.AngleClassify ?: return
        resolveRound(angleType == q.correctType)
    }

    private fun handlePickSymmetry(isSymmetrical: Boolean) {
        val current = _state.value
        if (current.isAnswered) return
        val q = current.currentQuestion as? GeometryQuestion.SymmetryCheck ?: return
        resolveRound(isSymmetrical == q.isSymmetrical)
    }

    private fun resolveRound(isCorrect: Boolean) {
        val earned = if (isCorrect) POINTS_PER_CORRECT else 0
        _state.update {
            it.copy(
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
                reason = "Geometry & Measurement Lab: ${current.correctCount}/${current.totalRounds}",
            )
            recordSession(profileId = profileId, mode = LearningMode.GEOMETRY_LAB)
        }
    }

    private companion object {
        const val POINTS_PER_CORRECT = 10
        const val COMPLETION_BONUS = 20
    }
}
