package com.studybuddy.feature.dictee.practice

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.mlkit.vision.digitalink.Ink
import com.studybuddy.core.common.locale.SupportedLocale
import com.studybuddy.core.common.practice.PracticeDrafts
import com.studybuddy.core.common.practice.PracticeKey
import com.studybuddy.core.domain.model.DicteeWord
import com.studybuddy.core.domain.model.DicteeWordGardenScheduler
import com.studybuddy.core.domain.model.Difficulty
import com.studybuddy.core.domain.model.InputMode
import com.studybuddy.core.domain.model.LearningMode
import com.studybuddy.core.domain.model.PointSource
import com.studybuddy.core.domain.model.isHomeworkLanguage
import com.studybuddy.core.domain.repository.DicteeRepository
import com.studybuddy.core.domain.repository.ProfileRepository
import com.studybuddy.core.domain.repository.SettingsRepository
import com.studybuddy.core.domain.usecase.dictee.GetDicteeWordGardenUseCase
import com.studybuddy.core.domain.usecase.dictee.GetMixedPracticeWordsUseCase
import com.studybuddy.core.domain.usecase.dictee.GetPracticeWordsUseCase
import com.studybuddy.core.domain.usecase.plan.RecordSessionUseCase
import com.studybuddy.core.ui.navigation.StudyBuddyRoutes
import com.studybuddy.shared.ink.InkRecognitionManager
import com.studybuddy.shared.points.AwardPointsUseCase
import com.studybuddy.shared.points.RewardCalculator
import com.studybuddy.shared.points.RewardInput
import com.studybuddy.shared.tts.TtsManager
import com.studybuddy.shared.tts.TtsState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

