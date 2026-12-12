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

function picnic() {
    return foods.map((group) => {
        const [word, clue] = pick(Object.entries(group))
        const choices = shuffle(word)
        if (choices.join('') === word) choices.push(choices.shift())
        return { clue, word, choices, answer: [...word] }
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

export function roundsFor(id) {
    switch (id) {
        case 'cloud-hop':
            return climb()
        case 'word-picnic':
            return picnic()
        case 'jelly-jam':
            return melody()
        default:
            throw new RangeError('Unknown arcade game')
    }
}
