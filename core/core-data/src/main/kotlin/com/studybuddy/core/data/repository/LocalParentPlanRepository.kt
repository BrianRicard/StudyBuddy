package com.studybuddy.core.data.repository

import com.studybuddy.core.data.db.dao.PlanDao
import com.studybuddy.core.data.db.entity.PlanActivityEntity
import com.studybuddy.core.data.db.entity.PlanTaskEntity
import com.studybuddy.core.data.mapper.retiredFrenchList
import com.studybuddy.core.domain.model.LearningMode
import com.studybuddy.core.domain.model.PlanTask
import com.studybuddy.core.domain.model.PracticeSession
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import com.studybuddy.core.domain.repository.ParentPlanRepository
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Instant

@Singleton
class LocalParentPlanRepository @Inject constructor(private val dao: PlanDao) : ParentPlanRepository {

    override fun getPlan(profileId: String): Flow<List<PlanTask>> =
        dao.getPlan(profileId).map { tasks -> tasks.mapNotNull { it.toDomain() } }

    override fun getPlanForDay(
        profileId: String,
        dayOfWeek: Int,
    ): Flow<List<PlanTask>> =
        dao.getPlanForDay(profileId, dayOfWeek).map { tasks -> tasks.mapNotNull { it.toDomain() } }

    override suspend fun findTask(taskId: String): PlanTask? = dao.findTask(taskId)?.toDomain()

    override suspend fun upsertTask(task: PlanTask) = dao.upsertTask(task.toEntity())

    override suspend fun deleteTask(taskId: String) = dao.deleteTask(taskId)

    override suspend fun recordSession(
        profileId: String,
        mode: LearningMode,
        completedAt: Instant,
    ) = dao.insertActivity(
        PlanActivityEntity(
            id = UUID.randomUUID().toString(),
            profileId = profileId,
            mode = mode.name,
            completedAt = completedAt.toEpochMilliseconds(),
        ),
    )

    override suspend fun recordPractice(
        profileId: String,
        completedAt: Instant,
        practice: PracticeSession,
    ) = dao.insertActivity(
        PlanActivityEntity(
            id = UUID.randomUUID().toString(),
            profileId = profileId,
            mode = practice.mode.name,
            completedAt = completedAt.toEpochMilliseconds(),
            assignment = practice.assignment,
            correct = practice.correct,
            attempted = practice.attempted,
            review = Json.encodeToString(practice.review),
            eligible = practice.eligible,
        ),
    )

    override fun getPractice(
        profileId: String,
        from: Instant,
        to: Instant,
    ): Flow<List<PracticeSession>> =
        dao.getActivities(profileId, from.toEpochMilliseconds(), to.toEpochMilliseconds()).map { rows ->
            rows.mapNotNull { row ->
                val mode = row.mode.toModeOrNull() ?: return@mapNotNull null
                val review = row.review?.let { runCatching { Json.decodeFromString<List<String>>(it) }.getOrNull() }
                val retired = mode == LearningMode.DICTEE && retiredFrenchList(row.assignment, profileId)
                // Keep the original score and credit, without offering old words in warm-ups.
                val prompts = if (retired) emptyList() else review.orEmpty()
                PracticeSession(mode, row.assignment, row.correct, row.attempted, prompts, row.eligible)
            }
        }

    override fun getSessionCounts(
        profileId: String,
        from: Instant,
        to: Instant,
    ): Flow<Map<LearningMode, Int>> = dao.getSessionCounts(
        profileId = profileId,
        fromMs = from.toEpochMilliseconds(),
        toMs = to.toEpochMilliseconds(),
    ).map { rows ->
        rows.mapNotNull { row -> row.mode.toModeOrNull()?.let { it to row.sessions } }.toMap()
    }

    override suspend fun sync() = Unit
}

/**
 * Rows whose mode no longer exists are dropped rather than crashing: a downgrade, or
 * a mode removed in a later version, must not take the parent's whole plan with it.
 */
private fun String.toModeOrNull(): LearningMode? = LearningMode.entries.firstOrNull { it.name == this }

private fun PlanTaskEntity.toDomain(): PlanTask? {
    val mode = mode.toModeOrNull() ?: return null
    return PlanTask(
        id = id,
        profileId = profileId,
        dayOfWeek = dayOfWeek,
        mode = mode,
        targetCount = targetCount,
        updatedAt = Instant.fromEpochMilliseconds(updatedAt),
        // Preserve the parent's weekday and session count. A retired unit permits
        // any eligible French list until the parent chooses a replacement.
        assignment = assignment.takeUnless { mode == LearningMode.DICTEE && retiredFrenchList(it, profileId) },
    )
}

private fun PlanTask.toEntity() = PlanTaskEntity(
    id = id,
    profileId = profileId,
    dayOfWeek = dayOfWeek,
    mode = mode.name,
    targetCount = targetCount,
    updatedAt = updatedAt.toEpochMilliseconds(),
    assignment = assignment,
)
