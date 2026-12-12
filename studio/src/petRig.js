import * as T from 'three'
import { meshKit } from './buddy.js'

const { joint, paint, bean, line, part, profile, star, freeze } = meshKit
const { PI, sin, cos, abs } = Math
const milk = 0xfff4df,
    gold = 0xffbb30,
    pink = 0xff8295,
    ink = 0x382039,
    mint = 0x20bdad
const sides = [-1, 1]
const sideName = (side) => (side < 0 ? 'L' : 'R')

function eyes(head, spread, depth, height = 0) {
    const bright = joint(head, 'BrightEyes')
    const closed = joint(head, 'ClosedEyes')
    const pleased = joint(head, 'SmilingEyes')
    for (const s of sides) {
        const x = spread * s
        bean(bright, ink, x, height, depth, 0.039, 0.057, 0.029, 0, s * 0.29)
        bean(bright, 0xffffff, x - 0.009, height + 0.02, depth + 0.027, 0.014, 0.015, 0.008)
        bean(bright, 0xdaa8ea, x + 0.007, height - 0.024, depth + 0.026, 0.007, 0.008, 0.006)
        bean(head, pink, x + 0.054 * s, height - 0.051, depth - 0.021, 0.047, 0.024, 0.013, 0, s * 0.57)
        for (const [node, direction] of [
            [closed, -1],
            [pleased, 1],
        ]) {
            line(node, ink, 0.012, [
                [x - 0.036 * s, height, depth + 0.018],
                [x, height + 0.023 * direction, depth + 0.01],
                [x + 0.036 * s, height, depth - 0.002],
            ])
        }
    }
    return (t, { sleep, joy, reduced }) => {
        closed.visible = sleep > 0.52 || (!reduced && (t + 1.7) % 3.8 < 0.13)
        pleased.visible = joy > 0.44 && !closed.visible
        bright.visible = !closed.visible && !pleased.visible
    }
}

function smile(head, y, z) {
    line(head, ink, 0.01, [
        [-0.036, y, z],
        [0, y - 0.022, z],
        [0.036, y, z],
    ])
}

// The head, feet and soft appendages have separate pivots. Fixed details
// (spots, whiskers, embroidery) share one cel-shaded mesh with each pivot.
function paws(body, color, spacing, skinny = false) {
    const feet = sides.map((s) => {
        const foot = joint(body, 'Foot' + sideName(s), s * spacing, 0.17)
        if (skinny) bean(foot, color, 0, -0.043, 0, 0.029, 0.115, 0.032)
        bean(
            foot,
            color,
            0,
            skinny ? -0.127 : -0.095,
            0.07,
            skinny ? 0.069 : 0.098,
            skinny ? 0.042 : 0.072,
            0.125,
            0,
            0.15 * s,
        )
        return foot
    })
    return ({ stride, sleep }) => {
        feet.forEach((foot, i) => {
            foot.rotation.x = sides[i] * stride * 0.88 - sleep * 0.47
            foot.position.y = 0.17 + Math.max(0, sides[i] * stride) * 0.034
        })
    }
}

