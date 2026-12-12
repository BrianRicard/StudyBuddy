package com.studybuddy.feature.home

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studybuddy.core.common.constants.PointValues
import com.studybuddy.core.domain.model.AvatarConfig
import com.studybuddy.core.domain.model.ParentGoal
import com.studybuddy.core.domain.model.ParentGoalCodec
import com.studybuddy.core.domain.model.PointEvent
import com.studybuddy.core.domain.model.PointSource
import com.studybuddy.core.domain.model.StreakAndChestEngine
import com.studybuddy.core.domain.model.TodayPlan
import com.studybuddy.core.domain.model.WeeklyChestStatus
import com.studybuddy.core.domain.repository.AvatarRepository
import com.studybuddy.core.domain.repository.PointsRepository
import com.studybuddy.core.domain.repository.ProfileRepository
import com.studybuddy.core.domain.repository.SettingsRepository
import com.studybuddy.core.domain.usecase.conjugation.GetAtelierGardenUseCase
import com.studybuddy.core.domain.usecase.dictee.GetDicteeWordGardenUseCase
import com.studybuddy.core.domain.usecase.mathfacts.GetTablesGardenUseCase
import com.studybuddy.core.domain.usecase.plan.AwardPlanBonusUseCase
import com.studybuddy.core.domain.usecase.plan.GetTodayPlanUseCase
import com.studybuddy.core.domain.usecase.profile.ChildProfileSummary
import com.studybuddy.core.domain.usecase.profile.ManageProfilesUseCase
import com.studybuddy.core.ui.R as CoreUiR
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime

/**
 * Represents a time-ago value that can be resolved to a localized string in the UI.
 */
sealed interface TimeAgo {
    /** Less than 1 minute ago. */
    data object JustNow : TimeAgo

    /** [minutes] minutes ago. */
    data class Minutes(val minutes: Long) : TimeAgo

    /** [hours] hours ago. */
    data class Hours(val hours: Long) : TimeAgo

    /** Yesterday. */
    data object Yesterday : TimeAgo

    /** [days] days ago. */
    data class Days(val days: Long) : TimeAgo
}

/**
 * Represents a recent activity entry on the home screen.
 */
data class RecentActivity(
    @StringRes val modeResId: Int,
    val source: PointSource,
    val points: Int,
    val timeAgo: TimeAgo,
)

/**
 * UI state for the Home screen.
 */
data class HomeState(
    val profileId: String = "",
    val profileCreatedAt: Long = 0L,
    val profileName: String = "",
    val lifetimeStars: Long = 0L,
    val roomDecor: Set<RoomDecor> = RoomDecor.starter,
    val avatarConfig: AvatarConfig = AvatarConfig.default(),
    val profiles: List<ChildProfileSummary> = emptyList(),
    val showProfileSwitcher: Boolean = false,
    val totalStars: Long = 0L,
    val locale: String = "fr",
    @StringRes val greetingResId: Int = CoreUiR.string.greeting_morning,
    val dayStreak: Int = 0,
    val streakFreezeCount: Int = StreakAndChestEngine.STARTER_STREAK_FREEZES,
    val streakProtectedByFreeze: Boolean = false,
    val weeklyChest: WeeklyChestStatus? = null,
    val showChestCelebration: Boolean = false,
    val activeParentGoal: ParentGoal? = null,
    val sessionsToday: Int = 0,
    val dailyGoal: Int = 5,
    val recentActivities: List<RecentActivity> = emptyList(),
    val atelierDueVerbs: Int = 0,
    val tablesDue: Int = 0,
    val wordGardenDue: Int = 0,
    val wordGardenTracked: Int = 0,
    val grammarDue: Int = 0,
    val grammarMastered: Int = 0,
    val grammarTotal: Int = com.studybuddy.core.domain.model.grammar.FrenchGrammarEngine.allQuestions.size,
    /** Null until the plan has been read; distinct from "the parent set nothing today". */
    val todayPlan: TodayPlan? = null,
    val planBonusPoints: Int = PointValues.DEFAULT_PLAN_COMPLETION_BONUS,
    val isLoading: Boolean = true,
) {
    val dailyProgress: Float
        get() = if (dailyGoal > 0) {
            (sessionsToday.toFloat() / dailyGoal).coerceAtMost(1f)
        } else {
            0f
        }

    val isDailyGoalReached: Boolean
        get() = sessionsToday >= dailyGoal
}

