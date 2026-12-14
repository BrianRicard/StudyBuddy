package com.studybuddy.core.data.backup

import com.studybuddy.core.domain.model.LearningMode
import com.studybuddy.core.domain.model.ParentGoal
import com.studybuddy.core.domain.model.WeakSpotCategory
import com.studybuddy.core.domain.model.WeakSpotInsight
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PdfReportFormatterTest {

    @Test
    fun `formatSections includes weak spots, grammar mastery, and active savings goals`() {
        val summary = ParentReportSummary(
            profileName = "Emma",
            totalPoints = 240L,
            dicteeLists = 4,
            totalWords = 40,
            masteredWords = 32,
            mathSessions = 12,
            avgMathAccuracy = 0.85f,
            bloomingTablesCount = 7,
            grammarMasteredCount = 28,
            grammarTotalCount = 90,
            atelierMasteredCount = 18,
            readingsCompleted = 5,
            weakSpots = listOf(
                WeakSpotInsight(
                    id = "weak_math",
                    category = WeakSpotCategory.MATH_TABLES,
                    targetMode = LearningMode.SPEED_MATH,
                    focusItems = listOf("×7", "×8"),
                    severity = 20,
                ),
                WeakSpotInsight(
                    id = "weak_words",
                    category = WeakSpotCategory.DICTEE_WORDS,
                    targetMode = LearningMode.DICTEE,
                    focusItems = listOf("château", "papillon"),
                    severity = 12,
                ),
            ),
            activeGoals = listOf(
                ParentGoal(
                    id = "g1",
                    title = "Friday Movie Pick",
                    targetStars = 300,
                    emoji = "🎬",
                    isRedeemed = false,
                ),
                ParentGoal(
                    id = "g2",
                    title = "Ice Cream Treat",
                    targetStars = 200,
                    emoji = "🍦",
                    isRedeemed = false,
                ),
            ),
        )

        val allLines = ParentReportFormatter.formatSections(summary).flatMap { listOf(it.heading) + it.lines }

        assertTrue(allLines.any { it.contains("32 / 40") && it.contains("80%") })
        assertTrue("Blooming Times Tables: 7 / 19" in allLines)
        assertTrue(allLines.any { it.contains("28 / 90") })
        assertTrue(allLines.any { it.contains("×7, ×8") })
        assertTrue(allLines.any { it.contains("château, papillon") })
        assertTrue(allLines.any { it.contains("Friday Movie Pick") && it.contains("80%") })
        assertTrue(allLines.any { it.contains("Ice Cream Treat") && it.contains("Ready to claim!") })
    }

    @Test
    fun `formatSections prints encouraging fallback when no weak spots exist`() {
        val summary = ParentReportSummary(
            profileName = "Leo",
            totalPoints = 50L,
            dicteeLists = 1,
            totalWords = 5,
            masteredWords = 5,
            mathSessions = 2,
            avgMathAccuracy = 1.0f,
            bloomingTablesCount = 2,
            grammarMasteredCount = 10,
            grammarTotalCount = 90,
            atelierMasteredCount = 4,
            readingsCompleted = 1,
            weakSpots = emptyList(),
            activeGoals = emptyList(),
        )

        val allLines = ParentReportFormatter.formatSections(summary).flatMap { it.lines }
        assertTrue(allLines.any { it.contains("No urgent weak spots") })
    }
}
