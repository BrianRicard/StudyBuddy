import test from 'node:test'
import assert from 'node:assert/strict'
import { quickPractice } from '../src/quickPractice.js'
import { frenchText } from '../src/fr.js'
import { challenges } from '../src/state.js'

const start = new Date(2026, 5, 1, 9)
test('Each station rotates questions and correct positions both on replay and on a new day', () => {
    for (const id of Object.keys(challenges)) {
        const prompts = new Set()
        const positions = new Set()
        for (let i = 0; i < 8; i++) {
            const card = quickPractice(id, i, start)
            assert.deepEqual(quickPractice(id, 0, new Date(2026, 5, i + 1, 18)), card)
            const { question, pattern, correct, options } = card
            assert.equal(new Set(options).size, 3)
            assert.equal(new Set(options.map(frenchText)).size, 3)
            assert.equal(options.filter((option) => option === correct).length, 1)
            prompts.add(pattern?.join() || question)
            positions.add(options.indexOf(correct))
        }
        assert.equal(prompts.size, 8, id)
        assert.equal(positions.size, 3, id)
    }
})

test('The spelling choices complete real words in English and French with the same letter', () => {
    const answers = new Map([
        ['BUNNY', 'LAPIN'], ['APPLE', 'POMME'], ['CAT', 'CHAT'], ['ROSE', 'ROSE'],
        ['ROBOT', 'ROBOT'], ['FISH', 'POISSON'], ['SUN', 'SOLEIL'], ['NEST', 'NID'],
    ])
    for (let i = 0; i < 8; i++) {
        const { question, correct } = quickPractice('books', i, start)
        const fill = (text) => text.split('  ')[1].replaceAll(' ', '').replace('_', correct)
        const word = fill(question)
        assert.equal(fill(frenchText(question)), answers.get(word))
        answers.delete(word)
    }
    assert.equal(answers.size, 0)
})

test('Every sum matches its story and each pattern has two full repeats to infer the answer', () => {
    const equations = new Set()
    for (let i = 0; i < 64; i++) {
        const { equation, question, correct } = quickPractice('desk', i, start)
        const terms = equation.split(' + ')
        equations.add(equation)
        assert.deepEqual(question.match(/\d+/g), terms)
        assert.deepEqual(frenchText(question).match(/\d+/g), terms)
        assert.equal(Number(correct), Number(terms[0]) + Number(terms[1]))
        const { pattern, correct: next } = quickPractice('tv', i, start)
        const width = (pattern.length - 1) / 2
        assert.deepEqual(pattern.slice(width), pattern.slice(0, width + 1))
        assert.equal(next, pattern[1])
    }
    assert.equal(equations.size, 64)
})
