import assert from 'node:assert/strict'
import test from 'node:test'
import { frenchText } from '../src/fr.js'
import banks from '../../core/core-data/src/main/res/raw/dictee_fr_default.json' with { type: 'json' }
import { accents, checkPractice, dailyPractice, spellingHint } from '../src/practiceRounds.js'

test('a local calendar day keeps one practice set until midnight, including DST changes', () => {
    for (const id of ['dictee', 'tables']) {
        for (const [month, day] of [[2, 8], [10, 1], [11, 31]]) {
            const start = dailyPractice(id, new Date(2026, month, day))
            assert.deepEqual(dailyPractice(id, new Date(2026, month, day, 23, 59)), start)
            assert.notDeepEqual(dailyPractice(id, new Date(2026, month, day + 1)), start)
        }
    }
    assert.throws(() => dailyPractice('tv'), RangeError)
})

test('dictée balances 28 units and reaches all 503 entries, including repeated words, in 215 days', () => {
    assert.deepEqual(banks.map(({ unit }) => unit), [
        '1.1', '1.2', '1.3', '1.4', '2.1', '2.2', '2.3', '2.4', '3.1', '3.2', '3.3', '3.4', '3.5', '4.1', '4.2',
        '4.3', '4.4', '4.5', '5.1', '5.2', '5.3', '5.4', '5.5', '6.1', '6.2', '6.3', '6.4', '6.5',
    ])
    assert.deepEqual(banks.map(({ words }) => words.length), [
        16, 15, 15, 16, 22, 19, 17, 15, 17, 21, 19, 17, 23, 18, 18, 18, 15, 19, 16,
        16, 15, 18, 23, 21, 19, 17, 19, 19,
    ])
    // Each round uses three consecutive banks. Check all possible word
    // collisions, even those that would take years to line up on a date.
    for (let i = 0; i < banks.length; i++) {
        const candidates = [0, 1, 2].flatMap((n) => banks[(i + n) % banks.length].words)
        assert.equal(new Set(candidates).size, candidates.length)
    }
    const seen = new Set()
    const entries = new Set()
    const visits = new Map()
    for (let day = 1; day <= 215; day++) {
        const cards = dailyPractice('dictee', new Date(2026, 10, day))
        assert.equal(cards.length, 3)
        assert.equal(new Set(cards.map(({ unit }) => unit)).size, 3)
        assert.equal(new Set(cards.map(({ answer }) => answer)).size, 3)
        for (const card of cards) {
            const { answer, unit } = card
            seen.add(answer)
            entries.add(unit + '/' + answer)
            const bank = banks.find((item) => item.unit === unit)
            assert(bank.words.includes(answer))
            visits.set(unit, (visits.get(unit) || 0) + 1)
            assert([...answer].every((letter) => /[a-z’ -]/.test(letter) || accents.includes(letter)))
            assert.equal(checkPractice(card, '  ' + answer.toUpperCase().normalize('NFD') + '  ', 0), null)
            assert.match(checkPractice(card, '   ', 0), /try/)
            assert.match(checkPractice(card, 'x', 0), /Start/)
            assert.match(checkPractice(card, 'x', 1), /Peek/)
            const plain = answer.normalize('NFD').replace(/\p{M}/gu, '')
            if (plain !== answer && !['boîte', 'fraîche', 'paraître', 'août'].includes(answer)) assert.match(checkPractice(card, plain, 0), /accent/)
        }
    }
    assert.equal(entries.size, 503)
    assert.deepEqual(entries, new Set(banks.flatMap(({ unit, words }) => words.map((word) => unit + '/' + word))))
    assert.equal(seen.size, 484)
    assert.deepEqual(seen, new Set(banks.flatMap(({ words }) => words)))
    assert.deepEqual([...visits.values()].sort(), [...Array(27).fill(23), 24])
    for (const [word, first, second] of [
        ['vieux', '1.2', '3.5'], ['hôpital', '1.4', '3.5'], ['brutal', '2.2', '3.5'], ['brutale', '2.2', '3.5'],
        ['mauvais', '2.3', '4.4'], ['mauvaise', '2.3', '4.4'], ['joyeux', '1.2', '4.5'],
        ['lendemain', '4.3', '5.2'], ['bientôt', '4.3', '5.2'], ['demain', '4.3', '5.2'], ['enfant', '1.3', '5.3'],
        ['amoureux', '1.2', '5.4'], ['mort', '2.2', '5.4'], ['morte', '2.2', '5.4'],
        ['dur', '2.2', '6.2'], ['dure', '2.2', '6.2'], ['année', '1.4', '6.3'],
        ['congé', '3.5', '6.3'], ['marcher', '2.2', '6.3'],
    ]) {
        assert(entries.has(first + '/' + word))
        assert(entries.has(second + '/' + word))
    }
    for (const word of ['aimer', 'finir', 'maison', 'soleil']) assert(!seen.has(word))
})

