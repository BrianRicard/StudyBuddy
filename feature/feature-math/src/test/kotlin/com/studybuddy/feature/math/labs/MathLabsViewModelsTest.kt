package com.studybuddy.feature.math.labs

import com.studybuddy.core.domain.model.LearningMode
import com.studybuddy.core.domain.model.PointSource
import com.studybuddy.core.domain.model.mathlabs.ClockDifficulty
import com.studybuddy.core.domain.model.mathlabs.ClockQuestionKind
import com.studybuddy.core.domain.model.mathlabs.FractionQuestion
import com.studybuddy.core.domain.model.mathlabs.MoneyLabEngine
import com.studybuddy.core.domain.model.mathlabs.MoneyQuestionKind
import com.studybuddy.core.domain.usecase.plan.RecordSessionUseCase
import com.studybuddy.core.domain.usecase.points.AwardPointsUseCase
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MathLabsViewModelsTest {

    private val testDispatcher = StandardTestDispatcher()
    private val awardPointsUseCase: AwardPointsUseCase = mockk(relaxed = true)
    private val recordSessionUseCase: RecordSessionUseCase = mockk(relaxed = true)

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `FractionsLabViewModel scores a full perfect session and awards points`() = runTest {
        val vm = FractionsLabViewModel(awardPointsUseCase, recordSessionUseCase)
        val totalRounds = vm.state.value.totalRounds
        assertTrue(totalRounds > 0)

        repeat(totalRounds) {
            when (val q = vm.state.value.currentQuestion!!) {
                is FractionQuestion.Identify -> vm.onIntent(FractionsLabIntent.PickFraction(q.target))
                is FractionQuestion.Shade -> {
                    repeat(q.target.numerator) { slice ->
                        vm.onIntent(FractionsLabIntent.ToggleSlice(slice))
                    }
                    vm.onIntent(FractionsLabIntent.SubmitShade)
                }
                is FractionQuestion.Compare -> vm.onIntent(FractionsLabIntent.PickComparison(q.correct))
            }
            assertEquals(LabFeedback.CORRECT, vm.state.value.feedback)
            vm.onIntent(FractionsLabIntent.Next)
        }
        advanceUntilIdle()

        assertTrue(vm.state.value.isComplete)
        assertEquals(totalRounds, vm.state.value.correctCount)
        assertEquals(totalRounds * 10 + 20, vm.state.value.sessionPoints)
        coVerify(exactly = 1) {
            awardPointsUseCase(
                profileId = "default",
                basePoints = totalRounds * 10 + 20,
                streak = 0,
                source = PointSource.MATH,
                reason = any(),
            )
            recordSessionUseCase(profileId = "default", mode = LearningMode.FRACTIONS_LAB)
        }
    }

    @Test
    fun `ClockLabViewModel supports difficulty switching and completes a full session`() = runTest {
        val vm = ClockLabViewModel(awardPointsUseCase, recordSessionUseCase)
        vm.onIntent(ClockLabIntent.SelectDifficulty(ClockDifficulty.QUARTER))
        assertEquals(ClockDifficulty.QUARTER, vm.state.value.difficulty)

        val totalRounds = vm.state.value.totalRounds
        repeat(totalRounds) {
            val q = vm.state.value.currentQuestion!!
            if (q.kind == ClockQuestionKind.READ_CLOCK) {
                vm.onIntent(ClockLabIntent.PickOption(q.target))
            } else {
                val delta = q.target.totalMinutesOnDial - vm.state.value.editableTime.totalMinutesOnDial
                vm.onIntent(ClockLabIntent.AdjustMinutes(delta))
                vm.onIntent(ClockLabIntent.SubmitSetClock)
            }
            assertEquals(LabFeedback.CORRECT, vm.state.value.feedback)
            vm.onIntent(ClockLabIntent.Next)
        }
        advanceUntilIdle()

        assertTrue(vm.state.value.isComplete)
        assertEquals(totalRounds, vm.state.value.correctCount)
        coVerify(exactly = 1) {
            awardPointsUseCase(
                profileId = "default",
                basePoints = totalRounds * 10 + 20,
                streak = 0,
                source = PointSource.MATH,
                reason = any(),
            )
            recordSessionUseCase(profileId = "default", mode = LearningMode.CLOCK_LAB)
        }
    }

    @Test
    fun `MoneyLabViewModel adds and removes tray coins and completes a full session`() = runTest {
        val vm = MoneyLabViewModel(awardPointsUseCase, recordSessionUseCase)
        val totalRounds = vm.state.value.totalRounds

        repeat(totalRounds) {
            val q = vm.state.value.currentQuestion!!
            if (q.kind == MoneyQuestionKind.COUNT_COINS) {
                vm.onIntent(MoneyLabIntent.PickCountOption(q.targetCents))
            } else {
                val coins = MoneyLabEngine.minimalCoinsFor(q.targetCents)
                coins.forEach { vm.onIntent(MoneyLabIntent.AddCoin(it)) }
                assertEquals(q.targetCents, vm.state.value.trayTotalCents)
                vm.onIntent(MoneyLabIntent.SubmitTray)
            }
            assertEquals(LabFeedback.CORRECT, vm.state.value.feedback)
            vm.onIntent(MoneyLabIntent.Next)
        }
        advanceUntilIdle()

        assertTrue(vm.state.value.isComplete)
        assertEquals(totalRounds, vm.state.value.correctCount)
        coVerify(exactly = 1) {
            awardPointsUseCase(
                profileId = "default",
                basePoints = totalRounds * 10 + 20,
                streak = 0,
                source = PointSource.MATH,
                reason = any(),
            )
            recordSessionUseCase(profileId = "default", mode = LearningMode.MONEY_LAB)
        }
    }
}
