package com.studybuddy.feature.math.tables.drill

import com.studybuddy.core.domain.model.mathfacts.MathFact
import com.studybuddy.core.domain.model.mathfacts.MathFactsRoster

/**
 * One gesture places a row of stars or gives one snack to each pet.
 * This model has no path to the drill's input, score, or homework ledger.
 */
internal data class FactBoard(
    val fact: MathFact,
    val division: Boolean,
    val rows: Int,
) {
    init {
        require(MathFactsRoster.isValid(fact))
        require(rows in 0..fact.multiplicand)
    }

    val placed get() = fact.table * rows
    val left get() = fact.product - placed
    val complete get() = left == 0
    val prompt get() = if (division) fact.divisionPrompt else fact.prompt

    fun addRow() = if (complete) this else copy(rows = rows + 1)

    companion object {
        fun start(fact: MathFact, division: Boolean, recurring: Boolean = false): FactBoard {
            val rows = when {
                division -> 0
                // Change tactics on a recurring miss. Anchor at five for
                // larger factors, or count up from an empty board.
                recurring -> if (fact.multiplicand > 5) 5 else 0
                else -> fact.multiplicand - 1
            }
            return FactBoard(fact, division, rows)
        }
    }
}
