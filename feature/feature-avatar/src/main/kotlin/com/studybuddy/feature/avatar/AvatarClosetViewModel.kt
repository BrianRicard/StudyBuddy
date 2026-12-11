package com.studybuddy.feature.avatar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studybuddy.core.domain.model.AvatarConfig
import com.studybuddy.core.domain.model.RewardCatalog
import com.studybuddy.core.domain.model.RewardCategory
import com.studybuddy.core.domain.model.RewardItem
import com.studybuddy.core.domain.repository.ActiveProfileProvider
import com.studybuddy.core.domain.repository.RewardsRepository
import com.studybuddy.core.domain.usecase.avatar.GetAvatarConfigUseCase
import com.studybuddy.core.domain.usecase.avatar.PurchaseItemUseCase
import com.studybuddy.core.domain.usecase.avatar.PurchaseResult
import com.studybuddy.core.domain.usecase.avatar.UpdateAvatarUseCase
import com.studybuddy.core.domain.usecase.points.GetTotalPointsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Categories available in the Avatar Closet for dressing up your buddy.
 */
enum class ClosetTab {
    CHARACTERS,
    HATS,
    FACE,
    OUTFITS,
    PETS,
}

/**
 * UI state for the Avatar Closet screen.
 */
data class AvatarClosetState(
    val selectedTab: ClosetTab = ClosetTab.CHARACTERS,
    val avatarConfig: AvatarConfig? = null,
    val ownedItemIds: Set<String> = emptySet(),
    val starBalance: Long = 0L,
    val showPurchaseDialog: RewardItem? = null,
    val purchaseError: String? = null,
    val isLoading: Boolean = true,
)

/**
 * User actions dispatched to the Avatar Closet ViewModel.
 */
sealed interface AvatarClosetIntent {
    data class SelectTab(val tab: ClosetTab) : AvatarClosetIntent
    data class SelectCharacter(val bodyId: String) : AvatarClosetIntent
    data class SelectAccessory(val category: RewardCategory, val itemId: String) : AvatarClosetIntent
    data class RequestPurchase(val item: RewardItem) : AvatarClosetIntent
    data object ConfirmPurchase : AvatarClosetIntent
    data object DismissPurchaseDialog : AvatarClosetIntent
}

/**
 * One-shot side effects emitted by the Avatar Closet ViewModel.
 */