function furry(body, head, kitten) {
    const fur = kitten ? milk : 0xf6ab5b
    const patch = kitten ? 0xff8c3d : 0x994c33
    const ears = [],
        hands = []
    const step = paws(body, milk, 0.119)
    bean(body, fur, 0, 0.241, -0.023, 0.235, 0.234, 0.213)
    bean(body, milk, 0, 0.214, 0.093, 0.158, 0.154, 0.116)
    bean(body, kitten ? mint : 0x4277cd, 0, 0.321, 0.018, 0.249, 0.074, 0.207)
    bean(body, gold, 0, 0.261, 0.228, 0.055, 0.055, 0.055)
    if (kitten) {
        bean(body, 0xac5031, 0, 0.25, 0.279, 0.014, 0.012, 0.008)
        bean(head, fur, 0, 0, 0, 0.36, 0.278, 0.294, 0, 0, 32)
        const marking = new T.SphereGeometry(1, 32, 12, 0, PI * 2, 0, 0.657)
        part(head, marking.rotateZ(0.91).rotateX(0.72).scale(0.363, 0.28, 0.296), patch)
        for (const s of sides) {
            bean(head, patch, s * 0.047, 0.204, 0.174, 0.023, 0.052, 0.027, -s * 0.1)
        }
    } else {
        bean(head, fur, 0, 0, 0, 0.36, 0.278, 0.294)
        bean(head, milk, 0, -0.068, 0.26, 0.139, 0.093, 0.072)
    }
    const blink = eyes(head, 0.135, 0.274, 0.003)
    for (const s of sides) {
        const hand = joint(body, 'Paw' + sideName(s), s * 0.191, 0.247, 0.063)
        bean(hand, fur, 0, -0.048, 0, 0.071, 0.115, 0.074)
        bean(hand, milk, 0, -0.111, 0, 0.066, 0.067, 0.069)
        hands.push(hand)
        const ear = joint(head, 'Ear' + sideName(s), (kitten ? 0.209 : 0.301) * s, 0.153, -0.012)
        ears.push(ear)
        if (kitten) {
            part(
                ear,
                profile([
                    [-0.042, 0.129, 0.079],
                    [0.045, 0.132, 0.083],
                    [0.187, 0.065, 0.051],
                    [0.226, 0.041, 0.037],
                    [0.243, 0],
                ]),
                s < 0 ? patch : 0x51374a,
            )
            part(
                ear,
                profile([
                    [0.012, 0.079, 0.025, 0, 0.065],
                    [0.077, 0.074, 0.021, 0, 0.066],
                    [0.174, 0.023, 0.017, 0, 0.048],
                    [0.185, 0, 0, 0, 0.048],
                ]),
                pink,
            )
            for (const k of [-1, 1]) {
                line(head, 0x734248, 0.006, [
                    [s * 0.254, -0.048 + k * 0.017, 0.212],
                    [s * 0.399, -0.064 + k * 0.045, 0.207],
                ])
            }
        } else {
            bean(ear, patch, s * 0.039, -0.117, 0, 0.112, 0.197, 0.119)
            bean(head, milk, s * 0.135, 0.104, 0.255, 0.045, 0.025, 0.018, s * 0.04, s * 0.37)
        }
        const z = kitten ? 0.302 : 0.337
        line(head, ink, 0.009, [
            [0, -0.043, z],
            [s * 0.033, -0.068, z],
            [s * 0.066, -0.05, z - 0.009],
        ])
    }
    bean(head, kitten ? 0xe76475 : ink, 0, -0.022, kitten ? 0.302 : 0.33, 0.042, 0.029, 0.026)
    if (!kitten) {
        bean(head, pink, 0, -0.087, 0.331, 0.038, 0.056, 0.012)
        bean(head, 0xffffff, -0.013, -0.014, 0.354, 0.01, 0.007, 0.005)
    }
    const tail = joint(body, 'Tail', 0.108, 0.163, -0.133)
    if (kitten) {
        line(tail, patch, 0.054, [
            [0, 0, 0],
            [0.23, -0.008, -0.097],
            [0.334, 0.119, -0.109],
            [0.31, 0.219, -0.073],
        ])
        bean(tail, milk, 0.307, 0.227, -0.069, 0.057, 0.076, 0.055, 0.54)
    } else {
        bean(tail, fur, 0.139, 0.067, -0.096, 0.181, 0.073, 0.078, 0.57, 0.44)
        bean(tail, milk, 0.247, 0.147, -0.153, 0.092, 0.067, 0.065, 0.57, 0.44)
    }
    return (t, state) => {
        const { joy, stride, sleep, activity } = state
        blink(t, state)
        step(state)
        tail.rotation.y = sin(t * (kitten ? 2.1 : 13)) * (kitten ? 0.37 : 0.66) * (1 - sleep)
        tail.rotation.z = sin(t * 3.5) * 0.18 + joy * 0.34
        for (const [i, s] of sides.entries()) {
            const twitch = Math.max(0, cos(t * 3 + i) - 0.82) * sin(t * 28)
            ears[i].rotation.z = kitten
                ? -s * (0.42 + twitch + sleep * 0.26)
                : s * (0.18 + 0.1 * sin(t * 4) + 0.5 * abs(stride) + joy * 0.76)
            const knead = kitten && !activity ? 0.19 * sin(t * 5 + i * PI) : 0
            hands[i].rotation.x = -0.58 + stride * s * 0.64 + knead - sleep * 0.6
            hands[i].rotation.z = s * (0.12 + joy * 1.92)
        }
    }
}

