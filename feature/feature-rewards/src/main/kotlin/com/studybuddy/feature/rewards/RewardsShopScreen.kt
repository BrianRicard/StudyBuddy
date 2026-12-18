package com.studybuddy.feature.rewards

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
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
import com.studybuddy.core.ui.components.AvatarTitleBadge
import com.studybuddy.core.ui.components.BoutiqueCheckout
import com.studybuddy.core.ui.components.BoutiqueDressingRoom
import com.studybuddy.core.ui.components.BoutiqueFilterChipBar
import com.studybuddy.core.ui.components.BoutiqueFilterOption
import com.studybuddy.core.ui.components.BoutiquePillTabBar
import com.studybuddy.core.ui.components.BoutiquePricePill
import com.studybuddy.core.ui.components.BoutiqueRewardTile
import com.studybuddy.core.ui.components.BoutiqueSectionHeader
import com.studybuddy.core.ui.components.BoutiqueSnackbarHost
import com.studybuddy.core.ui.components.BoutiqueStatusPill
import com.studybuddy.core.ui.components.BoutiqueTabItem
import com.studybuddy.core.ui.components.BoutiqueTierPill
import com.studybuddy.core.ui.components.BoutiqueTokens
import com.studybuddy.core.ui.components.LoadingState
import com.studybuddy.core.ui.components.PointsBadge
import com.studybuddy.core.ui.components.RewardReveal
import com.studybuddy.core.ui.components.StudyBuddyOutlinedButton
import com.studybuddy.core.ui.components.ThemeScenicBanner
import com.studybuddy.core.ui.components.ThemedAvatarStage
import com.studybuddy.core.ui.components.tryOn
import com.studybuddy.core.ui.modifier.animateItemAppearance
import com.studybuddy.core.ui.modifier.bounceClick
import com.studybuddy.core.ui.sound.SoundCue
import com.studybuddy.core.ui.sound.SoundEffectPlayer
import com.studybuddy.core.ui.theme.CorrectGreen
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

    LaunchedEffect(viewModel, context) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is RewardsShopEffect.PurchaseSuccess -> {
                    SoundEffectPlayer.play(SoundCue.PURCHASE)
                    val label = if (effect.equipped) {
                        CoreUiR.string.boutique_unlocked_worn
                    } else {
                        CoreUiR.string.boutique_unlocked
                    }
                    launch {
                        snackbarHostState.showSnackbar(
                            RewardReveal(effect.item, context.getString(label, effect.itemName)),
                        )
                    }
                }
                RewardsShopEffect.Equipped -> SoundEffectPlayer.play(SoundCue.EQUIP)
                RewardsShopEffect.SaveError -> launch {
                    snackbarHostState.showSnackbar(context.getString(CoreUiR.string.boutique_failed))
                }
                is RewardsShopEffect.ThemeChanged -> {
                    // Theme change handled globally via StudyBuddyTheme
                }
                is RewardsShopEffect.PlaySound -> {
                    SoundEffectPlayer.play(effect.soundId)
                }
                is RewardsShopEffect.FreezePurchased -> launch {
                    SoundEffectPlayer.play(SoundCue.PURCHASE)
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

    LaunchedEffect(state.selectedTab) {
        if (pagerState.currentPage != state.selectedTab.ordinal) {
            pagerState.animateScrollToPage(state.selectedTab.ordinal)
        }
    }

    LaunchedEffect(pagerState.settledPage) {
        val tab = RewardsTab.entries[pagerState.settledPage]
        if (tab != state.selectedTab) {
            onIntent(RewardsShopIntent.SelectTab(tab))
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = stringResource(CoreUiR.string.rewards_title),
                            fontWeight = FontWeight.Bold,
                        )
                    },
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
                            shape = BoutiqueTokens.PillShape,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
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
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        PointsBadge(
                            points = state.starBalance,
                            modifier = Modifier.padding(end = 12.dp),
                        )
                    },
                )
            },
            snackbarHost = { BoutiqueSnackbarHost(snackbarHostState) },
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
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = BoutiqueTokens.MaxContentWidth)
                            .fillMaxSize(),
                    ) {
                        val tabs = RewardsTab.entries.map { tab ->
                            BoutiqueTabItem(
                                label = stringResource(tab.labelRes),
                                icon = tab.tabIcon,
                            )
                        }
                        BoutiquePillTabBar(
                            tabs = tabs,
                            selectedIndex = state.selectedTab.ordinal,
                            onSelect = { index ->
                                val tab = RewardsTab.entries[index]
                                onIntent(RewardsShopIntent.SelectTab(tab))
                            },
                        )

                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.weight(1f),
                        ) { page ->
                            when (RewardsTab.entries[page]) {
                                RewardsTab.AVATAR -> AvatarTabContent(state, onIntent)
                                RewardsTab.THEMES -> ThemesTabContent(
                                    avatarConfig = state.avatarConfig,
                                    ownedItemIds = state.ownedItemIds,
                                    activeTheme = state.activeTheme,
                                    starBalance = state.starBalance,
                                    onActivate = { onIntent(RewardsShopIntent.ActivateTheme(it)) },
                                    onPurchase = { onIntent(RewardsShopIntent.RequestPurchase(it)) },
                                )
                                RewardsTab.EFFECTS -> EffectsTabContent(
                                    ownedItemIds = state.ownedItemIds,
                                    activeEffect = state.activeEffect,
                                    activeSound = state.activeSound,
                                    starBalance = state.starBalance,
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
        val fitted = state.avatarConfig.tryOn(item)
        BoutiqueCheckout(
            item = item,
            balance = state.starBalance,
            missingStars = state.missingStars,
            busy = state.busy,
            onBuy = { onIntent(RewardsShopIntent.ConfirmPurchase) },
            onBuyAndWear = if (fitted != null) ({ onIntent(RewardsShopIntent.BuyAndWear) }) else null,
            onDismiss = { onIntent(RewardsShopIntent.DismissDialog) },
        ) {
            when (item.category) {
                RewardCategory.THEME -> ThemedAvatarStage(
                    config = state.avatarConfig,
                    avatarSize = 152.dp,
                    themeConfig = ThemeConfig.fromId(item.id),
                    showTitleBadge = false,
                )
                RewardCategory.EFFECT -> ThemedAvatarStage(
                    config = state.avatarConfig,
                    avatarSize = 152.dp,
                    effectId = item.id,
                    showTitleBadge = false,
                )
                RewardCategory.SOUND -> {
                    Text(text = item.icon, fontSize = 48.sp)
                    TextButton(onClick = { onIntent(RewardsShopIntent.PreviewSound(item.id)) }) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(CoreUiR.string.rewards_preview))
                    }
                }
                else -> ThemedAvatarStage(
                    config = fitted ?: state.avatarConfig,
                    avatarSize = 152.dp,
                    showTitleBadge = false,
                )
            }
        }
    }
}

