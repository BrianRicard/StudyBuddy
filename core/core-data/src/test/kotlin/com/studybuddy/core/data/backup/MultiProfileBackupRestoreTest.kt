package com.studybuddy.core.data.backup

import androidx.room.withTransaction
import com.studybuddy.core.common.practice.PracticeDrafts
import com.studybuddy.core.data.db.StudyBuddyDatabase
import com.studybuddy.core.data.db.dao.AtelierReviewDao
import com.studybuddy.core.data.db.dao.AvatarDao
import com.studybuddy.core.data.db.dao.DicteeDao
import com.studybuddy.core.data.db.dao.MathDao
import com.studybuddy.core.data.db.dao.MathFactsReviewDao
import com.studybuddy.core.data.db.dao.PlanDao
import com.studybuddy.core.data.db.dao.PointsDao
import com.studybuddy.core.data.db.dao.ProfileDao
import com.studybuddy.core.data.db.dao.RewardsDao
import com.studybuddy.core.data.db.entity.ProfileEntity
import com.studybuddy.core.domain.repository.SettingsRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.unmockkStatic
import io.mockk.verify
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Edge-case QA for multi-sibling family backups and restores.
 */
class MultiProfileBackupRestoreTest {

    private val json = Json {
        encodeDefaults = true
    }

    private data class MockDb(
        val db: StudyBuddyDatabase,
        val profileDao: ProfileDao,
        val pointsDao: PointsDao,
        val planDao: PlanDao,
    )

    private fun mockDatabase(): MockDb {
        val db = mockk<StudyBuddyDatabase>(relaxed = true)
        val profileDao = mockk<ProfileDao>(relaxed = true)
        val dicteeDao = mockk<DicteeDao>(relaxed = true)
        val mathDao = mockk<MathDao>(relaxed = true)
        val pointsDao = mockk<PointsDao>(relaxed = true)
        val avatarDao = mockk<AvatarDao>(relaxed = true)
        val rewardsDao = mockk<RewardsDao>(relaxed = true)
        val atelierDao = mockk<AtelierReviewDao>(relaxed = true)
        val mathFactsDao = mockk<MathFactsReviewDao>(relaxed = true)
        every { db.profileDao() } returns profileDao
        every { db.dicteeDao() } returns dicteeDao
        every { db.mathDao() } returns mathDao
        every { db.pointsDao() } returns pointsDao
        every { db.avatarDao() } returns avatarDao
        every { db.rewardsDao() } returns rewardsDao
        every { db.atelierReviewDao() } returns atelierDao
        every { db.mathFactsReviewDao() } returns mathFactsDao
        val plans = mockk<PlanDao>(relaxed = true)
        every { db.planDao() } returns plans
        coEvery { profileDao.getAllProfiles() } returns emptyList()
        mockkStatic("androidx.room.RoomDatabaseKt")
        val callback = slot<suspend () -> Unit>()
        coEvery { db.withTransaction(capture(callback)) } coAnswers { callback.captured.invoke() }
        return MockDb(db, profileDao, pointsDao, plans)
    }

    @AfterEach
    fun cleanup() {
        unmockkStatic("androidx.room.RoomDatabaseKt")
    }

    private fun siblingBackupJson(): String {
        val data = BackupData(
            profiles = listOf(
                ProfileBackup(
                    id = "emma",
                    name = "Emma",
                    locale = "fr",
                    totalPoints = 420,
                    bodyId = "fox",
                    hatId = "hat_crown",
                    faceId = "none",
                    outfitId = "default",
                    petId = "pet_owl",
                    equippedTitle = "title_star_explorer",
                    createdAt = 100L,
                    updatedAt = 200L,
                ),
                ProfileBackup(
                    id = "leo",
                    name = "Léo",
                    locale = "fr",
                    totalPoints = 275,
                    bodyId = "panda",
                    hatId = "hat_astronaut",
                    faceId = "none",
                    outfitId = "default",
                    petId = "none",
                    equippedTitle = null,
                    createdAt = 150L,
                    updatedAt = 250L,
                ),
            ),
            pointEvents = listOf(
                PointEventBackup("e1", "emma", "MATH", 50, "Tables", 1000L),
                PointEventBackup("e2", "leo", "DICTEE", 40, "Dictée", 1100L),
            ),
        )
        return json.encodeToString(data)
    }

    @Test
    fun `restoring multi-sibling backup switches activeProfileId when current profile is absent`() = runTest {
        val mocks = mockDatabase()
        val settings = mockk<SettingsRepository>(relaxed = true)
        every { settings.getActiveProfileId() } returns flowOf("deleted_profile")

        val manager = BackupManager(mocks.db, settings)
        manager.restoreFromBackup(siblingBackupJson())

        coVerify(exactly = 2) { mocks.profileDao.insert(any()) }
        coVerify(exactly = 2) { mocks.pointsDao.insert(any()) }
        coVerify(exactly = 1) { settings.setActiveProfileId("emma") }
        coVerify(exactly = 1) { settings.setDicteeSeeded("emma", false) }
        coVerify(exactly = 1) { settings.setDicteeSeeded("leo", false) }
    }

