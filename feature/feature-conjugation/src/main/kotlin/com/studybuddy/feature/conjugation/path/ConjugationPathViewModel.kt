package com.studybuddy.feature.conjugation.path

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studybuddy.core.domain.model.conjugation.ConjugationPathStage
import com.studybuddy.core.domain.model.conjugation.ConjugationStep
import com.studybuddy.core.domain.model.conjugation.QuestChapter
import com.studybuddy.core.domain.repository.ActiveProfileProvider
import com.studybuddy.core.domain.usecase.conjugation.GetConjugationPathUseCase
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

data class ConjugationPathState(
    val stages: List<ConjugationPathStage> = emptyList(),
    val selectedChapter: QuestChapter = QuestChapter.CHAPTER_1_PRESENT,
    val expandedStageId: String? = null,
    val isLoading: Boolean = true,
) {
    val isQuestComplete: Boolean
        get() = stages.isNotEmpty() && stages.all { it.isCompleted }

    val visibleStages: List<ConjugationPathStage>
        get() = stages.filter { it.stage.chapter == selectedChapter }
}

sealed interface ConjugationPathIntent {
    data class SelectChapter(val chapter: QuestChapter) : ConjugationPathIntent
    data class ToggleStage(val stageId: String) : ConjugationPathIntent
    data class OpenStep(val stageId: String, val step: ConjugationStep) : ConjugationPathIntent
}

sealed interface ConjugationPathEffect {
    data class NavigateToStep(val stageId: String, val step: ConjugationStep) : ConjugationPathEffect
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ConjugationPathViewModel @Inject constructor(
    getConjugationPath: GetConjugationPathUseCase,
    activeProfile: ActiveProfileProvider = ActiveProfileProvider.Default,
) : ViewModel() {

    private val _state = MutableStateFlow(ConjugationPathState())
    val state: StateFlow<ConjugationPathState> = _state.asStateFlow()

    private val _effects = MutableSharedFlow<ConjugationPathEffect>()
    val effects: SharedFlow<ConjugationPathEffect> = _effects.asSharedFlow()

    init {
        viewModelScope.launch {
            activeProfile.observeActiveProfileId()
                .flatMapLatest { profileId -> getConjugationPath(profileId) }
                .collect { stages ->
                    _state.update { current ->
                        val chapterStages = stages.filter { it.stage.chapter == current.selectedChapter }
                        val defaultExpanded = chapterStages
                            .firstOrNull { it.isUnlocked && !it.isCompleted }
                            ?.stage?.id
                            ?: chapterStages.firstOrNull()?.stage?.id
                        current.copy(
                            stages = stages,
                            isLoading = false,
                            expandedStageId = current.expandedStageId ?: defaultExpanded,
                        )
                    }
                }
        }
    }

    fun onIntent(intent: ConjugationPathIntent) {
        when (intent) {
            is ConjugationPathIntent.SelectChapter -> _state.update { current ->
                val chapterStages = current.stages.filter { it.stage.chapter == intent.chapter }
                val autoExpand = chapterStages
                    .firstOrNull { it.isUnlocked && !it.isCompleted }
                    ?.stage?.id
                    ?: chapterStages.firstOrNull()?.stage?.id
                current.copy(
                    selectedChapter = intent.chapter,
                    expandedStageId = autoExpand,
                )
            }

            is ConjugationPathIntent.ToggleStage -> _state.update {
                it.copy(expandedStageId = if (it.expandedStageId == intent.stageId) null else intent.stageId)
            }

            is ConjugationPathIntent.OpenStep -> {
                val stage = _state.value.stages.firstOrNull { it.stage.id == intent.stageId } ?: return
                if (!stage.isStepUnlocked(intent.step)) return
                viewModelScope.launch {
                    _effects.emit(ConjugationPathEffect.NavigateToStep(intent.stageId, intent.step))
                }
            }
        }
    }
}
