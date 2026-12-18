import assert from 'node:assert/strict'
import test from 'node:test'
import { Box3 } from 'three'
import { frenchText } from '../src/fr.js'
import { kinds } from '../src/garden/lessons.js'
import { createPlant } from '../src/garden/plants.js'
import { changes, control, explanation, lastDay, lights, readings, result, soils, startTrial } from '../src/garden/experiment.js'

for (const kind of kinds) {
    test(kind + ' starts matched and follows the same control curve in every trial', () => {
        const trial = { ...startTrial(kind), ...control }
        const baseline = []
        for (let day = 0; day <= lastDay; day++) {
            const [a, b] = readings(trial, day)
            assert.deepEqual(a, b)
            baseline.push(a)
        }
        assert.equal(baseline[0].height, 4)
        assert.equal(result({ ...trial, day: lastDay }), 'same')
        for (const light of lights) {
            for (const water of soils) {
                const run = { ...trial, light, water }
                const count = changes(run)
                const notes = explanation(run)
                assert.equal(notes.length, count === 2 ? 3 : 1)
                for (const note of notes) assert.notEqual(frenchText(note), note)
                let previous = baseline[0]
                for (let day = 0; day <= lastDay; day++) {
                    const [a, b] = readings(run, day)
                    assert.deepEqual(a, baseline[day])
                    if (!day) assert.deepEqual(a, b)
                    assert(b.height >= previous.height && b.height <= 16)
                    assert(b.growth <= a.growth)
                    if (day === lastDay && count > 0) assert(b.growth < a.growth)
                    previous = b
                }
                // The tips still fit the two planter frames, even when curled.
                const plant = createPlant(kind, 3, previous)
                const box = new Box3().setFromObject(plant)
                assert(box.max.x < 1.25 && box.min.x > -1.25)
                assert(box.max.y > 0 && box.min.y > -0.25)
            }
        }
    })
}

test('plant stress changes visible traits, and height alone is not a health score', () => {
    const trial = { ...startTrial('sunflower'), day: lastDay }
    const [, dry] = readings(trial)
    const [, wet] = readings({ ...trial, water: 'soaked' })
    const [, burnt] = readings({ ...trial, water: 'moist', light: 'scorching' })
    const [a, shade] = readings({ ...trial, water: 'moist', light: 'shade' })
    assert.equal(result(trial), 'A')
    assert(dry.wilt > 0 && dry.height < a.height)
    assert(wet.yellow > 0 && wet.height < a.height)
    assert(burnt.burn > 0 && burnt.height < a.height)
    assert(shade.height > a.height && shade.growth < a.growth)
    assert.equal(frenchText('Very dry'), 'Très sec')
})
