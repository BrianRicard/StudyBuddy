package com.studybuddy.feature.conjugation.boss

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.studybuddy.core.common.constants.PointValues
import com.studybuddy.core.domain.model.conjugation.ConjugationStages
import com.studybuddy.core.domain.model.conjugation.ConjugationStep
import com.studybuddy.core.domain.repository.ConjugationRepository
import com.studybuddy.core.domain.repository.StepResultOutcome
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
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BossViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val conjugationRepository: ConjugationRepository = mockk()
    private val awardPointsUseCase: AwardPointsUseCase = mockk(relaxed = true)
    private val ttsManager: TtsManager = mockk(relaxed = true)

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        coEvery {
            conjugationRepository.recordStepResult(any(), any(), any(), any(), any())
        } returns StepResultOutcome(firstCompletion = true, newBest = true)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(stageId: String = "etre") = BossViewModel(
        savedStateHandle = SavedStateHandle(mapOf("stageId" to stageId)),
        conjugationRepository = conjugationRepository,
        awardPointsUseCase = awardPointsUseCase,
        recordSession = mockk(relaxed = true),
        ttsManager = ttsManager,
    )

    /** Breaks all three Phase 1 shield hearts cleanly. */
    private fun BossViewModel.breakAllShields() {
        while (state.value.phase == BossPhase.SHIELD_STRIKE) {
            val strike = state.value.currentShieldStrike!!
            onIntent(BossIntent.AnswerShield(strike.correctForm))
        }
    }

    /** Enters Phase 2 (BUILD) by starting the fight and clearing the shield hearts. */
    private fun BossViewModel.enterRapPhase() {
        onIntent(BossIntent.StartBuilding)
        breakAllShields()
        onIntent(BossIntent.BeginRapPhase)
    }

    /** Rebuilds the current sentence by always tapping the expected chip. */
    private fun BossViewModel.solveCurrentSentence() {
        while (state.value.phase == BossPhase.BUILD) {
            val current = state.value
            val expected = current.targetWords[current.builtWords.size]
            val chip = current.bank.first { !it.isUsed && it.text == expected }
            onIntent(BossIntent.TapChip(chip.id))
        }
    }

    @Test
    fun `starts with an intro, three shield hearts, and the stage boss`() {
        val viewModel = createViewModel()

        val state = viewModel.state.value
        assertEquals(BossPhase.INTRO, state.phase)
        assertEquals(3, state.sentences.size)
        assertEquals(BossViewModel.SHIELD_HEARTS, state.shieldStrikes.size)
        assertEquals("frog", state.stage?.bossCharacterId)
    }

    @Test
    fun `starting the boss fight enters Phase 1 shield breaker and unlocks Phase 2 after 3 hits`() {
        val viewModel = createViewModel()

        viewModel.onIntent(BossIntent.StartBuilding)
        assertEquals(BossPhase.SHIELD_STRIKE, viewModel.state.value.phase)
        assertEquals(3, viewModel.state.value.remainingShieldHearts)

        // Wrong strike increments mistakes without advancing.
        val firstStrike = viewModel.state.value.currentShieldStrike!!
        val wrongOption = firstStrike.options.first { it != firstStrike.correctForm }
        viewModel.onIntent(BossIntent.AnswerShield(wrongOption))
        assertEquals(1, viewModel.state.value.mistakes)
        assertEquals(wrongOption, viewModel.state.value.wrongShieldOption)
        assertEquals(3, viewModel.state.value.remainingShieldHearts)

        // Answering all 3 shield strikes shatters the shield.
        viewModel.breakAllShields()
        assertEquals(BossPhase.SHIELD_BROKEN, viewModel.state.value.phase)
        assertEquals(0, viewModel.state.value.remainingShieldHearts)

        // Beginning Phase 2 shuffles the word bank for sentence 1.
        viewModel.onIntent(BossIntent.BeginRapPhase)
        val buildState = viewModel.state.value
        assertEquals(BossPhase.BUILD, buildState.phase)
        assertEquals(buildState.targetWords.sorted(), buildState.bank.map { it.text }.sorted())
    }

    @Test
    fun `tapping the right words rebuilds the sentence`() = runTest {
        val viewModel = createViewModel()
        viewModel.enterRapPhase()

        viewModel.solveCurrentSentence()

        val state = viewModel.state.value
        assertEquals(BossPhase.SENTENCE_DONE, state.phase)
        assertEquals(state.targetWords, state.builtWords)
        assertEquals(0, state.mistakes)
    }

    @Test
    fun `a wrong chip shakes gently and costs nothing but a mistake count`() = runTest {
        val viewModel = createViewModel()
        viewModel.enterRapPhase()

        val current = viewModel.state.value
        val expected = current.targetWords.first()
        val wrongChip = current.bank.first { it.text != expected }
        viewModel.onIntent(BossIntent.TapChip(wrongChip.id))

        val state = viewModel.state.value
        assertEquals(BossPhase.BUILD, state.phase)
        assertEquals(1, state.mistakes)
        assertEquals(wrongChip.id, state.shakeChipId)
        assertTrue(state.builtWords.isEmpty())
    }

    @Test
    fun `chapter 3 boss adds a decoy word chip in the sentence bank`() = runTest {
        val viewModel = createViewModel(stageId = "aller_futur")
        viewModel.enterRapPhase()

        val state = viewModel.state.value
        assertEquals(state.targetWords.size + 1, state.bank.size)
        // Solving still completes cleanly even with the unused decoy chip left over.
        viewModel.solveCurrentSentence()
        assertEquals(BossPhase.SENTENCE_DONE, viewModel.state.value.phase)
    }

    @Test
    fun `completing both phases wins the boss battle`() = runTest {
        val viewModel = createViewModel()
        viewModel.enterRapPhase()

        repeat(3) {
            viewModel.solveCurrentSentence()
            viewModel.onIntent(BossIntent.NextSentence)
        }

        assertEquals(BossPhase.WON, viewModel.state.value.phase)
    }

    @Test
    fun `finishing records combined shield and rap score and awards the stage completion bonus`() = runTest {
        val viewModel = createViewModel()
        viewModel.enterRapPhase()
        val totalChecks = viewModel.state.value.totalScoredChecks

        viewModel.effects.test {
            repeat(3) {
                viewModel.solveCurrentSentence()
                viewModel.onIntent(BossIntent.NextSentence)
            }
            viewModel.onIntent(BossIntent.Finish)
            advanceUntilIdle()

            assertEquals(BossEffect.Completed, awaitItem())
        }

        coVerify {
            conjugationRepository.recordStepResult(
                profileId = "default",
                stageId = "etre",
                step = ConjugationStep.BOSS,
                correct = totalChecks,
                total = totalChecks,
            )
        }
        coVerify {
            awardPointsUseCase(
                profileId = "default",
                basePoints = PointValues.CONJUGATION_STAGE_COMPLETE,
                streak = 0,
                source = any(),
                reason = any(),
            )
        }
    }

    @Test
    fun `chapter finale stages are flagged for the grumpy king finale`() {
        assertTrue(createViewModel(stageId = "dire").state.value.isFinalStage)
        assertEquals("lion", createViewModel(stageId = "dire").state.value.stage?.bossCharacterId)
        assertTrue(createViewModel(stageId = "avoir_imparfait").state.value.isFinalStage)
        assertTrue(createViewModel(stageId = "vouloir_conditionnel").state.value.isFinalStage)
    }

    @Test
    fun `shield strikes have one valid answer for the displayed subject and tense`() {
        ConjugationStages.all.forEach { stage ->
            val viewModel = createViewModel(stage.id)
            viewModel.state.value.shieldStrikes.forEach { strike ->
                val cue = stage.verb.cue(stage.tense, strike.person)
                assertTrue(strike.prompt.contains(cue.blank, ignoreCase = true))
                assertEquals(cue.answer, strike.correctForm)
                assertEquals(1, strike.options.count { it in cue.acceptedForms })
            }
        }
    }
}
