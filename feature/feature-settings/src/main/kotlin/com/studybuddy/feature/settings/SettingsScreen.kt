package com.studybuddy.feature.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.studybuddy.core.common.locale.SupportedLocale
import com.studybuddy.core.domain.model.AvatarConfig
import com.studybuddy.core.domain.model.ParentGoal
import com.studybuddy.core.ui.R as CoreUiR
import com.studybuddy.core.ui.components.LoadingState
import com.studybuddy.core.ui.components.StudyBuddyButton
import com.studybuddy.core.ui.components.StudyBuddyOutlinedButton
import com.studybuddy.core.ui.modifier.animateItemAppearance
import com.studybuddy.core.ui.navigation.isParentRoute
import com.studybuddy.core.ui.theme.CorrectGreen
import com.studybuddy.core.ui.theme.ReadingOverlayTint
import com.studybuddy.core.ui.theme.StudyBuddyTheme
import com.studybuddy.shared.whisper.WhisperModel

/**
 * Entry-point composable for the Settings screen.
 * Wires [SettingsViewModel] to the stateless [SettingsContent].
 */
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
    onNavigate: (String) -> Unit = {},
    onAppReset: () -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = androidx.compose.ui.platform.LocalContext.current

    LifecycleResumeEffect(viewModel) {
        onPauseOrDispose { viewModel.lockParentZone() }
    }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is SettingsEffect.NavigateTo -> {
                    if (!isParentRoute(effect.route) || viewModel.state.value.showParentZone) {
                        onNavigate(effect.route)
                    }
                }
                is SettingsEffect.ShowToast -> {
                    snackbarHostState.showSnackbar(context.getString(effect.messageResId))
                }
                is SettingsEffect.AppReset -> onAppReset()
            }
        }
    }

    SettingsContent(
        state = state,
        onIntent = viewModel::onIntent,
        onNavigateBack = onNavigateBack,
        snackbarHostState = snackbarHostState,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsContent(
    state: SettingsState,
    onIntent: (SettingsIntent) -> Unit,
    onNavigateBack: () -> Unit = {},
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(CoreUiR.string.settings_title)) },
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
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { padding ->
        if (state.isLoading) {
            LoadingState(modifier = Modifier.padding(padding))
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.TopCenter,
            ) {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 840.dp)
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    // -- Child Profiles (Multi-Profile Switcher) --
                    item {
                        ChildProfilesCard(
                            activeName = state.profileName,
                            profileCount = state.profiles.size,
                            onOpenSwitcher = { onIntent(SettingsIntent.OpenProfileSwitcher) },
                            modifier = Modifier.animateItemAppearance(0),
                        )
                    }

                    // -- General Section --
                    item {
                        SectionHeader(
                            title = stringResource(CoreUiR.string.settings_general),
                            modifier = Modifier.animateItemAppearance(0),
                        )
                    }
                    item {
                        LanguageSettingRow(
                            currentLocale = state.locale,
                            onLocaleSelected = { onIntent(SettingsIntent.SetLocale(it)) },
                            modifier = Modifier.animateItemAppearance(1),
                        )
                    }
                    item {
                        SwitchSettingRow(
                            label = stringResource(CoreUiR.string.settings_sound),
                            isChecked = state.isSoundEnabled,
                            onToggle = { onIntent(SettingsIntent.ToggleSound) },
                            modifier = Modifier.animateItemAppearance(2),
                        )
                    }
                    // -- Learning Section --
                    item {
                        Column(modifier = Modifier.animateItemAppearance(3)) {
                            Spacer(modifier = Modifier.height(12.dp))
                            SectionHeader(title = stringResource(CoreUiR.string.settings_learning))
                        }
                    }
                    item {
                        DailyGoalSettingRow(
                            currentGoal = state.dailyGoal,
                            onGoalSelected = { onIntent(SettingsIntent.SetDailyGoal(it)) },
                            modifier = Modifier.animateItemAppearance(4),
                        )
                    }
                    item {
                        AccentModeSettingRow(
                            isStrict = state.isAccentStrict,
                            onToggle = { onIntent(SettingsIntent.ToggleAccentStrict) },
                            modifier = Modifier.animateItemAppearance(5),
                        )
                    }
                    item {
                        DailyReminderSettingRow(
                            enabled = state.dailyReminderEnabled,
                            hour = state.dailyReminderHour,
                            minute = state.dailyReminderMinute,
                            onEnabledChange = { onIntent(SettingsIntent.SetDailyReminderEnabled(it)) },
                            onTimeSelected = { h, m -> onIntent(SettingsIntent.SetDailyReminderTime(h, m)) },
                            modifier = Modifier.animateItemAppearance(5),
                        )
                    }

                    // -- Reading & Writing Support (Dyslexia & Dysgraphia) --
                    item {
                        Column(modifier = Modifier.animateItemAppearance(5)) {
                            Spacer(modifier = Modifier.height(14.dp))
                            SectionHeader(title = stringResource(CoreUiR.string.settings_accessibility_section))
                            ReadingWritingSupportCard(
                                state = state,
                                onIntent = onIntent,
                            )
                        }
                    }

                    // -- Speech Recognition Section --
                    item {
                        Column(modifier = Modifier.animateItemAppearance(6)) {
                            Spacer(modifier = Modifier.height(12.dp))
                            SectionHeader(
                                title = stringResource(CoreUiR.string.settings_speech_recognition),
                            )
                        }
                    }
                    item {
                        SpeechModelSection(
                            state = state,
                            onIntent = onIntent,
                        )
                    }

                    // -- Parent Zone Section --
                    item {
                        Column(modifier = Modifier.animateItemAppearance(7)) {
                            Spacer(modifier = Modifier.height(12.dp))
                            SectionHeader(title = stringResource(CoreUiR.string.settings_parent_zone_section))
                        }
                    }
                    item {
                        ParentZoneLockRow(
                            isUnlocked = state.showParentZone,
                            onClick = { onIntent(SettingsIntent.OpenParentZone) },
                            modifier = Modifier.animateItemAppearance(7),
                        )
                    }
                    if (state.showParentZone) {
                        item {
                            NavigationSettingRow(
                                label = stringResource(CoreUiR.string.settings_progress_stats),
                                onClick = { onIntent(SettingsIntent.NavigateToStats) },
                                modifier = Modifier.animateItemAppearance(8),
                            )
                        }
                        item {
                            NavigationSettingRow(
                                label = stringResource(CoreUiR.string.settings_backup_export),
                                onClick = { onIntent(SettingsIntent.NavigateToBackup) },
                                modifier = Modifier.animateItemAppearance(9),
                            )
                        }
                        item {
                            NavigationSettingRow(
                                label = stringResource(CoreUiR.string.settings_daily_plan),
                                onClick = { onIntent(SettingsIntent.NavigateToParentPlan) },
                                modifier = Modifier.animateItemAppearance(10),
                            )
                        }
                        item {
                            NavigationSettingRow(
                                label = stringResource(CoreUiR.string.settings_gift_points),
                                onClick = { onIntent(SettingsIntent.OpenGiftPoints) },
                                modifier = Modifier.animateItemAppearance(10),
                            )
                        }
                        item {
                            NavigationSettingRow(
                                label = stringResource(CoreUiR.string.settings_redeem_points),
                                onClick = { onIntent(SettingsIntent.OpenRedeemPoints) },
                                modifier = Modifier.animateItemAppearance(10),
                            )
                        }
                        item {
                            ParentSavingsGoalsCard(
                                goals = state.parentGoals,
                                starBalance = state.currentPointBalance,
                                onAddClick = { onIntent(SettingsIntent.OpenAddGoalDialog) },
                                onRedeem = { onIntent(SettingsIntent.RedeemParentGoal(it)) },
                                onDelete = { onIntent(SettingsIntent.DeleteParentGoal(it)) },
                                modifier = Modifier
                                    .padding(vertical = 8.dp)
                                    .animateItemAppearance(10),
                            )
                        }
                        item {
                            NavigationSettingRow(
                                label = stringResource(CoreUiR.string.settings_family_transfer),
                                onClick = { onIntent(SettingsIntent.NavigateToBackup) },
                                modifier = Modifier.animateItemAppearance(11),
                            )
                        }
                        item {
                            ResetSettingRow(
                                onClick = { onIntent(SettingsIntent.RequestReset) },
                                modifier = Modifier.animateItemAppearance(12),
                            )
                        }
                    }

                    // Version info with debug crash trigger
                    item {
                        val context = androidx.compose.ui.platform.LocalContext.current
                        val appVersion = remember {
                            try {
                                val pi = context.packageManager.getPackageInfo(context.packageName, 0)
                                @Suppress("DEPRECATION")
                                "${pi.versionName} (${pi.versionCode})"
                            } catch (_: Exception) {
                                "unknown"
                            }
                        }
                        VersionInfoRow(
                            appVersion = appVersion,
                            modifier = Modifier.animateItemAppearance(13),
                        )
                    }

                    // Bottom spacer for scroll padding
                    item { Spacer(modifier = Modifier.animateItemAppearance(14).height(24.dp)) }
                }
            }
        }
    }

    // -- Dialogs --
    if (state.showPinDialog) {
        PinEntryDialog(
            isNewPin = !state.parentPinSet,
            error = state.pinErrorResId?.let { stringResource(it) },
            onSubmit = { pin ->
                if (state.parentPinSet) {
                    onIntent(SettingsIntent.SubmitPin(pin))
                } else {
                    onIntent(SettingsIntent.SetNewPin(pin))
                }
            },
            onDismiss = { onIntent(SettingsIntent.DismissPinDialog) },
        )
    }

    if (state.showResetDialog) {
        ResetConfirmationDialog(
            onConfirm = { text -> onIntent(SettingsIntent.ConfirmReset(text)) },
            onDismiss = { onIntent(SettingsIntent.DismissResetDialog) },
        )
    }

    if (state.showGiftPointsDialog) {
        GiftPointsDialog(
            currentBalance = state.currentPointBalance,
            onConfirm = { amount -> onIntent(SettingsIntent.ConfirmGiftPoints(amount)) },
            onDismiss = { onIntent(SettingsIntent.DismissGiftPointsDialog) },
        )
    }

    if (state.showRedeemPointsDialog) {
        RedeemPointsDialog(
            currentBalance = state.currentPointBalance,
            onConfirm = { amount -> onIntent(SettingsIntent.ConfirmRedeemPoints(amount)) },
            onDismiss = { onIntent(SettingsIntent.DismissRedeemPointsDialog) },
        )
    }

    if (state.showAddGoalDialog) {
        AddParentGoalDialog(
            onConfirm = { title, stars, emoji ->
                onIntent(SettingsIntent.AddParentGoal(title, stars, emoji))
            },
            onDismiss = { onIntent(SettingsIntent.DismissAddGoalDialog) },
        )
    }

    if (state.showProfileSwitcher) {
        com.studybuddy.core.ui.components.ProfileSwitcherDialog(
            profiles = state.profiles,
            onSelectProfile = { onIntent(SettingsIntent.SwitchProfile(it)) },
            onCreateProfile = { name, bodyId ->
                onIntent(SettingsIntent.CreateChildProfile(name, bodyId))
            },
            onDeleteProfile = if (state.showParentZone) {
                { onIntent(SettingsIntent.DeleteChildProfile(it)) }
            } else {
                null
            },
            onDismiss = { onIntent(SettingsIntent.DismissProfileSwitcher) },
        )
    }
}

