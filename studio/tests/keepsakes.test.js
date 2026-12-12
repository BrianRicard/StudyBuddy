import test from 'node:test'
import assert from 'node:assert/strict'
import { keepsakes, keepsakeArt } from '../src/keepsakes.js'
import { defaultLayout, displayItem, restoreLayout } from '../src/layout.js'
import { createRoom, spotAnchors } from '../src/room.js'

test('each keepsake has a unique shelf icon and inventory ID', () => {
    const ids = new Set(),
        art = new Set()
    assert.equal(keepsakes.filter((item) => !item.price).length, 1)
    for (const { id, label, price, rarity } of keepsakes) {
        assert.match(id, /^mini_[a-z]+$/)
        assert.ok(label && !ids.has(id))
        assert.ok(Number.isInteger(price) && (price === 0 || (price >= 5 && price <= 40)))
        assert.ok(['common', 'rare', 'epic', 'legendary'].includes(rarity))
        ids.add(id)
        const svg = keepsakeArt(id)
        assert.match(svg, /^<svg .*viewBox="0 0 80 80"/)
        assert.match(svg, /<\/svg>$/)
        assert.ok(!art.has(svg))
        art.add(svg)
    }
    for (const id of ['__proto__', 'unknown', '']) assert.equal(keepsakeArt(id), '')
})

test('the shelf retains earned toys across moves and restores only available decorations', () => {
    for (const { id, price } of keepsakes) {
        const layout = displayItem(defaultLayout, 'desk', id)
        assert.deepEqual(restoreLayout(layout), price ? defaultLayout : layout)
        const moved = displayItem(layout, 'nightstand', id)
        assert.equal(moved.desk, defaultLayout.nightstand)
        assert.equal(moved.nightstand, id)
        assert.deepEqual(restoreLayout(moved, [id]), moved)
    }
})

// Baking the same room with one extra toy inserts one contiguous range in
// each affected batch. Measure those actual vertices after room rotation.
function positions(layout) {
    const room = createRoom({ layout, theme: 'sunset', wall: 'sun', rug: 'peach', plant: 'fern' })
    return room.children.map(({ geometry, material }) => {
        const points = geometry.attributes.position.array
        geometry.dispose()
        material.dispose()
        return points
    })
}

test('all miniatures sit on the surface within its 0.72-wide footprint and reuse room draw calls', () => {
    const empty = positions({})
    const [x, anchor, z] = spotAnchors.wardrobe
    const base = anchor - 1.04
    for (const { id } of keepsakes) {
        const batches = positions({ wardrobe: id })
        assert.equal(batches.length, empty.length, id)
        let top = -Infinity,
            bottom = Infinity,
            width = 0
        for (const [index, points] of batches.entries()) {
            const original = empty[index]
            const extra = points.length - original.length
            if (!extra) continue
            const start = points.findIndex((value, i) => value !== original[i])
            const offset = start - (start % 3)
            for (let j = offset; j < offset + extra; j += 3) {
                const y = points[j + 1] - base
                bottom = Math.min(bottom, y)
                top = Math.max(top, y)
                width = Math.max(width, 2 * Math.hypot(points[j] - x, points[j + 2] - z))
            }
        }
        assert.ok(Math.abs(bottom) < 0.001, id)
        assert.ok(top >= 0.85 && top <= 0.92, id)
        assert.ok(width <= 0.72, id)
    }
})
