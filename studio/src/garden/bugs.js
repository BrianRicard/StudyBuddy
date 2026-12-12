import * as T from 'three'
import { bean, freeze, joint, line, paint, part } from '../buddy.js'

const { sin, cos, PI } = Math
const ink = 0x332038
const cream = 0xfff6dd
const gold = 0xffc431
const sides = [-1, 1]
const dot = (parent, color, x, y, z, r, h = r, depth = r) => bean(parent, color, x, y, z, r, h, depth, 0, 0, 10)

function face(body, id) {
    const head = joint(body, 'Head', -0.26, id === 'ladybug' ? -0.025 : 0.012, 0.038)
    const color = { bee: 0xffdc63, ladybug: 0x423049, aphid: 0xc6ed68, butterfly: 0xffaf52 }[id]
    bean(head, color, 0, 0, 0, 0.257, 0.227, 0.226)
    const eyes = joint(head, 'Eyes', 0, 0.007, id === 'ladybug' ? 0.018 : 0)
    if (id === 'ladybug') {
        // Two pale marks on the dark head frame the face.
        for (const s of sides) {
            bean(head, cream, s * 0.109, 0.006, 0.171, 0.093, 0.104, 0.069, s * 0.25)
        }
    }
    for (const s of sides) {
        const x = s * 0.104
        dot(eyes, ink, x, 0, 0.216, 0.041, 0.055, 0.025)
        dot(eyes, 0xffffff, x - 0.009, 0.019, 0.239, 0.013)
        dot(head, 0xff7985, s * 0.151, -0.049, id === 'ladybug' ? 0.216 : 0.181, 0.044, 0.024, 0.023)
        const length = id === 'butterfly' || id === 'aphid' ? 0.4 : 0.338
        line(head, ink, 0.014, [
            [s * 0.083, 0.18, 0.04],
            [s * 0.131, length - 0.054, 0.06],
            [s * 0.194, length, 0.104],
        ])
        dot(head, ink, s * 0.194, length, 0.104, id === 'aphid' ? 0.019 : 0.033)
    }
    line(head, id === 'ladybug' ? cream : ink, 0.011, [
        [-0.038, -0.041, 0.22],
        [0, -0.065, 0.217],
        [0.038, -0.041, 0.22],
    ])
    if (id === 'butterfly') head.scale.setScalar(0.81)
    return (t) => {
        head.rotation.y = -0.65 + sin(t * 2) * 0.095
        head.rotation.x = -0.18 + cos(t * 3) * 0.075
        eyes.scale.y = T.MathUtils.clamp(16 * Math.abs((t % 3.67) - 3.46), 0.05, 1)
    }
}

// The three pairs of legs swing in alternating tripods.
function legs(body, id) {
    const sets = [joint(body, 'TripodA'), joint(body, 'TripodB')]
    const flying = id === 'bee' || id === 'butterfly'
    const reach = id === 'butterfly' ? 0.19 : 0.275
    for (const s of sides) {
        for (const i of [-1, 0, 1]) {
            const group = sets[Number((i === 0) === s > 0)]
            const x = 0.022 + i * 0.179
            line(group, ink, 0.018, [
                [x * 0.65, -0.061, s * 0.035],
                [x, -0.16, s * reach],
                [x * 1.24, -0.29, s * reach * 0.9],
            ])
            dot(group, ink, x * 1.24 - 0.013, -0.29, s * reach * 0.9, 0.041, 0.024, 0.025)
            if (id === 'bee' && i === 1) {
                // Pollen baskets on the hind legs.
                dot(group, 0xff9223, x, -0.203, s * reach, 0.082)
                dot(group, gold, x - 0.031, -0.177, s * (reach + 0.045), 0.052)
            }
        }
    }
    return (t) => {
        for (let i = 0; i < 2; i++) {
            const phase = t * (flying ? 6 : 12) + i * PI
            sets[i].rotation.z = (flying ? 0.1 : 0.155) * sin(phase)
            sets[i].position.y = 0.032 * Math.max(0, cos(phase))
        }
    }
}

function bee(body) {
    // Separate latitude bands keep the stripes crisp on the round abdomen.
    const bands = [0, 0.605, 1.145, 1.62, 2.14, PI]
    const colors = [cream, ink, gold, ink, gold]
    colors.forEach((shade, index) => {
        const shell = new T.SphereGeometry(1, 24, 5, 0, 2 * PI, bands[index], bands[index + 1] - bands[index])
        part(body, shell.scale(0.282, 0.39, 0.303), shade, 0.137, 0, 0, -PI / 2)
    })
    const wings = sides.map((s) => {
        const wing = joint(body, 'Wing', -0.023, 0.214, s * 0.081)
        bean(wing, 0xbdebf5, 0.085, 0.209, 0, 0.125, 0.244, 0.036, -0.368)
        bean(wing, 0x8fd8ec, 0.209, 0.123, 0, 0.088, 0.18, 0.031, -1.01)
        bean(wing, 0xffffff, 0.091, 0.342, 0, 0.037, 0.075, 0.043, -0.311)
        return wing
    })
    return (t) => {
        wings[0].rotation.x = -0.71 - 0.53 * sin(t * 36)
        wings[1].rotation.x = 0.77 + 0.53 * sin(t * 36)
    }
}

