package com.studybuddy.feature.math.tables.drill

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.studybuddy.core.domain.model.mathfacts.MathFact
import com.studybuddy.core.domain.model.mathfacts.TablesCard
import com.studybuddy.core.ui.R as CoreUiR
import com.studybuddy.core.ui.animation.CelebrationOverlay
import com.studybuddy.core.ui.components.AvatarCompanionBanner
import com.studybuddy.core.ui.components.CompanionMood
import com.studybuddy.core.ui.components.PracticeCompanion
import com.studybuddy.core.ui.components.StudyBuddyCard
import com.studybuddy.core.ui.components.praiseRes
import com.studybuddy.core.ui.theme.StudyBuddyTheme

@Composable
fun TablesDrillScreen(
    onNavigateBack: () -> Unit,
    viewModel: TablesDrillViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    TablesDrillContent(
        state = state,
        onIntent = viewModel::onIntent,
        onNavigateBack = onNavigateBack,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TablesDrillContent(
    state: TablesDrillState,
    onIntent: (TablesDrillIntent) -> Unit,
    onNavigateBack: () -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    if (state.phase == TablesDrillPhase.DRILLING) {
                        val count = "${(state.index + 1).coerceAtMost(state.plannedTotal)} / ${state.plannedTotal}"
                        val resumed = stringResource(CoreUiR.string.practice_resumed)
                        Text(if (state.resumed) "$resumed · $count" else count)
                    } else {
                        Text(stringResource(CoreUiR.string.tables_title))
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(CoreUiR.string.navigate_back),
                        )
                    }
                },
                actions = {
                    if (state.phase == TablesDrillPhase.DRILLING && state.combo > 1) {
                        Text(
                            text = stringResource(CoreUiR.string.drill_combo, state.combo),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier
                                .padding(end = 16.dp)
                                .alpha(if (state.comboPaused) DIMMED_ALPHA else 1f),
                        )
                    }
                },
            )
        },
        bottomBar = {
            if (state.phase == TablesDrillPhase.DRILLING) {
                // Above the keypad rather than below it: a small phone must
                // never hide the button that submits the answer.
                Surface(color = MaterialTheme.colorScheme.surface) {
                    PrimaryAction(
                        state = state,
                        onIntent = onIntent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                    )
                }
            }
        },
    ) { padding ->
        when (state.phase) {
            TablesDrillPhase.LOADING -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator() }

            TablesDrillPhase.DRILLING -> DrillBody(
                state = state,
                onIntent = onIntent,
                modifier = Modifier.padding(padding),
            )

            TablesDrillPhase.ERROR -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(CoreUiR.string.tables_drill_unavailable),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                )
            }

            TablesDrillPhase.RESULTS -> ResultsBody(
                state = state,
                onIntent = onIntent,
                onNavigateBack = onNavigateBack,
                modifier = Modifier.padding(padding),
            )
        }
    }
}

@Composable
private fun DrillBody(
    state: TablesDrillState,
    onIntent: (TablesDrillIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val card = state.currentCard ?: return

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        PracticeCompanion(
            index = state.index,
            total = state.total,
            isCorrect = when (state.feedback) {
                TablesFeedback.Idle -> null
                is TablesFeedback.Correct -> true
                else -> false
            },
            streak = state.combo,
            retried = state.wrongAttempts > 0 || state.isBonusLap,
        )
        Spacer(Modifier.height(10.dp))
        PromptCard(card = card, state = state, onIntent = onIntent)
        Spacer(Modifier.height(12.dp))
        FeedbackArea(state = state)
        state.coachingBoard?.let { board ->
            FactBoardButton(board, explore = false)
        }
        Spacer(Modifier.height(12.dp))

        if (!state.isResolved) {
            NumericKeypad(
                onDigit = { onIntent(TablesDrillIntent.Digit(it)) },
                onBackspace = { onIntent(TablesDrillIntent.Backspace) },
            )
        }
    }
}

