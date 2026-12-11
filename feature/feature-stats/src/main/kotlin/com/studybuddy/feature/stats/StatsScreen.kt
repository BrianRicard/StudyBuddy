package com.studybuddy.feature.stats

import androidx.annotation.StringRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.studybuddy.core.domain.model.conjugation.AtelierMilestone
import com.studybuddy.core.domain.model.conjugation.AtelierMilestoneStatus
import com.studybuddy.core.domain.model.conjugation.ConjugationMilestone
import com.studybuddy.core.domain.model.conjugation.MilestoneStatus
import com.studybuddy.core.domain.model.mathfacts.MathFactsMilestone
import com.studybuddy.core.domain.model.mathfacts.MathFactsMilestoneStatus
import com.studybuddy.core.ui.R as CoreUiR
import com.studybuddy.core.ui.animation.isReducedMotionEnabled
import com.studybuddy.core.ui.components.LoadingState
import com.studybuddy.core.ui.components.StudyBuddyCard
import com.studybuddy.core.ui.modifier.animateItemAppearance
import com.studybuddy.core.ui.theme.CorrectGreen
import com.studybuddy.core.ui.theme.PointsGold
import com.studybuddy.core.ui.theme.StreakOrange
import com.studybuddy.core.ui.theme.StudyBuddyTheme
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toJavaLocalDate
import kotlinx.datetime.toLocalDateTime

@Composable
fun StatsScreen(
    onNavigateBack: () -> Unit = {},
    onOpenTrophyRoom: () -> Unit = {},
    viewModel: StatsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    StatsContent(
        state = state,
        onAddWeakSpotToPlan = viewModel::addWeakSpotToTodayPlan,
        onOpenTrophyRoom = onOpenTrophyRoom,
        onNavigateBack = onNavigateBack,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StatsContent(
    state: StatsState,
    modifier: Modifier = Modifier,
    onAddWeakSpotToPlan: (com.studybuddy.core.domain.model.LearningMode) -> Unit = {},
    onOpenTrophyRoom: () -> Unit = {},
    onNavigateBack: () -> Unit = {},
) {
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(CoreUiR.string.stats_title),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(CoreUiR.string.navigate_back),
                        )
                    }
                },
            )
        },
    ) { padding ->
        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                LoadingState()
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.TopCenter,
            ) {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 840.dp)
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    item { Spacer(modifier = Modifier.height(4.dp)) }

                    // 1. Summary row: 3 stat cards side by side
                    item {
                        SummaryRow(
                            state = state,
                            modifier = Modifier.animateItemAppearance(0),
                        )
                    }

                    // 1a. Trophy Room / Achievement Sticker Book entry
                    item {
                        StudyBuddyCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItemAppearance(1),
                            onClick = onOpenTrophyRoom,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.EmojiEvents,
                                    contentDescription = null,
                                    tint = PointsGold,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(CoreUiR.string.trophy_room_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = stringResource(CoreUiR.string.trophy_room_open_cta),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }

                    // 1b. Actionable Weak-Spot Insights (Parent Digest)
                    item {
                        WeakSpotsSection(
                            weakSpots = state.weakSpots,
                            plannedModesToday = state.plannedModesToday,
                            onAddToPlan = onAddWeakSpotToPlan,
                            modifier = Modifier.animateItemAppearance(1),
                        )
                    }

                    // 2. Weekly chart section
                    item {
                        WeeklyChartSection(
                            weeklyData = state.weeklyData,
                            modifier = Modifier.animateItemAppearance(1),
                        )
                    }

                    // 3. Trends section
                    item {
                        TrendsSection(
                            dicteeAccuracy = state.dicteeAccuracy,
                            dicteeAccuracyTrend = state.dicteeAccuracyTrend,
                            mathAvgSpeed = state.mathAvgSpeed,
                            mathSpeedTrend = state.mathSpeedTrend,
                            modifier = Modifier.animateItemAppearance(2),
                        )
                    }

                    // 4. Verb Quest progress + parent-facing milestones
                    item {
                        ConjugationSection(
                            state = state,
                            modifier = Modifier.animateItemAppearance(3),
                        )
                    }

                    item {
                        MilestonesSection(
                            milestones = state.milestones,
                            modifier = Modifier.animateItemAppearance(4),
                        )
                    }

                    // 5. Atelier des Verbes progress + parent-facing milestones
                    item {
                        AtelierSection(
                            state = state,
                            modifier = Modifier.animateItemAppearance(5),
                        )
                    }

                    item {
                        AtelierMilestonesSection(
                            milestones = state.atelierMilestones,
                            modifier = Modifier.animateItemAppearance(6),
                        )
                    }

                    // 6. Jardin des Tables progress + parent-facing milestones
                    item {
                        TablesSection(
                            state = state,
                            modifier = Modifier.animateItemAppearance(7),
                        )
                    }

                    item {
                        TablesMilestonesSection(
                            milestones = state.tablesMilestones,
                            modifier = Modifier.animateItemAppearance(8),
                        )
                    }

                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }
}

