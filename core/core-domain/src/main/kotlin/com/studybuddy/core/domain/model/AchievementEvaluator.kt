package com.studybuddy.core.domain.model

enum class AchievementCategory {
    STARS,
    HABIT,
    MATH,
    LANGUAGE,
}

data class AchievementStats(
    val totalStars: Long = 0L,
    val dayStreak: Int = 0,
    val totalSessions: Int = 0,
    val tablesMastered: Int = 0,
    val dicteeSetsPracticed: Int = 0,
    val wordGardenMastered: Int = 0,
    val verbStagesCompleted: Int = 0,
    val atelierVerbsMastered: Int = 0,
    val grammarMastered: Int = 0,
    val readingsCompleted: Int = 0,
)

/**
 * Collectible sticker in the Trophy Room built on top of [Badge].
 */
data class AchievementSticker(
    val badge: Badge,
    val category: AchievementCategory,
    val progressCurrent: Int,
    val progressTarget: Int,
) {
    val isUnlocked: Boolean get() = badge.isEarned
    val progressFraction: Float
        get() = if (progressTarget <= 0) {
            1f
        } else {
            (progressCurrent.toFloat() / progressTarget.toFloat()).coerceIn(0f, 1f)
        }
}

/**
 * Pure-Kotlin evaluator turning a child profile's live learning milestones into
 * 16 collectible Achievement Stickers for the Trophy Room.
 */
object AchievementEvaluator {

    const val TOTAL_STICKERS = 16

    fun evaluate(stats: AchievementStats): List<AchievementSticker> = listOf(
        sticker("first_star", "🌟", AchievementCategory.STARS, stats.totalStars.toInt(), 1),
        sticker("stars_250", "💫", AchievementCategory.STARS, stats.totalStars.toInt(), 250),
        sticker("stars_1000", "🏆", AchievementCategory.STARS, stats.totalStars.toInt(), 1000),
        sticker("streak_3", "🔥", AchievementCategory.HABIT, stats.dayStreak, 3),
        sticker("streak_7", "🌋", AchievementCategory.HABIT, stats.dayStreak, 7),
        sticker("streak_14", "🏅", AchievementCategory.HABIT, stats.dayStreak, 14),
        sticker("sessions_10", "🚀", AchievementCategory.HABIT, stats.totalSessions, 10),
        sticker("sessions_50", "🎓", AchievementCategory.HABIT, stats.totalSessions, 50),
        sticker("tables_3", "✖️", AchievementCategory.MATH, stats.tablesMastered, 3),
        sticker("tables_8", "🧮", AchievementCategory.MATH, stats.tablesMastered, 8),
        sticker("dictee_3", "📝", AchievementCategory.LANGUAGE, stats.dicteeSetsPracticed, 3),
        sticker("words_10", "🌱", AchievementCategory.LANGUAGE, stats.wordGardenMastered, 10),
        sticker("verbs_3", "🗣️", AchievementCategory.LANGUAGE, stats.verbStagesCompleted, 3),
        sticker("atelier_10", "👑", AchievementCategory.LANGUAGE, stats.atelierVerbsMastered, 10),
        sticker("grammar_10", "🧩", AchievementCategory.LANGUAGE, stats.grammarMastered, 10),
        sticker("reading_3", "📚", AchievementCategory.LANGUAGE, stats.readingsCompleted, 3),
    )

    private fun sticker(
        id: String,
        emoji: String,
        category: AchievementCategory,
        current: Int,
        target: Int,
    ): AchievementSticker {
        val clamped = current.coerceAtLeast(0)
        val unlocked = clamped >= target
        return AchievementSticker(
            badge = Badge(
                id = id,
                name = id,
                description = id,
                icon = emoji,
                isEarned = unlocked,
            ),
            category = category,
            progressCurrent = clamped.coerceAtMost(target),
            progressTarget = target,
        )
    }
}
