import { Cloud, Droplet, Droplets, FlaskConical, Forward, RotateCcw, StepForward, Sun, SunDim, Waves } from 'lucide'
import { icon } from '../panels.js'
import { art } from './art.js'
import { kinds, crops } from './lessons.js'
import { changes, control, explanation, lastDay, lights, readings, result, soils } from './experiment.js'
import './experiment.css'

const choices = { kind: kinds, light: lights, water: soils }
const levels = {
    shade: [Cloud, 'Deep shade'],
    bright: [SunDim, 'Bright'],
    scorching: [Sun, 'Hot sun'],
    dry: [Droplet, 'Very dry'],
    moist: [Droplets, 'Moist'],
    soaked: [Waves, 'Soaked'],
}
const guesses = { A: 'Plant A', same: 'Same height', B: 'Plant B' }

function tags({ light, water }) {
    return [light, water].map((key) => {
        const [symbol, label] = levels[key]
        return `<span>${icon(symbol, 15)}${label}</span>`
    }).join('')
}
function cards(trial) {
    return `<div class="labCards" role="status">${readings(trial).map(({ height }, i) => `
        <div class="labPot">
            <div><b>${i ? 'B' : 'A'}</b>${i ? 'Test' : 'Control'}<strong>${height} cm</strong></div>
            <div>${tags(i ? trial : control)}</div>
        </div>`).join('')}</div>`
}

function options(trial, key, label, values) {
    return `<fieldset class="labOptions ${key}"><legend>${label}</legend><div>
        ${values.map(value => {
            const selected = trial[key] === value
            const [sticker, text] = key === 'kind'
                ? [art(value), crops[value].name]
                : [icon(levels[value][0], 20), levels[value][1]]
            return `<button data-lab="${key}" value="${value}" aria-pressed="${selected}">${sticker}${text}</button>`
        }).join('')}
    </div></fieldset>`
}

function setup(trial) {
    return `<p>Keep A in bright light and moist soil. Change B and watch both for a week.</p>
        ${options(trial, 'kind', 'Both seedlings', kinds)}
        ${options(trial, 'light', 'Sunlight for B', lights)}
        ${options(trial, 'water', 'Soil for B', soils)}
        <p class="labTip" role="status">${[
            'A and B match. Will they grow alike?',
            'One change makes a fair test!',
            'Two changes! Try one at a time to see what each does.',
        ][changes(trial)]}</p>
        <fieldset class="labOptions prediction"><legend>Which will be taller on day 7?</legend>
            <small>Tap your prediction to begin.</small>
            <div>${Object.entries(guesses).map(([value, label]) =>
                `<button data-lab="predict" value="${value}">${label}</button>`
            ).join('')}</div>
        </fieldset>`
}

// A constant scale makes different runs comparable. Keep future days blank
// and include the exact readings for screen readers and sighted learners.
function chart(trial) {
    const days = Array.from({ length: lastDay + 1 }, (_, i) => i)
    const pairs = days.map(day => day <= trial.day ? readings(trial, day) : null)
    return `<table class="labChart">
        <caption>Height in centimetres</caption>
        <thead><tr><th>Day</th>${days.map(day => `<th scope="col">${day}</th>`).join('')}</tr></thead>
        <tbody>
            ${['A','B'].map((key,i) => `<tr><th scope="row">${key}</th>
                ${pairs.map(pair => `<td>${pair?.[i].height ?? '·'}</td>`).join('')}</tr>`).join('')}
            <tr aria-hidden="true"><td></td>${pairs.map(pair => `<td>${pair?.map(({height}) =>
                `<i style="height:${height * 4}px"></i>`).join('') ?? ''}</td>`).join('')}</tr>
        </tbody></table>`
}

function journal(trial) {
    const done = trial.day === lastDay
    const outcome = result(trial)
    const comparison = { A: 'A grew taller.', same: 'They grew equally tall.', B: 'B grew taller.' }[outcome]
    const feedback = outcome === trial.prediction ? 'Your prediction matched!' : 'What surprised you?'
    return `<h2>${crops[trial.kind].name}<span><span>Day</span> ${trial.day} / ${lastDay}</span></h2>
        ${chart(trial)}
        <div class="labGuess"><span>Your prediction</span><b>${guesses[trial.prediction]}</b></div>
        ${done
            ? `<div class="labReport"><strong>${comparison}</strong> <span>${feedback}</span>
                ${explanation(trial).map(note => `<p>${note}</p>`).join('')}</div>`
            : `<p>Look at the leaves and roots. What changes can you spot?</p>
                <div class="labActions">
                    <button data-lab="next">${icon(StepForward, 18)}Next day</button>
                    <button data-lab="finish">${icon(Forward, 18)}Skip to day 7</button>
                </div>`}
        <button data-lab="reset" class="${done ? 'gardenGo' : 'replant'}">${icon(RotateCcw, 18)}${done ? 'New experiment' : 'Start over'}</button>`
}

export function renderTrial(trial, panel, overlay, canvas, stage, focus) {
    const day = trial.day
    panel.innerHTML = `<section class="lab">
        <h1 tabindex="-1">${icon(FlaskConical, 24)}Plant lab<small>Simulation</small></h1>
        ${day ? journal(trial) : setup(trial)}
    </section>`
    overlay.innerHTML = cards(trial)
    canvas.setAttribute('aria-label', 'Two seedlings in the plant lab')
    stage.garden({ trial })
    if (focus === 'h1') panel.scrollTop = 0
    panel.querySelector(focus)?.focus({ preventScroll: true })
}

// Only a new trial can change the growing conditions. Return the next focus
// target, keeping keyboard focus on the same control whenever it still exists.
export function handleTrial(trial, { dataset: { lab }, value }) {
    if (lab === 'reset') {
        trial.day = 0
        trial.prediction = null
        return 'h1'
    }
    if (trial.day === 0) {
        if (lab === 'predict' && Object.hasOwn(guesses, value)) {
            trial.prediction = value
            trial.day = 1
            return 'h1'
        }
        if (Object.hasOwn(choices, lab) && choices[lab].includes(value)) {
            trial[lab] = value
            return `[data-lab="${lab}"][value="${value}"]`
        }
    } else if (trial.day < lastDay && (lab === 'next' || lab === 'finish')) {
        trial.day = lab === 'next' ? trial.day + 1 : lastDay
        return trial.day === lastDay ? 'h1' : '[data-lab="next"]'
    }
}
