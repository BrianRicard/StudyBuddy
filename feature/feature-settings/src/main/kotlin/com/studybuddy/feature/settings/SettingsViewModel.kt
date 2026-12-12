package com.studybuddy.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studybuddy.core.domain.model.AvatarConfig
import com.studybuddy.core.domain.model.ParentGoal
import com.studybuddy.core.domain.model.ParentGoalCodec
import com.studybuddy.core.domain.model.PointSource
import com.studybuddy.core.domain.repository.ActiveProfileProvider
import com.studybuddy.core.domain.repository.AvatarRepository
import com.studybuddy.core.domain.repository.BackupRepository
import com.studybuddy.core.domain.repository.PointsRepository
import com.studybuddy.core.domain.repository.ProfileRepository
import com.studybuddy.core.domain.repository.SettingsRepository
import com.studybuddy.core.domain.repository.StudyReminderScheduler
import com.studybuddy.core.domain.usecase.points.RedeemPointsUseCase
import com.studybuddy.core.domain.usecase.profile.ChildProfileSummary
import com.studybuddy.core.domain.usecase.profile.ManageProfilesUseCase
import com.studybuddy.core.ui.navigation.StudyBuddyRoutes
import com.studybuddy.shared.points.AwardPointsUseCase
import com.studybuddy.shared.whisper.ModelDownloadManager
import com.studybuddy.shared.whisper.WhisperModel
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * UI state for the Settings screen.
 */
data class SettingsState(
    val profileName: String = "",
    val avatarConfig: AvatarConfig? = null,
    val profiles: List<ChildProfileSummary> = emptyList(),
    val showProfileSwitcher: Boolean = false,
    val locale: String = "en",
    val isSoundEnabled: Boolean = true,
    val dailyGoal: Int = 5,
    val isAccentStrict: Boolean = false,
    val selectedTheme: String = "sunset",
    val showParentZone: Boolean = false,
    val parentPinSet: Boolean = false,
    val showPinDialog: Boolean = false,
    @androidx.annotation.StringRes val pinErrorResId: Int? = null,
    val showResetDialog: Boolean = false,
    val showGiftPointsDialog: Boolean = false,
    val showRedeemPointsDialog: Boolean = false,
    val currentPointBalance: Long = 0,
    val parentGoals: List<ParentGoal> = emptyList(),
    val showAddGoalDialog: Boolean = false,
    val isLoading: Boolean = true,
    // Speech model management
    val downloadedModels: Set<WhisperModel> = emptySet(),
    val selectedModel: WhisperModel? = null,
    val downloadingModel: WhisperModel? = null,
    val modelDownloadProgress: Float = 0f,
    val totalModelStorageMb: Long = 0,
    // Dyslexia & Dysgraphia support
    val isDyslexiaMode: Boolean = false,
    val readingOverlayTint: String = "none",
    val isReadingRulerEnabled: Boolean = false,
    val isSyllableHighlightEnabled: Boolean = false,
    val isSlowReadAloud: Boolean = false,
    val isDysgraphiaMode: Boolean = false,
    // Gentle daily study reminder
    val dailyReminderEnabled: Boolean = false,
    val dailyReminderHour: Int = 17,
    val dailyReminderMinute: Int = 0,
)

/**
 * User actions dispatched to the Settings ViewModel.
 */
sealed interface SettingsIntent {
    /** Also enforced when an old dialog or delayed click fires after locking. */
    sealed interface ParentAction : SettingsIntent

