package com.studybuddy.feature.math.labs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studybuddy.core.domain.model.LearningMode
import com.studybuddy.core.domain.model.PointSource
import com.studybuddy.core.domain.model.mathlabs.FractionComparison
import com.studybuddy.core.domain.model.mathlabs.FractionQuestion
import com.studybuddy.core.domain.model.mathlabs.FractionValue
import com.studybuddy.core.domain.model.mathlabs.FractionsLabEngine
import com.studybuddy.core.domain.usecase.plan.RecordSessionUseCase
import com.studybuddy.core.domain.usecase.points.AwardPointsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class LabFeedback {
    NONE,
    CORRECT,
    INCORRECT,
}

data class FractionsLabState(
    val questions: List<FractionQuestion> = emptyList(),
    val index: Int = 0,
    /** Selected slice indices for [FractionQuestion.Shade]. */
    val shadedSlices: Set<Int> = emptySet(),
    val feedback: LabFeedback = LabFeedback.NONE,
    val correctCount: Int = 0,
    val streak: Int = 0,
    val sessionPoints: Int = 0,
    val isComplete: Boolean = false,
) {
    val currentQuestion: FractionQuestion? get() = questions.getOrNull(index)
    val totalRounds: Int get() = questions.size
    val isAnswered: Boolean get() = feedback != LabFeedback.NONE
}

sealed interface FractionsLabIntent {
    data class PickFraction(val option: FractionValue) : FractionsLabIntent
    data class ToggleSlice(val sliceIndex: Int) : FractionsLabIntent
    data object SubmitShade : FractionsLabIntent
    data class PickComparison(val comparison: FractionComparison) : FractionsLabIntent
    data object Next : FractionsLabIntent
    data object PlayAgain : FractionsLabIntent
}

@HiltViewModel
class FractionsLabViewModel @Inject constructor(
    private val awardPointsUseCase: AwardPointsUseCase,
    private val recordSession: RecordSessionUseCase,
    private val activeProfile: com.studybuddy.core.domain.repository.ActiveProfileProvider =
        com.studybuddy.core.domain.repository.ActiveProfileProvider.Default,
) : ViewModel() {

    private val _state = MutableStateFlow(
        FractionsLabState(questions = FractionsLabEngine.generateSession()),
    )
    val state: StateFlow<FractionsLabState> = _state.asStateFlow()

    fun onIntent(intent: FractionsLabIntent) {
        when (intent) {
            is FractionsLabIntent.PickFraction -> handlePickFraction(intent.option)
            is FractionsLabIntent.ToggleSlice -> handleToggleSlice(intent.sliceIndex)
            FractionsLabIntent.SubmitShade -> handleSubmitShade()
            is FractionsLabIntent.PickComparison -> handlePickComparison(intent.comparison)
            FractionsLabIntent.Next -> handleNext()
            FractionsLabIntent.PlayAgain -> {
                _state.value = FractionsLabState(questions = FractionsLabEngine.generateSession())
            }
        }
    }

    private fun handlePickFraction(option: FractionValue) {
        val current = _state.value
        if (current.isAnswered) return
        val q = current.currentQuestion as? FractionQuestion.Identify ?: return
        resolveRound(option.isEquivalentTo(q.target))
    }

    private fun handleToggleSlice(sliceIndex: Int) {
        val current = _state.value
        if (current.isAnswered) return
        val q = current.currentQuestion as? FractionQuestion.Shade ?: return
        if (sliceIndex !in 0 until q.target.denominator) return
        val updated = if (sliceIndex in current.shadedSlices) {
            current.shadedSlices - sliceIndex
        } else {
            current.shadedSlices + sliceIndex
        }
        _state.update { it.copy(shadedSlices = updated) }
    }

    private fun handleSubmitShade() {
        val current = _state.value
        if (current.isAnswered) return
        val q = current.currentQuestion as? FractionQuestion.Shade ?: return
        resolveRound(FractionsLabEngine.checkShade(current.shadedSlices.size, q.target))
    }

    private fun handlePickComparison(comparison: FractionComparison) {
        val current = _state.value
        if (current.isAnswered) return
        val q = current.currentQuestion as? FractionQuestion.Compare ?: return
        resolveRound(FractionsLabEngine.checkCompare(comparison, q.left, q.right))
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
        if (current.index + 1 >= current.questions.size) {
            finishSession()
            return
        }
        _state.update {
            it.copy(
                index = it.index + 1,
                shadedSlices = emptySet(),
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
                reason = "Visual Fractions Lab: ${current.correctCount}/${current.totalRounds}",
            )
            recordSession(profileId = profileId, mode = LearningMode.FRACTIONS_LAB)
        }
    }

    private companion object {
        const val POINTS_PER_CORRECT = 10
        const val COMPLETION_BONUS = 20
    }
}