// region Summary Row

@Composable
private fun SummaryRow(
    state: StatsState,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SummaryStatCard(
            icon = "\u2B50",
            value = formatStarCount(state.totalStars),
            label = stringResource(CoreUiR.string.stats_total_stars),
            valueColor = PointsGold,
            modifier = Modifier.weight(1f),
        )
        SummaryStatCard(
            icon = "\uD83D\uDD25",
            value = state.dayStreak.toString(),
            label = stringResource(CoreUiR.string.stats_day_streak),
            valueColor = StreakOrange,
            modifier = Modifier.weight(1f),
        )
        SummaryStatCard(
            icon = "\uD83D\uDCD6",
            value = state.totalSessions.toString(),
            label = stringResource(CoreUiR.string.stats_total_sessions),
            valueColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun SummaryStatCard(
    icon: String,
    value: String,
    label: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    StudyBuddyCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = icon,
                fontSize = 24.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = valueColor,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = LABEL_ALPHA),
                textAlign = TextAlign.Center,
            )
        }
    }
}

private fun formatStarCount(stars: Long): String = when {
    stars >= THOUSAND -> "%.1fk".format(stars / THOUSAND.toDouble())
    else -> stars.toString()
}

// endregion

// region Weekly Chart

@Composable
private fun WeeklyChartSection(
    weeklyData: List<DayData>,
    modifier: Modifier = Modifier,
) {
    StudyBuddyCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
        ) {
            Text(
                text = stringResource(CoreUiR.string.stats_weekly_chart),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Spacer(modifier = Modifier.height(16.dp))

            WeeklyChart(
                weeklyData = weeklyData,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(CHART_HEIGHT.dp),
            )
        }
    }
}

@Composable
internal fun WeeklyChart(
    weeklyData: List<DayData>,
    modifier: Modifier = Modifier,
) {
    val maxPoints = (weeklyData.maxOfOrNull { it.points } ?: 0).coerceAtLeast(1)
    val reducedMotion = isReducedMotionEnabled()

    var animationTriggered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { animationTriggered = true }

    val animatedFractions = weeklyData.map { dayData ->
        val targetFraction = if (maxPoints > 0) {
            dayData.points.toFloat() / maxPoints.toFloat()
        } else {
            0f
        }
        animateFloatAsState(
            targetValue = if (animationTriggered || reducedMotion) targetFraction else 0f,
            animationSpec = tween(
                durationMillis = if (reducedMotion) 0 else ANIMATION_DURATION_MS,
            ),
            label = "bar-${dayData.dayOfWeek}",
        )
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val fadedPrimaryColor = primaryColor.copy(alpha = BAR_INACTIVE_ALPHA)
    val labelColor = MaterialTheme.colorScheme.onSurface.copy(alpha = LABEL_ALPHA)
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall.copy(
        color = labelColor,
        textAlign = TextAlign.Center,
    )
    val valueStyle = MaterialTheme.typography.labelSmall.copy(
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center,
    )

    Canvas(modifier = modifier) {
        val totalBars = weeklyData.size
        if (totalBars == 0) return@Canvas

        val labelAreaHeight = LABEL_AREA_HEIGHT_DP.dp.toPx()
        val valueAreaHeight = VALUE_AREA_HEIGHT_DP.dp.toPx()
        val barAreaHeight = size.height - labelAreaHeight - valueAreaHeight
        val barWidth = size.width / (totalBars * 2f)
        val barSpacing = size.width / totalBars

        weeklyData.forEachIndexed { index, dayData ->
            val animatedFraction by animatedFractions[index]
            val barHeight = (barAreaHeight * animatedFraction)
                .coerceAtLeast(if (dayData.points > 0) MIN_BAR_HEIGHT_DP.dp.toPx() else 0f)
            val barColor = if (dayData.isToday) primaryColor else fadedPrimaryColor

            val barX = barSpacing * index + (barSpacing - barWidth) / 2f
            val barY = valueAreaHeight + barAreaHeight - barHeight

            // Draw the bar with rounded top corners
            if (barHeight > 0f) {
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(x = barX, y = barY),
                    size = Size(width = barWidth, height = barHeight),
                    cornerRadius = CornerRadius(
                        x = BAR_CORNER_RADIUS_DP.dp.toPx(),
                        y = BAR_CORNER_RADIUS_DP.dp.toPx(),
                    ),
                )
            }

            // Draw point value above the bar
            val valueText = if (dayData.points > 0) dayData.points.toString() else ""
            if (valueText.isNotEmpty()) {
                val valueLayoutResult = textMeasurer.measure(
                    text = valueText,
                    style = valueStyle.copy(
                        color = if (dayData.isToday) primaryColor else labelColor,
                    ),
                )
                drawText(
                    textLayoutResult = valueLayoutResult,
                    topLeft = Offset(
                        x = barX + barWidth / 2f - valueLayoutResult.size.width / 2f,
                        y = barY - valueLayoutResult.size.height - VALUE_PADDING_DP.dp.toPx(),
                    ),
                )
            }

            // Draw day label below the bar
            val labelLayoutResult = textMeasurer.measure(
                text = dayData.dayOfWeek,
                style = labelStyle.copy(
                    fontWeight = if (dayData.isToday) FontWeight.Bold else FontWeight.Normal,
                    color = if (dayData.isToday) primaryColor else labelColor,
                ),
            )
            drawText(
                textLayoutResult = labelLayoutResult,
                topLeft = Offset(
                    x = barX + barWidth / 2f - labelLayoutResult.size.width / 2f,
                    y = size.height - labelAreaHeight +
                        (labelAreaHeight - labelLayoutResult.size.height) / 2f,
                ),
            )
        }
    }
}

