package com.studybuddy.feature.rewards

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.studybuddy.core.domain.model.AvatarConfig
import com.studybuddy.core.domain.model.AvatarTier
import com.studybuddy.core.domain.model.ParentGoal
import com.studybuddy.core.domain.model.RewardCatalog
import com.studybuddy.core.domain.model.RewardCategory
import com.studybuddy.core.domain.model.RewardItem
import com.studybuddy.core.domain.model.StreakAndChestEngine
import com.studybuddy.core.domain.usecase.avatar.TitleProgress
import com.studybuddy.core.ui.R as CoreUiR
import com.studybuddy.core.ui.adaptive.AdaptiveDimensDefaults
import com.studybuddy.core.ui.animation.CelebrationOverlay
import com.studybuddy.core.ui.avatar.AvatarAccessoryDrawables
import com.studybuddy.core.ui.avatar.AvatarCharacterRegistry
import com.studybuddy.core.ui.components.AccessoryPreview
import com.studybuddy.core.ui.components.AvatarTitleBadge
import com.studybuddy.core.ui.components.CharacterPreview
import com.studybuddy.core.ui.components.LoadingState
import com.studybuddy.core.ui.components.PointsBadge
import com.studybuddy.core.ui.components.StudyBuddyButton
import com.studybuddy.core.ui.components.StudyBuddyOutlinedButton
import com.studybuddy.core.ui.components.ThemeScenicBanner
import com.studybuddy.core.ui.components.ThemedAvatarStage
import com.studybuddy.core.ui.modifier.animateItemAppearance
import com.studybuddy.core.ui.modifier.bounceClick
import com.studybuddy.core.ui.sound.SoundEffectPlayer
import com.studybuddy.core.ui.theme.CorrectGreen
import com.studybuddy.core.ui.theme.PointsGold
import com.studybuddy.core.ui.theme.StudyBuddyTheme
import com.studybuddy.core.ui.theme.ThemeConfig
import kotlinx.coroutines.launch

