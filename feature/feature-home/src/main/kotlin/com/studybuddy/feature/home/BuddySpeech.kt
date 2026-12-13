package com.studybuddy.feature.home

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.speech.tts.TextToSpeech
import java.util.Locale

private const val MAX_LINE_LENGTH = 160
private const val MAX_START_DELAY_MS = 2_000L

/** Match the room's French/English strings, preserving regional preferences when possible. */
internal fun buddySpeechLocale(tag: String, system: Locale): Locale {
    val preferred = if (tag.isBlank() || tag.equals("system", ignoreCase = true)) {
        system
    } else {
        Locale.forLanguageTag(tag.trim().replace('_', '-'))
    }
    val room = if (preferred.language == "fr" || preferred.language == "en") preferred else Locale.ENGLISH
    return if (room.country.isEmpty() && room.language == system.language) system else room
}

/** Owned by one room on the main thread. Lesson audio has its own independent engine. */
internal class BuddySpeech(
    private val createEngine: ((Int) -> Unit) -> TextToSpeech,
    private val elapsedMillis: () -> Long = SystemClock::elapsedRealtime,
) {
    constructor(context: Context) : this({ onReady ->
        // Even an immediate initialization error must arrive after the engine is assigned.
        val ui = Handler(Looper.getMainLooper())
        TextToSpeech(context) { status -> ui.post { onReady(status) } }
    })

    private var engine: TextToSpeech? = null
    private var ready = false
    private var closed = false
    private var pending: String? = null
    private var requestedAt = 0L

    /** Null while muted. A change invalidates any line in the old language. */
    var locale: Locale? = null
        set(value) {
            if (field != value) stop()
            field = value
        }

    fun say(text: String?) {
        if (closed || locale == null || text.isNullOrBlank() || text.length > MAX_LINE_LENGTH) return
        pending = text
        requestedAt = elapsedMillis()
        if (ready) {
            speakPending()
        } else if (engine == null) {
            try {
                engine = createEngine { status ->
                    if (!closed && status == TextToSpeech.SUCCESS) {
                        ready = true
                        speakPending()
                    } else {
                        close()
                    }
                }
            } catch (_: RuntimeException) {
                close()
            }
        }
    }

    private fun speakPending() {
        val text = pending ?: return
        pending = null
        val preferred = locale ?: return
        val tts = engine ?: return
        if (elapsedMillis() - requestedAt > MAX_START_DELAY_MS) return

        // Never request a voice download or read French text with an English fallback.
        runCatching {
            val voice = tts.voices.orEmpty().asSequence()
                .filter { it.locale.language == preferred.language && !it.isNetworkConnectionRequired }
                .filter { TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in it.features.orEmpty() }
                .maxWithOrNull(compareBy({ it.locale.country == preferred.country }, { it.quality }))
                ?: return
            if (tts.setVoice(voice) == TextToSpeech.SUCCESS) {
                tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "clubhouse-buddy")
            }
        }
    }

    fun stop() {
        pending = null
        if (ready) runCatching { engine?.stop() }
    }

    fun close() {
        if (closed) return
        closed = true
        stop()
        runCatching { engine?.shutdown() }
        engine = null
    }
}
