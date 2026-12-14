import { test } from 'node:test'
import assert from 'node:assert/strict'
import { defaults, restore, equip, price } from '../src/state.js'
import { edges, grid, pieces, pose, starterFloor, isStarterFloor, transformPoint, footprint, withinRoom } from '../src/floor.js'
import { drop, rotate, placement, readFloor, switchPlan, problem } from '../src/plans.js'
import { displayItem } from '../src/layout.js'
import { canReachAll, gate } from '../src/routes.js'

test('New and untouched layouts follow the expanded walls and keep the rug in place', () => {
    const floor = defaults().floor
    assert(isStarterFloor(floor))
    assert.equal(problem(floor), '')
    assert.deepEqual(pose(floor, 'rug'), pose({}, 'rug'))
    for (const id of ['bed', 'nightstand', 'closet', 'desk', 'tv', 'books', 'plant']) {
        const [{ x, z, w, d }] = footprint(floor, id)
        const gap = ['desk', 'tv'].includes(id) ? z - d / 2 - edges.back
            : ['books', 'plant'].includes(id) ? edges.right - x - w / 2 : x - w / 2 - edges.left
        assert(gap >= 0 && gap <= 0.4, id + ' is too far from its wall')
    }
    assert(!isStarterFloor(placement(floor, 'bed', { tint: '#a184ef' }).floor))
    const state = restore({ floor: {}, plans: [null, { floor: {} }] })
    const beds = new Set()
    for (const index of [0, 1, 2]) {
        switchPlan(state, index)
        assert.deepEqual(state.floor, floor)
        beds.add(state.floor.bed)
    }
    assert.equal(beds.size, 3)
})

test('Sparse custom plans keep the old pivots even where new wall furniture would overlap', () => {
    const custom = { nightstand: { x: -5, z: -3, r: 0, tint: '#a184ef' } }
    assert.equal(problem(custom), '')
    assert.equal(problem({ ...starterFloor(), ...custom }), 'That spot is taken')
    const rotated = rotate({}, 'desk').floor
    const state = restore({ floor: custom, plans: [null, { floor: rotated }, { floor: {} }] })
    assert.deepEqual(state.floor, custom)
    assert.deepEqual(pose(state.floor, 'bed'), pose({}, 'bed'))
    assert(!isStarterFloor(state.floor))
    switchPlan(state, 1)
    assert.deepEqual(state.floor, rotated)
    switchPlan(state, 2)
    assert(isStarterFloor(state.floor))
    const saved = restore(JSON.parse(JSON.stringify(state)))
    switchPlan(saved, 0)
    assert.deepEqual(saved.floor, custom)
    switchPlan(saved, 1)
    assert.deepEqual(saved.floor, rotated)
})

test('All eight pieces can turn and stay reachable in both the starter and legacy layouts', () => {
    for (const floor of [starterFloor(), {}]) {
        assert.equal(problem(floor), '')
        for (const id of Object.keys(pieces)) {
            const left = rotate(floor, id)
            const result = left.error ? rotate(floor, id, -1) : left
            assert.equal(result.error, '', id)
            assert.equal(canReachAll(result.floor), true)
            const r = pose(result.floor, id).r
            assert([1, 3].includes(r))
            assert.equal(footprint(result.floor, id)[0].w, pieces[id].d)
            assert.deepEqual(readFloor(result.floor), result.floor)
        }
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
    // Before moving the furniture back to the walls, the expanded grid had
    // 184 plant positions, 116 for the bed, 56 for the desk and 50 for the TV.
    const floor = starterFloor()
    for (const [id, minimum] of Object.entries({ plant: 400, bed: 180, desk: 175, tv: 160 })) {
        const xs = new Set(), zs = new Set()
        let count = 0
        for (let x = edges.left; x <= edges.right; x += grid) {
            for (let z = edges.back; z <= edges.front; z += grid) {
                if (placement(floor, id, { x, z }).error) continue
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
            const { floor, error } = drop(starterFloor(), 'plant', x, z)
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
    assert.deepEqual(s.floor, starterFloor())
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
    assert.deepEqual(state.floor, starterFloor())
    assert.equal(state.plan, 0)
    assert.equal(state.layout.desk, 'sprout')
    assert.equal(state.stars, 72)
    assert.equal(
        restore({ floor: { rug: { x: 0, z: 0.5, r: 1, tint: 'invalid' } } }).floor.rug.tint,
        undefined,
    )
    assert(switchPlan(state, 1))
    assert.deepEqual(state.floor, starterFloor())
    assert.equal(switchPlan(state, 3), false)
})
