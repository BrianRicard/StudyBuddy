// Each round uses the same input model. A tap chooses one of the displayed
// values, and a round ends once the complete answer has been entered in order.
export const games = [
    { id: 'cloud-hop', label: 'Cloud Hop', bonus: 15 },
    { id: 'word-picnic', label: 'Word Picnic', bonus: 15 },
    { id: 'jelly-jam', label: 'Jelly Jam', bonus: 15 },
]

function pick(values) {
    return values[Math.floor(Math.random() * values.length)]
}

function shuffle(values) {
    const order = [...values]
    for (let i = order.length - 1; i > 0; i--) {
        const j = Math.floor(Math.random() * (i + 1))
        ;[order[i], order[j]] = [order[j], order[i]]
    }
    return order
}

// Vary the operations while keeping all answers and distractors in 0–20.
function climb() {
    return [5, 8, 10, 12, 15, 20].map((limit, stage) => {
        const total = Math.floor(limit * (0.7 + Math.random() * 0.3)) + 1
        const part = 1 + Math.floor(Math.random() * (total - 1))
        const minus = stage === 2 || stage === 4
        const answer = minus ? total - part : total
        const near = [-2, -1, 1, 2].map((offset) => answer + offset).filter((n) => n >= 0 && n <= 20)
        return {
            left: minus ? total : total - part,
            right: part,
            operator: minus ? '−' : '+',
            choices: shuffle([answer, ...shuffle(near).slice(0, 2)]),
            answer: [answer],
        }
    })
}

export const foods = [
    { EGG: 'It comes from a hen.', PIE: 'A sweet treat with a crust.', JAM: 'Spread it on toast.' },
    { PEAR: 'A green fruit with a thin top.', CORN: 'Yellow kernels on a cob.', CAKE: 'A birthday treat.' },
    { APPLE: 'A crunchy red fruit.', GRAPE: 'It grows in a bunch.', LEMON: 'A sour yellow fruit.' },
    { BANANA: 'Peel it like a monkey.', CARROT: 'An orange root.', CHEESE: 'Mice love this snack.' },
]

// Select the word and its letters together. Translating only the prompt
// would leave a French puzzle with English tiles and an English answer.
const frenchFoods = [
    { ŒUF: ['EGG', 'La poule le pond.'], MAÏS: ['CORN', 'Des grains jaunes sur un épi.'] },
    { POIRE: ['PEAR', 'Un fruit vert plus étroit en haut.'], TARTE: ['PIE', 'Un dessert avec une croûte.'] },
    { POMME: ['APPLE', 'Un fruit rouge et croquant.'], RAISIN: ['GRAPE', 'Il pousse en grappe.'] },
    {
        GÂTEAU: ['CAKE', 'On y met les bougies à ta fête.'],
        BANANE: ['BANANA', 'Un fruit jaune à peler.'],
        CITRON: ['LEMON', 'Un fruit jaune et acide.'],
    },
]

function picnic(language) {
    const french = language === 'fr'
    return (french ? frenchFoods : foods).map((group) => {
        const [word, entry] = pick(Object.entries(group))
        const [picture, clue] = french ? entry : [word, entry]
        const choices = shuffle(word)
        if (choices.join('') === word) choices.push(choices.shift())
        return { clue, word, picture, choices, answer: [...word] }
    })
}

// A growing melody. Keep the first two notes different so the rhythm is clear.
function melody() {
    const choices = ['Do', 'Mi', 'Sol', 'La']
    const first = pick(choices)
    const tune = [first, pick(choices.filter((note) => note !== first))]
    return Array.from({ length: 5 }, (_, i) => {
        if (i) tune.push(pick(choices))
        return { choices, answer: [...tune] }
    })
}

export function roundsFor(id, language = 'en') {
    switch (id) {
        case 'cloud-hop':
            return climb()
        case 'word-picnic':
            return picnic(language)
        case 'jelly-jam':
            return melody()
        default:
            throw new RangeError('Unknown arcade game')
    }
}