@Composable
fun RewardsShopScreen(
    onNavigateBack: () -> Unit = {},
    onNavigateToAvatar: () -> Unit = {},
    viewModel: RewardsShopViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is RewardsShopEffect.PurchaseSuccess -> {
                    snackbarHostState.showSnackbar("Unlocked ${effect.itemName}!")
                }
                is RewardsShopEffect.ThemeChanged -> {
                    // Theme change handled globally via StudyBuddyTheme
                }
                is RewardsShopEffect.PlaySound -> {
                    SoundEffectPlayer.play(effect.soundId)
                }
                is RewardsShopEffect.FreezePurchased -> {
                    snackbarHostState.showSnackbar(
                        context.getString(CoreUiR.string.streak_freeze_purchased),
                    )
                }
            }
        }
    }

    RewardsShopContent(
        state = state,
        onIntent = viewModel::onIntent,
        onNavigateBack = onNavigateBack,
        onNavigateToAvatar = onNavigateToAvatar,
        snackbarHostState = snackbarHostState,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RewardsShopContent(
    state: RewardsShopState,
    onIntent: (RewardsShopIntent) -> Unit,
    modifier: Modifier = Modifier,
    onNavigateBack: () -> Unit = {},
    onNavigateToAvatar: () -> Unit = {},
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    val pagerState = rememberPagerState(
        initialPage = state.selectedTab.ordinal,
        pageCount = { RewardsTab.entries.size },
    )
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(state.selectedTab) {
        if (pagerState.currentPage != state.selectedTab.ordinal) {
            pagerState.animateScrollToPage(state.selectedTab.ordinal)
        }
    }

    LaunchedEffect(pagerState.currentPage) {
        val tab = RewardsTab.entries[pagerState.currentPage]
        if (tab != state.selectedTab) {
            onIntent(RewardsShopIntent.SelectTab(tab))
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    title = { Text(stringResource(CoreUiR.string.rewards_title)) },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(CoreUiR.string.navigate_back),
                            )
                        }
                    },
                    actions = {
                        FilledTonalButton(
                            onClick = onNavigateToAvatar,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.padding(end = 6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Checkroom,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(CoreUiR.string.rewards_closet_shortcut),
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                        PointsBadge(
                            points = state.starBalance,
                            modifier = Modifier.padding(end = 12.dp),
                        )
                    },
                )
            },
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        ) { padding ->
            if (state.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                ) {
                    LoadingState()
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                ) {
                    RewardsTabBar(
                        selectedTab = state.selectedTab,
                        onTabSelected = { tab ->
                            onIntent(RewardsShopIntent.SelectTab(tab))
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(tab.ordinal)
                            }
                        },
                    )

                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.weight(1f),
                    ) { page ->
                        when (RewardsTab.entries[page]) {
                            RewardsTab.AVATAR -> AvatarTabContent(
                                ownedItemIds = state.ownedItemIds,
                                selectedTier = state.selectedTier,
                                starBalance = state.starBalance,
                                streakFreezeCount = state.streakFreezeCount,
                                activeParentGoal = state.activeParentGoal,
                                onSelectTier = { onIntent(RewardsShopIntent.SelectTier(it)) },
                                onPurchase = { onIntent(RewardsShopIntent.RequestPurchase(it)) },
                                onBuyStreakFreeze = { onIntent(RewardsShopIntent.BuyStreakFreeze) },
                            )
                            RewardsTab.THEMES -> ThemesTabContent(
                                avatarConfig = state.avatarConfig,
                                ownedItemIds = state.ownedItemIds,
                                activeTheme = state.activeTheme,
                                onActivate = { onIntent(RewardsShopIntent.ActivateTheme(it)) },
                                onPurchase = { onIntent(RewardsShopIntent.RequestPurchase(it)) },
                            )
                            RewardsTab.EFFECTS -> EffectsTabContent(
                                ownedItemIds = state.ownedItemIds,
                                activeEffect = state.activeEffect,
                                activeSound = state.activeSound,
                                onActivateEffect = { onIntent(RewardsShopIntent.ActivateEffect(it)) },
                                onPreviewEffect = { onIntent(RewardsShopIntent.PreviewEffect(it)) },
                                onActivateSound = { onIntent(RewardsShopIntent.ActivateSound(it)) },
                                onPreviewSound = { onIntent(RewardsShopIntent.PreviewSound(it)) },
                                onPurchase = { onIntent(RewardsShopIntent.RequestPurchase(it)) },
                            )
                            RewardsTab.TITLES -> TitlesTabContent(
                                avatarConfig = state.avatarConfig,
                                ownedItemIds = state.ownedItemIds,
                                equippedTitle = state.equippedTitle,
                                titleProgress = state.titleProgress,
                                onEquip = { onIntent(RewardsShopIntent.EquipTitle(it)) },
                            )
                        }
                    }
                }
            }
        }

        // Full-screen live celebration effect preview
        CelebrationOverlay(
            visible = state.previewEffectId != null,
            effectId = state.previewEffectId ?: state.activeEffect,
            playSound = false,
            onDismiss = { onIntent(RewardsShopIntent.DismissEffectPreview) },
        )
    }

    state.showPurchaseDialog?.let { item ->
        PurchaseConfirmDialog(
            item = item,
            avatarConfig = state.avatarConfig,
            errorMessage = state.purchaseError,
            onPreviewSound = { onIntent(RewardsShopIntent.PreviewSound(it)) },
            onConfirm = { onIntent(RewardsShopIntent.ConfirmPurchase) },
            onDismiss = { onIntent(RewardsShopIntent.DismissDialog) },
        )
    }
}

// region Tab Bar

