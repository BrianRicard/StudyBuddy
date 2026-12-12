import { Vector3, MathUtils, CylinderGeometry } from 'three'
import { RoundedBoxGeometry } from 'three/addons/geometries/RoundedBoxGeometry.js'

const { sin, cos, PI } = Math
const { smoothstep } = MathUtils
const navy = 0x342454,
    mint = 0x29e2b5,
    sun = 0xffc830,
    berry = 0xfe5274
const up = new Vector3(0, 1, 0)

// Each prop owns its grip points in local space. Its joints can be animated
// independently while both paws stay aligned with the moving grips.
function writing(parent, { joint, part, bean }) {
    const tool = joint(parent, 'Pencil')
    function band(color, from, to, bottom, top = bottom, sides = 12) {
        part(tool, new CylinderGeometry(top, bottom, to - from, sides), color, 0, (from + to) / 2)
    }
    band(navy, 0, 0.043, 0.002, 0.015)
    band(0xffd1a2, 0.043, 0.123, 0.015, 0.049)
    band(sun, 0.123, 0.555, 0.049, 0.049, 6)
    band(0xed7227, 0.137, 0.156, 0.05)
    band(0x248aaf, 0.542, 0.612, 0.052)
    band(mint, 0.566, 0.585, 0.054)
    band(berry, 0.612, 0.673, 0.047)
    bean(tool, berry, 0, 0.673, 0, 0.047, 0.022, 0.047)
    const direction = new Vector3()
    const grip = new Vector3(0, 0.271, 0)
    const rest = new Vector3(0.289, 0.51, 0.41)
    return {
        tool,
        grips: [grip, rest],
        pose({ t, e, manual, think, joy }) {
            // The graphite point is the pivot. During the returning stroke,
            // lift it from the page before moving to the start of another row.
            const phase = (t % 2.6) / 2.6
            const x = smoothstep(phase, 0, 0.77) - smoothstep(phase, 0.8, 1)
            const stroke = manual ? e * 22 : t * 14
            const lift = manual ? 0 : sin(PI * smoothstep(phase, 0.76, 1))
            const flourish = manual ? 0.029 * sin(stroke * 0.47) : 0
            tool.position.set(
                -0.18 + 0.124 * x + 0.014 * cos(stroke) + flourish,
                0.473 + 0.053 * lift + 0.1 * think + 0.15 * joy,
                0.724 + (manual ? 0.049 : 0.03) * sin(stroke),
            )
            direction.set(-1.18 + 0.08 * sin(stroke), 0.69 + 0.12 * joy, -0.79 + 0.055 * cos(stroke))
            tool.quaternion.setFromUnitVectors(up, direction.normalize())
        },
        restingHand: 1,
    }
}

function reading(parent, { joint, star, bean, box }) {
    const tool = joint(parent, 'Storybook')
    const violet = 0x7353de
    const spread = 0.574
    const grips = []
    for (const side of [-1, 1]) {
        const cover = joint(tool, side === 1 ? 'FrontCover' : 'BackCover')
        cover.rotation.y = side * spread
        box(cover, violet, side * 0.181, 0, 0, 0.365, 0.398, 0.036)
        box(cover, 0xffefc3, side * 0.178, 0, -0.036, 0.335, 0.364, 0.048)
        box(cover, 0xfffaf1, side * 0.178, 0, -0.063, 0.331, 0.357, 0.009)
        for (let i = 0; i < 4; i++)
            box(cover, 0xb6b2ed, side * 0.17, 0.014 - i * 0.039, -0.069, i === 3 ? 0.17 : 0.227, 0.012, 0.003)
        box(cover, berry, side * 0.176, 0.102, -0.071, 0.118, 0.069, 0.006)
        for (const sy of [-1, 1]) box(cover, mint, side * 0.183, sy * 0.156, 0.019, 0.274, 0.017, 0.006)
        bean(cover, 0x5233a5, side * 0.181, 0.017, 0.022, 0.116, 0.117, 0.013)
        star(cover, side * 0.181, 0.017, 0.036, 0.096, sun, side * 0.16)
        grips.push(new Vector3(side * 0.345, -0.013, 0.018).applyQuaternion(cover.quaternion))
    }
    box(tool, berry, 0, 0, 0, 0.053, 0.396, 0.061)
    box(tool, sun, 0, -0.191, -0.041, 0.042, 0.128, 0.02)
    const page = joint(tool, 'TurningPage', 0, 0, -0.063)
    box(page, 0xfff5de, 0.152, 0, 0, 0.303, 0.345, 0.008)
    star(page, 0.184, 0.115, 0.006, 0.055, berry)
    box(page, 0xffb345, 0.295, 0, 0, 0.015, 0.343, 0.01)
    for (const y of [-0.073, -0.11]) box(page, violet, 0.148, y, 0, 0.191, 0.012, 0.011)
    return {
        tool,
        grips,
        pose({ t, e, manual, joy, think }) {
            const phase = manual ? e : t % 5.3
            const flip = smoothstep(phase, 0.045, 0.997)
            const curl = sin(PI * flip)
            page.visible = flip > 0 && flip < 1
            page.rotation.y = spread + flip * (PI - 2 * spread)
            page.rotation.x = -0.06 * curl
            tool.position.set(
                0,
                0.394 + 0.011 * sin(2.84 * t) + 0.038 * joy - 0.012 * curl,
                0.632 + 0.055 * curl,
            )
            tool.rotation.set(0.5 + 0.032 * sin(1.4 * t) - 0.065 * think, 0.054 * cos(1.5 * t), 0.062 * curl)
        },
    }
}

