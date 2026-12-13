package com.studybuddy.core.domain.model

import com.studybuddy.core.domain.model.LearningMode.DICTEE
import com.studybuddy.core.domain.model.LearningMode.READING
import com.studybuddy.core.domain.model.LearningMode.TABLES
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class WeeklyPracticeTest {
    @Test
    fun `each prompt counts once per session and recent items break ties without losing accents`() {
        val week = weeklyPractice(
            listOf(
                PracticeSession(DICTEE, "a", 1, 3, listOf("L’école", "L'école", "côté"), false),
                PracticeSession(DICTEE, "b", 3, 5, listOf(" côte ", " l'e\u0301cole "), true),
            ),
        ).single()

        assertEquals(4, week.correct)
        assertEquals(8, week.attempted)
        assertEquals(listOf(PracticePick("l'e\u0301cole", 2, null), PracticePick("côte", 1, null)), week.picks)
    }

    @Test
    fun `sort by session count before recency and preserve the operation in the answer key`() {
        val week = weeklyPractice(
            listOf(
                PracticeSession(TABLES, "7", 0, 2, listOf("7 × 8", "7 × 7"), true),
                PracticeSession(TABLES, "7", 1, 2, listOf("7 × 8"), true),
                PracticeSession(TABLES, null, 0, 2, listOf("56 ÷ 7", "32 ÷ 0"), false),
                PracticeSession(DICTEE, null, 1, 2, listOf("maison"), false),
            ),
        )
        assertEquals(listOf(DICTEE, TABLES), week.map { it.mode })
        assertEquals(listOf(PracticePick("maison", 1, null)), week.first().picks)
        assertEquals(listOf(PracticePick("7 × 8", 2, 56), PracticePick("56 ÷ 7", 1, 8)), week.last().picks)
    }

    @Test
    fun `numeric or punctuation-only prompts cannot crowd valid words out of review`() {
        val session = PracticeSession(DICTEE, "a", 0, 4, listOf("1", "...", "maison", "école"), true)
        val report = weeklyPractice(listOf(session)).single()
        assertEquals(listOf("maison", "école"), report.picks.map { it.prompt })
        assertEquals(4, report.attempted)
    }

    @Test
    fun `ignore sessions without evidence while keeping a perfect weekly score`() {
        val empty = listOf(
            PracticeSession(READING, null, 0, 4, listOf("story"), true),
            PracticeSession(TABLES, null, 0, 0, listOf("8 × 4"), true),
        )
        assertTrue(weeklyPractice(empty).isEmpty())
        val perfect = PracticeSession(DICTEE, "a", 5, 5, listOf(" "), true)
        assertEquals(listOf(WeeklySubject(DICTEE, 5, 5, emptyList())), weeklyPractice(empty + perfect))
    }
}
