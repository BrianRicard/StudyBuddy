package com.studybuddy.core.ui.components

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.studybuddy.core.ui.R

/**
 * Keep the coach quiet while the prompt is spoken. Only scored attempts trigger
 * movement. Going back to idle between cards also re-arms consecutive cheers.
 */
@Composable
fun PracticeCompanion(
    index: Int,
    total: Int,
    isCorrect: Boolean?,
    streak: Int,
    retried: Boolean = false,
) {
    val cue = practiceCue(index, total, isCorrect, streak, retried)
    AvatarCompanionBanner(
        mood = cue.mood,
        message = if (cue.mood == CompanionMood.STREAK_FIRE) {
            stringResource(cue.message, streak)
        } else {
            stringResource(cue.message)
        },
        compact = true,
        voiceClip = cue.voiceClip,
    )
}

internal data class PracticeCue(
    val mood: CompanionMood,
    @StringRes val message: Int,
) {
    val voiceClip: String?
        get() = when (message) {
            R.string.buddy_try_again -> "buddy_try_again"
            R.string.buddy_high_five -> "buddy_high_five"
            R.string.buddy_persistence -> "buddy_persistence"
            R.string.buddy_finish -> "buddy_finish"
            else -> mood.voiceClip
        }
}

// Never accept the question or the answer here. Encouragement must not give a clue away.
internal fun practiceCue(
    index: Int,
    total: Int,
    isCorrect: Boolean?,
    streak: Int,
    retried: Boolean,
): PracticeCue {
    val last = total > 0 && index == total - 1
    return when {
        isCorrect == false -> PracticeCue(CompanionMood.ENCOURAGING, R.string.buddy_try_again)
        isCorrect == null -> {
            val prompt = when {
                index == 0 -> R.string.buddy_ready
                last -> R.string.buddy_last
                total >= 4 && index == (total + 1) / 2 -> R.string.buddy_halfway
                else -> R.string.buddy_focus
            }
            PracticeCue(CompanionMood.IDLE, prompt)
        }
        last -> PracticeCue(CompanionMood.VICTORY, R.string.buddy_finish)
        retried -> PracticeCue(CompanionMood.CHEERING, R.string.buddy_persistence)
        streak >= 3 -> PracticeCue(CompanionMood.STREAK_FIRE, R.string.companion_streak_fire)
        index % 2 == 0 -> PracticeCue(CompanionMood.CHEERING, R.string.buddy_high_five)
        else -> PracticeCue(CompanionMood.CHEERING, R.string.companion_cheering)
    }
}
