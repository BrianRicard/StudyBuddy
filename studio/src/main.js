import {
    House,
    Sprout,
    Gamepad2,
    Pencil,
    Check,
    Shirt,
    Volume2,
    VolumeX,
    Star,
    X,
    ArrowLeft,
    Sparkles,
    Gift,
    Sun,
    RotateCw,
    ZoomIn,
    ZoomOut,
    RotateCcw,
    Hand,
    PartyPopper,
    Heart,
    Users,
    ArrowLeftRight,
    Moon,
    Trophy,
    Eye,
    BedDouble,
} from 'lucide'
import { openArcade } from './arcade.js'
import {
    icon,
    star,
    placeIcons,
    questPanel,
    floorToolbar,
    decorPanel,
    avatarPanel,
    studioTitle,
    launchList,
    settingsPanel,
} from './panels.js'
import { nativeMotion, reduced } from './motion.js'
import { createArranger } from './arrange.js'
import { makeStage } from './stage.js'
import { activities } from './furniture.js'
import { destinations } from './room.js'
import { challenges, restore, reward, price, equip, today, syncEarnings } from './state.js'
import { soundBank } from './audio.js'
import './style.css'
import { createGarden } from './garden/garden.js'

const $ = (selector) => document.querySelector(selector)
const android = window.ClubhouseAndroid
let profile = android ? JSON.parse(android.snapshot()) : null
let arcade,
    zooming = false,
    celebrateOnReturn = false,
    preview = null,
    category = 'animal'
let s = restore(null)
const storageKey = 'studybuddy-studio-v1'
try {
    s = restore(JSON.parse(localStorage.getItem(storageKey)))
} catch {
    /* private browsing */
}
if (profile) {
    nativeMotion(profile.reduced)
    s.sound = profile.sound
    celebrateOnReturn = syncEarnings(s, profile.earned) > 0
    $('#profile').hidden = false
    $('#profile').innerHTML = icon(Users)
}
let currentDay = today()
function save() {
    try {
        localStorage.setItem(storageKey, JSON.stringify({ ...s, day: currentDay }))
    } catch {
        /* still playable */
    }
    $('#balance').innerHTML = star + s.stars + '<span class="sr"> stars</span>'
    $('#audio').innerHTML = icon(s.sound ? Volume2 : VolumeX, 21)
    $('#audio').setAttribute('aria-label', s.sound ? 'Mute sounds' : 'Enable sounds')
}
const sound = soundBank(() => s.sound)
const chime = sound.play
const nav = document.querySelectorAll('nav button')
nav[0].innerHTML = icon(House) + 'My room'
nav[1].innerHTML = icon(Shirt) + 'Avatar studio'
nav[2].innerHTML = icon(Sprout) + 'Garden'
const aside = $('aside'),
    toolbar = $('#toolbar'),
    modal = $('#modal'),
    pins = $('#pins')
let activity = null
let view = 'room',
    panel = 'quests',
    turn = false
pins.innerHTML = Object.entries(destinations)
    .map(
        ([key, item]) =>
            '<button class="pin ' +
            key +
            '" data-place="' +
            key +
            '" aria-label="' +
            item.label +
            '">' +
            icon(placeIcons[key], 18) +
            '<span>' +
            item.label +
            '</span></button>',
    )
    .join('')
const gate = document.createElement('button')
gate.className = 'pin deckGarden'
gate.dataset.view = 'garden'
gate.setAttribute('aria-label', 'Visit garden')
gate.innerHTML = icon(Sprout, 18) + '<span>Garden</span>'
pins.append(gate)
const stage = makeStage(
    $('#canvas'),
    (id) => {
        if (id === 'garden') openView('garden')
        else if (id === 'closet') openView('studio')
        else if (id === 'plant') openView('room', 'decor')
        else if (id === 'tv' || android) openStation(id)
        else ask(id)
    },
    (id) => {
        $('#skip').hidden = !id
        for (const pin of pins.children) pin.classList.toggle('walking', pin.dataset.place === id)
    },
)
const garden =
    stage &&
    createGarden({
        state: s,
        stage,
        save,
        chime,
        decorate: () => openView('room', 'arrange'),
    })
const arranger =
    stage &&
    createArranger(
        s,
        () => {
            save()
            stage.sync(s, false)
            stage.react('happy')
            chime([523, 784], 0.24)
        },
        chime,
        (layout) => stage.sync({ ...s, layout }, false),
    )
