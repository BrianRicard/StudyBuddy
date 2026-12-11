package com.studybuddy.feature.rewards

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studybuddy.core.domain.model.AvatarConfig
import com.studybuddy.core.domain.model.AvatarTier
import com.studybuddy.core.domain.model.ParentGoal
import com.studybuddy.core.domain.model.ParentGoalCodec
import com.studybuddy.core.domain.model.RewardCatalog
import com.studybuddy.core.domain.model.RewardItem
import com.studybuddy.core.domain.model.StreakAndChestEngine
import com.studybuddy.core.domain.repository.ActiveProfileProvider
import com.studybuddy.core.domain.repository.AvatarRepository
import com.studybuddy.core.domain.repository.PointsRepository
import com.studybuddy.core.domain.repository.RewardsRepository
import com.studybuddy.core.domain.repository.SettingsRepository
import com.studybuddy.core.domain.usecase.avatar.EvaluateTitleUnlocksUseCase
import com.studybuddy.core.domain.usecase.avatar.PurchaseItemUseCase
import com.studybuddy.core.domain.usecase.avatar.PurchaseResult
import com.studybuddy.core.domain.usecase.avatar.TitleProgress
import com.studybuddy.core.domain.usecase.points.GetTotalPointsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Represents the currently selected tab in the Rewards Shop.
 */
enum class RewardsTab {
    AVATAR,
    THEMES,
    EFFECTS,
    TITLES,
}

/**
 * UI state for the Rewards Shop screen.
 */
data class RewardsShopState(
    val selectedTab: RewardsTab = RewardsTab.AVATAR,
    val selectedTier: AvatarTier? = null,
    val avatarConfig: AvatarConfig = AvatarConfig.default(),
    val ownedItemIds: Set<String> = emptySet(),
    val starBalance: Long = 0L,
    val streakFreezeCount: Int = StreakAndChestEngine.STARTER_STREAK_FREEZES,
    val activeParentGoal: ParentGoal? = null,
    val activeTheme: String = "sunset",
    val activeEffect: String = "effect_confetti",
    val activeSound: String = "sound_chime",
    val equippedTitle: String? = null,
    val titleProgress: Map<String, TitleProgress> = emptyMap(),
    val previewEffectId: String? = null,
    val showPurchaseDialog: RewardItem? = null,
    val purchaseError: String? = null,
    val isLoading: Boolean = true,
)

/**
 * User actions dispatched to the Rewards Shop ViewModel.
 */
sealed interface RewardsShopIntent {
    data class SelectTab(val tab: RewardsTab) : RewardsShopIntent
    data class SelectTier(val tier: AvatarTier?) : RewardsShopIntent
    data class RequestPurchase(val item: RewardItem) : RewardsShopIntent
    data object ConfirmPurchase : RewardsShopIntent
    data object DismissDialog : RewardsShopIntent
    data class ActivateTheme(val themeId: String) : RewardsShopIntent
    data class ActivateEffect(val effectId: String) : RewardsShopIntent
    data class PreviewEffect(val effectId: String) : RewardsShopIntent
    data object DismissEffectPreview : RewardsShopIntent
    data class ActivateSound(val soundId: String) : RewardsShopIntent
    data class PreviewSound(val soundId: String) : RewardsShopIntent
    data class EquipTitle(val titleId: String) : RewardsShopIntent
    data object BuyStreakFreeze : RewardsShopIntent
}

/**
 * One-shot side effects emitted by the Rewards Shop ViewModel.
 */
