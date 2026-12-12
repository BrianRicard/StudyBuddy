package com.studybuddy.feature.reading.home

import app.cash.turbine.test
import com.studybuddy.core.domain.model.ReadingPassage
import com.studybuddy.core.domain.model.ReadingTheme
import com.studybuddy.core.domain.repository.ReadingRepository
import com.studybuddy.core.domain.repository.SettingsRepository
import com.studybuddy.core.domain.repository.StudyActivity
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ReadingHomeViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val settings: SettingsRepository = mockk()
    private val language = MutableStateFlow("en")
    private val readingRepository: ReadingRepository = mockk()

    private val testPassages = listOf(
        ReadingPassage(
            id = "p1",
            language = "EN",
            tier = 1,
            theme = ReadingTheme.ANIMALS,
            title = "Test Passage 1",
            passage = "Test content",
            wordCount = 50,
            source = "test",
            sourceAttribution = null,
            questions = emptyList(),
        ),
        ReadingPassage(
            id = "p2",
            language = "EN",
            tier = 2,
            theme = ReadingTheme.ADVENTURE,
            title = "Test Passage 2",
            passage = "Test content 2",
            wordCount = 80,
            source = "test",
            sourceAttribution = null,
            questions = emptyList(),
        ),
    )

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        every { settings.getStudyLanguage(StudyActivity.READING) } returns language
        coEvery { settings.setStudyLanguage(StudyActivity.READING, any()) } coAnswers {
            language.value = secondArg()
        }
        coEvery { readingRepository.loadContentIfNeeded(any()) } returns Unit
        every { readingRepository.getPassagesByLanguage("EN") } returns flowOf(testPassages)
        coEvery { readingRepository.isNextTierUnlocked(2, "EN") } returns false
        coEvery { readingRepository.isNextTierUnlocked(3, "EN") } returns false
        coEvery { readingRepository.isNextTierUnlocked(4, "EN") } returns false
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel() = ReadingHomeViewModel(readingRepository, settings)

    @Test
    fun `init loads content and sets passages`() = runTest {
        val vm = createViewModel()
        advanceUntilIdle()

        val state = vm.state.value
        assertFalse(state.isLoading)
        assertEquals(2, state.passages.size)
        coVerify { readingRepository.loadContentIfNeeded("EN") }
    }

    @Test
    fun `tier 1 passages are unlocked by default`() = runTest {
        val vm = createViewModel()
        advanceUntilIdle()

        val tier1 = vm.state.value.passages.first { it.tier == 1 }
        assertFalse(tier1.isLocked)
    }

    @Test
    fun `tier 2 passages are locked when tier not unlocked`() = runTest {
        val vm = createViewModel()
        advanceUntilIdle()

        val tier2 = vm.state.value.passages.first { it.tier == 2 }
        assertTrue(tier2.isLocked)
    }

    @Test
    fun `tier 2 passages are unlocked when criteria met`() = runTest {
        coEvery { readingRepository.isNextTierUnlocked(2, "EN") } returns true

        val vm = createViewModel()
        advanceUntilIdle()

        val tier2 = vm.state.value.passages.first { it.tier == 2 }
        assertFalse(tier2.isLocked)
    }

    @Test
    fun `selecting language reloads content`() = runTest {
        val frPassages = listOf(
            testPassages[0].copy(id = "fr1", language = "FR", title = "Passage FR"),
        )
        every { readingRepository.getPassagesByLanguage("FR") } returns flowOf(frPassages)
        coEvery { readingRepository.isNextTierUnlocked(any(), "FR") } returns false

        val vm = createViewModel()
        advanceUntilIdle()

        vm.onIntent(ReadingHomeIntent.SelectLanguage("FR"))
        advanceUntilIdle()

        coVerify { settings.setStudyLanguage(StudyActivity.READING, "fr") }
        assertEquals("FR", vm.state.value.selectedLanguage)
        assertEquals(1, vm.state.value.passages.size)
        assertEquals("Passage FR", vm.state.value.passages[0].title)
    }

    @Test
    fun `open passage emits navigation effect`() = runTest {
        val vm = createViewModel()
        advanceUntilIdle()

        vm.effects.test {
            vm.onIntent(ReadingHomeIntent.OpenPassage("p1"))
            val effect = awaitItem()
            assertTrue(effect is ReadingHomeEffect.NavigateToPassage)
            assertEquals("p1", (effect as ReadingHomeEffect.NavigateToPassage).passageId)
        }
    }

    @Test
    fun `saving scanned passage persists as USER_SCAN and navigates immediately`() = runTest {
        coEvery { readingRepository.saveCustomPassage(any()) } returns Unit
        val vm = createViewModel()
        advanceUntilIdle()

        vm.effects.test {
            vm.onIntent(
                ReadingHomeIntent.SaveScannedPassage(
                    title = "Book Page 7",
                    language = "EN",
                    body = "A curious otter swam across the stream.",
                ),
            )
            val effect = awaitItem() as ReadingHomeEffect.NavigateToPassage
            assertTrue(effect.passageId.startsWith("scan_"))
        }

        coVerify(exactly = 1) {
            readingRepository.saveCustomPassage(
                match {
                    it.isUserScanned &&
                        it.title == "Book Page 7" &&
                        it.language == "EN" &&
                        it.wordCount == 7
                },
            )
        }
    }

    @Test
    fun `my scans filter shows only scanned passages and scanned passages are never locked`() = runTest {
        val scanned = testPassages[1].copy(
            id = "scan_1",
            tier = 4,
            source = ReadingPassage.SOURCE_USER_SCAN,
            title = "My Homework Sheet",
        )
        every { readingRepository.getPassagesByLanguage("EN") } returns flowOf(testPassages + scanned)

        val vm = createViewModel()
        advanceUntilIdle()

        val loadedScanned = vm.state.value.passages.first { it.id == "scan_1" }
        assertFalse(loadedScanned.isLocked)
        assertEquals(1, vm.state.value.scannedCount)

        vm.onIntent(ReadingHomeIntent.SelectMyScans)
        assertEquals(1, vm.state.value.visiblePassages.size)
        assertEquals("scan_1", vm.state.value.visiblePassages.first().id)

        coEvery { readingRepository.deleteCustomPassage("scan_1") } returns Unit
        vm.onIntent(ReadingHomeIntent.DeleteScannedPassage("scan_1"))
        advanceUntilIdle()
        coVerify(exactly = 1) { readingRepository.deleteCustomPassage("scan_1") }
    }

    @Test
    fun `French Canadian settings open French passages without loading English`() = runTest {
        language.value = "fr-CA"
        every { readingRepository.getPassagesByLanguage("FR") } returns flowOf(emptyList())
        coEvery { readingRepository.isNextTierUnlocked(any(), "FR") } returns false
        val vm = createViewModel()
        advanceUntilIdle()

        assertEquals("FR", vm.state.value.selectedLanguage)
        coVerify(exactly = 0) { readingRepository.loadContentIfNeeded("EN") }
        coVerify { readingRepository.loadContentIfNeeded("FR") }
    }
}
