package com.studybuddy.feature.stats.trophies

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studybuddy.core.domain.model.AchievementEvaluator
import com.studybuddy.core.domain.model.AchievementStats
import com.studybuddy.core.domain.model.AchievementSticker
import com.studybuddy.core.domain.model.grammar.FrenchGrammarEngine
import com.studybuddy.core.domain.model.grammar.GrammarMasteryCodec
import com.studybuddy.core.domain.repository.ActiveProfileProvider
import com.studybuddy.core.domain.repository.DicteeRepository
import com.studybuddy.core.domain.repository.ParentPlanRepository
import com.studybuddy.core.domain.repository.PointsRepository
import com.studybuddy.core.domain.repository.ReadingRepository
import com.studybuddy.core.domain.repository.SettingsRepository
import com.studybuddy.core.domain.usecase.conjugation.GetAtelierGardenUseCase
import com.studybuddy.core.domain.usecase.conjugation.GetConjugationPathUseCase
import com.studybuddy.core.domain.usecase.dictee.GetDicteeWordGardenUseCase
import com.studybuddy.core.domain.usecase.mathfacts.GetTablesGardenUseCase
import com.studybuddy.feature.stats.ProgressCalendar
import com.studybuddy.feature.stats.progressSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock

data class TrophyRoomState(
    val isLoading: Boolean = true,
    val stickers: List<AchievementSticker> = emptyList(),
) {
    val unlockedCount: Int get() = stickers.count { it.isUnlocked }
    val totalCount: Int get() = stickers.size
}

@HiltViewModel
class TrophyRoomViewModel @Inject constructor(
    private val pointsRepository: PointsRepository,
    private val dicteeRepository: DicteeRepository,
    private val readingRepository: ReadingRepository,
    private val settingsRepository: SettingsRepository,
    private val getTablesGarden: GetTablesGardenUseCase,
    private val getAtelierGarden: GetAtelierGardenUseCase,
    private val getWordGarden: GetDicteeWordGardenUseCase,
    private val getConjugationPath: GetConjugationPathUseCase,
    private val parentPlanRepository: ParentPlanRepository,
    activeProfile: ActiveProfileProvider = ActiveProfileProvider.Default,
    clock: Clock = Clock.System,
) : ViewModel() {

    internal val calendar = ProgressCalendar(activeProfile, clock)
    private val _state = MutableStateFlow(TrophyRoomState())
    val state: StateFlow<TrophyRoomState> = _state.asStateFlow()

    init {
        observeTrophies()
    }

    private fun observeTrophies() {
        viewModelScope.launch {
            calendar.days.collectLatest { (profileId, day) ->
                _state.value = TrophyRoomState()
                val coreFlow = combine(
                    progressSummary(profileId, day, pointsRepository, parentPlanRepository),
                    dicteeRepository.getListsForProfile(profileId),
                    getConjugationPath(profileId),
                    readingRepository.getAllResults(profileId),
                ) { progress, dicteeLists, conjPath, readingResults ->
                    CoreSnapshot(
                        totalStars = progress.totalStars,
                        dayStreak = progress.dayStreak,
                        totalSessions = progress.totalSessions,
                        dicteeSetsPracticed = dicteeLists.count { it.masteredCount > 0 },
                        verbStagesCompleted = conjPath.count { it.isCompleted },
                        readingsCompleted = readingResults.map { it.passageId }.distinct().size,
                    )
                }

                val gardenFlow = combine(
                    getTablesGarden(profileId),
                    getAtelierGarden(profileId),
                    getWordGarden(profileId),
                    settingsRepository.getGrammarProgressJson(profileId),
                ) { tablesGarden, atelierGarden, wordGarden, grammarJson ->
                    val grammarMap = GrammarMasteryCodec.decode(grammarJson)
                    val bloomingStages = setOf(
                        com.studybuddy.core.domain.model.srs.LeitnerGrowth.FLOWER,
                        com.studybuddy.core.domain.model.srs.LeitnerGrowth.TREE,
                    )
                    GardenSnapshot(
                        tablesMastered = tablesGarden.tables.count { it.growth in bloomingStages },
                        atelierVerbsMastered = atelierGarden.verbs.count { verb ->
                            verb.growth.values.any { it in bloomingStages }
                        },
                        wordGardenMastered = wordGarden.bloomingCount,
                        grammarMastered = FrenchGrammarEngine.countMastered(grammarMap),
                    )
                }

                combine(coreFlow, gardenFlow) { core, garden ->
                    val stats = AchievementStats(
                        totalStars = core.totalStars,
                        dayStreak = core.dayStreak,
                        totalSessions = core.totalSessions,
                        tablesMastered = garden.tablesMastered,
                        dicteeSetsPracticed = core.dicteeSetsPracticed,
                        wordGardenMastered = garden.wordGardenMastered,
                        verbStagesCompleted = core.verbStagesCompleted,
                        atelierVerbsMastered = garden.atelierVerbsMastered,
                        grammarMastered = garden.grammarMastered,
                        readingsCompleted = core.readingsCompleted,
                    )
                    TrophyRoomState(
                        isLoading = false,
                        stickers = AchievementEvaluator.evaluate(stats),
                    )
                }.collect { newState ->
                    _state.value = newState
                }
            }
        }
    }

    private data class CoreSnapshot(
        val totalStars: Long,
        val dayStreak: Int,
        val totalSessions: Int,
        val dicteeSetsPracticed: Int,
        val verbStagesCompleted: Int,
        val readingsCompleted: Int,
    )

    private data class GardenSnapshot(
        val tablesMastered: Int,
        val atelierVerbsMastered: Int,
        val wordGardenMastered: Int,
        val grammarMastered: Int,
    )
}
