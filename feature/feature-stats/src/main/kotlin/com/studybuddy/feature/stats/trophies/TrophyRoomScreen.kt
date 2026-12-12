package com.studybuddy.feature.stats.trophies

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.studybuddy.core.domain.model.AchievementSticker
import com.studybuddy.core.ui.R as CoreUiR
import com.studybuddy.core.ui.adaptive.LayoutType
import com.studybuddy.core.ui.adaptive.LocalLayoutType
import com.studybuddy.core.ui.components.LoadingState
import com.studybuddy.core.ui.theme.CorrectGreen
import com.studybuddy.core.ui.theme.PointsGold

@Composable
fun TrophyRoomScreen(
    onNavigateBack: () -> Unit,
    viewModel: TrophyRoomViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.calendar.refresh() }
    TrophyRoomContent(
        state = state,
        onNavigateBack = onNavigateBack,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TrophyRoomContent(
    state: TrophyRoomState,
    onNavigateBack: () -> Unit,
) {
    val columns = if (LocalLayoutType.current == LayoutType.COMPACT) 2 else 3

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(CoreUiR.string.trophy_room_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(CoreUiR.string.navigate_back),
                        )
                    }
                },
            )
        },
    ) { padding ->
        if (state.isLoading) {
            LoadingState(modifier = Modifier.padding(padding))
            return@Scaffold
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(span = { GridItemSpan(columns) }) {
                TrophyRoomBanner(
                    unlocked = state.unlockedCount,
                    total = state.totalCount,
                )
            }

            items(state.stickers, key = { it.badge.id }) { sticker ->
                StickerCard(sticker = sticker)
            }
        }
    }
}

@Composable
private fun TrophyRoomBanner(
    unlocked: Int,
    total: Int,
) {
    val fraction = if (total > 0) unlocked.toFloat() / total.toFloat() else 0f
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = PointsGold.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, PointsGold.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "🏆 " + stringResource(CoreUiR.string.trophy_room_sticker_book),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        text = "$unlocked / $total",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
            Text(
                text = stringResource(CoreUiR.string.trophy_room_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LinearProgressIndicator(
                progress = { fraction.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
            )
        }
    }
}

@Composable
private fun StickerCard(sticker: AchievementSticker) {
    val (titleRes, descRes) = stickerStrings(sticker.badge.id)
    val unlocked = sticker.isUnlocked

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (unlocked) {
                MaterialTheme.colorScheme.surface
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            },
        ),
        border = BorderStroke(
            width = if (unlocked) 1.5.dp else 1.dp,
            color = if (unlocked) PointsGold else MaterialTheme.colorScheme.outlineVariant,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (unlocked) 3.dp else 0.dp),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            if (unlocked) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = CorrectGreen,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .size(20.dp),
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
                    .alpha(if (unlocked) 1f else 0.7f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = sticker.badge.icon,
                    fontSize = 36.sp,
                )
                Text(
                    text = stringResource(titleRes),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(descRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    minLines = 2,
                )
                Spacer(Modifier.height(2.dp))
                LinearProgressIndicator(
                    progress = { sticker.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                )
                Text(
                    text = "${sticker.progressCurrent} / ${sticker.progressTarget}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (unlocked) CorrectGreen else MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

private fun stickerStrings(id: String): Pair<Int, Int> = when (id) {
    "first_star" -> CoreUiR.string.badge_first_star_name to CoreUiR.string.badge_first_star_desc
    "stars_250" -> CoreUiR.string.badge_stars_250_name to CoreUiR.string.badge_stars_250_desc
    "stars_1000" -> CoreUiR.string.badge_stars_1000_name to CoreUiR.string.badge_stars_1000_desc
    "streak_3" -> CoreUiR.string.badge_streak_3_name to CoreUiR.string.badge_streak_3_desc
    "streak_7" -> CoreUiR.string.badge_streak_7_name to CoreUiR.string.badge_streak_7_desc
    "streak_14" -> CoreUiR.string.badge_streak_14_name to CoreUiR.string.badge_streak_14_desc
    "sessions_10" -> CoreUiR.string.badge_sessions_10_name to CoreUiR.string.badge_sessions_10_desc
    "sessions_50" -> CoreUiR.string.badge_sessions_50_name to CoreUiR.string.badge_sessions_50_desc
    "tables_3" -> CoreUiR.string.badge_tables_3_name to CoreUiR.string.badge_tables_3_desc
    "tables_8" -> CoreUiR.string.badge_tables_8_name to CoreUiR.string.badge_tables_8_desc
    "dictee_3" -> CoreUiR.string.badge_dictee_3_name to CoreUiR.string.badge_dictee_3_desc
    "words_10" -> CoreUiR.string.badge_words_10_name to CoreUiR.string.badge_words_10_desc
    "verbs_3" -> CoreUiR.string.badge_verbs_3_name to CoreUiR.string.badge_verbs_3_desc
    "atelier_10" -> CoreUiR.string.badge_atelier_10_name to CoreUiR.string.badge_atelier_10_desc
    "grammar_10" -> CoreUiR.string.badge_grammar_10_name to CoreUiR.string.badge_grammar_10_desc
    else -> CoreUiR.string.badge_reading_3_name to CoreUiR.string.badge_reading_3_desc
}
