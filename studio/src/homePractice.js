import {
    ALargeSmall, AlarmClock, Armchair, Banknote, Bath, Battery, Bird, BookOpen, Box, Building2, Bus,
    CalendarDays, Cake, Camera, Car, Castle, Check,
    ChefHat, Circle, CircleHelp, Clock, Cloud, CloudMoon, Coins, DoorOpen, Droplet, Eye, EyeOff, Factory,
    Film, Flag, Footprints, Gift, GlassWater, Globe, GraduationCap, Hand, Hash, Heart, Hospital, House,
    KeyRound, LampDesk, Laugh, Leaf,
    Lightbulb, Mail, Map as MapIcon, Minus, Mouse, Music, Newspaper, Palette, Phone, Plane, Plus, Rabbit, Radio, Ruler, Sailboat,
    Snowflake, Space, Star, Stethoscope, Store, Sun, Sunrise, Sunset, TreePine, Truck, Tv, User, Users,
    Volume2, Waves, createElement,
} from 'lucide'
import { accents, checkPractice, dailyPractice, practiceInput, spellingHint } from './practiceRounds.js'
import { sentencesFor } from './workbookWords.js'
import './homePractice.css'

const pictures = {
    alphabet: ALargeSmall, boîte: Box, bonjour: Sunrise, bonsoir: Sunset, étoile: Star, mois: CalendarDays,
    septembre: CalendarDays, boire: GlassWater, valoir: Coins, amoureux: Heart, pays: Globe, prix: Banknote,
    rayon: Sun, voyage: MapIcon, payer: Coins, amour: Heart, autobus: Bus, avion: Plane, herbe: Leaf,
    invitation: Mail, or: Coins, écouter: Music, habiter: House, âge: Cake, année: CalendarDays,
    clé: KeyRound, hôpital: Hospital, lumière: Lightbulb, mètre: Ruler, minute: Clock, téléphone: Phone,
    télévision: Tv, rêver: CloudMoon, lapin: Rabbit, lapine: Rabbit, octobre: CalendarDays,
    professeur: GraduationCap, professeure: GraduationCap, rat: Mouse, rate: Mouse, courir: Footprints,
    canard: Bird, cane: Bird, docteur: Stethoscope, docteure: Stethoscope, morte: Leaf, ouverte: DoorOpen,
    rond: Circle, ronde: Circle, coucher: CloudMoon, marcher: Footprints, chaise: Armchair, cuisine: ChefHat,
    poussin: Bird, usine: Factory, course: Footprints, son: Volume2, trésor: Coins, ampoule: Lightbulb, décembre: CalendarDays,
    nombre: Hash, novembre: CalendarDays, temps: Clock, compter: Hash, bateau: Sailboat, bureau: LampDesk,
    cadeau: Gift, château: Castle, hauteur: Ruler, ruisseau: Waves,
    goutte: Droplet, groupe: Users, magasin: Store, ligne: Ruler, baigner: Waves, soigner: Stethoscope,
    fleuve: Waves, mer: Waves, rivière: Waves, congé: CalendarDays, glace: Snowflake, hôpitaux: Hospital,
    journal: Newspaper, journaux: Newspaper, sapin: TreePine, camion: Truck, cinéma: Film, cours: GraduationCap,
    pièce: Coins, argent: Coins, gens: Users, janvier: CalendarDays, plan: MapIcon, restaurant: ChefHat,
    bain: Bath, faim: ChefHat, lendemain: CalendarDays, pin: TreePine, rire: Laugh, traverser: Footprints,
    bientôt: Clock, demain: CalendarDays, bouteille: GlassWater, février: CalendarDays, réveiller: AlarmClock,
    but: Flag, chant: Music, doigt: Hand, jus: GlassWater, nid: Bird, repas: ChefHat, retard: Clock, vue: Eye,
    joyeuse: Laugh, joyeux: Laugh, mars: CalendarDays, nuage: Cloud, question: CircleHelp, village: House,
    'quelqu’un': User, 'quelqu’une': User, 'quelques-uns': Users, 'quelques-unes': Users,
    'après-midi': Sun, automne: Leaf, 'avant-midi': Sunrise, été: Sun, hiver: Snowflake, minuit: CloudMoon,
    printemps: Leaf, 'aujourd’hui': CalendarDays, longtemps: Clock, vite: Footprints, avancer: Footprints,
    aussitôt: Clock, dedans: House, dehors: Sun,
    amoureuse: Heart, avril: CalendarDays, offrir: Gift, pleuvoir: Droplet, danse: Music, danser: Music,
    tour: Castle, verre: GlassWater, mille: Hash, millier: Hash, million: Hash, chiffre: Hash,
    conte: BookOpen, couleur: Palette, mai: CalendarDays, promener: Footprints, radio: Radio, voiture: Car,
    faire: Cake, tuer: Clock, marché: Store, santé: Heart, sentier: Footprints, soirée: CloudMoon,
    soulier: Footprints, souper: ChefHat, entrer: DoorOpen,
    appartement: Building2, courant: Waves, lièvre: Rabbit, pile: Battery, sourcil: Eye, taille: Ruler,
    riche: Coins, août: CalendarDays, bonheur: Laugh, branche: Leaf, date: CalendarDays, film: Film,
    genre: Music, juillet: CalendarDays, juin: CalendarDays, parc: TreePine, photo: Camera, vacances: Sun,
}
const icon = (shape, size = 19) =>
    createElement(shape, { width: size, height: size, 'stroke-width': 2.5, 'aria-hidden': 'true' }).outerHTML