function roundling(body, head, egg) {
    const yellow = 0xffd43c,
        beak = 0xfe8625
    const step = paws(body, egg ? 0x733e43 : beak, 0.091, true)
    const wings = []
    if (egg) {
        part(
            head,
            profile([
                [-0.344, 0],
                [-0.333, 0.14],
                [-0.296, 0.223],
                [-0.226, 0.289],
                [-0.128, 0.328],
                [-0.035, 0.334],
                [0.099, 0.309],
                [0.213, 0.264],
                [0.305, 0.208],
                [0.367, 0.147],
                [0.405, 0.08],
                [0.419, 0],
            ]),
            milk,
        )
        for (const [x, y, z, r] of [
            [0.144, 0.246, 0.136, 0.06],
            [-0.157, 0.219, 0.143, 0.038],
            [-0.082, 0.298, 0.141, 0.049],
            [0.043, 0.319, 0.149, 0.026],
        ]) {
            bean(head, 0xf6c882, x, y, z, r, r, r)
        }
        smile(head, -0.07, 0.336)
    } else {
        bean(head, yellow, 0, -0.036, 0, 0.359, 0.322, 0.33)
        bean(head, 0xffef9d, 0, -0.19, 0.124, 0.235, 0.161, 0.174)
        bean(head, beak, 0, -0.065, 0.332, 0.066, 0.039, 0.061)
        bean(head, 0xffae24, 0, -0.041, 0.347, 0.079, 0.032, 0.061)
        bean(head, yellow, 0.04, 0.306, -0.021, 0.045, 0.093, 0.039, -0.66)
        bean(head, yellow, -0.033, 0.29, 0, 0.043, 0.073, 0.038, 0.57)
    }
    const blink = eyes(head, 0.126, egg ? 0.308 : 0.312, -0.005)
    for (const s of sides) {
        const wing = joint(head, 'Wing' + sideName(s), s * 0.293, -0.085, 0.066)
        if (egg) bean(wing, milk, 0, -0.066, 0, 0.063, 0.11, 0.067)
        else {
            bean(wing, yellow, 0, -0.071, 0, 0.079, 0.133, 0.129)
            bean(wing, yellow, 0, -0.104, 0.078, 0.067, 0.101, 0.072)
        }
        wings.push(wing)
    }
    return (t, state) => {
        const { sleep, joy, stride, mood } = state
        step(state)
        blink(t, state)
        const hide =
            mood === 'inspect' || mood === 'look' ? 1 : T.MathUtils.smoothstep(sin(1.67 * t), 0.46, 0.81)
        const shy = egg ? hide * (1 - joy) * (1 - sleep) : 0
        const peck = egg ? 0 : Math.pow(Math.max(sin(3.4 * t), 0), 9) * 0.32
        head.rotation.x += (1 - sleep) * (peck + shy * 0.15)
        head.rotation.z += (1 - sleep) * (shy * sin(t * 11) * 0.07 + stride * 0.11)
        for (const [i, s] of sides.entries()) {
            const wing = wings[i]
            const raise = egg ? 0.7 + 1.1 * shy + joy : 0.36 + joy + 0.68 * abs(sin(t * 8))
            wing.rotation.x = egg ? -raise : -0.14
            wing.rotation.y = egg ? -s * (0.52 + 0.38 * raise) : 0
            if (egg) wing.position.set(s * (0.293 - 0.042 * shy), -0.085 + 0.008 * shy, 0.066 + 0.184 * shy)
            wing.rotation.z = egg ? 0 : s * raise * (1 - sleep)
        }
    }
}

