package com.studybuddy.feature.math.tables.drill

import com.studybuddy.core.domain.model.mathfacts.MathFact
import com.studybuddy.core.domain.model.mathfacts.MathFactsRoster
import kotlin.random.Random
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class FactBoardTest {
    @Test
    fun `all tables including times one and ten build from their previous row`() {
        MathFactsRoster.all.forEach { fact ->
            val initial = FactBoard.start(fact, division = false)
            assertEquals(fact.prompt, initial.prompt)
            assertEquals(fact.hintNeighbor?.product ?: 0, initial.placed)
            assertFalse(initial.complete)
            val built = initial.addRow()
            assertEquals(fact.product, built.placed)
            assertTrue(built.complete)
            assertEquals(built, built.addRow())
            val cleared = built.copy(rows = 0)
            assertEquals(0, cleared.placed)
            assertEquals(fact.table, cleared.addRow().placed)
        }
    }

    @Test
    fun `repeated misses switch strategies and never start with an answer`() {
        MathFactsRoster.all.forEach { fact ->
            val board = FactBoard.start(fact, division = false, recurring = true)
            assertEquals(if (fact.multiplicand > 5) 5 else 0, board.rows)
            assertFalse(board.complete)
        }
        assertEquals(35, FactBoard.start(MathFact(7, 8), false, recurring = true).placed)
    }

    @Test
    fun `sharing awards one treat per pet per turn without changing the total`() {
        MathFactsRoster.all.forEach { fact ->
            var board = FactBoard.start(fact, division = true)
            assertEquals(fact.divisionPrompt, board.prompt)
            assertEquals(fact.product, board.left)
            repeat(fact.multiplicand) { count ->
                assertFalse(board.complete)
                val next = board.addRow()
                assertEquals(count + 1, next.rows)
                assertEquals(fact.table, board.left - next.left)
                assertEquals(fact.product, next.left + next.placed)
                board = next
            }
            assertTrue(board.complete)
            assertEquals(0, board.left)
            assertEquals(board, board.addRow())
        }
    }

    @Test
    fun `every teaching set mixes correct and incorrect guesses`() {
        repeat(10) { seed ->
            val deck = buddyDeck(Random(seed))
            assertEquals(listOf(-1, 0, 0, 1), deck.sorted())
        }
    }

    @Test
    fun `a child can agree with a true statement and must fix an incorrect one`() {
        for (fact in MathFactsRoster.all) {
            for (division in listOf(true, false)) {
                val correct = BuddyGuess(fact, division, 0)
                val answer = if (division) fact.multiplicand else fact.product
                assertTrue(correct.check(""))
                assertEquals(answer, correct.proposal)
                assertFalse(correct.check("0"))
                for (shift in listOf(-1, 1)) {
                    val wrong = BuddyGuess(fact, division, shift)
                    assertFalse(wrong.check(""))
                    assertFalse(wrong.check(wrong.proposal.toString()))
                    assertTrue(wrong.check(answer.toString()))
                    val step = if (division) 1 else fact.table
                    assertTrue(wrong.proposal in step..10 * step)
                    assertEquals(step, kotlin.math.abs(answer - wrong.proposal))
                }
            }
        }
    }
}
