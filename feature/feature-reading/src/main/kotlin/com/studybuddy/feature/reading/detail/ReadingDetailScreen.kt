package com.studybuddy.feature.reading.detail

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.studybuddy.core.ui.theme.LocalAccessibilityConfig
import com.studybuddy.core.ui.theme.ReadingOverlayTint
import com.studybuddy.core.ui.theme.SyllableHighlighter
import com.studybuddy.feature.reading.R

@Composable
fun ReadingDetailScreen(
    onNavigateBack: () -> Unit,
    onNavigateToQuestions: (String, Long) -> Unit,
    viewModel: ReadingDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is ReadingDetailEffect.NavigateToQuestions ->
                    onNavigateToQuestions(effect.passageId, effect.readingTimeMs)
            }
        }
    }

    ReadingDetailContent(
        state = state,
        onIntent = viewModel::onIntent,
        onNavigateBack = onNavigateBack,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ReadingDetailContent(
    state: ReadingDetailState,
    onIntent: (ReadingDetailIntent) -> Unit,
    onNavigateBack: () -> Unit,
) {
    val passage = state.passage
    val a11y = LocalAccessibilityConfig.current

    // Quick on-screen comfort toggles seeded from global dyslexia/dysgraphia settings
    var rulerEnabled by remember(a11y.readingRulerEnabled) { mutableStateOf(a11y.readingRulerEnabled) }
    var syllableEnabled by remember(a11y.syllableHighlightEnabled) { mutableStateOf(a11y.syllableHighlightEnabled) }
    var slowAudio by remember(a11y.slowReadAloud) { mutableStateOf(a11y.slowReadAloud) }
    var localTint by remember(a11y.readingOverlayTint) { mutableStateOf(a11y.readingOverlayTint) }
    var focusedSentenceIndex by remember { mutableIntStateOf(0) }

    val speechRate = if (slowAudio) 0.72f else 1.0f
    val paperBackground = localTint.paperColor ?: MaterialTheme.colorScheme.background

    Scaffold(
        containerColor = paperBackground,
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
                    SmallFloatingActionButton(
                        onClick = {
                            if (state.isReadingAloud) {
                                onIntent(ReadingDetailIntent.StopReadAloud)
                            } else {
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
                // Quick Dyslexia Comfort Toolbar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = rulerEnabled,
                        onClick = { rulerEnabled = !rulerEnabled },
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
                        onClick = { syllableEnabled = !syllableEnabled },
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
                        onClick = { slowAudio = !slowAudio },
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
                        onClick = {
                            val entries = ReadingOverlayTint.entries
                            val nextIdx = (entries.indexOf(localTint) + 1) % entries.size
                            localTint = entries[nextIdx]
                        },
                        label = { Text(localTint.displayName) },
                    )
                }

                if (rulerEnabled && sentences.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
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
                                onClick = {
                                    focusedSentenceIndex = (focusedSentenceIndex - 1).coerceAtLeast(0)
                                },
                                enabled = focusedSentenceIndex > 0,
                            ) {
                                Icon(Icons.Rounded.ChevronLeft, contentDescription = null)
                            }
                            Text(
                                text = stringResource(
                                    CoreUiR.string.reading_ruler_step,
                                    focusedSentenceIndex + 1,
                                    sentences.size,
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                            IconButton(
                                onClick = {
                                    focusedSentenceIndex = (focusedSentenceIndex + 1)
                                        .coerceAtMost(sentences.lastIndex)
                                },
                                enabled = focusedSentenceIndex < sentences.lastIndex,
                            ) {
                                Icon(Icons.Rounded.ChevronRight, contentDescription = null)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                val attribution = passage.sourceAttribution
                if (attribution != null) {
                    Text(
                        text = attribution,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = localTint.paperColor ?: MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    PassageText(
                        sentences = sentences,
                        currentHighlightSentence = state.currentHighlightSentence,
                        rulerEnabled = rulerEnabled,
                        focusedSentenceIndex = focusedSentenceIndex,
                        rulerHighlightColor = localTint.rulerHighlightColor,
                        syllableEnabled = syllableEnabled,
                        dyslexiaMode = a11y.dyslexiaMode,
                        onSelectSentence = { focusedSentenceIndex = it },
                        onWordTap = { word ->
                            onIntent(ReadingDetailIntent.TapWord(word))
                            onIntent(ReadingDetailIntent.SpeakWord(word, speechRate))
                        },
                        modifier = Modifier.padding(18.dp),
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = { onIntent(ReadingDetailIntent.ReadyForQuestions) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Text(
                        text = stringResource(R.string.reading_im_ready),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Spacer(modifier = Modifier.height(80.dp))
            }

            // Word popup
            if (state.wordPopup != null) {
                WordPopup(
                    data = state.wordPopup,
                    onDismiss = { onIntent(ReadingDetailIntent.DismissWordPopup) },
                    onSpeak = { onIntent(ReadingDetailIntent.SpeakWord(state.wordPopup.word, speechRate)) },
                )
            }
        }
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
                    val words = sentence.split(" ")
                    words.forEach { word ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    onSelectSentence(sentenceIndex)
                                    onWordTap(word)
                                }
                                .padding(horizontal = 2.dp, vertical = 2.dp),
                        ) {
                            if (syllableEnabled) {
                                Text(
                                    text = SyllableHighlighter.formatLine("$word "),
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

@Composable
private fun WordPopup(
    data: WordPopupData,
    onDismiss: () -> Unit,
    onSpeak: () -> Unit,
) {
    Popup(
        alignment = Alignment.Center,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
        Card(
            modifier = Modifier
                .widthIn(max = 320.dp)
                .padding(16.dp),
            shape = RoundedCornerShape(18.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface,
            ),
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = SyllableHighlighter.formatLine(data.word),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onSpeak) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = stringResource(R.string.reading_speak_word),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                if (data.entry != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = data.entry.definition,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    if (data.entry.translations.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        data.entry.translations.forEach { (lang, translation) ->
                            Row {
                                Text(
                                    text = "$lang: ",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = translation,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.reading_tap_to_hear),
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
