package com.studybuddy.feature.dictee.practice

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.mlkit.vision.digitalink.Ink
import com.studybuddy.core.common.extensions.normalizedSpelling
import com.studybuddy.core.common.locale.SupportedLocale
import com.studybuddy.core.common.practice.PracticeDrafts
import com.studybuddy.core.common.practice.PracticeKey
import com.studybuddy.core.domain.model.DicteeWord
import com.studybuddy.core.domain.model.DicteeWordGardenScheduler
import com.studybuddy.core.domain.model.Difficulty
import com.studybuddy.core.domain.model.InputMode
import com.studybuddy.core.domain.model.LearningMode
import com.studybuddy.core.domain.model.PointSource
import com.studybuddy.core.domain.model.frenchSpellingPrompt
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
import kotlinx.coroutines.Job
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
    private var originalSummary: DicteePracticeState? = null
    private var scoringJob: Job? = null
    private var recognitionJob: Job? = null

    // A challenge can contain the same spelling from two different workbook units.
    private val nextSentenceTurns = mutableMapOf<String, Int>()

    private fun checkpoint() {
        val slot = key ?: return
        val current = state.value
        if (isFinishing || current.isReview || current.currentWord == null) return
        if (current.sessionResults.isEmpty() && current.userInput.isBlank() &&
            current.mistakes.isEmpty() && !current.revisitingSkipped
        ) {
            if (drafts.load(slot) != null) drafts.clear(slot)
            return
        }
        // A skipped word is deferred until the end. This round can still earn credit.
        drafts.save(slot, current.homeworkList, current.snapshot())
    }

    init {
        loadPractice()
        observeTtsState()
    }

    /** A review lives only on this screen. Keep the original first-try history and homework receipt intact. */
    private fun startReview() {
        val summary = state.value
        if (!summary.isComplete || summary.isReview) return
        val words = summary.trickyWords
        if (words.isEmpty()) return
        originalSummary = summary
        isFinishing = false
        presentWord(
            DicteePracticeState(
                listTitle = summary.listTitle,
                words = words,
                inputMode = summary.inputMode,
                isInkModelReady = summary.isInkModelReady,
                french = summary.french,
                isReview = true,
            ),
            0,
        )
    }

    private fun returnToSummary() {
        val summary = originalSummary ?: return
        scoringJob?.cancel()
        recognitionJob?.cancel()
        ttsManager.stop()
        originalSummary = null
        isFinishing = true
        _state.value = summary
    }

    fun onIntent(intent: DicteePracticeIntent) {
        if (key == null) return
        if (intent != DicteePracticeIntent.ReturnToSummary && intent != DicteePracticeIntent.ReviewTrickyWords &&
            (isFinishing || state.value.sessionState == DicteeSessionState.CHECKING)
        ) {
            return
        }
        when (intent) {
            DicteePracticeIntent.ReturnToSummary -> returnToSummary()
            DicteePracticeIntent.ReviewTrickyWords -> startReview()
            is DicteePracticeIntent.PlayWord -> playCurrentWord(
                if (isSlowReadAloud) TtsManager.SPEED_SLOW else TtsManager.SPEED_NORMAL,
            )
            is DicteePracticeIntent.PlayWordSlow -> playCurrentWord(TtsManager.SPEED_SLOW)
            DicteePracticeIntent.AnotherSentence -> {
                val current = state.value
                if (!current.isInputEnabled || current.isPlaying || !current.hasAnotherSentence) return
                _state.update { it.copy(sentenceTurn = it.sentenceTurn + 1) }
                if (!current.speechUnavailable) {
                    playCurrentWord(if (isSlowReadAloud) TtsManager.SPEED_SLOW else TtsManager.SPEED_NORMAL)
                }
            }
            is DicteePracticeIntent.UpdateInput -> {
                // A typed edit, Clear or Undo supersedes any outstanding stroke.
                recognitionJob?.cancel()
                _state.update {
                    it.copy(
                        userInput = intent.text,
                        recognizedText = null,
                        recognitionPending = false,
                        recognitionErrorResId = null,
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
            is DicteePracticeIntent.SkipWord -> if (!state.value.mayFinishAsPractice) skipWord()
            is DicteePracticeIntent.FinishAsPractice -> if (state.value.mayFinishAsPractice) skipWord()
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
        recognitionJob?.cancel()
        recognitionJob = viewModelScope.launch {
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
            _state.update {
                it.copy(
                    french = it.words.all { word -> isHomeworkLanguage(getCurrentLanguage(word)) },
                    sentenceTurn = if (it.resumed) it.sentenceTurn else it.currentWord?.attempts ?: 0,
                    currentWordFrench = it.currentWord?.let { word ->
                        isHomeworkLanguage(getCurrentLanguage(word))
                    } == true,
                ).withVariantTiles()
            }
            // Re-index older drafts whose skipped words previously hid Continue.
            if (state.value.resumed && state.value.sessionResults.any { it.childAnswer.isBlank() }) checkpoint()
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
                val isNowPlaying = ttsState is TtsState.Speaking && state.value.replayCount > 0
                _state.update {
                    it.copy(
                        isPlaying = isNowPlaying,
                        sessionState = when {
                            it.sessionState == DicteeSessionState.CHECKING -> DicteeSessionState.CHECKING
                            it.feedback != null -> DicteeSessionState.SCORED
                            isNowPlaying -> DicteeSessionState.LISTENING
                            wasPlaying && !isNowPlaying &&
                                it.sessionState == DicteeSessionState.LISTENING -> {
                                DicteeSessionState.IDLE
                            }
                            else -> it.sessionState
                        },
                        hasListenedAtLeastOnce = it.hasListenedAtLeastOnce || isNowPlaying,
                        speechUnavailable = ttsState is TtsState.Error && it.replayCount > 0,
                    )
                }
            }
        }
    }

    private fun playCurrentWord(speed: Float) {
        val current = state.value
        val word = current.currentWord ?: return
        val langCode = getCurrentLanguage(word)
        val locale = SupportedLocale.voiceLocale(langCode)
        val prompt = if (current.currentWordFrench) frenchSpellingPrompt(word.word, current.sentenceTurn) else word.word
        _state.update {
            it.copy(
                replayCount = it.replayCount + 1,
            )
        }
        ttsManager.speak(prompt, locale, speed)
        // A repeated identical Error may be conflated by the engine's StateFlow.
        if (ttsManager.state.value is TtsState.Error) _state.update { it.copy(speechUnavailable = true) }
    }

    private fun switchInputMode(mode: InputMode) {
        recognitionJob?.cancel()
        _state.update { currentState ->
            val newState = currentState.copy(
                inputMode = mode,
                recognitionPending = false,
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
        val letters = word.word.normalizedSpelling().toList()
        // Add 2-3 distractor letters
        val distractors = generateDistractors(letters, count = minOf(3, letters.size / 2 + 1))
        val allLetters = (letters + distractors).shuffled()
        val tiles = allLetters.mapIndexed { index, letter ->
            LetterTile(letter = letter, originalIndex = index)
        }
        val slots = List<Char?>(letters.size) { null }
        return state.copy(letterTiles = tiles, answerSlots = slots).withVariantTiles()
    }

    /** Older saved rounds can have a shorter answer row or only one accepted set of letters. */
    private fun DicteePracticeState.withVariantTiles(): DicteePracticeState {
        if (inputMode != InputMode.LETTER_TILES) return this
        val variant = alternateSpelling ?: return this
        val extra = variant.filterNot { letter -> letterTiles.any { it.letter == letter } }
        val pool = letterTiles + extra.mapIndexed { i, letter -> LetterTile(letter, letterTiles.size + i) }
        val slots = answerSlots + List((variant.length - answerSlots.size).coerceAtLeast(0)) { null }
        return copy(
            letterTiles = if (extra.isEmpty()) {
                pool
            } else {
                pool.shuffled().mapIndexed { i, tile ->
                    tile.copy(
                        originalIndex = i,
                    )
                }
            },
            answerSlots = slots,
        )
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
            val removedChar = slots.getOrNull(slotIndex) ?: return@update currentState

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

        _state.update { it.copy(sessionState = DicteeSessionState.CHECKING, recognitionPending = false) }

        recognitionJob?.cancel()
        scoringJob = viewModelScope.launch {
            // Artificial delay to match poems rhythm (the scoring is instant)
            delay(CHECKING_DELAY_MS)

            val score = DicteeScorer.scoreWord(
                referenceWord = word.word,
                childAnswer = input,
                language = getCurrentLanguage(word),
                inputMode = currentState.inputMode,
                accentStrict = isAccentStrict,
            )

            if (!currentState.isReview) {
                dicteeRepository.recordAttempt(sessionProfileId, word.id, score.isCorrect)
            }
            _state.update {
                it.copy(
                    streak = if (score.isCorrect) it.streak + 1 else 0,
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

    /** Guards the one-shot session ending; see [nextWord]. */
    private var isFinishing = false

    private fun nextWord(finishAsPractice: Boolean = false) {
        val currentState = _state.value
        val word = currentState.currentWord ?: return
        val nextIndex = currentState.currentIndex + 1
        // Ignore a second Next tap before an answer (or explicit skip) for the new word.
        if (currentState.sessionResults.size != nextIndex) return
        if (currentState.currentWordFrench) {
            nextSentenceTurns[word.word.normalizedSpelling()] = currentState.sentenceTurn + 1
        }

        recognitionJob?.cancel()
        if (nextIndex >= currentState.words.size) {
            if (currentState.isReview) {
                isFinishing = true
                showSummary(awarded = 0, counted = false)
                return
            }
            if (currentState.homeworkList && !finishAsPractice && !currentState.attemptedEveryWord) {
                // Keep completed answers paired with their words, then present just the
                // skipped ones. A deferral by itself is not a failed spelling attempt.
                val results = currentState.sessionResults
                val (answered, deferred) = results.indices.partition { results[it].childAnswer.isNotBlank() }
                val order = answered + deferred
                val resumed = currentState.copy(
                    words = order.map { currentState.words[it] },
                    sessionResults = answered.map { results[it] },
                    mistakes = order.indices.filter { order[it] in currentState.mistakes },
                    revisitingSkipped = true,
                )
                presentWord(resumed, answered.size)
                return
            }
            // Set synchronously, before the coroutine: the terminal `_state.update`
            // only runs after two suspending repository calls, so a double-tap on
            // the last word would otherwise award the session — and record it
            // against the parent's plan — twice.
            if (isFinishing) return
            val slot = key ?: return
            isFinishing = true
            drafts.clear(slot)
            viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
                withContext(NonCancellable) { finish(currentState, slot) }
                _effects.emit(DicteePracticeEffect.NavigateToResults)
            }
        } else {
            presentWord(currentState, nextIndex)
        }
    }

    private fun presentWord(
        current: DicteePracticeState,
        index: Int,
    ) {
        val word = current.words[index]
        val next = current.copy(
            currentIndex = index,
            sentenceTurn = nextSentenceTurns[word.word.normalizedSpelling()] ?: word.attempts,
            currentWordFrench = isHomeworkLanguage(getCurrentLanguage(word)),
            userInput = "",
            feedback = null,
            retriedCurrentWord = index in current.mistakes,
            hintVisible = false,
            recognizedText = null,
            recognitionPending = false,
            recognitionErrorResId = null,
            isPlaying = false,
            hasListenedAtLeastOnce = false,
            speechUnavailable = false,
            replayCount = 0,
            sessionState = DicteeSessionState.IDLE,
            letterTiles = emptyList(),
            answerSlots = emptyList(),
        )
        _state.value = if (next.inputMode == InputMode.LETTER_TILES) setupLetterTiles(next) else next
    }

    private suspend fun finish(
        currentState: DicteePracticeState,
        slot: PracticeKey,
    ) {
        val attempted = currentState.sessionResults.count { it.childAnswer.isNotBlank() }
        if (attempted == 0) {
            showSummary(awarded = 0, counted = false)
            return
        }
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
            attempted = attempted,
            review = currentState.words.filterIndexed { index, _ ->
                index in currentState.mistakes || currentState.sessionResults[index].childAnswer.isBlank()
            }.filter { isHomeworkLanguage(getCurrentLanguage(it)) }
                .map { it.word },
            eligible = currentState.attemptedEveryWord && currentState.homeworkList && slot.day == drafts.today(),
        )

        showSummary(awarded, counted)
    }

    private fun showSummary(
        awarded: Int,
        counted: Boolean,
    ) {
        _state.update {
            it.copy(
                currentIndex = it.words.size,
                homeworkCredit = counted,
                feedback = null,
                retriedCurrentWord = false,
                sessionState = DicteeSessionState.IDLE,
                sessionScore = awarded,
            )
        }
    }

    private fun retryWord() {
        if (isFinishing || _state.value.feedback?.isCorrect != false) return
        _state.update {
            var newState = it.copy(
                userInput = "",
                feedback = null,
                hintVisible = false,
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
        playCurrentWord(if (isSlowReadAloud) TtsManager.SPEED_SLOW else TtsManager.SPEED_NORMAL)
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
                streak = 0,
            )
        }
        nextWord(finishAsPractice = current.mayFinishAsPractice)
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
