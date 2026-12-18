package com.studybuddy.feature.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import com.studybuddy.core.ui.components.ThemeBackdropCanvas
import com.studybuddy.core.ui.theme.LocalThemeConfig
import com.studybuddy.core.ui.theme.ThemeConfig

private data class RoomColors(val wall: Color, val trim: Color, val fabric: Color)

private fun ThemeConfig.roomColors() = when (this) {
    ThemeConfig.Sunset -> RoomColors(Color(0xFFFFE6BB), Color(0xFFE7855F), Color(0xFF499AA0))
    ThemeConfig.Ocean -> RoomColors(Color(0xFFC2EFF6), Color(0xFF4796B4), Color(0xFF356AC2))
    ThemeConfig.Forest -> RoomColors(Color(0xFFD7EFC9), Color(0xFF549771), Color(0xFFD88744))
    ThemeConfig.Galaxy -> RoomColors(Color(0xFF554575), Color(0xFF373257), Color(0xFF9576DD))
    ThemeConfig.Candy -> RoomColors(Color(0xFFFFDBE8), Color(0xFFE78EB1), Color(0xFF976DC4))
    ThemeConfig.Arctic -> RoomColors(Color(0xFFDCF3FF), Color(0xFF7CB3CD), Color(0xFF4F96AF))
    ThemeConfig.Maple -> RoomColors(Color(0xFFFAD6AF), Color(0xFFB55748), Color(0xFFB84A5B))
}

private val wood = Color(0xFF995842)
private val oak = Color(0xFFE3A065)
private val cream = Color(0xFFFFF5DD)
private val ink = Color(0xFF383052)
private val gold = Color(0xFFFFD15C)
private val shadow = Color(0x353D2246)
private const val WIDTH = 400f
private const val HEIGHT = 276f
internal const val ROOM_RATIO = WIDTH / HEIGHT

/** All furniture shares a 400 × 276 drawing space with the tap targets in BuddyRoom. */
@Composable
internal fun RoomIllustration(
    decor: Set<RoomDecor>,
    modifier: Modifier = Modifier,
) {
    val theme = LocalThemeConfig.current
    val colors = theme.roomColors()
    BoxWithConstraints(modifier) {
        Canvas(Modifier.fillMaxSize()) {
            scale(size.width / WIDTH, size.height / HEIGHT, Offset.Zero) {
                wallsAndFloor(colors, decor)
                bed(colors.fabric, decor)
                television()
                desk(colors, decor)
                if (RoomDecor.LIGHTS in decor) fairyLights()
                if (RoomDecor.MOBILE in decor) mobile()
            }
        }
        ThemeBackdropCanvas(
            themeConfig = theme,
            modifier = Modifier
                .offset(maxWidth * (24f / WIDTH), maxHeight * (25f / HEIGHT))
                .size(maxWidth * (90f / WIDTH), maxHeight * (68f / HEIGHT))
                .clip(RoundedCornerShape(14)),
        )
        Canvas(Modifier.fillMaxSize()) {
            scale(size.width / WIDTH, size.height / HEIGHT, Offset.Zero) {
                plank(67f, 24f, 4f, 70f, cream)
                plank(23f, 58f, 91f, 4f, cream)
                plank(11f, 94f, 116f, 8f, oak)
                if (RoomDecor.FLOWERS in decor) flowers()
            }
        }
    }
}

private fun DrawScope.plank(
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    color: Color,
    radius: Float = 3f,
) = drawRoundRect(color, Offset(x, y), Size(w, h), CornerRadius(radius))

