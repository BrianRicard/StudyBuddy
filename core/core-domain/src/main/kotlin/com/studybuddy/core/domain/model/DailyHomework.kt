package com.studybuddy.core.domain.model

import kotlinx.datetime.LocalDate

data class HomeworkProgress(
    val done: Int,
    val target: Int,
    val assignment: String? = null,
)

/** Each subject has its own default. Only an explicit parent exemption turns one off. */
data class DailyHomework(
    val day: LocalDate,
    val dictee: HomeworkProgress,
    val tables: HomeworkProgress,
) {
    companion object {
        fun forDay(
            day: LocalDate,
            tasks: List<PlanTask>,
            counts: Map<LearningMode, Int>,
        ): DailyHomework {
            val targets = tasks.associateBy { it.mode }
            val skipBoth = targets[LearningMode.DICTEE]?.targetCount == 0 &&
                targets[LearningMode.TABLES]?.targetCount == 0
            fun progress(mode: LearningMode): HomeworkProgress {
                val task = targets[mode]
                return HomeworkProgress(
                    done = counts[mode] ?: 0,
                    target = if (skipBoth) 1 else task?.targetCount ?: 1,
                    assignment = task?.assignment,
                )
            }
            return DailyHomework(day, progress(LearningMode.DICTEE), progress(LearningMode.TABLES))
        }
    }
}
