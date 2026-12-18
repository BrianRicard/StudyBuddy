import {
    createElement,
    Star,
    Check,
    CircleOff,
    X,
    Calculator,
    BookOpen,
    Gamepad2,
    Pencil,
    Shirt,
    Sprout,
    PawPrint,
    Cat,
    Footprints,
    Backpack,
    Glasses,
    Crown,
    Heart,
    ArrowLeft,
    ArrowLeftRight,
    Palette,
    CloudSun,
    Armchair,
    Undo2,
    RotateCcw,
    Sun,
    SwatchBook,
    Image,
    Leaf,
    LampDesk,
    BedDouble,
    Tv,
    Fence,
    CloudRain,
    Flower2,
    ChevronRight,
    Sparkles,
    Paintbrush,
    BookMarked,
    Flame,
    Trophy,
    Gift,
    ChartNoAxesColumn,
    Settings,
    Users,
    Store,
    House,
    Play,
    Zap,
    Grid2x2,
    DoorClosed,
    LockKeyhole,
    ClipboardCheck,
    Lamp,
    ArrowUp,
    ArrowRight,
    ArrowDown,
    Redo2,
    Layers,
    RotateCw,
} from 'lucide'
import { homeworkArt } from './homeworkArt.js'
import { catalog, allowed, price, challenges } from './state.js'
import { pieces, colors } from './floor.js'
import { games } from './arcadeRules.js'

export const icon = (element, size = 20) =>
    createElement(element, { width: size, height: size, 'stroke-width': 2.4, 'aria-hidden': 'true' })
        .outerHTML
export const star = icon(Star, 18)
export const placeIcons = {
    desk: Calculator,
    bed: BookOpen,
    tv: Gamepad2,
    books: Pencil,
    closet: Shirt,
    plant: Sprout,
}
const thumbnails = import.meta.glob('./thumbs/*.webp', { eager: true, query: '?inline', import: 'default' })
const categories = {
    animal: ['Buddies', Cat],
    pet: ['Pets', PawPrint],
    hat: ['Hats', Crown],
    outfit: ['Outfits', Shirt],
    shoes: ['Shoes', Footprints],
    backpack: ['Bags', Backpack],
    glasses: ['Glasses', Glasses],
    charm: ['Charms', Heart],
}
const makeover = {
    decor: [
        'Style',
        Palette,
        [
            ['theme', 'Room theme', Sun],
            ['rug', 'Rug', SwatchBook],
            ['wall', 'Wall art', Image],
            ['plant', 'Plant', Leaf],
        ],
    ],
    floor: ['Build', Grid2x2],
    upgrades: [
        'Shop',
        Armchair,
        [
            ['deskStyle', 'Study desk', LampDesk],
            ['bedStyle', 'Reading nook', BedDouble],
            ['tvStyle', 'Game corner', Tv],
            ['expansion', 'Floor plan', Fence],
        ],
    ],
    sky: [
        'Sky',
        CloudSun,
        [
            ['daylight', 'Time of day', Sun],
            ['weather', 'Weather', CloudRain],
            ['season', 'Season', Flower2],
        ],
    ],
    arrange: ['Gifts', Gift],
}
const back = '<button class="text" data-action="back">' + icon(ArrowLeft, 16) + ' My room</button>'
const stars = (amount) => '<span class="price">' + star + amount + '</span>'
export const selected = (s, k) => catalog[k].find((o) => o.id === s[k])
export function studioTitle(s, key) {
    const buddy = selected(s, 'animal'),
        pet = selected(s, 'pet')
    const featured = key === 'pet' && pet.id !== 'none' ? pet : buddy
    return (
        '<span>' +
        icon(featured === buddy ? Sparkles : PawPrint, 17) +
        featured.label +
        '<small>' +
        featured.trait +
        '</small></span>'
    )
}

function trial(s, preview) {
    if (!preview) return ''
    const { key, id } = preview,
        cost = price(s, key, id),
        item = selected({ [key]: id }, key)
    const enough = cost <= s.stars
    const action = enough ? 'data-buy="' + key + '" data-value="' + id + '"' : 'data-action="quests"'
    const label = enough ? (key === 'pet' ? 'Adopt' : 'Unlock') + stars(cost) : 'Earn stars'
    return (
        '<div class="trial"><button data-action="revert" aria-label="Cancel preview">' +
        icon(X, 18) +
        '</button>' +
        '<div><strong>' +
        item.label +
        '</strong><small>' +
        (enough ? 'Previewing' : cost - s.stars + ' more stars') +
        '</small></div>' +
        '<button class="unlock" ' +
        action +
        '>' +
        label +
        '</button></div>'
    )
}

