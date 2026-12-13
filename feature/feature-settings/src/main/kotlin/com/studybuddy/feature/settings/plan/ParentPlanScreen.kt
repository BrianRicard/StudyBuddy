package com.studybuddy.feature.settings.plan

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.studybuddy.core.common.constants.PointValues
import com.studybuddy.core.domain.model.LearningMode
import com.studybuddy.core.domain.model.PlanDayResult
import com.studybuddy.core.domain.model.mathfacts.MathFactsRoster
import com.studybuddy.core.ui.R as CoreUiR
import com.studybuddy.core.ui.components.LoadingState
import com.studybuddy.core.ui.theme.CorrectGreen
import com.studybuddy.core.ui.theme.GRAPHICAL_MIN_RATIO
import com.studybuddy.core.ui.theme.PointsGold
import com.studybuddy.core.ui.theme.StudyBuddyTheme
import com.studybuddy.core.ui.theme.SubjectArcade
import com.studybuddy.core.ui.theme.SubjectDictee
import com.studybuddy.core.ui.theme.SubjectMath
import com.studybuddy.core.ui.theme.SubjectPoems
import com.studybuddy.core.ui.theme.SubjectReading
import com.studybuddy.core.ui.theme.SubjectVerbs
import com.studybuddy.core.ui.theme.TEXT_MIN_RATIO
import com.studybuddy.core.ui.theme.ensureContrastWith
import com.studybuddy.core.ui.theme.subjectPalette
import com.studybuddy.feature.settings.R
import kotlinx.datetime.isoDayNumber

@Composable
fun ParentPlanScreen(
    modifier: Modifier = Modifier,
    viewModel: ParentPlanViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onResume() }
    ParentPlanContent(
        state = state,
        onIntent = viewModel::onIntent,
        onNavigateBack = onNavigateBack,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ParentPlanContent(
    state: ParentPlanState,
    onIntent: (ParentPlanIntent) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(CoreUiR.string.plan_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(CoreUiR.string.navigate_back),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { padding ->
        if (state.isLoading) {
            LoadingState(modifier = Modifier.fillMaxSize().padding(padding))
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                SectionTitle(stringResource(R.string.practice_today, state.profileName))
                HomeworkPair { mode -> PracticeCard(mode, state.report(mode)) }
            }
            if (state.weekly.isNotEmpty()) {
                item { WeeklyPracticeCard(state) }
            }
            item {
                SectionTitle(stringResource(R.string.plan_weekly))
                Text(stringResource(R.string.plan_weekly_help), style = MaterialTheme.typography.bodyMedium)
            }
            item { DayStrip(state, onIntent) }
            item {
                HomeworkPair { mode -> ModeRow(mode, state, onIntent) }
            }
            item {
                SectionTitle(stringResource(R.string.plan_extra))
                Text(stringResource(R.string.plan_extra_help), style = MaterialTheme.typography.bodyMedium)
            }
            items(LearningMode.entries - homeworkModes) { mode -> ModeRow(mode, state, onIntent) }
            item { DayActions(state.selectedDay, onIntent) }
            item { BonusCard(state.completionBonus, onIntent) }
            item { HistoryCard(state.history) }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

/** `items` for a fixed list — a tiny helper so the enum can be laid out inline. */
private fun androidx.compose.foundation.lazy.LazyListScope.items(
    modes: List<LearningMode>,
    row: @Composable (LearningMode) -> Unit,
) = modes.forEach { mode -> item(key = mode.name) { row(mode) } }

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        modifier = Modifier.padding(top = 8.dp, bottom = 6.dp),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
    )
}

@Composable
private fun HomeworkPair(content: @Composable (LearningMode) -> Unit) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        if (maxWidth >= 700.dp) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                homeworkModes.forEach { mode ->
                    Box(Modifier.weight(1f)) { content(mode) }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                homeworkModes.forEach { mode -> content(mode) }
            }
        }
    }
}

