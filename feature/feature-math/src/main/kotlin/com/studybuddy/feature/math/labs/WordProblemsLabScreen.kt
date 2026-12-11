package com.studybuddy.feature.math.labs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.studybuddy.core.domain.model.mathlabs.BarModelDiagram
import com.studybuddy.core.domain.model.mathlabs.WordProblemKind
import com.studybuddy.core.ui.R as CoreUiR
import com.studybuddy.core.ui.components.AvatarCompanionBanner
import com.studybuddy.core.ui.components.StudyBuddyCard
import com.studybuddy.core.ui.theme.CorrectGreen
import com.studybuddy.core.ui.theme.IncorrectRed

@Composable
fun WordProblemsLabScreen(
    onNavigateBack: () -> Unit,
    viewModel: WordProblemsLabViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    WordProblemsLabContent(
        state = state,
        onIntent = viewModel::onIntent,
        onNavigateBack = onNavigateBack,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WordProblemsLabContent(
    state: WordProblemsLabState,
    onIntent: (WordProblemsLabIntent) -> Unit,
    onNavigateBack: () -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(CoreUiR.string.math_lab_word_problems_title)) },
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
                onPlayAgain = { onIntent(WordProblemsLabIntent.PlayAgain) },
                onBack = onNavigateBack,
                modifier = Modifier.padding(padding),
            )
            return@Scaffold
        }

        val question = state.currentQuestion ?: return@Scaffold
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                LinearProgressIndicator(
                    progress = { (state.index + 1).toFloat() / state.totalRounds.coerceAtLeast(1) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                )

                val (mood, message) = labCompanionMood(state.feedback, state.streak)
                AvatarCompanionBanner(mood = mood, message = message, compact = true)

                StudyBuddyCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(text = question.emoji, fontSize = 34.sp)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                            ) {
                                Text(
                                    text = stringResource(kindLabelRes(question.kind)),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }

                        Text(
                            text = question.storyFor(state.locale),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                        )

                        if (state.showBarModelHint) {
                            VisualBarModelCard(
                                diagram = question.barModel,
                                equationHint = if (state.isAnswered) question.equationHint else null,
                            )
                        } else if (!state.isAnswered) {
                            TextButton(
                                onClick = { onIntent(WordProblemsLabIntent.ToggleBarModelHint) },
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lightbulb,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(CoreUiR.string.word_problems_show_bar_model))
                            }
                        }

                        val unit = question.unitFor(state.locale)
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            question.options.chunked(2).forEach { rowOptions ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    rowOptions.forEach { option ->
                                        val isSelected = state.selectedOption == option
                                        val isCorrectOpt = option == question.correctAnswer
                                        val containerColor = when {
                                            !state.isAnswered -> MaterialTheme.colorScheme.secondaryContainer
                                            isCorrectOpt -> CorrectGreen
                                            isSelected -> IncorrectRed
                                            else -> MaterialTheme.colorScheme.surfaceVariant
                                        }
                                        val contentColor = when {
                                            !state.isAnswered -> MaterialTheme.colorScheme.onSecondaryContainer
                                            isCorrectOpt || isSelected -> MaterialTheme.colorScheme.onPrimary
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                        FilledTonalButton(
                                            onClick = { onIntent(WordProblemsLabIntent.PickAnswer(option)) },
                                            enabled = !state.isAnswered,
                                            colors = ButtonDefaults.filledTonalButtonColors(
                                                containerColor = containerColor,
                                                contentColor = contentColor,
                                                disabledContainerColor = containerColor,
                                                disabledContentColor = contentColor,
                                            ),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(56.dp),
                                        ) {
                                            Text(
                                                text = "$option $unit",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (state.isAnswered) {
                    val unit = question.unitFor(state.locale)
                    LabFeedbackCard(
                        feedback = state.feedback,
                        answerText = "${question.equationHint} ($unit)",
                        onNext = { onIntent(WordProblemsLabIntent.Next) },
                    )
                }
            }
        }
    }
}

@Composable
private fun VisualBarModelCard(
    diagram: BarModelDiagram,
    equationHint: String?,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(CoreUiR.string.word_problems_bar_model_title),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
            )

            // Total bar bracket header
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = diagram.totalLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 6.dp),
                )
            }

            // Proportional segment blocks
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp)),
            ) {
                diagram.segments.forEachIndexed { idx, label ->
                    val segBg = if (idx % 2 == 0) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surface
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .background(segBg)
                            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            if (equationHint != null) {
                Text(
                    text = equationHint,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

private fun kindLabelRes(kind: WordProblemKind): Int = when (kind) {
    WordProblemKind.ADDITION -> CoreUiR.string.word_problems_kind_add
    WordProblemKind.SUBTRACTION -> CoreUiR.string.word_problems_kind_sub
    WordProblemKind.MULTIPLICATION -> CoreUiR.string.word_problems_kind_mul
    WordProblemKind.DIVISION -> CoreUiR.string.word_problems_kind_div
    WordProblemKind.TWO_STEP -> CoreUiR.string.word_problems_kind_two_step
}