    @Test
    fun `restoring multi-sibling backup preserves activeProfileId when sibling exists in backup`() = runTest {
        val mocks = mockDatabase()
        val settings = mockk<SettingsRepository>(relaxed = true)
        every { settings.getActiveProfileId() } returns flowOf("leo")

        val manager = BackupManager(mocks.db, settings)
        manager.restoreFromBackup(siblingBackupJson())

        coVerify(exactly = 2) { mocks.profileDao.insert(any()) }
        coVerify(exactly = 0) { settings.setActiveProfileId(any()) }
    }

    @Test
    fun `empty unrelated partial and future backups never access the database or settings`() = runTest {
        val db = mockk<StudyBuddyDatabase>()
        val settings = mockk<SettingsRepository>()
        val drafts = mockk<PracticeDrafts>()
        val manager = BackupManager(db, settings, drafts)
        for (invalid in listOf(
            "{", "{}", "[]", """{"version":1}""", """{"game":"other"}""",
            json.encodeToString(BackupData()),
            json.encodeToString(BackupData(version = 6, profiles = json.decodeBackup(siblingBackupJson()).profiles)),
            siblingBackupJson().replace("StudyBuddy", "Other"),
            siblingBackupJson().replace(""","clubhouseRooms":[]""", ""),
        )) {
            assertTrue(runCatching { manager.restoreFromBackup(invalid) }.exceptionOrNull() is IllegalArgumentException)
        }
        verify(exactly = 0) {
            db.clearAllTables()
            db.profileDao()
            db.backupDao()
            drafts.clearAll()
            settings.getActiveProfileId()
        }
    }

    @Test
    fun `v5 checks unique identities and assignment ownership before restore`() {
        val assignment = PlanTaskBackup("emma:1:DICTEE", "emma", 1, "DICTEE", 1, 100, "words")
        val list = DicteeListBackup("words", "emma", "Monday", "fr", 100, 100)
        val words = listOf("chat", "chien", "loup").map { DicteeWordBackup(it, "words", it, false, 0, 0) }
        val valid = json.decodeBackup(siblingBackupJson()).copy(
            dicteeLists = listOf(list),
            dicteeWords = words,
            planTasks = listOf(assignment),
        )
        assertEquals(valid, json.decodeBackup(json.encodeToString(valid)))
        val room = """{"stars":10,"imported":30,"animal":"fox","owned":[],"garden":{},"plans":[]}"""
        for (invalid in listOf(
            valid.copy(profiles = valid.profiles + valid.profiles.first()),
            valid.copy(profiles = valid.profiles.dropLast(1)),
            valid.copy(dicteeLists = listOf(list.copy(profileId = "leo"))),
            valid.copy(dicteeLists = listOf(list.copy(language = "de"))),
            valid.copy(dicteeWords = words.take(2)),
            valid.copy(dicteeWords = words + words.first().copy(id = "other", listId = "unknown")),
            valid.copy(planTasks = listOf(assignment.copy(assignment = "deleted"))),
            valid.copy(planTasks = listOf(assignment.copy(dayOfWeek = 2))),
            valid.copy(planTasks = listOf(assignment.copy(targetCount = 10))),
            valid.copy(planTasks = listOf(assignment.copy(targetCount = 0))),
            valid.copy(planTasks = listOf(PlanTaskBackup("emma:1:TABLES", "emma", 1, "TABLES", 1, 100, "21"))),
            valid.copy(clubhouseRooms = listOf(ClubhouseRoomBackup("leo", 100, room))),
            valid.copy(clubhouseRooms = listOf(ClubhouseRoomBackup("leo", 150, "{}"))),
        )) {
            assertTrue(runCatching { json.decodeBackup(json.encodeToString(invalid)) }.isFailure)
        }
    }

