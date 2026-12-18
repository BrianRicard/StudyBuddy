package com.studybuddy.core.data.db.dao

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.studybuddy.core.data.db.StudyBuddyDatabase
import com.studybuddy.core.data.db.entity.PlanActivityEntity
import com.studybuddy.core.data.db.entity.PointEventEntity
import com.studybuddy.core.data.db.entity.ProfileEntity
import com.studybuddy.core.data.repository.LocalParentPlanRepository
import com.studybuddy.core.data.repository.LocalPointsRepository
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PointsDaoTest {
    private lateinit var database: StudyBuddyDatabase
    private lateinit var repository: LocalPointsRepository

    private val zone = TimeZone.currentSystemDefault()
    private val start = LocalDate(2026, 12, 12).atStartOfDayIn(zone)
    private val startMs = start.toEpochMilliseconds()
    private val endMs = LocalDate(2026, 12, 13).atStartOfDayIn(zone).toEpochMilliseconds()

    @Before
    fun setup() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, StudyBuddyDatabase::class.java).build()
        repository = LocalPointsRepository(
            database.pointsDao(),
            LocalParentPlanRepository(database.planDao()),
            object : Clock {
                override fun now() = start
            },
        )
        runBlocking {
            for (id in listOf("child", "sibling")) {
                database.profileDao().insert(
                    ProfileEntity(id = id, name = id, createdAt = startMs, updatedAt = startMs),
                )
            }
        }
    }

    @After
    fun tearDown() {
        database.close()
    }

    private suspend fun award(
        timestamp: Long,
        points: Int,
    ) {
        database.pointsDao().insert(
            PointEventEntity(UUID.randomUUID().toString(), "child", "MATH", points, "practice", timestamp),
        )
    }

    private suspend fun finish(
        mode: String,
        timestamp: Long = startMs,
        profileId: String = "child",
        eligible: Boolean = true,
    ) {
        database.planDao().insertActivity(
            PlanActivityEntity(UUID.randomUUID().toString(), profileId, mode, timestamp, eligible = eligible),
        )
    }

    @Test
    fun cardAwardsPreserveStarsButOnlyFinishedRoundsCountAsSessions() = runBlocking {
        repeat(12) { award(startMs, 5) }
        assertEquals(60, repository.getPointsToday("child").first())
        assertEquals(0, repository.getSessionsToday("child").first())

        finish("TABLES")
        finish("DICTEE", eligible = false)
        assertEquals(1, repository.getSessionsToday("child").first())
        finish("DICTEE")
        assertEquals(2, repository.getSessionsToday("child").first())
        assertEquals(60L, repository.getTotalPoints("child").first())
    }

    @Test
    fun localDayIsStartInclusiveEndExclusiveAndProfileScoped() = runBlocking {
        finish("TABLES", startMs - 1)
        finish("TABLES", startMs)
        finish("READING", endMs - 1)
        finish("DICTEE", endMs)
        finish("POEMS", profileId = "sibling")
        assertEquals(2, repository.getSessionsToday("child").first())
        assertEquals(1, repository.getSessionsToday("sibling").first())

        award(startMs - 1, 20)
        award(startMs, 3)
        award(endMs - 1, 4)
        award(endMs, 15)
        assertEquals(7, repository.getPointsToday("child").first())
        assertEquals(0, repository.getPointsToday("sibling").first())
        assertEquals(42L, repository.getTotalPoints("child").first())
    }
}
