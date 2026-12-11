package com.studybuddy.feature.reading.detail

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studybuddy.core.domain.model.LearningMode
import com.studybuddy.core.domain.model.PointSource
import com.studybuddy.core.domain.model.ReadingDictionaryEntry
import com.studybuddy.core.domain.model.ReadingPassage
import com.studybuddy.core.domain.model.ReadingResult
import com.studybuddy.core.domain.repository.ReadingRepository
import com.studybuddy.core.domain.repository.SettingsRepository
import com.studybuddy.core.domain.usecase.plan.RecordSessionUseCase
import com.studybuddy.feature.reading.R
import com.studybuddy.shared.points.AwardPointsUseCase
import com.studybuddy.shared.tts.TtsManager
import com.studybuddy.shared.tts.TtsState
import com.studybuddy.shared.whisper.AudioRecorder
import com.studybuddy.shared.whisper.ModelDownloadManager
import com.studybuddy.shared.whisper.WhisperEngine
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * State machine for the offline read-aloud fluency coach.
 */
enum class FluencyRecordingState {
    IDLE,
    RECORDING,
    PROCESSING,
    SCORED,
}

data class ReadingDetailState(
    val passage: ReadingPassage? = null,
    val isLoading: Boolean = true,
    val isReadingAloud: Boolean = false,
    val currentHighlightSentence: Int = -1,
    val wordPopup: WordPopupData? = null,
    val readingStartTime: Long = 0L,
    val fluencyState: FluencyRecordingState = FluencyRecordingState.IDLE,
    val currentAmplitude: Float = 0f,
    val isWhisperModelReady: Boolean = false,
    val hasAudioPermission: Boolean = false,
    val fluencyReport: FluencyReport? = null,
    val fluencyBonusAwarded: Boolean = false,
    val customReadingCompleted: Boolean = false,
)

data class WordPopupData(
    val word: String,
    val entry: ReadingDictionaryEntry?,
)

sealed interface ReadingDetailIntent {
    data class StartReadAloud(val speechRate: Float = 1.0f) : ReadingDetailIntent
    data object StopReadAloud : ReadingDetailIntent
    data class TapWord(val word: String) : ReadingDetailIntent
    data object DismissWordPopup : ReadingDetailIntent
    data object ReadyForQuestions : ReadingDetailIntent
    data object FinishCustomReading : ReadingDetailIntent
    data class SpeakWord(val word: String, val speechRate: Float = 1.0f) : ReadingDetailIntent
    data object StartFluencyRecording : ReadingDetailIntent
    data object StopFluencyRecording : ReadingDetailIntent
    data class AudioPermissionResult(val granted: Boolean) : ReadingDetailIntent
    data object ResetFluency : ReadingDetailIntent
}

sealed interface ReadingDetailEffect {
    data class NavigateToQuestions(val passageId: String, val readingTimeMs: Long) :
        ReadingDetailEffect
    data object NavigateBack : ReadingDetailEffect
    data object RequestAudioPermission : ReadingDetailEffect
    data object NavigateToSettings : ReadingDetailEffect
    data class ShowSnackbar(@StringRes val messageResId: Int) : ReadingDetailEffect
}

