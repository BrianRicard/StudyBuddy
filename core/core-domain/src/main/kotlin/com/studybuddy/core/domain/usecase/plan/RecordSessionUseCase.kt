package com.studybuddy.core.domain.usecase.plan

import com.studybuddy.core.domain.model.LearningMode
import com.studybuddy.core.domain.model.PracticeSession
import com.studybuddy.core.domain.model.matches
import com.studybuddy.core.domain.repository.ParentPlanRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.toLocalDateTime

/**
 * Records that the child finished one session of [LearningMode].
 *
 * Call this once per *session*, at the point the results screen is reached — never
 * per question or per card, which is what makes this record trustworthy where the
 * points ledger is not.
 */
class RecordSessionUseCase @Inject constructor(
    private val repository: ParentPlanRepository,
    private val clock: Clock = Clock.System,
) {
    fun assignedLists(profileId: String): Flow<Set<String>> = repository.getPlan(profileId).map { tasks ->
        tasks.filter { it.mode == LearningMode.DICTEE && it.targetCount > 0 }.mapNotNull { it.assignment }.toSet()
    }

    /** Write a single result even if the exercise is useful extra practice, outside the assignment. */
    suspend fun practice(
        profileId: String,
        mode: LearningMode,
        assignment: String?,
        correct: Int,
        attempted: Int,
        review: List<String>,
        eligible: Boolean,
    ): Boolean {
        require(mode == LearningMode.DICTEE || mode == LearningMode.TABLES)
        require(correct in 0..attempted)
        val now = clock.now()
        val weekday = now.toLocalDateTime(TimeZone.currentSystemDefault()).dayOfWeek.isoDayNumber
        val task = repository.getPlanForDay(profileId, weekday).first().firstOrNull { it.mode == mode }
        val prompts = review.asSequence().map { it.trim().take(96) }.filter { it.isNotEmpty() }
            .distinct().take(24).toList()
        val session = PracticeSession(mode, assignment, correct, attempted, prompts, eligible && attempted > 0)
        repository.recordPractice(profileId, now, session)
        return if (task == null) session.eligible else session.matches(task)
    }

    suspend operator fun invoke(
        profileId: String,
        mode: LearningMode,
    ) {
        repository.recordSession(profileId = profileId, mode = mode, completedAt = clock.now())
    }
}
