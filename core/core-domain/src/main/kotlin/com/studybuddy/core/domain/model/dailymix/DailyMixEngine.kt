package com.studybuddy.core.domain.model.dailymix

import com.studybuddy.core.common.extensions.normalizedSpelling
import com.studybuddy.core.common.locale.SupportedLocale
import com.studybuddy.core.domain.model.conjugation.AtelierCard
import com.studybuddy.core.domain.model.conjugation.AtelierReview
import com.studybuddy.core.domain.model.conjugation.ConjugationPerson
import com.studybuddy.core.domain.model.conjugation.ConjugationTense
import com.studybuddy.core.domain.model.conjugation.FrenchVerbs
import com.studybuddy.core.domain.model.conjugation.sentence
import com.studybuddy.core.domain.model.frenchSpellingClue
import com.studybuddy.core.domain.model.frenchSpellingVariant
import com.studybuddy.core.domain.model.grammar.FrenchGrammarEngine
import com.studybuddy.core.domain.model.grammar.GrammarCardProgress
import com.studybuddy.core.domain.model.mathfacts.MathFact
import com.studybuddy.core.domain.model.mathfacts.MathFactsRoster
import java.text.Normalizer
import kotlin.random.Random

enum class DailyMixSubject {
    MATH,
    GRAMMAR,
    VERBS,
    SPELLING,
}

data class DailyMixCard(
    val id: String,
    val subject: DailyMixSubject,
    val badgeEmoji: String,
    val prompt: String,
    val subPrompt: String,
    val options: List<String>,
    val correctAnswer: String,
    val explanation: String,
)

/**
 * Pure-Kotlin builder that stitches together a crisp 8-card cross-subject "Daily Mix"
 * guided session from due Math facts, French Grammar traps, French Verbs, and Spelling words.
 */
object DailyMixEngine {

    const val DEFAULT_MIX_SIZE = 8
    const val COMBO_FINISH_BONUS = 4

    private data class SpellingQuickItem(
        val correct: String,
        val distractors: List<String>,
        val sentence: String,
    )

    private fun workbookExample(
        word: String,
        vararg choices: String,
    ) = SpellingQuickItem(word, choices.toList(), requireNotNull(frenchSpellingClue(word)))

    private val fallbackSpelling = mapOf(
        SupportedLocale.FRENCH to listOf(
            workbookExample("mois", "moi", "moix", "moit"),
            workbookExample("joyeux", "joieux", "joyeu", "joyeus"),
            workbookExample("herbe", "erbe", "herb", "herp"),
            workbookExample("bâton", "baton", "bâthon", "bâtonn"),
            workbookExample("quelles", "quel", "quels", "quelle"),
        ),
        SupportedLocale.ENGLISH to listOf(
            SpellingQuickItem("beautiful", listOf("beutiful", "beautifull", "bueatiful"), "What a ___ rainbow!"),
            SpellingQuickItem("because", listOf("becuase", "becouse", "beacuse"), "I smile ___ I am happy."),
            SpellingQuickItem("friend", listOf("freind", "frend", "friand"), "I play with my best ___."),
            SpellingQuickItem("together", listOf("togeather", "togather", "toogether"), "We can read this book ___."),
        ),
        SupportedLocale.GERMAN to listOf(
            SpellingQuickItem("Schule", listOf("Schuhle", "Schulle", "Schulhe"), "Ich gehe zur ___."),
            SpellingQuickItem("Fahrrad", listOf("Farrad", "Fahrad", "Fahrrat"), "Ich fahre mit dem ___."),
            SpellingQuickItem("Blume", listOf("Bluhme", "Blumme", "Blome"), "Die Biene sitzt auf der ___."),
            SpellingQuickItem("Freund", listOf("Freunt", "Fruend", "Froind"), "Er ist mein bester ___."),
        ),
    )

