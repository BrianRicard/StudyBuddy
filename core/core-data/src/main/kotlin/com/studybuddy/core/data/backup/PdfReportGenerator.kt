package com.studybuddy.core.data.backup

import android.content.Context
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import com.studybuddy.core.data.db.StudyBuddyDatabase
import com.studybuddy.core.data.mapper.isRetired
import com.studybuddy.core.data.mapper.toDomain
import com.studybuddy.core.data.mapper.toDomainOrNull
import com.studybuddy.core.domain.model.DicteeWordGardenScheduler
import com.studybuddy.core.domain.model.ParentGoal
import com.studybuddy.core.domain.model.ParentGoalCodec
import com.studybuddy.core.domain.model.WeakSpotAnalyzer
import com.studybuddy.core.domain.model.WeakSpotCategory
import com.studybuddy.core.domain.model.WeakSpotInsight
import com.studybuddy.core.domain.model.grammar.FrenchGrammarEngine
import com.studybuddy.core.domain.model.grammar.GrammarMasteryCodec
import com.studybuddy.core.domain.model.mathfacts.MathFactsMilestone
import com.studybuddy.core.domain.model.mathfacts.MathFactsRoster
import com.studybuddy.core.domain.repository.SettingsRepository
import com.studybuddy.core.domain.usecase.mathfacts.GetTablesMilestonesUseCase
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first
import kotlinx.datetime.Clock

/**
 * Pure-Kotlin snapshot rendered into the Parent Progress Report PDF.
 */
data class ParentReportSummary(
    val profileName: String,
    val totalPoints: Long,
    val dicteeLists: Int,
    val totalWords: Int,
    val masteredWords: Int,
    val mathSessions: Int,
    val avgMathAccuracy: Float,
    val bloomingTablesCount: Int,
    val grammarMasteredCount: Int,
    val grammarTotalCount: Int,
    val atelierMasteredCount: Int,
    val readingsCompleted: Int,
    val weakSpots: List<WeakSpotInsight>,
    val activeGoals: List<ParentGoal>,
)

/**
 * Pure-Kotlin formatter turning a [ParentReportSummary] into structured sections so the
 * report content is 100% unit-testable on JVM without Android graphics APIs.
 */
object ParentReportFormatter {

    data class ReportSection(
        val heading: String,
        val lines: List<String>,
    )

    fun formatSections(summary: ParentReportSummary): List<ReportSection> {
        val wordAccuracy = if (summary.totalWords > 0) {
            "%.0f%%".format(summary.masteredWords.toFloat() / summary.totalWords * PERCENT_MULTIPLIER)
        } else {
            "N/A"
        }
        val mathAccuracy = if (summary.mathSessions > 0) {
            "%.0f%%".format(summary.avgMathAccuracy * PERCENT_MULTIPLIER)
        } else {
            "N/A"
        }

        val sections = mutableListOf<ReportSection>()

        sections.add(
            ReportSection(
                heading = "Spelling & Dictee",
                lines = listOf(
                    "Word Lists: ${summary.dicteeLists}",
                    "Mastered Words: ${summary.masteredWords} / ${summary.totalWords} ($wordAccuracy)",
                ),
            ),
        )

        sections.add(
            ReportSection(
                heading = "Math & Times Tables",
                lines = listOf(
                    "Speed Math Sessions: ${summary.mathSessions} (Avg Accuracy: $mathAccuracy)",
                    "Blooming Times Tables: ${summary.bloomingTablesCount} / ${MathFactsRoster.tables.size}",
                ),
            ),
        )

        sections.add(
            ReportSection(
                heading = "French Grammar, Verbs & Reading",
                lines = listOf(
                    "French Grammar Mastery: ${summary.grammarMasteredCount} / ${summary.grammarTotalCount} rules",
                    "French Verb Cards Mastered: ${summary.atelierMasteredCount}",
                    "Reading Passages Completed: ${summary.readingsCompleted}",
                ),
            ),
        )

        val weakSpotLines = if (summary.weakSpots.isEmpty()) {
            listOf("Great job! No urgent weak spots detected right now.")
        } else {
            summary.weakSpots.map { insight ->
                val label = when (insight.category) {
                    WeakSpotCategory.MATH_TABLES -> "Math Tables"
                    WeakSpotCategory.DICTEE_WORDS -> "Spelling Words"
                    WeakSpotCategory.FRENCH_VERBS -> "French Verbs"
                }
                "- $label: ${insight.focusItems.joinToString(", ")}"
            }
        }
        sections.add(
            ReportSection(
                heading = "Recommended Focus Areas (Weak-Spot Digest)",
                lines = weakSpotLines,
            ),
        )

        if (summary.activeGoals.isNotEmpty()) {
            val goalLines = summary.activeGoals.take(MAX_GOALS_IN_PDF).map { goal ->
                val pct = (goal.progressFor(summary.totalPoints) * PERCENT_MULTIPLIER).toInt()
                val status = if (goal.isReachableWith(summary.totalPoints)) {
                    "Ready to claim!"
                } else {
                    "$pct%"
                }
                "- ${goal.title}: ${summary.totalPoints.coerceAtLeast(0L)} / ${goal.targetStars} stars ($status)"
            }
            sections.add(
                ReportSection(
                    heading = "Active Star Savings Goals",
                    lines = goalLines,
                ),
            )
        }

        return sections
    }

    private const val PERCENT_MULTIPLIER = 100f
    private const val MAX_GOALS_IN_PDF = 4
}

