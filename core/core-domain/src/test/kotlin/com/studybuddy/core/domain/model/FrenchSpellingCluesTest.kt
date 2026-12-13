package com.studybuddy.core.domain.model

import com.studybuddy.core.common.locale.SupportedLocale
import java.util.Locale
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class FrenchSpellingCluesTest {
    @Test
    fun `sound-alike words use different contexts and the voice fills the gap`() {
        val pairs = listOf(
            "leur" to "leurs", "an" to "en", "quelque" to "quelques",
            "seul" to "seule", "sel" to "sels", "tache" to "tâche",
            "cane" to "canne", "son" to "sont", "champ" to "chant", "compter" to "conter",
        )
        for ((a, b) in pairs) {
            assertNotEquals(frenchSpellingClue(a), frenchSpellingClue(b))
            for (word in listOf(a, b)) {
                val clue = requireNotNull(frenchSpellingClue(word))
                assertTrue(clue.contains("___"))
                val prompt = frenchSpellingPrompt(word)
                assertTrue(prompt.startsWith(clue.replace("___", word)))
                assertTrue(prompt.endsWith(word))
            }
        }
        assertEquals(frenchSpellingClue("aujourd’hui"), frenchSpellingClue("aujourd'hui"))
        assertNull(frenchSpellingClue("zébu"))
        assertEquals("zébu", frenchSpellingPrompt("zébu"))
    }

    @Test
    fun `regional French imports keep the right language and voice`() {
        listOf("fr", "FR", "fr_CA", "fr-CA", "fr-FR").forEach { assertTrue(isHomeworkLanguage(it)) }
        assertFalse(isHomeworkLanguage("de-DE"))
        assertEquals("fr-CA", SupportedLocale.normalizedTag(" FR_ca "))
        assertEquals(Locale.CANADA_FRENCH, SupportedLocale.voiceLocale("fr_CA"))
        assertEquals(Locale.FRANCE, SupportedLocale.voiceLocale("fr-FR"))
        assertEquals(Locale.FRENCH, SupportedLocale.voiceLocale("FR"))
    }

    @Test
    fun `each school word has one written gap and a spoken sentence followed by the target`() {
        val words = """
            alphabet boîte bonjour bonsoir coin étoile mois point septembre soin trottoir boire croire rejoindre valoir moi
            amoureux choix moyen pays prix rayon voyage zoo fixe joyeux vieux payer assez chez mieux
            abri adulte allure amour autobus avion enfant herbe invitation or horrible avaler écouter habiter oublier
            âge année bâton clé crème hôpital lumière métier mètre minute téléphone télévision pâle écrire préparer rêver
            joue lapin lapine octobre ours ourse partie professeur professeure rat rate renard renarde
            quel quels quelle quelles courir découvrir mourir nourrir réussir
            canard cane docteur docteure mort morte brutal brutale dur dure méchant méchante ouvert ouverte
            rond ronde cacher coucher marcher
            chaise costume cuisine fraise poussin saison troisième usine visite voisin voisine plusieurs
            mauvais mauvaise choisir déposer laisser
            course crise sabot salut soie son sorte suite trésor vitesse juste possible poser pousser secouer
            ampoule champ décembre exemple jambe nombre novembre ombre temps important importante sombre
            compter embrasser remplir sembler ensemble
            bateau bureau cadeau cause château faute genou haut hauteur lieu milieu museau nouveau nouvelle
            ruisseau beau bel belle haute sauter sauver
        """.trimIndent().split(Regex("\\s+"))
        assertEquals(173, words.distinct().size)
        for (word in words + listOf("boite", "clef", "mettre")) {
            val clue = requireNotNull(frenchSpellingClue(word)) { word }
            assertEquals(2, clue.split("___").size, word)
            assertFalse(Regex("\\b$word\\b", RegexOption.IGNORE_CASE).containsMatchIn(clue), word)
            val spoken = frenchSpellingPrompt(word)
            assertTrue(spoken.startsWith(clue.replace("___", word)), word)
            assertTrue(spoken.endsWith(" $word"), word)
        }
        assertEquals(frenchSpellingClue("clé"), frenchSpellingClue("CLEF"))
        assertEquals(frenchSpellingClue("boîte"), frenchSpellingClue("Boite"))
        assertEquals("clef", frenchSpellingVariant(" CLE\u0301 "))
        assertEquals("boîte", frenchSpellingVariant("boite"))
        assertNull(frenchSpellingVariant("tâche"))
    }

    @Test
    fun `the surrounding sentence identifies number gender and meaning`() {
        for ((word, cue) in mapOf(
            "quel" to "est ton livre", "quels" to "sont tes livres",
            "quelle" to "est ta couleur", "quelles" to "sont tes couleurs",
            "professeur" to "Mon ___", "professeure" to "Ma ___",
            "rat" to "Un petit ___ gris", "rate" to "la femelle",
            "mètre" to "centimètres", "mettre" to "la table",
            "mois" to "Février", "moi" to "près de",
            "docteur" to "Le ___", "docteure" to "La ___",
            "brutal" to "Le freinage", "brutale" to "La chute",
            "voisin" to "Mon ___", "voisine" to "Ma ___",
            "son" to "le ___ de la cloche", "sont" to "Les oiseaux ___",
            "champ" to "___ de blé", "chant" to "___ des oiseaux",
            "important" to "Ce message", "importante" to "Cette règle",
            "nouveau" to "Mon ___ vélo", "nouvelle" to "Ma ___ bicyclette",
            "beau" to "Quel ___ jardin", "bel" to "Quel ___ arbre", "belle" to "Quelle ___ fleur",
            "haut" to "Le mur", "haute" to "La tour",
        )) {
            assertTrue(cue in requireNotNull(frenchSpellingClue(word)), word)
        }
    }
}
