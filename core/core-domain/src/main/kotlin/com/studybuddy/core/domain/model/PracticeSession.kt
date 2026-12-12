package com.studybuddy.core.domain.model

/** A finished drill. Keep only first-try counts and target prompts that need more practice. */
data class PracticeSession(
    val mode: LearningMode,
    val assignment: String?,
    val correct: Int,
    val attempted: Int,
    val review: List<String>,
    val eligible: Boolean,
)

fun PracticeSession.matches(task: PlanTask): Boolean =
    eligible && task.mode == mode && task.targetCount > 0 &&
        (task.assignment == null || task.assignment == assignment)
