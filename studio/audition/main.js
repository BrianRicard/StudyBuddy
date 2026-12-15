import { createElement, Heart, Play, Square, BookOpen, RotateCcw, PartyPopper, X, Download, ListMusic, Check } from 'lucide'
import { createBuddyStage } from './buddyStage.js'
import { avatars } from '../src/species.js'
import { collectionFrench } from '../src/frCollection.js'
import cat from '../src/thumbs/cat.webp'
import dog from '../src/thumbs/dog.webp'
import owl from '../src/thumbs/owl.webp'
import axolotl from '../src/thumbs/axolotl.webp'
import hero_gecko from '../src/thumbs/hero_gecko.webp'
import thunder_ram from '../src/thumbs/thunder_ram.webp'
import royal_unicorn from '../src/thumbs/royal_unicorn.webp'
import moon_wolf from '../src/thumbs/moon_wolf.webp'
import crystal_dragon from '../src/thumbs/crystal_dragon.webp'
import bunny from '../src/thumbs/bunny.webp'
import fox from '../src/thumbs/fox.webp'
import panda from '../src/thumbs/panda.webp'
import meadow from './meadow.svg?raw'
import words from './script.json'
import timing from './timings.json'
import cast from './cast.json'
import crew from './crew.json'
import './style.css'

