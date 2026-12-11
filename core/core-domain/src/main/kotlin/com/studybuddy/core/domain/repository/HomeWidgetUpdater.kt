package com.studybuddy.core.domain.repository

/**
 * Updates the Android home-screen StudyBuddy AppWidget snapshot when the active
 * profile's streak, star count, or due garden cards change.
 */
interface HomeWidgetUpdater {
    fun updateSnapshot(
        profileName: String,
        dayStreak: Int,
        totalStars: Long,
        dueCardsCount: Int,
    )

    companion object {
        val NoOp = object : HomeWidgetUpdater {
            override fun updateSnapshot(
                profileName: String,
                dayStreak: Int,
                totalStars: Long,
                dueCardsCount: Int,
            ) = Unit
        }
    }
}
