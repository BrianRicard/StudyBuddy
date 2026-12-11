package com.studybuddy.feature.conjugation.grammar

import com.studybuddy.core.domain.model.LearningMode
import com.studybuddy.core.domain.model.PointSource
import com.studybuddy.core.domain.model.grammar.FrenchGrammarEngine
import com.studybuddy.core.domain.model.grammar.GrammarCategory
import com.studybuddy.core.domain.repository.SettingsRepository
import com.studybuddy.core.domain.usecase.plan.RecordSessionUseCase
import com.studybuddy.core.domain.usecase.points.AwardPointsUseCase
import com.studybuddy.shared.tts.TtsManager
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.util.Locale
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
class GrammarWorkshopViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val settingsRepository: SettingsRepository = mockk(relaxed = true)
    private val awardPointsUseCase: AwardPointsUseCase = mockk(relaxed = true)
    private val recordSession: RecordSessionUseCase = mockk(relaxed = true)
    private val ttsManager: TtsManager = mockk(relaxed = true)
    private val storedJson = MutableStateFlow("[]")

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { settingsRepository.getAppLocale() } returns MutableStateFlow("fr")
        every { settingsRepository.getGrammarProgressJson(any()) } returns storedJson
        coEvery { settingsRepository.setGrammarProgressJson(any(), any()) } answers {
            storedJson.value = secondArg()
        }
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createVm() = GrammarWorkshopViewModel(
        settingsRepository = settingsRepository,
        awardPointsUseCase = awardPointsUseCase,
        recordSession = recordSession,
        ttsManager = ttsManager,
    )

    @Test
    fun `hub loads category summaries and starting homophones session builds 8 questions`() = runTest {
        val vm = createVm()
        advanceUntilIdle()

        assertEquals(GrammarScreenPhase.HUB, vm.state.value.phase)
        assertEquals(3, vm.state.value.categorySummaries.size)

        vm.onIntent(GrammarWorkshopIntent.StartSession(GrammarCategory.HOMOPHONES))
        assertEquals(GrammarScreenPhase.PRACTICE, vm.state.value.phase)
        assertEquals(FrenchGrammarEngine.DEFAULT_SESSION_SIZE, vm.state.value.totalRounds)
        assertTrue(vm.state.value.sessionQuestions.all { it.category == GrammarCategory.HOMOPHONES })
    }

    @Test
    fun `answering full session persists mastery speaks French TTS and awards stars`() = runTest {
        val vm = createVm()
        advanceUntilIdle()

        vm.onIntent(GrammarWorkshopIntent.StartSession(GrammarCategory.ARTICLES_GENDER))
        val firstQuestion = vm.state.value.currentQuestion!!
        vm.onIntent(GrammarWorkshopIntent.SpeakCurrentSentence)
        verify { ttsManager.speak(firstQuestion.fullSentence, Locale.FRENCH, any()) }

        repeat(vm.state.value.totalRounds) {
            val q = vm.state.value.currentQuestion!!
            vm.onIntent(GrammarWorkshopIntent.PickOption(q.correctAnswer))
            assertEquals(GrammarAnswerState.CORRECT, vm.state.value.answerState)
            assertTrue(vm.state.value.showTrickHint)
            vm.onIntent(GrammarWorkshopIntent.NextQuestion)
        }
        advanceUntilIdle()

        assertEquals(GrammarScreenPhase.COMPLETE, vm.state.value.phase)
        assertEquals(FrenchGrammarEngine.DEFAULT_SESSION_SIZE, vm.state.value.correctCount)
        assertEquals(100, vm.state.value.sessionPoints) // 8 * 10 + 20 bonus
        coVerify(exactly = 1) {
            awardPointsUseCase(
                profileId = any(),
                basePoints = 100,
                streak = 0,
                source = PointSource.CONJUGATION,
                reason = any(),
            )
        }
        coVerify(exactly = 1) { recordSession(profileId = any(), mode = LearningMode.VERB_QUEST) }
        coVerify(atLeast = 1) { settingsRepository.setGrammarProgressJson(any(), any()) }
    }
}
