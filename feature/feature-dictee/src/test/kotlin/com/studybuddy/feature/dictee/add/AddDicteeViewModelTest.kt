package com.studybuddy.feature.dictee.add

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.studybuddy.core.domain.repository.DicteeRepository
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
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
    fun `addScannedWords merges new words and deduplicates case-insensitively`() = runTest {
        val viewModel = AddDicteeViewModel(
            savedStateHandle = SavedStateHandle(),
            dicteeRepository = dicteeRepository,
        )

        viewModel.onIntent(AddDicteeIntent.UpdateWordInput("l'école"))
        viewModel.onIntent(AddDicteeIntent.AddWord)

        viewModel.effects.test {
            viewModel.onIntent(
                AddDicteeIntent.AddScannedWords(
                    listOf("L'ÉCOLE", "fenêtre", "arc-en-ciel", "FENÊTRE"),
                ),
            )
            advanceUntilIdle()

            val effect = awaitItem()
            assertTrue(effect is AddDicteeEffect.ShowSnackbar)
            assertEquals(2, (effect as AddDicteeEffect.ShowSnackbar).formatArg)
        }

        assertEquals(
            listOf("l'école", "fenêtre", "arc-en-ciel"),
            viewModel.state.value.words.map { it.word },
        )
    }
}
