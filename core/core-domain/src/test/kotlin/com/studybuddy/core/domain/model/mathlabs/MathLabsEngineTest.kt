package com.studybuddy.core.domain.model.mathlabs

import com.studybuddy.core.domain.model.mathfacts.MathFact
import kotlin.random.Random
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MathLabsEngineTest {

    @Test
    fun `MathFact division properties describe inverse multiplication family`() {
        val fact = MathFact(table = 7, multiplicand = 8)
        assertEquals(56, fact.product)
        assertEquals("56 ÷ 7", fact.divisionPrompt)
        assertEquals("56 divisé par 7", fact.divisionSpokenPrompt)
        assertEquals("7 × 8 = 56  •  56 ÷ 7 = 8", fact.factFamilySummary)
    }

    @Test
    fun `FractionValue equivalence and comparison handle cross-multiplication accurately`() {
        val half = FractionValue(1, 2)
        val twoQuarters = FractionValue(2, 4)
        val threeQuarters = FractionValue(3, 4)
        val oneThird = FractionValue(1, 3)

        assertTrue(half.isEquivalentTo(twoQuarters))
        assertFalse(half.isEquivalentTo(threeQuarters))
        assertEquals(FractionComparison.EQUAL, FractionsLabEngine.expectedComparison(half, twoQuarters))
        assertEquals(FractionComparison.LESS, FractionsLabEngine.expectedComparison(oneThird, half))
        assertEquals(FractionComparison.GREATER, FractionsLabEngine.expectedComparison(threeQuarters, half))
    }

    @Test
    fun `FractionsLabEngine generates a balanced session with valid options`() {
        val questions = FractionsLabEngine.generateSession(count = 9, random = Random(42))

        assertEquals(9, questions.size)
        assertEquals(3, questions.count { it is FractionQuestion.Identify })
        assertEquals(3, questions.count { it is FractionQuestion.Shade })
        assertEquals(3, questions.count { it is FractionQuestion.Compare })

        questions.filterIsInstance<FractionQuestion.Identify>().forEach { q ->
            assertEquals(4, q.options.size)
            assertTrue(q.options.contains(q.target))
            assertEquals(1, q.options.count { it.isEquivalentTo(q.target) })
        }
        assertTrue(FractionsLabEngine.checkShade(3, FractionValue(3, 4)))
        assertFalse(FractionsLabEngine.checkShade(2, FractionValue(3, 4)))
    }

    @Test
    fun `ClockTime wraps cleanly across 12 o'clock boundary`() {
        val noon = ClockTime(12, 0)
        assertEquals(ClockTime(11, 55), noon.plusMinutes(-5))
        assertEquals(ClockTime(12, 5), noon.plusMinutes(5))
        assertEquals(ClockTime(1, 0), noon.plusMinutes(60))
        assertEquals("12:00", noon.formatted)
        assertEquals("3:05", ClockTime(3, 5).formatted)
    }

    @Test
    fun `ClockLabEngine respects every difficulty precision level`() {
        ClockDifficulty.entries.forEach { difficulty ->
            val questions = ClockLabEngine.generateSession(
                difficulty = difficulty,
                count = 8,
                random = Random(7),
            )
            assertEquals(8, questions.size)
            questions.forEach { q ->
                when (difficulty) {
                    ClockDifficulty.OCLOCK_HALF -> assertTrue(q.target.minute in listOf(0, 30))
                    ClockDifficulty.QUARTER -> assertTrue(q.target.minute in listOf(0, 15, 30, 45))
                    ClockDifficulty.FIVE_MIN -> assertEquals(0, q.target.minute % 5)
                    ClockDifficulty.EXACT_MIN -> assertTrue(q.target.minute in 0..59)
                }
                if (q.kind == ClockQuestionKind.READ_CLOCK) {
                    assertEquals(4, q.options.size)
                    assertTrue(q.options.contains(q.target))
                    assertEquals(4, q.options.distinct().size)
                } else {
                    assertTrue(q.initialHandTime != q.target)
                }
            }
        }
    }

    @Test
    fun `MoneyLabEngine formats Canadian currency and computes canonical coin decomposition`() {
        assertEquals("35¢", MoneyLabEngine.formatCents(35))
        assertEquals("$1.05", MoneyLabEngine.formatCents(105))
        assertEquals("$2.00", MoneyLabEngine.formatCents(200))

        val coins = MoneyLabEngine.minimalCoinsFor(340)
        assertEquals(340, MoneyLabEngine.sumCoins(coins))
        assertEquals(
            listOf(
                CanadianCoin.TOONIE,
                CanadianCoin.LOONIE,
                CanadianCoin.QUARTER,
                CanadianCoin.DIME,
                CanadianCoin.NICKEL,
            ),
            coins,
        )
    }

    @Test
    fun `MoneyLabEngine generates valid count, build, and change questions`() {
        val questions = MoneyLabEngine.generateSession(count = 9, random = Random(99))
        assertEquals(9, questions.size)

        questions.forEach { q ->
            assertEquals(0, q.targetCents % 5)
            when (q.kind) {
                MoneyQuestionKind.COUNT_COINS -> {
                    assertEquals(q.targetCents, MoneyLabEngine.sumCoins(q.displayedCoins))
                    assertEquals(4, q.optionsCents.size)
                    assertTrue(q.optionsCents.contains(q.targetCents))
                }
                MoneyQuestionKind.BUILD_AMOUNT -> {
                    assertTrue(q.targetCents in 35..375)
                }
                MoneyQuestionKind.MAKE_CHANGE -> {
                    assertEquals(q.paidCents - q.itemPriceCents, q.targetCents)
                    assertTrue(q.targetCents >= 10)
                }
            }
        }
    }
}
