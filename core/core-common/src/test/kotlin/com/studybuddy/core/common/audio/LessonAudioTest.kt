package com.studybuddy.core.common.audio

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LessonAudioTest {
    @Test
    fun `recording and speech independently suppress game audio`() = runTest {
        try {
            LessonAudio.setSpeaking(true)
            assertTrue(LessonAudio.active.value)
            LessonAudio.whileRecording {
                LessonAudio.setSpeaking(false)
                assertTrue(LessonAudio.active.value)
            }
            assertFalse(LessonAudio.active.value)
            LessonAudio.whileRecording { LessonAudio.setSpeaking(true) }
            assertTrue(LessonAudio.active.value)
        } finally {
            LessonAudio.setSpeaking(false)
        }
    }

    @Test
    fun `recording cancellation frees the audio channel`() = runTest {
        runCatching {
            LessonAudio.whileRecording { throw CancellationException("microphone interrupted") }
        }
        assertFalse(LessonAudio.active.value)
    }
}
