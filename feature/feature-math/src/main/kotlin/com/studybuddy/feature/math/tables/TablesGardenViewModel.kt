package com.studybuddy.feature.math.tables

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studybuddy.core.domain.model.mathfacts.FactDrillStyle
import com.studybuddy.core.domain.model.mathfacts.TableGarden
import com.studybuddy.core.domain.repository.ActiveProfileProvider
import com.studybuddy.core.domain.usecase.mathfacts.GetTablesGardenUseCase
import com.studybuddy.core.domain.usecase.mathfacts.TablesMode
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

data class TablesGardenState(
    val dueCardCount: Int = 0,
    val dueTableCount: Int = 0,
    val newCardCount: Int = 0,
    val tables: List<TableGarden> = emptyList(),
    val selectedStyle: FactDrillStyle = FactDrillStyle.MULTIPLICATION,
    val isLoading: Boolean = true,
)

sealed interface TablesGardenIntent {
    data class SelectStyle(val style: FactDrillStyle) : TablesGardenIntent
    data object StartRevision : TablesGardenIntent
    data object StartSurprise : TablesGardenIntent
    data class OpenTable(val table: Int) : TablesGardenIntent
}

sealed interface TablesGardenEffect {
    data class NavigateToDrill(
        val mode: TablesMode,
        val table: Int? = null,
        val style: FactDrillStyle = FactDrillStyle.MULTIPLICATION,
    ) : TablesGardenEffect
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TablesGardenViewModel @Inject constructor(
    getTablesGarden: GetTablesGardenUseCase,
    activeProfile: ActiveProfileProvider = ActiveProfileProvider.Default,
) : ViewModel() {

    private val _state = MutableStateFlow(TablesGardenState())
    val state: StateFlow<TablesGardenState> = _state.asStateFlow()

    private val _effects = MutableSharedFlow<TablesGardenEffect>()
    val effects: SharedFlow<TablesGardenEffect> = _effects.asSharedFlow()

    init {
        viewModelScope.launch {
            activeProfile.observeActiveProfileId()
                .flatMapLatest { profileId -> getTablesGarden(profileId) }
                .collect { garden ->
                    _state.update {
                        it.copy(
                            dueCardCount = garden.dueCardCount,
                            dueTableCount = garden.dueTableCount,
                            newCardCount = garden.newCardCount,
                            tables = garden.tables,
                            isLoading = false,
                        )
                    }
                }
        }
    }

    fun onIntent(intent: TablesGardenIntent) {
        if (intent is TablesGardenIntent.SelectStyle) {
            _state.update { it.copy(selectedStyle = intent.style) }
            return
        }
        val style = _state.value.selectedStyle
        val effect = when (intent) {
            TablesGardenIntent.StartRevision ->
                TablesGardenEffect.NavigateToDrill(mode = TablesMode.REVISION, style = style)
            TablesGardenIntent.StartSurprise ->
                TablesGardenEffect.NavigateToDrill(mode = TablesMode.SURPRISE, style = style)
            is TablesGardenIntent.OpenTable ->
                TablesGardenEffect.NavigateToDrill(mode = TablesMode.TABLE, table = intent.table, style = style)
            is TablesGardenIntent.SelectStyle -> return
        }
        viewModelScope.launch { _effects.emit(effect) }
    }
}
