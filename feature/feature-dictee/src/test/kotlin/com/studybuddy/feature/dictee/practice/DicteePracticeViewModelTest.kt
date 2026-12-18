package com.studybuddy.feature.dictee.practice

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.google.mlkit.vision.digitalink.Ink
import com.studybuddy.core.common.practice.PracticeDrafts
import com.studybuddy.core.common.practice.PracticeKey
import com.studybuddy.core.domain.model.DicteeList
import com.studybuddy.core.domain.model.DicteeWord
import com.studybuddy.core.domain.model.InputMode
import com.studybuddy.core.domain.model.LearningMode
import com.studybuddy.core.domain.model.PointSource
import com.studybuddy.core.domain.model.WordGardenSummary
import com.studybuddy.core.domain.model.frenchSpellingClue
import com.studybuddy.core.domain.model.frenchSpellingPrompt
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
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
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
    fun `a tricky round focuses on fixes and misses and cannot pay or replace homework`() = runTest {
        val drafts = PracticeDrafts()
        coEvery { recordSession.practice(any(), any(), any(), any(), any(), any(), any()) } returns true
        val vm = createViewModel(drafts = drafts)
        advanceUntilIdle()
        fun answer(text: String) {
            vm.onIntent(DicteePracticeIntent.UpdateInput(text))
            vm.onIntent(DicteePracticeIntent.CheckAnswer)
            advanceUntilIdle()
        }
        vm.onIntent(DicteePracticeIntent.ReviewTrickyWords)
        assertEquals(false, vm.state.value.isReview)
        answer("maizon")
        vm.onIntent(DicteePracticeIntent.RetryWord)
        answer("maison")
        vm.onIntent(DicteePracticeIntent.NextWord)
        answer("chat")
        vm.onIntent(DicteePracticeIntent.NextWord)
        answer("écle")
        vm.onIntent(DicteePracticeIntent.NextWord)
        advanceUntilIdle()

        val summary = vm.state.value
        assertEquals(
            listOf(SpellingOutcome.CORRECTED, SpellingOutcome.FIRST_TRY, SpellingOutcome.LEARNING),
            summary.words.indices.map(summary::outcome),
        )
        assertEquals(true, summary.homeworkCredit)
        repeat(2) { vm.onIntent(DicteePracticeIntent.ReviewTrickyWords) }
        assertTrue(vm.state.value.isReview)
        assertEquals(listOf("maison", "école"), vm.state.value.words.map { it.word })
        for (word in listOf("maison", "école")) {
            answer(word)
            assertNull(drafts.latest("default", 0, "dictee", null))
            repeat(2) { vm.onIntent(DicteePracticeIntent.NextWord) }
        }
        advanceUntilIdle()
        assertTrue(vm.state.value.isComplete)
        assertEquals(0, vm.state.value.sessionScore)
        assertEquals(false, vm.state.value.homeworkList)
        vm.onIntent(DicteePracticeIntent.ReturnToSummary)
        assertEquals(summary, vm.state.value)
        coVerify(exactly = 4) { dicteeRepository.recordAttempt(any(), any(), any()) }
        coVerify(exactly = 1) { awardPointsUseCase(any(), any(), any(), any(), any()) }
        coVerify(exactly = 1) { recordSession.practice(any(), any(), any(), any(), any(), any(), any()) }
    }

    @Test
    fun `abandoning an unscored review during checking leaves skipped words skipped`() = runTest {
        val vm = createViewModel()
        advanceUntilIdle()
        repeat(5) { vm.onIntent(DicteePracticeIntent.SkipWord) }
        vm.onIntent(DicteePracticeIntent.FinishAsPractice)
        advanceUntilIdle()
        val summary = vm.state.value
        assertTrue(summary.isComplete)
        assertTrue(summary.words.indices.all { summary.outcome(it) == SpellingOutcome.SKIPPED })
        vm.onIntent(DicteePracticeIntent.ReviewTrickyWords)
        assertEquals(false, vm.state.value.homeworkList)
        vm.onIntent(DicteePracticeIntent.UpdateInput("maison"))
        vm.onIntent(DicteePracticeIntent.CheckAnswer)
        testDispatcher.scheduler.advanceTimeBy(100)
        vm.onIntent(DicteePracticeIntent.ReturnToSummary)
        advanceUntilIdle()
        assertEquals(summary, vm.state.value)
        coVerify(exactly = 0) { dicteeRepository.recordAttempt(any(), any(), any()) }
        coVerify(exactly = 0) { awardPointsUseCase(any(), any(), any(), any(), any()) }
        coVerify(exactly = 0) { recordSession.practice(any(), any(), any(), any(), any(), any(), any()) }
    }

    @Test
    fun `all first try words leave no review and a correct score cannot be replaced`() = runTest {
        val vm = createViewModel()
        advanceUntilIdle()
        for (word in testWords) {
            vm.onIntent(DicteePracticeIntent.UpdateInput(word.word))
            vm.onIntent(DicteePracticeIntent.CheckAnswer)
            advanceUntilIdle()
            vm.onIntent(DicteePracticeIntent.RetryWord)
            assertEquals(true, vm.state.value.feedback?.isCorrect)
            vm.onIntent(DicteePracticeIntent.NextWord)
        }
        advanceUntilIdle()
        vm.onIntent(DicteePracticeIntent.ReviewTrickyWords)
        assertTrue(vm.state.value.isComplete)
        assertTrue(vm.state.value.trickyWords.isEmpty())
        assertEquals(false, vm.state.value.isReview)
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
        coVerify(exactly = 1) { dicteeRepository.recordAttempt("default", "w1", false) }
        coVerify(exactly = 1) { dicteeRepository.recordAttempt("default", "w1", true) }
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
        assertTrue(viewModel.state.value.revisitingSkipped)
        assertEquals(false, viewModel.state.value.isComplete)
        viewModel.onIntent(DicteePracticeIntent.SkipWord)
        assertTrue(viewModel.state.value.mayFinishAsPractice)
        // A delayed tap on Later cannot trigger the explicit end action.
        viewModel.onIntent(DicteePracticeIntent.SkipWord)
        assertEquals(false, viewModel.state.value.isComplete)
        viewModel.onIntent(DicteePracticeIntent.FinishAsPractice)
        advanceUntilIdle()
        assertTrue(viewModel.state.value.isComplete)
        assertEquals(false, viewModel.state.value.attemptedEveryWord)
        coVerify(exactly = 1) {
            recordSession.practice("default", LearningMode.DICTEE, "list1", 1, 1, listOf("chat", "école"), false)
        }
    }

    @Test
    fun `a deferred word can be resumed before and after reordering without losing a miss or paying twice`() = runTest {
        val drafts = PracticeDrafts()
        val first = createViewModel(drafts = drafts)
        advanceUntilIdle()
        first.onIntent(DicteePracticeIntent.SkipWord)
        assertNotNull(drafts.latest("default", 0, "dictee", "list1"))
        val second = createViewModel(drafts = drafts)
        advanceUntilIdle()
        assertEquals("chat", second.state.value.currentWord?.word)
        for (word in listOf("cha", "école")) {
            second.onIntent(DicteePracticeIntent.UpdateInput(word))
            second.onIntent(DicteePracticeIntent.CheckAnswer)
            advanceUntilIdle()
            second.onIntent(DicteePracticeIntent.NextWord)
        }
        coVerify(exactly = 0) { recordSession.practice(any(), any(), any(), any(), any(), any(), any()) }
        coVerify(exactly = 0) { awardPointsUseCase(any(), any(), any(), any(), any()) }
        val last = createViewModel(drafts = drafts)
        advanceUntilIdle()
        assertTrue(last.state.value.revisitingSkipped)
        assertEquals("maison", last.state.value.currentWord?.word)
        assertEquals(listOf(0), last.state.value.mistakes)
        last.onIntent(DicteePracticeIntent.UpdateInput("maison"))
        last.onIntent(DicteePracticeIntent.CheckAnswer)
        advanceUntilIdle()
        repeat(2) { last.onIntent(DicteePracticeIntent.NextWord) }
        advanceUntilIdle()
        coVerify(exactly = 1) {
            recordSession.practice("default", LearningMode.DICTEE, "list1", 2, 3, listOf("chat"), true)
        }
        coVerify(exactly = 1) { awardPointsUseCase(any(), any(), any(), any(), any()) }
        assertNull(drafts.latest("default", 0, "dictee", "list1"))
    }

    @Test
    fun `old skipped drafts regain Continue and only actual errors appear in review`() = runTest {
        val drafts = PracticeDrafts()
        val slot = PracticeKey("default", 0, drafts.today(), "dictee", "LIST", "list1")
        val old = """
            {
                "words":[{"id":"w1","spelling":"maison"},{"id":"w2","spelling":"chat"},{"id":"w3","spelling":"école"}],
                "index":2,"mode":"KEYBOARD","input":"",
                "answers":[{"text":"","mode":"KEYBOARD"},{"text":"cha","mode":"KEYBOARD"}],
                "mistakes":[0,1],"retried":false,"listened":false,"streak":0,"tiles":[],"slots":[]
            }
        """.trimIndent()
        drafts.save(slot, false, old)
        val restored = createViewModel(drafts = drafts)
        advanceUntilIdle()
        assertTrue(restored.state.value.resumed)
        assertEquals(slot, drafts.latest("default", 0, "dictee", "list1"))
        assertEquals(listOf(1), restored.state.value.mistakes)
        for (word in listOf("école", "maison")) {
            assertEquals(word, restored.state.value.currentWord?.word)
            restored.onIntent(DicteePracticeIntent.UpdateInput(word))
            restored.onIntent(DicteePracticeIntent.CheckAnswer)
            advanceUntilIdle()
            restored.onIntent(DicteePracticeIntent.NextWord)
        }
        advanceUntilIdle()
        coVerify(exactly = 1) {
            recordSession.practice("default", LearningMode.DICTEE, "list1", 2, 3, listOf("chat"), true)
        }
    }

    @Test
    fun `submitted words keep their accent policy on resume and new exercises follow settings`() = runTest {
        every { getPracticeWordsUseCase("list1") } returns flowOf(testWords.reversed())
        val drafts = PracticeDrafts()
        val first = createViewModel(drafts = drafts)
        advanceUntilIdle()
        first.onIntent(DicteePracticeIntent.UpdateInput("ecole"))
        first.onIntent(DicteePracticeIntent.CheckAnswer)
        advanceUntilIdle()
        assertEquals(true, first.state.value.feedback?.isCorrect)

        every { settingsRepository.isAccentStrict() } returns flowOf(true)
        val resumed = createViewModel(drafts = drafts)
        val strict = createViewModel()
        advanceUntilIdle()
        assertEquals(first.state.value.feedback, resumed.state.value.feedback)
        strict.onIntent(DicteePracticeIntent.UpdateInput("ecole"))
        strict.onIntent(DicteePracticeIntent.CheckAnswer)
        advanceUntilIdle()
        assertEquals(false, strict.state.value.feedback?.isCorrect)
    }

    @Test
    fun `another sentence keeps the same word partial answer grading and voice across resume`() = runTest {
        val drafts = PracticeDrafts()
        val word = testWords.first().copy(word = "aujourd’hui", attempts = 1)
        every { dicteeRepository.getList("list1") } returns flowOf(testList.copy(language = "fr_CA"))
        every { getPracticeWordsUseCase("list1") } returns flowOf(listOf(word))
        val voice = MutableStateFlow<TtsState>(TtsState.Ready)
        every { ttsManager.state } returns voice
        val first = createViewModel(drafts = drafts)
        advanceUntilIdle()
        assertEquals(frenchSpellingClue(word.word, 1), first.state.value.spellingClue)
        first.onIntent(DicteePracticeIntent.PlayWord)
        val prompt = frenchSpellingPrompt(word.word, 1)
        verify { ttsManager.speak(prompt, Locale.CANADA_FRENCH, TtsManager.SPEED_NORMAL) }
        voice.value = TtsState.Speaking(prompt)
        advanceUntilIdle()
        first.onIntent(DicteePracticeIntent.AnotherSentence)
        assertEquals(1, first.state.value.sentenceTurn)
        voice.value = TtsState.Ready
        advanceUntilIdle()
        first.onIntent(DicteePracticeIntent.UpdateInput("aujour"))
        first.onIntent(DicteePracticeIntent.AnotherSentence)
        val other = frenchSpellingPrompt(word.word, 2)
        verify { ttsManager.speak(other, Locale.CANADA_FRENCH, TtsManager.SPEED_NORMAL) }
        assertEquals(frenchSpellingClue(word.word, 2), first.state.value.spellingClue)
        assertEquals("aujour", first.state.value.userInput)
        coVerify(exactly = 0) { dicteeRepository.recordAttempt(any(), any(), any()) }

        val restored = createViewModel(drafts = drafts)
        advanceUntilIdle()
        assertTrue(restored.state.value.resumed)
        assertEquals("aujour", restored.state.value.userInput)
        assertEquals(first.state.value.spellingClue, restored.state.value.spellingClue)
        restored.onIntent(DicteePracticeIntent.PlayWordSlow)
        verify { ttsManager.speak(other, Locale.CANADA_FRENCH, TtsManager.SPEED_SLOW) }
        restored.onIntent(DicteePracticeIntent.UpdateInput("aujourd'hui"))
        restored.onIntent(DicteePracticeIntent.CheckAnswer)
        advanceUntilIdle()
        assertTrue(restored.state.value.feedback!!.isCorrect)
        coVerify(exactly = 1) { dicteeRepository.recordAttempt("default", word.id, true) }
    }

    @Test
    fun `a repeated spelling from another unit gets a fresh context in the same challenge`() = runTest {
        every { dicteeRepository.getList("list2") } returns flowOf(testList.copy(id = "list2"))
        val ids = listOf("list1", "list2")
        every { getMixedPracticeWordsUseCase(ids) } returns flowOf(
            listOf(DicteeWord("a", "list1", "hôpital"), DicteeWord("b", "list2", "HÔPITAL")),
        )
        val round = createViewModel(SavedStateHandle(mapOf("listIds" to ids.joinToString("|"))))
        advanceUntilIdle()
        assertEquals(frenchSpellingClue("hôpital"), round.state.value.spellingClue)
        round.onIntent(DicteePracticeIntent.SkipWord)
        assertEquals(frenchSpellingClue("hôpital", 1), round.state.value.spellingClue)
        assertEquals("HÔPITAL", round.state.value.currentWord?.word)
        coVerify(exactly = 0) { dicteeRepository.recordAttempt(any(), any(), any()) }
    }

    @Test
    fun `French examples rotate on later attempts even without a voice and stay off other languages`() = runTest {
        every { ttsManager.state } returns MutableStateFlow(TtsState.Error("No voice"))
        val word = testWords.first().copy(word = "clé", attempts = 2)
        every { getPracticeWordsUseCase("list1") } returns flowOf(listOf(word))
        val french = createViewModel()
        advanceUntilIdle()
        french.onIntent(DicteePracticeIntent.PlayWord)
        assertEquals(frenchSpellingClue("clé", 2), french.state.value.spellingClue)
        french.onIntent(DicteePracticeIntent.AnotherSentence)
        assertEquals(frenchSpellingClue("clé"), french.state.value.spellingClue)
        assertTrue(french.state.value.isInputEnabled)

        every { dicteeRepository.getList("list1") } returns flowOf(testList.copy(language = "en"))
        val english = createViewModel()
        advanceUntilIdle()
        english.onIntent(DicteePracticeIntent.PlayWord)
        english.onIntent(DicteePracticeIntent.AnotherSentence)
        assertNull(english.state.value.spellingClue)
        assertEquals(false, english.state.value.hasAnotherSentence)
        verify(exactly = 1) { ttsManager.speak(word.word, any(), any()) }
    }

    @Test
    fun `Canadian French gives sentence context and a silent device still permits typing`() = runTest {
        every { dicteeRepository.getList("list1") } returns flowOf(testList.copy(language = "fr_CA"))
        every { getPracticeWordsUseCase("list1") } returns flowOf(
            listOf(testWords[0].copy(word = "leurs"), testWords[1].copy(word = "leur"), testWords[2]),
        )
        val voice = MutableStateFlow<TtsState>(TtsState.Ready)
        every { ttsManager.state } returns voice
        val viewModel = createViewModel()
        advanceUntilIdle()
        assertTrue(viewModel.state.value.homeworkList)
        assertEquals("Les enfants rangent ___ deux livres.", viewModel.state.value.spellingClue)
        viewModel.onIntent(DicteePracticeIntent.PlayWord)
        verify { ttsManager.speak(match { it.contains("leurs deux livres") }, Locale.CANADA_FRENCH, any()) }
        voice.value = TtsState.Error("Voice unavailable")
        advanceUntilIdle()
        assertTrue(viewModel.state.value.isInputEnabled)
        viewModel.onIntent(DicteePracticeIntent.SkipWord)
        assertEquals("Les enfants rangent ___ unique livre.", viewModel.state.value.spellingClue)
        assertEquals(false, viewModel.state.value.canAnswer)
    }

    @Test
    fun `skipping every word offers a way out without stars rewards or session credit`() = runTest {
        val drafts = PracticeDrafts()
        val first = createViewModel(drafts = drafts)
        advanceUntilIdle()
        repeat(testWords.size) { first.onIntent(DicteePracticeIntent.SkipWord) }
        val resumed = createViewModel(drafts = drafts)
        advanceUntilIdle()
        assertTrue(resumed.state.value.revisitingSkipped)
        repeat(testWords.size - 1) { resumed.onIntent(DicteePracticeIntent.SkipWord) }
        assertTrue(resumed.state.value.mayFinishAsPractice)
        resumed.onIntent(DicteePracticeIntent.FinishAsPractice)
        advanceUntilIdle()
        assertTrue(resumed.state.value.isComplete)
        assertNull(resumed.state.value.feedback)
        assertEquals(0, resumed.state.value.averageStars)
        assertEquals(0, resumed.state.value.sessionScore)
        assertEquals(false, resumed.state.value.homeworkCredit)
        coVerify(exactly = 0) { recordSession.practice(any(), any(), any(), any(), any(), any(), any()) }
        coVerify(exactly = 0) { awardPointsUseCase(any(), any(), any(), any(), any()) }
        assertNull(drafts.latest("default", 0, "dictee", "list1"))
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

        coVerify(exactly = 1) { dicteeRepository.recordAttempt("default", "w1", true) }
        coVerify(exactly = 0) { dicteeRepository.updateWord(any()) }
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
    fun `clearing ink or switching to typing prevents a late result from replacing the new input`() = runTest {
        val testInk = Ink.builder().build()
        coEvery { inkRecognitionManager.recognize(testInk) } coAnswers {
            delay(100)
            Result.success("old strokes")
        }
        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.onIntent(DicteePracticeIntent.SwitchInputMode(InputMode.HANDWRITING))
        viewModel.onIntent(DicteePracticeIntent.RecognizeInk(testInk))
        runCurrent()
        assertTrue(viewModel.state.value.recognitionPending)
        viewModel.onIntent(DicteePracticeIntent.UpdateInput(""))
        advanceUntilIdle()
        assertEquals("", viewModel.state.value.userInput)
        assertEquals(false, viewModel.state.value.recognitionPending)

        viewModel.onIntent(DicteePracticeIntent.RecognizeInk(testInk))
        runCurrent()
        assertTrue(viewModel.state.value.recognitionPending)
        viewModel.onIntent(DicteePracticeIntent.SwitchInputMode(InputMode.KEYBOARD))
        viewModel.onIntent(DicteePracticeIntent.UpdateInput("maison"))
        advanceUntilIdle()
        assertEquals("maison", viewModel.state.value.userInput)
        assertEquals(false, viewModel.state.value.recognitionPending)
        assertNull(viewModel.state.value.recognizedText)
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

    @Test
    fun `words with punctuation and spaces can be completed with the letter tiles`() = runTest {
        val targets = listOf("d’abord", "quelques-unes", "sans que", "paraître", "août")
        val words = targets.mapIndexed { i, word -> testWords.first().copy(id = "target$i", word = word) }
        every { getPracticeWordsUseCase("list1") } returns flowOf(words)
        coEvery { settingsRepository.isAccentStrict() } returns flowOf(true)
        val vm = createViewModel()
        advanceUntilIdle()
        vm.onIntent(DicteePracticeIntent.SwitchInputMode(InputMode.LETTER_TILES))
        for ((i, answer) in listOf("d'abord", "quelques-unes", "sans que", "paraitre", "aout").withIndex()) {
            for (letter in answer) {
                val index = vm.state.value.letterTiles.indexOfFirst { !it.isUsed && it.letter == letter }
                assertTrue(index >= 0, answer)
                vm.onIntent(DicteePracticeIntent.TapTile(index))
            }
            vm.onIntent(DicteePracticeIntent.CheckAnswer)
            advanceUntilIdle()
            assertEquals(true, vm.state.value.feedback?.isCorrect, answer)
            if (i < targets.lastIndex) vm.onIntent(DicteePracticeIntent.NextWord)
        }
        assertTrue(vm.state.value.mistakes.isEmpty())
    }

    @Test
    fun `both spellings are playable with tiles and restored without a miss`() = runTest {
        val words = listOf("clé", "boite", "école").mapIndexed { i, word -> testWords[i].copy(word = word) }
        every { getPracticeWordsUseCase("list1") } returns flowOf(words)
        coEvery { settingsRepository.isAccentStrict() } returns flowOf(true)
        val drafts = PracticeDrafts()
        val first = createViewModel(drafts = drafts)
        advanceUntilIdle()
        first.onIntent(DicteePracticeIntent.SwitchInputMode(InputMode.LETTER_TILES))
        for (answer in listOf("clef", "boîte")) {
            assertTrue(first.state.value.answerSlots.size >= answer.length)
            for (letter in answer) {
                val index = first.state.value.letterTiles.indexOfFirst { !it.isUsed && it.letter == letter }
                assertTrue(index >= 0, answer)
                first.onIntent(DicteePracticeIntent.TapTile(index))
            }
            first.onIntent(DicteePracticeIntent.CheckAnswer)
            advanceUntilIdle()
            assertEquals(true, first.state.value.feedback?.isCorrect)
            if (answer == "clef") first.onIntent(DicteePracticeIntent.NextWord)
        }
        val restored = createViewModel(drafts = drafts)
        advanceUntilIdle()
        val state = restored.state.value
        assertTrue(state.resumed)
        assertEquals(words, state.words)
        assertEquals(listOf("clef", "boîte"), state.sessionResults.map { it.referenceWord })
        assertTrue(state.mistakes.isEmpty())
        assertTrue(state.trickyWords.isEmpty())
        assertEquals(2, state.streak)
        coVerify(exactly = 2) { dicteeRepository.recordAttempt("default", any(), true) }
    }

    @Test
    fun `a legacy alternative is regraded but a genuine retry survives resume`() {
        val words = listOf(testWords[0].copy(word = "clé"))
        val score = DicteeScorer.scoreWord("clé", "clef", "fr")
        val state = DicteePracticeState(words = words, sessionResults = listOf(score), mistakes = listOf(0))
        val draft = kotlinx.serialization.json.Json.decodeFromString<DicteeCheckpoint>(state.snapshot())
        assertTrue(draft.copy(version = 2).restore(state, words) { "fr" }.mistakes.isEmpty())
        assertEquals(listOf(0), draft.copy(version = 2, retried = true).restore(state, words) { "fr" }.mistakes)
        assertEquals(listOf(0), draft.restore(state, words) { "fr" }.mistakes)
    }
}
