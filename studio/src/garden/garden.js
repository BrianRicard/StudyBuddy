import { ArrowLeft, BookOpen, Check, Gift, Plus, Sprout, Trees, Bug, RotateCcw, ChevronRight, FlaskConical } from 'lucide'
import { icon, star } from '../panels.js'
import { answerGarden, gardenPrize } from '../state.js'
import { gardenGifts } from '../keepsakes.js'
import { art } from './art.js'
import { crops, kinds, stages, stageIcons, growth, finished, lesson, plantSeed } from './lessons.js'
import './garden.css'
import { startTrial } from './experiment.js'
import { renderTrial, handleTrial } from './experimentView.js'

const insects = {
    bee: [
        'Bee',
        'Pollinator',
        'See the fuzzy hairs? Pollen sticks to them when a bee visits a flower for nectar or pollen. A few grains can rub off on the next flower.',
        'Bees have two pairs of wings. Can you find the feelers on the head?',
    ],
    butterfly: [
        'Butterfly',
        'Pollinator',
        'A butterfly unrolls a long mouthpart like a drinking straw to sip nectar. It can carry pollen on its body and legs.',
        'A butterfly starts as an egg, hatches into a caterpillar, forms a chrysalis and emerges with wings.',
    ],
    aphid: [
        'Aphid',
        'Sap feeder',
        'An aphid uses its mouth like a tiny straw to sip sap. Many aphids on one plant can slow its growth. That makes them a pest here.',
        'Look for two little tubes near the tail. Many aphids can release sticky drops from them to defend themselves.',
    ],
    ladybug: [
        'Ladybug',
        'Predator',
        'This beetle hunts other insects. Many ladybugs eat aphids. A predator can help keep a garden in balance.',
        'The spotted covers protect the flying wings folded underneath. The spots do not tell its age!',
    ],
}
const specimens = {
    fern: {
        name: 'Fern',
        clue: 'A fern leaf is called a frond. Look for brown dots under a frond. These are groups of tiny cases that open and let dust-like specks float away.',
        method: 'Spores',
        info: 'A spore can grow into a tiny plant. Later, a new leafy fern can grow from it. Ferns have no flowers or seeds.',
    },
    pine: {
        name: 'Pine',
        clue: 'Pines are conifers. Their leaves look like needles. See the woody brown shapes? Seeds grow on their scales.',
        method: 'Cones',
        info: 'Wind carries pollen from small pollen cones to seed cones. When the seed cones open, winged seeds can spin away.',
    },
    sunflower: {
        name: 'Sunflower',
        clue: 'This plant has bright yellow petals that attract insects. Look for the dark centre. Hundreds of tiny blooms are packed inside.',
        method: 'Flowers',
        info: 'Flowering plants can form fruits with seeds inside. A pumpkin, a pea pod and a sunflower seed in its shell are all fruits!',
    },
}
function comparison(specimen, guess) {
    const current = specimens[specimen]
    const correct = guess === current.method
    const names = Object.keys(specimens)
    const feedback = correct
        ? 'You found it! ' + current.info
        : guess
          ? guess + ' go with the ' + names.find((id) => specimens[id].method === guess) + '. Try again.'
          : ''
    return (
        '<div class="guideChoices">' +
        names.map((id) => thumb(id, specimen, 'specimen')).join('') +
        '</div><h2>' +
        current.name +
        '</h2><p>' +
        current.clue +
        '</p><p class="gardenQuestion">Which clue fits its life cycle?</p><div class="typeChoices">' +
        ['Flowers', 'Cones', 'Spores']
            .map(
                (name) =>
                    '<button data-guess="' +
                    name +
                    '" aria-pressed="' +
                    (name === guess) +
                    '">' +
                    name +
                    '</button>',
            )
            .join('') +
        '</div><p role="status" class="' +
        (correct ? 'plantNote' : 'gardenFeedback') +
        '">' +
        feedback +
        '</p>' +
        (correct ? action('compare', 'Next plant' + icon(ChevronRight, 16), 'nextStage') : '')
    )
}
const pollinationNotes = {
    sunflower:
        'Each head is a group of tiny flowers. Bees and butterflies can carry pollen from one to another.',
    pea: 'A pea can pollinate itself. Its pollen can move to the stigma in the same flower before it opens.',
    pumpkin:
        'A bee carries pollen from a male flower to a female flower. Spot the tiny swelling under the female flower.',
    radish: 'Bees visit radish flowers for food. They can bring pollen from flowers on other radish plants.',
}
const previewStage = { sunflower: 4, pea: 5, pumpkin: 5, radish: 3 }
const notes = [
    'A seed contains a tiny plant and stored food. Its outer coat helps protect it.',
    'With water, air and the right temperature, a seed can sprout. A tiny root usually appears first.',
    'Roots take up water and minerals. The shoot grows up and unfolds its first leaves.',
    'Leaves use light, water and carbon dioxide to make sugar. This is photosynthesis. It releases oxygen into the air.',
    'Pollen travels from an anther to a stigma. Sometimes it travels on a visitor. Sometimes it stays in one flower.',
    'After fertilization, seeds form. A fruit protects them. A seed can travel to a new place and the cycle can start again.',
]
function cycle(at, interactive = false) {
    return (
        '<div class="lifeCycle" aria-label="Life cycle">' +
        stageIcons
            .map((id, i) => {
                const attrs = i === at ? 'aria-current="step"' : i < at ? 'class="past"' : ''
                const text = art(id) + '<span class="sr">' + stages[i] + '</span>'
                return interactive
                    ? '<button data-phase="' + i + '" ' + attrs + '>' + text + '</button>'
                    : '<div ' + attrs + ' title="' + stages[i] + '">' + text + '</div>'
            })
            .join('') +
        '</div>'
    )
}
const action = (id, content, cls = '') =>
    '<button data-garden="' + id + '" class="' + cls + '">' + content + '</button>'
