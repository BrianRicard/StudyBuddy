package com.studybuddy.core.domain.usecase.avatar

import com.studybuddy.core.domain.model.PointEvent
import com.studybuddy.core.domain.model.PointSource
import com.studybuddy.core.domain.model.RewardCatalog
import com.studybuddy.core.domain.repository.DicteeRepository
import com.studybuddy.core.domain.repository.MathRepository
import com.studybuddy.core.domain.repository.PointsRepository
import com.studybuddy.core.domain.repository.RewardsRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

/**
 * Progress snapshot for a single unlockable title from [RewardCatalog.titles].
 */
data class TitleProgress(
    val titleId: String,
    val current: Int,
    val target: Int,
    val isUnlocked: Boolean,
) {
    val progressFraction: Float
        get() = if (target <= 0) 1f else (current.toFloat() / target.toFloat()).coerceIn(0f, 1f)
}

/**
 * Evaluates all 10 achievement titles in [RewardCatalog.titles] against the child's
 * real study history, persists any newly earned titles into [RewardsRepository]
 * idempotently, and returns per-title progress so the Rewards Shop can show clear
 * progress meters for locked titles.
 */
class EvaluateTitleUnlocksUseCase @Inject constructor(
    private val pointsRepository: PointsRepository,
    private val dicteeRepository: DicteeRepository,
    private val mathRepository: MathRepository,
    private val rewardsRepository: RewardsRepository,
) {
    suspend operator fun invoke(profileId: String): Map<String, TitleProgress> {
        val pointEvents = pointsRepository.getPointsForProfile(profileId).first()
        val currentBalance = pointsRepository.getTotalPoints(profileId).first()
        val dicteeLists = dicteeRepository.getListsForProfile(profileId).first()
        val mathSessions = mathRepository.getSessionsForProfile(profileId).first()
        val ownedIds = rewardsRepository.getOwnedRewards(profileId).first().map { it.id }.toSet()

        val earnedFromEvents = pointEvents
            .filter { it.points > 0 }
            .sumOf { it.points.toLong() }
        val lifetimeStars = maxOf(earnedFromEvents, currentBalance).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        val masteredWords = dicteeLists.sumOf { it.masteredCount }
        val hasSpeedDemon = mathSessions.any { it.avgResponseMs in 1L until SPEED_DEMON_THRESHOLD_MS }
        val longestStreak = calculateLongestDayStreak(pointEvents)
        val perfectMathCount = mathSessions.count { it.totalProblems > 0 && it.correctCount >= it.totalProblems }
        val perfectOtherCount = pointEvents.count { event ->
            event.source != PointSource.MATH &&
                (
                    event.reason.contains("100%", ignoreCase = true) ||
                        event.reason.contains("perfect", ignoreCase = true)
                    )
        }
        val perfectSessions = perfectMathCount + perfectOtherCount
        val practicedLanguages = buildSet {
            dicteeLists
                .filter { it.masteredCount > 0 && it.language.isNotBlank() }
                .forEach { add(it.language.trim().lowercase().take(2)) }
            if (pointEvents.any { it.source == PointSource.CONJUGATION || it.source == PointSource.GRAMMAR }) {
                add("fr")
            }
        }.size
        val challengeSessions = pointEvents.count { it.source == PointSource.CHALLENGE }

        val rawProgress = linkedMapOf<String, TitleProgress>()

        fun record(
            titleId: String,
            current: Int,
            target: Int,
        ) {
            val alreadyOwned = titleId in ownedIds
            val unlocked = alreadyOwned || current >= target
            val clampedCurrent = if (unlocked) maxOf(current, target) else current.coerceAtLeast(0)
            rawProgress[titleId] = TitleProgress(
                titleId = titleId,
                current = clampedCurrent.coerceAtMost(target),
                target = target,
                isUnlocked = unlocked,
            )
        }

        record(TITLE_RISING_STAR, lifetimeStars, RISING_STAR_TARGET)
        record(TITLE_WORD_WIZARD, masteredWords, WORD_WIZARD_TARGET)
        record(TITLE_SPEED_DEMON, if (hasSpeedDemon) 1 else 0, 1)
        record(TITLE_STREAK_CHAMPION, longestStreak, STREAK_CHAMPION_TARGET)
        record(TITLE_PERFECT_SCHOLAR, perfectSessions, PERFECT_SCHOLAR_TARGET)
        record(TITLE_STAR_COLLECTOR, lifetimeStars, STAR_COLLECTOR_TARGET)
        record(TITLE_POLYGLOT, practicedLanguages, POLYGLOT_TARGET)
        record(TITLE_TRUE_NORTH, challengeSessions, TRUE_NORTH_TARGET)
        record(TITLE_MIX_MASTER, challengeSessions, MIX_MASTER_TARGET)

        val otherUnlockedCount = rawProgress.values.count { it.isUnlocked }
        val otherTotalCount = rawProgress.size
        record(TITLE_GRAND_MASTER, otherUnlockedCount, otherTotalCount)

        // Persist newly unlocked titles idempotently so earned titles stay unlocked forever.
        for ((titleId, progress) in rawProgress) {
            if (progress.isUnlocked && titleId !in ownedIds) {
                val item = RewardCatalog.getItemById(titleId) ?: continue
                rewardsRepository.purchaseReward(profileId = profileId, reward = item)
            }
        }

        return rawProgress
    }

    internal fun calculateLongestDayStreak(
        events: List<PointEvent>,
        timeZone: TimeZone = TimeZone.currentSystemDefault(),
    ): Int {
        val activeDays = events
            .filter { it.source != PointSource.PURCHASE && it.source != PointSource.REDEMPTION }
            .map { it.timestamp.toLocalDateTime(timeZone).date }
            .toSet()
            .sorted()

        if (activeDays.isEmpty()) return 0

        var best = 1
        var current = 1
        for (index in 1 until activeDays.size) {
            val previous = activeDays[index - 1]
            val expectedNext = previous.plus(DatePeriod(days = 1))
            if (activeDays[index] == expectedNext) {
                current++
                if (current > best) best = current
            } else {
                current = 1
            }
        }
        return best
    }

    companion object {
        const val TITLE_RISING_STAR = "title_rising_star"
        const val TITLE_WORD_WIZARD = "title_word_wizard"
        const val TITLE_SPEED_DEMON = "title_speed_demon"
        const val TITLE_STREAK_CHAMPION = "title_streak_champion"
        const val TITLE_PERFECT_SCHOLAR = "title_perfect_scholar"
        const val TITLE_STAR_COLLECTOR = "title_star_collector"
        const val TITLE_POLYGLOT = "title_polyglot"
        const val TITLE_GRAND_MASTER = "title_grand_master"
        const val TITLE_TRUE_NORTH = "title_true_north"
        const val TITLE_MIX_MASTER = "title_mix_master"

        private const val RISING_STAR_TARGET = 100
        private const val WORD_WIZARD_TARGET = 25
        private const val SPEED_DEMON_THRESHOLD_MS = 3000L
        private const val STREAK_CHAMPION_TARGET = 7
        private const val PERFECT_SCHOLAR_TARGET = 10
        private const val STAR_COLLECTOR_TARGET = 5000
        private const val POLYGLOT_TARGET = 3
        private const val TRUE_NORTH_TARGET = 1
        private const val MIX_MASTER_TARGET = 5
    }
}
