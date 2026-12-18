package com.studybuddy.feature.math.tables.drill

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.studybuddy.core.domain.model.mathfacts.MathFact
import com.studybuddy.core.domain.model.mathfacts.MathFactsRoster
import com.studybuddy.core.ui.components.TutorCard
import com.studybuddy.core.ui.components.TutorStepButton
import com.studybuddy.feature.math.R
import kotlin.random.Random

/** Shuffle a mix of correct facts and plausible slips of one row. */
internal fun buddyDeck(random: Random = Random.Default): IntArray = listOf(0, 0, 1, -1).shuffled(random).toIntArray()

internal class BuddyGuess(fact: MathFact, division: Boolean, shift: Int) {
    val solution = FactBoard(fact, division, fact.multiplicand)
    val answer = if (division) fact.multiplicand else fact.product
    private val groupSize = if (division) 1 else fact.table
    private val offset = when {
        fact.multiplicand + shift < MathFactsRoster.FIRST_MULTIPLICAND -> 1
        fact.multiplicand + shift > MathFactsRoster.LAST_MULTIPLICAND -> -1
        else -> shift
    }
    val proposal = answer + offset * groupSize
    val accurate get() = proposal == answer

    /** An empty field means “I agree”. A correction must give the actual number. */
    fun check(input: String): Boolean = if (input.isEmpty()) accurate else input.toIntOrNull() == answer
}

@Composable
internal fun TeachMath(
    first: MathFact,
    division: Boolean,
    onBack: () -> Unit,
) {
    var deck by rememberSaveable { mutableStateOf(buddyDeck()) }
    var index by rememberSaveable { mutableIntStateOf(0) }
    var factor by rememberSaveable { mutableIntStateOf(first.multiplicand) }
    val fact = MathFact(first.table, factor)
    val guess = BuddyGuess(fact, division, deck[index])
    var input by rememberSaveable(fact) { mutableStateOf("") }
    var tries by rememberSaveable(fact) { mutableIntStateOf(0) }
    var solved by rememberSaveable(fact) { mutableStateOf(false) }
    val scroll = rememberScrollState()
    LaunchedEffect(fact, tries) { scroll.scrollTo(0) }
    val message = when {
        solved -> if (guess.accurate) R.string.board_agreed else R.string.board_corrected
        tries > 0 -> if (division) R.string.board_recount_pets else R.string.board_recount
        else -> R.string.board_ask
    }
    TutorCard(
        title = stringResource(R.string.board_teach),
        message = stringResource(message),
        modifier = Modifier.widthIn(max = 520.dp).padding(12.dp).verticalScroll(scroll),
    ) {
        val prompt = guess.solution.prompt
        Text(
            text = "$prompt = ${if (solved) guess.answer else guess.proposal}",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        if (tries > 0) {
            CountingMat(board = guess.solution, highlighted = false)
        }
        if (solved) {
            TutorStepButton(
                label = stringResource(R.string.board_another),
                onClick = {
                    val others = MathFactsRoster.factsOf(first.table).filter { it != fact }
                    factor = others.random().multiplicand
                    index = (index + 1) % deck.size
                    if (index == 0) deck = buddyDeck()
                },
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            Text(
                text = stringResource(R.string.board_your_answer, input.ifEmpty { "?" }),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            NumericKeypad(
                onDigit = { input = input.withAnswerDigit(it) },
                onBackspace = { input = input.dropLast(1) },
            )
            TutorStepButton(
                label = stringResource(if (input.isEmpty()) R.string.board_agree else R.string.board_check),
                onClick = {
                    solved = guess.check(input)
                    tries++
                    input = ""
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        TextButton(onClick = onBack) { Text(stringResource(R.string.board_leave)) }
    }
}