const label = (id) => crops[id]?.name ?? specimens[id]?.name ?? insects[id][0]
const thumb = (id, active, attr, subtitle = '') =>
    '<button data-' +
    attr +
    '="' +
    id +
    '" aria-pressed="' +
    (id === active) +
    '">' +
    art(id) +
    '<span>' +
    label(id) +
    (subtitle ? '<small>' + subtitle + '</small>' : '') +
    '</span></button>'
const notebook = action('guide', icon(BookOpen, 18) + 'Field guide', 'fieldGuide')
const lab = action('lab', icon(FlaskConical, 18) + 'Plant lab', 'fieldGuide openLab')
const eyebrow = (text) =>
    '<div class="gardenTop"><span>' + icon(Sprout, 18) + text + '</span>' + lab + notebook + '</div>'
const heading = (title) => '<h1 tabindex="-1">' + title + '</h1>'

function seedPicker(kind, owned) {
    return (
        eyebrow('My garden') +
        heading('Pick a seed') +
        '<div class="seedGrid">' +
        kinds.map((id) => thumb(id, kind, 'seed', crops[id].type)).join('') +
        '</div>' +
        '<p class="plantNote">' +
        crops[kind].intro +
        '</p>' +
        action('plant', icon(Sprout, 22) + 'Plant ' + kind, 'gardenGo') +
        '<p class="gardenEarn">' +
        (owned
            ? icon(Check, 17) + 'Gift collected · Grow again for fun'
            : 'First harvest earns ' + star + gardenPrize + ' and a room gift') +
        '</p>'
    )
}
function lessonPanel(plot, gift, won) {
    const current = lesson(plot)
    const phase = growth[plot.step]
    const done = plot.step === finished
    const choices = done
        ? '<div class="harvest">' +
          art(plot.kind) +
          '<div><b>' +
          gift.label +
          '</b> <small>' +
          (won ? '+' + gardenPrize + ' stars · New room gift!' : 'In your gift collection') +
          '</small></div></div>' +
          action('gifts', icon(Gift) + 'Decorate with gifts', 'gardenGo') +
          action('again', icon(RotateCcw, 16) + 'Plant another seed', 'replant')
        : '<p class="gardenQuestion">' +
          current.question +
          '</p>' +
          '<div class="gardenOptions">' +
          current.options
              .map(
                  ([key, label, id]) =>
                      '<button data-pick="' +
                      key +
                      '" class="' +
                      (current.options.length === 1 ? 'gardenGo' : '') +
                      '">' +
                      art(id) +
                      label +
                      '</button>',
              )
              .join('') +
          '</div><p class="gardenFeedback" role="status"></p>'
    return (
        eyebrow(crops[plot.kind].name) +
        cycle(phase) +
        '<div class="stepName">' +
        (phase + 1) +
        ' of 6 · ' +
        stages[phase] +
        '</div>' +
        heading(current.title) +
        '<p>' +
        current.fact +
        '</p>' +
        choices
    )
}
function guide(page, kind, phase, insect, owned, specimen, guess) {
    let body
    if (page === 'types') body = comparison(specimen, guess)
    else if (page === 'bugs') {
        const [name, role, info, clue] = insects[insect]
        body =
            '<div class="guideChoices">' +
            Object.keys(insects)
                .map((id) => thumb(id, insect, 'insect'))
                .join('') +
            '</div><h2>' +
            name +
            ' <small>' +
            role +
            '</small></h2><p>' +
            info +
            '</p><p class="plantNote">' +
            clue +
            '</p>'
    } else {
        const grown = gardenGifts.filter((g) => owned.includes(g.id))
        body =
            '<div class="guideChoices">' +
            kinds.map((id) => thumb(id, kind, 'species')).join('') +
            '</div>' +
            cycle(phase, true) +
            '<h2>' +
            stages[phase] +
            '</h2><p>' +
            notes[phase] +
            '</p><p class="plantNote">' +
            [
                crops[kind].intro,
                'This model speeds up growth. In a garden, it can take days just to see a shoot!',
                'All four garden plants make flowers. Ferns make spores instead. Pine trees grow their seeds in cones.',
                crops[kind].leaf,
                pollinationNotes[kind],
                crops[kind].fruit,
            ][phase] +
            '</p>' +
            action(
                'next',
                (phase === 5 ? 'Back to the seed' : stages[phase + 1]) + icon(ChevronRight, 16),
                'nextStage',
            ) +
            '<div class="collection">Harvest gifts · ' +
            grown.length +
            ' / 4 <span>' +
            grown.map((g) => art(g.kind)).join('') +
            '</span></div>'
    }
    return (
        action('return', icon(ArrowLeft, 16) + 'Back to my plot', 'backToPlot') +
        heading('Field guide') +
        '<div class="gardenTabs"><button data-guide="plants" aria-pressed="' +
        (page === 'plants') +
        '">' +
        icon(Sprout, 17) +
        'Plants</button><button data-guide="bugs" aria-pressed="' +
        (page === 'bugs') +
        '">' +
        icon(Bug, 17) +
        'Insects</button><button data-guide="types" aria-pressed="' +
        (page === 'types') +
        '">' +
        icon(Trees, 17) +
        'Plant types</button></div>' +
        body
    )
}
function plotButtons({ plots, active }) {
    return (
        '<div class="plotList" role="group" aria-label="Garden plots">' +
        plots
            .map(
                (p, i) =>
                    '<button data-plot="' +
                    i +
                    '" aria-pressed="' +
                    (active === i) +
                    '">' +
                    (p ? art(p.kind) : icon(Plus, 19)) +
                    '<span>Plot ' +
                    (i + 1) +
                    '<small>' +
                    (p ? crops[p.kind].name : 'Empty') +
                    '</small></span></button>',
            )
            .join('') +
        '</div>'
    )
}
function pins(step) {
    if (step === 0)
        return '<button class="canTarget" data-pin="water" data-pick="water" aria-label="Use watering can"></button>'
    if (step === 1)
        return '<button data-pin="shoot" data-pick="shoot">Shoot</button><button data-pin="root" data-pick="root">Root</button>'
    if (step === 3) return '<span data-pin="aphids">Aphids</span>'
    if (step === 6)
        return (
            '<span data-pin="carrier"></span><div class="carryHint">Drag pollen or tap a flower</div>' +
            ['left', 'right']
                .map(
                    (id) =>
                        '<button class="bloomTarget" data-pin="' +
                        id +
                        '" data-pick="' +
                        id +
                        '" aria-label="Pollinate ' +
                        id +
                        ' flower"></button>',
                )
                .join('')
        )
    return ''
}

