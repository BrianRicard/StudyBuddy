package com.studybuddy.feature.avatar

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.studybuddy.core.domain.model.AvatarConfig
import com.studybuddy.core.domain.model.AvatarTier
import com.studybuddy.core.domain.model.CharacterBody
import com.studybuddy.core.domain.model.RewardCatalog
import com.studybuddy.core.domain.model.RewardCategory
import com.studybuddy.core.domain.model.RewardItem
import com.studybuddy.core.ui.R as CoreUiR
import com.studybuddy.core.ui.adaptive.AdaptiveDimensDefaults
import com.studybuddy.core.ui.adaptive.LayoutType
import com.studybuddy.core.ui.adaptive.LocalLayoutType
import com.studybuddy.core.ui.avatar.AvatarAccessoryDrawables
import com.studybuddy.core.ui.avatar.AvatarCharacterRegistry
import com.studybuddy.core.ui.components.AccessoryPreview
import com.studybuddy.core.ui.components.CharacterPreview
import com.studybuddy.core.ui.components.LoadingState
import com.studybuddy.core.ui.components.PointsBadge
import com.studybuddy.core.ui.components.StudyBuddyButton
import com.studybuddy.core.ui.components.StudyBuddyOutlinedButton
import com.studybuddy.core.ui.components.ThemedAvatarStage
import com.studybuddy.core.ui.modifier.animateItemAppearance
import com.studybuddy.core.ui.modifier.bounceClick
import com.studybuddy.core.ui.theme.PointsGold
import com.studybuddy.core.ui.theme.StudyBuddyTheme
import com.studybuddy.core.ui.theme.ensureContrastWith

/**
 * Entry-point composable for the Avatar Closet screen.
 * Wires [AvatarClosetViewModel] to the stateless [AvatarClosetContent].
 */
