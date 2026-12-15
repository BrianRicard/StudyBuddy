import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import test from 'node:test'
import { avatars } from '../src/species.js'
import cast from '../audition/cast.json' with { type: 'json' }
import crew from '../audition/crew.json' with { type: 'json' }
import timing from '../audition/timings.json' with { type: 'json' }
import audition from '../audition/script.json' with { type: 'json' }
import { voiceCaption, voiceLines } from '../src/voiceLines.js'
import { mouthOpening } from '../src/voiceMotion.js'

const load = (name) => JSON.parse(readFileSync(new URL('../voices/' + name + '.json', import.meta.url)))
const clips = Object.keys(voiceLines)

test('the studio cast covers each buddy and keeps the language-specific choices', () => {
    const ids = avatars.map(({ id }) => id).sort()
    assert.deepEqual(Object.keys(crew).sort(), ids)
    assert.deepEqual(Object.keys(cast.picks).sort(), ['en', 'fr'])
    for (const picks of Object.values(cast.picks)) {
        assert.deepEqual(Object.keys(picks).sort(), ids)
        for (const id of ids) assert(crew[id].includes(picks[id]), id)
    }
    assert.equal(cast.picks.en.dog, 'Biscuit')
    assert.equal(cast.picks.fr.dog, 'Sunny')
    assert.equal(cast.picks.en.crystal_dragon, 'Opal')
    assert.equal(cast.picks.fr.crystal_dragon, 'Spark')
    assert.deepEqual(cast.semitones.Finn, { fr: 1.5 })
})

test('a mouth follows the sampled voice and releases the pose at the end', () => {
    assert.equal(mouthOpening('090', 0), 0)
    assert.equal(mouthOpening('090', 0.025), 0.5)
    assert.equal(mouthOpening('090', 0.05), 1)
    assert.equal(mouthOpening('090', 0.1), null)
})

test('every caption has a distinct offline recording per buddy and a matching mouth track', () => {
    const motion = load('motion')
    for (const lang of ['en', 'fr']) {
        const recordings = new Set()
        for (const { id } of avatars) {
            const bank = load(id + '/' + lang)
            assert.deepEqual(Object.keys(bank).sort(), [...clips].sort())
            for (const clip of clips) {
                const label = [id, lang, clip].join('/')
                const bytes = Buffer.from(bank[clip], 'base64')
                assert.equal(bytes.toString('ascii', 0, 4), 'OggS', label)
                assert.equal(bytes.toString('ascii', 28, 36), 'OpusHead', label)
                assert(!recordings.has(bank[clip]), label)
                recordings.add(bank[clip])
                // Ogg Opus granule positions always count 48 kHz samples.
                const page = bytes.lastIndexOf('OggS')
                assert(bytes[page + 5] & 4, label + ' missing end of stream')
                const samples = Number(bytes.readBigUInt64LE(page + 6)) - bytes.readUInt16LE(38)
                if (cast.cues[clip]) {
                    const index = crew[id].indexOf(cast.picks[lang][id])
                    const take = [id, index, lang, cast.cues[clip]].join('-')
                    // The studio rounds to whole milliseconds in Python. A half
                    // millisecond can round down there and up in JavaScript.
                    assert(Math.abs(samples - timing[take].ms * 48) <= 24, label + ' must use the audition take')
                }
                const track = motion[id][lang][clip]
                assert.match(track, /^[0-9]*[5-9][0-9]*0$/, label)
                assert.equal(track.length, Math.ceil(samples / 2400) + 1, label)
            }
        }
    }
})

test('the cast uses the audition script while all other cues use the shared text', () => {
    const scenes = { read: 'reading', buddy_try_again: 'retry', buddy_high_five: 'celebrate' }
    for (const { id } of avatars) {
        for (const clip of clips) {
            for (const [index, lang] of ['en', 'fr'].entries()) {
                const expected = scenes[clip]
                    ? audition[id][scenes[clip]][lang]
                    : voiceLines[clip][index]
                assert.equal(voiceCaption(id, clip, lang), expected, [id, clip, lang].join('/'))
            }
        }
    }
})

test('English and French practice recordings match the Android encouragements', () => {
    for (const [index, folder] of ['values', 'values-fr'].entries()) {
        const res = new URL('../../core/core-ui/src/main/res/' + folder + '/', import.meta.url)
        const strings = ['strings.xml', 'practice_buddy.xml']
            .map(file => readFileSync(new URL(file, res), 'utf8')).join('\n')
        for (const id of clips.filter(key => /^(companion|buddy)_/.test(key))) {
            const match = strings.match(new RegExp('<string name="' + id + '">([^<]+)</string>'))
            assert(match, id)
            // The streak count is shown only on the screen.
            assert.equal(match[1].split(' %1$d')[0], voiceLines[id][index])
        }
        for (const { id: species } of avatars) {
            for (const clip of ['buddy_try_again', 'buddy_high_five']) {
                const id = clip + '_' + species
                const match = strings.match(new RegExp('<string name="' + id + '">([^<]+)</string>'))
                assert.equal(match?.[1], voiceCaption(species, clip, index ? 'fr' : 'en'), id)
            }
        }
    }
})
