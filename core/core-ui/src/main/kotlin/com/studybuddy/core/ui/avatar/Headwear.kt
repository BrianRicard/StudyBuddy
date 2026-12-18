package com.studybuddy.core.ui.avatar

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate

/**
 * Every design rests on the same crown line at (100, 60). Bounds include outline and trim.
 * The rear brim is drawn behind ears, the front brim sits against the forehead.
 */
internal enum class Headwear(
    val itemId: String,
    val top: Float,
    val width: Float,
    val bottom: Float = 76f,
) {
    TOP("hat_tophat", 3f, 102f),
    PARTY("hat_party", -5f, 68f),
    CAP("hat_cap", 18f, 122f),
    BEANIE("hat_beanie", 5f, 116f),
    CAT("hat_cat_ears", 6f, 120f),
    BERET("hat_beret", 16f, 112f),
    FLOWERS("hat_flower", 27f, 126f),
    PHONES("hat_headphones", 28f, 150f, 117f),
    CROWN("hat_crown", 5f, 98f),
    EXPLORER("hat_explorer", 14f, 146f),
    TIARA("hat_tiara", 18f, 100f),
    GRADUATION("hat_graduation", 7f, 142f, 89f),
    WIZARD("hat_wizard", -7f, 140f),
    MAPLE("hat_maple_crown", 12f, 122f),
    CHEF("hat_chef", 2f, 104f),
    ;

    companion object {
        val socket = Offset(100f, 60f)
        fun resolve(
            itemId: String,
            bodyId: String,
        ): Headwear? = entries.firstOrNull { it.itemId == itemId } ?: CHEF.takeIf { bodyId == "chef_raccoon" }
    }
}

private val grape = Color(0xFF6548AE)
private val violet = Color(0xFF9070EE)
private val blue = Color(0xFF408BEF)
private val red = Color(0xFFEF4A63)
private val sky = Color(0xFF73DDF3)

internal fun DrawScope.hatBack(hat: Headwear?) {
    when (hat) {
        Headwear.WIZARD -> oval(100f, 56f, 67f, 13f, grape, ink)
        Headwear.EXPLORER -> oval(100f, 56f, 70f, 13f, Color(0xFFD98A41), ink)
        Headwear.TOP -> oval(100f, 56f, 48f, 11f, grape, ink)
        Headwear.PHONES -> {
            shape(
                "M34 91 C34 10 166 10 166 91 L156 91 C156 24 44 24 44 91 Z",
                teal,
            )
            mark("M47 60 Q67 31 109 34", gleam)
        }
        else -> Unit
    }
}

