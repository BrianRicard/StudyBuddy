// Dimensions in scene units. r counts right-handed quarter turns about +Y.
// Keep the original authored coordinates so old saves and rigs need no conversion.
export const pieces = {
    bed: { label: 'Bed', x: -2.6, z: 1.63, w: 3.4, d: 2.25 },
    desk: { label: 'Desk', x: -0.57, z: -2.73, w: 2.74, d: 1.3 },
    tv: { label: 'TV', x: 2.7, z: -2.968, w: 2.7, d: 1.04 },
    closet: { label: 'Closet', x: -3.81, z: -1.65, w: 1.25, d: 2.04 },
    nightstand: { label: 'Bedside table', x: -3.86, z: -0.075, w: 1, d: 0.86 },
    books: { label: 'Bookcase', x: 3.768, z: 1.502, w: 1.04, d: 2.28 },
    plant: { label: 'Plant', x: 3.789, z: -0.787, w: 1.22, d: 1.22 },
    rug: { label: 'Rug', x: 0.86, z: 0.94, w: 3.72, d: 3.13 },
}
// The editor, room shell and navigation all share these half extents.
export const halfWidth = 5.5
export const halfDepth = 4.25
export const edges = { left: -halfWidth, right: halfWidth, back: -halfDepth, front: halfDepth }
export const clearance = 0.3
// Offsets from the original walls shared by the shell, deck and starter furniture.
export const sideOffset = halfWidth - 4.5
export const deckOffset = halfDepth - 3.5
export const grid = 0.25
// These are ordinary editor placements. Keeping the mesh pivots above unchanged
// also keeps older layouts that only saved the pieces a child moved intact.
const shifted = (id, dx, dz) => ({ x: pieces[id].x + dx, z: pieces[id].z + dz, r: 0 })
const starter = {
    bed: shifted('bed', -sideOffset, 0),
    desk: shifted('desk', 0, -deckOffset),
    tv: shifted('tv', 0, -deckOffset),
    closet: shifted('closet', -sideOffset, 0),
    nightstand: shifted('nightstand', -sideOffset, 0),
    books: shifted('books', sideOffset, 0),
    // One grid square of clearance for the bonsai canopy.
    plant: shifted('plant', sideOffset - grid, 0),
}

export function starterFloor() {
    return Object.fromEntries(Object.entries(starter).map(([id, p]) => [id, { ...p }]))
}

export function isStarterFloor(floor) {
    return Object.keys(pieces).every((id) => {
        const { x, z, r, tint } = pose(floor, id)
        const initial = starter[id] ?? pieces[id]
        return x === initial.x && z === initial.z && !r && !tint
    })
}

export const colors = {
    '#f78592': 'Strawberry',
    '#f8bd54': 'Honey',
    '#50c7ab': 'Mint',
    '#63b3ed': 'Sky',
    '#a184ef': 'Lilac',
}
export const yaw = (floor, id) => ((floor?.[id]?.r ?? 0) * Math.PI) / 2
export function pose(floor, id) {
    const original = pieces[id]
    const p = floor?.[id]
    return {
        x: p?.x ?? original.x,
        z: p?.z ?? original.z,
        r: p?.r ?? 0,
        ...(p?.tint ? { tint: p.tint } : {}),
    }
}

export function transformPoint(floor, id, [x, y, z]) {
    if (!floor?.[id]) return [x, y, z]
    const p = pose(floor, id)
    const u = x - pieces[id].x,
        v = z - pieces[id].z
    const [dx, dz] = [
        [u, v],
        [v, -u],
        [-u, -v],
        [-v, u],
    ][p.r]
    return [p.x + dx, y, p.z + dz]
}
export function footprint(floor, id) {
    const { x, z, r } = pose(floor, id)
    const { w, d } = pieces[id]
    const rectangles = [{ id, x, z, w: r % 2 ? d : w, d: r % 2 ? w : d }]
    // The chair leaves space to walk beside the desk on both sides.
    if (id === 'desk') {
        const [cx, , cz] = transformPoint(floor, id, [-0.555, 0, -1.64])
        rectangles.push({ id, x: cx, z: cz, w: 1.02, d: 1.02 })
    }
    return rectangles
}
export function obstacles(floor) {
    return Object.keys(pieces)
        .filter((id) => id !== 'rug')
        .flatMap((id) => footprint(floor, id))
}
export function withinRoom({ x, z, w, d }) {
    return (
        x - w / 2 >= edges.left - 1e-6 &&
        x + w / 2 <= edges.right + 1e-6 &&
        z - d / 2 >= edges.back - 1e-6 &&
        z + d / 2 <= edges.front + 1e-6
    )
}
export const intersects = (a, b) =>
    Math.abs(a.x - b.x) < (a.w + b.w) / 2 - 1e-6 && Math.abs(a.z - b.z) < (a.d + b.d) / 2 - 1e-6
