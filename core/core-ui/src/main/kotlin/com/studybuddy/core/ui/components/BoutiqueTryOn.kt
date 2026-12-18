package com.studybuddy.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.studybuddy.core.domain.model.AvatarConfig
import com.studybuddy.core.domain.model.RewardCategory
import com.studybuddy.core.domain.model.RewardItem
import com.studybuddy.core.ui.R
import com.studybuddy.core.ui.avatar.AvatarAccessoryDrawables
import com.studybuddy.core.ui.avatar.AvatarCharacterRegistry

/** Shared by tiles, the dressing stage and both purchase paths. Null means this buddy cannot wear it. */
fun AvatarConfig.tryOn(item: RewardItem): AvatarConfig? {
    val points = AvatarCharacterRegistry.getSpec(bodyId).attachmentPoints
    return when (item.category) {
        RewardCategory.CHARACTER -> copy(bodyId = item.id.removePrefix("char_"))
        RewardCategory.HAT -> if (points.supportsHat || item.id == "hat_none") copy(hatId = item.id) else null
        RewardCategory.FACE -> if (points.supportsEyewear || !AvatarAccessoryDrawables.isEyewear(item.id)) {
            copy(faceId = item.id)
        } else {
            null
        }
        RewardCategory.OUTFIT -> copy(outfitId = item.id)
        RewardCategory.PET -> copy(petId = item.id)
        else -> null
    }
}

fun AvatarConfig.withoutAccessory(category: RewardCategory): AvatarConfig = when (category) {
    RewardCategory.HAT -> copy(hatId = "hat_none")
    RewardCategory.FACE -> copy(faceId = "face_none")
    RewardCategory.OUTFIT -> copy(outfitId = "outfit_none")
    RewardCategory.PET -> copy(petId = "pet_none")
    else -> this
}

@Composable
fun BoutiqueRewardTile(
    item: RewardItem,
    avatar: AvatarConfig,
    owned: Boolean,
    previewing: Boolean,
    balance: Long,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val fitted = avatar.tryOn(item)
    BoutiqueItemTile(
        name = item.name,
        isEquipped = fitted == avatar,
        isOwned = owned,
        cost = item.cost,
        canAfford = balance >= item.cost,
        equippedLabel = stringResource(R.string.rewards_equipped),
        ownedLabel = stringResource(R.string.rewards_owned),
        onClick = onSelect,
        modifier = modifier,
        tier = item.tier,
        tierLabel = item.tier.label,
        isPreviewing = previewing,
        isCompatible = fitted != null,
    ) {
        when {
            item.category == RewardCategory.CHARACTER ->
                CharacterPreview(characterId = item.id.removePrefix("char_"), size = 76.dp)
            item.id.endsWith("_none") ->
                Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(36.dp))
            else -> AccessoryPreview(itemId = item.id, size = 64.dp)
        }
    }
}

/** Reserve space for browsing even in landscape and at large accessibility font sizes. */
@Composable
fun BoutiqueDressingRoom(
    avatar: AvatarConfig,
    preview: RewardItem?,
    ownedIds: Set<String>,
    balance: Long,
    busy: Boolean,
    onWear: () -> Unit,
    onPurchase: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    catalog: @Composable (Modifier) -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val stageHeight = maxHeight
        val wide = maxWidth >= 660.dp || (maxWidth >= 500.dp && maxHeight < 420.dp)
        val size = if (wide) {
            minOf(maxWidth * 0.32f, maxHeight * 0.5f, 280.dp)
        } else {
            minOf(maxHeight * 0.28f, 186.dp)
        }
        val stage: @Composable (Modifier) -> Unit = { stageModifier ->
            Column(
                modifier = stageModifier.verticalScroll(rememberScrollState()).padding(horizontal = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ThemedAvatarStage(
                    config = preview?.let(avatar::tryOn) ?: avatar,
                    avatarSize = size,
                    showTitleBadge = preview == null && stageHeight >= 500.dp,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (preview != null) {
                    TryOnActions(
                        avatar = avatar,
                        item = preview,
                        owned = preview.id in ownedIds,
                        balance = balance,
                        busy = busy,
                        onWear = onWear,
                        onPurchase = onPurchase,
                        onCancel = onCancel,
                    )
                }
            }
        }
        if (wide) {
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                stage(Modifier.weight(0.4f))
                catalog(Modifier.weight(0.6f))
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                stage(Modifier.fillMaxWidth().heightIn(max = stageHeight * 0.56f))
                catalog(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun TryOnActions(
    avatar: AvatarConfig,
    item: RewardItem,
    owned: Boolean,
    balance: Long,
    busy: Boolean,
    onWear: () -> Unit,
    onPurchase: () -> Unit,
    onCancel: () -> Unit,
) {
    val fitted = avatar.tryOn(item)
    val equipped = avatar == fitted
    val remove = item.id.endsWith("_none") || equipped
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
    ) {
        Column(modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite }) {
            Text(item.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            if (!owned && fitted != null && balance < item.cost) {
                Text(
                    stringResource(R.string.boutique_more_stars, item.cost - balance),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        when {
            fitted == null -> AccessoryPreview(item.id, size = 40.dp)
            equipped && (item.id.endsWith("_none") || item.category == RewardCategory.CHARACTER) ->
                BoutiqueStatusPill(stringResource(R.string.rewards_equipped), isActive = true)
            owned -> Button(onClick = onWear, enabled = !busy) {
                Text(stringResource(if (remove) R.string.boutique_remove else R.string.boutique_wear))
            }
            else -> Button(onClick = onPurchase, enabled = !busy && balance >= item.cost) {
                Text(stringResource(R.string.rewards_buy_item, item.cost))
            }
        }
        IconButton(onClick = onCancel, enabled = !busy) {
            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cancel))
        }
    }
    if (fitted == null) {
        Text(
            stringResource(
                if (item.category == RewardCategory.HAT) {
                    R.string.avatar_hat_not_supported_hint
                } else {
                    R.string.avatar_eyewear_not_supported_hint
                },
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 6.dp),
        )
    }
}

/** Only these explicit actions spend stars. Previewing and dismissing never write to a profile. */
@Composable
fun BoutiqueCheckout(
    item: RewardItem,
    balance: Long,
    missingStars: Long?,
    busy: Boolean,
    onBuy: () -> Unit,
    onDismiss: () -> Unit,
    onBuyAndWear: (() -> Unit)? = null,
    artwork: @Composable () -> Unit,
) {
    val remaining = balance - item.cost
    val missing = missingStars ?: (-remaining).coerceAtLeast(0L)
    val enabled = !busy && missing == 0L
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        shape = BoutiqueTokens.HeroShape,
        title = { Text(item.name, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            ) {
                artwork()
                Text(
                    text = if (missing > 0) {
                        stringResource(R.string.boutique_more_stars, missing)
                    } else {
                        stringResource(R.string.boutique_balance, item.cost, remaining)
                    },
                    color = if (missing > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
            }
        },
        confirmButton = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (onBuyAndWear != null) {
                    Button(onClick = onBuyAndWear, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.boutique_buy_wear, item.cost))
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = onDismiss, enabled = !busy) { Text(stringResource(R.string.cancel)) }
                    Spacer(Modifier.weight(1f))
                    FilledTonalButton(onClick = onBuy, enabled = enabled) {
                        Text(stringResource(R.string.rewards_buy_item, item.cost))
                    }
                }
            }
        },
    )
}
