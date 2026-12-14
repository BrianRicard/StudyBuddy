import * as T from 'three'
import { buildKeepsake } from './keepsakes.js'
import { clearance, deckOffset, halfDepth, halfWidth, intersects, obstacles, pieces, pose, transformPoint, withinRoom, yaw } from './floor.js'
import { defaultLayout } from './layout.js'
import { RoundedBoxGeometry } from 'three/addons/geometries/RoundedBoxGeometry.js'
import { mergeGeometries } from 'three/addons/utils/BufferGeometryUtils.js'

// Each origin is the center of a clear surface at its finished height.
// The miniatures share a 0.72-wide footprint, including the lamp pull.
const surfaces = {
    nightstand: [-3.86, 0.92, -0.075],
    desk: [-1.468, 1.176, -2.61],
    bookshelf: [3.765, 1.3905, 2.116],
    wardrobe: [-3.59, 2.665, -2.18],
}
export const spotAnchors = Object.fromEntries(
    Object.entries(surfaces).map(([spot, [x, y, z]]) => [spot, [x, y + 1.04, z]]),
)
// Move the walls with their paint, art and animated window, leaving saved furniture in place.
const sideOffset = halfWidth - 4.5
export const windowView = { x: -0.62, y: 2.5, z: -3.27 - deckOffset, width: 2.76, height: 1.95 }

// A miniature cutaway. Only furniture interaction points enter the walkable space.
export const destinations = {
    // Keep the reading pin near the foot of the bed, clear of the open book.
    bed: { label: 'Reading', anchor: [-1.32, 1.72, 1.36], target: [-0.29, 1.55] },
    closet: { label: 'Dress up', anchor: spotAnchors.wardrobe, target: [-2.45, -1.05] },
    desk: { label: 'Math', anchor: [-0.32, 1.83, -2.72], target: [0.33, -1.08] },
    tv: { label: 'Games', anchor: [2.64, 2.24, -2.94], target: [1.34, -0.59] },
    plant: { label: 'Decorate', anchor: [4.43, 1.24, -0.86], target: [2.55, -0.27] },
    books: { label: 'Spelling', anchor: spotAnchors.bookshelf, target: [2.44, 1.4] },
}

const supports = { nightstand: 'nightstand', desk: 'desk', bookshelf: 'books', wardrobe: 'closet' }

export function anchorsFor(floor) {
    return Object.fromEntries(
        Object.entries(spotAnchors).map(([spot, point]) => [
            spot,
            transformPoint(floor, supports[spot], point),
        ]),
    )
}

// The round pot can be visited from any side. Keep the original approach
// when it is clear, then try the other sides for a corner or wall placement.
function plantApproach(floor, preferred) {
    const solid = obstacles(floor)
    const free = ([x, z]) => {
        const pad = { x, z, w: 2 * clearance, d: 2 * clearance }
        return withinRoom(pad) && !solid.some((b) => intersects(pad, b))
    }
    if (free(preferred)) return preferred
    const { x, z } = pose(floor, 'plant')
    const sides = [[x, z + 1], [x + 1, z], [x - 1, z], [x, z - 1]]
    // A fully enclosed pot still fails the normal access check.
    return sides.find(free) ?? preferred
}

export function destinationsFor(floor) {
    return Object.fromEntries(
        Object.entries(destinations).map(([id, { label, anchor, target }]) => {
            const [x, , z] = transformPoint(floor, id, [target[0], 0, target[1]])
            const point = id === 'plant' ? plantApproach(floor, [x, z]) : [x, z]
            return [id, { label, anchor: transformPoint(floor, id, anchor), target: point }]
        }),
    )
}

const palettes = {
    sunset: ['#ffe4ba', '#ffcfb3', '#ffc58e', '#e9956c', '#ff8e76', '#ffce70', '#88d9f4', '#f8a181'],
    ocean: ['#c3f0ec', '#a8e0e9', '#e9dabc', '#b19583', '#39b9bd', '#ffce7d', '#59c6ed', '#58a9bb'],
    galaxy: ['#8b8acd', '#6464ae', '#a8a1cd', '#645498', '#9968de', '#ffc471', '#383574', '#6250a6'],
}
const cream = '#fff4df',
    ink = '#463552',
    gold = '#ffbd36',
    leaf = '#34af88'
const bookColors = ['#ff806d', '#ffd061', '#74cdc5', '#9386db', '#fa9dab']
const tau = Math.PI * 2

export function bedColor(theme, style, tint) {
    if (tint) return tint
    if (style === 'cloudBed') return '#7dd5ff'
    if (style === 'starBed') return '#7355cf'
    return theme === 'sunset' ? '#57c8bd' : palettes[theme][4]
}

