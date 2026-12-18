package com.studybuddy.feature.settings

import com.studybuddy.core.domain.model.AvatarConfig
import com.studybuddy.core.domain.model.PointSource
import com.studybuddy.core.domain.model.Profile
import com.studybuddy.core.domain.repository.ActiveProfileProvider
import com.studybuddy.core.domain.repository.AvatarRepository
import com.studybuddy.core.domain.repository.BackupRepository
import com.studybuddy.core.domain.repository.PointsRepository
import com.studybuddy.core.domain.repository.ProfileRepository
import com.studybuddy.core.domain.repository.SettingsRepository
import com.studybuddy.core.domain.repository.StudyReminderScheduler
import com.studybuddy.core.domain.usecase.points.RedeemPointsUseCase
import com.studybuddy.core.ui.navigation.StudyBuddyRoutes
import com.studybuddy.shared.points.AwardPointsUseCase
import com.studybuddy.shared.whisper.ModelDownloadManager
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.Instant
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val settingsRepository: SettingsRepository = mockk(relaxed = true)
    private val profileRepository: ProfileRepository = mockk()
    private val avatarRepository: AvatarRepository = mockk()
    private val backupRepository: BackupRepository = mockk(relaxed = true)
    private val awardPointsUseCase: AwardPointsUseCase = mockk(relaxed = true)
    private val pointsRepository: PointsRepository = mockk()
    private val modelDownloadManager: ModelDownloadManager = mockk(relaxed = true)
    private val studyReminderScheduler: StudyReminderScheduler = mockk(relaxed = true)

    private val testProfile = Profile(
        id = "default",
        name = "Test Kid",
        avatarConfig = AvatarConfig.default(),
        locale = "en",
        totalPoints = 100,
        createdAt = Instant.fromEpochMilliseconds(0),
        updatedAt = Instant.fromEpochMilliseconds(0),
    )

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        every { profileRepository.getActiveProfile() } returns flowOf(testProfile)
        every { profileRepository.getAllProfiles() } returns flowOf(listOf(testProfile))
        every { avatarRepository.getAvatarConfig(any()) } returns flowOf(AvatarConfig.default())
        every { settingsRepository.getAppLocale() } returns flowOf("en")
        every { settingsRepository.isSoundEnabled() } returns flowOf(true)
        every { settingsRepository.getDailyGoal() } returns flowOf(5)
        every { settingsRepository.isAccentStrict() } returns flowOf(false)
        every { settingsRepository.getSelectedTheme() } returns flowOf("sunset")
        every { settingsRepository.getParentPinHash() } returns flowOf(null)
        every { settingsRepository.getWhisperModel() } returns flowOf("")
        every { settingsRepository.getActiveProfileId() } returns flowOf("default")
        every { settingsRepository.isDailyReminderEnabled() } returns flowOf(false)
        every { settingsRepository.getDailyReminderHour() } returns flowOf(17)
        every { settingsRepository.getDailyReminderMinute() } returns flowOf(0)
        every { pointsRepository.getTotalPoints(any()) } returns flowOf(500L)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(activeProfile: ActiveProfileProvider = ActiveProfileProvider.Default) =
        SettingsViewModel(
            activeProfile = activeProfile,
            settingsRepository = settingsRepository,
            profileRepository = profileRepository,
            avatarRepository = avatarRepository,
            backupRepository = backupRepository,
            awardPointsUseCase = awardPointsUseCase,
            redeemPointsUseCase = RedeemPointsUseCase(pointsRepository),
            pointsRepository = pointsRepository,
            modelDownloadManager = modelDownloadManager,
            manageProfiles = com.studybuddy.core.domain.usecase.profile.ManageProfilesUseCase(
                profileRepository = profileRepository,
                avatarRepository = avatarRepository,
                rewardsRepository = mockk(relaxed = true),
                settingsRepository = settingsRepository,
            ),
            studyReminderScheduler = studyReminderScheduler,
        )

    @Test
    fun `init loads settings state`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals("en", state.locale)
        assertTrue(state.isSoundEnabled)
        assertEquals(5, state.dailyGoal)
        assertFalse(state.isAccentStrict)
    }

    @Test
    fun `set locale calls repository`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onIntent(SettingsIntent.SetLocale("fr"))
        advanceUntilIdle()

        coVerify { settingsRepository.setAppLocale("fr") }
    }

    @Test
    fun `toggle sound calls repository`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onIntent(SettingsIntent.ToggleSound)
        advanceUntilIdle()

        coVerify { settingsRepository.setSoundEnabled(false) }
    }

    @Test
    fun `set daily goal calls repository`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onIntent(SettingsIntent.SetDailyGoal(10))
        advanceUntilIdle()

        coVerify { settingsRepository.setDailyGoal(10) }
    }

    @Test
    fun `toggle accent strict calls repository`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onIntent(SettingsIntent.ToggleAccentStrict)
        advanceUntilIdle()

        coVerify { settingsRepository.setAccentStrict(true) }
    }

    @Test
    fun `open parent zone shows pin dialog when pin not set`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onIntent(SettingsIntent.OpenParentZone)
        advanceUntilIdle()

        assertTrue(viewModel.state.value.showPinDialog)
    }

    @Test
    fun `dismiss pin dialog clears dialog state`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onIntent(SettingsIntent.OpenParentZone)
        advanceUntilIdle()

        viewModel.onIntent(SettingsIntent.DismissPinDialog)
        advanceUntilIdle()

        assertFalse(viewModel.state.value.showPinDialog)
    }

    private fun unlock(viewModel: SettingsViewModel) {
        viewModel.onIntent(SettingsIntent.OpenParentZone)
        viewModel.onIntent(SettingsIntent.SetNewPin("1234"))
        assertTrue(viewModel.state.value.showParentZone)
    }

    @Test
    fun `a slow PIN read cannot be mistaken for an unset PIN`() = runTest {
        val pins = MutableSharedFlow<Int?>(replay = 1)
        every { settingsRepository.getParentPinHash() } returns pins
        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.onIntent(SettingsIntent.OpenParentZone)
        viewModel.onIntent(SettingsIntent.SetNewPin("1234"))
        assertFalse(viewModel.state.value.showPinDialog)
        assertFalse(viewModel.state.value.showParentZone)

        pins.emit("9876".hashCode())
        advanceUntilIdle()
        viewModel.onIntent(SettingsIntent.OpenParentZone)
        viewModel.onIntent(SettingsIntent.SetNewPin("1234"))
        viewModel.onIntent(SettingsIntent.SubmitPin("1234"))
        assertFalse(viewModel.state.value.showParentZone)
        viewModel.lockParentZone()
        viewModel.onIntent(SettingsIntent.SubmitPin("9876"))
        assertFalse(viewModel.state.value.showParentZone)
        coVerify(exactly = 0) { settingsRepository.setParentPinHash(any()) }
    }

    @Test
    fun `after leaving Settings the parent must unlock again for navigation and mutations`() = runTest {
        every { settingsRepository.getParentPinHash() } returns flowOf("1234".hashCode())
        val viewModel = createViewModel()
        val effects = mutableListOf<SettingsEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.toList(effects) }
        advanceUntilIdle()
        viewModel.onIntent(SettingsIntent.OpenParentZone)
        viewModel.onIntent(SettingsIntent.SubmitPin("1234"))
        viewModel.onIntent(SettingsIntent.NavigateToParentPlan)
        advanceUntilIdle()
        assertEquals(listOf(SettingsEffect.NavigateTo(StudyBuddyRoutes.PARENT_PLAN)), effects)

        viewModel.onIntent(SettingsIntent.RequestReset)
        viewModel.onIntent(SettingsIntent.OpenGiftPoints)
        viewModel.onIntent(SettingsIntent.OpenRedeemPoints)
        viewModel.onIntent(SettingsIntent.OpenAddGoalDialog)
        viewModel.lockParentZone()
        viewModel.onIntent(SettingsIntent.NavigateToParentPlan)
        viewModel.onIntent(SettingsIntent.NavigateToBackup)
        viewModel.onIntent(SettingsIntent.ConfirmReset("RESET"))
        viewModel.onIntent(SettingsIntent.ConfirmGiftPoints(100))
        viewModel.onIntent(SettingsIntent.AddParentGoal("Toy", 1, "🎈"))
        advanceUntilIdle()

        val state = viewModel.state.value
        assertFalse(state.showParentZone)
        assertFalse(state.showResetDialog)
        assertFalse(state.showGiftPointsDialog)
        assertFalse(state.showRedeemPointsDialog)
        assertFalse(state.showAddGoalDialog)
        assertEquals(1, effects.size)
        coVerify(exactly = 0) { backupRepository.resetDatabase() }
        coVerify(exactly = 0) { settingsRepository.setParentGoalsJson(any()) }
        coVerify(exactly = 0) { awardPointsUseCase(any(), any(), any(), any(), any()) }

        viewModel.onIntent(SettingsIntent.OpenParentZone)
        viewModel.onIntent(SettingsIntent.SubmitPin("1234"))
        viewModel.onIntent(SettingsIntent.NavigateToBackup)
        advanceUntilIdle()
        assertEquals(SettingsEffect.NavigateTo(StudyBuddyRoutes.BACKUP), effects.last())
    }

    @Test
    fun `switching children locks the zone and closes the profile deletion dialog`() = runTest {
        val selected = MutableStateFlow("default")
        val viewModel = createViewModel(object : ActiveProfileProvider {
            override fun observeActiveProfileId() = selected
        })
        advanceUntilIdle()
        unlock(viewModel)
        viewModel.onIntent(SettingsIntent.OpenProfileSwitcher)
        selected.value = "sibling"
        advanceUntilIdle()
        assertFalse(viewModel.state.value.showParentZone)
        assertFalse(viewModel.state.value.showProfileSwitcher)
    }

    @Test
    fun `request reset shows reset dialog`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        unlock(viewModel)
        viewModel.onIntent(SettingsIntent.RequestReset)
        advanceUntilIdle()

        assertTrue(viewModel.state.value.showResetDialog)
    }

    @Test
    fun `dismiss reset dialog clears state`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        unlock(viewModel)
        viewModel.onIntent(SettingsIntent.RequestReset)
        advanceUntilIdle()

        viewModel.onIntent(SettingsIntent.DismissResetDialog)
        advanceUntilIdle()

        assertFalse(viewModel.state.value.showResetDialog)
    }

    // --- Gift Points tests ---

    @Test
    fun `open gift points shows dialog`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        unlock(viewModel)
        viewModel.onIntent(SettingsIntent.OpenGiftPoints)
        advanceUntilIdle()

        assertTrue(viewModel.state.value.showGiftPointsDialog)
    }

    @Test
    fun `dismiss gift points dialog clears state`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        unlock(viewModel)
        viewModel.onIntent(SettingsIntent.OpenGiftPoints)
        advanceUntilIdle()

        viewModel.onIntent(SettingsIntent.DismissGiftPointsDialog)
        advanceUntilIdle()

        assertFalse(viewModel.state.value.showGiftPointsDialog)
    }

    @Test
    fun `confirm gift points awards points and closes dialog`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        unlock(viewModel)
        viewModel.onIntent(SettingsIntent.OpenGiftPoints)
        advanceUntilIdle()

        viewModel.onIntent(SettingsIntent.ConfirmGiftPoints(100))
        advanceUntilIdle()

        assertFalse(viewModel.state.value.showGiftPointsDialog)
        coVerify {
            awardPointsUseCase(
                profileId = any(),
                basePoints = 100,
                streak = 0,
                source = PointSource.GIFT,
                reason = "Gift from parent",
            )
        }
    }

    @Test
    fun `confirm gift points rejects zero amount`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        unlock(viewModel)
        viewModel.onIntent(SettingsIntent.OpenGiftPoints)
        advanceUntilIdle()

        viewModel.onIntent(SettingsIntent.ConfirmGiftPoints(0))
        advanceUntilIdle()

        // Dialog should still be open since 0 is invalid
        assertTrue(viewModel.state.value.showGiftPointsDialog)
    }

    @Test
    fun `confirm gift points rejects negative amount`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        unlock(viewModel)
        viewModel.onIntent(SettingsIntent.OpenGiftPoints)
        advanceUntilIdle()

        viewModel.onIntent(SettingsIntent.ConfirmGiftPoints(-50))
        advanceUntilIdle()

        assertTrue(viewModel.state.value.showGiftPointsDialog)
    }

    @Test
    fun `confirm gift points rejects amount exceeding max`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        unlock(viewModel)
        viewModel.onIntent(SettingsIntent.OpenGiftPoints)
        advanceUntilIdle()

        viewModel.onIntent(SettingsIntent.ConfirmGiftPoints(100_000))
        advanceUntilIdle()

        assertTrue(viewModel.state.value.showGiftPointsDialog)
    }

    @Test
    fun `point balance is observed from repository`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(500L, viewModel.state.value.currentPointBalance)
    }

    @Test
    fun `add, redeem, and delete parent savings goals persist to settingsRepository`() = runTest {
        every { settingsRepository.getParentGoalsJson() } returns flowOf("[]")
        coEvery { pointsRepository.addPointEvent(any()) } returns Unit
        val viewModel = createViewModel()
        advanceUntilIdle()

        unlock(viewModel)
        viewModel.onIntent(SettingsIntent.AddParentGoal("Pick Friday movie", 300, "🎬"))
        advanceUntilIdle()

        val added = viewModel.state.value.parentGoals
        assertEquals(1, added.size)
        assertEquals("Pick Friday movie", added.first().title)
        assertEquals(300, added.first().targetStars)
        assertFalse(added.first().isRedeemed)
        coVerify { settingsRepository.setParentGoalsJson(match { it.contains("Pick Friday movie") }) }

        // Child has 500 stars >= 300 -> redeeming succeeds and marks goal redeemed.
        val goalId = added.first().id
        viewModel.onIntent(SettingsIntent.RedeemParentGoal(goalId))
        advanceUntilIdle()

        assertTrue(viewModel.state.value.parentGoals.first().isRedeemed)
        coVerify { pointsRepository.addPointEvent(match { it.points == -300 && it.source == PointSource.REDEMPTION }) }

        // Deleting removes the goal cleanly.
        viewModel.onIntent(SettingsIntent.DeleteParentGoal(goalId))
        advanceUntilIdle()

        assertTrue(viewModel.state.value.parentGoals.isEmpty())
    }

    @Test
    fun `toggling daily reminder schedules and cancels via StudyReminderScheduler`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onIntent(SettingsIntent.SetDailyReminderEnabled(true))
        advanceUntilIdle()
        coVerify { settingsRepository.setDailyReminderEnabled(true) }
        verify { studyReminderScheduler.scheduleDailyReminder(17, 0) }

        viewModel.onIntent(SettingsIntent.SetDailyReminderEnabled(false))
        advanceUntilIdle()
        coVerify { settingsRepository.setDailyReminderEnabled(false) }
        verify { studyReminderScheduler.cancelDailyReminder() }
    }
}