export function avatarPanel(s, key, preview, filter = 'all') {
    const current = preview?.id || s[key]
    const available = catalog[key].filter((item) => allowed(s, item))
    const owned = (item) => !item.price || s.owned.includes(item.id)
    const choices = {
        all: available,
        mine: available.filter(owned),
        shop: available.filter((item) => !owned(item)).sort((a, b) => a.price - b.price),
    }
    const filters = Object.entries({ all: 'All', mine: 'Mine', shop: 'Shop' }).map(([id, label]) => {
        const count = choices[id].filter((item) => item.id !== 'none').length
        return `<button data-closet="${id}" aria-pressed="${filter === id}">${label}<span>${count}</span></button>`
    })
    return (
        '<div class="shelf">' +
        '<div class="closetTitle">' + back + '<h1>Avatar studio</h1></div>' +
        '<div class="categories" role="group" aria-label="Studio categories">' +
        Object.entries(categories)
            .map(
                ([k, [label, ico]]) =>
                    '<button data-category="' +
                    k +
                    '" aria-pressed="' +
                    (k === key) +
                    '">' +
                    icon(ico, 21) +
                    label +
                    '</button>',
            )
            .join('') +
        '</div>' +
        '<div class="closetFilters" role="group" aria-label="Show items">' + filters.join('') + '</div>' +
        trial(s, preview) +
        '</div>' +
        '<div class="closetGrid">' +
        (choices[filter].length ? '' : '<p class="collectionDone">' + icon(Check, 21) + 'You have them all!</p>') +
        choices[filter]
            .map((item) => {
                const cost = price(s, key, item.id),
                    isOn = item.id === current
                const image =
                    item.id === 'none'
                        ? icon(CircleOff, 36)
                        : '<img alt="" src="' + thumbnails['./thumbs/' + item.id + '.webp'] + '">'
                const rank =
                    item.rarity && item.rarity !== 'common' ? '<small>' + item.rarity + '</small>' : ''
                return (
                    '<button data-key="' +
                    key +
                    '" data-value="' +
                    item.id +
                    '" class="collectible ' +
                    (item.rarity || 'common') +
                    '" aria-pressed="' +
                    isOn +
                    '">' +
                    '<span class="portrait">' +
                    image +
                    '</span><strong>' +
                    item.label +
                    '</strong>' +
                    '<span class="meta' + (cost && cost <= s.stars ? ' affordable' : '') + '">' +
                    rank +
                    (cost ? stars(cost) : isOn ? icon(Check, 16) : item.trait || 'Owned') +
                    '</span></button>'
                )
            })
            .join('') +
        '</div>'
    )
}
const floorIcons = {
    bed: BedDouble,
    desk: LampDesk,
    tv: Tv,
    closet: DoorClosed,
    nightstand: Lamp,
    books: BookMarked,
    plant: Sprout,
    rug: SwatchBook,
}
const floorButton = (action, ico, title, text = '') =>
    '<button data-floor="' +
    action +
    '" aria-label="' +
    title +
    '" title="' +
    title +
    '">' +
    icon(ico, 18) +
    text +
    '</button>'
