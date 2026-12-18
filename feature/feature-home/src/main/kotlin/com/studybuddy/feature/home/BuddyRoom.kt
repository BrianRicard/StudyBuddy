package com.studybuddy.feature.home

import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.studybuddy.core.ui.R as CoreUiR
import com.studybuddy.core.ui.animation.isReducedMotionEnabled
import com.studybuddy.core.ui.components.AvatarComposite
import com.studybuddy.core.ui.components.AvatarEffectLayer
import com.studybuddy.core.ui.components.AvatarTitleBadge
import com.studybuddy.core.ui.sound.SoundCue
import com.studybuddy.core.ui.sound.SoundEffectPlayer
import com.studybuddy.core.ui.theme.LocalSelectedEffect
import kotlin.math.roundToInt

internal enum class Furniture(
    @StringRes val sign: Int,
    @StringRes val description: Int,
    val destination: Offset,
    val bounds: Rect,
) {
    BED(R.string.room_read, R.string.room_bed, Offset(0.26f, 0.79f), Rect(0.01f, 0.39f, 0.33f, 0.84f)),
    TV(R.string.room_games, R.string.room_tv, Offset(0.50f, 0.69f), Rect(0.34f, 0.02f, 0.66f, 0.41f)),
    DESK(R.string.room_math, R.string.room_desk, Offset(0.74f, 0.79f), Rect(0.67f, 0.39f, 0.99f, 0.84f)),
}

internal data class Walk(
    val destination: Offset,
    val furniture: Furniture? = null,
    val skip: Boolean = false,
) {
    companion object {
        fun toFurniture(
            item: Furniture,
            current: Walk?,
        ) = Walk(item.destination, item, current?.furniture == item)

        fun fromBackground(
            tap: Offset,
            current: Walk?,
        ): Walk {
            val item = Furniture.entries.firstOrNull { tap in it.bounds }
            return if (item == null) acrossFloor(tap) else toFurniture(item, current)
        }

        // Feet stay on the floor. Leave space for the widest accessories on either side.
        fun acrossFloor(tap: Offset) = Walk(Offset(tap.x.coerceIn(0.2f, 0.8f), tap.y.coerceIn(0.71f, 0.94f)))
    }
}

@Composable
internal fun BuddyRoom(
    state: HomeState,
    onIntent: (HomeIntent) -> Unit,
) {
    key(state.profileId) {
        var decorating by rememberSaveable { mutableStateOf(false) }
        var choosingGame by rememberSaveable { mutableStateOf(false) }
        Surface(shape = RoundedCornerShape(24.dp), shadowElevation = 2.dp) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = stringResource(state.greetingResId),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = state.profileName.ifBlank { stringResource(CoreUiR.string.home_brand_title) },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    AvatarTitleBadge(
                        titleId = state.avatarConfig.equippedTitle,
                        modifier = Modifier.widthIn(max = 120.dp),
                        compact = true,
                    )
                }
                PlaySpace(
                    state = state,
                    onIntent = onIntent,
                    covered = decorating || choosingGame || state.showProfileSwitcher,
                    onGames = { choosingGame = true },
                )
                Text(
                    text = stringResource(R.string.room_walk_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 6.dp),
                )
                Row(modifier = Modifier.fillMaxWidth()) {
                    RoomButton(CoreUiR.string.home_style_avatar, Icons.Rounded.Checkroom, Modifier.weight(1f)) {
                        onIntent(HomeIntent.NavigateToAvatar)
                    }
                    RoomButton(R.string.room_decorate, Icons.Rounded.Palette, Modifier.weight(1f)) {
                        decorating = true
                    }
                    RoomButton(CoreUiR.string.nav_shop, Icons.Rounded.Storefront, Modifier.weight(1f)) {
                        onIntent(HomeIntent.NavigateToRewards)
                    }
                }
            }
        }

        if (decorating) {
            RoomDialog(R.string.room_decorate, onDismiss = { decorating = false }) {
                RoomIllustration(state.roomDecor, Modifier.fillMaxWidth().aspectRatio(ROOM_RATIO))
                Text(
                    text = stringResource(R.string.room_progress, state.lifetimeStars),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
                RoomDecor.entries.forEach { item ->
                    DecorRow(item, state, onIntent)
                }
            }
        }
        if (choosingGame) {
            RoomDialog(CoreUiR.string.home_pick_a_game, onDismiss = { choosingGame = false }) {
                GameGrid(onIntent = {
                    choosingGame = false
                    onIntent(it)
                })
            }
        }
    }
}

