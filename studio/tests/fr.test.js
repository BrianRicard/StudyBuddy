import test from 'node:test'
import assert from 'node:assert/strict'
import { frenchText, frenchClues } from '../src/fr.js'
import { quickPractice } from '../src/quickPractice.js'
import { dailyPractice } from '../src/practiceRounds.js'
import { sentencesFor } from '../src/workbookWords.js'
import { roundsFor } from '../src/arcadeRules.js'
import { snack } from '../src/arcadeArt.js'
import { catalog, challenges } from '../src/state.js'
import { gardenGifts, keepsakes } from '../src/keepsakes.js'
import { crops, stages, kinds, lesson, finished } from '../src/garden/lessons.js'

test('French room names, outfits, descriptions and reading challenges', () => {
    const shared = new Set(['Axolotl', 'Panda', 'Biscuit', 'Superstar', 'Style'])
    for (const item of [...Object.values(catalog).flat(), ...gardenGifts, ...keepsakes]) {
        for (const text of [item.label, item.trait]) {
            if (text && !shared.has(text)) assert.notEqual(frenchText(text), text)
        }
    }
    for (const [id, { title, sub }] of Object.entries(challenges)) {
        for (const text of [title, sub]) assert.notEqual(frenchText(text), text)
        for (let i = 0; i < 8; i++) {
            const { question, options, pattern } = quickPractice(id, i)
            assert.notEqual(frenchText(question), question, question)
            if (id === 'bed' || id === 'tv') {
                for (const text of options) assert.notEqual(frenchText(text), text, text)
            }
            if (pattern) {
                const label = frenchText(pattern.join(', ') + ', what comes next?')
                assert.equal(label, pattern.map(frenchText).join(', ') + '. Quelle est la suite ?')
            }
        }
    }
    assert.equal(frenchText('Verb Workshop'), 'L’Atelier des Verbes')
    assert.equal(frenchText('Starts with “v” · 4 letters'), 'Commence par « v » · 4 lettres')
    assert.equal(frenchText('Previewing Egg light on the wardrobe'), 'Aperçu · Veilleuse œuf sur l’armoire')
    assert.equal(frenchText('cat at the bed. Turn page'), 'Chat au lit. Tourner la page')
    assert.equal(frenchText('Unknown new string'), 'Unknown new string')
})

test('English and French workbook clues do not give away any of the 484 distinct answers', () => {
    const prompts = new Set()
    const contexts = new Map()
    for (let day = 1; day <= 215; day++) {
        for (const { answer, prompt, sentence } of dailyPractice('dictee', new Date(2027, 2, day))) {
            prompts.add(prompt)
            const clue = frenchClues[prompt]
            contexts.set(answer, clue)
            assert.ok(clue && clue !== prompt)
            assert.equal(clue, sentence)
            assert.equal(clue.split('___').length, 2)
            const sentences = sentencesFor({ answer, sentence })
            assert.equal(new Set(sentences).size, 3, answer)
            for (const line of sentences) assert.equal(line.split('___').length, 2, answer)
            for (const hint of [prompt, ...sentences]) {
                assert.doesNotMatch(hint, new RegExp('(^|[^\\p{L}])' + answer + '($|[^\\p{L}])', 'iu'), answer)
            }
        }
    }
    assert.equal(prompts.size, 484)
    assert.match(contexts.get('avant-midi'), /dix heures/)
    assert.match(contexts.get('après-midi'), /trois heures/)
    assert.match(contexts.get('mais'), /___ il pleut/)
    assert.match(contexts.get('mai'), /le mois de ___/)
    assert.match(contexts.get('demi'), /un an et ___/)
    assert.match(contexts.get('demie'), /une heure et ___/)
    assert.match(contexts.get('tuer'), /___ le temps/)
    assert.match(contexts.get('tirer'), /luge/)
    assert.equal(prompts.size, Object.keys(frenchClues).length)
    assert.equal(frenchText('Fact 2 of 5'), 'Calcul 2 sur 5')
    assert.equal(frenchText('Try counting by 4s, 6 times.'), 'Compte 6 fois de 4 en 4.')
})

test('French garden lessons cover every plant, stage, option, question, and hint', () => {
    for (const kind of kinds) {
        const { name, type, intro, leaf } = crops[kind]
        for (let step = 0; step <= finished; step++) {
            const { title, fact, question, hint, options = [] } = lesson({ kind, step })
            const texts = [name, type, intro, leaf, title, fact, question, hint, ...options.map(([, text]) => text)]
            for (const text of texts) {
                if (text && !['Nectar', 'Pollen'].includes(text)) assert.notEqual(frenchText(text), text)
            }
        }
        for (const stage of stages) assert.notEqual(frenchText(name + ' · ' + stage), name + ' · ' + stage)
    }
    assert.equal(frenchText('3 of 6 · Seedling'), '3 sur 6 · Jeune pousse')
})

test('French picnic rounds use matching pictures and playable letter tiles', () => {
    const words = {
        ŒUF: 'EGG', MAÏS: 'CORN', POMME: 'APPLE', POIRE: 'PEAR', TARTE: 'PIE',
        RAISIN: 'GRAPE', GÂTEAU: 'CAKE', BANANE: 'BANANA', CITRON: 'LEMON',
    }
    for (let i = 0; i < 30; i++) {
        for (const { answer, picture, choices, word } of roundsFor('word-picnic', 'fr')) {
            assert.equal(picture, words[word])
            assert.doesNotMatch(snack(picture), /undefined/)
            assert.deepEqual(answer, [...word])
            assert.deepEqual(choices.sort(), answer.sort())
        }
    }
})
