package com.studybuddy.feature.dictee.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studybuddy.core.domain.model.DicteeList
import com.studybuddy.core.domain.model.isHomeworkLanguage
import com.studybuddy.core.domain.model.isHomeworkList
import com.studybuddy.core.domain.repository.ActiveProfileProvider
import com.studybuddy.core.domain.repository.DicteeRepository
import com.studybuddy.core.domain.repository.SettingsRepository
import com.studybuddy.core.domain.usecase.dictee.GetDicteeListsUseCase
import com.studybuddy.core.domain.usecase.dictee.GetDicteeWordGardenUseCase
import com.studybuddy.core.domain.usecase.plan.RecordSessionUseCase
import com.studybuddy.core.ui.R as CoreUiR
import com.studybuddy.core.ui.navigation.StudyBuddyRoutes
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class DicteeListViewModel @Inject constructor(
    private val getDicteeListsUseCase: GetDicteeListsUseCase,
    private val getDicteeWordGardenUseCase: GetDicteeWordGardenUseCase,
    private val dicteeRepository: DicteeRepository,
    private val settingsRepository: SettingsRepository,
    private val sessions: RecordSessionUseCase,
    private val activeProfile: ActiveProfileProvider = ActiveProfileProvider.Default,
) : ViewModel() {

    private val _state = MutableStateFlow(DicteeListState())
    val state: StateFlow<DicteeListState> = _state.asStateFlow()

    private val _effects = MutableSharedFlow<DicteeListEffect>()
    val effects: SharedFlow<DicteeListEffect> = _effects.asSharedFlow()

    init {
        onIntent(DicteeListIntent.LoadLists)
        observeWordGarden()
    }

    fun onIntent(intent: DicteeListIntent) {
        when (intent) {
            is DicteeListIntent.LoadLists -> loadLists()
            is DicteeListIntent.OpenList -> {
                if (_state.value.isSelectMode) {
                    onIntent(DicteeListIntent.ToggleListSelection(intent.listId))
                } else {
                    openList(intent.listId)
                }
            }
            is DicteeListIntent.OpenWordGarden -> openWordGarden()
            is DicteeListIntent.EditList -> {
                viewModelScope.launch {
                    if (canChange(intent.listId)) _effects.emit(DicteeListEffect.NavigateToEdit(intent.listId))
                }
            }
            is DicteeListIntent.DeleteList -> deleteList(intent.listId)
            is DicteeListIntent.UndoDelete -> undoDelete(intent.list)
            is DicteeListIntent.UpdateSearch -> {
                _state.update { it.copy(searchQuery = intent.query) }
            }
            is DicteeListIntent.ToggleSelectMode -> {
                _state.update {
                    it.copy(
                        isSelectMode = !it.isSelectMode,
                        selectedListIds = emptySet(),
                    )
                }
            }
            is DicteeListIntent.ToggleListSelection -> {
                _state.update { current ->
                    val updated = if (intent.listId in current.selectedListIds) {
                        current.selectedListIds - intent.listId
                    } else {
                        current.selectedListIds + intent.listId
                    }
                    current.copy(selectedListIds = updated)
                }
            }
            is DicteeListIntent.StartChallenge -> startChallenge()
        }
    }

    private fun observeWordGarden() {
        viewModelScope.launch {
            activeProfile.observeActiveProfileId()
                .flatMapLatest { id -> getDicteeWordGardenUseCase(id) }
                .collect { summary ->
                    _state.update {
                        it.copy(
                            wordGardenDueCount = summary.dueCount,
                            wordGardenTrackedCount = summary.trackedCount,
                            wordGardenBloomingCount = summary.bloomingCount,
                        )
                    }
                }
        }
    }

    private fun openWordGarden() {
        viewModelScope.launch {
            if (_state.value.wordGardenTrackedCount == 0) {
                _effects.emit(DicteeListEffect.ShowToast(CoreUiR.string.word_garden_empty_hint))
            } else {
                _effects.emit(
                    DicteeListEffect.NavigateToPractice(StudyBuddyRoutes.DICTEE_WORD_GARDEN_ID),
                )
            }
        }
    }

    private fun openList(listId: String) {
        val item = _state.value.items.find { it.list.id == listId }
        if (item != null && item.list.wordCount == 0) {
            viewModelScope.launch {
                _effects.emit(
                    DicteeListEffect.ShowToast(CoreUiR.string.dictee_add_words_first),
                )
            }
            return
        }
        viewModelScope.launch {
            _effects.emit(DicteeListEffect.NavigateToPractice(listId))
        }
    }

    private fun loadLists() {
        viewModelScope.launch {
            activeProfile.observeActiveProfileId()
                .flatMapLatest { id ->
                    seedDefaultListsIfNeeded(id)
                    combine(getDicteeListsUseCase(id), sessions.assignedLists(id)) { lists, assigned ->
                        lists to assigned
                    }
                }
                .collect { (lists, assigned) ->
                    val items = lists.map { list ->
                        val words = dicteeRepository.getWordsForList(list.id).first()
                        DicteeListItem(
                            list = list,
                            assigned = list.id in assigned,
                            practiceOnly = !isHomeworkLanguage(list.language) || !isHomeworkList(words),
                            wordPreview = words.take(WORD_PREVIEW_COUNT).map { it.word },
                        )
                    }
                    _state.update { it.copy(items = items, isLoading = false) }
                }
        }
    }

    private suspend fun seedDefaultListsIfNeeded(profileId: String) {
        val seeded = settingsRepository.isDicteeSeeded(profileId).first()
        if (!seeded) {
            dicteeRepository.seedDefaultLists(profileId)
            settingsRepository.setDicteeSeeded(profileId, true)
        }
    }

    private suspend fun canChange(listId: String): Boolean {
        val profileId = activeProfile.currentProfileId()
        if (state.value.items.none { it.list.id == listId && it.list.profileId == profileId }) return false
        if (listId !in sessions.assignedLists(profileId).first()) return true
        _effects.emit(DicteeListEffect.ShowToast(CoreUiR.string.practice_protected))
        return false
    }

    private fun deleteList(listId: String) {
        val item = _state.value.items.find { it.list.id == listId } ?: return
        viewModelScope.launch {
            if (!canChange(listId)) return@launch
            dicteeRepository.deleteList(listId)
            _effects.emit(DicteeListEffect.ShowUndoSnackbar(item.list))
        }
    }

    private fun undoDelete(list: DicteeList) {
        viewModelScope.launch {
            dicteeRepository.createList(list)
        }
    }

    private fun startChallenge() {
        val ids = _state.value.selectedListIds.toList()
        if (ids.size < 2) return
        viewModelScope.launch {
            _state.update { it.copy(isSelectMode = false, selectedListIds = emptySet()) }
            _effects.emit(DicteeListEffect.NavigateToChallenge(ids))
        }
    }

    companion object {
        private const val WORD_PREVIEW_COUNT = 4
    }
}