@Composable
private fun PlaySpace(
    state: HomeState,
    onIntent: (HomeIntent) -> Unit,
    covered: Boolean,
    onGames: () -> Unit,
) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val reducedMotion = isReducedMotionEnabled()
    val position = remember { Animatable(Offset(0.5f, 0.90f), Offset.VectorConverter) }
    var walk by remember { mutableStateOf<Walk?>(null) }
    // Replacing the destination cancels the old navigation as well as the movement.
    LaunchedEffect(walk, reducedMotion, covered) {
        val trip = walk ?: return@LaunchedEffect
        if (covered) {
            walk = null
            return@LaunchedEffect
        }
        if (reducedMotion || trip.skip) {
            position.snapTo(trip.destination)
        } else {
            position.animateTo(trip.destination, tween(durationMillis = 540))
        }
        walk = null
        // A direct shortcut may already have navigated away while Buddy was walking.
        if (!lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) return@LaunchedEffect
        when (trip.furniture) {
            Furniture.BED -> onIntent(HomeIntent.NavigateToReading)
            Furniture.DESK -> onIntent(HomeIntent.NavigateToMath)
            Furniture.TV -> onGames()
            null -> Unit
        }
    }

    BoxWithConstraints(
        Modifier.fillMaxWidth().aspectRatio(ROOM_RATIO).clip(RoundedCornerShape(16.dp))
            .pointerInput(Unit) {
                detectTapGestures { point ->
                    SoundEffectPlayer.play(SoundCue.TAP)
                    // The buddy and visible signs consume their own taps before the room background.
                    walk = Walk.fromBackground(Offset(point.x / size.width, point.y / size.height), walk)
                }
            },
    ) {
        RoomIllustration(state.roomDecor, Modifier.matchParentSize())
        val width = maxWidth
        val height = maxHeight
        val avatarSize = width * 0.39f
        val styleLabel = stringResource(if (walk != null) R.string.room_skip else CoreUiR.string.home_style_avatar)
        Box(
            Modifier.offset {
                val feet = position.value
                IntOffset(
                    (width.toPx() * feet.x - avatarSize.toPx() / 2).roundToInt(),
                    (height.toPx() * feet.y - avatarSize.toPx() * 0.91f).roundToInt(),
                )
            }.size(avatarSize).clickable(onClickLabel = styleLabel, role = Role.Button) {
                SoundEffectPlayer.play(SoundCue.TAP)
                if (walk != null) walk = walk?.copy(skip = true) else onIntent(HomeIntent.NavigateToAvatar)
            },
        ) {
            AvatarEffectLayer(LocalSelectedEffect.current, Modifier.matchParentSize())
            AvatarComposite(
                config = state.avatarConfig,
                size = avatarSize,
                walking = walk != null && !reducedMotion,
            )
        }
        Furniture.entries.forEach { item ->
            val bounds = item.bounds
            val active = walk?.furniture == item
            val description = stringResource(if (active) R.string.room_skip else item.description)
            Box(
                modifier = Modifier
                    .offset(width * bounds.left, height * bounds.top)
                    .size(width * bounds.width, height * bounds.height),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Surface(
                    color = if (active) Color(0xFFFFD15C) else Color(0xFFFFFBEE),
                    shape = CircleShape,
                    shadowElevation = 2.dp,
                    modifier = Modifier.padding(bottom = 3.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClickLabel = description) {
                            SoundEffectPlayer.play(SoundCue.TAP)
                            walk = Walk.toFurniture(item, walk)
                        },
                ) {
                    Text(
                        text = stringResource(item.sign),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF383052),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun RoomButton(
    @StringRes label: Int,
    icon: ImageVector,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier.clickable(role = Role.Button) {
            SoundEffectPlayer.play(SoundCue.TAP)
            onClick()
        }.padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
        Text(stringResource(label), style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
    }
}

@Composable
private fun RoomDialog(
    @StringRes title: Int,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(title)) },
        text = { Column(Modifier.verticalScroll(rememberScrollState())) { content() } },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(CoreUiR.string.home_task_done)) }
        },
    )
}

@Composable
private fun DecorRow(
    item: RoomDecor,
    state: HomeState,
    onIntent: (HomeIntent) -> Unit,
) {
    val unlocked = state.lifetimeStars >= item.earnedStars
    val placed = item in state.roomDecor
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .toggleable(value = placed, enabled = unlocked, role = Role.Checkbox) {
                SoundEffectPlayer.play(SoundCue.EQUIP)
                onIntent(HomeIntent.ToggleDecor(state.profileId, item))
            },
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (unlocked) {
            Checkbox(checked = placed, onCheckedChange = null)
        } else {
            Icon(Icons.Rounded.Lock, contentDescription = null)
        }
        Column {
            Text(stringResource(item.label), style = MaterialTheme.typography.titleSmall)
            if (!unlocked) {
                Text(
                    stringResource(R.string.room_unlock, item.earnedStars),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}
