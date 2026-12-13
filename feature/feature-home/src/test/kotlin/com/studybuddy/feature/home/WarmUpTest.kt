package com.studybuddy.feature.home

import com.studybuddy.core.domain.model.DailyHomework
import com.studybuddy.core.domain.model.HomeworkProgress
import com.studybuddy.core.domain.model.LearningMode.DICTEE
import com.studybuddy.core.domain.model.LearningMode.TABLES
import com.studybuddy.core.domain.model.PracticePick
import com.studybuddy.core.domain.model.PracticeSession
import com.studybuddy.core.domain.model.mathfacts.MathFactsRoster
import com.studybuddy.core.domain.model.warmUp
import kotlinx.datetime.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class WarmUpTest {
    private val plan = DailyHomework(
        LocalDate(2026, 12, 13),
        HomeworkProgress(0, 1, "home"),
        HomeworkProgress(1, 2, "7"),
    )
    private val sessions = listOf(
        PracticeSession(DICTEE, "other", 0, 3, listOf("chat"), true),
        PracticeSession(DICTEE, "home", 2, 5, listOf("école", "maison", "porte"), true),
        PracticeSession(TABLES, "8", 1, 10, listOf("8 × 9"), true),
        PracticeSession(TABLES, "7", 5, 10, listOf("7 × 8", "7 × 6", "7 × 7"), true),
    )

    @Test
    fun `alternate matching prompts only for unfinished assignments with two per subject`() {
        assertEquals(listOf("école", "7 × 8", "maison", "7 × 6"), plan.warmUp(sessions).map { it.prompt })
        val one = plan.copy(tables = plan.tables.copy(done = 2))
        assertEquals(listOf("école", "maison"), one.warmUp(sessions).map { it.prompt })
        assertTrue(one.copy(dictee = HomeworkProgress(0, 0)).warmUp(sessions).isEmpty())
        assertTrue(plan.warmUp(emptyList()).isEmpty())
        assertTrue(plan.warmUp(listOf(PracticeSession(DICTEE, "home", 0, 1, listOf("..."), true))).isEmpty())
    }

    @Test
    fun `word recall respects accents and can hide doubled letters`() {
        val school = PracticePick("E\u0301cole", 1, null).question()
        assertEquals("□cole", school.prompt)
        assertEquals("é", school.answer)
        assertEquals("école", school.solution)
        val word = PracticePick("pomme", 2, null).question()
        assertEquals("pom□e", word.prompt)
        for (card in listOf(word, school)) {
            assertTrue(card.studyFirst)
            assertEquals(3, card.options.distinct().size)
            assertEquals(1, card.options.count { it == card.answer })
        }
    }

    @Test
    fun `every known fact including inverse ones has exactly one valid choice`() {
        for (fact in MathFactsRoster.all) {
            for ((prompt, correct) in listOf(fact.prompt to fact.product, fact.divisionPrompt to fact.multiplicand)) {
                val session = PracticeSession(TABLES, "7", 0, 1, listOf(prompt), true)
                val card = plan.warmUp(listOf(session)).single().question()
                assertEquals(false, card.studyFirst)
                assertEquals("$correct", card.answer)
                assertEquals(1, card.options.count { it == card.answer })
                assertEquals(3, card.options.distinct().size)
            }
        }
    }
}
