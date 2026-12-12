package com.studybuddy.core.data.repository

import com.studybuddy.core.data.db.dao.PointsDao
import com.studybuddy.core.data.db.entity.PointEventEntity
import com.studybuddy.core.domain.model.PointEvent
import com.studybuddy.core.domain.model.PointSource
import com.studybuddy.core.domain.repository.ParentPlanRepository
import com.studybuddy.core.domain.repository.PointsRepository
import com.studybuddy.core.domain.usecase.plan.dayTicker
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant

@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class LocalPointsRepository @Inject constructor(
    private val dao: PointsDao,
    private val plan: ParentPlanRepository,
    private val clock: Clock = Clock.System,
) : PointsRepository {

    override fun getPointsForProfile(profileId: String): Flow<List<PointEvent>> =
        dao.getPointsForProfile(profileId).map { events ->
            events.map { it.toDomain() }
        }

    override fun getTotalPoints(profileId: String): Flow<Long> = dao.getTotalPoints(profileId)

    override fun getPointsToday(profileId: String): Flow<Int> = dayTicker(clock).flatMapLatest { day ->
        dao.getPointsToday(profileId, day.start.toEpochMilliseconds(), day.end.toEpochMilliseconds())
    }

    // A drill can pay per card, and a completed session can earn no stars at all.
    override fun getSessionsToday(profileId: String): Flow<Int> = dayTicker(clock).flatMapLatest { day ->
        plan.getSessionCounts(profileId, day.start, day.end).map { it.values.sum() }
    }

    override suspend fun addPointEvent(event: PointEvent) {
        dao.insert(event.toEntity())
    }

    override suspend fun deductPoints(
        profileId: String,
        amount: Int,
        reason: String,
    ) {
        val deduction = PointEventEntity(
            id = java.util.UUID.randomUUID().toString(),
            profileId = profileId,
            source = PointSource.PURCHASE.name,
            points = -amount,
            reason = reason,
            timestamp = clock.now().toEpochMilliseconds(),
        )
        dao.insert(deduction)
    }

    override suspend fun sync() { /* no-op: cloud migration hook */ }

    private fun PointEventEntity.toDomain() = PointEvent(
        id = id,
        profileId = profileId,
        // Old builds logged the Daily Mix under PLAN_BONUS. Keep today's real plan bonus available.
        source = if (source == PointSource.PLAN_BONUS.name && reason.startsWith("Daily Mix Quest: ")) {
            PointSource.DAILY_MIX
        } else {
            runCatching { PointSource.valueOf(source) }.getOrDefault(PointSource.MATH)
        },
        points = points,
        reason = reason,
        timestamp = Instant.fromEpochMilliseconds(timestamp),
    )

    private fun PointEvent.toEntity() = PointEventEntity(
        id = id,
        profileId = profileId,
        source = source.name,
        points = points,
        reason = reason,
        timestamp = timestamp.toEpochMilliseconds(),
    )
}