function ladybug(body) {
    bean(body, ink, 0.153, -0.105, 0, 0.385, 0.118, 0.33)
    const shell = new T.SphereGeometry(1, 30, 14, 0, PI * 2, 0, 1.76)
    part(body, shell.scale(0.408, 0.397, 0.359), 0xf43142, 0.14, -0.069, 0)
    const seam = []
    for (let i = 0; i <= 8; i++) {
        const a = (i * PI) / 8
        seam.push([0.14 + 0.408 * cos(a), -0.069 + 0.397 * sin(a), 0])
    }
    line(body, ink, 0.012, seam)
    dot(body, ink, 0.047, 0.31, 0, 0.078, 0.027, 0.094)
    // Three spots on each wing cover and one astride the seam.
    for (const s of sides) {
        for (const [x, y, r] of [
            [-0.5, 0.48, 0.078],
            [0.11, 0.26, 0.088],
            [0.56, 0.61, 0.083],
        ]) {
            const z = s * Math.sqrt(1 - x * x - y * y)
            const patch = new T.SphereGeometry(1, 14, 8).scale(r, r, 0.019)
            patch.lookAt(new T.Vector3(x, y, z))
            part(body, patch, ink, 0.14 + x * 0.408, -0.069 + y * 0.397, z * 0.359)
        }
    }
    bean(body, 0xffd5c5, 0.04, 0.249, 0.203, 0.064, 0.032, 0.024, 0.174)
}

function aphid(body) {
    bean(body, 0x75bc35, 0.199, 0.016, 0, 0.328, 0.276, 0.281)
    bean(body, 0x98d348, -0.015, -0.035, 0, 0.257, 0.203, 0.202)
    for (const s of sides) {
        // The pair of little tail pipes (cornicles) distinguishes an aphid.
        part(body, new T.CylinderGeometry(0.023, 0.04, 0.196, 10), 0x375f36, 0.421, 0.221, s * 0.115, -0.524)
        dot(body, 0x314d39, 0.471, 0.309, s * 0.115, 0.03, 0.022, 0.031)
        for (const x of [-1, 0, 1]) {
            dot(body, 0xcdeb71, 0.2 + x * 0.116, 0.106, s * (0.264 - Math.abs(x) * 0.021), 0.035)
        }
    }
}

// Each orange patch is bounded by the wing's dark margin or a vein.
function monarch(body) {
    bean(body, ink, 0.139, 0, 0, 0.375, 0.098, 0.098)
    bean(body, ink, -0.057, 0, 0, 0.152, 0.148, 0.142)
    const wings = sides.map((s) => {
        const wing = joint(body, 'Wing', -0.089, 0.05, s * 0.047)
        const patch = (color, points) => {
            const shape = new T.Shape(points.map(([x, y]) => new T.Vector2(x, y)))
            if (color === ink) part(wing, new T.ShapeGeometry(shape), ink)
            else for (const side of sides) part(wing, new T.ShapeGeometry(shape), color, 0, 0, side * 0.006)
        }
        patch(ink, [
            [0, 0],
            [-0.11, 0.47],
            [-0.113, 0.732],
            [-0.063, 0.821],
            [0.029, 0.829],
            [0.227, 0.752],
            [0.369, 0.648],
            [0.438, 0.531],
            [0.433, 0.428],
            [0.57, 0.432],
            [0.672, 0.361],
            [0.741, 0.218],
            [0.725, 0.124],
            [0.645, 0.041],
            [0.483, -0.023],
            [0.207, -0.029],
        ])
        patch(0xffab2f, [
            [0.024, 0.075],
            [-0.059, 0.456],
            [-0.046, 0.651],
            [0.042, 0.616],
            [0.118, 0.486],
        ])
        patch(0xffab2f, [
            [0.035, 0.71],
            [0.161, 0.671],
            [0.261, 0.593],
            [0.156, 0.515],
        ])
        patch(0xff8125, [
            [0.055, 0.091],
            [0.151, 0.471],
            [0.286, 0.558],
            [0.355, 0.45],
        ])
        patch(0xffab2f, [
            [0.069, 0.062],
            [0.332, 0.377],
            [0.435, 0.329],
            [0.388, 0.219],
        ])
        patch(0xff8125, [
            [0.134, 0.057],
            [0.404, 0.194],
            [0.485, 0.345],
            [0.589, 0.295],
            [0.62, 0.189],
        ])
        patch(0xffab2f, [
            [0.185, 0.028],
            [0.606, 0.136],
            [0.571, 0.08],
            [0.487, 0.035],
        ])
        for (const [x, y] of [
            [-0.046, 0.754],
            [0.072, 0.76],
            [0.206, 0.705],
            [0.323, 0.62],
            [0.385, 0.519],
            [0.538, 0.388],
            [0.635, 0.314],
            [0.688, 0.219],
            [0.663, 0.127],
        ]) {
            dot(wing, cream, x, y, 0, 0.026, 0.026, 0.012)
        }
        return wing
    })
    return (t) => {
        const flutter = 0.72 + 0.58 * sin(t * 9)
        wings[0].rotation.x = -flutter
        wings[1].rotation.x = flutter
    }
}

export function createBug(id) {
    const root = new T.Group()
    root.name = id
    const body = joint(root, 'Body')
    body.rotation.y = id === 'butterfly' ? 0.366 : 0.246
    const blink = face(body, id)
    const step = legs(body, id)
    const flutter = { bee, ladybug, aphid, butterfly: monarch }[id](body)
    const material = paint()
    if (id === 'butterfly') material.side = T.DoubleSide
    freeze(root, material)

    function update(time = 0) {
        body.rotation.z = 0.037 * sin(time * 4)
        blink(time)
        step(time)
        flutter?.(time)
    }
    update()
    return { root, update }
}
