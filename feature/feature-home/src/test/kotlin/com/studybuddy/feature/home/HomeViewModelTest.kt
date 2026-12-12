package com.studybuddy.feature.home

import androidx.lifecycle.viewModelScope
import app.cash.turbine.test
import com.studybuddy.core.domain.model.AvatarConfig
import com.studybuddy.core.domain.model.LearningMode
import com.studybuddy.core.domain.model.PlanTask
import com.studybuddy.core.domain.model.PointEvent
import com.studybuddy.core.domain.model.PointSource
import com.studybuddy.core.domain.model.Profile
import com.studybuddy.core.domain.model.conjugation.AtelierReview
import com.studybuddy.core.domain.model.conjugation.ConjugationPerson
import com.studybuddy.core.domain.model.conjugation.ConjugationTense
import com.studybuddy.core.domain.model.mathfacts.MathFactReview
import com.studybuddy.core.domain.repository.AtelierReviewRepository
import com.studybuddy.core.domain.repository.AvatarRepository
import com.studybuddy.core.domain.repository.DicteeRepository
import com.studybuddy.core.domain.repository.MathFactsReviewRepository
import com.studybuddy.core.domain.repository.ParentPlanRepository
import com.studybuddy.core.domain.repository.PointsRepository
import com.studybuddy.core.domain.repository.ProfileRepository
import com.studybuddy.core.domain.repository.SettingsRepository
import com.studybuddy.core.domain.usecase.conjugation.GetAtelierGardenUseCase
import com.studybuddy.core.domain.usecase.dictee.GetDicteeWordGardenUseCase
import com.studybuddy.core.domain.usecase.mathfacts.GetTablesGardenUseCase
import com.studybuddy.core.domain.usecase.plan.AwardPlanBonusUseCase
import com.studybuddy.core.domain.usecase.plan.GetTodayPlanUseCase
import com.studybuddy.core.ui.R as CoreUiR
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlin.time.Duration.Companion.days
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val createdViewModels = mutableListOf<HomeViewModel>()

    private val roomDecorStore: RoomDecorStore = mockk(relaxUnitFun = true)
    private val profileRepository: ProfileRepository = mockk()
    private val avatarRepository: AvatarRepository = mockk()
    private val pointsRepository: PointsRepository = mockk()
    private val settingsRepository: SettingsRepository = mockk()
    private val atelierReviewRepository: AtelierReviewRepository = mockk()
    private val mathFactsReviewRepository: MathFactsReviewRepository = mockk()
    private val dicteeRepository: DicteeRepository = mockk(relaxed = true)
    private val planRepository: ParentPlanRepository = mockk(relaxed = true)

    private val testProfile = Profile(
        id = "test-id",
        name = "Test Kid",
        avatarConfig = AvatarConfig.default(),
        locale = "en",
        totalPoints = 100,
        createdAt = Instant.fromEpochMilliseconds(0),
        updatedAt = Instant.fromEpochMilliseconds(0),
    )

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        coEvery { roomDecorStore.read(any()) } returns RoomDecor.starter
    }

    @AfterEach
    fun tearDown() {
        createdViewModels.forEach { it.viewModelScope.cancel() }
        createdViewModels.clear()
        Dispatchers.resetMain()
    }

    /**
     * Runs a test block and cancels every created [HomeViewModel.viewModelScope] before
     * [runTest] tears down its scheduler, so `dayTicker`'s infinite midnight-rollover
     * delay loop does not spin virtual time until OOM.
     */
    private fun runHomeTest(block: suspend TestScope.() -> Unit) = runTest {
        try {
            block()
        } finally {
            createdViewModels.forEach { it.viewModelScope.cancel() }
            createdViewModels.clear()
        }
    }

    private fun setupDefaultMocks(
        profile: Profile = testProfile,
        totalPoints: Long = 100L,
        pointEvents: List<PointEvent> = emptyList(),
        sessionsToday: Int = 0,
        locale: String = "en",
        dailyGoal: Int = 5,
        atelierReviews: List<AtelierReview> = emptyList(),
        mathFactReviews: List<MathFactReview> = emptyList(),
        planTasks: List<PlanTask> = emptyList(),
        sessionCounts: Map<LearningMode, Int> = emptyMap(),
        planBonus: Int = 40,
    ) {
        every { profileRepository.getActiveProfile() } returns flowOf(profile)
        every { avatarRepository.getAvatarConfig(profile.id) } returns flowOf(profile.avatarConfig)
        every { pointsRepository.getTotalPoints(profile.id) } returns flowOf(totalPoints)
        every { pointsRepository.getPointsForProfile(profile.id) } returns flowOf(pointEvents)
        every { pointsRepository.getPointsToday(profile.id) } returns flowOf(sessionsToday)
        every { pointsRepository.getSessionsToday(profile.id) } returns flowOf(sessionsToday)
        every { settingsRepository.getAppLocale() } returns flowOf(locale)
        every { settingsRepository.getDailyGoal() } returns flowOf(dailyGoal)
        every { settingsRepository.getPlanCompletionBonus() } returns flowOf(planBonus)
        every { settingsRepository.getStreakFreezeCount() } returns flowOf(1)
        every { settingsRepository.getLastFreezeUsedDate() } returns flowOf(null)
        every { settingsRepository.getWeeklyChestClaimedWeek() } returns flowOf(null)
        every { settingsRepository.getParentGoalsJson() } returns flowOf("[]")
        every { settingsRepository.getActiveProfileId() } returns flowOf(profile.id)
        every { settingsRepository.getGrammarProgressJson(any()) } returns flowOf("[]")
        every { profileRepository.getAllProfiles() } returns flowOf(listOf(profile))
        every { planRepository.getPlanForDay(profile.id, any()) } returns flowOf(planTasks)
        every { planRepository.getSessionCounts(profile.id, any(), any()) } returns flowOf(sessionCounts)
        every { atelierReviewRepository.getReviews(profile.id) } returns flowOf(atelierReviews)
        every { mathFactsReviewRepository.getReviews(profile.id) } returns flowOf(mathFactReviews)
        every { dicteeRepository.getListsForProfile(profile.id) } returns flowOf(emptyList())
    }

    private fun createViewModel(planClock: Clock = Clock.System) = HomeViewModel(
        roomDecorStore = roomDecorStore,
        profileRepository = profileRepository,
        avatarRepository = avatarRepository,
        pointsRepository = pointsRepository,
        settingsRepository = settingsRepository,
        getAtelierGarden = GetAtelierGardenUseCase(atelierReviewRepository),
        getTablesGarden = GetTablesGardenUseCase(mathFactsReviewRepository),
        getWordGarden = GetDicteeWordGardenUseCase(dicteeRepository),
        getTodayPlan = GetTodayPlanUseCase(planRepository, pointsRepository, planClock),
        awardPlanBonus = AwardPlanBonusUseCase(pointsRepository),
        manageProfiles = com.studybuddy.core.domain.usecase.profile.ManageProfilesUseCase(
            profileRepository = profileRepository,
            avatarRepository = avatarRepository,
            rewardsRepository = mockk(relaxed = true),
            settingsRepository = settingsRepository,
        ),
    ).also { createdViewModels.add(it) }

    @Test
    fun `initial state is loading`() {
        setupDefaultMocks()
        val viewModel = createViewModel()
        assertTrue(viewModel.state.value.isLoading)
    }

    @Test
    fun `resuming after sleeping overnight reloads the plan without waiting for the old timer`() = runHomeTest {
        var time = Clock.System.now() - 1.days
        val clock = object : Clock {
            override fun now() = time
        }
        setupDefaultMocks(
            sessionsToday = 2,
            sessionCounts = mapOf(LearningMode.DICTEE to 1, LearningMode.TABLES to 1),
        )
        val viewModel = createViewModel(clock)
        runCurrent()
        val before = requireNotNull(viewModel.state.value.todayPlan?.homework)
        assertEquals(1, before.tables.done)
        assertEquals(2, viewModel.state.value.sessionsToday)

        time = Clock.System.now()
        every { pointsRepository.getSessionsToday(testProfile.id) } returns flowOf(1)
        every { planRepository.getSessionCounts(testProfile.id, any(), any()) } returns flowOf(emptyMap())
        viewModel.refreshPlanDay()
        assertEquals(null, viewModel.state.value.todayPlan)
        assertEquals(0, viewModel.state.value.sessionsToday)
        runCurrent()
        assertEquals(1, viewModel.state.value.sessionsToday)
        val after = requireNotNull(viewModel.state.value.todayPlan?.homework)
        assertTrue(after.day > before.day)
        assertEquals(0, after.tables.done)
        assertEquals(0, after.dictee.done)
    }

    @Test
    fun `siblings never see the last child's completed homework while their own plan loads`() = runHomeTest {
        val sibling = testProfile.copy(id = "sibling")
        val selected = MutableStateFlow(testProfile)
        setupDefaultMocks(profile = sibling)
        setupDefaultMocks(
            sessionsToday = 2,
            sessionCounts = mapOf(LearningMode.DICTEE to 1, LearningMode.TABLES to 1),
        )
        every { profileRepository.getActiveProfile() } returns selected
        every { planRepository.getSessionCounts(sibling.id, any(), any()) } returns emptyFlow()
        every { pointsRepository.getSessionsToday(sibling.id) } returns emptyFlow()

        val viewModel = createViewModel()
        runCurrent()
        assertEquals(1, viewModel.state.value.todayPlan?.homework?.dictee?.done)
        assertEquals(1, viewModel.state.value.todayPlan?.homework?.tables?.done)
        assertEquals(2, viewModel.state.value.sessionsToday)
        selected.value = sibling
        runCurrent()
        assertEquals(sibling.id, viewModel.state.value.profileId)
        assertEquals(0, viewModel.state.value.sessionsToday)
        assertEquals(null, viewModel.state.value.todayPlan)
    }

    @Test
    fun `loads profile data from repositories`() = runHomeTest {
        setupDefaultMocks(totalPoints = 250L)
        val viewModel = createViewModel()
        runCurrent()

        val state = viewModel.state.value
        assertEquals("Test Kid", state.profileName)
        assertEquals(250L, state.totalStars)
        assertFalse(state.isLoading)
    }

    @Test
    fun `earned decorations survive spending and placement never spends stars`() = runHomeTest {
        val now = Clock.System.now()
        setupDefaultMocks(
            totalPoints = 0,
            pointEvents = listOf(
                pointEvent(PointSource.MATH, 30, 5, now),
                pointEvent(PointSource.PURCHASE, -20, 3, now),
                pointEvent(PointSource.REDEMPTION, -10, 1, now),
            ),
        )
        val viewModel = createViewModel()
        runCurrent()
        assertEquals(30L, viewModel.state.value.lifetimeStars)
        viewModel.onIntent(HomeIntent.ToggleDecor(testProfile.id, RoomDecor.BEAR))
        runCurrent()
        assertEquals(RoomDecor.starter + RoomDecor.BEAR, viewModel.state.value.roomDecor)
        assertEquals(0L, viewModel.state.value.totalStars)
        verify { roomDecorStore.save(testProfile.id, RoomDecor.starter + RoomDecor.BEAR) }
    }

    @Test
    fun `locked and stale profile selections cannot change the room`() = runHomeTest {
        setupDefaultMocks(totalPoints = 0)
        coEvery { roomDecorStore.read(testProfile.id) } returns setOf(RoomDecor.RUG, RoomDecor.MOBILE)
        val viewModel = createViewModel()
        runCurrent()
        viewModel.onIntent(HomeIntent.ToggleDecor(testProfile.id, RoomDecor.BEAR))
        viewModel.onIntent(HomeIntent.ToggleDecor("another-child", RoomDecor.LAMP))
        runCurrent()
        assertEquals(setOf(RoomDecor.RUG), viewModel.state.value.roomDecor)
        verify(exactly = 0) { roomDecorStore.save(any(), any()) }
    }

    @Test
    fun `switching profiles reloads only that child's earned stars and room`() = runHomeTest {
        val sibling = testProfile.copy(id = "sibling")
        setupDefaultMocks(pointEvents = listOf(pointEvent(PointSource.MATH, 30, 1, Clock.System.now())))
        setupDefaultMocks(profile = sibling, totalPoints = 0)
        val active = MutableStateFlow(testProfile)
        every { profileRepository.getActiveProfile() } returns active
        coEvery { roomDecorStore.read(testProfile.id) } returns setOf(RoomDecor.BEAR)
        coEvery { roomDecorStore.read(sibling.id) } returns emptySet()
        val viewModel = createViewModel()
        runCurrent()
        assertEquals(setOf(RoomDecor.BEAR), viewModel.state.value.roomDecor)
        active.value = sibling
        runCurrent()
        assertEquals(sibling.id, viewModel.state.value.profileId)
        assertEquals(0L, viewModel.state.value.lifetimeStars)
        assertTrue(viewModel.state.value.roomDecor.isEmpty())
        active.value = testProfile
        runCurrent()
        assertEquals(setOf(RoomDecor.BEAR), viewModel.state.value.roomDecor)
        assertEquals(30L, viewModel.state.value.lifetimeStars)
    }

    @Test
    fun `a restored child with a reused default ID replaces the old Web Storage origin`() = runHomeTest {
        setupDefaultMocks()
        val active = MutableStateFlow(testProfile)
        every { profileRepository.getActiveProfile() } returns active
        val viewModel = createViewModel()
        runCurrent()
        val before = viewModel.state.value.clubhouseOrigin()
        active.value = testProfile.copy(createdAt = Instant.fromEpochMilliseconds(12345L))
        runCurrent()
        assertEquals(12345L, viewModel.state.value.profileCreatedAt)
        assertFalse(before == viewModel.state.value.clubhouseOrigin())
    }

    @Test
    fun `only the active room can change native sound`() = runHomeTest {
        setupDefaultMocks()
        coEvery { settingsRepository.setSoundIfActive(any(), any()) } returns Unit
        val viewModel = createViewModel()
        runCurrent()
        viewModel.onIntent(HomeIntent.SetSound("other", true))
        viewModel.onIntent(HomeIntent.SetSound(testProfile.id, false))
        runCurrent()
        coVerify(exactly = 0) { settingsRepository.setSoundIfActive("other", any()) }
        coVerify(exactly = 1) { settingsRepository.setSoundIfActive(testProfile.id, false) }
    }

    @Test
    fun `a delayed sibling load hides the previous room and ignores old taps`() = runHomeTest {
        val sibling = testProfile.copy(id = "sibling")
        setupDefaultMocks()
        setupDefaultMocks(profile = sibling)
        val active = MutableStateFlow(testProfile)
        every { profileRepository.getActiveProfile() } returns active
        val pending = CompletableDeferred<Set<RoomDecor>>()
        coEvery { roomDecorStore.read(sibling.id) } coAnswers { pending.await() }
        val viewModel = createViewModel()
        runCurrent()
        viewModel.onIntent(HomeIntent.OpenProfileSwitcher)
        runCurrent()
        active.value = sibling
        runCurrent()
        assertTrue(viewModel.state.value.isLoading)
        assertFalse(viewModel.state.value.showProfileSwitcher)
        viewModel.onIntent(HomeIntent.ToggleDecor(testProfile.id, RoomDecor.RUG))
        runCurrent()
        verify(exactly = 0) { roomDecorStore.save(any(), any()) }
        pending.complete(setOf(RoomDecor.LAMP))
        runCurrent()
        assertFalse(viewModel.state.value.isLoading)
        assertEquals(setOf(RoomDecor.LAMP), viewModel.state.value.roomDecor)
    }

    @Test
    fun `profile data updates preserve room edits and the profile switcher`() = runHomeTest {
        setupDefaultMocks()
        val balance = MutableStateFlow(0L)
        every { pointsRepository.getTotalPoints(testProfile.id) } returns balance
        val viewModel = createViewModel()
        runCurrent()
        balance.value = 75L
        viewModel.onIntent(HomeIntent.ToggleDecor(testProfile.id, RoomDecor.LAMP))
        viewModel.onIntent(HomeIntent.OpenProfileSwitcher)
        runCurrent()
        assertEquals(75L, viewModel.state.value.totalStars)
        assertTrue(viewModel.state.value.showProfileSwitcher)
        assertEquals(setOf(RoomDecor.RUG), viewModel.state.value.roomDecor)
    }

    @Test
    fun `empty room survives reload and old placement IDs are ignored`() {
        assertEquals(RoomDecor.starter, RoomDecor.fromIds(null))
        assertEquals(emptySet<RoomDecor>(), RoomDecor.fromIds(emptySet()))
        assertEquals(setOf(RoomDecor.LAMP), RoomDecor.fromIds(setOf("lamp", "old")))
    }

    @Test
    fun `loads settings from repository`() = runHomeTest {
        setupDefaultMocks(locale = "fr", dailyGoal = 10)
        val viewModel = createViewModel()
        runCurrent()

        val state = viewModel.state.value
        assertEquals("fr", state.locale)
        assertEquals(10, state.dailyGoal)
    }

    @Test
    fun `daily progress is calculated correctly`() = runHomeTest {
        setupDefaultMocks(sessionsToday = 3, dailyGoal = 5)
        val viewModel = createViewModel()
        runCurrent()

        val state = viewModel.state.value
        assertEquals(3, state.sessionsToday)
        assertEquals(0.6f, state.dailyProgress, 0.01f)
        assertFalse(state.isDailyGoalReached)
    }

    @Test
    fun `daily goal reached when sessions meet target`() = runHomeTest {
        setupDefaultMocks(sessionsToday = 5, dailyGoal = 5)
        val viewModel = createViewModel()
        runCurrent()

        assertTrue(viewModel.state.value.isDailyGoalReached)
    }

    @Test
    fun `navigate intent emits correct effect`() = runHomeTest {
        setupDefaultMocks()
        val viewModel = createViewModel()
        runCurrent()

        viewModel.effects.test {
            viewModel.onIntent(HomeIntent.NavigateToDictee)
            assertEquals(HomeEffect.OpenDictee, awaitItem())
        }
    }

    @Test
    fun `navigate to math emits OpenMath effect`() = runHomeTest {
        setupDefaultMocks()
        val viewModel = createViewModel()
        runCurrent()

        viewModel.effects.test {
            viewModel.onIntent(HomeIntent.NavigateToMath)
            assertEquals(HomeEffect.OpenMath, awaitItem())
        }
    }

    @Test
    fun `assigned lab shortcuts keep the selected lab through navigation`() = runHomeTest {
        setupDefaultMocks()
        val viewModel = createViewModel()
        runCurrent()

        viewModel.effects.test {
            MathLab.entries.forEach { lab ->
                viewModel.onIntent(HomeIntent.NavigateToLab(lab))
                assertEquals(HomeEffect.OpenLab(lab), awaitItem())
            }
        }
    }

    @Test
    fun `navigate to poems emits OpenPoems effect`() = runHomeTest {
        setupDefaultMocks()
        val viewModel = createViewModel()
        runCurrent()

        viewModel.effects.test {
            viewModel.onIntent(HomeIntent.NavigateToPoems)
            assertEquals(HomeEffect.OpenPoems, awaitItem())
        }
    }

    @Test
    fun `navigate to avatar emits OpenAvatar effect`() = runHomeTest {
        setupDefaultMocks()
        val viewModel = createViewModel()
        runCurrent()

        viewModel.effects.test {
            viewModel.onIntent(HomeIntent.NavigateToAvatar)
            assertEquals(HomeEffect.OpenAvatar, awaitItem())
        }
    }

    @Test
    fun `navigate to atelier emits OpenAtelier effect`() = runHomeTest {
        setupDefaultMocks()
        val viewModel = createViewModel()
        runCurrent()

        viewModel.effects.test {
            viewModel.onIntent(HomeIntent.NavigateToAtelier)
            assertEquals(HomeEffect.OpenAtelier, awaitItem())
        }
    }

    @Test
    fun `buildGreetingResId returns a valid greeting resource ID`() = runHomeTest {
        setupDefaultMocks()
        val viewModel = createViewModel()

        val greetingResId = viewModel.buildGreetingResId()
        assertTrue(
            greetingResId in listOf(
                CoreUiR.string.greeting_morning,
                CoreUiR.string.greeting_afternoon,
                CoreUiR.string.greeting_evening,
            ),
            "Greeting resource ID should be one of the expected values, got: $greetingResId",
        )
    }

    @Test
    fun `calculateDayStreak returns 0 for empty events`() = runHomeTest {
        setupDefaultMocks()
        val viewModel = createViewModel()

        val streak = viewModel.calculateDayStreak(
            emptyList(),
            kotlinx.datetime.TimeZone.currentSystemDefault(),
        )
        assertEquals(0, streak)
    }

    @Test
    fun `recent activities limited to 5 items`() = runHomeTest {
        val now = Clock.System.now()
        val events = PointSource.entries.flatMapIndexed { index, source ->
            (1..3).map { i ->
                pointEvent(source, points = 10, minutesAgo = index * 10 + i, now = now)
            }
        }
        setupDefaultMocks(pointEvents = events)
        val viewModel = createViewModel()
        runCurrent()

        assertTrue(viewModel.state.value.recentActivities.size <= 5)
    }

    @Test
    fun `one drill session cannot fill the list`() = runHomeTest {
        // Several drills award per card, so ten conjugation events are one session.
        // Without de-duplication they would hide every other mode.
        val now = Clock.System.now()
        val events = (1..10).map { i ->
            pointEvent(PointSource.CONJUGATION, points = 10, minutesAgo = i, now = now)
        } + pointEvent(PointSource.DICTEE, points = 80, minutesAgo = 30, now = now)

        setupDefaultMocks(pointEvents = events)
        val viewModel = createViewModel()
        runCurrent()

        val sources = viewModel.state.value.recentActivities.map { it.source }
        assertEquals(listOf(PointSource.CONJUGATION, PointSource.DICTEE), sources)
    }

    @Test
    fun `every points source is named, never left as a bare Activity`() = runHomeTest {
        val now = Clock.System.now()
        val events = PointSource.entries.mapIndexed { index, source ->
            pointEvent(source, points = 10, minutesAgo = index + 1, now = now)
        }
        setupDefaultMocks(pointEvents = events)
        val viewModel = createViewModel()
        runCurrent()

        val named = viewModel.state.value.recentActivities
        assertTrue(named.isNotEmpty())
        assertTrue(
            named.none { it.modeResId == CoreUiR.string.mode_activity },
            "a visible source fell through to the generic Activity label",
        )
    }

    private fun pointEvent(
        source: PointSource,
        points: Int,
        minutesAgo: Int,
        now: kotlinx.datetime.Instant,
    ) = PointEvent(
        id = "event_${source.name}_$minutesAgo",
        profileId = "test-id",
        source = source,
        points = points,
        reason = "test",
        timestamp = now - kotlin.time.Duration.parse("${minutesAgo}m"),
    )

    @Test
    fun `sessionsToday uses session count not points sum`() = runHomeTest {
        // Regression: sessionsToday must reflect the number of sessions (getSessionsToday),
        // not the total points earned today (getPointsToday).
        // After 1 session worth 300 points, sessionsToday should be 1, not 300.
        val profile = testProfile
        every { profileRepository.getActiveProfile() } returns flowOf(profile)
        every { avatarRepository.getAvatarConfig(profile.id) } returns flowOf(profile.avatarConfig)
        every { pointsRepository.getTotalPoints(profile.id) } returns flowOf(300L)
        every { pointsRepository.getPointsForProfile(profile.id) } returns flowOf(
            listOf(
                PointEvent(
                    id = "event_1",
                    profileId = profile.id,
                    source = PointSource.MATH,
                    points = 300,
                    reason = "Math session: 5/5 correct",
                    timestamp = Clock.System.now(),
                ),
            ),
        )
        // getSessionsToday returns 1 (one session), getPointsToday returns 300 (total points)
        every { pointsRepository.getSessionsToday(profile.id) } returns flowOf(1)
        every { pointsRepository.getPointsToday(profile.id) } returns flowOf(300)
        every { settingsRepository.getAppLocale() } returns flowOf("en")
        every { settingsRepository.getDailyGoal() } returns flowOf(5)
        every { settingsRepository.getPlanCompletionBonus() } returns flowOf(40)
        every { settingsRepository.getStreakFreezeCount() } returns flowOf(1)
        every { settingsRepository.getLastFreezeUsedDate() } returns flowOf(null)
        every { settingsRepository.getWeeklyChestClaimedWeek() } returns flowOf(null)
        every { settingsRepository.getParentGoalsJson() } returns flowOf("[]")
        every { settingsRepository.getActiveProfileId() } returns flowOf(profile.id)
        every { settingsRepository.getGrammarProgressJson(any()) } returns flowOf("[]")
        every { profileRepository.getAllProfiles() } returns flowOf(listOf(profile))
        every { planRepository.getPlanForDay(profile.id, any()) } returns flowOf(emptyList())
        every { planRepository.getSessionCounts(profile.id, any(), any()) } returns flowOf(emptyMap())
        every { atelierReviewRepository.getReviews(profile.id) } returns flowOf(emptyList())
        every { mathFactsReviewRepository.getReviews(profile.id) } returns flowOf(emptyList())
        every { dicteeRepository.getListsForProfile(profile.id) } returns flowOf(emptyList())

        val viewModel = createViewModel()
        runCurrent()

        val state = viewModel.state.value
        // sessionsToday should be 1 (session count), NOT 300 (points sum)
        assertEquals(1, state.sessionsToday)
        // Verify the ViewModel calls getSessionsToday, not getPointsToday
        verify { pointsRepository.getSessionsToday(profile.id) }
    }

    @Test
    fun `counts distinct atelier verbs to water for the home nudge`() = runHomeTest {
        setupDefaultMocks(
            atelierReviews = listOf(
                atelierReview("etre", ConjugationPerson.JE),
                atelierReview("etre", ConjugationPerson.TU),
                atelierReview("avoir", ConjugationPerson.JE),
            ),
        )
        val viewModel = createViewModel()
        runCurrent()

        assertEquals(2, viewModel.state.value.atelierDueVerbs)
    }

    @Test
    fun `no due atelier cards means no nudge`() = runHomeTest {
        setupDefaultMocks()
        val viewModel = createViewModel()
        runCurrent()

        assertEquals(0, viewModel.state.value.atelierDueVerbs)
    }

    @Test
    fun `counts distinct due tables for the speed math nudge`() = runHomeTest {
        setupDefaultMocks(
            mathFactReviews = listOf(
                mathFactReview(2, 3),
                mathFactReview(2, 4),
                mathFactReview(7, 8),
            ),
        )
        val viewModel = createViewModel()
        runCurrent()

        assertEquals(2, viewModel.state.value.tablesDue)
    }

    @Test
    fun `no due tables means the plain speed math subtitle`() = runHomeTest {
        setupDefaultMocks()
        val viewModel = createViewModel()
        runCurrent()

        assertEquals(0, viewModel.state.value.tablesDue)
    }

    @Test
    fun `a garden emission must not revert settings written elsewhere`() = runHomeTest {
        // The garden is collected separately: folding it into observeProfile
        // replayed a cached state snapshot and clobbered the daily goal.
        val goal = MutableStateFlow(5)
        val facts = MutableStateFlow<List<MathFactReview>>(emptyList())
        setupDefaultMocks()
        every { settingsRepository.getDailyGoal() } returns goal
        every { mathFactsReviewRepository.getReviews(testProfile.id) } returns facts

        val viewModel = createViewModel()
        runCurrent()

        goal.value = 9
        runCurrent()
        // A drill finishing re-emits the garden — the goal must survive it.
        facts.value = listOf(mathFactReview(2, 3))
        runCurrent()

        assertEquals(9, viewModel.state.value.dailyGoal)
        assertEquals(1, viewModel.state.value.tablesDue)
    }

    @Test
    fun `home finishes loading even if the tables garden never emits`() = runHomeTest {
        setupDefaultMocks()
        every { mathFactsReviewRepository.getReviews(testProfile.id) } returns emptyFlow()

        val viewModel = createViewModel()
        runCurrent()

        assertFalse(viewModel.state.value.isLoading)
        assertEquals(0, viewModel.state.value.tablesDue)
    }

    @Test
    fun `exposes the first unredeemed parent savings goal on home`() = runHomeTest {
        setupDefaultMocks()
        val goalsJson = com.studybuddy.core.domain.model.ParentGoalCodec.encode(
            listOf(
                com.studybuddy.core.domain.model.ParentGoal("g1", "Done", 50, "🎁", isRedeemed = true),
                com.studybuddy.core.domain.model.ParentGoal("g2", "Movie Night", 300, "🎬", isRedeemed = false),
            ),
        )
        every { settingsRepository.getParentGoalsJson() } returns flowOf(goalsJson)

        val viewModel = createViewModel()
        runCurrent()

        assertEquals("Movie Night", viewModel.state.value.activeParentGoal?.title)
        assertEquals(300, viewModel.state.value.activeParentGoal?.targetStars)
    }

    private fun mathFactReview(
        table: Int,
        multiplicand: Int,
    ) = MathFactReview(
        id = "$table-$multiplicand",
        profileId = testProfile.id,
        table = table,
        multiplicand = multiplicand,
        box = 1,
        // Long overdue, so the card counts as due whatever "now" is.
        dueAt = Instant.fromEpochMilliseconds(0),
        lapses = 0,
        updatedAt = Instant.fromEpochMilliseconds(0),
    )

    private fun atelierReview(
        verbId: String,
        person: ConjugationPerson,
    ) = AtelierReview(
        id = "$verbId-$person",
        profileId = testProfile.id,
        verbId = verbId,
        tense = ConjugationTense.PRESENT,
        person = person,
        box = 1,
        // Long overdue, so the card counts as due whatever "now" is.
        dueAt = Instant.fromEpochMilliseconds(0),
        lapses = 0,
        updatedAt = Instant.fromEpochMilliseconds(0),
    )

    @Test
    fun `profile switcher opens and delegates switch to settings repository`() = runHomeTest {
        setupDefaultMocks()
        io.mockk.coEvery { settingsRepository.setActiveProfileId(any()) } returns Unit
        val viewModel = createViewModel()
        runCurrent()

        assertEquals(1, viewModel.state.value.profiles.size)
        viewModel.onIntent(HomeIntent.OpenProfileSwitcher)
        runCurrent()
        assertTrue(viewModel.state.value.showProfileSwitcher)

        viewModel.onIntent(HomeIntent.SwitchProfile("sibling-2"))
        runCurrent()
        assertFalse(viewModel.state.value.showProfileSwitcher)
        io.mockk.coVerify { settingsRepository.setActiveProfileId("sibling-2") }
    }
}
