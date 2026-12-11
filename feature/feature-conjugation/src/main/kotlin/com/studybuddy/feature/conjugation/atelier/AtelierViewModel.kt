package com.studybuddy.feature.conjugation.atelier

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studybuddy.core.domain.model.conjugation.AtelierVerbGarden
import com.studybuddy.core.domain.model.conjugation.ConjugationTense
import com.studybuddy.core.domain.repository.ActiveProfileProvider
import com.studybuddy.core.domain.usecase.conjugation.DrillMode
import com.studybuddy.core.domain.usecase.conjugation.GetAtelierGardenUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AtelierState(
    val dueCardCount: Int = 0,
    val dueVerbCount: Int = 0,
    val verbs: List<AtelierVerbGarden> = emptyList(),
    val isLoading: Boolean = true,
)

sealed interface AtelierIntent {
    data object StartRevision : AtelierIntent
    data object StartSurprise : AtelierIntent
    data class OpenCell(val verbId: String, val tense: ConjugationTense) : AtelierIntent
}

sealed interface AtelierEffect {
    data class NavigateToDrill(
        val mode: DrillMode,
        val verbId: String? = null,
        val tense: ConjugationTense? = null,
    ) : AtelierEffect
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AtelierViewModel @Inject constructor(
    getAtelierGarden: GetAtelierGardenUseCase,
    activeProfile: ActiveProfileProvider = ActiveProfileProvider.Default,
) : ViewModel() {

    private val _state = MutableStateFlow(AtelierState())
    val state: StateFlow<AtelierState> = _state.asStateFlow()

    private val _effects = MutableSharedFlow<AtelierEffect>()
    val effects: SharedFlow<AtelierEffect> = _effects.asSharedFlow()

    init {
        viewModelScope.launch {
            activeProfile.observeActiveProfileId()
                .flatMapLatest { profileId -> getAtelierGarden(profileId) }
                .collect { garden ->
                    _state.update {
                        it.copy(
                            dueCardCount = garden.dueCardCount,
                            dueVerbCount = garden.dueVerbCount,
                            verbs = garden.verbs,
                            isLoading = false,
                        )
                    }
                }
        }
    }

    fun onIntent(intent: AtelierIntent) {
        val effect = when (intent) {
            AtelierIntent.StartRevision -> AtelierEffect.NavigateToDrill(DrillMode.REVISION)
            AtelierIntent.StartSurprise -> AtelierEffect.NavigateToDrill(DrillMode.SURPRISE)
            is AtelierIntent.OpenCell -> AtelierEffect.NavigateToDrill(
                mode = DrillMode.CELL,
                verbId = intent.verbId,
                tense = intent.tense,
            )
        }
        viewModelScope.launch { _effects.emit(effect) }
    }
}
