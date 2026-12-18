package com.studybuddy.core.data.repository

import com.studybuddy.core.data.backup.CsvExporter
import com.studybuddy.core.data.backup.CsvImporter
import com.studybuddy.core.data.db.StudyBuddyDatabase
import com.studybuddy.core.data.db.dao.DicteeDao
import com.studybuddy.core.data.db.dao.PlanDao
import com.studybuddy.core.data.db.entity.DicteeListEntity
import com.studybuddy.core.data.db.entity.DicteeWordEntity
import com.studybuddy.core.data.db.entity.PlanActivityEntity
import com.studybuddy.core.data.db.entity.PlanTaskEntity
import com.studybuddy.core.data.network.BundledDicteeList
import com.studybuddy.core.domain.model.frenchSpellingClue
import com.studybuddy.core.domain.model.frenchSpellingPrompt
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Instant
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class FrenchWorkbookTest {
    @Test
    fun `all workbook units are complete and have spoken and written prompts`() {
        val raw = File("src/main/res/raw/dictee_fr_default.json").readText()
        val units = Json.decodeFromString<List<BundledDicteeList>>(raw)
        val numbers = listOf(
            "1.1", "1.2", "1.3", "1.4", "2.1", "2.2", "2.3", "2.4", "3.1", "3.2",
            "3.3", "3.4", "3.5", "4.1", "4.2", "4.3", "4.4", "4.5", "5.1",
            "5.2", "5.3", "5.4", "5.5", "6.1", "6.2", "6.3", "6.4", "6.5",
        )
        assertEquals(numbers, units.map { it.unit })
        assertEquals(numbers.map { "fr_dictee_unite_" + it.replace('.', '_') }, units.map { it.id })
        assertEquals(numbers.map { "Unité $it" }, units.map { it.title.substringBefore(" ·") })
        assertTrue(units.all { it.language == "fr" })
        assertEquals(
            listOf(
                16, 15, 15, 16, 22, 19, 17, 15, 17, 21, 19, 17, 23, 18, 18, 18, 15, 19, 16,
                16, 15, 18, 23, 21, 19, 17, 19, 19,
            ),
            units.map { it.words.size },
        )
        val words = units.flatMap { it.words }
        assertEquals(503, words.size)
        assertEquals(484, words.distinct().size)
        assertTrue(units.all { it.words.distinct().size == it.words.size })
        val earlier = units.take(10).flatMap { it.words }.toSet()
        val review = units.single { it.unit == "3.5" }.words.intersect(earlier)
        assertEquals(setOf("hôpital", "brutal", "brutale", "vieux"), review)
        val previousWords = units.take(15).flatMap { it.words }.toSet()
        assertEquals(
            setOf("mauvais", "mauvaise", "joyeux"),
            units.subList(15, 19).flatMap {
                it.words
            }.intersect(previousWords),
        )
        val middle = units.filter { it.unit in setOf("5.2", "5.3") }.flatMap { it.words }
        assertEquals(
            setOf("enfant", "bientôt", "demain", "lendemain"),
            middle.intersect(units.take(19).flatMap { it.words }.toSet()),
        )
        assertTrue(middle.containsAll(listOf("après-midi", "avant-midi", "aujourd’hui", "dès que", "mais")))
        val additions = units.filter { it.unit in "5.4".."6.3" }.flatMap { it.words }
        assertEquals(
            setOf("amoureux", "mort", "morte", "dur", "dure", "année", "congé", "marcher"),
            additions.intersect(units.take(19).flatMap { it.words }.toSet()),
        )
        assertTrue(units.single { it.unit == "6.4" }.words.containsAll(listOf("lèvre", "lièvre", "jeter", "rappeler")))
        assertTrue(units.single { it.unit == "6.5" }.words.containsAll(listOf("août", "bas", "basse", "vacances")))
        assertTrue(
            words.containsAll(
                listOf("d’abord", "quelqu’un", "quelqu’une", "quelques-uns", "quelques-unes", "sans que"),
            ),
        )
        assertTrue(words.containsAll(listOf("boîte", "clé", "moi", "mois", "quel", "quelle", "quels", "quelles")))
        for (word in words.distinct()) {
            val clues = (0..2).map { turn ->
                val clue = requireNotNull(frenchSpellingClue(word, turn)) { word }
                assertTrue(clue.contains("___"), word)
                assertTrue(frenchSpellingPrompt(word, turn).startsWith(clue.replace("___", word)), word)
                clue
            }
            assertEquals(3, clues.distinct().size, word)
        }
    }

    @Test
    fun `successive workbook imports keep review words and add only the missing lists`() = runTest {
        val units = Json.decodeFromString<List<BundledDicteeList>>(
            File("src/main/res/raw/dictee_fr_default.json").readText(),
        )
        fun asCsv(selected: List<BundledDicteeList>) = buildString {
            appendLine("List,Language,Word")
            for (unit in selected) {
                val title = if (',' in unit.title) "\"${unit.title}\"" else unit.title
                for (word in unit.words) appendLine("$title,fr,$word")
            }
        }
        val csv = asCsv(units)
        val db = mockk<StudyBuddyDatabase>()
        val dao = mockk<DicteeDao>(relaxed = true)
        val lists = mutableListOf(DicteeListEntity("fr_dictee_01", "child", "Old", "fr", 1, 1))
        val words = mutableListOf(DicteeWordEntity("old", "fr_dictee_01", "campagne"))
        every { db.dicteeDao() } returns dao
        coEvery { dao.getAllLists() } answers { lists.toList() }
        coEvery { dao.getAllWords() } answers { words.toList() }
        coEvery { dao.insertList(capture(lists)) } returns Unit
        coEvery { dao.insertWord(capture(words)) } returns Unit
        val importer = CsvImporter(db)
        val firstBatch = csv.lineSequence().take(85).joinToString("\n")
        assertEquals(84, importer.importWordLists(firstBatch, "child"))
        val throughUnit32 = csv.lineSequence().take(174).joinToString("\n")
        assertEquals(89, importer.importWordLists(throughUnit32, "child"))
        val throughUnit42 = csv.lineSequence().take(269).joinToString("\n")
        assertEquals(95, importer.importWordLists(throughUnit42, "child"))
        val throughUnit51 = csv.lineSequence().take(337).joinToString("\n")
        assertEquals(68, importer.importWordLists(throughUnit51, "child"))
        val build275 = units.filterNot { it.unit in setOf("5.2", "5.3") }
        val build274 = build275.filterNot { it.unit in "5.4".."6.3" }
        assertEquals(38, importer.importWordLists(asCsv(build274), "child"))
        assertEquals(98, importer.importWordLists(asCsv(build275), "child"))
        assertEquals(31, importer.importWordLists(csv, "child"))
        assertEquals(0, importer.importWordLists(csv, "child"))
        assertEquals(units.map { it.title }.sorted(), lists.drop(1).map { it.title }.sorted())
        val exported = CsvExporter(db).exportWordLists("child")
        assertTrue("campagne" !in exported)
        assertEquals(503, exported.lines().count { it.endsWith(",false,0,0") })
    }

    @Test
    fun `old homework still earns credit without locking a child to a retired list`() = runTest {
        val dao = mockk<PlanDao>()
        val repo = LocalParentPlanRepository(dao)
        val old = PlanTaskEntity("old", "child", 1, "DICTEE", 2, 0, "fr_dictee_17_child")
        val personal = old.copy(id = "custom", dayOfWeek = 2, assignment = "personal")
        val current = old.copy(id = "new", dayOfWeek = 3, assignment = "fr_dictee_unite_1_4_child")
        every { dao.getPlan("child") } returns flowOf(listOf(old, personal, current))
        val tasks = repo.getPlan("child").first()
        assertEquals(2, tasks.first().targetCount)
        assertEquals(listOf(null, personal.assignment, current.assignment), tasks.map { it.assignment })
        val row = PlanActivityEntity("a", "child", "DICTEE", 1, old.assignment, 3, 4, """["prince"]""")
        every { dao.getActivities("child", 0L, 10L) } returns flowOf(
            listOf(row, row.copy(id = "b", assignment = "personal", review = """["chat"]""")),
        )
        val history = repo.getPractice(
            "child",
            Instant.fromEpochMilliseconds(0),
            Instant.fromEpochMilliseconds(10),
        ).first()
        assertTrue(history.first().eligible)
        assertEquals(3, history.first().correct)
        assertTrue(history.first().review.isEmpty())
        assertEquals(listOf("chat"), history.last().review)
    }
}
