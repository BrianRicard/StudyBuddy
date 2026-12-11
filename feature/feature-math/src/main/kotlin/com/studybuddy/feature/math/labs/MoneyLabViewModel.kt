package com.studybuddy.feature.math.labs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studybuddy.core.domain.model.LearningMode
import com.studybuddy.core.domain.model.PointSource
import com.studybuddy.core.domain.model.mathlabs.CanadianCoin
import com.studybuddy.core.domain.model.mathlabs.MoneyLabEngine
import com.studybuddy.core.domain.model.mathlabs.MoneyQuestion
import com.studybuddy.core.domain.model.mathlabs.MoneyQuestionKind
import com.studybuddy.core.domain.usecase.plan.RecordSessionUseCase
import com.studybuddy.core.domain.usecase.points.AwardPointsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MoneyLabState(
    val questions: List<MoneyQuestion> = emptyList(),
    val index: Int = 0,
    val trayCoins: List<CanadianCoin> = emptyList(),
    val feedback: LabFeedback = LabFeedback.NONE,
    val correctCount: Int = 0,
    val streak: Int = 0,
    val sessionPoints: Int = 0,
    val isComplete: Boolean = false,
) {
    val currentQuestion: MoneyQuestion? get() = questions.getOrNull(index)
    val totalRounds: Int get() = questions.size
    val trayTotalCents: Int get() = MoneyLabEngine.sumCoins(trayCoins)
    val isAnswered: Boolean get() = feedback != LabFeedback.NONE
}

sealed interface MoneyLabIntent {
    data class PickCountOption(val cents: Int) : MoneyLabIntent
    data class AddCoin(val coin: CanadianCoin) : MoneyLabIntent
    data class RemoveTrayCoinAt(val position: Int) : MoneyLabIntent
    data object ClearTray : MoneyLabIntent
    data object SubmitTray : MoneyLabIntent
    data object Next : MoneyLabIntent
    data object PlayAgain : MoneyLabIntent
}

@HiltViewModel
class MoneyLabViewModel @Inject constructor(
    private val awardPointsUseCase: AwardPointsUseCase,
    private val recordSession: RecordSessionUseCase,
    private val activeProfile: com.studybuddy.core.domain.repository.ActiveProfileProvider =
        com.studybuddy.core.domain.repository.ActiveProfileProvider.Default,
) : ViewModel() {

    private val _state = MutableStateFlow(
        MoneyLabState(questions = MoneyLabEngine.generateSession()),
    )
    val state: StateFlow<MoneyLabState> = _state.asStateFlow()

    fun onIntent(intent: MoneyLabIntent) {
        when (intent) {
            is MoneyLabIntent.PickCountOption -> handlePickCount(intent.cents)
            is MoneyLabIntent.AddCoin -> handleAddCoin(intent.coin)
            is MoneyLabIntent.RemoveTrayCoinAt -> handleRemoveCoin(intent.position)
            MoneyLabIntent.ClearTray -> if (!_state.value.isAnswered) {
                _state.update { it.copy(trayCoins = emptyList()) }
            }
            MoneyLabIntent.SubmitTray -> handleSubmitTray()
            MoneyLabIntent.Next -> handleNext()
            MoneyLabIntent.PlayAgain -> {
                _state.value = MoneyLabState(questions = MoneyLabEngine.generateSession())
            }
        }
    }

    private fun handlePickCount(cents: Int) {
        val current = _state.value
        if (current.isAnswered) return
        val q = current.currentQuestion ?: return
        if (q.kind != MoneyQuestionKind.COUNT_COINS) return
        resolveRound(cents == q.targetCents)
    }

    private fun handleAddCoin(coin: CanadianCoin) {
        val current = _state.value
        if (current.isAnswered || current.trayCoins.size >= MAX_TRAY_COINS) return
        _state.update { it.copy(trayCoins = it.trayCoins + coin) }
    }

    private fun handleRemoveCoin(position: Int) {
        val current = _state.value
        if (current.isAnswered || position !in current.trayCoins.indices) return
        val mutable = current.trayCoins.toMutableList()
        mutable.removeAt(position)
        _state.update { it.copy(trayCoins = mutable) }
    }

    private fun handleSubmitTray() {
        val current = _state.value
        if (current.isAnswered) return
        val q = current.currentQuestion ?: return
        if (q.kind == MoneyQuestionKind.COUNT_COINS) return
        resolveRound(current.trayTotalCents == q.targetCents)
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
                trayCoins = emptyList(),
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
                reason = "Canadian Money Lab: ${current.correctCount}/${current.totalRounds}",
            )
            recordSession(profileId = profileId, mode = LearningMode.SPEED_MATH)
        }
    }

    private companion object {
        const val POINTS_PER_CORRECT = 10
        const val COMPLETION_BONUS = 20
        const val MAX_TRAY_COINS = 16
    }
}
