import { mergePractice } from './homework.js'
import { readGarden, finished, progress } from './garden/lessons.js'
import { emptyPlans, readPlans } from './plans.js'
import { keepsakes, gardenGifts } from './keepsakes.js'
import { avatars } from './species.js'
import { pets } from './pets.js'
import { games } from './arcadeRules.js'
import { wardrobe } from './wardrobe.js'
import { upgrades } from './environment.js'
import { defaultLayout, restoreLayout } from './layout.js'

export const challenges = {
    desk: {
        title: 'Quick math',
        sub: 'A little addition',
        question: 'Bunny has 8 berries. Fox brings 5 more. How many berries are there?',
        equation: '8 + 5',
        options: ['12', '13', '15'],
        answer: 1,
        bonus: 15,
    },
    bed: {
        title: 'Story time',
        sub: 'Read a tiny tale',
        question: 'Fox tucked a book under the blue pillow. Bunny found it at bedtime. Where was the book?',
        options: ['Under the pillow', 'On the shelf', 'In a bag'],
        answer: 0,
        bonus: 20,
    },
    books: {
        title: 'Word wizard',
        sub: 'Find the missing letter',
        question: 'Fill in the missing letter to spell the name of a pet with long ears.  B U _ N Y',
        options: ['M', 'L', 'N'],
        answer: 2,
        bonus: 15,
    },
    tv: {
        title: 'Pattern play',
        sub: 'Complete a sequence',
        question: 'What comes next?',
        pattern: ['Moon', 'Star', 'Star', 'Moon', 'Star', 'Star', 'Moon'],
        options: ['Moon', 'Star', 'Sun'],
        answer: 1,
        bonus: 10,
    },
}
export const collections = {
    theme: [
        ['sunset', 'Sunset', '#ffac75'],
        ['ocean', 'Ocean', '#45b4c7'],
        ['galaxy', 'Galaxy', '#7362b9'],
    ],
    rug: [
        ['peach', 'Peach', '#ffa582'],
        ['pond', 'Pond', '#59caba', 15],
        ['star', 'Stars', '#a486ec', 30],
    ],
    wall: [
        ['sun', 'Sun', '#ffbd32'],
        ['rainbow', 'Rainbow', 'linear-gradient(130deg,#ff8875,#fce176,#69d9ad,#9d7be2)', 20],
        ['moon', 'Moon', '#7064aa', 25],
    ],
    plant: [
        ['fern', 'Fern', '#55b877'],
        ['flowers', 'Bloom', '#ff84ab', 10],
        ['bonsai', 'Bonsai', '#299889', 20],
    ],
}

export const catalog = {
    animal: avatars,
    pet: [...pets, { id: 'none', label: 'Rest at home', price: 0 }],
    ...wardrobe,
    ...upgrades,
    ...Object.fromEntries(
        Object.entries(collections).map(([key, options]) => [
            key,
            options.map(([id, label, color, price = 0]) => ({ id, label, color, price })),
        ]),
    ),
}
const prizes = new Map([
    ...Object.entries(challenges).map(([id, c]) => [id, c.bonus]),
    ...games.map((g) => [g.id, g.bonus]),
])
const inventory = new Set(
    Object.values(catalog)
        .flat()
        .concat(keepsakes)
        .filter((item) => item.price)
        .concat(gardenGifts)
        .map((item) => item.id),
)
export const defaults = () => ({
    garden: readGarden(),
    layout: { ...defaultLayout },
    floor: {},
    plan: 0,
    plans: emptyPlans(),
    ...Object.fromEntries(Object.entries(catalog).map(([key, items]) => [key, items[0].id])),
    living: true,
    homeworkDone: [],
    practiceProgress: {},
    homeworkCelebrated: false,
    sound: true,
    done: [],
    owned: [],
    stars: 20,
    imported: 0,
})
export const today = () => new Date().toDateString()
const validBalance = (n) => Number.isSafeInteger(n) && n >= 0
export const allowed = (s, item) => !item.animals || item.animals.includes(s.animal)
export function restore(data) {
    const s = defaults()
    if (!data) return s
    if (Array.isArray(data.owned)) s.owned = [...new Set(data.owned.filter((id) => inventory.has(id)))]
    // Restore species first, before checking species-specific accessories.
    for (const [key, items] of Object.entries(catalog)) {
        const item = items.find((o) => o.id === data[key])
        if (item && allowed(s, item) && (!item.price || s.owned.includes(item.id))) s[key] = item.id
    }
    if (data.day === today() && Array.isArray(data.done))
        s.done = [...prizes.keys()].filter((id) => data.done.includes(id))
    if (validBalance(data.stars)) s.stars = data.stars
    if (validBalance(data.imported)) s.imported = data.imported
    s.garden = readGarden(data.garden)
    s.layout = restoreLayout(data.layout, s.owned)
    readPlans(s, data)
    s.living = data.living !== false
    mergePractice(s, data, today())
    s.homeworkCelebrated = data.day === today() && data.homeworkCelebrated === true
    s.sound = data.sound !== false
    return s
}
export function reward(state, id) {
    const amount = prizes.get(id)
    if (!amount || state.done.includes(id)) return 0
    state.done.push(id)
    state.stars += amount
    return amount
}

// Only native earnings flow into this profile's local clubhouse. A stale
// snapshot, native purchase or a return from a lesson cannot mint stars twice.
export function syncEarnings(s, earned) {
    if (!validBalance(earned) || earned <= s.imported) return 0
    const delta = earned - s.imported
    s.stars += delta
    s.imported = earned
    return delta
}
export function price(s, key, id) {
    const item = (key === 'keepsake' ? keepsakes : catalog[key])?.find((item) => item.id === id)
    if (!item || !allowed(s, item)) return Infinity
    return s.owned.includes(id) ? 0 : item.price
}
export function equip(s, key, id) {
    const cost = price(s, key, id)
    if (s.stars < cost) return false
    if (cost) {
        s.stars -= cost
        s.owned.push(id)
    }
    if (key !== 'keepsake') s[key] = id
    if (key === 'animal') {
        for (const [slot, items] of Object.entries(wardrobe)) {
            if (!items.some((item) => item.id === s[slot] && allowed(s, item))) s[slot] = 'none'
        }
    }
    return true
}

// Award a keepsake and stars once per species, across plots and calendar days.
export const gardenPrize = 15
export function answerGarden(state, choice) {
    const { plots, active } = state.garden
    const plot = plots[active]
    if (!progress(plot, choice)) return false
    if (plot.step === finished) {
        const gift = gardenGifts.find((item) => item.kind === plot.kind)
        if (!state.owned.includes(gift.id)) {
            state.owned.push(gift.id)
            state.stars += gardenPrize
        }
    }
    return true
}
