package com.studybuddy.feature.reading.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studybuddy.core.common.locale.SupportedLocale
import com.studybuddy.core.domain.model.ReadingPassage
import com.studybuddy.core.domain.model.ReadingTheme
import com.studybuddy.core.domain.repository.ReadingRepository
import com.studybuddy.core.domain.repository.SettingsRepository
import com.studybuddy.core.domain.repository.StudyActivity
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ReadingHomeState(
    val passages: List<ReadingPassage> = emptyList(),
    val selectedLanguage: String = "EN",
    val selectedTier: Int? = null,
    val filterScannedOnly: Boolean = false,
    val isLoading: Boolean = true,
    val unlockedTiers: Set<Int> = setOf(1),
) {
    val scannedCount: Int
        get() = passages.count { it.isUserScanned }

    val visiblePassages: List<ReadingPassage>
        get() = when {
            filterScannedOnly -> passages.filter { it.isUserScanned }
            selectedTier == null -> passages.sortedByDescending { it.isUserScanned }
            else -> passages.filter { !it.isUserScanned && it.tier == selectedTier }
        }
}

sealed interface ReadingHomeIntent {
    data class SelectLanguage(val language: String) : ReadingHomeIntent
    data class SelectTier(val tier: Int?) : ReadingHomeIntent
    data object SelectMyScans : ReadingHomeIntent
    data class OpenPassage(val passageId: String) : ReadingHomeIntent
    data class SaveScannedPassage(
        val title: String,
        val language: String,
        val body: String,
    ) : ReadingHomeIntent
    data class DeleteScannedPassage(val passageId: String) : ReadingHomeIntent
}

sealed interface ReadingHomeEffect {
    data class NavigateToPassage(val passageId: String) : ReadingHomeEffect
}

@HiltViewModel
class ReadingHomeViewModel @Inject constructor(
    private val readingRepository: ReadingRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(ReadingHomeState())
    val state: StateFlow<ReadingHomeState> = _state.asStateFlow()

    private val _effects = MutableSharedFlow<ReadingHomeEffect>()
    val effects: SharedFlow<ReadingHomeEffect> = _effects.asSharedFlow()

    init {
        viewModelScope.launch {
            settingsRepository.getStudyLanguage(StudyActivity.READING)
                .map { SupportedLocale.fromCode(it).code.uppercase() }
                .distinctUntilChanged()
                .collectLatest { language -> loadLanguageContent(language) }
        }
    }

    fun onIntent(intent: ReadingHomeIntent) {
        when (intent) {
            is ReadingHomeIntent.SelectLanguage -> selectLanguage(intent.language)
            is ReadingHomeIntent.SelectTier -> {
                _state.update { it.copy(selectedTier = intent.tier, filterScannedOnly = false) }
            }
            is ReadingHomeIntent.SelectMyScans -> {
                _state.update { it.copy(selectedTier = null, filterScannedOnly = true) }
            }
            is ReadingHomeIntent.OpenPassage -> {
                viewModelScope.launch {
                    _effects.emit(ReadingHomeEffect.NavigateToPassage(intent.passageId))
                }
            }
            is ReadingHomeIntent.SaveScannedPassage -> saveScannedPassage(
                title = intent.title,
                language = intent.language,
                body = intent.body,
            )
            is ReadingHomeIntent.DeleteScannedPassage -> {
                viewModelScope.launch {
                    readingRepository.deleteCustomPassage(intent.passageId)
                }
            }
        }
    }

    private fun saveScannedPassage(
        title: String,
        language: String,
        body: String,
    ) {
        val cleanBody = body.trim()
        if (cleanBody.isEmpty()) return

        val normalizedLang = SupportedLocale.fromCode(
            language.ifBlank { _state.value.selectedLanguage },
        ).code.uppercase()
        val cleanTitle = title.trim().ifBlank {
            cleanBody.lineSequence().firstOrNull()?.take(MAX_FALLBACK_TITLE_CHARS)?.trim().orEmpty()
                .ifBlank { DEFAULT_SCANNED_TITLE }
        }
        val wordCount = cleanBody.split(Regex("\\s+")).count { token -> token.any { it.isLetterOrDigit() } }
        val passage = ReadingPassage(
            id = "scan_${UUID.randomUUID()}",
            language = normalizedLang,
            tier = 1,
            theme = ReadingTheme.SCHOOL,
            title = cleanTitle,
            passage = cleanBody,
            wordCount = wordCount,
            source = ReadingPassage.SOURCE_USER_SCAN,
            sourceAttribution = null,
            questions = emptyList(),
            isLocked = false,
        )

        viewModelScope.launch {
            readingRepository.saveCustomPassage(passage)
            if (normalizedLang != _state.value.selectedLanguage) {
                selectLanguage(normalizedLang)
            }
            _effects.emit(ReadingHomeEffect.NavigateToPassage(passage.id))
        }
    }

    private fun selectLanguage(language: String) {
        viewModelScope.launch {
            settingsRepository.setStudyLanguage(StudyActivity.READING, SupportedLocale.fromCode(language).code)
        }
    }

    private suspend fun loadLanguageContent(language: String) {
        _state.update { it.copy(selectedLanguage = language, passages = emptyList(), isLoading = true) }
        readingRepository.loadContentIfNeeded(language)
        val unlockedTiers = calculateUnlockedTiers(language)
        _state.update { it.copy(unlockedTiers = unlockedTiers) }

        readingRepository.getPassagesByLanguage(language).collect { passages ->
            val withLocks = passages.map { passage ->
                val locked = !passage.isUserScanned && passage.tier !in unlockedTiers
                passage.copy(isLocked = locked)
            }
            _state.update { it.copy(passages = withLocks, isLoading = false) }
        }
    }

    private suspend fun calculateUnlockedTiers(language: String): Set<Int> {
        val unlocked = mutableSetOf(1)
        for (tier in 2..4) {
            if (readingRepository.isNextTierUnlocked(tier, language)) {
                unlocked.add(tier)
            } else {
                break
            }
        }
        return unlocked
    }

    companion object {
        private const val MAX_FALLBACK_TITLE_CHARS = 36
        private const val DEFAULT_SCANNED_TITLE = "Scanned Page"
    }
}
