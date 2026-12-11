package com.studybuddy.core.domain.usecase.profile

import com.studybuddy.core.domain.model.AvatarConfig
import com.studybuddy.core.domain.model.Profile
import com.studybuddy.core.domain.model.RewardCatalog
import com.studybuddy.core.domain.repository.AvatarRepository
import com.studybuddy.core.domain.repository.ProfileRepository
import com.studybuddy.core.domain.repository.RewardsRepository
import com.studybuddy.core.domain.repository.SettingsRepository
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Clock

/** A child profile paired with its latest dressed-up [AvatarConfig]. */
data class ChildProfileSummary(
    val profile: Profile,
    val avatarConfig: AvatarConfig,
    val isActive: Boolean,
)

/**
 * Orchestrates sibling profile observation, switching, creation (with starter avatar & rewards),
 * and safe deletion (always retaining at least one child profile).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ManageProfilesUseCase @Inject constructor(
    private val profileRepository: ProfileRepository,
    private val avatarRepository: AvatarRepository,
    private val rewardsRepository: RewardsRepository,
    private val settingsRepository: SettingsRepository,
    private val clock: Clock = Clock.System,
) {
    fun observeProfiles(): Flow<List<ChildProfileSummary>> = combine(
        profileRepository.getAllProfiles(),
        settingsRepository.getActiveProfileId(),
    ) { profiles, activeId ->
        profiles to activeId
    }.flatMapLatest { (profiles, activeId) ->
        if (profiles.isEmpty()) {
            flowOf(emptyList())
        } else {
            val avatarFlows = profiles.map { profile ->
                avatarRepository.getAvatarConfig(profile.id).map { config ->
                    ChildProfileSummary(
                        profile = profile,
                        avatarConfig = config ?: profile.avatarConfig,
                        isActive = profile.id == activeId,
                    )
                }
            }
            combine(avatarFlows) { it.toList() }
        }
    }

    suspend fun switchProfile(profileId: String) {
        settingsRepository.setActiveProfileId(profileId)
    }

    suspend fun createProfile(
        name: String,
        bodyId: String,
    ): Profile? {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return null
        val locale = settingsRepository.getAppLocale().first()
        val now = clock.now()
        val id = UUID.randomUUID().toString()
        val starterAvatar = AvatarConfig.default().copy(bodyId = bodyId)
        val profile = Profile(
            id = id,
            name = trimmed,
            avatarConfig = starterAvatar,
            locale = locale,
            totalPoints = 0L,
            createdAt = now,
            updatedAt = now,
        )
        profileRepository.createProfile(profile)
        avatarRepository.saveAvatarConfig(id, starterAvatar)
        val starterIds = RewardCatalog.starterItemIds + RewardCatalog.characterRewardId(bodyId)
        starterIds.forEach { rewardId ->
            val item = RewardCatalog.getItemById(rewardId) ?: return@forEach
            rewardsRepository.purchaseReward(profileId = id, reward = item)
        }
        settingsRepository.setActiveProfileId(id)
        return profile
    }

    suspend fun deleteProfile(profileId: String): Boolean {
        val all = profileRepository.getAllProfiles().first()
        if (all.size <= 1) return false
        val activeId = settingsRepository.getActiveProfileId().first()
        if (activeId == profileId) {
            val fallback = all.firstOrNull { it.id != profileId } ?: return false
            settingsRepository.setActiveProfileId(fallback.id)
        }
        profileRepository.deleteProfile(profileId)
        return true
    }
}