// endregion

// region Trends Section

@Composable
private fun TrendsSection(
    dicteeAccuracy: Float?,
    dicteeAccuracyTrend: Float?,
    mathAvgSpeed: Long?,
    mathSpeedTrend: Long?,
    modifier: Modifier = Modifier,
) {
    val hasDicteeData = dicteeAccuracy != null
    val hasMathData = mathAvgSpeed != null

    if (!hasDicteeData && !hasMathData) return

    StudyBuddyCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
        ) {
            Text(
                text = stringResource(CoreUiR.string.stats_trends),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (hasDicteeData) {
                TrendRow(
                    icon = "\uD83D\uDCDD",
                    label = stringResource(CoreUiR.string.stats_dictee_accuracy),
                    currentValue = formatPercentage(dicteeAccuracy!!),
                    trend = dicteeAccuracyTrend,
                    trendFormatter = { trend ->
                        val arrow = if (trend >= 0) "\u2191" else "\u2193"
                        val sign = if (trend >= 0) "+" else ""
                        "$arrow $sign${formatPercentage(trend)}"
                    },
                    isPositiveBetter = true,
                )
            }

            if (hasDicteeData && hasMathData) {
                Spacer(modifier = Modifier.height(12.dp))
            }

            if (hasMathData) {
                val fasterText = stringResource(CoreUiR.string.stats_faster)
                val slowerText = stringResource(CoreUiR.string.stats_slower)
                TrendRow(
                    icon = "\u2795",
                    label = stringResource(CoreUiR.string.stats_math_speed),
                    currentValue = formatResponseTime(mathAvgSpeed!!),
                    trend = mathSpeedTrend?.toFloat(),
                    trendFormatter = { trend ->
                        val trendMs = trend.toLong()
                        // Negative trend means faster (improvement)
                        val arrow = if (trendMs <= 0) "\u2191" else "\u2193"
                        val diffFormatted = formatResponseTime(
                            kotlin.math.abs(trendMs),
                        )
                        "$arrow ${if (trendMs <= 0) fasterText else slowerText} by $diffFormatted"
                    },
                    isPositiveBetter = false,
                )
            }
        }
    }
}

@Composable
private fun TrendRow(
    icon: String,
    label: String,
    currentValue: String,
    trend: Float?,
    trendFormatter: (Float) -> String,
    isPositiveBetter: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = icon,
            fontSize = 20.sp,
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = LABEL_ALPHA),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = currentValue,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (trend != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    val isImproving = if (isPositiveBetter) trend >= 0f else trend <= 0f
                    Text(
                        text = trendFormatter(trend),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isImproving) CorrectGreen else StreakOrange,
                    )
                }
            }
        }
    }
}

