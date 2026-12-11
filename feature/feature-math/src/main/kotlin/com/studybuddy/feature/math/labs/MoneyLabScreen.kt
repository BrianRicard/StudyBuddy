package com.studybuddy.feature.math.labs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.studybuddy.core.domain.model.mathlabs.CanadianCoin
import com.studybuddy.core.domain.model.mathlabs.MoneyLabEngine
import com.studybuddy.core.domain.model.mathlabs.MoneyQuestionKind
import com.studybuddy.core.ui.R as CoreUiR
import com.studybuddy.core.ui.components.AvatarCompanionBanner
import com.studybuddy.core.ui.components.StudyBuddyCard

private val SilverOuter = Color(0xFFD5DCE2)
private val SilverInner = Color(0xFFECEFF1)
private val SilverRim = Color(0xFF78909C)
private val GoldOuter = Color(0xFFFFCA28)
private val GoldInner = Color(0xFFFFE082)
private val GoldRim = Color(0xFFB28704)

@Composable
fun MoneyLabScreen(
    onNavigateBack: () -> Unit,
    viewModel: MoneyLabViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    MoneyLabContent(
        state = state,
        onIntent = viewModel::onIntent,
        onNavigateBack = onNavigateBack,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun MoneyLabContent(
    state: MoneyLabState,
    onIntent: (MoneyLabIntent) -> Unit,
    onNavigateBack: () -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(CoreUiR.string.math_lab_money_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(CoreUiR.string.navigate_back),
                        )
                    }
                },
                actions = {
                    if (!state.isComplete && state.totalRounds > 0) {
                        Text(
                            text = stringResource(
                                CoreUiR.string.math_lab_progress,
                                state.index + 1,
                                state.totalRounds,
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(end = 16.dp),
                        )
                    }
                },
            )
        },
    ) { padding ->
        if (state.isComplete) {
            LabCompleteOverlay(
                correctCount = state.correctCount,
                totalRounds = state.totalRounds,
                sessionPoints = state.sessionPoints,
                onPlayAgain = { onIntent(MoneyLabIntent.PlayAgain) },
                onBack = onNavigateBack,
                modifier = Modifier.padding(padding),
            )
            return@Scaffold
        }

        val question = state.currentQuestion ?: return@Scaffold
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            LinearProgressIndicator(
                progress = { (state.index + 1).toFloat() / state.totalRounds.coerceAtLeast(1) },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
            )

            val (mood, message) = labCompanionMood(state.feedback, state.streak)
            AvatarCompanionBanner(mood = mood, message = message, compact = true)

            StudyBuddyCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    if (question.kind != MoneyQuestionKind.COUNT_COINS) {
                        Text(text = question.itemEmoji, fontSize = 42.sp)
                    }
                    Text(
                        text = when (question.kind) {
                            MoneyQuestionKind.COUNT_COINS ->
                                stringResource(CoreUiR.string.money_prompt_count)
                            MoneyQuestionKind.BUILD_AMOUNT ->
                                stringResource(
                                    CoreUiR.string.money_prompt_build,
                                    MoneyLabEngine.formatCents(question.targetCents),
                                )
                            MoneyQuestionKind.MAKE_CHANGE ->
                                stringResource(
                                    CoreUiR.string.money_prompt_change,
                                    MoneyLabEngine.formatCents(question.itemPriceCents),
                                    MoneyLabEngine.formatCents(question.paidCents),
                                )
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )

                    if (question.kind == MoneyQuestionKind.COUNT_COINS) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                question.displayedCoins.forEach { coin ->
                                    CanadianCoinVisual(coin = coin)
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            question.optionsCents.chunked(2).forEach { rowOpts ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    rowOpts.forEach { cents ->
                                        FilledTonalButton(
                                            onClick = { onIntent(MoneyLabIntent.PickCountOption(cents)) },
                                            enabled = !state.isAnswered,
                                            modifier = Modifier.weight(1f).height(52.dp),
                                        ) {
                                            Text(
                                                text = MoneyLabEngine.formatCents(cents),
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // Interactive coin tray
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = stringResource(
                                            CoreUiR.string.money_tray_total,
                                            MoneyLabEngine.formatCents(state.trayTotalCents),
                                        ),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    if (state.trayCoins.isNotEmpty() && !state.isAnswered) {
                                        OutlinedButton(onClick = { onIntent(MoneyLabIntent.ClearTray) }) {
                                            Text(stringResource(CoreUiR.string.money_clear_tray))
                                        }
                                    }
                                }
                                if (state.trayCoins.isEmpty()) {
                                    Text(
                                        text = stringResource(CoreUiR.string.money_coin_bank),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                } else {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        state.trayCoins.forEachIndexed { idx, coin ->
                                            CanadianCoinVisual(
                                                coin = coin,
                                                onClick = if (!state.isAnswered) {
                                                    { onIntent(MoneyLabIntent.RemoveTrayCoinAt(idx)) }
                                                } else {
                                                    null
                                                },
                                            )
                                        }
                                    }
                                    Text(
                                        text = stringResource(CoreUiR.string.money_tap_to_remove),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        // Coin bank picker
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CanadianCoin.entries.forEach { coin ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    CanadianCoinVisual(
                                        coin = coin,
                                        onClick = if (!state.isAnswered) {
                                            { onIntent(MoneyLabIntent.AddCoin(coin)) }
                                        } else {
                                            null
                                        },
                                    )
                                    Text(
                                        text = coin.shortName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        if (!state.isAnswered) {
                            Button(
                                onClick = { onIntent(MoneyLabIntent.SubmitTray) },
                                enabled = state.trayCoins.isNotEmpty(),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(stringResource(CoreUiR.string.math_lab_check))
                            }
                        }
                    }
                }
            }

            if (state.isAnswered) {
                LabFeedbackCard(
                    feedback = state.feedback,
                    answerText = stringResource(
                        CoreUiR.string.fractions_correct_answer,
                        MoneyLabEngine.formatCents(question.targetCents),
                    ),
                    onNext = { onIntent(MoneyLabIntent.Next) },
                )
            }
        }
    }
}

@Composable
private fun CanadianCoinVisual(
    coin: CanadianCoin,
    onClick: (() -> Unit)? = null,
) {
    val diameter: Dp = when (coin) {
        CanadianCoin.TOONIE -> 60.dp
        CanadianCoin.LOONIE -> 56.dp
        CanadianCoin.QUARTER -> 52.dp
        CanadianCoin.NICKEL -> 48.dp
        CanadianCoin.DIME -> 42.dp
    }

    Box(
        modifier = Modifier
            .size(diameter)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.minDimension / 2f - 2f
            when (coin) {
                CanadianCoin.TOONIE -> {
                    // Authentic bimetallic Canadian Toonie: silver outer ring + golden center!
                    drawCircle(color = SilverOuter, radius = radius, center = center)
                    drawCircle(color = SilverRim, radius = radius, center = center, style = Stroke(width = 3f))
                    drawCircle(color = GoldOuter, radius = radius * 0.62f, center = center)
                    drawCircle(
                        color = GoldRim,
                        radius = radius * 0.62f,
                        center = center,
                        style = Stroke(width = 2.5f),
                    )
                }
                CanadianCoin.LOONIE -> {
                    drawCircle(color = GoldOuter, radius = radius, center = center)
                    drawCircle(color = GoldInner, radius = radius * 0.84f, center = center)
                    drawCircle(color = GoldRim, radius = radius, center = center, style = Stroke(width = 3f))
                }
                else -> {
                    drawCircle(color = SilverOuter, radius = radius, center = center)
                    drawCircle(color = SilverInner, radius = radius * 0.84f, center = center)
                    drawCircle(color = SilverRim, radius = radius, center = center, style = Stroke(width = 3f))
                }
            }
        }
        Text(
            text = coin.label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.ExtraBold,
            color = Color(0xFF263238),
        )
    }
}
