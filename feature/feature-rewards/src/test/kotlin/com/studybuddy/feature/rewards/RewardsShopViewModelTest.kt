package com.studybuddy.feature.rewards

import app.cash.turbine.test
import com.studybuddy.core.domain.model.AvatarConfig
import com.studybuddy.core.domain.model.RewardCatalog
import com.studybuddy.core.domain.repository.AvatarRepository
import com.studybuddy.core.domain.repository.PointsRepository
import com.studybuddy.core.domain.repository.RewardsRepository
import com.studybuddy.core.domain.repository.SettingsRepository
import com.studybuddy.core.domain.usecase.avatar.EvaluateTitleUnlocksUseCase
import com.studybuddy.core.domain.usecase.avatar.PurchaseItemUseCase
import com.studybuddy.core.domain.usecase.avatar.PurchaseResult
import com.studybuddy.core.domain.usecase.avatar.TitleProgress
import com.studybuddy.core.domain.usecase.points.GetTotalPointsUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RewardsShopViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val rewardsRepository: RewardsRepository = mockk()
    private val settingsRepository: SettingsRepository = mockk(relaxed = true)
    private val avatarRepository: AvatarRepository = mockk(relaxed = true)
    private val pointsRepository: PointsRepository = mockk(relaxed = true)
    private val purchaseItem: PurchaseItemUseCase = mockk()
    private val getTotalPoints: GetTotalPointsUseCase = mockk()
    private val evaluateTitleUnlocks: EvaluateTitleUnlocksUseCase = mockk()

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        every { rewardsRepository.getOwnedRewards(any()) } returns flowOf(emptyList())
        every { getTotalPoints(any()) } returns flowOf(300L)
        every { settingsRepository.getSelectedTheme() } returns flowOf("sunset")
        every { settingsRepository.getSelectedEffect() } returns flowOf("effect_confetti")
        every { settingsRepository.getSelectedSound() } returns flowOf("sound_chime")
        every { settingsRepository.getStreakFreezeCount() } returns flowOf(1)
        every { settingsRepository.getParentGoalsJson() } returns flowOf("[]")
        every { avatarRepository.getAvatarConfig(any()) } returns flowOf(AvatarConfig.default())
        coEvery { evaluateTitleUnlocks(any()) } returns mapOf(
            "title_rising_star" to TitleProgress("title_rising_star", 100, 100, true),
        )
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel() = RewardsShopViewModel(
        rewardsRepository = rewardsRepository,
        settingsRepository = settingsRepository,
        avatarRepository = avatarRepository,
        pointsRepository = pointsRepository,
        purchaseItemUseCase = purchaseItem,
        getTotalPointsUseCase = getTotalPoints,
        evaluateTitleUnlocksUseCase = evaluateTitleUnlocks,
    )

    @Test
    fun `init loads star balance, owned items, and evaluated title progress`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(300L, state.starBalance)
        assertTrue(state.ownedItemIds.containsAll(RewardCatalog.starterItemIds))
        assertTrue("title_rising_star" in state.ownedItemIds)
        assertEquals(false, state.isLoading)
    }

    @Test
    fun `init loads active theme, effect, and sound`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals("sunset", viewModel.state.value.activeTheme)
        assertEquals("effect_confetti", viewModel.state.value.activeEffect)
        assertEquals("sound_chime", viewModel.state.value.activeSound)
    }

    @Test
    fun `select tab updates state`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onIntent(RewardsShopIntent.SelectTab(RewardsTab.THEMES))
        advanceUntilIdle()

        assertEquals(RewardsTab.THEMES, viewModel.state.value.selectedTab)
    }

    @Test
    fun `request purchase shows dialog`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        val item = RewardCatalog.getItemById("theme_ocean")!!
        viewModel.onIntent(RewardsShopIntent.RequestPurchase(item))
        advanceUntilIdle()

        assertNotNull(viewModel.state.value.showPurchaseDialog)
        assertEquals("theme_ocean", viewModel.state.value.showPurchaseDialog?.id)
    }

    @Test
    fun `dismiss dialog clears purchase dialog`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        val item = RewardCatalog.getItemById("theme_ocean")!!
        viewModel.onIntent(RewardsShopIntent.RequestPurchase(item))
        advanceUntilIdle()

        viewModel.onIntent(RewardsShopIntent.DismissDialog)
        advanceUntilIdle()

        assertNull(viewModel.state.value.showPurchaseDialog)
        assertNull(viewModel.state.value.purchaseError)
    }

    @Test
    fun `confirm purchase success clears dialog and emits effect`() = runTest {
        coEvery { purchaseItem(any(), any()) } returns PurchaseResult.Success

        val viewModel = createViewModel()
        advanceUntilIdle()

        val item = RewardCatalog.getItemById("theme_ocean")!!
        viewModel.onIntent(RewardsShopIntent.RequestPurchase(item))
        advanceUntilIdle()

        viewModel.effects.test {
            viewModel.onIntent(RewardsShopIntent.ConfirmPurchase)
            advanceUntilIdle()

            val effect = awaitItem()
            assertTrue(effect is RewardsShopEffect.PurchaseSuccess)
            assertEquals("Ocean", (effect as RewardsShopEffect.PurchaseSuccess).itemName)
        }

        assertNull(viewModel.state.value.showPurchaseDialog)
    }

    @Test
    fun `confirm purchase insufficient points shows error`() = runTest {
        coEvery { purchaseItem(any(), any()) } returns PurchaseResult.InsufficientPoints(needed = 50)

        val viewModel = createViewModel()
        advanceUntilIdle()

        val item = RewardCatalog.getItemById("theme_galaxy")!!
        viewModel.onIntent(RewardsShopIntent.RequestPurchase(item))
        advanceUntilIdle()

        viewModel.onIntent(RewardsShopIntent.ConfirmPurchase)
        advanceUntilIdle()

        assertNotNull(viewModel.state.value.purchaseError)
        assertTrue(viewModel.state.value.purchaseError!!.contains("50"))
    }

    @Test
    fun `activate theme calls settings repository`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onIntent(RewardsShopIntent.ActivateTheme("ocean"))
        advanceUntilIdle()

        coVerify { settingsRepository.setSelectedTheme("ocean") }
    }

    @Test
    fun `activate theme emits ThemeChanged effect`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.effects.test {
            viewModel.onIntent(RewardsShopIntent.ActivateTheme("forest"))
            advanceUntilIdle()

            val effect = awaitItem()
            assertTrue(effect is RewardsShopEffect.ThemeChanged)
            assertEquals("forest", (effect as RewardsShopEffect.ThemeChanged).themeId)
        }
    }

    @Test
    fun `activate effect persists selection and triggers preview`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onIntent(RewardsShopIntent.ActivateEffect("effect_fireworks"))
        advanceUntilIdle()

        coVerify { settingsRepository.setSelectedEffect("effect_fireworks") }
        assertEquals("effect_fireworks", viewModel.state.value.activeEffect)
        assertEquals("effect_fireworks", viewModel.state.value.previewEffectId)

        viewModel.onIntent(RewardsShopIntent.DismissEffectPreview)
        assertNull(viewModel.state.value.previewEffectId)
    }

    @Test
    fun `activate sound persists selection and emits PlaySound effect`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.effects.test {
            viewModel.onIntent(RewardsShopIntent.ActivateSound("sound_fanfare"))
            advanceUntilIdle()

            val effect = awaitItem()
            assertTrue(effect is RewardsShopEffect.PlaySound)
            assertEquals("sound_fanfare", (effect as RewardsShopEffect.PlaySound).soundId)
        }

        coVerify { settingsRepository.setSelectedSound("sound_fanfare") }
        assertEquals("sound_fanfare", viewModel.state.value.activeSound)
    }

    @Test
    fun `equip title persists to avatar repository and toggles off when tapped again`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onIntent(RewardsShopIntent.EquipTitle("title_rising_star"))
        advanceUntilIdle()

        assertEquals("title_rising_star", viewModel.state.value.equippedTitle)
        coVerify {
            avatarRepository.saveAvatarConfig(
                profileId = any(),
                config = match { it.equippedTitle == "title_rising_star" },
            )
        }

        // Tapping the same equipped title unequips it
        viewModel.onIntent(RewardsShopIntent.EquipTitle("title_rising_star"))
        advanceUntilIdle()

        assertNull(viewModel.state.value.equippedTitle)
        coVerify {
            avatarRepository.saveAvatarConfig(
                profileId = any(),
                config = match { it.equippedTitle == null },
            )
        }
    }

    @Test
    fun `default tab is AVATAR`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(RewardsTab.AVATAR, viewModel.state.value.selectedTab)
    }

    @Test
    fun `buy streak freeze deducts stars, increments count, and emits effect`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.effects.test {
            viewModel.onIntent(RewardsShopIntent.BuyStreakFreeze)
            advanceUntilIdle()

            assertEquals(RewardsShopEffect.FreezePurchased, awaitItem())
        }

        coVerify { pointsRepository.deductPoints("default", 75, any()) }
        coVerify { settingsRepository.setStreakFreezeCount(2) }
    }

    @Test
    fun `buy streak freeze does nothing when already at max capacity`() = runTest {
        every { settingsRepository.getStreakFreezeCount() } returns flowOf(3)
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onIntent(RewardsShopIntent.BuyStreakFreeze)
        advanceUntilIdle()

        coVerify(exactly = 0) { pointsRepository.deductPoints(any(), any(), any()) }
        coVerify(exactly = 0) { settingsRepository.setStreakFreezeCount(any()) }
    }
}
