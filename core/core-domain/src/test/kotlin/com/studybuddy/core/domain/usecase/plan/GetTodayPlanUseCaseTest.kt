package com.studybuddy.core.domain.usecase.plan

import com.studybuddy.core.domain.model.DailyHomework
import com.studybuddy.core.domain.model.HomeworkProgress
import com.studybuddy.core.domain.model.LearningMode
import com.studybuddy.core.domain.model.PlanTask
import com.studybuddy.core.domain.model.PointEvent
import com.studybuddy.core.domain.model.PointSource
import com.studybuddy.core.domain.model.PracticeSession
import com.studybuddy.core.domain.repository.ParentPlanRepository
import com.studybuddy.core.domain.repository.PointsRepository
import io.mockk.every
import io.mockk.mockk
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Clock
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GetTodayPlanUseCaseTest {
    private val today = LocalDate(2026, 12, 12)
    private val zone = TimeZone.currentSystemDefault()
    private val start = today.atStartOfDayIn(zone)

    @Test
    fun `automatic homework resets at local midnight without creating a parent bonus`() = runTest {
        val tomorrow = today.plus(DatePeriod(days = 1))
        val midnight = tomorrow.atStartOfDayIn(zone)
        val nextMidnight = tomorrow.plus(DatePeriod(days = 1)).atStartOfDayIn(zone)
        val clock = object : Clock {
            override fun now() = start + testScheduler.currentTime.milliseconds
        }
        val plan = mockk<ParentPlanRepository>()
        val points = mockk<PointsRepository>()
        every { plan.getPlanForDay("child", any()) } returns flowOf(emptyList())
        every { points.getPointsForProfile("child") } returns flowOf(emptyList())
        every { plan.getSessionCounts("child", start, midnight) } returns
            flowOf(mapOf(LearningMode.DICTEE to 2, LearningMode.TABLES to 1))
        every { plan.getSessionCounts("child", midnight, nextMidnight) } returns flowOf(emptyMap())

        val days = GetTodayPlanUseCase(plan, points, clock)("child").take(2).toList()

        assertEquals(DailyHomework(today, HomeworkProgress(2, 1), HomeworkProgress(1, 1)), days[0].homework)
        assertFalse(days[0].isComplete)
        assertEquals(DailyHomework(tomorrow, HomeworkProgress(0, 1), HomeworkProgress(0, 1)), days[1].homework)
    }

    @Test
    fun `workshops labs and mixes count only for their own assignments`() = runTest {
        val plan = mockk<ParentPlanRepository>()
        val points = mockk<PointsRepository>()
        val practiced = listOf(
            LearningMode.GRAMMAR,
            LearningMode.ATELIER,
            LearningMode.DAILY_MIX,
            LearningMode.CLOCK_LAB,
            LearningMode.FRACTIONS_LAB,
            LearningMode.MONEY_LAB,
            LearningMode.WORD_PROBLEMS_LAB,
            LearningMode.GEOMETRY_LAB,
        )
        val assigned = listOf(LearningMode.SPEED_MATH, LearningMode.VERB_QUEST) + practiced
        val tasks = assigned.map { PlanTask(it.name, "child", 6, it, 1, start) }
        every { plan.getPlanForDay("child", 6) } returns flowOf(tasks)
        every { plan.getSessionCounts("child", any(), any()) } returns flowOf(practiced.associateWith { 1 })
        val mix = PointEvent("mix", "child", PointSource.DAILY_MIX, 30, "Daily Mix Quest: 0/8", start)
        every { points.getPointsForProfile("child") } returns flowOf(listOf(mix))

        val clock = object : Clock {
            override fun now() = start
        }
        val actual = GetTodayPlanUseCase(plan, points, clock)("child").first()

        assertEquals(listOf(0, 0) + practiced.map { 1 }, actual.tasks.map { it.completedCount })
        assertEquals(HomeworkProgress(0, 1), actual.homework?.tables)
        assertFalse(actual.bonusAlreadyAwarded)
        assertFalse(actual.isComplete)
    }

    @Test
    fun `speed math alone neither sets nor satisfies multiplication homework`() {
        val speed = PlanTask("speed", "child", 6, LearningMode.SPEED_MATH, 3, start)
        val homework = DailyHomework.forDay(today, listOf(speed), mapOf(LearningMode.SPEED_MATH to 3))

        assertEquals(HomeworkProgress(0, 1), homework.dictee)
        assertEquals(HomeworkProgress(0, 1), homework.tables)
    }

    @Test
    fun `parents may choose one or both subjects with independent target counts`() {
        val dictee = PlanTask("words", "child", 6, LearningMode.DICTEE, 2, start)
        val tables = PlanTask("tables", "child", 6, LearningMode.TABLES, 3, start)
        val counts = mapOf(LearningMode.DICTEE to 1, LearningMode.TABLES to 2)

        val justWords = DailyHomework.forDay(today, listOf(dictee), counts)
        assertEquals(HomeworkProgress(1, 2), justWords.dictee)
        assertEquals(1, justWords.tables.target)
        val both = DailyHomework.forDay(today, listOf(dictee, tables), counts)
        assertEquals(HomeworkProgress(1, 2), both.dictee)
        assertEquals(HomeworkProgress(2, 3), both.tables)
    }

    @Test
    fun `only an explicit exemption removes a subject and a double exemption cannot unlock the room`() {
        val words = PlanTask("words", "child", 6, LearningMode.DICTEE, 0, start)
        val tables = words.copy(id = "tables", mode = LearningMode.TABLES)
        val one = DailyHomework.forDay(today, listOf(words), emptyMap())
        assertEquals(0, one.dictee.target)
        assertEquals(1, one.tables.target)
        val neither = DailyHomework.forDay(today, listOf(words, tables), emptyMap())
        assertEquals(1, neither.dictee.target)
        assertEquals(1, neither.tables.target)
    }

    @Test
    fun `only a completed session on the requested list or table earns homework credit`() = runTest {
        val plan = mockk<ParentPlanRepository>()
        val points = mockk<PointsRepository>()
        val words = PlanTask("w", "child", 6, LearningMode.DICTEE, 1, start, "animals")
        val table = PlanTask("m", "child", 6, LearningMode.TABLES, 2, start, "8")
        every { plan.getPlanForDay("child", 6) } returns flowOf(listOf(words, table))
        every { points.getPointsForProfile("child") } returns flowOf(emptyList())
        val tried = PracticeSession(LearningMode.DICTEE, "animals", 2, 3, listOf("renard"), true)
        val drill = PracticeSession(LearningMode.TABLES, "8", 10, 10, emptyList(), true)
        every { plan.getPractice("child", any(), any()) } returns flowOf(
            listOf(
                tried, tried.copy(assignment = "colors"), tried.copy(eligible = false),
                drill, drill.copy(assignment = "7"), drill.copy(assignment = null),
            ),
        )
        val clock = object : Clock {
            override fun now() = start
        }
        val actual = GetTodayPlanUseCase(plan, points, clock)("child").first()
        assertEquals(HomeworkProgress(1, 1, "animals"), actual.homework?.dictee)
        assertEquals(HomeworkProgress(1, 2, "8"), actual.homework?.tables)
        assertEquals(listOf(1, 1), actual.tasks.map { it.completedCount })
        assertFalse(actual.isComplete)
    }
}