private fun DrawScope.wallsAndFloor(
    colors: RoomColors,
    decor: Set<RoomDecor>,
) {
    drawRect(Brush.verticalGradient(listOf(colors.wall, colors.trim), endY = 228f), size = Size(WIDTH, 180f))
    repeat(20) { plank(20f * it, 0f, 9f, 166f, Color.White.copy(alpha = 0.08f)) }
    plank(0f, 163f, WIDTH, 15f, cream)
    drawRect(
        Brush.verticalGradient(listOf(oak, Color(0xFFFFDC98)), startY = 175f, endY = HEIGHT),
        Offset(0f, 175f),
        Size(WIDTH, 101f),
    )
    for (i in -5..5) {
        drawLine(shadow, Offset(200f + 42f * i, 175f), Offset(200f + 77f * i, HEIGHT), 1.4f)
    }
    listOf(193f, 219f, 255f).forEach { y -> plank(0f, y, WIDTH, 1f, shadow) }
    // Window casing, sill and the pool of sunlight on the floor.
    plank(14f, 20f, 110f, 86f, shadow, 16f)
    plank(17f, 18f, 104f, 82f, cream, 15f)
    drawPath(
        Path().apply {
            moveTo(24f, 93f)
            lineTo(114f, 93f)
            lineTo(275f, HEIGHT)
            lineTo(132f, HEIGHT)
            close()
        },
        Color.White.copy(alpha = 0.12f),
    )
    if (RoomDecor.RUG in decor) {
        drawOval(shadow, Offset(77f, 186f), Size(246f, 80f))
        drawOval(colors.fabric, Offset(77f, 182f), Size(246f, 80f))
        drawOval(cream, Offset(87f, 188f), Size(226f, 68f), style = Stroke(3f))
        drawOval(Color.White.copy(alpha = 0.15f), Offset(94f, 192f), Size(212f, 60f))
        listOf(107f, 293f).forEach { star(it, 222f, 8f) }
    }
}

private fun DrawScope.bed(
    fabric: Color,
    decor: Set<RoomDecor>,
) {
    drawOval(shadow, Offset(2f, 179f), Size(127f, 20f))
    plank(11f, 113f, 15f, 80f, wood, 7f)
    plank(106f, 155f, 14f, 38f, wood)
    plank(11f, 161f, 111f, 20f, wood)
    plank(11f, 160f, 111f, 16f, oak)
    plank(15f, 143f, 107f, 21f, cream, 10f)
    rotate(-16f, Offset(37f, 136f)) { plank(17f, 126f, 41f, 19f, Color.White, 9f) }
    plank(46f, 139f, 77f, 32f, fabric, 10f)
    plank(46f, 138f, 78f, 13f, Color.White.copy(alpha = 0.23f), 9f)
    plank(43f, 136f, 14f, 37f, cream, 6f)
    repeat(4) {
        drawCircle(cream, 2f, Offset(65f + 15 * it, 146f))
        drawCircle(cream, 2f, Offset(71f + 15 * it, 159f))
    }
    if (RoomDecor.BEAR in decor) {
        listOf(75f, 95f).forEach { drawCircle(wood, 6f, Offset(it, 117f)) }
        drawCircle(oak, 14f, Offset(85f, 126f))
        drawCircle(cream, 6f, Offset(85f, 131f))
        listOf(79f, 91f).forEach { drawCircle(ink, 1.5f, Offset(it, 124f)) }
        drawCircle(wood, 2f, Offset(85f, 129f))
        listOf(74f, 96f).forEach { drawCircle(oak, 5f, Offset(it, 138f)) }
    }
}

private fun DrawScope.television() {
    plank(140f, 24f, 120f, 78f, shadow, 14f)
    plank(143f, 19f, 114f, 75f, ink, 12f)
    plank(149f, 25f, 102f, 60f, Color(0xFF634CC4), 8f)
    plank(150f, 60f, 100f, 24f, Color(0xFF9374EA), 8f)
    // A little handheld controller and pixel sparks inside the TV.
    plank(174f, 42f, 52f, 21f, cream, 10f)
    listOf(184f, 216f).forEach { drawCircle(cream, 11f, Offset(it, 55f)) }
    plank(177f, 52f, 14f, 4f, ink)
    plank(182f, 47f, 4f, 14f, ink)
    drawCircle(Color(0xFFF05B70), 3f, Offset(213f, 56f))
    drawCircle(Color(0xFF369FA8), 3f, Offset(220f, 50f))
    star(162f, 44f, 6f)
    star(235f, 63f, 5f)
}

