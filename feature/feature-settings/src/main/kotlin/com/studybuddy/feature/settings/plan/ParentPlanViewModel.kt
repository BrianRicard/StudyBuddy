package com.studybuddy.feature.settings.plan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studybuddy.core.common.constants.PointValues
import com.studybuddy.core.domain.model.DicteeList
import com.studybuddy.core.domain.model.LearningMode
import com.studybuddy.core.domain.model.PlanDayResult
import com.studybuddy.core.domain.model.PlanTask
import com.studybuddy.core.domain.model.PracticeSession
import com.studybuddy.core.domain.model.WeeklySubject
import com.studybuddy.core.domain.model.isHomeworkLanguage
import com.studybuddy.core.domain.model.isHomeworkList
import com.studybuddy.core.domain.model.matches
import com.studybuddy.core.domain.model.mathfacts.MathFactsRoster
import com.studybuddy.core.domain.model.weeklyPractice
import com.studybuddy.core.domain.repository.DicteeRepository
import com.studybuddy.core.domain.repository.ParentPlanRepository
import com.studybuddy.core.domain.repository.ProfileRepository
import com.studybuddy.core.domain.repository.SettingsRepository
import com.studybuddy.core.domain.usecase.plan.GetPlanHistoryUseCase
import com.studybuddy.core.domain.usecase.plan.dayTicker
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.math.roundToInt
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.Clock
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime

internal val homeworkModes = listOf(LearningMode.DICTEE, LearningMode.TABLES)

private fun LearningMode.defaultCount() = if (this in homeworkModes) 1 else 0

data class PracticeSummary(
    val sessions: Int,
    val credited: Int,
    val target: Int,
    val correct: Int,
    val attempted: Int,
    val review: List<String>,
) {
    val accuracy: Int? get() = if (attempted == 0) null else (100.0 * correct / attempted).roundToInt()
}

data class ParentPlanState(
    val profileId: String = "",
    val profileName: String = "",
    val selectedDay: Int = 1,
    val tasks: List<PlanTask> = emptyList(),
    val history: List<PlanDayResult> = emptyList(),
    val completionBonus: Int = PointValues.DEFAULT_PLAN_COMPLETION_BONUS,
    val wordLists: List<DicteeList> = emptyList(),
    val today: LocalDate? = null,
    val practice: List<PracticeSession> = emptyList(),
    val weekly: List<WeeklySubject> = emptyList(),
    val isLoading: Boolean = true,
) {
    fun taskFor(
        mode: LearningMode,
        day: Int = selectedDay,
    ): PlanTask? = tasks.firstOrNull { it.dayOfWeek == day && it.mode == mode }

    fun countFor(mode: LearningMode): Int = taskFor(mode)?.targetCount ?: mode.defaultCount()

    fun minimumFor(mode: LearningMode): Int =
        if (mode in homeworkModes && homeworkModes.any { it != mode && countFor(it) == 0 }) 1 else 0

    fun taskCountForDay(day: Int): Int = tasks.count { it.dayOfWeek == day }

    // Report all practice, including incomplete credit, separately from meeting today's assignment.
    fun report(mode: LearningMode): PracticeSummary {
        val day = today?.dayOfWeek?.isoDayNumber
        val task = day?.let { taskFor(mode, it) }
        val sessions = practice.filter { it.mode == mode }
        return PracticeSummary(
            sessions = sessions.size,
            credited = sessions.count { if (task == null) it.eligible else it.matches(task) },
            target = task?.targetCount ?: mode.defaultCount(),
            correct = sessions.sumOf { it.correct },
            attempted = sessions.sumOf { it.attempted },
            review = sessions.flatMap { it.review }.distinct(),
        )
    }
}

private data class PracticeWindow(
    val date: LocalDate,
    val today: List<PracticeSession>,
    val weekly: List<WeeklySubject>,
)

