package com.studybuddy.feature.home.dailymix

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.studybuddy.core.domain.model.dailymix.DailyMixEngine
import com.studybuddy.core.domain.model.dailymix.DailyMixSubject
import com.studybuddy.core.ui.R as CoreUiR
import com.studybuddy.core.ui.animation.CelebrationOverlay
import com.studybuddy.core.ui.components.AvatarCompanionBanner
import com.studybuddy.core.ui.components.CompanionMood
import com.studybuddy.core.ui.components.LoadingState
import com.studybuddy.core.ui.components.StudyBuddyCard
import com.studybuddy.core.ui.theme.CorrectGreen
import com.studybuddy.core.ui.theme.IncorrectRed

@Composable
fun DailyMixScreen(
    onNavigateBack: () -> Unit,
    viewModel: DailyMixViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    DailyMixContent(
        state = state,
        onIntent = viewModel::onIntent,
        onNavigateBack = onNavigateBack,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DailyMixContent(
    state: DailyMixState,
    onIntent: (DailyMixIntent) -> Unit,
    onNavigateBack: () -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(CoreUiR.string.daily_mix_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(CoreUiR.string.navigate_back),
                        )
                    }
                },
                actions = {
                    if (!state.isLoading && !state.isComplete && state.totalCards > 0) {
                        Text(
                            text = "${state.currentIndex + 1} / ${state.totalCards}",
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(end = 16.dp),
                        )
                    }
                },
            )
        },
    ) { padding ->
        if (state.isLoading) {
            LoadingState(modifier = Modifier.padding(padding))
            return@Scaffold
        }

        if (state.isComplete) {
            DailyMixCompleteOverlay(
                state = state,
                onPlayAgain = { onIntent(DailyMixIntent.PlayAgain) },
                onBack = onNavigateBack,
                modifier = Modifier.padding(padding),
            )
            return@Scaffold
        }

        val card = state.currentCard ?: return@Scaffold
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
                    progress = { (state.currentIndex + 1).toFloat() / state.totalCards.coerceAtLeast(1) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                )

                val (mood, msg) = companionForDailyMix(state)
                AvatarCompanionBanner(mood = mood, message = msg, compact = true)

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
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(text = card.badgeEmoji, fontSize = 26.sp)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                            ) {
                                Text(
                                    text = stringResource(subjectLabelRes(card.subject)),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }

                        if (card.subPrompt.isNotBlank()) {
                            Text(
                                text = card.subPrompt,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }

                        Text(
                            text = card.prompt,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            val columns = if (card.options.any { it.length > 12 }) 1 else 2
                            card.options.chunked(columns).forEach { rowOptions ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    rowOptions.forEach { option ->
                                        val isSelected = state.selectedOption == option
                                        val isCorrectOpt = option == card.correctAnswer
                                        val bgColor = when {
                                            !state.isAnswered -> MaterialTheme.colorScheme.secondaryContainer
                                            isCorrectOpt -> CorrectGreen
                                            isSelected -> IncorrectRed
                                            else -> MaterialTheme.colorScheme.surfaceVariant
                                        }
                                        val fgColor = when {
                                            !state.isAnswered -> MaterialTheme.colorScheme.onSecondaryContainer
                                            isCorrectOpt || isSelected -> MaterialTheme.colorScheme.onPrimary
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                        FilledTonalButton(
                                            onClick = { onIntent(DailyMixIntent.PickOption(option)) },
                                            enabled = !state.isAnswered,
                                            colors = ButtonDefaults.filledTonalButtonColors(
                                                containerColor = bgColor,
                                                contentColor = fgColor,
                                                disabledContainerColor = bgColor,
                                                disabledContentColor = fgColor,
                                            ),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 54.dp),
                                        ) {
                                            Text(
                                                text = option.trim(),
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
                    val isCorrect = state.feedback == MixAnswerFeedback.CORRECT
                    val tint = if (isCorrect) CorrectGreen else IncorrectRed
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = tint.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, tint.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = card.explanation,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Button(
                                onClick = { onIntent(DailyMixIntent.NextCard) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Text(
                                    text = stringResource(CoreUiR.string.math_lab_next),
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyMixCompleteOverlay(
    state: DailyMixState,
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
            Spacer(Modifier.height(18.dp))
            Text(
                text = stringResource(CoreUiR.string.daily_mix_complete_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(
                    CoreUiR.string.daily_mix_complete_summary,
                    state.correctCount,
                    state.totalCards,
                    state.sessionPoints,
                ),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(CoreUiR.string.daily_mix_combo_bonus, DailyMixEngine.COMBO_FINISH_BONUS),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onPlayAgain,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text(stringResource(CoreUiR.string.math_lab_play_again), fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onBack,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text(stringResource(CoreUiR.string.navigate_back))
            }
        }
        CelebrationOverlay(visible = true)
    }
}

@Composable
private fun companionForDailyMix(state: DailyMixState): Pair<CompanionMood, String> = when {
    state.feedback == MixAnswerFeedback.CORRECT && state.streak >= 3 ->
        CompanionMood.STREAK_FIRE to stringResource(CoreUiR.string.companion_streak_fire, state.streak)
    state.feedback == MixAnswerFeedback.CORRECT ->
        CompanionMood.CHEERING to stringResource(CoreUiR.string.companion_cheering)
    state.feedback == MixAnswerFeedback.INCORRECT ->
        CompanionMood.ENCOURAGING to stringResource(CoreUiR.string.companion_encouraging)
    state.streak >= 3 ->
        CompanionMood.STREAK_FIRE to stringResource(CoreUiR.string.companion_streak_fire, state.streak)
    else ->
        CompanionMood.IDLE to stringResource(CoreUiR.string.companion_ready)
}

private fun subjectLabelRes(subject: DailyMixSubject): Int = when (subject) {
    DailyMixSubject.MATH -> CoreUiR.string.daily_mix_subject_math
    DailyMixSubject.GRAMMAR -> CoreUiR.string.daily_mix_subject_grammar
    DailyMixSubject.VERBS -> CoreUiR.string.daily_mix_subject_verbs
    DailyMixSubject.SPELLING -> CoreUiR.string.daily_mix_subject_spelling
}