// Bake the small pieces together to keep the room to a handful of draw calls.
export function createRoom({
    theme,
    rug,
    plant,
    wall,
    layout = defaultLayout,
    deskStyle,
    bedStyle,
    tvStyle,
    expansion,
    floor = {},
    hideRoof = false,
}) {
    const [left, back, plank, trim, accent, light, sky, edge] = palettes[theme]
    const root = new T.Group()
    const groups = [[], [], []]
    // Bake the same rigid transform into the item and its tabletop display.
    const transforms = new Map()
    for (const [id, original] of Object.entries(pieces)) {
        const { x, z, r } = pose(floor, id)
        if (!r && x === original.x && z === original.z) continue
        const matrix = new T.Matrix4().makeRotationY(yaw(floor, id))
        matrix.setPosition(...transformPoint(floor, id, [0, 0, 0]))
        transforms.set(id, matrix)
    }
    if ([...transforms.keys()].some((id) => id !== 'rug')) root.userData.obstacles = obstacles(floor)
    transforms.set('leftWall', new T.Matrix4().makeTranslation(-sideOffset, 0, 0))
    transforms.set('backWall', new T.Matrix4().makeTranslation(0, 0, -deckOffset))
    transforms.set('terrace', new T.Matrix4().makeTranslation(0, 0, deckOffset))
    let piece = null
    // Close-ups look in through the open side of the room. Store nearer objects
    // last so the camera can look past them with one draw range per material.
    const interior = 0,
        consoleBody = 1,
        screenFace = 2,
        foreground = 3
    let section = interior
    const shapes = new Map()
    function geom(id, make) {
        if (!shapes.has(id)) {
            const src = make()
            const g = src.index ? src.toNonIndexed() : src
            g.deleteAttribute('uv')
            shapes.set(id, g)
            if (g !== src) src.dispose()
        }
        return shapes.get(id)
    }
    function add(g, c, x, y, z, rx = 0, ry = 0, rz = 0, scale = [1, 1, 1], mode = 0) {
        if (hideRoof && (piece === 'leftWall' || piece === 'backWall')) return
        const a = g.clone()
        a.scale(...scale)
            .rotateX(rx)
            .rotateY(ry)
            .rotateZ(rz)
            .translate(x, y, z)
        const color = new T.Color(c)
        const count = a.getAttribute('position').count
        const colors = new Float32Array(count * 3)
        for (let i = 0; i < count; i++) color.toArray(colors, i * 3)
        a.setAttribute('color', new T.BufferAttribute(colors, 3))
        // Three.js shares userData when cloning a BufferGeometry. The same sphere
        // template appears in multiple zones, so each copy needs its own tag.
        a.userData = { section, piece }
        groups[mode].push(a)
    }
    // Keep the high-resolution silhouettes on large pieces. The rounded
    // corners of a book spine take less than a pixel on a tablet.
    function box(c, x, y, z, w, h, d, r = 0.045, rx = 0, ry = 0, rz = 0, mode = 0) {
        const g = geom([w, h, d, r].join('/'), () =>
            r > 0.008 ? new RoundedBoxGeometry(w, h, d, r < 0.08 ? 1 : 2, r) : new T.BoxGeometry(w, h, d),
        )
        add(g, c, x, y, z, rx, ry, rz, [1, 1, 1], mode)
    }
    function ball(c, x, y, z, w, h = w, d = w, rz = 0, ry = 0, mode = 0) {
        const small = Math.max(w, h, d) < 0.25
        add(
            geom(small ? 'bead' : 'ball', () => new T.SphereGeometry(1, small ? 10 : 16, small ? 8 : 12)),
            c,
            x,
            y,
            z,
            0,
            ry,
            rz,
            [w, h, d],
            mode,
        )
    }
    function cyl(c, x, y, z, r, h, b = r, rx = 0, rz = 0, mode = 0) {
        const sides = Math.max(r, b) < 0.2 ? 16 : 28
        add(
            geom('c' + sides + '/' + b / r, () => new T.CylinderGeometry(1, b / r, 1, sides)),
            c,
            x,
            y,
            z,
            rx,
            0,
            rz,
            [r, h, r],
            mode,
        )
    }
    function star(x, y, z, r, c = light, ry = 0) {
        const g = geom('star', () => {
            const s = new T.Shape()
            for (let i = 0; i < 10; i++) {
                const a = (i * tau) / 10,
                    m = i % 2 ? 0.53 : 1
                s[i === 0 ? 'moveTo' : 'lineTo'](Math.sin(a) * m, Math.cos(a) * m)
            }
            s.closePath()
            return new T.ExtrudeGeometry(s, {
                depth: 0.1,
                bevelSegments: 2,
                bevelThickness: 0.035,
                bevelSize: 0.04,
            })
        })
        add(g, c, x, y, z, 0, ry, 0, [r, r, r], 2)
    }
    function book(x, y, z, i, side = false, sz = 1) {
        const h = (0.31 + ((0.11 * (i + 1)) % 0.24)) * sz
        const w = 0.13 * sz
        box(bookColors[i % 5], x, y + h / 2, z, side ? 0.35 : w, h, side ? w : 0.35, 0.02)
        box(
            cream,
            x + (side ? 0.18 : 0),
            y + h * 0.72,
            z + (side ? 0 : 0.18),
            side ? 0.012 : w * 0.75,
            0.035,
            side ? w * 0.75 : 0.012,
            0.005,
        )
    }
    function pot(x, y, z, s = 1, kind = 'fern', tint = cream) {
        cyl(tint, x, y + 0.22 * s, z, 0.35 * s, 0.44 * s, 0.27 * s)
        cyl(accent, x, y + 0.435 * s, z, 0.38 * s, 0.12 * s)
        cyl('#965e52', x, y + 0.5 * s, z, 0.32 * s, 0.04 * s)
        for (const dx of [-1, 1])
            ball(ink, x + 0.11 * s * dx, y + 0.25 * s, z + 0.3 * s, 0.032 * s, 0.04 * s, 0.028 * s)
        if (kind === 'bonsai') {
            cyl('#92634e', x, y + 0.88 * s, z, 0.08 * s, 0.84 * s, 0.12 * s, 0, -0.15)
            for (const [dx, dy, dz] of [
                [0.3, 1, 0],
                [-0.3, 1.2, -0.1],
                [0.08, 1.55, 0],
            ]) {
                ball(leaf, x + dx * s, y + dy * s, z + dz * s, 0.5 * s, 0.29 * s, 0.4 * s)
                ball('#86d676', x + dx * s, y + (dy + 0.12) * s, z + dz * s, 0.42 * s, 0.21 * s, 0.37 * s)
            }
        } else
            for (let i = 0; i < 9; i++) {
                const a = (tau * i) / 9,
                    rad = (i % 2 ? 0.31 : 0.17) * s
                const u = x + Math.cos(a) * rad,
                    w = z + Math.sin(a) * rad,
                    h = y + (i % 2 ? 0.81 : 1.03) * s
                ball(
                    ['#268974', '#80d471', leaf][i % 3],
                    u,
                    h,
                    w,
                    0.16 * s,
                    0.51 * s,
                    0.12 * s,
                    -0.7 * Math.cos(a),
                    a,
                )
                if (kind === 'flowers' && i % 2 === 0) {
                    for (let j = 0; j < 5; j++)
                        ball(
                            i % 4 ? '#ff759c' : '#fff8c2',
                            u + 0.13 * s * Math.cos((j * tau) / 5),
                            h + 0.46 * s + 0.13 * s * Math.sin((j * tau) / 5),
                            w,
                            0.105 * s,
                        )
                    ball(gold, u, h + 0.46 * s, w + 0.08 * s, 0.09 * s)
                }
            }
    }
    // Floating oak foundation, tongue-and-groove floor and painted skirting.
    const w = 2 * halfWidth, d = 2 * halfDepth
    box(trim, 0, -0.27, 0, w + 0.34, 0.57, d + 0.54, 0.18)
    box(edge, 0, -0.44, 0, w + 0.19, 0.34, d + 0.39, 0.15)
    const planks = Math.round((d + 0.2) / 0.6)
    const pitch = (d + 0.2) / planks
    for (let i = 0; i < planks; i++) {
        const z = (i + 0.5 - planks / 2) * pitch
        const cut = -3 + ((i * 2.3) % 6)
        for (const [l, r] of [
            [-halfWidth, cut],
            [cut, halfWidth],
        ])
            box(
                new T.Color(plank).multiplyScalar(1 - 0.028 * ((i + (l === -halfWidth ? 1 : 2)) % 4)),
                (l + r) / 2,
                -0.042,
                z,
                r - l - 0.009,
                0.16,
                pitch - 0.008,
                0.025,
            )
    }
    piece = 'leftWall'
    box(left, -4.54, 1.91, 0, 0.24, 3.92, d + 0.53, 0.09)
    box(edge, -4.54, 3.89, 0, 0.32, 0.18, d + 0.57)
    box(edge, -4.54, 1.89, halfDepth + 0.16, 0.32, 3.94, 0.2)
    box(cream, -4.39, 0.18, 0, 0.1, 0.27, d + 0.31)
    piece = 'backWall'
    box(back, 0, 1.91, -3.64, w + 0.34, 3.92, 0.24, 0.09)
    box(edge, 0, 3.89, -3.64, w + 0.33, 0.18, 0.32)
    box(edge, halfWidth + 0.06, 1.89, -3.64, 0.2, 3.94, 0.32)
    box(cream, 0, 0.18, -3.49, w + 0.1, 0.27, 0.1)
    // Static frame and curtains. The sky animates independently of these batches.
    const { x: wx, y: wy, width, height } = windowView
    box(cream, wx, 2.49, -3.45, 2.98, 2.16, 0.21, 0.08)
    box(sky, wx, wy, -3.315, width, height, 0.06, 0.025, 0, 0, 0, 2)
    box(cream, wx, 2.5, -3.16, 0.083, 2.07, 0.08)
    box(cream, wx, 2.51, -3.16, 2.79, 0.08, 0.08)
    box(cream, wx, 1.48, -3.23, 3.18, 0.13, 0.55)
    box(trim, wx, 3.6, -3.18, 3.64, 0.075, 0.075)
    for (const s of [-1, 1]) {
        ball(gold, wx + s * 1.83, 3.6, -3.18, 0.087)
        for (let i = 0; i < 3; i++) {
            const x = wx + s * (1.27 + i * 0.16)
            box(i === 1 ? accent : edge, x, 2.93, -3.085, 0.2, 1.48, 0.235, 0.085, 0, 0, s * 0.19)
            box(i === 1 ? accent : edge, x + 0.075 * s, 1.88, -3.085, 0.215, 0.7, 0.22, 0.09, 0, 0, -s * 0.23)
        }
        box(light, wx + 1.55 * s, 2.23, -3.035, 0.54, 0.15, 0.27)
    }
    piece = 'closet'
    // Double-door wardrobe, tiny brass hardware, basket and a row of books.
    box(floor.closet?.tint ?? trim, -3.81, 1.32, -1.65, 1.11, 2.51, 1.91, 0.105)
    box(edge, -3.8, 2.58, -1.65, 1.24, 0.17, 2.03, 0.08)
    for (const s of [-1, 1]) {
        box(cream, -3.228, 1.37, -1.65 + s * 0.45, 0.13, 2.15, 0.865, 0.06)
        box(
            floor.closet?.tint ?? (theme === 'sunset' ? '#baabf7' : light),
            -3.154,
            1.56,
            -1.65 + s * 0.45,
            0.036,
            1.5,
            0.67,
            0.016,
        )
        ball(gold, -3.07, 1.35, -1.65 + s * 0.13, 0.087)
    }
    // A painted mirror and brass stars on the reverse make the wardrobe
    // useful as a room divider when it is turned away from the wall.
    box(cream, -4.367, 1.34, -1.65, 0.024, 2.12, 1.59, 0.011)
    box('#8bcfe9', -4.385, 1.34, -1.65, 0.021, 1.94, 1.41, 0.01)
    for (const side of [-1, 1]) {
        box('#c8f7ff', -4.4, 1.39 + side * 0.137, -1.65, 0.012, side < 0 ? 0.179 : 0.065, 1.19, 0.006, -0.66)
        star(-4.399, 1.34 + side * 0.7, -1.65 + side * 0.46, 0.129, gold, -Math.PI / 2)
    }
    for (let i = 0; i < 4; i++) book(-3.68, 2.66, -1.65 + i * 0.14, i, true)
    piece = 'bed'
    // Every bed keeps the same pillow and seat heights for the reading pose.
    const cloud = bedStyle === 'cloudBed'
    const castle = bedStyle === 'starBed'
    const frame = cloud ? cream : castle ? '#a586e2' : trim
    for (const x of [-4.04, -1.21])
        for (const z of [0.73, 2.54]) cyl(castle ? gold : frame, x, 0.28, z, 0.11, 0.48)
    box(frame, -2.6, 0.49, 1.63, 3.33, 0.34, 2.18, 0.1)
    box(frame, -4.183, cloud ? 0.77 : 0.95, 1.63, 0.2, cloud ? 1.25 : 1.57, 2.23, 0.09)
    for (const z of [0.745, 2.515]) box(frame, -4.284, 0.86, z, 0.022, 1.39, 0.116, 0.01)
    if (!cloud) {
        box(cream, -4.285, 0.971, 1.63, 0.006, 0.982, 1.414, 0)
        box(bedColor(theme, bedStyle, floor.bed?.tint), -4.29, 0.971, 1.63, 0.005, 0.819, 1.254, 0)
        add(shapes.get('star'), gold, -4.294, 0.974, 1.63, 0, -Math.PI / 2, 0, [0.284, 0.284, 0.035], 2)
    }
    box(cream, -2.54, 0.75, 1.63, 3.22, 0.45, 2.12, 0.16)
    box(bedColor(theme, bedStyle, floor.bed?.tint), -2.07, 0.92, 1.63, 2.3, 0.45, 2.205, 0.19)
    box(cream, -3.055, 1.07, 1.63, 0.395, 0.25, 2.23, 0.115)
    box(castle ? '#ffe09a' : '#b9e5ff', -3.652, 1.12, 1.63, 0.72, 0.389, 1.66, 0.17, 0, 0, -0.18)
    if (cloud) {
        for (const i of [-1, 0, 1]) {
            ball(cream, -4.18, i ? 1.26 : 1.38, 1.63 + i * 0.68, 0.18, 0.47, 0.46)
            for (let j = 0; j < 3; j++)
                ball(
                    cream,
                    -2.59 + 1.12 * i + 0.28 * (j - 1),
                    j === 1 ? 0.6 : 0.53,
                    2.7,
                    0.21,
                    j === 1 ? 0.2 : 0.14,
                    0.092,
                )
        }
        for (const [i, color] of ['#ff7b98', '#ffad5f', '#fff080', '#65e4b3', '#b189fd'].entries()) {
            const band = geom('band', () => new RoundedBoxGeometry(2.3, 0.466, 2.221, 2, 0.19))
            add(band, color, -1.2 - i * 0.17, 0.92, 1.63, 0, 0, 0, [0.073, 1, 1])
        }
    } else if (castle) {
        for (const z of [0.64, 2.63]) {
            cyl('#cfb2ff', -4.16, 1.13, z, 0.165, 1.35)
            cyl(gold, -4.16, 1.786, z, 0.199, 0.082)
            cyl('#774dc2', -4.16, 2.006, z, 0.012, 0.386, 0.237)
            star(-4.16, 2.246, z, 0.125, gold, 0.77)
        }
        for (let i = 0; i < 4; i++) {
            box(frame, -4.177, 1.754, 1.03 + i * 0.4, 0.214, 0.178, 0.245)
            star(-3.64 + 0.7 * i, 0.495, 2.73, 0.112, gold)
        }
        for (let i = 0; i < 9; i++) {
            const r = i % 2 ? 0.065 : 0.112
            add(
                shapes.get('star'),
                i % 2 ? cream : gold,
                -1.21 - (i % 3) * 0.55,
                1.146,
                1.04 + Math.floor(i / 3) * 0.59,
                -Math.PI / 2,
                i * 0.59,
                0,
                [r, r, 0.04],
                2,
            )
        }
    } else {
        for (let i = 0; i < 3; i++) box(cream, -1.13 - i * 0.36, 1.14, 1.63, 0.087, 0.022, 1.96, 0.01)
        for (const z of [0.64, 2.63]) ball(gold, -4.18, 1.76, z, 0.094)
    }
    piece = 'leftWall'
    // Wall art stays on the wall when the bed is moved.
    box(trim, -4.35, 2.61, 1.49, 0.125, 1.46, 1.94)
    box(cream, -4.28, 2.61, 1.49, 0.05, 1.29, 1.77)
    if (wall === 'rainbow') {
        for (let i = 0; i < 4; i++) {
            const radius = 0.62 - i * 0.132
            add(
                geom('arc' + i, () => new T.TorusGeometry(radius, 0.071, 8, 32, Math.PI)),
                [accent, gold, leaf, '#9680dd'][i],
                -4.2,
                2.37,
                1.48,
                0,
                Math.PI / 2,
            )
        }
    } else if (wall === 'moon') {
        ball('#716cc7', -4.22, 2.61, 1.49, 0.052, 0.52, 0.52)
        ball(cream, -4.193, 2.73, 1.3, 0.054, 0.413, 0.413)
        star(-4.11, 2.67, 1.17, 0.186, gold, Math.PI / 2)
    } else {
        ball('#ffc43c', -4.209, 2.61, 1.49, 0.065, 0.319, 0.319)
        for (let i = 0; i < 10; i++)
            ball(
                gold,
                -4.199,
                2.61 + 0.465 * Math.sin((i * tau) / 10),
                1.49 + 0.465 * Math.cos((i * tau) / 10),
                0.043,
                0.059,
                0.059,
            )
        for (const z of [1.375, 1.605]) ball(ink, -4.141, 2.63, z, 0.02, 0.049, 0.031)
    }
    piece = 'nightstand'
    box(floor.nightstand?.tint ?? trim, -3.86, 0.48, -0.075, 0.9, 0.88, 0.84, 0.075)
    box(cream, -3.4, 0.53, -0.075, 0.049, 0.55, 0.67)
    ball(gold, -3.32, 0.52, -0.075, 0.063)
    box(cream, -4.315, 0.53, -0.075, 0.033, 0.55, 0.67, 0.016)
    star(-4.338, 0.52, -0.075, 0.165, gold, -Math.PI / 2)
    piece = 'desk'
    // Study desk, pencil cup, open book and chair.
    const panda = deskStyle === 'pandaDesk'
    const neon = deskStyle === 'neonDesk'
    const legs = panda ? '#307969' : neon ? '#45357b' : trim
    const chair = floor.desk?.tint ?? (panda ? cream : neon ? '#5867cb' : accent)
    const aqua = '#60ffe5'
    for (const x of [-1.7, 0.55]) for (const z of [-3.18, -2.3]) box(legs, x, 0.54, z, 0.12, 1, 0.12)
    box(legs, -0.57, 1.052, -2.73, 2.72, 0.176, 1.29, 0.084)
    box(
        floor.desk?.tint ?? (panda ? '#abe89d' : neon ? '#91afff' : light),
        -0.57,
        1.146,
        -2.73,
        2.7,
        0.06,
        1.27,
        0.029,
    )
    if (panda || neon) {
        box(legs, -1.553, 0.562, -2.702, 0.67, 0.91, 1.17)
        box(chair, -1.553, 0.56, -3.29, 0.541, 0.764, 0.026, 0.012)
        star(-1.553, 0.557, -3.315, 0.173, neon ? aqua : gold, Math.PI)
        for (let i = 0; i < 3; i++) {
            const y = 0.27 + 0.277 * i
            box(chair, -1.553, y, -2.107, 0.578, 0.245, 0.094)
            box(neon ? aqua : '#d59c46', -1.553, y, -2.034, 0.245, 0.07, 0.075, 0.03, 0, 0, 0, neon ? 2 : 0)
        }
    }
    if (neon) {
        box(aqua, -0.57, 1.04, -2.08, 2.55, 0.045, 0.036, 0.017, 0, 0, 0, 2)
        box(legs, 0.54, 0.537, -2.739, 0.196, 0.967, 1.129)
        box(aqua, 0.644, 0.549, -2.74, 0.035, 0.076, 1.026, 0.017, 0.596, 0, 0, 2)
    }
    box('#5b83bd', -0.52, 1.195, -2.52, 1.05, 0.046, 0.66, 0.02)
    for (const s of [-1, 1]) {
        box(cream, -0.52 + 0.246 * s, 1.245, -2.52, 0.484, 0.086, 0.61, 0.035, 0, 0, -0.045 * s)
    }
    cyl(leaf, 0.343, 1.344, -2.81, 0.142, 0.328, 0.124)
    for (let i = 0; i < 4; i++)
        cyl(
            bookColors[i],
            0.266 + i * 0.052,
            1.6,
            -2.78,
            0.021,
            0.41 + i * 0.042,
            0.021,
            0,
            0.155 - i * 0.116,
        )
    for (const x of [-0.9, -0.21]) for (const z of [-1.98, -1.39]) cyl(legs, x, 0.376, z, 0.055, 0.66)
    box(chair, -0.555, 0.683, -1.65, 0.943, 0.19, 0.9, 0.09)
    box(chair, -0.555, 0.965, -1.283, 0.938, 0.525, 0.164, 0.079)
    if (panda) {
        for (const s of [-1, 1]) {
            ball(ink, -0.555 + s * 0.333, 1.216, -1.275, 0.143, 0.139, 0.079)
            ball(ink, -0.555 + s * 0.182, 1.014, -1.206, 0.126, 0.094, 0.052, 0.57 * s)
            ball(cream, -0.555 + s * 0.165, 1.037, -1.156, 0.029)
            ball('#ff9d9e', -0.555 + s * 0.271, 0.914, -1.196, 0.067, 0.037, 0.022)
        }
        ball(ink, -0.555, 0.932, -1.189, 0.059, 0.033, 0.037)
    } else {
        star(-0.555, 1, -1.188, 0.145, neon ? aqua : light)
        if (neon)
            for (const s of [-1, 1])
                box(aqua, -0.555 + s * 0.31, 1, -1.19, 0.058, 0.283, 0.034, 0.013, 0, 0, -0.2, 2)
    }
    piece = 'tv'
    section = consoleBody
    // All three cabinets surround the same live arcade screen.
    const kitty = tvStyle === 'kittyTV'
    const orbit = tvStyle === 'orbitTV'
    const cabinet = floor.tv?.tint ?? (kitty ? '#ff83aa' : orbit ? '#5249a5' : trim)
    box(cabinet, 2.7, 0.441, -2.968, 2.554, 0.803, 0.968, 0.107)
    box(kitty ? '#ffcfd8' : orbit ? '#a9a2ff' : light, 2.7, 0.855, -2.968, 2.68, 0.146, 1.031)
    for (const s of [-1, 1]) {
        const x = 2.7 + s * 0.839
        box(orbit ? ink : cream, x, 0.47, -2.47, 0.772, 0.508, 0.076)
        if (kitty) {
            ball(cabinet, x, 0.418, -2.422, 0.14, 0.103, 0.05)
            for (const i of [-1, 0, 1])
                ball(cabinet, x + 0.122 * i, i ? 0.538 : 0.593, -2.421, 0.054, 0.065, 0.041)
            cyl(cabinet, x - s * 0.019, 2.317, -2.98, 0.057, 0.491, 0.298, 0, s * -0.37)
            cyl('#ffcedd', x - s * 0.016, 2.324, -2.865, 0.024, 0.296, 0.17, 0, s * -0.37)
        } else if (orbit) {
            for (let j = 0; j < 4; j++)
                box(
                    j === 3 ? gold : aqua,
                    x - 0.174 + 0.116 * j,
                    0.47,
                    -2.426,
                    0.076,
                    0.22 + 0.098 * Math.sin(j * 3.95),
                    0.031,
                    0.014,
                    0,
                    0,
                    0,
                    2,
                )
            const rocketX = 2.7 + s * 1.256
            cyl(cream, rocketX, 1.473, -2.96, 0.166, 0.984)
            cyl('#ff597c', rocketX, 2.131, -2.96, 0.025, 0.374, 0.171)
            cyl(gold, rocketX, 1.051, -2.96, 0.182, 0.109)
            for (const y of [1.34, 1.71]) {
                cyl(ink, rocketX, y, -2.834, 0.129, 0.12, 0.129, Math.PI / 2)
                ball(aqua, rocketX, y, -2.767, 0.077, 0.077, 0.035, 0, 0, 2)
            }
        } else ball(gold, x, 0.47, -2.4, 0.048)
        box(ink, 2.7 + s * 0.621, 1, -2.921, 0.112, 0.243, 0.162, 0.03, 0, 0, s * 0.4)
    }
    for (let i = 0; i < 4; i++) book(2.446 + i * 0.151, 0.199, -2.685, i)
    box(
        floor.tv?.tint ?? (kitty ? cabinet : orbit ? '#8a83e2' : ink),
        2.7,
        1.646,
        -2.98,
        2.17,
        1.214,
        0.239,
        0.115,
    )
    // Reverse of the TV and cabinet, still present when the live screen plays.
    box(ink, 2.7, 1.623, -3.112, 1.69, 0.765, 0.084, 0.04)
    star(2.7, 1.623, -3.161, 0.236, orbit ? aqua : gold, Math.PI)
    for (const side of [-1, 1]) {
        for (let i = 0; i < 3; i++)
            box('#746d95', 2.7 + side * (0.432 + i * 0.128), 1.625, -3.16, 0.066, 0.365, 0.018, 0.009)
        box(cream, 2.7 + side * 0.588, 0.451, -3.458, 1.068, 0.51, 0.031, 0.015)
        box(cabinet, 2.7 + side * 0.588, 0.451, -3.479, 0.951, 0.392, 0.019, 0.009)
    }
    section = screenFace
    box('#383357', 2.7, 1.646, -2.85, 2.009, 1.051, 0.045, 0.022, 0, 0, 0, 2)
    for (const s of [-1, 1]) {
        ball('#78efdc', 2.7 + s * 0.235, 1.731, -2.809, 0.059, 0.117, 0.026, 0, 0, 2)
        ball('#ff93ae', 2.7 + s * 0.41, 1.611, -2.809, 0.094, 0.052, 0.026, 0, 0, 2)
    }
    add(
        geom('smile', () => new T.TorusGeometry(0.145, 0.023, 8, 22, Math.PI)),
        cream,
        2.7,
        1.612,
        -2.808,
        0,
        0,
        Math.PI,
        [1, 0.7, 1],
        2,
    )
    section = interior
    piece = 'backWall'
    // Window-side garland.
    for (let i = 0; i < 11; i++) {
        const x = 1.37 + i * 0.294,
            y = 3.46 - 0.472 * Math.sin((i * Math.PI) / 10)
        ball('#fff2a0', x, y, -3.403, 0.065, 0.082, 0.062, 0, 0, 2)
        if (i < 10) {
            const dy = 3.46 - 0.472 * Math.sin(((i + 1) * Math.PI) / 10) - y
            box(
                trim,
                x + 0.147,
                y + dy * 0.5,
                -3.442,
                0.337,
                0.034,
                0.035,
                0.012,
                0,
                0,
                Math.atan2(dy, 0.294),
            )
        }
    }
    star(2.84, 2.748, -3.373, 0.196, '#fff08b')
    section = foreground
    piece = 'terrace'
    if (expansion === 'terrace') {
        // A walkable addition at the open end of the cutaway. Keep the route
        // between x=-0.5 and 1 clear and leave the low rails out of close-ups.
        box(edge, -0.825, -0.245, 4.56, 4.55, 0.515, 1.98, 0.125)
        for (let i = 0; i < 5; i++)
            box(i % 2 ? '#eca274' : '#f6b585', -0.825, 0.027, 3.797 + i * 0.38, 4.49, 0.174, 0.371)
        for (const x of [-2.995, 1.345]) {
            for (const z of [3.785, 5.411]) {
                box(cream, x, 0.38, z, 0.176, 0.581, 0.176)
                ball(gold, x, 0.695, z, 0.116)
            }
            box(cream, x, 0.481, 4.596, 0.094, 0.119, 1.647)
        }
        box(cream, -0.825, 0.408, 5.411, 4.415, 0.112, 0.127)
        for (let i = 1; i < 10; i++) {
            const x = -2.995 + i * 0.434
            box(cream, x, 0.255, 5.411, 0.083, 0.32, 0.089)
            ball(bookColors[i % 5], x, 0.409, 5.482, 0.077, 0.081, 0.051, 0, 0, 2)
        }
        pot(-2.588, 0.114, 4.077, 0.81, 'bonsai')
        pot(-2.553, 0.114, 4.99, 0.55, 'flowers')
        // The resting pet's paws meet the cushion at y=0.24.
        ball('#fff4c6', -1.62, 0.173, 4.48, 0.573, 0.067, 0.482)
        add(
            geom('basket', () => new T.TorusGeometry(0.561, 0.117, 9, 36)),
            accent,
            -1.62,
            0.223,
            4.48,
            -Math.PI / 2,
            0,
            0,
            [1, 0.812, 1],
        )
        for (const s of [-1, 1]) {
            ball(accent, -1.62 + s * 0.305, 0.357, 4.085, 0.102)
            ball(gold, -1.62 + s * 0.305, 0.378, 4.157, 0.057)
        }
    }
    piece = 'plant'
    pot(3.789, 0.04, -0.787, 1.17, plant, floor.plant?.tint)
    piece = 'books'
    const shelf = floor.books?.tint ?? trim
    // Low bookcase. Shelves face into the room, spines point out.
    for (const y of [0.105, 0.703, 1.326]) box(shelf, 3.768, y, 1.502, 1.029, 0.129, 2.28)
    for (const z of [0.46, 2.549]) box(shelf, 3.768, 0.737, z, 0.97, 1.195, 0.115)
    for (let i = 0; i < 11; i++) {
        book(3.986, 0.169, 0.639 + i * 0.169, i, true, 1.098)
        book(3.986, 0.775, 0.639 + i * 0.169, 12 - i, true, 1.11)
        book(3.554, 0.169, 0.639 + i * 0.169, 4 + i, true, 1.06)
        book(3.554, 0.775, 0.639 + i * 0.169, 7 + i, true, 1.07)
    }
    for (let i = 0; i < 3; i++)
        box(bookColors[2 + i], 3.821, 1.45 + i * 0.114, 1.189, 0.581, 0.108, 0.876, 0.03, 0, i * 0.12)
    // Build collectibles facing +Z, then orient them toward the camera
    // before batching. Swapping positions costs no additional draw calls.
    const blush = '#ff8c91'
    function face(y, z, span, curve = 0.018) {
        for (const side of [-1, 1]) {
            ball(ink, span * side, y, z, 0.023, 0.032, 0.018)
            ball(blush, 1.5 * span * side, y - 0.031, z - 0.017, 0.032, 0.017, 0.015)
        }
        add(shapes.get('smile'), ink, 0, y - 0.014, z + curve, 0, 0, Math.PI, [0.24, 0.15, 0.39])
    }
    const miniatures = {
        lamp() {
            cyl('#c67739', 0, 0.028, 0, 0.206, 0.056, 0.22)
            ball(gold, 0, 0.056, 0, 0.213, 0.05, 0.213)
            cyl('#e88a46', 0, 0.283, 0, 0.05, 0.411)
            ball(cream, 0, 0.398, 0, 0.099)
            cyl('#fff2ac', 0, 0.58, 0, 0.2, 0.368, 0.342, 0, 0, 2)
            cyl(gold, 0, 0.398, 0, 0.344, 0.045)
            cyl(gold, 0, 0.769, 0, 0.207, 0.035)
            ball('#ff885d', 0, 0.788, 0, 0.061)
            cyl(ink, 0.22, 0.317, 0.095, 0.01, 0.171)
            star(0.22, 0.226, 0.096, 0.068, gold)
            face(0.622, 0.24, 0.094, 0.034)
        },
        sprout() {
            cyl('#ff996e', 0, 0.167, 0, 0.243, 0.334, 0.187)
            cyl('#ffdab1', 0, 0.346, 0, 0.26, 0.086)
            cyl('#844b46', 0, 0.391, 0, 0.22, 0.015)
            face(0.219, 0.208, 0.082)
            cyl('#29836e', 0, 0.502, 0, 0.024, 0.265)
            ball('#94dd65', -0.135, 0.582, 0, 0.2, 0.102, 0.097, -0.56)
            ball(leaf, 0.133, 0.661, -0.025, 0.218, 0.119, 0.098, 0.83)
            for (let i = 0; i < 5; i++) {
                const angle = (i * tau) / 5
                ball(cream, -0.12 + 0.06 * Math.cos(angle), 0.744 + 0.06 * Math.sin(angle), 0.047, 0.047)
            }
            ball(gold, -0.12, 0.744, 0.08, 0.052)
        },
        bear() {
            const fur = '#d58558'
            ball(fur, 0, 0.232, 0, 0.221, 0.235, 0.183)
            ball('#ffddb4', 0, 0.204, 0.1, 0.147, 0.171, 0.103)
            ball('#f4a66d', 0, 0.531, 0, 0.313, 0.272, 0.263)
            for (const side of [-1, 1]) {
                ball(fur, side * 0.212, 0.712, 0, 0.12)
                ball('#ffc098', side * 0.212, 0.715, 0.065, 0.079)
                ball(fur, side * 0.215, 0.224, 0.045, 0.082, 0.141, 0.099, side * 0.28)
                ball(fur, side * 0.147, 0.101, 0.155, 0.106, 0.103, 0.111)
                ball('#ffceb1', side * 0.147, 0.114, 0.244, 0.066, 0.054, 0.029)
                ball(ink, side * 0.124, 0.594, 0.235, 0.03, 0.04, 0.025)
                ball(blush, side * 0.18, 0.534, 0.214, 0.041, 0.021, 0.019)
                ball('#29bfae', side * 0.067, 0.321, 0.177, 0.076, 0.05, 0.045)
            }
            ball(gold, 0, 0.317, 0.212, 0.038)
            ball(cream, 0, 0.518, 0.248, 0.112, 0.085, 0.052)
            ball(ink, 0, 0.55, 0.297, 0.046, 0.031, 0.02)
        },
        rocket() {
            const red = '#f44858'
            // Tripod fins, brass engine collar and a smiling blue porthole.
            cyl('#8374a6', 0, 0.121, 0, 0.099, 0.127, 0.16)
            cyl(gold, 0, 0.176, 0, 0.154, 0.071)
            for (let i = 0; i < 3; i++) {
                const a = (i * tau) / 3 + Math.PI
                ball(
                    red,
                    Math.sin(a) * 0.203,
                    0.175,
                    Math.cos(a) * 0.203,
                    0.086,
                    0.18,
                    0.07,
                    -Math.sin(a) * 0.29,
                )
            }
            ball(cream, 0, 0.417, 0, 0.229, 0.315, 0.229)
            cyl('#19bca7', 0, 0.62, 0, 0.166, 0.046, 0.196)
            cyl(red, 0, 0.728, 0, 0.047, 0.183, 0.175)
            ball(red, 0, 0.797, 0, 0.058)
            ball(gold, 0, 0.474, 0.186, 0.165, 0.162, 0.07)
            ball('#56cce3', 0, 0.474, 0.221, 0.135, 0.136, 0.06)
            face(0.493, 0.27, 0.059)
            ball(cream, -0.073, 0.551, 0.255, 0.026, 0.02, 0.012)
        },
    }
    for (const [spot, [x, y, z]] of Object.entries(surfaces)) {
        piece = supports[spot]
        section = spot === 'bookshelf' ? foreground : interior
        const start = groups.map((group) => group.length)
        const id = layout[spot]
        if (miniatures[id]) miniatures[id]()
        else if (id) buildKeepsake(id, { box, ball, cyl, star, face, cream, ink, gold, leaf })
        groups.forEach((group, i) => {
            for (let j = start[i]; j < group.length; j++)
                group[j].rotateY(Math.atan2(8, 12) - yaw(floor, piece)).translate(x, y, z)
        })
    }
    section = interior
    piece = 'rug'
    // Oval tufted rug, with a double border.
    const rugPalette = {
        peach: ['#ed856d', '#ffba83', '#fff4cb'],
        pond: ['#339f9d', '#72d9cd', '#e1ffef'],
        star: ['#8165bb', '#ae90de', '#ffe599'],
    }[rug]
    if (floor.rug?.tint) {
        rugPalette[0] = new T.Color(floor.rug.tint).multiplyScalar(0.56)
        rugPalette[1] = floor.rug.tint
    }
    for (const [i, sz] of [1.86, 1.735, 1.675].entries()) {
        add(
            geom('rug', () => new T.CylinderGeometry(1, 1, 1, 68)),
            rugPalette[[0, 2, 1][i]],
            0.86,
            0.069 + i * 0.013,
            0.94,
            0,
            0.04,
            0,
            [sz, 0.056, sz * 0.84],
        )
    }
    for (let i = 0; i < 16; i++) {
        const a = (i * tau) / 16
        const x = 0.86 + 1.473 * Math.cos(a),
            z = 0.94 + 1.22 * Math.sin(a)
        if (rug === 'star')
            add(shapes.get('star'), rugPalette[2], x, 0.131, z, -Math.PI / 2, 0, 0, [0.106, 0.106, 0.037])
        else ball(rugPalette[2], x, 0.126, z, 0.077, 0.009, 0.068)
    }
    for (const [i, gs] of groups.entries()) {
        if (!gs.length) continue
        const mat =
            i === 2
                ? new T.MeshBasicMaterial({ vertexColors: true })
                : new T.MeshStandardMaterial({ vertexColors: true, roughness: 0.86 })
        gs.sort((a, b) => a.userData.section - b.userData.section)
        const ranges = []
        let offset = 0
        for (const geometry of gs) {
            const { piece: id, section } = geometry.userData
            const matrix = transforms.get(id)
            if (matrix) geometry.applyMatrix4(matrix)
            const screen = section === screenFace
            const previous = ranges.at(-1)
            if (!previous || previous.id !== id || previous.screen !== screen)
                ranges.push({ id, screen, start: offset })
            offset += geometry.attributes.position.count
            ranges.at(-1).end = offset
        }
        const mesh = new T.Mesh(mergeGeometries(gs), mat)
        mesh.userData.ranges = ranges
        const countThrough = (last) =>
            gs.reduce((n, g) => n + (g.userData.section <= last ? g.attributes.position.count : 0), 0)
        mesh.userData.visibleVertices = { desk: countThrough(interior), tv: countThrough(consoleBody) }
        mesh.receiveShadow = i === 0
        mesh.castShadow = i === 0
        root.add(mesh)
        gs.forEach((g) => g.dispose())
    }
    shapes.forEach((g) => g.dispose())
    return root
}