sealed interface ParentPlanIntent {
    data class SelectDay(val dayOfWeek: Int) : ParentPlanIntent
    data class ChangeCount(val mode: LearningMode, val delta: Int) : ParentPlanIntent
    data class Assign(val mode: LearningMode, val assignment: String?) : ParentPlanIntent
    data class SetCompletionBonus(val points: Int) : ParentPlanIntent
    data object CopyDayToAll : ParentPlanIntent
    data object ClearDay : ParentPlanIntent
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ParentPlanViewModel @Inject constructor(
    private val planRepository: ParentPlanRepository,
    private val settingsRepository: SettingsRepository,
    private val getPlanHistory: GetPlanHistoryUseCase,
    private val profileRepository: ProfileRepository,
    private val dicteeRepository: DicteeRepository,
    private val clock: Clock = Clock.System,
) : ViewModel() {
    private val writes = Mutex()
    private val refresh = MutableStateFlow(0)
    private val _state = MutableStateFlow(ParentPlanState())
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            profileRepository.getActiveProfile().map { it?.let { profile -> profile.id to profile.name } }
                .distinctUntilChanged().collectLatest { profile ->
                    val currentDate = localDate()
                    _state.value = ParentPlanState(selectedDay = currentDate.dayOfWeek.isoDayNumber)
                    if (profile == null) return@collectLatest
                    val (profileId, profileName) = profile
                    // Parents can set the very first list before a child has opened Dictée.
                    if (!settingsRepository.isDicteeSeeded(profileId).first()) {
                        dicteeRepository.seedDefaultLists(profileId)
                        settingsRepository.setDicteeSeeded(profileId, true)
                    }
                    val reports = refresh.flatMapLatest { dayTicker(clock) }.flatMapLatest { day ->
                        // Calendar days keep DST changes inside the correct seven-day window.
                        val start = day.date.minus(DatePeriod(days = 6)).atStartOfDayIn(TimeZone.currentSystemDefault())
                        combine(
                            planRepository.getPractice(profileId, start, day.start),
                            planRepository.getPractice(profileId, day.start, day.end),
                        ) { earlier, today -> PracticeWindow(day.date, today, weeklyPractice(earlier + today)) }
                    }
                    combine(
                        planRepository.getPlan(profileId),
                        settingsRepository.getPlanCompletionBonus(),
                        refresh.flatMapLatest { getPlanHistory(profileId) },
                        eligibleLists(profileId),
                        reports,
                    ) { tasks, bonus, history, lists, report ->
                        ParentPlanState(
                            profileId = profileId,
                            profileName = profileName,
                            tasks = tasks,
                            completionBonus = bonus,
                            history = history,
                            wordLists = lists,
                            today = report.date,
                            practice = report.today,
                            weekly = report.weekly,
                            isLoading = false,
                        )
                    }.collect { data -> _state.update { data.copy(selectedDay = it.selectedDay) } }
                }
        }
    }

    private fun eligibleLists(profileId: String): Flow<List<DicteeList>> =
        dicteeRepository.getListsForProfile(profileId).flatMapLatest { lists ->
            val french = lists.filter { it.profileId == profileId && isHomeworkLanguage(it.language) }
            if (french.isEmpty()) return@flatMapLatest flowOf(emptyList())
            dicteeRepository.getWordsForLists(french.map { it.id }).map { words ->
                val byList = words.groupBy { it.listId }
                french.filter { isHomeworkList(byList[it.id].orEmpty()) }
            }
        }

    private fun localDate() = clock.now().toLocalDateTime(TimeZone.currentSystemDefault()).date

    fun onResume() {
        // A coroutine delay can outlast midnight when the tablet enters deep sleep.
        val previous = state.value.today ?: return
        if (previous != localDate()) refresh.update { it + 1 }
    }

    fun onIntent(intent: ParentPlanIntent) {
        val snapshot = state.value
        if (snapshot.isLoading) return
        val day = snapshot.selectedDay
        val owner = snapshot.profileId
        if (intent is ParentPlanIntent.SelectDay) {
            if (intent.dayOfWeek in ALL_DAYS) _state.update { it.copy(selectedDay = intent.dayOfWeek) }
            return
        }
        viewModelScope.launch {
            writes.withLock {
                // A queued tap belongs to the profile and weekday visible at the time of the tap.
                if (owner != state.value.profileId) return@withLock
                when (intent) {
                    is ParentPlanIntent.SelectDay -> Unit
                    is ParentPlanIntent.ChangeCount -> {
                        val mode = intent.mode
                        val current = find(owner, day, mode)
                        val count = current?.targetCount ?: mode.defaultCount()
                        val next = (count + intent.delta).coerceIn(0, MAX_SESSIONS_PER_MODE)
                        if (next == count) return@withLock
                        if (next == 0 && mode in homeworkModes) {
                            val other = homeworkModes.first { it != mode }
                            if (find(owner, day, other)?.targetCount == 0) return@withLock
                        }
                        write(owner, day, mode, next, current?.assignment)
                    }
                    is ParentPlanIntent.Assign -> {
                        val mode = intent.mode
                        val value = intent.assignment
                        val valid = when (mode) {
                            LearningMode.DICTEE -> value == null || state.value.wordLists.any { it.id == value }
                            LearningMode.TABLES ->
                                value == null || MathFactsRoster.tables.any { it.toString() == value }
                            else -> false
                        }
                        if (!valid) return@withLock
                        val current = find(owner, day, mode)
                        val count = current?.targetCount ?: mode.defaultCount()
                        if (count > 0 && current?.assignment != value) write(owner, day, mode, count, value)
                    }
                    is ParentPlanIntent.SetCompletionBonus -> settingsRepository.setPlanCompletionBonus(intent.points)
                    ParentPlanIntent.CopyDayToAll -> copyDayToAll(owner, day)
                    ParentPlanIntent.ClearDay -> LearningMode.entries.forEach {
                        planRepository.deleteTask(planTaskId(owner, day, it))
                    }
                }
            }
        }
    }

    private suspend fun find(
        owner: String,
        day: Int,
        mode: LearningMode,
    ) = planRepository.findTask(planTaskId(owner, day, mode))

    private suspend fun write(
        owner: String,
        day: Int,
        mode: LearningMode,
        count: Int,
        assignment: String?,
    ) {
        val id = planTaskId(owner, day, mode)
        // A missing homework row means the automatic single session. Only an explicit zero opts out.
        if (count == 0 && mode !in homeworkModes) {
            planRepository.deleteTask(id)
        } else {
            planRepository.upsertTask(
                PlanTask(
                    id = id,
                    profileId = owner,
                    dayOfWeek = day,
                    mode = mode,
                    targetCount = count,
                    assignment = assignment.takeIf { count > 0 },
                    updatedAt = clock.now(),
                ),
            )
        }
    }

    private suspend fun copyDayToAll(
        owner: String,
        source: Int,
    ) {
        // Read after earlier writes finish, keeping automatic rows absent and explicit opt-outs intact.
        val sourceTasks = LearningMode.entries.associateWith { find(owner, source, it) }
        for (day in ALL_DAYS) {
            if (day == source) continue
            // Apply required subjects before opt-outs so no day ever has two zero rows.
            for ((mode, task) in sourceTasks.entries.sortedBy { it.value?.targetCount == 0 }) {
                if (task == null) {
                    planRepository.deleteTask(planTaskId(owner, day, mode))
                } else {
                    write(owner, day, mode, task.targetCount, task.assignment)
                }
            }
        }
    }

    private fun planTaskId(
        profileId: String,
        day: Int,
        mode: LearningMode,
    ) = "$profileId:$day:${mode.name}"

    companion object {
        const val MAX_SESSIONS_PER_MODE = 9
        val ALL_DAYS = 1..7
    }
}
