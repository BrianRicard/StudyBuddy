package com.studybuddy.feature.math.labs

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.studybuddy.core.domain.model.mathlabs.ClockDifficulty
import com.studybuddy.core.domain.model.mathlabs.ClockQuestionKind
import com.studybuddy.core.domain.model.mathlabs.ClockTime
import com.studybuddy.core.ui.R as CoreUiR
import com.studybuddy.core.ui.components.AvatarCompanionBanner
import com.studybuddy.core.ui.components.StudyBuddyCard
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ClockLabScreen(
    onNavigateBack: () -> Unit,
    viewModel: ClockLabViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ClockLabContent(
        state = state,
        onIntent = viewModel::onIntent,
        onNavigateBack = onNavigateBack,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ClockLabContent(
    state: ClockLabState,
    onIntent: (ClockLabIntent) -> Unit,
    onNavigateBack: () -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(CoreUiR.string.math_lab_clock_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(CoreUiR.string.navigate_back),
                        )
                    }
                },
                actions = {
                    if (!state.isComplete && state.totalRounds > 0) {
                        Text(
                            text = stringResource(
                                CoreUiR.string.math_lab_progress,
                                state.index + 1,
                                state.totalRounds,
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(end = 16.dp),
                        )
                    }
                },
            )
        },
    ) { padding ->
        if (state.isComplete) {
            LabCompleteOverlay(
                correctCount = state.correctCount,
                totalRounds = state.totalRounds,
                sessionPoints = state.sessionPoints,
                onPlayAgain = { onIntent(ClockLabIntent.PlayAgain) },
                onBack = onNavigateBack,
                modifier = Modifier.padding(padding),
            )
            return@Scaffold
        }

        val question = state.currentQuestion ?: return@Scaffold
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ClockDifficulty.entries.forEach { diff ->
                    val labelRes = when (diff) {
                        ClockDifficulty.OCLOCK_HALF -> CoreUiR.string.clock_diff_half
                        ClockDifficulty.QUARTER -> CoreUiR.string.clock_diff_quarter
                        ClockDifficulty.FIVE_MIN -> CoreUiR.string.clock_diff_five
                        ClockDifficulty.EXACT_MIN -> CoreUiR.string.clock_diff_exact
                    }
                    FilterChip(
                        selected = state.difficulty == diff,
                        onClick = { onIntent(ClockLabIntent.SelectDifficulty(diff)) },
                        label = { Text(stringResource(labelRes)) },
                    )
                }
            }

            LinearProgressIndicator(
                progress = { (state.index + 1).toFloat() / state.totalRounds.coerceAtLeast(1) },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
            )

            val (mood, message) = labCompanionMood(state.feedback, state.streak)
            AvatarCompanionBanner(mood = mood, message = message, compact = true)

            StudyBuddyCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        text = if (question.kind == ClockQuestionKind.READ_CLOCK) {
                            stringResource(CoreUiR.string.clock_prompt_read)
                        } else {
                            stringResource(CoreUiR.string.clock_prompt_set, question.target.formatted)
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )

                    AnalogClockCanvas(time = state.displayedClockTime, size = 210.dp)

                    if (question.kind == ClockQuestionKind.READ_CLOCK) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            question.options.chunked(2).forEach { rowOptions ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    rowOptions.forEach { opt ->
                                        FilledTonalButton(
                                            onClick = { onIntent(ClockLabIntent.PickOption(opt)) },
                                            enabled = !state.isAnswered,
                                            modifier = Modifier.weight(1f).height(52.dp),
                                        ) {
                                            Text(
                                                text = opt.formatted,
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Text(
                            text = stringResource(CoreUiR.string.clock_current_hands, state.editableTime.formatted),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ClockStepButton("-1h", !state.isAnswered, Modifier.weight(1f)) {
                                onIntent(ClockLabIntent.AdjustMinutes(-60))
                            }
                            ClockStepButton("+1h", !state.isAnswered, Modifier.weight(1f)) {
                                onIntent(ClockLabIntent.AdjustMinutes(60))
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ClockStepButton("-5m", !state.isAnswered, Modifier.weight(1f)) {
                                onIntent(ClockLabIntent.AdjustMinutes(-5))
                            }
                            ClockStepButton("-1m", !state.isAnswered, Modifier.weight(1f)) {
                                onIntent(ClockLabIntent.AdjustMinutes(-1))
                            }
                            ClockStepButton("+1m", !state.isAnswered, Modifier.weight(1f)) {
                                onIntent(ClockLabIntent.AdjustMinutes(1))
                            }
                            ClockStepButton("+5m", !state.isAnswered, Modifier.weight(1f)) {
                                onIntent(ClockLabIntent.AdjustMinutes(5))
                            }
                        }
                        if (!state.isAnswered) {
                            Spacer(Modifier.height(4.dp))
                            Button(
                                onClick = { onIntent(ClockLabIntent.SubmitSetClock) },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(stringResource(CoreUiR.string.math_lab_check))
                            }
                        }
                    }
                }
            }

            if (state.isAnswered) {
                LabFeedbackCard(
                    feedback = state.feedback,
                    answerText = stringResource(CoreUiR.string.fractions_correct_answer, question.target.formatted),
                    onNext = { onIntent(ClockLabIntent.Next) },
                )
            }
        }
    }
}

