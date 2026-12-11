package com.studybuddy.core.domain.usecase.profile

import com.studybuddy.core.domain.model.AvatarConfig
import com.studybuddy.core.domain.model.Profile
import com.studybuddy.core.domain.repository.AvatarRepository
import com.studybuddy.core.domain.repository.ProfileRepository
import com.studybuddy.core.domain.repository.RewardsRepository
import com.studybuddy.core.domain.repository.SettingsRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ManageProfilesUseCaseTest {

    private val profileRepository: ProfileRepository = mockk(relaxed = true)
    private val avatarRepository: AvatarRepository = mockk(relaxed = true)
    private val rewardsRepository: RewardsRepository = mockk(relaxed = true)
    private val settingsRepository: SettingsRepository = mockk(relaxed = true)
    private val fixedClock = object : Clock {
        override fun now(): Instant = Instant.fromEpochMilliseconds(1_750_000_000_000)
    }

    private val useCase = ManageProfilesUseCase(
        profileRepository = profileRepository,
        avatarRepository = avatarRepository,
        rewardsRepository = rewardsRepository,
        settingsRepository = settingsRepository,
        clock = fixedClock,
    )

    private fun sampleProfile(
        id: String,
        name: String,
        bodyId: String = "fox",
    ) = Profile(
        id = id,
        name = name,
        avatarConfig = AvatarConfig.default().copy(bodyId = bodyId),
        locale = "fr",
        totalPoints = 0,
        createdAt = fixedClock.now(),
        updatedAt = fixedClock.now(),
    )

    @Test
    fun `createProfile persists profile, avatar, starter rewards, and activates new profile`() = runTest {
        every { settingsRepository.getAppLocale() } returns flowOf("fr")
        coEvery { rewardsRepository.purchaseReward(any(), any()) } returns Unit

        val blank = useCase.createProfile("   ", "panda")
        assertNull(blank)

        val created = useCase.createProfile("  Emma  ", "panda")
        assertNotNull(created)
        assertEquals("Emma", created!!.name)
        assertEquals("panda", created.avatarConfig.bodyId)

        coVerify { profileRepository.createProfile(created) }
        coVerify { avatarRepository.saveAvatarConfig(created.id, created.avatarConfig) }
        coVerify(atLeast = 1) { rewardsRepository.purchaseReward(created.id, any()) }
        coVerify { settingsRepository.setActiveProfileId(created.id) }
    }

    @Test
    fun `deleteProfile refuses when only one profile exists and switches active when deleting active`() = runTest {
        val p1 = sampleProfile("default", "Emma")
        val p2 = sampleProfile("sib-2", "Lucas")

        every { profileRepository.getAllProfiles() } returns flowOf(listOf(p1))
        assertFalse(useCase.deleteProfile("default"))
        coVerify(exactly = 0) { profileRepository.deleteProfile(any()) }

        every { profileRepository.getAllProfiles() } returns flowOf(listOf(p1, p2))
        every { settingsRepository.getActiveProfileId() } returns flowOf("sib-2")
        assertTrue(useCase.deleteProfile("sib-2"))
        coVerify { settingsRepository.setActiveProfileId("default") }
        coVerify { profileRepository.deleteProfile("sib-2") }
    }

    @Test
    fun `observeProfiles pairs each profile with its latest avatar config and marks active`() = runTest {
        val p1 = sampleProfile("default", "Emma", "bunny")
        val p2 = sampleProfile("sib-2", "Lucas", "fox")
        val dressedLucas = AvatarConfig.default().copy(bodyId = "fox", hatId = "hat_crown")

        every { profileRepository.getAllProfiles() } returns flowOf(listOf(p1, p2))
        every { settingsRepository.getActiveProfileId() } returns flowOf("sib-2")
        every { avatarRepository.getAvatarConfig("default") } returns flowOf(null)
        every { avatarRepository.getAvatarConfig("sib-2") } returns flowOf(dressedLucas)

        val list = useCase.observeProfiles().first()
        assertEquals(2, list.size)
        assertFalse(list[0].isActive)
        assertEquals("bunny", list[0].avatarConfig.bodyId)
        assertTrue(list[1].isActive)
        assertEquals("hat_crown", list[1].avatarConfig.hatId)
    }
}
