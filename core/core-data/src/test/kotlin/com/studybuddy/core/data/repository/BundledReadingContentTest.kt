package com.studybuddy.core.data.repository

import com.studybuddy.core.data.db.dao.PassageWithProgress
import com.studybuddy.core.data.db.dao.ReadingDao
import com.studybuddy.core.data.db.entity.ReadingPassageEntity
import com.studybuddy.core.data.db.entity.ReadingQuestionEntity
import com.studybuddy.core.data.network.BundledReadingContent
import com.studybuddy.core.data.network.ReadingContentLoader
import com.studybuddy.core.domain.model.ReadingPassage
import com.studybuddy.core.domain.model.ReadingQuestionType
import com.studybuddy.core.domain.repository.ActiveProfileProvider
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import java.io.File
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class BundledReadingContentTest {
    private fun content(language: String): BundledReadingContent {
        val file = generateSequence(File("").absoluteFile) { it.parentFile }
            .map { it.resolve("app/src/main/assets/reading/$language.json") }
            .first { it.isFile }
        return Json.decodeFromString(file.readText())
    }

    @Test
    fun `every bundled answer is available and every evidence index points to a sentence`() {
        for (language in listOf("en", "fr", "de")) {
            content(language).passages.forEach { passage ->
                val sentences = ReadingPassage.splitSentences(passage.passage)
                passage.questions.forEach { question ->
                    val label = "${passage.title} — ${question.questionText}"
                    assertTrue(question.evidenceSentenceIndex in sentences.indices, label)
                    when (ReadingQuestionType.valueOf(question.type)) {
                        ReadingQuestionType.TRUE_FALSE ->
                            assertTrue(question.correctAnswer in listOf("true", "false"), label)
                        ReadingQuestionType.MULTIPLE_CHOICE ->
                            assertTrue(question.correctAnswer.toInt() in question.options.orEmpty().indices, label)
                        ReadingQuestionType.FIND_IN_TEXT ->
                            assertEquals(question.evidenceSentenceIndex, question.correctAnswer.toInt(), label)
                    }
                }
            }
        }
    }

    @Test
    fun `the fox question asks about the voice and selects the matching compliment`() {
        val passage = content("fr").passages.single { it.id == "fr_t2_animals_01" }
        val question = passage.questions.single { it.type == "FIND_IN_TEXT" }
        val answer = ReadingPassage.splitSentences(passage.passage)[question.correctAnswer.toInt()]
        assertTrue("voix" in question.questionText)
        assertEquals("Ta voix doit être magnifique.", answer)
    }

    @Test
    fun `existing installs get corrected answers without rewriting unrelated passages`() = runTest {
        val loader = mockk<ReadingContentLoader>()
        val dao = mockk<ReadingDao>()
        val repository = LocalReadingRepository(dao, loader, ActiveProfileProvider.Default)
        val content = content("en")
        val cached = mutableMapOf<String, PassageWithProgress>()
        val writes = mutableListOf<String>()
        every { loader.loadPassages("EN") } returns content
        every { dao.getPassagesByLanguage("EN", any()) } answers { flowOf(cached.values.toList()) }
        coEvery { dao.insertPassagesWithQuestions(any(), any()) } coAnswers {
            val questions = secondArg<List<ReadingQuestionEntity>>()
            firstArg<List<ReadingPassageEntity>>().forEach { passage ->
                writes += passage.id
                cached[passage.id] = PassageWithProgress(
                    passage, questions.filter { it.passageId == passage.id }, bestScore = 2, bestTotal = 4,
                )
            }
        }
        repository.loadContentIfNeeded("EN")
        val id = "en_t2_nature_01"
        val row = cached.getValue(id)
        cached[id] = row.copy(
            questions = row.questions.map {
                if (it.type == "FIND_IN_TEXT") it.copy(correctAnswer = "9", evidenceSentenceIndex = 9) else it
            },
        )
        writes.clear()

        repository.loadContentIfNeeded("EN")
        repository.loadContentIfNeeded("EN")
        assertEquals(listOf(id), writes)
        val question = cached.getValue(id).questions.single { it.type == "FIND_IN_TEXT" }
        assertEquals("8", question.correctAnswer)
        assertEquals("Kindness works better than force.", ReadingPassage.splitSentences(row.passage.passage)[8])
    }
}
