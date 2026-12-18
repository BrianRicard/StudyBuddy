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
    LockKeyhole,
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
    homeworkList,
    unlockedActivities,
    buddyRequest,
    lessonName,
    stationRoutes,
} from './panels.js'
import { nativeMotion, reduced } from './motion.js'
import { createArranger } from './arrange.js'
import { makeStage } from './stage.js'
import { activities } from './furniture.js'
import { destinations } from './room.js'
import { challenges, restore, reward, price, equip, today, syncEarnings } from './state.js'
import { soundBank } from './audio.js'
import './style.css'
import './homework.css'
import './buddyTalk.css'
import { buddyTalk } from './buddyTalk.js'
import { reminderTasks, requestLine } from './buddyLines.js'
import { finishPractice, homework } from './homework.js'
import { browserRoom } from './browserSave.js'
import { quickPractice } from './quickPractice.js'
import { spellingResults, startPractice } from './homePractice.js'
import { localizeClubhouse } from './i18n.js'
import { createGarden } from './garden/garden.js'

const $ = (selector) => document.querySelector(selector)
const android = window.ClubhouseAndroid
let profile = android ? JSON.parse(android.snapshot()) : null
localizeClubhouse(profile?.locale)
let arcade,
    zooming = false,
    celebrateOnReturn = false,
    preview = null,
    category = 'animal',
    closetFilter = 'all'