@Composable
private fun ClockStepButton(
    label: String,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    FilledTonalButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(44.dp),
    ) {
        Text(text = label, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun AnalogClockCanvas(
    time: ClockTime,
    size: Dp,
) {
    val textMeasurer = rememberTextMeasurer()
    val faceColor = MaterialTheme.colorScheme.surface
    val rimColor = MaterialTheme.colorScheme.primary
    val tickColor = MaterialTheme.colorScheme.onSurfaceVariant
    val hourHandColor = MaterialTheme.colorScheme.onSurface
    val minuteHandColor = MaterialTheme.colorScheme.primary
    val numeralStyle = TextStyle(
        color = MaterialTheme.colorScheme.onSurface,
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold,
    )

    Canvas(modifier = Modifier.size(size)) {
        val radius = this.size.minDimension / 2f - 8f
        drawCircle(color = faceColor, radius = radius, center = center)
        drawCircle(color = rimColor, radius = radius, center = center, style = Stroke(width = 7f))

        // 60 minute ticks
        for (i in 0 until 60) {
            val angleRad = Math.toRadians((i * 6 - 90).toDouble())
            val isHourMark = i % 5 == 0
            val innerR = radius * if (isHourMark) 0.84f else 0.91f
            val outerR = radius * 0.96f
            drawLine(
                color = if (isHourMark) hourHandColor else tickColor.copy(alpha = 0.55f),
                start = Offset(
                    center.x + (innerR * cos(angleRad)).toFloat(),
                    center.y + (innerR * sin(angleRad)).toFloat(),
                ),
                end = Offset(
                    center.x + (outerR * cos(angleRad)).toFloat(),
                    center.y + (outerR * sin(angleRad)).toFloat(),
                ),
                strokeWidth = if (isHourMark) 4f else 2f,
                cap = StrokeCap.Round,
            )
        }

        // Hour numerals 1..12
        val numberRadius = radius * 0.70f
        for (h in 1..12) {
            val angleRad = Math.toRadians((h * 30 - 90).toDouble())
            val layout = textMeasurer.measure(h.toString(), numeralStyle)
            val x = center.x + (numberRadius * cos(angleRad)).toFloat() - layout.size.width / 2f
            val y = center.y + (numberRadius * sin(angleRad)).toFloat() - layout.size.height / 2f
            drawText(layout, topLeft = Offset(x, y))
        }

        // Hour hand (smoothly includes minute fraction)
        val hourDeg = ((time.hour % 12) + time.minute / 60.0) * 30.0 - 90.0
        val hourRad = Math.toRadians(hourDeg)
        drawLine(
            color = hourHandColor,
            start = center,
            end = Offset(
                center.x + (radius * 0.50f * cos(hourRad)).toFloat(),
                center.y + (radius * 0.50f * sin(hourRad)).toFloat(),
            ),
            strokeWidth = 9f,
            cap = StrokeCap.Round,
        )

        // Minute hand
        val minuteDeg = time.minute * 6.0 - 90.0
        val minuteRad = Math.toRadians(minuteDeg)
        drawLine(
            color = minuteHandColor,
            start = center,
            end = Offset(
                center.x + (radius * 0.74f * cos(minuteRad)).toFloat(),
                center.y + (radius * 0.74f * sin(minuteRad)).toFloat(),
            ),
            strokeWidth = 6f,
            cap = StrokeCap.Round,
        )

        // Center cap
        drawCircle(color = rimColor, radius = 9f, center = center)
        drawCircle(color = Color.White, radius = 3.5f, center = center)
    }
}
