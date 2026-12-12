import assert from 'node:assert/strict'
import test from 'node:test'
import { Box3, Vector3 } from 'three'
import { restore, defaults, answerGarden, gardenPrize, price } from '../src/state.js'
import { growth, lesson, finished, plantSeed, kinds, stages, stageIcons } from '../src/garden/lessons.js'
import { createPlant } from '../src/garden/plants.js'
import { createBug } from '../src/garden/bugs.js'
import { art } from '../src/garden/art.js'
import { makeRoots } from '../src/garden/diorama.js'

for (const [kind, delivery, harvest] of [
    ['sunflower', 'right', 'head'],
    ['pea', 'left', 'peas'],
    ['pumpkin', 'right', 'flower'],
    ['radish', 'left', 'pods'],
]) {
    test(kind + ' follows a complete cycle with recoverable mistakes, persistence and one gift', () => {
        let s = defaults()
        const gift = 'harvest_' + kind
        const path = ['water', 'root', 'sun', 'ladybug', 'bloom', 'pollen', delivery, 'ripen', harvest]
        assert.equal(price(s, 'keepsake', gift), Infinity)
        for (let cycle = 0; cycle < 2; cycle++) {
            s.garden.active = cycle
            assert(plantSeed(s.garden, kind))
            assert(!plantSeed(s.garden, 'pea'))
            assert.equal(path.length, finished)
            for (const [i, id] of path.entries()) {
                const p = s.garden.plots[cycle]
                const current = lesson(p)
                assert.equal(p.step, i)
                assert.ok(current.fact && current.question)
                for (const [choice, , sticker] of current.options) {
                    assert.match(art(sticker), /^<svg/)
                    if (choice === id || (kind === 'radish' && i === 6)) continue
                    const old = structuredClone(s)
                    assert(current.hint)
                    assert(!answerGarden(s, choice))
                    assert.deepEqual(s, old)
                }
                assert(!answerGarden(s, 'unknown'))
                assert.equal(s.stars, 20 + cycle * gardenPrize)
                assert(answerGarden(s, kind === 'radish' && cycle === 1 && i === 6 ? 'right' : id))
                const reloaded = restore({ ...s, day: 'last year' })
                assert.deepEqual(reloaded, s)
                s = reloaded
            }
            assert(!answerGarden(s, harvest))
            assert.equal(s.stars, 20 + gardenPrize)
            assert.deepEqual(s.owned, [gift])
        }
    })
}

test('old saves and malformed plots cannot change progress on another plot', () => {
    const invalid = { kind: '__proto__', step: 4 }
    const ok = { kind: 'pea', step: 6 }
    assert.deepEqual(restore({ stars: 20, layout: null }), defaults())
    const s = restore({ garden: { active: -1, plots: [invalid, ok, { kind: 'pea', step: 9.5 }, ok] } })
    assert.deepEqual(s.garden, { active: 0, plots: [null, ok, null] })
    assert(!plantSeed(s.garden, '__proto__'))
    assert(!answerGarden(s, 'root'))
    assert(plantSeed(s.garden, 'pumpkin'))
    assert(answerGarden(s, 'water'))
    assert.deepEqual(s.garden.plots[1], ok)
    assert.deepEqual(
        [...new Set(growth)],
        stages.map((_, i) => i),
    )
    for (const sticker of [...kinds, ...stageIcons]) assert.match(art(sticker), /^<svg/)
})
const finite = (v) => v.toArray().every(Number.isFinite)
test('each cutaway preserves a visible root and each bloom has a pollination target', () => {
    for (const kind of kinds)
        for (let i = 0; i < stages.length; i++) {
            const model = createPlant(kind, i)
            const box = new Box3().setFromObject(model)
            assert(finite(box.min) && finite(box.max) && box.max.y > 0)
            assert(box.max.x < 1.25 && box.min.x > -1.25)
            if (i === 3) assert(finite(new Vector3(...model.userData.leaf)))
            if (i === 4) {
                const [a, b] = model.userData.blooms
                assert(finite(new Vector3(...a)) && finite(new Vector3(...b)) && a[0] < b[0])
            }
            const roots = new Box3().setFromObject(makeRoots(kind, i))
            if (i === 0) assert(roots.isEmpty())
            else assert(roots.max.y > 0 && roots.min.y < 0 && roots.min.y > -0.79)
        }
})
test('field guide insects animate without moving the interaction point', () => {
    for (const id of ['bee', 'butterfly', 'aphid', 'ladybug']) {
        const { root, update } = createBug(id)
        for (const time of [0, 0.5, 1.45, 6.3]) {
            update(time)
            assert.equal(root.position.length(), 0)
            const b = new Box3().setFromObject(root)
            assert(finite(b.max) && finite(b.min))
        }
    }
})

test('non-flowering guide specimens are visible but cannot be planted as seeds in the crop lesson', () => {
    for (const id of ['fern', 'pine']) {
        const box = new Box3().setFromObject(createPlant(id, 4))
        assert(finite(box.min) && finite(box.max) && box.max.y > 1)
        assert.match(art(id), /^<svg/)
        assert(!plantSeed(defaults().garden, id))
    }
})