function gaming(parent, { joint, part, bean, box }) {
    const tool = joint(parent, 'Gamepad')
    box(tool, navy, 0, 0, 0, 0.516, 0.149, 0.214, 0.067)
    box(tool, 0x8062f6, 0, 0.033, 0.018, 0.515, 0.108, 0.2, 0.049)
    box(tool, mint, 0, 0.022, 0.117, 0.121, 0.033, 0.014)
    const buttons = [],
        grips = []
    for (const side of [-1, 1]) {
        const x = 0.178 * side
        bean(tool, side === -1 ? 0x24caef : berry, x, 0.002, -0.042, 0.112, 0.091, 0.158, 0, -0.26 * side)
        const button = joint(tool, side === -1 ? 'DPad' : 'JumpButton', x, 0.097, 0.026)
        if (side === -1) {
            box(button, navy, 0, 0, 0, 0.107, 0.037, 0.038)
            box(button, navy, 0, 0, 0, 0.038, 0.038, 0.107)
        } else {
            part(button, new CylinderGeometry(0.046, 0.046, 0.045, 18), sun)
        }
        buttons.push(button)
        grips.push(new Vector3(0.251 * side, 0, -0.034))
    }
    return {
        tool,
        grips,
        pose({ t, e, manual, joy, think }) {
            const jumpPress = manual ? sin(PI * smoothstep(e, 0, 0.34)) : 0
            const tilt = 0.19 + 0.14 * sin(t * 3.8) + joy * 0.17 * sin(e * 14)
            tool.position.set(
                -0.029 + 0.027 * sin(t * 3.8),
                0.364 + 0.018 * sin(t * 4.6) + 0.069 * joy + 0.042 * jumpPress,
                0.49,
            )
            tool.rotation.set(-0.128 + 0.26 * jumpPress - 0.11 * think, -0.475 + 0.05 * sin(t * 2), tilt)
            for (let i = 0; i < 2; i++) {
                const press = i && manual ? jumpPress : Math.max(0, sin(t * (i ? 7 : 5))) ** 4
                buttons[i].position.y = 0.106 - 0.024 * press
                grips[i].y = 0.052 + 0.031 * press
                grips[i].x = (i ? 1 : -1) * (0.257 - 0.041 * press)
            }
        },
    }
}

export function buildActivity(activity, parent, builders, material) {
    const build = { desk: writing, tv: gaming, bed: reading }[activity]
    const prop = build(parent, {
        ...builders,
        box(node, color, x, y, z, width, height, depth, bevel = 0.011) {
            builders.part(node, new RoundedBoxGeometry(width, height, depth, 1, bevel), color, x, y, z)
        },
    })
    builders.freeze(prop.tool, material)
    return prop
}
