package com.studybuddy.feature.math.setup

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.studybuddy.core.domain.model.MathProblem
import com.studybuddy.core.domain.model.Operator
import com.studybuddy.core.domain.model.mathfacts.MathFactsRoster
import com.studybuddy.core.domain.usecase.math.GenerateProblemUseCase
import com.studybuddy.core.ui.R as CoreUiR
import com.studybuddy.core.ui.components.StudyBuddyButton
import com.studybuddy.core.ui.components.StudyBuddyCard
import com.studybuddy.core.ui.theme.LocalAccessibilityConfig
import com.studybuddy.core.ui.theme.StudyBuddyTheme

@Composable
fun MathSetupScreen(
    viewModel: MathSetupViewModel = hiltViewModel(),
    onStartGame: (MathSetupState) -> Unit,
    onOpenFractionsLab: () -> Unit = {},
    onOpenClockLab: () -> Unit = {},
    onOpenMoneyLab: () -> Unit = {},
    onOpenWordProblemsLab: () -> Unit = {},
    onOpenGeometryLab: () -> Unit = {},
    onNavigateBack: () -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val accessibility = LocalAccessibilityConfig.current

    // In Dysgraphia / relaxed writing mode, default to untimed (∞) so there is zero rush
    LaunchedEffect(accessibility.dysgraphiaMode) {
        if (accessibility.dysgraphiaMode && state.timerSeconds != 0) {
            viewModel.onIntent(MathSetupIntent.SetTimer(0))
        }
    }

    MathSetupContent(
        state = state,
        onIntent = viewModel::onIntent,
        onStartGame = { onStartGame(state) },
        onOpenFractionsLab = onOpenFractionsLab,
        onOpenClockLab = onOpenClockLab,
        onOpenMoneyLab = onOpenMoneyLab,
        onOpenWordProblemsLab = onOpenWordProblemsLab,
        onOpenGeometryLab = onOpenGeometryLab,
        onNavigateBack = onNavigateBack,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MathSetupContent(
    state: MathSetupState,
    onIntent: (MathSetupIntent) -> Unit,
    onStartGame: () -> Unit,
    onOpenFractionsLab: () -> Unit = {},
    onOpenClockLab: () -> Unit = {},
    onOpenMoneyLab: () -> Unit = {},
    onOpenWordProblemsLab: () -> Unit = {},
    onOpenGeometryLab: () -> Unit = {},
    onNavigateBack: () -> Unit = {},
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(CoreUiR.string.mode_math)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(CoreUiR.string.navigate_back),
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Spacer(modifier = Modifier.height(4.dp))

            // Hands-on visual Grade 2-4 Math Discovery Labs
            MathDiscoveryLabsSection(
                onOpenFractionsLab = onOpenFractionsLab,
                onOpenClockLab = onOpenClockLab,
                onOpenMoneyLab = onOpenMoneyLab,
                onOpenWordProblemsLab = onOpenWordProblemsLab,
                onOpenGeometryLab = onOpenGeometryLab,
            )

            // 1-tap Multiplication Focus Presets (ages 8-9)
            MultiplicationQuickPresetsSection(
                state = state,
                onSelectPreset = { min, max ->
                    onIntent(MathSetupIntent.SelectMultiplicationPreset(min, max))
                },
            )

            // Operators
            OperatorSection(
                selectedOperators = state.selectedOperators,
                onToggle = { onIntent(MathSetupIntent.ToggleOperator(it)) },
            )

            // Number Range
            NumberRangeSection(
                state = state,
                onSelectPreset = { min, max ->
                    onIntent(MathSetupIntent.SelectRangePreset(min, max))
                },
                onSelectCustom = { onIntent(MathSetupIntent.SelectCustomRange) },
                onMinChange = { onIntent(MathSetupIntent.SetRangeMin(it)) },
                onMaxChange = { onIntent(MathSetupIntent.SetRangeMax(it)) },
                onEdit = { onIntent(MathSetupIntent.EditRange(it)) },
            )

            // Time Limit
            TimeLimitSection(
                selectedSeconds = state.timerSeconds,
                onSelect = { onIntent(MathSetupIntent.SetTimer(it)) },
            )

            // Problem Count
            ProblemCountSection(
                selectedCount = state.problemCount,
                onSelect = { onIntent(MathSetupIntent.SetProblemCount(it)) },
            )

            // Preview
            if (state.invalidRange == null) PreviewSection(state = state)

            // Start button
            StudyBuddyButton(
                text = stringResource(CoreUiR.string.math_start_game),
                onClick = onStartGame,
                enabled = state.invalidRange == null,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OperatorSection(
    selectedOperators: Set<Operator>,
    onToggle: (Operator) -> Unit,
) {
    SectionCard(title = stringResource(CoreUiR.string.math_operators)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Show main 4 operators (skip POWER for kid-friendly UI)
            val mainOperators = listOf(
                Operator.PLUS,
                Operator.MINUS,
                Operator.MULTIPLY,
                Operator.DIVIDE,
            )
            mainOperators.forEach { operator ->
                val selected = operator in selectedOperators
                val operatorDesc = if (selected) {
                    stringResource(CoreUiR.string.math_operator_selected, operator.name)
                } else {
                    stringResource(CoreUiR.string.math_operator_not_selected, operator.name)
                }
                FilterChip(
                    selected = selected,
                    onClick = { onToggle(operator) },
                    label = {
                        Text(
                            text = operator.symbol,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .semantics { contentDescription = operatorDesc },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                )
            }
        }
        Text(
            text = stringResource(CoreUiR.string.math_operators_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NumberRangeSection(
    state: MathSetupState,
    onSelectPreset: (Int, Int) -> Unit,
    onSelectCustom: () -> Unit,
    onMinChange: (Int) -> Unit,
    onMaxChange: (Int) -> Unit,
    onEdit: (NumberRangeInput) -> Unit,
) {
    val rangeMin = state.numberRangeMin
    val rangeMax = state.numberRangeMax
    val isCustom = state.isCustomRange
    SectionCard(title = stringResource(CoreUiR.string.math_number_range)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MathSetupViewModel.RANGE_PRESETS.forEach { preset ->
                val isSelected = !isCustom && rangeMin == preset.min && rangeMax == preset.max
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectPreset(preset.min, preset.max) },
                    label = { Text(preset.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                )
            }
            FilterChip(
                selected = isCustom,
                onClick = onSelectCustom,
                label = { Text(stringResource(CoreUiR.string.math_custom)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        }

        AnimatedVisibility(visible = isCustom) {
            val input = state.invalidRange ?: NumberRangeInput(rangeMin.toString(), rangeMax.toString())
            val invalid = state.invalidRange != null
            Column(modifier = Modifier.padding(top = 12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    OutlinedTextField(
                        value = input.min,
                        onValueChange = { value -> onEdit(input.copy(min = value)) },
                        isError = invalid,
                        label = { Text(stringResource(CoreUiR.string.math_range_min)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = input.max,
                        onValueChange = { value -> onEdit(input.copy(max = value)) },
                        isError = invalid,
                        label = { Text(stringResource(CoreUiR.string.math_range_max)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }

                val sliderMax = (rangeMax.coerceAtLeast(100)).toFloat()
                RangeSlider(
                    value = rangeMin.toFloat()..rangeMax.toFloat(),
                    onValueChange = { range ->
                        onMinChange(range.start.toInt())
                        onMaxChange(range.endInclusive.toInt())
                    },
                    valueRange = 0f..sliderMax,
                    modifier = Modifier.padding(top = 8.dp),
                )
                Text(
                    text = stringResource(CoreUiR.string.math_custom_range_tip, GenerateProblemUseCase.MAX_OPERAND),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (invalid) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TimeLimitSection(
    selectedSeconds: Int,
    onSelect: (Int) -> Unit,
) {
    SectionCard(title = stringResource(CoreUiR.string.math_time_limit)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MathSetupViewModel.TIMER_OPTIONS.forEach { (seconds, label) ->
                FilterChip(
                    selected = selectedSeconds == seconds,
                    onClick = { onSelect(seconds) },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProblemCountSection(
    selectedCount: Int,
    onSelect: (Int) -> Unit,
) {
    SectionCard(title = stringResource(CoreUiR.string.math_problem_count)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MathSetupViewModel.PROBLEM_COUNT_OPTIONS.forEach { count ->
                FilterChip(
                    selected = selectedCount == count,
                    onClick = { onSelect(count) },
                    label = { Text(count.toString()) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                )
            }
        }
    }
}

@Composable
private fun PreviewSection(state: MathSetupState) {
    val sampleProblems = remember(
        state.selectedOperators,
        state.numberRangeMin,
        state.numberRangeMax,
        state.difficulty,
    ) {
        generateSampleProblems(state)
    }

    SectionCard(title = stringResource(CoreUiR.string.math_preview)) {
        sampleProblems.forEach { problem ->
            Text(
                text = "${problem.displayString} = ?",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(vertical = 2.dp),
            )
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    StudyBuddyCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

internal fun generateSampleProblems(
    state: MathSetupState,
    count: Int = 3,
): List<MathProblem> {
    val generate = GenerateProblemUseCase()
    val range = state.numberRangeMin..state.numberRangeMax
    return List(count) { generate(state.selectedOperators, range, state.difficulty, currentStreak = 0) }
}

@Preview(showBackground = true)
@Composable
private fun MathSetupScreenPreview() {
    StudyBuddyTheme {
        MathSetupContent(
            state = MathSetupState(
                selectedOperators = setOf(Operator.PLUS, Operator.MINUS),
                numberRangeMin = 1,
                numberRangeMax = 20,
                timerSeconds = 60,
                problemCount = 10,
            ),
            onIntent = {},
            onStartGame = {},
        )
    }
}

internal val masterTablesRange = MathFactsRoster.FIRST_TABLE..MathFactsRoster.LAST_TABLE

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MultiplicationQuickPresetsSection(
    state: MathSetupState,
    onSelectPreset: (Int, Int) -> Unit,
) {
    val isMultiplyOnly = state.selectedOperators == setOf(Operator.MULTIPLY)
    val presets = listOf(
        Triple(stringResource(CoreUiR.string.math_mult_preset_warmup), 2, 5),
        Triple(stringResource(CoreUiR.string.math_mult_preset_focus), 6, 9),
        Triple(stringResource(CoreUiR.string.math_mult_preset_master), masterTablesRange.first, masterTablesRange.last),
    )

    SectionCard(title = stringResource(CoreUiR.string.math_mult_quick_title)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            presets.forEach { (label, min, max) ->
                val selected = isMultiplyOnly &&
                    !state.isCustomRange &&
                    state.numberRangeMin == min &&
                    state.numberRangeMax == max
                FilterChip(
                    selected = selected,
                    onClick = { onSelectPreset(min, max) },
                    label = { Text(label, fontWeight = FontWeight.SemiBold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                )
            }
        }
    }
}

@Composable
private fun MathDiscoveryLabsSection(
    onOpenFractionsLab: () -> Unit,
    onOpenClockLab: () -> Unit,
    onOpenMoneyLab: () -> Unit,
    onOpenWordProblemsLab: () -> Unit,
    onOpenGeometryLab: () -> Unit,
) {
    SectionCard(title = stringResource(CoreUiR.string.math_labs_section_title)) {
        Text(
            text = stringResource(CoreUiR.string.math_labs_section_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            MathLabLauncherRow(
                emoji = "📖",
                title = stringResource(CoreUiR.string.math_lab_word_problems_title),
                subtitle = stringResource(CoreUiR.string.math_lab_word_problems_subtitle),
                onClick = onOpenWordProblemsLab,
            )
            MathLabLauncherRow(
                emoji = "📐",
                title = stringResource(CoreUiR.string.math_lab_geometry_title),
                subtitle = stringResource(CoreUiR.string.math_lab_geometry_subtitle),
                onClick = onOpenGeometryLab,
            )
            MathLabLauncherRow(
                emoji = "🍕",
                title = stringResource(CoreUiR.string.math_lab_fractions_title),
                subtitle = stringResource(CoreUiR.string.math_lab_fractions_subtitle),
                onClick = onOpenFractionsLab,
            )
            MathLabLauncherRow(
                emoji = "🕐",
                title = stringResource(CoreUiR.string.math_lab_clock_title),
                subtitle = stringResource(CoreUiR.string.math_lab_clock_subtitle),
                onClick = onOpenClockLab,
            )
            MathLabLauncherRow(
                emoji = "🪙",
                title = stringResource(CoreUiR.string.math_lab_money_title),
                subtitle = stringResource(CoreUiR.string.math_lab_money_subtitle),
                onClick = onOpenMoneyLab,
            )
        }
    }
}

@Composable
private fun MathLabLauncherRow(
    emoji: String,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = emoji, fontSize = 26.sp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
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