sealed interface AvatarClosetEffect {
    data class PurchaseSuccess(val itemName: String) : AvatarClosetEffect
    data class ShowError(val message: String) : AvatarClosetEffect
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@HiltViewModel
class AvatarClosetViewModel @Inject constructor(
    private val getAvatarConfigUseCase: GetAvatarConfigUseCase,
    private val updateAvatarUseCase: UpdateAvatarUseCase,
    private val purchaseItemUseCase: PurchaseItemUseCase,
    private val getTotalPointsUseCase: GetTotalPointsUseCase,
    private val rewardsRepository: RewardsRepository,
    private val activeProfile: com.studybuddy.core.domain.repository.ActiveProfileProvider =
        com.studybuddy.core.domain.repository.ActiveProfileProvider.Default,
) : ViewModel() {

    private val _state = MutableStateFlow(AvatarClosetState())
    val state: StateFlow<AvatarClosetState> = _state.asStateFlow()

    private val _effects = MutableSharedFlow<AvatarClosetEffect>()
    val effects: SharedFlow<AvatarClosetEffect> = _effects.asSharedFlow()

    init {
        observeData()
    }

    fun onIntent(intent: AvatarClosetIntent) {
        when (intent) {
            is AvatarClosetIntent.SelectTab -> {
                _state.update { it.copy(selectedTab = intent.tab) }
            }
            is AvatarClosetIntent.SelectCharacter -> selectCharacter(intent.bodyId)
            is AvatarClosetIntent.SelectAccessory -> selectAccessory(intent.category, intent.itemId)
            is AvatarClosetIntent.RequestPurchase -> {
                _state.update {
                    it.copy(showPurchaseDialog = intent.item, purchaseError = null)
                }
            }
            is AvatarClosetIntent.ConfirmPurchase -> confirmPurchase()
            is AvatarClosetIntent.DismissPurchaseDialog -> {
                _state.update {
                    it.copy(showPurchaseDialog = null, purchaseError = null)
                }
            }
        }
    }

    /**
     * Combines avatar config, owned rewards, and star balance into a single
     * reactive stream that keeps the UI state in sync.
     */
    private fun observeData() {
        viewModelScope.launch {
            activeProfile.observeActiveProfileId().flatMapLatest { profileId ->
                combine(
                    getAvatarConfigUseCase(profileId),
                    rewardsRepository.getOwnedRewards(profileId),
                    getTotalPointsUseCase(profileId),
                ) { config, ownedRewards, balance ->
                    val normalized = normalizeConfig(config ?: AvatarConfig.default())
                    val ownedIds = ownedRewards.map { it.id }.toSet() +
                        RewardCatalog.starterItemIds
                    Triple(normalized, ownedIds, balance)
                }
            }.collect { (config, ownedIds, balance) ->
                _state.update {
                    it.copy(
                        avatarConfig = config,
                        ownedItemIds = ownedIds,
                        starBalance = balance,
                        isLoading = false,
                    )
                }
            }
        }
    }

    private fun normalizeConfig(config: AvatarConfig): AvatarConfig = config.copy(
        hatId = if (config.hatId == "none" || config.hatId.isBlank()) "hat_none" else config.hatId,
        faceId = if (config.faceId == "none" || config.faceId.isBlank()) "face_none" else config.faceId,
        outfitId = if (config.outfitId == "none" || config.outfitId == "default" || config.outfitId.isBlank()) {
            "outfit_none"
        } else {
            config.outfitId
        },
        petId = if (config.petId == "none" || config.petId.isBlank()) "pet_none" else config.petId,
    )

    private fun selectCharacter(bodyId: String) {
        val currentConfig = _state.value.avatarConfig ?: return
        val ownedIds = _state.value.ownedItemIds

        if (!RewardCatalog.isCharacterOwned(bodyId, ownedIds)) {
            val item = RewardCatalog.getCharacterItem(bodyId) ?: return
            _state.update {
                it.copy(showPurchaseDialog = item, purchaseError = null)
            }
            return
        }

        val updatedConfig = currentConfig.copy(bodyId = bodyId)
        _state.update { it.copy(avatarConfig = updatedConfig) }
        viewModelScope.launch {
            updateAvatarUseCase(profileId = activeProfile.currentProfileId(), config = updatedConfig)
        }
    }

    private fun selectAccessory(
        category: RewardCategory,
        itemId: String,
    ) {
        val currentConfig = _state.value.avatarConfig ?: return
        val ownedIds = _state.value.ownedItemIds

        if (itemId !in ownedIds) {
            val item = RewardCatalog.getItemById(itemId) ?: return
            _state.update {
                it.copy(showPurchaseDialog = item, purchaseError = null)
            }
            return
        }

        val updatedConfig = applyAccessory(currentConfig, category, itemId)
        _state.update { it.copy(avatarConfig = updatedConfig) }
        viewModelScope.launch {
            updateAvatarUseCase(profileId = activeProfile.currentProfileId(), config = updatedConfig)
        }
    }

    private fun applyAccessory(
        config: AvatarConfig,
        category: RewardCategory,
        itemId: String,
    ): AvatarConfig = when (category) {
        RewardCategory.HAT -> config.copy(hatId = itemId)
        RewardCategory.FACE -> config.copy(faceId = itemId)
        RewardCategory.OUTFIT -> config.copy(outfitId = itemId)
        RewardCategory.PET -> config.copy(petId = itemId)
        else -> config
    }

    private fun confirmPurchase() {
        val item = _state.value.showPurchaseDialog ?: return
        viewModelScope.launch {
            val profileId = activeProfile.currentProfileId()
            when (val result = purchaseItemUseCase(profileId = profileId, item = item)) {
                is PurchaseResult.Success -> {
                    _state.update {
                        it.copy(
                            showPurchaseDialog = null,
                            purchaseError = null,
                        )
                    }
                    val currentConfig = _state.value.avatarConfig
                    if (currentConfig != null) {
                        val updatedConfig = when (item.category) {
                            RewardCategory.CHARACTER -> {
                                currentConfig.copy(bodyId = item.id.removePrefix("char_"))
                            }
                            RewardCategory.HAT,
                            RewardCategory.FACE,
                            RewardCategory.OUTFIT,
                            RewardCategory.PET,
                            -> applyAccessory(currentConfig, item.category, item.id)
                            else -> null
                        }
                        if (updatedConfig != null) {
                            _state.update { it.copy(avatarConfig = updatedConfig) }
                            updateAvatarUseCase(
                                profileId = profileId,
                                config = updatedConfig,
                            )
                        }
                    }
                    _effects.emit(AvatarClosetEffect.PurchaseSuccess(item.name))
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
}