@Composable
private fun RewardsTabBar(
    selectedTab: RewardsTab,
    onTabSelected: (RewardsTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    TabRow(
        selectedTabIndex = selectedTab.ordinal,
        modifier = modifier.fillMaxWidth(),
    ) {
        RewardsTab.entries.forEach { tab ->
            Tab(
                selected = tab == selectedTab,
                onClick = { onTabSelected(tab) },
                text = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Image(
                            painter = painterResource(tab.tabIconRes),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = when (tab) {
                                RewardsTab.AVATAR -> stringResource(CoreUiR.string.rewards_tab_avatar)
                                RewardsTab.THEMES -> stringResource(CoreUiR.string.rewards_tab_themes)
                                RewardsTab.EFFECTS -> stringResource(CoreUiR.string.rewards_tab_effects)
                                RewardsTab.TITLES -> stringResource(CoreUiR.string.rewards_tab_titles)
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
            )
        }
    }
}

private val RewardsTab.tabIconRes: Int
    @DrawableRes get() = when (this) {
        RewardsTab.AVATAR -> CoreUiR.drawable.ic_shop_characters
        RewardsTab.THEMES -> CoreUiR.drawable.ic_shop_themes
        RewardsTab.EFFECTS -> CoreUiR.drawable.ic_shop_effects
        RewardsTab.TITLES -> CoreUiR.drawable.ic_trophy
    }

// endregion

// region Avatar Tab

@Composable
private fun AvatarTabContent(
    ownedItemIds: Set<String>,
    selectedTier: AvatarTier?,
    starBalance: Long,
    streakFreezeCount: Int,
    activeParentGoal: ParentGoal?,
    onSelectTier: (AvatarTier?) -> Unit,
    onPurchase: (RewardItem) -> Unit,
    onBuyStreakFreeze: () -> Unit,
    modifier: Modifier = Modifier,
) {
    fun filterByTier(items: List<RewardItem>): List<RewardItem> =
        if (selectedTier == null) items else items.filter { it.tier == selectedTier }

    val featuredIds = setOf(
        "char_tide_otter",
        "char_scholar_owl",
        "char_snow_leopard",
        "char_skater_fox",
        "char_cosmic_cat",
        "char_crystal_dragon",
    )
    val featuredCharacters = filterByTier(
        RewardCatalog.characterItems.filter { it.id in featuredIds },
    )
    val characterItems = filterByTier(
        RewardCatalog.characterItems.filterNot {
            (it.cost == 0 && it.tier == AvatarTier.STARTER) || it.id in featuredIds
        },
    )
    val sections = listOf(
        AvatarSection(
            title = stringResource(CoreUiR.string.rewards_featured_avatars_section),
            items = featuredCharacters,
        ),
        AvatarSection(
            title = stringResource(CoreUiR.string.rewards_hats_section),
            items = filterByTier(RewardCatalog.hats.filterNot { it.id.endsWith("_none") }),
        ),
        AvatarSection(
            title = stringResource(CoreUiR.string.rewards_face_section),
            items = filterByTier(
                RewardCatalog.faceAccessories.filterNot { it.id.endsWith("_none") },
            ),
        ),
        AvatarSection(
            title = stringResource(CoreUiR.string.rewards_outfits_section),
            items = filterByTier(RewardCatalog.outfits.filterNot { it.id.endsWith("_none") }),
        ),
        AvatarSection(
            title = stringResource(CoreUiR.string.rewards_pets_section),
            items = filterByTier(RewardCatalog.pets.filterNot { it.id.endsWith("_none") }),
        ),
        AvatarSection(
            title = stringResource(CoreUiR.string.rewards_characters_section),
            items = characterItems,
        ),
    ).filter { it.items.isNotEmpty() }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = AdaptiveDimensDefaults.current().avatarCellMinSize),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(all = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (activeParentGoal != null) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                ShopSavingsGoalBanner(goal = activeParentGoal, starBalance = starBalance)
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            StreakFreezeShopCard(
                freezeCount = streakFreezeCount,
                starBalance = starBalance,
                onBuy = onBuyStreakFreeze,
            )
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            TierFilterRow(
                selectedTier = selectedTier,
                onSelectTier = onSelectTier,
            )
        }
        sections.forEach { section ->
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = section.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
                )
            }
            itemsIndexed(items = section.items, key = { _, it -> it.id }) { index, item ->
                AvatarItemCard(
                    item = item,
                    isOwned = item.id in ownedItemIds,
                    onPurchase = { onPurchase(item) },
                    modifier = Modifier.animateItemAppearance(index),
                )
            }
        }
    }
}

