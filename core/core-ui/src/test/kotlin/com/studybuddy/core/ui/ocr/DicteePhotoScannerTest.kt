package com.studybuddy.core.ui.ocr

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DicteePhotoScannerTest {
    @Test
    fun keepsGrammarVariantsWithoutHeadingsOrHandwrittenExercises() {
        val sheet = """
            Chapitre 1
            Unité 1.1
            Noms   Adjectifs   Verbes   Autres mots
            boîte / boite OR (f.)    étoile (f.) point (m.)
            enfant (m. et f.)    or (m.)    moi (pron.)
            clé / clef (f.)    écrire    préparer
            à l’étude : avoir, être, aller
            à l’indicatif présent
            Je regroupe des mots
            Mots avec le son [oin]
            loin
            Unité 1.2
            Déterminants
            quel • quels / quelle • quelles
            professeur / professeure
            hôpital • hôpitaux (m.)
            paraître / paraitreOR
            à tous les temps
        """.trimIndent()
        assertEquals(
            listOf(
                "boîte", "boite", "étoile", "point", "enfant", "or", "moi", "clé", "clef", "écrire",
                "préparer", "quel", "quels", "quelle", "quelles", "professeur", "professeure",
                "hôpital", "hôpitaux", "paraître", "paraitre",
            ),
            DicteeOcrParser.extractWords(sheet),
        )
    }

    @Test
    fun normalizesSplitPunctuationAndAccentsWithoutCollapsingDistinctSpellings() {
        val sheet = """
            après - midi (m. ou f.)    avant‑midi (m. ou f.)
            quelqu’ un • quelques-uns / quelqu’une • quelques-unes (pron.)
            sans que (conj.)  aujourd ’ hui (adv.)
            1. l’ école 2. L'ÉCOLE
            3) ou 4) où
            4- aber    5- für
        """.trimIndent() + "\nL'E\u0301cole"
        assertEquals(
            listOf(
                "après-midi", "avant-midi", "quelqu'un", "quelques-uns", "quelqu'une", "quelques-unes",
                "sans que", "aujourd'hui", "l'école", "ou", "où", "aber", "für",
            ),
            DicteeOcrParser.extractWords(sheet),
        )
    }

    @Test
    fun skipsLabelsAndMalformedFragmentsButKeepsTheNounDate() {
        val raw = "Nom :\nDate\nDate : 12/04/2026\nWoche 3\n1o. w@ll\n(m.)\nDate (f.)\nminute (min) (f.)"
        assertEquals(listOf("Date", "minute"), DicteeOcrParser.extractWords(raw))
    }

    @Test
    fun reviewCountsOnlyNewSpellingsWithoutChangingManualEntries() {
        val original = listOf("D’abord", "a\u0300 demain", "après–midi")
        val additions = DicteeOcrParser.newWords(
            listOf("d'abord", "à\u00a0demain", "après-midi", "ou", "où", " OU ", ""),
            original,
        )
        assertEquals(listOf("ou", "où"), additions)
    }

    @Test
    fun wideGapsSeparateColumnsButOrdinarySpacesKeepPhrasesTogether() {
        val row = joinCells(
            listOf(
                WordBox("au", 8, 25, 12),
                WordBox("revoir", 31, 75, 12),
                WordBox("bonjour", 135, 190, 14),
                WordBox("la", 260, 274, 13),
                WordBox("mer", 278, 306, 13),
            ),
        )
        assertEquals(listOf("au revoir", "bonjour", "la mer"), DicteeOcrParser.extractWords(row))
    }

    @Test
    fun retryAmbiguousAndSparseScansAndPreferTheClearOrientation() {
        val sideways = DicteeScan(listOf("oo", "rle", "ol", "we", "ze"), 0.2f)
        val sparse = DicteeScan(listOf("chat"), 0.92f)
        val clear = DicteeScan(listOf("chat", "chien", "oiseau", "lapin"), 0.93f)
        assertFalse(sideways.isReadable)
        assertFalse(sparse.isReadable)
        assertTrue(clear.isReadable)
        assertTrue(clear.score > sideways.score)
        assertTrue(clear.score > sparse.score)
    }
}
