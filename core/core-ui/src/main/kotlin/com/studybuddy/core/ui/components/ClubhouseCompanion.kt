package com.studybuddy.core.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.studybuddy.core.domain.model.Profile
import com.studybuddy.core.ui.R
import com.studybuddy.core.ui.avatar.AvatarAnimator
import com.studybuddy.core.ui.sound.rememberBuddyVoice
import com.studybuddy.core.ui.theme.LocalSoundEnabled

val LocalClubhouseCompanion = staticCompositionLocalOf<ClubhouseCompanion?> { null }

/** Read-only mirror of the equipped species. Never unlocks items or changes the child's classic avatar. */
class ClubhouseCompanion internal constructor(
    private val profileId: String,
    private val createdAt: Long,
    private val selection: MutableState<String?>,
) {
    @get:DrawableRes
    val portrait: Int? get() = portraits[selection.value]

    /** Use the recorded wording even when muted. A null result keeps the lesson's original message. */
    @StringRes
    internal fun caption(clip: String?): Int? = practiceCaptions[clip]?.get(selection.value)

    /** Speak a new scored cue once. A restored result or unmuting must not replay an old answer. */
    @Composable
    internal fun Encouragement(clip: String?) {
        val species = selection.value ?: return
        key(profileId, createdAt) {
            val voice = rememberBuddyVoice()
            val enabled = LocalSoundEnabled.current
            val locale = LocalConfiguration.current.locales[0]
            val lifecycle = LocalLifecycleOwner.current.lifecycle
            var lastCue by rememberSaveable { mutableStateOf<String?>(null) }
            LaunchedEffect(clip, species, locale, enabled, voice) {
                voice.species = species
                voice.locale = locale.takeIf { enabled }
                val changed = clip != lastCue
                lastCue = clip
                if (changed && clip != null && lifecycle.currentState == Lifecycle.State.RESUMED) {
                    voice.play(species, clip, feedback = true)
                }
            }
        }
    }

    fun equip(
        owner: String,
        created: Long,
        species: String?,
    ) {
        if (profileId == owner && createdAt == created && species in portraits) {
            selection.value = species
        }
    }
}

internal fun isClubhouseSpecies(species: String): Boolean = species in portraits

// The Clubhouse sends the reading caption from its web page. Only the two
// native practice reactions have a character-specific script on Android.
private val practiceCaptions = mapOf(
    "buddy_try_again" to mapOf(
        "bunny" to R.string.buddy_try_again_bunny,
        "fox" to R.string.buddy_try_again_fox,
        "panda" to R.string.buddy_try_again_panda,
        "cat" to R.string.buddy_try_again_cat,
        "dog" to R.string.buddy_try_again_dog,
        "owl" to R.string.buddy_try_again_owl,
        "axolotl" to R.string.buddy_try_again_axolotl,
        "hero_gecko" to R.string.buddy_try_again_hero_gecko,
        "thunder_ram" to R.string.buddy_try_again_thunder_ram,
        "royal_unicorn" to R.string.buddy_try_again_royal_unicorn,
        "moon_wolf" to R.string.buddy_try_again_moon_wolf,
        "crystal_dragon" to R.string.buddy_try_again_crystal_dragon,
    ),
    "buddy_high_five" to mapOf(
        "bunny" to R.string.buddy_high_five_bunny,
        "fox" to R.string.buddy_high_five_fox,
        "panda" to R.string.buddy_high_five_panda,
        "cat" to R.string.buddy_high_five_cat,
        "dog" to R.string.buddy_high_five_dog,
        "owl" to R.string.buddy_high_five_owl,
        "axolotl" to R.string.buddy_high_five_axolotl,
        "hero_gecko" to R.string.buddy_high_five_hero_gecko,
        "thunder_ram" to R.string.buddy_high_five_thunder_ram,
        "royal_unicorn" to R.string.buddy_high_five_royal_unicorn,
        "moon_wolf" to R.string.buddy_high_five_moon_wolf,
        "crystal_dragon" to R.string.buddy_high_five_crystal_dragon,
    ),
)

private val portraits = mapOf(
    "bunny" to R.drawable.clubhouse_bunny,
    "fox" to R.drawable.clubhouse_fox,
    "cat" to R.drawable.clubhouse_cat,
    "panda" to R.drawable.clubhouse_panda,
    "dog" to R.drawable.clubhouse_dog,
    "owl" to R.drawable.clubhouse_owl,
    "axolotl" to R.drawable.clubhouse_axolotl,
    "hero_gecko" to R.drawable.clubhouse_hero_gecko,
    "thunder_ram" to R.drawable.clubhouse_thunder_ram,
    "royal_unicorn" to R.drawable.clubhouse_royal_unicorn,
    "moon_wolf" to R.drawable.clubhouse_moon_wolf,
    "crystal_dragon" to R.drawable.clubhouse_crystal_dragon,
)

@Composable
fun rememberClubhouseCompanion(profile: Profile?): ClubhouseCompanion? {
    if (profile == null) return null
    val createdAt = profile.createdAt.toEpochMilliseconds()
    return key(profile.id, createdAt) {
        val selection = rememberSaveable { mutableStateOf<String?>(null) }
        remember { ClubhouseCompanion(profile.id, createdAt, selection) }
    }
}

/** A single reaction per feedback change. The portrait rests while a child writes or listens. */
@Composable
internal fun ClubhousePortrait(
    @DrawableRes portrait: Int,
    size: Dp,
    mood: CompanionMood,
    reducedMotion: Boolean,
) {
    val reaction = remember { Animatable(1f) }
    LaunchedEffect(mood, reducedMotion) {
        if (reducedMotion || mood == CompanionMood.IDLE) {
            reaction.snapTo(1f)
        } else {
            reaction.snapTo(0f)
            reaction.animateTo(1f, tween(if (mood == CompanionMood.VICTORY) 800 else 570, easing = LinearEasing))
        }
    }
    Image(
        painter = painterResource(portrait),
        contentDescription = null,
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                val pose = AvatarAnimator.pose(0f, if (reducedMotion) 1f else reaction.value, mood, false)
                translationY = -pose.jump * this.size.height / 110f
                rotationZ = pose.tilt * 1.6f
                scaleX = 1f + pose.press
                scaleY = 1f - pose.press
            }
            .drawWithContent {
                drawContent()
                if (!reducedMotion && mood != CompanionMood.ENCOURAGING && reaction.value < 1f) {
                    val wave = AvatarAnimator.pose(0f, reaction.value, mood, false).wave
                    val unit = this.size.minDimension
                    val shine = Color(0xFFFFBE25)
                    drawFourPointSparkle(Offset(unit * 0.12f, unit * 0.39f), unit * 0.10f * wave, shine)
                    drawFourPointSparkle(Offset(unit * 0.88f, unit * 0.28f), unit * 0.09f * wave, shine)
                }
            },
    )
}
