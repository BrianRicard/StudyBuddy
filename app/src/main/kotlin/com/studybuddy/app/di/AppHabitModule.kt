package com.studybuddy.app.di

import com.studybuddy.app.reminder.WorkManagerStudyReminderScheduler
import com.studybuddy.app.widget.AndroidHomeWidgetUpdater
import com.studybuddy.core.domain.repository.HomeWidgetUpdater
import com.studybuddy.core.domain.repository.StudyReminderScheduler
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AppHabitModule {

    @Binds
    @Singleton
    abstract fun bindStudyReminderScheduler(impl: WorkManagerStudyReminderScheduler): StudyReminderScheduler

    @Binds
    @Singleton
    abstract fun bindHomeWidgetUpdater(impl: AndroidHomeWidgetUpdater): HomeWidgetUpdater
}