@Composable
private fun ChildProfilesCard(
    activeName: String,
    profileCount: Int,
    onOpenSwitcher: () -> Unit,
    modifier: Modifier = Modifier,
) {
    androidx.compose.material3.Surface(
        onClick = onOpenSwitcher,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 4.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (activeName.isNotBlank()) {
                        "${stringResource(CoreUiR.string.profiles_section_title)} • $activeName"
                    } else {
                        stringResource(CoreUiR.string.profiles_section_title)
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = if (profileCount > 1) {
                        "${stringResource(CoreUiR.string.profiles_section_subtitle)} ($profileCount)"
                    } else {
                        stringResource(CoreUiR.string.profiles_section_subtitle)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            androidx.compose.material3.FilledTonalButton(onClick = onOpenSwitcher) {
                Text(stringResource(CoreUiR.string.profiles_manage_button))
            }
        }
    }
}

// region Section Header

@Composable
private fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(vertical = 8.dp),
    )
}

// endregion

// region Setting Rows

@Composable
private fun SwitchSettingRow(
    label: String,
    isChecked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = isChecked,
            onCheckedChange = { onToggle() },
        )
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun LanguageSettingRow(
    currentLocale: String,
    onLocaleSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showDialog by remember { mutableStateOf(false) }
    val displayName = SupportedLocale.fromCode(currentLocale).displayName

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { showDialog = true }
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(CoreUiR.string.settings_language),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = displayName,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

    if (showDialog) {
        LocalePickerDialog(
            currentLocale = currentLocale,
            onLocaleSelected = { locale ->
                onLocaleSelected(locale)
                showDialog = false
            },
            onDismiss = { showDialog = false },
        )
    }
}

