import assert from 'node:assert/strict'
import test from 'node:test'
import { gardenGifts, keepsakes, keepsakeArt } from '../src/keepsakes.js'
import { defaultLayout, displayItem, restoreLayout, spots } from '../src/layout.js'
import { createRoom } from '../src/room.js'
import { equip, restore } from '../src/state.js'

test('harvest gifts unlock independently of the shop, move between surfaces and cannot duplicate', () => {
    const earned = gardenGifts.map((item) => item.id)
    assert.equal(new Set(earned).size, 4)
    for (const { id, kind } of gardenGifts) {
        assert.equal(id, 'harvest_' + kind)
        assert.match(keepsakeArt(id), /^<svg .*viewBox="0 0 80 80"/)
        assert.ok(!equip(restore({ stars: 500 }), 'keepsake', id))
        assert.ok(!keepsakes.some((item) => item.id === id))
        const placed = displayItem(defaultLayout, 'desk', id)
        assert.equal(
            restoreLayout(
                placed,
                earned.filter((other) => other !== id),
            ),
            defaultLayout,
        )
        const moved = displayItem(placed, 'nightstand', id)
        assert.equal(moved.desk, 'lamp')
        assert.equal(moved.nightstand, id)
        assert.deepEqual(restoreLayout(moved, [id]), moved)
        assert.deepEqual(restore({ layout: moved, owned: [id] }).layout, moved)
        assert.equal(restoreLayout({ ...moved, desk: id }, [id]), defaultLayout)
    }
})

test('a whole harvest fits on the shelf and all four surfaces use the existing room batches', () => {
    const layout = Object.fromEntries(spots.map((spot, index) => [spot, gardenGifts[index].id]))
    assert.deepEqual(restoreLayout(layout, Object.values(layout)), layout)
    const settings = { theme: 'sunset', wall: 'sun', rug: 'peach', plant: 'fern' }
    function vertices(placed) {
        const room = createRoom({ ...settings, layout: placed })
        assert.equal(room.children.length, 2)
        let count = 0
        for (const { geometry, material } of room.children) {
            assert.ok(geometry.attributes.position.array.every(Number.isFinite))
            count += geometry.attributes.position.count
            geometry.dispose()
            material.dispose()
        }
        return count
    }
    const full = vertices(layout)
    for (const spot of spots) assert.ok(vertices({ ...layout, [spot]: null }) < full, spot)
})
