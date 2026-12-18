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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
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
    val missingStars: Long? = null,
    val previewItem: RewardItem? = null,
    val busy: Boolean = false,
    val profileId: String? = null,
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
    data object WearPreview : AvatarClosetIntent
    data object CancelPreview : AvatarClosetIntent
    data object BuyOnly : AvatarClosetIntent
    data object ConfirmPurchase : AvatarClosetIntent
    data object DismissPurchaseDialog : AvatarClosetIntent
}

/**
 * One-shot side effects emitted by the Avatar Closet ViewModel.
 */
sealed interface AvatarClosetEffect {
    data class PurchaseSuccess(val item: RewardItem, val equipped: Boolean) : AvatarClosetEffect {
        val itemName: String get() = item.name
    }
    data object Equipped : AvatarClosetEffect
    data object ShowError : AvatarClosetEffect
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@HiltViewModel
class AvatarClosetViewModel @Inject constructor(
    private val getAvatarConfigUseCase: GetAvatarConfigUseCase,
    private val updateAvatarUseCase: UpdateAvatarUseCase,
    private val purchaseItemUseCase: PurchaseItemUseCase,
    private val getTotalPointsUseCase: GetTotalPointsUseCase,
    private val rewardsRepository: RewardsRepository,
    private val activeProfile: ActiveProfileProvider = ActiveProfileProvider.Default,
) : ViewModel() {

    private val _state = MutableStateFlow(AvatarClosetState())
    val state: StateFlow<AvatarClosetState> = _state.asStateFlow()

    private val _effects = MutableSharedFlow<AvatarClosetEffect>()
    val effects: SharedFlow<AvatarClosetEffect> = _effects.asSharedFlow()

    init {
        observeData()
    }

    fun onIntent(intent: AvatarClosetIntent) {
        val current = _state.value
        if (current.busy) return
        when (intent) {
            is AvatarClosetIntent.SelectTab ->
                _state.update { it.copy(selectedTab = intent.tab, previewItem = null) }
            is AvatarClosetIntent.SelectCharacter ->
                _state.update { it.copy(previewItem = RewardCatalog.getCharacterItem(intent.bodyId)) }
            is AvatarClosetIntent.SelectAccessory -> {
                val item = RewardCatalog.getItemById(intent.itemId)?.takeIf { it.category == intent.category }
                _state.update { it.copy(previewItem = item) }
            }
            is AvatarClosetIntent.RequestPurchase -> {
                if (intent.item.id !in current.ownedItemIds && current.avatarConfig?.tryOn(intent.item) != null) {
                    _state.update { it.copy(showPurchaseDialog = intent.item, missingStars = null) }
                }
            }
            AvatarClosetIntent.WearPreview -> applySelection(buy = false, wear = true)
            AvatarClosetIntent.CancelPreview -> _state.update { it.copy(previewItem = null) }
            AvatarClosetIntent.ConfirmPurchase -> applySelection(buy = true, wear = true)
            AvatarClosetIntent.BuyOnly -> applySelection(buy = true, wear = false)
            AvatarClosetIntent.DismissPurchaseDialog ->
                _state.update { it.copy(showPurchaseDialog = null, missingStars = null) }
        }
    }

    /**
     * Combines avatar config, owned rewards, and star balance into a single
     * reactive stream that keeps the UI state in sync.
     */
    private fun observeData() {
        viewModelScope.launch {
            activeProfile.observeActiveProfileId().distinctUntilChanged().flatMapLatest { profileId ->
                _state.update { AvatarClosetState(profileId = profileId, selectedTab = it.selectedTab) }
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

    private fun applySelection(
        buy: Boolean,
        wear: Boolean,
    ) {
        val current = _state.value
        val profileId = current.profileId ?: return
        val config = current.avatarConfig ?: return
        val item = (if (buy) current.showPurchaseDialog else current.previewItem) ?: return
        if (!buy && item.id !in current.ownedItemIds) return
        val fitted = config.tryOn(item) ?: return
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
                if (wear) updateAvatarUseCase(profileId, next)
                if (_state.value.profileId != profileId) return@launch
                _state.update {
                    it.copy(
                        avatarConfig = if (wear) next else it.avatarConfig,
                        ownedItemIds = it.ownedItemIds + item.id,
                        showPurchaseDialog = null,
                        previewItem = null,
                        missingStars = null,
                    )
                }
                if (result == PurchaseResult.Success) {
                    _effects.emit(AvatarClosetEffect.PurchaseSuccess(item, wear))
                } else if (wear) {
                    _effects.emit(AvatarClosetEffect.Equipped)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (_state.value.profileId == profileId) {
                    _state.update { it.copy(showPurchaseDialog = null) }
                    _effects.emit(AvatarClosetEffect.ShowError)
                }
            } finally {
                _state.update { if (it.profileId == profileId) it.copy(busy = false) else it }
            }
        }
    }
}