@HiltViewModel
class ReadingDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val readingRepository: ReadingRepository,
    private val ttsManager: TtsManager,
    private val whisperEngine: WhisperEngine,
    private val audioRecorder: AudioRecorder,
    private val modelDownloadManager: ModelDownloadManager,
    private val settingsRepository: SettingsRepository,
    private val awardPointsUseCase: AwardPointsUseCase,
    private val recordSessionUseCase: RecordSessionUseCase,
    private val activeProfile: com.studybuddy.core.domain.repository.ActiveProfileProvider =
        com.studybuddy.core.domain.repository.ActiveProfileProvider.Default,
) : ViewModel() {

    private val passageId: String = checkNotNull(savedStateHandle["passageId"])

    private val _state = MutableStateFlow(ReadingDetailState())
    val state: StateFlow<ReadingDetailState> = _state.asStateFlow()

    private val _effects = MutableSharedFlow<ReadingDetailEffect>()
    val effects: SharedFlow<ReadingDetailEffect> = _effects.asSharedFlow()

    private var dictionary: List<ReadingDictionaryEntry> = emptyList()
    private var readAloudJob: Job? = null
    private var recordingJob: Job? = null
    private var amplitudeJob: Job? = null

    init {
        loadPassage()
        checkWhisperAvailability()
    }

    fun onIntent(intent: ReadingDetailIntent) {
        when (intent) {
            is ReadingDetailIntent.StartReadAloud -> startReadAloud(intent.speechRate)
            is ReadingDetailIntent.StopReadAloud -> stopReadAloud()
            is ReadingDetailIntent.TapWord -> showWordPopup(intent.word)
            is ReadingDetailIntent.DismissWordPopup -> _state.update { it.copy(wordPopup = null) }
            is ReadingDetailIntent.ReadyForQuestions -> navigateToQuestions()
            is ReadingDetailIntent.FinishCustomReading -> finishCustomReading()
            is ReadingDetailIntent.SpeakWord -> speakWord(intent.word, intent.speechRate)
            is ReadingDetailIntent.StartFluencyRecording -> startFluencyRecording()
            is ReadingDetailIntent.StopFluencyRecording -> stopFluencyRecording()
            is ReadingDetailIntent.AudioPermissionResult -> onAudioPermissionResult(intent.granted)
            is ReadingDetailIntent.ResetFluency -> resetFluency()
        }
    }

    private fun loadPassage() {
        viewModelScope.launch {
            val passage = readingRepository.getPassageById(passageId)
            if (passage != null) {
                dictionary = readingRepository.getDictionaryEntries(passage.language)
                _state.update {
                    it.copy(
                        passage = passage,
                        isLoading = false,
                        readingStartTime = System.currentTimeMillis(),
                    )
                }
            }
        }
    }

    private fun checkWhisperAvailability() {
        viewModelScope.launch {
            val preferredModel = settingsRepository.getWhisperModel().first()
            val model = modelDownloadManager.bestAvailableModel(preferredModel)
            val modelPath = model?.let { modelDownloadManager.getModelPath(it) }
            if (modelPath != null) {
                whisperEngine.initialize(modelPath).onSuccess {
                    _state.update { it.copy(isWhisperModelReady = true) }
                }
            }
        }
    }

    private fun startReadAloud(speechRate: Float = 1.0f) {
        val passage = _state.value.passage ?: return
        if (_state.value.fluencyState == FluencyRecordingState.RECORDING) return
        val locale = localeForLanguage(passage.language)
        _state.update { it.copy(isReadingAloud = true, currentHighlightSentence = 0) }

        val sentences = splitSentences(passage.passage)
        readAloudJob?.cancel()
        readAloudJob = viewModelScope.launch {
            sentences.forEachIndexed { index, sentence ->
                if (!isActive || !_state.value.isReadingAloud) return@launch
                _state.update { it.copy(currentHighlightSentence = index) }
                ttsManager.speak(sentence, locale, speed = speechRate)
                // Wait for TTS to finish speaking
                ttsManager.state.first { it is TtsState.Ready || it is TtsState.Error }
            }
            if (isActive) {
                _state.update { it.copy(isReadingAloud = false, currentHighlightSentence = -1) }
            }
        }
    }

    private fun stopReadAloud() {
        readAloudJob?.cancel()
        ttsManager.stop()
        _state.update { it.copy(isReadingAloud = false, currentHighlightSentence = -1) }
    }

    private fun showWordPopup(word: String) {
        val cleaned = cleanTapWord(word)
        if (cleaned.isEmpty()) return
        val entry = dictionary.firstOrNull {
            it.word.equals(cleaned, ignoreCase = true)
        }
        _state.update {
            it.copy(wordPopup = WordPopupData(word = cleaned, entry = entry))
        }
    }

    private fun speakWord(
        word: String,
        speechRate: Float = 1.0f,
    ) {
        if (_state.value.fluencyState == FluencyRecordingState.RECORDING) return
        val passage = _state.value.passage ?: return
        val cleaned = cleanTapWord(word)
        if (cleaned.isEmpty()) return
        ttsManager.speak(cleaned, localeForLanguage(passage.language), speed = speechRate)
    }

    private fun startFluencyRecording() {
        if (_state.value.isReadingAloud) {
            stopReadAloud()
        }
        if (!_state.value.isWhisperModelReady) {
            viewModelScope.launch {
                _effects.emit(ReadingDetailEffect.ShowSnackbar(R.string.reading_fluency_setup_hint))
                _effects.emit(ReadingDetailEffect.NavigateToSettings)
            }
            return
        }
        if (!_state.value.hasAudioPermission) {
            viewModelScope.launch {
                _effects.emit(ReadingDetailEffect.RequestAudioPermission)
            }
            return
        }
        beginFluencyRecording()
    }

    private fun onAudioPermissionResult(granted: Boolean) {
        _state.update { it.copy(hasAudioPermission = granted) }
        if (granted && _state.value.isWhisperModelReady) {
            beginFluencyRecording()
        } else if (!granted) {
            viewModelScope.launch {
                _effects.emit(ReadingDetailEffect.ShowSnackbar(R.string.reading_fluency_mic_needed))
            }
        }
    }

    @Suppress("MissingPermission")
    private fun beginFluencyRecording() {
        _state.update {
            it.copy(
                fluencyState = FluencyRecordingState.RECORDING,
                fluencyReport = null,
                currentAmplitude = 0f,
            )
        }
        recordingJob?.cancel()
        recordingJob = viewModelScope.launch {
            audioRecorder.startRecording()
        }
        amplitudeJob?.cancel()
        amplitudeJob = viewModelScope.launch {
            while (isActive && _state.value.fluencyState == FluencyRecordingState.RECORDING) {
                val amp = audioRecorder.getCurrentAmplitude()
                _state.update { it.copy(currentAmplitude = amp) }
                delay(AMPLITUDE_UPDATE_MS)
            }
        }
    }

    private fun stopFluencyRecording() {
        if (_state.value.fluencyState != FluencyRecordingState.RECORDING) return
        val passage = _state.value.passage ?: return

        recordingJob?.cancel()
        amplitudeJob?.cancel()
        val samples = audioRecorder.stopRecording()
        val durationSeconds = samples.size.toFloat() / AudioRecorder.SAMPLE_RATE

        _state.update {
            it.copy(
                fluencyState = FluencyRecordingState.PROCESSING,
                currentAmplitude = 0f,
            )
        }

        viewModelScope.launch {
            val result = whisperEngine.transcribe(
                samples = samples,
                language = passage.language.lowercase(Locale.ROOT),
                initialPrompt = passage.passage,
            )
            result.onSuccess { transcription ->
                val sentences = splitSentences(passage.passage)
                val report = ReadingFluencyScorer.scoreSentences(
                    sentences = sentences,
                    transcribedText = transcription.text,
                    durationSeconds = durationSeconds,
                )
                val shouldAward = !_state.value.fluencyBonusAwarded && report.accuracyPct > 0
                if (shouldAward) {
                    runCatching {
                        awardPointsUseCase(
                            profileId = activeProfile.currentProfileId(),
                            basePoints = report.bonusStars,
                            streak = 0,
                            source = PointSource.READING,
                            reason = "Read-aloud fluency: ${passage.title}",
                        )
                    }
                }
                _state.update {
                    it.copy(
                        fluencyState = FluencyRecordingState.SCORED,
                        fluencyReport = report,
                        fluencyBonusAwarded = it.fluencyBonusAwarded || shouldAward,
                    )
                }
            }.onFailure {
                _state.update { it.copy(fluencyState = FluencyRecordingState.IDLE) }
                _effects.emit(ReadingDetailEffect.ShowSnackbar(R.string.reading_fluency_error))
            }
        }
    }

    private fun resetFluency() {
        recordingJob?.cancel()
        amplitudeJob?.cancel()
        audioRecorder.release()
        _state.update {
            it.copy(
                fluencyState = FluencyRecordingState.IDLE,
                fluencyReport = null,
                currentAmplitude = 0f,
            )
        }
    }

    private fun navigateToQuestions() {
        stopReadAloud()
        if (_state.value.fluencyState == FluencyRecordingState.RECORDING) {
            resetFluency()
        }
        val readingTime = System.currentTimeMillis() - _state.value.readingStartTime
        viewModelScope.launch {
            _effects.emit(ReadingDetailEffect.NavigateToQuestions(passageId, readingTime))
        }
    }

    private fun finishCustomReading() {
        stopReadAloud()
        if (_state.value.fluencyState == FluencyRecordingState.RECORDING) {
            resetFluency()
        }
        val passage = _state.value.passage ?: return
        if (_state.value.customReadingCompleted) {
            viewModelScope.launch {
                _effects.emit(ReadingDetailEffect.NavigateBack)
            }
            return
        }

        val readingTime = (System.currentTimeMillis() - _state.value.readingStartTime).coerceAtLeast(0L)
        viewModelScope.launch {
            val activeId = activeProfile.currentProfileId()
            runCatching {
                readingRepository.saveResult(
                    ReadingResult(
                        passageId = passage.id,
                        score = 1,
                        totalQuestions = 1,
                        pointsEarned = CUSTOM_READING_STARS,
                        readingTimeMs = readingTime,
                        questionsTimeMs = 0L,
                        completedAt = System.currentTimeMillis(),
                        allCorrectFirstTry = true,
                    ),
                )
                awardPointsUseCase(
                    profileId = activeId,
                    basePoints = CUSTOM_READING_STARS,
                    streak = 0,
                    source = PointSource.READING,
                    reason = "Reading: ${passage.title}",
                )
                recordSessionUseCase(profileId = activeId, mode = LearningMode.READING)
            }
            _state.update { it.copy(customReadingCompleted = true) }
            _effects.emit(ReadingDetailEffect.ShowSnackbar(R.string.reading_finish_custom_awarded))
        }
    }

    private fun localeForLanguage(language: String): Locale = when (language.uppercase(Locale.ROOT)) {
        "FR" -> Locale.FRENCH
        "DE" -> Locale.GERMAN
        else -> Locale.ENGLISH
    }

    private fun cleanTapWord(word: String): String = word.trim().trim { !it.isLetterOrDigit() }

    override fun onCleared() {
        super.onCleared()
        readAloudJob?.cancel()
        recordingJob?.cancel()
        amplitudeJob?.cancel()
        ttsManager.stop()
        audioRecorder.release()
        whisperEngine.release()
    }

    companion object {
        private const val AMPLITUDE_UPDATE_MS = 100L
        private const val CUSTOM_READING_STARS = 10

        fun splitSentences(text: String): List<String> {
            return text.split(Regex("(?<=[.!?])\\s+"))
                .map { it.trim() }
                .filter { it.isNotEmpty() }
        }
    }
}
