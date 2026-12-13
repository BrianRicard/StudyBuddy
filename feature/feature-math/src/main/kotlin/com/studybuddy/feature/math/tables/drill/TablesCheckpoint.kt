package com.studybuddy.feature.math.tables.drill

import com.studybuddy.core.domain.model.mathfacts.FactDrillStyle
import com.studybuddy.core.domain.model.mathfacts.MathFact
import com.studybuddy.core.domain.model.mathfacts.MathFactsRoster
import com.studybuddy.core.domain.model.mathfacts.TablesCard
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Store the actual draw, including requeued cards, rather than drawing a new deck on return. */
@Serializable
internal data class TablesCheckpoint(
    val cards: List<Card>,
    val planned: Int,
    val index: Int,
    val input: String,
    val wrong: Int,
    val resolvedPoints: Int?,
    val combo: Int,
    val paused: Boolean,
    val points: Int,
    val firstTry: Int,
    val growths: List<Growth>,
    val mistakes: List<String>,
) {
    @Serializable
    data class Card(val table: Int, val factor: Int, val box: Int, val fresh: Boolean, val division: Boolean)

    @Serializable
    data class Growth(val table: Int, val factor: Int, val from: Int, val to: Int)

    fun restore(style: FactDrillStyle): TablesDrillState {
        require(planned in 1..cards.size && index in cards.indices)
        val deck = cards.map { TablesCard(MathFact(it.table, it.factor), it.box, it.fresh) }
        require(deck.all { MathFactsRoster.isValid(it.fact) })
        val fact = deck[index].fact
        val neighbor = fact.hintNeighbor
        val division = cards[index].division
        val feedback = when {
            resolvedPoints != null -> TablesFeedback.Correct(resolvedPoints, index)
            wrong == 0 -> TablesFeedback.Idle
            wrong == 1 -> TablesFeedback.Nudge
            wrong == 2 && division -> TablesFeedback.DivisionStrategy(fact.table, fact.product)
            wrong == 2 && neighbor != null -> TablesFeedback.Strategy(neighbor, neighbor.product)
            else -> TablesFeedback.Copy(if (division) fact.multiplicand else fact.product)
        }
        return TablesDrillState(
            phase = TablesDrillPhase.DRILLING,
            style = style,
            cards = deck,
            cardIsDivision = cards.map { it.division },
            plannedTotal = planned,
            index = index,
            input = input,
            feedback = feedback,
            wrongAttempts = wrong,
            combo = combo,
            comboPaused = paused,
            sessionPoints = points,
            firstTryCount = firstTry,
            resolvedCount = if (resolvedPoints != null) index + 1 else index,
            growths = growths.map { TablesGrowth(MathFact(it.table, it.factor), it.from, it.to) },
            mistakes = mistakes,
            resumed = true,
        )
    }
}

internal fun TablesDrillState.snapshot(): String = Json.encodeToString(
    TablesCheckpoint(
        cards.mapIndexed { i, card ->
            TablesCheckpoint.Card(card.fact.table, card.fact.multiplicand, card.box, card.isNew, cardIsDivision[i])
        },
        plannedTotal, index, input, wrongAttempts, (feedback as? TablesFeedback.Correct)?.pointsEarned,
        combo, comboPaused, sessionPoints, firstTryCount,
        growths.map { TablesCheckpoint.Growth(it.fact.table, it.fact.multiplicand, it.fromBox, it.toBox) },
        mistakes,
    ),
)
