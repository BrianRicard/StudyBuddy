import {
    Apple, ArrowRight, Bike, BookOpen, Cake, Carrot, Cat, Check, Cherry, Dog, Eye, EyeOff,
    Fish, Flower2, House, Moon, Rabbit, Rocket, Sailboat, Star, Sun, TreeDeciduous, Trees,
    Turtle, Volume2, createElement,
} from 'lucide'
import { accents, checkPractice, dailyPractice } from './practiceRounds.js'
import './homePractice.css'

const pictures = {
    Apple, Arrow: ArrowRight, Bicycle: Bike, Book: BookOpen, Cake, Carrot, Cat, Cherry, Dog,
    Fish, Flower: Flower2, House, Moon, Rabbit, Rocket, Boat: Sailboat, Star, Sun,
    Tree: TreeDeciduous, Forest: Trees, Turtle,
}
const icon = (shape, size = 19) =>
    createElement(shape, { width: size, height: size, 'stroke-width': 2.5, 'aria-hidden': 'true' }).outerHTML

// Only use an explicitly local French voice. A picture and a spelling peek
// keep the same words playable offline, with no voice pack or muted audio.
function setupSpeech(button, sound, getWord, hint, signal, onVoiceChanged) {
    const synth = window.speechSynthesis
    if (!synth || !window.SpeechSynthesisUtterance) return () => {}
    let pending
    const stop = () => {
        if (!pending) return
        pending = null
        synth.cancel()
    }
    const voice = () => synth.getVoices().find((v) => v.localService && /^fr(?:[-_]|$)/i.test(v.lang))
    const update = () => {
        button.hidden = !voice()
        onVoiceChanged()
    }
    synth.addEventListener('voiceschanged', update, { signal })
    update()
    button.addEventListener('click', () => {
        if (!sound()) {
            hint('Sound is off. Tap Peek to see the word.')
            return
        }
        const speaker = voice()
        if (!speaker) return update()
        stop()
        const request = new SpeechSynthesisUtterance(getWord())
        request.voice = speaker
        request.lang = speaker.lang
        request.rate = 0.85
        request.onend = () => {
            if (pending === request) pending = null
        }
        request.onerror = () => {
            if (pending === request) {
                pending = null
                button.hidden = true
                onVoiceChanged()
                hint('Tap Peek to see the word.')
            }
        }
        pending = request
        synth.speak(request)
    }, { signal })
    document.addEventListener('visibilitychange', () => { if (document.hidden) stop() }, { signal })
    return stop
}

