package com.studybuddy.feature.dictee.practice

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.studybuddy.core.common.extensions.normalizedSpelling
import com.studybuddy.core.domain.model.DicteeWord
import com.studybuddy.core.domain.model.InputMode
import com.studybuddy.core.ui.R as CoreUiR
import com.studybuddy.core.ui.adaptive.AdaptiveDimensDefaults
import com.studybuddy.core.ui.adaptive.ContentConstraint
import com.studybuddy.core.ui.adaptive.LayoutType
import com.studybuddy.core.ui.adaptive.LocalLayoutType
import com.studybuddy.core.ui.adaptive.TwoPaneLayout
import com.studybuddy.core.ui.animation.CelebrationOverlay
import com.studybuddy.core.ui.animation.PointsFlyUp
import com.studybuddy.core.ui.animation.isReducedMotionEnabled
import com.studybuddy.core.ui.components.AvatarCompanionBanner
import com.studybuddy.core.ui.components.CompanionMood
import com.studybuddy.core.ui.components.PointsBadge
import com.studybuddy.core.ui.components.PracticeCompanion
import com.studybuddy.core.ui.components.StreakIndicator
import com.studybuddy.core.ui.components.StudyBuddyProgressBar
import com.studybuddy.core.ui.sound.SoundCue
import com.studybuddy.core.ui.sound.SoundEffectPlayer
import com.studybuddy.core.ui.theme.LocalAccessibilityConfig
import com.studybuddy.core.ui.theme.LocalSelectedSound
import com.studybuddy.core.ui.theme.SyllableHighlighter
import com.studybuddy.shared.ink.HandwritingCanvas

// Shared feedback colors — identical to poems section
private val CorrectBg = Color(0xFFC8E6C9)
private val CorrectText = Color(0xFF2E7D32)
private val AccentWrongBg = Color(0xFFFFE0B2)
private val AccentWrongText = Color(0xFFE65100)
private val WrongBg = Color(0xFFFFCDD2)
private val MissingUnderline = Color(0xFFEF5350)
private val ExtraText = Color(0xFF757575)
private val StarGold = Color(0xFFFFB300)

// Action button colors — indigo/blue for dictée (red is for poems mic)
private val DicteeAction = Color(0xFF5C6BC0)

@Composable
fun DicteePracticeScreen(
    onNavigateBack: () -> Unit,
    viewModel: DicteePracticeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val rewardSound by rememberUpdatedState(LocalSelectedSound.current)
    val focusManager = LocalFocusManager.current

    LaunchedEffect(viewModel, focusManager) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is DicteePracticeEffect.WordScored -> {
                    if (effect.correct) SoundEffectPlayer.play(rewardSound) else SoundEffectPlayer.play(SoundCue.RETRY)
                }
                is DicteePracticeEffect.ShowPoints -> { /* Handled by animation in UI */ }
                // isComplete switches to the summary. Leave it visible until Done or Back.
                is DicteePracticeEffect.NavigateToResults -> focusManager.clearFocus()
            }
        }
    }

    DicteePracticeContent(
        state = state,
        onIntent = viewModel::onIntent,
        onNavigateBack = onNavigateBack,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DicteePracticeContent(
    state: DicteePracticeState,
    onIntent: (DicteePracticeIntent) -> Unit,
    onNavigateBack: () -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    val resumed = stringResource(CoreUiR.string.practice_resumed)
                    Text(if (state.resumed && !state.isComplete) "$resumed · ${state.listTitle}" else state.listTitle)
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(CoreUiR.string.navigate_back),
                        )
                    }
                },
                actions = {
                    PointsBadge(points = state.sessionScore.toLong())
                    Spacer(modifier = Modifier.width(8.dp))
                    if (state.streak > 0) {
                        StreakIndicator(streak = state.streak)
                    }
                },
            )
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding).imePadding()) {
            if (state.isComplete) {
                SessionSummaryContent(
                    state = state,
                    onNavigateBack = onNavigateBack,
                )
            } else {
                val layoutType = LocalLayoutType.current
                when (layoutType) {
                    LayoutType.COMPACT -> PracticeWordCompact(
                        state = state,
                        onIntent = onIntent,
                    )
                    LayoutType.MEDIUM -> PracticeWordMedium(
                        state = state,
                        onIntent = onIntent,
                    )
                    LayoutType.EXPANDED -> PracticeWordExpanded(
                        state = state,
                        onIntent = onIntent,
                    )
                }
            }

            // Celebration overlay for correct answers
            AnimatedVisibility(
                visible = state.sessionState == DicteeSessionState.SCORED &&
                    state.feedback?.isCorrect == true,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                CelebrationOverlay(visible = true, playSound = false)
            }

            // Points fly-up animation
            AnimatedVisibility(
                visible = state.sessionState == DicteeSessionState.SCORED &&
                    state.feedback?.isCorrect == true,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    PointsFlyUp(
                        points = when (state.inputMode) {
                            InputMode.KEYBOARD, InputMode.LETTER_TILES -> 10
                            InputMode.HANDWRITING -> 15
                        },
                    )
                }
            }
        }
    }
}