export function floorToolbar() {
    return (
        '<div class="buildTools">' +
        floorButton('undo', Undo2, 'Undo') +
        floorButton('redo', Redo2, 'Redo') +
        floorButton('reset', RotateCcw, 'Reset furniture', 'Reset') +
        '<button data-action="finish">' +
        icon(Check, 18) +
        'Done</button></div>'
    )
}
function buildPanel() {
    const piecesList = Object.entries(pieces)
        .map(
            ([id, item]) =>
                '<button data-piece="' + id + '">' + icon(floorIcons[id], 22) + item.label + '</button>',
        )
        .join('')
    const choices = ['', ...Object.keys(colors)]
        .map(
            (value) =>
                '<button data-swatch="' +
                value +
                '" title="' +
                (colors[value] || 'Original colour') +
                '" aria-label="' +
                (colors[value] || 'Original colour') +
                '"><i style="background:' +
                (value || 'white') +
                '">' +
                (value ? '' : icon(RotateCcw, 15)) +
                '</i></button>',
        )
        .join('')
    return (
        '<div class="buildPanel">' +
        '<div class="plans"><span>' +
        icon(Layers, 17) +
        'Layout</span>' +
        [0, 1, 2]
            .map(
                (i) =>
                    '<button aria-label="Layout ' +
                    (i + 1) +
                    '" data-plan="' +
                    i +
                    '">' +
                    (i + 1) +
                    '</button>',
            )
            .join('') +
        '</div>' +
        '<div class="floorPieces">' +
        piecesList +
        '</div>' +
        '<div class="pieceActions"><strong id="pieceName"></strong>' +
        floorButton('turn', RotateCcw, 'Turn left 90 degrees') +
        floorButton('clockwise', RotateCw, 'Turn right 90 degrees') +
        '</div>' +
        '<div class="swatches" role="group" aria-label="Furniture colour">' +
        choices +
        '</div>' +
        '<div class="arrows" role="group" aria-label="Move one square">' +
        floorButton('left', ArrowLeft, 'Move left') +
        floorButton('up', ArrowUp, 'Move up') +
        floorButton('down', ArrowDown, 'Move down') +
        floorButton('right', ArrowRight, 'Move right') +
        '</div>' +
        '<p class="autoSave">' +
        icon(Check, 15) +
        'Saves automatically</p></div>'
    )
}
export function decorPanel(s, panel, preview) {
    const tabs = Object.entries(makeover)
        .map(
            ([k, [label, ico]]) =>
                '<button data-action="' +
                (k === 'decor' ? 'decorate' : k) +
                '" aria-pressed="' +
                (panel === k) +
                '">' +
                icon(ico, 18) +
                label +
                '</button>',
        )
        .join('')
    const title =
        '<div class="shelf">' +
        back +
        '<h1>Room makeover</h1><div class="makeoverTabs" role="group" aria-label="Room makeover">' +
        tabs +
        '</div>' +
        trial(s, preview) +
        '</div>'
    if (panel === 'floor') return title + buildPanel()
    if (panel === 'arrange')
        return (
            title +
            '<p>Pick a spot for a gift, or drag to swap.</p><div class="choices" id="itemList" role="group" aria-label="Room items"></div>' +
            '<div class="moveActions"><button data-action="undo">' +
            icon(Undo2, 17) +
            'Undo</button><button data-action="redo">' +
            icon(Redo2, 17) +
            'Redo</button>' +
            '<button data-action="restore">' +
            icon(RotateCcw, 16) +
            'Reset</button>' +
            '<button class="primary" data-action="finish">' +
            icon(Check) +
            'Done</button></div><section id="giftShelf"></section>'
        )
    return (
        title +
        (panel === 'sky'
            ? '<p>Automatic follows your clock and calendar, with pretend weather every four hours.</p>'
            : '') +
        makeover[panel][2]
            .map(
                ([key, name, ico]) =>
                    '<section><h2>' +
                    icon(ico, 17) +
                    name +
                    '</h2><div class="choices ' +
                    panel +
                    '">' +
                    catalog[key]
                        .map(({ id, label, color, trait }) => {
                            const cost = price(s, key, id)
                            const active = preview?.key === key ? preview.id === id : s[key] === id
                            return (
                                '<button data-key="' +
                                key +
                                '" data-value="' +
                                id +
                                '" aria-pressed="' +
                                active +
                                '">' +
                                (color ? '<i style="background:' + color + '"></i>' : '') +
                                label +
                                (cost ? stars(cost) : trait ? '<small>' + trait + '</small>' : '') +
                                '</button>'
                            )
                        })
                        .join('') +
                    '</div></section>',
            )
            .join('')
    )
}

