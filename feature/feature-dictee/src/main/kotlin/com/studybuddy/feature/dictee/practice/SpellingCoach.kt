package com.studybuddy.feature.dictee.practice

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.studybuddy.core.ui.R as CoreUiR
import com.studybuddy.core.ui.components.TutorCard
import com.studybuddy.core.ui.components.TutorStepButton
import com.studybuddy.core.ui.theme.LocalAccessibilityConfig
import com.studybuddy.core.ui.theme.SyllableHighlighter
import com.studybuddy.feature.dictee.R

/** A hint changes only this view. Practice, retries and grading stay with the exercise. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SpellingCoach(
    score: DicteeWordScore,
    french: Boolean,
    modifier: Modifier = Modifier,
) {
    val clues = remember(score, french) { score.spellingClues(french) }
    if (clues.isEmpty()) return
    // First locate the trouble spot, then let the child request a clue or try again.
    var step by remember(score, french) { mutableIntStateOf(-1) }
    val reveal = step == clues.size
    val focus = clues[step.coerceIn(clues.indices)]
    val message = when {
        reveal -> stringResource(R.string.spelling_recall)
        step < 0 -> stringResource(R.string.spelling_notice, focus.position + 1)
        focus.relatedWord != null -> stringResource(focus.explanation, focus.relatedWord)
        else -> stringResource(focus.explanation)
    }
    TutorCard(
        title = stringResource(if (reveal) R.string.spelling_answer else R.string.spelling_detective),
        message = message,
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        if (reveal) {
            val target = score.referenceWord
            val highlighted = if (LocalAccessibilityConfig.current.syllableHighlightEnabled) {
                // Syllable splitting may drop punctuation in hyphenated words.
                SyllableHighlighter.formatLineForBackground(target, MaterialTheme.colorScheme.surface)
                    .takeIf { it.text == target }
            } else {
                null
            }
            Text(
                text = highlighted ?: AnnotatedString(target),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
        } else {
            FocusedAttempt(score.scoredLetters, focus.position)
            if (step < 0) {
                TutorStepButton(label = stringResource(CoreUiR.string.dictee_show_hint), onClick = { step = 0 })
            } else {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                ) {
                    if (clues.size > 1) {
                        TutorStepButton(
                            label = stringResource(R.string.spelling_next, step + 1, clues.size),
                            onClick = { step = (step + 1) % clues.size },
                        )
                    }
                    TextButton(onClick = { step = clues.size }) {
                        Text(stringResource(R.string.spelling_reveal))
                    }
                }
            }
        }
    }
}

@Composable
private fun FocusedAttempt(
    letters: List<ScoredLetter>,
    focus: Int,
) {
    val colors = MaterialTheme.colorScheme
    val highlight = SpanStyle(
        background = colors.primaryContainer,
        color = colors.onPrimaryContainer,
        textDecoration = TextDecoration.Underline,
        fontWeight = FontWeight.ExtraBold,
    )
    val attempt = buildAnnotatedString {
        letters.forEachIndexed { index, letter ->
            if (index == focus) {
                withStyle(highlight) { append(letter.attemptGlyph()) }
            } else {
                append(letter.attemptGlyph())
            }
        }
    }
    Text(
        text = attempt,
        style = MaterialTheme.typography.headlineSmall.copy(letterSpacing = 2.sp),
        textAlign = TextAlign.Center,
    )
}
