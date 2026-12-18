package com.studybuddy.core.ui.avatar

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate

internal enum class CharacterRig(val bodyId: String, val fur: Color, val markings: Color) {
    BUNNY("bunny", cream, Color(0xFFFFC8C1)),
    FOX("fox", Color(0xFFFF9447), Color(0xFF623435)),
    DOG("dog", Color(0xFFFFD288), Color(0xFFB56646)),
    SQUIRREL("squirrel", Color(0xFFE78655), Color(0xFF914247)),
    CAT("cat", Color(0xFFB6A8E9), Color(0xFF7864A5)),
    CHEF("chef_raccoon", Color(0xFFACB8CD), Color(0xFF4C465F)),
    ;

    companion object {
        fun find(id: String): CharacterRig? = entries.firstOrNull { it.bodyId == id }
    }
}

private val sides = listOf(-1f, 1f)
private val neck = Offset(100f, 133f)
private val blush = Color(0xCCFF8995)

/**
 * Illustrated in a 200-unit local square. Head and body are distinct parent transforms.
 * Accessories are drawn inside the relevant transform, including during a step or nod.
 */
internal fun DrawScope.drawCharacter(
    rig: CharacterRig,
    hat: Headwear?,
    pose: Pose,
    hasOutfit: Boolean,
    drawFaceItem: DrawScope.() -> Unit,
    drawNeckItem: DrawScope.() -> Unit,
) {
    rotate(5f * pose.swing + 10f * pose.step, Offset(117f, 167f)) {
        tail(rig)
    }
    torso(rig, pose)
    if (!hasOutfit) {
        shape("M69 129 Q100 136 131 129 Q128 145 104 157 Q100 159 96 157 Q72 145 69 129", teal)
        patch("M72 133 H128 Q124 142 100 148 Q76 142 72 133", shade)
        badge(100f, 149f, 8f)
    }
    translate(0f, -pose.breath * 1.8f) {
        rotate(pose.tilt, neck) {
            hatBack(hat)
            val replacesEars = hat == Headwear.CAT &&
                (rig == CharacterRig.CAT || rig == CharacterRig.FOX)
            if (!replacesEars) {
                for (side in sides) {
                    scale(side, 1f, pivot = neck) {
                        rotate(side * (3f * pose.swing + 5f * pose.wave), Offset(67f, 64f)) {
                            ear(rig)
                        }
                    }
                }
            }
            head(rig)
            expression(rig, pose)
            drawFaceItem()
            hatFront(hat)
        }
    }
    drawNeckItem()
}

private fun DrawScope.tail(rig: CharacterRig) {
    when (rig) {
        CharacterRig.BUNNY -> oval(134f, 166f, 14f, 13f, Color.White, ink)
        CharacterRig.FOX -> {
            shape("M117 161 Q147 158 161 126 Q165 117 172 122 C204 167 156 194 118 175 Z", rig.fur)
            patch(
                "M154 141 Q162 130 165 124 Q169 120 172 126 Q181 140 180 151 L173 145 L172 153 L163 143 L162 150 Z",
                cream,
            )
            patch("M134 171 Q168 172 180 145 Q181 185 134 178 Z", shade)
        }
        CharacterRig.CAT -> {
            shape(
                "M123 163 Q165 178 155 139 C149 112 192 114 180 137 Q176 141 169 136 C181 177 147 189 123 176 Z",
                rig.fur,
            )
            mark("M158 146 L169 143 M157 153 L168 152", rig.markings)
        }
        CharacterRig.SQUIRREL -> {
            shape("M125 171 Q147 155 133 131 C99 77 189 64 183 114 Q182 128 169 132 Q191 185 125 177 Z", rig.fur)
            mark("M169 132 C142 143 135 103 158 107 Q169 109 165 117", rig.markings)
            mark("M147 92 Q167 84 176 103", gleam)
            patch("M150 164 Q172 157 167 133 Q182 161 157 173 Q145 177 134 174 Z", shade)
        }
        CharacterRig.CHEF -> {
            shape("M122 161 Q148 160 158 135 C176 104 206 152 152 175 Q139 181 122 175 Z", rig.fur)
            patch(
                "M158 139 Q163 124 173 128 C181 132 184 144 179 150 Z M150 151 L166 165 L157 171 L143 156 Z",
                rig.markings,
            )
        }
        CharacterRig.DOG -> {
            shape("M123 169 Q139 158 147 139 C154 123 183 150 153 170 Q146 176 126 176 Z", rig.fur)
            patch("M144 149 Q151 125 162 145 L162 154 Z", cream)
        }
    }
}

private fun DrawScope.torso(
    rig: CharacterRig,
    pose: Pose,
) {
    val belly = if (rig == CharacterRig.CHEF) Color.White else cream
    shape("M74 125 C55 155 62 183 100 182 C138 183 145 155 126 125 Z", rig.fur)
    oval(100f, 157f, 23f, 22f, belly)
    patch("M66 158 Q98 183 134 157 Q127 181 100 180 Q71 181 66 158", shade)
    if (rig == CharacterRig.CHEF) {
        for (x in listOf(93f, 107f)) oval(x, 164f, 2.4f, 2.4f, rig.markings)
    }
    for (side in sides) {
        scale(side, 1f, pivot = neck) {
            translate(0f, -maxOf(0f, side * pose.step) * 9f) {
                rotate(side * 14 * pose.step - 10f, Offset(77f, 172f)) {
                    oval(77f, 175f, 15f, 10f, belly, ink)
                    patch("M64 175 Q78 183 90 174 Q89 184 77 183 Q66 183 64 175", shade)
                }
            }
            val lift = if (side < 0) pose.wave * 110f else pose.wave * 42f
            rotate(21f + lift + 25f * pose.step * side, Offset(69f, 138f)) {
                oval(69f, 150f, 10f, 17f, rig.fur, ink)
                patch("M61 153 Q68 160 77 153 Q77 165 69 165 Q61 165 61 153", belly)
            }
        }
    }
}

