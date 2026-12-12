package com.studybuddy.core.domain.usecase.points

import com.studybuddy.core.domain.repository.PointsRepository
import com.studybuddy.core.domain.repository.SettingsRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CheckDailyChallengeUseCaseTest {
    @Test
    fun `daily activity goal uses completed sessions even when the first round awards many stars`() = runTest {
        val points = mockk<PointsRepository>()
        val settings = mockk<SettingsRepository>()
        every { points.getPointsToday("child") } returns flowOf(150)
        val sessions = MutableStateFlow(1)
        every { points.getSessionsToday("child") } returns sessions
        every { settings.getDailyGoal() } returns flowOf(2)

        val status = CheckDailyChallengeUseCase(points, settings)("child")
        assertEquals(DailyChallengeStatus(1, 2, false), status.first())
        sessions.value = 2
        assertEquals(DailyChallengeStatus(2, 2, true), status.first())
    }
}
