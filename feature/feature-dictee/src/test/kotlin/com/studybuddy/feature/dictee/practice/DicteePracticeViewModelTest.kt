package com.studybuddy.feature.dictee.practice

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.google.mlkit.vision.digitalink.Ink
import com.studybuddy.core.common.practice.PracticeDrafts
import com.studybuddy.core.domain.model.DicteeList
import com.studybuddy.core.domain.model.DicteeWord
import com.studybuddy.core.domain.model.InputMode
import com.studybuddy.core.domain.model.LearningMode
import com.studybuddy.core.domain.model.PointSource
import com.studybuddy.core.domain.model.WordGardenSummary
import com.studybuddy.core.domain.repository.DicteeRepository
import com.studybuddy.core.domain.repository.SettingsRepository
import com.studybuddy.core.domain.usecase.dictee.GetDicteeWordGardenUseCase
import com.studybuddy.core.domain.usecase.dictee.GetMixedPracticeWordsUseCase
import com.studybuddy.core.domain.usecase.dictee.GetPracticeWordsUseCase
import com.studybuddy.core.domain.usecase.plan.RecordSessionUseCase
import com.studybuddy.shared.ink.InkRecognitionManager
import com.studybuddy.shared.points.AwardPointsUseCase
import com.studybuddy.shared.tts.TtsManager
import com.studybuddy.shared.tts.TtsState
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.Instant
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DicteePracticeViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val dicteeRepository: DicteeRepository = mockk(relaxed = true)
    private val settingsRepository: SettingsRepository = mockk(relaxed = true)
    private val ttsManager: TtsManager = mockk(relaxed = true)
    private val getPracticeWordsUseCase: GetPracticeWordsUseCase = mockk()
    private val getMixedPracticeWordsUseCase: GetMixedPracticeWordsUseCase = mockk(relaxed = true)
    private val getDicteeWordGardenUseCase: GetDicteeWordGardenUseCase = mockk(relaxed = true)
    private val awardPointsUseCase: AwardPointsUseCase = mockk(relaxed = true)
    private val inkRecognitionManager: InkRecognitionManager = mockk(relaxed = true)
    private val recordSession: RecordSessionUseCase = mockk(relaxed = true)

    private val testWords = listOf(
        DicteeWord(id = "w1", listId = "list1", word = "maison"),
        DicteeWord(id = "w2", listId = "list1", word = "chat"),
        DicteeWord(id = "w3", listId = "list1", word = "école"),
    )

    private val testList = DicteeList(
        id = "list1",
        profileId = "default",
        title = "Test List",
        language = "fr",
        createdAt = Instant.fromEpochMilliseconds(0),
        updatedAt = Instant.fromEpochMilliseconds(0),
    )

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        every { ttsManager.state } returns MutableStateFlow(TtsState.Ready)
        every { dicteeRepository.getList("list1") } returns flowOf(testList)
        every { getPracticeWordsUseCase("list1") } returns flowOf(testWords)
        every { getDicteeWordGardenUseCase(any()) } returns flowOf(WordGardenSummary())
        coEvery { settingsRepository.isAccentStrict() } returns flowOf(false)
        coEvery { settingsRepository.isDysgraphiaModeEnabled() } returns flowOf(false)
        coEvery { settingsRepository.isSlowReadAloudEnabled() } returns flowOf(false)
        coEvery { awardPointsUseCase(any(), any(), any(), any(), any()) } returns 10
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(
        savedStateHandle: SavedStateHandle = SavedStateHandle(mapOf("listId" to "list1")),
        drafts: PracticeDrafts = PracticeDrafts(),
    ): DicteePracticeViewModel {
        return DicteePracticeViewModel(
            savedStateHandle = savedStateHandle,
            getPracticeWordsUseCase = getPracticeWordsUseCase,
            getMixedPracticeWordsUseCase = getMixedPracticeWordsUseCase,
            getDicteeWordGardenUseCase = getDicteeWordGardenUseCase,
            dicteeRepository = dicteeRepository,
            settingsRepository = settingsRepository,
            awardPointsUseCase = awardPointsUseCase,
            recordSession = recordSession,
            drafts = drafts,
            rewardCalculator = com.studybuddy.shared.points.RewardCalculator(),
            ttsManager = ttsManager,
            inkRecognitionManager = inkRecognitionManager,
        )
    }

    @Test
    fun `load words populates state`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(3, state.words.size)
        assertEquals("Test List", state.listTitle)
        assertEquals(0, state.currentIndex)
    }

    @Test
    fun `submit correct answer sets feedback with high star rating and increments streak`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onIntent(DicteePracticeIntent.UpdateInput("maison"))
        advanceUntilIdle()
        viewModel.onIntent(DicteePracticeIntent.CheckAnswer)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertNotNull(state.feedback)
        assertTrue(state.feedback!!.isCorrect)
        assertEquals(5, state.feedback!!.starRating)
        assertEquals(1, state.streak)
        // sessionScore is set at session end, not per-word
        assertEquals(DicteeSessionState.SCORED, state.sessionState)
    }

    @Test
    fun `submit incorrect answer sets feedback with low star rating and resets streak`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        // First get a correct answer to build streak
        viewModel.onIntent(DicteePracticeIntent.UpdateInput("maison"))
        advanceUntilIdle()
        viewModel.onIntent(DicteePracticeIntent.CheckAnswer)
        advanceUntilIdle()
        assertEquals(1, viewModel.state.value.streak)

        // Move to next word
        viewModel.onIntent(DicteePracticeIntent.NextWord)
        advanceUntilIdle()

        // Submit wrong answer
        viewModel.onIntent(DicteePracticeIntent.UpdateInput("wrong"))
        advanceUntilIdle()
        viewModel.onIntent(DicteePracticeIntent.CheckAnswer)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertNotNull(state.feedback)
        assertTrue(!state.feedback!!.isCorrect)
        assertEquals(0, state.streak)
    }

    @Test
    fun `switch input mode changes mode and clears input`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(InputMode.KEYBOARD, viewModel.state.value.inputMode)

        viewModel.onIntent(DicteePracticeIntent.SwitchInputMode(InputMode.HANDWRITING))
        advanceUntilIdle()
        assertEquals(InputMode.HANDWRITING, viewModel.state.value.inputMode)
        assertEquals("", viewModel.state.value.userInput)

        viewModel.onIntent(DicteePracticeIntent.SwitchInputMode(InputMode.KEYBOARD))
        advanceUntilIdle()
        assertEquals(InputMode.KEYBOARD, viewModel.state.value.inputMode)
    }

    @Test
    fun `switch to letter tiles mode populates tiles and answer slots`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onIntent(DicteePracticeIntent.SwitchInputMode(InputMode.LETTER_TILES))
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(InputMode.LETTER_TILES, state.inputMode)
        assertTrue(state.letterTiles.isNotEmpty())
        assertEquals(6, state.answerSlots.size) // "maison" has 6 letters
        assertTrue(state.answerSlots.all { it == null }) // All slots empty initially
    }

    @Test
    fun `next word advances index and clears state`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onIntent(DicteePracticeIntent.UpdateInput("maison"))
        advanceUntilIdle()
        viewModel.onIntent(DicteePracticeIntent.CheckAnswer)
        advanceUntilIdle()
        viewModel.onIntent(DicteePracticeIntent.NextWord)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(1, state.currentIndex)
        assertEquals("", state.userInput)
        assertNull(state.feedback)
        assertEquals(DicteeSessionState.IDLE, state.sessionState)
    }

    @Test
    fun `answers emit one feedback event apiece and moving to the next word is quiet`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.effects.test {
            viewModel.onIntent(DicteePracticeIntent.UpdateInput("maison"))
            viewModel.onIntent(DicteePracticeIntent.CheckAnswer)
            advanceUntilIdle()
            assertEquals(DicteePracticeEffect.WordScored(true), awaitItem())
            viewModel.onIntent(DicteePracticeIntent.NextWord)
            advanceUntilIdle()
            expectNoEvents()
            viewModel.onIntent(DicteePracticeIntent.UpdateInput("wrong"))
            viewModel.onIntent(DicteePracticeIntent.CheckAnswer)
            advanceUntilIdle()
            assertEquals(DicteePracticeEffect.WordScored(false), awaitItem())
            expectNoEvents()
        }
    }

    @Test
    fun `complete all words emits NavigateToResults`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.effects.test {
            // Answer all 3 words
            repeat(3) {
                viewModel.onIntent(DicteePracticeIntent.UpdateInput(testWords[it].word))
                advanceUntilIdle()
                viewModel.onIntent(DicteePracticeIntent.CheckAnswer)
                advanceUntilIdle()
                viewModel.onIntent(DicteePracticeIntent.NextWord)
                advanceUntilIdle()
            }

            // Collect effects - should include ShowPoints and NavigateToResults
            val effects = cancelAndConsumeRemainingEvents()
            assertTrue(
                effects.filterIsInstance<app.cash.turbine.Event.Item<DicteePracticeEffect>>().any {
                    it.value is DicteePracticeEffect.NavigateToResults
                },
            )
        }
    }

    @Test
    fun `show hint makes hint visible`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(false, viewModel.state.value.hintVisible)

        viewModel.onIntent(DicteePracticeIntent.ShowHint)
        advanceUntilIdle()

        assertEquals(true, viewModel.state.value.hintVisible)
    }

    @Test
    fun `retry word clears input and feedback and drops last session result`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onIntent(DicteePracticeIntent.UpdateInput("wrong"))
        advanceUntilIdle()
        viewModel.onIntent(DicteePracticeIntent.CheckAnswer)
        advanceUntilIdle()

        assertEquals(1, viewModel.state.value.sessionResults.size)

        viewModel.onIntent(DicteePracticeIntent.RetryWord)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals("", state.userInput)
        assertNull(state.feedback)
        assertEquals(0, state.sessionResults.size)
        assertEquals(DicteeSessionState.IDLE, state.sessionState)
        assertTrue(state.retriedCurrentWord)

        viewModel.onIntent(DicteePracticeIntent.UpdateInput("maison"))
        viewModel.onIntent(DicteePracticeIntent.CheckAnswer)
        advanceUntilIdle()
        assertEquals(true, viewModel.state.value.feedback?.isCorrect)
        assertTrue(viewModel.state.value.retriedCurrentWord)
        viewModel.onIntent(DicteePracticeIntent.NextWord)
        advanceUntilIdle()
        assertEquals(false, viewModel.state.value.retriedCurrentWord)
    }

    @Test
    fun `a full attempt including mistakes counts once even with a double tap`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()
        repeat(testWords.size) {
            viewModel.onIntent(DicteePracticeIntent.UpdateInput("wrong"))
            repeat(2) { viewModel.onIntent(DicteePracticeIntent.CheckAnswer) }
            advanceUntilIdle()
            coVerify(exactly = 0) { recordSession.practice(any(), any(), any(), any(), any(), any(), any()) }
            repeat(2) { viewModel.onIntent(DicteePracticeIntent.NextWord) }
        }
        advanceUntilIdle()
        assertTrue(viewModel.state.value.isComplete)
        assertTrue(viewModel.state.value.attemptedEveryWord)
        coVerify(exactly = 1) {
            recordSession.practice("default", LearningMode.DICTEE, "list1", 0, 3, testWords.map { it.word }, true)
        }
    }

    @Test
    fun `reopening after a mistake preserves word order feedback and review across a retry`() = runTest {
        val drafts = PracticeDrafts()
        val first = createViewModel(drafts = drafts)
        advanceUntilIdle()
        first.onIntent(DicteePracticeIntent.UpdateInput("wrong"))
        first.onIntent(DicteePracticeIntent.CheckAnswer)
        advanceUntilIdle()
        every { getPracticeWordsUseCase("list1") } returns flowOf(testWords.reversed())
        val copy = createViewModel(drafts = drafts)
        advanceUntilIdle()
        assertTrue(copy.state.value.resumed)
        assertEquals(first.state.value.feedback, copy.state.value.feedback)
        assertEquals(testWords, copy.state.value.words)
        copy.onIntent(DicteePracticeIntent.RetryWord)
        testWords.forEach {
            copy.onIntent(DicteePracticeIntent.UpdateInput(it.word))
            copy.onIntent(DicteePracticeIntent.CheckAnswer)
            advanceUntilIdle()
            copy.onIntent(DicteePracticeIntent.NextWord)
        }
        advanceUntilIdle()
        coVerify(exactly = 1) {
            recordSession.practice("default", LearningMode.DICTEE, "list1", 2, 3, listOf("maison"), true)
        }
        assertNull(drafts.latest("default", 0, "dictee", null))
    }

    @Test
    fun `short or duplicate French lists and other languages remain extra practice`() {
        assertTrue(DicteePracticeState(words = testWords).homeworkList)
        assertEquals(false, DicteePracticeState(words = testWords.take(2)).homeworkList)
        val repeated = testWords.take(2) + testWords.first().copy(word = " MAISON ")
        assertEquals(false, DicteePracticeState(words = repeated).homeworkList)
        assertEquals(false, DicteePracticeState(words = testWords, french = false).homeworkList)
    }

    @Test
    fun `skipping words can reach results but does not complete homework`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.onIntent(DicteePracticeIntent.UpdateInput("maison"))
        viewModel.onIntent(DicteePracticeIntent.CheckAnswer)
        advanceUntilIdle()
        viewModel.onIntent(DicteePracticeIntent.NextWord)
        repeat(testWords.size - 1) { viewModel.onIntent(DicteePracticeIntent.SkipWord) }
        advanceUntilIdle()
        assertTrue(viewModel.state.value.isComplete)
        assertEquals(false, viewModel.state.value.attemptedEveryWord)
        coVerify(exactly = 1) {
            recordSession.practice("default", LearningMode.DICTEE, "list1", 1, 1, listOf("chat", "école"), false)
        }
    }

    @Test
    fun `session end awards points via use case`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        // Complete all 3 words to trigger session-end reward
        repeat(3) {
            viewModel.onIntent(DicteePracticeIntent.UpdateInput(testWords[it].word))
            advanceUntilIdle()
            viewModel.onIntent(DicteePracticeIntent.CheckAnswer)
            advanceUntilIdle()
            viewModel.onIntent(DicteePracticeIntent.NextWord)
            advanceUntilIdle()
        }

        coVerify {
            awardPointsUseCase(
                profileId = any(),
                basePoints = any(),
                streak = 0,
                source = PointSource.DICTEE,
                reason = match { it.contains("correct") },
            )
        }
    }

    @Test
    fun `correct answer updates word mastery in repository`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onIntent(DicteePracticeIntent.UpdateInput("maison"))
        advanceUntilIdle()
        viewModel.onIntent(DicteePracticeIntent.CheckAnswer)
        advanceUntilIdle()

        coVerify {
            dicteeRepository.updateWord(
                match { it.id == "w1" && it.attempts == 1 && it.correctCount == 1 },
            )
        }
    }

    @Test
    fun `handwriting recognized updates user input`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onIntent(DicteePracticeIntent.HandwritingRecognized("maison"))
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals("maison", state.recognizedText)
        assertEquals("maison", state.userInput)
        assertEquals(DicteeSessionState.HANDWRITING, state.sessionState)
    }

    @Test
    fun `play word calls TTS manager`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onIntent(DicteePracticeIntent.PlayWord)
        advanceUntilIdle()

        verify { ttsManager.speak("maison", any(), any()) }
    }

    @Test
    fun `RecognizeInk triggers ink recognition and updates userInput`() = runTest {
        val testInk = Ink.builder().build()
        coEvery { inkRecognitionManager.recognize(testInk) } returns Result.success("bonjour")

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onIntent(DicteePracticeIntent.RecognizeInk(testInk))
        advanceUntilIdle()

        coVerify { inkRecognitionManager.recognize(testInk) }

        val state = viewModel.state.value
        assertEquals("bonjour", state.userInput)
        assertEquals("bonjour", state.recognizedText)
    }

    @Test
    fun `RecognizeInk with blank result does not update userInput`() = runTest {
        val testInk = Ink.builder().build()
        coEvery { inkRecognitionManager.recognize(testInk) } returns Result.success("")

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onIntent(DicteePracticeIntent.RecognizeInk(testInk))
        advanceUntilIdle()

        coVerify { inkRecognitionManager.recognize(testInk) }

        val state = viewModel.state.value
        assertEquals("", state.userInput)
        assertNull(state.recognizedText)
    }

    @Test
    fun `switch input mode clears user input`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onIntent(DicteePracticeIntent.UpdateInput("partial"))
        advanceUntilIdle()
        assertEquals("partial", viewModel.state.value.userInput)

        viewModel.onIntent(DicteePracticeIntent.SwitchInputMode(InputMode.HANDWRITING))
        advanceUntilIdle()

        assertEquals("", viewModel.state.value.userInput)
        assertEquals(InputMode.HANDWRITING, viewModel.state.value.inputMode)
    }

    @Test
    fun `RecognizeInk with failure does not update userInput`() = runTest {
        val testInk = Ink.builder().build()
        coEvery {
            inkRecognitionManager.recognize(testInk)
        } returns Result.failure(IllegalStateException("Recognizer not initialized"))

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onIntent(DicteePracticeIntent.RecognizeInk(testInk))
        advanceUntilIdle()

        coVerify { inkRecognitionManager.recognize(testInk) }

        val state = viewModel.state.value
        assertEquals("", state.userInput)
        assertNull(state.recognizedText)
    }

    @Test
    fun `skip word adds a skipped result and advances`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onIntent(DicteePracticeIntent.SkipWord)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(1, state.currentIndex)
        assertEquals(1, state.sessionResults.size)
        assertTrue(!state.sessionResults.first().isCorrect)
        assertEquals(0, state.streak)
    }

    @Test
    fun `check answer transitions through CHECKING state`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onIntent(DicteePracticeIntent.UpdateInput("maison"))
        advanceUntilIdle()

        viewModel.onIntent(DicteePracticeIntent.CheckAnswer)

        // After dispatching but before delay completes, state should be CHECKING
        testDispatcher.scheduler.advanceTimeBy(100)
        assertEquals(DicteeSessionState.CHECKING, viewModel.state.value.sessionState)

        // After delay, should be SCORED
        advanceUntilIdle()
        assertEquals(DicteeSessionState.SCORED, viewModel.state.value.sessionState)
    }

    @Test
    fun `session results accumulate across words`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        // Answer first word correctly
        viewModel.onIntent(DicteePracticeIntent.UpdateInput("maison"))
        advanceUntilIdle()
        viewModel.onIntent(DicteePracticeIntent.CheckAnswer)
        advanceUntilIdle()
        assertEquals(1, viewModel.state.value.sessionResults.size)

        // Move to next and answer incorrectly
        viewModel.onIntent(DicteePracticeIntent.NextWord)
        advanceUntilIdle()
        viewModel.onIntent(DicteePracticeIntent.UpdateInput("wrong"))
        advanceUntilIdle()
        viewModel.onIntent(DicteePracticeIntent.CheckAnswer)
        advanceUntilIdle()
        assertEquals(2, viewModel.state.value.sessionResults.size)

        val results = viewModel.state.value.sessionResults
        assertTrue(results[0].isCorrect)
        assertTrue(!results[1].isCorrect)
    }

    @Test
    fun `tap tile places letter in first empty slot`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        // Switch to letter tiles mode
        viewModel.onIntent(DicteePracticeIntent.SwitchInputMode(InputMode.LETTER_TILES))
        advanceUntilIdle()

        val tilesBeforeTap = viewModel.state.value.letterTiles
        assertTrue(tilesBeforeTap.isNotEmpty())

        // Tap first tile
        viewModel.onIntent(DicteePracticeIntent.TapTile(0))
        advanceUntilIdle()

        val state = viewModel.state.value
        assertTrue(state.letterTiles[0].isUsed)
        assertEquals(state.letterTiles[0].letter, state.answerSlots[0])
        assertEquals(DicteeSessionState.TYPING, state.sessionState)
    }

    @Test
    fun `remove from slot returns tile to available`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onIntent(DicteePracticeIntent.SwitchInputMode(InputMode.LETTER_TILES))
        advanceUntilIdle()

        // Tap a tile to place it
        viewModel.onIntent(DicteePracticeIntent.TapTile(0))
        advanceUntilIdle()
        assertTrue(viewModel.state.value.letterTiles[0].isUsed)

        // Remove from slot
        viewModel.onIntent(DicteePracticeIntent.RemoveFromSlot(0))
        advanceUntilIdle()

        val state = viewModel.state.value
        assertNull(state.answerSlots[0])
    }
}
