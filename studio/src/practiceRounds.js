// The standalone room has no school word lists or review database. Give it a
// small daily set of its own. Never send practice answers to Android.
const words = [
    [
        ['chat', 'Cat'],
        ['lune', 'Moon'],
        ['pomme', 'Apple'],
        ['livre', 'Book'],
        ['lapin', 'Rabbit'],
        ['fleur', 'Flower'],
        ['arbre', 'Tree'],
        ['chien', 'Dog'],
    ],
    [
        ['maison', 'House'],
        ['poisson', 'Fish'],
        ['tortue', 'Turtle'],
        ['carotte', 'Carrot'],
        ['soleil', 'Sun'],
        ['bateau', 'Boat'],
        ['cerise', 'Cherry'],
    ],
    [
        ['étoile', 'Star'],
        ['vélo', 'Bicycle'],
        ['forêt', 'Forest'],
        ['gâteau', 'Cake'],
        ['fusée', 'Rocket'],
        ['flèche', 'Arrow'],
    ],
]

export const accents = ['é', 'è', 'ê', 'â']

// Match only patterns we can actually identify in this small word bank.
// A different mistake in the same word shouldn't trigger the rule.
const spellingRules = [
    ['s', /[aeioué]s[aeioué]/, ['z', 'ss'], 'Between vowels, one s can sound like z.'],
    ['ss', /ss/, ['s', 'z'], 'Between vowels, double the s to keep the “s” sound.'],
    ['mm', /mm/, ['m'], 'This word needs two m’s side by side.'],
    ['tt', /tt/, ['t'], 'This word needs two t’s side by side.'],
    ['eau', /eau$/, ['o', 'au'], 'The “o” sound takes three letters here.'],
    ['t', /^chat$/, [''], 'The last letter is silent. Think of “chaton”.'],
]

const plain = (word) => word.normalize('NFD').replace(/\p{M}/gu, '')
const accentHints = {
    é: 'Use an acute accent. It slopes up to the right.',
    è: 'Use a grave accent. It slopes down to the right.',
    ê: 'The accent on the e looks like a little roof.',
    â: 'The accent on the a looks like a little roof.',
}

// The range identifies the letters the child can change in the input.
export function spellingHint(answer, guess) {
    if (!guess || guess === answer) return null
    if (plain(guess) === plain(answer)) {
        const start = [...answer].findIndex((letter, i) => letter !== guess[i])
        return { start, length: 1, message: accentHints[answer[start]] || 'This letter needs no accent.' }
    }
    for (const [letters, pattern, alternatives, message] of spellingRules) {
        if (!pattern.test(answer)) continue
        const start = answer.indexOf(letters)
        for (const other of alternatives) {
            if (answer.replace(letters, other) === guess) return { start, length: other.length, message }
        }
    }
    return null
}

export function dailyPractice(id, date = new Date()) {
    // Count local calendar days, including days that are not 24 hours long.
    const day = Date.UTC(date.getFullYear(), date.getMonth(), date.getDate()) / 86400000
    if (id === 'dictee') {
        return words.map((group) => {
            const [answer, prompt] = group[day % group.length]
            return { answer, prompt }
        })
    }
    if (id !== 'tables') throw new RangeError('Unknown practice')
    // Five distinct facts from one rotating table. Stepping by three visits
    // every multiplier from 1 to 10 before it repeats.
    const table = 2 + (day % 9)
    return Array.from({ length: 5 }, (_, i) => {
        const groups = 1 + ((day + i * 3) % 10)
        return { table, groups, prompt: groups + ' × ' + table, answer: String(groups * table) }
    })
}

export function checkPractice(card, input, retries) {
    const text = input.trim().normalize('NFC').toLowerCase()
    const { table, groups, answer } = card
    if (!text) return 'Give it a try!'
    if (text === answer) return null
    if (!table) {
        const hint = spellingHint(answer, text)
        if (hint) return hint.message
        return retries ? 'Tap Peek, then try spelling it again.' : 'You can do it! Start with “' + answer[0] + '”.'
    }
    if (retries >= 2) return card.prompt + ' = ' + answer + '. Type it to practice.'
    if (groups === 1) return 'One group of ' + table + '. How many is that?'
    if (retries) return (groups - 1) + ' × ' + table + ' = ' + (groups - 1) * table + '. Add ' + table + ' more.'
    return 'Try counting by ' + table + 's, ' + groups + ' times.'
}
