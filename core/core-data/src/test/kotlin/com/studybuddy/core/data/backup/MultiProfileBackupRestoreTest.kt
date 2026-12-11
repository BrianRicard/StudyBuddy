package com.studybuddy.core.data.backup

import com.studybuddy.core.data.db.StudyBuddyDatabase
import com.studybuddy.core.data.db.dao.AtelierReviewDao
import com.studybuddy.core.data.db.dao.AvatarDao
import com.studybuddy.core.data.db.dao.DicteeDao
import com.studybuddy.core.data.db.dao.MathDao
import com.studybuddy.core.data.db.dao.MathFactsReviewDao
import com.studybuddy.core.data.db.dao.PointsDao
import com.studybuddy.core.data.db.dao.ProfileDao
import com.studybuddy.core.data.db.dao.RewardsDao
import com.studybuddy.core.domain.repository.SettingsRepository
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/**
 * Edge-case QA for multi-sibling family backups and restores.
 */
class MultiProfileBackupRestoreTest {

    private val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    private data class MockDb(
        val db: StudyBuddyDatabase,
        val profileDao: ProfileDao,
        val pointsDao: PointsDao,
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
        return MockDb(db, profileDao, pointsDao)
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
    fun `restoring empty reset backup clears tables without changing active profile`() = runTest {
        val mocks = mockDatabase()
        val settings = mockk<SettingsRepository>(relaxed = true)
        val manager = BackupManager(mocks.db, settings)

        manager.restoreFromBackup("""{"version":1}""")

        coVerify(exactly = 0) { mocks.profileDao.insert(any()) }
        coVerify(exactly = 0) { settings.setActiveProfileId(any()) }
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
