import voicePacks from 'virtual:buddy-voices'
import tracks from '../voices/motion.json'
import { matchesTask } from './buddyLines.js'
import { voiceCaption, requestKey, sayingKey } from './voiceLines.js'
import { mouthOpening } from './voiceMotion.js'

const firstIdle = 35_000
const nextIdle = 90_000
const stationLines = {
    bed: ['read', 'story'],
    desk: ['numbers', 'solve'],
    books: ['words', 'spell'],
    tv: ['games'],
}

// One channel per room. Only the two identifiers cross the Android bridge.
// The standalone file contains the same recordings, independent of device TTS.
function voice(android) {
    let playing = false, player, track, startedAt = null
    // Preparation is asynchronous. Wait for actual playback on Android.
    if (android) window.clubhouseSpeaking = (active) => {
        startedAt = active && playing ? performance.now() : null
    }
    function opening() {
        if (!playing || !track) return null
        if (android) return startedAt === null ? null : mouthOpening(track, (performance.now() - startedAt) / 1000)
        return player.paused || player.ended ? null : mouthOpening(track, player.currentTime)
    }
    function stop() {
        if (!playing) return
        playing = false
        startedAt = null
        if (android) android.quietBuddy?.()
        else player.pause()
    }
    function say(species, lang, clip) {
        stop()
        track = tracks[species]?.[lang]?.[clip]
        if (android) {
            playing = true
            android.playBuddy?.(species, clip)
            return
        }
        const audio = voicePacks[species]?.[lang]?.[clip]
        const synth = window.speechSynthesis
        if (!audio || !window.Audio || synth?.speaking || synth?.pending) return
        player ??= new Audio()
        player.src = 'data:audio/ogg;base64,' + audio
        playing = true
        // A browser may require a gesture before an idle tip can be heard.
        // Leave the caption in place and never replay stale audio on a later tap.
        player.play().catch(() => {})
    }
    return { say, stop, opening }
}

export function buddyTalk({ android, animal, sound, stage, canIdle }) {
    const speaker = voice(android)
    stage.trackSpeech(speaker.opening)
    const bubble = document.querySelector('#buddyBubble')
    let paused = false, idleTimer, hideTimer, sayingIndex = 0
    let lastTask, lastReminder = -Infinity, lastVoice = -Infinity
    const counts = new Map()
    function quiet() {
        clearTimeout(hideTimer)
        bubble.hidden = true
        speaker.stop()
    }
    function line(clip, caption = showBubble, audible = true) {
        const lang = document.documentElement.lang === 'fr' ? 'fr' : 'en'
        const species = animal()
        const text = voiceCaption(species, clip, lang)
        if (!paused && !document.hidden) {
            caption?.(text)
            if (audible && sound()) speaker.say(species, lang, clip)
        }
        return text
    }
    function showBubble(text) {
        clearTimeout(hideTimer)
        bubble.textContent = text
        bubble.hidden = false
        stage.positionBubble()
        hideTimer = setTimeout(quiet, 8_000)
    }
    function schedule(delay) {
        clearTimeout(idleTimer)
        if (paused || document.hidden) return
        idleTimer = setTimeout(() => {
            if (document.hidden || paused) return
            if (canIdle()) {
                line(sayingKey(sayingIndex++))
                schedule(nextIdle)
            } else schedule(firstIdle)
        }, delay)
    }
    function reset() {
        quiet()
        schedule(firstIdle)
    }
    for (const event of ['pointerdown', 'keydown', 'wheel']) {
        document.addEventListener(event, reset, { capture: true, passive: true })
    }
    // A real canvas tap may already have opened a station on pointer-up.
    document.addEventListener('click', (event) => { if (!event.detail) reset() }, true)
    document.addEventListener('visibilitychange', reset)
    window.addEventListener('pagehide', quiet)
    window.addEventListener('pageshow', (event) => { if (event.persisted) reset() })
    window.clubhousePause = () => { paused = true; reset() }
    window.clubhouseResume = () => {
        if (!paused) return
        paused = false
        reset()
    }
    reset()

    function station(id, caption) {
        const choices = stationLines[id]
        const count = counts.get(id) || 0
        counts.set(id, count + 1)
        line(choices[count % choices.length], caption)
    }

    function reminder(tasks, destinations = [], { locked = false, onStage = false } = {}) {
        if (!tasks.length || destinations.some((route) => matchesTask(route, tasks))) return null
        const now = performance.now()
        const id = tasks[0]
        // Keep the lock explanation available, even on a second tap. Let the
        // child carry on after any one suggestion without another interruption.
        if (!locked && id === lastTask && now - lastReminder < 60_000) return null
        const index = counts.get(id) || 0
        counts.set(id, index + 1)
        lastTask = id
        lastReminder = now
        const audible = now - lastVoice >= 6_000
        const text = line(requestKey(id, index), onStage ? showBubble : null, audible)
        if (audible) lastVoice = now
        return { id, text }
    }
    return { quiet, reset, reminder, station, line }
}