const iconButton = (name, i, label) =>
    '<button data-action="' +
    name +
    '" title="' +
    label +
    '" aria-label="' +
    label +
    '">' +
    icon(i) +
    '</button>'
function setSound(enabled, notify = true) {
    s.sound = enabled
    if (!enabled) sound.stop()
    if (notify) android?.setSound(enabled)
    save()
    chime()
}
function updateProfile(data) {
    if (!data) return
    profile = data
    nativeMotion(data.reduced)
    if (s.sound !== data.sound) setSound(data.sound, false)
    const amount = syncEarnings(s, data.earned)
    if (amount) {
        stage.react('cheer')
        chime([523, 659, 784, 1047], 0.33)
        toast('+' + amount + ' stars for your room!')
    }
    if (!activity && !modal.open && view === 'room' && panel === 'quests') draw()
    else save()
}
let dismiss
function toast(message) {
    const status = $('#status')
    status.textContent = message
    status.hidden = false
    clearTimeout(dismiss)
    dismiss = setTimeout(() => {
        status.hidden = true
    }, 3300)
}
function displayState() {
    return preview ? { ...s, [preview.key]: preview.id } : s
}
function draw() {
    const studio = view === 'studio'
    const arranging = panel === 'arrange'
    const building = panel === 'floor'
    document.body.dataset.panel = panel
    if (!building) stage.editor.unmount()
    const gardening = view === 'garden'
    pins.hidden = arranging || building || gardening
    gate.hidden = s.expansion !== 'terrace'
    $('#gardenOverlay').hidden = !gardening
    $('#floorHint').hidden = !building
    $('#spots').hidden = !arranging
    document.body.dataset.theme = s.theme
    document.body.dataset.view = view
    for (const button of nav) button.setAttribute('aria-pressed', button.dataset.view === view)
    if (gardening) {
        $('#studioLabels').innerHTML = ''
        garden.open()
        return
    }
    stage.exitGarden()
    const showing = displayState()
    const scroll = aside.scrollTop
    const gridPosition = $('.closetGrid')?.scrollTop || 0
    aside.innerHTML = studio
        ? avatarPanel(s, category, preview)
        : panel === 'quests'
          ? questPanel(s, profile)
          : decorPanel(s, panel, preview)
    if ($('#greeting')) $('#greeting').textContent = 'Hi, ' + profile.name + '!'
    aside.scrollTop = scroll
    if (studio) $('.closetGrid').scrollTop = gridPosition
    $('#studioLabels').innerHTML = studio ? studioTitle(showing, category) : ''
    toolbar.innerHTML = studio
        ? '<div class="react">' +
          [
              ['wave', 'Wave', Hand],
              ['look', 'Look', Eye],
              ['stretch', 'Yawn', BedDouble],
              ...(showing.pet === 'none' ? [] : [['pet', 'Pet', Heart]]),
              ['cheer', 'Cheer', Trophy],
              ['celebrate', 'Dance', PartyPopper],
          ]
              .map(([v, l, i]) => '<button data-mood="' + v + '">' + icon(i, 18) + l + '</button>')
              .join('') +
          '</div>' +
          '<div class="tools">' +
          iconButton('spin', RotateCw, 'Auto rotate') +
          iconButton('in', ZoomIn, 'Zoom in') +
          iconButton('out', ZoomOut, 'Zoom out') +
          iconButton('reset', RotateCcw, 'Reset view') +
          '</div>'
        : '<div class="hint">' + icon(Hand, 19) + 'Tap furniture to play, or the floor to walk</div>'
    if (building) {
        toolbar.innerHTML = floorToolbar()
        stage.editor.mount(
            s,
            () => {
                save()
                stage.sync(s, false)
            },
            chime,
        )
    }
    if (arranging) {
        toolbar.innerHTML =
            '<div class="hint">' + icon(ArrowLeftRight, 18) + '<span id="moveHint" role="status"></span></div>'
        arranger.mount()
    }
    $('#canvas').setAttribute(
        'aria-label',
        studio
            ? '3D avatar. Drag to rotate.'
            : arranging || building
              ? 'Arrange your room.'
              : 'Interactive room. Choose an activity.',
    )
    stage.sync(showing, studio)
    if (studio) flags()
    save()
}
function flags() {
    stage.turntable(turn)
    $('[data-action="spin"]').setAttribute('aria-pressed', turn)
}
function openView(name, newPanel = 'quests') {
    if (activity) {
        closeQuestion()
        if (name === 'room') return
    }
    stage.editor.unmount()
    stage.cancel()
    // Restore the chosen outfit before borrowing the rig for the garden.
    if (name === 'garden' && view === 'studio' && preview) stage.sync(s, true)
    preview = null
    category = 'animal'
    turn = false
    stage.turntable(false)
    if (modal.open) modal.close()
    view = name
    panel = newPanel
    draw()
    aside.scrollTop = 0
    if (matchMedia('(max-width:820px)').matches) window.scrollTo(0, 0)
}
function show(content) {
    modal.innerHTML = '<button data-action="close" aria-label="Close">' + icon(X) + '</button>' + content
    if (!modal.open) {
        if (activity) modal.show()
        else modal.showModal()
    }
    modal.querySelector('button.primary, .answers button, .launchList button')?.focus({ preventScroll: true })
}
const intro = (id, title) =>
    '<div class="symbol ' +
    id +
    '">' +
    icon(placeIcons[id] || Gift, 30) +
    '</div><h2 id="title">' +
    title +
    '</h2>'
