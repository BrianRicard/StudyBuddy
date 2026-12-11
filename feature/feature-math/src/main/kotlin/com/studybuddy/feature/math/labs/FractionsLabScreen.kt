package com.studybuddy.feature.math.labs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.studybuddy.core.domain.model.mathlabs.FractionComparison
import com.studybuddy.core.domain.model.mathlabs.FractionQuestion
import com.studybuddy.core.domain.model.mathlabs.FractionVisualShape
import com.studybuddy.core.ui.R as CoreUiR
import com.studybuddy.core.ui.animation.CelebrationOverlay
import com.studybuddy.core.ui.components.AvatarCompanionBanner
import com.studybuddy.core.ui.components.CompanionMood
import com.studybuddy.core.ui.components.StudyBuddyCard
import com.studybuddy.core.ui.theme.CorrectGreen
import com.studybuddy.core.ui.theme.IncorrectRed
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun FractionsLabScreen(
    onNavigateBack: () -> Unit,
    viewModel: FractionsLabViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    FractionsLabContent(
        state = state,
        onIntent = viewModel::onIntent,
        onNavigateBack = onNavigateBack,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FractionsLabContent(
    state: FractionsLabState,
    onIntent: (FractionsLabIntent) -> Unit,
    onNavigateBack: () -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(CoreUiR.string.math_lab_fractions_title)) },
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
                onPlayAgain = { onIntent(FractionsLabIntent.PlayAgain) },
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
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            LinearProgressIndicator(
                progress = { (state.index + 1).toFloat() / state.totalRounds.coerceAtLeast(1) },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
            )

            val (mood, message) = labCompanionMood(state.feedback, state.streak)
            AvatarCompanionBanner(mood = mood, message = message, compact = true)

            when (question) {
                is FractionQuestion.Identify -> IdentifyFractionCard(
                    question = question,
                    state = state,
                    onIntent = onIntent,
                )
                is FractionQuestion.Shade -> ShadeFractionCard(
                    question = question,
                    state = state,
                    onIntent = onIntent,
                )
                is FractionQuestion.Compare -> CompareFractionCard(
                    question = question,
                    state = state,
                    onIntent = onIntent,
                )
            }

            if (state.isAnswered) {
                val answerDisplay = when (question) {
                    is FractionQuestion.Identify -> question.target.display
                    is FractionQuestion.Shade -> question.target.display
                    is FractionQuestion.Compare ->
                        "${question.left.display} ${question.correct.symbol} ${question.right.display}"
                }
                LabFeedbackCard(
                    feedback = state.feedback,
                    answerText = stringResource(CoreUiR.string.fractions_correct_answer, answerDisplay),
                    onNext = { onIntent(FractionsLabIntent.Next) },
                )
            }
        }
    }
}

