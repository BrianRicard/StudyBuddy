package com.studybuddy.core.ui.animation

import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateOf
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
    val reducedMotion = remember(resolver) { mutableStateOf(readSetting()) }
    DisposableEffect(resolver) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                reducedMotion.value = readSetting()
            }
        }
        resolver.registerContentObserver(Settings.Global.getUriFor(key), false, observer)
        reducedMotion.value = readSetting()
        onDispose { resolver.unregisterContentObserver(observer) }
    }
    return reducedMotion.value
}

@Composable
fun isReducedMotionEnabled(): Boolean = LocalReducedMotion.current ?: systemReducedMotion()