// An offline French voice reads the target with its context. The visible
// clue and peek also work without a voice pack or when sound is muted.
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

function starBoard(find, signal, react) {
    const board = find('#starBoard')
    const toggle = find('[data-stars]')
    const row = find('[data-row]')
    const grid = find('.starGrid')
    let card, added

    function expand(open) {
        board.hidden = !open
        toggle.setAttribute('aria-expanded', String(open))
        toggle.querySelector('span').textContent = open ? 'Hide stars' : 'Show stars'
    }
    function drawRow() {
        const { groups, table } = card
        const previous = (groups - 1) * table
        grid.classList.toggle('filled', added)
        const count = added ? groups : groups - 1
        find('[data-count]').textContent = count + (count === 1 ? ' row of ' : ' rows of ') + table
        find('[data-equation]').textContent = groups === 1 ? card.prompt + ' = ?'
            : added ? previous + ' + ' + table + ' = ?' : (groups - 1) + ' × ' + table + ' = ' + previous
        row.innerHTML = added ? icon(Minus) + ' Remove a row' : icon(Plus) + ' Add a row'
    }
    toggle.addEventListener('click', () => expand(board.hidden), { signal })
    row.addEventListener('click', () => {
        added = !added
        drawRow()
        if (added) react('happy')
    }, { signal })
    return {
        reset(next) {
            card = next
            added = false
            expand(false)
            const stars = '<i></i>'.repeat(card.table)
            board.classList.toggle('wide', card.table > 10)
            grid.style.setProperty('--rows', card.groups)
            grid.innerHTML = ('<span>' + stars + '</span>').repeat(card.groups - 1) + '<div>' + stars + '</div>'
            drawRow()
        },
        expand,
    }
}

// Browser saves contain progress counts only. Don't infer the number of
// attempts for a word completed in another tab or before resuming.
export function spellingResults(outcomes) {
    if (!outcomes.length) return ''
    const labels = {
        first: [Star, 'First try'],
        fixed: [Check, 'Fixed it'],
        peeked: [Eye, 'With a peek'],
        earlier: [Check, 'Already done'],
    }
    return '<ul class="wordResults">' + outcomes.map(({ card, result }) => {
        const [shape, label] = labels[result]
        return '<li class="' + result + '"><b lang="fr" translate="no">' + card.answer + '</b>' +
            icon(shape, 16) + label + '</li>'
    }).join('') + '</ul>'
}

