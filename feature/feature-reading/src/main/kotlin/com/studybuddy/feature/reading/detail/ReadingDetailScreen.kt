package com.studybuddy.feature.reading.detail

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.studybuddy.core.ui.R as CoreUiR
import com.studybuddy.core.ui.components.RsvpEngine
import com.studybuddy.core.ui.components.RsvpReaderCard
import com.studybuddy.core.ui.components.RsvpSpeedPreset
import com.studybuddy.core.ui.theme.CorrectGreen
import com.studybuddy.core.ui.theme.LocalAccessibilityConfig
import com.studybuddy.core.ui.theme.PointsGold
import com.studybuddy.core.ui.theme.ReadingOverlayTint
import com.studybuddy.core.ui.theme.SyllableHighlighter
import com.studybuddy.feature.reading.R

private val RecordingRed = Color(0xFFE53935)
private val StarGold = Color(0xFFFFB300)

@Composable
fun ReadingDetailScreen(
    onNavigateBack: () -> Unit,
    onNavigateToQuestions: (String, Long) -> Unit,
    onNavigateToSettings: () -> Unit = {},
    viewModel: ReadingDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.onIntent(ReadingDetailIntent.AudioPermissionResult(granted))
    }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is ReadingDetailEffect.NavigateToQuestions ->
                    onNavigateToQuestions(effect.passageId, effect.readingTimeMs)
                is ReadingDetailEffect.NavigateBack -> onNavigateBack()
                is ReadingDetailEffect.RequestAudioPermission ->
                    permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                is ReadingDetailEffect.NavigateToSettings ->
                    onNavigateToSettings()
                is ReadingDetailEffect.ShowSnackbar ->
                    snackbarHostState.showSnackbar(context.getString(effect.messageResId))
            }
        }
    }

    ReadingDetailContent(
        state = state,
        snackbarHostState = snackbarHostState,
        onIntent = viewModel::onIntent,
        onNavigateBack = onNavigateBack,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReadingDetailContent(
    state: ReadingDetailState,
    snackbarHostState: SnackbarHostState,
    onIntent: (ReadingDetailIntent) -> Unit,
    onNavigateBack: () -> Unit,
) {
    val passage = state.passage
    val a11y = LocalAccessibilityConfig.current

    // Quick on-screen comfort toggles seeded from global dyslexia/dysgraphia settings
    var rsvpEnabled by rememberSaveable(passage?.id) { mutableStateOf(false) }
    var rulerEnabled by remember(a11y.readingRulerEnabled) { mutableStateOf(a11y.readingRulerEnabled) }
    var syllableEnabled by remember(a11y.syllableHighlightEnabled) { mutableStateOf(a11y.syllableHighlightEnabled) }
    var slowAudio by remember(a11y.slowReadAloud) { mutableStateOf(a11y.slowReadAloud) }
    var localTint by remember(a11y.readingOverlayTint) { mutableStateOf(a11y.readingOverlayTint) }
    var focusedSentenceIndex by remember { mutableIntStateOf(0) }

    val isFluencyRecording = state.fluencyState == FluencyRecordingState.RECORDING
    LaunchedEffect(isFluencyRecording) {
        if (isFluencyRecording && rsvpEnabled) {
            rsvpEnabled = false
        }
    }

    val speechRate = if (slowAudio) 0.72f else 1.0f
    val paperBackground = localTint.resolvedPaperColor(MaterialTheme.colorScheme.background)
    val surfacePaperColor = localTint.resolvedPaperColor(MaterialTheme.colorScheme.surface)
    val rulerHighlightColor = localTint.resolvedRulerColor(surfacePaperColor)

    Scaffold(
        containerColor = paperBackground,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(passage?.title ?: "") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(CoreUiR.string.navigate_back),
                        )
                    }
                },
                actions = {
                    if (!isFluencyRecording) {
                        SmallFloatingActionButton(
                            onClick = {
                                if (state.isReadingAloud) {
                                    onIntent(ReadingDetailIntent.StopReadAloud)
                                } else {
                                    rsvpEnabled = false
                                    onIntent(ReadingDetailIntent.StartReadAloud(speechRate))
                                }
                            },
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Icon(
                                imageVector = if (state.isReadingAloud) {
                                    Icons.Filled.Stop
                                } else {
                                    Icons.AutoMirrored.Filled.VolumeUp
                                },
                                contentDescription = stringResource(
                                    if (state.isReadingAloud) {
                                        R.string.reading_stop_reading
                                    } else {
                                        R.string.reading_read_aloud
                                    },
                                ),
                            )
                        }
                    }
                },
            )
        },
    ) { padding ->
        if (state.isLoading || passage == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        val sentences = remember(passage.passage) {
            ReadingDetailViewModel.splitSentences(passage.passage)
        }
        val rsvpTokens = remember(passage.passage) {
            RsvpEngine.tokenize(passage.passage)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
                    .align(Alignment.TopCenter)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            ) {
                ReadingComfortToolbar(
                    rsvpEnabled = rsvpEnabled,
                    rulerEnabled = rulerEnabled,
                    syllableEnabled = syllableEnabled,
                    slowAudio = slowAudio,
                    localTint = localTint,
                    rsvpAvailable = !isFluencyRecording && rsvpTokens.isNotEmpty(),
                    onToggleRsvp = {
                        val next = !rsvpEnabled
                        rsvpEnabled = next
                        if (next && state.isReadingAloud) {
                            onIntent(ReadingDetailIntent.StopReadAloud)
                        }
                    },
                    onToggleRuler = {
                        val next = !rulerEnabled
                        rulerEnabled = next
                        if (next) rsvpEnabled = false
                    },
                    onToggleSyllable = { syllableEnabled = !syllableEnabled },
                    onToggleSlowAudio = { slowAudio = !slowAudio },
                    onCycleTint = {
                        val entries = ReadingOverlayTint.entries
                        val nextIdx = (entries.indexOf(localTint) + 1) % entries.size
                        localTint = entries[nextIdx]
                    },
                )

                if (!rsvpEnabled && rulerEnabled && sentences.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    RulerStepBar(
                        focusedSentenceIndex = focusedSentenceIndex,
                        totalSentences = sentences.size,
                        onPrevious = {
                            focusedSentenceIndex = (focusedSentenceIndex - 1).coerceAtLeast(0)
                        },
                        onNext = {
                            focusedSentenceIndex = (focusedSentenceIndex + 1)
                                .coerceAtMost(sentences.lastIndex)
                        },
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                val attribution = passage.sourceAttribution
                if (attribution != null) {
                    Text(
                        text = attribution,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }

                if (!rsvpEnabled) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(bottom = 8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = stringResource(R.string.reading_tap_any_word_hint),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (rsvpEnabled && rsvpTokens.isNotEmpty()) {
                    RsvpReaderCard(
                        tokens = rsvpTokens,
                        initialWpm = if (slowAudio) RsvpSpeedPreset.SLOW.wpm else RsvpEngine.DEFAULT_WPM,
                        syllableHighlight = syllableEnabled,
                        dyslexiaMode = a11y.dyslexiaMode,
                        paperColor = surfacePaperColor,
                        onSpeakWord = { word ->
                            onIntent(ReadingDetailIntent.SpeakWord(word, speechRate))
                        },
                        onDefineWord = { word ->
                            onIntent(ReadingDetailIntent.TapWord(word))
                            onIntent(ReadingDetailIntent.SpeakWord(word, speechRate))
                        },
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = surfacePaperColor,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        PassageText(
                            sentences = sentences,
                            currentHighlightSentence = state.currentHighlightSentence,
                            rulerEnabled = rulerEnabled,
                            focusedSentenceIndex = focusedSentenceIndex,
                            rulerHighlightColor = rulerHighlightColor,
                            syllableEnabled = syllableEnabled,
                            dyslexiaMode = a11y.dyslexiaMode,
                            fluencyReport = state.fluencyReport,
                            onSelectSentence = { focusedSentenceIndex = it },
                            onWordTap = { word ->
                                onIntent(ReadingDetailIntent.TapWord(word))
                                onIntent(ReadingDetailIntent.SpeakWord(word, speechRate))
                            },
                            modifier = Modifier.padding(18.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                FluencyCoachCard(
                    state = state,
                    onStartRecording = {
                        rsvpEnabled = false
                        onIntent(ReadingDetailIntent.StartFluencyRecording)
                    },
                    onStopRecording = { onIntent(ReadingDetailIntent.StopFluencyRecording) },
                    onReset = { onIntent(ReadingDetailIntent.ResetFluency) },
                    onTapPracticeWord = { word ->
                        onIntent(ReadingDetailIntent.TapWord(word))
                        onIntent(ReadingDetailIntent.SpeakWord(word, speechRate))
                    },
                )

                Spacer(modifier = Modifier.height(18.dp))

                val hasQuiz = passage.questions.isNotEmpty()
                Button(
                    onClick = {
                        if (hasQuiz) {
                            onIntent(ReadingDetailIntent.ReadyForQuestions)
                        } else {
                            onIntent(ReadingDetailIntent.FinishCustomReading)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Text(
                        text = stringResource(
                            when {
                                hasQuiz -> R.string.reading_im_ready
                                state.customReadingCompleted -> R.string.reading_back_to_list
                                else -> R.string.reading_finish_custom
                            },
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Spacer(modifier = Modifier.height(80.dp))
            }

            if (state.wordPopup != null) {
                WordPopup(
                    data = state.wordPopup,
                    onDismiss = { onIntent(ReadingDetailIntent.DismissWordPopup) },
                    onSpeakNormal = { onIntent(ReadingDetailIntent.SpeakWord(state.wordPopup.word, 1.0f)) },
                    onSpeakSlow = { onIntent(ReadingDetailIntent.SpeakWord(state.wordPopup.word, 0.58f)) },
                )
            }
        }
    }
}

@Composable
private fun ReadingComfortToolbar(
    rsvpEnabled: Boolean,
    rulerEnabled: Boolean,
    syllableEnabled: Boolean,
    slowAudio: Boolean,
    localTint: ReadingOverlayTint,
    rsvpAvailable: Boolean,
    onToggleRsvp: () -> Unit,
    onToggleRuler: () -> Unit,
    onToggleSyllable: () -> Unit,
    onToggleSlowAudio: () -> Unit,
    onCycleTint: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterChip(
            selected = rsvpEnabled,
            onClick = onToggleRsvp,
            enabled = rsvpAvailable,
            label = { Text(stringResource(CoreUiR.string.reading_aid_rsvp)) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            },
        )
        FilterChip(
            selected = rulerEnabled && !rsvpEnabled,
            onClick = onToggleRuler,
            label = { Text(stringResource(CoreUiR.string.reading_aid_ruler)) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.CenterFocusStrong,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            },
        )
        FilterChip(
            selected = syllableEnabled,
            onClick = onToggleSyllable,
            label = { Text(stringResource(CoreUiR.string.reading_aid_syllables)) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.AutoFixHigh,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            },
        )
        FilterChip(
            selected = slowAudio,
            onClick = onToggleSlowAudio,
            label = { Text(stringResource(CoreUiR.string.reading_aid_slow_audio)) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.SlowMotionVideo,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            },
        )
        FilterChip(
            selected = localTint != ReadingOverlayTint.NONE,
            onClick = onCycleTint,
            label = { Text(localTint.displayName) },
        )
    }
}

@Composable
private fun RulerStepBar(
    focusedSentenceIndex: Int,
    totalSentences: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(
                onClick = onPrevious,
                enabled = focusedSentenceIndex > 0,
            ) {
                Icon(Icons.Rounded.ChevronLeft, contentDescription = null)
            }
            Text(
                text = stringResource(
                    CoreUiR.string.reading_ruler_step,
                    focusedSentenceIndex + 1,
                    totalSentences,
                ),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
            IconButton(
                onClick = onNext,
                enabled = focusedSentenceIndex < totalSentences - 1,
            ) {
                Icon(Icons.Rounded.ChevronRight, contentDescription = null)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FluencyCoachCard(
    state: ReadingDetailState,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onReset: () -> Unit,
    onTapPracticeWord: (String) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            when (state.fluencyState) {
                FluencyRecordingState.IDLE -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.reading_fluency_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            if (!state.isWhisperModelReady) {
                                Text(
                                    text = stringResource(R.string.reading_fluency_setup_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        FilledTonalButton(
                            onClick = onStartRecording,
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Mic,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = stringResource(R.string.reading_fluency_start))
                        }
                    }
                }

                FluencyRecordingState.RECORDING -> {
                    val infiniteTransition = rememberInfiniteTransition(label = "fluencyMicPulse")
                    val pulse by infiniteTransition.animateFloat(
                        initialValue = 1f,
                        targetValue = 1f + state.currentAmplitude.coerceIn(0.08f, 0.35f),
                        animationSpec = infiniteRepeatable(
                            animation = tween(300),
                            repeatMode = RepeatMode.Reverse,
                        ),
                        label = "fluencyPulseScale",
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .scale(pulse)
                                    .clip(CircleShape)
                                    .background(RecordingRed),
                            )
                            Text(
                                text = stringResource(R.string.reading_fluency_listening),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Button(
                            onClick = onStopRecording,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RecordingRed,
                                contentColor = Color.White,
                            ),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Stop,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = stringResource(R.string.reading_fluency_stop))
                        }
                    }
                }

                FluencyRecordingState.PROCESSING -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.reading_fluency_checking),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }

                FluencyRecordingState.SCORED -> {
                    val report = state.fluencyReport ?: return@Column
                    FluencyReportContent(
                        report = report,
                        onReset = onReset,
                        onTapPracticeWord = onTapPracticeWord,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FluencyReportContent(
    report: FluencyReport,
    onReset: () -> Unit,
    onTapPracticeWord: (String) -> Unit,
) {
    val praiseRes = when {
        report.starRating >= 5 -> R.string.reading_fluency_great
        report.starRating >= 3 -> R.string.reading_fluency_good
        else -> R.string.reading_fluency_keep_going
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                for (i in 1..5) {
                    Icon(
                        imageVector = if (i <= report.starRating) Icons.Filled.Star else Icons.Outlined.Star,
                        contentDescription = null,
                        tint = StarGold,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(praiseRes),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        OutlinedButton(
            onClick = onReset,
            shape = RoundedCornerShape(12.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(text = stringResource(R.string.reading_fluency_try_again))
        }
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FluencyMetricPill(text = stringResource(R.string.reading_fluency_accuracy, report.accuracyPct))
        if (report.wordsPerMinute > 0) {
            FluencyMetricPill(text = stringResource(R.string.reading_fluency_wpm, report.wordsPerMinute))
        }
        if (report.accuracyPct > 0) {
            FluencyMetricPill(text = stringResource(R.string.reading_fluency_bonus, report.bonusStars))
        }
    }

    if (report.practiceWords.isNotEmpty()) {
        Text(
            text = stringResource(R.string.reading_fluency_words_to_practice),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            report.practiceWords.forEach { word ->
                AssistChip(
                    onClick = { onTapPracticeWord(word) },
                    label = { Text(word) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun FluencyMetricPill(text: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PassageText(
    sentences: List<String>,
    currentHighlightSentence: Int,
    rulerEnabled: Boolean,
    focusedSentenceIndex: Int,
    rulerHighlightColor: Color,
    syllableEnabled: Boolean,
    dyslexiaMode: Boolean,
    fluencyReport: FluencyReport?,
    onSelectSentence: (Int) -> Unit,
    onWordTap: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeLine = if (currentHighlightSentence >= 0) {
        currentHighlightSentence
    } else if (rulerEnabled) {
        focusedSentenceIndex
    } else {
        -1
    }

    val textStyle = MaterialTheme.typography.bodyLarge.copy(
        fontSize = if (dyslexiaMode) 21.sp else 18.sp,
        lineHeight = if (dyslexiaMode) 36.sp else 30.sp,
        letterSpacing = if (dyslexiaMode) 1.15.sp else 0.25.sp,
    )

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(if (dyslexiaMode) 12.dp else 8.dp),
    ) {
        sentences.forEachIndexed { sentenceIndex, sentence ->
            val isHighlighted = sentenceIndex == activeLine
            val isDimmed = rulerEnabled && activeLine >= 0 && !isHighlighted
            val bgColor by animateColorAsState(
                targetValue = when {
                    sentenceIndex == currentHighlightSentence -> MaterialTheme.colorScheme.primaryContainer
                    isHighlighted && rulerEnabled -> rulerHighlightColor
                    else -> Color.Transparent
                },
                label = "sentenceHighlight",
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(bgColor)
                    .clickable { onSelectSentence(sentenceIndex) }
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .alpha(if (isDimmed) 0.42f else 1f),
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(if (dyslexiaMode) 6.dp else 2.dp),
                    verticalArrangement = Arrangement.spacedBy(if (dyslexiaMode) 8.dp else 4.dp),
                ) {
                    val words = sentence.split(Regex("\\s+")).filter { it.isNotBlank() }
                    words.forEachIndexed { wordIndex, word ->
                        val status = fluencyReport?.statusAt(sentenceIndex, wordIndex)
                            ?: FluencyWordStatus.UNREAD
                        val wordBg = when (status) {
                            FluencyWordStatus.CORRECT -> CorrectGreen.copy(alpha = 0.24f)
                            FluencyWordStatus.CLOSE -> PointsGold.copy(alpha = 0.28f)
                            FluencyWordStatus.UNREAD, FluencyWordStatus.MISSED -> Color.Transparent
                        }
                        val wordAlpha = if (status == FluencyWordStatus.MISSED) 0.55f else 1f

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(wordBg)
                                .clickable {
                                    onSelectSentence(sentenceIndex)
                                    onWordTap(word)
                                }
                                .padding(horizontal = 3.dp, vertical = 2.dp)
                                .alpha(wordAlpha),
                        ) {
                            if (syllableEnabled) {
                                Text(
                                    text = SyllableHighlighter.formatLineForBackground(
                                        "$word ",
                                        MaterialTheme.colorScheme.surface,
                                    ),
                                    style = textStyle,
                                )
                            } else {
                                Text(
                                    text = "$word ",
                                    style = textStyle,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WordPopup(
    data: WordPopupData,
    onDismiss: () -> Unit,
    onSpeakNormal: () -> Unit,
    onSpeakSlow: () -> Unit,
) {
    val syllables = remember(data.word) { SyllableHighlighter.splitWord(data.word) }
    val syllableLabel = if (syllables.size == 1) {
        stringResource(R.string.reading_syllable_count_one)
    } else {
        stringResource(R.string.reading_syllable_count_many, syllables.size)
    }

    Popup(
        alignment = Alignment.Center,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
        Card(
            modifier = Modifier
                .widthIn(max = 340.dp)
                .padding(16.dp),
            shape = RoundedCornerShape(22.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface,
            ),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = data.word,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = syllableLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }

                // Kid-friendly color-coded syllable pills separated by bullets
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    syllables.forEachIndexed { idx, chunk ->
                        val isEven = idx % 2 == 0
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isEven) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.tertiaryContainer
                            },
                            modifier = Modifier.clickable(onClick = onSpeakSlow),
                        ) {
                            Text(
                                text = chunk,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isEven) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                },
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                        if (idx < syllables.lastIndex) {
                            Text(
                                text = "\u2022",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.align(Alignment.CenterVertically),
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalButton(
                        onClick = onSpeakNormal,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.reading_listen_normal))
                    }
                    OutlinedButton(
                        onClick = onSpeakSlow,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SlowMotionVideo,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.reading_listen_slow))
                    }
                }

                if (data.entry != null) {
                    Text(
                        text = data.entry.definition,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    if (data.entry.translations.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            data.entry.translations.forEach { (lang, translation) ->
                                Row {
                                    Text(
                                        text = "$lang: ",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        text = translation,
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = stringResource(R.string.reading_word_helper_tip),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}
