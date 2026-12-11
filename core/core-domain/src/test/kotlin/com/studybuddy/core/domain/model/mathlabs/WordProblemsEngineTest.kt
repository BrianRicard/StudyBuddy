package com.studybuddy.core.domain.model.mathlabs

import kotlin.random.Random
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class WordProblemsEngineTest {

    @Test
    fun `generates valid trilingual problems across all five problem kinds`() {
        val rng = Random(42)
        WordProblemKind.entries.forEach { kind ->
            repeat(10) { idx ->
                val problem = WordProblemsEngine.generateProblem(kind, idx, rng)
                assertTrue(problem.storyEn.isNotBlank())
                assertTrue(problem.storyFr.isNotBlank())
                assertTrue(problem.storyDe.isNotBlank())
                assertTrue(problem.unitFor("en").isNotBlank())
                assertTrue(problem.unitFor("fr").isNotBlank())
                assertTrue(problem.unitFor("de").isNotBlank())
                assertTrue(problem.correctAnswer > 0)
                assertEquals(4, problem.options.size)
                assertEquals(4, problem.options.toSet().size)
                assertTrue(problem.correctAnswer in problem.options)
                assertTrue(problem.barModel.segments.isNotEmpty())
                assertTrue(problem.equationHint.contains(problem.correctAnswer.toString()))
            }
        }
    }

    @Test
    fun `generateSession returns requested count with diverse kinds`() {
        val session = WordProblemsEngine.generateSession(count = 10, random = Random(7))
        assertEquals(10, session.size)
        assertTrue(session.map { it.kind }.toSet().size >= 4)
    }
}