test('accepted spelling variants do not weaken accent or agreement checks', () => {
    for (const [a, b] of [['boîte', 'boite'], ['clé', 'clef'], ['fraîche', 'fraiche'], ['paraître', 'paraitre'], ['août', 'aout']]) {
        assert.equal(checkPractice({ answer: a }, b.toUpperCase(), 0), null)
        assert.equal(checkPractice({ answer: b }, a, 0), null)
        assert.equal(spellingHint(a, b), null)
    }
    assert.match(checkPractice({ answer: 'clé' }, 'cle', 0), /accent/)
    for (const group of [
        ['quel', 'quels', 'quelle', 'quelles'], ['moi', 'mois'], ['professeur', 'professeure'],
        ['canard', 'cane'], ['docteur', 'docteure'], ['mort', 'morte'], ['brutal', 'brutale'],
        ['dur', 'dure'], ['méchant', 'méchante'], ['ouvert', 'ouverte'], ['rond', 'ronde'],
        ['voisin', 'voisine'], ['mauvais', 'mauvaise'], ['poser', 'pousser'], ['important', 'importante'],
        ['haut', 'haute'], ['nouveau', 'nouvelle'], ['beau', 'bel', 'belle'],
        ['lion', 'lionne'], ['épais', 'épaisse'], ['grand', 'grande'], ['fier', 'fière'],
        ['fou', 'fol', 'folle'], ['frais', 'fraîche'], ['neuf', 'neuve'], ['sec', 'sèche'],
        ['bonhomme', 'bonshommes'], ['hôpital', 'hôpitaux'], ['journal', 'journaux'],
        ['métal', 'métaux'], ['travail', 'travaux'], ['brutal', 'brutale', 'brutaux', 'brutales'],
        ['vieux', 'vieille'], ['cours', 'court'], ['certain', 'certaine'], ['clair', 'claire'],
        ['court', 'courte'], ['gentil', 'gentille'],
        ['prochain', 'prochaine'], ['meilleur', 'meilleure'], ['joyeux', 'joyeuse'], ['chant', 'champ'],
        ['quelqu’un', 'quelqu’une', 'quelques-uns', 'quelques-unes'],
        ['avant-midi', 'après-midi'], ['bientôt', 'aussitôt'], ['dedans', 'dehors'], ['mai', 'mais'],
        ['amoureux', 'amoureuse'], ['demi', 'demie'], ['droit', 'droite'], ['ferme', 'fermer'],
        ['chasse', 'chasser'], ['chasseur', 'chasseuse'], ['danse', 'danser'], ['mille', 'millier', 'million'],
        ['lent', 'lente'], ['chacun', 'chacune'], ['fer', 'faire'], ['marcher', 'marché'], ['premier', 'première'],
        ['lèvre', 'lièvre'], ['bas', 'basse'],
    ]) {
        for (const answer of group) for (const guess of group) {
            if (answer === guess) continue
            const hint = spellingHint(answer, guess)
            assert(hint, answer + ' vs ' + guess)
            assert.equal(checkPractice({ answer }, guess, 0), hint.message)
            assert.notEqual(frenchText(hint.message), hint.message)
        }
    }
})

test('keyboard typography is flexible but apostrophes, hyphens and spaces stay distinct', () => {
    for (const answer of ['d’abord', 'quelqu’un', 'quelqu’une', 'aujourd’hui']) {
        for (const mark of ["'", 'ʼ', '’', '‘']) {
            assert.equal(checkPractice({ answer }, answer.replace('’', mark).toUpperCase(), 0), null)
        }
        for (const mark of ['', '-', ' ']) assert.match(checkPractice({ answer }, answer.replace('’', mark), 0), /apostrophe/)
    }
    for (const answer of ['quelques-uns', 'quelques-unes', 'avant-midi', 'après-midi']) {
        for (const mark of ['-', '‐', '‑', '–']) assert.equal(checkPractice({ answer }, answer.replace('-', mark), 0), null)
        for (const mark of ['', '’', ' ']) assert.match(checkPractice({ answer }, answer.replace('-', mark), 0), /hyphen/)
    }
    const phrase = { answer: 'sans que' }
    assert.equal(checkPractice(phrase, '   SANS   \u00A0QUE   ', 0), null)
    for (const guess of ['sansque', 'sans-que', 'sans’que']) assert.match(checkPractice(phrase, guess, 0), /space/)
    const when = { answer: 'dès que' }
    assert.equal(checkPractice(when, '  DÈS    QUE ', 0), null)
    assert.match(checkPractice(when, 'des que', 0), /grave/)
    for (const guess of ['dèsque', 'dès-que', 'dès’que']) assert.match(checkPractice(when, guess, 0), /space/)
})

