import { test } from 'node:test'
import assert from 'node:assert/strict'
import { obstacles, starterFloor } from '../src/floor.js'
import { destinationsFor } from '../src/room.js'
import { canReachAll, clear, deck, gate, nearestFree, pathTo } from '../src/routes.js'

function checkWalk(floor, start, goal) {
    const points = [start, ...pathTo(floor, start, goal)]
    assert.deepEqual(points.at(-1), goal)
    const boxes = obstacles(floor)
    for (let i = 1; i < points.length; i++) {
        const [x, z] = points[i - 1],
            [u, v] = points[i]
        assert(clear(floor, points[i - 1], points[i]))
        // Independently sample each smoothed leg against the raw footprints.
        for (let step = 0; step <= 50; step++) {
            const t = step / 50
            for (const box of boxes) {
                const dx = Math.abs(x + (u - x) * t - box.x) - box.w / 2
                const dz = Math.abs(z + (v - z) * t - box.z) - box.d / 2
                assert(Math.max(dx, dz) >= 0.29999)
            }
        }
    }
    return points.slice(1)
}

test('All six pads and the garden stay connected on original, rotated and expanded layouts', () => {
    const expanded = {
        plant: { x: -4.75, z: -3.5, r: 0 },
        tv: { x: 3.5, z: -3.5, r: 0 },
        desk: { x: -0.5, z: -3.5, r: 0 },
        bed: { x: -3.75, z: 3, r: 0 },
    }
    for (const floor of [starterFloor(), {}, { books: { x: 2, z: 2.75, r: 3 } }, expanded]) {
        assert(canReachAll(floor))
        const pads = Object.values(destinationsFor(floor)).map((d) => d.target)
        pads.push([0.25, deck.front])
        for (const from of pads) {
            for (const to of pads) checkWalk(floor, from, to)
        }
    }
})

test('Clear routes go straight, blocked taps snap to the nearest safe edge', () => {
    const here = [0.64, 0.76],
        goal = [2.44, 1.4]
    assert.deepEqual(nearestFree({}, here), here)
    assert.deepEqual(pathTo({}, here, goal), [goal])
    const chair = [-0.555, -1.25],
        edge = nearestFree({}, chair)
    assert(Math.abs(edge[1] + 0.83) < 1e-6)
    assert.equal(edge[0], chair[0])
    assert.deepEqual(pathTo({}, here, chair).at(-1), edge)
    assert(clear({}, edge, edge))
})

test('A closed aisle separates clear pads. Moving the table slightly restores the route.', () => {
    // Place this cluster against the new walls to close the outer aisle.
    const corner = {
        closet: { x: -4.81, z: -2.4, r: 0 },
        bed: { x: -3.6, z: 0.88, r: 0 },
        desk: { x: -1.57, z: -3.48, r: 0 },
    }
    const { closet, desk } = destinationsFor(corner)
    const closed = { ...corner, nightstand: { x: -2.25, z: -1 } }
    for (const { target } of Object.values(destinationsFor(closed))) assert(clear(closed, target, target))
    assert.equal(canReachAll(closed), false)
    assert.deepEqual(pathTo(closed, closet.target, desk.target), [])
    const open = { ...corner, nightstand: { x: -2.25, z: -1.33 } }
    assert(canReachAll(open))
    assert(checkWalk(open, closet.target, desk.target).length > 1)
    assert.equal(canReachAll({ nightstand: { x: -0.25, z: 1.5 } }), false)
})

test('The terrace is entered and left through its gateway', () => {
    const from = [1, 0],
        seat = [0.7, deck.front - 0.75]
    assert.deepEqual(checkWalk({}, from, seat), [gate, seat])
    assert.deepEqual(checkWalk({}, seat, from), [gate, from])
    assert.deepEqual(pathTo({}, gate, seat), [seat])
    const blocked = { nightstand: { x: 0.25, z: gate[1] - 0.35 } }
    assert.equal(canReachAll(blocked), false)
    assert.deepEqual(pathTo(blocked, from, seat), [])
})
