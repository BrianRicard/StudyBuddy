package com.studybuddy.feature.dictee.practice

import com.studybuddy.feature.dictee.R
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SpellingClueTest {
    private fun score(
        word: String,
        answer: String,
        strict: Boolean = true,
    ) = DicteeScorer.scoreWord(word, answer, "fr-CA", accentStrict = strict)

    @Test
    fun `a z in maison points to the sound of s only at a French intervocalic substitution`() {
        val result = score("Maison", "MAIZON")
        assertEquals(SpellingClue(3, R.string.spelling_between_vowels), result.spellingClues(true).single())
        assertEquals(R.string.spelling_change, result.spellingClues(false).single().explanation)
        for ((word, answer) in listOf("sac" to "zac", "piste" to "pizte", "tapis" to "tapiz")) {
            val clue = score(word, answer).spellingClues(true).single()
            assertEquals(R.string.spelling_consonant, clue.explanation)
        }
    }

    @Test
    fun `workbook hints explain ss and m before b or p only in the right context`() {
        for ((word, answer) in listOf("poussin" to "pousin", "pousser" to "pouser", "vitesse" to "vitese")) {
            val scored = score(word, answer)
            assertEquals(R.string.spelling_double_s, scored.spellingClues(true).single().explanation)
            assertEquals(R.string.spelling_gap, scored.spellingClues(false).single().explanation)
        }
        for ((word, answer) in listOf("champ" to "chanp", "ombre" to "onbre", "remplir" to "replir")) {
            val scored = score(word, answer)
            assertEquals(R.string.spelling_before_bp, scored.spellingClues(true).single().explanation)
        }
        assertEquals(R.string.spelling_consonant, score("amour", "anour").spellingClues(true).single().explanation)
        assertEquals("ouverte", score("ouvert", "ouver").spellingClues(true).single().relatedWord)
    }

    @Test
    fun `hidden gaps and changed letters use only the submitted glyphs`() {
        val result = score("pomme", "pome")
        val clue = result.spellingClues(true).single()
        assertEquals(R.string.spelling_double, clue.explanation)
        assertEquals('□', result.scoredLetters[clue.position].attemptGlyph())
        assertEquals("pome", result.scoredLetters.map { it.attemptGlyph() }.filterNot { it == '□' }.joinToString(""))
        val extra = score("chat", "chats").spellingClues(true).single()
        assertEquals(SpellingClue(4, R.string.spelling_extra), extra)
        assertEquals("maizon", score("maison", "maizon").scoredLetters.map { it.attemptGlyph() }.joinToString(""))
    }

    @Test
    fun `silent ending clues need a known word family and a French target`() {
        val chat = score("CHAT", "cha")
        assertEquals(SpellingClue(3, R.string.spelling_silent, "chaton"), chat.spellingClues(true).single())
        assertEquals(R.string.spelling_gap, chat.spellingClues(false).single().explanation)
        val unknown = score("sac", "sa").spellingClues(true).single()
        assertNull(unknown.relatedWord)
        assertEquals(R.string.spelling_consonant, unknown.explanation)
    }

    @Test
    fun `the lesson follows grading for accent marks and accepted variations`() {
        assertTrue(score("école", "ecole", strict = false).spellingClues(true).isEmpty())
        assertTrue(score("École", "e\u0301cole").spellingClues(true).isEmpty())
        assertTrue(score("chat", "").spellingClues(true).isEmpty())
        val mixed = score("école", "ecolee", strict = false)
        assertEquals(R.string.spelling_extra, mixed.spellingClues(true).single().explanation)
        assertEquals('e', mixed.scoredLetters.first().attemptGlyph())
        assertEquals(R.string.spelling_mark, score("école", "ecole").spellingClues(false).single().explanation)
    }

    @Test
    fun `the first clue names the relevant pattern`() {
        val examples = listOf(
            Triple("agneau", "aneau", R.string.spelling_gn),
            Triple("danger", "danjer", R.string.spelling_soft_g),
            Triple("mer", "mère", R.string.spelling_mer),
            Triple("fol", "fou", R.string.spelling_fol),
            Triple("journaux", "journals", R.string.spelling_plural_aux),
            Triple("travaux", "travail", R.string.spelling_plural_aux),
            Triple("brutales", "brutale", R.string.spelling_plural_s),
            Triple("bonshommes", "bonhommes", R.string.spelling_bonshommes),
            Triple("camion", "kamion", R.string.spelling_hard_c),
            Triple("cinéma", "sinéma", R.string.spelling_soft_c),
            Triple("ventre", "vantre", R.string.spelling_en),
            Triple("bande", "bende", R.string.spelling_an),
            Triple("faim", "fin", R.string.spelling_faim),
            Triple("pin", "pain", R.string.spelling_pin),
            Triple("chant", "champ", R.string.spelling_chant),
            Triple("pot", "peau", R.string.spelling_pot),
            Triple("salle", "sale", R.string.spelling_double),
            Triple("guerre", "guere", R.string.spelling_double),
            Triple("appartement", "apartement", R.string.spelling_double),
            Triple("rappeler", "rapeler", R.string.spelling_double),
            Triple("lièvre", "lèvre", R.string.spelling_lievre),
            Triple("lèvre", "lièvre", R.string.spelling_levre),
            Triple("vacances", "vacance", R.string.spelling_vacances),
            Triple("poids", "pois", R.string.spelling_poids),
            Triple("question", "qestion", R.string.spelling_qu),
            Triple("meilleure", "meilleur", R.string.spelling_feminine),
            Triple("quelqu’un", "quelquun", R.string.spelling_apostrophe),
            Triple("quelques-unes", "quelquesunes", R.string.spelling_hyphen),
            Triple("sans que", "sansque", R.string.spelling_space),
            Triple("bel", "beau", R.string.spelling_bel),
            Triple("beau", "belle", R.string.spelling_beau),
            Triple("belle", "bel", R.string.spelling_belle),
            Triple("son", "sont", R.string.spelling_son),
            Triple("champ", "chant", R.string.spelling_champ),
            Triple("docteure", "docteur", R.string.spelling_feminine),
            Triple("brutal", "brutale", R.string.spelling_masculine),
            Triple("bateau", "bato", R.string.spelling_eau),
            Triple("bateau", "batau", R.string.spelling_eau),
            Triple("école", "ecole", R.string.spelling_acute),
            Triple("mère", "mére", R.string.spelling_grave),
            Triple("château", "chateau", R.string.spelling_circumflex),
            Triple("Noël", "Noel", R.string.spelling_trema),
            Triple("garçon", "garcon", R.string.spelling_cedilla),
            Triple("tache", "tâche", R.string.spelling_plain),
            Triple("mot", "motz", R.string.spelling_extra),
            Triple("sac", "soc", R.string.spelling_vowel),
            Triple("parce que", "parceque", R.string.spelling_space),
            Triple("aujourd’hui", "aujourdhui", R.string.spelling_apostrophe),
            Triple("peut-être", "peutêtre", R.string.spelling_hyphen),
        )
        examples.forEach { (target, answer, explanation) ->
            assertEquals(explanation, score(target, answer).spellingClues(true).single().explanation, target)
        }
    }

    @Test
    fun `workbook contrasts give one French clue at the first mismatch and respect the target meaning`() {
        val examples = listOf(
            Triple("demi", "demie", R.string.spelling_demi),
            Triple("demie", "demi", R.string.spelling_demie),
            Triple("droite", "droit", R.string.spelling_feminine),
            Triple("lent", "lente", R.string.spelling_masculine),
            Triple("verre", "vert", R.string.spelling_verre),
            Triple("verre", "vers", R.string.spelling_verre),
            Triple("verre", "ver", R.string.spelling_verre),
            Triple("vert", "verre", R.string.spelling_vert),
            Triple("vers", "verre", R.string.spelling_vers),
            Triple("conte", "compte", R.string.spelling_conte),
            Triple("conte", "comte", R.string.spelling_conte),
            Triple("compte", "conte", R.string.spelling_compte),
            Triple("compte", "comte", R.string.spelling_compte),
            Triple("mai", "mais", R.string.spelling_mai),
            Triple("mai", "mes", R.string.spelling_mai),
            Triple("mais", "mai", R.string.spelling_mais),
            Triple("mais", "MES", R.string.spelling_mais),
            Triple("mes", "mai", R.string.spelling_mes),
            Triple("mes", "mais", R.string.spelling_mes),
            Triple("bientôt", "bien tôt", R.string.spelling_bientot),
            Triple("aussitôt", "aussi tôt", R.string.spelling_aussitot),
            Triple("chacune", "chacun", R.string.spelling_feminine),
            Triple("fer", "faire", R.string.spelling_fer),
            Triple("faire", "fer", R.string.spelling_faire),
            Triple("marché", "marcher", R.string.spelling_marche),
            Triple("marcher", "MARCHE\u0301", R.string.spelling_marcher),
            Triple("part", "par", R.string.spelling_part),
            Triple("premier", "première", R.string.spelling_premier),
            Triple("première", "premier", R.string.spelling_premiere),
        )
        examples.forEach { (target, answer, explanation) ->
            val result = score(target, answer)
            val firstError = result.scoredLetters.indexOfFirst { it.status != LetterStatus.CORRECT }
            assertEquals(SpellingClue(firstError, explanation), result.spellingClues(true).single(), target)
            assertTrue(result.spellingClues(false).none { it.explanation == explanation }, target)
        }
        assertEquals("droite", score("droit", "droi").spellingClues(true).single().relatedWord)
        assertEquals(R.string.spelling_acute, score("marché", "marche").spellingClues(true).single().explanation)
        assertTrue(score("marché", "marche", strict = false).spellingClues(true).isEmpty())
    }

    @Test
    fun `time words and phrases keep accents and separators as independent clues`() {
        val examples = listOf(
            Triple("après-midi", "apres midi", listOf(R.string.spelling_grave, R.string.spelling_hyphen)),
            Triple("avant-midi", "avantmidi", listOf(R.string.spelling_hyphen)),
            Triple("été", "ete", listOf(R.string.spelling_acute, R.string.spelling_acute)),
            Triple("aujourd’hui", "aujourd hui", listOf(R.string.spelling_apostrophe)),
            Triple("bientôt", "bientot", listOf(R.string.spelling_circumflex)),
            Triple("aussitôt", "aussitot", listOf(R.string.spelling_circumflex)),
            Triple("dès que", "desque", listOf(R.string.spelling_grave, R.string.spelling_space)),
            Triple("dès que", "dès-que", listOf(R.string.spelling_space)),
        )
        examples.forEach { (word, answer, expected) ->
            assertEquals(expected, score(word, answer).spellingClues(true).map { it.explanation }, word)
        }
        val relaxed = score("dès que", "desque", strict = false)
        assertEquals(SpellingClue(3, R.string.spelling_space), relaxed.spellingClues(true).single())
        assertTrue(score("aujourd’hui", "AUJOURD'HUI").spellingClues(true).isEmpty())
        assertTrue(score("dès que", "de\u0300s que").spellingClues(true).isEmpty())
    }

    @Test
    fun `multiple clues keep their aligned positions as the child moves across the word`() {
        val clues = score("école", "ecol").spellingClues(true)
        assertEquals(listOf(0, 4), clues.map { it.position })
        assertEquals(listOf(R.string.spelling_acute, R.string.spelling_vowel), clues.map { it.explanation })
    }
}