private val RewardsTab.tabIcon: ImageVector
    get() = when (this) {
        RewardsTab.AVATAR -> Icons.Rounded.Face
        RewardsTab.THEMES -> Icons.Rounded.Palette
        RewardsTab.EFFECTS -> Icons.Rounded.AutoAwesome
        RewardsTab.TITLES -> Icons.Rounded.EmojiEvents
    }

private val RewardsTab.labelRes: Int
    get() = when (this) {
        RewardsTab.AVATAR -> CoreUiR.string.rewards_tab_avatar
        RewardsTab.THEMES -> CoreUiR.string.rewards_tab_themes
        RewardsTab.EFFECTS -> CoreUiR.string.rewards_tab_effects
        RewardsTab.TITLES -> CoreUiR.string.rewards_tab_titles
    }

// region Avatar Tab

@Composable
private fun AvatarTabContent(
    state: RewardsShopState,
    onIntent: (RewardsShopIntent) -> Unit,
) {
    BoutiqueDressingRoom(
        avatar = state.avatarConfig,
        preview = state.previewItem,
        ownedIds = state.ownedItemIds,
        balance = state.starBalance,
        busy = state.busy,
        onWear = { onIntent(RewardsShopIntent.WearPreview) },
        onPurchase = { state.previewItem?.let { onIntent(RewardsShopIntent.RequestPurchase(it)) } },
        onCancel = { onIntent(RewardsShopIntent.CancelPreview) },
    ) { modifier ->
        AvatarCatalog(state, onIntent, modifier)
    }
}

