package com.studybuddy.core.domain.model

import kotlinx.datetime.LocalDate

data class HomeworkProgress(val done: Int, val target: Int)

/** Sessions required before exploring the Clubhouse. Practice mistakes are welcome. */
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
            val targets = tasks.associate { it.mode to it.targetCount }
            // Parents can pick just one subject. Other plan tasks keep their own bonus rules.
            val fallback = if (LearningMode.DICTEE in targets || LearningMode.TABLES in targets) 0 else 1
            fun progress(mode: LearningMode) = HomeworkProgress(
                done = counts[mode] ?: 0,
                target = targets[mode] ?: fallback,
            )
            return DailyHomework(day, progress(LearningMode.DICTEE), progress(LearningMode.TABLES))
        }
    }
}