@Composable
private fun StreakFreezeShopCard(
    freezeCount: Int,
    starBalance: Long,
    onBuy: () -> Unit,
) {
    val isFull = freezeCount >= StreakAndChestEngine.MAX_STREAK_FREEZES
    val canAfford = starBalance >= StreakAndChestEngine.STREAK_FREEZE_COST

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(text = "❄️", fontSize = 30.sp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(CoreUiR.string.streak_freeze_shop_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(
                        CoreUiR.string.streak_freeze_shop_desc,
                        StreakAndChestEngine.MAX_STREAK_FREEZES,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(
                        CoreUiR.string.streak_freeze_owned_count,
                        freezeCount,
                        StreakAndChestEngine.MAX_STREAK_FREEZES,
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            FilledTonalButton(
                onClick = onBuy,
                enabled = !isFull && canAfford,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Text(
                    text = if (isFull) {
                        stringResource(
                            CoreUiR.string.streak_freeze_full,
                            freezeCount,
                            StreakAndChestEngine.MAX_STREAK_FREEZES,
                        )
                    } else {
                        stringResource(
                            CoreUiR.string.streak_freeze_buy_action,
                            StreakAndChestEngine.STREAK_FREEZE_COST,
                        )
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun ShopSavingsGoalBanner(
    goal: ParentGoal,
    starBalance: Long,
) {
    val reached = goal.isReachableWith(starBalance)
    val accent = if (reached) CorrectGreen else MaterialTheme.colorScheme.primary

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (reached) {
                CorrectGreen.copy(alpha = 0.12f)
            } else {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            },
        ),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(text = goal.emoji, fontSize = 24.sp)
                Text(
                    text = "${stringResource(CoreUiR.string.parent_goals_saving_toward)}: ${goal.title}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(
                        CoreUiR.string.parent_goals_progress_label,
                        starBalance.coerceAtLeast(0L).toInt(),
                        goal.targetStars,
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                )
            }
            LinearProgressIndicator(
                progress = { goal.progressFor(starBalance) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = accent,
            )
            if (reached) {
                Text(
                    text = stringResource(CoreUiR.string.parent_goals_reached_banner),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = CorrectGreen,
                )
            }
        }
    }
}

private data class AvatarSection(val title: String, val items: List<RewardItem>)

/**
 * Share of the card width the item art takes when height allows. Shop cards
 * carry a name, a tier badge and a price under the art, so they give it less
 * room than the closet.
 */
private const val ITEM_ART_FRACTION = 0.40f

/** Name, tier badge and price — the three text rows under the art. */
private const val ITEM_TEXT_LINES = 3

/** Card padding, the gaps between those rows, and their own insets. */
private val ITEM_CARD_CHROME = 32.dp

@Composable
private fun AvatarItemCard(
    item: RewardItem,
    isOwned: Boolean,
    onPurchase: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .aspectRatio(0.85f)
            .bounceClick { if (!isOwned && item.cost > 0) onPurchase() },
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (isOwned) {
                CorrectGreen.copy(alpha = 0.08f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
            },
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (isOwned) 2.dp else 0.dp,
        ),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            // Name, tier badge and price sit under the art and grow with the
            // user's font scale, so the art yields height to them rather than
            // pushing the price off the bottom of the card.
            val textHeight = with(LocalDensity.current) {
                MaterialTheme.typography.labelSmall.lineHeight.toDp() * ITEM_TEXT_LINES
            }
            val artSize = (maxHeight - textHeight - ITEM_CARD_CHROME)
                .coerceIn(0.dp, maxWidth * ITEM_ART_FRACTION)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                if (item.category == RewardCategory.CHARACTER) {
                    CharacterPreview(
                        characterId = item.id.removePrefix("char_"),
                        size = artSize * 1.25f,
                    )
                } else {
                    AccessoryPreview(
                        itemId = item.id,
                        size = artSize * 1.15f,
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                if (item.tier != AvatarTier.STARTER && !isOwned) {
                    TierBadge(tier = item.tier)
                    Spacer(modifier = Modifier.height(2.dp))
                }
                if (isOwned) {
                    OwnedBadge()
                } else if (item.cost > 0) {
                    CostChip(cost = item.cost)
                }
            }
        }
    }
}

@Composable
private fun TierFilterRow(
    selectedTier: AvatarTier?,
    onSelectTier: (AvatarTier?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        FilterChipItem(
            label = "All",
            selected = selectedTier == null,
            onClick = { onSelectTier(null) },
        )
        AvatarTier.entries.forEach { tier ->
            FilterChipItem(
                label = tier.label,
                selected = selectedTier == tier,
                color = tierColor(tier),
                onClick = { onSelectTier(tier) },
            )
        }
    }
}

@Composable
private fun FilterChipItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    Surface(
        modifier = modifier.bounceClick(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) color.copy(alpha = 0.2f) else Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) color else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
        ),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) color else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun TierBadge(
    tier: AvatarTier,
    modifier: Modifier = Modifier,
) {
    val color = tierColor(tier)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(4.dp),
        color = color.copy(alpha = 0.15f),
    ) {
        Text(
            text = tier.label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = color,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
        )
    }
}

@Composable
private fun tierColor(tier: AvatarTier): Color = when (tier) {
    AvatarTier.STARTER -> CorrectGreen
    AvatarTier.COMMON -> Color(0xFF5B8DEF)
    AvatarTier.RARE -> Color(0xFF9B59B6)
    AvatarTier.EPIC -> Color(0xFFE67E22)
    AvatarTier.LEGENDARY -> Color(0xFFE74C3C)
}

// endregion

// region Themes Tab

@Composable
private fun ThemesTabContent(
    avatarConfig: AvatarConfig,
    ownedItemIds: Set<String>,
    activeTheme: String,
    onActivate: (String) -> Unit,
    onPurchase: (RewardItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(all = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        itemsIndexed(items = RewardCatalog.themes, key = { _, it -> it.id }) { index, theme ->
            val themeId = theme.id.removePrefix("theme_")
            val isOwned = theme.id in ownedItemIds
            val isActive = themeId.equals(activeTheme, ignoreCase = true)

            ThemeCard(
                theme = theme,
                themeConfig = ThemeConfig.fromId(themeId),
                avatarConfig = avatarConfig,
                isOwned = isOwned,
                isActive = isActive,
                onActivate = { onActivate(themeId) },
                onPurchase = { onPurchase(theme) },
                modifier = Modifier.animateItemAppearance(index),
            )
        }
    }
}

@Composable
private fun ThemeCard(
    theme: RewardItem,
    themeConfig: ThemeConfig,
    avatarConfig: AvatarConfig,
    isOwned: Boolean,
    isActive: Boolean,
    onActivate: () -> Unit,
    onPurchase: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (isActive) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.surface
            },
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (isActive) 4.dp else 2.dp,
        ),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            ThemeScenicBanner(
                themeConfig = themeConfig,
                avatarConfig = avatarConfig,
                height = 96.dp,
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${theme.icon} ${theme.name}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    theme.description?.let { desc ->
                        Text(
                            text = desc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                when {
                    isActive -> ActiveBadge()
                    isOwned -> StudyBuddyOutlinedButton(
                        text = stringResource(CoreUiR.string.rewards_activate),
                        onClick = onActivate,
                    )
                    else -> Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        TierBadge(tier = theme.tier)
                        StudyBuddyButton(
                            text = "\u2B50 ${theme.cost}",
                            onClick = onPurchase,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveBadge(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = CorrectGreen.copy(alpha = 0.15f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = CorrectGreen,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = stringResource(CoreUiR.string.rewards_active),
                style = MaterialTheme.typography.labelMedium,
                color = CorrectGreen,
            )
        }
    }
}

// endregion

// region Effects Tab

@Composable
private fun EffectsTabContent(
    ownedItemIds: Set<String>,
    activeEffect: String,
    activeSound: String,
    onActivateEffect: (String) -> Unit,
    onPreviewEffect: (String) -> Unit,
    onActivateSound: (String) -> Unit,
    onPreviewSound: (String) -> Unit,
    onPurchase: (RewardItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(all = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text(
                text = stringResource(CoreUiR.string.rewards_celebrations),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }

        val chunkedCelebrations = RewardCatalog.effects.chunked(2)
        itemsIndexed(items = chunkedCelebrations) { index, rowItems ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItemAppearance(index),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                rowItems.forEach { effect ->
                    val isOwned = effect.id in ownedItemIds
                    val isActive = effect.id == activeEffect
                    EffectCard(
                        item = effect,
                        isOwned = isOwned,
                        isActive = isActive,
                        onActivate = { onActivateEffect(effect.id) },
                        onPreview = { onPreviewEffect(effect.id) },
                        onPurchase = { onPurchase(effect) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (rowItems.size < 2) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(CoreUiR.string.rewards_sounds),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }

        itemsIndexed(items = RewardCatalog.sounds, key = { _, it -> it.id }) { index, sound ->
            SoundCard(
                item = sound,
                isOwned = sound.id in ownedItemIds,
                isActive = sound.id == activeSound,
                onActivate = { onActivateSound(sound.id) },
                onPreview = { onPreviewSound(sound.id) },
                onPurchase = { onPurchase(sound) },
                modifier = Modifier.animateItemAppearance(index),
            )
        }
    }
}

@Composable
private fun EffectCard(
    item: RewardItem,
    isOwned: Boolean,
    isActive: Boolean,
    onActivate: () -> Unit,
    onPreview: () -> Unit,
    onPurchase: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        onClick = {
            when {
                isActive -> onPreview()
                isOwned -> onActivate()
                item.cost > 0 -> onPurchase()
            }
        },
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        border = if (isActive) BorderStroke(1.5.dp, CorrectGreen) else null,
        colors = CardDefaults.cardColors(
            containerColor = when {
                isActive -> CorrectGreen.copy(alpha = 0.12f)
                isOwned -> MaterialTheme.colorScheme.surface
                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            },
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isActive) 4.dp else 2.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = item.icon,
                fontSize = 32.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = item.name,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            item.description?.let { desc ->
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    modifier = Modifier.bounceClick(onClick = onPreview),
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(CoreUiR.string.rewards_preview),
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = stringResource(CoreUiR.string.rewards_preview),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
                when {
                    isActive -> ActiveBadge()
                    isOwned -> Surface(
                        modifier = Modifier.bounceClick(onClick = onActivate),
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = stringResource(CoreUiR.string.rewards_equip),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    else -> CostChip(cost = item.cost)
                }
            }
        }
    }
}

@Composable
private fun SoundCard(
    item: RewardItem,
    isOwned: Boolean,
    isActive: Boolean,
    onActivate: () -> Unit,
    onPreview: () -> Unit,
    onPurchase: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        onClick = {
            when {
                isActive -> onPreview()
                isOwned -> onActivate()
                item.cost > 0 -> onPurchase()
            }
        },
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        border = if (isActive) BorderStroke(1.5.dp, CorrectGreen) else null,
        colors = CardDefaults.cardColors(
            containerColor = when {
                isActive -> CorrectGreen.copy(alpha = 0.12f)
                isOwned -> MaterialTheme.colorScheme.surface
                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            },
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isActive) 4.dp else 2.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = item.icon,
                fontSize = 26.sp,
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                item.description?.let { desc ->
                    Text(
                        text = desc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            IconButton(onClick = onPreview) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = stringResource(CoreUiR.string.rewards_preview),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            when {
                isActive -> ActiveBadge()
                isOwned -> StudyBuddyOutlinedButton(
                    text = stringResource(CoreUiR.string.rewards_equip),
                    onClick = onActivate,
                )
                else -> CostChip(cost = item.cost)
            }
        }
    }
}

// endregion

// region Titles Tab

@Composable
private fun TitlesTabContent(
    avatarConfig: AvatarConfig,
    ownedItemIds: Set<String>,
    equippedTitle: String?,
    titleProgress: Map<String, TitleProgress>,
    onEquip: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(all = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ThemedAvatarStage(
                config = avatarConfig.copy(equippedTitle = equippedTitle),
                avatarSize = 112.dp,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        itemsIndexed(items = RewardCatalog.titles, key = { _, it -> it.id }) { index, title ->
            val progress = titleProgress[title.id]
            val isUnlocked = title.id in ownedItemIds || progress?.isUnlocked == true
            val isEquipped = title.id == equippedTitle

            TitleCard(
                title = title,
                progress = progress,
                isUnlocked = isUnlocked,
                isEquipped = isEquipped,
                onEquip = { onEquip(title.id) },
                modifier = Modifier.animateItemAppearance(index),
            )
        }
    }
}

@Composable
private fun TitleCard(
    title: RewardItem,
    progress: TitleProgress?,
    isUnlocked: Boolean,
    isEquipped: Boolean,
    onEquip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        border = if (isEquipped) BorderStroke(1.5.dp, CorrectGreen) else null,
        colors = CardDefaults.cardColors(
            containerColor = when {
                isEquipped -> CorrectGreen.copy(alpha = 0.10f)
                isUnlocked -> MaterialTheme.colorScheme.surface
                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            },
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (isEquipped) 4.dp else 2.dp,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title.icon,
                    fontSize = 28.sp,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isUnlocked) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                        },
                    )
                    title.description?.let { desc ->
                        Text(
                            text = desc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                when {
                    isEquipped -> {
                        Surface(
                            modifier = Modifier.bounceClick(onClick = onEquip),
                            shape = MaterialTheme.shapes.small,
                            color = CorrectGreen.copy(alpha = 0.15f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = stringResource(CoreUiR.string.rewards_unequip),
                                    tint = CorrectGreen,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(CoreUiR.string.rewards_equipped),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CorrectGreen,
                                )
                            }
                        }
                    }
                    isUnlocked -> {
                        StudyBuddyOutlinedButton(
                            text = stringResource(CoreUiR.string.rewards_equip),
                            onClick = onEquip,
                        )
                    }
                    else -> {
                        LockedBadge()
                    }
                }
            }

            if (!isUnlocked && progress != null && progress.target > 0) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LinearProgressIndicator(
                        progress = { progress.progressFraction },
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(50)),
                    )
                    Text(
                        text = stringResource(
                            CoreUiR.string.rewards_title_progress,
                            progress.current,
                            progress.target,
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else if (isUnlocked) {
                Spacer(modifier = Modifier.height(6.dp))
                AvatarTitleBadge(titleId = title.id, compact = true)
            }
        }
    }
}

@Composable
private fun LockedBadge(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = stringResource(CoreUiR.string.locked),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// endregion

// region Shared Badges

@Composable
private fun OwnedBadge(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = CorrectGreen.copy(alpha = 0.15f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = CorrectGreen,
                modifier = Modifier.size(12.dp),
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = stringResource(CoreUiR.string.rewards_owned),
                style = MaterialTheme.typography.labelSmall,
                color = CorrectGreen,
            )
        }
    }
}

@Composable
private fun CostChip(
    cost: Int,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = PointsGold.copy(alpha = 0.22f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = null,
                tint = PointsGold,
                modifier = Modifier.size(12.dp),
            )
            Text(
                text = cost.toString(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

// endregion

// region Purchase Dialog with Live Try-On Preview

@Composable
private fun PurchaseConfirmDialog(
    item: RewardItem,
    avatarConfig: AvatarConfig,
    errorMessage: String?,
    onPreviewSound: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val previewConfig = remember(avatarConfig, item) {
        when (item.category) {
            RewardCategory.CHARACTER -> avatarConfig.copy(bodyId = item.id.removePrefix("char_"))
            RewardCategory.HAT -> avatarConfig.copy(hatId = item.id)
            RewardCategory.FACE -> avatarConfig.copy(faceId = item.id)
            RewardCategory.OUTFIT -> avatarConfig.copy(outfitId = item.id)
            RewardCategory.PET -> avatarConfig.copy(petId = item.id)
            else -> avatarConfig
        }
    }

    val currentSpec = AvatarCharacterRegistry.getSpec(avatarConfig.bodyId).attachmentPoints
    val incompatibleHintRes = when {
        item.category == RewardCategory.HAT && !currentSpec.supportsHat ->
            CoreUiR.string.avatar_hat_not_supported_hint
        item.category == RewardCategory.FACE &&
            !currentSpec.supportsEyewear &&
            AvatarAccessoryDrawables.isEyewear(item.id) ->
            CoreUiR.string.avatar_eyewear_not_supported_hint
        else -> null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = stringResource(CoreUiR.string.rewards_get_item, item.name))
        },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                when {
                    incompatibleHintRes != null -> {
                        AccessoryPreview(itemId = item.id, size = 88.dp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(incompatibleHintRes),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                    item.category == RewardCategory.CHARACTER ||
                        item.category == RewardCategory.HAT ||
                        item.category == RewardCategory.FACE ||
                        item.category == RewardCategory.OUTFIT ||
                        item.category == RewardCategory.PET -> {
                        ThemedAvatarStage(
                            config = previewConfig,
                            avatarSize = 118.dp,
                            showTitleBadge = false,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    item.category == RewardCategory.THEME -> {
                        ThemedAvatarStage(
                            config = avatarConfig,
                            avatarSize = 118.dp,
                            themeConfig = ThemeConfig.fromId(item.id),
                            showTitleBadge = false,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    item.category == RewardCategory.EFFECT -> {
                        ThemedAvatarStage(
                            config = avatarConfig,
                            avatarSize = 118.dp,
                            effectId = item.id,
                            showTitleBadge = false,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    item.category == RewardCategory.SOUND -> {
                        Text(text = item.icon, fontSize = 48.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        TextButton(onClick = { onPreviewSound(item.id) }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = stringResource(CoreUiR.string.rewards_preview))
                        }
                    }
                    else -> {
                        Text(text = item.icon, fontSize = 48.sp)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (item.tier != AvatarTier.STARTER) {
                    Spacer(modifier = Modifier.height(4.dp))
                    TierBadge(tier = item.tier)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(CoreUiR.string.rewards_cost_message, item.cost),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            StudyBuddyButton(
                text = stringResource(CoreUiR.string.rewards_buy_item, item.cost),
                onClick = onConfirm,
            )
        },
        dismissButton = {
            StudyBuddyOutlinedButton(
                text = stringResource(CoreUiR.string.cancel),
                onClick = onDismiss,
            )
        },
    )
}

// endregion

// region Previews

@Preview(showBackground = true)
@Composable
private fun RewardsShopAvatarTabPreview() {
    StudyBuddyTheme {
        RewardsShopContent(
            state = RewardsShopState(
                selectedTab = RewardsTab.AVATAR,
                ownedItemIds = RewardCatalog.starterItemIds + setOf("hat_crown", "pet_fish"),
                starBalance = 320L,
                activeTheme = "sunset",
                isLoading = false,
            ),
            onIntent = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RewardsShopThemesTabPreview() {
    StudyBuddyTheme {
        RewardsShopContent(
            state = RewardsShopState(
                selectedTab = RewardsTab.THEMES,
                ownedItemIds = RewardCatalog.starterItemIds + setOf("theme_ocean"),
                starBalance = 450L,
                activeTheme = "sunset",
                isLoading = false,
            ),
            onIntent = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RewardsShopEffectsTabPreview() {
    StudyBuddyTheme {
        RewardsShopContent(
            state = RewardsShopState(
                selectedTab = RewardsTab.EFFECTS,
                ownedItemIds = RewardCatalog.starterItemIds + setOf(
                    "effect_fireworks",
                    "sound_fanfare",
                ),
                starBalance = 200L,
                activeTheme = "sunset",
                activeEffect = "effect_fireworks",
                activeSound = "sound_fanfare",
                isLoading = false,
            ),
            onIntent = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RewardsShopTitlesTabPreview() {
    StudyBuddyTheme {
        RewardsShopContent(
            state = RewardsShopState(
                selectedTab = RewardsTab.TITLES,
                ownedItemIds = RewardCatalog.starterItemIds + setOf("title_rising_star"),
                starBalance = 150L,
                activeTheme = "sunset",
                equippedTitle = "title_rising_star",
                titleProgress = mapOf(
                    "title_rising_star" to TitleProgress("title_rising_star", 100, 100, true),
                    "title_word_wizard" to TitleProgress("title_word_wizard", 12, 25, false),
                ),
                isLoading = false,
            ),
            onIntent = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun PurchaseDialogPreview() {
    StudyBuddyTheme {
        PurchaseConfirmDialog(
            item = RewardItem(
                id = "theme_galaxy",
                category = RewardCategory.THEME,
                name = "Galaxy",
                icon = "\uD83C\uDF0C",
                cost = 350,
                description = "Dark purple cosmos",
            ),
            avatarConfig = AvatarConfig.default(),
            errorMessage = null,
            onPreviewSound = {},
            onConfirm = {},
            onDismiss = {},
        )
    }
}

// endregion