@Composable
private fun PrimaryAction(
    state: TablesDrillState,
    onIntent: (TablesDrillIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.isResolved) {
        Button(
            onClick = { onIntent(TablesDrillIntent.Next) },
            modifier = modifier,
        ) { Text(stringResource(CoreUiR.string.drill_next)) }
    } else {
        Button(
            onClick = { onIntent(TablesDrillIntent.Submit) },
            enabled = state.input.isNotBlank(),
            modifier = modifier,
        ) { Text(stringResource(CoreUiR.string.drill_submit)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PromptCard(
    card: TablesCard,
    state: TablesDrillState,
    onIntent: (TablesDrillIntent) -> Unit,
) {
    StudyBuddyCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            ) {
                Text(
                    text = "${state.currentPrompt} =",
                    style = MaterialTheme.typography.displaySmall,
                )
                AnswerSlot(input = state.input, isResolved = state.isResolved)
            }
            if (state.isResolved && state.isCurrentDivision) {
                Text(
                    text = card.fact.factFamilySummary,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(
                onClick = { onIntent(TablesDrillIntent.Replay) },
                modifier = Modifier.size(64.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = stringResource(CoreUiR.string.drill_replay),
                    modifier = Modifier.size(40.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun AnswerSlot(
    input: String,
    isResolved: Boolean,
) {
    Text(
        text = input.ifBlank { "?" },
        style = MaterialTheme.typography.displaySmall,
        color = if (isResolved) {
            MaterialTheme.colorScheme.tertiary
        } else {
            MaterialTheme.colorScheme.primary
        },
    )
}

@Composable
private fun FeedbackArea(state: TablesDrillState) {
    when (val feedback = state.feedback) {
        TablesFeedback.Idle -> Unit

        TablesFeedback.Nudge -> FeedbackText(
            text = stringResource(CoreUiR.string.tables_drill_nudge),
            color = MaterialTheme.colorScheme.secondary,
        )

        is TablesFeedback.Strategy -> FeedbackText(
            text = stringResource(
                CoreUiR.string.tables_drill_strategy,
                feedback.neighbor.prompt,
                feedback.neighborProduct,
                state.currentCard?.fact?.prompt.orEmpty(),
            ),
            color = MaterialTheme.colorScheme.secondary,
        )

        is TablesFeedback.DivisionStrategy -> FeedbackText(
            text = stringResource(
                CoreUiR.string.tables_division_strategy_hint,
                feedback.table,
                feedback.product,
            ),
            color = MaterialTheme.colorScheme.secondary,
        )

        is TablesFeedback.Copy -> FeedbackText(
            text = stringResource(CoreUiR.string.tables_drill_copy, feedback.answer),
            color = MaterialTheme.colorScheme.secondary,
        )

        // A bonus lap earns nothing — it was already paid for — so praise alone.
        is TablesFeedback.Correct -> FeedbackText(
            text = stringResource(praiseRes(feedback.praiseSeed)) +
                if (feedback.pointsEarned > 0) " +${feedback.pointsEarned}" else "",
            color = MaterialTheme.colorScheme.tertiary,
        )
    }
}

@Composable
private fun FeedbackText(
    text: String,
    color: Color,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = color,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun ResultsBody(
    state: TablesDrillState,
    onIntent: (TablesDrillIntent) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AvatarCompanionBanner(
                mood = CompanionMood.VICTORY,
                message = stringResource(CoreUiR.string.companion_victory),
            )
            Text(
                text = stringResource(CoreUiR.string.tables_drill_done),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.tertiary,
                textAlign = TextAlign.Center,
            )
            state.homeworkCredit?.let { counted ->
                Text(
                    text = stringResource(
                        when {
                            counted -> CoreUiR.string.practice_recorded
                            state.cardIsDivision.all { it } -> CoreUiR.string.practice_division
                            else -> CoreUiR.string.practice_wrong_target
                        },
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                )
            }
            Text(
                text = stringResource(CoreUiR.string.tables_drill_points, state.sessionPoints),
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = stringResource(
                    CoreUiR.string.tables_drill_first_try,
                    state.firstTryCount,
                    state.plannedTotal,
                ),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (state.growths.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(CoreUiR.string.tables_drill_grew),
                    style = MaterialTheme.typography.titleMedium,
                )
                state.growths.forEach { growth ->
                    Text(
                        text = "${growth.fact.prompt} ${boxEmoji(growth.fromBox)} → ${boxEmoji(growth.toBox)}",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { onIntent(TablesDrillIntent.PlayAgain) },
                enabled = state.homeworkCredit != null,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(CoreUiR.string.tables_drill_again)) }
            OutlinedButton(
                onClick = onNavigateBack,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(CoreUiR.string.tables_drill_back_to_garden)) }
        }

        CelebrationOverlay(visible = true)
    }
}

private fun boxEmoji(box: Int): String = when {
    box <= 0 -> "🌱"
    box == 1 -> "🌿"
    box <= 3 -> "🌸"
    else -> "🌳"
}

private const val DIMMED_ALPHA = 0.4f

@Preview(showBackground = true)
@Composable
private fun TablesDrillPreview() {
    StudyBuddyTheme {
        TablesDrillContent(
            state = TablesDrillState(
                phase = TablesDrillPhase.DRILLING,
                cards = listOf(TablesCard(fact = MathFact(7, 8), box = 1, isNew = false)),
                input = "5",
            ),
            onIntent = {},
            onNavigateBack = {},
        )
    }
}
