import { createElement, Heart, Play, Square, BookOpen, RotateCcw, PartyPopper, X, Download, ListMusic, Check, ChevronRight } from 'lucide'
import { createBuddyStage } from './buddyStage.js'
import bunny from '../src/thumbs/bunny.webp'
import fox from '../src/thumbs/fox.webp'
import panda from '../src/thumbs/panda.webp'
import meadow from './meadow.svg?raw'
import words from './script.json'
import timing from './timings.json'
import './style.css'

const clips = import.meta.glob('./clips/*.mp3', { eager: true, query: '?inline', import: 'default' })
const actors = { bunny, fox, panda }
const scenes = { reading: BookOpen, retry: RotateCcw, celebrate: PartyPopper }
const names = {
    bunny: ['Clover', 'Petal', 'Pip'],
    fox: ['Scout', 'Ember', 'Finn'],
    panda: ['Bao', 'Lulu', 'Mochi'],
}
const copy = {
    en: {
        bunny: 'Bunny', fox: 'Fox', panda: 'Panda', reading: 'Reading', retry: 'Try again', celebrate: 'Celebrate',
        title: 'Voice studio', subtitle: 'Find the perfect voice for each buddy.', language: 'Language', who: 'Choose a buddy',
        which: 'Choose a line', titleFor: name => name + '’s voices', playAll: 'Play all', play: 'Play', stop: 'Stop',
        pick: 'Choose', picks: 'My picks', close: 'Close', change: 'Choose a voice', download: 'Download my picks',
        saved: 'Your picks are saved on this device.', note: 'Choose one voice per buddy for both languages.',
        private: 'Storage is unavailable. Download your picks before closing this page.',
        error: 'This clip couldn’t play. Tap play to try again.',
        desc: { bunny: ['Bright & bouncy', 'Soft & calm', 'Playful & quick'], fox: ['Cheeky & curious', 'Bright & curious', 'Clever & quick'], panda: ['Cozy & calm', 'Soft & dreamy', 'Sleepy & sweet'] },
    },
    fr: {
        bunny: 'Lapin', fox: 'Renard', panda: 'Panda', reading: 'Lecture', retry: 'Réessayer', celebrate: 'Bravo',
        title: 'Studio de voix', subtitle: 'Trouve la voix idéale pour chaque compagnon.', language: 'Langue', who: 'Choisir un compagnon',
        which: 'Choisir une réplique', titleFor: name => 'Voix de ' + name, playAll: 'Tout écouter', play: 'Écouter', stop: 'Arrêter',
        pick: 'Choisir', picks: 'Mes choix', close: 'Fermer', change: 'Choisir une voix', download: 'Télécharger mes choix',
        saved: 'Tes choix sont enregistrés sur cet appareil.', note: 'Choisis une voix par compagnon pour les deux langues.',
        private: 'Le stockage est indisponible. Télécharge tes choix avant de quitter la page.',
        error: 'Lecture impossible. Appuie sur le bouton pour réessayer.',
        desc: { bunny: ['Vif et enjoué', 'Doux et calme', 'Vif et taquin'], fox: ['Curieux et espiègle', 'Vif et curieux', 'Rapide et malin'], panda: ['Chaleureux et calme', 'Doux et rêveur', 'Tendre et endormi'] },
    },
}
const $ = selector => document.querySelector(selector)
const icon = (glyph, size = 20) => {
    const svg = createElement(glyph)
    svg.setAttribute('width', size)
    svg.setAttribute('height', size)
    svg.setAttribute('stroke-width', 2.4)
    svg.setAttribute('aria-hidden', 'true')
    return svg.outerHTML
}

const storageKey = 'studybuddy.voice-auditions.v1'
const favourites = {}
let lang = navigator.language.startsWith('fr') ? 'fr' : 'en'
let buddy = 'bunny', scene = 'reading', stage, storage = true
try {
    const old = JSON.parse(localStorage.getItem(storageKey))
    if (old?.lang === 'en' || old?.lang === 'fr') lang = old.lang
    for (const id of Object.keys(actors)) {
        const index = names[id].indexOf(old?.[id])
        if (index !== -1) favourites[id] = index
    }
} catch { storage = false }

