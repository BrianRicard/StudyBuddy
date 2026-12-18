package com.studybuddy.core.data.repository

import com.studybuddy.core.data.db.dao.DicteeDao
import com.studybuddy.core.data.db.entity.DicteeListEntity
import com.studybuddy.core.data.network.BundledDicteeList
import com.studybuddy.core.data.network.BundledDicteeListLoader
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Regression tests for the restore-then-seed data-loss bug: seeding bundled
 * lists must never touch list ids that already exist. The DAO inserts use
 * ON CONFLICT REPLACE with stable bundled ids, and the words' CASCADE meant a
 * re-seed over restored data silently wiped every restored word.
 */
class LocalDicteeRepositorySeedTest {

    private val dao: DicteeDao = mockk(relaxed = true)
    private val loader: BundledDicteeListLoader = mockk()
    private val repository = LocalDicteeRepository(dao, loader)

    private fun bundled(
        id: String,
        vararg words: String,
    ) = BundledDicteeList(id = id, unit = "1.1", title = "Test", language = "fr", words = words.toList())

    private fun existingList(id: String) = DicteeListEntity(
        id = id,
        profileId = "default",
        title = "Restored",
        language = "fr",
        createdAt = 0,
        updatedAt = 0,
    )

    @Test
    fun `seeding skips bundled lists that already exist`() = runTest {
        every { loader.loadFrenchLists() } returns listOf(
            bundled("fr_dictee_unite_1_1", "chat", "chien"),
            bundled("fr_dictee_unite_1_2", "maison"),
        )
        // fr_dictee_unite_1_1 was restored from a backup and must survive untouched.
        coEvery { dao.getAllLists() } returns listOf(existingList("fr_dictee_unite_1_1"))

        val insertedLists = mutableListOf<DicteeListEntity>()
        val listSlot = slot<DicteeListEntity>()
        coEvery { dao.installUnit(capture(listSlot), any()) } answers { insertedLists += listSlot.captured }

        repository.seedDefaultLists("default")

        assertEquals(listOf("fr_dictee_unite_1_2"), insertedLists.map { it.id })
        // Only the new list's single word is inserted — nothing for fr_dictee_unite_1_1.
        coVerify(exactly = 1) { dao.installUnit(any(), match { it.single().word == "maison" }) }
    }

    @Test
    fun `upgrading from the first workbook adds only missing units`() = runTest {
        verifyWorkbookUpgrade(installed = 5)
    }

    @Test
    fun `upgrading from build 271 adds missing units including review words`() = runTest {
        verifyWorkbookUpgrade(installed = 10)
    }

    @Test
    fun `upgrading from build 272 appends the remaining workbook units`() = runTest {
        verifyWorkbookUpgrade(installed = 15)
    }

    @Test
    fun `upgrading from build 273 adds only the supplied units`() = runTest {
        verifyWorkbookUpgrade(installed = 19)
    }

    @Test
    fun `build 274 already has the final two units and fills only the seven gaps`() = runTest {
        verifyWorkbookUpgrade(installed = 19, extraUnits = setOf("6.4", "6.5"))
    }

    @Test
    fun `build 275 inserts 5_2 and 5_3 without replacing later units`() = runTest {
        verifyWorkbookUpgrade(installed = 19, extraUnits = setOf("5.4", "5.5", "6.1", "6.2", "6.3", "6.4", "6.5"))
    }

    private suspend fun verifyWorkbookUpgrade(
        installed: Int,
        extraUnits: Set<String> = emptySet(),
    ) {
        val raw = File("src/main/res/raw/dictee_fr_default.json").readText()
        val units = Json.decodeFromString<List<BundledDicteeList>>(raw)
        every { loader.loadFrenchLists() } returns units
        val existing = units.take(installed) + units.filter { it.unit in extraUnits }
        val previous = existing.map { existingList("${it.id}_child").copy(profileId = "child") }
        coEvery { dao.getAllLists() } returns previous + existingList("personal").copy(profileId = "child")

        repository.seedDefaultLists("child")

        coVerify(exactly = units.size - existing.size) { dao.installUnit(any(), any()) }
        for (unit in units - existing.toSet()) {
            coVerify(exactly = 1) {
                dao.installUnit(
                    match { it.id == "${unit.id}_child" && it.profileId == "child" },
                    match { words -> words.map { it.word } == unit.words },
                )
            }
        }
        coVerify(exactly = 0) { dao.deleteList(any()) }
    }

