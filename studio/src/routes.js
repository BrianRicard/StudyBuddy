import { clearance as margin, edges, obstacles } from './floor.js'
import { destinationsFor } from './room.js'

// Plan for the buddy's center. Expanding each footprint by the same margin
// keeps straight legs, corners and room-editor validation consistent.
const room = {
    left: edges.left + margin,
    right: edges.right - margin,
    back: edges.back + margin,
    front: edges.front - margin,
}
export const gate = [0.22, edges.front - 0.4]
export const deck = { left: -0.5, right: 1, back: gate[1], front: edges.front + 1.5 }
const same = ([x, z], [u, v]) => x === u && z === v
const inside = ({ left, right, back, front }, [x, z]) => x >= left && x <= right && z >= back && z <= front
const areaFor = ([x, z]) => (z > room.front && x >= deck.left && x <= deck.right ? deck : room)

function walls(floor) {
    return obstacles(floor).map(({ x, z, w, d }) => ({
        left: x - w / 2 - margin,
        right: x + w / 2 + margin,
        back: z - d / 2 - margin,
        front: z + d / 2 + margin,
    }))
}

// Intersect the segment's x and z parameter intervals with each open box.
// Contact along the inflated border is safe. Checking whole segments avoids
// tunnelling through a corner when a frame or a waypoint is skipped.
function visible(boxes, [x, z], [u, v]) {
    const minX = Math.min(x, u),
        maxX = Math.max(x, u)
    const minZ = Math.min(z, v),
        maxZ = Math.max(z, v)
    for (const { left, right, back, front } of boxes) {
        if (maxX <= left || minX >= right || maxZ <= back || minZ >= front) continue
        if (x === u || z === v) return false
        const a = (left - x) / (u - x),
            b = (right - x) / (u - x)
        const c = (back - z) / (v - z),
            d = (front - z) / (v - z)
        if (Math.max(Math.min(a, b), Math.min(c, d)) < Math.min(Math.max(a, b), Math.max(c, d))) return false
    }
    return true
}

export function clear(floor, start, goal) {
    const shared = (inside(room, start) && inside(room, goal)) || (inside(deck, start) && inside(deck, goal))
    return shared && visible(walls(floor), start, goal)
}

// A grid through footprint edges and endpoints is small (at most 25 x 25
// here), and preserves narrow aisles regardless of how the furniture snaps.
function axes(boxes, bounds, points) {
    const xs = new Set([bounds.left, bounds.right]),
        zs = new Set([bounds.back, bounds.front])
    for (const { left, right, back, front } of boxes) {
        if (left > bounds.left && left < bounds.right) xs.add(left)
        if (right > bounds.left && right < bounds.right) xs.add(right)
        if (back > bounds.back && back < bounds.front) zs.add(back)
        if (front > bounds.back && front < bounds.front) zs.add(front)
    }
    for (const [x, z] of points) {
        xs.add(x)
        zs.add(z)
    }
    const sorted = (values) => [...values].sort((a, b) => a - b)
    return [sorted(xs), sorted(zs)]
}

function project(boxes, point) {
    const bounds = areaFor(point)
    if (inside(bounds, point) && visible(boxes, point, point)) return point
    // The nearest open point is a projection onto a side or the intersection
    // of two sides. Include the original axes if they are inside the room.
    const [x, z] = point
    const clipped = [
        Math.max(bounds.left, Math.min(bounds.right, x)),
        Math.max(bounds.back, Math.min(bounds.front, z)),
    ]
    const [xs, zs] = axes(boxes, bounds, [clipped])
    let best = null,
        distance = Infinity
    for (const u of xs) {
        for (const v of zs) {
            const d = (u - x) ** 2 + (v - z) ** 2
            if (d >= distance) continue
            const candidate = [u, v]
            if (visible(boxes, candidate, candidate)) {
                best = candidate
                distance = d
            }
        }
    }
    return best
}

export function nearestFree(floor, point) {
    return project(walls(floor), point)
}

// One breadth-first search covers all the interaction pads during a drag.
// Only axis steps are admitted here. Smoothing can then take safe diagonals.
function flood(boxes, bounds, points) {
    const [xs, zs] = axes(boxes, bounds, points)
    const width = xs.length,
        size = width * zs.length
    const cells = zs.flatMap((z) => xs.map((x) => [x, z]))
    const indices = points.map(([x, z]) => zs.indexOf(z) * width + xs.indexOf(x))
    const previous = new Int16Array(size).fill(-1)
    const queue = new Int16Array(size)
    let tail = 0
    const start = indices[0]
    previous[start] = start
    queue[tail++] = start
    function visit(from, to) {
        if (previous[to] !== -1 || !visible(boxes, cells[from], cells[to])) return
        previous[to] = from
        queue[tail++] = to
    }
    for (let head = 0; head < tail; head++) {
        const i = queue[head]
        if (i % width > 0) visit(i, i - 1)
        if (i % width < width - 1) visit(i, i + 1)
        if (i >= width) visit(i, i - width)
        if (i + width < size) visit(i, i + width)
    }
    return { cells, indices, previous }
}

function legs(boxes, bounds, start, goal) {
    if (visible(boxes, start, goal)) return [goal]
    const { cells, indices, previous } = flood(boxes, bounds, [start, goal])
    if (previous[indices[1]] < 0) return []
    const chain = []
    for (let i = indices[1]; i !== indices[0]; i = previous[i]) chain.push(cells[i])
    const route = []
    let from = start
    // The chain runs backwards. Pick the furthest visible point each time.
    while (chain.length) {
        const next = chain.findIndex((point) => visible(boxes, from, point))
        from = chain[next]
        route.push(from)
        chain.length = next
    }
    return route
}

// Waypoints exclude the starting point. An empty result means the goal is
// isolated, so the stage should stop instead of starting an interaction.
export function pathTo(floor, start, goal) {
    const boxes = walls(floor)
    const a = project(boxes, start),
        b = project(boxes, goal)
    if (!a || !b) return []
    const from = areaFor(a),
        to = areaFor(b)
    let route
    if (from === to || same(b, gate)) route = legs(boxes, from, a, b)
    else if (same(a, gate)) route = legs(boxes, to, a, b)
    else {
        if (!visible(boxes, gate, gate)) return []
        const approach = legs(boxes, from, a, [...gate])
        const exit = legs(boxes, to, gate, b)
        if (!approach.length || !exit.length) return []
        route = [...approach, ...exit]
    }
    if (route.length && a !== start && !same(route[0], a)) route.unshift(a)
    return route
}

export function canReachAll(floor) {
    const boxes = walls(floor)
    const pads = Object.values(destinationsFor(floor)).map((d) => d.target)
    if (!visible(boxes, gate, [gate[0], deck.front])) return false
    if (pads.some((p) => !inside(room, p) || !visible(boxes, p, p))) return false
    const { indices, previous } = flood(boxes, room, [gate, ...pads])
    return indices.every((i) => previous[i] !== -1)
}