/**
 * User actions dispatched to the Home ViewModel.
 */
sealed interface HomeIntent {
    data object NavigateToDictee : HomeIntent
    data object NavigateToWordGarden : HomeIntent
    data object NavigateToMath : HomeIntent
    data object NavigateToTables : HomeIntent
    data object NavigateToMathLabs : HomeIntent
    data class NavigateToLab(val lab: MathLab) : HomeIntent
    data object NavigateToMathChallenge : HomeIntent
    data object NavigateToPoems : HomeIntent
    data object NavigateToReading : HomeIntent
    data object NavigateToConjugation : HomeIntent
    data object NavigateToAtelier : HomeIntent
    data object NavigateToGrammar : HomeIntent
    data object NavigateToDailyMix : HomeIntent
    data object NavigateToTrophies : HomeIntent
    data object NavigateToAvatar : HomeIntent
    data object NavigateToStats : HomeIntent
    data object NavigateToRewards : HomeIntent
    data object NavigateToSettings : HomeIntent
    data object ClaimWeeklyChest : HomeIntent
    data object DismissChestCelebration : HomeIntent
    data object OpenProfileSwitcher : HomeIntent
    data object DismissProfileSwitcher : HomeIntent
    data class SetSound(val profileId: String, val enabled: Boolean) : HomeIntent
    data class ToggleDecor(val profileId: String, val item: RoomDecor) : HomeIntent
    data class SwitchProfile(val profileId: String) : HomeIntent
    data class CreateChildProfile(
        val name: String,
        val bodyId: String,
    ) : HomeIntent
}

/**
 * One-shot side effects emitted by the Home ViewModel.
 */
