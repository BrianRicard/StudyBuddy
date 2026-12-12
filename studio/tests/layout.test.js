import { test } from 'node:test'
import assert from 'node:assert/strict'
import { defaultLayout, spots, swapItems } from '../src/layout.js'
import { createRoom, spotAnchors } from '../src/room.js'
import { defaults, restore, today } from '../src/state.js'

test('Older or broken layouts restore the original four items without changing other progress', () => {
    const state = { ...defaults(), stars: 5, rug: 'star', owned: ['star'], done: ['desk'], sound: false }
    for (const layout of [
        undefined,
        null,
        {},
        { ...defaultLayout, wardrobe: 'lamp' },
        { ...defaultLayout, nightstand: 'tree' },
    ]) {
        assert.deepEqual(restore({ ...state, day: today(), layout }), state)
    }
})
test('A swap is reversible, preserves earlier layouts and ignores unknown destinations', () => {
    const layout = swapItems(defaultLayout, 'nightstand', 'bookshelf')
    assert.equal(layout.nightstand, 'bear')
    assert.equal(layout.bookshelf, 'lamp')
    assert.equal(defaultLayout.nightstand, 'lamp')
    assert.deepEqual(swapItems(layout, 'nightstand', 'bookshelf'), defaultLayout)
    assert.equal(swapItems(layout, 'nightstand', 'floor'), layout)
    assert.equal(swapItems(layout, 'desk', 'desk'), layout)
})
test('All 24 room layouts survive reload and have usable positions on every surface', () => {
    const queue = [defaultLayout]
    const visited = new Set()
    assert.deepEqual(Object.keys(spotAnchors), spots)
    for (const layout of queue) {
        const key = JSON.stringify(layout)
        if (visited.has(key)) continue
        visited.add(key)
        const state = restore({ layout, stars: 30 })
        assert.equal(state.stars, 30)
        assert.deepEqual(state.layout, layout)
        for (const spot of spots) {
            assert(spotAnchors[spot].every(Number.isFinite))
            queue.push(swapItems(layout, spot, 'desk'))
        }
    }
    assert.equal(visited.size, 24)
})
test('The room keeps the same two mesh batches with each miniature on each surface', () => {
    const state = defaults()
    for (let n = 0; n < spots.length; n++) {
        const layout = Object.fromEntries(
            spots.map((spot, i) => [spot, defaultLayout[spots[(i + n) % spots.length]]]),
        )
        const room = createRoom({ ...state, layout })
        assert.equal(room.children.length, 2)
        for (const { geometry, material } of room.children) {
            assert(geometry.attributes.position.array.every(Number.isFinite))
            geometry.dispose()
            material.dispose()
        }
    }
})
