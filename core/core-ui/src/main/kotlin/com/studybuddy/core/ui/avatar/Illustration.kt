package com.studybuddy.core.ui.avatar

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import java.util.concurrent.ConcurrentHashMap

internal val ink = Color(0xFF492B39)
internal val cream = Color(0xFFFFF5E7)
internal val teal = Color(0xFF16BCA7)
internal val gold = Color(0xFFFFC340)
internal val coral = Color(0xFFFF8798)
internal val shade = Color(0x263F2154)
internal val gleam = Color(0x80FFFFFF)
private val outline = Stroke(width = 3f, cap = StrokeCap.Round, join = StrokeJoin.Round)

// Only constant path literals from the illustrations enter this table.
// Reuse their geometry across frames, previews and characters.
private val paths = ConcurrentHashMap<String, Path>()

internal fun DrawScope.shape(
    data: String,
    fill: Color,
    border: Color = ink,
) {
    val path = paths.computeIfAbsent(data) { PathParser().parsePathString(it).toPath() }
    if (fill != Color.Transparent) drawPath(path, fill)
    if (border != Color.Transparent) drawPath(path, border, style = outline)
}

internal fun DrawScope.patch(
    data: String,
    fill: Color,
) = shape(data, fill, Color.Transparent)

internal fun DrawScope.mark(
    data: String,
    color: Color = ink,
) = shape(data, Color.Transparent, color)

internal fun DrawScope.oval(
    x: Float,
    y: Float,
    rx: Float,
    ry: Float,
    fill: Color,
    border: Color = Color.Transparent,
) {
    val pos = Offset(x - rx, y - ry)
    val extent = Size(2 * rx, 2 * ry)
    drawOval(fill, pos, extent)
    if (border != Color.Transparent) drawOval(border, pos, extent, style = outline)
}

internal fun DrawScope.badge(
    x: Float,
    y: Float,
    radius: Float,
    color: Color = gold,
) {
    translate(x, y) {
        scale(radius / 10f, pivot = Offset.Zero) {
            shape("M0 -10 L3 -4 L10 -3 L5 2 L6 9 L0 6 L-6 9 L-5 2 L-10 -3 L-3 -4 Z", color)
            mark("M-4 -1 L-1 -2 L0 -4", gleam)
        }
    }
}
