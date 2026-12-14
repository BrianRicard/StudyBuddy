package com.studybuddy.core.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.studybuddy.core.domain.model.AvatarConfig
import com.studybuddy.core.ui.animation.isReducedMotionEnabled
import com.studybuddy.core.ui.theme.CorrectGreen
import com.studybuddy.core.ui.theme.LocalAvatarConfig
import com.studybuddy.core.ui.theme.PointsGold
import com.studybuddy.core.ui.theme.StreakOrange
import com.studybuddy.core.ui.theme.StudyBuddyTheme

/**
 * Emotional reaction of the child's dressed-up avatar companion during study sessions.
 */
enum class CompanionMood(val voiceClip: String? = null) {
    IDLE,
    CHEERING("companion_cheering"),
    STREAK_FIRE("companion_streak_fire"),
    ENCOURAGING("companion_encouraging"),
    VICTORY("companion_victory"),
}

/**
 * Compact living avatar buddy strip that reacts to the child's live progress with
 * mood-tinted framing, gentle motion (respecting reduced-motion accessibility), and
 * an encouraging speech bubble. Uses the Clubhouse portrait when available,
 * otherwise the classic avatar from [LocalAvatarConfig].
 */
@Composable
fun AvatarCompanionBanner(
    mood: CompanionMood,
    message: String,
    modifier: Modifier = Modifier,
    config: AvatarConfig = LocalAvatarConfig.current,
    compact: Boolean = false,
    voiceClip: String? = mood.voiceClip,
) {
    val reducedMotion = isReducedMotionEnabled()
    val companion = LocalClubhouseCompanion.current
    val portrait = companion?.portrait
    val caption = companion?.caption(voiceClip)
    companion?.Encouragement(voiceClip)
    // Leave room for longer translated cues in the tablet's narrow dictée pane.
    val showBadge = !compact || portrait == null
    val accentColor by animateColorAsState(
        targetValue = when (mood) {
            CompanionMood.IDLE -> MaterialTheme.colorScheme.primary
            CompanionMood.CHEERING -> CorrectGreen
            CompanionMood.STREAK_FIRE -> StreakOrange
            CompanionMood.ENCOURAGING -> MaterialTheme.colorScheme.secondary
            CompanionMood.VICTORY -> PointsGold
        },
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 250),
        label = "companionAccent",
    )

    val moodBadge = when (mood) {
        CompanionMood.IDLE -> "✨"
        CompanionMood.CHEERING -> "🌟"
        CompanionMood.STREAK_FIRE -> "🔥"
        CompanionMood.ENCOURAGING -> "💪"
        CompanionMood.VICTORY -> "🏆"
    }

    val avatarSize = if (compact) 48.dp else 58.dp
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = accentColor.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = if (compact) 6.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(avatarSize + 6.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)),
                contentAlignment = Alignment.Center,
            ) {
                if (portrait != null) {
                    ClubhousePortrait(portrait, avatarSize, mood, reducedMotion)
                } else {
                    AvatarComposite(
                        config = config,
                        size = avatarSize,
                        showGroundShadow = false,
                        mood = mood,
                    )
                }
            }
            Text(
                text = if (caption != null) stringResource(caption) else message,
                style = if (compact) {
                    MaterialTheme.typography.bodyMedium
                } else {
                    MaterialTheme.typography.titleSmall
                },
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = if (showBadge) 2 else 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (showBadge) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = accentColor.copy(alpha = 0.16f),
                ) {
                    Text(
                        text = moodBadge,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AvatarCompanionBannerPreview() {
    StudyBuddyTheme {
        AvatarCompanionBanner(
            mood = CompanionMood.STREAK_FIRE,
            message = "Unstoppable streak! Keep it up!",
            modifier = Modifier.padding(16.dp),
        )
    }
}
