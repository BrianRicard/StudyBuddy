package com.studybuddy.feature.conjugation.atelier

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.studybuddy.core.domain.model.conjugation.ConjugationTense
import com.studybuddy.core.ui.components.TutorCard
import com.studybuddy.core.ui.components.TutorStepButton
import com.studybuddy.feature.conjugation.R

/** Optional practice stays local to this dialog and never starts a scored session. */
@Composable
internal fun TeachVerbsButton() {
    var open by rememberSaveable { mutableStateOf(false) }
    OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.repair_verbs))
    }
    if (!open) return
    var index by rememberSaveable { mutableIntStateOf(0) }
    val close = { open = false }
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val current = index
        key(current) {
            RepairRound(current, onNext = { index = current + 1 }, onClose = close)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RepairRound(
    index: Int,
    onNext: () -> Unit,
    onClose: () -> Unit,
) {
    val round = verbRepairs[index]
    var step by rememberSaveable { mutableStateOf(RepairStep.AUXILIARY) }
    var needsHint by rememberSaveable { mutableStateOf(false) }
    val done = step == RepairStep.DONE
    val hint = when (step) {
        RepairStep.AUXILIARY -> stringResource(
            R.string.repair_helper_hint,
            if (round.verb.usesEtreAuxiliary) "être" else "avoir",
            round.subject,
        )
        RepairStep.PARTICIPLE -> stringResource(
            R.string.repair_participle_hint,
            if (round.verb.usesEtreAuxiliary) "est" else "a",
        )
        RepairStep.AGREEMENT, RepairStep.DONE -> stringResource(
            when {
                !round.verb.usesEtreAuxiliary -> R.string.repair_avoir
                round.subject == "elles" -> R.string.verb_agree_elles
                round.subject == "elle" -> R.string.verb_agree_elle
                else -> R.string.repair_ils
            },
        )
    }

    TutorCard(
        title = stringResource(R.string.repair_progress, index + 1, verbRepairs.size),
        message = when (step) {
            RepairStep.AUXILIARY -> stringResource(R.string.repair_draft, round.draftSentence)
            RepairStep.PARTICIPLE -> stringResource(R.string.repair_participle)
            RepairStep.AGREEMENT -> stringResource(R.string.repair_agreement, round.subject)
            RepairStep.DONE -> stringResource(R.string.repair_thanks)
        },
        modifier = Modifier
            .padding(16.dp)
            .widthIn(max = 520.dp)
            .verticalScroll(rememberScrollState()),
    ) {
        Text(
            text = "${round.verb.infinitive} · ${ConjugationTense.PASSE_COMPOSE.displayName}",
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = round.sentence(step),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        if (!done) {
            if (step == RepairStep.AUXILIARY) {
                Text(stringResource(R.string.repair_helper, round.subject), textAlign = TextAlign.Center)
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            ) {
                round.options(step).forEach { choice ->
                    OutlinedButton(
                        onClick = {
                            val next = round.select(step, choice)
                            needsHint = next == step
                            step = next
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(
                            text = when {
                                step != RepairStep.AGREEMENT -> choice
                                choice.isEmpty() -> stringResource(R.string.repair_no_ending)
                                else -> "+ $choice"
                            },
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }
            }
        }
        if (needsHint || done) {
            Text(
                text = hint,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        if (done && index < verbRepairs.lastIndex) {
            TutorStepButton(label = stringResource(R.string.repair_next), onClick = onNext)
        }
        TextButton(onClick = onClose) { Text(stringResource(R.string.repair_back)) }
    }
}
