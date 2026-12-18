package com.studybuddy.feature.dictee.list

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.studybuddy.core.ui.R as CoreUiR
import com.studybuddy.core.ui.components.TutorCard
import com.studybuddy.core.ui.components.TutorStepButton
import com.studybuddy.feature.dictee.R

@Composable
internal fun WorkbookWritingDialog(
    drill: WorkbookWriting,
    onClose: () -> Unit,
) {
    var index by rememberSaveable { mutableIntStateOf(0) }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val current = index
        key(current) {
            val last = current == drill.questions.lastIndex
            WritingRound(
                title = if (drill.questions.size == 1) {
                    drill.label()
                } else {
                    "${drill.label()} · ${current + 1}/${drill.questions.size}"
                },
                question = drill.questions[current],
                last = last,
                onNext = { if (last) onClose() else index = current + 1 },
                onClose = onClose,
            )
        }
    }
}

@Composable
private fun WritingRound(
    title: String,
    question: WritingQuestion,
    last: Boolean,
    onNext: () -> Unit,
    onClose: () -> Unit,
) {
    var input by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue()) }
    var misses by rememberSaveable { mutableIntStateOf(0) }
    var correct by rememberSaveable { mutableStateOf(false) }
    val participle = question.subject == null
    val showAnswer = correct || misses >= 2
    val message = when {
        correct -> stringResource(CoreUiR.string.dictee_word_correct)
        showAnswer -> stringResource(R.string.dictee_writing_retry)
        misses > 0 -> stringResource(
            if (participle) R.string.dictee_participle_hint else R.string.dictee_near_future_hint,
            question.hint,
        )
        else -> stringResource(if (participle) R.string.dictee_participle_tip else R.string.dictee_near_future_tip)
    }

    fun checkAnswer() {
        if (correct || misses >= 2 || input.text.isBlank()) return
        if (question.accepts(input.text)) correct = true else misses++
    }

    TutorCard(
        title = title,
        message = message,
        modifier = Modifier.padding(12.dp).widthIn(max = 520.dp).verticalScroll(rememberScrollState()),
    ) {
        if (showAnswer || !participle) {
            Text(
                if (showAnswer) question.phrase else "${question.subject} ___",
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        when {
            correct -> TutorStepButton(
                label = stringResource(if (last) CoreUiR.string.dictee_done else R.string.dictee_writing_next),
                onClick = onNext,
            )
            showAnswer -> TutorStepButton(
                label = stringResource(R.string.dictee_writing_again),
                onClick = {
                    input = TextFieldValue()
                    misses = 0
                },
            )
            else -> {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    label = { Text(stringResource(R.string.dictee_writing_answer)) },
                    isError = misses > 0,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { checkAnswer() }),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row {
                    for (accent in listOf("é", "ê")) {
                        TextButton(
                            onClick = {
                                input = TextFieldValue(
                                    input.text.replaceRange(input.selection.min, input.selection.max, accent),
                                    TextRange(input.selection.min + 1),
                                )
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text(accent, style = MaterialTheme.typography.titleLarge)
                        }
                    }
                }
                TutorStepButton(
                    label = stringResource(CoreUiR.string.dictee_check),
                    onClick = ::checkAnswer,
                    enabled = input.text.isNotBlank(),
                )
            }
        }
        if (!correct || !last) {
            TextButton(onClick = onClose) { Text(stringResource(CoreUiR.string.navigate_back)) }
        }
    }
}
