package com.studybuddy.core.domain.repository

/**
 * Schedules or cancels the gentle daily local study reminder notification.
 */
interface StudyReminderScheduler {
    fun scheduleDailyReminder(
        hour: Int,
        minute: Int,
    )

    fun cancelDailyReminder()

    companion object {
        val NoOp = object : StudyReminderScheduler {
            override fun scheduleDailyReminder(
                hour: Int,
                minute: Int,
            ) = Unit

            override fun cancelDailyReminder() = Unit
        }
    }
}