@Composable
private fun PracticeCard(
    mode: LearningMode,
    report: PracticeSummary,
) {
    val visuals = mode.visuals()
    val accent = visuals.hue.ensureContrastWith(MaterialTheme.colorScheme.surface, GRAPHICAL_MIN_RATIO)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    painter = painterResource(visuals.iconRes),
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp),
                )
                Text(stringResource(visuals.nameRes), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(
                    pluralStringResource(CoreUiR.plurals.plan_sessions, report.sessions, report.sessions),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
            val percentage = report.accuracy
            Text(
                if (percentage == null) {
                    stringResource(R.string.practice_empty)
                } else {
                    stringResource(R.string.practice_score, report.correct, report.attempted, percentage)
                },
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                if (report.target == 0) {
                    stringResource(R.string.plan_not_required)
                } else {
                    stringResource(
                        R.string.practice_credit,
                        report.credited.coerceAtMost(report.target),
                        report.target,
                    )
                },
                style = MaterialTheme.typography.labelLarge,
            )
            if (report.review.isNotEmpty()) {
                Text(
                    stringResource(R.string.practice_review, report.review.joinToString("  ·  ")),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun WeeklyPracticeCard(state: ParentPlanState) {
    val prompts = state.weekly.flatMap { it.picks }
    var step by remember(state.profileId, state.today, prompts) { mutableStateOf<Int?>(null) }
    val surface = MaterialTheme.colorScheme.surface
    val label = MaterialTheme.colorScheme.primary.ensureContrastWith(surface, TEXT_MIN_RATIO)
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = surface),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.week_first_tries), fontWeight = FontWeight.Bold)
            state.weekly.forEach { subject ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(subject.mode.visuals().nameRes),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text("${subject.correct} / ${subject.attempted}", fontWeight = FontWeight.SemiBold)
                }
            }
            if (prompts.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.week_suggestion, prompts.joinToString("  ·  ") { it.prompt }),
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedButton(
                    onClick = { step = 0 },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = label),
                ) {
                    Text(stringResource(R.string.week_guide))
                }
            }
        }
    }

    // Parent-guided, off-screen recall. This never launches a graded session or edits the plan.
    val index = step ?: return
    val pick = prompts[index]
    val last = index == prompts.lastIndex
    val close = { step = null }
    AlertDialog(
        onDismissRequest = close,
        containerColor = surface,
        title = { Text(stringResource(R.string.week_guide_step, index + 1, prompts.size)) },
        text = {
            val scroll = key(index) { rememberScrollState() }
            Column(
                Modifier.verticalScroll(scroll),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = if (pick.mathAnswer == null) pick.prompt else "${pick.prompt} = ${pick.mathAnswer}",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = label,
                )
                val instruction = if (pick.mathAnswer == null) R.string.week_dictate else R.string.week_calculate
                Text(stringResource(instruction), style = MaterialTheme.typography.bodyLarge)
                val count = pluralStringResource(CoreUiR.plurals.plan_sessions, pick.sessions, pick.sessions)
                Text(stringResource(R.string.week_evidence, count), style = MaterialTheme.typography.bodySmall)
                Text(stringResource(R.string.week_optional), style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(onClick = { step = if (last) null else index + 1 }) {
                Text(stringResource(if (last) CoreUiR.string.dictee_done else CoreUiR.string.drill_next), color = label)
            }
        },
        dismissButton = {
            if (!last) TextButton(onClick = close) { Text(stringResource(CoreUiR.string.cancel), color = label) }
        },
    )
}

@Composable
private fun DayStrip(
    state: ParentPlanState,
    onIntent: (ParentPlanIntent) -> Unit,
) {
    val tasksSetLabel = stringResource(CoreUiR.string.plan_day_has_tasks)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        ParentPlanViewModel.ALL_DAYS.forEach { day ->
            val selected = day == state.selectedDay
            val container = if (selected) {
                MaterialTheme.colorScheme.primary.ensureContrastWith(
                    MaterialTheme.colorScheme.onPrimary,
                    TEXT_MIN_RATIO,
                )
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            }
            Surface(
                modifier = Modifier
                    .weight(1f)
                    // Seven across a 360dp phone is 41.7dp wide, so the height has to
                    // carry the target; selection is conveyed by colour alone otherwise.
                    .sizeIn(minHeight = MIN_TOUCH_TARGET)
                    .semantics { this.selected = selected },
                shape = RoundedCornerShape(14.dp),
                color = container,
                onClick = { onIntent(ParentPlanIntent.SelectDay(day)) },
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = stringResource(dayLabelRes(day)),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        color = if (selected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                    // A dot rather than a number: at this size a count is unreadable,
                    // and "is anything set" is the question a parent scans for.
                    Spacer(Modifier.height(4.dp))
                    val hasTasks = state.taskCountForDay(day) > 0
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .semantics {
                                // Colour-only information otherwise: this dot is the
                                // only thing saying which days are configured.
                                if (hasTasks) contentDescription = tasksSetLabel
                            }
                            .background(
                                color = when {
                                    !hasTasks -> Color.Transparent
                                    selected -> MaterialTheme.colorScheme.onPrimary
                                    // Raw gold measures 1.09:1 on surfaceVariant.
                                    else -> PointsGold.ensureContrastWith(container, GRAPHICAL_MIN_RATIO)
                                },
                                shape = CircleShape,
                            ),
                    )
                }
            }
        }
    }
}