test('five daily problems cover each fact in the 2–20 tables once per cycle, with guided retries', () => {
    const tasks = new Set()
    for (let day = 1; day <= 76; day++) {
        const cards = dailyPractice('tables', new Date(2026, 3, day))
        assert.equal(cards.length, 5)
        assert.equal(new Set(cards.map(({ groups }) => groups)).size, 5)
        assert.equal(new Set(cards.map(({ table }) => table)).size, 1)
        for (const card of cards) {
            const { groups, table, answer, prompt } = card
            tasks.add(prompt)
            assert.ok(groups >= 1 && groups <= 20)
            assert.ok(table >= 2 && table <= 20)
            assert.equal(prompt, groups + ' × ' + table)
            assert.equal(checkPractice(card, String(groups * table), 0), null)
            assert.match(checkPractice(card, '', 0), /try/)
            assert.match(checkPractice(card, '0', 0), /counting|group/)
            assert.match(checkPractice(card, '0', 1), /Add|group/)
            assert.ok(checkPractice(card, '0', 2).includes('= ' + answer))
            assert.ok(checkPractice(card, '<b>7</b>', 3))
        }
    }
    assert.equal(tasks.size, 380)
    assert(tasks.has('20 × 20'))
    assert.deepEqual(dailyPractice('tables', new Date(2026, 3, 77)), dailyPractice('tables', new Date(2026, 3, 1)))
})

