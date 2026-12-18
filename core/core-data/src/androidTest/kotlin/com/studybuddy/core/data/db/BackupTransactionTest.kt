package com.studybuddy.core.data.db

import android.database.SQLException
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.studybuddy.core.data.backup.BackupManager
import com.studybuddy.core.data.db.entity.ClubhouseRoomEntity
import com.studybuddy.core.data.db.entity.PlanActivityEntity
import com.studybuddy.core.data.db.entity.PlanTaskEntity
import com.studybuddy.core.data.db.entity.ProfileEntity
import com.studybuddy.core.data.repository.DataStoreSettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BackupTransactionTest {
    @Test
    fun lastInsertFailureRollsBackEntireRestoreAndRetryRecoversRoomAndHomework() = runTest {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val settings = DataStoreSettingsRepository(context)
        val child = settings.getActiveProfileId().first()
        val db = Room.inMemoryDatabaseBuilder(context, StudyBuddyDatabase::class.java).build()
        try {
            val manager = BackupManager(db, settings)
            val profile = ProfileEntity(child, "Emma", createdAt = 1, updatedAt = 1)
            val task = PlanTaskEntity("$child:1:TABLES", child, 1, "TABLES", 2, 123, "7")
            val activity = PlanActivityEntity("a", child, "TABLES", 200, "7", 9, 10, """["7 × 8"]""", true)
            val room = ClubhouseRoomEntity(
                child,
                1,
                """{"stars":10,"imported":30,"animal":"fox","owned":[],"garden":{},"plans":[]}""",
            )
            db.profileDao().insert(profile)
            db.planDao().upsertTask(task)
            db.planDao().insertActivity(activity)
            db.planDao().upsertRoom(room)
            val file = manager.createFullBackup()

            db.profileDao().delete(child)
            val current = profile.copy(name = "Léo", createdAt = 2)
            db.profileDao().insert(current)
            db.planDao().upsertTask(task.copy(targetCount = 1))
            db.openHelper.writableDatabase.execSQL(
                """CREATE TRIGGER reject_room BEFORE INSERT ON clubhouse_rooms
                    BEGIN SELECT RAISE(ABORT, 'room unavailable'); END""",
            )
            try {
                manager.restoreFromBackup(file)
                fail("Expected the final room insert to abort")
            } catch (_: SQLException) {
                assertEquals(listOf(current), db.profileDao().getAllProfiles())
                assertEquals(listOf(task.copy(targetCount = 1)), db.planDao().getAllTasks())
                assertTrue(db.planDao().getAllActivities().isEmpty())
                assertTrue(db.planDao().getAllRooms().isEmpty())
            }

            db.openHelper.writableDatabase.execSQL("DROP TRIGGER reject_room")
            manager.restoreFromBackup(file)
            assertEquals(listOf(profile), db.profileDao().getAllProfiles())
            assertEquals(listOf(task), db.planDao().getAllTasks())
            assertEquals(listOf(activity), db.planDao().getAllActivities())
            assertEquals(listOf(room), db.planDao().getAllRooms())
        } finally {
            db.close()
        }
    }
}
