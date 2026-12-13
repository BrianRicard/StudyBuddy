package com.studybuddy.feature.reading.questions

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.studybuddy.core.domain.model.ReadingPassage
import com.studybuddy.core.domain.model.ReadingQuestion
import com.studybuddy.core.domain.model.ReadingQuestionType
import com.studybuddy.core.domain.model.ReadingTheme
import com.studybuddy.core.domain.repository.ReadingRepository
import com.studybuddy.shared.tts.TtsManager
import com.studybuddy.shared.tts.TtsState
import io.mockk.coEvery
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
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class QuestionsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val readingRepository: ReadingRepository = mockk()

    private val voice = MutableStateFlow<TtsState>(TtsState.Ready)
    private val tts = mockk<TtsManager>(relaxed = true)

    private val testQuestions = listOf(
        ReadingQuestion(
            id = "p1_q1",
            passageId = "p1",
            questionIndex = 0,
            type = ReadingQuestionType.MULTIPLE_CHOICE,
            questionText = "What did the tortoise do?",
            options = listOf("Run", "Walk slowly", "Sleep", "Fly"),
            correctAnswer = "Walk slowly",
            explanation = "The tortoise walked slowly but steadily.",
            evidenceSentenceIndex = 1,
        ),
        ReadingQuestion(
            id = "p1_q2",
            passageId = "p1",
            questionIndex = 1,
            type = ReadingQuestionType.TRUE_FALSE,
            questionText = "The hare won the race.",
            options = null,
            correctAnswer = "false",
            explanation = "The tortoise won because the hare napped.",
            evidenceSentenceIndex = 3,
        ),
        ReadingQuestion(
            id = "p1_q3",
            passageId = "p1",
            questionIndex = 2,
            type = ReadingQuestionType.FIND_IN_TEXT,
            questionText = "Which sentence shows the hare was overconfident?",
            options = null,
            correctAnswer = "2",
            explanation = "Sentence 2 shows overconfidence.",
            evidenceSentenceIndex = 2,
        ),
    )

    private val testPassage = ReadingPassage(
        id = "p1",
        language = "EN",
        tier = 1,
        theme = ReadingTheme.ANIMALS,
        title = "The Tortoise and the Hare",
        passage = "Sentence one. Sentence two. Sentence three. Sentence four.",
        wordCount = 50,
        source = "public_domain",
        sourceAttribution = "Aesop's Fables",
        questions = testQuestions,
    )

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        every { tts.state } returns voice
        coEvery { readingRepository.getPassageById("p1") } returns testPassage
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel() = QuestionsViewModel(
        savedStateHandle = SavedStateHandle(
            mapOf("passageId" to "p1", "readingTimeMs" to 5000L),
        ),
        readingRepository = readingRepository,
        ttsManager = tts,
    )

    @Test
    fun `init loads passage and sets loading false`() = runTest {
        val vm = createViewModel()
        advanceUntilIdle()

        val state = vm.state.value
        assertFalse(state.isLoading)
        assertEquals("p1", state.passage?.id)
        assertEquals(3, state.totalQuestions)
        assertEquals(0, state.currentQuestionIndex)
    }

    @Test
    fun `selecting answer updates selectedAnswer`() = runTest {
        val vm = createViewModel()
        advanceUntilIdle()

        vm.onIntent(QuestionsIntent.SelectAnswer("Walk slowly"))

        assertEquals("Walk slowly", vm.state.value.selectedAnswer)
    }

    @Test
    fun `confirming correct answer marks it correct`() = runTest {
        val vm = createViewModel()
        advanceUntilIdle()

        vm.onIntent(QuestionsIntent.SelectAnswer("Walk slowly"))
        vm.onIntent(QuestionsIntent.ConfirmAnswer)

        val state = vm.state.value
        assertTrue(state.isAnswerRevealed)
        assertEquals(1, state.answers.size)
        assertTrue(state.answers[0].isCorrect)
    }

    @Test
    fun `confirming wrong answer marks it incorrect`() = runTest {
        val vm = createViewModel()
        advanceUntilIdle()

        vm.onIntent(QuestionsIntent.SelectAnswer("Run"))
        vm.onIntent(QuestionsIntent.ConfirmAnswer)

        assertFalse(vm.state.value.answers[0].isCorrect)
    }

    @Test
    fun `cannot select answer after reveal`() = runTest {
        val vm = createViewModel()
        advanceUntilIdle()

        vm.onIntent(QuestionsIntent.SelectAnswer("Walk slowly"))
        vm.onIntent(QuestionsIntent.ConfirmAnswer)
        vm.onIntent(QuestionsIntent.SelectAnswer("Run"))

        assertEquals("Walk slowly", vm.state.value.selectedAnswer)
    }

    @Test
    fun `next question advances index and clears selection`() = runTest {
        val vm = createViewModel()
        advanceUntilIdle()

        vm.onIntent(QuestionsIntent.SelectAnswer("Walk slowly"))
        vm.onIntent(QuestionsIntent.ConfirmAnswer)
        vm.onIntent(QuestionsIntent.NextQuestion)

        val state = vm.state.value
        assertEquals(1, state.currentQuestionIndex)
        assertNull(state.selectedAnswer)
        assertFalse(state.isAnswerRevealed)
    }

    @Test
    fun `toggle passage toggles expanded state`() = runTest {
        val vm = createViewModel()
        advanceUntilIdle()

        assertFalse(vm.state.value.showPassageExpanded)
        vm.onIntent(QuestionsIntent.TogglePassage)
        assertTrue(vm.state.value.showPassageExpanded)
        vm.onIntent(QuestionsIntent.TogglePassage)
        assertFalse(vm.state.value.showPassageExpanded)
    }

    @Test
    fun `changing answer before confirm tracks changedAnswer`() = runTest {
        val vm = createViewModel()
        advanceUntilIdle()

        vm.onIntent(QuestionsIntent.SelectAnswer("Run"))
        vm.onIntent(QuestionsIntent.SelectAnswer("Walk slowly"))
        vm.onIntent(QuestionsIntent.ConfirmAnswer)

        assertTrue(vm.state.value.answers[0].changedAnswer)
    }

    @Test
    fun `not changing answer has changedAnswer false`() = runTest {
        val vm = createViewModel()
        advanceUntilIdle()

        vm.onIntent(QuestionsIntent.SelectAnswer("Walk slowly"))
        vm.onIntent(QuestionsIntent.ConfirmAnswer)

        assertFalse(vm.state.value.answers[0].changedAnswer)
    }

    @Test
    fun `finishing last question emits NavigateToResults`() = runTest {
        val vm = createViewModel()
        advanceUntilIdle()

        vm.effects.test {
            // Answer all 3 questions
            vm.onIntent(QuestionsIntent.SelectAnswer("Walk slowly"))
            vm.onIntent(QuestionsIntent.ConfirmAnswer)
            vm.onIntent(QuestionsIntent.NextQuestion)

            vm.onIntent(QuestionsIntent.SelectAnswer("false"))
            vm.onIntent(QuestionsIntent.ConfirmAnswer)
            vm.onIntent(QuestionsIntent.NextQuestion)

            vm.onIntent(QuestionsIntent.SelectAnswer("2"))
            vm.onIntent(QuestionsIntent.ConfirmAnswer)
            advanceUntilIdle()

            val effect = awaitItem()
            assertTrue(effect is QuestionsEffect.NavigateToResults)
            val results = effect as QuestionsEffect.NavigateToResults
            assertEquals(3, results.score)
            assertEquals(3, results.totalQuestions)
            assertTrue(results.allCorrectFirstTry)
            assertEquals(1, results.tier)
        }
    }

    @Test
    fun `missed answers wait for the child and do not leak later answers`() = runTest {
        val vm = createViewModel()
        advanceUntilIdle()
        val show = QuestionsIntent.ShowClue(sound = true, slow = false)
        vm.onIntent(show)
        vm.onIntent(QuestionsIntent.NextQuestion)
        assertFalse(vm.state.value.isClueVisible)
        assertEquals(0, vm.state.value.currentQuestionIndex)
        vm.onIntent(QuestionsIntent.SelectAnswer("Walk slowly"))
        vm.onIntent(QuestionsIntent.ConfirmAnswer)
        vm.onIntent(show)
        assertFalse(vm.state.value.isClueVisible)
        vm.onIntent(QuestionsIntent.NextQuestion)
        vm.onIntent(QuestionsIntent.SelectAnswer("true"))
        vm.onIntent(QuestionsIntent.ConfirmAnswer)
        advanceUntilIdle() // The last correct answer had a pending timer.
        assertEquals(1, vm.state.value.currentQuestionIndex)
        assertTrue(vm.state.value.reviewingMiss)
        vm.onIntent(QuestionsIntent.ShowClue(sound = false, slow = true))
        assertTrue(vm.state.value.isClueVisible)
        assertEquals("Sentence four.", vm.state.value.clue?.sentence)
        verify(exactly = 0) { tts.speak(any(), any(), any()) }
        vm.onIntent(QuestionsIntent.NextQuestion)
        assertFalse(vm.state.value.isClueVisible)
        assertNull(vm.state.value.clue)
    }

    @Test
    fun `hearing the evidence respects the passage language and leaves the final score intact`() = runTest {
        val french = testPassage.copy(
            language = "fr_CA",
            passage = "Un lièvre court. Il fait une sieste. La tortue gagne.",
            questions = listOf(testQuestions.first()),
        )
        coEvery { readingRepository.getPassageById("p1") } returns french
        val vm = createViewModel()
        advanceUntilIdle()
        vm.effects.test {
            vm.onIntent(QuestionsIntent.SelectAnswer("Run"))
            vm.onIntent(QuestionsIntent.ConfirmAnswer)
            advanceUntilIdle()
            expectNoEvents()
            vm.onIntent(QuestionsIntent.ShowClue(sound = true, slow = true))
            assertEquals(
                ReadingClue("Un lièvre court.", "Il fait une sieste.", "La tortue gagne."),
                vm.state.value.clue,
            )
            verify(exactly = 1) { tts.speak("Il fait une sieste.", Locale.CANADA_FRENCH, TtsManager.SPEED_SLOW) }
            voice.value = TtsState.Speaking("Il fait une sieste.")
            vm.onIntent(QuestionsIntent.SelectAnswer("Walk slowly"))
            vm.onIntent(QuestionsIntent.ConfirmAnswer)
            vm.onIntent(QuestionsIntent.NextQuestion)
            vm.onIntent(QuestionsIntent.NextQuestion)
            advanceUntilIdle()
            val results = awaitItem() as QuestionsEffect.NavigateToResults
            assertEquals(0, results.score)
            assertFalse(results.allCorrectFirstTry)
            assertEquals(1, vm.state.value.answers.size)
            verify(exactly = 1) { tts.stop() }
            expectNoEvents()
        }
    }

    @Test
    fun `only highlight evidence that belongs to the passage and agrees with the answer`() {
        val question = testQuestions.first()
        assertNull(testPassage.clueFor(question.copy(evidenceSentenceIndex = -1)))
        assertNull(testPassage.clueFor(question.copy(evidenceSentenceIndex = 4)))
        assertNull(testPassage.clueFor(question.copy(passageId = "other")))
        assertNull(testPassage.clueFor(testQuestions.last().copy(correctAnswer = "1")))
        assertNull(testPassage.copy(source = ReadingPassage.SOURCE_USER_SCAN).clueFor(question))
        assertNull(testPassage.clueFor(question.copy(evidenceSentenceIndex = 0))?.before)
        assertNull(testPassage.clueFor(question.copy(evidenceSentenceIndex = 3))?.after)
    }
}
