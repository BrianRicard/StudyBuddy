package com.studybuddy.core.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.studybuddy.core.common.constants.AppConstants
import com.studybuddy.core.domain.model.StreakAndChestEngine
import com.studybuddy.core.domain.repository.StudyActivity
import java.io.File
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

@OptIn(ExperimentalCoroutinesApi::class)
class PerProfileSettingsIsolationTest {

    @TempDir
    lateinit var tempDir: File

    private fun createRepo(
        scope: TestScope,
        name: String,
    ): Pair<DataStoreSettingsRepository, DataStore<Preferences>> {
        val dataStore = PreferenceDataStoreFactory.create(
            scope = scope.backgroundScope,
            produceFile = { File(tempDir, "$name.preferences_pb") },
        )
        return DataStoreSettingsRepository(dataStore) to dataStore
    }

    @Test
    fun `old dictée flag does not hide the workbook and each child seeds independently`() = runTest(
        UnconfinedTestDispatcher(),
    ) {
        val (repo, dataStore) = createRepo(this, "dictee")
        dataStore.edit {
            it[booleanPreferencesKey("dictee_seeded")] = true
            it[booleanPreferencesKey("profile_sibling_dictee_seeded")] = true
            it[booleanPreferencesKey("profile_default_dictee_seeded_v2")] = true
            it[booleanPreferencesKey("profile_sibling_dictee_seeded_v2")] = true
            it[stringPreferencesKey("profile_default_dictee_through")] = "3.2"
            it[stringPreferencesKey("profile_sibling_dictee_through")] = "6.5"
        }
        assertFalse(repo.isDicteeSeeded(AppConstants.DEFAULT_PROFILE_ID).first())
        repo.setDicteeSeeded(AppConstants.DEFAULT_PROFILE_ID, true)
        assertTrue(repo.isDicteeSeeded(AppConstants.DEFAULT_PROFILE_ID).first())
        assertFalse(repo.isDicteeSeeded("sibling").first())
        repo.setDicteeSeeded("sibling", true)
        assertTrue(repo.isDicteeSeeded("sibling").first())
        assertFalse(repo.isDicteeSeeded("another").first())
        repo.setDicteeSeeded("sibling", false)
        assertFalse(repo.isDicteeSeeded("sibling").first())
        assertTrue(repo.isDicteeSeeded(AppConstants.DEFAULT_PROFILE_ID).first())
    }

    @Test
    fun `siblings keep independent themes, freezes, chests, goals, and dyslexia settings`() = runTest(
        UnconfinedTestDispatcher(),
    ) {
        val (repo, _) = createRepo(this, "siblings_isolation")

        // Configure Sibling A (default profile)
        repo.setSelectedTheme("galaxy")
        repo.setSelectedEffect("effect_dragon")
        repo.setSelectedSound("sound_fanfare")
        repo.setSoundEnabled(false)
        repo.setDailyGoal(8)
        repo.setStreakFreezeCount(3)
        repo.setWeeklyChestClaimedWeek("2026-W50")
        repo.setParentGoalsJson("""[{"id":"g1","title":"Lego","targetStars":200,"emoji":"🧱","isRedeemed":false}]""")
        repo.setDyslexiaModeEnabled(true)
        repo.setReadingOverlayTint("cream")
        repo.setReadingRulerEnabled(true)
        repo.setSyllableHighlightEnabled(true)
        repo.setSlowReadAloudEnabled(true)
        repo.setDysgraphiaModeEnabled(true)
        repo.setAppLocale("fr")

        // Switch to Sibling B
        repo.setActiveProfileId("sibling_b")
        repo.setSoundIfActive(AppConstants.DEFAULT_PROFILE_ID, false)

        // Sibling B starts with clean defaults and shares only global locale
        assertEquals("fr", repo.getAppLocale().first())
        assertEquals("sunset", repo.getSelectedTheme().first())
        assertEquals("effect_confetti", repo.getSelectedEffect().first())
        assertEquals("sound_chime", repo.getSelectedSound().first())
        assertTrue(repo.isSoundEnabled().first())
        repo.setSoundIfActive("sibling_b", false)
        assertFalse(repo.isSoundEnabled().first())
        repo.setSoundIfActive("sibling_b", true)
        assertTrue(repo.isSoundEnabled().first())
        assertEquals(AppConstants.DEFAULT_DAILY_GOAL, repo.getDailyGoal().first())
        assertEquals(StreakAndChestEngine.STARTER_STREAK_FREEZES, repo.getStreakFreezeCount().first())
        assertNull(repo.getWeeklyChestClaimedWeek().first())
        assertEquals("[]", repo.getParentGoalsJson().first())
        assertFalse(repo.isDyslexiaModeEnabled().first())
        assertEquals("none", repo.getReadingOverlayTint().first())
        assertFalse(repo.isReadingRulerEnabled().first())
        assertFalse(repo.isSyllableHighlightEnabled().first())
        assertFalse(repo.isSlowReadAloudEnabled().first())
        assertFalse(repo.isDysgraphiaModeEnabled().first())

        // Customize Sibling B independently
        repo.setSelectedTheme("ocean")
        repo.setStreakFreezeCount(2)
        repo.setParentGoalsJson("""[{"id":"g2","title":"Book","targetStars":150,"emoji":"📚","isRedeemed":false}]""")

        assertEquals("ocean", repo.getSelectedTheme().first())
        assertEquals(2, repo.getStreakFreezeCount().first())

        // Switch back to Sibling A — every preference is intact
        repo.setActiveProfileId(AppConstants.DEFAULT_PROFILE_ID)
        assertEquals("galaxy", repo.getSelectedTheme().first())
        assertEquals("effect_dragon", repo.getSelectedEffect().first())
        assertEquals("sound_fanfare", repo.getSelectedSound().first())
        assertFalse(repo.isSoundEnabled().first())
        assertEquals(8, repo.getDailyGoal().first())
        assertEquals(3, repo.getStreakFreezeCount().first())
        assertEquals("2026-W50", repo.getWeeklyChestClaimedWeek().first())
        assertTrue(repo.getParentGoalsJson().first().contains("Lego"))
        assertTrue(repo.isDyslexiaModeEnabled().first())
        assertEquals("cream", repo.getReadingOverlayTint().first())
        assertTrue(repo.isDysgraphiaModeEnabled().first())

        // Direct per-profile overload reads Sibling B's goals even while Sibling A is active
        assertTrue(repo.getParentGoalsJson("sibling_b").first().contains("Book"))
    }