export function createGarden({ state, stage, chime, save, decorate }) {
    const garden = state.garden
    const panel = document.querySelector('aside')
    const toolbar = document.querySelector('#toolbar')
    const overlay = document.querySelector('#gardenOverlay')
    const canvas = document.querySelector('#canvas')
    let page,
        trial,
        won,
        phase,
        kind = kinds[0],
        specimen = 'fern',
        guess = null,
        insect = 'bee'
    function render(cue, focus) {
        const plot = garden.plots[garden.active]
        toolbar.innerHTML = page
            ? action('return', icon(ArrowLeft, 18) + 'Back to my plot', 'hint')
            : plotButtons(garden)
        if (page === 'lab') {
            renderTrial(trial, panel, overlay, canvas, stage, focus)
            if (focus === 'h1') revealCanvas()
            return
        }
        const step = page ? null : (plot?.step ?? null)
        const types = page === 'types'
        const species = types ? specimen : (!page && plot?.kind) || kind
        const gift = gardenGifts.find((g) => g.kind === species)
        const preview = types ? 4 : page === 'bugs' ? 0 : page ? phase : previewStage[species]
        const caption = types
            ? specimens[specimen].name + ' · Up close'
            : page === 'bugs'
              ? insects[insect][0] + ' · Up close'
              : crops[species].name +
                ' · ' +
                (step === null && !page ? 'Preview' : stages[growth[step] ?? preview])
        panel.innerHTML = page
            ? guide(page, kind, phase, insect, state.owned, specimen, guess)
            : plot
              ? lessonPanel(plot, gift, won)
              : seedPicker(kind, state.owned.includes(gift.id))
        overlay.innerHTML =
            '<div class="plotCaption">' +
            (page === 'bugs' ? icon(Bug, 17) : icon(Sprout, 18)) +
            caption +
            '</div>' +
            pins(step)
        canvas.setAttribute('aria-label', caption)
        stage.garden({
            kind: species,
            step,
            preview,
            insect: page === 'bugs' ? insect : null,
            cue,
            target: plot?.bloom,
        })
        if (focus) panel.querySelector(focus)?.focus({ preventScroll: true })
        panel.scrollTop = page === 'types' && guess ? panel.scrollHeight : 0
        save()
        if ((cue || page || focus === 'h1') && !(page === 'types' && guess)) revealCanvas()
    }
    function revealCanvas() {
        const top = canvas.getBoundingClientRect().top
        if (window.scrollY && top < -8) window.scrollBy(0, top - 8)
    }
    function open() {
        page = null
        won = false
        render()
    }
    function back() {
        if (!page) return false
        const focus = page === 'lab' ? '.openLab' : '[data-garden="guide"]'
        page = null
        render(null, focus)
        return true
    }
    function handle(button, dragged = false) {
        const { garden: act, plot, pick, seed, species, guide, insect: bug, phase: at } = button.dataset
        const current = garden.plots[garden.active]
        let cue,
            focus = 'h1'
        if (act === 'return') return back()
        if (act === 'gifts') {
            decorate()
            return true
        }
        if (act === 'lab') {
            page = 'lab'
            trial = startTrial(current?.kind || kind)
        } else if (page === 'lab') {
            focus = handleTrial(trial, button)
            if (!focus) return false
        } else if (plot !== undefined) {
            garden.active = Number(plot)
            won = false
            kind = kinds.find((id) => !garden.plots.some((p) => p?.kind === id)) || kinds[0]
        } else if (seed) {
            kind = seed
            focus = '[data-seed="' + seed + '"]'
        } else if (act === 'plant') {
            if (!plantSeed(garden, kind)) return true
            cue = 'plant'
        } else if (act === 'again' && current?.step === finished) {
            garden.plots[garden.active] = null
            kind = gardenGifts.find((g) => !state.owned.includes(g.id))?.kind || current.kind
            won = false
        } else if (act === 'guide') {
            page = 'plants'
            kind = current?.kind || kind
            phase = growth[current?.step] ?? previewStage[kind]
        } else if (guide) {
            page = guide
            focus = '[data-guide="' + guide + '"]'
        } else if (button.dataset.specimen || act === 'compare') {
            const names = Object.keys(specimens)
            specimen = button.dataset.specimen || names[(names.indexOf(specimen) + 1) % names.length]
            guess = null
            focus = '[data-specimen="' + specimen + '"]'
        } else if (button.dataset.guess) {
            guess = button.dataset.guess
            focus = '[data-guess="' + guess + '"]'
            cue = guess === specimens[specimen].method ? 'win' : null
        } else if (species) {
            kind = species
            focus = '[data-species="' + kind + '"]'
        } else if (bug) {
            insect = bug
            focus = '[data-insect="' + bug + '"]'
        } else if (at !== undefined || act === 'next') {
            phase = at === undefined ? (phase + 1) % stages.length : Number(at)
            focus = act === 'next' ? '.nextStage' : '[data-phase="' + phase + '"]'
        } else if (pick && current && !page) {
            const before = state.stars
            if (!answerGarden(state, pick)) {
                const feedback = panel.querySelector('.gardenFeedback')
                const hint = lesson(current).hint
                if (feedback && hint) {
                    feedback.textContent = hint
                    panel
                        .querySelectorAll('[data-pick]')
                        .forEach((b) => b.classList.toggle('retry', b.dataset.pick === pick))
                    if (panel.scrollHeight > panel.clientHeight) panel.scrollTop = panel.scrollHeight
                }
                chime([392, 330], 0.12)
                return true
            }
            won = state.stars > before
            cue = [null, 'water', 'grow', 'light', 'rescue', 'bloom', 'pollen', 'deliver', 'ripen', 'win'][
                current.step
            ]
        } else return false
        render(dragged ? 'dropped' : cue, focus)
        if (cue === 'win') chime([523, 659, 784, 1047, 1318], 0.4)
        else if (cue === 'water') chime([659, 784, 988, 880, 1175], 0.16, 0.13)
        else if (cue === 'deliver') chime([659, 784, 880, 1047], 0.2, 0.21)
        else chime(cue ? [523, 659, 784] : [587, 784], 0.16)
        return true
    }
    // Only the pollen and its source bloom capture a drag. Tapping either
    // flower or using the lesson choices reaches the same biology check.
    let drag
    overlay.addEventListener('pointerdown', (e) => {
        const pin = e.target.closest('[data-pin]')
        if (!e.isPrimary || e.button !== 0 || !pin) return
        const source =
            pin.dataset.pin === 'carrier' ||
            (pin.dataset.pin === 'left' && garden.plots[garden.active]?.kind !== 'radish')
        if (!source) return
        pin.setPointerCapture(e.pointerId)
        drag = { id: e.pointerId, x: e.clientX, y: e.clientY, moving: false }
    })
    overlay.addEventListener('pointermove', (e) => {
        if (drag?.id !== e.pointerId) return
        if (Math.hypot(e.clientX - drag.x, e.clientY - drag.y) > 6) drag.moving = true
        if (drag.moving) stage.carryPollen(e)
    })
    overlay.addEventListener('pointerup', (e) => {
        if (drag?.id !== e.pointerId) return
        if (drag.moving) {
            // Capture puts the subsequent synthetic click on the source.
            const consumed = (click) => click.stopPropagation()
            const pin = e.target
            pin.addEventListener('click', consumed, { once: true })
            setTimeout(() => pin.removeEventListener('click', consumed), 0)
            const hit = document
                .elementsFromPoint(e.clientX, e.clientY)
                .find((el) => el.classList.contains('bloomTarget'))
            stage.carryPollen(null)
            if (hit) handle(hit, true)
        }
        drag = null
    })
    overlay.addEventListener('lostpointercapture', () => {
        if (drag?.moving) stage.carryPollen(null)
        drag = null
    })
    return { open, back, handle }
}