// region COMPACT layout

@Composable
private fun PracticeWordCompact(
    state: DicteePracticeState,
    onIntent: (DicteePracticeIntent) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ProgressSection(state = state)

        Spacer(modifier = Modifier.height(14.dp))

        SpeakerButton(
            isPlaying = state.isPlaying,
            hasListenedOnce = state.hasListenedAtLeastOnce,
            onClick = { onIntent(DicteePracticeIntent.PlayWord) },
        )

        SlowReplayAndHint(state = state, onIntent = onIntent)

        Spacer(modifier = Modifier.height(16.dp))

        if (state.sessionState == DicteeSessionState.CHECKING) {
            ProcessingOverlay()
            return
        }

        if (state.sessionState == DicteeSessionState.SCORED && state.feedback != null) {
            ScoredContent(
                score = state.feedback,
                onRetry = { onIntent(DicteePracticeIntent.RetryWord) },
                onNext = { onIntent(DicteePracticeIntent.NextWord) },
            )
            return
        }

        InputSection(state = state, onIntent = onIntent)
    }
}

// endregion

// region MEDIUM layout — constrained width, larger speaker button

@Composable
private fun PracticeWordMedium(
    state: DicteePracticeState,
    onIntent: (DicteePracticeIntent) -> Unit,
) {
    ContentConstraint(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ProgressSection(state = state)

            Spacer(modifier = Modifier.height(14.dp))

            SpeakerButton(
                isPlaying = state.isPlaying,
                hasListenedOnce = state.hasListenedAtLeastOnce,
                onClick = { onIntent(DicteePracticeIntent.PlayWord) },
                buttonSize = AdaptiveDimensDefaults.current().speakerButtonSize,
            )

            SlowReplayAndHint(state = state, onIntent = onIntent)

            Spacer(modifier = Modifier.height(16.dp))

            if (state.sessionState == DicteeSessionState.CHECKING) {
                ProcessingOverlay()
                return@Column
            }

            if (state.sessionState == DicteeSessionState.SCORED && state.feedback != null) {
                ScoredContent(
                    score = state.feedback,
                    onRetry = { onIntent(DicteePracticeIntent.RetryWord) },
                    onNext = { onIntent(DicteePracticeIntent.NextWord) },
                )
                return@Column
            }

            InputSection(
                state = state,
                onIntent = onIntent,
                canvasHeight = AdaptiveDimensDefaults.current().canvasHeight,
            )
        }
    }
}

// endregion

// region EXPANDED layout — two-pane: audio/scoring left, input right