const selection = () => Object.fromEntries(Object.entries(favourites).map(([id, n]) => [id, names[id][n]]))
function save() {
    try { localStorage.setItem(storageKey, JSON.stringify({ lang, ...selection() })) }
    catch { storage = false }
}
$('.scenery').innerHTML = meadow
try { stage = createBuddyStage($('#character')) }
catch {
    // Some mobile browsers disable WebGL. The listening controls still work.
    $('#character').hidden = true
    $('#portrait').hidden = false
}

const audio = $('#voice')
let active = -1, all = false, request = 0, progressFrame
const take = index => [buddy, index, lang, scene].join('-')
const pickButton = index => $('[data-pick="' + index + '"]')
const playButton = index => $('[data-play="' + index + '"]')

function controls() {
    const t = copy[lang]
    $('#playAll').innerHTML = all ? icon(Square, 16) + t.stop : icon(ListMusic, 20) + t.playAll
    names[buddy].forEach((name, i) => {
        const playing = active === i
        const button = playButton(i)
        button.querySelector('.play').innerHTML = icon(playing ? Square : Play, 21)
        button.setAttribute('aria-label', (playing ? t.stop : t.play) + ' ' + name)
        button.parentNode.classList.toggle('playing', playing)
        button.style.setProperty('--progress', '0%')
    })
}
function progress() {
    if (active < 0) return
    if (audio.duration) playButton(active).style.setProperty('--progress', 100 * audio.currentTime / audio.duration + '%')
    progressFrame = requestAnimationFrame(progress)
}
function stop() {
    request++
    active = -1
    all = false
    audio.pause()
    cancelAnimationFrame(progressFrame)
    stage?.stop()
    if ($('#choices').children.length) controls()
}
async function play(index, queue = false) {
    stop()
    const current = request
    const id = take(index)
    active = index
    all = queue
    $('#status').textContent = ''
    audio.src = clips['./clips/' + id + '.mp3']
    controls()
    try {
        await audio.play()
        if (current !== request) return
        stage?.react(scene)
        stage?.speak(audio, timing[id].levels)
        progress()
    } catch {
        if (current !== request) return
        stop()
        $('#status').textContent = copy[lang].error
    }
}
audio.addEventListener('ended', () => {
    if (!audio.ended || active < 0) return
    if (all && active + 1 < names[buddy].length) play(active + 1, true)
    else stop()
})
document.addEventListener('visibilitychange', () => { if (document.hidden) stop() })
window.addEventListener('pagehide', stop)
$('#playAll').onclick = () => all ? stop() : play(0, true)

