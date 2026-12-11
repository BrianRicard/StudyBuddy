package com.studybuddy.core.domain.model.mathlabs

import kotlin.random.Random

/**
 * Current Canadian circulating coins (nickel to toonie — no penny, so every
 * amount is a multiple of 5¢).
 */
enum class CanadianCoin(
    val cents: Int,
    val label: String,
    val shortName: String,
) {
    TOONIE(cents = 200, label = "$2", shortName = "Toonie"),
    LOONIE(cents = 100, label = "$1", shortName = "Loonie"),
    QUARTER(cents = 25, label = "25¢", shortName = "Quarter"),
    DIME(cents = 10, label = "10¢", shortName = "Dime"),
    NICKEL(cents = 5, label = "5¢", shortName = "Nickel"),
}

enum class MoneyQuestionKind {
    COUNT_COINS,
    BUILD_AMOUNT,
    MAKE_CHANGE,
}

data class MoneyQuestion(
    val kind: MoneyQuestionKind,
    /** Target amount in cents the child must identify or build on the coin tray. */
    val targetCents: Int,
    /** Coins displayed on screen for [MoneyQuestionKind.COUNT_COINS]. */
    val displayedCoins: List<CanadianCoin> = emptyList(),
    /** Multiple-choice totals (in cents) for [MoneyQuestionKind.COUNT_COINS]. */
    val optionsCents: List<Int> = emptyList(),
    /** Item emoji + price + paid amount for [MoneyQuestionKind.MAKE_CHANGE] and [MoneyQuestionKind.BUILD_AMOUNT]. */
    val itemEmoji: String = "🧸",
    val itemPriceCents: Int = targetCents,
    val paidCents: Int = 0,
)

/**
 * Pure-Kotlin generator for the Canadian Coins & Making Change Lab (Grades 2–4).
 */
object MoneyLabEngine {

    const val SESSION_LENGTH = 8
    private val STORE_ITEMS = listOf("🍎", "📚", "🧸", "🎨", "⚽", "🍦", "🚂", "🎒")

    fun formatCents(cents: Int): String {
        val safe = cents.coerceAtLeast(0)
        return if (safe < 100) {
            "$safe¢"
        } else {
            val dollars = safe / 100
            val rem = safe % 100
            "$$dollars.${rem.toString().padStart(2, '0')}"
        }
    }

    fun sumCoins(coins: List<CanadianCoin>): Int = coins.sumOf { it.cents }

    /** Greedy canonical Canadian coin decomposition (exact for all multiples of 5¢). */
    fun minimalCoinsFor(cents: Int): List<CanadianCoin> {
        var remaining = (cents / 5) * 5
        val result = mutableListOf<CanadianCoin>()
        for (coin in CanadianCoin.entries) {
            while (remaining >= coin.cents) {
                result.add(coin)
                remaining -= coin.cents
            }
        }
        return result
    }

    fun generateSession(
        count: Int = SESSION_LENGTH,
        random: Random = Random.Default,
    ): List<MoneyQuestion> = List(count) { index ->
        val emoji = STORE_ITEMS[index % STORE_ITEMS.size]
        when (index % 3) {
            0 -> buildCountQuestion(random)
            1 -> buildAmountQuestion(emoji, random)
            else -> buildChangeQuestion(emoji, random)
        }
    }

    private fun buildCountQuestion(random: Random): MoneyQuestion {
        val coinCount = (3..6).random(random)
        val coins = List(coinCount) {
            // Bias slightly toward smaller coins so totals stay kid-friendly ($0.30–$5.00).
            val weighted = listOf(
                CanadianCoin.TOONIE,
                CanadianCoin.LOONIE,
                CanadianCoin.LOONIE,
                CanadianCoin.QUARTER,
                CanadianCoin.QUARTER,
                CanadianCoin.QUARTER,
                CanadianCoin.DIME,
                CanadianCoin.DIME,
                CanadianCoin.NICKEL,
                CanadianCoin.NICKEL,
            )
            weighted.random(random)
        }.sortedByDescending { it.cents }

        val total = sumCoins(coins)
        val deltas = listOf(-25, -15, -10, -5, 5, 10, 15, 25, 50, 100).shuffled(random)
        val distractors = linkedSetOf<Int>()
        for (delta in deltas) {
            val candidate = total + delta
            if (candidate >= 5 && candidate != total) distractors.add(candidate)
            if (distractors.size == 3) break
        }
        return MoneyQuestion(
            kind = MoneyQuestionKind.COUNT_COINS,
            targetCents = total,
            displayedCoins = coins,
            optionsCents = (distractors.take(3) + total).shuffled(random),
        )
    }

    private fun buildAmountQuestion(
        itemEmoji: String,
        random: Random,
    ): MoneyQuestion {
        // Multiples of 5¢ between 35¢ and $3.75
        val target = (7..75).random(random) * 5
        return MoneyQuestion(
            kind = MoneyQuestionKind.BUILD_AMOUNT,
            targetCents = target,
            itemEmoji = itemEmoji,
            itemPriceCents = target,
        )
    }

    private fun buildChangeQuestion(
        itemEmoji: String,
        random: Random,
    ): MoneyQuestion {
        val paid = listOf(100, 200, 300, 500).random(random)
        val minPrice = (paid - 150).coerceAtLeast(15)
        val maxPrice = paid - 10
        val steps = ((maxPrice - minPrice) / 5).coerceAtLeast(1)
        val price = minPrice + random.nextInt(steps + 1) * 5
        val change = paid - price
        return MoneyQuestion(
            kind = MoneyQuestionKind.MAKE_CHANGE,
            targetCents = change,
            itemEmoji = itemEmoji,
            itemPriceCents = price,
            paidCents = paid,
        )
    }
}
