package com.studybuddy.core.domain.model.mathlabs

import kotlin.random.Random

/** Immutable positive proper or whole fraction (e.g. 3/4). */
data class FractionValue(
    val numerator: Int,
    val denominator: Int,
) : Comparable<FractionValue> {
    init {
        require(denominator > 0) { "Denominator must be positive" }
        require(numerator in 0..denominator) { "Numerator $numerator must be in 0..$denominator" }
    }

    val display: String get() = "$numerator/$denominator"

    override fun compareTo(other: FractionValue): Int =
        (numerator * other.denominator).compareTo(other.numerator * denominator)

    fun isEquivalentTo(other: FractionValue): Boolean = compareTo(other) == 0
}

enum class FractionVisualShape {
    PIE,
    BAR,
}

enum class FractionComparison(val symbol: String) {
    LESS("<"),
    EQUAL("="),
    GREATER(">"),
}

sealed interface FractionQuestion {
    val visualShape: FractionVisualShape

    /** Identify the fraction shown by the shaded pie or bar. */
    data class Identify(
        val target: FractionValue,
        val options: List<FractionValue>,
        override val visualShape: FractionVisualShape,
    ) : FractionQuestion

    /** Tap slices to shade the requested [target] fraction. */
    data class Shade(
        val target: FractionValue,
        override val visualShape: FractionVisualShape,
    ) : FractionQuestion

    /** Compare two visual fractions with <, =, or >. */
    data class Compare(
        val left: FractionValue,
        val right: FractionValue,
        val correct: FractionComparison,
        override val visualShape: FractionVisualShape,
    ) : FractionQuestion
}

/**
 * Pure-Kotlin generator for Grade 2–4 Visual Fractions Lab rounds covering
 * visual identification, interactive slice shading, and fraction comparison
 * (including equivalent pairs such as 1/2 = 2/4 and 2/3 = 4/6).
 */
object FractionsLabEngine {

    const val SESSION_LENGTH = 8
    private val DENOMINATORS = listOf(2, 3, 4, 5, 6, 8)
    private val EQUIVALENT_PAIRS = listOf(
        FractionValue(1, 2) to FractionValue(2, 4),
        FractionValue(1, 2) to FractionValue(3, 6),
        FractionValue(1, 2) to FractionValue(4, 8),
        FractionValue(1, 3) to FractionValue(2, 6),
        FractionValue(2, 3) to FractionValue(4, 6),
        FractionValue(1, 4) to FractionValue(2, 8),
        FractionValue(3, 4) to FractionValue(6, 8),
    )

    fun generateSession(
        count: Int = SESSION_LENGTH,
        random: Random = Random.Default,
    ): List<FractionQuestion> {
        val pool = allProperFractions()
        return List(count) { index ->
            val shape = if (index % 2 == 0) FractionVisualShape.PIE else FractionVisualShape.BAR
            when (index % 3) {
                0 -> buildIdentify(pool, shape, random)
                1 -> buildShade(pool, shape, random)
                else -> buildCompare(pool, shape, random)
            }
        }
    }

    fun checkShade(
        selectedCount: Int,
        target: FractionValue,
    ): Boolean = selectedCount == target.numerator

    fun checkCompare(
        picked: FractionComparison,
        left: FractionValue,
        right: FractionValue,
    ): Boolean = expectedComparison(left, right) == picked

    fun expectedComparison(
        left: FractionValue,
        right: FractionValue,
    ): FractionComparison {
        val cmp = left.compareTo(right)
        return when {
            cmp < 0 -> FractionComparison.LESS
            cmp > 0 -> FractionComparison.GREATER
            else -> FractionComparison.EQUAL
        }
    }

    private fun allProperFractions(): List<FractionValue> =
        DENOMINATORS.flatMap { denom -> (1 until denom).map { num -> FractionValue(num, denom) } }

    private fun buildIdentify(
        pool: List<FractionValue>,
        shape: FractionVisualShape,
        random: Random,
    ): FractionQuestion.Identify {
        val target = pool.random(random)
        val distractors = pool
            .filter { it != target && !it.isEquivalentTo(target) }
            .shuffled(random)
            .distinctBy { it.display }
            .take(3)
        val options = (distractors + target).shuffled(random)
        return FractionQuestion.Identify(
            target = target,
            options = options,
            visualShape = shape,
        )
    }

    private fun buildShade(
        pool: List<FractionValue>,
        shape: FractionVisualShape,
        random: Random,
    ): FractionQuestion.Shade = FractionQuestion.Shade(
        target = pool.random(random),
        visualShape = shape,
    )

    private fun buildCompare(
        pool: List<FractionValue>,
        shape: FractionVisualShape,
        random: Random,
    ): FractionQuestion.Compare {
        // ~35% of compare rounds feature an equivalent pair so kids learn 1/2 = 2/4!
        if (random.nextInt(3) == 0) {
            val pair = EQUIVALENT_PAIRS.random(random)
            val flip = random.nextBoolean()
            val left = if (flip) pair.second else pair.first
            val right = if (flip) pair.first else pair.second
            return FractionQuestion.Compare(
                left = left,
                right = right,
                correct = FractionComparison.EQUAL,
                visualShape = shape,
            )
        }
        val left = pool.random(random)
        val right = pool.filter { it != left }.random(random)
        return FractionQuestion.Compare(
            left = left,
            right = right,
            correct = expectedComparison(left, right),
            visualShape = shape,
        )
    }
}