@Composable
private fun ModeRow(
    mode: LearningMode,
    state: ParentPlanState,
    onIntent: (ParentPlanIntent) -> Unit,
) {
    val count = state.countFor(mode)
    val visuals = mode.visuals()
    val palette = subjectPalette(visuals.hue)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (count > 0) palette.container else MaterialTheme.colorScheme.surface,
            contentColor = if (count > 0) palette.onContainer else MaterialTheme.colorScheme.onSurface,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(visuals.iconRes),
                    contentDescription = null,
                    tint = visuals.hue.ensureContrastWith(
                        MaterialTheme.colorScheme.surface,
                        GRAPHICAL_MIN_RATIO,
                    ),
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(visuals.nameRes),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                )
                if (mode in homeworkModes) {
                    val status = when {
                        count == 0 -> R.string.plan_off
                        state.taskFor(mode) == null -> R.string.plan_automatic
                        else -> R.string.plan_custom
                    }
                    Text(stringResource(status), style = MaterialTheme.typography.labelMedium)
                }
            }
            Stepper(
                value = count,
                onStep = { delta -> onIntent(ParentPlanIntent.ChangeCount(mode, delta)) },
                max = ParentPlanViewModel.MAX_SESSIONS_PER_MODE,
                min = state.minimumFor(mode),
                valueDescription = pluralStringResource(CoreUiR.plurals.plan_sessions, count, count),
            )
        }
        if (count > 0 && mode in homeworkModes) {
            AssignmentPicker(mode, state, onIntent)
        }
    }
}

@Composable
private fun AssignmentPicker(
    mode: LearningMode,
    state: ParentPlanState,
    onIntent: (ParentPlanIntent) -> Unit,
) {
    var open by remember(state.profileId, state.selectedDay, mode) { mutableStateOf(false) }
    val spelling = mode == LearningMode.DICTEE
    val assignment = state.taskFor(mode)?.assignment
    val choices = if (spelling) {
        state.wordLists.map { it.id to it.title }
    } else {
        MathFactsRoster.tables.map { it.toString() to stringResource(CoreUiR.string.tables_row, it) }
    }
    val any = stringResource(if (spelling) R.string.plan_any_list else R.string.plan_any_table)
    val label = if (assignment == null) any else choices.firstOrNull { it.first == assignment }?.second
    Column(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp)) {
        Box {
            OutlinedButton(
                onClick = { open = true },
                modifier = Modifier.fillMaxWidth(),
                enabled = choices.isNotEmpty() || assignment != null,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = LocalContentColor.current),
            ) {
                Text(
                    text = label ?: stringResource(R.string.plan_missing_list),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
            }
            DropdownMenu(
                expanded = open,
                onDismissRequest = { open = false },
                modifier = Modifier.heightIn(max = 360.dp),
            ) {
                val options = listOf(null to any) + choices
                options.forEach { (value, text) ->
                    DropdownMenuItem(
                        text = { Text(text) },
                        onClick = {
                            open = false
                            onIntent(ParentPlanIntent.Assign(mode, value))
                        },
                        modifier = Modifier.semantics { this.selected = value == assignment },
                        trailingIcon = {
                            if (value == assignment) Icon(Icons.Default.Check, contentDescription = null)
                        },
                    )
                }
            }
        }
        if (spelling) {
            Text(
                text = stringResource(if (choices.isEmpty()) R.string.plan_no_list else R.string.plan_list_rules),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun Stepper(
    value: Int,
    onStep: (Int) -> Unit,
    max: Int,
    valueDescription: String,
    step: Int = 1,
    min: Int = 0,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        StepperButton(
            label = "−",
            enabled = value > min,
            contentDescription = stringResource(CoreUiR.string.plan_decrease),
            onClick = { onStep(-step) },
        )
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .sizeIn(minWidth = 40.dp)
                .padding(horizontal = 4.dp)
                .semantics { contentDescription = valueDescription },
        )
        StepperButton(
            label = "+",
            enabled = value < max,
            contentDescription = stringResource(CoreUiR.string.plan_increase),
            onClick = { onStep(step) },
        )
    }
}

@Composable
private fun StepperButton(
    label: String,
    enabled: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Surface(
        // "+" and "−" mean nothing read aloud, so the button carries a real description.
        modifier = Modifier
            .size(MIN_TOUCH_TARGET)
            .semantics { this.contentDescription = contentDescription },
        shape = CircleShape,
        // The circle stays when disabled so "+" and "−" do not go asymmetric.
        color = MaterialTheme.colorScheme.surfaceVariant,
        enabled = enabled,
        onClick = onClick,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
                    .copy(alpha = if (enabled) 1f else DISABLED_GLYPH_ALPHA),
            )
        }
    }
}

