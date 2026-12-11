package com.studybuddy.core.domain.model

import com.studybuddy.core.domain.model.conjugation.AtelierReview
import com.studybuddy.core.domain.model.conjugation.FrenchVerbs
import com.studybuddy.core.domain.model.mathfacts.MathFactReview
import com.studybuddy.core.domain.model.mathfacts.MathFactsRoster

enum class WeakSpotCategory {
    MATH_TABLES,
    DICTEE_WORDS,
    FRENCH_VERBS,
}

/**
 * Actionable summary of a skill area where the child has struggled recently,
 * paired with the [LearningMode] used to schedule a 1-tap practice task in Today's Plan.
 */
data class WeakSpotInsight(
    val id: String,
    val category: WeakSpotCategory,
    val targetMode: LearningMode,
    val focusItems: List<String>,
    val severity: Int,
)

/**
 * Pure-Kotlin parent insight analyzer that inspects existing Leitner review tables and
 * the Dictée Word Garden to highlight exact weak spots with zero extra DB tables.
 */
object WeakSpotAnalyzer {

    private const val WEAK_BOX_THRESHOLD = 3.0
    private const val MAX_TABLES = 3
    private const val MAX_DICTEE_WORDS = 5
    private const val MAX_VERBS = 3

    fun analyze(
        mathFactReviews: List<MathFactReview>,
        wordGarden: WordGardenSummary,
        atelierReviews: List<AtelierReview>,
    ): List<WeakSpotInsight> {
        val insights = mutableListOf<WeakSpotInsight>()

        analyzeMathTables(mathFactReviews)?.let(insights::add)
        analyzeDicteeWords(wordGarden)?.let(insights::add)
        analyzeFrenchVerbs(atelierReviews)?.let(insights::add)

        return insights.sortedByDescending { it.severity }
    }

    private fun analyzeMathTables(reviews: List<MathFactReview>): WeakSpotInsight? {
        val valid = reviews.filter { MathFactsRoster.isValid(it.fact) }
        if (valid.isEmpty()) return null

        val weakest = valid
            .groupBy { it.table }
            .map { (table, tableReviews) ->
                val avgBox = tableReviews.map { it.box }.average()
                val totalLapses = tableReviews.sumOf { it.lapses }
                Triple(table, avgBox, totalLapses)
            }
            .filter { (_, avgBox, lapses) -> lapses > 0 || avgBox < WEAK_BOX_THRESHOLD }
            .sortedWith(compareByDescending<Triple<Int, Double, Int>> { it.third }.thenBy { it.second })
            .take(MAX_TABLES)

        if (weakest.isEmpty()) return null
        val severity = weakest.sumOf { (_, avgBox, lapses) ->
            lapses * 10 + ((WEAK_BOX_THRESHOLD - avgBox).coerceAtLeast(0.0) * 5).toInt()
        }.coerceAtLeast(1)
        return WeakSpotInsight(
            id = "weak_math_tables",
            category = WeakSpotCategory.MATH_TABLES,
            targetMode = LearningMode.SPEED_MATH,
            focusItems = weakest.map { "×${it.first}" },
            severity = severity,
        )
    }

    private fun analyzeDicteeWords(wordGarden: WordGardenSummary): WeakSpotInsight? {
        val seeds = wordGarden.dueEntries.filter { it.stage == WordGardenStage.SEED }
        val candidates = if (seeds.isNotEmpty()) {
            seeds
        } else {
            wordGarden.dueEntries.filter { it.stage == WordGardenStage.SPROUT }
        }
        val focus = candidates
            .sortedWith(
                compareBy<WordGardenEntry> { it.stage.ordinal }
                    .thenByDescending { it.word.attempts - it.word.correctCount },
            )
            .map { it.word.word }
            .distinct()
            .take(MAX_DICTEE_WORDS)

        if (focus.isEmpty()) return null
        val severity = (seeds.size * 12 + focus.size * 4).coerceAtLeast(1)
        return WeakSpotInsight(
            id = "weak_dictee_words",
            category = WeakSpotCategory.DICTEE_WORDS,
            targetMode = LearningMode.DICTEE,
            focusItems = focus,
            severity = severity,
        )
    }

    private fun analyzeFrenchVerbs(reviews: List<AtelierReview>): WeakSpotInsight? {
        val valid = reviews.filter { FrenchVerbs.byId(it.verbId) != null }
        if (valid.isEmpty()) return null

        val weakest = valid
            .groupBy { it.verbId to it.tense }
            .mapNotNull { (key, verbReviews) ->
                val verb = FrenchVerbs.byId(key.first) ?: return@mapNotNull null
                val avgBox = verbReviews.map { it.box }.average()
                val totalLapses = verbReviews.sumOf { it.lapses }
                if (totalLapses == 0 && avgBox >= WEAK_BOX_THRESHOLD) return@mapNotNull null
                Triple("${verb.infinitive} (${key.second.shortName})", avgBox, totalLapses)
            }
            .sortedWith(compareByDescending<Triple<String, Double, Int>> { it.third }.thenBy { it.second })
            .take(MAX_VERBS)

        if (weakest.isEmpty()) return null
        val severity = weakest.sumOf { (_, avgBox, lapses) ->
            lapses * 10 + ((WEAK_BOX_THRESHOLD - avgBox).coerceAtLeast(0.0) * 5).toInt()
        }.coerceAtLeast(1)
        return WeakSpotInsight(
            id = "weak_french_verbs",
            category = WeakSpotCategory.FRENCH_VERBS,
            targetMode = LearningMode.VERB_QUEST,
            focusItems = weakest.map { it.first },
            severity = severity,
        )
    }
}