// Ranges refer to the original non-indexed vertices. Raycaster reports the
// original vertex indices even when a close-up uses a filtered index buffer.
export function furnitureHit(hit) {
    const mesh = hit?.object
    const ranges = mesh?.userData?.ranges
    if (!ranges || (!hit.face && !Number.isInteger(hit.faceIndex))) return null
    const a = hit.face?.a ?? mesh.geometry.index?.getX(hit.faceIndex * 3) ?? hit.faceIndex * 3
    const id = ranges.find(({ start, end }) => start <= a && a < end)?.id
    return Object.hasOwn(pieces, id) ? id : null
}

// One reusable index per batch, allocated only when a piece needs to be
// taken out of the middle of that batch. No geometry rebuild while dragging.
function cutaway(room, hidden) {
    const key = [...hidden].join('/')
    if (key === (room.userData.cutaway ?? '')) return false
    room.userData.cutaway = key
    for (const mesh of room.children) {
        const { geometry } = mesh
        const size = geometry.attributes.position.count
        if (!geometry.index) {
            const Index = size < 65535 ? Uint16Array : Uint32Array
            geometry.setIndex(new T.BufferAttribute(new Index(size), 1).setUsage(T.DynamicDrawUsage))
        }
        const indices = geometry.index.array
        let count = 0
        for (const { id, start, end, screen } of mesh.userData.ranges) {
            if (hidden.has(id) || (screen && hidden.has('screen'))) continue
            for (let i = start; i < end; i++) indices[count++] = i
        }
        geometry.index.needsUpdate = true
        geometry.setDrawRange(0, count === size ? Infinity : count)
    }
    return true
}

