package com.studybuddy.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.studybuddy.core.domain.model.AvatarTier
import com.studybuddy.core.ui.R
import com.studybuddy.core.ui.theme.CorrectGreen
import com.studybuddy.core.ui.theme.PointsGold

/**
 * Shared design tokens for the unified Shop and Avatar Closet boutique experience.
 */
object BoutiqueTokens {
    val CardShape = RoundedCornerShape(20.dp)
    val HeroShape = RoundedCornerShape(24.dp)
    val PillShape = RoundedCornerShape(50)
    val MaxContentWidth = 960.dp

    private val CommonBlue = Color(0xFF2563EB)
    private val RareIndigo = Color(0xFF7C3AED)
    private val EpicPurple = Color(0xFF9333EA)
    private val LegendaryGold = Color(0xFFFFD700)
    private val LegendaryAmber = Color(0xFFD97706)

    /** Single canonical accent color per [AvatarTier] shared across Closet and Shop. */
    fun tierAccentColor(tier: AvatarTier): Color = when (tier) {
        AvatarTier.STARTER -> CorrectGreen
        AvatarTier.COMMON -> CommonBlue
        AvatarTier.RARE -> RareIndigo
        AvatarTier.EPIC -> EpicPurple
        AvatarTier.LEGENDARY -> LegendaryAmber
    }

    /** Optional luminous gradient border for high-tier cards. */
    fun tierGradientBrush(tier: AvatarTier): Brush? = when (tier) {
        AvatarTier.LEGENDARY -> Brush.linearGradient(
            listOf(LegendaryGold, Color(0xFFFFA000), Color(0xFFFFD54F)),
        )
        AvatarTier.EPIC -> Brush.linearGradient(
            listOf(EpicPurple, Color(0xFFD946EF), Color(0xFF8B5CF6)),
        )
        else -> null
    }
}

/**
 * Tab descriptor for [BoutiquePillTabBar].
 */
data class BoutiqueTabItem(
    val label: String,
    val icon: ImageVector? = null,
    val emoji: String? = null,
)

/**
 * Unified scrollable horizontal pill tab bar shared between Avatar Closet and Rewards Shop.
 */
@Composable
fun BoutiquePillTabBar(
    tabs: List<BoutiqueTabItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        itemsIndexed(tabs) { index, tab ->
            val selected = index == selectedIndex
            Surface(
                shape = BoutiqueTokens.PillShape,
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                },
                border = if (selected) {
                    null
                } else {
                    BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                },
                shadowElevation = if (selected) 3.dp else 0.dp,
                modifier = Modifier
                    .clip(BoutiqueTokens.PillShape)
                    .heightIn(min = 48.dp)
                    .semantics { this.selected = selected }
                    .clickable(role = Role.Tab) { onSelect(index) },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (tab.icon != null) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = if (selected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    } else if (tab.emoji != null) {
                        Text(text = tab.emoji, fontSize = 14.sp)
                    }
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * Filter option for [BoutiqueFilterChipBar].
 */
data class BoutiqueFilterOption<T>(
    val value: T,
    val label: String,
    val accentColor: Color? = null,
)

/**
 * Unified scrollable filter chip row so tier filters never clip on compact phones.
 */
@Composable
fun <T> BoutiqueFilterChipBar(
    options: List<BoutiqueFilterOption<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        itemsIndexed(options) { _, option ->
            val isSelected = option.value == selected
            val accent = option.accentColor ?: MaterialTheme.colorScheme.primary
            Surface(
                shape = BoutiqueTokens.PillShape,
                color = if (isSelected) {
                    accent.copy(alpha = 0.16f)
                } else {
                    MaterialTheme.colorScheme.surface
                },
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = if (isSelected) {
                        accent
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                    },
                ),
                modifier = Modifier
                    .clip(BoutiqueTokens.PillShape)
                    .heightIn(min = 48.dp)
                    .semantics { this.selected = isSelected }
                    .clickable(role = Role.RadioButton) { onSelect(option.value) },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    if (option.accentColor != null) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(option.accentColor),
                        )
                    }
                    Text(
                        text = option.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * Unified section header with bold title and subtle item count pill.
 */
@Composable
fun BoutiqueSectionHeader(
    title: String,
    count: Int? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
        )
        if (count != null) {
            Surface(
                shape = BoutiqueTokens.PillShape,
                color = MaterialTheme.colorScheme.surfaceVariant,
            ) {
                Text(
                    text = "$count",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
        }
    }
}

/**
 * Compact tier pill (shown for Rare, Epic, and Legendary items).
 */
@Composable
fun BoutiqueTierPill(
    tier: AvatarTier,
    label: String,
    modifier: Modifier = Modifier,
) {
    val color = BoutiqueTokens.tierAccentColor(tier)
    Surface(
        modifier = modifier,
        shape = BoutiqueTokens.PillShape,
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            maxLines = 1,
        )
    }
}

/**
 * Unified status badge for Equipped / Active / Owned states.
 */
@Composable
fun BoutiqueStatusPill(
    label: String,
    isActive: Boolean,
    modifier: Modifier = Modifier,
) {
    val containerColor = if (isActive) {
        MaterialTheme.colorScheme.primary
    } else {
        CorrectGreen.copy(alpha = 0.14f)
    }
    val contentColor = if (isActive) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    Surface(
        modifier = modifier,
        shape = BoutiqueTokens.PillShape,
        color = containerColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                modifier = Modifier.size(12.dp),
                tint = contentColor,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
            )
        }
    }
}