const subjects = {
    desk: [
        'Math',
        'Numbers & puzzles',
        {
            math: 'Math practice',
            tables: 'Times tables',
            mathLabs: 'Math labs',
            mathChallenge: 'Math challenge',
        },
    ],
    bed: ['Reading', 'Stories & poetry', { reading: 'Read a story', poems: 'Poems' }],
    books: [
        'Word games',
        'Spelling & grammar',
        {
            dictee: 'Dictation',
            wordGarden: 'Word garden',
            conjugation: 'Conjugation',
            atelier: 'Verb Workshop',
            grammar: 'Grammar',
        },
    ],
    tv: ['Buddy Arcade', 'Three mini-games', {}],
}
const names = {
    dailyMix: 'Daily mix',
    fractionsLab: 'Fractions',
    clockLab: 'Clock lab',
    moneyLab: 'Canadian money',
    wordProblemsLab: 'Word problems',
    geometryLab: 'Geometry',
    ...Object.assign({}, ...Object.values(subjects).map((row) => row[2])),
    math: 'Speed Math',
    conjugation: 'Beat the Verb Quest boss',
}
export function launchList(id) {
    return (
        '<div class="launchList">' +
        Object.entries(subjects[id][2])
            .map(
                ([route, label]) =>
                    '<button data-launch="' + route + '">' + label + icon(ChevronRight, 18) + '</button>',
            )
            .join('') +
        '<button data-practice="' +
        id +
        '">' +
        icon(Zap, 18) +
        'Quick practice</button></div>'
    )
}
export function settingsPanel(profile) {
    return (
        '<h2 id="title">My StudyBuddy</h2><div class="launchList">' +
        [
            ['profiles', 'Switch profile', Users],
            ['stats', 'My progress', ChartNoAxesColumn],
            ['trophies', 'Trophies', Trophy],
            ['rewards', 'Classic rewards', Store],
            ['chest', 'Weekly chest', Gift],
            ['settings', 'Settings', Settings],
        ]
            .filter(([id]) => id !== 'chest' || profile.chestReady)
            .map(
                ([id, label, ico]) =>
                    '<button data-launch="' +
                    id +
                    '">' +
                    icon(ico) +
                    label +
                    icon(ChevronRight, 18) +
                    '</button>',
            )
            .join('') +
        '<button data-action="classic">' +
        icon(House) +
        'Classic home</button></div>'
    )
}

const lessonNames = { dictee: 'Dictée', tables: 'Times tables' }
export function stationRoutes(id) {
    return Object.keys(subjects[id][2])
}

export function lessonName(route) {
    return Object.hasOwn(lessonNames, route) ? lessonNames[route] : Object.hasOwn(names, route) ? names[route] : ''
}

export function buddyRequest(animal, { id, text }, layout) {
    const portrait = '<img alt="" src="' + thumbnails['./thumbs/' + animal + '.webp'] + '">'
    const quote = '<span class="buddyQuote" translate="no">' + text + '</span>'
    const target = Object.hasOwn(lessonNames, id) ? 'data-homework' : 'data-launch'
    const link = target + '="' + id + '"'
    if (layout === 'inline') {
        return '<button class="buddyInline" ' + link + '>' + portrait + '<span>' + quote +
            '<strong>' + lessonName(id) + icon(ChevronRight, 16) + '</strong></span></button>'
    }
    return '<h2 id="title" class="buddyHeading">' + portrait + quote + '</h2>' +
        (layout === 'locked' ? '' : '<button class="primary" ' + link + '>' +
            icon(Play, 18) + lessonName(id) + '</button>')
}

function assignmentLabel(label) {
    if (!label) return ''
    // Names of lists come from a parent's device.
    const span = document.createElement('span')
    span.className = 'assignmentLabel'
    span.textContent = label
    return span.outerHTML
}

export function homeworkList(plan, native, preferred) {
    if (!plan.ready) return '<p role="status" class="checking">Checking today’s lessons…</p>'
    const first = plan.tasks.find((t) => t.id === preferred && !t.complete) || plan.tasks.find((t) => !t.complete)
    return '<div class="assignments">' + plan.tasks.map((task) => {
        const { id, complete, target, done } = task
        const instructions = native
            ? id === 'dictee' ? 'Try a list of 3+ French words' : 'Finish a multiplication drill'
            : id === 'dictee' ? 'Spell 3 French words' : 'Solve 5 facts'
        const sessions = target > 1 ? done + ' / ' + target + ' sessions' : ''
        const progress = task.progress ? task.progress + ' / ' + task.total : ''
        const details = [
            task.resume && '<span>Continue</span>',
            progress && '<span>' + progress + '</span>',
            sessions && '<span>' + sessions + '</span>',
            assignmentLabel(task.label),
        ].filter(Boolean).join(' · ') || instructions
        return `<button class="assignment${complete ? ' complete' : task === first ? ' first' : ''}" data-homework="${id}">
            ${homeworkArt(id)}
            <span>${lessonNames[id]}<small>${complete ? 'Complete!' : details}</small></span>
            <i>${icon(complete ? Check : Play, 19)}</i>
        </button>`
    }).join('') + '</div>'
}

