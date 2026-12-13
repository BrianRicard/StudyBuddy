import { requestLine, saying, matchesTask } from './buddyLines.js'

const french = () => document.documentElement.lang === 'fr'
const firstIdle = 35_000
const nextIdle = 90_000

// The WebView has its own offline speech engine. In standalone browsers use
// only an installed voice, and never take over the dictée speech queue.
function voice(android) {
    let speaking
    function stop() {
        if (!speaking) return
        speaking = null
        if (android) android.quietBuddy?.()
        else window.speechSynthesis.cancel()
    }
    function say(text) {
        stop()
        if (android) {
            android.sayBuddy?.(text)
            speaking = true
            return
        }
        const synth = window.speechSynthesis
        if (!synth || !window.SpeechSynthesisUtterance || synth.speaking || synth.pending) return
        const lang = document.documentElement.lang
        const local = synth.getVoices().find((v) => v.localService && v.lang.split(/[-_]/)[0].toLowerCase() === lang)
        if (!local) return
        const line = new SpeechSynthesisUtterance(text)
        line.lang = local.lang
        line.voice = local
        line.rate = 0.92
        line.onend = line.onerror = () => {
            if (speaking === line) speaking = null
        }
        speaking = line
        synth.speak(line)
    }
    return { say, stop }
}

export function buddyTalk({ android, sound, stage, canIdle }) {
    const speaker = voice(android)
    const bubble = document.querySelector('#buddyBubble')
    let paused = false, idleTimer, hideTimer, sayingIndex = 0
    let lastTask, lastReminder = -Infinity, lastVoice = -Infinity
    const counts = new Map()
    function quiet() {
        clearTimeout(hideTimer)
        bubble.hidden = true
        speaker.stop()
    }
    function speak(text) {
        if (paused || document.hidden || !sound()) return
        speaker.say(text)
    }
    function showBubble(text) {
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
                const text = saying(sayingIndex++, french())
                showBubble(text)
                speak(text)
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
    window.addEventListener('pageshow', reset)
    window.clubhousePause = () => { paused = true; reset() }
    window.clubhouseResume = () => { paused = false; reset() }
    reset()

    function reminder(tasks, destinations = [], { locked = false, onStage = false } = {}) {
        if (!tasks.length || destinations.some((route) => matchesTask(route, tasks))) return null
        const now = performance.now()
        const id = tasks[0]
        // Keep the lock explanation available, even on a second tap. Let the
        // child carry on after any one suggestion without another interruption.
        if (!locked && id === lastTask && now - lastReminder < 60_000) return null
        const index = counts.get(id) || 0
        const text = requestLine(id, index, french())
        counts.set(id, index + 1)
        lastTask = id
        lastReminder = now
        if (onStage) showBubble(text)
        if (now - lastVoice >= 6_000) {
            speak(text)
            lastVoice = now
        }
        return { id, text }
    }
    return { quiet, reset, reminder }
}
