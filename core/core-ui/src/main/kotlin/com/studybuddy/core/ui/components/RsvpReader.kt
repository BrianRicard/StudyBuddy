package com.studybuddy.core.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.studybuddy.core.ui.R
import com.studybuddy.core.ui.theme.SyllableHighlighter
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

private const val ORP_LEFT_WEIGHT = 0.44f
private const val ORP_RIGHT_WEIGHT = 0.56f
private const val SHORT_WORD_MAX_LENGTH = 9
private const val MEDIUM_WORD_MAX_LENGTH = 13

/**
 * Interactive Rapid Serial Visual Presentation (RSVP) reader card that displays
 * one word at a time centered on its Optimal Recognition Point (ORP) for focused reading.
 */
@Composable
fun RsvpReaderCard(
    tokens: List<RsvpToken>,
    modifier: Modifier = Modifier,
    initialWpm: Int = RsvpEngine.DEFAULT_WPM,
    syllableHighlight: Boolean = false,
    dyslexiaMode: Boolean = false,
    paperColor: Color? = null,
    onSpeakWord: ((String) -> Unit)? = null,
    onDefineWord: ((String) -> Unit)? = null,
    onCompleted: () -> Unit = {},
) {
    if (tokens.isEmpty()) return

    var currentIndex by remember(tokens) { mutableIntStateOf(0) }
    var isPlaying by remember(tokens) { mutableStateOf(false) }
    var isFinished by remember(tokens) { mutableStateOf(false) }
    var wpm by remember(initialWpm) {
        mutableIntStateOf(initialWpm.coerceIn(RsvpEngine.MIN_WPM, RsvpEngine.MAX_WPM))
    }

    val safeIndex = currentIndex.coerceIn(0, tokens.lastIndex)
    val activeToken = tokens[safeIndex]

    LaunchedEffect(isPlaying, safeIndex, wpm, tokens) {
        if (!isPlaying) return@LaunchedEffect
        delay(RsvpEngine.delayMs(wpm, tokens[safeIndex]))
        if (safeIndex < tokens.lastIndex) {
            currentIndex = safeIndex + 1
        } else {
            isPlaying = false
            isFinished = true
            onCompleted()
        }
    }

    val togglePlay = {
        if (isPlaying) {
            isPlaying = false
        } else {
            if (isFinished || safeIndex >= tokens.lastIndex) {
                currentIndex = 0
                isFinished = false
            }
            isPlaying = true
        }
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = paperColor ?: MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            RsvpHeaderRow(
                currentIndex = safeIndex,
                totalCount = tokens.size,
                remainingSeconds = RsvpEngine.estimatedRemainingSeconds(tokens, safeIndex, wpm),
                isFinished = isFinished,
            )

            RsvpFocusStage(
                token = activeToken,
                syllableHighlight = syllableHighlight,
                dyslexiaMode = dyslexiaMode,
                isPlaying = isPlaying,
                onTogglePlay = togglePlay,
                onSpeakWord = onSpeakWord?.let { speak -> { speak(activeToken.word) } },
                onDefineWord = onDefineWord?.let { define ->
                    {
                        isPlaying = false
                        define(activeToken.word)
                    }
                },
            )

            RsvpProgressSlider(
                currentIndex = safeIndex,
                lastIndex = tokens.lastIndex,
                onSeek = { target ->
                    isPlaying = false
                    isFinished = false
                    currentIndex = target.coerceIn(0, tokens.lastIndex)
                },
            )

            RsvpPlaybackControls(
                isPlaying = isPlaying,
                canStepBack = safeIndex > 0,
                canStepForward = safeIndex < tokens.lastIndex,
                onRestart = {
                    isPlaying = false
                    isFinished = false
                    currentIndex = 0
                },
                onRewind = {
                    isPlaying = false
                    isFinished = false
                    currentIndex = (safeIndex - RsvpEngine.REWIND_WORD_COUNT).coerceAtLeast(0)
                },
                onPrev = {
                    isPlaying = false
                    isFinished = false
                    currentIndex = (safeIndex - 1).coerceAtLeast(0)
                },
                onTogglePlay = togglePlay,
                onNext = {
                    isPlaying = false
                    isFinished = false
                    currentIndex = (safeIndex + 1).coerceAtMost(tokens.lastIndex)
                },
            )

            RsvpSpeedSection(
                wpm = wpm,
                onWpmChange = { newWpm ->
                    wpm = newWpm.coerceIn(RsvpEngine.MIN_WPM, RsvpEngine.MAX_WPM)
                },
            )
        }
    }
}

