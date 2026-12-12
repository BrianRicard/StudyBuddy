package com.studybuddy.app

import android.app.Application

// Playtest ships without ACRA or the GitHub sender on its runtime classpath.
internal fun Application.initializeCrashReporting() = Unit