@Composable
private fun AvatarCatalog(
    state: RewardsShopState,
    onIntent: (RewardsShopIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    fun filterByTier(items: List<RewardItem>): List<RewardItem> = items.filter { item ->
        (state.selectedTier == null || item.tier == state.selectedTier) &&
            (!state.affordableOnly || (item.cost <= state.starBalance && item.id !in state.ownedItemIds)) &&
            (!state.compatibleOnly || state.avatarConfig.tryOn(item) != null)
    }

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

    val filterOptions = listOf(
        BoutiqueFilterOption<AvatarTier?>(value = null, label = stringResource(CoreUiR.string.boutique_all)),
    ) + AvatarTier.entries.map { BoutiqueFilterOption<AvatarTier?>(it, it.label, BoutiqueTokens.tierAccentColor(it)) }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = AdaptiveDimensDefaults.current().avatarCellMinSize),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = state.affordableOnly,
                        onClick = { onIntent(RewardsShopIntent.ToggleAffordable) },
                        label = { Text(stringResource(CoreUiR.string.boutique_affordable)) },
                    )
                    FilterChip(
                        selected = state.compatibleOnly,
                        onClick = { onIntent(RewardsShopIntent.ToggleCompatible) },
                        label = { Text(stringResource(CoreUiR.string.boutique_compatible)) },
                    )
                }
                BoutiqueFilterChipBar(
                    options = filterOptions,
                    selected = state.selectedTier,
                    onSelect = { onIntent(RewardsShopIntent.SelectTier(it)) },
                )
            }
        }
        if (sections.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(stringResource(CoreUiR.string.boutique_no_results))
            }
        }
        sections.forEachIndexed { sectionIndex, section ->
            item(span = { GridItemSpan(maxLineSpan) }) {
                BoutiqueSectionHeader(title = section.title, count = section.items.size)
            }
            itemsIndexed(items = section.items, key = { _, it -> it.id }) { index, item ->
                BoutiqueRewardTile(
                    item = item,
                    avatar = state.avatarConfig,
                    owned = item.id in state.ownedItemIds,
                    previewing = state.previewItem == item,
                    balance = state.starBalance,
                    onSelect = {
                        SoundEffectPlayer.play(SoundCue.TAP)
                        onIntent(RewardsShopIntent.TryOn(item))
                    },
                    modifier = Modifier.animateItemAppearance(index.coerceAtMost(5)),
                )
            }
            if (sectionIndex == 0) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    ShopExtras(state, onIntent)
                }
            }
        }
        if (sections.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) { ShopExtras(state, onIntent) }
        }
    }
}

@Composable
private fun ShopExtras(
    state: RewardsShopState,
    onIntent: (RewardsShopIntent) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BoutiqueSectionHeader(title = stringResource(CoreUiR.string.boutique_other))
        state.activeParentGoal?.let { ShopSavingsGoalBanner(goal = it, starBalance = state.starBalance) }
        StreakFreezeShopCard(
            freezeCount = state.streakFreezeCount,
            starBalance = state.starBalance,
            onBuy = { onIntent(RewardsShopIntent.BuyStreakFreeze) },
        )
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
        shape = BoutiqueTokens.CardShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.50f),
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f)),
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
                shape = BoutiqueTokens.PillShape,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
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
        shape = BoutiqueTokens.CardShape,
        colors = CardDefaults.cardColors(
            containerColor = if (reached) {
                CorrectGreen.copy(alpha = 0.12f)
            } else {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
            },
        ),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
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
                    .clip(BoutiqueTokens.PillShape),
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

// endregion

// region Themes Tab