    data class SetLocale(val locale: String) : SettingsIntent
    data object ToggleSound : SettingsIntent
    data class SetDailyGoal(val goal: Int) : SettingsIntent
    data object ToggleAccentStrict : SettingsIntent
    data object OpenParentZone : SettingsIntent
    data class SubmitPin(val pin: String) : SettingsIntent
    data class SetNewPin(val pin: String) : SettingsIntent
    data object DismissPinDialog : SettingsIntent
    data object RequestReset : ParentAction
    data class ConfirmReset(val confirmText: String) : ParentAction
    data object DismissResetDialog : SettingsIntent
    data object NavigateToAvatarCloset : SettingsIntent
    data object NavigateToStats : SettingsIntent
    data object NavigateToBackup : ParentAction
    data object OpenGiftPoints : ParentAction
    data class ConfirmGiftPoints(val amount: Int) : ParentAction
    data object DismissGiftPointsDialog : SettingsIntent
    data object NavigateToParentPlan : ParentAction
    data object OpenRedeemPoints : ParentAction
    data class ConfirmRedeemPoints(val amount: Int) : ParentAction
    data object DismissRedeemPointsDialog : SettingsIntent
    data object OpenAddGoalDialog : ParentAction
    data object DismissAddGoalDialog : SettingsIntent
    data class AddParentGoal(
        val title: String,
        val targetStars: Int,
        val emoji: String,
    ) : ParentAction
    data class RedeemParentGoal(val goalId: String) : ParentAction
    data class DeleteParentGoal(val goalId: String) : ParentAction
    data object OpenProfileSwitcher : SettingsIntent
    data object DismissProfileSwitcher : SettingsIntent
    data class SwitchProfile(val profileId: String) : SettingsIntent
    data class CreateChildProfile(
        val name: String,
        val bodyId: String,
    ) : SettingsIntent
    data class DeleteChildProfile(val profileId: String) : ParentAction
    data class DownloadModel(val model: WhisperModel) : SettingsIntent
    data class SelectModel(val model: WhisperModel) : SettingsIntent
    data class DeleteModel(val model: WhisperModel) : SettingsIntent

    // Dyslexia & Dysgraphia support
    data object ToggleDyslexiaMode : SettingsIntent
    data class SetReadingOverlayTint(val tintId: String) : SettingsIntent
    data object ToggleReadingRuler : SettingsIntent
    data object ToggleSyllableHighlight : SettingsIntent
    data object ToggleSlowReadAloud : SettingsIntent
    data object ToggleDysgraphiaMode : SettingsIntent

    // Gentle daily study reminder
    data class SetDailyReminderEnabled(val enabled: Boolean) : SettingsIntent
    data class SetDailyReminderTime(val hour: Int, val minute: Int) : SettingsIntent
}

/**
 * One-shot side effects emitted by the Settings ViewModel.
 */
