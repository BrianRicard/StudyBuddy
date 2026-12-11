package com.studybuddy.core.domain.repository

import com.studybuddy.core.common.constants.AppConstants
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf

/**
 * Provides the currently selected child profile ID reactively across all feature modules
 * so sibling switching immediately scopes stars, avatars, gardens, sessions, and stats.
 */
interface ActiveProfileProvider {
    fun observeActiveProfileId(): Flow<String>

    suspend fun currentProfileId(): String = observeActiveProfileId().first()

    companion object {
        /** Default provider used by legacy unit tests that don't exercise profile switching. */
        val Default: ActiveProfileProvider = object : ActiveProfileProvider {
            override fun observeActiveProfileId(): Flow<String> = flowOf(AppConstants.DEFAULT_PROFILE_ID)
        }
    }
}
