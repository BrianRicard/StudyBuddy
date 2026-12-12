import {
    createElement,
    ArrowLeft,
    Check,
    Gamepad2,
    House,
    Lightbulb,
    Pause,
    Play,
    Repeat,
    RotateCcw,
    Trophy,
    Volume2,
    VolumeX,
} from 'lucide'
import { games, roundsFor } from './arcadeRules.js'
import { bunny, cloud, coin, cover, fox, jelly, snack } from './arcadeArt.js'
import './arcade.css'

export { games }

const notes = [261.63, 329.63, 392, 440]
const subtitles = {
    'cloud-hop': 'Add & subtract',
    'word-picnic': 'Spell the snacks',
    'jelly-jam': 'Remember a tune',
}

function icon(shape, size = 22) {
    return createElement(shape, { width: size, height: size, 'stroke-width': 2.8, 'aria-hidden': 'true' })
        .outerHTML
}

function button(action, label, shape, style = '') {
    return `<button data-arc="${action}" class="arc-btn ${style}" aria-label="${label}">${icon(shape)}<span>${label}</span></button>`
}

function dots(count, at) {
    return `<span class="arc-dots" aria-hidden="true">${Array.from(
        { length: count },
        (_, i) => `<i class="${i < at ? 'filled' : ''}"></i>`,
    ).join('')}</span>`
}

function menuCard(game, done) {
    return `<button data-arc="${game.id}" class="arc-card">
        <span class="arc-cover ${game.id}" aria-hidden="true">${cover(game.id)}</span>
        <span class="arc-cost">${done ? icon(Check, 18) + ' Earned' : coin + ' +' + game.bonus + ' stars'}</span>
        <span class="arc-card-label"><span><b>${game.label}</b>${subtitles[game.id]}</span>${icon(Play, 27)}</span>
    </button>`
}

function sky({ left, right, operator, choices }) {
    return `<div class="arc-prompt">Tap the cloud with the answer!</div>
        <div class="arc-sum" id="arc-problem">${left} ${operator} ${right} = ?</div>
        <div class="arc-sky">
            <div class="arc-lanes">${choices
                .map(
                    (n, i) =>
                        `<button data-pad="${i}" aria-keyshortcuts="${i + 1}" aria-describedby="arc-problem">${cloud}<b>${n}</b></button>`,
                )
                .join('')}</div>
            <div class="arc-start">${cloud}${bunny}</div>
        </div>`
}

function lunch({ picture, clue, choices }) {
    return `<div class="arc-prompt">Spell the snack for Fox!</div>
        <div class="arc-lunch">${fox}${snack(picture)}<div id="arc-clue">${clue}</div></div>
        <div class="arc-slots">${choices.map(() => '<b></b>').join('')}</div>
        <div class="arc-letters">${choices
            .map(
                (letter, i) =>
                    `<button data-pad="${i}" aria-keyshortcuts="${letter}" aria-describedby="arc-clue">${letter}</button>`,
            )
            .join('')}</div>`
}

function music({ answer, choices }) {
    return `<div class="arc-prompt"></div>
        <div class="arc-tune">${dots(answer.length, 0)}</div>
        <div class="arc-band">${choices
            .map(
                (name, i) =>
                    `<button data-pad="${i}" aria-keyshortcuts="${i + 1}">${jelly(i)}<b>${name}</b></button>`,
            )
            .join('')}</div>`
}

// Use one timer for the active game's next beat or transition. Pausing also
// freezes the demonstration and the delay before the next round.
function clock() {
    let timer, action, until, remaining
    function cancel() {
        clearTimeout(timer)
        action = null
    }
    function resume() {
        if (!action) return
        until = performance.now() + remaining
        timer = setTimeout(() => {
            const next = action
            action = null
            next()
        }, remaining)
    }
    return {
        after(delay, fn) {
            cancel()
            remaining = delay
            action = fn
            resume()
        },
        pause() {
            clearTimeout(timer)
            remaining = Math.max(0, until - performance.now())
        },
        resume,
        cancel,
    }
}

