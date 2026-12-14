package com.studybuddy.core.domain.model.mathfacts

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

class MathFactsRosterTest {

    @Test
    fun `the roster covers tables 2 to 20 and multipliers 1 to 20`() {
        assertEquals(380, MathFactsRoster.all.size)
        assertEquals((2..20).toList(), MathFactsRoster.tables)
        assertEquals(MathFactsRoster.all.size, MathFactsRoster.all.toSet().size)
        assertTrue(MathFactsRoster.all.all { it.multiplicand in 1..20 })
    }

    @Test
    fun `facts are introduced table-major`() {
        // All of the table de 2 comes before anything from the table de 3.
        assertEquals(List(20) { 2 }, MathFactsRoster.all.take(20).map { it.table })
        assertEquals((1..20).toList(), MathFactsRoster.all.take(20).map { it.multiplicand })
        assertEquals(3, MathFactsRoster.all[20].table)
    }

    @Test
    fun `factsOf returns the full recited table in order`() {
        val sept = MathFactsRoster.factsOf(7)
        assertEquals(20, sept.size)
        assertEquals((1..20).toList(), sept.map { it.multiplicand })
        assertTrue(MathFactsRoster.factsOf(21).isEmpty())
    }

    @ParameterizedTest
    @CsvSource(
        "7, 8, 56",
        "9, 9, 81",
        "2, 1, 2",
        "6, 10, 60",
        "13, 17, 221",
        "20, 20, 400",
    )
    fun `products and prompts are consistent`(
        table: Int,
        multiplicand: Int,
        product: Int,
    ) {
        val fact = MathFact(table, multiplicand)
        assertEquals(product, fact.product)
        assertEquals("$product ÷ $table", fact.divisionPrompt)
        assertEquals("$table × $multiplicand", fact.prompt)
        assertEquals("$table fois $multiplicand", fact.spokenPrompt)
    }

    @Test
    fun `the strategy hint is the previous fact of the same table`() {
        assertEquals(MathFact(7, 7), MathFact(7, 8).hintNeighbor)
        assertEquals(49, MathFact(7, 8).hintNeighbor?.product)
        // ×1 has no smaller neighbor.
        assertNull(MathFact(7, 1).hintNeighbor)
    }

    @Test
    fun `validity covers exactly the roster`() {
        assertTrue(MathFactsRoster.all.all { MathFactsRoster.isValid(it) })
        assertFalse(MathFactsRoster.isValid(MathFact(1, 5)))
        assertFalse(MathFactsRoster.isValid(MathFact(21, 5)))
        assertFalse(MathFactsRoster.isValid(MathFact(7, 0)))
        assertFalse(MathFactsRoster.isValid(MathFact(7, 21)))
    }
}
