package com.studybuddy.feature.poems

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studybuddy.core.common.locale.SupportedLocale
import com.studybuddy.core.domain.model.Poem
import com.studybuddy.core.domain.repository.SettingsRepository
import com.studybuddy.core.domain.repository.StudyActivity
import com.studybuddy.core.domain.usecase.poem.DeleteUserPoemUseCase
import com.studybuddy.core.domain.usecase.poem.GetFavouritePoemsUseCase
import com.studybuddy.core.domain.usecase.poem.GetPoemsUseCase
import com.studybuddy.core.domain.usecase.poem.GetUserPoemsUseCase
import com.studybuddy.core.domain.usecase.poem.RefreshPoemsUseCase
import com.studybuddy.core.domain.usecase.poem.ToggleFavouriteUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PoemsState(
    val poems: List<Poem> = emptyList(),
    val favourites: List<Poem> = emptyList(),
    val userPoems: List<Poem> = emptyList(),
    val isLoading: Boolean = true,
    val selectedLanguage: String = "en",
    val selectedTab: PoemsTab = PoemsTab.BROWSE,
    val searchQuery: String = "",
) {
    val displayPoems: List<Poem>
        get() {
            val base = when (selectedTab) {
                PoemsTab.BROWSE -> poems
                PoemsTab.FAVOURITES -> favourites
                PoemsTab.MY_POEMS -> userPoems
            }
            return if (searchQuery.isBlank()) {
                base
            } else {
                base.filter {
                    it.title.contains(searchQuery, ignoreCase = true) ||
                        it.author.contains(searchQuery, ignoreCase = true)
                }
            }
        }
}

enum class PoemsTab {
    BROWSE,
    FAVOURITES,
    MY_POEMS,
}

sealed interface PoemsIntent {
    data object LoadPoems : PoemsIntent
    data class SelectLanguage(val language: String) : PoemsIntent
    data class SelectTab(val tab: PoemsTab) : PoemsIntent
    data class OpenPoem(val poemId: String) : PoemsIntent
    data class ToggleFavourite(val poem: Poem) : PoemsIntent
    data class DeletePoem(val poem: Poem) : PoemsIntent
    data class UpdateSearch(val query: String) : PoemsIntent
}

sealed interface PoemsEffect {
    data class NavigateToDetail(val poemId: String) : PoemsEffect
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@HiltViewModel
class PoemsViewModel @Inject constructor(
    private val getPoemsUseCase: GetPoemsUseCase,
    private val getFavouritePoemsUseCase: GetFavouritePoemsUseCase,
    private val getUserPoemsUseCase: GetUserPoemsUseCase,
    private val refreshPoemsUseCase: RefreshPoemsUseCase,
    private val toggleFavouriteUseCase: ToggleFavouriteUseCase,
    private val deleteUserPoemUseCase: DeleteUserPoemUseCase,
    private val settingsRepository: SettingsRepository,
    private val activeProfile: com.studybuddy.core.domain.repository.ActiveProfileProvider =
        com.studybuddy.core.domain.repository.ActiveProfileProvider.Default,
) : ViewModel() {

    private val _state = MutableStateFlow(PoemsState())
    val state: StateFlow<PoemsState> = _state.asStateFlow()

    private val _effects = MutableSharedFlow<PoemsEffect>()
    val effects: SharedFlow<PoemsEffect> = _effects.asSharedFlow()

    private var browseJob: Job? = null

    init {
        viewModelScope.launch {
            settingsRepository.getStudyLanguage(StudyActivity.POEMS)
                .map { SupportedLocale.fromCode(it).code }
                .distinctUntilChanged()
                .collect { language -> loadPoems(language) }
        }
        viewModelScope.launch {
            activeProfile.observeActiveProfileId()
                .flatMapLatest { profileId -> getUserPoemsUseCase(profileId) }
                .collect { userPoems -> _state.update { it.copy(userPoems = userPoems) } }
        }
    }

    fun onIntent(intent: PoemsIntent) {
        when (intent) {
            is PoemsIntent.LoadPoems -> loadPoems(state.value.selectedLanguage)
            is PoemsIntent.SelectLanguage -> selectLanguage(intent.language)
            is PoemsIntent.SelectTab -> _state.update { it.copy(selectedTab = intent.tab) }
            is PoemsIntent.OpenPoem -> {
                viewModelScope.launch {
                    _effects.emit(PoemsEffect.NavigateToDetail(intent.poemId))
                }
            }
            is PoemsIntent.ToggleFavourite -> toggleFavourite(intent.poem)
            is PoemsIntent.DeletePoem -> deletePoem(intent.poem)
            is PoemsIntent.UpdateSearch -> _state.update { it.copy(searchQuery = intent.query) }
        }
    }

    private fun loadPoems(language: String) {
        browseJob?.cancel()
        browseJob = viewModelScope.launch {
            _state.update { it.copy(selectedLanguage = language, poems = emptyList(), isLoading = true) }
            try {
                refreshPoemsUseCase(language)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // Offline — use cached poems
            }

            // Combine browse poems with favourites so heart icons reflect reality
            activeProfile.observeActiveProfileId().flatMapLatest { profileId ->
                combine(
                    getPoemsUseCase(language),
                    getFavouritePoemsUseCase(profileId),
                ) { poems, favs ->
                    val favIds = favs.map { it.id }.toSet()
                    val markedPoems = poems.map { it.copy(isFavourite = it.id in favIds) }
                    markedPoems to favs
                }
            }.collect { (markedPoems, favs) ->
                _state.update {
                    it.copy(poems = markedPoems, favourites = favs, isLoading = false)
                }
            }
        }
    }

    private fun selectLanguage(language: String) {
        viewModelScope.launch {
            settingsRepository.setStudyLanguage(StudyActivity.POEMS, SupportedLocale.fromCode(language).code)
        }
    }

    private fun toggleFavourite(poem: Poem) {
        viewModelScope.launch {
            toggleFavouriteUseCase(poem.id, poem.source.name, activeProfile.currentProfileId())
        }
    }

    private fun deletePoem(poem: Poem) {
        viewModelScope.launch {
            deleteUserPoemUseCase(poem.id)
        }
    }
}
