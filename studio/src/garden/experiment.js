// Teaching model, not measured growth rates. All pairs start from the same
// 4 cm seedling. Height and leaf growth are separate: a shaded shoot can
// stretch towards light while its leaves and roots develop poorly.
export const lastDay = 7
export const control = { light: 'bright', water: 'moist' }
export const lights = ['shade', 'bright', 'scorching']
export const soils = ['dry', 'moist', 'soaked']

const weekGrowth = { sunflower: 9, pea: 8, pumpkin: 6, radish: 4 }

export function observe(kind, { light, water }, day) {
    const shade = light === 'shade'
    const heat = light === 'scorching'
    const dry = water === 'dry'
    const wet = water === 'soaked'
    const progress = day / lastDay
    const moisture = dry ? 0.2 : wet ? 0.4 : 1
    const growth = progress * moisture * (heat ? 0.45 : shade ? 0.55 : 1)
    const extension = shade ? progress * moisture * 1.32 : growth
    return {
        height: 4 + Math.round(weekGrowth[kind] * extension),
        growth,
        wilt: progress * (dry ? 1 : heat ? 0.68 : wet ? 0.46 : 0),
        yellow: progress * (wet ? 1 : shade ? 0.64 : 0),
        burn: heat ? progress : 0,
    }
}

export function readings(trial, day = trial.day) {
    return [observe(trial.kind, control, day), observe(trial.kind, trial, day)]
}

export function result(trial) {
    const [a, b] = readings(trial)
    return a.height > b.height ? 'A' : a.height < b.height ? 'B' : 'same'
}

export function changes({ light, water }) {
    return Number(light !== control.light) + Number(water !== control.water)
}

// Trial conditions are fixed once the prediction is made. No part of the
// experiment writes to a plot, advances a lesson or pays a harvest prize.
export function startTrial(kind) {
    return { kind, light: 'bright', water: 'dry', day: 0, prediction: null }
}

export function explanation({ light, water }) {
    const notes = []
    if (water === 'dry')
        notes.push('Water keeps leaves firm. In dry soil the roots cannot replace the water the leaves lose, so the leaves droop.')
    if (water === 'soaked')
        notes.push('Water fills the air spaces in soaked soil. Roots need oxygen. Without enough air, roots struggle and leaves can turn yellow.')
    if (light === 'scorching')
        notes.push('Hot, intense sunlight can damage leaves. Look for brown tips. Damaged leaves make less sugar for growth.')
    if (light === 'shade')
        notes.push('In deep shade, a stem can stretch towards the light. The pale leaves make less sugar. A taller plant can be weaker!')
    if (!notes.length)
        notes.push('Both plants had the same light and water. They grew equally in this model. Real seedlings can still vary.')
    if (notes.length === 2)
        notes.push('Two things changed. Test just one next time to find out what it does.')
    return notes
}
