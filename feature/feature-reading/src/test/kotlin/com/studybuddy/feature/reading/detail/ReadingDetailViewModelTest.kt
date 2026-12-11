package com.studybuddy.feature.reading.detail

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.studybuddy.core.domain.model.LearningMode
import com.studybuddy.core.domain.model.PointSource
import com.studybuddy.core.domain.model.ReadingDictionaryEntry
import com.studybuddy.core.domain.model.ReadingPassage
import com.studybuddy.core.domain.model.ReadingTheme
import com.studybuddy.core.domain.repository.ReadingRepository
import com.studybuddy.core.domain.repository.SettingsRepository
import com.studybuddy.core.domain.usecase.plan.RecordSessionUseCase
import com.studybuddy.shared.points.AwardPointsUseCase
import com.studybuddy.shared.tts.TtsManager
import com.studybuddy.shared.tts.TtsState
import com.studybuddy.shared.whisper.AudioRecorder
import com.studybuddy.shared.whisper.ModelDownloadManager
import com.studybuddy.shared.whisper.TranscriptionResult
import com.studybuddy.shared.whisper.WhisperEngine
import com.studybuddy.shared.whisper.WhisperModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ReadingDetailViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val readingRepository: ReadingRepository = mockk()
    private val ttsManager: TtsManager = mockk(relaxed = true)
    private val whisperEngine: WhisperEngine = mockk(relaxed = true)
    private val audioRecorder: AudioRecorder = mockk(relaxed = true)
    private val modelDownloadManager: ModelDownloadManager = mockk(relaxed = true)
    private val settingsRepository: SettingsRepository = mockk(relaxed = true)
    private val awardPointsUseCase: AwardPointsUseCase = mockk(relaxed = true)
    private val recordSessionUseCase: RecordSessionUseCase = mockk(relaxed = true)

    private val samplePassage = ReadingPassage(
        id = "p-1",
        language = "EN",
        tier = 1,
        theme = ReadingTheme.ANIMALS,
        title = "The Clever Fox",
        passage = "The fox ran fast. It found sweet berries.",
        wordCount = 8,
        source = "test",
        sourceAttribution = null,
        questions = emptyList(),
    )

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        coEvery { readingRepository.getPassageById("p-1") } returns samplePassage
        coEvery { readingRepository.saveResult(any()) } returns Unit
        coEvery { readingRepository.getDictionaryEntries("EN") } returns listOf(
            ReadingDictionaryEntry(
                word = "berries",
                language = "EN",
                definition = "Small juicy fruits",
                translations = mapOf("FR" to "baies"),
                passageIds = listOf("p-1"),
            ),
        )
        every { ttsManager.state } returns MutableStateFlow(TtsState.Ready)
        every { settingsRepository.getWhisperModel() } returns MutableStateFlow("")
        every { modelDownloadManager.bestAvailableModel(any()) } returns null
        every { modelDownloadManager.getModelPath(any()) } returns null
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(): ReadingDetailViewModel = ReadingDetailViewModel(
        savedStateHandle = SavedStateHandle(mapOf("passageId" to "p-1")),
        readingRepository = readingRepository,
        ttsManager = ttsManager,
        whisperEngine = whisperEngine,
        audioRecorder = audioRecorder,
        modelDownloadManager = modelDownloadManager,
        settingsRepository = settingsRepository,
        awardPointsUseCase = awardPointsUseCase,
        recordSessionUseCase = recordSessionUseCase,
    )

    @Test
    fun `loads passage and looks up dictionary word ignoring punctuation`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        assertFalse(viewModel.state.value.isLoading)
        assertEquals("The Clever Fox", viewModel.state.value.passage?.title)

        viewModel.onIntent(ReadingDetailIntent.TapWord("berries."))
        val popup = viewModel.state.value.wordPopup
        assertNotNull(popup)
        assertEquals("berries", popup?.word)
        assertEquals("Small juicy fruits", popup?.entry?.definition)
    }

    @Test
    fun `tapping any non-dictionary word still opens word helper popup`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onIntent(ReadingDetailIntent.TapWord("elephant!"))
        val popup = viewModel.state.value.wordPopup
        assertNotNull(popup)
        assertEquals("elephant", popup?.word)
        assertNull(popup?.entry)
    }

    @Test
    fun `finishing custom scanned reading awards stars and records session once then navigates back`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.effects.test {
            viewModel.onIntent(ReadingDetailIntent.FinishCustomReading)
            advanceUntilIdle()
            val snackbar = awaitItem()
            assertTrue(snackbar is ReadingDetailEffect.ShowSnackbar)
            assertTrue(viewModel.state.value.customReadingCompleted)

            // Second tap navigates back without awarding points again
            viewModel.onIntent(ReadingDetailIntent.FinishCustomReading)
            val back = awaitItem()
            assertTrue(back is ReadingDetailEffect.NavigateBack)
        }

        coVerify(exactly = 1) { readingRepository.saveResult(any()) }
        coVerify(exactly = 1) {
            awardPointsUseCase(
                profileId = any(),
                basePoints = 10,
                streak = 0,
                source = PointSource.READING,
                reason = any(),
            )
        }
        coVerify(exactly = 1) { recordSessionUseCase(profileId = any(), mode = LearningMode.READING) }
    }

    @Test
    fun `start fluency recording without model directs user to settings`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.effects.test {
            viewModel.onIntent(ReadingDetailIntent.StartFluencyRecording)
            val snackbar = awaitItem()
            val nav = awaitItem()
            assertTrue(snackbar is ReadingDetailEffect.ShowSnackbar)
            assertTrue(nav is ReadingDetailEffect.NavigateToSettings)
        }
    }

    @Test
    fun `start fluency recording with model requests permission when missing`() = runTest {
        every { modelDownloadManager.bestAvailableModel(any()) } returns WhisperModel.TINY
        every { modelDownloadManager.getModelPath(WhisperModel.TINY) } returns "/models/tiny.bin"
        coEvery { whisperEngine.initialize("/models/tiny.bin") } returns Result.success(Unit)

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertTrue(viewModel.state.value.isWhisperModelReady)

        viewModel.effects.test {
            viewModel.onIntent(ReadingDetailIntent.StartFluencyRecording)
            val effect = awaitItem()
            assertTrue(effect is ReadingDetailEffect.RequestAudioPermission)
        }
    }

    @Test
    fun `fluency recording scores transcription and awards bonus points once`() = runTest {
        every { modelDownloadManager.bestAvailableModel(any()) } returns WhisperModel.TINY
        every { modelDownloadManager.getModelPath(WhisperModel.TINY) } returns "/models/tiny.bin"
        coEvery { whisperEngine.initialize("/models/tiny.bin") } returns Result.success(Unit)
        every { audioRecorder.stopRecording() } returns FloatArray(AudioRecorder.SAMPLE_RATE * 4)
        coEvery {
            whisperEngine.transcribe(any(), eq("en"), any())
        } returns Result.success(
            TranscriptionResult(text = "The fox ran fast it found sweet berries"),
        )

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onIntent(ReadingDetailIntent.AudioPermissionResult(granted = true))
        assertEquals(FluencyRecordingState.RECORDING, viewModel.state.value.fluencyState)

        viewModel.onIntent(ReadingDetailIntent.StopFluencyRecording)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(FluencyRecordingState.SCORED, state.fluencyState)
        assertEquals(100, state.fluencyReport?.accuracyPct)
        assertEquals(5, state.fluencyReport?.starRating)
        assertTrue(state.fluencyBonusAwarded)
        coVerify(exactly = 1) {
            awardPointsUseCase(
                profileId = any(),
                basePoints = 20,
                streak = 0,
                source = PointSource.READING,
                reason = any(),
            )
        }

        // Second fluency practice on the same passage does not double-award points
        viewModel.onIntent(ReadingDetailIntent.ResetFluency)
        assertNull(viewModel.state.value.fluencyReport)
        viewModel.onIntent(ReadingDetailIntent.StartFluencyRecording)
        viewModel.onIntent(ReadingDetailIntent.StopFluencyRecording)
        advanceUntilIdle()

        coVerify(exactly = 1) {
            awardPointsUseCase(any(), any(), any(), any(), any())
        }
    }
}