const clips = import.meta.glob('./clips/*.mp3', { eager: true, query: '?inline', import: 'default' })
const actors = { cat, dog, owl, axolotl, hero_gecko, thunder_ram, royal_unicorn, moon_wolf, crystal_dragon, bunny, fox, panda }
const labels = Object.fromEntries(avatars.map(({ id, label }) => [id, { en: label, fr: collectionFrench[label] }]))
const scenes = { reading: BookOpen, retry: RotateCcw, celebrate: PartyPopper }
const names = {
    ...crew,
    bunny: ['Clover', 'Petal', 'Pip'],
    fox: ['Scout', 'Ember', 'Finn'],
    panda: ['Bao', 'Lulu', 'Mochi'],
}
const copy = {
    en: {
        short: { hero_gecko: 'Gecko', thunder_ram: 'Ram', royal_unicorn: 'Unicorn', moon_wolf: 'Wolf', crystal_dragon: 'Dragon' },
        reading: 'Reading', retry: 'Try again', celebrate: 'Celebrate',
        title: 'Voice studio', subtitle: 'Pick a buddy and compare three voices.', language: 'Language', who: 'Choose a buddy',
        which: 'Choose a line', playAll: 'Play all', play: 'Play', stop: 'Stop',
        pick: 'Choose', picks: 'My picks', close: 'Close', change: 'Choose', download: 'Download my picks',
        saved: 'Your picks are saved on this device.', note: 'Choose English and French voices separately.',
        private: 'Storage is unavailable. Download your picks before closing this page.',
        error: 'This clip couldn’t play. Tap play to try again.',
        desc: {
            cat: ['Bright & curious', 'Soft & soothing', 'Quick & cheeky'],
            dog: ['Bouncy & eager', 'Warm & cheerful', 'Deep & friendly'],
            owl: ['Wise & calm', 'Musical & clear', 'Young & curious'],
            axolotl: ['Bubbly & sweet', 'Soft & dreamy', 'Bouncy & playful'],
            hero_gecko: ['Fast & fearless', 'Bold & playful', 'Cool & calm'],
            thunder_ram: ['Husky & upbeat', 'Deep & funny', 'Strong & lively'],
            royal_unicorn: ['High & bright', 'Warm & graceful', 'Regal & playful'],
            moon_wolf: ['Soft & dreamy', 'Low & steady', 'Sweet & eager'],
            crystal_dragon: ['Raspy & brave', 'Clear & musical', 'Tiny & curious'],
            bunny: ['Bright & bouncy', 'Soft & calm', 'Playful & quick'],
            fox: ['Cheeky & curious', 'Bright & curious', 'Clever & quick'],
            panda: ['Cozy & calm', 'Soft & dreamy', 'Sleepy & sweet'],
        },
    },
    fr: {
        short: { hero_gecko: 'Gecko', thunder_ram: 'Bélier', royal_unicorn: 'Licorne', moon_wolf: 'Loup', crystal_dragon: 'Dragon' },
        reading: 'Lecture', retry: 'Réessayer', celebrate: 'Bravo',
        title: 'Studio de voix', subtitle: 'Choisis un compagnon et compare trois voix.', language: 'Langue', who: 'Choisir un compagnon',
        which: 'Choisir une réplique', playAll: 'Tout écouter', play: 'Écouter', stop: 'Arrêter',
        pick: 'Choisir', picks: 'Mes choix', close: 'Fermer', change: 'Choisir', download: 'Télécharger mes choix',
        saved: 'Tes choix sont enregistrés sur cet appareil.', note: 'Choisis les voix en français et en anglais séparément.',
        private: 'Le stockage est indisponible. Télécharge tes choix avant de quitter la page.',
        error: 'Lecture impossible. Appuie sur le bouton pour réessayer.',
        desc: {
            cat: ['Vive et curieuse', 'Douce et paisible', 'Grave et taquin'],
            dog: ['Vif et enjoué', 'Gaie et chantante', 'Grave et amical'],
            owl: ['Sage et posé', 'Claire et expressive', 'Jeune et curieux'],
            axolotl: ['Gaie et pétillante', 'Douce et rêveuse', 'Calme et curieux'],
            hero_gecko: ['Vif et intrépide', 'Vive et décidée', 'Calme et complice'],
            thunder_ram: ['Rauque et enjoué', 'Grave et drôle', 'Forte et entraînante'],
            royal_unicorn: ['Claire et vive', 'Douce et élégante', 'Royal et taquin'],
            moon_wolf: ['Douce et rêveuse', 'Grave et rassurant', 'Tendre et curieux'],
            crystal_dragon: ['Rauque et brave', 'Douce et musicale', 'Petit et curieux'],
            bunny: ['Vif et enjoué', 'Doux et calme', 'Vif et taquin'],
            fox: ['Curieux et espiègle', 'Vif et curieux', 'Rapide et malin'],
            panda: ['Chaleureux et calme', 'Doux et rêveur', 'Tendre et endormi'],
        },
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

const storageKey = 'studybuddy.voice-auditions.v2'
const defaults = Object.fromEntries(Object.entries(cast.buddies).map(([id, role]) => [id, role.name]))
const favourites = { en: { ...defaults }, fr: { ...defaults } }
const locales = Object.keys(favourites)
const totalPicks = locales.length * Object.keys(actors).length
const pickCount = () => locales.reduce((sum, key) => sum + Object.keys(favourites[key]).length, 0)
let lang = navigator.language.startsWith('fr') ? 'fr' : 'en'
let buddy = 'cat', scene = 'reading', stage, storage = true
try {
    // Earlier pairs still identify the English takes. The French cast has changed.
    const saved = JSON.parse(localStorage.getItem(storageKey))
    const legacy = saved ? null : JSON.parse(localStorage.getItem('studybuddy.voice-auditions.v1'))
    const old = saved ?? (legacy && { en: legacy, lang: legacy.lang })
    if (locales.includes(old?.lang)) lang = old.lang
    if (old) for (const locale of locales) {
        favourites[locale] = {}
        for (const id of Object.keys(actors)) {
            const name = old[locale]?.[id]
            if (names[id].includes(name)) favourites[locale][id] = name
        }
    }
} catch { storage = false }

function save() {
    try { localStorage.setItem(storageKey, JSON.stringify({ lang, ...favourites })) }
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
    const count = pickCount() + '/' + totalPicks
    $('#review').setAttribute('aria-label', t.picks + ' ' + count)
    $('#review').innerHTML = icon(Heart) + '<span>' + t.picks + '</span><b>' + count + '</b>'
    for (const button of document.querySelectorAll('[data-buddy]')) {
        const id = button.dataset.buddy
        const pick = favourites[lang][id]
        button.classList.toggle('picked', !!pick)
        button.setAttribute('aria-label', pick ? labels[id][lang] + ', ' + pick : labels[id][lang])
    }
    for (const [index, name] of names[buddy].entries()) {
        const choice = pickButton(index)
        choice.setAttribute('aria-pressed', String(favourites[lang][buddy] === name))
        choice.setAttribute('aria-label', t.pick + ' ' + name)
        choice.closest('.take').classList.toggle('favourite', favourites[lang][buddy] === name)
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
        `<button data-buddy="${id}" title="${labels[id][lang]}" aria-pressed="${buddy === id}">
            <img src="${src}" alt=""><span>${t.short[id] ?? labels[id][lang]}</span><i>${icon(Check, 12)}</i>
        </button>`
    ).join('')
    $('#scenes').setAttribute('aria-label', t.which)
    $('#scenes').innerHTML = Object.entries(scenes).map(([id, glyph]) =>
        `<button data-scene="${id}" aria-pressed="${scene === id}">${icon(glyph, 18)}${t[id]}</button>`
    ).join('')
    // Keep French punctuation attached to the word when the bubble wraps.
    $('#caption').textContent = words[buddy][scene][lang].replace(/ (?=[!?])/g, '\u00a0')
    $('#actorTitle').textContent = labels[buddy][lang]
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
        const name = names[buddy][+pick]
        if (favourites[lang][buddy] === name) delete favourites[lang][buddy]
        else favourites[lang][buddy] = name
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
    $('#explain').textContent = !storage ? t.private : pickCount() ? t.saved : t.note
    // Put selected voices first so a small screen opens on the child's choices.
    const picked = id => locales.some(locale => favourites[locale][id])
    const roster = Object.entries(actors).sort(([a], [b]) => picked(b) - picked(a))
    $('#saved').innerHTML = `<div><b lang="en">English</b><b lang="fr">Français</b></div>` +
        roster.map(([id, src]) => {
            const cells = locales.map(locale => {
                const name = favourites[locale][id]
                const label = [labels[id][lang], locale === 'en' ? 'English' : 'Français', name ?? t.change].join(', ')
                return `<button data-review="${id}" data-locale="${locale}" aria-label="${label}" class="${name ? 'picked' : ''}">
                    ${name ? icon(Heart, 14) : ''}${name ?? t.change}
                </button>`
            }).join('')
            return `<span><img src="${src}" alt="">${labels[id][lang]}</span>${cells}`
        }).join('')
    $('#download').innerHTML = icon(Download) + t.download
    $('#download').disabled = !pickCount()
    dialog.showModal()
    $('#saved').scrollTop = 0
}
$('#closePicks').onclick = () => dialog.close()
$('#saved').onclick = event => {
    const button = event.target.closest('button')
    if (!button) return
    const { review: id, locale } = button.dataset
    dialog.close()
    lang = locale
    select($('[data-buddy="' + id + '"]'))
}
$('#download').onclick = () => {
    const a = document.createElement('a')
    a.href = URL.createObjectURL(new Blob([JSON.stringify(favourites, null, 2)], { type: 'application/json' }))
    a.download = 'StudyBuddy-voices.json'
    a.click()
    setTimeout(() => URL.revokeObjectURL(a.href), 1000)
}
render()
