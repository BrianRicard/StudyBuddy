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
        const plain = (word) => word.normalize('NFD').replace(/\p{M}/gu, '')
        if (plain(text) === plain(answer)) return 'So close! Check the accent.'
        return retries ? 'Tap Peek, then try spelling it again.' : 'You can do it! Start with “' + answer[0] + '”.'
    }
    if (retries >= 2) return card.prompt + ' = ' + answer + '. Type it to practice.'
    if (groups === 1) return 'One group of ' + table + '. How many is that?'
    if (retries) return (groups - 1) + ' × ' + table + ' = ' + (groups - 1) * table + '. Add ' + table + ' more.'
    return 'Try counting by ' + table + 's, ' + groups + ' times.'
}
