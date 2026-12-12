import { test } from 'node:test'
import assert from 'node:assert/strict'
import { games, roundsFor, foods } from '../src/arcadeRules.js'
import { snack } from '../src/arcadeArt.js'

test('Each TV game has a unique reward ID and a playable set of rounds', () => {
    assert.equal(new Set(games.map((g) => g.id)).size, games.length)
    for (const game of games) {
        assert(game.bonus >= 10 && game.bonus <= 20)
        assert(roundsFor(game.id).length >= 3)
    }
    assert.throws(() => roundsFor('unknown'), RangeError)
})

test('Cloud Hop always has one correct cloud and no negative or out-of-range choices', () => {
    for (let i = 0; i < 100; i++) {
        const rounds = roundsFor('cloud-hop')
        assert.deepEqual(new Set(rounds.map((round) => round.operator)), new Set(['+', '−']))
        for (const { left, operator, right, choices, answer } of rounds) {
            assert.equal(new Set(choices).size, 3)
            assert(choices.every((value) => value >= 0 && value <= 20))
            assert.deepEqual(answer, [operator === '+' ? left + right : left - right])
            assert(choices.includes(answer[0]))
        }
    }
})

test('Word Picnic clues have pictures and all letters, including duplicates, in shuffled order', () => {
    for (const group of foods) {
        for (const word of Object.keys(group)) assert.doesNotMatch(snack(word), /undefined/)
    }
    for (let i = 0; i < 100; i++) {
        roundsFor('word-picnic').forEach(({ word, clue, choices, answer }, level) => {
            assert.equal(foods[level][word], clue)
            assert.equal(answer.length, level + 3)
            assert.deepEqual(answer, [...word])
            assert.notDeepEqual(choices, answer)
            assert.deepEqual(choices.sort(), answer.sort())
        })
    }
})

test('Jelly Jam builds a melody by adding one playable note per round', () => {
    const rounds = roundsFor('jelly-jam')
    assert.notEqual(rounds[0].answer[0], rounds[0].answer[1])
    rounds.forEach(({ choices, answer }, level) => {
        assert.equal(answer.length, level + 2)
        assert(answer.every((note) => choices.includes(note)))
        if (level) assert.deepEqual(answer.slice(0, -1), rounds[level - 1].answer)
    })
})
