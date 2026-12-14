import { test } from 'node:test'
import assert from 'node:assert/strict'
import { defaults, restore, equip, price } from '../src/state.js'
import { edges, grid, pieces, pose, transformPoint, footprint, withinRoom } from '../src/floor.js'
import { drop, rotate, placement, readFloor, switchPlan, problem } from '../src/plans.js'
import { displayItem } from '../src/layout.js'
import { canReachAll, gate } from '../src/routes.js'

test('The original furniture fits. All eight pieces can turn and stay reachable', () => {
    assert.equal(problem({}), '')
    for (const id of Object.keys(pieces)) {
        const left = rotate({}, id)
        const result = left.error ? rotate({}, id, -1) : left
        assert.equal(result.error, '', id)
        assert.equal(canReachAll(result.floor), true)
        const r = pose(result.floor, id).r
        assert([1, 3].includes(r))
        assert.equal(footprint(result.floor, id)[0].w, pieces[id].d)
        assert.deepEqual(readFloor(result.floor), result.floor)
    }
})
test('A drag must not block furniture, the TV, an activity or the deck', () => {
    for (const [x, z] of [
        [-3, 2],
        [2, -1.6],
        gate,
        [edges.left, 0],
        [0.33, -1.08],
    ]) {
        const result = placement({}, 'nightstand', { x, z })
        assert(result.error, [x, z].join())
        assert.deepEqual(readFloor(result.floor), {})
    }
    assert.equal(placement({}, 'rug', { x: -1, z: 0.8 }).error, '')
})
test('The expanded floor offers room in both directions without moving the other furniture', () => {
    // The old grid allowed only 58 plant positions, 46 bed, 30 desk and 14 TV.
    for (const [id, minimum] of Object.entries({ plant: 175, bed: 110, desk: 50, tv: 45 })) {
        const xs = new Set(), zs = new Set()
        let count = 0
        for (let x = edges.left; x <= edges.right; x += grid) {
            for (let z = edges.back; z <= edges.front; z += grid) {
                if (placement({}, id, { x, z }).error) continue
                xs.add(x)
                zs.add(z)
                count++
            }
        }
        assert(count >= minimum, id + ' has ' + count + ' positions')
        assert(xs.size >= 8 && zs.size >= 8, id)
    }
})

test('Edge taps fit the plant into all four corners and include the chair on rotated desk drops', () => {
    for (const x of [edges.left, edges.right]) {
        for (const z of [edges.back, edges.front]) {
            const { floor, error } = drop({}, 'plant', x, z)
            assert.equal(error, '')
            assert(Math.abs(floor.plant.x - x) < 1 && Math.abs(floor.plant.z - z) < 1)
            assert(canReachAll(floor))
            assert.deepEqual(readFloor(floor), floor)
        }
    }
    const desk = drop({ desk: { ...pose({}, 'desk'), r: 1 } }, 'desk', edges.right, 0)
    assert(footprint(desk.floor, 'desk').every(withinRoom))
    assert.equal(drop({}, 'plant', edges.left - grid, 0).error, 'Keep it inside the room')
    assert.equal(drop({}, 'plant', -3, 2).error, 'That spot is taken')
    assert.equal(drop({}, 'plant', ...gate).error, 'Leave a path for your buddy')
})

test('Moving a surface transforms the miniatures around its center, even after a quarter turn', () => {
    const floor = { desk: { x: 1, z: 2, r: 1 } }
    const p = transformPoint(floor, 'desk', [pieces.desk.x + 1, 1.5, pieces.desk.z])
    assert.deepEqual(p, [1, 1.5, 1])
})
test('Three plans have independent furniture, colour and miniatures but shared purchases', () => {
    const s = defaults()
    const bed = rotate({}, 'bed').floor
    s.floor = placement(bed, 'bed', { tint: '#a184ef' }).floor
    assert.equal(equip(s, 'keepsake', 'mini_tree'), true)
    s.layout = displayItem(s.layout, 'desk', 'mini_tree')
    assert.equal(s.stars, 10)
    assert(switchPlan(s, 1))
    assert.deepEqual(s.floor, {})
    assert.equal(s.layout.desk, 'sprout')
    assert.equal(price(s, 'keepsake', 'mini_tree'), 0)
    s.floor = rotate({}, 'desk').floor
    assert(switchPlan(s, 2))
    const restored = restore(JSON.parse(JSON.stringify(s)))
    assert.equal(restored.plan, 2)
    assert(switchPlan(restored, 0))
    assert.equal(restored.layout.desk, 'mini_tree')
    assert.equal(restored.floor.bed.tint, '#a184ef')
    assert(switchPlan(restored, 1))
    assert.equal(restored.floor.desk.r, 1)
    assert.equal(restored.stars, 10)
})
test('Old and damaged editor saves fall back without discarding other progress', () => {
    const state = restore({
        stars: 72,
        plan: 19,
        owned: ['mini_egg'],
        layout: { ...defaults().layout, desk: 'mini_moon' },
        floor: { desk: { x: 0, z: 0, r: -1 } },
        plans: [null, { floor: { tv: { x: 1, z: Infinity, r: 2 } } }],
    })
    assert.deepEqual(state.floor, {})
    assert.equal(state.plan, 0)
    assert.equal(state.layout.desk, 'sprout')
    assert.equal(state.stars, 72)
    assert.equal(
        restore({ floor: { rug: { x: 0, z: 0.5, r: 1, tint: 'invalid' } } }).floor.rug.tint,
        undefined,
    )
    assert(switchPlan(state, 1))
    assert.deepEqual(state.floor, {})
    assert.equal(switchPlan(state, 3), false)
})