function homeworkHeading(plan, native) {
    const greeting = native ? '<h1 id="greeting"></h1>' : '<h1>Today’s homework</h1>'
    return `<div class="eyebrow">${icon(ClipboardCheck, 17)}Required today
        <span class="spacer"></span><span class="taskCount">${plan.completed} / ${plan.tasks.length}</span></div>
        ${greeting}
        ${homeworkList(plan, native)}
        ${plan.ready && native?.warmUp
            ? '<button class="warmUp" data-launch="warmUp">' + icon(Sparkles, 17) +
                'Optional warm-up' + icon(ChevronRight, 18) + '</button>' : ''}
        <div class="unlockNote">${icon(LockKeyhole, 16)} Finish to open Garden &amp; Arcade</div>`
}

export function unlockedActivities() {
    return `<div class="unlockedActivities">
        <button data-action="visitGarden">${icon(Sprout, 20)}Visit garden</button>
        <button data-action="visitArcade">${icon(Gamepad2, 20)}Play arcade</button>
    </div>`
}

export function questPanel(s, native, plan) {
    const ids = Object.keys(subjects)
    const done = (id) => s.done.includes(id) || (id === 'tv' && games.some((g) => s.done.includes(g.id)))
    const count = ids.filter(done).length
    const next = Object.hasOwn(names, native?.next) ? native.next : 'dailyMix'
    const assigned = native?.pending?.includes(next)
    const title = plan.locked ? homeworkHeading(plan, native) : native
        ? '<div class="eyebrow">' +
          icon(Flame, 16) +
          Math.max(0, Number(native.streak) || 0) +
          ' day streak<span class="spacer"></span>' +
          (native.dailyGoal
              ? Math.max(0, Number(native.sessions) || 0) + ' / ' + Number(native.dailyGoal) + ' today'
              : '') +
          '</div>' +
          '<h1 id="greeting"></h1><div class="homeworkDone">' +
          icon(Trophy, 18) + (assigned ? 'Garden and Arcade are open!' : 'Homework complete!') + '</div>' + unlockedActivities() + '<button data-launch="' +
          next +
          '" class="next">' +
          icon(BookMarked, 24) +
          '<span>' + (assigned ? 'Up next' : 'Optional activities') + '<strong>' +
          names[next] +
          '</strong></span>' +
          icon(Play, 22) +
          '</button>'
        : '<div class="eyebrow">' +
          icon(Sparkles, 17) +
          'Homework complete</div><h1>' +
          (count === ids.length ? 'You did it!' : 'Optional activities') +
          '</h1>' +
          '<p>' +
          (count === ids.length
              ? 'All done! Play again for fun.'
              : 'Garden and Arcade are open!') +
          '</p>' +
          '<div class="progress"><div>' +
          ids.map((_, i) => '<b class="' + (i < count ? 'filled' : '') + '"></b>').join('') +
          '</div><strong>' +
          count +
          ' / 4</strong></div>'
    return (
        title +
        (plan.locked ? '<div class="lessonsLabel">Optional activities</div>' : '') +
        '<div id="quests">' +
        ids
            .map((id) => {
                const [title, sub] =
                    native || id === 'tv' ? subjects[id] : [challenges[id].title, challenges[id].sub]
                if (plan.locked) {
                    const locked = id === 'tv'
                    return `<button class="quest ${id}" data-place="${id}">
                        ${icon(locked ? LockKeyhole : placeIcons[id], 19)}
                        ${locked ? 'Arcade' : native ? title : challenges[id].title}
                    </button>`
                }
                const gameBonus = games.reduce((n, g) => n + (s.done.includes(g.id) ? 0 : g.bonus), 0)
                const prize = done(id)
                    ? '<span class="done">' + icon(Check, 16) + 'Done</span>'
                    : '<span class="reward">' +
                      star +
                      (id === 'tv' ? gameBonus : challenges[id].bonus) +
                      '</span>'
                return (
                    '<button class="quest ' +
                    id +
                    '" data-place="' +
                    id +
                    '"><span class="symbol">' +
                    icon(placeIcons[id], 25) +
                    '</span><span>' +
                    title +
                    '<small>' +
                    sub +
                    '</small></span>' +
                    (native ? '<span class="spacer"></span>' : prize) +
                    icon(ChevronRight, 18) +
                    '</button>'
                )
            })
            .join('') +
        '</div><div class="homeActions"><button class="primary" data-action="decorate">' +
        icon(Paintbrush) +
        'Decorate room</button>' +
        '<button class="petTab" data-action="pets">' +
        icon(PawPrint, 21) +
        'Pets</button></div>'
    )
}
