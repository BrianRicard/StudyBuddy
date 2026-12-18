package com.studybuddy.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.studybuddy.core.common.extensions.normalizedSpelling
import com.studybuddy.core.domain.model.PracticePick
import com.studybuddy.core.ui.components.TutorCard
import com.studybuddy.core.ui.components.TutorStepButton

internal data class WarmUpQuestion(
    val prompt: String,
    val answer: String,
    val solution: String,
    val options: List<String>,
    val studyFirst: Boolean,
)

/** A visual memory game. Show the original spelling before hiding a single letter
 * so words with more than one possible completion are never ambiguous. */
internal fun PracticePick.question(): WarmUpQuestion {
    val result = mathAnswer
    if (result != null) {
        val choices = listOf(result, result + 1, if (result > 1) result - 1 else result + 2)
        return WarmUpQuestion("$prompt = ?", "$result", "$prompt = $result", choices.map { it.toString() }, false)
    }
    val word = prompt.normalizedSpelling()
    val index = word.indexOfFirst { it.isLetter() && it !in 'a'..'z' }.takeIf { it >= 0 }
        ?: word.indices.firstOrNull { it > 0 && word[it].isLetter() && word[it] == word[it - 1] }
        ?: word.indices.filter { word[it].isLetter() }.let { it[it.size / 2] }
    val answer = word[index]
    val family = when (answer) {
        in "eéèêë" -> "eéèêë"
        in "aàâä" -> "aàâä"
        in "iîï" -> "iîï"
        in "oôö" -> "oôö"
        in "uùûü" -> "uùûü"
        else -> "stnrl"
    }
    val options = (answer + family).toList().distinct().take(3).map { it.toString() }
    return WarmUpQuestion(word.replaceRange(index, index + 1, "□"), "$answer", word, options, true)
}

@Composable
internal fun WarmUpDialog(
    picks: List<PracticePick>,
    onClose: () -> Unit,
) {
    var index by remember { mutableIntStateOf(0) }
    Dialog(onDismissRequest = onClose) {
        key(index) {
            val question = remember { picks[index].question() }
            val options = remember { question.options.shuffled() }
            var studying by remember { mutableStateOf(question.studyFirst) }
            var response by remember { mutableStateOf<String?>(null) }
            val message = when {
                studying -> R.string.warm_study
                response == question.answer -> R.string.warm_right
                response != null -> R.string.warm_notice
                question.studyFirst -> R.string.warm_letter
                else -> R.string.warm_solve
            }
            TutorCard(
                title = stringResource(R.string.warm_progress, index + 1, picks.size),
                message = stringResource(message),
                modifier = Modifier.widthIn(max = 460.dp).verticalScroll(rememberScrollState()),
            ) {
                Text(
                    if (studying || response != null) question.solution else question.prompt,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 12.dp).semantics { liveRegion = LiveRegionMode.Polite },
                )
                when {
                    studying -> TutorStepButton(stringResource(R.string.warm_hide), { studying = false })
                    response == null -> Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        options.forEach { option ->
                            OutlinedButton(
                                onClick = { if (response == null) response = option },
                                modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(4.dp),
                            ) {
                                Text(option, style = MaterialTheme.typography.titleLarge)
                            }
                        }
                    }
                    response != question.answer -> TutorStepButton(
                        stringResource(R.string.warm_again),
                        { response = null },
                    )
                    index < picks.lastIndex -> TutorStepButton(
                        stringResource(R.string.warm_next),
                        { index++ },
                    )
                }
                TextButton(onClick = onClose) { Text(stringResource(R.string.warm_back)) }
            }
        }
    }
}
