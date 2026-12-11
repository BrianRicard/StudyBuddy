package com.studybuddy.feature.stats

import com.studybuddy.core.domain.model.DicteeList
import com.studybuddy.core.domain.model.Difficulty
import com.studybuddy.core.domain.model.MathSession
import com.studybuddy.core.domain.model.Operator
import com.studybuddy.core.domain.model.PointEvent
import com.studybuddy.core.domain.model.PointSource
import com.studybuddy.core.domain.model.conjugation.AtelierMilestone
import com.studybuddy.core.domain.model.conjugation.AtelierReview
import com.studybuddy.core.domain.model.conjugation.ConjugationMilestone
import com.studybuddy.core.domain.model.conjugation.ConjugationPerson
import com.studybuddy.core.domain.model.conjugation.ConjugationProgress
import com.studybuddy.core.domain.model.conjugation.ConjugationStages
import com.studybuddy.core.domain.model.conjugation.ConjugationStep
import com.studybuddy.core.domain.model.conjugation.ConjugationTense
import com.studybuddy.core.domain.model.mathfacts.MathFactReview
import com.studybuddy.core.domain.model.mathfacts.MathFactsMilestone
import com.studybuddy.core.domain.model.mathfacts.MathFactsRoster
import com.studybuddy.core.domain.model.srs.LeitnerSchedule
import com.studybuddy.core.domain.repository.AtelierReviewRepository
import com.studybuddy.core.domain.repository.ConjugationRepository
import com.studybuddy.core.domain.repository.DicteeRepository
import com.studybuddy.core.domain.repository.MathFactsReviewRepository
import com.studybuddy.core.domain.repository.MathRepository
import com.studybuddy.core.domain.repository.PointsRepository
import com.studybuddy.core.domain.usecase.conjugation.GetAtelierMilestonesUseCase
import com.studybuddy.core.domain.usecase.conjugation.GetConjugationMilestonesUseCase
import com.studybuddy.core.domain.usecase.conjugation.GetConjugationPathUseCase
import com.studybuddy.core.domain.usecase.mathfacts.GetTablesMilestonesUseCase
import io.mockk.every
import io.mockk.mockk
import kotlin.time.Duration.Companion.days
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.minus
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class StatsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val pointsRepository: PointsRepository = mockk()
    private val mathRepository: MathRepository = mockk()
    private val dicteeRepository: DicteeRepository = mockk()
    private val conjugationRepository: ConjugationRepository = mockk()
    private val atelierReviewRepository: AtelierReviewRepository = mockk()
    private val mathFactsReviewRepository: MathFactsReviewRepository = mockk()
    private val parentPlanRepository: com.studybuddy.core.domain.repository.ParentPlanRepository = mockk(relaxed = true)

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun setupDefaultMocks(
        totalPoints: Long = 0L,
        pointEvents: List<PointEvent> = emptyList(),
        mathSessions: List<MathSession> = emptyList(),
        dicteeLists: List<DicteeList> = emptyList(),
        atelierReviews: List<AtelierReview> = emptyList(),
        mathFactReviews: List<MathFactReview> = emptyList(),
    ) {
        every { pointsRepository.getTotalPoints("default") } returns flowOf(totalPoints)
        every { pointsRepository.getPointsForProfile("default") } returns flowOf(pointEvents)
        every { mathRepository.getSessionsForProfile("default") } returns flowOf(mathSessions)
        every { dicteeRepository.getListsForProfile("default") } returns flowOf(dicteeLists)
        every { dicteeRepository.getWordsForLists(any()) } returns flowOf(emptyList())
        every { conjugationRepository.getProgressForProfile("default") } returns flowOf(emptyList())
        every { atelierReviewRepository.getReviews("default") } returns flowOf(atelierReviews)
        every { mathFactsReviewRepository.getReviews("default") } returns flowOf(mathFactReviews)
        every { parentPlanRepository.getPlanForDay("default", any()) } returns flowOf(emptyList())
    }

    private fun createViewModel() = StatsViewModel(
        pointsRepository = pointsRepository,
        mathRepository = mathRepository,
        dicteeRepository = dicteeRepository,
        getConjugationPath = GetConjugationPathUseCase(conjugationRepository),
        getConjugationMilestones = GetConjugationMilestonesUseCase(),
        atelierReviewRepository = atelierReviewRepository,
        getAtelierMilestones = GetAtelierMilestonesUseCase(),
        mathFactsReviewRepository = mathFactsReviewRepository,
        getTablesMilestones = GetTablesMilestonesUseCase(),
        getDicteeWordGarden = com.studybuddy.core.domain.usecase.dictee.GetDicteeWordGardenUseCase(dicteeRepository),
        parentPlanRepository = parentPlanRepository,
    )

    private fun createPointEvent(
        source: PointSource = PointSource.MATH,
        points: Int = 10,
        timestamp: Instant = Clock.System.now(),
    ) = PointEvent(
        id = "event_${System.nanoTime()}",
        profileId = "default",
        source = source,
        points = points,
        reason = "test",
        timestamp = timestamp,
    )

    private fun createMathSession(
        avgResponseMs: Long = 3000L,
        completedAt: Instant = Clock.System.now(),
    ) = MathSession(
        id = "session_${System.nanoTime()}",
        profileId = "default",
        operators = setOf(Operator.PLUS),
        numberRange = 1..10,
        totalProblems = 10,
        correctCount = 8,
        bestStreak = 5,
        avgResponseMs = avgResponseMs,
        difficulty = Difficulty.EASY,
        completedAt = completedAt,
    )

    private fun createDicteeList(
        wordCount: Int = 10,
        masteredCount: Int = 5,
        updatedAt: Instant = Clock.System.now(),
    ) = DicteeList(
        id = "list_${System.nanoTime()}",
        profileId = "default",
        title = "Test List",
        language = "fr",
        wordCount = wordCount,
        masteredCount = masteredCount,
        createdAt = Instant.fromEpochMilliseconds(0),
        updatedAt = updatedAt,
    )

    @Test
    fun `initial state is loading`() {
        setupDefaultMocks()
        val viewModel = createViewModel()
        // Before advancing, the combine hasn't emitted yet
        assertTrue(viewModel.state.value.isLoading)
    }

    @Test
    fun `observes total stars from repository`() = runTest {
        setupDefaultMocks(totalPoints = 250L)
        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(250L, viewModel.state.value.totalStars)
        assertFalse(viewModel.state.value.isLoading)
    }

    @Test
    fun `counts total sessions from point events`() = runTest {
        val events = listOf(
            createPointEvent(source = PointSource.DICTEE),
            createPointEvent(source = PointSource.MATH),
            createPointEvent(source = PointSource.MATH),
            createPointEvent(source = PointSource.DAILY_LOGIN),
        )
        setupDefaultMocks(pointEvents = events)
        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(3, viewModel.state.value.totalSessions)
    }

    @Test
    fun `weekly data has 7 days`() = runTest {
        setupDefaultMocks()
        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(7, viewModel.state.value.weeklyData.size)
    }

    @Test
    fun `weekly data marks today correctly`() = runTest {
        setupDefaultMocks()
        val viewModel = createViewModel()
        advanceUntilIdle()

        val todayEntries = viewModel.state.value.weeklyData.filter { it.isToday }
        assertEquals(1, todayEntries.size)
    }

    @Test
    fun `dictee accuracy is null with no lists`() = runTest {
        setupDefaultMocks(dicteeLists = emptyList())
        val viewModel = createViewModel()
        advanceUntilIdle()

        assertNull(viewModel.state.value.dicteeAccuracy)
    }

    @Test
    fun `dictee accuracy calculated correctly`() = runTest {
        val lists = listOf(
            createDicteeList(wordCount = 10, masteredCount = 8),
            createDicteeList(wordCount = 10, masteredCount = 6),
        )
        setupDefaultMocks(dicteeLists = lists)
        val viewModel = createViewModel()
        advanceUntilIdle()

        // (8 + 6) / (10 + 10) = 14/20 = 0.7
        assertEquals(0.7f, viewModel.state.value.dicteeAccuracy)
    }

    @Test
    fun `math avg speed is null with no sessions`() = runTest {
        setupDefaultMocks(mathSessions = emptyList())
        val viewModel = createViewModel()
        advanceUntilIdle()

        assertNull(viewModel.state.value.mathAvgSpeed)
    }

    @Test
    fun `math avg speed calculated from recent sessions`() = runTest {
        val sessions = listOf(
            createMathSession(avgResponseMs = 2000L),
            createMathSession(avgResponseMs = 4000L),
        )
        setupDefaultMocks(mathSessions = sessions)
        val viewModel = createViewModel()
        advanceUntilIdle()

        // (2000 + 4000) / 2 = 3000
        assertEquals(3000L, viewModel.state.value.mathAvgSpeed)
    }

    @Test
    fun `math speed trend is null with insufficient sessions`() = runTest {
        val sessions = listOf(
            createMathSession(avgResponseMs = 3000L),
        )
        setupDefaultMocks(mathSessions = sessions)
        val viewModel = createViewModel()
        advanceUntilIdle()

        assertNull(viewModel.state.value.mathSpeedTrend)
    }

    @Test
    fun `dictee accuracy trend is null with fewer than 2 lists`() = runTest {
        val lists = listOf(
            createDicteeList(wordCount = 10, masteredCount = 8),
        )
        setupDefaultMocks(dicteeLists = lists)
        val viewModel = createViewModel()
        advanceUntilIdle()

        assertNull(viewModel.state.value.dicteeAccuracyTrend)
    }

    @Test
    fun `calculateDayStreak returns 0 for empty events`() {
        setupDefaultMocks()
        val viewModel = createViewModel()
        assertEquals(0, viewModel.calculateDayStreak(emptyList()))
    }

    @Test
    fun `buildWeeklyData sums points per day`() {
        setupDefaultMocks()
        val viewModel = createViewModel()

        val now = Clock.System.now()
        val events = listOf(
            createPointEvent(points = 10, timestamp = now),
            createPointEvent(points = 20, timestamp = now),
        )

        val weeklyData = viewModel.buildWeeklyData(events)
        val today = weeklyData.first { it.isToday }
        assertEquals(30, today.points)
    }

    @Test
    fun `conjugation progress feeds verbs mastered, games done and milestones`() = runTest {
        setupDefaultMocks()
        val allSteps = ConjugationStep.entries.map { step ->
            ConjugationProgress(
                id = "etre-$step",
                profileId = "default",
                stageId = "etre",
                step = step,
                bestCorrect = 6,
                bestTotal = 6,
                completedAt = Instant.fromEpochMilliseconds(1_000),
                updatedAt = Instant.fromEpochMilliseconds(1_000),
            )
        }
        every { conjugationRepository.getProgressForProfile("default") } returns
            flowOf(allSteps + allSteps.first().copy(id = "avoir-LEARN", stageId = "avoir"))

        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(1, state.verbsMastered)
        assertEquals(ConjugationStages.all.size, state.verbsTotal)
        assertEquals(6, state.conjugationGamesDone)
        val firstVerb = state.milestones.first { it.milestone == ConjugationMilestone.FIRST_VERB }
        assertTrue(firstVerb.isAchieved)
        val allVerbs = state.milestones.first { it.milestone == ConjugationMilestone.ALL_VERBS }
        assertFalse(allVerbs.isAchieved)
        assertEquals(1, allVerbs.current)
    }

    @Test
    fun `conjugation point events count as sessions`() = runTest {
        setupDefaultMocks(
            pointEvents = listOf(
                createPointEvent(source = PointSource.MATH),
                createPointEvent(source = PointSource.CONJUGATION),
                createPointEvent(source = PointSource.PURCHASE),
            ),
        )
        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(2, viewModel.state.value.totalSessions)
    }

    @Test
    fun `atelier stats surface mastered verbs, due cards and milestones`() = runTest {
        val masteredEtre = ConjugationTense.entries.flatMap { tense ->
            ConjugationPerson.entries.map { person ->
                AtelierReview(
                    id = "etre-$tense-$person",
                    profileId = "default",
                    verbId = "etre",
                    tense = tense,
                    person = person,
                    box = LeitnerSchedule.MAX_BOX,
                    dueAt = Clock.System.now().plus(5.days),
                    lapses = 0,
                    updatedAt = Clock.System.now(),
                    masteredAt = Clock.System.now(),
                )
            }
        }
        val dueCard = AtelierReview(
            id = "avoir-due",
            profileId = "default",
            verbId = "avoir",
            tense = ConjugationTense.PRESENT,
            person = ConjugationPerson.JE,
            box = 1,
            dueAt = Clock.System.now().minus(1.days),
            lapses = 0,
            updatedAt = Clock.System.now(),
        )
        setupDefaultMocks(atelierReviews = masteredEtre + dueCard)

        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(1, state.atelierVerbsMastered)
        assertEquals(1, state.atelierCardsDue)
        assertTrue(
            state.atelierMilestones.single {
                it.milestone == AtelierMilestone.FIRST_VERB_MASTERED
            }.isAchieved,
        )
    }

    @Test
    fun `tables stats surface mastered tables, due facts and milestones`() = runTest {
        val masteredTableOfSeven = MathFactsRoster.factsOf(7).map { fact ->
            MathFactReview(
                id = "fact-${fact.table}-${fact.multiplicand}",
                profileId = "default",
                table = fact.table,
                multiplicand = fact.multiplicand,
                box = LeitnerSchedule.MAX_BOX,
                dueAt = Clock.System.now().plus(5.days),
                lapses = 0,
                updatedAt = Clock.System.now(),
                masteredAt = Clock.System.now(),
            )
        }
        val dueFact = MathFactReview(
            id = "fact-3-4",
            profileId = "default",
            table = 3,
            multiplicand = 4,
            box = 1,
            dueAt = Clock.System.now().minus(1.days),
            lapses = 0,
            updatedAt = Clock.System.now(),
        )
        setupDefaultMocks(mathFactReviews = masteredTableOfSeven + dueFact)

        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(1, state.tablesMastered)
        assertEquals(MathFactsRoster.tables.size, state.tablesTotal)
        assertEquals(1, state.tablesFactsDue)
        assertTrue(
            state.tablesMilestones.single {
                it.milestone == MathFactsMilestone.FIRST_TABLE_MASTERED
            }.isAchieved,
        )
        assertFalse(
            state.tablesMilestones.single {
                it.milestone == MathFactsMilestone.FOUR_TABLES_MASTERED
            }.isAchieved,
        )
    }

    @Test
    fun `a tables emission does not clobber the atelier numbers`() = runTest {
        val atelierFlow = MutableStateFlow(listOf(atelierDueCard()))
        val factsFlow = MutableStateFlow(emptyList<MathFactReview>())
        setupDefaultMocks(totalPoints = 250L)
        every { atelierReviewRepository.getReviews("default") } returns atelierFlow
        every { mathFactsReviewRepository.getReviews("default") } returns factsFlow

        val viewModel = createViewModel()
        advanceUntilIdle()
        assertEquals(1, viewModel.state.value.atelierCardsDue)

        // A drill finishing re-emits only the tables flow.
        factsFlow.value = listOf(tablesDueFact())
        advanceUntilIdle()

        // Both gardens must be present: neither replays a stale snapshot.
        val state = viewModel.state.value
        assertEquals(1, state.atelierCardsDue)
        assertEquals(1, state.tablesFactsDue)
        assertEquals(250L, state.totalStars)
        assertFalse(state.isLoading)
    }

    @Test
    fun `stale rows outside the roster are not counted as due`() = runTest {
        // A table 13 row left by an older build must not inflate the stat.
        setupDefaultMocks(
            mathFactReviews = listOf(tablesDueFact(table = 13)),
        )

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(0, viewModel.state.value.tablesFactsDue)
    }

    private fun atelierDueCard() = AtelierReview(
        id = "avoir-due",
        profileId = "default",
        verbId = "avoir",
        tense = ConjugationTense.PRESENT,
        person = ConjugationPerson.JE,
        box = 1,
        dueAt = Clock.System.now().minus(1.days),
        lapses = 0,
        updatedAt = Clock.System.now(),
    )

    private fun tablesDueFact(table: Int = 3) = MathFactReview(
        id = "fact-$table-4",
        profileId = "default",
        table = table,
        multiplicand = 4,
        box = 1,
        dueAt = Clock.System.now().minus(1.days),
        lapses = 0,
        updatedAt = Clock.System.now(),
    )

    @Test
    fun `populates weak spots and schedules today plan task in one tap`() = runTest {
        setupDefaultMocks(
            mathFactReviews = listOf(tablesDueFact(table = 7).copy(lapses = 2)),
            atelierReviews = listOf(atelierDueCard().copy(lapses = 1)),
        )
        io.mockk.coEvery { parentPlanRepository.findTask(any()) } returns null

        val viewModel = createViewModel()
        advanceUntilIdle()

        val weakSpots = viewModel.state.value.weakSpots
        assertEquals(2, weakSpots.size)
        assertTrue(weakSpots.any { it.targetMode == com.studybuddy.core.domain.model.LearningMode.SPEED_MATH })
        assertTrue(weakSpots.any { it.targetMode == com.studybuddy.core.domain.model.LearningMode.VERB_QUEST })

        viewModel.addWeakSpotToTodayPlan(com.studybuddy.core.domain.model.LearningMode.SPEED_MATH)
        advanceUntilIdle()

        io.mockk.coVerify {
            parentPlanRepository.upsertTask(
                match {
                    it.profileId == "default" &&
                        it.mode == com.studybuddy.core.domain.model.LearningMode.SPEED_MATH &&
                        it.targetCount == 1
                },
            )
        }
    }
}
