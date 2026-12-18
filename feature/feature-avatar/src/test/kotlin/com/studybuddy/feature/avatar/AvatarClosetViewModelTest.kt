package com.studybuddy.feature.avatar

import app.cash.turbine.test
import com.studybuddy.core.domain.model.AvatarConfig
import com.studybuddy.core.domain.model.RewardCatalog
import com.studybuddy.core.domain.model.RewardCategory
import com.studybuddy.core.domain.repository.ActiveProfileProvider
import com.studybuddy.core.domain.repository.RewardsRepository
import com.studybuddy.core.domain.usecase.avatar.GetAvatarConfigUseCase
import com.studybuddy.core.domain.usecase.avatar.PurchaseItemUseCase
import com.studybuddy.core.domain.usecase.avatar.PurchaseResult
import com.studybuddy.core.domain.usecase.avatar.UpdateAvatarUseCase
import com.studybuddy.core.domain.usecase.points.GetTotalPointsUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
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
class AvatarClosetViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val getAvatarConfig: GetAvatarConfigUseCase = mockk()
    private val updateAvatar: UpdateAvatarUseCase = mockk(relaxed = true)
    private val purchaseItem: PurchaseItemUseCase = mockk()
    private val getTotalPoints: GetTotalPointsUseCase = mockk()
    private val rewardsRepository: RewardsRepository = mockk()

    private val defaultConfig = AvatarConfig(
        bodyId = "bunny",
        hatId = "hat_none",
        faceId = "face_none",
        outfitId = "outfit_none",
        petId = "pet_none",
    )

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        every { getAvatarConfig(any()) } returns flowOf(defaultConfig)
        every { rewardsRepository.getOwnedRewards(any()) } returns flowOf(emptyList())
        every { getTotalPoints(any()) } returns flowOf(200L)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(activeProfile: ActiveProfileProvider = ActiveProfileProvider.Default) =
        AvatarClosetViewModel(
            getAvatarConfigUseCase = getAvatarConfig,
            updateAvatarUseCase = updateAvatar,
            purchaseItemUseCase = purchaseItem,
            getTotalPointsUseCase = getTotalPoints,
            rewardsRepository = rewardsRepository,
            activeProfile = activeProfile,
        )

    @Test
    fun `init loads avatar config and star balance`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(defaultConfig, state.avatarConfig)
        assertEquals(200L, state.starBalance)
        assertEquals(false, state.isLoading)
    }

    @Test
    fun `init includes starter items as owned`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.state.value
        assertTrue(state.ownedItemIds.containsAll(RewardCatalog.starterItemIds))
    }

    @Test
    fun `owned character preview changes the saved buddy only after Wear`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        // squirrel is a free starter character
        viewModel.onIntent(AvatarClosetIntent.SelectCharacter("squirrel"))
        advanceUntilIdle()

        assertEquals("char_squirrel", viewModel.state.value.previewItem?.id)
        assertEquals(defaultConfig, viewModel.state.value.avatarConfig)
        coVerify(exactly = 0) { updateAvatar(any(), any()) }

        viewModel.onIntent(AvatarClosetIntent.WearPreview)
        advanceUntilIdle()
        assertEquals("squirrel", viewModel.state.value.avatarConfig?.bodyId)
        coVerify {
            updateAvatar(
                profileId = any(),
                config = match { it.bodyId == "squirrel" },
            )
        }
    }

    @Test
    fun `unowned character can be previewed without opening checkout`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        // unicorn is not a starter character
        viewModel.onIntent(AvatarClosetIntent.SelectCharacter("unicorn"))
        advanceUntilIdle()

        assertEquals("char_unicorn", viewModel.state.value.previewItem?.id)
        assertNull(viewModel.state.value.showPurchaseDialog)
        coVerify(exactly = 0) { purchaseItem(any(), any()) }
    }

    @Test
    fun `select unowned character does not change bodyId`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onIntent(AvatarClosetIntent.SelectCharacter("dragon"))
        viewModel.onIntent(AvatarClosetIntent.WearPreview)
        advanceUntilIdle()

        assertEquals("bunny", viewModel.state.value.avatarConfig?.bodyId)
        coVerify(exactly = 0) { updateAvatar(any(), any()) }
    }

    @Test
    fun `wearing the same accessory twice removes it without spending stars`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()
        val party = AvatarClosetIntent.SelectAccessory(RewardCategory.HAT, "hat_party")
        viewModel.onIntent(party)
        assertEquals(defaultConfig, viewModel.state.value.avatarConfig)
        viewModel.onIntent(AvatarClosetIntent.WearPreview)
        advanceUntilIdle()
        assertEquals("hat_party", viewModel.state.value.avatarConfig?.hatId)

        viewModel.onIntent(party)
        viewModel.onIntent(AvatarClosetIntent.WearPreview)
        advanceUntilIdle()
        assertEquals(defaultConfig, viewModel.state.value.avatarConfig)
        coVerify(exactly = 1) { updateAvatar("default", defaultConfig.copy(hatId = "hat_party")) }
        coVerify(exactly = 1) { updateAvatar("default", defaultConfig) }
        coVerify(exactly = 0) { purchaseItem(any(), any()) }
    }

    @Test
    fun `an owned hat cannot be worn over built-in headgear`() = runTest {
        val duck = defaultConfig.copy(bodyId = "hockey_duck")
        every { getAvatarConfig(any()) } returns flowOf(duck)
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onIntent(AvatarClosetIntent.SelectAccessory(RewardCategory.HAT, "hat_party"))
        viewModel.onIntent(AvatarClosetIntent.WearPreview)
        advanceUntilIdle()
        assertEquals(duck, viewModel.state.value.avatarConfig)
        coVerify(exactly = 0) { updateAvatar(any(), any()) }
    }

    @Test
    fun `changing profile discards the previous child's fitting and checkout`() = runTest {
        val profile = MutableStateFlow("A")
        val viewModel = createViewModel(object : ActiveProfileProvider {
            override fun observeActiveProfileId() = profile
        })
        advanceUntilIdle()
        val cap = requireNotNull(RewardCatalog.getItemById("hat_cap"))
        viewModel.onIntent(AvatarClosetIntent.SelectAccessory(cap.category, cap.id))
        viewModel.onIntent(AvatarClosetIntent.RequestPurchase(cap))
        assertNotNull(viewModel.state.value.showPurchaseDialog)

        profile.value = "B"
        advanceUntilIdle()
        assertNull(viewModel.state.value.previewItem)
        assertNull(viewModel.state.value.showPurchaseDialog)
        viewModel.onIntent(AvatarClosetIntent.ConfirmPurchase)
        advanceUntilIdle()
        coVerify(exactly = 0) { purchaseItem(any(), any()) }
    }

    @Test
    fun `request purchase shows purchase dialog`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        val unicorn = RewardCatalog.getCharacterItem("unicorn")!!
        viewModel.onIntent(AvatarClosetIntent.RequestPurchase(unicorn))
        advanceUntilIdle()

        assertNotNull(viewModel.state.value.showPurchaseDialog)
        assertEquals("char_unicorn", viewModel.state.value.showPurchaseDialog?.id)
    }

    @Test
    fun `dismiss purchase dialog clears dialog`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        val unicorn = RewardCatalog.getCharacterItem("unicorn")!!
        viewModel.onIntent(AvatarClosetIntent.RequestPurchase(unicorn))
        advanceUntilIdle()
        assertNotNull(viewModel.state.value.showPurchaseDialog)

        viewModel.onIntent(AvatarClosetIntent.DismissPurchaseDialog)
        advanceUntilIdle()

        assertNull(viewModel.state.value.showPurchaseDialog)
    }

    @Test
    fun `confirm purchase success auto-equips character and emits effect`() = runTest {
        coEvery { purchaseItem(any(), any()) } returns PurchaseResult.Success
        every { getTotalPoints(any()) } returns flowOf(800L)

        val viewModel = createViewModel()
        advanceUntilIdle()

        val dragon = RewardCatalog.getCharacterItem("dragon")!!
        viewModel.onIntent(AvatarClosetIntent.RequestPurchase(dragon))
        advanceUntilIdle()

        viewModel.effects.test {
            viewModel.onIntent(AvatarClosetIntent.ConfirmPurchase)
            viewModel.onIntent(AvatarClosetIntent.ConfirmPurchase)
            advanceUntilIdle()

            val effect = awaitItem()
            assertTrue(effect is AvatarClosetEffect.PurchaseSuccess)
            assertEquals("Dragon", (effect as AvatarClosetEffect.PurchaseSuccess).itemName)
        }

        // Character should be auto-equipped
        assertEquals("dragon", viewModel.state.value.avatarConfig?.bodyId)
        coVerify(exactly = 1) { purchaseItem("default", dragon) }
        coVerify(exactly = 1) { updateAvatar("default", match { it.bodyId == "dragon" }) }
        // Dialog should be dismissed
        assertNull(viewModel.state.value.showPurchaseDialog)
    }

    @Test
    fun `confirm purchase insufficient points shows error`() = runTest {
        coEvery { purchaseItem(any(), any()) } returns PurchaseResult.InsufficientPoints(needed = 30)

        val viewModel = createViewModel()
        advanceUntilIdle()

        val dragon = RewardCatalog.getCharacterItem("dragon")!!
        viewModel.onIntent(AvatarClosetIntent.RequestPurchase(dragon))
        advanceUntilIdle()

        viewModel.onIntent(AvatarClosetIntent.ConfirmPurchase)
        advanceUntilIdle()

        assertEquals(30L, viewModel.state.value.missingStars)
        // Dialog should still be showing
        assertNotNull(viewModel.state.value.showPurchaseDialog)
    }

    @Test
    fun `init with null avatar config uses default and finishes loading`() = runTest {
        every { getAvatarConfig(any()) } returns flowOf(null)
        every { rewardsRepository.getOwnedRewards(any()) } returns flowOf(emptyList())
        every { getTotalPoints(any()) } returns flowOf(100L)

        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(
            false,
            state.isLoading,
            "isLoading must become false even when avatar config is null",
        )
        assertNotNull(
            state.avatarConfig,
            "avatarConfig must be non-null (default) when use case returns null",
        )
        assertEquals(
            defaultConfig,
            state.avatarConfig,
            "avatarConfig must be the normalized default config when use case returns null",
        )
        assertEquals(100L, state.starBalance)
    }

    @Test
    fun `free starter characters are selectable without purchase`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        listOf("bunny", "squirrel", "dog").forEach { bodyId ->
            viewModel.onIntent(AvatarClosetIntent.SelectCharacter(bodyId))
            viewModel.onIntent(AvatarClosetIntent.WearPreview)
            advanceUntilIdle()

            assertEquals(
                bodyId,
                viewModel.state.value.avatarConfig?.bodyId,
                "Starter character $bodyId should be directly selectable",
            )
            assertNull(
                viewModel.state.value.showPurchaseDialog,
                "No purchase dialog for free character $bodyId",
            )
        }
    }
}
