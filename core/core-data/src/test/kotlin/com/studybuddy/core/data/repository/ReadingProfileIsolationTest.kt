package com.studybuddy.core.data.repository

import app.cash.turbine.test
import com.studybuddy.core.data.db.dao.PassageWithProgress
import com.studybuddy.core.data.db.dao.ReadingDao
import com.studybuddy.core.data.db.entity.ReadingPassageEntity
import com.studybuddy.core.data.db.entity.ReadingResultEntity
import com.studybuddy.core.domain.repository.ActiveProfileProvider
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class ReadingProfileIsolationTest {
    private val profile = MutableStateFlow("A")
    private val profiles = object : ActiveProfileProvider {
        override fun observeActiveProfileId() = profile
    }
    private val dao = mockk<ReadingDao>()
    private val repository = LocalReadingRepository(dao, mockk(), profiles)
    private val fable = ReadingPassageEntity("fable", "FR", 1, "ANIMALS", "Le renard", "Un renard.", 2, "BUILTIN", null)

    @Test
    fun `a live reading list switches children even if their study languages match`() = runTest {
        val first = MutableStateFlow(listOf(PassageWithProgress(fable, emptyList(), 4, 5)))
        val second = MutableStateFlow(listOf(PassageWithProgress(fable, emptyList(), null, null)))
        every { dao.getPassagesByLanguage("FR", "A") } returns first
        every { dao.getPassagesByLanguage("FR", "B") } returns second
        repository.getPassagesByLanguage("fr").test {
            assertEquals(4, awaitItem().single().bestScore)
            profile.value = "B"
            assertNull(awaitItem().single().bestScore)
            first.value = listOf(PassageWithProgress(fable, emptyList(), 5, 5))
            second.value = listOf(PassageWithProgress(fable, emptyList(), 1, 5))
            assertEquals(1, awaitItem().single().bestScore)
            profile.value = "A"
            assertEquals(5, awaitItem().single().bestScore)
        }
    }

    @Test
    fun `detail and trophy history use the intended profile`() = runTest {
        val result = ReadingResultEntity(1, "fable", 3, 5, 20, 60, 20, 1, false, "A")
        coEvery { dao.getPassageById("fable") } returns fable
        coEvery { dao.getQuestionsForPassage("fable") } returns emptyList()
        coEvery { dao.getBestResultForPassage("fable", "A") } returns result
        coEvery { dao.getBestResultForPassage("fable", "B") } returns null
        every { dao.getAllResults("A") } returns flowOf(listOf(result))
        every { dao.getAllResults("B") } returns flowOf(emptyList())

        assertEquals(3, repository.getPassageById("fable")?.bestScore)
        profile.value = "B"
        assertNull(repository.getPassageById("fable")?.bestScore)
        assertNull(repository.getBestResult("fable"))
        assertEquals(0, repository.getAllResults("B").first().size)
        assertEquals("A", repository.getAllResults("A").first().single().profileId)
    }
}
