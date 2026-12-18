package com.studybuddy.feature.avatar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.studybuddy.core.domain.model.AvatarConfig
import com.studybuddy.core.domain.model.RewardCatalog
import com.studybuddy.core.domain.model.RewardCategory
import com.studybuddy.core.ui.R as CoreUiR
import com.studybuddy.core.ui.adaptive.AdaptiveDimensDefaults
import com.studybuddy.core.ui.adaptive.LayoutType
import com.studybuddy.core.ui.adaptive.LocalLayoutType
import com.studybuddy.core.ui.components.BoutiqueCheckout
import com.studybuddy.core.ui.components.BoutiqueDressingRoom
import com.studybuddy.core.ui.components.BoutiquePillTabBar
import com.studybuddy.core.ui.components.BoutiqueRewardTile
import com.studybuddy.core.ui.components.BoutiqueSectionHeader
import com.studybuddy.core.ui.components.BoutiqueSnackbarHost
import com.studybuddy.core.ui.components.BoutiqueTabItem
import com.studybuddy.core.ui.components.BoutiqueTokens
import com.studybuddy.core.ui.components.LoadingState
import com.studybuddy.core.ui.components.PointsBadge
import com.studybuddy.core.ui.components.RewardReveal
import com.studybuddy.core.ui.components.ThemedAvatarStage
import com.studybuddy.core.ui.components.tryOn
import com.studybuddy.core.ui.modifier.animateItemAppearance
import com.studybuddy.core.ui.sound.SoundCue
import com.studybuddy.core.ui.sound.SoundEffectPlayer
import com.studybuddy.core.ui.theme.StudyBuddyTheme
import kotlinx.coroutines.launch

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

    val context = LocalContext.current
    LaunchedEffect(viewModel, context) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is AvatarClosetEffect.PurchaseSuccess -> {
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
                AvatarClosetEffect.Equipped -> SoundEffectPlayer.play(SoundCue.EQUIP)
                AvatarClosetEffect.ShowError -> launch {
                    snackbarHostState.showSnackbar(context.getString(CoreUiR.string.boutique_failed))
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
        snackbarHost = { BoutiqueSnackbarHost(snackbarHostState) },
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
                BoutiqueDressingRoom(
                    avatar = config,
                    preview = state.previewItem,
                    ownedIds = state.ownedItemIds,
                    balance = state.starBalance,
                    busy = state.busy,
                    onWear = { onIntent(AvatarClosetIntent.WearPreview) },
                    onPurchase = { state.previewItem?.let { onIntent(AvatarClosetIntent.RequestPurchase(it)) } },
                    onCancel = { onIntent(AvatarClosetIntent.CancelPreview) },
                    modifier = Modifier.widthIn(max = BoutiqueTokens.MaxContentWidth),
                ) { catalogModifier ->
                    Column(catalogModifier.fillMaxSize()) {
                        BoutiquePillTabBar(
                            tabs = ClosetTab.entries.map {
                                BoutiqueTabItem(
                                    stringResource(it.labelRes),
                                    icon = it.tabIcon,
                                )
                            },
                            selectedIndex = state.selectedTab.ordinal,
                            onSelect = { onIntent(AvatarClosetIntent.SelectTab(ClosetTab.entries[it])) },
                        )
                        ClosetGrid(state, config, onIntent, Modifier.weight(1f))
                    }
                }
            }
        }
    }

    state.showPurchaseDialog?.let { item ->
        BoutiqueCheckout(
            item = item,
            balance = state.starBalance,
            missingStars = state.missingStars,
            busy = state.busy,
            onBuy = { onIntent(AvatarClosetIntent.BuyOnly) },
            onBuyAndWear = { onIntent(AvatarClosetIntent.ConfirmPurchase) },
            onDismiss = { onIntent(AvatarClosetIntent.DismissPurchaseDialog) },
        ) {
            ThemedAvatarStage(config.tryOn(item) ?: config, avatarSize = 152.dp, showTitleBadge = false)
        }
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

@Composable
private fun ClosetGrid(
    state: AvatarClosetState,
    config: AvatarConfig,
    onIntent: (AvatarClosetIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val (mine, locked) = remember(state.selectedTab, state.ownedItemIds) {
        val items = when (state.selectedTab) {
            ClosetTab.CHARACTERS -> RewardCatalog.characterItems.sortedBy { it.cost }
            ClosetTab.HATS -> RewardCatalog.hats
            ClosetTab.FACE -> RewardCatalog.faceAccessories
            ClosetTab.OUTFITS -> RewardCatalog.outfits
            ClosetTab.PETS -> RewardCatalog.pets
        }
        items.partition { it.id in state.ownedItemIds }
    }
    val groups = listOf(CoreUiR.string.boutique_owned to mine, CoreUiR.string.boutique_locked to locked)
    androidx.compose.runtime.key(state.selectedTab, state.profileId) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = AdaptiveDimensDefaults.current().avatarCellMinSize),
            modifier = modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            groups.forEach { (title, items) ->
                if (items.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        BoutiqueSectionHeader(stringResource(title), count = items.size)
                    }
                }
                itemsIndexed(items, key = { _, item -> item.id }) { index, item ->
                    BoutiqueRewardTile(
                        item = item,
                        avatar = config,
                        owned = item.id in state.ownedItemIds,
                        previewing = state.previewItem == item,
                        balance = state.starBalance,
                        onSelect = {
                            SoundEffectPlayer.play(SoundCue.TAP)
                            if (item.category == RewardCategory.CHARACTER) {
                                onIntent(AvatarClosetIntent.SelectCharacter(item.id.removePrefix("char_")))
                            } else {
                                onIntent(AvatarClosetIntent.SelectAccessory(item.category, item.id))
                            }
                        },
                        modifier = Modifier.animateItemAppearance(index.coerceAtMost(5)),
                    )
                }
            }
        }
    }
}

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
