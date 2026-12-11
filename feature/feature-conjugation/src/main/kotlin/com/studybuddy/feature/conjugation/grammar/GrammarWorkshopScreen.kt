package com.studybuddy.feature.conjugation.grammar

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PlayArrow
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.studybuddy.core.domain.model.grammar.GrammarCategory
import com.studybuddy.core.domain.model.grammar.GrammarQuestion
import com.studybuddy.core.ui.R as CoreUiR
import com.studybuddy.core.ui.animation.CelebrationOverlay
import com.studybuddy.core.ui.components.AvatarCompanionBanner
import com.studybuddy.core.ui.components.CompanionMood
import com.studybuddy.core.ui.components.StudyBuddyCard
import com.studybuddy.core.ui.theme.CorrectGreen
import com.studybuddy.core.ui.theme.IncorrectRed

@Composable
fun GrammarWorkshopScreen(
    onNavigateBack: () -> Unit,
    viewModel: GrammarWorkshopViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    GrammarWorkshopContent(
        state = state,
        onIntent = viewModel::onIntent,
        onNavigateBack = onNavigateBack,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GrammarWorkshopContent(
    state: GrammarWorkshopState,
    onIntent: (GrammarWorkshopIntent) -> Unit,
    onNavigateBack: () -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(CoreUiR.string.grammar_workshop_title)) },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (state.phase == GrammarScreenPhase.PRACTICE) {
                                onIntent(GrammarWorkshopIntent.ReturnToHub)
                            } else {
                                onNavigateBack()
                            }
                        },
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(CoreUiR.string.navigate_back),
                        )
                    }
                },
                actions = {
                    if (state.phase == GrammarScreenPhase.PRACTICE && state.totalRounds > 0) {
                        Text(
                            text = stringResource(
                                CoreUiR.string.math_lab_progress,
                                state.currentIndex + 1,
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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            when (state.phase) {
                GrammarScreenPhase.HUB -> GrammarHubContent(
                    state = state,
                    onStartCategory = { onIntent(GrammarWorkshopIntent.StartSession(it)) },
                    modifier = Modifier.widthIn(max = 680.dp),
                )
                GrammarScreenPhase.PRACTICE -> GrammarPracticeContent(
                    state = state,
                    onIntent = onIntent,
                    modifier = Modifier.widthIn(max = 680.dp),
                )
                GrammarScreenPhase.COMPLETE -> GrammarCompleteContent(
                    state = state,
                    onPlayAgain = { onIntent(GrammarWorkshopIntent.PlayAgain) },
                    onBackToHub = { onIntent(GrammarWorkshopIntent.ReturnToHub) },
                    onExit = onNavigateBack,
                    modifier = Modifier.widthIn(max = 680.dp),
                )
            }
        }
    }
}

@Composable
private fun GrammarHubContent(
    state: GrammarWorkshopState,
    onStartCategory: (GrammarCategory?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        StudyBuddyCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(CoreUiR.string.grammar_cat_all_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    if (state.dueCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                        ) {
                            Text(
                                text = stringResource(CoreUiR.string.grammar_due_badge, state.dueCount),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
                Text(
                    text = stringResource(CoreUiR.string.grammar_workshop_hero_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val overallProgress = if (state.totalQuestions > 0) {
                    state.totalMastered.toFloat() / state.totalQuestions.toFloat()
                } else {
                    0f
                }
                LinearProgressIndicator(
                    progress = { overallProgress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                )
                Text(
                    text = stringResource(
                        CoreUiR.string.grammar_mastered_summary,
                        state.totalMastered,
                        state.totalQuestions,
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Button(
                    onClick = { onStartCategory(null) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(CoreUiR.string.grammar_cat_all_title),
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        state.categorySummaries.forEach { summary ->
            GrammarCategoryCard(
                summary = summary,
                onClick = { onStartCategory(summary.category) },
            )
        }
    }
}

@Composable
private fun GrammarCategoryCard(
    summary: GrammarCategorySummary,
    onClick: () -> Unit,
) {
    val (titleRes, descRes, emoji) = when (summary.category) {
        GrammarCategory.HOMOPHONES -> Triple(
            CoreUiR.string.grammar_cat_homophones_title,
            CoreUiR.string.grammar_cat_homophones_desc,
            "🧩",
        )
        GrammarCategory.ARTICLES_GENDER -> Triple(
            CoreUiR.string.grammar_cat_articles_title,
            CoreUiR.string.grammar_cat_articles_desc,
            "🏷️",
        )
        GrammarCategory.PLURALS_AGREEMENT -> Triple(
            CoreUiR.string.grammar_cat_plurals_title,
            CoreUiR.string.grammar_cat_plurals_desc,
            "✨",
        )
    }

    val progress = if (summary.total > 0) {
        summary.mastered.toFloat() / summary.total.toFloat()
    } else {
        0f
    }

    StudyBuddyCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(text = emoji, style = MaterialTheme.typography.headlineSmall)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(titleRes),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(descRes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = "${summary.mastered}/${summary.total}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
            )
        }
    }
}

@Composable
private fun GrammarPracticeContent(
    state: GrammarWorkshopState,
    onIntent: (GrammarWorkshopIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val question = state.currentQuestion ?: return
    val (mood, companionMessage) = companionForGrammarState(state)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        LinearProgressIndicator(
            progress = { (state.currentIndex + 1).toFloat() / state.totalRounds.coerceAtLeast(1) },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
        )

        AvatarCompanionBanner(
            mood = mood,
            message = companionMessage,
            compact = true,
        )

        GrammarQuestionCard(
            question = question,
            state = state,
            onSpeak = { onIntent(GrammarWorkshopIntent.SpeakCurrentSentence) },
            onPickOption = { onIntent(GrammarWorkshopIntent.PickOption(it)) },
            onRevealTrick = { onIntent(GrammarWorkshopIntent.RevealTrick) },
        )

        if (state.showTrickHint) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lightbulb,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = question.trickForLocale(state.locale),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                }
            }
        }

        if (state.isAnswered) {
            val isCorrect = state.answerState == GrammarAnswerState.CORRECT
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isCorrect) {
                    CorrectGreen.copy(alpha = 0.16f)
                } else {
                    IncorrectRed.copy(alpha = 0.14f)
                },
                border = BorderStroke(
                    1.dp,
                    if (isCorrect) CorrectGreen else IncorrectRed,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = if (isCorrect) {
                            stringResource(CoreUiR.string.grammar_correct_feedback)
                        } else {
                            stringResource(
                                CoreUiR.string.grammar_wrong_feedback,
                                question.correctAnswer.trim(),
                            )
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isCorrect) CorrectGreen else IncorrectRed,
                    )
                    val isLast = state.currentIndex + 1 >= state.totalRounds
                    Button(
                        onClick = { onIntent(GrammarWorkshopIntent.NextQuestion) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(
                            text = stringResource(
                                if (isLast) {
                                    CoreUiR.string.grammar_finish_session
                                } else {
                                    CoreUiR.string.grammar_next_question
                                },
                            ),
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GrammarQuestionCard(
    question: GrammarQuestion,
    state: GrammarWorkshopState,
    onSpeak: () -> Unit,
    onPickOption: (String) -> Unit,
    onRevealTrick: () -> Unit,
) {
    StudyBuddyCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Text(
                        text = question.ruleTag,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                IconButton(onClick = onSpeak) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = stringResource(CoreUiR.string.grammar_listen_sentence),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            Text(
                text = stringResource(CoreUiR.string.grammar_prompt_fill_blank),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            val displaySentence = buildAnnotatedString {
                val parts = question.sentenceWithBlank.split("___")
                append(parts.firstOrNull().orEmpty())
                if (parts.size > 1) {
                    val fillColor = when (state.answerState) {
                        GrammarAnswerState.UNANSWERED -> MaterialTheme.colorScheme.primary
                        GrammarAnswerState.CORRECT -> CorrectGreen
                        GrammarAnswerState.INCORRECT -> IncorrectRed
                    }
                    val fillText = when (state.answerState) {
                        GrammarAnswerState.UNANSWERED -> " _____ "
                        GrammarAnswerState.CORRECT -> question.correctAnswer
                        GrammarAnswerState.INCORRECT -> question.correctAnswer
                    }
                    withStyle(
                        SpanStyle(
                            color = fillColor,
                            fontWeight = FontWeight.ExtraBold,
                        ),
                    ) {
                        append(fillText)
                    }
                    append(parts.drop(1).joinToString("___"))
                }
            }

            Text(
                text = displaySentence,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                question.options.forEach { option ->
                    val isSelected = state.selectedOption == option
                    val isCorrectOption = option == question.correctAnswer
                    val containerColor = when {
                        !state.isAnswered -> MaterialTheme.colorScheme.secondaryContainer
                        isCorrectOption -> CorrectGreen
                        isSelected -> IncorrectRed
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }
                    val contentColor = when {
                        !state.isAnswered -> MaterialTheme.colorScheme.onSecondaryContainer
                        isCorrectOption || isSelected -> MaterialTheme.colorScheme.onPrimary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }

                    FilledTonalButton(
                        onClick = { onPickOption(option) },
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
                            .height(54.dp),
                    ) {
                        Text(
                            text = option.trim(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            if (!state.isAnswered && !state.showTrickHint) {
                TextButton(onClick = onRevealTrick) {
                    Icon(
                        imageVector = Icons.Rounded.Lightbulb,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(CoreUiR.string.grammar_show_trick))
                }
            }
        }
    }
}

@Composable
private fun GrammarCompleteContent(
    state: GrammarWorkshopState,
    onPlayAgain: () -> Unit,
    onBackToHub: () -> Unit,
    onExit: () -> Unit,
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
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(CoreUiR.string.grammar_done_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(
                    CoreUiR.string.grammar_done_summary,
                    state.correctCount,
                    state.totalRounds,
                    state.sessionPoints,
                ),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onPlayAgain,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text(stringResource(CoreUiR.string.grammar_play_again), fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onBackToHub,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text(stringResource(CoreUiR.string.grammar_back_to_topics))
            }
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onExit) {
                Text(stringResource(CoreUiR.string.navigate_back))
            }
        }
        CelebrationOverlay(visible = true, onDismiss = {})
    }
}

@Composable
private fun companionForGrammarState(state: GrammarWorkshopState): Pair<CompanionMood, String> = when {
    state.answerState == GrammarAnswerState.CORRECT && state.streak >= 3 ->
        CompanionMood.STREAK_FIRE to stringResource(CoreUiR.string.companion_streak_fire, state.streak)
    state.answerState == GrammarAnswerState.CORRECT ->
        CompanionMood.CHEERING to stringResource(CoreUiR.string.companion_cheering)
    state.answerState == GrammarAnswerState.INCORRECT ->
        CompanionMood.ENCOURAGING to stringResource(CoreUiR.string.companion_encouraging)
    state.streak >= 3 ->
        CompanionMood.STREAK_FIRE to stringResource(CoreUiR.string.companion_streak_fire, state.streak)
    else ->
        CompanionMood.IDLE to stringResource(CoreUiR.string.companion_ready)
}
