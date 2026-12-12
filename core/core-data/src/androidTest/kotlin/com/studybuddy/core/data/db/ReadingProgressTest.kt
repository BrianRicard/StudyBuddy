package com.studybuddy.core.data.db

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.studybuddy.core.data.db.entity.ProfileEntity
import com.studybuddy.core.data.db.entity.ReadingPassageEntity
import com.studybuddy.core.data.db.entity.ReadingResultEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ReadingProgressTest {
    @Test
    fun scoresAndReportsStayWithTheirReader() = runTest {
        val db = Room.inMemoryDatabaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext,
            StudyBuddyDatabase::class.java,
        ).build()
        try {
            for (child in listOf("A", "B")) {
                db.profileDao().insert(ProfileEntity(id = child, name = child, createdAt = 1, updatedAt = 1))
            }
            val dao = db.readingDao()
            dao.insertPassages(
                listOf(ReadingPassageEntity("fable", "FR", 1, "ANIMALS", "Fable", "Le renard", 2, "BUILTIN", null)),
            )
            val legacy = ReadingResultEntity(
                passageId = "fable", score = 5, totalQuestions = 5, pointsEarned = 10,
                readingTimeMs = 100, questionsTimeMs = 30, completedAt = 1, allCorrectFirstTry = false,
                profileId = null,
            )
            dao.insertResult(legacy)
            dao.insertResult(legacy.copy(profileId = "A", score = 4))
            dao.insertResult(legacy.copy(profileId = "A", score = 2))
            assertNull(dao.getPassagesByLanguage("FR", "B").first().single().bestScore)
            dao.insertResult(legacy.copy(profileId = "B", score = 1))
            assertEquals(4, dao.getPassagesByLanguage("FR", "A").first().single().bestScore)
            assertEquals(1, dao.getBestResultForPassage("fable", "B")?.score)
            assertEquals(1, dao.getAllResults("B").first().size)
            assertEquals(listOf("fable"), dao.getPassedPassageIds("A", 1, "FR", 0.7f))
            assertEquals(emptyList<String>(), dao.getPassedPassageIds("B", 1, "FR", 0.7f))
            db.profileDao().delete("A")
            assertNull(dao.getBestResultForPassage("fable", "A"))
            assertEquals(1, dao.getAllResults("B").first().size)
        } finally {
            db.close()
        }
    }
}
