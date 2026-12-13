package com.studybuddy.feature.math.tables.drill

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.studybuddy.core.ui.animation.isReducedMotionEnabled
import com.studybuddy.feature.math.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val navy = Color(0xFF292344)
private val gold = Color(0xFFFFCE60)
private val mint = Color(0xFF76F4DB)
private val petFur = listOf(Color(0xFFFFC694), Color(0xFFDECAFF), Color(0xFFFFEAB7))

@Composable
internal fun CountingMat(board: FactBoard, highlighted: Boolean, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(20.dp)
    val drawn by animateFloatAsState(
        targetValue = board.placed.toFloat(),
        animationSpec = tween(if (isReducedMotionEnabled()) 0 else 250),
        label = "Counters",
    )
    val table = board.fact.table
    val description = if (board.division) {
        stringResource(R.string.board_pets_description, table, board.rows)
    } else {
        stringResource(R.string.board_stars_description, board.rows, table, board.placed)
    }
    Canvas(
        modifier.fillMaxWidth().height(208.dp)
            .background(Brush.verticalGradient(listOf(Color(0xFF41336D), navy)), shape)
            .border(3.dp, if (highlighted) mint else Color.Transparent, shape)
            .semantics { contentDescription = description },
    ) {
        val pad = 11.dp.toPx()
        val usable = size.height - 2 * pad
        val petSize = minOf((size.width - 2 * pad) / table, 34.dp.toPx())
        val header = if (board.division) petSize + 4.dp.toPx() else 0f
        // In division, keep each column open. Pre-drawing empty places
        // would inadvertently tell the child how many treats each pet gets.
        val height = if (board.division) 10 else board.fact.multiplicand
        val cellHeight = minOf((usable - header) / height, 45.dp.toPx())
        val cellWidth = minOf((size.width - 2 * pad) / table, if (board.division) 48.dp.toPx() else cellHeight * 1.2f)
        val x0 = (size.width - (table - 1) * cellWidth) / 2
        val y0 = (size.height - header - height * cellHeight) / 2
        val radius = minOf(cellWidth, cellHeight) * 0.43f
        val star = starPath(radius)
        repeat(table) { column ->
            val x = x0 + column * cellWidth
            if (board.division) {
                translate(x, y0 + petSize / 2) { drawPet(petSize / 2, petFur[column % petFur.size]) }
                drawRoundRect(
                    Color.White.copy(alpha = 0.09f),
                    topLeft = Offset(x - cellWidth * 0.42f, y0 + header),
                    size = Size(cellWidth * 0.84f, height * cellHeight),
                    cornerRadius = CornerRadius(radius),
                )
            }
            repeat(height) { row ->
                val y = y0 + header + (row + 0.5f) * cellHeight
                val index = row * table + column
                val visible = (drawn - index).coerceIn(0f, 1f)
                translate(x, y) {
                    if (board.division) {
                        if (visible > 0f) drawTreat(radius * visible)
                    } else {
                        val tint = if (row == board.rows - 1) mint else gold
                        drawPath(star, Color.White.copy(alpha = 0.12f))
                        if (visible > 0f) {
                            translate(top = radius * 0.09f) { drawPath(star, navy.copy(alpha = visible)) }
                            drawPath(star, tint.copy(alpha = visible))
                        }
                    }
                }
            }
        }
    }
}

private fun starPath(radius: Float) = Path().apply {
    repeat(10) { i ->
        val angle = i * PI / 5 - PI / 2
        val r = if (i % 2 == 0) radius else radius * 0.52f
        val x = cos(angle).toFloat() * r
        val y = sin(angle).toFloat() * r
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

private fun DrawScope.drawTreat(r: Float) {
    drawCircle(gold, r, Offset.Zero)
    drawCircle(navy, r * 0.15f, Offset(-r * 0.34f, -r * 0.26f))
    drawCircle(navy, r * 0.15f, Offset(r * 0.34f, -r * 0.17f))
    drawCircle(navy, r * 0.15f, Offset(0f, r * 0.39f))
}

private fun DrawScope.drawPet(r: Float, color: Color) {
    for (side in listOf(-1f, 1f)) {
        val ear = Offset(side * r * 0.54f, -r * 0.51f)
        drawCircle(color, r * 0.36f, ear)
        drawCircle(Color(0xFFEF8D92), r * 0.2f, ear)
    }
    drawCircle(color, r * 0.81f, Offset(0f, r * 0.08f))
    for (side in listOf(-1f, 1f)) {
        drawCircle(navy, r * 0.105f, Offset(side * r * 0.33f, 0f))
    }
    drawCircle(Color.White, r * 0.29f, Offset(0f, r * 0.34f))
    drawCircle(navy, r * 0.115f, Offset(0f, r * 0.23f))
}
