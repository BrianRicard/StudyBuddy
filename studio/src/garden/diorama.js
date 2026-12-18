import * as T from 'three'
import { RoundedBoxGeometry } from 'three/addons/geometries/RoundedBoxGeometry.js'
import { bean, line, part, freeze, star } from '../buddy.js'

const { sin, cos, PI } = Math
const soilX = 0.65
function box(root, color, x, y, z, w, h, d, r = 0.04) {
    part(root, new RoundedBoxGeometry(w, h, d, 1, r), color, x, y, z)
}
function bake(root) {
    freeze(root, new T.MeshStandardMaterial({ vertexColors: true, roughness: 1 }))
    return root
}

export function makeGardenBed() {
    const bed = new T.Group()
    const oval = (color, x, y, z, w, h, d, angle = 0, detail = 10) =>
        bean(bed, color, x, y, z, w, h, d, angle, 0, detail)
    // The garden is a floating slice of meadow, with a cutaway on the near side.
    oval(0xaa6043, 0, -1.23, 0, 3.12, 0.4, 1.98, 0, 54)
    oval(0x44a669, 0, -1.12, 0, 3.25, 0.3, 2.04, 0, 54)
    oval(0x99d954, 0, -1.04, 0, 3.23, 0.26, 2.02, 0, 54)
    oval(0x61b04e, -1.46, -0.8, 0.14, 0.66, 0.034, 0.53, 0, 24)
    for (let i = 0; i < 3; i++)
        oval(0xefce93, -1.33 + i * 0.45, -0.835 - i * 0.023, 1.04 + i * 0.2, 0.24, 0.07, 0.17, 0, 16)
    // Rails, pickets and brass tacks.
    for (const y of [-0.55, 0.025]) box(bed, 0xe7ab71, 0, y, -1.27, 5.12, 0.16, 0.1)
    for (let i = -6; i <= 6; i++) {
        const x = i * 0.39
        box(bed, 0xffe4ac, x, -0.45, -1.16, 0.29, 1.42, 0.15, 0.074)
        oval(0xda9962, x, 0, -1.08, 0.038, 0.038, 0.012)
    }
    for (const s of [-1, 1]) {
        for (let i = 0; i < 4; i++) {
            const x = s * (2.56 - i * 0.36)
            oval(
                [0x36b88a, 0x51cc83, 0x79d581, 0x46ba77][i],
                x,
                -0.47,
                -1.36,
                0.55,
                0.95 + sin(i * 2) * 0.23,
                0.45,
                0,
                20,
            )
        }
        for (let i = 0; i < 5; i++) {
            const x = s * (2.25 + sin(i * 0.84) * 0.32)
            const z = -0.87 + i * 0.42
            const y = -0.25 - i * 0.073
            oval(0x399858, x, y - 0.34, z, 0.029, 0.42, 0.033)
            for (const dir of [-1, 1])
                oval(
                    dir < 0 ? 0x47b95f : 0x8bd74f,
                    x + 0.093 * dir,
                    y - 0.23,
                    z,
                    0.08,
                    0.15,
                    0.048,
                    -dir * 0.98,
                )
            const c = [0xff93bc, 0xffdb49, 0xfffcdd, 0xff7790, 0xfffbf4][i]
            for (let j = 0; j < 5; j++) {
                const a = (2 * PI * j) / 5
                oval(c, x - 0.091 * sin(a), y + 0.091 * cos(a), z, 0.061, 0.097, 0.045, a)
            }
            oval(0xffac19, x, y, z + 0.049, 0.075, 0.075, 0.043)
        }
        for (let i = 0; i < 12; i++) {
            const a = i * 0.22
            oval(
                i % 2 ? 0x5bbe57 : 0xcaff68,
                s * (2.77 - a * a * 0.35),
                -0.94 + i * 0.005,
                0.39 + 1.27 * sin(a * 0.66),
                0.042,
                0.12,
                0.05,
                sin(i * 2) * 0.7,
            )
        }
    }
    planter(bed, soilX)
    return bake(bed)
}