    fun buildSession(
        dueMathFacts: List<Pair<Int, Int>>,
        dueVerbs: List<AtelierReview>,
        dueSpellingWords: List<String>,
        grammarProgress: Map<String, GrammarCardProgress>,
        locale: String,
        todayEpochDay: Long,
        count: Int = DEFAULT_MIX_SIZE,
        random: Random = Random.Default,
    ): List<DailyMixCard> {
        val language = SupportedLocale.fromCode(locale)
        val mathCards = buildMathCards(dueMathFacts, language, desired = 2, random = random)
        val grammarCards = buildGrammarCards(grammarProgress, language.code, todayEpochDay, 2, random)
        val verbCards = buildVerbCards(dueVerbs, desired = 2, random = random)
        val spellingCards = buildSpellingCards(dueSpellingWords, language, desired = 2, random = random)

        // Interleave subjects so every tap feels varied and playful
        val buckets = listOf(mathCards, grammarCards, verbCards, spellingCards)
        val interleaved = mutableListOf<DailyMixCard>()
        val maxDepth = buckets.maxOfOrNull { it.size } ?: 0
        for (i in 0 until maxDepth) {
            buckets.forEach { bucket ->
                bucket.getOrNull(i)?.let(interleaved::add)
            }
        }
        return interleaved.take(count)
    }

    private fun buildMathCards(
        dueFacts: List<Pair<Int, Int>>,
        language: SupportedLocale,
        desired: Int,
        random: Random,
    ): List<DailyMixCard> {
        val due = dueFacts.map { (a, b) -> MathFact(a, b) }.filter(MathFactsRoster::isValid)
        val chosen = (due + MathFactsRoster.all.shuffled(random)).distinct().take(desired)
        return chosen.mapIndexed { idx, fact ->
            val (a, b) = fact
            val ans = fact.product
            val options = linkedSetOf(ans)
            listOf(ans + a, (ans - b).coerceAtLeast(1), a + b, ans + 2, ans + b).forEach { c ->
                if (c > 0 && options.size < 4) options.add(c)
            }
            var step = 1
            while (options.size < 4) {
                options.add(ans + step++)
            }
            DailyMixCard(
                id = "mix_math_${idx}_${a}x$b",
                subject = DailyMixSubject.MATH,
                badgeEmoji = "🧮",
                prompt = "${fact.prompt} = ?",
                subPrompt = when (language) {
                    SupportedLocale.FRENCH -> "Tables de multiplication"
                    SupportedLocale.GERMAN -> "Einmaleins"
                    SupportedLocale.ENGLISH -> "Times tables"
                },
                options = options.map { it.toString() }.shuffled(random),
                correctAnswer = ans.toString(),
                explanation = "${fact.prompt} = $ans",
            )
        }
    }

    private fun buildGrammarCards(
        progress: Map<String, GrammarCardProgress>,
        locale: String,
        todayEpochDay: Long,
        desired: Int,
        random: Random,
    ): List<DailyMixCard> {
        val selected = FrenchGrammarEngine.selectSession(
            category = null,
            progressMap = progress,
            todayEpochDay = todayEpochDay,
            count = desired,
            random = random,
        )
        return selected.map { q ->
            DailyMixCard(
                id = "mix_gram_${q.id}",
                subject = DailyMixSubject.GRAMMAR,
                badgeEmoji = "🧩",
                prompt = q.sentenceWithBlank,
                subPrompt = q.ruleTag,
                options = q.options,
                correctAnswer = q.correctAnswer,
                explanation = "${q.fullSentence} — ${q.trickForLocale(locale)}",
            )
        }
    }

    private fun buildVerbCards(
        dueVerbs: List<AtelierReview>,
        desired: Int,
        random: Random,
    ): List<DailyMixCard> {
        // Two persons or tenses of the same verb are separate review items.
        val picked = dueVerbs.mapNotNull { review ->
            val verb = FrenchVerbs.byId(review.verbId) ?: return@mapNotNull null
            AtelierCard(verb, review.tense, review.person, review.box, isNew = false)
        }.distinctBy { Triple(it.verb.id, it.tense, it.person) }.take(desired).toMutableList()
        FrenchVerbs.all.filter { verb -> picked.none { it.verb == verb } }
            .shuffled(random).take(desired - picked.size).forEach { verb ->
                val person = ConjugationPerson.entries.random(random)
                picked.add(AtelierCard(verb, ConjugationTense.PRESENT, person, box = 0, isNew = true))
            }

        return picked.map { card ->
            val cue = card.cue
            val verb = card.verb
            val otherForms = ConjugationPerson.entries.map { verb.cue(card.tense, it).answer }
            // Some verbs have fewer than four distinct forms. Fill with other tenses
            // of this verb, excluding all legitimate gender/number variants.
            val alternatives = (
                otherForms.distinct().shuffled(random) +
                    ConjugationTense.entries.map { verb.cue(it, card.person).answer }
                )
                .distinct().filterNot { it in cue.acceptedForms }.take(3)
            DailyMixCard(
                id = "mix_verb_${verb.id}_${card.tense.name}_${card.person.name}",
                subject = DailyMixSubject.VERBS,
                badgeEmoji = "🗣️",
                prompt = cue.sentence(verb.infinitive, card.tense),
                subPrompt = "${verb.infinitive} · ${card.tense.displayName}",
                options = (alternatives + cue.answer).shuffled(random),
                correctAnswer = cue.answer,
                explanation = cue.sentence(verb.infinitive, card.tense, cue.answer),
            )
        }
    }