function dragon(body, head) {
    const sea = 0x37d7ae,
        tide = 0x167590
    const streamers = [],
        fins = []
    const blink = eyes(head, 0.135, 0.261, 0.017)
    bean(head, sea, 0, 0, 0, 0.327, 0.252, 0.28)
    bean(head, 0xffe9bb, 0, -0.082, 0.216, 0.178, 0.106, 0.123)
    bean(head, milk, 0, -0.053, 0.239, 0.171, 0.078, 0.122)
    smile(head, -0.098, 0.337)
    star(head, 0, 0.133, 0.234, 0.044, gold, 0, -0.46)
    for (const s of sides) {
        bean(head, 0x925447, s * 0.045, -0.05, 0.357, 0.014, 0.017, 0.008)
        for (let i = 0; i < 3; i++) {
            bean(
                head,
                tide,
                s * 0.265,
                0.044 - i * 0.083,
                -0.081,
                0.083,
                0.164,
                0.092,
                -s * (1.28 + i * 0.43),
            )
        }
        bean(head, sea, s * 0.267, 0.155, 0.002, 0.074, 0.152, 0.065, -s * 1.07)
        bean(head, 0xb7ffab, s * 0.28, 0.159, 0.032, 0.052, 0.111, 0.041, -s * 1.07)
        line(head, gold, 0.034, [
            [s * 0.118, 0.175, -0.04],
            [s * 0.167, 0.281, -0.052],
            [s * 0.185, 0.38, -0.078],
        ])
        line(head, gold, 0.029, [
            [s * 0.162, 0.281, -0.052],
            [s * 0.243, 0.33, -0.081],
        ])
        const silk = joint(head, 'Whisker' + sideName(s), s * 0.128, -0.108, 0.283)
        line(silk, gold, 0.012, [
            [0, 0, 0],
            [s * 0.131, -0.075, 0.057],
            [s * 0.248, -0.091, 0.069],
            [s * 0.299, -0.044, 0.06],
            [s * 0.285, -0.018, 0.055],
            [s * 0.263, -0.024, 0.054],
        ])
        streamers.push(silk)
        const fin = joint(body, 'Fin' + sideName(s), s * 0.137, 0.244, 0.001)
        bean(fin, sea, 0, -0.051, 0, 0.06, 0.101, 0.055)
        bean(fin, milk, 0, -0.101, 0, 0.054, 0.058, 0.056)
        fins.push(fin)
    }
    bean(body, sea, 0, 0.228, -0.055, 0.19, 0.205, 0.169)
    bean(body, milk, -0.01, 0.212, 0.04, 0.133, 0.167, 0.096)
    const spine = []
    let jointParent = body
    const curve = [
        [0.089, 0.145, -0.121],
        [0.103, -0.045, -0.085],
        [0.124, -0.004, -0.052],
        [0.11, 0.047, -0.047],
        [0.086, 0.083, 0],
        [0.052, 0.083, 0.031],
    ]
    for (const [i, delta] of curve.entries()) {
        const link = joint(jointParent, 'Coil' + i, ...delta)
        const r = 0.144 - i * 0.016
        bean(link, sea, 0, 0, 0, r, r * 0.92, r)
        bean(link, tide, 0, r * 0.77, -0.016, r * 0.48, r * 0.61, r * 0.38, -0.54)
        spine.push(link)
        jointParent = link
    }
    bean(jointParent, 0xff8646, 0.03, 0.055, 0.009, 0.055, 0.121, 0.046, -0.42)
    bean(jointParent, gold, 0.075, 0.05, 0.019, 0.043, 0.1, 0.041, -0.83)
    return (t, state) => {
        const { joy, sleep } = state
        blink(t, state)
        for (const [i, link] of spine.entries()) {
            link.rotation.y = (1 - sleep) * 0.144 * sin(t * 4 - 0.68 * i) - sleep * 0.29
            link.rotation.z = 0.127 * sin(t * 3 - i * 0.84)
        }
        for (const [i, s] of sides.entries()) {
            streamers[i].rotation.z = s * (0.16 * sin(t * 4.5) + joy * 0.4)
            fins[i].rotation.z = s * (0.52 + 0.18 * cos(t * 4.5) + joy)
            fins[i].rotation.x = -0.62
        }
    }
}

function butterfly(body, head) {
    const lilac = 0xba85f9,
        violet = 0x6d429c
    const wings = []
    const blink = eyes(head, 0.091, 0.18)
    bean(head, 0xffe6f7, 0, 0, 0, 0.237, 0.199, 0.197)
    smile(head, -0.053, 0.196)
    bean(body, lilac, 0, 0.218, 0, 0.109, 0.209, 0.115)
    bean(body, 0xffc0ed, 0, 0.23, 0.017, 0.118, 0.106, 0.118)
    for (const s of sides) {
        line(head, violet, 0.014, [
            [s * 0.071, 0.165, -0.013],
            [s * 0.111, 0.277, -0.014],
            [s * 0.17, 0.323, 0],
        ])
        bean(head, gold, s * 0.171, 0.324, 0, 0.042, 0.042, 0.042)
        bean(body, 0xffe6f7, s * 0.112, 0.241, 0.072, 0.041, 0.076, 0.051, s * 0.55)
        const wing = joint(body, 'Wing' + sideName(s), s * 0.066, 0.329, -0.062)
        wings.push(wing)
        for (const [x, y, w, h, tilt, color] of [
            [0.203, 0.134, 0.213, 0.337, -0.78, 0xff83c4],
            [0.187, -0.151, 0.158, 0.224, 0.96, 0xc18bff],
        ]) {
            bean(wing, violet, x * s, y, 0, w, h, 0.057, s * tilt)
            for (const face of [-1, 1]) {
                bean(wing, color, x * s, y, face * 0.021, w - 0.036, h - 0.044, 0.049, s * tilt)
            }
        }
        for (const face of [-1, 1]) {
            star(wing, 0.301 * s, 0.205, face * 0.07, 0.074, 0xffdf5c, -s * 0.27)
            bean(wing, 0xffdaed, 0.162 * s, 0.306, face * 0.054, 0.034, 0.04, 0.013)
            bean(wing, milk, 0.338 * s, 0.058, face * 0.052, 0.023, 0.024, 0.012)
            bean(wing, 0x76f5ed, 0.25 * s, -0.18, face * 0.069, 0.051, 0.065, 0.011, s * 0.86)
        }
    }
    return (t, state) => {
        blink(t, state)
        for (const [i, s] of sides.entries()) {
            const flap = 0.58 - sin(t * (state.running ? 17 : 11)) * 0.45
            wings[i].rotation.y = s * (flap * (1 - state.sleep) + 1.38 * state.sleep)
        }
    }
}