    @Test
    fun `restore keeps old facts alongside table 20 assignments and reviews`() = runTest {
        val mocks = mockDatabase()
        val settings = mockk<SettingsRepository>(relaxed = true)
        every { settings.getActiveProfileId() } returns flowOf("emma")
        val backup = json.decodeBackup(siblingBackupJson()).copy(
            planTasks = listOf(PlanTaskBackup("emma:1:TABLES", "emma", 1, "TABLES", 1, 100, "20")),
            mathFactReviews = listOf(
                MathFactReviewBackup("old", "emma", 7, 10, 4, 200, 0, 150, masteredAt = 140),
                MathFactReviewBackup("new", "emma", 20, 20, 1, 300, 1, 200),
            ),
        )

        BackupManager(mocks.db, settings).restoreFromBackup(json.encodeToString(backup))

        val reviews = mocks.db.mathFactsReviewDao()
        coVerify {
            mocks.planDao.upsertTask(match { it.assignment == "20" })
            reviews.insert(match { it.tableNumber == 7 && it.multiplicand == 10 && it.masteredAt == 140L })
            reviews.insert(match { it.tableNumber == 20 && it.multiplicand == 20 && it.lapses == 1 })
        }
    }

    @Test
    fun `legacy files can omit default sections and never erase a matching child's newer room or plan`() = runTest {
        val mocks = mockDatabase()
        val settings = mockk<SettingsRepository>(relaxed = true)
        every { settings.getActiveProfileId() } returns flowOf("emma")
        coEvery { mocks.profileDao.getAllProfiles() } returns listOf(
            ProfileEntity("emma", "Emma", createdAt = 100L, updatedAt = 200L),
        )
        coEvery { mocks.planDao.getAllTasks() } returns emptyList()
        val versionless = Json.encodeToString(json.decodeBackup(siblingBackupJson()))
        assertEquals(1, json.decodeBackup(versionless).version)
        BackupManager(mocks.db, settings).restoreFromBackup(versionless)
        coVerify { mocks.profileDao.update(match { it.id == "emma" }) }
        coVerify(exactly = 0) {
            mocks.planDao.clearRooms()
            mocks.planDao.clearActivity()
            mocks.planDao.clearPlans()
            mocks.profileDao.delete("emma")
        }
    }

    @Test
    fun `only the explicit reset clears all tables`() = runTest {
        val mocks = mockDatabase()
        val settings = mockk<SettingsRepository>(relaxed = true)
        val drafts = mockk<PracticeDrafts>(relaxed = true)
        val manager = BackupManager(mocks.db, settings, drafts)

        manager.resetDatabase()
        verify(exactly = 1) { mocks.db.clearAllTables() }
        verify(exactly = 1) { drafts.clearAll() }

        coVerify(exactly = 0) { mocks.profileDao.insert(any()) }
        coVerify(exactly = 0) { settings.setActiveProfileId(any()) }
    }

    @Test
    fun `same child stays in place but a reused id is replaced before rooms and homework restore`() = runTest {
        val mocks = mockDatabase()
        val settings = mockk<SettingsRepository>(relaxed = true)
        every { settings.getActiveProfileId() } returns flowOf("emma")
        coEvery { mocks.profileDao.getAllProfiles() } returns listOf(
            ProfileEntity("emma", "Emma", createdAt = 100L, updatedAt = 200L),
            ProfileEntity("leo", "Someone else", createdAt = 999L, updatedAt = 999L),
        )
        val room = """{"stars":10,"imported":30,"animal":"fox","owned":[],"garden":{},"plans":[]}"""
        val backup = json.decodeBackup(siblingBackupJson()).copy(
            planTasks = listOf(PlanTaskBackup("emma:1:TABLES", "emma", 1, "TABLES", 2, 100, "7")),
            planActivities = listOf(
                PlanActivityBackup("a", "leo", "DICTEE", 200, "deleted-list", 3, 4, """["chat"]""", false),
            ),
            clubhouseRooms = listOf(ClubhouseRoomBackup("leo", 150, room)),
        )
        val drafts = mockk<PracticeDrafts>(relaxed = true)
        BackupManager(mocks.db, settings, drafts).restoreFromBackup(json.encodeToString(backup))

        verify(exactly = 1) { drafts.clearAll() }
        verify(exactly = 0) { mocks.db.clearAllTables() }
        coVerify {
            mocks.profileDao.update(match { it.id == "emma" })
            mocks.profileDao.delete("leo")
            mocks.profileDao.insert(match { it.id == "leo" && it.createdAt == 150L })
            mocks.planDao.upsertRoom(match { it.profileId == "leo" && it.createdAt == 150L && it.state == room })
            mocks.planDao.upsertTask(match { it.assignment == "7" && it.targetCount == 2 })
            mocks.planDao.insertActivity(match { !it.eligible && it.review == """["chat"]""" && it.correct == 3 })
        }
    }

    @Test
    fun `multi-sibling backup preserves distinct equipped titles and pets across serialization`() {
        val decoded = json.decodeFromString<BackupData>(siblingBackupJson())
        assertEquals(2, decoded.profiles.size)
        assertEquals("title_star_explorer", decoded.profiles[0].equippedTitle)
        assertEquals("pet_owl", decoded.profiles[0].petId)
        assertEquals("hat_astronaut", decoded.profiles[1].hatId)
    }
}
