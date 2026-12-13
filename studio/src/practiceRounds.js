import { acceptedVariants, workbookCards } from './workbookWords.js'

export const accents = ['é', 'è', 'ê', 'â', 'î', 'ô']

// These contrasts sound alike in dictation. The sentence determines which
// form to use, so give an agreement cue rather than asking the child to listen again.
const questionHints = {
    quel: 'This noun is masculine and singular.',
    quels: 'This noun is masculine and plural.',
    quelle: 'This noun is feminine and singular.',
    quelles: 'This noun is feminine and plural.',
}

const plain = (word) => word.normalize('NFD').replace(/\p{M}/gu, '')
const accentHints = {
    é: 'Use an acute accent. It slopes up to the right.',
    è: 'Use a grave accent. It slopes down to the right.',
    ê: 'The accent on the e looks like a little roof.',
    â: 'The accent on the a looks like a little roof.',
    î: 'The accent on the i looks like a little roof.',
    ô: 'The accent on the o looks like a little roof.',
}

// The range identifies the letters the child can change in the input.
export function spellingHint(answer, guess) {
    if (!guess || guess === answer || guess === acceptedVariants[answer]) return null
    if (plain(guess) === plain(answer)) {
        const start = [...answer].findIndex((letter, i) => letter !== guess[i])
        return { start, length: 1, message: accentHints[answer[start]] || 'This letter needs no accent.' }
    }
    if (Object.hasOwn(questionHints, answer) && Object.hasOwn(questionHints, guess)) {
        return { start: 4, length: guess.length - 4, message: questionHints[answer] }
    }
    if (answer === 'mois' && guess === 'moi') {
        return { start: 3, length: 0, message: 'The calendar word ends in a silent s.' }
    }
    if (answer === 'moi' && guess === 'mois') {
        return { start: 3, length: 1, message: 'The pronoun has no final s.' }
    }
    const doubled = answer.match(/([lnrst])\1/)
    if (doubled && guess === answer.replace(doubled[0], doubled[1])) {
        return { start: doubled.index, length: 1, message: 'Write this consonant twice.' }
    }
    if ((answer === 'courir' || answer === 'mourir') && guess === answer.replace('r', 'rr')) {
        return { start: answer.indexOf('r'), length: 2, message: 'This verb needs just one r here.' }
    }
    if (answer === 'professeure' && guess === 'professeur') {
        return { start: guess.length, length: 0, message: 'Use the feminine form ending in e.' }
    }
    if (answer === 'professeur' && guess === 'professeure') {
        return { start: answer.length, length: 1, message: 'Use the masculine form without a final e.' }
    }
    return null
}

export function dailyPractice(id, date = new Date()) {
    // Count local calendar days, including days that are not 24 hours long.
    const day = Date.UTC(date.getFullYear(), date.getMonth(), date.getDate()) / 86400000
    if (id === 'dictee') return workbookCards(day)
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
    if (text === answer || text === acceptedVariants[answer]) return null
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