function heart(parent) {
    const node = joint(parent, 'Heart')
    const path = new T.Shape()
    path.moveTo(0, -0.092)
    path.bezierCurveTo(-0.175, 0.024, -0.067, 0.125, 0, 0.046)
    path.bezierCurveTo(0.067, 0.125, 0.175, 0.024, 0, -0.092)
    part(
        node,
        new T.ExtrudeGeometry(path, { depth: 0.023, bevelSize: 0.013, bevelThickness: 0.016 }),
        0xff4279,
    )
    bean(node, 0xffffff, -0.052, 0.04, 0.039, 0.018, 0.012, 0.007, 0.51)
    star(node, 0.171, -0.022, 0, 0.036)
    star(node, -0.161, 0.083, 0, 0.047)
    return node
}

export function makePetRig(id, root) {
    const body = joint(root, 'Body')
    const round = id === 'chick' || id === 'egg'
    const flight = id === 'dragon' || id === 'butterfly'
    const height = round ? 0.46 : flight ? 0.427 : 0.532
    const head = joint(body, 'Head', 0, height, round ? 0 : 0.067)
    const animate = round
        ? roundling(body, head, id === 'egg')
        : id === 'dragon'
          ? dragon(body, head)
          : id === 'butterfly'
            ? butterfly(body, head)
            : furry(body, head, id === 'kitten')
    const love = heart(body)
    const shadow = new T.Mesh(
        new T.CircleGeometry(0.305, 32),
        new T.MeshBasicMaterial({ color: 0x633151, transparent: true, opacity: 0.21, depthWrite: false }),
    )
    shadow.rotation.x = -PI / 2
    shadow.position.y = 0.006
    root.add(shadow)
    freeze(root, paint())

    function pose(t, state) {
        const { bounce, activity, mood, sleep, preview, running, joy, airborne } = state
        const awake = 1 - sleep
        const breath = sin(t * (running ? 10 : 3.2))
        const float = flight ? (preview ? 0.12 : 0.42) + sin(t * 3.6) * (preview ? 0.038 : 0.072) : 0
        body.position.y = (bounce + float) * awake
        body.scale.set(1 + sleep * 0.089, 1 + breath * 0.018 - sleep * 0.14, 1)
        body.rotation.z = (id === 'chick' ? 0.099 : 0.027) * sin(t * 5) * awake
        head.position.y = height - sleep * (round ? 0.081 : flight ? 0.135 : 0.16)
        head.rotation.x = (preview ? -0.04 : -0.28) + sleep * 0.25 + (activity === 'desk' ? 0.03 : 0)
        head.rotation.y = (running ? 0 : 0.139 * sin(t * 1.78)) + sleep * 0.34
        head.rotation.z =
            (mood === 'think' || mood === 'inspect' ? 0.23 : 0) + 0.052 * sin(t * 2.8) + sleep * 0.17
        love.visible = joy > 0.07
        love.position.set(0, 1.073 + sin(t * 4) * 0.057, 0.034)
        love.rotation.z = sin(t * 8) * 0.12
        love.scale.setScalar(joy)
        shadow.visible = !preview && !airborne
        shadow.scale.set(1 - 0.61 * body.position.y, 0.76 - 0.4 * body.position.y, 1)
        if (mood === 'wave') head.rotation.z += 0.17 * sin(t * 7) * awake
        if (mood === 'stretch') head.rotation.x -= 0.16 * awake
        animate(t, state)
    }
    return { pose }
}
