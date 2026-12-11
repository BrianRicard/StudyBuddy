package com.studybuddy.feature.home.dailymix

import com.studybuddy.core.domain.model.PointSource
import com.studybuddy.core.domain.model.dailymix.DailyMixEngine
import com.studybuddy.core.domain.repository.AtelierReviewRepository
import com.studybuddy.core.domain.repository.DicteeRepository
import com.studybuddy.core.domain.repository.MathFactsReviewRepository
import com.studybuddy.core.domain.repository.ParentPlanRepository
import com.studybuddy.core.domain.repository.SettingsRepository
import com.studybuddy.core.domain.usecase.dictee.GetDicteeWordGardenUseCase
import com.studybuddy.core.domain.usecase.plan.RecordSessionUseCase
import com.studybuddy.shared.points.AwardPointsUseCase
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DailyMixViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val mathRepo: MathFactsReviewRepository = mockk()
    private val atelierRepo: AtelierReviewRepository = mockk()
    private val dicteeRepo: DicteeRepository = mockk()
    private val settingsRepo: SettingsRepository = mockk()
    private val awardPoints: AwardPointsUseCase = mockk(relaxed = true)
    private val planRepo: ParentPlanRepository = mockk(relaxed = true)

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        every { mathRepo.getReviews(any()) } returns flowOf(emptyList())
        every { atelierRepo.getReviews(any()) } returns flowOf(emptyList())
        every { dicteeRepo.getListsForProfile(any()) } returns flowOf(emptyList())
        every { settingsRepo.getGrammarProgressJson(any()) } returns flowOf("[]")
        every { settingsRepo.getAppLocale() } returns flowOf("en")
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `completing all 8 cards awards earned stars plus combo finish bonus`() = runTest {
        val vm = DailyMixViewModel(
            mathFactsReviewRepository = mathRepo,
            atelierReviewRepository = atelierRepo,
            getWordGarden = GetDicteeWordGardenUseCase(dicteeRepo),
            settingsRepository = settingsRepo,
            awardPointsUseCase = awardPoints,
            recordSession = RecordSessionUseCase(planRepo),
        )
        advanceUntilIdle()

        assertFalse(vm.state.value.isLoading)
        assertEquals(DailyMixEngine.DEFAULT_MIX_SIZE, vm.state.value.totalCards)

        repeat(vm.state.value.totalCards) {
            val answer = vm.state.value.currentCard!!.correctAnswer
            vm.onIntent(DailyMixIntent.PickOption(answer))
            assertEquals(MixAnswerFeedback.CORRECT, vm.state.value.feedback)
            vm.onIntent(DailyMixIntent.NextCard)
        }
        advanceUntilIdle()

        assertTrue(vm.state.value.isComplete)
        assertEquals(DailyMixEngine.DEFAULT_MIX_SIZE, vm.state.value.correctCount)
        val expectedStars = DailyMixEngine.DEFAULT_MIX_SIZE * 10 + DailyMixEngine.COMBO_FINISH_BONUS
        assertEquals(expectedStars, vm.state.value.sessionPoints)
        coVerify {
            awardPoints(
                profileId = "default",
                basePoints = expectedStars,
                streak = 0,
                source = PointSource.PLAN_BONUS,
                reason = any(),
            )
        }
    }
}