let s = restore(null)
const storageKey = 'studybuddy-studio-v1'
// Use the restored native room first. Older builds only had Web Storage.
let lastSavedRoom = android?.loadRoom?.() ?? null
try {
    s = restore(JSON.parse(lastSavedRoom ?? localStorage.getItem(storageKey)))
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
const saveBrowser = !android && browserRoom(s, storageKey, () => currentDay, onRoomChange)
function save() {
    renderWallet()
    if (saveBrowser) return saveBrowser()
    const serialized = JSON.stringify({ ...s, day: currentDay })
    if (android?.saveRoom && serialized !== lastSavedRoom && android.saveRoom(serialized)) {
        lastSavedRoom = serialized
    }
    try {
        localStorage.setItem(storageKey, serialized)
    } catch {
        /* still playable */
    }
}
function renderWallet() {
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
        else {
            ask(id)
            greetStation(id)
        }
    },
    (id) => {
        $('#skip').hidden = !id
        for (const pin of pins.children) pin.classList.toggle('walking', pin.dataset.place === id)
    },
    canVisit,
)
const talk = stage && buddyTalk({
    android, stage, animal: () => s.animal, sound: () => s.sound,
    canIdle: () => view === 'room' && panel === 'quests' && !activity && !modal.open &&
        !zooming && !arcade && $('#skip').hidden && $('#status').hidden,
})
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
    if (!enabled) {
        sound.stop()
        talk.quiet()
    }
    practiceCleanup?.soundChanged()
    if (notify) android?.setSound(enabled)
    save()
    chime()
}
function updateProfile(data) {
    if (!data) return
    checkDay()
    if (data.locale !== profile?.locale || data.homework?.day !== profile?.homework?.day ||
        JSON.stringify(data.pending) !== JSON.stringify(profile?.pending)) {
        clearReminder()
        localizeClubhouse(data.locale)
    }
    profile = data
    nativeMotion(data.reduced)
    if (s.sound !== data.sound) setSound(data.sound, false)
    const amount = syncEarnings(s, data.earned)
    refreshHomework()
    if (!celebrateHomework() && amount) {
        stage.react('cheer')
        chime([523, 659, 784, 1047], 0.33)
        talk.line('companion_cheering')
        toast('+' + amount + ' stars for your room!')
    }
}
// Native lessons can return to a fresh WebView. A missing ledger is just a
// loading state, so only reset the celebration after a real new assignment.
function celebrateHomework() {
    if (!profile) return false
    const plan = homework(s, profile)
    if (!plan.ready || s.homeworkCelebrated === !plan.locked) return false
    s.homeworkCelebrated = !plan.locked
    save()
    if (plan.locked) return false
    stage.react('celebrate')
    chime([523, 659, 784, 1047], 0.48)
    talk.line('homework')
    toast('You did it! Garden and Arcade are open.')
    burst($('#scene'))
    return true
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
function updateLocks(plan) {
    stage.living(s.living, plan.locked)
    if (plan.locked === document.body.hasAttribute('data-locked')) return
    document.body.toggleAttribute('data-locked', plan.locked)
    for (const [button, shape, label] of [
        [nav[2], Sprout, 'Garden'],
        [gate, Sprout, 'Garden'],
        [$('.pin.tv'), Gamepad2, 'Games'],
    ]) {
        button.querySelector('svg').outerHTML = icon(plan.locked ? LockKeyhole : shape, button === nav[2] ? 20 : 18)
        button.setAttribute('aria-label', label + (plan.locked ? ' · Finish homework to unlock' : ''))
    }
}

function refreshHomework(persist = true) {
    const plan = homework(s, profile)
    updateLocks(plan)
    if (plan.locked && (view === 'garden' || activity === 'tv')) {
        arcade?.close()
        arcade = null
        openView('room')
        toast('New homework is ready.')
    } else if (!activity && view === 'room' && panel === 'quests') draw(persist)
    else if (persist) save()
    if (modal.open && modal.querySelector('.homeworkPrompt')) {
        if (plan.locked) showHomework(plan, true)
        else modal.close()
    }
}

function clearReminder() {
    talk.reset()
    if (!modal.open) return
    if (modal.querySelector('.buddyChoice')) closeQuestion()
    else modal.querySelectorAll('.buddyInline, .buddyAside, .stationAssignment').forEach((el) => el.remove())
}

function showHomework(plan, refreshing = false) {
    const tasks = reminderTasks(plan, profile, true)
    const id = tasks[0]
    const line = refreshing
        ? id && { id, text: requestLine(id, 0, document.documentElement.lang === 'fr') }
        : talk.reminder(tasks, [], { locked: true })
    const heading = line ? buddyRequest(s.animal, line, 'locked') : intro('locked', 'Homework first')
    show('<div class="homeworkPrompt">' + heading +
        '<p>Finish today’s practice to open the Garden and Buddy Arcade.</p>' +
        homeworkList(plan, profile, id) + '</div>')
    modal.querySelector(id ? '[data-homework="' + id + '"]' : '.first')?.focus({ preventScroll: true })
}

function suggest(routes = [], onStage = false) {
    return talk.reminder(reminderTasks(homework(s, profile), profile), routes, { onStage })
}

// Use the original action on the second button so a suggestion can always
// be declined. Garden access still goes through the real homework check.
function offerInstead(route, attribute, label) {
    const line = suggest([route])
    if (!line) return false
    show('<div class="buddyChoice">' + buddyRequest(s.animal, line, 'choice') +
        '<button class="secondary" data-proceed ' + attribute + '>' + label + '</button></div>')
    return true
}

function canVisit(id) {
    // Entering a station hides the shop. Restore purchased furniture before
    // starting the walk, including taps on the 3D furniture itself.
    if (preview && activities[id]) {
        preview = null
        draw()
    }
    if (id !== 'tv' && id !== 'garden') return true
    checkDay()
    const plan = homework(s, profile)
    if (!plan.locked) return true
    if (activity) {
        const line = !practiceCleanup && talk.reminder(reminderTasks(plan, profile, true), [], { locked: true })
        toast(line?.text || 'Finish today’s homework first.')
    } else {
        stage.cancel()
        showHomework(plan)
    }
    return false
}

function draw(persist = true) {
    const plan = homework(s, profile)
    updateLocks(plan)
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
        ? avatarPanel(s, category, preview, closetFilter)
        : panel === 'quests'
          ? questPanel(s, profile, plan)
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
        : '<div class="hint">' + icon(Hand, 19) + 'Tap the floor to walk</div>' +
          (panel === 'quests' ? '<button class="living" data-action="living" aria-pressed="' +
              s.living + '" title="Let your buddy explore the room on their own">' +
              'Auto roam<i aria-hidden="true"></i></button>' : '')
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
    if (persist) save()
}
function flags() {
    stage.turntable(turn)
    $('[data-action="spin"]').setAttribute('aria-pressed', turn)
}
function openView(name, newPanel = 'quests', proceed = false) {
    if (name === 'garden' && !canVisit(name)) return
    if (activity) {
        closeQuestion()
        if (name === 'room') return
    }
    stage.cancel()
    // Cancelling a suggestion must leave an editor or outfit preview intact.
    if (name === 'garden' && view !== 'garden' && !proceed &&
        offerInstead('garden', 'data-action="visitGarden"', 'Visit garden')) return
    stage.editor.unmount()
    // Restore the chosen outfit before borrowing the rig for the garden.
    if (name === 'garden' && view === 'studio' && preview) stage.sync(s, true)
    preview = null
    category = 'animal'
    closetFilter = 'all'
    turn = false
    stage.turntable(false)
    if (modal.open) modal.close()
    const customizing = view === 'room' && panel === 'quests' && (name === 'studio' || newPanel === 'decor')
    view = name
    panel = newPanel
    draw()
    if (customizing) suggest([], true)
    if (name === 'garden') talk.line('garden', toast)
    aside.scrollTop = 0
    if (matchMedia('(max-width:820px)').matches) window.scrollTo(0, 0)
}
function show(content) {
    modal.innerHTML = '<button data-action="close" aria-label="Close">' + icon(X) + '</button>' + content
    if (!modal.open) {
        if (activity) modal.show()
        else modal.showModal()
    }
    modal.querySelector('button.primary, .answers button, .stationAssignment button, .launchList button')?.focus({ preventScroll: true })
}
const intro = (id, title) =>
    '<div class="symbol ' +
    id +
    '">' +
    icon(id === 'locked' ? LockKeyhole : placeIcons[id] || Gift, 30) +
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
function closeQuestion(persist = true) {
    talk.reset()
    activeQuestion = null
    practiceCleanup?.()
    practiceCleanup = null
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
    draw(persist)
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
// The bookcase opens a centered modal over the buddy. Keep its caption
// inside the dialog so it remains visible and accessible there too.
function captionInDialog(text) {
    modal.querySelector('.buddyAside')?.remove()
    const quote = document.createElement('p')
    quote.className = 'buddyAside'
    quote.translate = false
    quote.textContent = text
    modal.querySelector('#title').after(quote)
}
function greetStation(id) {
    talk.station(id, activity ? undefined : captionInDialog)
}
function openStation(id) {
    if (activities[id]) beginActivity(id)
    const routes = stationRoutes(id)
    const line = suggest(routes)
    const tip = line ? buddyRequest(s.animal, line, 'inline') : ''
    if (id === 'tv') {
        show(
            intro('tv', 'Buddy Arcade') + tip +
                '<p>Hop through math, collect letters and play music.</p>' +
                '<button class="primary" data-action="arcade">' +
                icon(Gamepad2, 24) +
                'Play mini-games</button>' +
                '<button class="secondary" data-practice="tv">' +
                icon(Sparkles, 17) +
                'Pattern practice</button>',
        )
        if (!line) greetStation(id)
        return
    }
    // A specific assignment goes directly to the parent's list/table. Keep
    // the regular subject picker below it for free practice.
    const plan = homework(s, profile)
    const pending = reminderTasks(plan, profile)
    const task = plan.tasks.find((t) => routes.includes(t.id) && pending.includes(t.id) && (t.label || t.resume))
    const shortcut = task
        ? '<div class="stationAssignment">' + homeworkList({ ready: true, tasks: [task] }, profile) + '</div>'
        : ''
    show(intro(id, { desk: 'Math', bed: 'Reading', books: 'Word games' }[id]) + tip + shortcut + launchList(id))
    if (!line) greetStation(id)
}
function playGames() {
    if (zooming || activity !== 'tv' || !canVisit('tv')) return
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
                if (homework(s, profile).locked) return 0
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

let practiceCleanup
function startHomework(id) {
    const plan = homework(s, profile)
    if (!plan.ready || !plan.tasks.some((task) => task.id === id)) return
    if (modal.open || activity) closeQuestion()
    if (view !== 'room' || panel !== 'quests') openView('room')
    if (android) {
        stage.cancel()
        android.launch(id === 'dictee' ? 'homeworkDictee' : 'homeworkTables')
        return
    }
    stage.go('desk', null, () => {
        beginActivity('desk')
        openRound(id)
    })
}
function openRound(id, review = null) {
    show('<div class="homePractice"></div>')
    practiceCleanup = startPractice({
        id, review, host: $('.homePractice'), sound: () => s.sound, react: stage.react, chime,
        encourage: talk.line,
        completed: s.practiceProgress[id] || 0,
        isCurrent() {
            checkDay()
            return practiceCleanup?.id === id
        },
        onProgress(n) {
            if (!s.homeworkDone.includes(id)) s.practiceProgress[id] = n
            save()
        },
        onComplete(outcomes) {
            const tricky = outcomes.filter(({ result }) => result === 'fixed' || result === 'peeked').map(({ card }) => card)
            practiceCleanup = null
            if (!review) {
                finishPractice(s, id)
                updateLocks(homework(s, profile))
                save()
            }
            stage.react('celebrate')
            chime([523, 659, 784, 1047], 0.48)
            const next = homework(s, profile).tasks.find((task) => !task.complete)
            talk.line(review || next ? 'buddy_finish' : 'homework')
            const followUp = next
                ? '<p>One more task to unlock Garden and Arcade.</p>' +
                  '<button class="primary" data-homework="' + next.id + '">' + icon(Pencil) +
                  (next.id === 'dictee' ? 'Continue Dictée' : 'Continue Times tables') + '</button>'
                : '<p>Garden and Arcade are open!</p>' + unlockedActivities()
            const heading = review ? 'Review complete!' : next ? 'You did it!' : 'Homework complete!'
            const extra = !review && tricky.length
                ? '<button class="secondary" data-review>' + icon(RotateCcw, 18) +
                  'Practise my tricky words<span>' + tricky.length + '</span></button>' : ''
            // The result card already has a return button. Retire the desk controls.
            toolbar.replaceChildren()
            show('<div class="homeworkWin">' + icon(next ? Star : Trophy, 76) +
                '<h2 id="title">' + heading + '</h2>' + spellingResults(outcomes) + followUp + extra +
                '<button class="' + (next ? 'secondary' : 'primary') +
                '" data-action="close">' + icon(Check) + 'Back to room</button></div>')
            // Keep missed cards only for this optional pass, never a child's answers.
            modal.querySelector('[data-review]')?.addEventListener('click', () => {
                checkDay()
                if (modal.open) openRound(id, tricky)
            }, { once: true })
            burst()
        },
    })
}
let activeQuestion
const attempts = new Map()
function ask(id) {
    const count = attempts.get(id) ?? 0
    const c = { ...challenges[id], ...quickPractice(id, count) }
    attempts.set(id, count + 1)
    activeQuestion = { id, ...c, retried: false }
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
        header + (homework(s, profile).locked ? '<div class="lessonsLabel">Optional practice</div>' : '') +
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
    if (activeQuestion?.id !== id) return
    if (activeQuestion.options[Number(b.dataset.index)] !== activeQuestion.correct) {
        $('#result').textContent = 'Almost! Try another one.'
        stage.react('think')
        if (!activeQuestion.retried) talk.line('buddy_try_again', activity ? undefined : captionInDialog)
        activeQuestion.retried = true
        chime([330, 392])
        return
    }
    const retried = activeQuestion.retried
    activeQuestion = null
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
    talk.line(retried ? 'buddy_persistence' : 'buddy_high_five', activity ? undefined : captionInDialog)
    burst()
}
function burst(host = modal) {
    if (reduced.matches) return
    for (let i = 0; i < 22; i++) {
        const el = document.createElement('i')
        el.className = 'confetti'
        el.style.background = ['#ff9870', '#f6c755', '#67d5b0', '#b19bf9'][i % 4]
        host.append(el)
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
    if (key === 'animal') android?.setBuddy?.(s.animal)
    preview = null
    if (modal.open) modal.close()
    const showPurchase = view === 'studio' && buying && closetFilter === 'shop'
    if (showPurchase) closetFilter = 'mine'
    draw()
    if (showPurchase) $('.collectible[aria-pressed=true]')?.scrollIntoView({ block: 'nearest' })
    stage.react(key === 'pet' && id !== 'none' ? 'pet' : cost || key === 'animal' ? 'celebrate' : 'happy')
    if (key === 'animal') talk.line('hello')
    if (key === 'pet' && id !== 'none') sound.greet(id)
    else if (cost) chime([523, 659, 784, 1047], 0.32)
    else chime([660, 880], 0.28)
}
function checkDay() {
    if (currentDay !== today()) {
        currentDay = today()
        attempts.clear()
        s.done = []
        s.homeworkDone = []
        s.practiceProgress = {}
        s.homeworkCelebrated = false
        clearReminder()
        if (practiceCleanup || (modal.open && modal.querySelector('.homeworkWin'))) {
            closeQuestion()
            toast('New homework is ready.')
        }
        refreshHomework()
    }
}
function back() {
    talk.reset()
    if (arcade) arcade.back()
    else if (activity || modal.open) closeQuestion()
    else if (view === 'garden' && garden.back()) return true
    else if (stage.editor.abort()) return true
    else if (panel === 'arrange' && arranger.cancelPreview()) return true
    else if (panel === 'arrange' && $('#spots [aria-pressed=true]')) arranger.pick(null)
    else if (preview) {
        preview = null
        draw()
    } else if (view !== 'room' || panel !== 'quests') openView('room')
    else if (!$('#skip').hidden) stage.cancel()
    else return false
    return true
}
function onRoomChange({ homework, wallet, rejected }) {
    if (!stage) return
    if (wallet || rejected) renderWallet()
    if (homework && practiceCleanup && !practiceCleanup.review) {
        const id = practiceCleanup.id
        if (s.homeworkDone.includes(id)) closeQuestion(false)
        else practiceCleanup.resume(s.practiceProgress[id] || 0)
    }
    if (homework) refreshHomework(false)
    if (rejected) toast('Not enough stars. The balance changed in another tab.')
    if ((wallet || rejected) && !activity && view !== 'garden' && panel !== 'floor' && !arcade &&
        (rejected || panel !== 'arrange')) draw(false)
}
if (stage) {
    window.clubhouseBack = back
    window.clubhouseUpdate = updateProfile
    if (!android) window.addEventListener('storage', checkDay)
    setInterval(checkDay, 15000)
    document.addEventListener('visibilitychange', () => {
        if (!document.hidden) checkDay()
    })
    document.addEventListener('keydown', (event) => {
        if (event.key === 'Escape' && back()) event.preventDefault()
        if (activity && event.code === 'Space' && !event.target.closest('button,input,textarea')) {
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
        if (b.dataset.homework) return startHomework(b.dataset.homework)
        if (b.dataset.action === 'living') {
            s.living = !s.living
            stage.living(s.living, homework(s, profile).locked)
            b.setAttribute('aria-pressed', s.living)
            save()
            if (s.living && reduced.matches) toast('Auto roam pauses when motion is reduced.')
            return
        }
        const { action, place, mood, key, value, buy, answer: id, view: next } = b.dataset
        if (view === 'garden' && garden.handle(b)) return
        if (b.id === 'audio') return setSound(!s.sound)
        if (b.id === 'profile') {
            if (activity) closeQuestion()
            stage.cancel()
            return show(settingsPanel(profile))
        }
        const alreadyOffered = b.hasAttribute('data-proceed') || b.closest('dialog')?.querySelector('.buddyInline')
        if (b.dataset.launch || action === 'classic') {
            const route = b.dataset.launch
            if (lessonName(route) && !alreadyOffered &&
                offerInstead(route, 'data-launch="' + route + '"', lessonName(route))) return
            if (modal.open || activity) closeQuestion()
            stage.cancel()
            if (action === 'classic') android?.fallback()
            else android?.launch(route)
            return
        }
        if (b.dataset.practice) {
            if (!alreadyOffered &&
                offerInstead('practice', 'data-practice="' + b.dataset.practice + '"', 'Quick practice')) return
            return ask(b.dataset.practice)
        }
        if (b.dataset.closet) {
            closetFilter = b.dataset.closet
            preview = null
            draw(false)
            $('.closetGrid').scrollTop = 0
            $('.closetFilters [aria-pressed=true]').focus({ preventScroll: true })
            return
        }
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
        if (action === 'visitGarden') return openView('garden', 'quests', b.hasAttribute('data-proceed'))
        if (action === 'visitArcade') {
            if (activity) closeQuestion()
            return stage.go('tv')
        }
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
        if (mood === 'pet') sound.greet(displayState().pet)
        else if (mood === 'celebrate') chime([523, 659, 784, 659, 784, 1047], 0.23, 0.145)
        else if (place) chime([440, 587], 0.16)
        else chime()
        if (next) openView(next)
        if (place) stage.go(place)
        if (b.id === 'skip') stage.finish()
        if (mood) {
            stage.cancel()
            stage.react(mood)
            const clip = { wave: 'hello', cheer: 'companion_cheering', celebrate: 'dance', pet: 'pet' }[mood]
            if (clip && displayState().animal === s.animal) talk.line(clip)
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
    android?.setBuddy?.(s.animal)
    if (!celebrateHomework() && celebrateOnReturn) {
        stage.react('cheer')
        talk.line('companion_cheering')
        toast('New stars for your clubhouse!')
    }
    celebrateOnReturn = false
    android?.ready()
} else android?.fallback()
