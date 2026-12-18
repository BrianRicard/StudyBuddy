package com.studybuddy.feature.home

import com.studybuddy.core.common.practice.PracticeKey
import com.studybuddy.core.domain.model.DicteeList
import com.studybuddy.core.ui.navigation.StudyBuddyRoutes
import kotlinx.datetime.Instant
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ClubhouseHomeworkTest {
    private val time = Instant.fromEpochMilliseconds(1)
    private val list = DicteeList("spring", "child", "Le printemps", "fr", 4, 0, time, time)
    private val draft = PracticeKey("child", 1, "2026-12-12", "dictee", "LIST", "spring")
    private val drill = draft.copy(subject = "tables", mode = "TABLE", target = "7", style = "MULTIPLICATION")

    @Test
    fun `direct and resumed dictée routes require a list owned by the current child`() {
        val link = dicteeLink("child", listOf(list), "spring", draft)
        assertEquals(StudyBuddyRoutes.dicteePractice("spring"), link.route)
        assertEquals(list.title, link.label)
        assertTrue(link.resume)
        assertEquals(StudyBuddyRoutes.DICTEE_LISTS, dicteeLink("sibling", listOf(list), "spring", draft).route)
        assertEquals(StudyBuddyRoutes.DICTEE_LISTS, dicteeLink("child", emptyList(), null, draft).route)
        val withReserved = list.copy(id = "a/b?x=1")
        assertEquals(
            StudyBuddyRoutes.dicteePractice("a%2Fb%3Fx%3D1"),
            dicteeLink("child", listOf(withReserved), withReserved.id, null).route,
        )
    }

    @Test
    fun `only unassigned homework can resume a garden or multi-list session`() {
        val garden = draft.copy(mode = "GARDEN", target = StudyBuddyRoutes.DICTEE_WORD_GARDEN_ID)
        val mixed = draft.copy(mode = "CHALLENGE", target = "spring|summer")
        val owned = listOf(list, list.copy(id = "summer"))
        assertEquals(StudyBuddyRoutes.dicteeWordGarden(), dicteeLink("child", owned, null, garden).route)
        assertEquals(
            StudyBuddyRoutes.dicteeChallenge(listOf("spring", "summer")),
            dicteeLink("child", owned, null, mixed).route,
        )
        assertFalse(dicteeLink("child", owned, "spring", mixed).resume)
        assertFalse(dicteeLink("child", listOf(list), null, mixed).resume)
    }

    @Test
    fun `table assignments take precedence over earlier drills and ignore malformed parameters`() {
        assertEquals(StudyBuddyRoutes.tablesDrill("TABLE", 7, "MULTIPLICATION"), tablesLink("7", null).route)
        assertEquals("× 7", tablesLink(null, drill).label)
        assertTrue(tablesLink("7", drill).resume)
        assertFalse(tablesLink("8", drill).resume)
        val twenty = drill.copy(target = "20")
        assertEquals(StudyBuddyRoutes.tablesDrill("TABLE", 20, "MULTIPLICATION"), tablesLink("20", null).route)
        assertTrue(tablesLink("20", twenty).resume)
        assertEquals("× 20", tablesLink(null, twenty).label)
        assertEquals(StudyBuddyRoutes.MATH_TABLES, tablesLink("21", null).route)
        assertEquals(StudyBuddyRoutes.MATH_TABLES, tablesLink("9?style=DIVISION", null).route)
        assertEquals(StudyBuddyRoutes.MATH_TABLES, tablesLink(null, drill.copy(mode = "unknown", target = null)).route)
        val revision = drill.copy(mode = "REVISION", target = null, style = "FACT_FAMILIES")
        assertEquals(StudyBuddyRoutes.tablesDrill("REVISION", null, "FACT_FAMILIES"), tablesLink(null, revision).route)
    }
}
