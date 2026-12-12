package com.studybuddy.feature.conjugation.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.studybuddy.core.domain.model.conjugation.ConjugationCue
import com.studybuddy.core.domain.model.conjugation.ConjugationTense
import com.studybuddy.core.domain.model.conjugation.sentence
import com.studybuddy.core.ui.components.StudyBuddyCard
import com.studybuddy.feature.conjugation.R

/** Both writing activities use the same question, even when no French voice is available. */
@Composable
internal fun VerbPrompt(
    infinitive: String,
    tense: ConjugationTense,
    cue: ConjugationCue,
    solvedForm: String?,
    afterMistake: Boolean,
    onReplay: () -> Unit,
) {
    StudyBuddyCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = infinitive,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.size(10.dp))
                TenseBadge(tense)
            }
            val sentence = cue.sentence(infinitive, tense, solvedForm)
            val phrase = cue.withSubject(solvedForm ?: "___")
            val start = sentence.indexOf(phrase, ignoreCase = true)
            val emphasis = SpanStyle(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Text(
                text = buildAnnotatedString {
                    append(sentence.take(start))
                    withStyle(emphasis) { append(sentence.substring(start, start + phrase.length)) }
                    append(sentence.drop(start + phrase.length))
                },
                modifier = Modifier.padding(vertical = 8.dp),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
            )
            if (solvedForm == null) {
                val instruction = when {
                    !afterMistake || tense != ConjugationTense.PASSE_COMPOSE -> R.string.verb_instruction
                    cue.subject == "elle" && cue.answer.startsWith("est ") -> R.string.verb_agree_elle
                    cue.subject == "elles" && cue.answer.startsWith("sont ") -> R.string.verb_agree_elles
                    else -> R.string.verb_instruction
                }
                Text(
                    text = stringResource(instruction),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                )
            }
            OutlinedButton(onClick = onReplay) {
                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.size(8.dp))
                Text(stringResource(if (solvedForm == null) R.string.verb_hear_question else R.string.verb_hear_answer))
            }
        }
    }
}