// The cutaway stays open so the taproot connects to the shoot in front view.
export function planter(bed, soilX, water = 'moist', rail = 0xffb766, rim = 0xffcb79) {
    const soil = { moist: 0x824334, dry: 0xc78954, soaked: 0x543445 }[water]
    box(bed, 0xd07b4d, soilX, -0.52, -0.12, 2.68, 0.99, 1.3, 0.085)
    box(bed, soil, soilX, -0.41, 0.12, 2.44, 0.81, 0.91)
    for (const s of [-1, 1]) {
        box(bed, rail, soilX + s * 1.274, -0.42, 0, 0.155, 0.96, 1.34)
        box(bed, rim, soilX + s * 1.285, 0.012, 0, 0.204, 0.134, 1.42)
        for (const y of [-0.65, -0.145])
            bean(bed, 0x9a543d, soilX + s * 1.274, y, 0.68, 0.039, 0.039, 0.014, 0, 0, 10)
    }
    box(bed, rail, soilX, -0.806, 0.609, 2.64, 0.17, 0.132)
    box(bed, rim, soilX, 0, -0.69, 2.68, 0.115, 0.174)
    for (let i = 0; i < 46; i++) {
        const x = soilX + (((i * 17) % 47) / 47 - 0.5) * 2.31
        const y = -0.37 + 0.29 * sin(i * 2.5)
        bean(bed, i % 2 ? 0xb16541 : 0x693329, x, y, 0.574, 0.015 + (i % 5) * 0.01, 0.023, 0.014, i, 0, 10)
        if (i % 2) bean(bed, 0x9c583c, x, 0, 0.29 * cos(i), 0.046, 0.024, 0.035, 0, 0, 10)
    }
}

export function makeRoots(kind, stage) {
    const roots = new T.Group()
    if (stage === 0) return roots
    const red = stage > 1 && kind === 'radish'
    const cream = 0xffe8ab
    const depth = stage === 1 ? 0.42 : 0.66
    const z = 0.615
    line(roots, cream, stage === 1 ? 0.034 : 0.027, [
        [0, 0.04, z],
        [-0.04, -0.22, z],
        [0.065, -depth * 0.8, z],
        [0.012, -depth, z],
    ])
    if (red) {
        const radius = stage === 2 ? 0.14 : 0.24
        bean(roots, 0xef3865, 0, -0.084, z, radius, radius * 1.29, 0.079)
        bean(roots, 0xff8799, -radius * 0.58, -0.075, z + 0.064, 0.028, 0.056, 0.015, -0.29)
    }
    for (const s of [-1, 1]) {
        const count = 1 + Math.min(stage - 1, 3)
        for (let i = 0; i < count; i++) {
            const y = -0.094 - i * 0.111 - 0.022 * s
            const reach = s * (stage === 1 ? 0.17 : (stage === 2 ? 0.46 : 0.85) - i * 0.12)
            const dy = 0.13 + (i % 2) * 0.075
            line(roots, cream, 0.017, [
                [y < -0.35 ? 0.04 : -0.02, y, z],
                [reach * 0.36, y - 0.065, z],
                [reach * 0.8, y - dy * 0.68, z],
                [reach, y - dy, z],
            ])
            if (stage > 1)
                line(roots, 0xffd98e, 0.011, [
                    [reach * 0.55, y - dy * 0.53, z],
                    [reach * 0.69, y - dy, z],
                    [reach * 0.8, y - dy - 0.034, z],
                ])
        }
    }
    return bake(roots)
}

export function wateringCan() {
    const can = new T.Group()
    part(can, new T.CylinderGeometry(0.213, 0.255, 0.425, 24), 0x26b6ba)
    part(can, new T.CylinderGeometry(0.244, 0.244, 0.061, 24), 0x87f4de, 0, 0.202)
    part(can, new T.TorusGeometry(0.195, 0.046, 8, 20), 0x26b6ba, 0.276, 0.046)
    line(can, 0x26b6ba, 0.068, [
        [-0.138, -0.107, 0],
        [-0.54, 0.204, 0],
    ])
    part(can, new T.CylinderGeometry(0.13, 0.075, 0.135, 20), 0xffb63d, -0.564, 0.224, 0, 0.88)
    star(can, 0, 0.006, 0.24, 0.117, 0xffdf46)
    return bake(can)
}