@Composable
private fun DayActions(
    day: Int,
    onIntent: (ParentPlanIntent) -> Unit,
) {
    val dayName = stringResource(dayLabelRes(day))
    // TextButton defaults its content colour to raw `primary`, which is below 4.5:1
    // on the background in every one of the six themes — Arctic is 2.06:1.
    val label = MaterialTheme.colorScheme.primary
        .ensureContrastWith(MaterialTheme.colorScheme.background, TEXT_MIN_RATIO)
    val colors = ButtonDefaults.textButtonColors(contentColor = label)

    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(
            onClick = { onIntent(ParentPlanIntent.CopyDayToAll) },
            modifier = Modifier.weight(1f),
            colors = colors,
        ) {
            Text(stringResource(R.string.plan_copy, dayName), textAlign = TextAlign.Center)
        }
        TextButton(
            onClick = { onIntent(ParentPlanIntent.ClearDay) },
            modifier = Modifier.weight(1f),
            colors = colors,
        ) {
            Text(stringResource(R.string.plan_reset, dayName), textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun BonusCard(
    bonus: Int,
    onIntent: (ParentPlanIntent) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(CoreUiR.string.plan_bonus_title),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(R.string.plan_custom_bonus),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Stepper(
                value = bonus,
                onStep = { delta ->
                    onIntent(
                        ParentPlanIntent.SetCompletionBonus(
                            (bonus + delta).coerceIn(0, PointValues.MAX_PLAN_COMPLETION_BONUS),
                        ),
                    )
                },
                max = PointValues.MAX_PLAN_COMPLETION_BONUS,
                step = BONUS_STEP,
                valueDescription = stringResource(CoreUiR.string.plan_increase),
            )
        }
    }
}

/** The parent's view of how the week has gone. The child never sees this. */
@Composable
private fun HistoryCard(history: List<PlanDayResult>) {
    if (history.isEmpty()) return

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = stringResource(R.string.plan_bonus_history),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                history.forEach { day -> HistoryDot(day, Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun HistoryDot(
    day: PlanDayResult,
    modifier: Modifier = Modifier,
) {
    val surface = MaterialTheme.colorScheme.surface
    // A missed day is grey, never red: this is information for a parent, not a verdict.
    val fill = when {
        day.isRestDay -> MaterialTheme.colorScheme.surfaceVariant
        day.isComplete -> CorrectGreen.ensureContrastWith(surface, GRAPHICAL_MIN_RATIO)
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = stringResource(dayLabelRes(day.date.dayOfWeek.isoDayNumber)),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .sizeIn(minWidth = 26.dp, minHeight = 26.dp)
                .background(fill, CircleShape)
                .padding(horizontal = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = when {
                    day.isRestDay -> "–"
                    day.isComplete -> "✓"
                    else -> "${day.completedCount}/${day.plannedCount}"
                },
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                // Corrected against the fill, not the page: on Galaxy the near-white
                // onSurface measures 2.27:1 on the green.
                color = MaterialTheme.colorScheme.onSurface.ensureContrastWith(fill, TEXT_MIN_RATIO),
            )
        }
    }
}

private data class ModeVisuals(
    val nameRes: Int,
    val iconRes: Int,
    val hue: Color,
)

private fun LearningMode.visuals(): ModeVisuals = when (this) {
    LearningMode.DICTEE -> ModeVisuals(CoreUiR.string.mode_dictee, CoreUiR.drawable.ic_subject_dictee, SubjectDictee)
    LearningMode.TABLES -> ModeVisuals(R.string.plan_tables, CoreUiR.drawable.ic_subject_math, SubjectMath)
    LearningMode.SPEED_MATH -> ModeVisuals(CoreUiR.string.mode_math, CoreUiR.drawable.ic_subject_math, SubjectMath)
    LearningMode.VERB_QUEST ->
        ModeVisuals(CoreUiR.string.mode_conjugation, CoreUiR.drawable.ic_subject_verbs, SubjectVerbs)
    LearningMode.POEMS -> ModeVisuals(CoreUiR.string.mode_poems, CoreUiR.drawable.ic_subject_poems, SubjectPoems)
    LearningMode.READING -> ModeVisuals(CoreUiR.string.nav_reading, CoreUiR.drawable.ic_subject_reading, SubjectReading)
    LearningMode.DAILY_MIX ->
        ModeVisuals(CoreUiR.string.daily_mix_title, CoreUiR.drawable.ic_milestone_star, PointsGold)
    LearningMode.GRAMMAR ->
        ModeVisuals(CoreUiR.string.grammar_workshop_title, CoreUiR.drawable.ic_subject_verbs, SubjectVerbs)
    LearningMode.ATELIER ->
        ModeVisuals(CoreUiR.string.atelier_title, CoreUiR.drawable.ic_subject_verbs, SubjectVerbs)
    LearningMode.FRACTIONS_LAB ->
        ModeVisuals(CoreUiR.string.math_lab_fractions_title, CoreUiR.drawable.ic_subject_math, SubjectMath)
    LearningMode.CLOCK_LAB ->
        ModeVisuals(CoreUiR.string.math_lab_clock_title, CoreUiR.drawable.ic_subject_math, SubjectMath)
    LearningMode.MONEY_LAB ->
        ModeVisuals(CoreUiR.string.math_lab_money_title, CoreUiR.drawable.ic_subject_math, SubjectMath)
    LearningMode.WORD_PROBLEMS_LAB ->
        ModeVisuals(CoreUiR.string.math_lab_word_problems_title, CoreUiR.drawable.ic_subject_math, SubjectMath)
    LearningMode.GEOMETRY_LAB ->
        ModeVisuals(CoreUiR.string.math_lab_geometry_title, CoreUiR.drawable.ic_subject_math, SubjectMath)
    LearningMode.MATH_CHALLENGE ->
        ModeVisuals(CoreUiR.string.mode_math_challenge, CoreUiR.drawable.ic_subject_arcade, SubjectArcade)
}

private fun dayLabelRes(isoDay: Int): Int = when (isoDay) {
    1 -> CoreUiR.string.day_mon
    2 -> CoreUiR.string.day_tue
    3 -> CoreUiR.string.day_wed
    4 -> CoreUiR.string.day_thu
    5 -> CoreUiR.string.day_fri
    6 -> CoreUiR.string.day_sat
    else -> CoreUiR.string.day_sun
}

private val MIN_TOUCH_TARGET = 48.dp
private const val BONUS_STEP = 10

/** Enough to read as disabled without dropping the glyph to 1.85:1. */
private const val DISABLED_GLYPH_ALPHA = 0.55f

@Preview(showBackground = true)
@Composable
private fun ParentPlanPreview() {
    StudyBuddyTheme {
        ParentPlanContent(
            state = ParentPlanState(selectedDay = 2, isLoading = false),
            onIntent = {},
            onNavigateBack = {},
        )
    }
}
