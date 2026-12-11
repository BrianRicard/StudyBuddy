package com.studybuddy.core.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.studybuddy.core.common.constants.AppConstants
import com.studybuddy.core.common.constants.PointValues
import com.studybuddy.core.domain.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

@Singleton
class DataStoreSettingsRepository @Inject constructor(@ApplicationContext private val context: Context) :
    SettingsRepository {

    private object Keys {
        val APP_LOCALE = stringPreferencesKey("app_locale")
        val ACCENT_STRICT = booleanPreferencesKey("accent_strict")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val DAILY_GOAL = intPreferencesKey("daily_goal")
        val SELECTED_THEME = stringPreferencesKey("selected_theme")
        val SELECTED_EFFECT = stringPreferencesKey("selected_effect")
        val SELECTED_SOUND = stringPreferencesKey("selected_sound")
        val ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")
        val PARENT_PIN_HASH = intPreferencesKey("parent_pin_hash")
        val DICTEE_SEEDED = booleanPreferencesKey("dictee_seeded")
        val WHISPER_MODEL = stringPreferencesKey("whisper_model")
        val PLAN_COMPLETION_BONUS = intPreferencesKey("plan_completion_bonus")
        val DYSLEXIA_MODE = booleanPreferencesKey("dyslexia_mode")
        val READING_OVERLAY_TINT = stringPreferencesKey("reading_overlay_tint")
        val READING_RULER = booleanPreferencesKey("reading_ruler")
        val SYLLABLE_HIGHLIGHT = booleanPreferencesKey("syllable_highlight")
        val SLOW_READ_ALOUD = booleanPreferencesKey("slow_read_aloud")
        val DYSGRAPHIA_MODE = booleanPreferencesKey("dysgraphia_mode")
        val LAST_BACKUP_TIMESTAMP = stringPreferencesKey("last_backup_timestamp")
        val AUTO_BACKUP_ENABLED = booleanPreferencesKey("auto_backup_enabled")
        val AUTO_BACKUP_FREQUENCY = stringPreferencesKey("auto_backup_frequency")
        val STREAK_FREEZE_COUNT = intPreferencesKey("streak_freeze_count")
        val LAST_FREEZE_USED_DATE = stringPreferencesKey("last_freeze_used_date")
        val WEEKLY_CHEST_CLAIMED_WEEK = stringPreferencesKey("weekly_chest_claimed_week")
        val PARENT_GOALS_JSON = stringPreferencesKey("parent_goals_json")
        val ACTIVE_PROFILE_ID = stringPreferencesKey("active_profile_id")
    }

    override fun getAppLocale(): Flow<String> = context.dataStore.data.map { it[Keys.APP_LOCALE] ?: "en" }

    override suspend fun setAppLocale(locale: String) {
        context.dataStore.edit { it[Keys.APP_LOCALE] = locale }
    }

    override fun isAccentStrict(): Flow<Boolean> = context.dataStore.data.map { it[Keys.ACCENT_STRICT] ?: false }

    override suspend fun setAccentStrict(strict: Boolean) {
        context.dataStore.edit { it[Keys.ACCENT_STRICT] = strict }
    }

    override fun isSoundEnabled(): Flow<Boolean> = context.dataStore.data.map { it[Keys.SOUND_ENABLED] ?: true }

    override suspend fun setSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    override fun getDailyGoal(): Flow<Int> =
        context.dataStore.data.map { it[Keys.DAILY_GOAL] ?: AppConstants.DEFAULT_DAILY_GOAL }

    override suspend fun setDailyGoal(goal: Int) {
        context.dataStore.edit { it[Keys.DAILY_GOAL] = goal }
    }

    override fun getPlanCompletionBonus(): Flow<Int> =
        context.dataStore.data.map { it[Keys.PLAN_COMPLETION_BONUS] ?: PointValues.DEFAULT_PLAN_COMPLETION_BONUS }

    override suspend fun setPlanCompletionBonus(points: Int) {
        context.dataStore.edit {
            it[Keys.PLAN_COMPLETION_BONUS] = points.coerceIn(0, PointValues.MAX_PLAN_COMPLETION_BONUS)
        }
    }

    override fun getSelectedTheme(): Flow<String> = context.dataStore.data.map { it[Keys.SELECTED_THEME] ?: "sunset" }

    override suspend fun setSelectedTheme(themeId: String) {
        context.dataStore.edit { it[Keys.SELECTED_THEME] = themeId }
    }

    override fun getSelectedEffect(): Flow<String> =
        context.dataStore.data.map { it[Keys.SELECTED_EFFECT] ?: "effect_confetti" }

    override suspend fun setSelectedEffect(effectId: String) {
        context.dataStore.edit { it[Keys.SELECTED_EFFECT] = effectId }
    }

    override fun getSelectedSound(): Flow<String> =
        context.dataStore.data.map { it[Keys.SELECTED_SOUND] ?: "sound_chime" }

    override suspend fun setSelectedSound(soundId: String) {
        context.dataStore.edit { it[Keys.SELECTED_SOUND] = soundId }
    }

    override fun isOnboardingComplete(): Flow<Boolean> =
        context.dataStore.data.map { it[Keys.ONBOARDING_COMPLETE] ?: false }

    override suspend fun setOnboardingComplete(complete: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETE] = complete }
    }

    override fun getParentPinHash(): Flow<Int?> = context.dataStore.data.map { it[Keys.PARENT_PIN_HASH] }

    override suspend fun setParentPinHash(hash: Int?) {
        context.dataStore.edit {
            if (hash != null) {
                it[Keys.PARENT_PIN_HASH] = hash
            } else {
                it.remove(Keys.PARENT_PIN_HASH)
            }
        }
    }

    override fun isDicteeSeeded(): Flow<Boolean> = context.dataStore.data.map { it[Keys.DICTEE_SEEDED] ?: false }

    override suspend fun setDicteeSeeded(seeded: Boolean) {
        context.dataStore.edit { it[Keys.DICTEE_SEEDED] = seeded }
    }

    override fun getWhisperModel(): Flow<String> = context.dataStore.data.map { it[Keys.WHISPER_MODEL] ?: "" }

    override suspend fun setWhisperModel(modelFileName: String) {
        context.dataStore.edit { it[Keys.WHISPER_MODEL] = modelFileName }
    }

    override fun isDyslexiaModeEnabled(): Flow<Boolean> = context.dataStore.data.map { it[Keys.DYSLEXIA_MODE] ?: false }

    override suspend fun setDyslexiaModeEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DYSLEXIA_MODE] = enabled }
    }

    override fun getReadingOverlayTint(): Flow<String> =
        context.dataStore.data.map { it[Keys.READING_OVERLAY_TINT] ?: "none" }

    override suspend fun setReadingOverlayTint(tintId: String) {
        context.dataStore.edit { it[Keys.READING_OVERLAY_TINT] = tintId }
    }

    override fun isReadingRulerEnabled(): Flow<Boolean> = context.dataStore.data.map { it[Keys.READING_RULER] ?: false }

    override suspend fun setReadingRulerEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.READING_RULER] = enabled }
    }

    override fun isSyllableHighlightEnabled(): Flow<Boolean> =
        context.dataStore.data.map { it[Keys.SYLLABLE_HIGHLIGHT] ?: false }

    override suspend fun setSyllableHighlightEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SYLLABLE_HIGHLIGHT] = enabled }
    }

    override fun isSlowReadAloudEnabled(): Flow<Boolean> =
        context.dataStore.data.map { it[Keys.SLOW_READ_ALOUD] ?: false }

    override suspend fun setSlowReadAloudEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SLOW_READ_ALOUD] = enabled }
    }

    override fun isDysgraphiaModeEnabled(): Flow<Boolean> =
        context.dataStore.data.map { it[Keys.DYSGRAPHIA_MODE] ?: false }

    override suspend fun setDysgraphiaModeEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DYSGRAPHIA_MODE] = enabled }
    }

    override fun getLastBackupTimestamp(): Flow<String?> = context.dataStore.data.map { it[Keys.LAST_BACKUP_TIMESTAMP] }

    override suspend fun setLastBackupTimestamp(timestamp: String) {
        context.dataStore.edit { it[Keys.LAST_BACKUP_TIMESTAMP] = timestamp }
    }

    override fun isAutoBackupEnabled(): Flow<Boolean> =
        context.dataStore.data.map { it[Keys.AUTO_BACKUP_ENABLED] ?: false }

    override suspend fun setAutoBackupEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_BACKUP_ENABLED] = enabled }
    }

    override fun getAutoBackupFrequency(): Flow<String> =
        context.dataStore.data.map { it[Keys.AUTO_BACKUP_FREQUENCY] ?: "WEEKLY" }

    override suspend fun setAutoBackupFrequency(frequency: String) {
        context.dataStore.edit { it[Keys.AUTO_BACKUP_FREQUENCY] = frequency }
    }

    override fun getStreakFreezeCount(): Flow<Int> = context.dataStore.data.map {
        it[Keys.STREAK_FREEZE_COUNT]
            ?: com.studybuddy.core.domain.model.StreakAndChestEngine.STARTER_STREAK_FREEZES
    }

    override suspend fun setStreakFreezeCount(count: Int) {
        val clamped = count.coerceIn(
            0,
            com.studybuddy.core.domain.model.StreakAndChestEngine.MAX_STREAK_FREEZES,
        )
        context.dataStore.edit { it[Keys.STREAK_FREEZE_COUNT] = clamped }
    }

    override fun getLastFreezeUsedDate(): Flow<String?> = context.dataStore.data.map { it[Keys.LAST_FREEZE_USED_DATE] }

    override suspend fun setLastFreezeUsedDate(date: String?) {
        context.dataStore.edit {
            if (date != null) {
                it[Keys.LAST_FREEZE_USED_DATE] = date
            } else {
                it.remove(Keys.LAST_FREEZE_USED_DATE)
            }
        }
    }

    override fun getWeeklyChestClaimedWeek(): Flow<String?> =
        context.dataStore.data.map { it[Keys.WEEKLY_CHEST_CLAIMED_WEEK] }

    override suspend fun setWeeklyChestClaimedWeek(weekKey: String) {
        context.dataStore.edit { it[Keys.WEEKLY_CHEST_CLAIMED_WEEK] = weekKey }
    }

    override fun getParentGoalsJson(): Flow<String> = context.dataStore.data.map { it[Keys.PARENT_GOALS_JSON] ?: "[]" }

    override suspend fun setParentGoalsJson(json: String) {
        context.dataStore.edit { it[Keys.PARENT_GOALS_JSON] = json }
    }

    override fun getActiveProfileId(): Flow<String> =
        context.dataStore.data.map { it[Keys.ACTIVE_PROFILE_ID] ?: AppConstants.DEFAULT_PROFILE_ID }

    override suspend fun setActiveProfileId(profileId: String) {
        context.dataStore.edit { it[Keys.ACTIVE_PROFILE_ID] = profileId }
    }

    override fun getGrammarProgressJson(profileId: String): Flow<String> {
        val key = stringPreferencesKey("grammar_progress_$profileId")
        return context.dataStore.data.map { it[key] ?: "[]" }
    }

    override suspend fun setGrammarProgressJson(
        profileId: String,
        json: String,
    ) {
        val key = stringPreferencesKey("grammar_progress_$profileId")
        context.dataStore.edit { it[key] = json }
    }

    override fun isDailyReminderEnabled(): Flow<Boolean> =
        context.dataStore.data.map { it[booleanPreferencesKey("daily_reminder_enabled")] ?: false }

    override suspend fun setDailyReminderEnabled(enabled: Boolean) {
        context.dataStore.edit { it[booleanPreferencesKey("daily_reminder_enabled")] = enabled }
    }

    override fun getDailyReminderHour(): Flow<Int> =
        context.dataStore.data.map { it[intPreferencesKey("daily_reminder_hour")] ?: 17 }

    override suspend fun setDailyReminderHour(hour: Int) {
        context.dataStore.edit { it[intPreferencesKey("daily_reminder_hour")] = hour.coerceIn(6, 22) }
    }

    override fun getDailyReminderMinute(): Flow<Int> =
        context.dataStore.data.map { it[intPreferencesKey("daily_reminder_minute")] ?: 0 }

    override suspend fun setDailyReminderMinute(minute: Int) {
        context.dataStore.edit { it[intPreferencesKey("daily_reminder_minute")] = minute.coerceIn(0, 59) }
    }

    override suspend fun clearAll() {
        context.dataStore.edit { it.clear() }
    }

    override suspend fun sync() { /* no-op: cloud migration hook */ }
}