export function liftFurniture(room, id) {
    const root = new T.Group()
    if (!Object.hasOwn(pieces, id)) return { root, restore() {} }
    for (const mesh of room.children) {
        const ranges = mesh.userData.ranges.filter((range) => range.id === id)
        if (!ranges.length) continue
        const count = ranges.reduce((n, { start, end }) => n + end - start, 0)
        const geometry = new T.BufferGeometry()
        for (const [name, attr] of Object.entries(mesh.geometry.attributes)) {
            const stride = attr.itemSize
            const data = new Float32Array(count * stride)
            let offset = 0
            for (const { start, end } of ranges) {
                data.set(attr.array.subarray(start * stride, end * stride), offset)
                offset += (end - start) * stride
            }
            geometry.setAttribute(name, new T.BufferAttribute(data, stride))
        }
        const lifted = new T.Mesh(geometry, mesh.material.clone())
        lifted.userData.ranges = [{ id, start: 0, end: count }]
        lifted.receiveShadow = mesh.receiveShadow
        lifted.castShadow = mesh.castShadow
        root.add(lifted)
    }
    cutaway(room, new Set([id]))
    return {
        root,
        restore() {
            cutaway(room, new Set())
            for (const mesh of root.children) {
                mesh.geometry.dispose()
                mesh.material.dispose()
            }
            root.clear()
        },
    }
}

