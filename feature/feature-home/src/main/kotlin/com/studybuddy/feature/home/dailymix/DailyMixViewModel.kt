package com.studybuddy.feature.home.dailymix

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studybuddy.core.common.constants.PointValues
import com.studybuddy.core.common.locale.SupportedLocale
import com.studybuddy.core.domain.model.LearningMode
import com.studybuddy.core.domain.model.PointSource
import com.studybuddy.core.domain.model.dailymix.DailyMixCard
import com.studybuddy.core.domain.model.dailymix.DailyMixEngine
import com.studybuddy.core.domain.model.grammar.GrammarMasteryCodec
import com.studybuddy.core.domain.repository.ActiveProfileProvider
import com.studybuddy.core.domain.repository.AtelierReviewRepository
import com.studybuddy.core.domain.repository.MathFactsReviewRepository
import com.studybuddy.core.domain.repository.SettingsRepository
import com.studybuddy.core.domain.usecase.dictee.GetDicteeWordGardenUseCase
import com.studybuddy.core.domain.usecase.plan.RecordSessionUseCase
import com.studybuddy.shared.points.AwardPointsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock

enum class MixAnswerFeedback {
    NONE,
    CORRECT,
    INCORRECT,
}

data class DailyMixState(
    val isLoading: Boolean = true,
    val cards: List<DailyMixCard> = emptyList(),
    val currentIndex: Int = 0,
    val selectedOption: String? = null,
    val feedback: MixAnswerFeedback = MixAnswerFeedback.NONE,
    val correctCount: Int = 0,
    val streak: Int = 0,
    val sessionPoints: Int = 0,
    val isComplete: Boolean = false,
) {
    val currentCard: DailyMixCard? get() = cards.getOrNull(currentIndex)
    val totalCards: Int get() = cards.size
    val isAnswered: Boolean get() = feedback != MixAnswerFeedback.NONE
}

sealed interface DailyMixIntent {
    data class PickOption(val option: String) : DailyMixIntent
    data object NextCard : DailyMixIntent
    data object PlayAgain : DailyMixIntent
}

@HiltViewModel
class DailyMixViewModel @Inject constructor(
    private val mathFactsReviewRepository: MathFactsReviewRepository,
    private val atelierReviewRepository: AtelierReviewRepository,
    private val getWordGarden: GetDicteeWordGardenUseCase,
    private val settingsRepository: SettingsRepository,
    private val awardPointsUseCase: AwardPointsUseCase,
    private val recordSession: RecordSessionUseCase,
    private val activeProfile: ActiveProfileProvider = ActiveProfileProvider.Default,
) : ViewModel() {

    private val _state = MutableStateFlow(DailyMixState())
    val state: StateFlow<DailyMixState> = _state.asStateFlow()

    init {
        loadDailyMix()
    }

    fun onIntent(intent: DailyMixIntent) {
        when (intent) {
            is DailyMixIntent.PickOption -> handlePick(intent.option)
            DailyMixIntent.NextCard -> handleNext()
            DailyMixIntent.PlayAgain -> loadDailyMix()
        }
    }

    private fun loadDailyMix() {
        viewModelScope.launch {
            _state.value = DailyMixState(isLoading = true)
            val profileId = activeProfile.currentProfileId()
            val now = Clock.System.now()
            val todayEpochDay = System.currentTimeMillis() / MILLIS_PER_DAY

            val dueMath = runCatching {
                mathFactsReviewRepository.getReviews(profileId).first()
                    .filter { it.dueAt <= now || it.box == 0 }
                    .sortedBy { it.box }
                    .map { it.table to it.multiplicand }
            }.getOrDefault(emptyList())

            val dueVerbs = runCatching {
                atelierReviewRepository.getReviews(profileId).first()
                    .filter { it.dueAt <= now || it.box == 0 }
                    .sortedWith(compareBy({ it.box }, { it.dueAt }))
            }.getOrDefault(emptyList())

            val locale = runCatching { settingsRepository.getAppLocale().first() }.getOrDefault("en")
            val language = SupportedLocale.fromCode(locale)
            val dueWords = runCatching {
                getWordGarden(profileId).first().dueEntries
                    .filter { SupportedLocale.normalizedTag(it.language).substringBefore('-') == language.code }
                    .map { it.word.word }
            }.getOrDefault(emptyList())

            val grammarJson = runCatching {
                settingsRepository.getGrammarProgressJson(profileId).first()
            }.getOrDefault("[]")

            val cards = DailyMixEngine.buildSession(
                dueMathFacts = dueMath,
                dueVerbs = dueVerbs,
                dueSpellingWords = dueWords,
                grammarProgress = GrammarMasteryCodec.decode(grammarJson),
                locale = locale,
                todayEpochDay = todayEpochDay,
            )

            _state.value = DailyMixState(
                isLoading = false,
                cards = cards,
            )
        }
    }

    private fun handlePick(option: String) {
        val current = _state.value
        if (current.isAnswered) return
        val card = current.currentCard ?: return
        val isCorrect = option == card.correctAnswer
        val earned = if (isCorrect) PointValues.PRACTICE_CORRECT else 0
        _state.update {
            it.copy(
                selectedOption = option,
                feedback = if (isCorrect) MixAnswerFeedback.CORRECT else MixAnswerFeedback.INCORRECT,
                correctCount = it.correctCount + if (isCorrect) 1 else 0,
                streak = if (isCorrect) it.streak + 1 else 0,
                sessionPoints = it.sessionPoints + earned,
            )
        }
    }

    private fun handleNext() {
        val current = _state.value
        if (!current.isAnswered) return
        if (current.currentIndex + 1 >= current.cards.size) {
            finishMix()
            return
        }
        _state.update {
            it.copy(
                currentIndex = it.currentIndex + 1,
                selectedOption = null,
                feedback = MixAnswerFeedback.NONE,
            )
        }
    }

    private fun finishMix() {
        val current = _state.value
        if (current.isComplete) return
        val totalAward = current.sessionPoints + DailyMixEngine.COMBO_FINISH_BONUS
        _state.update { it.copy(isComplete = true, sessionPoints = totalAward) }
        viewModelScope.launch {
            val profileId = activeProfile.currentProfileId()
            awardPointsUseCase(
                profileId = profileId,
                basePoints = totalAward,
                streak = 0,
                source = PointSource.DAILY_MIX,
                reason = "Daily Mix Quest: ${current.correctCount}/${current.totalCards}",
            )
            recordSession(profileId = profileId, mode = LearningMode.DAILY_MIX)
        }
    }

    private companion object {
        const val MILLIS_PER_DAY = 86_400_000L
    }
}
