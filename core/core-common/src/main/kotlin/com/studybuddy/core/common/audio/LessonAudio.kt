package com.studybuddy.core.common.audio

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Speech prompts and microphone capture take priority over decorative game audio. */
object LessonAudio {
    private val _active = MutableStateFlow(false)
    val active = _active.asStateFlow()
    private var speaking = false
    private var recordings = 0

    @Synchronized
    fun setSpeaking(value: Boolean) {
        speaking = value
        _active.value = speaking || recordings > 0
    }

    suspend fun <T> whileRecording(block: suspend () -> T): T {
        adjustRecordings(1)
        return try {
            block()
        } finally {
            adjustRecordings(-1)
        }
    }

    @Synchronized
    private fun adjustRecordings(delta: Int) {
        recordings += delta
        _active.value = speaking || recordings > 0
    }
}
