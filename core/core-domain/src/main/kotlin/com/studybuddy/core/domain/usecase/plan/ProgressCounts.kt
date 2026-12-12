package com.studybuddy.core.domain.usecase.plan

import com.studybuddy.core.domain.model.LearningMode
import com.studybuddy.core.domain.model.PlanTask
import com.studybuddy.core.domain.model.matches
import com.studybuddy.core.domain.repository.ParentPlanRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Instant

/** Recompute against the current assignment. Today's work still counts if the parent relaxes a target. */
internal fun ParentPlanRepository.progressCounts(
    profileId: String,
    from: Instant,
    to: Instant,
    tasks: List<PlanTask>,
): Flow<Map<LearningMode, Int>> {
    if (tasks.none { it.assignment != null }) return getSessionCounts(profileId, from, to)
    val byMode = tasks.associateBy { it.mode }
    return getPractice(profileId, from, to).map { entries ->
        entries.filter { entry ->
            byMode[entry.mode]?.let { entry.matches(it) } ?: entry.eligible
        }.groupingBy { it.mode }.eachCount()
    }
}
