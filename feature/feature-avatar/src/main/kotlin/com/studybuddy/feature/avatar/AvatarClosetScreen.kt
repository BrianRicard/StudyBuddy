package com.studybuddy.feature.avatar

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.studybuddy.core.ui.components.BoutiqueItemTile
import com.studybuddy.core.ui.components.BoutiquePillTabBar
import com.studybuddy.core.ui.components.BoutiqueTabItem
import com.studybuddy.core.ui.components.BoutiqueTokens
import com.studybuddy.core.ui.components.CharacterPreview
import com.studybuddy.core.ui.components.LoadingState
import com.studybuddy.core.ui.components.PointsBadge
import com.studybuddy.core.ui.components.StudyBuddyButton
import com.studybuddy.core.ui.components.StudyBuddyOutlinedButton
import com.studybuddy.core.ui.components.ThemedAvatarStage
import com.studybuddy.core.ui.modifier.animateItemAppearance
import com.studybuddy.core.ui.theme.StudyBuddyTheme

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
                title = {
                    Text(
                        text = stringResource(CoreUiR.string.avatar_title),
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
                        onClick = onNavigateToShop,
                        shape = BoutiqueTokens.PillShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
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
                        .fillMaxSize()
                        .widthIn(max = BoutiqueTokens.MaxContentWidth),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Hero Avatar Stage
                    AvatarPreviewSection(config = config)

                    // Unified Pill Category Bar
                    val tabs = ClosetTab.entries.map { tab ->
                        BoutiqueTabItem(
                            label = stringResource(tab.labelRes),
                            icon = tab.tabIcon,
                        )
                    }
                    BoutiquePillTabBar(
                        tabs = tabs,
                        selectedIndex = state.selectedTab.ordinal,
                        onSelect = { index ->
                            onIntent(AvatarClosetIntent.SelectTab(ClosetTab.entries[index]))
                        },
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
                        CompatibilityHintBanner(text = stringResource(compatibilityHintRes))
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    when (state.selectedTab) {
                        ClosetTab.CHARACTERS -> CharacterGrid(
                            characters = RewardCatalog.characters,
                            selectedBodyId = config.bodyId,
                            ownedItemIds = state.ownedItemIds,
                            starBalance = state.starBalance,
                            onSelect = { onIntent(AvatarClosetIntent.SelectCharacter(it)) },
                            modifier = Modifier.weight(1f),
                        )
                        ClosetTab.HATS -> AccessoryGrid(
                            items = RewardCatalog.hats,
                            selectedItemId = config.hatId,
                            ownedItemIds = state.ownedItemIds,
                            starBalance = state.starBalance,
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
                            starBalance = state.starBalance,
                            isIncompatible = {
                                !spec.attachmentPoints.supportsEyewear &&
                                    AvatarAccessoryDrawables.isEyewear(it.id)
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
                            starBalance = state.starBalance,
                            onSelect = {
                                onIntent(AvatarClosetIntent.SelectAccessory(RewardCategory.OUTFIT, it))
                            },
                            modifier = Modifier.weight(1f),
                        )
                        ClosetTab.PETS -> AccessoryGrid(
                            items = RewardCatalog.pets,
                            selectedItemId = config.petId,
                            ownedItemIds = state.ownedItemIds,
                            starBalance = state.starBalance,
                            onSelect = {
                                onIntent(AvatarClosetIntent.SelectAccessory(RewardCategory.PET, it))
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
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

@Composable
private fun CompatibilityHintBanner(text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f))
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
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
    }
}

private val ClosetTab.tabIcon: ImageVector
    get() = when (this) {
        ClosetTab.CHARACTERS -> Icons.Rounded.Face
        ClosetTab.HATS -> Icons.Rounded.AutoAwesome
        ClosetTab.FACE -> Icons.Rounded.Visibility
        ClosetTab.OUTFITS -> Icons.Rounded.Checkroom
        ClosetTab.PETS -> Icons.Rounded.Pets
    }

private val ClosetTab.labelRes: Int
    get() = when (this) {
        ClosetTab.CHARACTERS -> CoreUiR.string.avatar_tab_characters
        ClosetTab.HATS -> CoreUiR.string.avatar_tab_hats
        ClosetTab.FACE -> CoreUiR.string.avatar_tab_face
        ClosetTab.OUTFITS -> CoreUiR.string.avatar_tab_outfits
        ClosetTab.PETS -> CoreUiR.string.avatar_tab_pets
    }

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
            .padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

// endregion

// region Grids

@Composable
private fun CharacterGrid(
    characters: List<CharacterBody>,
    selectedBodyId: String,
    ownedItemIds: Set<String>,
    starBalance: Long,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val equippedLabel = stringResource(CoreUiR.string.rewards_equipped)
    val ownedLabel = stringResource(CoreUiR.string.rewards_owned)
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
            val cost = charItem?.cost ?: 0
            val tier = charItem?.tier ?: AvatarTier.STARTER

            BoutiqueItemTile(
                name = character.name,
                isEquipped = isSelected,
                isOwned = isOwned,
                cost = cost,
                canAfford = starBalance >= cost,
                equippedLabel = equippedLabel,
                ownedLabel = ownedLabel,
                tier = tier,
                tierLabel = tier.label,
                onClick = { onSelect(character.id) },
                modifier = Modifier.animateItemAppearance(index),
            ) {
                CharacterPreview(
                    characterId = character.id,
                    size = 64.dp,
                )
            }
        }
    }
}

@Composable
private fun AccessoryGrid(
    items: List<RewardItem>,
    selectedItemId: String,
    ownedItemIds: Set<String>,
    starBalance: Long,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    isIncompatible: (RewardItem) -> Boolean = { false },
) {
    val equippedLabel = stringResource(CoreUiR.string.rewards_equipped)
    val ownedLabel = stringResource(CoreUiR.string.rewards_owned)

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = AdaptiveDimensDefaults.current().avatarCellMinSize),
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        itemsIndexed(items = items, key = { _, item -> item.id }) { index, item ->
            val isOwned = item.cost == 0 || item.id in ownedItemIds
            val isSelected = item.id == selectedItemId
            val incompatible = isIncompatible(item)
            val isNone = item.id.endsWith("_none")

            BoutiqueItemTile(
                name = item.name,
                isEquipped = isSelected,
                isOwned = isOwned,
                cost = item.cost,
                canAfford = starBalance >= item.cost,
                equippedLabel = equippedLabel,
                ownedLabel = ownedLabel,
                tier = item.tier,
                tierLabel = item.tier.label,
                onClick = { onSelect(item.id) },
                modifier = Modifier
                    .animateItemAppearance(index)
                    .alpha(if (incompatible) INCOMPATIBLE_CARD_ALPHA else 1f),
            ) {
                if (isNone) {
                    Icon(
                        imageVector = Icons.Rounded.Block,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(34.dp),
                    )
                } else {
                    AccessoryPreview(
                        itemId = item.id,
                        size = 58.dp,
                    )
                }
            }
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
        shape = BoutiqueTokens.HeroShape,
        title = {
            Text(
                text = stringResource(CoreUiR.string.avatar_get_item, item.name),
                fontWeight = FontWeight.Bold,
            )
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
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(CoreUiR.string.avatar_cost_message, item.cost),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(10.dp))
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

private const val HERO_MAX_SCREEN_FRACTION = 0.28f
private const val INCOMPATIBLE_CARD_ALPHA = 0.52f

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
