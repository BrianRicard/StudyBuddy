package com.studybuddy.feature.settings.plan

import androidx.lifecycle.viewModelScope
import com.studybuddy.core.domain.model.DicteeList
import com.studybuddy.core.domain.model.DicteeWord
import com.studybuddy.core.domain.model.LearningMode.DICTEE
import com.studybuddy.core.domain.model.LearningMode.READING
import com.studybuddy.core.domain.model.LearningMode.TABLES
import com.studybuddy.core.domain.model.PlanTask
import com.studybuddy.core.domain.model.PracticePick
import com.studybuddy.core.domain.model.PracticeSession
import com.studybuddy.core.domain.model.Profile
import com.studybuddy.core.domain.repository.DicteeRepository
import com.studybuddy.core.domain.repository.ParentPlanRepository
import com.studybuddy.core.domain.repository.ProfileRepository
import com.studybuddy.core.domain.repository.SettingsRepository
import com.studybuddy.core.domain.usecase.plan.GetPlanHistoryUseCase
import com.studybuddy.feature.settings.plan.ParentPlanIntent.Assign
import com.studybuddy.feature.settings.plan.ParentPlanIntent.ChangeCount
import com.studybuddy.feature.settings.plan.ParentPlanIntent.ClearDay
import com.studybuddy.feature.settings.plan.ParentPlanIntent.CopyDayToAll
import com.studybuddy.feature.settings.plan.ParentPlanIntent.SelectDay
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.Clock
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ParentPlanViewModelTest {
    private val clock = object : Clock {
        var instant = Instant.parse("2026-01-05T12:00:00Z")
        override fun now() = instant
    }
    private val first = Profile("a", "Ada", createdAt = clock.now(), updatedAt = clock.now())
    private val active = MutableStateFlow<Profile?>(first)
    private val rows = MutableStateFlow<List<PlanTask>>(emptyList())
    private val practice = MutableStateFlow<List<PracticeSession>>(emptyList())
    private val dictee = mockk<DicteeRepository>(relaxed = true)
    private val settings = mockk<SettingsRepository>(relaxed = true)
    private lateinit var vm: ParentPlanViewModel
    private val state get() = vm.state.value

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(StandardTestDispatcher())
        val plan = mockk<ParentPlanRepository>()
        val profiles = mockk<ProfileRepository>()
        val history = mockk<GetPlanHistoryUseCase>()
        every { profiles.getActiveProfile() } returns active
        every { settings.getPlanCompletionBonus() } returns flowOf(20)
        every { settings.isDicteeSeeded(any()) } returns flowOf(false)
        every { history(any()) } returns flowOf(emptyList())
        every { plan.getPlan(any()) } answers {
            val id = firstArg<String>()
            rows.map { tasks -> tasks.filter { it.profileId == id } }
        }
        coEvery { plan.findTask(any()) } coAnswers {
            val id = firstArg<String>()
            rows.value.find { it.id == id }
        }
        coEvery { plan.upsertTask(any()) } coAnswers {
            val task = firstArg<PlanTask>()
            rows.value = rows.value.filterNot { it.id == task.id } + task
        }
        coEvery { plan.deleteTask(any()) } coAnswers {
            val id = firstArg<String>()
            rows.value = rows.value.filterNot { it.id == id }
        }
        val timestamp = clock.now()
        every { plan.getPractice(any(), any(), any()) } answers {
            val start = secondArg<Instant>()
            val end = thirdArg<Instant>()
            if (firstArg<String>() == first.id && timestamp >= start && timestamp < end) {
                practice
            } else {
                flowOf(emptyList())
            }
        }
        fun list(
            id: String,
            owner: String = "a",
            language: String = "fr",
        ) = DicteeList(id, owner, id, language, createdAt = timestamp, updatedAt = timestamp)
        val lists = listOf(
            list("Animals", language = "fr-CA"),
            list("Duplicates"),
            list("English", language = "en"),
            list("Sibling", owner = "b"),
        )
        every { dictee.getListsForProfile(any()) } returns flowOf(lists)
        every { dictee.getWordsForLists(any()) } answers {
            val words = firstArg<List<String>>().flatMap { id ->
                val third = if (id == "Duplicates") " CHAT  " else "lapin"
                listOf("chat", "chien", third).mapIndexed { i, word -> DicteeWord("$id-$i", id, word) }
            }
            flowOf(words)
        }
        vm = ParentPlanViewModel(plan, settings, history, profiles, dictee, clock)
    }

    // Stop the perpetual midnight ticker before runTest drains scheduled work.
    private fun planTest(block: suspend TestScope.() -> Unit) = runTest {
        try {
            block()
        } finally {
            vm.viewModelScope.cancel()
        }
    }

    @AfterEach
    fun tearDown() {
        if (::vm.isInitialized) vm.viewModelScope.cancel()
        Dispatchers.resetMain()
    }

    @Test
    fun `default subjects are independent and rapid opt outs cannot disable both`() = planTest {
        runCurrent()
        assertEquals(1, state.countFor(DICTEE))
        assertEquals(1, state.countFor(TABLES))
        assertEquals(0, state.countFor(READING))
        vm.onIntent(Assign(TABLES, "7"))
        runCurrent()
        assertEquals(1, state.countFor(DICTEE))
        assertNull(state.taskFor(DICTEE))
        assertEquals("7", state.taskFor(TABLES)?.assignment)
        vm.onIntent(ChangeCount(TABLES, -1))
        vm.onIntent(ChangeCount(DICTEE, -1))
        runCurrent()
        assertEquals(0, state.taskFor(TABLES)?.targetCount)
        assertNull(state.taskFor(TABLES)?.assignment)
        assertEquals(1, state.minimumFor(DICTEE))
        assertEquals(1, state.countFor(DICTEE))
        assertEquals(1, rows.value.size)
        vm.onIntent(ClearDay)
        runCurrent()
        assertTrue(rows.value.isEmpty())
        assertEquals(1, state.countFor(TABLES))
    }

    @Test
    fun `copy waits for earlier edits and preserves assignments and explicit opt outs`() = planTest {
        runCurrent()
        val source = state.selectedDay
        vm.onIntent(Assign(TABLES, "20"))
        vm.onIntent(ChangeCount(TABLES, 1))
        vm.onIntent(ChangeCount(TABLES, 1))
        vm.onIntent(ChangeCount(DICTEE, -1))
        vm.onIntent(CopyDayToAll)
        vm.onIntent(SelectDay(source % 7 + 1))
        runCurrent()
        for (day in 1..7) {
            assertEquals(3, state.taskFor(TABLES, day)?.targetCount)
            assertEquals("20", state.taskFor(TABLES, day)?.assignment)
            assertEquals(0, state.taskFor(DICTEE, day)?.targetCount)
        }
        vm.onIntent(ClearDay)
        runCurrent()
        assertEquals(2, state.taskCountForDay(source))
        assertEquals(0, state.taskCountForDay(state.selectedDay))
        vm.onIntent(CopyDayToAll)
        runCurrent()
        assertTrue(rows.value.isEmpty())
    }

    @Test
    fun `only eligible French lists and real tables are assignable on the active profile`() = planTest {
        runCurrent()
        coVerify(exactly = 1) { dictee.seedDefaultLists("a") }
        coVerify(exactly = 1) { settings.setDicteeSeeded("a", true) }
        assertEquals(listOf("Animals"), state.wordLists.map { it.title })
        vm.onIntent(Assign(TABLES, "21"))
        vm.onIntent(Assign(TABLES, "100"))
        vm.onIntent(Assign(DICTEE, "Duplicates"))
        vm.onIntent(Assign(DICTEE, "English"))
        vm.onIntent(Assign(DICTEE, "Sibling"))
        runCurrent()
        assertTrue(rows.value.isEmpty())
        vm.onIntent(Assign(DICTEE, "Animals"))
        practice.value = listOf(PracticeSession(DICTEE, "Animals", 2, 3, listOf("lapin"), true))
        runCurrent()
        assertEquals("Animals", state.taskFor(DICTEE)?.assignment)
        assertEquals(1, state.report(DICTEE).credited)
        active.value = first.copy(id = "b", name = "Bob")
        runCurrent()
        assertEquals("Bob", state.profileName)
        assertEquals(listOf("Sibling"), state.wordLists.map { it.id })
        assertTrue(state.tasks.isEmpty())
        assertTrue(state.report(DICTEE).review.isEmpty())
        assertTrue(state.weekly.isEmpty())
        vm.onIntent(Assign(DICTEE, "Animals"))
        runCurrent()
        assertTrue(state.tasks.isEmpty())
        assertEquals("a", rows.value.single().profileId)
    }

    @Test
    fun `a session stays in the weekly report for seven local days without affecting new homework`() = planTest {
        val day = clock.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
        practice.value = listOf(PracticeSession(TABLES, "7", 2, 3, listOf("7 × 7"), true))
        runCurrent()
        assertEquals(3, state.weekly.single().attempted)
        assertEquals(1, state.report(TABLES).credited)
        clock.instant = day.plus(DatePeriod(days = 6)).atStartOfDayIn(TimeZone.currentSystemDefault())
        vm.onResume()
        runCurrent()
        assertEquals(0, state.report(TABLES).credited)
        assertEquals(listOf(PracticePick("7 × 7", 1, 49)), state.weekly.single().picks)
        clock.instant = day.plus(DatePeriod(days = 7)).atStartOfDayIn(TimeZone.currentSystemDefault())
        vm.onResume()
        runCurrent()
        assertTrue(state.weekly.isEmpty())
        assertTrue(rows.value.isEmpty())
    }

    @Test
    fun `report weights first attempts and separates homework credit from practice on the local day`() = planTest {
        runCurrent()
        vm.onIntent(Assign(TABLES, "7"))
        vm.onIntent(SelectDay(state.selectedDay % 7 + 1))
        practice.value = listOf(
            PracticeSession(TABLES, "7", 2, 3, listOf("7 × 5"), true),
            PracticeSession(TABLES, "5", 0, 2, listOf("5 × 6", "5 × 9"), true),
            PracticeSession(TABLES, "7", 1, 2, listOf("7 × 5"), false),
            PracticeSession(DICTEE, "Animals", 2, 3, listOf("lapin"), true),
        )
        runCurrent()
        val tables = state.report(TABLES)
        assertEquals(3, tables.sessions)
        assertEquals(1, tables.credited)
        assertEquals(43, tables.accuracy)
        assertEquals(listOf("7 × 5", "5 × 6", "5 × 9"), tables.review)
        assertEquals(listOf("lapin"), state.report(DICTEE).review)
        clock.instant = Instant.parse("2026-01-06T12:00:00Z")
        vm.onResume()
        runCurrent()
        assertEquals(clock.now().toLocalDateTime(TimeZone.currentSystemDefault()).date, state.today)
        assertEquals(0, state.report(TABLES).sessions)
        assertNull(state.report(DICTEE).accuracy)
    }
}
