package com.studybuddy.core.domain.usecase.math

import com.studybuddy.core.common.constants.AppConstants
import com.studybuddy.core.domain.model.Difficulty
import com.studybuddy.core.domain.model.MathProblem
import com.studybuddy.core.domain.model.Operator
import com.studybuddy.core.domain.model.mathfacts.MathFactsRoster
import javax.inject.Inject
import kotlin.math.pow

class GenerateProblemUseCase @Inject constructor() {

    operator fun invoke(
        operators: Set<Operator>,
        range: IntRange,
        difficulty: Difficulty,
        currentStreak: Int,
    ): MathProblem {
        require(operators.isNotEmpty()) { "At least one operator must be selected" }
        val bounds = supportedRange(range)
        // A streak should never take a child outside the selected times tables.
        val fixedTables = operators.singleOrNull() == Operator.MULTIPLY &&
            bounds.first >= MathFactsRoster.FIRST_TABLE && bounds.last <= MathFactsRoster.LAST_TABLE
        val upper = if (
            !fixedTables && difficulty == Difficulty.ADAPTIVE &&
            bounds.last < AppConstants.MAX_NUMBER_RANGE
        ) {
            (bounds.last + currentStreak.coerceAtLeast(0) / 5).coerceAtMost(AppConstants.MAX_NUMBER_RANGE)
        } else {
            bounds.last
        }

        // Draw directly from legal values. On 0..1, basic facts such as 0 × 1 are the only choices.
        val op = operators.random()
        if (op == Operator.POWER) return generatePower()
        val simple = difficulty == Difficulty.EASY || upper < 2
        val minimum = when {
            simple -> 0
            op == Operator.MULTIPLY -> 2
            else -> 1
        }
        val numbers = bounds.first.coerceAtLeast(minimum)..upper
        if (op == Operator.DIVIDE) {
            val divisors = bounds.first.coerceAtLeast(if (simple) 1 else 2)..upper
            val divisor = divisors.random()
            val quotient = numbers.random()
            return MathProblem(divisor * quotient, divisor, op, quotient)
        }
        val a = numbers.random()
        val b = numbers.random()
        return when (op) {
            Operator.PLUS -> MathProblem(a, b, op, a + b)
            Operator.MINUS -> MathProblem(maxOf(a, b), minOf(a, b), op, kotlin.math.abs(a - b))
            Operator.MULTIPLY -> MathProblem(a, b, op, a * b)
            else -> error("Unexpected operator")
        }
    }

    private fun generatePower(): MathProblem {
        val base = (AppConstants.POWER_BASE_MIN..AppConstants.POWER_BASE_MAX).random()
        val exponent = (AppConstants.POWER_EXPONENT_MIN..AppConstants.POWER_EXPONENT_MAX).random()
        val result = base.toDouble().pow(exponent).toInt()
        return MathProblem(base, exponent, Operator.POWER, result)
    }

    companion object {
        // Even the largest product must fit the six-digit answer pad.
        const val MAX_OPERAND = 999

        fun supportedRange(range: IntRange): IntRange {
            val max = range.last.coerceIn(1, MAX_OPERAND)
            return range.first.coerceIn(0, max - 1)..max
        }
    }
}