@HiltViewModel
class DicteePracticeViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getPracticeWordsUseCase: GetPracticeWordsUseCase,
    private val getMixedPracticeWordsUseCase: GetMixedPracticeWordsUseCase,
    private val getDicteeWordGardenUseCase: GetDicteeWordGardenUseCase,
    private val dicteeRepository: DicteeRepository,
    private val settingsRepository: SettingsRepository,
    private val awardPointsUseCase: AwardPointsUseCase,
    private val recordSession: RecordSessionUseCase,
    private val rewardCalculator: RewardCalculator,
    private val ttsManager: TtsManager,
    private val inkRecognitionManager: InkRecognitionManager,
    private val drafts: PracticeDrafts = PracticeDrafts(),
    private val profiles: ProfileRepository? = null,
    private val activeProfile: com.studybuddy.core.domain.repository.ActiveProfileProvider =
        com.studybuddy.core.domain.repository.ActiveProfileProvider.Default,
) : ViewModel() {

    // Single-list mode passes "listId"; challenge mode passes "listIds" (pipe-separated UUIDs)
    private val listId: String? = savedStateHandle["listId"]
    private val listIdsRaw: String? = savedStateHandle["listIds"]
    private val isWordGardenMode: Boolean = listId == StudyBuddyRoutes.DICTEE_WORD_GARDEN_ID
    private val isChallengeMode: Boolean = listIdsRaw != null
    private val allListIds: List<String> = when {
        listIdsRaw != null -> listIdsRaw.split("|").filter { it.isNotBlank() }
        listId != null && !isWordGardenMode -> listOf(listId)
        else -> emptyList()
    }

    private val _state = MutableStateFlow(DicteePracticeState(isChallengeMode = isChallengeMode))
    val state: StateFlow<DicteePracticeState> = _state.asStateFlow()

    private val _effects = MutableSharedFlow<DicteePracticeEffect>()
    val effects: SharedFlow<DicteePracticeEffect> = _effects.asSharedFlow()

    /** Maps listId -> language code for multi-language challenge and Word Garden sessions. */
    private var listLanguageMap: Map<String, String> = emptyMap()

    /** Fallback language for single-list sessions. */
    private var listLanguage = "fr"

    /** Accent strictness setting. */
    private var isAccentStrict = false

    /** Slow read-aloud preference (dyslexia support). */
    private var isSlowReadAloud = false
    private lateinit var sessionProfileId: String
    private var key: PracticeKey? = null
    private var gardenWords = emptyList<DicteeWord>()

    private fun checkpoint() {
        val slot = key ?: return
        val current = state.value
        if (isFinishing || current.currentWord == null) return
        if (current.sessionResults.isEmpty() && current.userInput.isBlank() && current.mistakes.isEmpty()) return
        val noSkips = current.sessionResults.all { it.childAnswer.isNotBlank() }
        drafts.save(slot, current.homeworkList && noSkips, current.snapshot())
    }

    init {
        loadPractice()
        observeTtsState()
    }

    fun onIntent(intent: DicteePracticeIntent) {
        when (intent) {
            is DicteePracticeIntent.PlayWord -> playCurrentWord(
                if (isSlowReadAloud) TtsManager.SPEED_SLOW else TtsManager.SPEED_NORMAL,
            )
            is DicteePracticeIntent.PlayWordSlow -> playCurrentWord(TtsManager.SPEED_SLOW)
            is DicteePracticeIntent.UpdateInput -> {
                _state.update {
                    it.copy(
                        userInput = intent.text,
                        sessionState = when (it.inputMode) {
                            InputMode.HANDWRITING -> DicteeSessionState.HANDWRITING
                            else -> DicteeSessionState.TYPING
                        },
                    )
                }
            }
            is DicteePracticeIntent.SwitchInputMode -> switchInputMode(intent.mode)
            is DicteePracticeIntent.ShowHint -> {
                _state.update { it.copy(hintVisible = true) }
            }
            is DicteePracticeIntent.CheckAnswer -> checkAnswer()
            is DicteePracticeIntent.NextWord -> nextWord()
            is DicteePracticeIntent.RetryWord -> retryWord()
            is DicteePracticeIntent.SkipWord -> skipWord()
            is DicteePracticeIntent.HandwritingRecognized -> {
                _state.update {
                    it.copy(
                        recognizedText = intent.text,
                        userInput = intent.text,
                        sessionState = DicteeSessionState.HANDWRITING,
                    )
                }
            }
            is DicteePracticeIntent.RecognizeInk -> recognizeInk(intent.ink)
            is DicteePracticeIntent.TapTile -> tapTile(intent.tileIndex)
            is DicteePracticeIntent.RemoveFromSlot -> removeFromSlot(intent.slotIndex)
        }
        checkpoint()
    }

    private fun recognizeInk(ink: Ink) {
        _state.update { it.copy(recognitionPending = true, recognitionErrorResId = null) }
        viewModelScope.launch {
            val result = inkRecognitionManager.recognize(ink)
            result.onSuccess { text ->
                if (text.isNotBlank()) {
                    _state.update { it.copy(recognitionPending = false) }
                    onIntent(DicteePracticeIntent.HandwritingRecognized(text))
                } else {
                    _state.update {
                        it.copy(
                            recognitionPending = false,
                            recognitionErrorResId = com.studybuddy.core.ui.R.string.dictee_recognition_error,
                        )
                    }
                }
            }.onFailure {
                // Recognition failed — canvas still works for practice.
                // Try to download model in the background for next attempt.
                _state.update {
                    it.copy(
                        recognitionPending = false,
                        isInkModelReady = false,
                    )
                }
                ensureInkModelReady(listLanguage)
            }
        }
    }

    private fun ensureInkModelReady(languageTag: String) {
        viewModelScope.launch {
            val ready = inkRecognitionManager.ensureModelReady(languageTag)
            if (ready) {
                inkRecognitionManager.initialize(languageTag)
            }
            _state.update { it.copy(isInkModelReady = ready) }
        }
    }

    private fun loadPractice() {
        viewModelScope.launch {
            sessionProfileId = activeProfile.currentProfileId()
            val createdAt = profiles?.getProfile(sessionProfileId)?.first()?.createdAt?.toEpochMilliseconds() ?: 0L
            val mode = when {
                isWordGardenMode -> "GARDEN"
                isChallengeMode -> "CHALLENGE"
                else -> "LIST"
            }
            val slot = PracticeKey(sessionProfileId, createdAt, drafts.today(), "dictee", mode, listIdsRaw ?: listId)
            val dysgraphiaMode = settingsRepository.isDysgraphiaModeEnabled().first()
            isSlowReadAloud = settingsRepository.isSlowReadAloudEnabled().first()
            isAccentStrict = if (dysgraphiaMode) false else settingsRepository.isAccentStrict().first()
            when {
                isWordGardenMode -> loadWordGardenSession()
                isChallengeMode -> loadChallengeSession()
                else -> loadSingleListSession()
            }
            key = slot
            drafts.load(slot)?.let { raw ->
                val restored = runCatching {
                    val stored = Json.decodeFromString<DicteeCheckpoint>(raw)
                    if (!isWordGardenMode) require(stored.words.size == state.value.words.size)
                    val available = if (isWordGardenMode) gardenWords else state.value.words
                    stored.restore(state.value, available, ::getCurrentLanguage)
                }.getOrNull()
                if (restored != null) {
                    _state.value = restored
                } else {
                    drafts.clear(slot)
                }
            }
            _state.update { it.copy(french = it.words.all { word -> isHomeworkLanguage(getCurrentLanguage(word)) }) }
            if (dysgraphiaMode && !_state.value.resumed && _state.value.words.isNotEmpty()) {
                _state.update { current ->
                    setupLetterTiles(current.copy(inputMode = InputMode.LETTER_TILES))
                }
            }
        }
    }

    private suspend fun loadWordGardenSession() {
        val summary = getDicteeWordGardenUseCase(sessionProfileId).first()
        val chosenEntries = (summary.dueEntries.ifEmpty { summary.entries })
            .take(DicteeWordGardenScheduler.MAX_SESSION_WORDS)
        gardenWords = summary.entries.map { it.word }
        listLanguageMap = summary.entries.associate { it.word.listId to it.language }
        val primaryLanguage = chosenEntries.firstOrNull()?.language ?: "fr"
        listLanguage = primaryLanguage
        inkRecognitionManager.initialize(primaryLanguage)
        _state.update {
            it.copy(
                listTitle = "Word Garden",
                words = chosenEntries.map { entry -> entry.word },
            )
        }
        ensureInkModelReady(primaryLanguage)
    }

    private suspend fun loadSingleListSession() {
        val id = allListIds.firstOrNull() ?: return
        val list = dicteeRepository.getList(id).first() ?: return
        if (list.profileId != sessionProfileId) return
        listLanguage = list.language
        inkRecognitionManager.initialize(list.language)
        _state.update { it.copy(listTitle = list.title) }

        val words = getPracticeWordsUseCase(id).first()
        _state.update { it.copy(words = words) }

        // Check model readiness in background — canvas works regardless
        ensureInkModelReady(list.language)
    }

    private suspend fun loadChallengeSession() {
        val lists = allListIds.mapNotNull { dicteeRepository.getList(it).first() }
        if (lists.size != allListIds.size || lists.any { it.profileId != sessionProfileId }) return
        listLanguageMap = lists.associate { it.id to it.language }

        val title = when {
            lists.size <= 2 -> lists.joinToString(" + ") { it.title }
            else -> "${lists.take(2).joinToString(" + ") { it.title }} + ${lists.size - 2} more"
        }
        _state.update { it.copy(listTitle = "Challenge: $title") }

        val words = getMixedPracticeWordsUseCase(allListIds).first()
        _state.update { it.copy(words = words) }
    }

    private fun observeTtsState() {
        viewModelScope.launch {
            ttsManager.state.collect { ttsState ->
                val wasPlaying = _state.value.isPlaying
                val isNowPlaying = ttsState is TtsState.Speaking
                _state.update {
                    it.copy(
                        isPlaying = isNowPlaying,
                        sessionState = when {
                            isNowPlaying -> DicteeSessionState.LISTENING
                            wasPlaying && !isNowPlaying &&
                                it.sessionState == DicteeSessionState.LISTENING -> {
                                // Audio finished, return to idle (input now enabled)
                                if (it.feedback != null) {
                                    DicteeSessionState.SCORED
                                } else {
                                    DicteeSessionState.IDLE
                                }
                            }
                            else -> it.sessionState
                        },
                        hasListenedAtLeastOnce = it.hasListenedAtLeastOnce || isNowPlaying,
                    )
                }
            }
        }
    }

    private fun playCurrentWord(speed: Float) {
        val word = _state.value.currentWord ?: return
        val langCode = if (isChallengeMode || isWordGardenMode) {
            listLanguageMap[word.listId] ?: listLanguage
        } else {
            listLanguage
        }
        val locale = SupportedLocale.fromCode(langCode).javaLocale
        _state.update {
            it.copy(
                replayCount = it.replayCount + 1,
            )
        }
        ttsManager.speak(word.word, locale, speed)
    }

    private fun switchInputMode(mode: InputMode) {
        _state.update { currentState ->
            val newState = currentState.copy(
                inputMode = mode,
                userInput = "",
                recognizedText = null,
                recognitionErrorResId = null,
                sessionState = if (currentState.hasListenedAtLeastOnce) {
                    DicteeSessionState.IDLE
                } else {
                    currentState.sessionState
                },
            )
            if (mode == InputMode.LETTER_TILES) {
                setupLetterTiles(newState)
            } else {
                newState.copy(letterTiles = emptyList(), answerSlots = emptyList())
            }
        }
        if (mode == InputMode.HANDWRITING && !_state.value.isInkModelReady) {
            ensureInkModelReady(listLanguage)
        }
    }

    private fun setupLetterTiles(state: DicteePracticeState): DicteePracticeState {
        val word = state.currentWord ?: return state
        val letters = word.word.lowercase().toList()
        // Add 2-3 distractor letters
        val distractors = generateDistractors(letters, count = minOf(3, letters.size / 2 + 1))
        val allLetters = (letters + distractors).shuffled()
        val tiles = allLetters.mapIndexed { index, letter ->
            LetterTile(letter = letter, originalIndex = index)
        }
        val slots = List<Char?>(word.word.length) { null }
        return state.copy(letterTiles = tiles, answerSlots = slots)
    }

    private fun generateDistractors(
        wordLetters: List<Char>,
        count: Int,
    ): List<Char> {
        val alphabet = ('a'..'z').toList()
        val available = alphabet - wordLetters.toSet()
        return available.shuffled().take(count)
    }

    private fun tapTile(tileIndex: Int) {
        _state.update { currentState ->
            val tiles = currentState.letterTiles.toMutableList()
            val slots = currentState.answerSlots.toMutableList()
            if (tileIndex >= tiles.size || tiles[tileIndex].isUsed) return@update currentState

            val firstEmptySlot = slots.indexOfFirst { it == null }
            if (firstEmptySlot < 0) return@update currentState

            tiles[tileIndex] = tiles[tileIndex].copy(isUsed = true)
            slots[firstEmptySlot] = tiles[tileIndex].letter

            val userInput = slots.filterNotNull().joinToString("")
            currentState.copy(
                letterTiles = tiles,
                answerSlots = slots,
                userInput = userInput,
                sessionState = DicteeSessionState.TYPING,
            )
        }
    }

    private fun removeFromSlot(slotIndex: Int) {
        _state.update { currentState ->
            val tiles = currentState.letterTiles.toMutableList()
            val slots = currentState.answerSlots.toMutableList()
            val removedChar = slots[slotIndex] ?: return@update currentState

            slots[slotIndex] = null

            // Find and un-use the first matching tile
            val tileIdx = tiles.indexOfFirst { it.isUsed && it.letter == removedChar }
            if (tileIdx >= 0) {
                tiles[tileIdx] = tiles[tileIdx].copy(isUsed = false)
            }

            val userInput = slots.filterNotNull().joinToString("")
            currentState.copy(
                letterTiles = tiles,
                answerSlots = slots,
                userInput = userInput,
            )
        }
    }

    private fun checkAnswer() {
        val currentState = _state.value
        val word = currentState.currentWord ?: return
        if (currentState.sessionState == DicteeSessionState.CHECKING || currentState.feedback != null) return
        val input = currentState.userInput.trim()
        if (input.isBlank()) return

        _state.update { it.copy(sessionState = DicteeSessionState.CHECKING) }

        viewModelScope.launch {
            // Artificial delay to match poems rhythm (the scoring is instant)
            delay(CHECKING_DELAY_MS)

            val score = DicteeScorer.scoreWord(
                referenceWord = word.word,
                childAnswer = input,
                language = getCurrentLanguage(word),
                inputMode = currentState.inputMode,
            )

            if (score.isCorrect) {
                handleCorrect(word, score)
            } else {
                handleIncorrect(word, score)
            }

            _state.update {
                it.copy(
                    feedback = score,
                    sessionState = DicteeSessionState.SCORED,
                    sessionResults = it.sessionResults + score,
                    mistakes = if (score.isCorrect) it.mistakes else (it.mistakes + it.currentIndex).distinct(),
                )
            }
            checkpoint()
            _effects.emit(DicteePracticeEffect.WordScored(score.isCorrect))
        }
    }

    private suspend fun handleCorrect(
        word: DicteeWord,
        score: DicteeWordScore,
    ) {
        val currentState = _state.value
        val newStreak = currentState.streak + 1

        val updatedWord = word.copy(
            attempts = word.attempts + 1,
            correctCount = word.correctCount + 1,
            mastered = (word.correctCount + 1).toFloat() / (word.attempts + 1) >= 0.8f,
            lastAttemptAt = kotlinx.datetime.Clock.System.now(),
        )
        dicteeRepository.updateWord(updatedWord)

        _state.update { it.copy(streak = newStreak) }
    }

    private suspend fun handleIncorrect(
        word: DicteeWord,
        score: DicteeWordScore,
    ) {
        val updatedWord = word.copy(
            attempts = word.attempts + 1,
            lastAttemptAt = kotlinx.datetime.Clock.System.now(),
        )
        dicteeRepository.updateWord(updatedWord)
        _state.update { it.copy(streak = 0) }
    }

    /** Guards the one-shot session ending; see [nextWord]. */
    private var isFinishing = false

    private fun nextWord() {
        val currentState = _state.value
        if (currentState.currentWord == null) return
        val nextIndex = currentState.currentIndex + 1
        // Ignore a second Next tap before an answer (or explicit skip) for the new word.
        if (currentState.sessionResults.size != nextIndex) return

        if (nextIndex >= currentState.words.size) {
            // Set synchronously, before the coroutine: the terminal `_state.update`
            // only runs after two suspending repository calls, so a double-tap on
            // the last word would otherwise award the session — and record it
            // against the parent's plan — twice.
            if (isFinishing) return
            isFinishing = true
            val slot = requireNotNull(key)
            drafts.clear(slot)
            viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
                withContext(NonCancellable) { finish(currentState, slot) }
                _effects.emit(DicteePracticeEffect.NavigateToResults)
            }
        } else {
            _state.update {
                it.copy(
                    currentIndex = nextIndex,
                    userInput = "",
                    feedback = null,
                    retriedCurrentWord = false,
                    hintVisible = false,
                    recognizedText = null,
                    recognitionErrorResId = null,
                    hasListenedAtLeastOnce = false,
                    replayCount = 0,
                    sessionState = DicteeSessionState.IDLE,
                    letterTiles = emptyList(),
                    answerSlots = emptyList(),
                )
            }
            // Setup letter tiles if that mode is active
            if (_state.value.inputMode == InputMode.LETTER_TILES) {
                _state.update { setupLetterTiles(it) }
            }
        }
    }

    private suspend fun finish(currentState: DicteePracticeState, slot: PracticeKey) {
        // Award points for the full session via RewardCalculator
        val correctCount = currentState.sessionResults.count { it.isCorrect }
        val totalWords = currentState.sessionResults.size
        val avgSimilarity = if (currentState.sessionResults.isNotEmpty()) {
            currentState.sessionResults.map { it.similarity }.average().toFloat()
        } else {
            0f
        }

        val reward = rewardCalculator.calculate(
            RewardInput.DicteeReward(
                correctWords = correctCount,
                totalWords = totalWords,
                inputMode = currentState.inputMode,
                difficulty = Difficulty.MEDIUM,
                averageSimilarity = avgSimilarity,
            ),
        )

        val activeId = sessionProfileId
        val awarded = awardPointsUseCase(
            profileId = activeId,
            basePoints = reward.totalPoints,
            streak = 0,
            source = PointSource.DICTEE,
            reason = "Dictée session: $correctCount/$totalWords correct",
        )
        // Wrong answers count as practice. A skipped word has an empty answer.
        val counted = recordSession.practice(
            profileId = activeId,
            mode = LearningMode.DICTEE,
            assignment = if (isChallengeMode || isWordGardenMode) null else listId,
            correct = currentState.sessionResults.indices.count {
                currentState.sessionResults[it].isCorrect && it !in currentState.mistakes
            },
            attempted = currentState.sessionResults.count { it.childAnswer.isNotBlank() },
            review = currentState.mistakes.map { currentState.words[it] }
                .filter { isHomeworkLanguage(getCurrentLanguage(it)) }
                .map { it.word },
            eligible = currentState.attemptedEveryWord && currentState.homeworkList && slot.day == drafts.today(),
        )

        _state.update {
            it.copy(
                currentIndex = currentState.words.size,
                homeworkCredit = counted,
                feedback = null,
                retriedCurrentWord = false,
                sessionState = DicteeSessionState.IDLE,
                sessionScore = awarded,
            )
        }
    }

    private fun retryWord() {
        if (isFinishing || _state.value.feedback == null) return
        _state.update {
            var newState = it.copy(
                userInput = "",
                feedback = null,
                retriedCurrentWord = it.retriedCurrentWord || it.feedback?.isCorrect == false,
                recognizedText = null,
                recognitionErrorResId = null,
                sessionState = DicteeSessionState.IDLE,
                // Remove the last result since we're retrying
                sessionResults = if (it.sessionResults.isNotEmpty()) {
                    it.sessionResults.dropLast(1)
                } else {
                    it.sessionResults
                },
            )
            if (it.inputMode == InputMode.LETTER_TILES) {
                newState = setupLetterTiles(newState)
            }
            newState
        }
        playCurrentWord(TtsManager.SPEED_NORMAL)
    }

    private fun skipWord() {
        val current = _state.value
        if (current.sessionState == DicteeSessionState.CHECKING || current.feedback != null) return
        val word = current.currentWord ?: return
        val skipScore = DicteeWordScore(
            referenceWord = word.word,
            childAnswer = "",
            scoredLetters = word.word.map { char ->
                ScoredLetter(
                    character = null,
                    referenceCharacter = char,
                    status = LetterStatus.MISSING,
                )
            },
            similarity = 0f,
            starRating = 1,
            isCorrect = false,
            encouragementResId = DicteeScorer.encouragementForStars(1),
            inputMode = _state.value.inputMode,
        )
        _state.update {
            it.copy(
                sessionResults = it.sessionResults + skipScore,
                mistakes = (it.mistakes + it.currentIndex).distinct(),
                streak = 0,
            )
        }
        nextWord()
    }

    private fun getCurrentLanguage(word: DicteeWord): String {
        return if (isChallengeMode || isWordGardenMode) {
            listLanguageMap[word.listId] ?: "fr"
        } else {
            listLanguage
        }
    }

    companion object {
        private const val CHECKING_DELAY_MS = 600L
    }
}