sealed interface SettingsEffect {
    data class NavigateTo(val route: String) : SettingsEffect
    data class ShowToast(@androidx.annotation.StringRes val messageResId: Int) : SettingsEffect
    data object AppReset : SettingsEffect
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val profileRepository: ProfileRepository,
    private val avatarRepository: AvatarRepository,
    private val backupRepository: BackupRepository,
    private val awardPointsUseCase: AwardPointsUseCase,
    private val redeemPointsUseCase: RedeemPointsUseCase,
    private val pointsRepository: PointsRepository,
    private val modelDownloadManager: ModelDownloadManager,
    private val manageProfiles: ManageProfilesUseCase,
    private val activeProfile: ActiveProfileProvider = ActiveProfileProvider.Default,
    private val studyReminderScheduler: StudyReminderScheduler = StudyReminderScheduler.NoOp,
) : ViewModel() {

    private val _state = MutableStateFlow(SettingsState())
    val state: StateFlow<SettingsState> = _state.asStateFlow()

    private val _effects = MutableSharedFlow<SettingsEffect>()
    val effects: SharedFlow<SettingsEffect> = _effects.asSharedFlow()

    private var storedPinHash: Int? = null
    private var pinLoaded = false

    init {
        observeSettings()
        observeAccessibilitySettings()
        observeDailyReminder()
        observeProfile()
        observeAllProfiles()
        observePinHash()
        observePoints()
        observeParentGoals()
        refreshModelState()
    }

    fun onIntent(intent: SettingsIntent) {
        if (intent is SettingsIntent.ParentAction && !_state.value.showParentZone) return
        when (intent) {
            is SettingsIntent.SetLocale -> setLocale(intent.locale)
            is SettingsIntent.ToggleSound -> toggleSound()
            is SettingsIntent.SetDailyGoal -> setDailyGoal(intent.goal)
            is SettingsIntent.ToggleAccentStrict -> toggleAccentStrict()
            is SettingsIntent.OpenParentZone -> openParentZone()
            is SettingsIntent.SubmitPin -> submitPin(intent.pin)
            is SettingsIntent.SetNewPin -> setNewPin(intent.pin)
            is SettingsIntent.DismissPinDialog -> dismissPinDialog()
            is SettingsIntent.RequestReset -> requestReset()
            is SettingsIntent.ConfirmReset -> confirmReset(intent.confirmText)
            is SettingsIntent.DismissResetDialog -> dismissResetDialog()
            is SettingsIntent.NavigateToAvatarCloset -> navigateTo(StudyBuddyRoutes.AVATAR)
            is SettingsIntent.NavigateToStats -> navigateTo(StudyBuddyRoutes.STATS)
            is SettingsIntent.NavigateToBackup -> navigateTo(StudyBuddyRoutes.BACKUP)
            is SettingsIntent.OpenGiftPoints -> openGiftPoints()
            is SettingsIntent.ConfirmGiftPoints -> confirmGiftPoints(intent.amount)
            is SettingsIntent.DismissGiftPointsDialog -> dismissGiftPointsDialog()
            is SettingsIntent.NavigateToParentPlan -> navigateTo(StudyBuddyRoutes.PARENT_PLAN)
            is SettingsIntent.OpenRedeemPoints -> _state.update { it.copy(showRedeemPointsDialog = true) }
            is SettingsIntent.ConfirmRedeemPoints -> confirmRedeemPoints(intent.amount)
            is SettingsIntent.DismissRedeemPointsDialog ->
                _state.update { it.copy(showRedeemPointsDialog = false) }
            is SettingsIntent.OpenAddGoalDialog -> _state.update { it.copy(showAddGoalDialog = true) }
            is SettingsIntent.DismissAddGoalDialog -> _state.update { it.copy(showAddGoalDialog = false) }
            is SettingsIntent.AddParentGoal -> addParentGoal(intent.title, intent.targetStars, intent.emoji)
            is SettingsIntent.RedeemParentGoal -> redeemParentGoal(intent.goalId)
            is SettingsIntent.DeleteParentGoal -> deleteParentGoal(intent.goalId)
            is SettingsIntent.OpenProfileSwitcher -> _state.update { it.copy(showProfileSwitcher = true) }
            is SettingsIntent.DismissProfileSwitcher -> _state.update { it.copy(showProfileSwitcher = false) }
            is SettingsIntent.SwitchProfile -> viewModelScope.launch {
                manageProfiles.switchProfile(intent.profileId)
                _state.update { it.copy(showProfileSwitcher = false) }
            }
            is SettingsIntent.CreateChildProfile -> viewModelScope.launch {
                manageProfiles.createProfile(intent.name, intent.bodyId)
                _state.update { it.copy(showProfileSwitcher = false) }
            }
            is SettingsIntent.DeleteChildProfile -> viewModelScope.launch {
                manageProfiles.deleteProfile(intent.profileId)
            }
            is SettingsIntent.DownloadModel -> downloadModel(intent.model)
            is SettingsIntent.SelectModel -> selectModel(intent.model)
            is SettingsIntent.DeleteModel -> deleteModel(intent.model)
            is SettingsIntent.ToggleDyslexiaMode -> toggleDyslexiaMode()
            is SettingsIntent.SetReadingOverlayTint -> setReadingOverlayTint(intent.tintId)
            is SettingsIntent.ToggleReadingRuler -> toggleReadingRuler()
            is SettingsIntent.ToggleSyllableHighlight -> toggleSyllableHighlight()
            is SettingsIntent.ToggleSlowReadAloud -> toggleSlowReadAloud()
            is SettingsIntent.ToggleDysgraphiaMode -> toggleDysgraphiaMode()
            is SettingsIntent.SetDailyReminderEnabled -> setDailyReminderEnabled(intent.enabled)
            is SettingsIntent.SetDailyReminderTime -> setDailyReminderTime(intent.hour, intent.minute)
        }
    }

    /**
     * Combines all settings flows into a single reactive stream that keeps
     * the UI state in sync with DataStore changes.
     */
    private fun observeSettings() {
        viewModelScope.launch {
            combine(
                combine(
                    settingsRepository.getAppLocale(),
                    settingsRepository.isSoundEnabled(),
                ) { locale, sound -> Pair(locale, sound) },
                combine(
                    settingsRepository.getDailyGoal(),
                    settingsRepository.isAccentStrict(),
                    settingsRepository.getSelectedTheme(),
                ) { goal, accent, theme -> Triple(goal, accent, theme) },
            ) { (locale, sound), (goal, accent, theme) ->
                SettingsData(
                    locale = locale,
                    isSoundEnabled = sound,
                    dailyGoal = goal,
                    isAccentStrict = accent,
                    selectedTheme = theme,
                )
            }.collect { data ->
                _state.update {
                    it.copy(
                        locale = data.locale,
                        isSoundEnabled = data.isSoundEnabled,
                        dailyGoal = data.dailyGoal,
                        isAccentStrict = data.isAccentStrict,
                        selectedTheme = data.selectedTheme,
                        isLoading = false,
                    )
                }
            }
        }
    }

    private fun observeAccessibilitySettings() {
        viewModelScope.launch {
            combine(
                combine(
                    settingsRepository.isDyslexiaModeEnabled(),
                    settingsRepository.getReadingOverlayTint(),
                    settingsRepository.isReadingRulerEnabled(),
                ) { dyslexia, tint, ruler -> Triple(dyslexia, tint, ruler) },
                combine(
                    settingsRepository.isSyllableHighlightEnabled(),
                    settingsRepository.isSlowReadAloudEnabled(),
                    settingsRepository.isDysgraphiaModeEnabled(),
                ) { syllable, slow, dysgraphia -> Triple(syllable, slow, dysgraphia) },
            ) { (dyslexia, tint, ruler), (syllable, slow, dysgraphia) ->
                AccessibilitySettingsData(
                    isDyslexiaMode = dyslexia,
                    readingOverlayTint = tint,
                    isReadingRulerEnabled = ruler,
                    isSyllableHighlightEnabled = syllable,
                    isSlowReadAloud = slow,
                    isDysgraphiaMode = dysgraphia,
                )
            }.collect { a11y ->
                _state.update {
                    it.copy(
                        isDyslexiaMode = a11y.isDyslexiaMode,
                        readingOverlayTint = a11y.readingOverlayTint,
                        isReadingRulerEnabled = a11y.isReadingRulerEnabled,
                        isSyllableHighlightEnabled = a11y.isSyllableHighlightEnabled,
                        isSlowReadAloud = a11y.isSlowReadAloud,
                        isDysgraphiaMode = a11y.isDysgraphiaMode,
                    )
                }
            }
        }
    }

    private fun observeDailyReminder() {
        viewModelScope.launch {
            combine(
                settingsRepository.isDailyReminderEnabled(),
                settingsRepository.getDailyReminderHour(),
                settingsRepository.getDailyReminderMinute(),
            ) { enabled, hour, minute ->
                Triple(enabled, hour, minute)
            }.collect { (enabled, hour, minute) ->
                _state.update {
                    it.copy(
                        dailyReminderEnabled = enabled,
                        dailyReminderHour = hour,
                        dailyReminderMinute = minute,
                    )
                }
            }
        }
    }

    /**
     * Observes the persisted parent PIN hash from DataStore so the
     * in-memory [storedPinHash] survives process death.
     */
    private fun observePinHash() {
        viewModelScope.launch {
            settingsRepository.getParentPinHash().collect { hash ->
                if (pinLoaded && storedPinHash != hash) lockParentZone()
                pinLoaded = true
                storedPinHash = hash
                _state.update { it.copy(parentPinSet = hash != null) }
            }
        }
    }

    private fun observeAllProfiles() {
        viewModelScope.launch {
            manageProfiles.observeProfiles().collect { profiles ->
                _state.update { it.copy(profiles = profiles) }
            }
        }
    }

    /**
     * Observes the active profile and its avatar configuration to display
     * in the profile card at the top of Settings.
     */
    private fun observeProfile() {
        viewModelScope.launch {
            activeProfile.observeActiveProfileId().distinctUntilChanged().flatMapLatest { activeId ->
                lockParentZone()
                combine(
                    profileRepository.getActiveProfile(),
                    avatarRepository.getAvatarConfig(activeId),
                ) { profile, avatarConfig ->
                    Pair(profile, avatarConfig)
                }
            }.collect { (profile, avatarConfig) ->
                _state.update {
                    it.copy(
                        profileName = profile?.name ?: "",
                        avatarConfig = avatarConfig ?: profile?.avatarConfig,
                    )
                }
            }
        }
    }

    private fun setLocale(locale: String) {
        viewModelScope.launch {
            settingsRepository.setAppLocale(locale)
        }
    }

    private fun toggleSound() {
        viewModelScope.launch {
            settingsRepository.setSoundEnabled(!_state.value.isSoundEnabled)
        }
    }

    private fun setDailyGoal(goal: Int) {
        viewModelScope.launch {
            settingsRepository.setDailyGoal(goal)
        }
    }

    private fun toggleAccentStrict() {
        viewModelScope.launch {
            settingsRepository.setAccentStrict(!_state.value.isAccentStrict)
        }
    }

    private fun toggleDyslexiaMode() {
        viewModelScope.launch {
            settingsRepository.setDyslexiaModeEnabled(!_state.value.isDyslexiaMode)
        }
    }

    private fun setReadingOverlayTint(tintId: String) {
        viewModelScope.launch {
            settingsRepository.setReadingOverlayTint(tintId)
        }
    }

    private fun toggleReadingRuler() {
        viewModelScope.launch {
            settingsRepository.setReadingRulerEnabled(!_state.value.isReadingRulerEnabled)
        }
    }

    private fun toggleSyllableHighlight() {
        viewModelScope.launch {
            settingsRepository.setSyllableHighlightEnabled(!_state.value.isSyllableHighlightEnabled)
        }
    }

    private fun toggleSlowReadAloud() {
        viewModelScope.launch {
            settingsRepository.setSlowReadAloudEnabled(!_state.value.isSlowReadAloud)
        }
    }

    private fun toggleDysgraphiaMode() {
        viewModelScope.launch {
            val next = !_state.value.isDysgraphiaMode
            settingsRepository.setDysgraphiaModeEnabled(next)
            // When enabling dysgraphia support, also switch accents to lenient automatically
            if (next && _state.value.isAccentStrict) {
                settingsRepository.setAccentStrict(false)
            }
        }
    }

    private fun setDailyReminderEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setDailyReminderEnabled(enabled)
            val current = _state.value
            if (enabled) {
                studyReminderScheduler.scheduleDailyReminder(
                    current.dailyReminderHour,
                    current.dailyReminderMinute,
                )
            } else {
                studyReminderScheduler.cancelDailyReminder()
            }
        }
    }

    private fun setDailyReminderTime(
        hour: Int,
        minute: Int,
    ) {
        val safeHour = hour.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)
        viewModelScope.launch {
            settingsRepository.setDailyReminderHour(safeHour)
            settingsRepository.setDailyReminderMinute(safeMinute)
            if (_state.value.dailyReminderEnabled) {
                studyReminderScheduler.scheduleDailyReminder(safeHour, safeMinute)
            }
        }
    }

    internal fun lockParentZone() {
        _state.update {
            it.copy(
                showParentZone = false,
                showPinDialog = false,
                pinErrorResId = null,
                showResetDialog = false,
                showGiftPointsDialog = false,
                showRedeemPointsDialog = false,
                showAddGoalDialog = false,
                showProfileSwitcher = false,
            )
        }
    }

    private fun openParentZone() {
        // A pending DataStore read must never look like permission to replace an existing PIN.
        if (!pinLoaded) return
        if (_state.value.showParentZone) {
            lockParentZone()
        } else {
            _state.update { it.copy(showPinDialog = true, pinErrorResId = null) }
        }
    }

    /**
     * Verifies the entered PIN against the stored hash.
     */
    private fun submitPin(pin: String) {
        if (!_state.value.showPinDialog || storedPinHash == null) return
        if (pin.length != PIN_LENGTH || !pin.all(Char::isDigit)) {
            _state.update { it.copy(pinErrorResId = com.studybuddy.core.ui.R.string.settings_pin_wrong_length) }
            return
        }
        if (pin.hashCode() == storedPinHash) {
            _state.update {
                it.copy(
                    showParentZone = true,
                    showPinDialog = false,
                    pinErrorResId = null,
                )
            }
        } else {
            _state.update { it.copy(pinErrorResId = com.studybuddy.core.ui.R.string.settings_pin_incorrect) }
        }
    }

    /**
     * Sets a new parent PIN (hashed for simple local storage).
     * The hash is persisted in DataStore so it survives process death.
     */
    private fun setNewPin(pin: String) {
        if (!_state.value.showPinDialog || !pinLoaded || storedPinHash != null) return
        if (pin.length != PIN_LENGTH || !pin.all(Char::isDigit)) {
            _state.update { it.copy(pinErrorResId = com.studybuddy.core.ui.R.string.settings_pin_wrong_length) }
            return
        }
        val hash = pin.hashCode()
        storedPinHash = hash
        _state.update {
            it.copy(
                showParentZone = true,
                showPinDialog = false,
                pinErrorResId = null,
                parentPinSet = true,
            )
        }
        viewModelScope.launch {
            settingsRepository.setParentPinHash(hash)
            _effects.emit(SettingsEffect.ShowToast(com.studybuddy.core.ui.R.string.settings_pin_set_success))
        }
    }

    private fun dismissPinDialog() {
        _state.update { it.copy(showPinDialog = false, pinErrorResId = null) }
    }

    private fun requestReset() {
        _state.update { it.copy(showResetDialog = true) }
    }

    /**
     * Confirms the app reset only if the user typed "RESET" exactly.
     * Clears the database and emits [SettingsEffect.AppReset].
     */
    private fun confirmReset(confirmText: String) {
        if (confirmText != RESET_CONFIRMATION_TEXT) {
            viewModelScope.launch {
                _effects.emit(
                    SettingsEffect.ShowToast(com.studybuddy.core.ui.R.string.settings_type_reset_confirm),
                )
            }
            return
        }
        viewModelScope.launch {
            try {
                // Clear all database tables and preferences
                backupRepository.resetDatabase()
                settingsRepository.setParentPinHash(null)
                settingsRepository.clearAll()
                _state.update { it.copy(showResetDialog = false) }
                storedPinHash = null
                _effects.emit(SettingsEffect.AppReset)
            } catch (e: Exception) {
                _effects.emit(
                    SettingsEffect.ShowToast(com.studybuddy.core.ui.R.string.settings_reset_failed),
                )
            }
        }
    }

    private fun dismissResetDialog() {
        _state.update { it.copy(showResetDialog = false) }
    }

    private fun observePoints() {
        viewModelScope.launch {
            activeProfile.observeActiveProfileId()
                .flatMapLatest { id -> pointsRepository.getTotalPoints(id) }
                .collect { total ->
                    _state.update { it.copy(currentPointBalance = total) }
                }
        }
    }

    private fun openGiftPoints() {
        _state.update { it.copy(showGiftPointsDialog = true) }
    }

    private fun confirmGiftPoints(amount: Int) {
        if (amount <= 0 || amount > MAX_GIFT_POINTS) return
        _state.update { it.copy(showGiftPointsDialog = false) }
        viewModelScope.launch {
            val activeId = activeProfile.currentProfileId()
            awardPointsUseCase(
                profileId = activeId,
                basePoints = amount,
                streak = 0,
                source = PointSource.GIFT,
                reason = "Gift from parent",
            )
            _effects.emit(SettingsEffect.ShowToast(com.studybuddy.core.ui.R.string.settings_gift_points_success))
        }
    }

    /**
     * Trades stars for something real the parent hands over.
     *
     * [RedeemPointsUseCase] clamps to the balance, so the toast reports what was
     * *actually* spent rather than what was typed — a parent who asks for 500 from a
     * balance of 120 has spent 120, and the child's total never goes negative.
     */
    private fun confirmRedeemPoints(amount: Int) {
        _state.update { it.copy(showRedeemPointsDialog = false) }
        viewModelScope.launch {
            val activeId = activeProfile.currentProfileId()
            val spent = redeemPointsUseCase(
                profileId = activeId,
                amount = amount,
                reason = "Traded for a gift",
            )
            _effects.emit(
                if (spent > 0) {
                    SettingsEffect.ShowToast(com.studybuddy.core.ui.R.string.settings_redeem_points_success)
                } else {
                    SettingsEffect.ShowToast(com.studybuddy.core.ui.R.string.settings_redeem_points_none)
                },
            )
        }
    }

    private fun dismissGiftPointsDialog() {
        _state.update { it.copy(showGiftPointsDialog = false) }
    }

    private fun observeParentGoals() {
        viewModelScope.launch {
            settingsRepository.getParentGoalsJson().collect { json ->
                _state.update { it.copy(parentGoals = ParentGoalCodec.decode(json)) }
            }
        }
    }

    private fun addParentGoal(
        title: String,
        targetStars: Int,
        emoji: String,
    ) {
        val trimmed = title.trim()
        if (trimmed.isBlank() || targetStars <= 0) return
        val newGoal = ParentGoal(
            id = UUID.randomUUID().toString(),
            title = trimmed,
            targetStars = targetStars.coerceAtMost(MAX_GIFT_POINTS),
            emoji = emoji.ifBlank { "🎁" },
            isRedeemed = false,
        )
        val updated = _state.value.parentGoals + newGoal
        _state.update { it.copy(parentGoals = updated, showAddGoalDialog = false) }
        viewModelScope.launch {
            settingsRepository.setParentGoalsJson(ParentGoalCodec.encode(updated))
        }
    }

    private fun redeemParentGoal(goalId: String) {
        val current = _state.value
        val goal = current.parentGoals.firstOrNull { it.id == goalId } ?: return
        if (!goal.isReachableWith(current.currentPointBalance)) return
        viewModelScope.launch {
            val activeId = activeProfile.currentProfileId()
            val spent = redeemPointsUseCase(
                profileId = activeId,
                amount = goal.targetStars,
                reason = "Redeemed goal: ${goal.title}",
            )
            if (spent > 0) {
                val updated = _state.value.parentGoals.map {
                    if (it.id == goalId) it.copy(isRedeemed = true) else it
                }
                _state.update { it.copy(parentGoals = updated) }
                settingsRepository.setParentGoalsJson(ParentGoalCodec.encode(updated))
                _effects.emit(
                    SettingsEffect.ShowToast(com.studybuddy.core.ui.R.string.parent_goals_redeemed_toast),
                )
            }
        }
    }

    private fun deleteParentGoal(goalId: String) {
        val updated = _state.value.parentGoals.filterNot { it.id == goalId }
        _state.update { it.copy(parentGoals = updated) }
        viewModelScope.launch {
            settingsRepository.setParentGoalsJson(ParentGoalCodec.encode(updated))
        }
    }

    private fun refreshModelState() {
        val downloaded = modelDownloadManager.downloadedModels().toSet()
        val storageMb = modelDownloadManager.totalStorageUsed() / 1_048_576L
        viewModelScope.launch {
            val preferredFileName = settingsRepository.getWhisperModel()
                .first()
            val selected = modelDownloadManager.bestAvailableModel(preferredFileName)
            _state.update {
                it.copy(
                    downloadedModels = downloaded,
                    selectedModel = selected,
                    totalModelStorageMb = storageMb,
                )
            }
        }
    }

    private fun downloadModel(model: WhisperModel) {
        if (_state.value.downloadingModel != null) return
        _state.update { it.copy(downloadingModel = model, modelDownloadProgress = 0f) }
        viewModelScope.launch {
            modelDownloadManager.downloadModel(model) { progress ->
                _state.update { it.copy(modelDownloadProgress = progress) }
            }.onSuccess {
                settingsRepository.setWhisperModel(model.fileName)
                _state.update { it.copy(downloadingModel = null) }
                refreshModelState()
                _effects.emit(
                    SettingsEffect.ShowToast(com.studybuddy.core.ui.R.string.settings_model_downloaded),
                )
            }.onFailure {
                _state.update { it.copy(downloadingModel = null) }
                _effects.emit(
                    SettingsEffect.ShowToast(com.studybuddy.core.ui.R.string.settings_model_download_failed),
                )
            }
        }
    }

    private fun selectModel(model: WhisperModel) {
        viewModelScope.launch {
            settingsRepository.setWhisperModel(model.fileName)
            _state.update { it.copy(selectedModel = model) }
        }
    }

    private fun deleteModel(model: WhisperModel) {
        val downloaded = _state.value.downloadedModels
        if (downloaded.size <= 1 && model in downloaded) {
            viewModelScope.launch {
                _effects.emit(
                    SettingsEffect.ShowToast(com.studybuddy.core.ui.R.string.settings_model_last_cannot_delete),
                )
            }
            return
        }
        modelDownloadManager.deleteModel(model)
        refreshModelState()
    }

    private fun navigateTo(route: String) {
        viewModelScope.launch {
            _effects.emit(SettingsEffect.NavigateTo(route))
        }
    }

    companion object {
        const val PIN_LENGTH = 4
        const val RESET_CONFIRMATION_TEXT = "RESET"
        const val MAX_GIFT_POINTS = 99_999
    }
}

/**
 * Internal data holder used to combine multiple settings flows into
 * a single emission for atomic state updates.
 */
private data class SettingsData(
    val locale: String,
    val isSoundEnabled: Boolean,
    val dailyGoal: Int,
    val isAccentStrict: Boolean,
    val selectedTheme: String,
)

private data class AccessibilitySettingsData(
    val isDyslexiaMode: Boolean,
    val readingOverlayTint: String,
    val isReadingRulerEnabled: Boolean,
    val isSyllableHighlightEnabled: Boolean,
    val isSlowReadAloud: Boolean,
    val isDysgraphiaMode: Boolean,
)
