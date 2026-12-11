package com.studybuddy.core.domain.model.dailymix

import com.studybuddy.core.domain.model.conjugation.ConjugationPerson
import com.studybuddy.core.domain.model.conjugation.ConjugationTense
import com.studybuddy.core.domain.model.conjugation.FrenchVerbs
import com.studybuddy.core.domain.model.grammar.FrenchGrammarEngine
import com.studybuddy.core.domain.model.grammar.GrammarCardProgress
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
    const val COMBO_FINISH_BONUS = 30

    private data class SpellingQuickItem(
        val correct: String,
        val distractors: List<String>,
        val hint: String,
    )

    private val fallbackSpellingPool = listOf(
        SpellingQuickItem("château", listOf("châtau", "chateau", "châteaux"), "châ • teau"),
        SpellingQuickItem("papillon", listOf("papilon", "pappillon", "papilyon"), "pa • pil • lon"),
        SpellingQuickItem("aujourd'hui", listOf("aujourdhui", "aujord'hui", "aujour'dhui"), "au • jour • d'hui"),
        SpellingQuickItem("fenêtre", listOf("fenetre", "fenaître", "fenêttre"), "fe • nê • tre"),
        SpellingQuickItem("beautiful", listOf("beutiful", "beautifull", "bueatiful"), "beau • ti • ful"),
        SpellingQuickItem("because", listOf("becuase", "becouse", "beacuse"), "be • cause"),
        SpellingQuickItem("friend", listOf("freind", "frend", "friand"), "i before e: fri-end"),
        SpellingQuickItem("together", listOf("togeather", "togather", "toogether"), "to • ge • ther"),
    )

    fun buildSession(
        dueMathFacts: List<Pair<Int, Int>>,
        dueVerbIds: List<String>,
        dueSpellingWords: List<String>,
        grammarProgress: Map<String, GrammarCardProgress>,
        locale: String,
        todayEpochDay: Long,
        count: Int = DEFAULT_MIX_SIZE,
        random: Random = Random.Default,
    ): List<DailyMixCard> {
        val mathCards = buildMathCards(dueMathFacts, desired = 2, random = random)
        val grammarCards = buildGrammarCards(grammarProgress, locale, todayEpochDay, desired = 2)
        val verbCards = buildVerbCards(dueVerbIds, desired = 2, random = random)
        val spellingCards = buildSpellingCards(dueSpellingWords, desired = 2, random = random)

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
        desired: Int,
        random: Random,
    ): List<DailyMixCard> {
        val chosen = dueFacts.take(desired).toMutableList()
        while (chosen.size < desired) {
            val a = random.nextInt(3, 10)
            val b = random.nextInt(3, 10)
            val pair = a to b
            if (pair !in chosen) chosen.add(pair)
        }
        return chosen.mapIndexed { idx, (a, b) ->
            val ans = a * b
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
                prompt = "$a × $b = ?",
                subPrompt = "Math Garden",
                options = options.map { it.toString() }.shuffled(random),
                correctAnswer = ans.toString(),
                explanation = "$a × $b = $ans",
            )
        }
    }

    private fun buildGrammarCards(
        progress: Map<String, GrammarCardProgress>,
        locale: String,
        todayEpochDay: Long,
        desired: Int,
    ): List<DailyMixCard> {
        val selected = FrenchGrammarEngine.selectSession(
            category = null,
            progressMap = progress,
            todayEpochDay = todayEpochDay,
            count = desired,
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
        dueVerbIds: List<String>,
        desired: Int,
        random: Random,
    ): List<DailyMixCard> {
        val allVerbs = FrenchVerbs.all
        if (allVerbs.isEmpty()) return emptyList()
        val picked = dueVerbIds
            .mapNotNull { id -> allVerbs.firstOrNull { it.id == id } }
            .distinctBy { it.id }
            .take(desired)
            .toMutableList()
        while (picked.size < desired) {
            val candidate = allVerbs.random(random)
            if (picked.none { it.id == candidate.id }) picked.add(candidate)
        }
        val personLabels = mapOf(
            ConjugationPerson.JE to "Je",
            ConjugationPerson.TU to "Tu",
            ConjugationPerson.IL_ELLE to "Il / Elle",
            ConjugationPerson.NOUS to "Nous",
            ConjugationPerson.VOUS to "Vous",
            ConjugationPerson.ILS_ELLES to "Ils / Elles",
        )
        return picked.mapIndexed { idx, verb ->
            val presentMap = verb.tenses[ConjugationTense.PRESENT].orEmpty()
            val person = ConjugationPerson.entries.random(random)
            val correct = presentMap[person] ?: presentMap.values.first()
            val pronoun = personLabels[person] ?: "Je"
            val opts = linkedSetOf(correct)
            presentMap.values.filter { it != correct }.shuffled(random).forEach { form ->
                if (opts.size < 4) opts.add(form)
            }
            val altPresent = allVerbs.random(random).tenses[ConjugationTense.PRESENT].orEmpty().values
            altPresent.forEach { form ->
                if (opts.size < 4) opts.add(form)
            }
            DailyMixCard(
                id = "mix_verb_${idx}_${verb.id}_${person.name}",
                subject = DailyMixSubject.VERBS,
                badgeEmoji = "🗣️",
                prompt = "$pronoun ___ (${verb.infinitive})",
                subPrompt = "Présent",
                options = opts.toList().shuffled(random),
                correctAnswer = correct,
                explanation = "$pronoun $correct (${verb.infinitive})",
            )
        }
    }

    private fun buildSpellingCards(
        dueWords: List<String>,
        desired: Int,
        random: Random,
    ): List<DailyMixCard> {
        val cards = mutableListOf<DailyMixCard>()
        val cleanDue = dueWords.map { it.trim() }.filter { it.length >= 4 }.distinct().take(desired)
        cleanDue.forEachIndexed { idx, word ->
            val distractors = generateSpellingDistractors(word)
            val options = (listOf(word) + distractors).distinct().take(4).shuffled(random)
            cards.add(
                DailyMixCard(
                    id = "mix_spell_due_$idx",
                    subject = DailyMixSubject.SPELLING,
                    badgeEmoji = "📝",
                    prompt = "Pick the right spelling:",
                    subPrompt = "Word Garden",
                    options = options,
                    correctAnswer = word,
                    explanation = word,
                ),
            )
        }
        val fallbacks = fallbackSpellingPool.shuffled(random)
        var fIdx = 0
        while (cards.size < desired && fIdx < fallbacks.size) {
            val item = fallbacks[fIdx++]
            val opts = (listOf(item.correct) + item.distractors).distinct().take(4).shuffled(random)
            cards.add(
                DailyMixCard(
                    id = "mix_spell_fb_${item.correct}",
                    subject = DailyMixSubject.SPELLING,
                    badgeEmoji = "📝",
                    prompt = "Pick the right spelling:",
                    subPrompt = item.hint,
                    options = opts,
                    correctAnswer = item.correct,
                    explanation = "${item.correct} (${item.hint})",
                ),
            )
        }
        return cards
    }

    private fun generateSpellingDistractors(word: String): List<String> {
        val variants = linkedSetOf<String>()
        // 1. Strip accents if any
        val stripped = word
            .replace('é', 'e').replace('è', 'e').replace('ê', 'e')
            .replace('à', 'a').replace('â', 'a').replace('ô', 'o')
            .replace('î', 'i').replace('û', 'u').replace('ç', 'c')
        if (stripped != word) variants.add(stripped)
        // 2. Swap two adjacent inner letters
        if (word.length >= 4) {
            val mid = word.length / 2
            val chars = word.toCharArray()
            val tmp = chars[mid - 1]
            chars[mid - 1] = chars[mid]
            chars[mid] = tmp
            val swapped = String(chars)
            if (swapped != word) variants.add(swapped)
        }
        // 3. Double a consonant or drop a letter
        if (word.length >= 4) {
            val dropped = word.removeRange(word.length - 2, word.length - 1)
            if (dropped != word) variants.add(dropped)
            val doubled = word.substring(0, 2) + word[1] + word.substring(2)
            if (doubled != word) variants.add(doubled)
        }
        if (variants.size < 3) variants.add("${word}s")
        if (variants.size < 3) variants.add("${word}e")
        return variants.take(3)
    }
}