export function frameFurniture(room, activity = null, camera) {
    const objects = room.userData.obstacles
    if (objects) {
        const hidden = new Set()
        // Camera matrix column 2 points towards the eye. During the orbit
        // peel away each wall just as we cross to its outside.
        const x = camera?.matrixWorld.elements[8] ?? 0
        const z = camera?.matrixWorld.elements[10] ?? 0
        if (x < 0 || (!camera && activity)) hidden.add('leftWall')
        if (z < 0 || (!camera && activity)) hidden.add('backWall')
        if (activity) {
            hidden.add('terrace')
            if (activity === 'tv') hidden.add('screen')
            const focus = objects.find(({ id }) => id === activity)
            if (focus)
                for (const object of objects) {
                    if (object.id === activity) continue
                    // Clip an entire furnishing if its near corner lies in front
                    // of the activity. The desk chair has its own footprint.
                    const extent = (Math.abs(x) * object.w + Math.abs(z) * object.d) / 2
                    const distance = (object.x - focus.x) * x + (object.z - focus.z) * z
                    if (!camera || distance + extent > -0.5) hidden.add(object.id)
                }
        }
        return cutaway(room, hidden)
    }
    // The original floor plan has a cheaper pre-sorted draw range.
    let changed = false
    for (const mesh of room.children) {
        const count = mesh.userData.visibleVertices[activity] ?? Infinity
        if (mesh.geometry.drawRange.count !== count) {
            mesh.geometry.setDrawRange(0, count)
            changed = true
        }
    }
    return changed
}