function details() {
    const t = copy[lang]
    const count = Object.keys(favourites).length
    $('#review').setAttribute('aria-label', t.picks + ' ' + count + '/3')
    $('#review').innerHTML = icon(Heart) + '<span>' + t.picks + '</span><b>' + count + '/3</b>'
    for (const button of document.querySelectorAll('[data-buddy]')) {
        button.classList.toggle('picked', button.dataset.buddy in favourites)
    }
    for (const [index, name] of names[buddy].entries()) {
        const choice = pickButton(index)
        choice.setAttribute('aria-pressed', String(favourites[buddy] === index))
        choice.setAttribute('aria-label', t.pick + ' ' + name)
        choice.closest('.take').classList.toggle('favourite', favourites[buddy] === index)
    }
    $('#tip').innerHTML = icon(Heart, 17) + '<span>' + (storage ? t.note : t.private) + '</span>'
}
function render() {
    const t = copy[lang]
    document.documentElement.lang = lang
    document.title = t.title + ' · StudyBuddy'
    document.body.dataset.active = buddy
    $('#status').textContent = ''
    $('#title').textContent = t.title
    $('#subtitle').textContent = t.subtitle
    $('#language').setAttribute('aria-label', t.language)
    for (const button of document.querySelectorAll('[data-lang]'))
        button.setAttribute('aria-pressed', String(button.dataset.lang === lang))
    $('#buddies').setAttribute('aria-label', t.who)
    $('#buddies').innerHTML = Object.entries(actors).map(([id, src]) =>
        `<button data-buddy="${id}" aria-pressed="${buddy === id}"><img src="${src}" alt="">${t[id]}<i>${icon(Check, 12)}</i></button>`
    ).join('')
    $('#scenes').setAttribute('aria-label', t.which)
    $('#scenes').innerHTML = Object.entries(scenes).map(([id, glyph]) =>
        `<button data-scene="${id}" aria-pressed="${scene === id}">${icon(glyph, 18)}${t[id]}</button>`
    ).join('')
    $('#caption').textContent = words[buddy][scene][lang]
    $('#actorTitle').textContent = t.titleFor(t[buddy])
    stage?.setBuddy(buddy)
    if (!stage) $('#portrait').src = actors[buddy]
    $('#choices').innerHTML = names[buddy].map((name, i) => {
        const { peaks, ms } = timing[take(i)]
        const bars = [...peaks].map(n => '<i style="height:' + (9 + 10 * Number(n)) + '%"></i>').join('')
        return `<div class="take">
            <button data-play="${i}"><span class="play"></span>
                <span class="text"><strong>${name}</strong><small>${t.desc[buddy][i]}</small></span>
                <span class="sound"><span class="wave" aria-hidden="true">${bars}</span>
                <time>0:0${Math.ceil(ms / 1000)}</time></span>
            </button>
            <button data-pick="${i}">${icon(Heart, 24)}</button>
        </div>`
    }).join('')
    details()
    controls()
}

function select(button) {
    const { lang: locale, buddy: id, scene: line } = button.dataset
    stop()
    if (locale) lang = locale
    if (id) buddy = id
    if (line) scene = line
    save()
    render()
    if (id) stage?.react('wave')
    const attr = id ? 'buddy' : line ? 'scene' : 'lang'
    $('[data-' + attr + '="' + (id || line || locale) + '"]').focus({ preventScroll: true })
}
for (const group of ['#buddies', '#scenes', '#language']) {
    $(group).onclick = event => {
        const button = event.target.closest('button')
        if (button) select(button)
    }
}
$('#choices').onclick = event => {
    const button = event.target.closest('button')
    if (!button) return
    const { pick, play: target } = button.dataset
    if (target !== undefined) {
        if (+target === active) stop()
        else play(+target)
    } else if (pick !== undefined) {
        if (favourites[buddy] === +pick) delete favourites[buddy]
        else favourites[buddy] = +pick
        save()
        details()
    }
}

const dialog = $('#picks')
$('#review').onclick = () => {
    stop()
    const t = copy[lang]
    $('#picksTitle').textContent = t.picks
    $('#closePicks').innerHTML = icon(X)
    $('#closePicks').setAttribute('aria-label', t.close)
    $('#explain').textContent = !storage ? t.private : Object.keys(favourites).length ? t.saved : t.note
    $('#saved').innerHTML = Object.entries(actors).map(([id, src]) =>
        `<button data-review="${id}"><img src="${src}" alt="">${t[id]}<b>${names[id][favourites[id]] ?? t.change}</b>${icon(ChevronRight)}</button>`
    ).join('')
    $('#download').innerHTML = icon(Download) + t.download
    $('#download').disabled = !Object.keys(favourites).length
    dialog.showModal()
}
$('#closePicks').onclick = () => dialog.close()
$('#saved').onclick = event => {
    const id = event.target.closest('button')?.dataset.review
    if (!id) return
    dialog.close()
    select($('[data-buddy="' + id + '"]'))
}
$('#download').onclick = () => {
    const a = document.createElement('a')
    a.href = URL.createObjectURL(new Blob([JSON.stringify(selection(), null, 2)], { type: 'application/json' }))
    a.download = 'StudyBuddy-voices.json'
    a.click()
    setTimeout(() => URL.revokeObjectURL(a.href), 1000)
}
render()
