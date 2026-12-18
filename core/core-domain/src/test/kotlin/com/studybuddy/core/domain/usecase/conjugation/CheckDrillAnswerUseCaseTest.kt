package com.studybuddy.core.domain.usecase.conjugation

import com.studybuddy.core.domain.model.conjugation.AtelierCard
import com.studybuddy.core.domain.model.conjugation.ConjugationPerson
import com.studybuddy.core.domain.model.conjugation.ConjugationTense
import com.studybuddy.core.domain.model.conjugation.FrenchVerbs
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

private fun card(
    verbId: String,
    tense: ConjugationTense,
    person: ConjugationPerson,
) = AtelierCard(
    verb = FrenchVerbs.byId(verbId)!!,
    tense = tense,
    person = person,
    box = 0,
    isNew = false,
)

class CheckDrillAnswerUseCaseTest {

    private val check = CheckDrillAnswerUseCase()

    @ParameterizedTest
    @CsvSource(
        "etre, PRESENT, JE, suis",
        "avoir, PRESENT, JE, ai",
        "aller, PASSE_COMPOSE, JE, suis allée",
        "aller, PASSE_COMPOSE, IL_ELLE, est allée",
        "venir, PASSE_COMPOSE, ILS_ELLES, sont venues",
        "partir, PASSE_COMPOSE, NOUS, sommes parties",
        "etre, PRESENT, JE, je suis",
        "etre, PRESENT, JE, 'Je  Suis'",
        "aimer, PRESENT, JE, j'aime",
        "aimer, PRESENT, JE, j’aime",
        "etre, IMPARFAIT, JE, j'étais",
        "aller, FUTUR, NOUS, nous irons",
        "manger, IMPARFAIT, NOUS, nous mangions",
    )
    fun `exact answers are correct, whatever the case or spacing`(
        verbId: String,
        tense: ConjugationTense,
        person: ConjugationPerson,
        input: String,
    ) {
        assertEquals(DrillVerdict.CORRECT, check(input, card(verbId, tense, person)).verdict)
    }

    @ParameterizedTest
    @CsvSource(
        // Présent, 1st group: chante/chantent are acoustic twins.
        "chanter, PRESENT, IL_ELLE, ils chantent",
        "chanter, PRESENT, IL_ELLE, elle chante",
        "aller, PASSE_COMPOSE, IL_ELLE, il est allé",
        "chanter, PRESENT, ILS_ELLES, il chante",
        "jouer, PRESENT, IL_ELLE, ils jouent",
        // voit/voient too.
        "voir, PRESENT, IL_ELLE, ils voient",
        // Liaison makes these distinguishable by ear as well.
        "aimer, PRESENT, IL_ELLE, ils aiment",
        "etre, IMPARFAIT, IL_ELLE, ils étaient",
        "finir, IMPARFAIT, ILS_ELLES, il finissait",
        "chanter, IMPARFAIT, IL_ELLE, ils chantaient",
    )
    fun `a visible pronoun disambiguates singular and plural`(
        verbId: String,
        tense: ConjugationTense,
        person: ConjugationPerson,
        input: String,
    ) {
        val result = check(input, card(verbId, tense, person))
        assertEquals(DrillVerdict.WRONG_PRONOUN, result.verdict)
    }

    @ParameterizedTest
    @CsvSource(
        // dit/disent, va/vont, est/sont, part/partent sound different.
        "dire, PRESENT, IL_ELLE, ils disent",
        "aller, PRESENT, IL_ELLE, ils vont",
        "etre, PRESENT, IL_ELLE, ils sont",
        "partir, PRESENT, ILS_ELLES, il part",
        // Futur -a/-ont are never twins.
        "chanter, FUTUR, IL_ELLE, ils chanteront",
    )
    fun `audibly different persons are not twins`(
        verbId: String,
        tense: ConjugationTense,
        person: ConjugationPerson,
        input: String,
    ) {
        val result = check(input, card(verbId, tense, person))
        assertEquals(DrillVerdict.WRONG_PRONOUN, result.verdict)
    }

    @ParameterizedTest
    @CsvSource(
        "etre, IMPARFAIT, JE, j'etais",
        "etre, PRESENT, VOUS, vous etes",
        "ecouter, PRESENT, JE, j'ecoute",
        "chanter, IMPARFAIT, NOUS, nous chantîons",
    )
    fun `right letters with wrong accents are an accent miss`(
        verbId: String,
        tense: ConjugationTense,
        person: ConjugationPerson,
        input: String,
    ) {
        assertEquals(DrillVerdict.ACCENT_MISS, check(input, card(verbId, tense, person)).verdict)
    }

    @ParameterizedTest
    @CsvSource(
        "aimer, PRESENT, JE, je aime",
        "aimer, PRESENT, JE, jaime",
        "etre, IMPARFAIT, JE, je étais",
        "etre, PRESENT, NOUS, noussommes",
    )
    fun `elision and spacing slips are an elision miss`(
        verbId: String,
        tense: ConjugationTense,
        person: ConjugationPerson,
        input: String,
    ) {
        assertEquals(DrillVerdict.ELISION_MISS, check(input, card(verbId, tense, person)).verdict)
    }

