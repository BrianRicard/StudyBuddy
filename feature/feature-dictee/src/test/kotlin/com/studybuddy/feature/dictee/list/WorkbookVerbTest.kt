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

    @Test
    fun `present-tense notes open only the printed choices in workbook order`() {
        val expected = mapOf(
            "1_4" to listOf("aimer"),
            "2_1" to listOf("finir"),
            "2_2" to listOf("avoir", "etre"),
            "2_3" to listOf("aller"),
            "2_4" to listOf("aimer", "finir", "avoir", "etre", "aller"),
        )
        for ((unit, verbs) in expected) {
            for (suffix in listOf("", "_child_A")) {
                val choices = drills("fr_dictee_unite_$unit$suffix")
                assertEquals(
                    verbs.map { "conjugation/drill/CELL?verbId=$it&tense=PRESENT" },
                    choices.map { it.drillRoute() },
                )
            }
        }
        assertEquals(listOf("avoir", "être"), drills("fr_dictee_unite_2_2").map { it.verb.infinitive })
    }

    @Test
    fun `chapter three reuses the verbs in the imperfect tense`() {
        for (suffix in listOf("", "_child_A")) {
            assertEquals(
                "conjugation/drill/CELL?verbId=aimer&tense=IMPARFAIT",
                drills("fr_dictee_unite_3_1$suffix").single().drillRoute(),
            )
            assertEquals(
                "conjugation/drill/CELL?verbId=finir&tense=IMPARFAIT",
                drills("fr_dictee_unite_3_2$suffix").single().drillRoute(),
            )
        }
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