@Composable
fun AvatarClosetScreen(
    modifier: Modifier = Modifier,
    onNavigateBack: () -> Unit = {},
    onNavigateToShop: () -> Unit = {},
    viewModel: AvatarClosetViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is AvatarClosetEffect.PurchaseSuccess -> {
                    snackbarHostState.showSnackbar("Unlocked & equipped ${effect.itemName}!")
                }
                is AvatarClosetEffect.ShowError -> {
                    snackbarHostState.showSnackbar(effect.message)
                }
            }
        }
    }

    AvatarClosetContent(
        state = state,
        onIntent = viewModel::onIntent,
        modifier = modifier,
        onNavigateBack = onNavigateBack,
        onNavigateToShop = onNavigateToShop,
        snackbarHostState = snackbarHostState,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AvatarClosetContent(
    state: AvatarClosetState,
    onIntent: (AvatarClosetIntent) -> Unit,
    modifier: Modifier = Modifier,
    onNavigateBack: () -> Unit = {},
    onNavigateToShop: () -> Unit = {},
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    val config = state.avatarConfig ?: AvatarConfig.default()

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(CoreUiR.string.avatar_title)) },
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
                        onClick = onNavigateToShop,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.padding(end = 6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Storefront,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(CoreUiR.string.nav_shop),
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
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Hero Avatar Stage
                AvatarPreviewSection(config = config)

                // Category Tabs: Characters, Hats, Face, Outfits, Pets
                ClosetCategoryTabBar(
                    selectedTab = state.selectedTab,
                    onSelectTab = { onIntent(AvatarClosetIntent.SelectTab(it)) },
                )

                // Helpful notice when a character already has built-in headgear or glasses
                val spec = AvatarCharacterRegistry.getSpec(config.bodyId)
                val compatibilityHintRes = when {
                    state.selectedTab == ClosetTab.HATS && !spec.attachmentPoints.supportsHat ->
                        CoreUiR.string.avatar_hat_not_supported_hint
                    state.selectedTab == ClosetTab.FACE && !spec.attachmentPoints.supportsEyewear ->
                        CoreUiR.string.avatar_eyewear_not_supported_hint
                    else -> null
                }
                if (compatibilityHintRes != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(compatibilityHintRes),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                when (state.selectedTab) {
                    ClosetTab.CHARACTERS -> CharacterGrid(
                        characters = RewardCatalog.characters,
                        selectedBodyId = config.bodyId,
                        ownedItemIds = state.ownedItemIds,
                        onSelect = { onIntent(AvatarClosetIntent.SelectCharacter(it)) },
                        modifier = Modifier.weight(1f),
                    )
                    ClosetTab.HATS -> AccessoryGrid(
                        items = RewardCatalog.hats,
                        selectedItemId = config.hatId,
                        ownedItemIds = state.ownedItemIds,
                        isIncompatible = { !it.id.endsWith("_none") && !spec.attachmentPoints.supportsHat },
                        onSelect = {
                            onIntent(AvatarClosetIntent.SelectAccessory(RewardCategory.HAT, it))
                        },
                        modifier = Modifier.weight(1f),
                    )
                    ClosetTab.FACE -> AccessoryGrid(
                        items = RewardCatalog.faceAccessories,
                        selectedItemId = config.faceId,
                        ownedItemIds = state.ownedItemIds,
                        isIncompatible = {
                            !spec.attachmentPoints.supportsEyewear && AvatarAccessoryDrawables.isEyewear(it.id)
                        },
                        onSelect = {
                            onIntent(AvatarClosetIntent.SelectAccessory(RewardCategory.FACE, it))
                        },
                        modifier = Modifier.weight(1f),
                    )
                    ClosetTab.OUTFITS -> AccessoryGrid(
                        items = RewardCatalog.outfits,
                        selectedItemId = config.outfitId,
                        ownedItemIds = state.ownedItemIds,
                        onSelect = {
                            onIntent(AvatarClosetIntent.SelectAccessory(RewardCategory.OUTFIT, it))
                        },
                        modifier = Modifier.weight(1f),
                    )
                    ClosetTab.PETS -> AccessoryGrid(
                        items = RewardCatalog.pets,
                        selectedItemId = config.petId,
                        ownedItemIds = state.ownedItemIds,
                        onSelect = {
                            onIntent(AvatarClosetIntent.SelectAccessory(RewardCategory.PET, it))
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

    // Purchase confirmation dialog with live try-on preview
    state.showPurchaseDialog?.let { item ->
        PurchaseDialog(
            item = item,
            currentConfig = config,
            errorMessage = state.purchaseError,
            onConfirm = { onIntent(AvatarClosetIntent.ConfirmPurchase) },
            onDismiss = { onIntent(AvatarClosetIntent.DismissPurchaseDialog) },
        )
    }
}

// region Category Tabs

@Composable
private fun ClosetCategoryTabBar(
    selectedTab: ClosetTab,
    onSelectTab: (ClosetTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    ScrollableTabRow(
        selectedTabIndex = selectedTab.ordinal,
        modifier = modifier.fillMaxWidth(),
        edgePadding = 12.dp,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        ClosetTab.entries.forEach { tab ->
            Tab(
                selected = tab == selectedTab,
                onClick = { onSelectTab(tab) },
                text = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Image(
                            painter = painterResource(tab.iconRes),
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = stringResource(tab.labelRes),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (tab == selectedTab) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                        )
                    }
                },
            )
        }
    }
}

private val ClosetTab.iconRes: Int
    @DrawableRes get() = when (this) {
        ClosetTab.CHARACTERS -> CoreUiR.drawable.ic_shop_characters
        ClosetTab.HATS -> CoreUiR.drawable.ic_category_hats
        ClosetTab.FACE -> CoreUiR.drawable.ic_category_glasses
        ClosetTab.OUTFITS -> CoreUiR.drawable.ic_category_outfit
        ClosetTab.PETS -> CoreUiR.drawable.ic_category_pets
    }

private val ClosetTab.labelRes: Int
    get() = when (this) {
        ClosetTab.CHARACTERS -> CoreUiR.string.avatar_tab_characters
        ClosetTab.HATS -> CoreUiR.string.avatar_tab_hats
        ClosetTab.FACE -> CoreUiR.string.avatar_tab_face
        ClosetTab.OUTFITS -> CoreUiR.string.avatar_tab_outfits
        ClosetTab.PETS -> CoreUiR.string.avatar_tab_pets
    }

// endregion

// region Avatar Preview

@Composable
private fun AvatarPreviewSection(
    config: AvatarConfig,
    modifier: Modifier = Modifier,
) {
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp
    val heroSize = minOf(
        AdaptiveDimensDefaults.current().avatarHeroSize,
        screenHeight * HERO_MAX_SCREEN_FRACTION,
    )

    ThemedAvatarStage(
        config = config,
        avatarSize = heroSize,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
    )
}

// endregion

// region Character Grid

@Composable
private fun CharacterGrid(
    characters: List<CharacterBody>,
    selectedBodyId: String,
    ownedItemIds: Set<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val sortedCharacters = remember(characters) {
        characters.sortedWith(
            compareBy<CharacterBody> {
                RewardCatalog.getCharacterItem(it.id)?.tier?.ordinal ?: 0
            }.thenBy {
                RewardCatalog.getCharacterItem(it.id)?.cost ?: 0
            },
        )
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = AdaptiveDimensDefaults.current().avatarCellMinSize),
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        itemsIndexed(items = sortedCharacters, key = { _, item -> item.id }) { index, character ->
            val isOwned = RewardCatalog.isCharacterOwned(character.id, ownedItemIds)
            val isSelected = character.id == selectedBodyId
            val charItem = RewardCatalog.getCharacterItem(character.id)

            CharacterCard(
                character = character,
                isOwned = isOwned,
                isSelected = isSelected,
                cost = charItem?.cost ?: 0,
                tier = charItem?.tier ?: AvatarTier.STARTER,
                onClick = { onSelect(character.id) },
                modifier = Modifier.animateItemAppearance(index),
            )
        }
    }
}

@Composable
private fun AccessoryGrid(
    items: List<RewardItem>,
    selectedItemId: String,
    ownedItemIds: Set<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    isIncompatible: (RewardItem) -> Boolean = { false },
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = AdaptiveDimensDefaults.current().avatarCellMinSize),
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        itemsIndexed(items = items, key = { _, item -> item.id }) { index, item ->
            val isOwned = item.id in ownedItemIds
            val isSelected = item.id == selectedItemId

            AccessoryCard(
                item = item,
                isOwned = isOwned,
                isSelected = isSelected,
                isIncompatible = isIncompatible(item),
                onClick = { onSelect(item.id) },
                modifier = Modifier.animateItemAppearance(index),
            )
        }
    }
}

