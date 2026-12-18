package com.studybuddy.core.domain.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

enum class StudyActivity {
    READING,
    POEMS,
}

interface SettingsRepository {
    fun getAppLocale(): Flow<String>
    suspend fun setAppLocale(locale: String)

    /** The active child's language choice for this activity defaults to the app language. */
    fun getStudyLanguage(activity: StudyActivity): Flow<String> = getAppLocale()
    suspend fun setStudyLanguage(
        activity: StudyActivity,
        language: String,
    ) {}

    fun isAccentStrict(): Flow<Boolean>
    suspend fun setAccentStrict(strict: Boolean)
    fun isSoundEnabled(): Flow<Boolean>
    suspend fun setSoundEnabled(enabled: Boolean)
    suspend fun setSoundIfActive(
        profileId: String,
        enabled: Boolean,
    ) {
        if (getActiveProfileId().first() == profileId) setSoundEnabled(enabled)
    }
    fun getDailyGoal(): Flow<Int>
    suspend fun setDailyGoal(goal: Int)
    fun getSelectedTheme(): Flow<String>
    suspend fun setSelectedTheme(themeId: String)
    fun getSelectedEffect(): Flow<String> = kotlinx.coroutines.flow.flowOf("effect_confetti")
    suspend fun setSelectedEffect(effectId: String) {}
    fun getSelectedSound(): Flow<String> = kotlinx.coroutines.flow.flowOf("sound_chime")
    suspend fun setSelectedSound(soundId: String) {}
    fun isOnboardingComplete(): Flow<Boolean>
    suspend fun setOnboardingComplete(complete: Boolean)
    fun getParentPinHash(): Flow<Int?>
    suspend fun setParentPinHash(hash: Int?)
    fun isDicteeSeeded(profileId: String): Flow<Boolean>
    suspend fun setDicteeSeeded(
        profileId: String,
        seeded: Boolean,
    )
    fun getPlanCompletionBonus(): Flow<Int>
    suspend fun setPlanCompletionBonus(points: Int)
    fun getWhisperModel(): Flow<String>
    suspend fun setWhisperModel(modelFileName: String)

    // Dyslexia & Dysgraphia Accessibility Support
    fun isDyslexiaModeEnabled(): Flow<Boolean> = kotlinx.coroutines.flow.flowOf(false)
    suspend fun setDyslexiaModeEnabled(enabled: Boolean) {}
    fun getReadingOverlayTint(): Flow<String> = kotlinx.coroutines.flow.flowOf("none")
    suspend fun setReadingOverlayTint(tintId: String) {}
    fun isReadingRulerEnabled(): Flow<Boolean> = kotlinx.coroutines.flow.flowOf(false)
    suspend fun setReadingRulerEnabled(enabled: Boolean) {}
    fun isSyllableHighlightEnabled(): Flow<Boolean> = kotlinx.coroutines.flow.flowOf(false)
    suspend fun setSyllableHighlightEnabled(enabled: Boolean) {}
    fun isSlowReadAloudEnabled(): Flow<Boolean> = kotlinx.coroutines.flow.flowOf(false)
    suspend fun setSlowReadAloudEnabled(enabled: Boolean) {}
    fun isDysgraphiaModeEnabled(): Flow<Boolean> = kotlinx.coroutines.flow.flowOf(false)
    suspend fun setDysgraphiaModeEnabled(enabled: Boolean) {}

    // Backup metadata & preferences (Issue #112)
    fun getLastBackupTimestamp(): Flow<String?> = kotlinx.coroutines.flow.flowOf(null)
    suspend fun setLastBackupTimestamp(timestamp: String) {}
    fun isAutoBackupEnabled(): Flow<Boolean> = kotlinx.coroutines.flow.flowOf(false)
    suspend fun setAutoBackupEnabled(enabled: Boolean) {}
    fun getAutoBackupFrequency(): Flow<String> = kotlinx.coroutines.flow.flowOf("WEEKLY")
    suspend fun setAutoBackupFrequency(frequency: String) {}

    // Streak Freeze, Weekly Treasure Chest & Real-World Parent Savings Goals
    fun getStreakFreezeCount(): Flow<Int> =
        kotlinx.coroutines.flow.flowOf(com.studybuddy.core.domain.model.StreakAndChestEngine.STARTER_STREAK_FREEZES)
    suspend fun setStreakFreezeCount(count: Int) {}
    fun getLastFreezeUsedDate(): Flow<String?> = kotlinx.coroutines.flow.flowOf(null)
    suspend fun setLastFreezeUsedDate(date: String?) {}
    fun getWeeklyChestClaimedWeek(): Flow<String?> = kotlinx.coroutines.flow.flowOf(null)
    suspend fun setWeeklyChestClaimedWeek(weekKey: String) {}
    fun getParentGoalsJson(): Flow<String> = kotlinx.coroutines.flow.flowOf("[]")
    fun getParentGoalsJson(profileId: String): Flow<String> = getParentGoalsJson()
    suspend fun setParentGoalsJson(json: String) {}

    // Multi-profile sibling support
    fun getActiveProfileId(): Flow<String> =
        kotlinx.coroutines.flow.flowOf(com.studybuddy.core.common.constants.AppConstants.DEFAULT_PROFILE_ID)
    suspend fun setActiveProfileId(profileId: String) {}

    // French Grammar Workshop (per-profile Leitner mastery JSON)
    fun getGrammarProgressJson(profileId: String): Flow<String> = kotlinx.coroutines.flow.flowOf("[]")
    suspend fun setGrammarProgressJson(
        profileId: String,
        json: String,
    ) {}

    // Gentle Daily Study Reminder (parent-configurable local notification)
    fun isDailyReminderEnabled(): Flow<Boolean> = kotlinx.coroutines.flow.flowOf(false)
    suspend fun setDailyReminderEnabled(enabled: Boolean) {}
    fun getDailyReminderHour(): Flow<Int> = kotlinx.coroutines.flow.flowOf(17)
    suspend fun setDailyReminderHour(hour: Int) {}
    fun getDailyReminderMinute(): Flow<Int> = kotlinx.coroutines.flow.flowOf(0)
    suspend fun setDailyReminderMinute(minute: Int) {}

    suspend fun clearAll()
    suspend fun sync()
}