private fun DrawScope.desk(
    colors: RoomColors,
    decor: Set<RoomDecor>,
) {
    drawOval(shadow, Offset(270f, 180f), Size(129f, 18f))
    listOf(284f, 373f).forEach { plank(it, 143f, 12f, 47f, wood) }
    plank(277f, 139f, 115f, 15f, wood)
    plank(275f, 137f, 119f, 11f, oak)
    plank(351f, 151f, 34f, 28f, oak)
    plank(363f, 157f, 10f, 4f, wood)
    // Notebook with a crease and a pencil cup.
    rotate(-9f, Offset(329f, 134f)) { plank(309f, 127f, 21f, 10f, cream) }
    rotate(9f, Offset(329f, 134f)) { plank(329f, 127f, 21f, 10f, Color.White) }
    listOf(-12f, 0f, 12f).forEach { rotate(it, Offset(370f, 135f)) { plank(368f, 107f, 4f, 27f, gold) } }
    plank(360f, 118f, 20f, 19f, colors.fabric, 4f)
    if (RoomDecor.LAMP in decor) {
        plank(284f, 132f, 23f, 5f, ink)
        drawLine(ink, Offset(295f, 133f), Offset(284f, 106f), 5f)
        drawLine(ink, Offset(284f, 106f), Offset(304f, 96f), 5f)
        drawCircle(Color(0x44FFF5B0), 30f, Offset(312f, 119f))
        drawCircle(cream, 7f, Offset(311f, 107f))
        rotate(27f, Offset(308f, 102f)) { plank(296f, 94f, 24f, 13f, gold, 6f) }
    }
    plank(291f, 70f, 98f, 8f, wood)
    listOf(colors.fabric, gold, cream, colors.trim).forEachIndexed { index, color ->
        val height = 24f + (index * 7 % 15)
        plank(339f + index * 10, 70f - height, 9f, height, color)
        plank(341f + index * 10, 62f, 5f, 2f, shadow)
    }
    // Globe on a stand.
    plank(305f, 65f, 18f, 5f, oak)
    drawCircle(Color(0xFF57A9D1), 15f, Offset(314f, 51f))
    drawCircle(Color(0xFF7CD98E), 7f, Offset(308f, 46f))
    drawCircle(Color(0xFF7CD98E), 5f, Offset(320f, 57f))
}

private fun DrawScope.flowers() {
    listOf(37f, 46f, 55f).forEach { x ->
        val y = if (x == 46f) 65f else 72f
        drawLine(Color(0xFF427963), Offset(x, y), Offset(46f, 90f), 3f)
        drawCircle(Color(0xFFE36372), 6f, Offset(x, y))
        drawCircle(gold, 3f, Offset(x, y))
    }
    plank(36f, 81f, 20f, 13f, Color(0xFF367D78), 5f)
}

private fun DrawScope.fairyLights() {
    var previous = Offset.Zero
    repeat(17) { i ->
        val x = i * 25f
        val y = 2f + 0.0025f * (x % 100) * (100 - x % 100)
        val current = Offset(x, y)
        drawLine(wood, previous, current, 1.6f, StrokeCap.Round)
        drawCircle(Color(0x55FFF8A0), 9f, current)
        drawCircle(gold, 4f, current)
        drawCircle(cream, 2.5f, current)
        previous = current
    }
}

private fun DrawScope.mobile() {
    listOf(270f to 54f, 282f to 34f, 132f to 78f).forEach { (x, y) ->
        drawLine(cream, Offset(x, 0f), Offset(x, y), 1.5f)
        star(x, y, 10f)
    }
}

private fun DrawScope.star(
    x: Float,
    y: Float,
    radius: Float,
) {
    drawPath(
        Path().apply {
            moveTo(x, y - radius)
            lineTo(x + radius * 0.35f, y - radius * 0.35f)
            lineTo(x + radius, y)
            lineTo(x + radius * 0.35f, y + radius * 0.35f)
            lineTo(x, y + radius)
            lineTo(x - radius * 0.35f, y + radius * 0.35f)
            lineTo(x - radius, y)
            lineTo(x - radius * 0.35f, y - radius * 0.35f)
            close()
        },
        gold,
    )
}
