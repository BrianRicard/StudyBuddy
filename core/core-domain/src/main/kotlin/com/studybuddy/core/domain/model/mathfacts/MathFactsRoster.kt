package com.studybuddy.core.domain.model.mathfacts

/** Tables 2 through 20, each with multipliers 1 through 20, for 380 ordered facts. */
object MathFactsRoster {

    const val FIRST_TABLE = 2
    const val LAST_TABLE = 20
    const val FIRST_MULTIPLICAND = 1
    const val LAST_MULTIPLICAND = 20

    /** All tables covered by the garden, in teaching order. */
    val tables: List<Int> = (FIRST_TABLE..LAST_TABLE).toList()

    /**
     * Every fact, table-major (all of table 2 before table 3, …) — the order
     * new cards are introduced in Révision.
     */
    val all: List<MathFact> = tables.flatMap { table ->
        (FIRST_MULTIPLICAND..LAST_MULTIPLICAND).map { multiplicand ->
            MathFact(table, multiplicand)
        }
    }

    /** Every fact of one [table], or empty when the table is not in the garden. */
    fun factsOf(table: Int): List<MathFact> = all.filter { it.table == table }

    fun isValid(fact: MathFact): Boolean = fact.table in FIRST_TABLE..LAST_TABLE &&
        fact.multiplicand in FIRST_MULTIPLICAND..LAST_MULTIPLICAND
}
