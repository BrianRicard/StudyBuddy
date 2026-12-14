import { acceptedVariants, workbookCards } from './workbookWords.js'

export const accents = ['é', 'è', 'ê', 'â', 'î', 'ô', 'û']

// Match the workbook's typography without merging apostrophes, hyphens
// and spaces. A missing separator is still a spelling error.
export function practiceInput(value) {
    return value.normalize('NFC').trim().replace(/['‘ʼ]/g, '’').replace(/[‐‑–]/g, '-').replace(/\s+/gu, ' ')
}

const joinHints = {
    '’': 'Join the two parts with an apostrophe.',
    '-': 'Join the two parts with a hyphen.',
    ' ': 'Write two words with a space between them.',
}

// These contrasts sound alike in dictation. The sentence determines which
// form to use, so give an agreement cue rather than asking the child to listen again.
const questionHints = {
    quel: 'This noun is masculine and singular.',
    quels: 'This noun is masculine and plural.',
    quelle: 'This noun is feminine and singular.',
    quelles: 'This noun is feminine and plural.',
}

const feminineWithE = new Set([
    'lapin', 'ours', 'professeur', 'rat', 'renard', 'docteur', 'mort', 'brutal', 'dur',
    'méchant', 'ouvert', 'rond', 'voisin', 'mauvais', 'important', 'haut', 'grand', 'certain', 'clair', 'court',
    'prochain', 'meilleur', 'demi', 'droit', 'lent', 'chacun',
])

// Changes of stem or ending need a different cue from adding a final e.
const genderPairs = [
    ['lion', 'lionne'], ['épais', 'épaisse'], ['fier', 'fière'], ['frais', 'fraîche'],
    ['neuf', 'neuve'], ['sec', 'sèche'], ['vieux', 'vieille'], ['gentil', 'gentille'],
    ['joyeux', 'joyeuse'], ['bas', 'basse'], ['amoureux', 'amoureuse'],
    ['chasseur', 'chasseuse'], ['premier', 'première'],
]
const infinitives = new Set([
    'fermer', 'chasser', 'danser', 'lancer', 'entrer', 'marcher', 'pencher', 'tirer',
    'raconter', 'remonter', 'avancer', 'montrer', 'retrouver',
])
const pluralPairs = [
    ['hôpital', 'hôpitaux'], ['journal', 'journaux'], ['métal', 'métaux'], ['travail', 'travaux'],
]

// A near miss can itself be a real word. Coach the specific meaning or
// agreement in the sentence, without accepting it as another spelling.
const contrasts = {
    son: [['sont'], 'After « le », use the noun for what you hear.'],
    champ: [['chant'], 'Wheat grows here. The word ends in a silent p.'],
    temps: [['tant'], 'The word for time ends in two silent letters.'],
    compter: [['conter'], 'For numbers, write a silent p after the m.'],
    cane: [['canard', 'canne'], 'The female duck has just one n and ends in e.'],
    canard: [['cane'], 'The male duck ends in a silent d.'],
    poser: [['pousser'], 'To set something down, listen for the z sound.'],
    pousser: [['poser'], 'To push, listen for the ou sound and a sharp s.'],
    beau: [['bel', 'belle'], 'Jardin is masculine and starts with a consonant.'],
    bel: [['beau', 'belle'], 'Arbre is masculine and starts with a vowel.'],
    belle: [['beau', 'bel'], 'Fleur is feminine. Use the ending with two l’s.'],
    nouveau: [['nouvelle', 'nouvel'], 'Vélo is masculine and starts with a consonant.'],
    nouvelle: [['nouveau', 'nouvel'], 'Bicyclette is feminine. Use the ending with two l’s.'],
    mer: [['mère', 'maire'], 'The sea has three letters and no accent.'],
    fou: [['fol', 'folle'], 'Rire is masculine and starts with a consonant.'],
    fol: [['fou', 'folle'], 'Espoir is masculine and starts with a vowel.'],
    folle: [['fou', 'fol'], 'Idée is feminine. Use the ending with two l’s.'],
    bonhomme: [['bonshommes', 'bonhommes'], 'There is just one snowman. Use the singular.'],
    bonshommes: [['bonhomme', 'bonhommes', 'bonshomme'], 'For several snowmen, both parts take an s.'],
    brutal: [['brutaux', 'brutales'], 'One stop. Use the masculine singular.'],
    brutale: [['brutales', 'brutaux'], 'One fall. Use the feminine singular.'],
    brutaux: [['brutal', 'brutals', 'brutale', 'brutales'], 'Two stops. Use the masculine plural in aux.'],
    brutales: [['brutal', 'brutale', 'brutaux'], 'Two falls. Use the feminine plural in es.'],
    cours: [['cour', 'court'], 'The word for a lesson ends in a silent s.'],
    court: [['cour', 'cours'], 'For length, the masculine form ends in a silent t.'],
    faim: [['fin'], 'An empty stomach calls for the word ending in m.'],
    pin: [['pain'], 'The tree has just three letters.'],
    chant: [['champ'], 'The word for birdsong ends in a silent t.'],
    doigt: [['doit'], 'The word for a finger has a silent g before the t.'],
    fond: [['font'], 'The bottom of the pool ends in a silent d.'],
    poids: [['pois', 'poid'], 'The word for weight ends in two silent letters.'],
    pot: [['peau'], 'The flower container ends in a silent t.'],
    'quelqu’un': [['quelqu’une', 'quelques-uns', 'quelques-unes'], 'One male cousin. Use the singular with an apostrophe.'],
    'quelqu’une': [['quelqu’un', 'quelques-uns', 'quelques-unes'], 'One female cousin. Use the singular with an apostrophe.'],
    'quelques-uns': [['quelqu’un', 'quelqu’une', 'quelques-unes'], 'Several male cousins. Use the masculine plural with a hyphen.'],
    'quelques-unes': [['quelqu’un', 'quelqu’une', 'quelques-uns'], 'Several female cousins. Use the feminine plural with a hyphen.'],
    lèvre: [['lièvre'], 'The word for a lip has no i before the è.'],
    lièvre: [['lèvre'], 'The animal has an i before the è.'],
    jeter: [['jetter'], 'This infinitive needs just one t.'],
    rappeler: [['rappeller'], 'This infinitive has two p’s and just one l.'],
    date: [['datte'], 'The calendar word needs just one t.'],
    vacances: [['vacance'], 'School holidays are plural. Add a silent s.'],
    fer: [['faire'], 'The metal has just three letters.'],
    faire: [['fer'], 'To make something, use the verb with ai.'],
    marché: [['marcher'], 'The place to buy fruit ends in é.'],
    conte: [['compte', 'comte'], 'A fairy tale has an n before the t.'],
    verre: [['vert', 'vers', 'ver'], 'The drinking glass has two r’s and ends in e.'],
    ferme: [['fermer'], 'The place with cows ends in e.'],
    danse: [['danser'], 'After « une », use the noun ending in e.'],
    chasse: [['chasser'], 'After « une », use the noun ending in e.'],
    mille: [['millier', 'million'], 'The number has three zeros and ends in e.'],
    millier: [['mille', 'million'], 'One group of a thousand ends in ier.'],
    million: [['mille', 'millier'], 'The number has six zeros and ends in ion.'],
    lentement: [['lent', 'lente'], 'To describe how the turtle moves, use the ending ment.'],
    mai: [['mais', 'mes'], 'The month has three letters and ends in i.'],
    mais: [['mai', 'mes'], 'To contrast two ideas, use ai and a silent s.'],
    'avant-midi': [['après-midi'], 'Ten in the morning comes before noon.'],
    'après-midi': [['avant-midi'], 'Three in the afternoon comes after noon.'],
    automne: [['autone'], 'The season of falling leaves has a silent m before n.'],
    printemps: [['printemp', 'printent'], 'The season after winter ends in temps.'],
    longtemps: [['longtemp', 'lontemps', 'long temps'], 'Use one word with a silent g and a final s.'],
    bientôt: [['aussitôt', 'bien tôt'], 'For something coming soon, start with bien.'],
    aussitôt: [['bientôt', 'aussi tôt'], 'For something happening right away, start with aussi.'],
    dedans: [['dehors'], 'Think of staying inside the house.'],
    dehors: [['dedans'], 'Think of going out into the fresh air.'],
}

for (const [masculine, feminine] of genderPairs) {
    contrasts[masculine] = [[feminine], 'Use the masculine ending here.']
    contrasts[feminine] = [[masculine], 'Use the feminine ending here.']
}
for (const [singular, plural] of pluralPairs) {
    contrasts[singular] = [[plural], 'There is only one. Choose the singular ending.']
    contrasts[plural] = [[singular, singular + 's'], 'There are several. The plural ends in aux.']
}

const plain = (word) => word.normalize('NFD').replace(/\p{M}/gu, '')
const accentHints = {
    é: 'Use an acute accent. It slopes up to the right.',
    è: 'Use a grave accent. It slopes down to the right.',
    ê: 'The accent on the e looks like a little roof.',
    â: 'The accent on the a looks like a little roof.',
    î: 'The accent on the i looks like a little roof.',
    ô: 'The accent on the o looks like a little roof.',
    û: 'The accent on the u looks like a little roof.',
}

// The range identifies the letters the child can change in the input.
export function spellingHint(answer, input) {
    const guess = practiceInput(input).toLowerCase()
    if (!guess || guess === answer || guess === acceptedVariants[answer]) return null
    const separator = answer.match(/[’ -]/)
    if (separator) {
        const [left, right] = answer.split(separator[0])
        const gap = guess.slice(left.length, -right.length)
        if (guess.startsWith(left) && guess.endsWith(right) && /^[’ -]*$/.test(gap)) {
            return { start: left.length, length: gap.length, message: joinHints[separator[0]] }
        }
    }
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
    if (feminineWithE.has(guess) && answer === guess + 'e') {
        return { start: guess.length, length: 0, message: 'Use the feminine form ending in e.' }
    }
    if (feminineWithE.has(answer) && guess === answer + 'e') {
        return { start: answer.length, length: 1, message: 'Use the masculine form without a final e.' }
    }
    if (infinitives.has(answer) && (guess === answer.slice(0, -2) + 'é' || guess === answer.slice(0, -1))) {
        return { start: answer.length - 2, length: 1, message: 'This action needs the infinitive ending er.' }
    }
    const contrast = contrasts[answer]
    if (contrast && (contrast[0].includes(guess) || contrast[0].includes(acceptedVariants[guess]))) {
        let start = 0, end = guess.length, tail = answer.length
        while (guess[start] === answer[start]) start++
        while (end > start && tail > start && guess[end - 1] === answer[tail - 1]) { end--; tail-- }
        return { start, length: end - start, message: contrast[1] }
    }
    const doubled = answer.match(/([cflmnprst])\1/)
    if (doubled && guess === answer.replace(doubled[0], doubled[1])) {
        return { start: doubled.index, length: 1, message: 'Write this consonant twice.' }
    }
    if ((answer === 'courir' || answer === 'mourir') && guess === answer.replace('r', 'rr')) {
        return { start: answer.indexOf('r'), length: 2, message: 'This verb needs just one r here.' }
    }
    const softS = answer.match(/[aeéiou]s[aeèéiou]/)
    if (softS && guess === answer.replace(softS[0], softS[0].replace('s', 'ss'))) {
        return { start: softS.index + 1, length: 2, message: 'One s between two vowels makes the z sound.' }
    }
    const nasal = answer.search(/m[bp]/)
    if (nasal >= 0 && guess === answer.replace(/m(?=[bp])/, 'n')) {
        return { start: nasal, length: 1, message: 'Use m before b or p here.' }
    }
    const gn = answer.indexOf('gn')
    if (gn >= 0 && guess === answer.replace('gn', 'n')) {
        return { start: gn, length: 1, message: 'The sound in « montagne » takes a g before the n.' }
    }
    const softC = answer.search(/c[eiéè]/)
    if (softC >= 0 && guess === answer.replace(/c(?=[eiéè])/, 's')) {
        return { start: softC, length: 1, message: 'A c makes the s sound before this vowel.' }
    }
    const nasalVowel = answer.search(/[ae]n(?![aeinou])/)
    if (nasalVowel >= 0 && guess === answer.replace(/[ae](?=n(?![aeinou]))/, answer[nasalVowel] === 'a' ? 'e' : 'a')) {
        return { start: nasalVowel, length: 1, message: 'Try the other vowel in the pair an and en.' }
    }
    if (answer.endsWith('eau') && (guess === answer.slice(0, -3) + 'o' || guess === answer.slice(0, -3) + 'au')) {
        return { start: answer.length - 3, length: guess.length - answer.length + 3, message: 'The final o sound takes three letters.' }
    }
    return null
}

export function dailyPractice(id, date = new Date()) {
    // Count local calendar days, including days that are not 24 hours long.
    const day = Date.UTC(date.getFullYear(), date.getMonth(), date.getDate()) / 86400000
    if (id === 'dictee') return workbookCards(day)
    if (id !== 'tables') throw new RangeError('Unknown practice')
    // Revisit each table every 19 days. On each visit take the next five
    // multipliers, stepping by three to mix small and large groups.
    const maxFactor = 20
    const tableCount = maxFactor - 1
    const roundSize = 5
    const tableIndex = day % tableCount
    const table = 2 + tableIndex
    const offset = Math.floor(day / tableCount) * roundSize
    return Array.from({ length: roundSize }, (_, i) => {
        const groups = 1 + ((tableIndex + (offset + i) * 3) % maxFactor)
        return { table, groups, prompt: groups + ' × ' + table, answer: String(groups * table) }
    })
}

export function checkPractice(card, input, retries) {
    const text = practiceInput(input).toLowerCase()
    const { table, groups } = card
    const answer = practiceInput(card.answer)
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
