package com.studybuddy.feature.math.tables.drill

import androidx.lifecycle.SavedStateHandle
import com.studybuddy.core.common.constants.PointValues
import com.studybuddy.core.common.practice.PracticeDrafts
import com.studybuddy.core.common.practice.PracticeKey
import com.studybuddy.core.domain.model.LearningMode
import com.studybuddy.core.domain.model.mathfacts.MathFact
import com.studybuddy.core.domain.model.mathfacts.MathFactReview
import com.studybuddy.core.domain.model.mathfacts.TablesCard
import com.studybuddy.core.domain.repository.ActiveProfileProvider
import com.studybuddy.core.domain.repository.MathFactAnswerOutcome
import com.studybuddy.core.domain.repository.MathFactsReviewRepository
import com.studybuddy.core.domain.usecase.mathfacts.BuildTablesSessionUseCase
import com.studybuddy.core.domain.usecase.mathfacts.CheckTablesAnswerUseCase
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
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.Instant
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TablesDrillViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val repository: MathFactsReviewRepository = mockk(relaxed = true)
    private val awardPointsUseCase: AwardPointsUseCase = mockk(relaxed = true)
    private val ttsManager: TtsManager = mockk(relaxed = true)
    private val recordSession: RecordSessionUseCase = mockk(relaxed = true)

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        every { repository.getReviews(any()) } returns flowOf(emptyList())
        coEvery { repository.recordAnswer(any(), any(), any(), any(), any()) } answers {
            val table = arg<Int>(1)
            val multiplicand = arg<Int>(2)
            MathFactAnswerOutcome(
                previousBox = 0,
                review = review(table, multiplicand, box = 1),
            )
        }
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun review(
        table: Int,
        multiplicand: Int,
        box: Int,
    ) = MathFactReview(
        id = "$table-$multiplicand",
        profileId = "default",
        table = table,
        multiplicand = multiplicand,
        box = box,
        dueAt = NOW,
        lapses = 0,
        updatedAt = NOW,
    )

    private fun createViewModel(
        mode: String = "TABLE",
        table: String? = "7",
        style: String? = null,
        profile: ActiveProfileProvider = ActiveProfileProvider.Default,
        drafts: PracticeDrafts = PracticeDrafts(),
    ) = TablesDrillViewModel(
        savedStateHandle = SavedStateHandle(
            buildMap {
                put("mode", mode)
                if (table != null) put("table", table)
                if (style != null) put("style", style)
            },
        ),
        buildSession = BuildTablesSessionUseCase(repository),
        checkAnswer = CheckTablesAnswerUseCase(),
        reviewRepository = repository,
        awardPointsUseCase = awardPointsUseCase,
        ttsManager = ttsManager,
        recordSession = recordSession,
        activeProfile = profile,
        drafts = drafts,
    )

    private fun TablesDrillViewModel.type(answer: Int) {
        answer.toString().forEach { onIntent(TablesDrillIntent.Digit(it.digitToInt())) }
    }

    private fun TablesDrillViewModel.answerCurrentCorrectly() {
        val fact = state.value.currentCard!!.fact
        type(if (state.value.isCurrentDivision) fact.multiplicand else fact.product)
        onIntent(TablesDrillIntent.Submit)
    }

    /** Walks (answering cleanly) until the current fact has a smaller neighbour. */
    private fun TablesDrillViewModel.driveToFactWithNeighbor(): MathFact = driveUntil { it.multiplicand > 1 }

    private fun TablesDrillViewModel.driveUntil(predicate: (MathFact) -> Boolean): MathFact {
        while (!predicate(state.value.currentCard!!.fact)) {
            answerCurrentCorrectly()
            testDispatcher.scheduler.advanceUntilIdle()
            onIntent(TablesDrillIntent.Next)
            testDispatcher.scheduler.advanceUntilIdle()
        }
        return state.value.currentCard!!.fact
    }

    @Test
    fun `a recurring miss gets a different illustration without an extra attempt or reward`() = runTest {
        val fact = MathFact(7, 8)
        every { repository.getReviews("default") } returns flowOf(
            listOf(
                review(7, 8, 1).copy(lapses = 1),
                review(7, 9, 1).copy(lapses = 2, profileId = "other"),
                review(7, 6, 4).copy(lapses = 1),
            ),
        )
        val vm = createViewModel()
        advanceUntilIdle()
        assertEquals(setOf(fact), vm.state.value.previouslyMissed)
        vm.driveUntil { it == fact }
        assertEquals(null, vm.state.value.coachingBoard)
        vm.type(0)
        vm.onIntent(TablesDrillIntent.Submit)
        val missed = vm.state.value
        val board = requireNotNull(missed.coachingBoard)
        assertEquals(35, board.placed)
        assertEquals(56, board.addRow().addRow().addRow().placed)
        assertEquals(missed, vm.state.value)
        coVerify(exactly = 0) { repository.recordAnswer(any(), 7, 8, any(), any()) }
        vm.answerCurrentCorrectly()
        advanceUntilIdle()
        assertEquals(null, vm.state.value.coachingBoard)
        assertEquals(missed.firstTryCount, vm.state.value.firstTryCount)
        coVerify(exactly = 1) { repository.recordAnswer("default", 7, 8, false, any()) }
    }

    @Test
    fun `table twenty starts a drill with every factor from one to twenty`() = runTest {
        val viewModel = createViewModel(table = "20")
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(TablesDrillPhase.DRILLING, state.phase)
        assertEquals(20, state.total)
        assertTrue(state.cards.all { it.fact.table == 20 })
        assertEquals((1..20).toList(), state.cards.map { it.fact.multiplicand }.sorted())
    }

    @Test
    fun `twenty times twenty resumes a partial answer and the neighbor hint then accepts four hundred`() = runTest {
        val drafts = PracticeDrafts()
        val first = createViewModel(table = "20", drafts = drafts)
        advanceUntilIdle()
        first.driveUntil { it.multiplicand == 20 }
        assertEquals("20 × 20", first.state.value.currentPrompt)
        repeat(2) {
            first.type(380)
            first.onIntent(TablesDrillIntent.Submit)
        }
        first.type(40)

        val resumed = createViewModel(table = "20", drafts = drafts)
        advanceUntilIdle()
        assertTrue(resumed.state.value.resumed)
        assertEquals("40", resumed.state.value.input)
        val hint = assertInstanceOf(TablesFeedback.Strategy::class.java, resumed.state.value.feedback)
        assertEquals(MathFact(20, 19), hint.neighbor)
        assertEquals(380, hint.neighborProduct)
        resumed.type(0)
        assertEquals("400", resumed.state.value.input)
        resumed.onIntent(TablesDrillIntent.Submit)
        advanceUntilIdle()
        assertTrue(resumed.state.value.isResolved)
        coVerify(exactly = 1) { repository.recordAnswer("default", 20, 20, false, any()) }
    }

    @Test
    fun `the keypad builds the answer and backspace removes a digit`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.type(56)
        assertEquals("56", viewModel.state.value.input)

        viewModel.onIntent(TablesDrillIntent.Backspace)
        assertEquals("5", viewModel.state.value.input)
    }

    @Test
    fun `a first-try answer earns full points and grows the combo`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.answerCurrentCorrectly()
        advanceUntilIdle()

        val state = viewModel.state.value
        val feedback = assertInstanceOf(TablesFeedback.Correct::class.java, state.feedback)
        assertEquals(PointValues.MATH_FACTS_FIRST_TRY, feedback.pointsEarned)
        assertEquals(1, state.firstTryCount)
        assertEquals(1, state.combo)
        assertFalse(state.comboPaused)
    }

    @Test
    fun `the first wrong answer only nudges, it never reveals`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.type(99)
        viewModel.onIntent(TablesDrillIntent.Submit)

        val state = viewModel.state.value
        assertEquals(TablesFeedback.Nudge, state.feedback)
        // The wrong number is cleared so the next try starts fresh.
        assertEquals("", state.input)
        assertEquals(1, state.wrongAttempts)
    }

    @Test
    fun `the second wrong answer offers the neighbouring fact as a strategy`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()
        val fact = viewModel.driveToFactWithNeighbor()

        repeat(2) {
            viewModel.type(99)
            viewModel.onIntent(TablesDrillIntent.Submit)
        }

        val strategy = assertInstanceOf(
            TablesFeedback.Strategy::class.java,
            viewModel.state.value.feedback,
        )
        assertEquals(fact.multiplicand - 1, strategy.neighbor.multiplicand)
        assertEquals(fact.table * (fact.multiplicand - 1), strategy.neighborProduct)
    }

    @Test
    fun `the third wrong answer reveals the product to copy`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()
        val fact = viewModel.state.value.currentCard!!.fact

        repeat(3) {
            viewModel.type(99)
            viewModel.onIntent(TablesDrillIntent.Submit)
        }

        val copy = assertInstanceOf(TablesFeedback.Copy::class.java, viewModel.state.value.feedback)
        assertEquals(fact.product, copy.answer)
    }

    @Test
    fun `copying the revealed answer still earns points and never punishes again`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        repeat(3) {
            viewModel.type(99)
            viewModel.onIntent(TablesDrillIntent.Submit)
        }
        // A wrong copy keeps the answer on screen rather than climbing further.
        viewModel.type(12)
        viewModel.onIntent(TablesDrillIntent.Submit)
        assertInstanceOf(TablesFeedback.Copy::class.java, viewModel.state.value.feedback)

        viewModel.answerCurrentCorrectly()
        advanceUntilIdle()

        val feedback = assertInstanceOf(
            TablesFeedback.Correct::class.java,
            viewModel.state.value.feedback,
        )
        assertEquals(PointValues.MATH_FACTS_COPY, feedback.pointsEarned)
    }

    @Test
    fun `a stumbled fact is requeued once so it comes back unaided`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()
        val stumbled = viewModel.state.value.currentCard!!

        viewModel.type(99)
        viewModel.onIntent(TablesDrillIntent.Submit)
        viewModel.answerCurrentCorrectly()
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(21, state.total)
        assertEquals(stumbled.fact, state.cards.last().fact)
        // A retry pauses the combo instead of resetting it.
        assertTrue(state.comboPaused)
        assertEquals(0, state.combo)
    }

    @Test
    fun `stumbling the requeued copy does not queue it a second time`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        // Stumble the very first fact, so it is requeued at the end.
        val stumbled = viewModel.state.value.currentCard!!.fact
        viewModel.type(99)
        viewModel.onIntent(TablesDrillIntent.Submit)
        viewModel.answerCurrentCorrectly()
        advanceUntilIdle()
        assertEquals(21, viewModel.state.value.total)

        // Walk the remaining originals cleanly to reach the requeued copy.
        repeat(viewModel.state.value.plannedTotal - 1) {
            viewModel.onIntent(TablesDrillIntent.Next)
            viewModel.answerCurrentCorrectly()
            advanceUntilIdle()
        }
        viewModel.onIntent(TablesDrillIntent.Next)
        assertEquals(stumbled, viewModel.state.value.currentCard!!.fact)

        // Stumbling it again must not grow the session a second time.
        viewModel.type(99)
        viewModel.onIntent(TablesDrillIntent.Submit)
        viewModel.answerCurrentCorrectly()
        advanceUntilIdle()

        assertEquals(21, viewModel.state.value.total)
    }

    @Test
    fun `a retry earns the middle tier, not the full first-try award`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.type(99)
        viewModel.onIntent(TablesDrillIntent.Submit)
        viewModel.answerCurrentCorrectly()
        advanceUntilIdle()

        val feedback = assertInstanceOf(
            TablesFeedback.Correct::class.java,
            viewModel.state.value.feedback,
        )
        assertEquals(PointValues.MATH_FACTS_RETRY, feedback.pointsEarned)
    }

    @Test
    fun `answering records the fact and reports growth`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()
        val fact = viewModel.state.value.currentCard!!.fact

        viewModel.answerCurrentCorrectly()
        advanceUntilIdle()

        coVerify {
            repository.recordAnswer(
                profileId = "default",
                table = fact.table,
                multiplicand = fact.multiplicand,
                correct = true,
                now = any(),
            )
        }
        assertEquals(1, viewModel.state.value.growths.size)
    }

    @Test
    fun `finishing the last card ends the session with the completion bonus`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        repeat(viewModel.state.value.plannedTotal) {
            viewModel.answerCurrentCorrectly()
            advanceUntilIdle()
            viewModel.onIntent(TablesDrillIntent.Next)
            advanceUntilIdle()
        }

        val state = viewModel.state.value
        assertEquals(TablesDrillPhase.RESULTS, state.phase)
        assertEquals(20, state.firstTryCount)
        assertEquals(
            20 * PointValues.MATH_FACTS_FIRST_TRY + PointValues.MATH_FACTS_SESSION_COMPLETE,
            state.sessionPoints,
        )
        coVerify {
            awardPointsUseCase(
                profileId = "default",
                basePoints = PointValues.MATH_FACTS_SESSION_COMPLETE,
                streak = 0,
                source = any(),
                reason = any(),
            )
        }
    }

    @Test
    fun `the bonus lap neither pays again nor reschedules the fact`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()
        val stumbled = viewModel.state.value.currentCard!!.fact

        // Stumble the first fact so it is requeued, then clear the rest.
        viewModel.type(99)
        viewModel.onIntent(TablesDrillIntent.Submit)
        viewModel.answerCurrentCorrectly()
        advanceUntilIdle()
        repeat(viewModel.state.value.plannedTotal - 1) {
            viewModel.onIntent(TablesDrillIntent.Next)
            viewModel.answerCurrentCorrectly()
            advanceUntilIdle()
        }
        val pointsBeforeBonusLap = viewModel.state.value.sessionPoints

        viewModel.onIntent(TablesDrillIntent.Next)
        assertTrue(viewModel.state.value.isBonusLap)
        viewModel.answerCurrentCorrectly()
        advanceUntilIdle()

        // Answering it again must not pay: otherwise stumbling would be worth
        // more than knowing it (RETRY + FIRST_TRY > FIRST_TRY).
        val feedback = assertInstanceOf(
            TablesFeedback.Correct::class.java,
            viewModel.state.value.feedback,
        )
        assertEquals(0, feedback.pointsEarned)
        assertEquals(pointsBeforeBonusLap, viewModel.state.value.sessionPoints)

        // And it must not re-record: that would undo the lapse it just earned.
        coVerify(exactly = 1) {
            repository.recordAnswer(any(), stumbled.table, stumbled.multiplicand, false, any())
        }
        coVerify(exactly = 0) {
            repository.recordAnswer(any(), stumbled.table, stumbled.multiplicand, true, any())
        }
    }

    @Test
    fun `twenty missed facts resume for one bonus lap and count as twenty attempts`() = runTest {
        val drafts = PracticeDrafts()
        val first = createViewModel(table = "20", drafts = drafts)
        advanceUntilIdle()
        val prompts = first.state.value.cards.map { it.fact.prompt }
        repeat(20) {
            first.type(0)
            first.onIntent(TablesDrillIntent.Submit)
            first.answerCurrentCorrectly()
            first.onIntent(TablesDrillIntent.Next)
        }
        advanceUntilIdle()
        val resumed = createViewModel(table = "20", drafts = drafts)
        advanceUntilIdle()
        val afterMisses = resumed.state.value
        assertTrue(afterMisses.resumed)
        assertTrue(afterMisses.isBonusLap)
        assertEquals(20, afterMisses.plannedTotal)
        assertEquals(40, afterMisses.total)
        for (prompt in prompts) {
            assertEquals(prompt, resumed.state.value.currentPrompt)
            resumed.answerCurrentCorrectly()
            resumed.onIntent(TablesDrillIntent.Next)
        }
        advanceUntilIdle()
        assertEquals(TablesDrillPhase.RESULTS, resumed.state.value.phase)
        coVerify(exactly = 20) { repository.recordAnswer("default", 20, any(), any(), any()) }
        coVerify(exactly = 1) {
            recordSession.practice("default", LearningMode.TABLES, "20", 0, 20, prompts, true)
        }
    }

    @Test
    fun `the progress denominator never grows when a fact is requeued`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()
        assertEquals(20, viewModel.state.value.plannedTotal)

        viewModel.type(99)
        viewModel.onIntent(TablesDrillIntent.Submit)
        viewModel.answerCurrentCorrectly()
        advanceUntilIdle()

        // The session grew, but what the child is counting towards did not.
        assertEquals(21, viewModel.state.value.total)
        assertEquals(20, viewModel.state.value.plannedTotal)
    }

    @Test
    fun `a complete mixed review counts once for the child who started it`() = runTest {
        val profile = mockk<ActiveProfileProvider>()
        coEvery { profile.currentProfileId() } returns "first"
        val viewModel = createViewModel(mode = "REVISION", table = null, style = "FACT_FAMILIES", profile = profile)
        advanceUntilIdle()
        coEvery { profile.currentProfileId() } returns "sibling"

        repeat(viewModel.state.value.total) {
            viewModel.answerCurrentCorrectly()
            advanceUntilIdle()
            coVerify(exactly = 0) { recordSession.practice(any(), any(), any(), any(), any(), any(), any()) }
            viewModel.onIntent(TablesDrillIntent.Next)
            advanceUntilIdle()
        }

        assertEquals(TablesDrillPhase.RESULTS, viewModel.state.value.phase)
        coVerify(exactly = 1) { recordSession.practice("first", LearningMode.TABLES, null, 10, 10, emptyList(), true) }
        coVerify(exactly = 0) { recordSession.practice("sibling", any(), any(), any(), any(), any(), any()) }
    }

    @Test
    fun `reopening preserves the exact card and its bonus lap without duplicate awards`() = runTest {
        val drafts = PracticeDrafts()
        val first = createViewModel(drafts = drafts)
        advanceUntilIdle()
        val prompt = first.state.value.currentPrompt
        first.type(99)
        first.onIntent(TablesDrillIntent.Submit)
        first.answerCurrentCorrectly()
        advanceUntilIdle()
        val copy = createViewModel(drafts = drafts)
        advanceUntilIdle()
        assertTrue(copy.state.value.resumed)
        assertTrue(copy.state.value.isResolved)
        assertEquals(first.state.value.cards, copy.state.value.cards)
        assertEquals(21, copy.state.value.total)
        copy.onIntent(TablesDrillIntent.Submit)
        advanceUntilIdle()
        coVerify(exactly = 1) { awardPointsUseCase(any(), any(), any(), any(), any()) }

        repeat(copy.state.value.plannedTotal) {
            copy.onIntent(TablesDrillIntent.Next)
            copy.answerCurrentCorrectly()
        }
        copy.onIntent(TablesDrillIntent.Next)
        advanceUntilIdle()
        coVerify(exactly = 1) {
            recordSession.practice("default", LearningMode.TABLES, "7", 19, 20, listOf(prompt), true)
        }
        assertEquals(null, drafts.latest("default", 0, "tables", null))
    }

    @Test
    fun `a division miss reaches the parent report as the displayed division`() = runTest {
        val vm = createViewModel(style = "DIVISION")
        advanceUntilIdle()
        val prompt = vm.state.value.currentPrompt
        assertTrue("÷" in prompt)
        vm.type(99)
        vm.onIntent(TablesDrillIntent.Submit)
        vm.answerCurrentCorrectly()
        vm.onIntent(TablesDrillIntent.Next)
        repeat(vm.state.value.plannedTotal) {
            vm.answerCurrentCorrectly()
            vm.onIntent(TablesDrillIntent.Next)
        }
        advanceUntilIdle()
        coVerify(exactly = 1) {
            recordSession.practice("default", LearningMode.TABLES, "7", 19, 20, listOf(prompt), false)
        }
    }

    @Test
    fun `division alone does not count as multiplication homework`() = runTest {
        val viewModel = createViewModel(style = "DIVISION")
        advanceUntilIdle()
        repeat(viewModel.state.value.total) {
            viewModel.answerCurrentCorrectly()
            viewModel.onIntent(TablesDrillIntent.Next)
            advanceUntilIdle()
        }
        assertEquals(TablesDrillPhase.RESULTS, viewModel.state.value.phase)
        coVerify(exactly = 1) {
            recordSession.practice("default", LearningMode.TABLES, "7", 20, 20, emptyList(), false)
        }
    }

    @Test
    fun `finishing twice does not award the session bonus twice`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        repeat(viewModel.state.value.plannedTotal) {
            viewModel.answerCurrentCorrectly()
            advanceUntilIdle()
            viewModel.onIntent(TablesDrillIntent.Next)
            advanceUntilIdle()
        }
        val settled = viewModel.state.value.sessionPoints

        // A fast double-tap on the last card must not re-run finish().
        repeat(3) {
            viewModel.onIntent(TablesDrillIntent.Next)
            advanceUntilIdle()
        }

        assertEquals(settled, viewModel.state.value.sessionPoints)
        coVerify(exactly = 1) { recordSession.practice("default", LearningMode.TABLES, "7", 20, 20, emptyList(), true) }
        coVerify(exactly = 1) {
            awardPointsUseCase(
                profileId = any(),
                basePoints = PointValues.MATH_FACTS_SESSION_COMPLETE,
                streak = any(),
                source = any(),
                reason = any(),
            )
        }
    }

    @Test
    fun `replay speaks the strategy again once the hint is showing`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()
        val fact = viewModel.driveToFactWithNeighbor()
        val neighbor = fact.hintNeighbor!!

        repeat(2) {
            viewModel.type(99)
            viewModel.onIntent(TablesDrillIntent.Submit)
        }
        val expected = "${neighbor.spokenPrompt}, ${neighbor.product}… alors ${fact.spokenPrompt} ?"
        verify(exactly = 1) { ttsManager.speak(expected, Locale.FRENCH, any()) }

        viewModel.onIntent(TablesDrillIntent.Replay)

        // Replay must re-speak the scaffold, not fall back to the bare question.
        verify(exactly = 2) { ttsManager.speak(expected, Locale.FRENCH, any()) }
    }

    @Test
    fun `a saved one through ten deck resumes with the times one hint still skipping to the reveal`() = runTest {
        val drafts = PracticeDrafts()
        val slot = PracticeKey("default", 0, drafts.today(), "tables", "TABLE", "7", "MULTIPLICATION")
        val original = TablesDrillState(
            cards = (1..10).map { TablesCard(MathFact(7, it), box = 0, isNew = false) },
            cardIsDivision = List(10) { false },
            plannedTotal = 10,
        )
        drafts.save(slot, true, original.snapshot())
        val viewModel = createViewModel(drafts = drafts)
        advanceUntilIdle()
        assertTrue(viewModel.state.value.resumed)
        assertEquals(original.cards, viewModel.state.value.cards)
        val fact = viewModel.state.value.currentCard!!.fact

        repeat(2) {
            viewModel.type(99)
            viewModel.onIntent(TablesDrillIntent.Submit)
        }

        val copy = assertInstanceOf(TablesFeedback.Copy::class.java, viewModel.state.value.feedback)
        assertEquals(fact.product, copy.answer)
    }

    @Test
    fun `the keypad refuses a fourth digit`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.type(1234)

        assertEquals("123", viewModel.state.value.input)
    }

    @Test
    fun `playing again resets the session`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.answerCurrentCorrectly()
        advanceUntilIdle()

        viewModel.onIntent(TablesDrillIntent.PlayAgain)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(TablesDrillPhase.DRILLING, state.phase)
        assertEquals(0, state.index)
        assertEquals(0, state.sessionPoints)
        assertEquals(0, state.resolvedCount)
        assertEquals(20, state.plannedTotal)
        assertEquals(TablesFeedback.Idle, state.feedback)
    }

    @Test
    fun `an unknown table shows a friendly screen instead of crashing`() = runTest {
        val viewModel = createViewModel(table = "42")
        advanceUntilIdle()

        assertEquals(TablesDrillPhase.ERROR, viewModel.state.value.phase)
    }

    @Test
    fun `a missing mode argument shows a friendly screen instead of crashing`() = runTest {
        val viewModel = createViewModel(mode = "NOT_A_MODE")
        advanceUntilIdle()

        assertEquals(TablesDrillPhase.ERROR, viewModel.state.value.phase)
    }

    @Test
    fun `an empty submission does nothing`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onIntent(TablesDrillIntent.Submit)

        assertEquals(TablesFeedback.Idle, viewModel.state.value.feedback)
        assertEquals(0, viewModel.state.value.wrongAttempts)
    }

    @Test
    fun `a resolved card ignores further typing until Next`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.answerCurrentCorrectly()
        advanceUntilIdle()
        val resolvedInput = viewModel.state.value.input

        viewModel.onIntent(TablesDrillIntent.Digit(9))
        viewModel.onIntent(TablesDrillIntent.Backspace)

        assertEquals(resolvedInput, viewModel.state.value.input)
    }

    @Test
    fun `division drill style prompts inverse division and grades against multiplicand`() = runTest {
        val viewModel = createViewModel(table = "20", style = "DIVISION")
        advanceUntilIdle()
        val fact = viewModel.driveUntil { it.multiplicand == 20 }
        val state = viewModel.state.value
        assertEquals("400 ÷ 20", state.currentPrompt)
        assertTrue(state.isCurrentDivision)
        assertEquals(fact.divisionPrompt, state.currentPrompt)

        // Attempt 1 -> Nudge, Attempt 2 -> DivisionStrategy ("Think: 20 × ? = 400")
        repeat(2) {
            viewModel.type(99)
            viewModel.onIntent(TablesDrillIntent.Submit)
        }
        val strategy = assertInstanceOf(
            TablesFeedback.DivisionStrategy::class.java,
            viewModel.state.value.feedback,
        )
        assertEquals(fact.table, strategy.table)
        assertEquals(fact.product, strategy.product)

        assertEquals(listOf(fact.divisionPrompt), viewModel.state.value.mistakes)

        // Entering the multiplicand resolves the division card cleanly.
        viewModel.type(fact.multiplicand)
        viewModel.onIntent(TablesDrillIntent.Submit)
        advanceUntilIdle()
        assertInstanceOf(TablesFeedback.Correct::class.java, viewModel.state.value.feedback)
    }

    @Test
    fun `fact families style mixes multiplication and division cards`() = runTest {
        val viewModel = createViewModel(style = "FACT_FAMILIES")
        advanceUntilIdle()

        val flags = viewModel.state.value.cardIsDivision
        assertEquals(20, flags.size)
        assertTrue(flags.any { it })
        assertTrue(flags.any { !it })
    }

    private companion object {
        val NOW = Instant.fromEpochMilliseconds(1_750_000_000_000)
    }
}