@Composable
private fun ThemesTabContent(
    avatarConfig: AvatarConfig,
    ownedItemIds: Set<String>,
    activeTheme: String,
    starBalance: Long,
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
                canAfford = starBalance >= theme.cost,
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
    canAfford: Boolean,
    onActivate: () -> Unit,
    onPurchase: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeBorder = if (isActive) {
        BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
    }

    Card(
        onClick = {
            when {
                isActive -> Unit
                isOwned -> onActivate()
                else -> onPurchase()
            }
        },
        modifier = modifier.fillMaxWidth(),
        shape = BoutiqueTokens.CardShape,
        border = activeBorder,
        colors = CardDefaults.cardColors(
            containerColor = if (isActive) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.30f)
            } else {
                MaterialTheme.colorScheme.surface
            },
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isActive) 3.dp else 1.dp),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Box(modifier = Modifier.clip(RoundedCornerShape(14.dp))) {
                ThemeScenicBanner(
                    themeConfig = themeConfig,
                    avatarConfig = avatarConfig,
                    height = 96.dp,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "${theme.icon} ${theme.name}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        if (theme.tier != AvatarTier.STARTER && !isOwned) {
                            BoutiqueTierPill(tier = theme.tier, label = theme.tier.label)
                        }
                    }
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
                    isActive -> BoutiqueStatusPill(
                        label = stringResource(CoreUiR.string.rewards_active),
                        isActive = true,
                    )
                    isOwned -> StudyBuddyOutlinedButton(
                        text = stringResource(CoreUiR.string.rewards_activate),
                        onClick = onActivate,
                    )
                    else -> BoutiquePricePill(
                        cost = theme.cost,
                        canAfford = canAfford,
                    )
                }
            }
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
    starBalance: Long,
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
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            BoutiqueSectionHeader(
                title = stringResource(CoreUiR.string.rewards_celebrations),
                count = RewardCatalog.effects.size,
            )
        }

        val chunkedCelebrations = RewardCatalog.effects.chunked(2)
        itemsIndexed(items = chunkedCelebrations) { index, rowItems ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItemAppearance(index),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                rowItems.forEach { effect ->
                    val isOwned = effect.id in ownedItemIds
                    val isActive = effect.id == activeEffect
                    EffectCard(
                        item = effect,
                        isOwned = isOwned,
                        isActive = isActive,
                        canAfford = starBalance >= effect.cost,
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
            BoutiqueSectionHeader(
                title = stringResource(CoreUiR.string.rewards_sounds),
                count = RewardCatalog.sounds.size,
            )
        }

        itemsIndexed(items = RewardCatalog.sounds, key = { _, it -> it.id }) { index, sound ->
            SoundCard(
                item = sound,
                isOwned = sound.id in ownedItemIds,
                isActive = sound.id == activeSound,
                canAfford = starBalance >= sound.cost,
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
    canAfford: Boolean,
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
        shape = BoutiqueTokens.CardShape,
        border = if (isActive) {
            BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
        },
        colors = CardDefaults.cardColors(
            containerColor = when {
                isActive -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.30f)
                isOwned -> MaterialTheme.colorScheme.surface
                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            },
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isActive) 3.dp else 1.dp),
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
            Spacer(modifier = Modifier.height(6.dp))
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
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    modifier = Modifier.bounceClick(onClick = onPreview),
                    shape = BoutiqueTokens.PillShape,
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
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
                when {
                    isActive -> BoutiqueStatusPill(
                        label = stringResource(CoreUiR.string.rewards_active),
                        isActive = true,
                    )
                    isOwned -> BoutiqueStatusPill(
                        label = stringResource(CoreUiR.string.rewards_equip),
                        isActive = false,
                        modifier = Modifier.bounceClick(onClick = onActivate),
                    )
                    else -> BoutiquePricePill(
                        cost = item.cost,
                        canAfford = canAfford,
                    )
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
    canAfford: Boolean,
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
        shape = BoutiqueTokens.CardShape,
        border = if (isActive) {
            BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
        },
        colors = CardDefaults.cardColors(
            containerColor = when {
                isActive -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.30f)
                isOwned -> MaterialTheme.colorScheme.surface
                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            },
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isActive) 3.dp else 1.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = item.icon,
                fontSize = 26.sp,
            )
            Spacer(modifier = Modifier.width(12.dp))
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
                isActive -> BoutiqueStatusPill(
                    label = stringResource(CoreUiR.string.rewards_active),
                    isActive = true,
                )
                isOwned -> StudyBuddyOutlinedButton(
                    text = stringResource(CoreUiR.string.rewards_equip),
                    onClick = onActivate,
                )
                else -> BoutiquePricePill(
                    cost = item.cost,
                    canAfford = canAfford,
                )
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
        shape = BoutiqueTokens.CardShape,
        border = if (isEquipped) {
            BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
        },
        colors = CardDefaults.cardColors(
            containerColor = when {
                isEquipped -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.30f)
                isUnlocked -> MaterialTheme.colorScheme.surface
                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            },
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isEquipped) 3.dp else 1.dp),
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
                    isEquipped -> BoutiqueStatusPill(
                        label = stringResource(CoreUiR.string.rewards_equipped),
                        isActive = true,
                        modifier = Modifier.bounceClick(onClick = onEquip),
                    )
                    isUnlocked -> StudyBuddyOutlinedButton(
                        text = stringResource(CoreUiR.string.rewards_equip),
                        onClick = onEquip,
                    )
                    else -> LockedBadge()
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
                            .clip(BoutiqueTokens.PillShape),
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
        shape = BoutiqueTokens.PillShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(13.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = stringResource(CoreUiR.string.locked),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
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

// endregion
