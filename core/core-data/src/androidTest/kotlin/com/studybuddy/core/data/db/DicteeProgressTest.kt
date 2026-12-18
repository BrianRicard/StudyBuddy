package com.studybuddy.core.data.db

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.studybuddy.core.data.db.entity.DicteeListEntity
import com.studybuddy.core.data.db.entity.DicteeWordEntity
import com.studybuddy.core.data.db.entity.ProfileEntity
import com.studybuddy.core.data.network.BundledDicteeListLoader
import com.studybuddy.core.data.repository.LocalDicteeRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DicteeProgressTest {
    @Test
    fun retryKeepsTheMissAndOnlyTheWordsOwnerCanRecordProgress() = runTest {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, StudyBuddyDatabase::class.java).build()
        try {
            for (child in listOf("A", "B")) {
                db.profileDao().insert(ProfileEntity(id = child, name = child, createdAt = 1, updatedAt = 1))
            }
            val dao = db.dicteeDao()
            dao.insertList(DicteeListEntity("list", "A", "Unité 14", "fr-CA", 1, 1))
            dao.insertWord(DicteeWordEntity("word", "list", "leurs"))
            val repository = LocalDicteeRepository(dao, BundledDicteeListLoader(context))
            repository.recordAttempt("A", "word", false)
            repository.recordAttempt("A", "word", true)
            repository.recordAttempt("B", "word", true)
            val updated = requireNotNull(dao.findOwnedWord("A", "word"))
            assertEquals(2, updated.attempts)
            assertEquals(1, updated.correctCount)
            assertFalse(updated.mastered)
            assertNull(dao.findOwnedWord("B", "word"))
            for ((id, attempts, hits) in listOf(Triple("hit", 1, 1), Triple("miss", 2, 1), Triple("solid", 5, 4))) {
                dao.insertWord(DicteeWordEntity(id, "list", id, mastered = true, attempts, hits))
            }
            assertEquals(1, dao.getMasteredCount("list").first())
            assertEquals(1, repository.getList("list").first()?.masteredCount)
            assertEquals(
                listOf("solid"),
                repository.getWordsForList("list").first().filter { it.mastered }.map { it.id },
            )
            dao.deleteList("list")
            repository.recordAttempt("A", "word", true)
            assertNull(dao.findOwnedWord("A", "word"))
        } finally {
            db.close()
        }
    }
}
