package com.studybuddy.core.data.repository

import com.studybuddy.core.data.db.dao.PointsDao
import com.studybuddy.core.data.db.entity.PointEventEntity
import com.studybuddy.core.domain.model.LearningMode
import com.studybuddy.core.domain.model.PointSource
import com.studybuddy.core.domain.repository.ParentPlanRepository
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
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LocalPointsRepositoryTest {
    private val zone = TimeZone.currentSystemDefault()
    private val start = LocalDate(2026, 12, 12).atStartOfDayIn(zone)
    private val midnight = LocalDate(2026, 12, 13).atStartOfDayIn(zone)
    private val nextMidnight = LocalDate(2026, 12, 14).atStartOfDayIn(zone)

    @Test
    fun `older Daily Mix rewards are distinguishable from a real plan bonus after upgrade`() = runTest {
        val points = mockk<PointsDao>()
        every { points.getPointsForProfile("child") } returns flowOf(
            listOf(
                PointEventEntity("mix", "child", "PLAN_BONUS", 30, "Daily Mix Quest: 0/8", 0L),
                PointEventEntity("plan", "child", "PLAN_BONUS", 50, "All of today's tasks complete", 1L),
            ),
        )
        val events = LocalPointsRepository(points, mockk()).getPointsForProfile("child").first()

        assertEquals(listOf(PointSource.DAILY_MIX, PointSource.PLAN_BONUS), events.map { it.source })
        assertEquals(80, events.sumOf { it.points })
    }

    @Test
    fun `home sessions follow the active day's completions without reading the stars ledger`() = runTest {
        val clock = object : Clock {
            override fun now() = start + testScheduler.currentTime.milliseconds
        }
        val plan = mockk<ParentPlanRepository>()
        every { plan.getSessionCounts("child", start, midnight) } returns
            flowOf(mapOf(LearningMode.TABLES to 1, LearningMode.DICTEE to 2))
        every { plan.getSessionCounts("child", midnight, nextMidnight) } returns flowOf(emptyMap())
        val repository = LocalPointsRepository(mockk(), plan, clock)

        assertEquals(listOf(3, 0), repository.getSessionsToday("child").take(2).toList())
    }

    @Test
    fun `daily stars use the same local day boundaries independently of sessions`() = runTest {
        val clock = object : Clock {
            override fun now() = start + testScheduler.currentTime.milliseconds
        }
        val points = mockk<PointsDao>()
        every {
            points.getPointsToday("child", start.toEpochMilliseconds(), midnight.toEpochMilliseconds())
        } returns flowOf(57)
        every {
            points.getPointsToday("child", midnight.toEpochMilliseconds(), nextMidnight.toEpochMilliseconds())
        } returns flowOf(0)
        val repository = LocalPointsRepository(points, mockk(), clock)

        assertEquals(listOf(57, 0), repository.getPointsToday("child").take(2).toList())
    }
}