@Composable
private fun AccessoryCard(
    item: RewardItem,
    isOwned: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isIncompatible: Boolean = false,
) {
    val accent = MaterialTheme.colorScheme.primary
        .ensureContrastWith(MaterialTheme.colorScheme.surface, ACCENT_MIN_CONTRAST)
    val isNoneItem = item.id.endsWith("_none")
    val tierBorder = when (item.tier) {
        AvatarTier.EPIC -> BorderStroke(
            width = 2.dp,
            brush = Brush.linearGradient(colors = listOf(EpicPurple, EpicPurpleLight)),
        )
        AvatarTier.LEGENDARY -> BorderStroke(
            width = 2.dp,
            brush = Brush.linearGradient(colors = listOf(LegendaryGold, LegendaryAmber, LegendaryGold)),
        )
        else -> null
    }

    Card(
        modifier = modifier
            .aspectRatio(0.85f)
            .alpha(if (isIncompatible) INCOMPATIBLE_CARD_ALPHA else 1f)
            .semantics { selected = isSelected }
            .bounceClick(onClick),
        shape = MaterialTheme.shapes.medium,
        border = tierBorder,
        colors = CardDefaults.cardColors(
            containerColor = if (isOwned) {
                MaterialTheme.colorScheme.surface
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
            },
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = when {
                !isOwned -> 0.dp
                isSelected -> 4.dp
                else -> 1.dp
            },
        ),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (isSelected) {
                        Modifier
                            .padding(SELECTION_RING_INSET)
                            .border(SELECTION_RING_WIDTH, accent, MaterialTheme.shapes.small)
                    } else {
                        Modifier
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            val labelHeight = with(LocalDensity.current) {
                MaterialTheme.typography.labelMedium.lineHeight.toDp()
            }
            val artSize = (maxHeight - labelHeight - CARD_CHROME)
                .coerceIn(0.dp, maxWidth * CHARACTER_SIZE_FRACTION)

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(
                    start = CARD_PADDING,
                    end = CARD_PADDING,
                    top = CARD_PADDING,
                    bottom = CARD_PADDING + BADGE_BAND,
                ),
            ) {
                if (isNoneItem) {
                    Box(
                        modifier = Modifier.size(artSize),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Block,
                            contentDescription = item.name,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.size(artSize * 0.55f),
                        )
                    }
                } else {
                    AccessoryPreview(
                        itemId = item.id,
                        size = artSize,
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isSelected) accent else Color.Unspecified,
                    fontWeight = if (isSelected) FontWeight.Bold else null,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (isSelected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .size(SELECTION_CHIP_SIZE)
                        .background(accent, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = stringResource(CoreUiR.string.rewards_equipped),
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            if (item.tier == AvatarTier.EPIC || item.tier == AvatarTier.LEGENDARY) {
                TierBadge(
                    tier = item.tier,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(4.dp),
                )
            }

            if (!isOwned && !isSelected) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp)
                        .size(16.dp),
                )
            }

            if (!isOwned && !isSelected && item.cost > 0) {
                CostBadge(
                    cost = item.cost,
                    tier = item.tier,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp),
                )
            }
        }
    }
}