@Composable
private fun DailyGoalSettingRow(
    currentGoal: Int,
    onGoalSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showDialog by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { showDialog = true }
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(CoreUiR.string.settings_daily_goal),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = stringResource(CoreUiR.string.settings_activities, currentGoal),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

    if (showDialog) {
        DailyGoalPickerDialog(
            currentGoal = currentGoal,
            onGoalSelected = { goal ->
                onGoalSelected(goal)
                showDialog = false
            },
            onDismiss = { showDialog = false },
        )
    }
}

@Composable
private fun AccentModeSettingRow(
    isStrict: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(CoreUiR.string.settings_accent_mode),
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = if (isStrict) {
                    stringResource(CoreUiR.string.settings_strict)
                } else {
                    stringResource(CoreUiR.string.settings_lenient)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = isStrict,
            onCheckedChange = { onToggle() },
        )
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DailyReminderSettingRow(
    enabled: Boolean,
    hour: Int,
    minute: Int,
    onEnabledChange: (Boolean) -> Unit,
    onTimeSelected: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            onEnabledChange(true)
        }
    }

    val toggleReminder: (Boolean) -> Unit = { targetEnabled ->
        if (!targetEnabled) {
            onEnabledChange(false)
        } else if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            val hasPermission = androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS,
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            if (hasPermission) {
                onEnabledChange(true)
            } else {
                permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            onEnabledChange(true)
        }
    }

    val presetHours = listOf(16, 17, 18, 19, 20)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { toggleReminder(!enabled) },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(CoreUiR.string.settings_daily_reminder_title),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    text = stringResource(CoreUiR.string.settings_daily_reminder_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = enabled,
                onCheckedChange = toggleReminder,
            )
        }
        if (enabled) {
            Text(
                text = stringResource(CoreUiR.string.settings_daily_reminder_time),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                presetHours.forEach { presetHour ->
                    val label = "%02d:%02d".format(presetHour, 0)
                    FilterChip(
                        selected = hour == presetHour && minute == 0,
                        onClick = { onTimeSelected(presetHour, 0) },
                        label = { Text(label) },
                    )
                }
            }
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReadingWritingSupportCard(
    state: SettingsState,
    onIntent: (SettingsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccessibilityNew,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(CoreUiR.string.settings_accessibility_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            AccessibilitySwitchRow(
                title = stringResource(CoreUiR.string.settings_dyslexia_font),
                description = stringResource(CoreUiR.string.settings_dyslexia_font_desc),
                checked = state.isDyslexiaMode,
                onToggle = { onIntent(SettingsIntent.ToggleDyslexiaMode) },
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            AccessibilitySwitchRow(
                title = stringResource(CoreUiR.string.settings_dysgraphia_mode),
                description = stringResource(CoreUiR.string.settings_dysgraphia_mode_desc),
                checked = state.isDysgraphiaMode,
                onToggle = { onIntent(SettingsIntent.ToggleDysgraphiaMode) },
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            AccessibilitySwitchRow(
                title = stringResource(CoreUiR.string.settings_reading_ruler),
                description = stringResource(CoreUiR.string.settings_reading_ruler_desc),
                checked = state.isReadingRulerEnabled,
                onToggle = { onIntent(SettingsIntent.ToggleReadingRuler) },
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            AccessibilitySwitchRow(
                title = stringResource(CoreUiR.string.settings_syllable_colors),
                description = stringResource(CoreUiR.string.settings_syllable_colors_desc),
                checked = state.isSyllableHighlightEnabled,
                onToggle = { onIntent(SettingsIntent.ToggleSyllableHighlight) },
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            AccessibilitySwitchRow(
                title = stringResource(CoreUiR.string.settings_slow_read_aloud),
                description = stringResource(CoreUiR.string.settings_slow_read_aloud_desc),
                checked = state.isSlowReadAloud,
                onToggle = { onIntent(SettingsIntent.ToggleSlowReadAloud) },
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(CoreUiR.string.settings_page_tint),
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = stringResource(CoreUiR.string.settings_page_tint_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ReadingOverlayTint.entries.forEach { tint ->
                    val selected = state.readingOverlayTint.equals(tint.id, ignoreCase = true)
                    val swatchColor = tint.paperColor ?: MaterialTheme.colorScheme.surfaceVariant
                    Row(
                        modifier = Modifier
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outline
                                },
                                shape = RoundedCornerShape(12.dp),
                            )
                            .background(
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                                shape = RoundedCornerShape(12.dp),
                            )
                            .clickable { onIntent(SettingsIntent.SetReadingOverlayTint(tint.id)) }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .background(swatchColor, CircleShape)
                                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(12.dp),
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = tint.displayName,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AccessibilitySwitchRow(
    title: String,
    description: String,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = { onToggle() },
        )
    }
}

@Composable
private fun NavigationSettingRow(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = "Navigate to $label",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun ParentZoneLockRow(
    isUnlocked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (isUnlocked) Icons.Default.LockOpen else Icons.Default.Lock,
            contentDescription = if (isUnlocked) {
                stringResource(CoreUiR.string.settings_parent_unlocked_desc)
            } else {
                stringResource(CoreUiR.string.settings_parent_locked_desc)
            },
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = if (isUnlocked) {
                stringResource(CoreUiR.string.settings_parent_unlocked)
            } else {
                stringResource(CoreUiR.string.settings_unlock_parent)
            },
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun ResetSettingRow(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(CoreUiR.string.settings_reset_all),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.error,
        )
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VersionInfoRow(
    appVersion: String,
    modifier: Modifier = Modifier,
) {
    val isDebug = remember {
        try {
            val clazz = Class.forName("com.studybuddy.app.BuildConfig")
            clazz.getField("DEBUG").getBoolean(null)
        } catch (_: Exception) {
            false
        }
    }

    Text(
        text = "v$appVersion",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = { },
                onLongClick = {
                    if (isDebug) {
                        throw RuntimeException("StudyBuddy test crash - ACRA -> GitHub Issues")
                    }
                },
            )
            .padding(vertical = 16.dp),
    )
}

@Composable
private fun SpeechModelSection(
    state: SettingsState,
    onIntent: (SettingsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = stringResource(CoreUiR.string.settings_speech_description),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 4.dp),
        )
        Spacer(modifier = Modifier.height(8.dp))
        WhisperModel.entries.forEach { model ->
            val isDownloaded = model in state.downloadedModels
            val isSelected = model == state.selectedModel
            val isDownloading = state.downloadingModel == model
            SpeechModelRow(
                model = model,
                isDownloaded = isDownloaded,
                isSelected = isSelected,
                isDownloading = isDownloading,
                downloadProgress = if (isDownloading) state.modelDownloadProgress else null,
                onDownload = { onIntent(SettingsIntent.DownloadModel(model)) },
                onSelect = { onIntent(SettingsIntent.SelectModel(model)) },
                onDelete = { onIntent(SettingsIntent.DeleteModel(model)) },
            )
        }
        if (state.totalModelStorageMb > 0) {
            Text(
                text = stringResource(
                    CoreUiR.string.settings_model_storage_used,
                    "${state.totalModelStorageMb} MB",
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun SpeechModelRow(
    model: WhisperModel,
    isDownloaded: Boolean,
    isSelected: Boolean,
    isDownloading: Boolean,
    downloadProgress: Float?,
    onDownload: () -> Unit,
    onSelect: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    androidx.compose.material3.Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            },
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = model.displayName,
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = model.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(CoreUiR.string.settings_model_size, "${model.sizeMb} MB"),
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                when {
                    isDownloading -> {
                        androidx.compose.material3.CircularProgressIndicator(
                            progress = { downloadProgress ?: 0f },
                            modifier = Modifier.size(36.dp),
                        )
                    }
                    isDownloaded && isSelected -> {
                        Text(
                            text = stringResource(CoreUiR.string.settings_model_active),
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                    isDownloaded -> {
                        Row {
                            TextButton(onClick = onSelect) {
                                Text(stringResource(CoreUiR.string.settings_model_use))
                            }
                            TextButton(onClick = onDelete) {
                                Text(
                                    text = "✕",
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                    else -> {
                        StudyBuddyButton(
                            text = stringResource(CoreUiR.string.settings_model_download),
                            onClick = onDownload,
                        )
                    }
                }
            }
            if (isDownloading && downloadProgress != null) {
                Spacer(modifier = Modifier.height(8.dp))
                androidx.compose.material3.LinearProgressIndicator(
                    progress = { downloadProgress },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = "${(downloadProgress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.align(Alignment.End),
                )
            }
        }
    }
}

// endregion

// region Dialogs

@Composable
private fun LocalePickerDialog(
    currentLocale: String,
    onLocaleSelected: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(CoreUiR.string.settings_select_language)) },
        text = {
            Column {
                SupportedLocale.entries.forEach { locale ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onLocaleSelected(locale.code) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = locale.code == currentLocale,
                            onClick = { onLocaleSelected(locale.code) },
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = locale.displayName,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(CoreUiR.string.cancel))
            }
        },
    )
}

@Composable
private fun DailyGoalPickerDialog(
    currentGoal: Int,
    onGoalSelected: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(CoreUiR.string.settings_set_daily_goal)) },
        text = {
            Column {
                DAILY_GOAL_OPTIONS.forEach { goal ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onGoalSelected(goal) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = goal == currentGoal,
                            onClick = { onGoalSelected(goal) },
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(CoreUiR.string.settings_activities_per_day, goal),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(CoreUiR.string.cancel))
            }
        },
    )
}

@Composable
private fun PinEntryDialog(
    isNewPin: Boolean,
    error: String?,
    onSubmit: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var pin by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isNewPin) {
                    stringResource(CoreUiR.string.settings_create_pin)
                } else {
                    stringResource(CoreUiR.string.settings_enter_pin_title)
                },
            )
        },
        text = {
            Column {
                Text(
                    text = if (isNewPin) {
                        stringResource(CoreUiR.string.settings_set_pin_desc)
                    } else {
                        stringResource(CoreUiR.string.settings_enter_pin_desc)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = pin,
                    onValueChange = { value ->
                        if (value.length <= SettingsViewModel.PIN_LENGTH && value.all { it.isDigit() }) {
                            pin = value
                        }
                    },
                    label = { Text(stringResource(CoreUiR.string.settings_pin_label)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.NumberPassword,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (pin.length == SettingsViewModel.PIN_LENGTH) {
                                onSubmit(pin)
                            }
                        },
                    ),
                    isError = error != null,
                    supportingText = error?.let { { Text(text = it) } },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            StudyBuddyButton(
                text = if (isNewPin) {
                    stringResource(CoreUiR.string.settings_set_pin_btn)
                } else {
                    stringResource(CoreUiR.string.settings_unlock_btn)
                },
                onClick = { onSubmit(pin) },
                enabled = pin.length == SettingsViewModel.PIN_LENGTH,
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

@Composable
private fun ResetConfirmationDialog(
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var confirmText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(CoreUiR.string.settings_reset_title),
                color = MaterialTheme.colorScheme.error,
            )
        },
        text = {
            Column {
                Text(
                    text = stringResource(CoreUiR.string.settings_reset_warning),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(CoreUiR.string.settings_type_reset),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = confirmText,
                    onValueChange = { confirmText = it },
                    singleLine = true,
                    placeholder = { Text("RESET") },
                    isError = confirmText.isNotEmpty() &&
                        confirmText != SettingsViewModel.RESET_CONFIRMATION_TEXT,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            StudyBuddyButton(
                text = stringResource(CoreUiR.string.settings_reset_everything),
                onClick = { onConfirm(confirmText) },
                enabled = confirmText == SettingsViewModel.RESET_CONFIRMATION_TEXT,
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

/**
 * The opposite of [GiftPointsDialog]: the parent takes stars back for something real.
 *
 * The amount is capped at the balance in the UI as well as in the use case, so the
 * parent sees the limit rather than silently getting less than they typed.
 */
@Composable
private fun RedeemPointsDialog(
    currentBalance: Long,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var amountText by remember { mutableStateOf("") }
    val amount = amountText.toIntOrNull() ?: 0
    val affordable = currentBalance.coerceAtLeast(0L)
    val isValid = amount >= 1 && amount <= affordable

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(CoreUiR.string.settings_redeem_points_title)) },
        text = {
            Column {
                Text(
                    text = stringResource(CoreUiR.string.settings_redeem_points_message),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(CoreUiR.string.settings_current_balance, currentBalance),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { value ->
                        if (value.isEmpty() || (value.all { it.isDigit() } && value.length <= 5)) {
                            amountText = value
                        }
                    },
                    label = { Text(stringResource(CoreUiR.string.settings_gift_amount_label)) },
                    singleLine = true,
                    isError = amount > affordable,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { if (isValid) onConfirm(amount) },
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            StudyBuddyButton(
                text = stringResource(CoreUiR.string.settings_redeem_points_title),
                onClick = { onConfirm(amount) },
                enabled = isValid,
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

@Composable
private fun GiftPointsDialog(
    currentBalance: Long,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var amountText by remember { mutableStateOf("") }
    val amount = amountText.toIntOrNull() ?: 0
    val isValid = amount in 1..SettingsViewModel.MAX_GIFT_POINTS

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(CoreUiR.string.settings_gift_points)) },
        text = {
            Column {
                Text(
                    text = stringResource(CoreUiR.string.settings_gift_points_desc),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(CoreUiR.string.settings_current_balance, currentBalance),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { value ->
                        if (value.isEmpty() || (value.all { it.isDigit() } && value.length <= 5)) {
                            amountText = value
                        }
                    },
                    label = { Text(stringResource(CoreUiR.string.settings_gift_amount_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { if (isValid) onConfirm(amount) },
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            StudyBuddyButton(
                text = stringResource(CoreUiR.string.settings_gift_confirm),
                onClick = { onConfirm(amount) },
                enabled = isValid,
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

// region Constants

private val DAILY_GOAL_OPTIONS = listOf(3, 5, 10)

// endregion

// region Previews

@Preview(showBackground = true)
@Composable
private fun SettingsScreenPreview() {
    StudyBuddyTheme {
        SettingsContent(
            state = SettingsState(
                profileName = "Lea",
                avatarConfig = AvatarConfig(
                    bodyId = "unicorn",
                    hatId = "hat_crown",
                    faceId = "none",
                    outfitId = "default",
                    petId = "pet_chick",
                ),
                locale = "fr",
                isSoundEnabled = true,
                dailyGoal = 5,
                isAccentStrict = false,
                selectedTheme = "sunset",
                showParentZone = false,
                isLoading = false,
            ),
            onIntent = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsScreenParentZonePreview() {
    StudyBuddyTheme {
        SettingsContent(
            state = SettingsState(
                profileName = "Max",
                avatarConfig = AvatarConfig.default(),
                locale = "en",
                isSoundEnabled = false,
                dailyGoal = 10,
                isAccentStrict = true,
                selectedTheme = "ocean",
                showParentZone = true,
                parentPinSet = true,
                isLoading = false,
            ),
            onIntent = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsScreenLoadingPreview() {
    StudyBuddyTheme {
        SettingsContent(
            state = SettingsState(isLoading = true),
            onIntent = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun PinDialogNewPreview() {
    StudyBuddyTheme {
        PinEntryDialog(
            isNewPin = true,
            error = null,
            onSubmit = {},
            onDismiss = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun PinDialogErrorPreview() {
    StudyBuddyTheme {
        PinEntryDialog(
            isNewPin = false,
            error = "Incorrect PIN. Try again.",
            onSubmit = {},
            onDismiss = {},
        )
    }
}

@Composable
private fun ParentSavingsGoalsCard(
    goals: List<ParentGoal>,
    starBalance: Long,
    onAddClick: () -> Unit,
    onRedeem: (String) -> Unit,
    onDelete: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(CoreUiR.string.parent_goals_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(CoreUiR.string.parent_goals_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                FilledTonalButton(onClick = onAddClick) {
                    Text(stringResource(CoreUiR.string.parent_goals_add))
                }
            }

            if (goals.isEmpty()) {
                Text(
                    text = stringResource(CoreUiR.string.parent_goals_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                goals.forEach { goal ->
                    val reachable = goal.isReachableWith(starBalance)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(text = goal.emoji, style = MaterialTheme.typography.titleLarge)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = goal.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = stringResource(
                                            CoreUiR.string.parent_goals_progress_label,
                                            starBalance.coerceAtLeast(0L).toInt(),
                                            goal.targetStars,
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (reachable) {
                                            CorrectGreen
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                }
                                if (goal.isRedeemed) {
                                    Text(
                                        text = stringResource(CoreUiR.string.parent_goals_redeemed_badge),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = CorrectGreen,
                                    )
                                } else if (reachable) {
                                    FilledTonalButton(onClick = { onRedeem(goal.id) }) {
                                        Text(
                                            stringResource(
                                                CoreUiR.string.parent_goals_redeem_button,
                                                goal.targetStars,
                                            ),
                                        )
                                    }
                                }
                                IconButton(onClick = { onDelete(goal.id) }) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = stringResource(CoreUiR.string.parent_goals_delete),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            if (!goal.isRedeemed) {
                                LinearProgressIndicator(
                                    progress = { goal.progressFor(starBalance) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape),
                                    color = if (reachable) CorrectGreen else MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddParentGoalDialog(
    onConfirm: (title: String, targetStars: Int, emoji: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val emojiOptions = listOf("🎬", "🍦", "🍕", "🎮", "🏖️", "🎁")
    var title by remember { mutableStateOf("") }
    var targetStarsText by remember { mutableStateOf("300") }
    var selectedEmoji by remember { mutableStateOf(emojiOptions.first()) }
    val parsedStars = targetStarsText.trim().toIntOrNull() ?: 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(CoreUiR.string.parent_goals_add)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(CoreUiR.string.parent_goals_name_label)) },
                    placeholder = { Text(stringResource(CoreUiR.string.parent_goals_name_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = targetStarsText,
                    onValueChange = { input -> targetStarsText = input.filter { it.isDigit() } },
                    label = { Text(stringResource(CoreUiR.string.parent_goals_stars_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = stringResource(CoreUiR.string.parent_goals_emoji_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    emojiOptions.forEach { emoji ->
                        FilterChip(
                            selected = selectedEmoji == emoji,
                            onClick = { selectedEmoji = emoji },
                            label = { Text(emoji) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(title, parsedStars, selectedEmoji) },
                enabled = title.isNotBlank() && parsedStars > 0,
            ) {
                Text(stringResource(CoreUiR.string.parent_goals_add))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(CoreUiR.string.cancel))
            }
        },
    )
}

@Preview(showBackground = true)
@Composable
private fun ResetDialogPreview() {
    StudyBuddyTheme {
        ResetConfirmationDialog(
            onConfirm = {},
            onDismiss = {},
        )
    }
}

// endregion
