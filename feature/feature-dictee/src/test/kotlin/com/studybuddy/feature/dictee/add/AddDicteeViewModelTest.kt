package com.studybuddy.feature.dictee.add

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.studybuddy.core.domain.model.DicteeList
import com.studybuddy.core.domain.model.DicteeWord
import com.studybuddy.core.domain.repository.DicteeRepository
import com.studybuddy.core.domain.usecase.plan.RecordSessionUseCase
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
import kotlinx.datetime.Instant
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AddDicteeViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val dicteeRepository: DicteeRepository = mockk(relaxed = true)

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `a parent assigning an open list prevents saving removed words and deleting the list`() = runTest {
        val now = Instant.fromEpochMilliseconds(0)
        val list = DicteeList("a", "default", "Homework", "fr", createdAt = now, updatedAt = now)
        val assigned = MutableStateFlow(emptySet<String>())
        val sessions = mockk<RecordSessionUseCase>()
        every { sessions.assignedLists("default") } returns assigned
        every { dicteeRepository.getList("a") } returns flowOf(list)
        every { dicteeRepository.getWordsForList("a") } returns
            flowOf(listOf(DicteeWord("1", "a", "chat"), DicteeWord("2", "a", "lune")))
        val vm = AddDicteeViewModel(SavedStateHandle(mapOf("setId" to "a")), dicteeRepository, sessions)
        advanceUntilIdle()
        assertEquals(2, vm.state.value.words.size)
        assigned.value = setOf("a")
        vm.onIntent(AddDicteeIntent.RemoveWord("1"))
        vm.onIntent(AddDicteeIntent.Save)
        advanceUntilIdle()
        vm.onIntent(AddDicteeIntent.DeleteList)
        advanceUntilIdle()
        coVerify(exactly = 0) { dicteeRepository.deleteList(any()) }
        coVerify(exactly = 0) { dicteeRepository.updateList(any()) }
        coVerify(exactly = 0) { dicteeRepository.deleteWord(any()) }
    }

    @Test
    fun `addScannedWords merges new words and deduplicates case-insensitively`() = runTest {
        val viewModel = AddDicteeViewModel(
            savedStateHandle = SavedStateHandle(),
            dicteeRepository = dicteeRepository,
            sessions = mockk(),
        )

        viewModel.onIntent(AddDicteeIntent.UpdateWordInput("l'école"))
        viewModel.onIntent(AddDicteeIntent.AddWord)
        viewModel.onIntent(AddDicteeIntent.UpdateWordInput("au rev"))

        viewModel.effects.test {
            viewModel.onIntent(
                AddDicteeIntent.AddScannedWords(
                    listOf("L'ÉCOLE", "L’E\u0301COLE", "fenêtre", "arc-en-ciel", "FENÊTRE", "  "),
                ),
            )
            advanceUntilIdle()

            val effect = awaitItem()
            assertTrue(effect is AddDicteeEffect.ShowSnackbar)
            assertEquals(2, (effect as AddDicteeEffect.ShowSnackbar).formatArg)
        }

        assertEquals("au rev", viewModel.state.value.currentWordInput)
        assertEquals(
            listOf("l'école", "fenêtre", "arc-en-ciel"),
            viewModel.state.value.words.map { it.word },
        )
    }
}