// The optional second pass has its own index. Only a full daily set saves progress.
export function startPractice({ id, host, sound, react, chime, encourage, completed, onProgress, onComplete, isCurrent, review }) {
    const spelling = id === 'dictee'
    const cards = review || dailyPractice(id)
    const results = new Map()
    const controls = new AbortController()
    const { signal } = controls
    let index = review ? 0 : completed, retries = 0, peeked = false
    host.innerHTML = `
        <form method="dialog" autocomplete="off">
            <h2 id="title">${review ? 'My tricky words' : spelling ? 'Dictée' : 'Times tables'}</h2>
            <div class="practiceTrack">
                <span id="practiceProgress"></span>
                ${spelling ? '<span id="practiceUnit"></span>' : ''}
                <div aria-hidden="true">${'<i></i>'.repeat(cards.length)}</div>
            </div>
            <div id="practicePrompt" class="practiceCard" data-practice-prompt aria-live="polite"></div>
            ${spelling ? `
                <div id="practiceClue" hidden></div>
                <div class="practiceTools">
                    <button type="button" data-listen hidden>${icon(Volume2)} Listen</button>
                    <button type="button" data-example>Another sentence</button>
                    <button type="button" data-peek></button>
                </div>` : `
                <button type="button" data-stars aria-controls="starBoard">${icon(Star)}<span></span></button>
                <div id="starBoard" hidden>
                    <div class="starGrid" aria-hidden="true"></div>
                    <div class="rowTools">
                        <div role="status"><span data-count></span><strong data-equation></strong></div>
                        <button type="button" data-row></button>
                    </div>
                </div>`}
            <label for="practiceAnswer">${spelling ? 'Spell the French word' : 'What is the product?'}</label>
            <input name="answer" id="practiceAnswer" type="text" autocapitalize="none" autocorrect="off"
                autocomplete="off" spellcheck="false"
                aria-describedby="practiceProgress practicePrompt ${spelling ? 'practiceUnit practiceClue ' : ''}practiceFeedback"
                ${spelling ? 'lang="fr" maxlength="18"' : 'inputmode="numeric" maxlength="3"'} enterkeyhint="go" />
            ${spelling ? `<div class="practiceKeys" lang="fr">${accents.map((letter) =>
                '<button type="button" data-accent="' + letter + '">' + letter + '</button>').join('')}</div>
                <div class="practiceKeys joinKeys" hidden>
                    <button type="button" data-join="’" aria-label="Insert an apostrophe">’</button>
                    <button type="button" data-join="-" aria-label="Insert a hyphen">-</button>
                    <button type="button" data-join=" " aria-label="Insert a space">${icon(Space)}</button>
                </div>` : ''}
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
    const stars = !spelling && starBoard(find, signal, react)
    const current = () => cards[index]
    let sentences, turn
    const stop = spelling ? setupSpeech(listen, sound, () => {
        const { answer } = current()
        return answer + '. ' + sentences[turn].replace('___', answer)
    }, showHint, signal, updateClue) : () => {}

    function showHint(message) {
        feedback.classList.remove('correct')
        feedback.textContent = message
    }

    // A written clue can allow several synonyms. Include the initial and
    // length when sound is off, accounting for both clé and clef.
    function updateClue() {
        if (!spelling) return
        const silent = !sound() || listen.hidden
        clue.hidden = !silent || peek.getAttribute('aria-pressed') === 'true'
        const { answer } = current()
        const length = answer === 'clé' || answer === 'clef' ? '3 or 4' : answer.replace(/[’ -]/g, '').length
        clue.textContent = clue.hidden ? '' : 'Starts with “' + answer[0] + '” · ' + length + ' letters'
    }

    function showPrompt(reveal = false) {
        const card = current()
        if (spelling) {
            find('#practiceUnit').textContent = 'Unit ' + card.unit
            find('.joinKeys').hidden = !/[’ -]/.test(card.answer)
            find('label').textContent = card.answer.includes(' ') ? 'Spell the French phrase' : 'Spell the French word'
            prompt.innerHTML = icon(turn ? BookOpen : pictures[card.answer] || BookOpen, 30)
            const text = document.createElement('span')
            if (!reveal) text.className = 'contextClue'
            if (reveal || turn) {
                text.lang = 'fr'
                text.translate = false
                text.textContent = reveal ? card.answer : sentences[turn]
            } else text.textContent = card.prompt
            prompt.append(text)
            peek.setAttribute('aria-pressed', String(reveal))
            updateClue()
            peek.innerHTML = reveal ? icon(EyeOff) + ' Hide' : icon(Eye) + ' Peek'
        } else {
            prompt.textContent = card.prompt + ' = ?'
            stars.reset(card)
        }
    }

    function next() {
        retries = 0
        peeked = false
        if (spelling) {
            sentences = sentencesFor(current())
            turn = review ? 1 : 0
        }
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
    cleanup.review = !!review
    cleanup.resume = (answered) => {
        if (answered <= index) return
        stop()
        showHint('')
        index = answered
        next()
    }
    if (spelling) {
        find('[data-example]').addEventListener('click', () => {
            stop()
            turn = (turn + 1) % sentences.length
            showHint('')
            showPrompt()
        }, { signal })
        peek.addEventListener('click', () => {
            peeked = true
            showPrompt(peek.getAttribute('aria-pressed') !== 'true')
        }, { signal })
        input.addEventListener('input', () => {
            if (peek.getAttribute('aria-pressed') === 'true') showPrompt()
        }, { signal })
        for (const key of host.querySelectorAll('[data-accent], [data-join]')) {
            key.addEventListener('click', () => {
                input.focus()
                if (input.value.length >= input.maxLength && input.selectionStart === input.selectionEnd) return
                input.setRangeText(key.dataset.accent ?? key.dataset.join, input.selectionStart, input.selectionEnd, 'end')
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
            const guess = practiceInput(input.value)
            if (guess) {
                if (!retries) encourage('buddy_try_again')
                retries++
                if (!spelling) stars.expand(true)
            }
            showHint(hint)
            react('think')
            input.focus()
            if (spelling) {
                const correction = spellingHint(current().answer, guess)
                if (correction) {
                    input.value = guess
                    input.setSelectionRange(correction.start, correction.start + correction.length)
                }
            }
            return
        }
        if (spelling) results.set(current(), peeked ? 'peeked' : retries ? 'fixed' : 'first')
        index++
        if (index === cards.length) {
            cleanup()
            onComplete(spelling ? cards.map((card) => ({ card, result: results.get(card) || 'earlier' })) : [])
            return
        }
        if (!review) onProgress(index)
        react('cheer')
        if (retries) encourage('buddy_persistence')
        else if (index === 1) encourage('buddy_high_five')
        chime([523, 784], 0.15)
        feedback.classList.add('correct')
        feedback.textContent = index === cards.length - 1 ? 'Great job! One more to go.' : 'That’s right! Keep going.'
        next()
    }, { signal })
    next()
    return cleanup
}
