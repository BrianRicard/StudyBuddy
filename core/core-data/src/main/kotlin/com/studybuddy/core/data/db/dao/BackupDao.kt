package com.studybuddy.core.data.db.dao

import androidx.room.Dao
import androidx.room.Query

/** Target only data in the backup. Never drop downloaded books or device voice packs. */
@Dao
interface BackupDao {
    // Words are removed by the list foreign key.
    @Query("DELETE FROM dictee_lists")
    suspend fun clearLists()

    @Query("DELETE FROM math_sessions")
    suspend fun clearMath()

    @Query("DELETE FROM point_events")
    suspend fun clearPoints()

    @Query("DELETE FROM avatar_configs")
    suspend fun clearAvatars()

    @Query("DELETE FROM owned_rewards")
    suspend fun clearRewards()

    @Query("DELETE FROM atelier_review WHERE profileId NOT IN (:preservedIds)")
    suspend fun clearAtelierExcept(preservedIds: List<String>)

    @Query("DELETE FROM math_facts_review WHERE profileId NOT IN (:preservedIds)")
    suspend fun clearFactsExcept(preservedIds: List<String>)

    // These profile-owned rows predate foreign keys. Never give them to a
    // different child just because both installations used the ID "default".
    @Query("DELETE FROM favourite_poems WHERE profileId NOT IN (:preservedIds)")
    suspend fun clearOtherFavourites(preservedIds: List<String>)

    @Query("DELETE FROM reading_sessions WHERE profileId NOT IN (:preservedIds)")
    suspend fun clearOtherReadings(preservedIds: List<String>)

    @Query("DELETE FROM conjugation_progress WHERE profileId NOT IN (:preservedIds)")
    suspend fun clearOtherProgress(preservedIds: List<String>)
}
