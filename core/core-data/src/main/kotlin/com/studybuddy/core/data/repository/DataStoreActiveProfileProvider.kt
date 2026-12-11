package com.studybuddy.core.data.repository

import com.studybuddy.core.domain.repository.ActiveProfileProvider
import com.studybuddy.core.domain.repository.SettingsRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

@Singleton
class DataStoreActiveProfileProvider @Inject constructor(
    private val settingsRepository: SettingsRepository,
) : ActiveProfileProvider {
    override fun observeActiveProfileId(): Flow<String> = settingsRepository.getActiveProfileId()
}
