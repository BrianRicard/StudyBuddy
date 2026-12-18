package com.studybuddy.core.domain.model.dailymix

import com.studybuddy.core.domain.model.conjugation.AtelierReview
import com.studybuddy.core.domain.model.conjugation.ConjugationPerson
import com.studybuddy.core.domain.model.conjugation.ConjugationTense
import com.studybuddy.core.domain.model.conjugation.FrenchVerbs
import kotlin.random.Random
import kotlinx.datetime.Instant
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DailyMixEngineTest {

    @Test
    fun `buildSession creates 8 interleaved cross-subject cards even with empty due pools`() {
        val cards = DailyMixEngine.buildSession(
            dueMathFacts = emptyList(),
            dueVerbs = emptyList(),
            dueSpellingWords = emptyList(),
            grammarProgress = emptyMap(),
            locale = "en",
            todayEpochDay = 20_500L,
            random = Random(42),
        )

        assertEquals(DailyMixEngine.DEFAULT_MIX_SIZE, cards.size)
        val subjects = cards.map { it.subject }.toSet()
        assertEquals(DailyMixSubject.entries.toSet(), subjects)
        cards.forEach { card ->
            assertTrue(card.correctAnswer in card.options)
            assertTrue(card.options.size >= 2)
        }
    }

    @Test
    fun `buildSession prioritizes due math facts and due spelling words`() {
        val cards = DailyMixEngine.buildSession(
            dueMathFacts = listOf(21 to 2, 7 to 8, 20 to 20),
            dueVerbs = listOf(review("etre"), review("avoir")),
            dueSpellingWords = listOf("éléphant", "montagne"),
            grammarProgress = emptyMap(),
            locale = "fr",
            todayEpochDay = 20_500L,
            random = Random(7),
        )

        val mathPrompts = cards.filter { it.subject == DailyMixSubject.MATH }.map { it.prompt }
        assertTrue(mathPrompts.any { it.contains("7 × 8") })
        assertEquals("400", cards.single { it.prompt == "20 × 20 = ?" }.correctAnswer)

        val spellingAnswers = cards.filter { it.subject == DailyMixSubject.SPELLING }.map { it.correctAnswer }
        assertTrue("éléphant" in spellingAnswers)
        assertTrue("montagne" in spellingAnswers)
    }

    private fun review(
        id: String,
        tense: ConjugationTense = ConjugationTense.PRESENT,
        person: ConjugationPerson = ConjugationPerson.JE,
    ): AtelierReview {
        val now = Instant.fromEpochMilliseconds(0)
        return AtelierReview("card", "A", id, tense, person, 0, now, 0, now)
    }

    private fun mix(
        verbs: List<AtelierReview> = emptyList(),
        words: List<String> = emptyList(),
        locale: String = "fr-CA",
    ) = DailyMixEngine.buildSession(emptyList(), verbs, words, emptyMap(), locale, 20500, random = Random(7))

    @Test
    fun `same verb can be due for two different persons or tenses`() {
        val cards = mix(
            listOf(review("aller"), review("aller", ConjugationTense.PASSE_COMPOSE, ConjugationPerson.IL_ELLE)),
        ).filter { it.subject == DailyMixSubject.VERBS }
        assertEquals("Aujourd’hui, je ___ au parc.", cards.first().prompt)
        assertEquals("vais", cards.first().correctAnswer)
        assertEquals("aller · passé composé", cards.last().subPrompt)
        assertEquals("Hier, elle ___ au parc.", cards.last().prompt)
        assertEquals("est allée", cards.last().correctAnswer)
    }

    @Test
    fun `all scheduled verb cards retain their subject and tense with only one valid choice`() {
        for (verb in FrenchVerbs.all) {
            for (tense in ConjugationTense.entries) {
                for (person in ConjugationPerson.entries) {
                    val card = mix(listOf(review(verb.id, tense, person))).first { it.subject == DailyMixSubject.VERBS }
                    val cue = verb.cue(tense, person)
                    assertEquals("${verb.infinitive} · ${tense.displayName}", card.subPrompt)
                    assertTrue(", ${cue.blank} " in card.prompt, card.prompt)
                    assertEquals(4, card.options.distinct().size, card.id)
                    assertEquals(listOf(cue.answer), card.options.filter { it in cue.acceptedForms }, card.id)
                    assertEquals(card.explanation, card.prompt.replace("___", card.correctAnswer))
                }
            }
        }
    }

    @Test
    fun `je elides before vowels in both prompt and feedback`() {
        for ((id, answer) in mapOf("avoir" to "ai", "aimer" to "aime", "ecouter" to "écoute", "ecrire" to "écris")) {
            val card = mix(listOf(review(id))).first { it.subject == DailyMixSubject.VERBS }
            assertTrue(", j'___" in card.prompt)
            assertTrue(", j'$answer " in card.explanation)
        }
    }

    @Test
    fun `real words that differ by a circumflex get distinct sentence clues`() {
        val cards = mix(words = listOf("tâche", "tache")).filter { it.subject == DailyMixSubject.SPELLING }
        assertTrue(cards.first().prompt.contains("ranger"))
        assertTrue(cards.last().prompt.contains("chocolat"))
        cards.forEach {
            assertTrue(it.subPrompt.contains("orthographe"))
            assertEquals(it.explanation, it.prompt.replace("___", it.correctAnswer))
        }
    }

    @Test
    fun `regional French does not pull English spelling fallbacks`() {
        for (locale in listOf("fr", "fr_CA", "FR", "fr-FR")) {
            val cards = mix(locale = locale).filter { it.subject == DailyMixSubject.SPELLING }
            assertEquals(2, cards.size)
            assertTrue(cards.all { it.correctAnswer in setOf("mois", "joyeux", "herbe", "bâton", "quelles") })
            assertTrue(cards.all { it.subPrompt.contains("orthographe") })
        }
    }

    @Test
    fun `custom words without a sentence are uniquely identified by their letters`() {
        val cards = mix(words = listOf("soleil", "soleil", "montagne"))
            .filter { it.subject == DailyMixSubject.SPELLING }
        assertEquals(listOf("soleil", "montagne"), cards.map { it.correctAnswer })
        cards.forEach { card ->
            val letters = card.prompt.filter { it.isLetter() }.toList().sorted()
            assertEquals(listOf(card.correctAnswer), card.options.filter { it.toList().sorted() == letters })
        }
    }

    @Test
    fun `daily mix shows one accepted French spelling per card without repeating the variant`() {
        for ((assigned, variant) in listOf(
            "boîte" to "boite",
            "clé" to "clef",
            "fraîche" to "fraiche",
            "paraître" to "paraitre",
            "août" to "aout",
        )) {
            for ((first, second) in listOf(assigned to variant, variant to assigned)) {
                val cards = mix(words = listOf(first, second, "château"))
                    .filter { it.subject == DailyMixSubject.SPELLING }
                assertEquals(listOf(first, "château"), cards.map { it.correctAnswer })
                val card = cards.first()
                assertTrue("___" in card.prompt)
                assertEquals(4, card.options.distinct().size)
                assertTrue(first in card.options)
                assertTrue(second !in card.options)
            }
        }
        val other = mix(words = listOf("clé", "test"), locale = "en")
            .first { it.subject == DailyMixSubject.SPELLING }
        assertEquals("test", other.correctAnswer)
    }
}