sealed interface HomeEffect {
    data object OpenDictee : HomeEffect
    data object OpenWordGarden : HomeEffect
    data object OpenMath : HomeEffect
    data object OpenTables : HomeEffect
    data object OpenMathLabs : HomeEffect
    data class OpenLab(val lab: MathLab) : HomeEffect
    data object OpenMathChallenge : HomeEffect
    data object OpenPoems : HomeEffect
    data object OpenReading : HomeEffect
    data object OpenConjugation : HomeEffect
    data object OpenAtelier : HomeEffect
    data object OpenGrammar : HomeEffect
    data object OpenDailyMix : HomeEffect
    data object OpenTrophies : HomeEffect
    data object OpenAvatar : HomeEffect
    data object OpenStats : HomeEffect
    data object OpenRewards : HomeEffect
    data object OpenSettings : HomeEffect
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val profileRepository: ProfileRepository,
    private val avatarRepository: AvatarRepository,
    private val pointsRepository: PointsRepository,
    private val settingsRepository: SettingsRepository,
    private val getAtelierGarden: GetAtelierGardenUseCase,
    private val getTablesGarden: GetTablesGardenUseCase,
    private val getWordGarden: GetDicteeWordGardenUseCase,
    private val getTodayPlan: GetTodayPlanUseCase,
    private val awardPlanBonus: AwardPlanBonusUseCase,
    private val manageProfiles: ManageProfilesUseCase,
    private val roomDecorStore: RoomDecorStore,
    private val homeWidgetUpdater: com.studybuddy.core.domain.repository.HomeWidgetUpdater =
        com.studybuddy.core.domain.repository.HomeWidgetUpdater.NoOp,
) : ViewModel() {

    private val _state = MutableStateFlow(HomeState())
    val state: StateFlow<HomeState> = _state.asStateFlow()

    private val _effects = MutableSharedFlow<HomeEffect>()
    val effects: SharedFlow<HomeEffect> = _effects.asSharedFlow()

    /** Guard so an auto-consumed freeze token is only written once per missed date. */
    private var lastAutoFrozenDate: String? = null
    private var todayPlanJob: Job? = null
    private val sessionRefresh = MutableStateFlow(0)

    init {
        observeProfile()
        observeAllProfiles()
        observeSettings()
        observeEngagement()
        observeTablesGarden()
        observeWordGarden()
        observeGrammarWorkshop()
        observeTodayPlan()
        observeWidgetUpdates()
    }

    fun onIntent(intent: HomeIntent) {
        viewModelScope.launch {
            when (intent) {
                HomeIntent.NavigateToDictee -> _effects.emit(HomeEffect.OpenDictee)
                HomeIntent.NavigateToWordGarden -> {
                    if (_state.value.wordGardenTracked > 0) {
                        _effects.emit(HomeEffect.OpenWordGarden)
                    } else {
                        _effects.emit(HomeEffect.OpenDictee)
                    }
                }
                HomeIntent.NavigateToMath -> _effects.emit(HomeEffect.OpenMath)
                HomeIntent.NavigateToTables -> _effects.emit(HomeEffect.OpenTables)
                HomeIntent.NavigateToMathLabs -> _effects.emit(HomeEffect.OpenMathLabs)
                is HomeIntent.NavigateToLab -> _effects.emit(HomeEffect.OpenLab(intent.lab))
                HomeIntent.NavigateToMathChallenge -> _effects.emit(HomeEffect.OpenMathChallenge)
                HomeIntent.NavigateToPoems -> _effects.emit(HomeEffect.OpenPoems)
                HomeIntent.NavigateToReading -> _effects.emit(HomeEffect.OpenReading)
                HomeIntent.NavigateToConjugation -> _effects.emit(HomeEffect.OpenConjugation)
                HomeIntent.NavigateToAtelier -> _effects.emit(HomeEffect.OpenAtelier)
                HomeIntent.NavigateToGrammar -> _effects.emit(HomeEffect.OpenGrammar)
                HomeIntent.NavigateToDailyMix -> _effects.emit(HomeEffect.OpenDailyMix)
                HomeIntent.NavigateToTrophies -> _effects.emit(HomeEffect.OpenTrophies)
                HomeIntent.NavigateToAvatar -> _effects.emit(HomeEffect.OpenAvatar)
                HomeIntent.NavigateToStats -> _effects.emit(HomeEffect.OpenStats)
                HomeIntent.NavigateToRewards -> _effects.emit(HomeEffect.OpenRewards)
                HomeIntent.NavigateToSettings -> _effects.emit(HomeEffect.OpenSettings)
                HomeIntent.ClaimWeeklyChest -> claimWeeklyChest()
                HomeIntent.DismissChestCelebration -> _state.update { it.copy(showChestCelebration = false) }
                HomeIntent.OpenProfileSwitcher -> _state.update { it.copy(showProfileSwitcher = true) }
                HomeIntent.DismissProfileSwitcher -> _state.update { it.copy(showProfileSwitcher = false) }
                is HomeIntent.SetSound -> {
                    if (_state.value.profileId == intent.profileId && !_state.value.isLoading) {
                        settingsRepository.setSoundIfActive(intent.profileId, intent.enabled)
                    }
                }
                is HomeIntent.ToggleDecor -> toggleDecor(intent)
                is HomeIntent.SwitchProfile -> {
                    manageProfiles.switchProfile(intent.profileId)
                    _state.update { it.copy(showProfileSwitcher = false) }
                }
                is HomeIntent.CreateChildProfile -> {
                    manageProfiles.createProfile(intent.name, intent.bodyId)
                    _state.update { it.copy(showProfileSwitcher = false) }
                }
            }
        }
    }

    private fun toggleDecor(intent: HomeIntent.ToggleDecor) {
        val current = _state.value
        if (intent.profileId != current.profileId || current.isLoading) return
        if (intent.item.earnedStars > current.lifetimeStars) return
        val selected = if (intent.item in current.roomDecor) {
            current.roomDecor - intent.item
        } else {
            current.roomDecor + intent.item
        }
        roomDecorStore.save(current.profileId, selected)
        _state.update { it.copy(roomDecor = selected) }
    }

    private fun observeWidgetUpdates() {
        viewModelScope.launch {
            _state.collect { s ->
                if (!s.isLoading) {
                    val dueTotal = s.tablesDue + s.atelierDueVerbs + s.wordGardenDue + s.grammarDue
                    homeWidgetUpdater.updateSnapshot(
                        profileName = s.profileName,
                        dayStreak = s.dayStreak,
                        totalStars = s.totalStars,
                        dueCardsCount = dueTotal,
                    )
                }
            }
        }
    }

    private fun observeAllProfiles() {
        viewModelScope.launch {
            manageProfiles.observeProfiles().collect { profiles ->
                _state.update { it.copy(profiles = profiles) }
            }
        }
    }

    private suspend fun claimWeeklyChest() {
        val chest = _state.value.weeklyChest ?: return
        if (!chest.isReadyToClaim) return
        val profile = profileRepository.getActiveProfile().firstOrNull() ?: return
        if (_state.value.isLoading || _state.value.profileId != profile.id) return
        settingsRepository.setWeeklyChestClaimedWeek(chest.weekKey)
        pointsRepository.addPointEvent(
            PointEvent(
                // A double tap on the native card or a repeated JS message
                // must resolve to the same ledger entry for this week.
                id = UUID.nameUUIDFromBytes("chest/${profile.id}/${chest.weekKey}".toByteArray()).toString(),
                profileId = profile.id,
                source = PointSource.GIFT,
                points = StreakAndChestEngine.WEEKLY_CHEST_REWARD_STARS,
                reason = "Weekly Treasure Chest (${chest.weekKey})",
                timestamp = Clock.System.now(),
            ),
        )
        _state.update {
            it.copy(
                weeklyChest = chest.copy(isClaimed = true),
                showChestCelebration = true,
            )
        }
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private fun observeProfile() {
        viewModelScope.launch {
            profileRepository.getActiveProfile()
                .filterNotNull()
                .distinctUntilChangedBy { Triple(it.id, it.createdAt, it.name) }
                .collectLatest { profile ->
                    // A backup from a different installation may reuse the default
                    // profile ID. It must never inherit the previous child's room.
                    val createdAt = profile.createdAt.toEpochMilliseconds()
                    if (_state.value.profileId != profile.id || _state.value.profileCreatedAt != createdAt) {
                        _state.update {
                            it.copy(
                                profileId = profile.id,
                                profileCreatedAt = createdAt,
                                todayPlan = null,
                                sessionsToday = 0,
                                isLoading = true,
                                showProfileSwitcher = false,
                                showChestCelebration = false,
                            )
                        }
                    }
                    val savedDecor = if (_state.value.isLoading) roomDecorStore.read(profile.id) else null
                    combine(
                        avatarRepository.getAvatarConfig(profile.id),
                        pointsRepository.getTotalPoints(profile.id),
                        pointsRepository.getPointsForProfile(profile.id),
                        sessionRefresh.flatMapLatest {
                            pointsRepository.getSessionsToday(profile.id).onStart { emit(0) }
                        },
                        getAtelierGarden(profile.id),
                    ) { avatar, balance, events, sessions, garden ->
                        ProfileSnapshot(
                            avatar = avatar ?: AvatarConfig.default(),
                            balance = balance,
                            // Spending stars can never take an earned decoration away.
                            earned = events.sumOf { it.points.coerceAtLeast(0).toLong() },
                            recent = buildRecentActivities(events),
                            sessions = sessions,
                            dueVerbs = garden.dueVerbCount,
                        )
                    }.collect { snapshot ->
                        // Merge at collection time so a placement, streak or settings change cannot
                        // be rolled back by replaying a previously captured copy of HomeState.
                        _state.update { current ->
                            val decor = if (current.isLoading) savedDecor.orEmpty() else current.roomDecor
                            current.copy(
                                profileName = profile.name,
                                lifetimeStars = snapshot.earned,
                                roomDecor = decor.filterTo(mutableSetOf()) { it.earnedStars <= snapshot.earned },
                                avatarConfig = snapshot.avatar,
                                totalStars = snapshot.balance,
                                sessionsToday = snapshot.sessions,
                                recentActivities = snapshot.recent,
                                atelierDueVerbs = snapshot.dueVerbs,
                                isLoading = false,
                            )
                        }
                    }
                }
        }
    }

    @Suppress("OPT_IN_USAGE")
    private fun observeEngagement() {
        viewModelScope.launch {
            profileRepository.getActiveProfile()
                .filterNotNull()
                .flatMapLatest { profile ->
                    combine(
                        pointsRepository.getPointsForProfile(profile.id),
                        settingsRepository.getStreakFreezeCount(),
                        settingsRepository.getLastFreezeUsedDate(),
                        settingsRepository.getWeeklyChestClaimedWeek(),
                        settingsRepository.getParentGoalsJson(),
                    ) { events, freezeCount, lastFreezeDate, claimedWeek, goalsJson ->
                        EngagementSnapshot(
                            profileId = profile.id,
                            events = events,
                            freezeCount = freezeCount,
                            lastFreezeDate = lastFreezeDate,
                            claimedWeek = claimedWeek,
                            goalsJson = goalsJson,
                        )
                    }
                }
                .collect { snap ->
                    val timeZone = TimeZone.currentSystemDefault()
                    val today = Clock.System.now().toLocalDateTime(timeZone).date
                    val eventDates = snap.events
                        .map { it.timestamp.toLocalDateTime(timeZone).date }
                        .toSet()

                    val streakOutcome = StreakAndChestEngine.calculateStreakWithFreeze(
                        eventDates = eventDates,
                        today = today,
                        freezeCount = snap.freezeCount,
                        lastFreezeUsedDate = snap.lastFreezeDate,
                    )
                    val consumeDate = streakOutcome.newlyConsumedFreezeDate
                    var effectiveFreezes = snap.freezeCount
                    val freezeGuardKey = consumeDate?.let { "${snap.profileId}:$it" }
                    if (consumeDate != null && lastAutoFrozenDate != freezeGuardKey) {
                        lastAutoFrozenDate = freezeGuardKey
                        effectiveFreezes = (snap.freezeCount - 1).coerceAtLeast(0)
                        settingsRepository.setLastFreezeUsedDate(consumeDate)
                        settingsRepository.setStreakFreezeCount(effectiveFreezes)
                    }

                    val chest = StreakAndChestEngine.calculateWeeklyChest(
                        eventDates = eventDates,
                        today = today,
                        claimedWeekKey = snap.claimedWeek,
                    )
                    val activeGoal = ParentGoalCodec.decode(snap.goalsJson)
                        .firstOrNull { !it.isRedeemed }

                    _state.update {
                        it.copy(
                            dayStreak = streakOutcome.streakDays,
                            streakFreezeCount = effectiveFreezes,
                            streakProtectedByFreeze = streakOutcome.protectedByFreeze,
                            weeklyChest = chest,
                            activeParentGoal = activeGoal,
                        )
                    }
                }
        }
    }

    /**
     * Collected separately from [observeProfile] on purpose: folding it into that
     * flow would replay a cached HomeState snapshot on every garden emission
     * (reverting settings written by [observeSettings]) and would hold the whole
     * screen on the loading spinner until the math-facts table emits.
     */
    @Suppress("OPT_IN_USAGE")
    private fun observeTablesGarden() {
        viewModelScope.launch {
            profileRepository.getActiveProfile()
                .filterNotNull()
                .flatMapLatest { profile -> getTablesGarden(profile.id) }
                .collect { garden -> _state.update { it.copy(tablesDue = garden.dueTableCount) } }
        }
    }

    @Suppress("OPT_IN_USAGE")
    private fun observeWordGarden() {
        viewModelScope.launch {
            profileRepository.getActiveProfile()
                .filterNotNull()
                .flatMapLatest { profile -> getWordGarden(profile.id) }
                .collect { summary ->
                    _state.update {
                        it.copy(
                            wordGardenDue = summary.dueCount,
                            wordGardenTracked = summary.trackedCount,
                        )
                    }
                }
        }
    }

    @Suppress("OPT_IN_USAGE")
    private fun observeGrammarWorkshop() {
        viewModelScope.launch {
            profileRepository.getActiveProfile()
                .filterNotNull()
                .flatMapLatest { profile -> settingsRepository.getGrammarProgressJson(profile.id) }
                .collect { rawJson ->
                    val map = com.studybuddy.core.domain.model.grammar.GrammarMasteryCodec.decode(rawJson)
                    val todayEpochDay = System.currentTimeMillis() / 86_400_000L
                    _state.update {
                        it.copy(
                            grammarDue = com.studybuddy.core.domain.model.grammar.FrenchGrammarEngine
                                .countDueCards(map, todayEpochDay),
                            grammarMastered = com.studybuddy.core.domain.model.grammar.FrenchGrammarEngine
                                .countMastered(map),
                        )
                    }
                }
        }
    }

    // Android pauses coroutine delays during deep sleep. Recheck the date when
    // the tablet wakes so yesterday's progress cannot unlock today's room.
    internal fun refreshPlanDay() {
        val day = state.value.todayPlan?.homework?.day ?: return
        if (day == Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date) return
        _state.update { it.copy(todayPlan = null, sessionsToday = 0) }
        sessionRefresh.update { it + 1 }
        observeTodayPlan()
    }

    /**
     * Collected separately for the same reason as [observeTablesGarden], and it also
     * pays the completion bonus.
     *
     * Paying is safe to do from inside the collector only because
     * [AwardPlanBonusUseCase] is idempotent per day: the award is itself a points
     * change, which re-emits this flow, which would otherwise pay again forever.
     */
    private fun observeTodayPlan() {
        todayPlanJob?.cancel()
        todayPlanJob = viewModelScope.launch {
            // Subscribe after the profile transition clears the previous child's progress.
            state.map { it.profileId to it.profileCreatedAt }
                .distinctUntilChanged()
                .collectLatest { (profileId, createdAt) ->
                    if (profileId.isEmpty()) return@collectLatest
                    combine(
                        getTodayPlan(profileId),
                        settingsRepository.getPlanCompletionBonus(),
                    ) { plan, bonus -> plan to bonus }.collect { (plan, bonus) ->
                        val current = state.value
                        if (current.profileId != profileId || current.profileCreatedAt != createdAt) return@collect
                        _state.update { it.copy(todayPlan = plan, planBonusPoints = bonus) }
                        awardPlanBonus(profileId = profileId, plan = plan, bonusPoints = bonus)
                    }
                }
        }
    }

    private fun observeSettings() {
        viewModelScope.launch {
            combine(
                settingsRepository.getAppLocale(),
                settingsRepository.getDailyGoal(),
            ) { locale, dailyGoal ->
                Pair(locale, dailyGoal)
            }.collect { (locale, dailyGoal) ->
                val greetingResId = buildGreetingResId()
                _state.update {
                    it.copy(
                        locale = locale,
                        dailyGoal = dailyGoal,
                        greetingResId = greetingResId,
                    )
                }
            }
        }
    }

    @StringRes
    internal fun buildGreetingResId(): Int {
        val hour = Clock.System.now()
            .toLocalDateTime(TimeZone.currentSystemDefault())
            .hour

        return when {
            hour < AFTERNOON_HOUR -> CoreUiR.string.greeting_morning
            hour < EVENING_HOUR -> CoreUiR.string.greeting_afternoon
            else -> CoreUiR.string.greeting_evening
        }
    }

    internal fun calculateDayStreak(
        events: List<PointEvent>,
        timeZone: TimeZone,
    ): Int {
        if (events.isEmpty()) return 0

        val today = Clock.System.now().toLocalDateTime(timeZone).date
        val daysWithEvents = events
            .map { it.timestamp.toLocalDateTime(timeZone).date }
            .toSet()
            .sortedDescending()

        if (daysWithEvents.isEmpty()) return 0

        var streak = 0
        var checkDate = today

        if (checkDate !in daysWithEvents) {
            val yesterday = today.minus(DatePeriod(days = 1))
            if (yesterday !in daysWithEvents) return 0
            checkDate = yesterday
        }

        while (checkDate in daysWithEvents) {
            streak++
            checkDate = checkDate.minus(DatePeriod(days = 1))
        }

        return streak
    }

    private fun buildRecentActivities(events: List<PointEvent>): List<RecentActivity> {
        val now = Clock.System.now()

        return events
            .filter {
                // Everything except the daily login, whose +10 every morning would
                // otherwise push real activity out of a five-row list.
                it.source != PointSource.DAILY_LOGIN
            }
            .sortedByDescending { it.timestamp }
            // One row per mode. Several drills award per *card*, so without this a
            // single Atelier session fills all five rows and hides everything else.
            .distinctBy { it.source }
            .take(MAX_RECENT_ACTIVITIES)
            .map { event ->
                RecentActivity(
                    modeResId = modeNameFor(event.source),
                    source = event.source,
                    points = event.points,
                    timeAgo = formatTimeAgo(now - event.timestamp),
                )
            }
    }

    /** Exhaustive on purpose: a new [PointSource] must be named, not silently labelled "Activity". */
    @StringRes
    private fun modeNameFor(source: PointSource): Int = when (source) {
        PointSource.DICTEE -> CoreUiR.string.mode_dictee
        PointSource.MATH -> CoreUiR.string.home_source_math
        PointSource.DAILY_MIX -> CoreUiR.string.daily_mix_title
        PointSource.GRAMMAR -> CoreUiR.string.grammar_workshop_title
        PointSource.READING -> CoreUiR.string.nav_reading
        PointSource.CONJUGATION -> CoreUiR.string.nav_conjugation
        PointSource.POEMS -> CoreUiR.string.mode_poems
        PointSource.CHALLENGE -> CoreUiR.string.mode_math_challenge
        PointSource.PURCHASE -> CoreUiR.string.rewards_title
        PointSource.GIFT -> CoreUiR.string.home_source_gift
        PointSource.REDEMPTION -> CoreUiR.string.home_source_redemption
        PointSource.PLAN_BONUS -> CoreUiR.string.home_source_plan_bonus
        PointSource.DAILY_LOGIN -> CoreUiR.string.mode_activity
    }

    private fun formatTimeAgo(duration: kotlin.time.Duration): TimeAgo {
        val minutes = duration.inWholeMinutes
        val hours = duration.inWholeHours
        val days = duration.inWholeDays

        return when {
            minutes < 1 -> TimeAgo.JustNow
            minutes < MINUTES_IN_HOUR -> TimeAgo.Minutes(minutes)
            hours < HOURS_IN_DAY -> TimeAgo.Hours(hours)
            days < 2 -> TimeAgo.Yesterday
            else -> TimeAgo.Days(days)
        }
    }

    companion object {
        private const val AFTERNOON_HOUR = 12
        private const val EVENING_HOUR = 18
        private const val MAX_RECENT_ACTIVITIES = 5
        private const val MINUTES_IN_HOUR = 60
        private const val HOURS_IN_DAY = 24
    }
}

private data class ProfileSnapshot(
    val avatar: AvatarConfig,
    val balance: Long,
    val earned: Long,
    val recent: List<RecentActivity>,
    val sessions: Int,
    val dueVerbs: Int,
)

private data class EngagementSnapshot(
    val profileId: String,
    val events: List<PointEvent>,
    val freezeCount: Int,
    val lastFreezeDate: String?,
    val claimedWeek: String?,
    val goalsJson: String,
)