export function openArcade({
    onExit,
    onWin,
    onSound,
    onMute,
    muted = false,
    completed = [],
    reduced = false,
}) {
    const panel = document.createElement('dialog')
    panel.className = 'sb-arcade' + (reduced ? ' arc-still' : '')
    panel.setAttribute('aria-label', 'Buddy Arcade')
    document.body.append(panel)

    const $ = (selector) => panel.querySelector(selector)
    const pads = () => Array.from(panel.querySelectorAll('[data-pad]'))
    const done = new Set(completed)
    const timer = clock()
    let game, rounds, level, round, step, locked, paused, lastFocus
    let closed = false

    function sound(notes, duration) {
        if (!muted) onSound(notes, duration)
    }

    function muteButton() {
        return button('mute', muted ? 'Enable sounds' : 'Mute sounds', muted ? VolumeX : Volume2, 'arc-mute')
    }

    function menu() {
        timer.cancel()
        paused = false
        game = null
        const count = games.filter((g) => done.has(g.id)).length
        panel.innerHTML = `<div class="arc-screen arc-menu">
            <div class="arc-bar">
                ${button('exit', 'Back to room', House)}
                <div class="arc-switches"><span class="arc-count">${coin} ${count} / ${games.length} today</span>${muteButton()}</div>
            </div>
            <div class="arc-picker">
                <h1>Buddy <span>Arcade</span></h1>
                <div class="arc-cards">${games.map((g) => menuCard(g, done.has(g.id))).join('')}</div>
                <div class="arc-caption">Win stars once a day in each game!</div>
            </div>
        </div>`
        $('.arc-card').focus({ preventScroll: true })
    }

    function start(next) {
        game = next
        level = 0
        rounds = roundsFor(game.id, document.documentElement.lang)
        playRound()
    }

    function playRound() {
        round = rounds[level]
        step = 0
        locked = false
        const render = { 'cloud-hop': sky, 'word-picnic': lunch, 'jelly-jam': music }[game.id]
        panel.innerHTML = `<div class="arc-screen ${game.id}">
            <div class="arc-bar">
                ${button('menu', 'Games', ArrowLeft)}
                <div class="arc-title">${game.label} ${dots(rounds.length, level)} <small>${level + 1} / ${rounds.length}</small></div>
                ${button('pause', 'Pause', Pause)}
            </div>
            <div class="arc-field">
                ${render(round)}
                <div class="arc-feedback" role="status"></div>
                ${game.id === 'jelly-jam' ? button('replay', 'Play tune', Repeat) : button('hint', 'Hint', Lightbulb)}
            </div>
        </div>`
        if (game.id === 'jelly-jam') demonstrate()
        else pads()[0].focus({ preventScroll: true })
    }

    function feedback(text) {
        $('.arc-feedback').textContent = text
    }

    function light(index) {
        pads().forEach((pad, i) => pad.classList.toggle('lit', i === index))
        if (index >= 0) sound([notes[index]], 0.26)
    }

    function demonstrate() {
        locked = true
        step = 0
        light(-1)
        feedback('')
        $('.arc-prompt').textContent = 'Watch the jellies!'
        $('.arc-tune').innerHTML = dots(round.answer.length, 0)
        pads()[0].focus({ preventScroll: true })
        $('[data-arc=replay]').disabled = true
        let beat = 0
        function playNote() {
            if (beat === round.answer.length) {
                $('.arc-prompt').textContent = 'Your turn!'
                feedback('Tap the same tune.')
                $('.arc-tune').innerHTML = dots(beat, 0)
                $('[data-arc=replay]').disabled = false
                locked = false
                return
            }
            const name = round.answer[beat++]
            light(round.choices.indexOf(name))
            feedback(name)
            $('.arc-tune').innerHTML = dots(round.answer.length, beat)
            timer.after(530, () => {
                light(-1)
                timer.after(230, playNote)
            })
        }
        timer.after(690, playNote)
    }

    function hint() {
        if (game.id === 'word-picnic') {
            const next = round.answer[step]
            feedback('Find the letter ' + next + '.')
            pads()
                .find((p) => !p.disabled && p.textContent === next)
                .classList.add('lit')
        } else {
            const { left, right, operator } = round
            const dot = '<i></i>'
            const sum = operator === '+'
            $('.arc-feedback').innerHTML = `<span>${sum ? 'Count' : 'Keep'} the gold stars</span>
                <span class="arc-counter" aria-hidden="true">${dot.repeat(sum ? left : left - right)}
                <span class="${sum ? '' : 'minus'}">${dot.repeat(right)}</span></span>`
        }
    }

    function choose(index) {
        if (locked) return
        const pad = pads()[index]
        if (!pad || pad.disabled) return
        if (round.choices[index] !== round.answer[step]) {
            sound([294, 220], 0.12)
            pad.classList.add('oops')
            locked = true
            const retry = game.id === 'jelly-jam'
            if (retry) {
                light(-1)
                feedback('Watch once more!')
            } else hint()
            timer.after(retry ? 980 : 400, () => {
                pad.classList.remove('oops')
                if (retry) demonstrate()
                else locked = false
            })
            return
        }

        step++
        if (game.id === 'cloud-hop') {
            const start = $('.arc-start')
            $('.arc-sum').textContent = $('.arc-sum').textContent.replace('?', round.answer[0])
            start.style.setProperty('--lane', index - 1)
            start.classList.add('hop')
            pad.classList.add('lit')
            sound([440, 659, 880], 0.1)
        } else if (game.id === 'word-picnic') {
            $('.arc-slots').children[step - 1].textContent = pad.textContent
            pad.disabled = true
            // Either copy of a repeated letter is valid, even after a hint.
            pads().forEach((tile) => tile.classList.remove('lit'))
            feedback('')
            sound([330 + step * 65], 0.12)
            pads()
                .find((p) => !p.disabled)
                ?.focus({ preventScroll: true })
        } else {
            light(index)
            $('.arc-tune').innerHTML = dots(round.answer.length, step)
            timer.after(160, () => light(-1))
        }

        if (step < round.answer.length) return
        locked = true
        $('.arc-field').classList.add('won')
        $('.arc-title .arc-dots').children[level].classList.add('filled')
        feedback(game.id === 'word-picnic' ? 'Yum! ' + round.word : 'Great job!')
        const finished = level + 1 === rounds.length
        const stars = finished ? onWin(game.id) : 0
        if (finished) done.add(game.id)
        timer.after(reduced ? 520 : 1050, () => {
            if (finished) {
                sound([523, 659, 784, 1047], 0.16)
                showSheet(stars)
            } else {
                level++
                playRound()
            }
        })
    }

    function showSheet(stars) {
        const won = stars !== undefined
        if (!won) {
            paused = true
            lastFocus = document.activeElement
            timer.pause()
        }
        $('.arc-screen').inert = true
        panel.insertAdjacentHTML(
            'beforeend',
            `<div class="arc-shade">
            <div class="arc-sheet">
                ${icon(won ? Trophy : Pause, 48)}
                <h2>${won ? game.label + ' complete!' : 'Game paused'}</h2>
                ${won ? '' : muteButton()}
                ${won ? `<div class="arc-prize">${coin} ${stars ? '+' + stars + ' stars' : 'Stars earned today'}</div>` : ''}
                ${won ? button('again', 'Play again', RotateCcw, 'arc-primary') : button('resume', 'Resume', Play, 'arc-primary')}
                ${button('menu', 'More games', Gamepad2)}${button('exit', 'Back to room', House)}
            </div>
        </div>`,
        )
        $('.arc-primary').focus({ preventScroll: true })
    }

    function resume() {
        $('.arc-shade').remove()
        $('.arc-screen').inert = false
        paused = false
        lastFocus?.focus({ preventScroll: true })
        timer.resume()
    }

    function close() {
        if (closed) return
        closed = true
        timer.cancel()
        document.removeEventListener('visibilitychange', visibility)
        document.removeEventListener('keydown', keyboard, true)
        panel.close()
        panel.remove()
    }

    function exit() {
        close()
        onExit()
    }

    function back() {
        if (closed) return
        if (paused) resume()
        else if (game) menu()
        else exit()
    }

    function visibility() {
        if (document.hidden && game && !$('.arc-shade')) showSheet()
    }

    panel.addEventListener('cancel', (e) => {
        e.preventDefault()
        back()
    })
    panel.addEventListener('click', (e) => {
        e.stopPropagation()
        const el = e.target.closest('button')
        if (!el || el.disabled || el.closest('[inert]')) return
        if (el.hasAttribute('data-pad')) return choose(Number(el.dataset.pad))
        const action = el.dataset.arc
        if (action === 'mute') {
            muted = !muted
            onMute?.(muted)
            el.outerHTML = muteButton()
            $('[data-arc=mute]').focus({ preventScroll: true })
            return
        }
        if (action === 'exit') return exit()
        if (action === 'menu') return menu()
        if (action === 'pause') return showSheet()
        if (action === 'resume') return resume()
        if (action === 'again') return start(game)
        if (action === 'hint') return !locked && hint()
        if (action === 'replay') return !locked && demonstrate()
        start(games.find((g) => g.id === action))
    })
    // Focus can briefly return to the document when a tile is consumed.
    // Capture here to keep keyboard controls inside the TV during those gaps.
    function keyboard(e) {
        e.stopPropagation()
        if (e.key === 'Escape') {
            e.preventDefault()
            if (!e.repeat) back()
        } else if (['ArrowLeft', 'ArrowRight'].includes(e.key) && !$('.arc-shade')) {
            const choices = game
                ? pads().filter((pad) => !pad.disabled)
                : Array.from(panel.querySelectorAll('.arc-card'))
            const from = choices.indexOf(document.activeElement)
            if (from < 0) return
            e.preventDefault()
            const delta = e.key === 'ArrowLeft' ? -1 : 1
            choices[(from + delta + choices.length) % choices.length].focus()
        } else if (
            game &&
            !locked &&
            !$('.arc-shade') &&
            !e.repeat &&
            !e.altKey &&
            !e.ctrlKey &&
            !e.metaKey
        ) {
            const i =
                game.id === 'word-picnic'
                    ? pads().findIndex((p) => !p.disabled && p.textContent === e.key.toUpperCase())
                    : Number(e.key) - 1
            if (pads()[i]) choose(i)
        }
    }
    document.addEventListener('visibilitychange', visibility)
    document.addEventListener('keydown', keyboard, true)
    panel.showModal()
    menu()
    return { close, back }
}
