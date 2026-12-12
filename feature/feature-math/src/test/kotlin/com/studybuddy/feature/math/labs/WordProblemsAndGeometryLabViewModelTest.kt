package com.studybuddy.feature.math.labs

import com.studybuddy.core.domain.model.LearningMode
import com.studybuddy.core.domain.model.PointSource
import com.studybuddy.core.domain.model.mathlabs.GeometryQuestion
import com.studybuddy.core.domain.repository.SettingsRepository
import com.studybuddy.core.domain.usecase.plan.RecordSessionUseCase
import com.studybuddy.core.domain.usecase.points.AwardPointsUseCase
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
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
class WordProblemsAndGeometryLabViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val settingsRepository: SettingsRepository = mockk(relaxed = true)
    private val awardPointsUseCase: AwardPointsUseCase = mockk(relaxed = true)
    private val recordSession: RecordSessionUseCase = mockk(relaxed = true)

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { settingsRepository.getAppLocale() } returns MutableStateFlow("fr")
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `WordProblemsLabViewModel toggles bar model hint and awards stars on completion`() = runTest {
        val vm = WordProblemsLabViewModel(
            settingsRepository = settingsRepository,
            awardPointsUseCase = awardPointsUseCase,
            recordSession = recordSession,
        )
        advanceUntilIdle()
        assertEquals("fr", vm.state.value.locale)

        vm.onIntent(WordProblemsLabIntent.ToggleBarModelHint)
        assertTrue(vm.state.value.showBarModelHint)

        repeat(vm.state.value.totalRounds) {
            val q = vm.state.value.currentQuestion!!
            vm.onIntent(WordProblemsLabIntent.PickAnswer(q.correctAnswer))
            assertEquals(LabFeedback.CORRECT, vm.state.value.feedback)
            vm.onIntent(WordProblemsLabIntent.Next)
        }
        advanceUntilIdle()

        assertTrue(vm.state.value.isComplete)
        assertEquals(100, vm.state.value.sessionPoints)
        coVerify(exactly = 1) {
            awardPointsUseCase(any(), 100, 0, PointSource.MATH, any())
        }
        coVerify(exactly = 1) { recordSession(any(), LearningMode.WORD_PROBLEMS_LAB) }
    }

    @Test
    fun `GeometryLabViewModel scores all four question types and awards stars on completion`() = runTest {
        val vm = GeometryLabViewModel(
            awardPointsUseCase = awardPointsUseCase,
            recordSession = recordSession,
        )

        repeat(vm.state.value.totalRounds) {
            when (val q = vm.state.value.currentQuestion!!) {
                is GeometryQuestion.AreaPerimeter ->
                    vm.onIntent(GeometryLabIntent.PickNumber(q.correctAnswer))
                is GeometryQuestion.MetricConversion ->
                    vm.onIntent(GeometryLabIntent.PickNumber(q.correctAnswer))
                is GeometryQuestion.AngleClassify ->
                    vm.onIntent(GeometryLabIntent.PickAngle(q.correctType))
                is GeometryQuestion.SymmetryCheck ->
                    vm.onIntent(GeometryLabIntent.PickSymmetry(q.isSymmetrical))
            }
            assertEquals(LabFeedback.CORRECT, vm.state.value.feedback)
            vm.onIntent(GeometryLabIntent.Next)
        }
        advanceUntilIdle()

        assertTrue(vm.state.value.isComplete)
        assertEquals(100, vm.state.value.sessionPoints)
        coVerify(exactly = 1) {
            awardPointsUseCase(any(), 100, 0, PointSource.MATH, any())
        }
        coVerify(exactly = 1) { recordSession(any(), LearningMode.GEOMETRY_LAB) }
    }
}