@Composable
private fun CharacterCard(
    character: CharacterBody,
    isOwned: Boolean,
    isSelected: Boolean,
    cost: Int,
    tier: AvatarTier,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
        .ensureContrastWith(MaterialTheme.colorScheme.surface, ACCENT_MIN_CONTRAST)
    val tierBorder = when (tier) {
        AvatarTier.EPIC -> BorderStroke(
            width = 2.dp,
            brush = Brush.linearGradient(
                colors = listOf(EpicPurple, EpicPurpleLight),
            ),
        )
        AvatarTier.LEGENDARY -> BorderStroke(
            width = 2.dp,
            brush = Brush.linearGradient(
                colors = listOf(LegendaryGold, LegendaryAmber, LegendaryGold),
            ),
        )
        else -> null
    }

    Card(
        modifier = modifier
            .aspectRatio(0.85f)
            .semantics { selected = isSelected }
            .bounceClick(onClick),
        shape = MaterialTheme.shapes.medium,
        border = tierBorder,
        colors = CardDefaults.cardColors(
            containerColor = if (isOwned) {
                MaterialTheme.colorScheme.surface
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
            },
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = when {
                !isOwned -> 0.dp
                isSelected -> 4.dp
                else -> 1.dp
            },
        ),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (isSelected) {
                        Modifier
                            .padding(SELECTION_RING_INSET)
                            .border(SELECTION_RING_WIDTH, accent, MaterialTheme.shapes.small)
                    } else {
                        Modifier
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            val labelHeight = with(LocalDensity.current) {
                MaterialTheme.typography.labelMedium.lineHeight.toDp()
            }
            val artSize = (maxHeight - labelHeight - CARD_CHROME)
                .coerceIn(0.dp, maxWidth * CHARACTER_SIZE_FRACTION)

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(
                    start = CARD_PADDING,
                    end = CARD_PADDING,
                    top = CARD_PADDING,
                    bottom = CARD_PADDING + BADGE_BAND,
                ),
            ) {
                CharacterPreview(
                    characterId = character.id,
                    size = artSize,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = character.name,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isSelected) accent else Color.Unspecified,
                    fontWeight = if (isSelected) FontWeight.Bold else null,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (isSelected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .size(SELECTION_CHIP_SIZE)
                        .background(accent, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = stringResource(CoreUiR.string.rewards_equipped),
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            if (tier == AvatarTier.EPIC || tier == AvatarTier.LEGENDARY) {
                TierBadge(
                    tier = tier,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(4.dp),
                )
            }

            if (!isOwned && !isSelected) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp)
                        .size(16.dp),
                )
            }

            if (!isOwned && !isSelected && cost > 0) {
                CostBadge(
                    cost = cost,
                    tier = tier,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp),
                )
            }
        }
    }
}

@Composable
private fun TierBadge(
    tier: AvatarTier,
    modifier: Modifier = Modifier,
) {
    val (bgColor, textColor) = when (tier) {
        AvatarTier.EPIC -> EpicPurple.copy(alpha = 0.15f) to EpicPurple
        AvatarTier.LEGENDARY -> LegendaryGold.copy(alpha = 0.15f) to LegendaryAmber
        else -> return
    }

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraSmall,
        color = bgColor,
    ) {
        Text(
            text = tier.label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
        )
    }
}