    private fun buildSpellingCards(
        dueWords: List<String>,
        language: SupportedLocale,
        desired: Int,
        random: Random,
    ): List<DailyMixCard> {
        val instruction = when (language) {
            SupportedLocale.FRENCH -> "Choisis la bonne orthographe."
            SupportedLocale.GERMAN -> "Wähle die richtige Schreibweise."
            SupportedLocale.ENGLISH -> "Choose the correct spelling."
        }
        fun alternative(word: String) = if (language == SupportedLocale.FRENCH) frenchSpellingVariant(word) else null
        val due = dueWords.map { Normalizer.normalize(it.trim(), Normalizer.Form.NFC) }
            .filter { word -> word.count { it.isLetter() } >= 4 || alternative(word) != null }
            .distinctBy { word ->
                // Two spellings of one word need only one card. Preserve the assigned form.
                val key = word.normalizedSpelling()
                minOf(key, alternative(word) ?: key)
            }.take(desired)
        val cards = due.map { word ->
            val clue = if (language == SupportedLocale.FRENCH) frenchSpellingClue(word) else null
            val letters = word.indices.filter { word[it].isLetter() }
            val middle = letters[letters.size / 2]
            val variants = linkedSetOf<String>()
            if (clue != null && alternative(word) == null) {
                // Never offer another accepted spelling as a wrong answer.
                // An unaccented form can be another word (tâche / tache).
                val unaccented = Normalizer.normalize(word, Normalizer.Form.NFD)
                    .filterNot { it.category == CharCategory.NON_SPACING_MARK }
                variants.add(unaccented)
            }
            variants.add(word.removeRange(middle, middle + 1))
            variants.add(word.replaceRange(middle, middle + 1, word[middle].toString().repeat(2)))
            variants.add(word.removeRange(letters[1], letters[1] + 1))
            variants.add(word + word[letters.last()])
            variants.remove(word)
            // A parent-supplied word may have no clue. Use a letter bank rather than
            // asking the child to guess between two equally valid spellings.
            val prompt = clue ?: word.toList().shuffled(random).joinToString(" · ")
            SpellingQuickItem(word, variants.take(3), prompt)
        }
        val fallbacks = fallbackSpelling.getValue(language)
            .filterNot { item -> due.any { it.normalizedSpelling() == item.correct.normalizedSpelling() } }
            .shuffled(random)
        return (cards + fallbacks).take(desired).mapIndexed { index, item ->
            DailyMixCard(
                id = "mix_spell_$index",
                subject = DailyMixSubject.SPELLING,
                badgeEmoji = "📝",
                prompt = item.sentence,
                subPrompt = if ("___" in item.sentence) {
                    instruction
                } else {
                    when (language) {
                        SupportedLocale.FRENCH -> "Quel mot utilise exactement ces lettres ?"
                        SupportedLocale.GERMAN -> "Welches Wort verwendet genau diese Buchstaben?"
                        SupportedLocale.ENGLISH -> "Which word uses exactly these letters?"
                    }
                },
                options = (item.distractors + item.correct).shuffled(random),
                correctAnswer = item.correct,
                explanation = if ("___" in item.sentence) item.sentence.replace("___", item.correct) else item.correct,
            )
        }
    }
}