private fun formatPercentage(value: Float): String = "${(value * PERCENTAGE_MULTIPLIER).toInt()}%"

private fun formatResponseTime(ms: Long): String {
    val seconds = ms / MS_PER_SECOND.toDouble()
    return "%.1fs".format(seconds)
}

// endregion

// region Conjugation Quest

@Composable
private fun ConjugationSection(
    state: StatsState,
    modifier: Modifier = Modifier,
) {
    StudyBuddyCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(CoreUiR.string.stats_conjugation_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(CoreUiR.string.stats_conjugation_verbs_mastered),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${state.verbsMastered} / ${state.verbsTotal}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = {
                    if (state.verbsTotal == 0) 0f else state.verbsMastered.toFloat() / state.verbsTotal
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp),
                color = CorrectGreen,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(CoreUiR.string.stats_conjugation_games_done),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${state.conjugationGamesDone}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun MilestonesSection(
    milestones: List<MilestoneStatus>,
    modifier: Modifier = Modifier,
) {
    StudyBuddyCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(CoreUiR.string.stats_milestones_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(8.dp))
            milestones.forEach { milestone ->
                MilestoneRow(milestone = milestone)
            }
        }
    }
}

@Composable
private fun MilestoneRow(milestone: MilestoneStatus) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (milestone.isAchieved) {
                Icons.Filled.EmojiEvents
            } else {
                Icons.Outlined.EmojiEvents
            },
            contentDescription = null,
            tint = if (milestone.isAchieved) PointsGold else MaterialTheme.colorScheme.outline,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(milestoneLabelRes(milestone.milestone)),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = milestone.achievedAt
                    ?.let { stringResource(CoreUiR.string.milestone_achieved_on, formatMilestoneDate(it)) }
                    ?: stringResource(
                        CoreUiR.string.milestone_progress,
                        milestone.current,
                        milestone.target,
                    ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@StringRes
private fun milestoneLabelRes(milestone: ConjugationMilestone): Int = when (milestone) {
    ConjugationMilestone.FIRST_STEP -> CoreUiR.string.milestone_first_step
    ConjugationMilestone.FIRST_VERB -> CoreUiR.string.milestone_first_verb
    ConjugationMilestone.THREE_VERBS -> CoreUiR.string.milestone_three_verbs
    ConjugationMilestone.ALL_VERBS -> CoreUiR.string.milestone_all_verbs
    ConjugationMilestone.PERFECT_QUEST -> CoreUiR.string.milestone_perfect_quest
}

// endregion

// region Atelier des Verbes

@Composable
private fun AtelierSection(
    state: StatsState,
    modifier: Modifier = Modifier,
) {
    StudyBuddyCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(CoreUiR.string.stats_atelier_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(CoreUiR.string.stats_atelier_verbs_mastered),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${state.atelierVerbsMastered} / ${state.atelierVerbsTotal}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = {
                    if (state.atelierVerbsTotal == 0) {
                        0f
                    } else {
                        state.atelierVerbsMastered.toFloat() / state.atelierVerbsTotal
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp),
                color = CorrectGreen,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(CoreUiR.string.stats_atelier_cards_due),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${state.atelierCardsDue}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun AtelierMilestonesSection(
    milestones: List<AtelierMilestoneStatus>,
    modifier: Modifier = Modifier,
) {
    StudyBuddyCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(CoreUiR.string.stats_atelier_milestones_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(8.dp))
            milestones.forEach { milestone ->
                AtelierMilestoneRow(milestone = milestone)
            }
        }
    }
}

@Composable
private fun AtelierMilestoneRow(milestone: AtelierMilestoneStatus) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (milestone.isAchieved) Icons.Filled.EmojiEvents else Icons.Outlined.EmojiEvents,
            contentDescription = null,
            tint = if (milestone.isAchieved) PointsGold else MaterialTheme.colorScheme.outline,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(atelierMilestoneLabelRes(milestone.milestone)),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = milestone.achievedAt
                    ?.let { stringResource(CoreUiR.string.milestone_achieved_on, formatMilestoneDate(it)) }
                    ?: stringResource(
                        CoreUiR.string.milestone_progress,
                        milestone.current,
                        milestone.target,
                    ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TablesSection(
    state: StatsState,
    modifier: Modifier = Modifier,
) {
    StudyBuddyCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(CoreUiR.string.stats_tables_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(CoreUiR.string.stats_tables_mastered),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${state.tablesMastered} / ${state.tablesTotal}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = {
                    if (state.tablesTotal == 0) 0f else state.tablesMastered.toFloat() / state.tablesTotal
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp),
                color = CorrectGreen,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(CoreUiR.string.stats_tables_facts_due),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${state.tablesFactsDue}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun TablesMilestonesSection(
    milestones: List<MathFactsMilestoneStatus>,
    modifier: Modifier = Modifier,
) {
    StudyBuddyCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(CoreUiR.string.stats_tables_milestones_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(8.dp))
            milestones.forEach { milestone ->
                TablesMilestoneRow(milestone = milestone)
            }
        }
    }
}

@Composable
private fun TablesMilestoneRow(milestone: MathFactsMilestoneStatus) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (milestone.isAchieved) Icons.Filled.EmojiEvents else Icons.Outlined.EmojiEvents,
            contentDescription = null,
            tint = if (milestone.isAchieved) PointsGold else MaterialTheme.colorScheme.outline,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(tablesMilestoneLabelRes(milestone.milestone)),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = milestone.achievedAt
                    ?.let { stringResource(CoreUiR.string.milestone_achieved_on, formatMilestoneDate(it)) }
                    ?: stringResource(
                        CoreUiR.string.milestone_progress,
                        milestone.current,
                        milestone.target,
                    ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@StringRes
private fun tablesMilestoneLabelRes(milestone: MathFactsMilestone): Int = when (milestone) {
    MathFactsMilestone.FIRST_FACT_MASTERED -> CoreUiR.string.tables_milestone_first_fact
    MathFactsMilestone.FIRST_TABLE_MASTERED -> CoreUiR.string.tables_milestone_first_table
    MathFactsMilestone.FOUR_TABLES_MASTERED -> CoreUiR.string.tables_milestone_four_tables
    MathFactsMilestone.ALL_TABLES_MASTERED -> CoreUiR.string.tables_milestone_all_tables
}

@StringRes
private fun atelierMilestoneLabelRes(milestone: AtelierMilestone): Int = when (milestone) {
    AtelierMilestone.FIRST_CARD_MASTERED -> CoreUiR.string.atelier_milestone_first_card
    AtelierMilestone.FIRST_VERB_MASTERED -> CoreUiR.string.atelier_milestone_first_verb
    AtelierMilestone.FIVE_VERBS_MASTERED -> CoreUiR.string.atelier_milestone_five_verbs
    AtelierMilestone.ALL_VERBS_MASTERED -> CoreUiR.string.atelier_milestone_all_verbs
}

private fun formatMilestoneDate(instant: Instant): String {
    val date = instant.toLocalDateTime(TimeZone.currentSystemDefault()).date
    return date.toJavaLocalDate().format(
        DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale.getDefault()),
    )
}

// endregion

// region Constants

private const val LABEL_ALPHA = 0.7f
private const val BAR_INACTIVE_ALPHA = 0.4f
private const val PERCENTAGE_MULTIPLIER = 100
private const val MS_PER_SECOND = 1000
private const val THOUSAND = 1000L
private const val CHART_HEIGHT = 200
private const val ANIMATION_DURATION_MS = 800
private const val LABEL_AREA_HEIGHT_DP = 24
private const val VALUE_AREA_HEIGHT_DP = 20
private const val MIN_BAR_HEIGHT_DP = 4
private const val BAR_CORNER_RADIUS_DP = 4
private const val VALUE_PADDING_DP = 2

// endregion

// region Previews

@Preview(showBackground = true)
@Composable
private fun StatsContentPreview() {
    StudyBuddyTheme {
        StatsContent(
            state = StatsState(
                totalStars = 1250,
                dayStreak = 7,
                totalSessions = 42,
                weeklyData = listOf(
                    DayData(dayOfWeek = "Mon", points = 45, isToday = false),
                    DayData(dayOfWeek = "Tue", points = 80, isToday = false),
                    DayData(dayOfWeek = "Wed", points = 30, isToday = false),
                    DayData(dayOfWeek = "Thu", points = 95, isToday = false),
                    DayData(dayOfWeek = "Fri", points = 60, isToday = true),
                    DayData(dayOfWeek = "Sat", points = 0, isToday = false),
                    DayData(dayOfWeek = "Sun", points = 0, isToday = false),
                ),
                dicteeAccuracy = 0.89f,
                dicteeAccuracyTrend = 0.11f,
                mathAvgSpeed = 5100,
                mathSpeedTrend = -3100L,
                isLoading = false,
            ),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun StatsContentEmptyPreview() {
    StudyBuddyTheme {
        StatsContent(
            state = StatsState(
                totalStars = 0,
                dayStreak = 0,
                totalSessions = 0,
                weeklyData = listOf(
                    DayData(dayOfWeek = "Mon", points = 0, isToday = false),
                    DayData(dayOfWeek = "Tue", points = 0, isToday = false),
                    DayData(dayOfWeek = "Wed", points = 0, isToday = true),
                    DayData(dayOfWeek = "Thu", points = 0, isToday = false),
                    DayData(dayOfWeek = "Fri", points = 0, isToday = false),
                    DayData(dayOfWeek = "Sat", points = 0, isToday = false),
                    DayData(dayOfWeek = "Sun", points = 0, isToday = false),
                ),
                dicteeAccuracy = null,
                dicteeAccuracyTrend = null,
                mathAvgSpeed = null,
                mathSpeedTrend = null,
                isLoading = false,
            ),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun StatsContentLoadingPreview() {
    StudyBuddyTheme {
        StatsContent(state = StatsState(isLoading = true))
    }
}

@Preview(showBackground = true)
@Composable
private fun WeeklyChartPreview() {
    StudyBuddyTheme {
        WeeklyChart(
            weeklyData = listOf(
                DayData(dayOfWeek = "Mon", points = 45, isToday = false),
                DayData(dayOfWeek = "Tue", points = 80, isToday = false),
                DayData(dayOfWeek = "Wed", points = 30, isToday = false),
                DayData(dayOfWeek = "Thu", points = 95, isToday = false),
                DayData(dayOfWeek = "Fri", points = 60, isToday = true),
                DayData(dayOfWeek = "Sat", points = 0, isToday = false),
                DayData(dayOfWeek = "Sun", points = 0, isToday = false),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp),
        )
    }
}

// endregion

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun WeakSpotsSection(
    weakSpots: List<com.studybuddy.core.domain.model.WeakSpotInsight>,
    plannedModesToday: Set<com.studybuddy.core.domain.model.LearningMode>,
    onAddToPlan: (com.studybuddy.core.domain.model.LearningMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    StudyBuddyCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(CoreUiR.string.weak_spots_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(CoreUiR.string.weak_spots_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (weakSpots.isEmpty()) {
                Text(
                    text = stringResource(CoreUiR.string.weak_spots_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = CorrectGreen,
                    fontWeight = FontWeight.Medium,
                )
            } else {
                weakSpots.forEach { insight ->
                    val inPlan = insight.targetMode in plannedModesToday
                    val titleRes = when (insight.category) {
                        com.studybuddy.core.domain.model.WeakSpotCategory.MATH_TABLES ->
                            CoreUiR.string.weak_spots_cat_math
                        com.studybuddy.core.domain.model.WeakSpotCategory.DICTEE_WORDS ->
                            CoreUiR.string.weak_spots_cat_dictee
                        com.studybuddy.core.domain.model.WeakSpotCategory.FRENCH_VERBS ->
                            CoreUiR.string.weak_spots_cat_verbs
                    }
                    val emoji = when (insight.category) {
                        com.studybuddy.core.domain.model.WeakSpotCategory.MATH_TABLES -> "🧮"
                        com.studybuddy.core.domain.model.WeakSpotCategory.DICTEE_WORDS -> "✏️"
                        com.studybuddy.core.domain.model.WeakSpotCategory.FRENCH_VERBS -> "📘"
                    }

                    androidx.compose.material3.Surface(
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "$emoji ${stringResource(titleRes)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f),
                                )
                                androidx.compose.material3.FilledTonalButton(
                                    onClick = { onAddToPlan(insight.targetMode) },
                                ) {
                                    Text(
                                        text = stringResource(
                                            if (inPlan) {
                                                CoreUiR.string.weak_spots_in_plan
                                            } else {
                                                CoreUiR.string.weak_spots_add_to_plan
                                            },
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                            androidx.compose.foundation.layout.FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                insight.focusItems.forEach { item ->
                                    androidx.compose.material3.Surface(
                                        shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                    ) {
                                        Text(
                                            text = item,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
