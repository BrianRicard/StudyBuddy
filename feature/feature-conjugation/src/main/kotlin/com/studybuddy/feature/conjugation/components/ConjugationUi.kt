package com.studybuddy.feature.conjugation.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.studybuddy.core.domain.model.conjugation.ConjugationStep
import com.studybuddy.core.domain.model.conjugation.ConjugationTense
import com.studybuddy.core.domain.model.conjugation.QuestChapter
import com.studybuddy.core.ui.R as CoreUiR
import com.studybuddy.core.ui.components.CharacterPreview

/** Localized label for a Verb Quest chapter tab. */
@StringRes
fun chapterLabelRes(chapter: QuestChapter): Int = when (chapter) {
    QuestChapter.CHAPTER_1_PRESENT -> CoreUiR.string.conjugation_chapter_1
    QuestChapter.CHAPTER_2_EXPLORER -> CoreUiR.string.conjugation_chapter_2
    QuestChapter.CHAPTER_3_CHAMPION -> CoreUiR.string.conjugation_chapter_3
}

/** Title of a quest stage, keyed by its order on the path. */
@StringRes
fun stageTitleRes(order: Int): Int = when (order) {
    1 -> CoreUiR.string.conjugation_stage_title_1
    2 -> CoreUiR.string.conjugation_stage_title_2
    3 -> CoreUiR.string.conjugation_stage_title_3
    4 -> CoreUiR.string.conjugation_stage_title_4
    5 -> CoreUiR.string.conjugation_stage_title_5
    6 -> CoreUiR.string.conjugation_stage_title_6
    7 -> CoreUiR.string.conjugation_stage_title_7
    8 -> CoreUiR.string.conjugation_stage_title_8
    9 -> CoreUiR.string.conjugation_stage_title_9
    10 -> CoreUiR.string.conjugation_stage_title_10
    11 -> CoreUiR.string.conjugation_stage_title_11
    12 -> CoreUiR.string.conjugation_stage_title_12
    13 -> CoreUiR.string.conjugation_stage_title_13
    14 -> CoreUiR.string.conjugation_stage_title_14
    15 -> CoreUiR.string.conjugation_stage_title_15
    16 -> CoreUiR.string.conjugation_stage_title_16
    17 -> CoreUiR.string.conjugation_stage_title_17
    else -> CoreUiR.string.conjugation_stage_title_18
}

/** Story beat shown when a quest stage is opened. */
@StringRes
fun stageStoryRes(order: Int): Int = when (order) {
    1 -> CoreUiR.string.conjugation_stage_story_1
    2 -> CoreUiR.string.conjugation_stage_story_2
    3 -> CoreUiR.string.conjugation_stage_story_3
    4 -> CoreUiR.string.conjugation_stage_story_4
    5 -> CoreUiR.string.conjugation_stage_story_5
    6 -> CoreUiR.string.conjugation_stage_story_6
    7 -> CoreUiR.string.conjugation_stage_story_7
    8 -> CoreUiR.string.conjugation_stage_story_8
    9 -> CoreUiR.string.conjugation_stage_story_9
    10 -> CoreUiR.string.conjugation_stage_story_10
    11 -> CoreUiR.string.conjugation_stage_story_11
    12 -> CoreUiR.string.conjugation_stage_story_12
    13 -> CoreUiR.string.conjugation_stage_story_13
    14 -> CoreUiR.string.conjugation_stage_story_14
    15 -> CoreUiR.string.conjugation_stage_story_15
    16 -> CoreUiR.string.conjugation_stage_story_16
    17 -> CoreUiR.string.conjugation_stage_story_17
    else -> CoreUiR.string.conjugation_stage_story_18
}

/** Short label of a step chip on the path. */
@StringRes
fun stepLabelRes(step: ConjugationStep): Int = when (step) {
    ConjugationStep.LEARN -> CoreUiR.string.conjugation_step_learn
    ConjugationStep.WRITE -> CoreUiR.string.conjugation_step_write
    ConjugationStep.SPEAK -> CoreUiR.string.conjugation_step_speak
    ConjugationStep.BATTLE -> CoreUiR.string.conjugation_step_battle
    ConjugationStep.BOSS -> CoreUiR.string.conjugation_step_boss
}

/** Compact tense pill shown in Learn, Write, Speak, Battle, and Boss headers. */
@Composable
fun TenseBadge(
    tense: ConjugationTense,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = modifier,
    ) {
        Text(
            text = tense.displayName,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
        )
    }
}

/**
 * A quest creature (friend or boss). Delegates to [CharacterPreview] so every
 * character renders exactly as it does in the closet and shop.
 */
@Composable
fun QuestCreature(
    characterId: String,
    modifier: Modifier = Modifier,
    size: Dp = 120.dp,
) {
    CharacterPreview(
        characterId = characterId,
        modifier = modifier,
        size = size,
    )
}

/** "3 / 6" style progress header used by the in-stage game screens. */
@Composable
fun StepProgressBar(
    current: Int,
    total: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        LinearProgressIndicator(
            progress = { if (total == 0) 0f else current.toFloat() / total },
            modifier = Modifier
                .weight(1f)
                .height(10.dp),
        )
        Text(
            text = "$current / $total",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
