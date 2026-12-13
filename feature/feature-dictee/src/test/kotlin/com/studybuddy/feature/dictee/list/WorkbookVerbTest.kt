package com.studybuddy.feature.dictee.list

import com.studybuddy.core.domain.model.DicteeList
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
    fun `titles and other profiles cannot add a verb shortcut`() {
        assertTrue(drills("fr_dictee_unite_1_3").isEmpty())
        assertTrue(drills("fr_dictee_unite_1_4_child_B").isEmpty())
        assertTrue(drills("fr_dictee_unite_2_4_child_B").isEmpty())
        assertTrue(drills("fr_dictee_unite_2_1", "en").isEmpty())
        assertTrue(drills("custom").isEmpty())
    }
}