sealed interface RewardsShopEffect {
    data class PurchaseSuccess(val itemName: String) : RewardsShopEffect
    data class ThemeChanged(val themeId: String) : RewardsShopEffect
    data class PlaySound(val soundId: String) : RewardsShopEffect
    data object FreezePurchased : RewardsShopEffect
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@HiltViewModel
class RewardsShopViewModel @Inject constructor(
    private val rewardsRepository: RewardsRepository,
    private val settingsRepository: SettingsRepository,
    private val avatarRepository: AvatarRepository,
    private val pointsRepository: PointsRepository,
    private val purchaseItemUseCase: PurchaseItemUseCase,
    private val getTotalPointsUseCase: GetTotalPointsUseCase,
    private val evaluateTitleUnlocksUseCase: EvaluateTitleUnlocksUseCase,
    private val activeProfile: com.studybuddy.core.domain.repository.ActiveProfileProvider =
        com.studybuddy.core.domain.repository.ActiveProfileProvider.Default,
) : ViewModel() {

    private val _state = MutableStateFlow(RewardsShopState())
    val state: StateFlow<RewardsShopState> = _state.asStateFlow()

    private val _effects = MutableSharedFlow<RewardsShopEffect>()
    val effects: SharedFlow<RewardsShopEffect> = _effects.asSharedFlow()

    init {
        observeOwnedRewards()
        observeStarBalance()
        observeSelectedTheme()
        observeSelectedEffect()
        observeSelectedSound()
        observeAvatarConfig()
        observeStreakFreezes()
        observeParentGoals()
        evaluateTitles()
    }

    fun onIntent(intent: RewardsShopIntent) {
        when (intent) {
            is RewardsShopIntent.SelectTab -> handleSelectTab(intent.tab)
            is RewardsShopIntent.SelectTier -> handleSelectTier(intent.tier)
            is RewardsShopIntent.RequestPurchase -> handleRequestPurchase(intent.item)
            is RewardsShopIntent.ConfirmPurchase -> handleConfirmPurchase()
            is RewardsShopIntent.DismissDialog -> handleDismissDialog()
            is RewardsShopIntent.ActivateTheme -> handleActivateTheme(intent.themeId)
            is RewardsShopIntent.ActivateEffect -> handleActivateEffect(intent.effectId)
            is RewardsShopIntent.PreviewEffect -> handlePreviewEffect(intent.effectId)
            is RewardsShopIntent.DismissEffectPreview -> _state.update { it.copy(previewEffectId = null) }
            is RewardsShopIntent.ActivateSound -> handleActivateSound(intent.soundId)
            is RewardsShopIntent.PreviewSound -> handlePreviewSound(intent.soundId)
            is RewardsShopIntent.EquipTitle -> handleEquipTitle(intent.titleId)
            is RewardsShopIntent.BuyStreakFreeze -> handleBuyStreakFreeze()
        }
    }

    private fun observeOwnedRewards() {
        viewModelScope.launch {
            activeProfile.observeActiveProfileId()
                .flatMapLatest { id -> rewardsRepository.getOwnedRewards(id) }
                .collect { ownedItems ->
                    val ownedIds = ownedItems.map { it.id }.toSet() + RewardCatalog.starterItemIds
                    _state.update { current ->
                        val unlockedTitleIds = current.titleProgress.values
                            .filter { it.isUnlocked }
                            .map { it.titleId }
                            .toSet()
                        current.copy(ownedItemIds = ownedIds + unlockedTitleIds, isLoading = false)
                    }
                }
        }
    }

    private fun observeStarBalance() {
        viewModelScope.launch {
            activeProfile.observeActiveProfileId()
                .flatMapLatest { id -> getTotalPointsUseCase(id) }
                .collect { balance ->
                    _state.update { it.copy(starBalance = balance) }
                }
        }
    }

    private fun observeSelectedTheme() {
        viewModelScope.launch {
            settingsRepository.getSelectedTheme().collect { themeId ->
                _state.update { it.copy(activeTheme = themeId) }
            }
        }
    }

    private fun observeSelectedEffect() {
        viewModelScope.launch {
            settingsRepository.getSelectedEffect().collect { effectId ->
                _state.update { it.copy(activeEffect = effectId) }
            }
        }
    }

    private fun observeSelectedSound() {
        viewModelScope.launch {
            settingsRepository.getSelectedSound().collect { soundId ->
                _state.update { it.copy(activeSound = soundId) }
            }
        }
    }

    private fun observeAvatarConfig() {
        viewModelScope.launch {
            activeProfile.observeActiveProfileId()
                .flatMapLatest { id -> avatarRepository.getAvatarConfig(id) }
                .collect { config ->
                    val resolved = config ?: AvatarConfig.default()
                    _state.update {
                        it.copy(
                            avatarConfig = resolved,
                            equippedTitle = resolved.equippedTitle,
                        )
                    }
                }
        }
    }

    private fun observeStreakFreezes() {
        viewModelScope.launch {
            settingsRepository.getStreakFreezeCount().collect { count ->
                _state.update { it.copy(streakFreezeCount = count) }
            }
        }
    }

    private fun observeParentGoals() {
        viewModelScope.launch {
            settingsRepository.getParentGoalsJson().collect { json ->
                val activeGoal = ParentGoalCodec.decode(json).firstOrNull { !it.isRedeemed }
                _state.update { it.copy(activeParentGoal = activeGoal) }
            }
        }
    }

    private fun evaluateTitles() {
        viewModelScope.launch {
            activeProfile.observeActiveProfileId().collect { id ->
                val progress = evaluateTitleUnlocksUseCase(id)
                val unlockedTitleIds = progress.values
                    .filter { it.isUnlocked }
                    .map { it.titleId }
                    .toSet()
                _state.update { current ->
                    current.copy(
                        titleProgress = progress,
                        ownedItemIds = current.ownedItemIds + unlockedTitleIds,
                    )
                }
            }
        }
    }

    private fun handleSelectTab(tab: RewardsTab) {
        _state.update { it.copy(selectedTab = tab, selectedTier = null) }
    }

    private fun handleSelectTier(tier: AvatarTier?) {
        _state.update { it.copy(selectedTier = tier) }
    }

    private fun handleRequestPurchase(item: RewardItem) {
        _state.update { it.copy(showPurchaseDialog = item, purchaseError = null) }
    }

    private fun handleConfirmPurchase() {
        val item = _state.value.showPurchaseDialog ?: return

        viewModelScope.launch {
            val result = purchaseItemUseCase(profileId = activeProfile.currentProfileId(), item = item)
            when (result) {
                is PurchaseResult.Success -> {
                    _state.update { it.copy(showPurchaseDialog = null, purchaseError = null) }
                    _effects.emit(RewardsShopEffect.PurchaseSuccess(item.name))
                }
                is PurchaseResult.InsufficientPoints -> {
                    _state.update {
                        it.copy(
                            purchaseError = "You need ${result.needed} more stars!",
                        )
                    }
                }
            }
        }
    }

    private fun handleDismissDialog() {
        _state.update { it.copy(showPurchaseDialog = null, purchaseError = null) }
    }

    private fun handleActivateTheme(themeId: String) {
        viewModelScope.launch {
            settingsRepository.setSelectedTheme(themeId)
            _effects.emit(RewardsShopEffect.ThemeChanged(themeId))
        }
    }

    private fun handleActivateEffect(effectId: String) {
        viewModelScope.launch {
            settingsRepository.setSelectedEffect(effectId)
            _state.update { it.copy(activeEffect = effectId, previewEffectId = effectId) }
        }
    }

    private fun handlePreviewEffect(effectId: String) {
        _state.update { it.copy(previewEffectId = effectId) }
    }

    private fun handleActivateSound(soundId: String) {
        viewModelScope.launch {
            settingsRepository.setSelectedSound(soundId)
            _state.update { it.copy(activeSound = soundId) }
            _effects.emit(RewardsShopEffect.PlaySound(soundId))
        }
    }

    private fun handlePreviewSound(soundId: String) {
        viewModelScope.launch {
            _effects.emit(RewardsShopEffect.PlaySound(soundId))
        }
    }

    private fun handleEquipTitle(titleId: String) {
        val currentConfig = _state.value.avatarConfig
        val nextTitle = if (_state.value.equippedTitle == titleId) null else titleId
        val updatedConfig = currentConfig.copy(equippedTitle = nextTitle)
        _state.update { it.copy(avatarConfig = updatedConfig, equippedTitle = nextTitle) }
        viewModelScope.launch {
            avatarRepository.saveAvatarConfig(profileId = activeProfile.currentProfileId(), config = updatedConfig)
        }
    }

    private fun handleBuyStreakFreeze() {
        val current = _state.value
        if (current.streakFreezeCount >= StreakAndChestEngine.MAX_STREAK_FREEZES) return
        if (current.starBalance < StreakAndChestEngine.STREAK_FREEZE_COST) return
        viewModelScope.launch {
            pointsRepository.deductPoints(
                profileId = activeProfile.currentProfileId(),
                amount = StreakAndChestEngine.STREAK_FREEZE_COST,
                reason = "Purchased Streak Freeze",
            )
            settingsRepository.setStreakFreezeCount(current.streakFreezeCount + 1)
            _effects.emit(RewardsShopEffect.FreezePurchased)
        }
    }
}
