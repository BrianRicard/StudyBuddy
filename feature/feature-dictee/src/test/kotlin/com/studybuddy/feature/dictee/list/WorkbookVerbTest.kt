package com.studybuddy.feature.dictee.list

import com.studybuddy.core.domain.model.DicteeList
import com.studybuddy.feature.dictee.navigation.presentDrillRoute
import kotlinx.datetime.Instant
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class WorkbookVerbTest {
    private fun route(id: String, language: String = "fr"): String? {
        val now = Instant.fromEpochMilliseconds(0)
        val list = DicteeList(id, "child_A", "Unité 1.4", language, createdAt = now, updatedAt = now)
        return DicteeListItem(list).presentVerb?.presentDrillRoute()
    }

    @Test
    fun `the two verb study notes open the corresponding present-tense drill for each profile`() {
        for (suffix in listOf("", "_child_A")) {
            assertEquals(
                "conjugation/drill/CELL?verbId=aimer&tense=PRESENT",
                route("fr_dictee_unite_1_4$suffix"),
            )
            assertEquals(
                "conjugation/drill/CELL?verbId=finir&tense=PRESENT",
                route("fr_dictee_unite_2_1$suffix"),
            )
        }
    }

    @Test
    fun `titles and other profiles cannot add a verb shortcut`() {
        assertNull(route("fr_dictee_unite_1_3"))
        assertNull(route("fr_dictee_unite_1_4_child_B"))
        assertNull(route("fr_dictee_unite_2_1", "en"))
        assertNull(route("custom"))
    }
}
