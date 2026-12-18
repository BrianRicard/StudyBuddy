package com.studybuddy.core.ui.ocr

internal data class WordBox(val text: String, val left: Int, val right: Int, val height: Int)

/** Recover wide column gaps that ML Kit collapses into ordinary spaces. */
internal fun joinCells(boxes: List<WordBox>): String = buildString {
    boxes.forEachIndexed { index, box ->
        if (index > 0) {
            val previous = boxes[index - 1]
            val gap = box.left - previous.right
            append(if (gap > maxOf(previous.height, box.height)) '\t' else ' ')
        }
        append(box.text)
    }
}

internal data class DicteeScan(val words: List<String>, val confidence: Float) {
    // A few false positives on a sideways page should not prevent a second pass.
    val isReadable: Boolean get() = words.size >= 4 && confidence >= 0.7f
    val score: Float get() = words.sumOf { it.length.coerceAtMost(12) } * (confidence + 0.1f)
}
