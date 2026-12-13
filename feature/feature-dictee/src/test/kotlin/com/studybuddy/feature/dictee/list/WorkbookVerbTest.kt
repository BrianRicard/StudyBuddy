package com.studybuddy.feature.dictee.list

import com.studybuddy.core.domain.model.DicteeList
import com.studybuddy.core.domain.model.conjugation.AtelierCard
import com.studybuddy.core.domain.model.conjugation.ConjugationPerson
import com.studybuddy.core.domain.model.conjugation.ConjugationTense
import com.studybuddy.feature.dictee.navigation.drillRoute
import kotlinx.datetime.Instant
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class WorkbookVerbTest {
    private fun drills(id: String, language: String = "fr"): List<WorkbookDrill> {
        val now = Instant.fromEpochMilliseconds(0)
        val list = DicteeList(id, "child_A", "Unité 1.4", language, createdAt = now, updatedAt = now)
        return DicteeListItem(list).workbookDrills
    }

    private fun assertRoutes(unit: String, tense: String, vararg verbs: String) {
        for (suffix in listOf("", "_child_A")) {
            val choices = drills("fr_dictee_unite_$unit$suffix")
            assertEquals(
                verbs.map { "conjugation/drill/CELL?verbId=$it&tense=$tense" },
                choices.map { it.drillRoute() },
                "Unit $unit$suffix",
            )
        }
    }

    @Test
    fun `present-tense notes open only the printed choices in workbook order`() {
        assertRoutes("1_4", "PRESENT", "aimer")
        assertRoutes("2_1", "PRESENT", "finir")
        assertRoutes("2_2", "PRESENT", "avoir", "etre")
        assertRoutes("2_3", "PRESENT", "aller")
        assertRoutes("2_4", "PRESENT", "aimer", "finir", "avoir", "etre", "aller")
        assertEquals(listOf("avoir", "être"), drills("fr_dictee_unite_2_2").map { it.verb.infinitive })
    }

    @Test
    fun `chapter three reuses the verbs in the imperfect tense`() {
        assertRoutes("3_1", "IMPARFAIT", "aimer")
        assertRoutes("3_2", "IMPARFAIT", "finir")
        assertRoutes("3_3", "IMPARFAIT", "avoir", "etre")
        assertRoutes("3_4", "IMPARFAIT", "aller")
        assertRoutes("3_5", "IMPARFAIT", "aimer", "finir", "avoir", "etre", "aller")
    }

    @Test
    fun `chapter four uses the simple future`() {
        assertRoutes("4_1", "FUTUR", "aimer")
        assertRoutes("4_2", "FUTUR", "finir")
        assertRoutes("4_3", "FUTUR", "avoir", "etre")
        assertRoutes("4_4", "FUTUR", "aller")
        assertRoutes("4_5", "FUTUR", "aimer", "finir", "avoir", "etre", "aller")
    }

    @Test
    fun `chapter five introduces the present conditional`() {
        assertRoutes("5_1", "CONDITIONNEL", "aimer")
    }

    @Test
    fun `chapter six offers each supported tense once for each printed verb`() {
        val units = mapOf("6_4" to listOf("finir"), "6_5" to listOf("avoir", "etre", "aller"))
        for ((unit, verbs) in units) {
            val routes = verbs.flatMap { verb ->
                ConjugationTense.entries.map { tense -> "conjugation/drill/CELL?verbId=$verb&tense=${tense.name}" }
            }
            for (suffix in listOf("", "_child_A")) {
                val choices = drills("fr_dictee_unite_$unit$suffix")
                assertEquals(routes, choices.map { it.drillRoute() })
                for (choice in choices) {
                    for (person in ConjugationPerson.entries) {
                        val card = AtelierCard(choice.verb, choice.tense, person, box = 0, isNew = false)
                        assertTrue(card.cue.subject.isNotBlank() && card.cue.answer.isNotBlank())
                        assertTrue(card.cue.blank.startsWith(card.cue.subject))
                    }
                }
            }
        }
    }

    @Test
    fun `compound drills use elision for avoir and agreement with être`() {
        val choices = drills("fr_dictee_unite_6_4") + drills("fr_dictee_unite_6_5")
        val compound = choices.filter { it.tense == ConjugationTense.PASSE_COMPOSE }
        assertEquals(
            listOf("j'ai fini", "j'ai eu", "j'ai été", "je suis allé"),
            compound.map { it.verb.cue(it.tense, ConjugationPerson.JE).phrase },
        )
        val aller = compound.single { it.verb.id == "aller" }
        assertEquals("elles sont allées", aller.verb.cue(aller.tense, ConjugationPerson.ILS_ELLES).phrase)
        assertTrue("suis allée" in aller.verb.cue(aller.tense, ConjugationPerson.JE).acceptedForms)
    }

    @Test
    fun `titles and other profiles cannot add a verb shortcut`() {
        assertTrue(drills("fr_dictee_unite_1_3").isEmpty())
        assertTrue(drills("fr_dictee_unite_1_4_child_B").isEmpty())
        assertTrue(drills("fr_dictee_unite_2_4_child_B").isEmpty())
        assertTrue(drills("fr_dictee_unite_2_1", "en").isEmpty())
        assertTrue(drills("fr_dictee_unite_6_5_child_B").isEmpty())
        assertTrue(drills("fr_dictee_unite_6_4", "de").isEmpty())
        assertTrue(drills("custom").isEmpty())
    }
}
