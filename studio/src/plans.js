import {
    pieces,
    starterFloor,
    colors,
    pose,
    grid,
    edges,
    transformPoint,
    footprint,
    obstacles,
    intersects,
    withinRoom,
} from './floor.js'
import { canReachAll } from './routes.js'
import { defaultLayout, restoreLayout } from './layout.js'

const ids = Object.keys(pieces)
export const snap = (n) => Math.round(n / grid) * grid

// Keep the space in front of the screen clear, from the controller to the TV.
function clearScreen(floor, solid) {
    for (let i = 0; i <= 8; i++) {
        const [x, , z] = transformPoint(floor, 'tv', [1.34 + i * 0.17, 0, -0.59 - i * 0.23])
        if (solid.some((b) => b.id !== 'tv' && intersects({ x, z, w: 0.65, d: 0.65 }, b))) return false
    }
    return true
}
export function problem(floor) {
    const solid = obstacles(floor)
    if (!withinRoom(footprint(floor, 'rug')[0]) || solid.some((b) => !withinRoom(b)))
        return 'Keep it inside the room'
    if (solid.some((a, i) => solid.some((b, j) => i < j && a.id !== b.id && intersects(a, b))))
        return 'That spot is taken'
    if (!clearScreen(floor, solid)) return 'Keep the TV in sight'
    if (!canReachAll(floor)) return 'Leave a path for your buddy'
    return ''
}

export function placement(floor, id, changes) {
    const next = { ...floor, [id]: { ...pose(floor, id), ...changes } }
    if (!next[id].tint) delete next[id].tint
    return { floor: next, error: problem(next) }
}

// Tapping inside the floor near a wall should put the nearest edge of
// the piece there. Keep a drag's original grid offset, including the chair.
export function drop(floor, id, x, z) {
    if (withinRoom({ x, z, w: 0, d: 0 })) {
        const origin = pose(floor, id)
        const bounds = footprint(floor, id)
        const fit = (value, axis, size, lo, hi) => {
            const min = Math.max(...bounds.map((b) => lo - b[axis] + b[size] / 2))
            const max = Math.min(...bounds.map((b) => hi - b[axis] - b[size] / 2))
            const delta = value - origin[axis]
            if (delta < min) return value + Math.ceil((min - delta) / grid) * grid
            if (delta > max) return value - Math.ceil((delta - max) / grid) * grid
            return value
        }
        x = fit(x, 'x', 'w', edges.left, edges.right)
        z = fit(z, 'z', 'd', edges.back, edges.front)
    }
    return placement(floor, id, { x, z })
}

// A quarter turn beside a wall can require a small slide to stay on the floor.
// Search in increasing distance so the first fit stays close to its current place.
const offsets = []
for (let dx = -6; dx <= 6; dx++) for (let dz = -6; dz <= 6; dz++) offsets.push([dx * grid, dz * grid])
offsets.sort(([x, z], [a, b]) => x * x + z * z - a * a - b * b)
export function rotate(floor, id, turn = 1) {
    const { x, z, r } = pose(floor, id)
    for (const [dx, dz] of offsets) {
        const candidate = placement(floor, id, { x: x + dx, z: z + dz, r: (r + turn + 4) % 4 })
        if (!candidate.error) return candidate
    }
    // A long piece (especially the TV) may need an open wall on the other
    // side. Find the nearest legal position for this orientation.
    const candidates = []
    for (let a = edges.left; a <= edges.right; a += grid)
        for (let b = edges.back; b <= edges.front; b += grid) candidates.push([a, b, (a - x) ** 2 + (b - z) ** 2])
    candidates.sort((a, b) => a[2] - b[2])
    for (const [a, b] of candidates) {
        const result = placement(floor, id, { x: a, z: b, r: (r + turn + 4) % 4 })
        if (!result.error) return { ...result, relocated: true }
    }
    return { floor, error: 'Try the other way or move nearby furniture' }
}

export function readFloor(saved) {
    if (!saved || typeof saved !== 'object') return {}
    const result = {}
    for (const id of ids) {
        const piece = saved[id]
        if (!piece) continue
        const { x, z, r, tint } = piece
        if (!Number.isFinite(x) || !Number.isFinite(z) || ![0, 1, 2, 3].includes(r)) return {}
        result[id] = { x, z, r }
        if (Object.hasOwn(colors, tint)) result[id].tint = tint
    }
    return Object.keys(result).length && problem(result) ? {} : result
}

// Only untouched (or invalid) plans get the new arrangement. A single saved
// override may depend on all the other pieces staying at their old positions.
function restoreFloor(saved) {
    const floor = readFloor(saved)
    return Object.keys(floor).length ? floor : starterFloor()
}

export const rooms = 3
export const emptyPlans = () => Array(rooms).fill(null)
export function readPlans(state, saved) {
    state.floor = restoreFloor(saved.floor)
    state.plan = Number.isInteger(saved.plan) && saved.plan >= 0 && saved.plan < rooms ? saved.plan : 0
    state.plans = emptyPlans().map((_, index) => {
        const plan = saved.plans?.[index]
        return index === state.plan || !plan
            ? null
            : { floor: restoreFloor(plan.floor), layout: restoreLayout(plan.layout, state.owned) }
    })
}
export function switchPlan(state, index) {
    if (index === state.plan || !Number.isInteger(index) || index < 0 || index >= rooms) return false
    state.plans[state.plan] = { floor: state.floor, layout: state.layout }
    const plan = state.plans[index]
    state.floor = plan?.floor ?? starterFloor()
    state.layout = plan?.layout || { ...defaultLayout }
    state.plans[index] = null
    state.plan = index
    return true
}
