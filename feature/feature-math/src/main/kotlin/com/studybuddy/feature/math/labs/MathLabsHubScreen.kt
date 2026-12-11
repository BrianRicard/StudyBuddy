package com.studybuddy.feature.math.labs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.studybuddy.core.ui.R as CoreUiR
import com.studybuddy.core.ui.components.StudyBuddyCard

/**
 * Dedicated launcher screen promoting all 5 visual Grade 2-4 Math Discovery Labs:
 * Fractions, Analog Clock, Canadian Money, Word Problems (Bar Models), and Geometry & Measurement.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MathLabsHubScreen(
    onNavigateBack: () -> Unit,
    onOpenFractionsLab: () -> Unit,
    onOpenClockLab: () -> Unit,
    onOpenMoneyLab: () -> Unit,
    onOpenWordProblemsLab: () -> Unit,
    onOpenGeometryLab: () -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(CoreUiR.string.math_labs_section_title)) },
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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(CoreUiR.string.math_labs_hub_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                MathLabHubCard(
                    emoji = "📖",
                    title = stringResource(CoreUiR.string.math_lab_word_problems_title),
                    subtitle = stringResource(CoreUiR.string.math_lab_word_problems_subtitle),
                    badge = stringResource(CoreUiR.string.math_lab_new_badge),
                    onClick = onOpenWordProblemsLab,
                )
                MathLabHubCard(
                    emoji = "📐",
                    title = stringResource(CoreUiR.string.math_lab_geometry_title),
                    subtitle = stringResource(CoreUiR.string.math_lab_geometry_subtitle),
                    badge = stringResource(CoreUiR.string.math_lab_new_badge),
                    onClick = onOpenGeometryLab,
                )
                MathLabHubCard(
                    emoji = "🍕",
                    title = stringResource(CoreUiR.string.math_lab_fractions_title),
                    subtitle = stringResource(CoreUiR.string.math_lab_fractions_subtitle),
                    onClick = onOpenFractionsLab,
                )
                MathLabHubCard(
                    emoji = "🕐",
                    title = stringResource(CoreUiR.string.math_lab_clock_title),
                    subtitle = stringResource(CoreUiR.string.math_lab_clock_subtitle),
                    onClick = onOpenClockLab,
                )
                MathLabHubCard(
                    emoji = "🪙",
                    title = stringResource(CoreUiR.string.math_lab_money_title),
                    subtitle = stringResource(CoreUiR.string.math_lab_money_subtitle),
                    onClick = onOpenMoneyLab,
                )
            }
        }
    }
}

@Composable
private fun MathLabHubCard(
    emoji: String,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    badge: String? = null,
) {
    StudyBuddyCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = emoji, fontSize = 32.sp)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    if (badge != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                        ) {
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
