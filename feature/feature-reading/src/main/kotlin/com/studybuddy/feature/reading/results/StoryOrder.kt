package com.studybuddy.feature.reading.results

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.studybuddy.core.domain.model.ReadingPassage
import com.studybuddy.core.ui.components.TutorCard
import com.studybuddy.feature.reading.R
import kotlin.random.Random

/** Use three distinct short excerpts from the text. Skip dialogue because the
 * reader's sentence boundaries can split an utterance inside quotation marks. */
internal fun ReadingPassage.orderingLines(): List<String> {
    if (isUserScanned || questions.isEmpty()) return emptyList()
    val lines = ReadingPassage.splitSentences(passage)
        .filter { line ->
            line.length in 8..150 && line.first().isUpperCase() && line.last() in ".!?" &&
                line.none { it in "«»„“”\"" }
        }.distinct()
    return if (lines.size < 3) emptyList() else listOf(lines.first(), lines[lines.size / 2], lines.last())
}

internal fun shuffledIndices(lines: List<String>): List<Int> {
    // Keep the choices in the same order through rotation. Never show a solved puzzle.
    val indices = lines.indices.toList()
    val shuffled = indices.shuffled(Random(lines.hashCode()))
    return if (shuffled == indices) indices.drop(1) + indices.take(1) else shuffled
}

/** Optional, entirely local practice. The scored reading session already ended. */
@Composable
internal fun StoryOrder(lines: List<String>) {
    var open by rememberSaveable(lines) { mutableStateOf(false) }
    val title = stringResource(R.string.reading_order)
    OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) { Text(title) }
    if (!open) return

    Dialog(onDismissRequest = { open = false }) {
        var next by rememberSaveable(lines) { mutableIntStateOf(0) }
        var retry by rememberSaveable(lines) { mutableStateOf(false) }
        val order = remember(lines) { shuffledIndices(lines) }
        val prompt = when {
            next == lines.size -> R.string.reading_order_win
            retry -> R.string.reading_order_retry
            else -> R.string.reading_order_prompt
        }
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
            TutorCard(title, stringResource(prompt), Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    lines.take(next).forEachIndexed { index, text ->
                        Text(
                            text = "${index + 1}. $text",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    order.filter { it >= next }.forEach { index ->
                        OutlinedButton(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            onClick = {
                                retry = index != next
                                if (!retry) next++
                            },
                        ) { Text(lines[index]) }
                    }
                }
                TextButton(onClick = { open = false }) { Text(stringResource(R.string.reading_order_close)) }
            }
        }
    }
}