@Composable
private fun PracticeWordExpanded(
    state: DicteePracticeState,
    onIntent: (DicteePracticeIntent) -> Unit,
) {
    val dimens = AdaptiveDimensDefaults.current()

    TwoPaneLayout(
        leftWeight = 0.35f,
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        leftPane = {
            // Left pane: progress, speaker, hint, scored content
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ProgressSection(state = state)

                Spacer(modifier = Modifier.height(14.dp))

                SpeakerButton(
                    isPlaying = state.isPlaying,
                    hasListenedOnce = state.hasListenedAtLeastOnce,
                    onClick = { onIntent(DicteePracticeIntent.PlayWord) },
                    buttonSize = dimens.speakerButtonSize,
                )

                SlowReplayAndHint(state = state, onIntent = onIntent)

                Spacer(modifier = Modifier.height(16.dp))

                if (state.sessionState == DicteeSessionState.CHECKING) {
                    ProcessingOverlay()
                }

                if (state.sessionState == DicteeSessionState.SCORED && state.feedback != null) {
                    ScoredContent(
                        score = state.feedback,
                        onRetry = { onIntent(DicteePracticeIntent.RetryWord) },
                        onNext = { onIntent(DicteePracticeIntent.NextWord) },
                    )
                }
            }
        },
        rightPane = {
            // Right pane: input mode selector + input area (fills pane)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (state.canAnswer &&
                    state.sessionState != DicteeSessionState.SCORED
                ) {
                    InputModeSelector(
                        currentMode = state.inputMode,
                        onModeSelected = { onIntent(DicteePracticeIntent.SwitchInputMode(it)) },
                        enabled = state.isInputEnabled,
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    val inputAlpha = if (state.isInputEnabled) 1f else 0.5f
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .alpha(inputAlpha),
                    ) {
                        when (state.inputMode) {
                            InputMode.KEYBOARD -> KeyboardInput(
                                value = state.userInput,
                                enabled = state.isInputEnabled,
                                onValueChange = { onIntent(DicteePracticeIntent.UpdateInput(it)) },
                                onDone = {
                                    if (state.userInput.isNotBlank()) {
                                        onIntent(DicteePracticeIntent.CheckAnswer)
                                    }
                                },
                            )
                            InputMode.LETTER_TILES -> LetterTileInput(
                                answerSlots = state.answerSlots,
                                tiles = state.letterTiles,
                                enabled = state.isInputEnabled,
                                onTapTile = { onIntent(DicteePracticeIntent.TapTile(it)) },
                                onRemoveFromSlot = { onIntent(DicteePracticeIntent.RemoveFromSlot(it)) },
                            )
                            InputMode.HANDWRITING -> {
                                Column {
                                    HandwritingCanvas(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f),
                                        recognizedText = state.recognizedText ?: "",
                                        referenceWord = state.currentWord?.word ?: "",
                                        onInkReady = { ink ->
                                            onIntent(DicteePracticeIntent.RecognizeInk(ink))
                                        },
                                        onClear = { onIntent(DicteePracticeIntent.UpdateInput("")) },
                                        onUndo = { ink ->
                                            if (ink != null) {
                                                onIntent(DicteePracticeIntent.RecognizeInk(ink))
                                            } else {
                                                onIntent(DicteePracticeIntent.UpdateInput(""))
                                            }
                                        },
                                    )
                                    HandwritingStatus(state = state)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Check + Skip buttons
                    if (state.feedback == null) {
                        CheckSkipButtons(state = state, onIntent = onIntent)
                    }
                }
            }
        },
    )
}

// endregion

// region Shared composables

@Composable
private fun ProgressSection(state: DicteePracticeState) {
    StudyBuddyProgressBar(
        progress = state.progress,
        modifier = Modifier.fillMaxWidth(),
    )
    Text(
        text = stringResource(
            CoreUiR.string.dictee_word_of,
            state.currentIndex + 1,
            state.totalWords,
        ),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 4.dp),
    )
    Spacer(modifier = Modifier.height(10.dp))
    PracticeCompanion(
        index = state.currentIndex,
        total = state.totalWords,
        isCorrect = if (state.sessionState == DicteeSessionState.SCORED) state.feedback?.isCorrect else null,
        streak = state.streak,
        retried = state.retriedCurrentWord,
    )
}