/**
 * Unified star price badge used across Closet tiles and Shop cards.
 */
@Composable
fun BoutiquePricePill(
    cost: Int,
    canAfford: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val bgColor = if (canAfford) {
        PointsGold.copy(alpha = 0.18f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val borderColor = if (canAfford) {
        PointsGold.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    }
    val fgColor = if (canAfford) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        modifier = modifier,
        shape = BoutiqueTokens.PillShape,
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(
                imageVector = if (canAfford) Icons.Default.Star else Icons.Default.Lock,
                contentDescription = null,
                modifier = Modifier.size(12.dp),
                tint = if (canAfford) Color(0xFFD97706) else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "$cost",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = fgColor,
                maxLines = 1,
            )
        }
    }
}

/**
 * Unified avatar & accessory grid tile shared by both Avatar Closet and Rewards Shop.
 */
@Composable
fun BoutiqueItemTile(
    name: String,
    isEquipped: Boolean,
    isOwned: Boolean,
    cost: Int,
    canAfford: Boolean,
    equippedLabel: String,
    ownedLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tier: AvatarTier? = null,
    tierLabel: String? = null,
    isPreviewing: Boolean = false,
    isCompatible: Boolean = true,
    artwork: @Composable BoxScope.() -> Unit,
) {
    val tierBrush = tier?.let { BoutiqueTokens.tierGradientBrush(it) }
    val primaryColor = MaterialTheme.colorScheme.primary
    val borderModifier = when {
        isPreviewing -> Modifier.border(3.dp, MaterialTheme.colorScheme.tertiary, BoutiqueTokens.CardShape)
        isEquipped -> Modifier.border(2.5.dp, primaryColor, BoutiqueTokens.CardShape)
        tierBrush != null -> Modifier.border(2.dp, tierBrush, BoutiqueTokens.CardShape)
        else -> Modifier.border(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
            BoutiqueTokens.CardShape,
        )
    }
    val containerColor = when {
        isPreviewing -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f)
        isEquipped -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        !isOwned -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        else -> MaterialTheme.colorScheme.surface
    }

    Surface(
        modifier = modifier
            .semantics { selected = isPreviewing }
            .then(borderModifier)
            .clip(BoutiqueTokens.CardShape)
            .clickable(role = Role.Button, onClick = onClick),
        shape = BoutiqueTokens.CardShape,
        color = containerColor,
        shadowElevation = if (isEquipped) 3.dp else 1.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top badge row (compact tier pill for Rare/Epic/Legendary)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(18.dp),
            ) {
                if (tier != null && tierLabel != null &&
                    (tier == AvatarTier.RARE || tier == AvatarTier.EPIC || tier == AvatarTier.LEGENDARY)
                ) {
                    BoutiqueTierPill(
                        tier = tier,
                        label = tierLabel,
                        modifier = Modifier.align(Alignment.CenterStart),
                    )
                }
            }

            // Centered artwork stage with soft circular backdrop
            Box(
                modifier = Modifier
                    .height(78.dp)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    MaterialTheme.colorScheme.surface,
                                    (tier?.let(BoutiqueTokens::tierAccentColor) ?: primaryColor).copy(alpha = 0.14f),
                                ),
                            ),
                        ),
                )
                artwork()
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Item name
            Text(
                text = name,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isEquipped) FontWeight.Bold else FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Unified bottom status / price pill
            when {
                !isCompatible -> Text(
                    text = stringResource(R.string.boutique_incompatible),
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                isEquipped -> BoutiqueStatusPill(label = equippedLabel, isActive = true)
                isOwned -> BoutiqueStatusPill(label = ownedLabel, isActive = false)
                else -> BoutiquePricePill(cost = cost, canAfford = canAfford)
            }
        }
    }
}
