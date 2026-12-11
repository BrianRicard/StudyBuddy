package com.studybuddy.feature.conjugation.battle

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.studybuddy.core.domain.model.conjugation.ConjugationStep
import com.studybuddy.core.domain.repository.ConjugationRepository
import com.studybuddy.core.domain.repository.StepResultOutcome
import com.studybuddy.core.domain.usecase.avatar.GrantCharacterUseCase
import com.studybuddy.core.domain.usecase.conjugation.BuildBattleRoundsUseCase
import com.studybuddy.core.domain.usecase.points.AwardPointsUseCase
import com.studybuddy.shared.tts.TtsManager
import io.mockk.coEvery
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
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BattleViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val conjugationRepository: ConjugationRepository = mockk()
    private val awardPointsUseCase: AwardPointsUseCase = mockk(relaxed = true)
    private val grantCharacterUseCase: GrantCharacterUseCase = mockk()
    private val ttsManager: TtsManager = mockk(relaxed = true)

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        coEvery {
            conjugationRepository.recordStepResult(any(), any(), any(), any(), any())
        } returns StepResultOutcome(firstCompletion = true, newBest = true)
        coEvery { grantCharacterUseCase(any(), any()) } returns true
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(stageId: String = "etre") = BattleViewModel(
        savedStateHandle = SavedStateHandle(mapOf("stageId" to stageId)),
        buildBattleRounds = BuildBattleRoundsUseCase(),
        conjugationRepository = conjugationRepository,
        awardPointsUseCase = awardPointsUseCase,
        grantCharacterUseCase = grantCharacterUseCase,
        ttsManager = ttsManager,
    )

    @Test
    fun `stage 1 battle has six rounds and starts on a question`() {
        val viewModel = createViewModel()

        val state = viewModel.state.value
        assertEquals(6, state.totalRounds)
        assertEquals(BattlePhase.QUESTION, state.phase)
        assertEquals(0f, state.cheerProgress)
    }

    @Test
    fun `a correct pick fills the cheer meter`() = runTest {
        val viewModel = createViewModel()
        val round = viewModel.state.value.currentRound!!

        viewModel.onIntent(BattleIntent.SelectOption(round.correctForm))

        val state = viewModel.state.value
        assertEquals(BattlePhase.CORRECT, state.phase)
        assertEquals(1, state.cheeredCount)
        assertEquals(1, state.firstTryCorrect)
    }

    @Test
    fun `a wrong pick encourages and requeues the question`() = runTest {
        val viewModel = createViewModel()
        val round = viewModel.state.value.currentRound!!
        val wrong = round.options.first { it != round.correctForm }

        viewModel.onIntent(BattleIntent.SelectOption(wrong))
        assertEquals(BattlePhase.ENCOURAGE, viewModel.state.value.phase)

        viewModel.onIntent(BattleIntent.Continue)

        val state = viewModel.state.value
        assertEquals(BattlePhase.QUESTION, state.phase)
        // The missed round went to the back of the queue: nothing is lost.
        assertEquals(6, state.queue.size)
        assertEquals(round, state.queue.last())
        assertEquals(0, state.cheeredCount)
    }

    @Test
    fun `answering every round wins the battle with a gift`() = runTest {
        val viewModel = createViewModel()

        repeat(6) {
            val round = viewModel.state.value.currentRound!!
            viewModel.onIntent(BattleIntent.SelectOption(round.correctForm))
            viewModel.onIntent(BattleIntent.Continue)
        }

        assertEquals(BattlePhase.GIFT, viewModel.state.value.phase)
        advanceUntilIdle()
        assertEquals(BattlePhase.WON, viewModel.state.value.phase)
        assertEquals(1f, viewModel.state.value.cheerProgress)
    }

    @Test
    fun `a battle with misses still ends in victory`() = runTest {
        val viewModel = createViewModel()

        // Miss the first round once, then answer everything correctly.
        val first = viewModel.state.value.currentRound!!
        viewModel.onIntent(BattleIntent.SelectOption(first.options.first { it != first.correctForm }))
        viewModel.onIntent(BattleIntent.Continue)

        repeat(6) {
            val round = viewModel.state.value.currentRound!!
            viewModel.onIntent(BattleIntent.SelectOption(round.correctForm))
            viewModel.onIntent(BattleIntent.Continue)
        }
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(BattlePhase.WON, state.phase)
        assertEquals(5, state.firstTryCorrect)
    }

    @Test
    fun `finishing records the first-try score and awards points`() = runTest {
        val viewModel = createViewModel()

        viewModel.effects.test {
            repeat(6) {
                val round = viewModel.state.value.currentRound!!
                viewModel.onIntent(BattleIntent.SelectOption(round.correctForm))
                viewModel.onIntent(BattleIntent.Continue)
            }
            advanceUntilIdle()
            viewModel.onIntent(BattleIntent.Finish)
            advanceUntilIdle()

            assertEquals(BattleEffect.Completed, awaitItem())
        }

        coVerify {
            conjugationRepository.recordStepResult(
                profileId = "default",
                stageId = "etre",
                step = ConjugationStep.BATTLE,
                correct = 6,
                total = 6,
            )
        }
        coVerify { awardPointsUseCase(any(), any(), any(), any(), any()) }
    }

    @Test
    fun `winning the battle unlocks the ladybug character`() = runTest {
        val viewModel = createViewModel()

        repeat(6) {
            val round = viewModel.state.value.currentRound!!
            viewModel.onIntent(BattleIntent.SelectOption(round.correctForm))
            viewModel.onIntent(BattleIntent.Continue)
        }
        advanceUntilIdle()

        assertTrue(viewModel.state.value.ladybugUnlocked)
        coVerify { grantCharacterUseCase("default", "ladybug") }
    }

    @Test
    fun `an already-owned ladybug is not reported as a new unlock`() = runTest {
        coEvery { grantCharacterUseCase(any(), any()) } returns false
        val viewModel = createViewModel()

        repeat(6) {
            val round = viewModel.state.value.currentRound!!
            viewModel.onIntent(BattleIntent.SelectOption(round.correctForm))
            viewModel.onIntent(BattleIntent.Continue)
        }
        advanceUntilIdle()

        assertFalse(viewModel.state.value.ladybugUnlocked)
    }

    @Test
    fun `later stages include review rounds`() {
        val viewModel = createViewModel(stageId = "dire")

        val state = viewModel.state.value
        assertEquals(8, state.totalRounds)
        assertTrue(state.queue.any { it.isReview })
    }

    @Test
    fun `three consecutive hits earn a streak shield that absorbs one miss`() = runTest {
        val viewModel = createViewModel()

        repeat(3) {
            val round = viewModel.state.value.currentRound!!
            viewModel.onIntent(BattleIntent.SelectOption(round.correctForm))
            viewModel.onIntent(BattleIntent.Continue)
        }

        val armed = viewModel.state.value
        assertEquals(3, armed.comboStreak)
        assertEquals(3, armed.bestCombo)
        assertTrue(armed.hasShield)
        assertEquals(9, armed.comboBonusPoints)

        // First miss is absorbed by the shield without breaking comboStreak.
        val fourth = viewModel.state.value.currentRound!!
        val wrong = fourth.options.first { it != fourth.correctForm }
        viewModel.onIntent(BattleIntent.SelectOption(wrong))

        val saved = viewModel.state.value
        assertEquals(BattlePhase.ENCOURAGE, saved.phase)
        assertTrue(saved.shieldSavedCombo)
        assertFalse(saved.hasShield)
        assertEquals(3, saved.comboStreak)

        // A second miss with no shield resets comboStreak to 0.
        viewModel.onIntent(BattleIntent.Continue)
        val fifth = viewModel.state.value.currentRound!!
        val wrongAgain = fifth.options.first { it != fifth.correctForm }
        viewModel.onIntent(BattleIntent.SelectOption(wrongAgain))

        val broken = viewModel.state.value
        assertFalse(broken.shieldSavedCombo)
        assertEquals(0, broken.comboStreak)
        assertEquals(3, broken.bestCombo)
    }

    @Test
    fun `chapter 3 stage includes four review rounds and context sentences`() {
        val viewModel = createViewModel(stageId = "aller_passe_compose")

        val state = viewModel.state.value
        assertEquals(10, state.totalRounds)
        val mainRounds = state.queue.filterNot { it.isReview }
        assertEquals(6, mainRounds.size)
        assertTrue(mainRounds.all { it.contextSentence != null })
    }
}