// Resume at the first unanswered card. Only a fully answered round calls onComplete.
export function startPractice({ id, host, sound, react, chime, completed, onProgress, onComplete, isCurrent }) {
    const spelling = id === 'dictee'
    const cards = dailyPractice(id)
    const controls = new AbortController()
    const { signal } = controls
    let index = completed, retries = 0
    host.innerHTML = `
        <form method="dialog" autocomplete="off">
            <h2 id="title">${spelling ? 'Dictée' : 'Times tables'}</h2>
            <div class="practiceTrack">
                <span id="practiceProgress"></span>
                <div aria-hidden="true">${'<i></i>'.repeat(cards.length)}</div>
            </div>
            <div id="practicePrompt" class="practiceCard" data-practice-prompt aria-live="polite"></div>
            ${spelling ? `
                <div id="practiceClue" hidden></div>
                <div class="practiceTools">
                    <button type="button" data-listen hidden>${icon(Volume2)} Listen</button>
                    <button type="button" data-peek></button>
                </div>` : ''}
            <label for="practiceAnswer">${spelling ? 'Spell the French word' : 'What is the product?'}</label>
            <input name="answer" id="practiceAnswer" type="text" autocapitalize="none" autocorrect="off"
                autocomplete="off" spellcheck="false"
                aria-describedby="practiceProgress practicePrompt ${spelling ? 'practiceClue ' : ''}practiceFeedback"
                ${spelling ? 'lang="fr" maxlength="18"' : 'inputmode="numeric" maxlength="3"'} enterkeyhint="go" />
            ${spelling ? `<div class="practiceKeys" lang="fr">${accents.map((letter) =>
                '<button type="button" data-accent="' + letter + '">' + letter + '</button>').join('')}</div>` : ''}
            <p id="practiceFeedback" role="status" data-feedback></p>
            <button class="primary" type="submit">${icon(Check)} Check</button>
        </form>`
    const find = (selector) => host.querySelector(selector)
    const input = find('input')
    const progress = find('#practiceProgress')
    const prompt = find('[data-practice-prompt]')
    const feedback = find('[data-feedback]')
    const peek = find('[data-peek]')
    const listen = find('[data-listen]')
    const clue = find('#practiceClue')
    const current = () => cards[index]
    const stop = spelling
        ? setupSpeech(listen, sound, () => current().answer, showHint, signal, updateClue)
        : () => {}

    function showHint(message) {
        feedback.classList.remove('correct')
        feedback.textContent = message
    }

    // A picture alone may have several names (vélo or bicyclette). Narrow the
    // target before the first attempt when a spoken prompt is unavailable.
    function updateClue() {
        if (!spelling) return
        const silent = !sound() || listen.hidden
        clue.hidden = !silent || peek.getAttribute('aria-pressed') === 'true'
        const { answer } = current()
        clue.textContent = clue.hidden ? '' : 'Starts with “' + answer[0] + '” · ' + answer.length + ' letters'
    }

    function showPrompt(reveal = false) {
        const card = current()
        if (spelling) {
            prompt.innerHTML = icon(pictures[card.prompt], 34) +
                (reveal ? '<span lang="fr">' + card.answer + '</span>' : '<span>' + card.prompt + '</span>')
            peek.setAttribute('aria-pressed', String(reveal))
            updateClue()
            peek.innerHTML = reveal ? icon(EyeOff) + ' Hide' : icon(Eye) + ' Peek'
        } else {
            prompt.textContent = card.prompt + ' = ?'
        }
    }

    function next() {
        retries = 0
        progress.textContent = (spelling ? 'Word ' : 'Fact ') + (index + 1) + ' of ' + cards.length
        host.querySelectorAll('.practiceTrack i').forEach((dot, i) => dot.classList.toggle('active', i <= index))
        showPrompt()
        input.value = ''
        input.focus()
    }

    function cleanup() {
        if (signal.aborted) return
        controls.abort()
        stop()
        host.replaceChildren()
    }
    cleanup.soundChanged = () => {
        if (!sound()) stop()
        updateClue()
    }
    cleanup.id = id
    cleanup.resume = (answered) => {
        if (answered <= index) return
        stop()
        showHint('')
        index = answered
        next()
    }
    if (spelling) {
        peek.addEventListener('click', () => showPrompt(peek.getAttribute('aria-pressed') !== 'true'), { signal })
        input.addEventListener('input', () => {
            if (peek.getAttribute('aria-pressed') === 'true') showPrompt()
        }, { signal })
        for (const key of host.querySelectorAll('[data-accent]')) {
            key.addEventListener('click', () => {
                input.focus()
                if (input.value.length >= input.maxLength && input.selectionStart === input.selectionEnd) return
                input.setRangeText(key.dataset.accent, input.selectionStart, input.selectionEnd, 'end')
                showPrompt()
            }, { signal })
        }
    }
    host.addEventListener('keydown', (e) => {
        if (e.code === 'Space') e.stopPropagation()
    }, { signal })
    find('form').addEventListener('submit', (e) => {
        e.preventDefault()
        if (!isCurrent()) return
        stop()
        const hint = checkPractice(current(), input.value, retries)
        if (hint) {
            if (input.value.trim()) retries++
            showHint(hint)
            react('think')
            input.focus()
            return
        }
        index++
        if (index === cards.length) {
            cleanup()
            onComplete()
            return
        }
        onProgress(index)
        react('cheer')
        chime([523, 784], 0.15)
        feedback.classList.add('correct')
        feedback.textContent = index === cards.length - 1 ? 'Great job! One more to go.' : 'That’s right! Keep going.'
        next()
    }, { signal })
    next()
    return cleanup
}
