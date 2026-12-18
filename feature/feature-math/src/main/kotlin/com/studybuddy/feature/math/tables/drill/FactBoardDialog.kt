package com.studybuddy.feature.math.tables.drill

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.studybuddy.core.domain.model.mathfacts.MathFact
import com.studybuddy.core.domain.model.mathfacts.MathFactsRoster
import com.studybuddy.core.ui.components.TutorCard
import com.studybuddy.core.ui.components.TutorStepButton
import com.studybuddy.feature.math.R

@Composable
internal fun FactBoardButton(
    board: FactBoard,
    explore: Boolean,
) {
    var open by rememberSaveable(board) { mutableStateOf(false) }
    val label = when {
        explore -> R.string.board_explore
        board.division -> R.string.board_share
        else -> R.string.board_build
    }
    OutlinedButton(
        onClick = { open = true },
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp).heightIn(min = 48.dp),
    ) {
        Icon(if (board.division) Icons.Rounded.Pets else Icons.Rounded.Star, contentDescription = null)
        Text(stringResource(label), modifier = Modifier.padding(start = 8.dp))
    }
    if (open) {
        val close = { open = false }
        Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            BoardContent(board, explore, close)
        }
    }
}

@Composable
private fun BoardContent(
    initial: FactBoard,
    explore: Boolean,
    onClose: () -> Unit,
) {
    var table by rememberSaveable { mutableIntStateOf(initial.fact.table) }
    var factor by rememberSaveable { mutableIntStateOf(initial.fact.multiplicand) }
    var division by rememberSaveable { mutableStateOf(initial.division) }
    val start = if (explore) FactBoard.start(MathFact(table, factor), division) else initial
    var rows by rememberSaveable(start) { mutableIntStateOf(start.rows) }
    val board = start.copy(rows = rows)
    var teaching by rememberSaveable { mutableStateOf(false) }
    if (explore && teaching) {
        TeachMath(board.fact, division) { teaching = false }
        return
    }
    val result = if (!board.complete) "?" else if (division) "$rows" else "${board.placed}"
    val message = when {
        board.complete && division -> stringResource(R.string.board_shared, rows, table, board.placed)
        board.complete -> stringResource(R.string.board_built, rows, table)
        division -> stringResource(R.string.board_divide_cue, board.fact.product, table)
        rows == 0 -> stringResource(R.string.board_empty_cue, table)
        else -> stringResource(R.string.board_next_cue, table, rows, board.placed)
    }
    TutorCard(
        title = "${board.prompt} = $result",
        message = message,
        modifier = Modifier.widthIn(max = 520.dp).padding(12.dp).verticalScroll(rememberScrollState()),
    ) {
        if (explore) {
            FactPicker(
                board = board,
                onTable = { table = it },
                onFactor = { factor = it },
                onSwap = { division = !division },
                onTeach = { teaching = true },
            )
        }
        var target by remember { mutableStateOf(Rect.Zero) }
        var overBoard by remember { mutableStateOf(false) }
        CountingMat(
            board = board,
            highlighted = overBoard,
            modifier = Modifier.onGloballyPositioned { target = it.boundsInRoot() },
        )
        Text(
            text = when {
                division -> stringResource(R.string.board_remaining, rows, board.left)
                board.complete -> "${board.prompt} = ${board.placed}"
                else -> "${board.placed} + $table = ?"
            },
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        if (!board.complete) {
            GroupButton(
                board = board,
                target = target,
                onHover = { overBoard = it },
                onAdd = { rows = board.addRow().rows },
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = { rows = 0 }, enabled = rows > 0, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.board_reset), textAlign = TextAlign.Center)
            }
            TutorStepButton(
                label = stringResource(if (explore) R.string.board_done else R.string.board_retry),
                onClick = onClose,
                modifier = Modifier.weight(1.5f),
            )
        }
    }
}

// Drag the group to the mat, or simply press the same button. Keep the hit
// area stationary so the pointer's local coordinates stay stable while moving.
@Composable
private fun GroupButton(
    board: FactBoard,
    target: Rect,
    onHover: (Boolean) -> Unit,
    onAdd: () -> Unit,
) {
    var origin by remember { mutableStateOf(Offset.Zero) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    Box(
        Modifier.fillMaxWidth().onGloballyPositioned { origin = it.positionInRoot() }
            .pointerInput(board, target) {
                var inside = false
                fun clear() {
                    offset = Offset.Zero
                    onHover(false)
                    inside = false
                }
                detectDragGestures(
                    onDragEnd = {
                        if (inside) onAdd()
                        clear()
                    },
                    onDragCancel = { clear() },
                ) { change, delta ->
                    change.consume()
                    offset += delta
                    inside = target.contains(origin + change.position)
                    onHover(inside)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        FilledTonalButton(
            onClick = onAdd,
            modifier = Modifier.graphicsLayer {
                translationX = offset.x
                translationY = offset.y
            }.heightIn(min = 48.dp),
        ) {
            Icon(if (board.division) Icons.Rounded.Pets else Icons.Rounded.Star, contentDescription = null)
            val text = if (board.division) {
                stringResource(R.string.board_feed)
            } else {
                stringResource(R.string.board_add, board.fact.table)
            }
            Text(text, modifier = Modifier.padding(start = 8.dp), textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun FactPicker(
    board: FactBoard,
    onTable: (Int) -> Unit,
    onFactor: (Int) -> Unit,
    onSwap: () -> Unit,
    onTeach: () -> Unit,
) {
    val table = board.fact.table
    val factor = board.fact.multiplicand
    BoxWithConstraints(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(16.dp)),
    ) {
        val narrow = maxWidth < (200 + 100 * LocalDensity.current.fontScale).dp
        val tables = MathFactsRoster.FIRST_TABLE..MathFactsRoster.LAST_TABLE
        val factors = MathFactsRoster.FIRST_MULTIPLICAND..MathFactsRoster.LAST_MULTIPLICAND
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (board.division) {
                // Change the dividend in exact multiples. Keep the quotient hidden.
                Stepper(factor, board.fact.product, factors, narrow, onFactor)
                Text("÷", style = MaterialTheme.typography.titleLarge)
                Stepper(table, table, tables, narrow, onTable)
            } else {
                Stepper(table, table, tables, narrow, onTable)
                Text("×", style = MaterialTheme.typography.titleLarge)
                Stepper(factor, factor, factors, narrow, onFactor)
            }
        }
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TextButton(onClick = onSwap, modifier = Modifier.weight(1f)) {
            Text(
                stringResource(if (board.division) R.string.board_build else R.string.board_share),
                textAlign = TextAlign.Center,
            )
        }
        FilledTonalButton(onClick = onTeach, modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.board_teach), textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun Stepper(
    value: Int,
    label: Int,
    bounds: IntRange,
    narrow: Boolean,
    onChange: (Int) -> Unit,
) {
    val minus: @Composable () -> Unit = {
        IconButton(onClick = { onChange(value - 1) }, enabled = value > bounds.first) {
            Icon(Icons.Rounded.Remove, contentDescription = stringResource(R.string.board_less, label))
        }
    }
    val plus: @Composable () -> Unit = {
        IconButton(onClick = { onChange(value + 1) }, enabled = value < bounds.last) {
            Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.board_more, label))
        }
    }
    if (narrow) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            plus()
            Text("$label", style = MaterialTheme.typography.titleLarge)
            minus()
        }
    } else {
        Row(verticalAlignment = Alignment.CenterVertically) {
            minus()
            Text("$label", style = MaterialTheme.typography.titleLarge)
            plus()
        }
    }
}
