package com.studybuddy.core.ui.animation

import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode

internal val LocalReducedMotion = compositionLocalOf<Boolean?> { null }

/** Subscribe once at the theme root, even for grids containing dozens of animated items. */
@Composable
internal fun systemReducedMotion(): Boolean {
    if (LocalInspectionMode.current) return true
    val resolver = LocalContext.current.contentResolver
    val key = Settings.Global.ANIMATOR_DURATION_SCALE
    fun readSetting() = Settings.Global.getFloat(resolver, key, 1f) == 0f
    val initial = remember(resolver) { readSetting() }
    return produceState(initial, resolver) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                value = readSetting()
            }
        }
        resolver.registerContentObserver(Settings.Global.getUriFor(key), false, observer)
        value = readSetting()
        awaitDispose { resolver.unregisterContentObserver(observer) }
    }.value
}

@Composable
fun isReducedMotionEnabled(): Boolean = LocalReducedMotion.current ?: systemReducedMotion()
