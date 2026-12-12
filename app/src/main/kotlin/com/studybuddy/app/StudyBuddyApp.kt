package com.studybuddy.app

import android.app.Application
import android.content.Context
import com.studybuddy.shared.tts.TtsManager
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class StudyBuddyApp : Application() {

    @Inject
    lateinit var ttsManager: TtsManager

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        initializeCrashReporting()
    }

    override fun onCreate() {
        super.onCreate()
        ttsManager.initialize()
    }
}