@Composable
private fun IdentifyFractionCard(
    question: FractionQuestion.Identify,
    state: FractionsLabState,
    onIntent: (FractionsLabIntent) -> Unit,
) {
    StudyBuddyCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(CoreUiR.string.fractions_prompt_identify),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            FractionVisual(
                denominator = question.target.denominator,
                shadedIndices = (0 until question.target.numerator).toSet(),
                shape = question.visualShape,
                size = 180.dp,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                question.options.forEach { option ->
                    FilledTonalButton(
                        onClick = { onIntent(FractionsLabIntent.PickFraction(option)) },
                        enabled = !state.isAnswered,
                        modifier = Modifier.weight(1f).height(56.dp),
                    ) {
                        Text(
                            text = option.display,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShadeFractionCard(
    question: FractionQuestion.Shade,
    state: FractionsLabState,
    onIntent: (FractionsLabIntent) -> Unit,
) {
    StudyBuddyCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(CoreUiR.string.fractions_prompt_shade, question.target.display),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            FractionVisual(
                denominator = question.target.denominator,
                shadedIndices = state.shadedSlices,
                shape = question.visualShape,
                size = 196.dp,
                onTapSlice = { idx -> onIntent(FractionsLabIntent.ToggleSlice(idx)) },
            )
            Text(
                text = stringResource(
                    CoreUiR.string.fractions_shaded_count,
                    state.shadedSlices.size,
                    question.target.denominator,
                ),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )
            if (!state.isAnswered) {
                Button(
                    onClick = { onIntent(FractionsLabIntent.SubmitShade) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(CoreUiR.string.math_lab_check))
                }
            }
        }
    }
}

@Composable
private fun CompareFractionCard(
    question: FractionQuestion.Compare,
    state: FractionsLabState,
    onIntent: (FractionsLabIntent) -> Unit,
) {
    StudyBuddyCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(CoreUiR.string.fractions_prompt_compare),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    FractionVisual(
                        denominator = question.left.denominator,
                        shadedIndices = (0 until question.left.numerator).toSet(),
                        shape = question.visualShape,
                        size = 112.dp,
                    )
                    Text(
                        text = question.left.display,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    text = if (state.isAnswered) question.correct.symbol else "?",
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    FractionVisual(
                        denominator = question.right.denominator,
                        shadedIndices = (0 until question.right.numerator).toSet(),
                        shape = question.visualShape,
                        size = 112.dp,
                    )
                    Text(
                        text = question.right.display,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                FractionComparison.entries.forEach { comparison ->
                    FilledTonalButton(
                        onClick = { onIntent(FractionsLabIntent.PickComparison(comparison)) },
                        enabled = !state.isAnswered,
                        modifier = Modifier.weight(1f).height(56.dp),
                    ) {
                        Text(
                            text = comparison.symbol,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FractionVisual(
    denominator: Int,
    shadedIndices: Set<Int>,
    shape: FractionVisualShape,
    size: Dp,
    onTapSlice: ((Int) -> Unit)? = null,
) {
    val filledColor = MaterialTheme.colorScheme.primary
    val emptyColor = MaterialTheme.colorScheme.surfaceVariant
    val borderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)

    if (shape == FractionVisualShape.BAR) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(RoundedCornerShape(14.dp))
                .border(2.dp, borderColor, RoundedCornerShape(14.dp)),
        ) {
            repeat(denominator) { index ->
                val isShaded = index in shadedIndices
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .background(if (isShaded) filledColor else emptyColor)
                        .border(1.dp, borderColor)
                        .then(
                            if (onTapSlice != null) {
                                Modifier.clickable { onTapSlice(index) }
                            } else {
                                Modifier
                            },
                        ),
                )
            }
        }
    } else {
        Canvas(
            modifier = Modifier
                .size(size)
                .then(
                    if (onTapSlice != null) {
                        Modifier.pointerInput(denominator) {
                            detectTapGestures { offset ->
                                val cx = this.size.width / 2f
                                val cy = this.size.height / 2f
                                val angleRad = atan2(offset.y - cy, offset.x - cx)
                                val degFromTop = ((angleRad * 180.0 / PI) + 90.0 + 360.0) % 360.0
                                val sweep = 360.0 / denominator
                                val sliceIdx = (degFromTop / sweep).toInt().coerceIn(0, denominator - 1)
                                onTapSlice(sliceIdx)
                            }
                        }
                    } else {
                        Modifier
                    },
                ),
        ) {
            val radius = this.size.minDimension / 2f - 6f
            val topLeft = Offset(center.x - radius, center.y - radius)
            val arcSize = Size(radius * 2f, radius * 2f)
            val sweep = 360f / denominator
            repeat(denominator) { index ->
                val startAngle = -90f + index * sweep
                drawArc(
                    color = if (index in shadedIndices) filledColor else emptyColor,
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    useCenter = true,
                    topLeft = topLeft,
                    size = arcSize,
                )
            }
            // Slice dividers and crisp outer ring
            drawCircle(color = borderColor, radius = radius, center = center, style = Stroke(width = 4f))
            repeat(denominator) { index ->
                val rad = Math.toRadians((-90f + index * sweep).toDouble())
                drawLine(
                    color = borderColor,
                    start = center,
                    end = Offset(
                        x = center.x + (radius * cos(rad)).toFloat(),
                        y = center.y + (radius * sin(rad)).toFloat(),
                    ),
                    strokeWidth = 3.5f,
                )
            }
        }
    }
}

@Composable
internal fun labCompanionMood(
    feedback: LabFeedback,
    streak: Int,
): Pair<CompanionMood, String> = when {
    feedback == LabFeedback.CORRECT && streak >= 3 ->
        CompanionMood.STREAK_FIRE to stringResource(CoreUiR.string.companion_streak_fire, streak)
    feedback == LabFeedback.CORRECT ->
        CompanionMood.CHEERING to stringResource(CoreUiR.string.companion_cheering)
    feedback == LabFeedback.INCORRECT ->
        CompanionMood.ENCOURAGING to stringResource(CoreUiR.string.companion_encouraging)
    streak >= 3 ->
        CompanionMood.STREAK_FIRE to stringResource(CoreUiR.string.companion_streak_fire, streak)
    else ->
        CompanionMood.IDLE to stringResource(CoreUiR.string.companion_ready)
}

@Composable
internal fun LabFeedbackCard(
    feedback: LabFeedback,
    answerText: String,
    onNext: () -> Unit,
) {
    val isCorrect = feedback == LabFeedback.CORRECT
    val tint = if (isCorrect) CorrectGreen else IncorrectRed
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = tint.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isCorrect) "✅ " + stringResource(CoreUiR.string.companion_cheering) else answerText,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = tint,
                )
            }
            Button(onClick = onNext) {
                Text(stringResource(CoreUiR.string.math_lab_next))
            }
        }
    }
}

@Composable
internal fun LabCompleteOverlay(
    correctCount: Int,
    totalRounds: Int,
    sessionPoints: Int,
    onPlayAgain: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            AvatarCompanionBanner(
                mood = CompanionMood.VICTORY,
                message = stringResource(CoreUiR.string.companion_victory),
            )
            Spacer(Modifier.height(20.dp))
            Text(
                text = stringResource(CoreUiR.string.math_lab_done_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(
                    CoreUiR.string.math_lab_score_summary,
                    correctCount,
                    totalRounds,
                    sessionPoints,
                ),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(28.dp))
            Button(onClick = onPlayAgain, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(CoreUiR.string.math_lab_play_again))
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(CoreUiR.string.navigate_back))
            }
        }
        CelebrationOverlay(visible = true)
    }
}