@Composable
private fun RsvpHeaderRow(
    currentIndex: Int,
    totalCount: Int,
    remainingSeconds: Int,
    isFinished: Boolean,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = stringResource(R.string.rsvp_word_progress, currentIndex + 1, totalCount),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (isFinished) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.rsvp_finished),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        } else {
            Text(
                text = stringResource(R.string.rsvp_time_left, remainingSeconds),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun RsvpFocusStage(
    token: RsvpToken,
    syllableHighlight: Boolean,
    dyslexiaMode: Boolean,
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
    onSpeakWord: (() -> Unit)?,
    onDefineWord: (() -> Unit)?,
) {
    val guideColor = MaterialTheme.colorScheme.outlineVariant
    val reticleColor = MaterialTheme.colorScheme.primary
    val fontSize = when {
        token.word.length <= SHORT_WORD_MAX_LENGTH -> if (dyslexiaMode) 38.sp else 36.sp
        token.word.length <= MEDIUM_WORD_MAX_LENGTH -> if (dyslexiaMode) 32.sp else 30.sp
        else -> 24.sp
    }
    val letterSpacing = if (dyslexiaMode) 1.4.sp else 0.4.sp

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(
            width = if (isPlaying) 2.dp else 1.dp,
            color = if (isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(152.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onTogglePlay),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Top & bottom reticle guide centered on the ORP anchor column
            Canvas(modifier = Modifier.fillMaxSize()) {
                val anchorX = if (syllableHighlight) size.width * 0.5f else size.width * ORP_LEFT_WEIGHT
                val horizontalMargin = 20.dp.toPx()
                val topGuideY = 20.dp.toPx()
                val bottomGuideY = size.height - 20.dp.toPx()
                val tickLen = 10.dp.toPx()

                drawLine(
                    color = guideColor,
                    start = Offset(horizontalMargin, topGuideY),
                    end = Offset(size.width - horizontalMargin, topGuideY),
                    strokeWidth = 1.5.dp.toPx(),
                )
                drawLine(
                    color = guideColor,
                    start = Offset(horizontalMargin, bottomGuideY),
                    end = Offset(size.width - horizontalMargin, bottomGuideY),
                    strokeWidth = 1.5.dp.toPx(),
                )
                drawLine(
                    color = reticleColor,
                    start = Offset(anchorX, topGuideY),
                    end = Offset(anchorX, topGuideY + tickLen),
                    strokeWidth = 2.5.dp.toPx(),
                )
                drawLine(
                    color = reticleColor,
                    start = Offset(anchorX, bottomGuideY - tickLen),
                    end = Offset(anchorX, bottomGuideY),
                    strokeWidth = 2.5.dp.toPx(),
                )
            }

            // Focused single word display
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (syllableHighlight) {
                    Text(
                        text = SyllableHighlighter.formatLineForBackground(
                            token.word,
                            MaterialTheme.colorScheme.surface,
                        ),
                        fontSize = fontSize,
                        letterSpacing = letterSpacing,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                } else {
                    val safeOrp = token.orpIndex.coerceIn(0, token.word.lastIndex)
                    val prefix = token.word.substring(0, safeOrp)
                    val anchor = token.word.substring(safeOrp, safeOrp + 1)
                    val suffix = token.word.substring(safeOrp + 1)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = prefix,
                            fontSize = fontSize,
                            letterSpacing = letterSpacing,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.End,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip,
                            modifier = Modifier.weight(ORP_LEFT_WEIGHT),
                        )
                        Text(
                            text = anchor,
                            fontSize = fontSize,
                            letterSpacing = letterSpacing,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            softWrap = false,
                        )
                        Text(
                            text = suffix,
                            fontSize = fontSize,
                            letterSpacing = letterSpacing,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Start,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(ORP_RIGHT_WEIGHT),
                        )
                    }
                }
            }

            // Helpful word action buttons in bottom corners while paused
            AnimatedVisibility(
                visible = !isPlaying,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.rsvp_tap_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (onDefineWord != null) {
                            IconButton(
                                onClick = onDefineWord,
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                    contentDescription = token.word,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        if (onSpeakWord != null) {
                            IconButton(
                                onClick = onSpeakWord,
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = stringResource(R.string.rsvp_hear_word),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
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
private fun RsvpProgressSlider(
    currentIndex: Int,
    lastIndex: Int,
    onSeek: (Int) -> Unit,
) {
    if (lastIndex <= 0) return
    Slider(
        value = currentIndex.toFloat(),
        onValueChange = { onSeek(it.roundToInt()) },
        valueRange = 0f..lastIndex.toFloat(),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun RsvpPlaybackControls(
    isPlaying: Boolean,
    canStepBack: Boolean,
    canStepForward: Boolean,
    onRestart: () -> Unit,
    onRewind: () -> Unit,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        IconButton(onClick = onRestart) {
            Icon(
                imageVector = Icons.Rounded.Replay,
                contentDescription = stringResource(R.string.rsvp_restart),
            )
        }
        FilledTonalIconButton(
            onClick = onRewind,
            enabled = canStepBack,
        ) {
            Icon(
                imageVector = Icons.Rounded.FastRewind,
                contentDescription = stringResource(R.string.rsvp_rewind),
            )
        }
        IconButton(
            onClick = onPrev,
            enabled = canStepBack,
        ) {
            Icon(
                imageVector = Icons.Rounded.SkipPrevious,
                contentDescription = stringResource(R.string.rsvp_prev_word),
            )
        }
        FilledIconButton(
            onClick = onTogglePlay,
            shape = CircleShape,
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            modifier = Modifier.size(56.dp),
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = stringResource(
                    if (isPlaying) R.string.rsvp_pause else R.string.rsvp_play,
                ),
                modifier = Modifier.size(30.dp),
            )
        }
        IconButton(
            onClick = onNext,
            enabled = canStepForward,
        ) {
            Icon(
                imageVector = Icons.Rounded.SkipNext,
                contentDescription = stringResource(R.string.rsvp_next_word),
            )
        }
    }
}

@Composable
private fun RsvpSpeedSection(
    wpm: Int,
    onWpmChange: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.rsvp_title),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
                Text(
                    text = stringResource(R.string.rsvp_wpm_label, wpm),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }

        Slider(
            value = wpm.toFloat(),
            onValueChange = { raw ->
                val snapped = (raw / RsvpEngine.WPM_STEP).roundToInt() * RsvpEngine.WPM_STEP
                onWpmChange(snapped)
            },
            valueRange = RsvpEngine.MIN_WPM.toFloat()..RsvpEngine.MAX_WPM.toFloat(),
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            RsvpSpeedPreset.entries.forEach { preset ->
                val labelRes = when (preset) {
                    RsvpSpeedPreset.SLOW -> R.string.rsvp_preset_slow
                    RsvpSpeedPreset.STEADY -> R.string.rsvp_preset_steady
                    RsvpSpeedPreset.FAST -> R.string.rsvp_preset_fast
                    RsvpSpeedPreset.TURBO -> R.string.rsvp_preset_turbo
                }
                FilterChip(
                    selected = wpm == preset.wpm,
                    onClick = { onWpmChange(preset.wpm) },
                    label = {
                        Text(
                            text = stringResource(labelRes),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
