package com.studybuddy.core.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.studybuddy.core.data.db.entity.ClubhouseRoomEntity
import com.studybuddy.core.data.db.entity.PlanActivityEntity
import com.studybuddy.core.data.db.entity.PlanTaskEntity
import kotlinx.coroutines.flow.Flow

/** How many sessions of one mode fell inside a date range. */
data class ModeSessionCount(
    val mode: String,
    val sessions: Int,
)

@Dao
interface PlanDao {
    @Query("SELECT * FROM plan_tasks")
    suspend fun getAllTasks(): List<PlanTaskEntity>

    @Query("SELECT * FROM plan_activity")
    suspend fun getAllActivities(): List<PlanActivityEntity>

    @Query("SELECT * FROM clubhouse_rooms")
    suspend fun getAllRooms(): List<ClubhouseRoomEntity>

    @Upsert
    suspend fun upsertRoom(room: ClubhouseRoomEntity)

    @Query("DELETE FROM plan_tasks")
    suspend fun clearPlans()

    @Query("DELETE FROM plan_activity")
    suspend fun clearActivity()

    @Query("DELETE FROM clubhouse_rooms")
    suspend fun clearRooms()

    @Query("SELECT state FROM clubhouse_rooms WHERE profileId = :id AND createdAt = :createdAt")
    fun loadRoom(
        id: String,
        createdAt: Long,
    ): String?

    // Called only on the WebView bridge worker. A stale WebView must never write another child's room.
    @Query(
        "INSERT OR REPLACE INTO clubhouse_rooms (profileId, createdAt, state) " +
            "SELECT id, createdAt, :state FROM profiles WHERE id = :id AND createdAt = :createdAt",
    )
    fun saveRoom(
        id: String,
        createdAt: Long,
        state: String,
    )

    @Query(
        "SELECT * FROM plan_activity WHERE profileId = :profileId " +
            "AND completedAt >= :fromMs AND completedAt < :toMs ORDER BY completedAt",
    )
    fun getActivities(
        profileId: String,
        fromMs: Long,
        toMs: Long,
    ): Flow<List<PlanActivityEntity>>

    @Query("SELECT * FROM plan_tasks WHERE profileId = :profileId ORDER BY dayOfWeek, mode")
    fun getPlan(profileId: String): Flow<List<PlanTaskEntity>>

    @Query("SELECT * FROM plan_tasks WHERE profileId = :profileId AND dayOfWeek = :dayOfWeek ORDER BY mode")
    fun getPlanForDay(
        profileId: String,
        dayOfWeek: Int,
    ): Flow<List<PlanTaskEntity>>

    /** Authoritative single-row read, for resolving an increment against stored truth. */
    @Query("SELECT * FROM plan_tasks WHERE id = :taskId")
    suspend fun findTask(taskId: String): PlanTaskEntity?

    @Upsert
    suspend fun upsertTask(task: PlanTaskEntity)

    @Query("DELETE FROM plan_tasks WHERE id = :taskId")
    suspend fun deleteTask(taskId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivity(activity: PlanActivityEntity)

    @Query(
        "SELECT mode, COUNT(*) AS sessions FROM plan_activity " +
            "WHERE profileId = :profileId AND completedAt >= :fromMs AND completedAt < :toMs " +
            "AND eligible = 1 GROUP BY mode",
    )
    fun getSessionCounts(
        profileId: String,
        fromMs: Long,
        toMs: Long,
    ): Flow<List<ModeSessionCount>>
}
