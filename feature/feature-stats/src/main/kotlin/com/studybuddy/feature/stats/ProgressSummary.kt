package com.studybuddy.feature.stats

import com.studybuddy.core.domain.model.PointEvent
import com.studybuddy.core.domain.repository.ActiveProfileProvider
import com.studybuddy.core.domain.repository.ParentPlanRepository
import com.studybuddy.core.domain.repository.PointsRepository
import com.studybuddy.core.domain.usecase.plan.LocalDay
import com.studybuddy.core.domain.usecase.plan.dayTicker
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.datetime.Clock
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime

/** A sleeping tablet can miss the timer at midnight. Check the date again when the screen resumes. */
internal class ProgressCalendar(profile: ActiveProfileProvider, clock: Clock) {
    private val resumed = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val days = combine(
        profile.observeActiveProfileId(),
        resumed.flatMapLatest { dayTicker(clock) }.distinctUntilChanged(),
    ) { id, day -> id to day }

    fun refresh() = resumed.update { it + 1 }
}

/** My progress and the Trophy Room use the same lifetime counts, through the current local day. */
internal data class ProgressSummary(
    val totalStars: Long,
    val totalSessions: Int,
    val dayStreak: Int,
    val events: List<PointEvent>,
)

internal fun progressSummary(
    profileId: String,
    day: LocalDay,
    points: PointsRepository,
    plan: ParentPlanRepository,
): Flow<ProgressSummary> = combine(
    points.getTotalPoints(profileId),
    points.getPointsForProfile(profileId),
    plan.getSessionCounts(profileId, Instant.DISTANT_PAST, day.end),
) { stars, events, sessions ->
    ProgressSummary(
        totalStars = stars,
        totalSessions = sessions.values.sum(),
        dayStreak = calculateDayStreak(events, day.date),
        events = events,
    )
}

/** A streak may continue from yesterday if there has been no activity yet today. */
internal fun calculateDayStreak(
    events: List<PointEvent>,
    today: LocalDate,
): Int {
    val zone = TimeZone.currentSystemDefault()
    val dates = events.mapTo(mutableSetOf()) { it.timestamp.toLocalDateTime(zone).date }
    val oneDay = DatePeriod(days = 1)
    var day = if (today in dates) today else today.minus(oneDay)
    var count = 0
    while (day in dates) {
        count++
        day = day.minus(oneDay)
    }
    return count
}
