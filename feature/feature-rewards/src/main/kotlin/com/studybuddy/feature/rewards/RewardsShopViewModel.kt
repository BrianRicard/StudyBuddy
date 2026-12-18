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
import com.studybuddy.core.ui.components.tryOn
import com.studybuddy.core.ui.components.withoutAccessory
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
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
    val missingStars: Long? = null,
    val previewItem: RewardItem? = null,
    val busy: Boolean = false,
    val profileId: String? = null,
    val affordableOnly: Boolean = false,
    val compatibleOnly: Boolean = false,
    val isLoading: Boolean = true,
)

/**
 * User actions dispatched to the Rewards Shop ViewModel.
 */
sealed interface RewardsShopIntent {
    data class SelectTab(val tab: RewardsTab) : RewardsShopIntent
    data class SelectTier(val tier: AvatarTier?) : RewardsShopIntent
    data class RequestPurchase(val item: RewardItem) : RewardsShopIntent
    data class TryOn(val item: RewardItem) : RewardsShopIntent
    data object WearPreview : RewardsShopIntent
    data object CancelPreview : RewardsShopIntent
    data object ToggleAffordable : RewardsShopIntent
    data object ToggleCompatible : RewardsShopIntent
    data object BuyAndWear : RewardsShopIntent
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
    data class PurchaseSuccess(val item: RewardItem, val equipped: Boolean) : RewardsShopEffect {
        val itemName: String get() = item.name
    }
    data class ThemeChanged(val themeId: String) : RewardsShopEffect
    data class PlaySound(val soundId: String) : RewardsShopEffect
    data object Equipped : RewardsShopEffect
    data object SaveError : RewardsShopEffect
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
    private val activeProfile: ActiveProfileProvider = ActiveProfileProvider.Default,
) : ViewModel() {

    private val _state = MutableStateFlow(RewardsShopState())
    val state: StateFlow<RewardsShopState> = _state.asStateFlow()

    private val _effects = MutableSharedFlow<RewardsShopEffect>()
    val effects: SharedFlow<RewardsShopEffect> = _effects.asSharedFlow()

    init {
        observeProfile()
        observeSelectedTheme()
        observeSelectedEffect()
        observeSelectedSound()
        observeStreakFreezes()
        observeParentGoals()
    }

    fun onIntent(intent: RewardsShopIntent) {
        if (_state.value.busy) return
        when (intent) {
            is RewardsShopIntent.TryOn -> _state.update { it.copy(previewItem = intent.item) }
            RewardsShopIntent.CancelPreview -> _state.update { it.copy(previewItem = null) }
            RewardsShopIntent.ToggleAffordable -> _state.update { it.copy(affordableOnly = !it.affordableOnly) }
            RewardsShopIntent.ToggleCompatible -> _state.update { it.copy(compatibleOnly = !it.compatibleOnly) }
            RewardsShopIntent.WearPreview -> applySelection(buy = false, wear = true)
            RewardsShopIntent.BuyAndWear -> applySelection(buy = true, wear = true)
            is RewardsShopIntent.SelectTab -> handleSelectTab(intent.tab)
            is RewardsShopIntent.SelectTier -> handleSelectTier(intent.tier)
            is RewardsShopIntent.RequestPurchase -> handleRequestPurchase(intent.item)
            is RewardsShopIntent.ConfirmPurchase -> applySelection(buy = true, wear = false)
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

    private fun observeProfile() {
        viewModelScope.launch {
            activeProfile.observeActiveProfileId().distinctUntilChanged().collectLatest { id ->
                _state.update {
                    it.copy(
                        profileId = id,
                        previewItem = null,
                        showPurchaseDialog = null,
                        previewEffectId = null,
                        missingStars = null,
                        isLoading = true,
                        busy = false,
                    )
                }
                val progress = evaluateTitleUnlocksUseCase(id)
                val unlocked = progress.values.filter { it.isUnlocked }.map { it.titleId }
                combine(
                    rewardsRepository.getOwnedRewards(id),
                    avatarRepository.getAvatarConfig(id),
                    getTotalPointsUseCase(id),
                ) { rewards, config, balance ->
                    Triple(rewards, config, balance)
                }.collect { (rewards, config, balance) ->
                    val avatar = config ?: AvatarConfig.default()
                    val owned = rewards.map { it.id }.toSet() + RewardCatalog.starterItemIds + unlocked
                    _state.update {
                        it.copy(
                            avatarConfig = avatar,
                            equippedTitle = avatar.equippedTitle,
                            starBalance = balance,
                            ownedItemIds = owned,
                            titleProgress = progress,
                            isLoading = false,
                        )
                    }
                }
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

    private fun handleSelectTab(tab: RewardsTab) {
        _state.update { it.copy(selectedTab = tab, selectedTier = null, previewItem = null) }
    }

    private fun handleSelectTier(tier: AvatarTier?) {
        _state.update { it.copy(selectedTier = tier) }
    }

    private fun handleRequestPurchase(item: RewardItem) {
        val current = _state.value
        if (item.id in current.ownedItemIds) return
        if (item in RewardCatalog.avatarItems && current.avatarConfig.tryOn(item) == null) return
        _state.update { it.copy(showPurchaseDialog = item, missingStars = null) }
    }

    private fun applySelection(
        buy: Boolean,
        wear: Boolean,
    ) {
        val current = _state.value
        val profileId = current.profileId ?: return
        val item = (if (buy) current.showPurchaseDialog else current.previewItem) ?: return
        if (!buy && item.id !in current.ownedItemIds) return
        val config = current.avatarConfig
        val fitted = config.tryOn(item)
        if (wear && fitted == null) return
        val next = if (fitted == config && !buy) config.withoutAccessory(item.category) else fitted
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            try {
                if (profileId != activeProfile.currentProfileId()) return@launch
                val result = if (buy) purchaseItemUseCase(profileId, item) else null
                if (_state.value.profileId != profileId) return@launch
                if (result is PurchaseResult.InsufficientPoints) {
                    _state.update { it.copy(missingStars = result.needed) }
                    return@launch
                }
                if (wear && next != null) avatarRepository.saveAvatarConfig(profileId, next)
                if (_state.value.profileId != profileId) return@launch
                _state.update {
                    it.copy(
                        avatarConfig = if (wear && next != null) next else it.avatarConfig,
                        ownedItemIds = it.ownedItemIds + item.id,
                        showPurchaseDialog = null,
                        previewItem = null,
                        missingStars = null,
                    )
                }
                if (result == PurchaseResult.Success) {
                    _effects.emit(RewardsShopEffect.PurchaseSuccess(item, wear))
                } else if (wear) {
                    _effects.emit(RewardsShopEffect.Equipped)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (_state.value.profileId == profileId) {
                    _state.update { it.copy(showPurchaseDialog = null) }
                    _effects.emit(RewardsShopEffect.SaveError)
                }
            } finally {
                _state.update { if (it.profileId == profileId) it.copy(busy = false) else it }
            }
        }
    }

    private fun handleDismissDialog() {
        _state.update { it.copy(showPurchaseDialog = null, missingStars = null) }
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
        val current = _state.value
        val profileId = current.profileId ?: return
        if (current.isLoading || titleId !in current.ownedItemIds) return
        val nextTitle = titleId.takeUnless { it == current.equippedTitle }
        val updatedConfig = current.avatarConfig.copy(equippedTitle = nextTitle)
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            try {
                if (profileId != activeProfile.currentProfileId()) return@launch
                avatarRepository.saveAvatarConfig(profileId, updatedConfig)
                _state.update {
                    if (it.profileId == profileId) {
                        it.copy(avatarConfig = updatedConfig, equippedTitle = nextTitle)
                    } else {
                        it
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (_state.value.profileId == profileId) _effects.emit(RewardsShopEffect.SaveError)
            } finally {
                _state.update { if (it.profileId == profileId) it.copy(busy = false) else it }
            }
        }
    }

    private fun handleBuyStreakFreeze() {
        val current = _state.value
        if (current.streakFreezeCount >= StreakAndChestEngine.MAX_STREAK_FREEZES) return
        if (current.starBalance < StreakAndChestEngine.STREAK_FREEZE_COST) return
        val profile = current.profileId ?: return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            try {
                if (profile != activeProfile.currentProfileId()) return@launch
                pointsRepository.deductPoints(
                    profileId = profile,
                    amount = StreakAndChestEngine.STREAK_FREEZE_COST,
                    reason = "Purchased Streak Freeze",
                )
                settingsRepository.setStreakFreezeCount(current.streakFreezeCount + 1)
                _effects.emit(RewardsShopEffect.FreezePurchased)
            } finally {
                _state.update { if (it.profileId == profile) it.copy(busy = false) else it }
            }
        }
    }
}
