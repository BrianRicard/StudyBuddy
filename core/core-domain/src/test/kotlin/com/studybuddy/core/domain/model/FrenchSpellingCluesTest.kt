package com.studybuddy.core.domain.model

import com.studybuddy.core.common.locale.SupportedLocale
import java.util.Locale
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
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
            "verre" to "vers", "verre" to "vert", "vers" to "vert", "fer" to "faire",
            "marché" to "marcher", "conte" to "compte", "demi" to "demie",
            "mai" to "mais", "mai" to "mes", "mais" to "mes",
        )
        for ((a, b) in pairs) {
            val first = (0..2).map { requireNotNull(frenchSpellingClue(a, it)) }.toSet()
            val second = (0..2).map { requireNotNull(frenchSpellingClue(b, it)) }.toSet()
            assertEquals(3, first.size, a)
            assertEquals(3, second.size, b)
            assertTrue(first.intersect(second).isEmpty(), "$a / $b")
            for (word in listOf(a, b)) {
                val clue = requireNotNull(frenchSpellingClue(word))
                assertTrue(clue.contains("___"))
                val prompt = frenchSpellingPrompt(word)
                assertTrue(prompt.startsWith(clue.replace("___", word)))
                assertTrue(prompt.endsWith(word))
            }
        }
        assertNull(frenchSpellingClue("zébu", 2))
        assertEquals("zébu", frenchSpellingPrompt("zébu", 2))
    }

    @Test
    fun `printed and typed apostrophes share clues and preserve the assigned form in speech`() {
        val words = listOf(
            "aujourd'hui", "c'est", "s'est", "qu'", "lorsqu'", "parce qu'", "d'abord", "quelqu'un", "quelqu'une",
        )
        for (word in words) {
            for (turn in 0..2) {
                val clue = requireNotNull(frenchSpellingClue(word, turn)) { word }
                for (mark in listOf("'", "’", "ʼ")) {
                    val printed = word.replace("'", mark)
                    assertEquals(clue, frenchSpellingClue(printed.uppercase(), turn))
                    assertTrue(frenchSpellingPrompt(printed, turn).startsWith(clue.replace("___", printed)), printed)
                }
            }
        }
        val misspellings = listOf(
            "quelquun", "quelqu une", "quelques uns", "quelquesunes", "sansque",
            "aujourdhui", "après midi", "avant midi", "apres-midi", "dèsque", "des que",
        )
        for (misspelled in misspellings) {
            assertNull(frenchSpellingClue(misspelled), misspelled)
        }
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
    fun `every school word cycles through three distinct sentences with one gap and matching speech`() {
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
            agneau danger gorge goutte groupe langue ligne lion lionne magasin épais épaisse grand grande
            baigner changer gagner garder soigner
            fleuve mer rivière fier fière fou fol folle frais fraîche neuf neuve sec sèche permettre promettre remettre
            bonhomme bonshommes botte congé glace hôpital hôpitaux journal journaux métal métaux patin sapin
            travail travaux brutal brutaux brutale brutales vieux vieille glisser travailler
            camion cinéma corps cours morceau pièce service spectacle sucre surface certain certaine clair claire
            court courte continuer précipiter
            argent attention bande demande gens janvier pantalon plan restaurant ventre vêtement viande
            gentil gentille apprendre comprendre descendre présenter
            bain chagrin faim lendemain pin prochain prochaine recherche rire terrain terminer traverser
            vivre bien bientôt combien demain rien
            affaire bouteille février jouet mauvais mauvaise naissance sujet vinaigre meilleur meilleure
            aider paraître réveiller souhaiter
            bord but chant doigt dos fond jus nid poids pot repas retard vue joyeux joyeuse d’abord apporter
            approcher rouler
            mars ménage nuage passage plastique question village tranquille manquer remarquer presque
            quelqu’un quelques-uns quelqu’une quelques-unes
        """.trimIndent().split(Regex("\\s+")) + "sans que" + """
            après-midi automne avant-midi été hiver lendemain minuit printemps rapide raconter remonter
            aujourd’hui bientôt demain longtemps vite
            enfant facile jeune libre triste avancer montrer retrouver aussitôt car contre dedans dehors
        """.trimIndent().split(Regex("\\s+")) + "dès que" + """
            mais
            amoureux amoureuse avril bête demie droit droite ferme gauche mort morte demi diriger fermer
            offrir pleuvoir porter retenir
            balle ballon chasse chasseur chasseuse cri danse maladie malheur millier million tour verre mille
            lent lente lentement mal chasser crier danser retourner verser
            barbe bouchon chiffre conte couleur église enquête fil mai mine poche timide chacun chacune
            acheter espérer mener posséder préférer promener protéger
            fer mur murmure nourriture radio voiture dur dure environ attraper commencer consoler faire
            frapper occuper rencontrer revenir toucher tuer
            année congé lancer marché moitié part premier première santé sentier soirée soulier souper
            entrer marcher pencher tirer
            appartement courant guerre lèvre lièvre machine mari pierre pile poil poudre salle sourcil
            taille trou riche battre jeter rappeler
            août bas bonheur branche date film genre juillet juin parc photo réaction souvenir vacances
            basse perdre rendre reprendre sentir
        """.trimIndent().split(Regex("\\s+"))
        assertEquals(503, words.size)
        assertEquals(484, words.distinct().size)
        val repeats = words.groupingBy { it }.eachCount().filterValues { it > 1 }
        assertEquals(
            mapOf(
                "hôpital" to 2, "brutal" to 2, "brutale" to 2, "vieux" to 2,
                "mauvais" to 2, "mauvaise" to 2, "joyeux" to 2,
                "amoureux" to 2, "mort" to 2, "morte" to 2, "dur" to 2, "dure" to 2,
                "année" to 2, "congé" to 2, "marcher" to 2,
                "lendemain" to 2, "bientôt" to 2, "demain" to 2, "enfant" to 2,
            ),
            repeats,
        )
        for (word in words + listOf("boite", "clef", "fraiche", "paraitre", "aout", "mettre")) {
            val clues = (0..2).map { turn ->
                val clue = requireNotNull(frenchSpellingClue(word, turn)) { word }
                assertEquals(2, clue.split("___").size, word)
                assertFalse(Regex("\\b$word\\b", RegexOption.IGNORE_CASE).containsMatchIn(clue), word)
                val spoken = frenchSpellingPrompt(word, turn)
                assertTrue(spoken.startsWith(clue.replace("___", word)), word)
                assertTrue(spoken.endsWith(" $word"), word)
                clue
            }
            assertEquals(3, clues.distinct().size, word)
            assertEquals(clues, (3..5).map { frenchSpellingClue(word, it) }, word)
        }
    }

    @Test
    fun `accepted variants share a clue but the voice keeps the assigned spelling`() {
        val pairs = listOf(
            "clé" to "clef",
            "boîte" to "boite",
            "fraîche" to "fraiche",
            "paraître" to "paraitre",
            "août" to "aout",
        )
        for ((standard, variant) in pairs) {
            assertEquals(variant, frenchSpellingVariant(standard))
            assertEquals(standard, frenchSpellingVariant(variant))
            for (turn in 0..2) {
                val clue = requireNotNull(frenchSpellingClue(standard, turn))
                assertEquals(clue, frenchSpellingClue(variant.uppercase(), turn))
                for (spelling in listOf(standard, variant)) {
                    assertEquals(
                        clue.replace("___", spelling) + " Écris le mot manquant. " + spelling,
                        frenchSpellingPrompt(spelling, turn),
                    )
                }
            }
        }
        assertEquals("clef", frenchSpellingVariant(" CLE\u0301 "))
        assertEquals("aout", frenchSpellingVariant(" AOU\u0302T "))
        assertNull(frenchSpellingVariant("tâche"))
        assertNull(frenchSpellingVariant("hopital"))
        assertNull(frenchSpellingVariant("levre"))
        assertNull(frenchSpellingVariant("lievre"))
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
            "lion" to "Le ___", "lionne" to "La ___",
            "fier" to "Mon frère", "fière" to "Ma sœur",
            "fou" to "Mon chien", "fol" to "le ___ espoir", "folle" to "Ma chienne",
            "frais" to "Le pain", "fraîche" to "La limonade",
            "bonhomme" to "mon ___ de neige", "bonshommes" to "deux ___ de neige",
            "hôpital" to "à l’___", "hôpitaux" to "deux ___",
            "journal" to "le ___", "journaux" to "trois ___",
            "métal" to "un ___", "métaux" to "deux ___",
            "travail" to "mon ___", "travaux" to "Les ___",
            "brutaux" to "Les freinages", "brutales" to "Les chutes",
            "vieux" to "Un ___ chêne", "vieille" to "Une ___ horloge",
            "cours" to "de piano", "court" to "Le pantalon", "courte" to "Ma jupe",
            "gentil" to "Mon voisin", "gentille" to "Ma voisine",
            "prochain" to "samedi ___", "prochaine" to "la semaine ___",
            "meilleur" to "mon ___ ami", "meilleure" to "ma ___ amie",
            "joyeux" to "Mon frère", "joyeuse" to "Ma sœur",
            "d’abord" to "puis mes souliers",
            "quelqu’un" to "de ces garçons sait", "quelques-uns" to "des garçons savent",
            "quelqu’une" to "de ces filles sait", "quelques-unes" to "des filles savent",
            "sans que" to "___ je le voie",
            "après-midi" to "trois heures de l’___", "avant-midi" to "dix heures de l’___",
            "aujourd’hui" to "Hier", "lendemain" to "repartons le ___",
            "rapide" to "un animal très ___", "vite" to "courent très ___",
            "dedans" to "je reste ___", "dehors" to "allons jouer ___",
            "dès que" to "___ la cloche sonne",
            "mais" to "Il pleut ___ je joue", "mes" to "___ propres cahiers",
            "amoureux" to "Mon oncle", "amoureuse" to "Ma tante",
            "demi" to "midi et ___", "demie" to "deux heures et ___",
            "droit" to "Mon pied", "droite" to "la main",
            "chasseur" to "Le ___", "chasseuse" to "La ___",
            "verre" to "___ d’eau", "vers" to "___ le port", "vert" to "Le feu",
            "lent" to "Le petit escargot", "lente" to "La petite tortue", "lentement" to "avance",
            "conte" to "___ de fées", "compte" to "___ de mes billes",
            "chacun" to "___ des garçons", "chacune" to "___ des filles",
            "fer" to "Un aimant", "faire" to "Je vais ___ un gâteau",
            "tuer" to "___ le temps",
            "marché" to "des légumes au ___", "marcher" to "___ pieds nus",
            "premier" to "le ___ chapitre", "première" to "la ___ page",
            "avril" to "après mars", "mai" to "après avril",
            "lèvre" to "miette sur la ___", "lièvre" to "le ___ fait la course avec la tortue",
            "bas" to "Ce banc", "basse" to "Cette table",
            "date" to "la ___ du jour", "vacances" to "Les grandes ___ d’été",
            "juin" to "après mai", "juillet" to "après juin", "août" to "après juillet",
        )) {
            assertTrue(cue in requireNotNull(frenchSpellingClue(word)), word)
        }
    }
}
