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
import com.studybuddy.core.domain.model.StreakAndChestEngine
import com.studybuddy.core.domain.repository.SettingsRepository
import com.studybuddy.core.domain.repository.StudyActivity
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// Bump when adding lists, even when filling gaps before the final unit.
// Previous releases stored the last unit number in the same preference.
private const val WORKBOOK_REVISION = "276"

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/**
 * DataStore-backed [SettingsRepository].
 *
 * Device-wide / parent-level preferences (locale, parent PIN, Whisper model, auto-backup,
 * daily reminder, onboarding status) are stored globally.
 *
 * Child-specific preferences (theme, celebration effect, sound, daily goal, accent strictness,
 * Streak Freezes, Weekly Chest, Parent Savings Goals, and Dyslexia/Dysgraphia accessibility
 * settings) are scoped per active child profile ID so siblings sharing a tablet keep fully
 * independent settings. Existing single-profile users on [AppConstants.DEFAULT_PROFILE_ID]
 * automatically fall back to legacy unscoped keys with zero data loss.
 */
@Singleton
class DataStoreSettingsRepository internal constructor(
    private val dataStore: DataStore<Preferences>,
) : SettingsRepository {

    @Inject
    constructor(@ApplicationContext context: Context) : this(context.dataStore)

    private object Keys {
        // Global / parent-level keys
        val APP_LOCALE = stringPreferencesKey("app_locale")
        val ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")
        val PARENT_PIN_HASH = intPreferencesKey("parent_pin_hash")
        val WHISPER_MODEL = stringPreferencesKey("whisper_model")
        val PLAN_COMPLETION_BONUS = intPreferencesKey("plan_completion_bonus")
        val LAST_BACKUP_TIMESTAMP = stringPreferencesKey("last_backup_timestamp")
        val AUTO_BACKUP_ENABLED = booleanPreferencesKey("auto_backup_enabled")
        val AUTO_BACKUP_FREQUENCY = stringPreferencesKey("auto_backup_frequency")
        val ACTIVE_PROFILE_ID = stringPreferencesKey("active_profile_id")
        val DAILY_REMINDER_ENABLED = booleanPreferencesKey("daily_reminder_enabled")
        val DAILY_REMINDER_HOUR = intPreferencesKey("daily_reminder_hour")
        val DAILY_REMINDER_MINUTE = intPreferencesKey("daily_reminder_minute")

        // Legacy unscoped keys (read as fallback only for DEFAULT_PROFILE_ID)
        val ACCENT_STRICT = booleanPreferencesKey("accent_strict")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val DAILY_GOAL = intPreferencesKey("daily_goal")
        val SELECTED_THEME = stringPreferencesKey("selected_theme")
        val SELECTED_EFFECT = stringPreferencesKey("selected_effect")
        val SELECTED_SOUND = stringPreferencesKey("selected_sound")
        val DYSLEXIA_MODE = booleanPreferencesKey("dyslexia_mode")
        val READING_OVERLAY_TINT = stringPreferencesKey("reading_overlay_tint")
        val READING_RULER = booleanPreferencesKey("reading_ruler")
        val SYLLABLE_HIGHLIGHT = booleanPreferencesKey("syllable_highlight")
        val SLOW_READ_ALOUD = booleanPreferencesKey("slow_read_aloud")
        val DYSGRAPHIA_MODE = booleanPreferencesKey("dysgraphia_mode")
        val STREAK_FREEZE_COUNT = intPreferencesKey("streak_freeze_count")
        val LAST_FREEZE_USED_DATE = stringPreferencesKey("last_freeze_used_date")
        val WEEKLY_CHEST_CLAIMED_WEEK = stringPreferencesKey("weekly_chest_claimed_week")
        val PARENT_GOALS_JSON = stringPreferencesKey("parent_goals_json")
    }

    private fun activeId(prefs: Preferences): String = prefs[Keys.ACTIVE_PROFILE_ID] ?: AppConstants.DEFAULT_PROFILE_ID

    private fun scopedStringKey(
        profileId: String,
        name: String,
    ) = stringPreferencesKey("profile_${profileId}_$name")

    private fun scopedBoolKey(
        profileId: String,
        name: String,
    ) = booleanPreferencesKey("profile_${profileId}_$name")

    private fun scopedIntKey(
        profileId: String,
        name: String,
    ) = intPreferencesKey("profile_${profileId}_$name")

    private fun readScopedString(
        prefs: Preferences,
        profileId: String,
        name: String,
        legacyKey: Preferences.Key<String>,
        default: String,
    ): String {
        val scoped = prefs[scopedStringKey(profileId, name)]
        if (scoped != null) return scoped
        return if (profileId == AppConstants.DEFAULT_PROFILE_ID) {
            prefs[legacyKey] ?: default
        } else {
            default
        }
    }

    private fun readScopedNullableString(
        prefs: Preferences,
        profileId: String,
        name: String,
        legacyKey: Preferences.Key<String>,
    ): String? {
        val key = scopedStringKey(profileId, name)
        if (prefs.contains(key)) return prefs[key]
        return if (profileId == AppConstants.DEFAULT_PROFILE_ID) prefs[legacyKey] else null
    }

    private fun readScopedBool(
        prefs: Preferences,
        profileId: String,
        name: String,
        legacyKey: Preferences.Key<Boolean>,
        default: Boolean,
    ): Boolean {
        val scoped = prefs[scopedBoolKey(profileId, name)]
        if (scoped != null) return scoped
        return if (profileId == AppConstants.DEFAULT_PROFILE_ID) {
            prefs[legacyKey] ?: default
        } else {
            default
        }
    }

    private fun readScopedInt(
        prefs: Preferences,
        profileId: String,
        name: String,
        legacyKey: Preferences.Key<Int>,
        default: Int,
    ): Int {
        val scoped = prefs[scopedIntKey(profileId, name)]
        if (scoped != null) return scoped
        return if (profileId == AppConstants.DEFAULT_PROFILE_ID) {
            prefs[legacyKey] ?: default
        } else {
            default
        }
    }

    // region Global settings

    override fun getAppLocale(): Flow<String> = dataStore.data.map { it[Keys.APP_LOCALE] ?: "en" }

    override suspend fun setAppLocale(locale: String) {
        dataStore.edit { it[Keys.APP_LOCALE] = locale }
    }

    override fun getPlanCompletionBonus(): Flow<Int> =
        dataStore.data.map { it[Keys.PLAN_COMPLETION_BONUS] ?: PointValues.DEFAULT_PLAN_COMPLETION_BONUS }

    override suspend fun setPlanCompletionBonus(points: Int) {
        dataStore.edit {
            it[Keys.PLAN_COMPLETION_BONUS] = points.coerceIn(0, PointValues.MAX_PLAN_COMPLETION_BONUS)
        }
    }

    override fun isOnboardingComplete(): Flow<Boolean> = dataStore.data.map { it[Keys.ONBOARDING_COMPLETE] ?: false }

    override suspend fun setOnboardingComplete(complete: Boolean) {
        dataStore.edit { it[Keys.ONBOARDING_COMPLETE] = complete }
    }

    override fun getParentPinHash(): Flow<Int?> = dataStore.data.map { it[Keys.PARENT_PIN_HASH] }

    override suspend fun setParentPinHash(hash: Int?) {
        dataStore.edit {
            if (hash != null) {
                it[Keys.PARENT_PIN_HASH] = hash
            } else {
                it.remove(Keys.PARENT_PIN_HASH)
            }
        }
    }

    override fun getWhisperModel(): Flow<String> = dataStore.data.map { it[Keys.WHISPER_MODEL] ?: "" }

    override suspend fun setWhisperModel(modelFileName: String) {
        dataStore.edit { it[Keys.WHISPER_MODEL] = modelFileName }
    }

    override fun getLastBackupTimestamp(): Flow<String?> = dataStore.data.map { it[Keys.LAST_BACKUP_TIMESTAMP] }

    override suspend fun setLastBackupTimestamp(timestamp: String) {
        dataStore.edit { it[Keys.LAST_BACKUP_TIMESTAMP] = timestamp }
    }

    override fun isAutoBackupEnabled(): Flow<Boolean> = dataStore.data.map { it[Keys.AUTO_BACKUP_ENABLED] ?: false }

    override suspend fun setAutoBackupEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.AUTO_BACKUP_ENABLED] = enabled }
    }

    override fun getAutoBackupFrequency(): Flow<String> =
        dataStore.data.map { it[Keys.AUTO_BACKUP_FREQUENCY] ?: "WEEKLY" }

    override suspend fun setAutoBackupFrequency(frequency: String) {
        dataStore.edit { it[Keys.AUTO_BACKUP_FREQUENCY] = frequency }
    }

    override fun getActiveProfileId(): Flow<String> = dataStore.data.map { activeId(it) }

    override suspend fun setActiveProfileId(profileId: String) {
        dataStore.edit { it[Keys.ACTIVE_PROFILE_ID] = profileId }
    }

    override fun isDailyReminderEnabled(): Flow<Boolean> =
        dataStore.data.map { it[Keys.DAILY_REMINDER_ENABLED] ?: false }

    override suspend fun setDailyReminderEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.DAILY_REMINDER_ENABLED] = enabled }
    }

    override fun getDailyReminderHour(): Flow<Int> = dataStore.data.map { it[Keys.DAILY_REMINDER_HOUR] ?: 17 }

    override suspend fun setDailyReminderHour(hour: Int) {
        dataStore.edit { it[Keys.DAILY_REMINDER_HOUR] = hour.coerceIn(6, 22) }
    }

    override fun getDailyReminderMinute(): Flow<Int> = dataStore.data.map { it[Keys.DAILY_REMINDER_MINUTE] ?: 0 }

    override suspend fun setDailyReminderMinute(minute: Int) {
        dataStore.edit { it[Keys.DAILY_REMINDER_MINUTE] = minute.coerceIn(0, 59) }
    }

    // endregion

    // region Per-profile settings

    override fun getStudyLanguage(activity: StudyActivity): Flow<String> = dataStore.data.map { prefs ->
        prefs[scopedStringKey(activeId(prefs), "language_${activity.name}")] ?: prefs[Keys.APP_LOCALE] ?: "en"
    }

    override suspend fun setStudyLanguage(
        activity: StudyActivity,
        language: String,
    ) {
        dataStore.edit { prefs ->
            prefs[scopedStringKey(activeId(prefs), "language_${activity.name}")] = language
        }
    }

    override fun isDicteeSeeded(profileId: String): Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[scopedStringKey(profileId, "dictee_through")] == WORKBOOK_REVISION
    }

    override suspend fun setDicteeSeeded(
        profileId: String,
        seeded: Boolean,
    ) {
        val key = scopedStringKey(profileId, "dictee_through")
        dataStore.edit { prefs ->
            if (seeded) prefs[key] = WORKBOOK_REVISION else prefs.remove(key)
        }
    }

    override fun isAccentStrict(): Flow<Boolean> = dataStore.data.map { prefs ->
        readScopedBool(prefs, activeId(prefs), "accent_strict", Keys.ACCENT_STRICT, false)
    }

    override suspend fun setAccentStrict(strict: Boolean) {
        dataStore.edit { it[scopedBoolKey(activeId(it), "accent_strict")] = strict }
    }

    override fun isSoundEnabled(): Flow<Boolean> = dataStore.data.map { prefs ->
        readScopedBool(prefs, activeId(prefs), "sound_enabled", Keys.SOUND_ENABLED, true)
    }

    override suspend fun setSoundEnabled(enabled: Boolean) {
        dataStore.edit { it[scopedBoolKey(activeId(it), "sound_enabled")] = enabled }
    }

    override suspend fun setSoundIfActive(
        profileId: String,
        enabled: Boolean,
    ) {
        // A queued WebView message may arrive after a profile switch.
        dataStore.edit { prefs ->
            if (activeId(prefs) == profileId) prefs[scopedBoolKey(profileId, "sound_enabled")] = enabled
        }
    }

    override fun getDailyGoal(): Flow<Int> = dataStore.data.map { prefs ->
        readScopedInt(prefs, activeId(prefs), "daily_goal", Keys.DAILY_GOAL, AppConstants.DEFAULT_DAILY_GOAL)
    }

    override suspend fun setDailyGoal(goal: Int) {
        dataStore.edit { it[scopedIntKey(activeId(it), "daily_goal")] = goal }
    }

    override fun getSelectedTheme(): Flow<String> = dataStore.data.map { prefs ->
        readScopedString(prefs, activeId(prefs), "selected_theme", Keys.SELECTED_THEME, "sunset")
    }

    override suspend fun setSelectedTheme(themeId: String) {
        dataStore.edit { it[scopedStringKey(activeId(it), "selected_theme")] = themeId }
    }

    override fun getSelectedEffect(): Flow<String> = dataStore.data.map { prefs ->
        readScopedString(prefs, activeId(prefs), "selected_effect", Keys.SELECTED_EFFECT, "effect_confetti")
    }

    override suspend fun setSelectedEffect(effectId: String) {
        dataStore.edit { it[scopedStringKey(activeId(it), "selected_effect")] = effectId }
    }

    override fun getSelectedSound(): Flow<String> = dataStore.data.map { prefs ->
        readScopedString(prefs, activeId(prefs), "selected_sound", Keys.SELECTED_SOUND, "sound_chime")
    }

    override suspend fun setSelectedSound(soundId: String) {
        dataStore.edit { it[scopedStringKey(activeId(it), "selected_sound")] = soundId }
    }

    override fun isDyslexiaModeEnabled(): Flow<Boolean> = dataStore.data.map { prefs ->
        readScopedBool(prefs, activeId(prefs), "dyslexia_mode", Keys.DYSLEXIA_MODE, false)
    }

    override suspend fun setDyslexiaModeEnabled(enabled: Boolean) {
        dataStore.edit { it[scopedBoolKey(activeId(it), "dyslexia_mode")] = enabled }
    }

    override fun getReadingOverlayTint(): Flow<String> = dataStore.data.map { prefs ->
        readScopedString(prefs, activeId(prefs), "reading_overlay_tint", Keys.READING_OVERLAY_TINT, "none")
    }

    override suspend fun setReadingOverlayTint(tintId: String) {
        dataStore.edit { it[scopedStringKey(activeId(it), "reading_overlay_tint")] = tintId }
    }

    override fun isReadingRulerEnabled(): Flow<Boolean> = dataStore.data.map { prefs ->
        readScopedBool(prefs, activeId(prefs), "reading_ruler", Keys.READING_RULER, false)
    }

    override suspend fun setReadingRulerEnabled(enabled: Boolean) {
        dataStore.edit { it[scopedBoolKey(activeId(it), "reading_ruler")] = enabled }
    }

    override fun isSyllableHighlightEnabled(): Flow<Boolean> = dataStore.data.map { prefs ->
        readScopedBool(prefs, activeId(prefs), "syllable_highlight", Keys.SYLLABLE_HIGHLIGHT, false)
    }

    override suspend fun setSyllableHighlightEnabled(enabled: Boolean) {
        dataStore.edit { it[scopedBoolKey(activeId(it), "syllable_highlight")] = enabled }
    }

    override fun isSlowReadAloudEnabled(): Flow<Boolean> = dataStore.data.map { prefs ->
        readScopedBool(prefs, activeId(prefs), "slow_read_aloud", Keys.SLOW_READ_ALOUD, false)
    }

    override suspend fun setSlowReadAloudEnabled(enabled: Boolean) {
        dataStore.edit { it[scopedBoolKey(activeId(it), "slow_read_aloud")] = enabled }
    }

    override fun isDysgraphiaModeEnabled(): Flow<Boolean> = dataStore.data.map { prefs ->
        readScopedBool(prefs, activeId(prefs), "dysgraphia_mode", Keys.DYSGRAPHIA_MODE, false)
    }

    override suspend fun setDysgraphiaModeEnabled(enabled: Boolean) {
        dataStore.edit { it[scopedBoolKey(activeId(it), "dysgraphia_mode")] = enabled }
    }

    override fun getStreakFreezeCount(): Flow<Int> = dataStore.data.map { prefs ->
        readScopedInt(
            prefs,
            activeId(prefs),
            "streak_freeze_count",
            Keys.STREAK_FREEZE_COUNT,
            StreakAndChestEngine.STARTER_STREAK_FREEZES,
        )
    }

    override suspend fun setStreakFreezeCount(count: Int) {
        val clamped = count.coerceIn(0, StreakAndChestEngine.MAX_STREAK_FREEZES)
        dataStore.edit { it[scopedIntKey(activeId(it), "streak_freeze_count")] = clamped }
    }

    override fun getLastFreezeUsedDate(): Flow<String?> = dataStore.data.map { prefs ->
        readScopedNullableString(prefs, activeId(prefs), "last_freeze_used_date", Keys.LAST_FREEZE_USED_DATE)
    }

    override suspend fun setLastFreezeUsedDate(date: String?) {
        dataStore.edit { prefs ->
            val pid = activeId(prefs)
            val key = scopedStringKey(pid, "last_freeze_used_date")
            if (date != null) {
                prefs[key] = date
            } else {
                prefs.remove(key)
                if (pid == AppConstants.DEFAULT_PROFILE_ID) {
                    prefs.remove(Keys.LAST_FREEZE_USED_DATE)
                }
            }
        }
    }

    override fun getWeeklyChestClaimedWeek(): Flow<String?> = dataStore.data.map { prefs ->
        readScopedNullableString(
            prefs,
            activeId(prefs),
            "weekly_chest_claimed_week",
            Keys.WEEKLY_CHEST_CLAIMED_WEEK,
        )
    }

    override suspend fun setWeeklyChestClaimedWeek(weekKey: String) {
        dataStore.edit { it[scopedStringKey(activeId(it), "weekly_chest_claimed_week")] = weekKey }
    }

    override fun getParentGoalsJson(): Flow<String> = dataStore.data.map { prefs ->
        readScopedString(prefs, activeId(prefs), "parent_goals_json", Keys.PARENT_GOALS_JSON, "[]")
    }

    override fun getParentGoalsJson(profileId: String): Flow<String> = dataStore.data.map { prefs ->
        readScopedString(prefs, profileId, "parent_goals_json", Keys.PARENT_GOALS_JSON, "[]")
    }

    override suspend fun setParentGoalsJson(json: String) {
        dataStore.edit { it[scopedStringKey(activeId(it), "parent_goals_json")] = json }
    }

    override fun getGrammarProgressJson(profileId: String): Flow<String> {
        val key = stringPreferencesKey("grammar_progress_$profileId")
        return dataStore.data.map { it[key] ?: "[]" }
    }

    override suspend fun setGrammarProgressJson(
        profileId: String,
        json: String,
    ) {
        val key = stringPreferencesKey("grammar_progress_$profileId")
        dataStore.edit { it[key] = json }
    }

    // endregion

    override suspend fun clearAll() {
        dataStore.edit { it.clear() }
    }

    override suspend fun sync() { /* no-op: cloud migration hook */ }
}