@Composable
private fun SpeakerButton(
    isPlaying: Boolean,
    hasListenedOnce: Boolean,
    onClick: () -> Unit,
    buttonSize: androidx.compose.ui.unit.Dp = 72.dp,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        val scale = if (isPlaying && !isReducedMotionEnabled()) {
            val infiniteTransition = rememberInfiniteTransition(label = "speakerPulse")
            val pulseScale by infiniteTransition.animateFloat(
                initialValue = 1f,
                targetValue = 1.15f,
                animationSpec = infiniteRepeatable(
                    animation = tween(600, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "speakerScale",
            )
            pulseScale
        } else {
            1f
        }

        val fabColor = if (isPlaying) DicteeAction else MaterialTheme.colorScheme.primaryContainer

        FloatingActionButton(
            onClick = onClick,
            containerColor = fabColor,
            contentColor = if (isPlaying) Color.White else MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier
                .size(buttonSize)
                .scale(scale),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = stringResource(CoreUiR.string.dictee_tap_to_listen),
                modifier = Modifier.size(34.dp),
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = if (isPlaying) {
                stringResource(CoreUiR.string.dictee_listening)
            } else if (hasListenedOnce) {
                stringResource(CoreUiR.string.dictee_tap_to_replay)
            } else {
                stringResource(CoreUiR.string.dictee_tap_to_listen)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SlowReplayAndHint(
    state: DicteePracticeState,
    onIntent: (DicteePracticeIntent) -> Unit,
) {
    if (state.hasListenedAtLeastOnce) {
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
            onClick = { onIntent(DicteePracticeIntent.PlayWordSlow) },
            enabled = !state.isPlaying,
        ) {
            Text(stringResource(CoreUiR.string.dictee_slow_replay))
        }
    }

    if (state.feedback != null) return

    if (state.revisitingSkipped) {
        Text(
            text = stringResource(CoreUiR.string.dictee_review_deferred),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
    state.spellingClue?.let { clue ->
        Text(
            text = clue,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 12.dp),
        )
    }
    if (state.speechUnavailable) {
        Text(
            text = stringResource(CoreUiR.string.dictee_voice_unavailable),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp),
        )
    }

    Spacer(modifier = Modifier.height(12.dp))

    val copyMode = state.speechUnavailable && state.spellingClue == null
    AnimatedVisibility(visible = state.hintVisible) {
        val word = state.currentWord?.word.orEmpty()
        val spelling = word.normalizedSpelling()
        if (spelling.isNotBlank()) {
            val masked = spelling.take(1) + "_".repeat(spelling.length - 1)
            Text(
                text = if (copyMode) word else stringResource(CoreUiR.string.dictee_hint_format, masked, spelling.length),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (!state.hintVisible && state.canAnswer) {
        OutlinedButton(onClick = { onIntent(DicteePracticeIntent.ShowHint) }) {
            Text(stringResource(if (copyMode) CoreUiR.string.dictee_show_word else CoreUiR.string.dictee_show_hint))
        }
    }
}

@Composable
private fun InputSection(
    state: DicteePracticeState,
    onIntent: (DicteePracticeIntent) -> Unit,
    canvasHeight: androidx.compose.ui.unit.Dp = AdaptiveDimensDefaults.current().canvasHeight,
) {
    if (state.canAnswer) {
        val accessibility = LocalAccessibilityConfig.current
        InputModeSelector(
            currentMode = state.inputMode,
            onModeSelected = { onIntent(DicteePracticeIntent.SwitchInputMode(it)) },
            enabled = state.isInputEnabled,
        )

        if (accessibility.dysgraphiaMode && state.inputMode == InputMode.LETTER_TILES) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Extension,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(CoreUiR.string.dictee_dysgraphia_tiles_tip),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        val inputAlpha = if (state.isInputEnabled) 1f else 0.5f
        Box(modifier = Modifier.alpha(inputAlpha)) {
            when (state.inputMode) {
                InputMode.KEYBOARD -> KeyboardInput(
                    value = state.userInput,
                    enabled = state.isInputEnabled,
                    onValueChange = { onIntent(DicteePracticeIntent.UpdateInput(it)) },
                    onDone = {
                        if (state.userInput.isNotBlank()) {
                            onIntent(DicteePracticeIntent.CheckAnswer)
                        }
                    },
                )
                InputMode.LETTER_TILES -> LetterTileInput(
                    answerSlots = state.answerSlots,
                    tiles = state.letterTiles,
                    enabled = state.isInputEnabled,
                    onTapTile = { onIntent(DicteePracticeIntent.TapTile(it)) },
                    onRemoveFromSlot = { onIntent(DicteePracticeIntent.RemoveFromSlot(it)) },
                )
                InputMode.HANDWRITING -> {
                    HandwritingCanvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(canvasHeight),
                        recognizedText = state.recognizedText ?: "",
                        referenceWord = state.currentWord?.word ?: "",
                        onInkReady = { ink ->
                            onIntent(DicteePracticeIntent.RecognizeInk(ink))
                        },
                        onClear = { onIntent(DicteePracticeIntent.UpdateInput("")) },
                        onUndo = { ink ->
                            if (ink != null) {
                                onIntent(DicteePracticeIntent.RecognizeInk(ink))
                            } else {
                                onIntent(DicteePracticeIntent.UpdateInput(""))
                            }
                        },
                    )
                    HandwritingStatus(state = state)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (state.feedback == null) {
            CheckSkipButtons(state = state, onIntent = onIntent)
        }
    }
}

@Composable
private fun HandwritingStatus(state: DicteePracticeState) {
    val infoBannerColor = Color(0xFFF57C00)
    val infoBannerBg = Color(0xFFFFF3E0)

    if (state.recognitionPending) {
        Text(
            text = stringResource(CoreUiR.string.dictee_recognizing),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
    // Show soft info banner when model is not ready (not a blocking error)
    if (
        !state.isInkModelReady &&
        state.inputMode == InputMode.HANDWRITING &&
        !state.recognitionPending
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
                .background(
                    color = infoBannerBg,
                    shape = RoundedCornerShape(8.dp),
                )
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Filled.Info,
                contentDescription = null,
                tint = infoBannerColor,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(CoreUiR.string.dictee_handwriting_practice_mode),
                style = MaterialTheme.typography.bodySmall,
                color = infoBannerColor,
            )
        }
    }
    // Show recognition-specific error (e.g. "couldn't read that") as a softer message
    state.recognitionErrorResId?.let { errorResId ->
        Text(
            text = stringResource(errorResId),
            style = MaterialTheme.typography.bodySmall,
            color = infoBannerColor,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@Composable
private fun CheckSkipButtons(
    state: DicteePracticeState,
    onIntent: (DicteePracticeIntent) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Button(
            onClick = { onIntent(DicteePracticeIntent.CheckAnswer) },
            modifier = Modifier.weight(1f),
            enabled = state.userInput.isNotBlank() && state.isInputEnabled,
        ) {
            Text(stringResource(CoreUiR.string.dictee_check))
        }
        OutlinedButton(
            onClick = {
                onIntent(
                    if (state.mayFinishAsPractice) DicteePracticeIntent.FinishAsPractice
                    else DicteePracticeIntent.SkipWord,
                )
            },
            enabled = state.isInputEnabled,
            modifier = Modifier.weight(if (state.mayFinishAsPractice) 1f else 0.75f),
        ) {
            val label = when {
                state.mayFinishAsPractice -> CoreUiR.string.dictee_end_practice
                state.homeworkList -> CoreUiR.string.dictee_defer
                else -> CoreUiR.string.dictee_skip
            }
            Text(stringResource(label), textAlign = TextAlign.Center)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InputModeSelector(
    currentMode: InputMode,
    onModeSelected: (InputMode) -> Unit,
    enabled: Boolean = true,
) {
    val modes = listOf(
        InputMode.KEYBOARD to stringResource(CoreUiR.string.dictee_keyboard),
        InputMode.LETTER_TILES to stringResource(CoreUiR.string.dictee_letter_tiles),
        InputMode.HANDWRITING to stringResource(CoreUiR.string.dictee_handwriting),
    )

    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        modes.forEachIndexed { index, (mode, label) ->
            SegmentedButton(
                shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size),
                onClick = { onModeSelected(mode) },
                selected = currentMode == mode,
                enabled = enabled,
            ) {
                Text(label)
            }
        }
    }
}

@Composable
private fun KeyboardInput(
    value: String,
    enabled: Boolean,
    onValueChange: (String) -> Unit,
    onDone: () -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(CoreUiR.string.dictee_type_word)) },
        singleLine = true,
        enabled = enabled,
        textStyle = MaterialTheme.typography.titleLarge.copy(fontSize = 24.sp),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Text,
            autoCorrectEnabled = false,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        shape = RoundedCornerShape(16.dp),
    )
}

@Composable
private fun ProcessingOverlay() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator(modifier = Modifier.size(32.dp))
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(CoreUiR.string.dictee_processing),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ScoredContent(
    score: DicteeWordScore,
    onRetry: () -> Unit,
    onNext: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AnimatedStarRating(starCount = score.starRating)

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = stringResource(score.encouragementResId),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(16.dp))

        LetterFeedbackDisplay(scoredLetters = score.scoredLetters)

        Spacer(modifier = Modifier.height(12.dp))

        if (!score.isCorrect) {
            val accessibility = LocalAccessibilityConfig.current
            Text(
                text = stringResource(CoreUiR.string.dictee_correct_spelling),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (accessibility.syllableHighlightEnabled) {
                Text(
                    text = SyllableHighlighter.formatLineForBackground(
                        score.referenceWord,
                        MaterialTheme.colorScheme.surface,
                    ),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        letterSpacing = 2.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            } else {
                Text(
                    text = score.referenceWord,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        letterSpacing = 2.sp,
                    ),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = onRetry,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(CoreUiR.string.dictee_try_again))
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
            onClick = onNext,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(CoreUiR.string.dictee_next_word))
        }
    }
}

@Composable
private fun AnimatedStarRating(starCount: Int) {
    var animatedStars by remember { mutableStateOf(0) }

    LaunchedEffect(starCount) {
        animatedStars = starCount
    }

    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (i in 1..5) {
            val targetAlpha = if (i <= animatedStars) 1f else 0.3f
            val alpha by animateFloatAsState(
                targetValue = targetAlpha,
                animationSpec = tween(durationMillis = 300, delayMillis = i * 100),
                label = "star_$i",
            )

            Icon(
                imageVector = if (i <= animatedStars) Icons.Filled.Star else Icons.Outlined.Star,
                contentDescription = null,
                tint = StarGold,
                modifier = Modifier
                    .size(40.dp)
                    .alpha(alpha),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LetterFeedbackDisplay(
    scoredLetters: List<ScoredLetter>,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        scoredLetters.forEachIndexed { index, scored ->
            val delayMs = index * 100
            val alpha by animateFloatAsState(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 300, delayMillis = delayMs),
                label = "letter_$index",
            )

            Box(modifier = Modifier.alpha(alpha)) {
                ScoredLetterCard(scored)
            }
        }
    }
}

@Composable
private fun ScoredLetterCard(scored: ScoredLetter) {
    val dimens = AdaptiveDimensDefaults.current()

    val backgroundColor = when (scored.status) {
        LetterStatus.CORRECT -> CorrectBg
        LetterStatus.ACCENT_WRONG -> AccentWrongBg
        LetterStatus.WRONG -> WrongBg
        LetterStatus.MISSING -> Color.Transparent
        LetterStatus.EXTRA -> Color.Transparent
    }

    val textColor = when (scored.status) {
        LetterStatus.CORRECT -> CorrectText
        LetterStatus.ACCENT_WRONG -> AccentWrongText
        LetterStatus.WRONG -> MaterialTheme.colorScheme.error
        LetterStatus.MISSING -> MissingUnderline
        LetterStatus.EXTRA -> ExtraText
    }

    val textDecoration = when (scored.status) {
        LetterStatus.MISSING -> TextDecoration.Underline
        else -> TextDecoration.None
    }

    // Keep showing the conventional spelling when a missing accent is accepted.
    val displayChar = when (scored.status) {
        LetterStatus.CORRECT, LetterStatus.MISSING -> scored.referenceCharacter?.toString() ?: "_"
        LetterStatus.EXTRA -> scored.character?.toString() ?: ""
        else -> scored.character?.toString() ?: "_"
    }

    Box(
        modifier = Modifier
            .size(dimens.letterCardSize)
            .clip(RoundedCornerShape(8.dp))
            .background(backgroundColor)
            .then(
                if (scored.status == LetterStatus.MISSING) {
                    Modifier.background(
                        MissingUnderline.copy(alpha = 0.1f),
                        RoundedCornerShape(8.dp),
                    )
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = displayChar,
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
            ),
            color = textColor,
            textDecoration = textDecoration,
        )
    }
}

// endregion

// region Session Summary

@Composable
private fun SessionSummaryContent(
    state: DicteePracticeState,
    onNavigateBack: () -> Unit,
) {
    val layoutType = LocalLayoutType.current
    val useGrid = layoutType != LayoutType.COMPACT
    val attemptedEveryWord = state.attemptedEveryWord

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(CoreUiR.string.dictee_session_complete),
            style = MaterialTheme.typography.headlineMedium,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = when {
                !attemptedEveryWord -> stringResource(CoreUiR.string.buddy_skipped_words)
                !state.homeworkList -> stringResource(CoreUiR.string.practice_short)
                state.homeworkCredit == false -> stringResource(CoreUiR.string.practice_wrong_target)
                state.homeworkCredit == true -> stringResource(CoreUiR.string.practice_recorded)
                else -> stringResource(CoreUiR.string.dictee_session_finished, state.listTitle)
            },
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(16.dp))

        AvatarCompanionBanner(
            mood = if (attemptedEveryWord) CompanionMood.VICTORY else CompanionMood.ENCOURAGING,
            message = stringResource(
                if (attemptedEveryWord) CoreUiR.string.companion_victory else CoreUiR.string.buddy_try_again,
            ),
        )
        Spacer(modifier = Modifier.height(12.dp))

        if (state.averageStars > 0) {
            AnimatedStarRating(starCount = state.averageStars)
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = stringResource(CoreUiR.string.dictee_score_points, state.sessionScore),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary,
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Word-by-word results — grid on tablet, FlowRow on phone
        if (useGrid) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 120.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height((state.sessionResults.size * 24).coerceAtLeast(120).dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(state.sessionResults) { result ->
                    WordResultChip(result)
                }
            }
        } else {
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                state.sessionResults.forEach { result ->
                    WordResultChip(result)
                }
            }
        }

        // Words to practice
        val missedWords = state.sessionResults.filterIndexed { index, score -> !score.isCorrect || index in state.mistakes }
        if (missedWords.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(CoreUiR.string.dictee_words_to_practice),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = missedWords.joinToString(", ") { it.referenceWord },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(CoreUiR.string.dictee_handwriting_tip),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = onNavigateBack,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(CoreUiR.string.dictee_done))
        }
    }
}

@Composable
private fun WordResultChip(result: DicteeWordScore) {
    val bgColor = if (result.isCorrect) CorrectBg else AccentWrongBg
    val tintColor = if (result.isCorrect) CorrectText else AccentWrongText
    val statusIcon = if (result.isCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline
    val modeIcon = when (result.inputMode) {
        InputMode.KEYBOARD -> Icons.Rounded.Keyboard
        InputMode.HANDWRITING -> Icons.Rounded.Draw
        InputMode.LETTER_TILES -> Icons.Rounded.Extension
    }

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = statusIcon,
            contentDescription = null,
            tint = tintColor,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = result.referenceWord,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = tintColor,
        )
        Icon(
            imageVector = modeIcon,
            contentDescription = null,
            tint = tintColor.copy(alpha = 0.75f),
            modifier = Modifier.size(14.dp),
        )
    }
}

// endregion

@Preview
@Composable
private fun DicteePracticeScreenPreview() {
    DicteePracticeContent(
        state = DicteePracticeState(
            listTitle = "Les Animaux",
            words = listOf(
                DicteeWord(id = "1", listId = "l", word = "maison"),
                DicteeWord(id = "2", listId = "l", word = "chat"),
            ),
            currentIndex = 0,
            userInput = "mais",
            sessionScore = 25,
            streak = 2,
            hasListenedAtLeastOnce = true,
            sessionState = DicteeSessionState.TYPING,
        ),
        onIntent = {},
        onNavigateBack = {},
    )
}
