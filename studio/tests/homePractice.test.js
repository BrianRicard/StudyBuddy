import assert from 'node:assert/strict'
import test from 'node:test'
import { frenchText } from '../src/fr.js'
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

test('dictée asks three different words including one accent, and accepts equivalent French spelling', () => {
    const available = /^[a-z]+$/
    const words = new Set()
    for (let day = 1; day <= 28; day++) {
        const cards = dailyPractice('dictee', new Date(2026, 10, day))
        assert.equal(cards.length, 3)
        assert.equal(new Set(cards.map(({ answer }) => answer)).size, 3)
        assert.ok(cards.some(({ answer }) => !available.test(answer)))
        for (const card of cards) {
            const word = card.answer
            words.add(word)
            assert.ok([...word].every((letter) => available.test(letter) || accents.includes(letter)))
            assert.equal(checkPractice(card, '  ' + word.toUpperCase().normalize('NFD') + '  ', 0), null)
            assert.match(checkPractice(card, '   ', 0), /try/)
            assert.match(checkPractice(card, 'x', 0), /Start/)
            assert.match(checkPractice(card, 'x', 1), /Peek/)
            const plain = word.normalize('NFD').replace(/\p{M}/gu, '')
            if (plain !== word) assert.match(checkPractice(card, plain, 0), /accent/)
        }
    }
    assert.equal(words.size, 21)
})

test('five daily problems cycle through all multipliers for the 2–10 tables, with guided retries', () => {
    const tasks = new Set()
    for (let day = 1; day <= 90; day++) {
        const cards = dailyPractice('tables', new Date(2026, 3, day))
        assert.equal(cards.length, 5)
        assert.equal(new Set(cards.map(({ groups }) => groups)).size, 5)
        assert.equal(new Set(cards.map(({ table }) => table)).size, 1)
        for (const card of cards) {
            const { groups, table, answer, prompt } = card
            tasks.add(prompt)
            assert.ok(groups >= 1 && groups <= 10)
            assert.ok(table >= 2 && table <= 10)
            assert.equal(prompt, groups + ' × ' + table)
            assert.equal(checkPractice(card, String(groups * table), 0), null)
            assert.match(checkPractice(card, '', 0), /try/)
            assert.match(checkPractice(card, '0', 0), /counting|group/)
            assert.match(checkPractice(card, '0', 1), /Add|group/)
            assert.ok(checkPractice(card, '0', 2).includes('= ' + answer))
            assert.ok(checkPractice(card, '<b>7</b>', 3))
        }
    }
    assert.equal(tasks.size, 90)
})

test('targeted spelling tips cover only a matching slip and pinpoint the letters to replace', () => {
    for (const [answer, guess, replacement, hint] of [
        ['maison', 'maizon', 's', /vowels/],
        ['cerise', 'cerisse', 's', /vowels/],
        ['poisson', 'poison', 'ss', /double/],
        ['pomme', 'pome', 'mm', /two m/],
        ['carotte', 'carote', 'tt', /two t/],
        ['bateau', 'bato', 'eau', /three letters/],
        ['chat', 'cha', 't', /silent/],
        ['flèche', 'fléche', 'è', /grave/],
        ['forêt', 'foret', 'ê', /little roof/],
        ['gâteau', 'gateau', 'â', /little roof/],
        ['étoile', 'etoile', 'é', /acute/],
        ['livre', 'livré', 'e', /no accent/],
    ]) {
        const { start, length, message } = spellingHint(answer, guess)
        assert.equal(guess.slice(0, start) + replacement + guess.slice(start + length), answer)
        assert.match(message, hint)
        assert.notEqual(message, frenchText(message))
        assert.equal(checkPractice({ answer }, guess.toUpperCase(), 0), message)
        assert.equal(spellingHint(answer, answer), null)
        assert.equal(spellingHint(answer, ''), null)
    }
    assert.equal(spellingHint('forêt', 'forê'), null)
    assert.equal(spellingHint('maison', 'maizno'), null)
    assert.equal(spellingHint('poisson', 'poissonx'), null)
})