@Singleton
class PdfReportGenerator @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: StudyBuddyDatabase,
    private val settingsRepository: SettingsRepository,
    private val getTablesMilestones: GetTablesMilestonesUseCase,
) {
    suspend fun generateReport(profileId: String): ByteArray {
        val summary = buildSummary(profileId)
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = document.startPage(pageInfo)

        drawReport(canvas = page.canvas, summary = summary)

        document.finishPage(page)

        val outputStream = ByteArrayOutputStream()
        document.writeTo(outputStream)
        document.close()

        return outputStream.toByteArray()
    }

    private suspend fun buildSummary(profileId: String): ParentReportSummary {
        val profile = database.profileDao().getAllProfiles().firstOrNull { it.id == profileId }
        val dicteeLists = database.dicteeDao().getAllLists().filter { it.profileId == profileId && !it.isRetired }
        val listIds = dicteeLists.map { it.id }.toSet()
        val profileWords = database.dicteeDao().getAllWords().filter { it.listId in listIds }
        val mathSessions = database.mathDao().getAllSessions().filter { it.profileId == profileId }
        val mathReviews = database.mathFactsReviewDao().getReviewsForProfile(profileId).first()
            .map { it.toDomain() }
        val atelierReviews = database.atelierReviewDao().getReviewsForProfile(profileId).first()
            .mapNotNull { it.toDomainOrNull() }
        val readingsCompleted = database.readingDao().getAllResults(profileId).first()
            .map { it.passageId }
            .distinct()
            .size

        val wordGarden = DicteeWordGardenScheduler.buildSummary(
            lists = dicteeLists.map { it.toDomain() },
            words = profileWords.map { it.toDomain() },
            now = Clock.System.now(),
        )
        val weakSpots = WeakSpotAnalyzer.analyze(
            mathFactReviews = mathReviews,
            wordGarden = wordGarden,
            atelierReviews = atelierReviews,
        )

        val grammarJson = settingsRepository.getGrammarProgressJson(profileId).first()
        val grammarMastered = FrenchGrammarEngine.countMastered(GrammarMasteryCodec.decode(grammarJson))
        val goalsJson = settingsRepository.getParentGoalsJson(profileId).first()
        val activeGoals = ParentGoalCodec.decode(goalsJson).filterNot { it.isRedeemed }

        val bloomingTables = getTablesMilestones(mathReviews)
            .single { it.milestone == MathFactsMilestone.ALL_TABLES_MASTERED }.current

        val atelierMastered = atelierReviews.count { it.box >= MASTERED_BOX_THRESHOLD }

        // The points ledger is the source of truth; profile.totalPoints
        // can be stale (e.g. 0 after a restore) while Home shows the ledger sum.
        val totalPoints = database.pointsDao().getAllPoints()
            .filter { it.profileId == profileId }
            .sumOf { it.points }
            .toLong()

        val avgAccuracy = if (mathSessions.isNotEmpty()) {
            mathSessions.map { it.correctCount.toFloat() / it.totalProblems.coerceAtLeast(1) }
                .average()
                .toFloat()
        } else {
            0f
        }

        return ParentReportSummary(
            profileName = profile?.name ?: "StudyBuddy",
            totalPoints = totalPoints,
            dicteeLists = dicteeLists.size,
            totalWords = profileWords.size,
            masteredWords = wordGarden.bloomingCount,
            mathSessions = mathSessions.size,
            avgMathAccuracy = avgAccuracy,
            bloomingTablesCount = bloomingTables,
            grammarMasteredCount = grammarMastered,
            grammarTotalCount = FrenchGrammarEngine.allQuestions.size,
            atelierMasteredCount = atelierMastered,
            readingsCompleted = readingsCompleted,
            weakSpots = weakSpots,
            activeGoals = activeGoals,
        )
    }

    private fun drawReport(
        canvas: android.graphics.Canvas,
        summary: ParentReportSummary,
    ) {
        val titlePaint = Paint().apply {
            textSize = TITLE_TEXT_SIZE
            isFakeBoldText = true
            isAntiAlias = true
        }
        val headerPaint = Paint().apply {
            textSize = HEADER_TEXT_SIZE
            isFakeBoldText = true
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            textSize = BODY_TEXT_SIZE
            isAntiAlias = true
        }

        var y = MARGIN_TOP

        canvas.drawText("StudyBuddy Progress Report", MARGIN_LEFT, y, titlePaint)
        y += LINE_SPACING_TITLE

        canvas.drawText("Student: ${summary.profileName}", MARGIN_LEFT, y, bodyPaint)
        y += LINE_SPACING_NORMAL
        canvas.drawText("Total Stars: ${summary.totalPoints}", MARGIN_LEFT, y, bodyPaint)
        y += LINE_SPACING_SECTION

        val sections = ParentReportFormatter.formatSections(summary)
        for (section in sections) {
            if (y > MAX_Y) break
            canvas.drawText(section.heading, MARGIN_LEFT, y, headerPaint)
            y += LINE_SPACING_NORMAL
            for (line in section.lines) {
                if (y > MAX_Y) break
                canvas.drawText(line.take(MAX_CHARS_PER_LINE), MARGIN_LEFT, y, bodyPaint)
                y += LINE_SPACING_NORMAL
            }
            y += SECTION_GAP
        }
    }

    companion object {
        private const val PAGE_WIDTH = 595
        private const val PAGE_HEIGHT = 842
        private const val MARGIN_LEFT = 40f
        private const val MARGIN_TOP = 54f
        private const val MAX_Y = 805f
        private const val TITLE_TEXT_SIZE = 22f
        private const val HEADER_TEXT_SIZE = 15f
        private const val BODY_TEXT_SIZE = 12.5f
        private const val LINE_SPACING_TITLE = 38f
        private const val LINE_SPACING_SECTION = 30f
        private const val LINE_SPACING_NORMAL = 20f
        private const val SECTION_GAP = 12f
        private const val MASTERED_BOX_THRESHOLD = 4
        private const val MAX_CHARS_PER_LINE = 74
    }
}
