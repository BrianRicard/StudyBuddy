package com.studybuddy.core.domain.usecase.avatar

import com.studybuddy.core.domain.model.DicteeList
import com.studybuddy.core.domain.model.Difficulty
import com.studybuddy.core.domain.model.MathSession
import com.studybuddy.core.domain.model.Operator
import com.studybuddy.core.domain.model.PointEvent
import com.studybuddy.core.domain.model.PointSource
import com.studybuddy.core.domain.model.RewardCatalog
import com.studybuddy.core.domain.model.RewardItem
import com.studybuddy.core.domain.repository.DicteeRepository
import com.studybuddy.core.domain.repository.MathRepository
import com.studybuddy.core.domain.repository.PointsRepository
import com.studybuddy.core.domain.repository.RewardsRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Instant
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class EvaluateTitleUnlocksUseCaseTest {

    private val pointsRepository: PointsRepository = mockk()
    private val dicteeRepository: DicteeRepository = mockk()
    private val mathRepository: MathRepository = mockk()
    private val rewardsRepository: RewardsRepository = mockk()

    private lateinit var useCase: EvaluateTitleUnlocksUseCase

    @BeforeEach
    fun setup() {
        every { pointsRepository.getPointsForProfile(any()) } returns flowOf(emptyList())
        every { pointsRepository.getTotalPoints(any()) } returns flowOf(0L)
        every { dicteeRepository.getListsForProfile(any()) } returns flowOf(emptyList())
        every { mathRepository.getSessionsForProfile(any()) } returns flowOf(emptyList())
        every { rewardsRepository.getOwnedRewards(any()) } returns flowOf(emptyList())
        coEvery { rewardsRepository.purchaseReward(any(), any()) } returns Unit

        useCase = EvaluateTitleUnlocksUseCase(
            pointsRepository = pointsRepository,
            dicteeRepository = dicteeRepository,
            mathRepository = mathRepository,
            rewardsRepository = rewardsRepository,
        )
    }

    @Test
    fun `fresh profile has zero titles unlocked and tracks progress for all 10 titles`() = runTest {
        val result = useCase("profile-1")

        assertEquals(RewardCatalog.titles.size, result.size)
        assertTrue(result.values.none { it.isUnlocked })
        coVerify(exactly = 0) { rewardsRepository.purchaseReward(any(), any()) }
    }

    @Test
    fun `grammar still counts as French practice for the polyglot title`() = runTest {
        every { pointsRepository.getPointsForProfile("p1") } returns flowOf(
            listOf(pointEvent(PointSource.GRAMMAR, 10, dayOffset = 0)),
        )

        val result = useCase("p1")

        assertEquals(1, result[EvaluateTitleUnlocksUseCase.TITLE_POLYGLOT]!!.current)
    }

    @Test
    fun `rising star unlocks from lifetime earned stars even after spending balance`() = runTest {
        val events = listOf(
            pointEvent(PointSource.MATH, 120, dayOffset = 0),
            pointEvent(PointSource.PURCHASE, -100, dayOffset = 0),
        )
        every { pointsRepository.getPointsForProfile("p1") } returns flowOf(events)
        every { pointsRepository.getTotalPoints("p1") } returns flowOf(20L)

        val result = useCase("p1")

        assertTrue(result[EvaluateTitleUnlocksUseCase.TITLE_RISING_STAR]!!.isUnlocked)
        assertFalse(result[EvaluateTitleUnlocksUseCase.TITLE_STAR_COLLECTOR]!!.isUnlocked)
        assertEquals(120, result[EvaluateTitleUnlocksUseCase.TITLE_STAR_COLLECTOR]!!.current)
        coVerify(exactly = 1) {
            rewardsRepository.purchaseReward("p1", match { it.id == EvaluateTitleUnlocksUseCase.TITLE_RISING_STAR })
        }
    }

    @Test
    fun `already owned titles are not re-inserted on subsequent evaluations`() = runTest {
        val risingStarItem = RewardCatalog.getItemById(EvaluateTitleUnlocksUseCase.TITLE_RISING_STAR)!!
        every { pointsRepository.getTotalPoints("p1") } returns flowOf(200L)
        every { rewardsRepository.getOwnedRewards("p1") } returns flowOf(listOf(risingStarItem))

        val result = useCase("p1")

        assertTrue(result[EvaluateTitleUnlocksUseCase.TITLE_RISING_STAR]!!.isUnlocked)
        coVerify(exactly = 0) { rewardsRepository.purchaseReward(any(), any()) }
    }

    @Test
    fun `all 9 core titles unlock Grand Master automatically`() = runTest {
        val events = (0 until 7).map { day ->
            pointEvent(
                source = if (day < 5) PointSource.CHALLENGE else PointSource.CONJUGATION,
                points = 800,
                dayOffset = day,
            )
        }
        val lists = listOf(
            dicteeList("en", masteredCount = 10),
            dicteeList("fr", masteredCount = 10),
            dicteeList("de", masteredCount = 6),
        )
        val sessions = (1..10).map { idx ->
            mathSession(
                id = "m$idx",
                total = 10,
                correct = 10,
                avgResponseMs = if (idx == 1) 2_100L else 4_500L,
            )
        }
        every { pointsRepository.getPointsForProfile("p1") } returns flowOf(events)
        every { pointsRepository.getTotalPoints("p1") } returns flowOf(5_600L)
        every { dicteeRepository.getListsForProfile("p1") } returns flowOf(lists)
        every { mathRepository.getSessionsForProfile("p1") } returns flowOf(sessions)

        val result = useCase("p1")

        RewardCatalog.titles.forEach { title ->
            assertTrue(result[title.id]!!.isUnlocked, "Expected ${title.id} to be unlocked")
        }
        coVerify(exactly = 10) { rewardsRepository.purchaseReward("p1", any<RewardItem>()) }
    }

    @Test
    fun `unpracticed seeded dictee lists do not unlock Polyglot`() = runTest {
        val lists = listOf(
            dicteeList("en", masteredCount = 0),
            dicteeList("fr", masteredCount = 0),
            dicteeList("de", masteredCount = 0),
        )
        every { dicteeRepository.getListsForProfile("p1") } returns flowOf(lists)

        val result = useCase("p1")

        assertFalse(result[EvaluateTitleUnlocksUseCase.TITLE_POLYGLOT]!!.isUnlocked)
        assertEquals(0, result[EvaluateTitleUnlocksUseCase.TITLE_POLYGLOT]!!.current)
    }

    private fun pointEvent(
        source: PointSource,
        points: Int,
        dayOffset: Int,
    ): PointEvent {
        // 2026-01-01T12:00:00Z + dayOffset days
        val baseEpochSec = 1_767_268_800L + dayOffset * 86_400L
        return PointEvent(
            id = "e-$source-$dayOffset-$points",
            profileId = "p1",
            source = source,
            points = points,
            reason = "test",
            timestamp = Instant.fromEpochSeconds(baseEpochSec),
        )
    }

    private fun dicteeList(
        language: String,
        masteredCount: Int,
    ): DicteeList {
        val now = Instant.fromEpochSeconds(1_767_268_800L)
        return DicteeList(
            id = "list-$language",
            profileId = "p1",
            title = "List $language",
            language = language,
            wordCount = maxOf(masteredCount, 10),
            masteredCount = masteredCount,
            createdAt = now,
            updatedAt = now,
        )
    }

    private fun mathSession(
        id: String,
        total: Int,
        correct: Int,
        avgResponseMs: Long,
    ): MathSession = MathSession(
        id = id,
        profileId = "p1",
        operators = setOf(Operator.PLUS),
        numberRange = 1..10,
        totalProblems = total,
        correctCount = correct,
        bestStreak = correct,
        avgResponseMs = avgResponseMs,
        difficulty = Difficulty.EASY,
        completedAt = Instant.fromEpochSeconds(1_767_268_800L),
    )
}