    @Test
    fun `legacy unscoped keys migrate seamlessly for default profile without leaking to new siblings`() = runTest(
        UnconfinedTestDispatcher(),
    ) {
        val (repo, dataStore) = createRepo(this, "legacy_fallback")

        // Simulate pre-alpha14 unscoped DataStore keys written by an existing user
        dataStore.edit { prefs ->
            prefs[stringPreferencesKey("selected_theme")] = "forest"
            prefs[intPreferencesKey("streak_freeze_count")] = 3
            prefs[booleanPreferencesKey("dyslexia_mode")] = true
            prefs[stringPreferencesKey("weekly_chest_claimed_week")] = "2026-W49"
        }

        // Default profile inherits all legacy keys seamlessly
        assertEquals("forest", repo.getSelectedTheme().first())
        assertEquals(3, repo.getStreakFreezeCount().first())
        assertTrue(repo.isDyslexiaModeEnabled().first())
        assertEquals("2026-W49", repo.getWeeklyChestClaimedWeek().first())

        // Adding a new sibling never leaks legacy keys from the default profile
        repo.setActiveProfileId("sibling_new")
        assertEquals("sunset", repo.getSelectedTheme().first())
        assertEquals(StreakAndChestEngine.STARTER_STREAK_FREEZES, repo.getStreakFreezeCount().first())
        assertFalse(repo.isDyslexiaModeEnabled().first())
        assertNull(repo.getWeeklyChestClaimedWeek().first())
    }

    @Test
    fun `study languages follow the app until a child chooses a language for an activity`() = runTest(
        UnconfinedTestDispatcher(),
    ) {
        val (repo, _) = createRepo(this, "study_languages")
        repo.setAppLocale("fr-CA")
        assertEquals("fr-CA", repo.getStudyLanguage(StudyActivity.READING).first())
        repo.setStudyLanguage(StudyActivity.READING, "de")
        assertEquals("fr-CA", repo.getStudyLanguage(StudyActivity.POEMS).first())

        repo.setActiveProfileId("sibling")
        assertEquals("fr-CA", repo.getStudyLanguage(StudyActivity.READING).first())
        repo.setStudyLanguage(StudyActivity.POEMS, "en")
        repo.setActiveProfileId(AppConstants.DEFAULT_PROFILE_ID)
        assertEquals("de", repo.getStudyLanguage(StudyActivity.READING).first())
        assertEquals("fr-CA", repo.getStudyLanguage(StudyActivity.POEMS).first())
    }
}