test('targeted spelling tips cover only a matching slip and pinpoint the letters to replace', () => {
    for (const [answer, guess, replacement, hint] of [
        ['allure', 'alure', 'll', /twice/],
        ['année', 'anée', 'nn', /twice/],
        ['trottoir', 'trotoir', 'tt', /twice/],
        ['réussir', 'réusir', 'ss', /twice/],
        ['nourrir', 'nourir', 'rr', /twice/],
        ['courir', 'courrir', 'r', /one r/],
        ['mois', 'moi', 's', /calendar/],
        ['moi', 'mois', '', /pronoun/],
        ['quelle', 'quel', 'le', /feminine/],
        ['quels', 'quelles', 's', /masculine/],
        ['professeure', 'professeur', 'e', /feminine/],
        ['professeur', 'professeure', '', /masculine/],
        ['cane', 'canne', '', /duck/],
        ['son', 'sont', '', /noun/],
        ['champ', 'chant', 'mp', /Wheat/],
        ['temps', 'tant', 'emps', /time/],
        ['compter', 'conter', 'mp', /numbers/],
        ['poser', 'pousser', '', /z sound/],
        ['pousser', 'poser', 'us', /sharp s/],
        ['poussin', 'pousin', 'ss', /twice/],
        ['saison', 'saisson', 's', /vowels/],
        ['ampoule', 'anpoule', 'm', /before b or p/],
        ['ensemble', 'ensenble', 'm', /before b or p/],
        ['bateau', 'bato', 'eau', /three letters/],
        ['château', 'châtau', 'eau', /three letters/],
        ['bel', 'beau', 'l', /vowel/],
        ['belle', 'bel', 'le', /feminine/],
        ['nouvelle', 'nouveau', 'lle', /feminine/],
        ['fol', 'fou', 'l', /vowel/],
        ['frais', 'fraiche', 's', /masculine/],
        ['fraîche', 'frais', 'îche', /feminine/],
        ['bonshommes', 'bonhommes', 's', /both/],
        ['hôpitaux', 'hôpitals', 'ux', /plural/],
        ['travail', 'travaux', 'il', /singular/],
        ['brutales', 'brutale', 's', /feminine plural/],
        ['brutaux', 'brutal', 'ux', /masculine plural/],
        ['mer', 'mère', 'er', /sea/],
        ['cours', 'court', 's', /lesson/],
        ['court', 'cours', 't', /length/],
        ['apprendre', 'aprendre', 'pp', /twice/],
        ['agneau', 'aneau', 'gn', /montagne/],
        ['cinéma', 'sinéma', 'c', /vowel/],
        ['argent', 'argant', 'e', /vowel/],
        ['bande', 'bende', 'a', /vowel/],
        ['d’abord', 'dabord', '’', /apostrophe/],
        ['quelqu’un', 'quelqu un', '’', /apostrophe/],
        ['quelques-uns', 'quelquesuns', '-', /hyphen/],
        ['quelques-unes', 'quelques-uns', 'e', /feminine plural/],
        ['sans que', 'sansque', ' ', /space/],
        ['après-midi', 'après midi', '-', /hyphen/],
        ['aujourd’hui', 'aujourdhui', '’', /apostrophe/],
        ['dès que', 'dèsque', ' ', /space/],
        ['mais', 'mes', 'ai', /contrast/],
        ['mai', 'mes', 'ai', /month/],
        ['mais', 'mai', 's', /contrast/],
        ['mai', 'mais', '', /month/],
        ['automne', 'autone', 'm', /silent m/],
        ['printemps', 'printemp', 's', /winter/],
        ['longtemps', 'lontemps', 'g', /silent g/],
        ['retrouver', 'retrouvé', 'er', /infinitive/],
        ['affaire', 'afaire', 'ff', /twice/],
        ['faim', 'fin', 'aim', /stomach/],
        ['pin', 'pain', '', /tree/],
        ['chant', 'champ', 'nt', /birdsong/],
        ['doigt', 'doit', 'g', /finger/],
        ['fond', 'font', 'd', /bottom/],
        ['poids', 'pois', 'd', /weight/],
        ['pot', 'peau', 'ot', /container/],
        ['offrir', 'ofrir', 'ff', /twice/],
        ['verre', 'vert', 're', /glass/],
        ['millier', 'mille', 'ier', /thousand/],
        ['millier', 'million', 'er', /thousand/],
        ['million', 'millier', 'on', /six zeros/],
        ['lentement', 'lente', 'ment', /slowly/],
        ['conte', 'compte', 'n', /fairy tale/],
        ['posséder', 'posseder', 'é', /acute/],
        ['promener', 'promèner', 'e', /no accent/],
        ['occuper', 'ocuper', 'cc', /twice/],
        ['fer', 'faire', 'er', /metal/],
        ['faire', 'fer', 'aire', /verb/],
        ['marcher', 'marché', 'er', /infinitive/],
        ['marché', 'marcher', 'é', /fruit/],
        ['première', 'premier', 'ère', /feminine/],
        ['appartement', 'apartement', 'pp', /twice/],
        ['guerre', 'guere', 'rr', /twice/],
        ['lèvre', 'lièvre', '', /lip/],
        ['lièvre', 'lèvre', 'i', /animal/],
        ['salle', 'sale', 'll', /twice/],
        ['battre', 'batre', 'tt', /twice/],
        ['jeter', 'jetter', '', /one t/],
        ['rappeler', 'rapeler', 'pp', /twice/],
        ['rappeler', 'rappeller', '', /one l/],
        ['date', 'datte', '', /calendar/],
        ['août', 'aoùt', 'û', /little roof/],
        ['vacances', 'vacance', 's', /plural/],
        ['crème', 'créme', 'è', /grave/],
        ['rêver', 'rever', 'ê', /little roof/],
        ['bâton', 'baton', 'â', /little roof/],
        ['hôpital', 'hopital', 'ô', /little roof/],
        ['étoile', 'etoile', 'é', /acute/],
        ['professeur', 'profésseur', 'e', /no accent/],
    ]) {
        const { start, length, message } = spellingHint(answer, guess)
        assert.equal(guess.slice(0, start) + replacement + guess.slice(start + length), answer)
        assert.match(message, hint)
        assert.notEqual(message, frenchText(message))
        assert.equal(checkPractice({ answer }, guess.toUpperCase(), 0), message)
        assert.equal(spellingHint(answer, answer), null)
        assert.equal(spellingHint(answer, ''), null)
    }
    assert.equal(spellingHint('hôpital', 'hôpita'), null)
    assert.equal(spellingHint('nourrir', 'nuorir'), null)
    assert.equal(spellingHint('trottoir', 'trottoirx'), null)
})