internal fun DrawScope.hatFront(hat: Headwear?) {
    when (hat) {
        Headwear.TOP -> {
            shape("M65 13 Q100 0 135 13 L129 60 Q100 66 71 60 Z", grape)
            oval(100f, 13f, 35f, 7f, violet, ink)
            patch("M73 20 L83 21 L85 45 L76 45 Z", gleam)
            shape("M69 43 Q100 37 131 43 L130 56 L70 56 Z", red)
            shape("M52 56 Q100 46 148 56 Q153 72 100 66 Q47 72 52 56 Z", grape)
            badge(118f, 47f, 10f)
        }
        Headwear.WIZARD -> {
            shape("M55 57 Q69 26 98 1 Q107 -9 132 19 L112 18 L144 57 Z", violet)
            patch("M96 6 L117 52 L139 53 L110 16 L125 17 Q107 -5 96 6", shade)
            shape("M59 45 Q100 35 137 45 L144 57 L56 57 Z", gold)
            shape("M33 56 Q100 45 167 56 Q169 68 100 66 Q31 68 33 56 Z", violet)
            badge(91f, 26f, 9f)
            badge(116f, 46f, 10f, Color(0xFF6EECDC))
        }
        Headwear.PARTY -> {
            shape("M69 60 L100 5 L131 60 Q100 69 69 60", coral)
            patch("M81 42 L90 26 L113 31 L120 44 Z M74 54 L124 52 L128 59 Q100 67 72 59 Z", gold)
            oval(100f, 5f, 8f, 8f, sky, ink)
            badge(101f, 39f, 9f, Color.White)
        }
        Headwear.CAP -> {
            shape("M48 59 C49 7 151 7 152 59 Z", blue)
            patch("M106 24 Q139 34 132 56 L150 56 Q150 31 106 24", shade)
            mark("M98 24 Q74 29 73 54 M102 24 Q126 29 127 54", shade)
            oval(100f, 23f, 7f, 3f, sky, ink)
            shape("M48 56 Q100 47 152 56 Q171 75 136 71 Q100 65 64 71 Q29 75 48 56", blue)
            mark("M50 61 Q100 54 150 61", gleam)
            badge(100f, 38f, 11f, Color.White)
        }
        Headwear.BEANIE -> {
            oval(100f, 18f, 11f, 11f, cream, ink)
            shape("M48 58 C50 11 150 11 152 58 Z", red)
            mark("M77 34 Q70 42 69 55 M93 30 L89 53 M107 30 L111 53 M123 34 Q130 42 131 55", coral)
            shape("M48 52 Q100 41 152 52 Q161 57 153 70 Q100 62 47 70 Q39 57 48 52", coral)
            badge(127f, 58f, 8f)
        }
        Headwear.BERET -> {
            shape("M62 63 C3 30 138 3 150 43 Q151 53 134 61 Q100 56 62 63", red)
            patch("M49 49 Q90 67 147 37 Q155 52 136 59 L62 61 Z", shade)
            mark("M64 41 Q78 31 97 29", gleam)
            mark("M103 25 L109 18")
            badge(126f, 44f, 11f)
        }
        Headwear.EXPLORER -> {
            shape("M48 57 L65 22 Q70 15 100 23 Q130 15 135 22 L152 57 Z", Color(0xFFFBC977))
            shape("M54 44 Q100 37 146 44 L151 56 L49 56 Z", teal)
            shape("M30 56 Q100 45 170 56 Q162 75 100 65 Q38 75 30 56", Color(0xFFFFDF90))
            badge(78f, 46f, 10f)
        }
        Headwear.CHEF -> {
            shape("M66 57 C33 48 54 5 77 20 C84 -2 116 -2 123 20 C146 5 167 48 134 57 Z", Color.White)
            mark("M74 40 L78 53 M126 40 L122 53", Color(0xFFCBC9E1))
            shape("M66 48 Q100 43 134 48 L134 63 Q100 58 66 63 Z", cream)
        }
        Headwear.GRADUATION -> {
            shape("M62 34 H138 V63 Q100 55 62 63 Z", grape)
            shape("M32 29 L100 10 L168 29 L100 48 Z", violet)
            mark("M100 29 L151 33 L151 71", gold)
            oval(151f, 77f, 5f, 9f, gold, ink)
            oval(100f, 29f, 6f, 4f, gold, ink)
        }
        Headwear.CAT -> {
            for (side in listOf(-1f, 1f)) {
                scale(side, 1f, pivot = Headwear.socket) {
                    shape("M48 69 L43 13 Q42 4 51 11 L91 51 Z", grape)
                    patch("M54 55 L51 21 L79 45 Z", coral)
                }
            }
            mark("M47 68 Q100 33 153 68", grape)
        }
        Headwear.PHONES -> {
            for (x in listOf(41f, 159f)) {
                oval(x, 92f, 14f, 23f, teal, ink)
                oval(x, 92f, 9f, 16f, gold, ink)
                oval(x - 2, 86f, 3f, 5f, gleam)
            }
        }
        Headwear.FLOWERS -> wreath()
        Headwear.CROWN, Headwear.TIARA, Headwear.MAPLE -> coronet(hat)
        null -> Unit
    }
}

private fun DrawScope.wreath() {
    for (i in -2..2) {
        translate(100f + 23f * i, 45f + 3f * i * i) {
            for (petal in 0..4) {
                rotate(petal * 72f, Offset.Zero) {
                    oval(0f, -9f, 5f, 6f, if (i % 2 == 0) coral else cream, ink)
                }
            }
            oval(0f, 0f, 6f, 6f, gold, ink)
        }
    }
}

private fun DrawScope.coronet(hat: Headwear) {
    when (hat) {
        Headwear.TIARA -> shape("M53 35 L80 45 L100 21 L120 45 L147 35 L139 62 Q100 57 61 62 Z", sky)
        Headwear.MAPLE -> shape(
            "M53 62 L42 37 L64 42 L74 24 L86 34 L100 15 L114 34 L126 24 L136 42 L158 37 L147 62 Z",
            red,
        )
        else -> {
            shape("M62 59 L57 20 L83 37 L100 11 L117 37 L143 20 L138 59 Z", gold)
            for (x in listOf(57f, 100f, 143f)) {
                oval(x, if (x == 100f) 11f else 20f, 4.5f, 4.5f, gold, ink)
            }
        }
    }
    shape("M58 54 Q100 46 142 54 L142 64 Q100 59 58 64 Z", gold)
    if (hat == Headwear.MAPLE) {
        patch("M100 29 L108 44 L116 42 L112 53 L115 56 L101 55 L100 61 L99 55 L85 56 L88 53 L84 42 L92 44 Z", cream)
    } else {
        shape("M100 34 L109 45 L100 57 L91 45 Z", if (hat == Headwear.TIARA) violet else red)
        oval(98f, 42f, 2f, 3f, gleam)
    }
}
