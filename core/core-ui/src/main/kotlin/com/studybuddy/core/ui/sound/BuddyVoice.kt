package com.studybuddy.core.ui.sound

import android.content.res.AssetManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.studybuddy.core.common.audio.LessonAudio
import com.studybuddy.core.ui.components.isClubhouseSpecies
import java.util.Locale

private val clipName = Regex("[a-z][a-z0-9_]{0,39}")
private const val MAX_START_DELAY_MS = 1_500L
private const val FEEDBACK_INTERVAL_MS = 5_000L

/** One room or lesson owns a single clip. No network, text synthesis, or queue. */
class BuddyVoice internal constructor(
    private val openPlayer: (String) -> MediaPlayer,
    private val elapsedMillis: () -> Long = SystemClock::elapsedRealtime,
    private var onSpeakingChanged: ((Boolean) -> Unit)? = null,
) {
    private var speaking = false
    private var current: MediaPlayer? = null
    private var closed = false
    private var lastFeedback: Long? = null

    /** Null when muted. */
    var locale: Locale? = null
        set(value) {
            if (field != value) stop()
            field = value
        }

    var species: String? = null
        set(value) {
            val known = value?.takeIf(::isClubhouseSpecies)
            if (known != field) {
                stop()
                lastFeedback = null
                field = known
            }
        }

    /** The room must request the equipped character. A late callback may belong to the previous buddy. */
    fun play(buddy: String?, clip: String?, feedback: Boolean = false) {
        val language = locale?.let { if (it.language == "fr") "fr" else "en" } ?: return
        if (closed || buddy == null || buddy != species || clip == null || !clipName.matches(clip)) return
        if (LessonAudio.active.value) return
        val now = elapsedMillis()
        if (feedback && lastFeedback?.let { now - it < FEEDBACK_INTERVAL_MS } == true) return
        stop()
        // A missing asset or a device without a decoder must never prevent a lesson.
        runCatching {
            val player = openPlayer("clubhouse/voices/$buddy/$language/$clip.ogg")
            current = player
            player.setOnPreparedListener {
                if (current !== player) return@setOnPreparedListener
                if (LessonAudio.active.value || elapsedMillis() - now > MAX_START_DELAY_MS) {
                    stop()
                } else {
                    runCatching { player.start() }
                        .onSuccess {
                            if (feedback) lastFeedback = elapsedMillis()
                            speaking = true
                            onSpeakingChanged?.invoke(true)
                        }
                        .onFailure { stop() }
                }
            }
            player.setOnCompletionListener { if (current === player) stop() }
            player.setOnErrorListener { _, _, _ ->
                if (current === player) stop()
                true
            }
            player.prepareAsync()
        }.onFailure { stop() }
    }

    fun stop() {
        val player = current ?: return
        current = null
        player.release()
        if (speaking) {
            speaking = false
            onSpeakingChanged?.invoke(false)
        }
    }

    fun close() {
        closed = true
        stop()
        onSpeakingChanged = null
    }
}

private fun AssetManager.playerFor(path: String): MediaPlayer =
    openFd(path).use { asset ->
        val player = MediaPlayer()
        try {
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build(),
            )
            player.setDataSource(asset.fileDescriptor, asset.startOffset, asset.length)
            player
        } catch (e: Exception) {
            player.release()
            throw e
        }
    }

/** Drop feedback immediately when a lesson prompt or microphone needs the audio channel. */
@Composable
fun rememberBuddyVoice(onSpeakingChanged: ((Boolean) -> Unit)? = null): BuddyVoice {
    val assets = LocalContext.current.applicationContext.assets
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val callback = rememberUpdatedState(onSpeakingChanged)
    val voice = remember(lifecycle, assets) {
        BuddyVoice(assets::playerFor, onSpeakingChanged = { callback.value?.invoke(it) })
    }
    LaunchedEffect(voice) {
        LessonAudio.active.collect { if (it) voice.stop() }
    }
    DisposableEffect(voice) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) voice.stop()
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            voice.close()
        }
    }
    return voice
}