@Composable
private fun CostBadge(
    cost: Int,
    tier: AvatarTier = AvatarTier.STARTER,
    modifier: Modifier = Modifier,
) {
    val bgColor = when (tier) {
        AvatarTier.EPIC -> EpicPurple.copy(alpha = 0.15f)
        AvatarTier.LEGENDARY -> LegendaryGold.copy(alpha = 0.15f)
        else -> PointsGold.copy(alpha = 0.22f)
    }
    val textColor = when (tier) {
        AvatarTier.EPIC -> EpicPurple
        AvatarTier.LEGENDARY -> LegendaryAmber
        else -> MaterialTheme.colorScheme.onSurface
    }

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = bgColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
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
                color = textColor,
            )
        }
    }
}

// endregion

// region Purchase Dialog

@Composable
private fun PurchaseDialog(
    item: RewardItem,
    currentConfig: AvatarConfig,
    errorMessage: String?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val previewConfig = remember(currentConfig, item) {
        when (item.category) {
            RewardCategory.CHARACTER -> currentConfig.copy(bodyId = item.id.removePrefix("char_"))
            RewardCategory.HAT -> currentConfig.copy(hatId = item.id)
            RewardCategory.FACE -> currentConfig.copy(faceId = item.id)
            RewardCategory.OUTFIT -> currentConfig.copy(outfitId = item.id)
            RewardCategory.PET -> currentConfig.copy(petId = item.id)
            else -> currentConfig
        }
    }

    val currentSpec = AvatarCharacterRegistry.getSpec(currentConfig.bodyId).attachmentPoints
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
            Text(text = stringResource(CoreUiR.string.avatar_get_item, item.name))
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
                        item.category == RewardCategory.PET -> ThemedAvatarStage(
                        config = previewConfig,
                        avatarSize = 118.dp,
                        showTitleBadge = false,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    else -> Text(
                        text = item.icon,
                        style = MaterialTheme.typography.displaySmall,
                        textAlign = TextAlign.Center,
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(CoreUiR.string.avatar_cost_message, item.cost),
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
                text = stringResource(CoreUiR.string.avatar_buy_item, item.cost),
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

private const val CHARACTER_SIZE_FRACTION = 0.68f
private const val HERO_MAX_SCREEN_FRACTION = 0.30f
private const val INCOMPATIBLE_CARD_ALPHA = 0.55f
private val SELECTION_RING_WIDTH = 2.5.dp
private val SELECTION_RING_INSET = 3.dp
private const val ACCENT_MIN_CONTRAST = 4.5f
private val SELECTION_CHIP_SIZE = 24.dp
private val CARD_PADDING = 8.dp
private val BADGE_BAND = 24.dp
private val CARD_CHROME = CARD_PADDING * 2 + 4.dp + BADGE_BAND

private val EpicPurple = Color(0xFF9C27B0)
private val EpicPurpleLight = Color(0xFFCE93D8)
private val LegendaryGold = Color(0xFFFFD700)
private val LegendaryAmber = Color(0xFFFFA000)

// region Previews

private fun previewState() = AvatarClosetState(
    avatarConfig = AvatarConfig(
        bodyId = "bunny",
        hatId = "hat_beanie",
        faceId = "face_none",
        outfitId = "outfit_none",
        petId = "pet_none",
    ),
    ownedItemIds = RewardCatalog.starterItemIds,
    starBalance = 250L,
    isLoading = false,
)

@Preview(showBackground = true)
@Composable
private fun AvatarClosetScreenPreview() {
    StudyBuddyTheme {
        AvatarClosetContent(state = previewState(), onIntent = {})
    }
}

@Preview(widthDp = 800, heightDp = 1000)
@Composable
private fun AvatarClosetTabletPreview() {
    CompositionLocalProvider(LocalLayoutType provides LayoutType.MEDIUM) {
        StudyBuddyTheme {
            AvatarClosetContent(state = previewState(), onIntent = {})
        }
    }
}

// endregion
