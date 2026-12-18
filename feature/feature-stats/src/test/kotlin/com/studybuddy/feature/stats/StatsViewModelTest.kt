package com.studybuddy.feature.stats

import androidx.lifecycle.viewModelScope
import com.studybuddy.core.domain.model.DicteeList
import com.studybuddy.core.domain.model.Difficulty
import com.studybuddy.core.domain.model.LearningMode
import com.studybuddy.core.domain.model.MathSession
import com.studybuddy.core.domain.model.Operator
import com.studybuddy.core.domain.model.PlanTask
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
import com.studybuddy.core.domain.repository.ActiveProfileProvider
import com.studybuddy.core.domain.repository.AtelierReviewRepository
import com.studybuddy.core.domain.repository.ConjugationRepository
import com.studybuddy.core.domain.repository.DicteeRepository
import com.studybuddy.core.domain.repository.MathFactsReviewRepository
import com.studybuddy.core.domain.repository.MathRepository
import com.studybuddy.core.domain.repository.ParentPlanRepository
import com.studybuddy.core.domain.repository.PointsRepository
import com.studybuddy.core.domain.usecase.conjugation.GetAtelierMilestonesUseCase
import com.studybuddy.core.domain.usecase.conjugation.GetConjugationMilestonesUseCase
import com.studybuddy.core.domain.usecase.conjugation.GetConjugationPathUseCase
import com.studybuddy.core.domain.usecase.mathfacts.GetTablesMilestonesUseCase
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.Clock
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus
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
    private val viewModels = mutableListOf<StatsViewModel>()

    private val pointsRepository: PointsRepository = mockk()
    private val mathRepository: MathRepository = mockk()
    private val dicteeRepository: DicteeRepository = mockk()
    private val conjugationRepository: ConjugationRepository = mockk()
    private val atelierReviewRepository: AtelierReviewRepository = mockk()
    private val mathFactsReviewRepository: MathFactsReviewRepository = mockk()
    private val parentPlanRepository: ParentPlanRepository = mockk()

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterEach
    fun tearDown() {
        viewModels.forEach { it.viewModelScope.cancel() }
        Dispatchers.resetMain()
    }

    // Stop the next midnight tick before runTest drains its virtual clock.
    private fun runStatsTest(block: suspend TestScope.() -> Unit) = runTest {
        try {
            block()
        } finally {
            viewModels.forEach { it.viewModelScope.cancel() }
        }
    }

    private fun setupDefaultMocks(
        totalPoints: Long = 0L,
        pointEvents: List<PointEvent> = emptyList(),
        mathSessions: List<MathSession> = emptyList(),
        dicteeLists: List<DicteeList> = emptyList(),
        atelierReviews: List<AtelierReview> = emptyList(),
        mathFactReviews: List<MathFactReview> = emptyList(),
        profileId: String = "default",
    ) {
        every { pointsRepository.getTotalPoints(profileId) } returns flowOf(totalPoints)
        every { pointsRepository.getPointsForProfile(profileId) } returns flowOf(pointEvents)
        every { mathRepository.getSessionsForProfile(profileId) } returns flowOf(mathSessions)
        every { dicteeRepository.getListsForProfile(profileId) } returns flowOf(dicteeLists)
        every { dicteeRepository.getWordsForLists(any()) } returns flowOf(emptyList())
        every { conjugationRepository.getProgressForProfile(profileId) } returns flowOf(emptyList())
        every { atelierReviewRepository.getReviews(profileId) } returns flowOf(atelierReviews)
        every { mathFactsReviewRepository.getReviews(profileId) } returns flowOf(mathFactReviews)
        every { parentPlanRepository.getPlanForDay(profileId, any()) } returns flowOf(emptyList())
        every {
            parentPlanRepository.getSessionCounts(profileId, Instant.DISTANT_PAST, any())
        } returns flowOf(emptyMap())
    }

    private fun createViewModel(
        activeProfile: ActiveProfileProvider = ActiveProfileProvider.Default,
        clock: Clock = Clock.System,
    ) = StatsViewModel(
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
        activeProfile = activeProfile,
        clock = clock,
    ).also { viewModels.add(it) }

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
    fun `observes total stars from repository`() = runStatsTest {
        setupDefaultMocks(totalPoints = 250L)
        val viewModel = createViewModel()
        runCurrent()

        assertEquals(250L, viewModel.state.value.totalStars)
        assertFalse(viewModel.state.value.isLoading)
    }

    @Test
    fun `card awards and bonus payments leave the session count unchanged until a round ends`() = runStatsTest {
        val events = List(12) { createPointEvent() } + createPointEvent(source = PointSource.PLAN_BONUS)
        setupDefaultMocks(totalPoints = 130L, pointEvents = events)
        val counts = MutableStateFlow(emptyMap<LearningMode, Int>())
        every { parentPlanRepository.getSessionCounts("default", Instant.DISTANT_PAST, any()) } returns counts
        val viewModel = createViewModel()
        runCurrent()
        assertEquals(0, viewModel.state.value.totalSessions)
        assertEquals(130L, viewModel.state.value.totalStars)
        assertEquals(130, viewModel.state.value.weeklyData.single { it.isToday }.points)

        counts.value = mapOf(LearningMode.TABLES to 1)
        runCurrent()
        assertEquals(1, viewModel.state.value.totalSessions)
        assertEquals(130L, viewModel.state.value.totalStars)
    }

    @Test
    fun `weekly data has 7 days`() = runStatsTest {
        setupDefaultMocks()
        val viewModel = createViewModel()
        runCurrent()

        assertEquals(7, viewModel.state.value.weeklyData.size)
    }

    @Test
    fun `weekly data marks today correctly`() = runStatsTest {
        setupDefaultMocks()
        val viewModel = createViewModel()
        runCurrent()

        val todayEntries = viewModel.state.value.weeklyData.filter { it.isToday }
        assertEquals(1, todayEntries.size)
    }

    @Test
    fun `dictee accuracy is null with no lists`() = runStatsTest {
        setupDefaultMocks(dicteeLists = emptyList())
        val viewModel = createViewModel()
        runCurrent()

        assertNull(viewModel.state.value.dicteeAccuracy)
    }

    @Test
    fun `dictee accuracy calculated correctly`() = runStatsTest {
        val lists = listOf(
            createDicteeList(wordCount = 10, masteredCount = 8),
            createDicteeList(wordCount = 10, masteredCount = 6),
        )
        setupDefaultMocks(dicteeLists = lists)
        val viewModel = createViewModel()
        runCurrent()

        // (8 + 6) / (10 + 10) = 14/20 = 0.7
        assertEquals(0.7f, viewModel.state.value.dicteeAccuracy)
    }

    @Test
    fun `math avg speed is null with no sessions`() = runStatsTest {
        setupDefaultMocks(mathSessions = emptyList())
        val viewModel = createViewModel()
        runCurrent()

        assertNull(viewModel.state.value.mathAvgSpeed)
    }

    @Test
    fun `math avg speed calculated from recent sessions`() = runStatsTest {
        val sessions = listOf(
            createMathSession(avgResponseMs = 2000L),
            createMathSession(avgResponseMs = 4000L),
        )
        setupDefaultMocks(mathSessions = sessions)
        val viewModel = createViewModel()
        runCurrent()

        // (2000 + 4000) / 2 = 3000
        assertEquals(3000L, viewModel.state.value.mathAvgSpeed)
    }

    @Test
    fun `math speed trend is null with insufficient sessions`() = runStatsTest {
        val sessions = listOf(
            createMathSession(avgResponseMs = 3000L),
        )
        setupDefaultMocks(mathSessions = sessions)
        val viewModel = createViewModel()
        runCurrent()

        assertNull(viewModel.state.value.mathSpeedTrend)
    }

    @Test
    fun `dictee accuracy trend is null with fewer than 2 lists`() = runStatsTest {
        val lists = listOf(
            createDicteeList(wordCount = 10, masteredCount = 8),
        )
        setupDefaultMocks(dicteeLists = lists)
        val viewModel = createViewModel()
        runCurrent()

        assertNull(viewModel.state.value.dicteeAccuracyTrend)
    }

    @Test
    fun `calculateDayStreak returns 0 for empty events`() {
        assertEquals(0, calculateDayStreak(emptyList(), LocalDate(2026, 12, 12)))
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
    fun `conjugation progress feeds verbs mastered, games done and milestones`() = runStatsTest {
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
        runCurrent()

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
    fun `sessions without awards count across all learning modes`() = runStatsTest {
        setupDefaultMocks()
        val counts = LearningMode.entries.associateWith { 2 }
        every { parentPlanRepository.getSessionCounts("default", Instant.DISTANT_PAST, any()) } returns flowOf(counts)
        val viewModel = createViewModel()
        runCurrent()

        assertEquals(2 * LearningMode.entries.size, viewModel.state.value.totalSessions)
        assertEquals(0L, viewModel.state.value.totalStars)
    }

    @Test
    fun `atelier stats surface mastered verbs, due cards and milestones`() = runStatsTest {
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
        runCurrent()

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
    fun `tables stats surface mastered tables, due facts and milestones`() = runStatsTest {
        val masteredTableOfTwenty = MathFactsRoster.factsOf(20).map { fact ->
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
        setupDefaultMocks(mathFactReviews = masteredTableOfTwenty + dueFact)

        val viewModel = createViewModel()
        runCurrent()

        val state = viewModel.state.value
        assertEquals(1, state.tablesMastered)
        assertEquals(19, state.tablesTotal)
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
    fun `a tables emission does not clobber the atelier numbers`() = runStatsTest {
        val atelierFlow = MutableStateFlow(listOf(atelierDueCard()))
        val factsFlow = MutableStateFlow(emptyList<MathFactReview>())
        setupDefaultMocks(totalPoints = 250L)
        every { atelierReviewRepository.getReviews("default") } returns atelierFlow
        every { mathFactsReviewRepository.getReviews("default") } returns factsFlow

        val viewModel = createViewModel()
        runCurrent()
        assertEquals(1, viewModel.state.value.atelierCardsDue)

        // A drill finishing re-emits only the tables flow.
        factsFlow.value = listOf(tablesDueFact())
        runCurrent()

        // Both gardens must be present: neither replays a stale snapshot.
        val state = viewModel.state.value
        assertEquals(1, state.atelierCardsDue)
        assertEquals(1, state.tablesFactsDue)
        assertEquals(250L, state.totalStars)
        assertFalse(state.isLoading)
    }

    @Test
    fun `stale rows outside the roster are not counted as due`() = runStatsTest {
        setupDefaultMocks(
            mathFactReviews = listOf(
                tablesDueFact(table = 21),
                tablesDueFact(table = 20).copy(multiplicand = 21),
            ),
        )

        val viewModel = createViewModel()
        runCurrent()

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
    fun `recommendations are read only and identify tables independently of speed math`() = runStatsTest {
        setupDefaultMocks(
            mathFactReviews = listOf(tablesDueFact(table = 7).copy(lapses = 2)),
            atelierReviews = listOf(atelierDueCard().copy(lapses = 1)),
        )
        val speed = PlanTask("speed", "default", 1, LearningMode.SPEED_MATH, 1, Clock.System.now())
        val tasks = MutableStateFlow(listOf(speed))
        every { parentPlanRepository.getPlanForDay("default", any()) } returns tasks
        val viewModel = createViewModel()
        runCurrent()
        val modes = viewModel.state.value.weakSpots.map { it.targetMode }.toSet()
        assertEquals(setOf(LearningMode.TABLES, LearningMode.ATELIER), modes)
        assertFalse(LearningMode.TABLES in viewModel.state.value.plannedModesToday)

        tasks.value = listOf(speed.copy(mode = LearningMode.TABLES))
        runCurrent()
        assertTrue(LearningMode.TABLES in viewModel.state.value.plannedModesToday)
        coVerify(exactly = 0) { parentPlanRepository.upsertTask(any()) }
        coVerify(exactly = 0) { parentPlanRepository.deleteTask(any()) }
    }

    @Test
    fun `midnight advances the plan and weekly chart while retaining lifetime sessions`() = runStatsTest {
        val today = LocalDate(2026, 12, 12)
        val zone = TimeZone.currentSystemDefault()
        val start = today.atStartOfDayIn(zone)
        val tomorrow = today.plus(DatePeriod(days = 1)).atStartOfDayIn(zone)
        val clock = object : Clock {
            override fun now() = start + testScheduler.currentTime.milliseconds
        }
        setupDefaultMocks(pointEvents = listOf(createPointEvent(timestamp = start)))
        val day = today.dayOfWeek.isoDayNumber
        val task = PlanTask("tables", "default", day, LearningMode.TABLES, 1, start)
        every { parentPlanRepository.getPlanForDay("default", day) } returns flowOf(listOf(task))
        every { parentPlanRepository.getSessionCounts("default", Instant.DISTANT_PAST, any()) } returns
            flowOf(mapOf(LearningMode.TABLES to 3))
        val viewModel = createViewModel(clock = clock)
        runCurrent()
        assertEquals(10, viewModel.state.value.weeklyData.single { it.isToday }.points)
        assertEquals(setOf(LearningMode.TABLES), viewModel.state.value.plannedModesToday)

        advanceTimeBy((tomorrow - start).inWholeMilliseconds)
        runCurrent()
        assertEquals(0, viewModel.state.value.weeklyData.single { it.isToday }.points)
        assertTrue(viewModel.state.value.plannedModesToday.isEmpty())
        assertEquals(3, viewModel.state.value.totalSessions)
        assertEquals(1, viewModel.state.value.dayStreak)
    }

    @Test
    fun `resuming after deep sleep advances the chart without waiting for a suspended timer`() = runStatsTest {
        val zone = TimeZone.currentSystemDefault()
        val start = LocalDate(2026, 12, 12).atStartOfDayIn(zone)
        var time = start
        val clock = object : Clock {
            override fun now() = time
        }
        setupDefaultMocks(pointEvents = listOf(createPointEvent(timestamp = start)))
        val viewModel = createViewModel(clock = clock)
        runCurrent()
        assertEquals(10, viewModel.state.value.weeklyData.single { it.isToday }.points)

        time = LocalDate(2026, 12, 13).atStartOfDayIn(zone)
        viewModel.calendar.refresh()
        runCurrent()
        assertEquals(0, viewModel.state.value.weeklyData.single { it.isToday }.points)
    }

    @Test
    fun `switching profiles clears totals while waiting for the sibling's sessions`() = runStatsTest {
        val selected = MutableStateFlow("default")
        val active = object : ActiveProfileProvider {
            override fun observeActiveProfileId() = selected
        }
        setupDefaultMocks(totalPoints = 99)
        setupDefaultMocks(profileId = "sibling", totalPoints = 20)
        val first = MutableStateFlow(mapOf(LearningMode.TABLES to 4))
        val second = MutableSharedFlow<Map<LearningMode, Int>>(replay = 1)
        every { parentPlanRepository.getSessionCounts("default", any(), any()) } returns first
        every { parentPlanRepository.getSessionCounts("sibling", any(), any()) } returns second
        val viewModel = createViewModel(active)
        runCurrent()
        assertEquals(4, viewModel.state.value.totalSessions)

        selected.value = "sibling"
        runCurrent()
        assertTrue(viewModel.state.value.isLoading)
        assertEquals(0, viewModel.state.value.totalSessions)
        second.emit(mapOf(LearningMode.DICTEE to 1))
        first.value = mapOf(LearningMode.TABLES to 5)
        runCurrent()
        assertEquals(1, viewModel.state.value.totalSessions)
        assertEquals(20L, viewModel.state.value.totalStars)
    }
}
