import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import test from 'node:test'
import { avatars } from '../src/species.js'
import { voiceLines } from '../src/voiceLines.js'
import { mouthOpening } from '../src/voiceMotion.js'

const load = (name) => JSON.parse(readFileSync(new URL('../voices/' + name + '.json', import.meta.url)))
const clips = Object.keys(voiceLines)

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
                const track = motion[id][lang][clip]
                assert.match(track, /^[0-9]*[5-9][0-9]*0$/, label)
                assert.equal(track.length, Math.ceil(samples / 2400) + 1, label)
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
    }
})