    @ParameterizedTest
    @CsvSource(
        // Heard "tu chantes", wrote another person perfectly conjugated.
        "chanter, PRESENT, TU, nous chantons",
        "etre, PRESENT, JE, tu es",
        "aller, FUTUR, NOUS, vous irez",
        // Accent-lenient: a hearing slip plus an accent slip is still a hearing slip.
        "etre, IMPARFAIT, TU, j'etais",
    )
    fun `a correct form for another person is a hearing slip`(
        verbId: String,
        tense: ConjugationTense,
        person: ConjugationPerson,
        input: String,
    ) {
        assertEquals(DrillVerdict.WRONG_PRONOUN, check(input, card(verbId, tense, person)).verdict)
    }

    @ParameterizedTest
    @CsvSource(
        "etre, PRESENT, JE, je sui, 6",
        // 'nous chantons' (présent) for 'nous chanterons' (futur): tense confusion
        // is a real learning target, so it climbs the ladder — diverges after 'nous chant'.
        "chanter, FUTUR, NOUS, nous chantons, 10",
        "etre, PRESENT, NOUS, nous somme, 10",
        "dire, PRESENT, VOUS, vous disez, 7",
    )
    fun `wrong answers report where they diverge`(
        verbId: String,
        tense: ConjugationTense,
        person: ConjugationPerson,
        input: String,
        expectedPrefix: Int,
    ) {
        val result = check(input, card(verbId, tense, person))
        assertEquals(DrillVerdict.WRONG, result.verdict)
        assertEquals(expectedPrefix, result.matchedPrefixLength)
    }

    @Test
    fun `expected answer for a blank excludes the subject`() {
        val result = check("n'importe quoi", card("aller", ConjugationTense.FUTUR, ConjugationPerson.JE))
        assertEquals("irai", result.expected)
    }

    @Test
    fun `every visible question accepts its verb without requiring a repeated pronoun`() {
        for (verb in FrenchVerbs.all) for (tense in ConjugationTense.entries) {
            ConjugationPerson.entries.forEach { person ->
                val card = card(verb.id, tense, person)
                val cue = card.cue
                assertEquals(cue.phrase, cue.blank.replace("___", cue.answer))
                assertTrue("/" !in cue.subject)
                cue.acceptedForms.forEach { form ->
                    assertEquals(DrillVerdict.CORRECT, check(form, card).verdict)
                    assertEquals(DrillVerdict.CORRECT, check(cue.withSubject(form), card).verdict)
                    assertEquals(form, check(form, card).expected)
                }
            }
        }
    }

    @ParameterizedTest
    @CsvSource(
        "aller, IL_ELLE, est allé",
        "aller, IL_ELLE, est allées",
        "venir, ILS_ELLES, sont venus",
        "partir, ILS_ELLES, sont partie",
        "partir, NOUS, sommes partie",
        "avoir, JE, ai eue",
        "aller, JE, sont allées",
    )
    fun `wrong agreement and number cannot earn credit`(
        verb: String,
        person: ConjugationPerson,
        input: String,
    ) {
        val card = card(verb, ConjugationTense.PASSE_COMPOSE, person)
        assertTrue(check(input, card).verdict != DrillVerdict.CORRECT)
    }

    @Test
    fun `reviews alternate third person agreement in the question audio and grading`() {
        val feminine = card("aller", ConjugationTense.PASSE_COMPOSE, ConjugationPerson.IL_ELLE)
        val masculine = feminine.copy(box = 1)
        assertEquals("elle ___", feminine.cue.blank)
        assertEquals("elle est allée", feminine.prompt)
        assertEquals("Conjugue le verbe aller au passé composé avec le pronom elle au singulier.", feminine.spokenClue)
        assertEquals("il ___", masculine.cue.blank)
        assertEquals("il est allé", masculine.prompt)
        assertEquals("Conjugue le verbe aller au passé composé avec le pronom il au singulier.", masculine.spokenClue)
        assertEquals(DrillVerdict.CORRECT, check("est allé", masculine).verdict)
        assertEquals(DrillVerdict.WRONG, check("est allée", masculine).verdict)
        assertEquals(DrillVerdict.WRONG, check("est allé", feminine).verdict)
        assertEquals(feminine.cue, feminine.copy(box = 2).cue)

        val plural = feminine.copy(person = ConjugationPerson.ILS_ELLES)
        assertEquals("elles sont allées", plural.prompt)
        assertTrue(plural.spokenClue.contains("elles au pluriel"))
        assertEquals("ils sont allés", plural.copy(box = 1).prompt)
        assertEquals(DrillVerdict.WRONG, check("sont allées", plural.copy(box = 1)).verdict)
    }
}