// Dock these questions beside the room so the character stays visible and interactive.
// The bookcase has no seated animation, so it uses a centered dialog.
function beginActivity(id) {
    activity = id
    document.body.dataset.activity = id
    aside.hidden = true
    $('main').append(modal)
    const action = activities[id].action
    $('#canvas').setAttribute('aria-label', s.animal + ' at the ' + id + '. ' + action)
    toolbar.innerHTML =
        '<button class="hint" data-action="close">' +
        icon(ArrowLeft, 18) +
        'Back to room</button><button class="perform" data-action="perform">' +
        icon(id === 'desk' ? Pencil : placeIcons[id]) +
        action +
        '</button>'
    if (matchMedia('(max-width:820px)').matches) window.scrollTo(0, 0)
}
function closeQuestion() {
    modal.close()
    if (zooming) {
        zooming = false
        document.body.classList.remove('zooming')
    }
    if (!activity) return
    const id = activity
    activity = null
    delete document.body.dataset.activity
    document.body.append(modal)
    aside.hidden = false
    panel = 'quests'
    stage.leave()
    draw()
    aside.querySelector('[data-place="' + id + '"]')?.focus({ preventScroll: true })
}
function perform() {
    stage.react('wave')
    chime({ desk: [610, 550], bed: [490, 620], tv: [420, 850] }[activity], 0.09)
}
function symbol(value) {
    return icon({ Moon, Star, Sun }[value], 26)
}
function questionText({ question, pattern, equation }) {
    const prompt = '<p>' + question + '</p>'
    if (pattern) {
        return (
            prompt +
            '<div class="puzzle" role="img" aria-label="' +
            pattern.join(', ') +
            ', what comes next?">' +
            pattern.map(symbol).join('') +
            '<b>?</b></div>'
        )
    }
    if (equation) return prompt + '<div class="puzzle">' + equation + ' = <b>?</b></div>'
    return prompt
}
function openStation(id) {
    if (activities[id]) beginActivity(id)
    if (id === 'tv') {
        show(
            intro('tv', 'Buddy Arcade') +
                '<p>Hop through math, collect letters and play music.</p>' +
                '<button class="primary" data-action="arcade">' +
                icon(Gamepad2, 24) +
                'Play mini-games</button>' +
                '<button class="secondary" data-practice="tv">' +
                icon(Sparkles, 17) +
                'Pattern practice</button>',
        )
        return
    }
    show(intro(id, { desk: 'Math', bed: 'Reading', books: 'Word games' }[id]) + launchList(id))
}
function playGames() {
    if (zooming || activity !== 'tv') return
    chime([262, 392, 523, 784, 1047], 0.32, 0.074)
    modal.close()
    zooming = true
    const scene = $('#scene')
    const rect = scene.getBoundingClientRect()
    const scale = Math.max(innerWidth / rect.width, innerHeight / rect.height)
    scene.style.setProperty(
        '--full',
        'translate(' +
            (innerWidth / 2 - rect.x - rect.width / 2) +
            'px,' +
            (innerHeight / 2 - rect.y - rect.height / 2) +
            'px) scale(' +
            scale +
            ')',
    )
    document.body.classList.add('zooming')
    stage.enterGame(() => {
        if (!zooming) return
        arcade = openArcade({
            reduced: reduced.matches,
            completed: s.done,
            muted: !s.sound,
            onMute: (muted) => setSound(!muted),
            onSound: chime,
            onWin(id) {
                checkDay()
                const stars = reward(s, id)
                save()
                celebrateOnReturn = true
                return stars
            },
            onExit() {
                arcade = null
                closeQuestion()
                if (celebrateOnReturn) {
                    celebrateOnReturn = false
                    stage.react('celebrate')
                }
            },
        })
    })
}
function ask(id) {
    const c = challenges[id]
    if (activities[id] && !activity) beginActivity(id)
    const prize = s.done.includes(id) ? icon(Check, 16) + ' Practiced' : star + '+' + c.bonus
    const header = activity
        ? '<div class="questionHead"><div class="symbol ' +
          id +
          '">' +
          icon(placeIcons[id], 27) +
          '</div><span class="reward">' +
          prize +
          '</span></div><h2 id="title">' +
          c.title +
          '</h2>'
        : intro(id, c.title)
    show(
        header +
            questionText(c) +
            '<div class="answers">' +
            c.options
                .map((option, i) => {
                    const text = c.pattern ? symbol(option) + option : option
                    return '<button data-answer="' + id + '" data-index="' + i + '">' + text + '</button>'
                })
                .join('') +
            '</div><p id="result" role="status"></p>',
    )
}
function answer(b) {
    const id = b.dataset.answer
    if (Number(b.dataset.index) !== challenges[id].answer) {
        $('#result').textContent = 'Almost! Try another one.'
        stage.react('think')
        chime([330, 392])
        return
    }
    const earned = reward(s, id)
    if (activity) save()
    else draw()
    stage.react('celebrate')
    chime([523, 659, 784, 1047], 0.48)
    show(
        intro('won', 'You got it!') +
            '<p>' +
            (earned
                ? 'You earned ' + earned + ' stars!'
                : 'Great practice! You collected today’s stars for this quest.') +
            '</p><button class="primary" data-action="close">' +
            icon(Check) +
            'Continue</button>',
    )
    burst()
}
function burst() {
    if (reduced.matches) return
    for (let i = 0; i < 22; i++) {
        const el = document.createElement('i')
        el.className = 'confetti'
        el.style.background = ['#ff9870', '#f6c755', '#67d5b0', '#b19bf9'][i % 4]
        modal.append(el)
        const a = (i * Math.PI * 2) / 22
        el.animate(
            [
                { transform: 'translate(0,0)' },
                {
                    transform:
                        'translate(' +
                        Math.cos(a) * 180 +
                        'px,' +
                        (Math.sin(a) * 148 - 32) +
                        'px) rotate(360deg)',
                    opacity: 0,
                },
            ],
            { duration: 1050, easing: 'ease-out' },
        ).onfinish = () => el.remove()
    }
}
function choose(key, id, buying = false) {
    const cost = price(s, key, id)
    if (cost && !buying) {
        if (!Number.isFinite(cost)) return
        preview = { key, id }
        draw()
        stage.react(key === 'pet' ? 'pet' : 'happy')
        chime([620, 810])
        return
    }
    if (buying && (preview?.key !== key || preview.id !== id)) return
    if (!equip(s, key, id)) return
    preview = null
    if (modal.open) modal.close()
    draw()
    stage.react(key === 'pet' && id !== 'none' ? 'pet' : cost || key === 'animal' ? 'celebrate' : 'happy')
    if (key === 'pet' && id !== 'none') sound.greet(id)
    else if (cost) chime([523, 659, 784, 1047], 0.32)
    else chime([660, 880], 0.28)
}
function checkDay() {
    if (currentDay !== today()) {
        currentDay = today()
        s.done = []
        if (activity || view === 'garden') save()
        else draw()
    }
}
function back() {
    if (arcade) arcade.back()
    else if (activity || modal.open) closeQuestion()
    else if (view === 'garden' && garden.back()) return true
    else if (stage.editor.abort()) return true
    else if (panel === 'arrange' && arranger.cancelPreview()) return true
    else if (preview) {
        preview = null
        draw()
    } else if (view !== 'room' || panel !== 'quests') openView('room')
    else if (!$('#skip').hidden) stage.cancel()
    else return false
    return true
}
if (stage) {
    window.clubhouseBack = back
    window.clubhouseUpdate = updateProfile
    document.addEventListener('visibilitychange', () => {
        if (!document.hidden) checkDay()
    })
    document.addEventListener('keydown', (event) => {
        if (panel === 'arrange' && event.key === 'Escape') arranger.pick(null)
        else if (event.key === 'Escape' && back()) event.preventDefault()
        if (activity && event.code === 'Space' && !event.target.closest('button')) {
            event.preventDefault()
            if (!event.repeat) perform()
        }
    })
    // A furniture tap can open a seated question on pointer-up when motion is
    // reduced. Only the next gesture should perform an action in the scene.
    let pressedActivity = null
    $('#canvas').addEventListener('pointerdown', () => {
        pressedActivity = activity
    })
    document.addEventListener('click', (event) => {
        if (zooming) return
        if (activity && pressedActivity === activity && event.target.id === 'canvas') return perform()
        if (event.target.id === 'spots') return arranger.pick(null)
        const b = event.target.closest('button')
        if (!b) return
        checkDay()
        const { action, place, mood, key, value, buy, answer: id, view: next } = b.dataset
        if (view === 'garden' && garden.handle(b)) return
        if (b.id === 'audio') return setSound(!s.sound)
        if (b.id === 'profile') {
            if (activity) closeQuestion()
            stage.cancel()
            return show(settingsPanel(profile))
        }
        if (b.dataset.launch || action === 'classic') {
            const route = b.dataset.launch
            if (modal.open) closeQuestion()
            stage.cancel()
            if (action === 'classic') android?.fallback()
            else android?.launch(route)
            return
        }
        if (b.dataset.practice) return ask(b.dataset.practice)
        if (b.dataset.category || action === 'pets') {
            if (action === 'pets') openView('studio')
            category = b.dataset.category || 'pet'
            preview = null
            draw()
            aside.scrollTop = 0
            $('.closetGrid').scrollTop = 0
            stage.faceBack(category === 'backpack')
            chime([587])
            return
        }
        if (action === 'arcade') return playGames()
        if (action === 'revert') {
            preview = null
            draw()
            return
        }
        if (action === 'perform') return perform()
        if (stage.editor.handle(b)) return
        if (b.dataset.gift) return arranger.gift(b.dataset.gift)
        if (b.dataset.spot) return arranger.pick(b.dataset.spot)
        if (action === 'undo') return arranger.undo()
        if (action === 'redo') return arranger.redo()
        if (action === 'restore') return arranger.reset()
        if (id) return answer(b)
        if (key || buy) return choose(key || buy, value, !!buy)
        if (mood === 'pet') sound.greet(s.pet)
        else if (mood === 'celebrate') chime([523, 659, 784, 659, 784, 1047], 0.23, 0.145)
        else if (place) chime([440, 587], 0.16)
        else chime()
        if (next) openView(next)
        if (place) stage.go(place)
        if (b.id === 'skip') stage.finish()
        if (mood) {
            stage.cancel()
            stage.react(mood)
        }
        switch (action) {
            case 'quests':
                modal.close()
                openView('room')
                break
            case 'close':
                closeQuestion()
                break
            case 'finish':
            case 'back':
                openView('room')
                break
            case 'floor':
            case 'arrange':
            case 'sky':
            case 'upgrades':
            case 'decorate':
                openView('room', action === 'decorate' ? 'decor' : action)
                if (event.detail === 0)
                    aside.querySelector('.makeoverTabs [aria-pressed=true]').focus({ preventScroll: true })
                break
            case 'spin':
                turn = !turn
                flags()
                break
            case 'in':
                stage.zoom(0.125)
                break
            case 'out':
                stage.zoom(-0.125)
                break
            case 'reset':
                turn = false
                flags()
                stage.reset()
                break
        }
    })
    draw()
    if (celebrateOnReturn) {
        celebrateOnReturn = false
        stage.react('cheer')
        toast('New stars for your clubhouse!')
    }
    android?.ready()
} else android?.fallback()