private fun DrawScope.ear(rig: CharacterRig) {
    when (rig) {
        CharacterRig.BUNNY -> {
            shape("M55 73 C34 43 33 11 48 7 C67 1 80 29 84 64 Z", rig.fur)
            patch("M59 63 C47 42 42 19 51 17 C62 15 70 39 73 60 Z", coral)
            mark("M49 25 Q51 20 54 22", gleam)
        }
        CharacterRig.FOX, CharacterRig.CAT -> {
            shape("M46 81 Q33 23 43 20 Q51 16 91 55 Z", rig.fur)
            if (rig == CharacterRig.FOX) {
                patch("M40 42 Q38 21 45 21 Q52 21 67 36 L55 32 L57 40 L47 36 Z", rig.markings)
            }
            patch("M51 69 Q44 38 50 37 Q55 36 76 58 Z", if (rig == CharacterRig.CAT) coral else cream)
        }
        CharacterRig.DOG -> {
            shape("M78 61 C45 21 9 93 32 112 Q42 123 63 96 Z", rig.markings)
            mark("M32 81 Q34 67 44 61", gleam)
            patch("M28 96 Q36 113 49 98 L43 114 Q28 118 28 96", shade)
        }
        CharacterRig.SQUIRREL, CharacterRig.CHEF -> {
            oval(55f, 54f, 20f, 22f, rig.fur, ink)
            oval(55f, 54f, 13f, 15f, rig.markings)
            oval(53f, 56f, 7f, 9f, coral)
        }
    }
}

private fun DrawScope.head(rig: CharacterRig) {
    val silhouette = if (rig == CharacterRig.FOX) {
        "M100 48 C59 48 51 70 45 98 L34 106 L44 108 L38 115 Q65 142 100 142 " +
            "Q135 142 162 115 L156 108 L166 106 L155 98 C149 70 141 48 100 48"
    } else {
        "M100 48 C59 48 44 72 42 99 C40 130 62 142 100 142 C138 142 160 130 158 99 C156 72 141 48 100 48"
    }
    shape(silhouette, rig.fur)
    when (rig) {
        CharacterRig.FOX -> {
            patch(
                "M42 115 L52 107 Q74 100 100 111 Q126 100 148 107 L158 115 Q135 140 100 140 Q65 140 42 115",
                cream,
            )
        }
        CharacterRig.CHEF -> {
            patch("M45 104 Q55 68 100 90 Q145 68 155 104 Q147 128 100 108 Q53 128 45 104", rig.markings)
            patch("M47 112 Q100 137 153 112 Q146 141 100 140 Q54 141 47 112", cream)
        }
        CharacterRig.DOG -> oval(72f, 89f, 22f, 25f, rig.markings)
        CharacterRig.CAT -> {
            patch("M79 54 L88 52 Q91 80 79 54 M94 50 H106 Q100 85 94 50 M112 52 L121 54 Q109 80 112 52", rig.markings)
            for (side in sides) {
                scale(side, 1f, pivot = neck) {
                    mark("M56 110 L33 105 M55 116 L36 120")
                }
            }
        }
        CharacterRig.SQUIRREL -> {
            patch("M46 108 Q71 102 100 113 Q129 102 154 108 Q148 141 100 140 Q52 141 46 108", cream)
        }
        CharacterRig.BUNNY -> Unit
    }
    patch("M52 124 Q133 153 155 89 Q166 140 100 140 Q67 140 52 124", shade)
    mark("M59 76 Q64 68 70 66", gleam)
}

private fun DrawScope.expression(
    rig: CharacterRig,
    pose: Pose,
) {
    if (rig != CharacterRig.BUNNY) {
        oval(100f, 113f, 18f, 12f, cream)
    }
    for (side in sides) {
        oval(100f + side * 34f, 110f, 8f, 4.5f, blush)
        val eyeX = 100f + side * 22f
        val eyeY = 96f - pose.glance
        if (pose.happy) {
            translate(eyeX, eyeY) { mark("M-7 2 Q0 -10 7 2") }
        } else {
            scale(1f, 1f - 0.92f * pose.blink, Offset(eyeX, eyeY)) {
                oval(eyeX, eyeY, 8f, 11f, ink)
                oval(eyeX, eyeY + 5f, 5.8f, 4.2f, Color(0xFF8B5050))
                oval(eyeX - 2f, eyeY - 4f, 3f, 3.5f, Color.White)
                oval(eyeX + 3f, eyeY + 3f, 1.8f, 1.8f, Color.White)
            }
        }
    }
    oval(100f, 106f, 5f, 3.4f, ink)
    oval(99f, 105f, 1.8f, 1f, gleam)
    if (pose.happy) {
        shape("M91 112 Q100 115 109 112 Q108 125 100 125 Q92 125 91 112", ink)
        oval(100f, 121f, 5f, 3f, coral)
    } else {
        mark("M100 108 V111 M91 112 Q96 118 100 111 Q104 118 109 112")
    }
    if (rig == CharacterRig.SQUIRREL) {
        shape("M96 115 V120 H104 V115 L100 112 Z", Color.White)
    }
}