    @Test
    fun `seeding an empty database inserts everything`() = runTest {
        every { loader.loadFrenchLists() } returns listOf(
            bundled("fr_dictee_unite_1_1", "chat", "chien"),
            bundled("fr_dictee_unite_1_2", "maison"),
        )
        coEvery { dao.getAllLists() } returns emptyList()

        repository.seedDefaultLists("default")

        coVerify(exactly = 2) { dao.installUnit(any(), any()) }
        coVerify { dao.installUnit(any(), match { words -> words.map { it.word } == listOf("chat", "chien") }) }
        coVerify { dao.installUnit(any(), match { words -> words.map { it.word } == listOf("maison") }) }
    }

    @Test
    fun `a sibling gets their own starter words without touching the original list`() = runTest {
        every { loader.loadFrenchLists() } returns listOf(bundled("fr_dictee_unite_1_1", "chat"))
        val original = existingList("fr_dictee_unite_1_1")
        coEvery { dao.getAllLists() } returns listOf(original)

        val inserted = slot<DicteeListEntity>()
        coEvery { dao.installUnit(capture(inserted), any()) } returns Unit
        repository.seedDefaultLists("sibling")
        val sibling = inserted.captured
        assertEquals("sibling", sibling.profileId)
        assertTrue(sibling.id.startsWith("fr_dictee_") && sibling.id != original.id)
        coEvery { dao.getAllLists() } returns listOf(original, sibling)
        repository.seedDefaultLists("sibling")

        coVerify(exactly = 1) { dao.installUnit(any(), any()) }
        coVerify(exactly = 1) {
            dao.installUnit(sibling, match { it.single().listId == sibling.id && it.single().word == "chat" })
        }
    }

    @Test
    fun `re-running the seed is a no-op once everything exists`() = runTest {
        every { loader.loadFrenchLists() } returns listOf(bundled("fr_dictee_unite_1_1", "chat"))
        coEvery { dao.getAllLists() } returns listOf(existingList("fr_dictee_unite_1_1"))

        repository.seedDefaultLists("default")

        coVerify(exactly = 0) { dao.installUnit(any(), any()) }
        coVerify(exactly = 0) { dao.insertWord(any()) }
        coVerify(exactly = 0) { dao.deleteList(any()) }
    }

    @Test
    fun `retire just the original French units without discarding child data`() = runTest {
        val legacy = (1..17).map { existingList("fr_dictee_" + it.toString().padStart(2, '0')) }
        val scoped = legacy.map { it.copy(id = it.id + "_default") }
        val kept = listOf(
            existingList("custom"),
            existingList("fr_dictee_02_edited"),
            existingList("fr_dictee_18"),
            existingList("fr_dictee_05_default").copy(language = "de"),
            existingList("fr_dictee_unite_1_1"),
        )
        val newBatch = existingList("fr_dictee_unite_2_2")
        every { dao.getListsForProfile("default") } returns flowOf(
            legacy + scoped.filterNot { it.id == "fr_dictee_05_default" } + newBatch + kept,
        )
        every { dao.getWordCount(any()) } returns flowOf(4)
        every { dao.getMasteredCount(any()) } returns flowOf(2)
        every { dao.getList("fr_dictee_01") } returns flowOf(legacy.first())
        assertEquals((kept + newBatch).map { it.id }, repository.getListsForProfile("default").first().map { it.id })
        assertEquals(null, repository.getList("fr_dictee_01").first())
        coVerify(exactly = 0) { dao.deleteList(any()) }
    }
}
