import * as THREE from 'three'
import { RoundedBoxGeometry } from 'three/addons/geometries/RoundedBoxGeometry.js'
import { meshKit } from './buddy.js'
import { cheekDepth, silhouettes } from './silhouettes.js'

const { line, part, profile, star } = meshKit
const { PI, sin, cos } = Math
const sides = [-1, 1]
const white = 0xfff8e8,
    ink = 0x302340,
    navy = 0x273b72,
    blue = 0x3783f6,
    sky = 0x65dcff,
    teal = 0x15b6a0,
    mint = 0x83f1c7,
    leaf = 0x6abc53,
    yellow = 0xffc137,
    lemon = 0xffe58a,
    orange = 0xf58637,
    red = 0xe63c52,
    pink = 0xff86b2,
    berry = 0xb11b59,
    violet = 0x7349c6,
    lilac = 0xc6a3ff,
    tan = 0xe8a461,
    cocoa = 0x854339

// A bead seen at tablet scale uses fewer triangles than a hat brim.
function bean(p, c, x, y, z, w, h, d, roll = 0, yaw = 0, segments) {
    const size = Math.max(w, h, d)
    meshKit.bean(
        p,
        c,
        x,
        y,
        z,
        w,
        h,
        d,
        roll,
        yaw,
        segments ?? (size < 0.044 ? 8 : size < 0.09 ? 12 : size < 0.19 ? 16 : 20),
    )
}
function dot(p, c, x, y, z, r) {
    bean(p, c, x, y, z, r, r, r, 0, 0, 10)
}
function box(p, c, x, y, z, w, h, d, r) {
    part(p, new RoundedBoxGeometry(w, h, d, 2, r), c, x, y, z)
}
function badge(p, c, x, y, z, shape, roll = 0) {
    const path = new THREE.Shape(shape.map(([x, y]) => new THREE.Vector2(x, y)))
    path.closePath()
    part(
        p,
        new THREE.ExtrudeGeometry(path, {
            depth: 0.012,
            bevelThickness: 0.006,
            bevelSize: 0.005,
            bevelSegments: 1,
        }),
        c,
        x,
        y,
        z,
        roll,
    )
}
function petals(p, x, y, z, r, c, center = yellow) {
    for (let i = 0; i < 5; i++) {
        const a = (i * PI * 2) / 5
        bean(p, c, x - sin(a) * r * 0.55, y + cos(a) * r * 0.55, z, r * 0.36, r * 0.5, r * 0.21, a, 0, 10)
    }
    dot(p, center, x, y, z + 0.012, r * 0.34)
}
function snowflake(p, x, y, z, r) {
    const branch = [
        [-0.05, 0.14], [-0.05, 0.52], [-0.24, 0.65], [-0.21, 0.71], [-0.05, 0.64],
        [0, 1], [0.05, 0.64], [0.21, 0.71], [0.24, 0.65], [0.05, 0.52], [0.05, 0.14],
    ].map(([u, v]) => [u * r, v * r])
    for (let i = 0; i < 6; i++) badge(p, sky, x, y, z, branch, (PI * i) / 3)
    dot(p, white, x, y, z + 0.01, r * 0.36)
    dot(p, blue, x, y, z + r * 0.36, r * 0.18)
}
function bow(p, x, y, z, r, c, center) {
    for (const s of sides) {
        bean(p, c, x + s * r * 0.55, y + r * 0.25, z, r * 0.56, r * 0.38, r * 0.2, s * 0.33)
        bean(p, c, x + s * r * 0.46, y - r * 0.22, z, r * 0.46, r * 0.29, r * 0.17, -s * 0.4)
    }
    dot(p, center, x, y, z + r * 0.12, r * 0.29)
}

export function hat(p, id) {
    p.position.set(0, 0.366, 0.036)
    if (id === 'straw_hat') {
        // Shorter brim at the back leaves room for long ears and horns.
        part(
            p,
            profile([
                [-0.014, 0.25], [-0.003, 0.451, 0.363, 0, 0.054],
                [0.018, 0.486, 0.406, 0, 0.067], [0.035, 0.479, 0.401, 0, 0.063],
                [0.068, 0.329], [0.18, 0.294], [0.228, 0.256], [0.244, 0.201], [0.244, 0],
            ]),
            (_, y) => (y < 0.03 ? tan : lemon),
        )
        part(p, profile([[0.058, 0.337], [0.136, 0.316]]), teal)
        bean(p, leaf, 0.129, 0.128, 0.318, 0.038, 0.088, 0.019, 1.1)
        bean(p, leaf, 0.283, 0.087, 0.231, 0.042, 0.086, 0.028, -1.2, 0.57)
        petals(p, 0.207, 0.14, 0.282, 0.097, yellow, cocoa)
        return
    }
    if (id === 'grad_cap') {
        part(p, profile([[-0.025, 0.312], [0.03, 0.35], [0.161, 0.303]]), navy)
        part(p, profile([[-0.008, 0.331], [0.016, 0.346]]), yellow)
        part(p, new RoundedBoxGeometry(0.713, 0.058, 0.713, 2, 0.02), ink, 0, 0.176, 0, 0, PI / 4)
        line(p, yellow, 0.012, [
            [0, 0.215, 0], [0.318, 0.211, 0.174], [0.391, 0.172, 0.228], [0.416, 0.082, 0.254],
        ])
        dot(p, yellow, 0, 0.215, 0, 0.038)
        dot(p, orange, 0.416, 0.082, 0.254, 0.032)
        part(p, new THREE.CylinderGeometry(0.018, 0.051, 0.114, 12), yellow, 0.416, 0.01, 0.254)
        return
    }
    if (id === 'octopus_hat' || id === 'penguin_hat') {
        const penguin = id === 'penguin_hat'
        part(p, profile([
            [-0.032, 0], [-0.032, 0.319], [0.023, 0.353], [0.098, 0.349], [0.165, 0.327],
            [0.232, 0.271], [0.29, 0.191], [0.329, 0.088], [0.338, 0],
        ]), penguin ? navy : 0xff7280)
        for (const s of sides) {
            if (penguin) {
                bean(p, white, s * 0.093, 0.111, 0.286, 0.154, 0.136, 0.072, 0, s * 0.3)
                bean(p, navy, s * 0.334, 0.028, 0.084, 0.061, 0.119, 0.092, s * 0.68)
            }
            const eyeDepth = penguin ? 0.352 : 0.327
            bean(p, ink, s * 0.112, 0.134, eyeDepth, 0.03, 0.039, 0.022)
            dot(p, white, s * 0.112 - 0.008, 0.147, eyeDepth + 0.016, 0.011)
            bean(p, penguin ? pink : berry, s * 0.162, 0.083, eyeDepth - 0.012, 0.039, 0.019, 0.018, 0, s * 0.41)
        }
        if (penguin) {
            bean(p, orange, 0, 0.096, 0.367, 0.054, 0.029, 0.034)
            part(p, profile([[-0.034, 0.318], [-0.025, 0.37], [0.029, 0.375], [0.047, 0.35]]), red)
            dot(p, red, 0, 0.361, 0, 0.082)
        } else {
            part(p, new THREE.TorusGeometry(0.037, 0.019, 8, 16), berry, 0, 0.109, 0.351)
            for (let i = 0; i < 8; i++) {
                const a = (i + 0.5) * PI / 4
                bean(p, 0xff7280, 0.316 * sin(a), 0.004, 0.316 * cos(a), 0.108, 0.074, 0.126, 0, a)
                bean(p, pink, 0.4 * sin(a), -0.013, 0.4 * cos(a), 0.044, 0.026, 0.046, 0, a)
            }
            for (const i of [-1, 0, 1]) dot(p, lemon, i * 0.049, 0.27 - 0.008 * i * i, 0.225, i ? 0.018 : 0.025)
        }
        return
    }
    if (id === 'berry_beret') {
        p.rotation.z = -0.13
        part(
            p,
            profile([
                [-0.022, 0.285],
                [0.018, 0.333],
                [0.087, 0.418],
                [0.143, 0.423],
                [0.189, 0.387],
                [0.213, 0.319],
                [0.242, 0.184],
                [0.248, 0],
            ]),
            red,
        )
        part(
            p,
            profile([
                [-0.022, 0.308],
                [-0.01, 0.337],
                [0.031, 0.345],
                [0.048, 0.318],
            ]),
            berry,
        )
        bean(p, berry, 0, 0.256, 0, 0.044, 0.046, 0.044)
        for (const s of sides) bean(p, leaf, s * 0.071, 0.302, 0, 0.045, 0.092, 0.037, -s * 1.08)
        for (const s of sides) bean(p, lemon, s * 0.06, 0.142, 0.416, 0.015, 0.025, 0.011, -s * 0.31)
        petals(p, 0.218, 0.12, 0.373, 0.069, white)
        return
    }
    if (id === 'lemon_pom') {
        bean(p, yellow, 0, 0.031, 0, 0.337, 0.258, 0.333)
        part(
            p,
            profile([
                [-0.025, 0.282],
                [-0.014, 0.357],
                [0.035, 0.383],
                [0.114, 0.364],
                [0.14, 0.313],
            ]),
            orange,
        )
        for (let i = 0; i < 22; i++) {
            const a = (i * PI) / 11
            bean(p, yellow, 0.362 * sin(a), 0.058, 0.362 * cos(a), 0.032, 0.073, 0.032, 0, 0, 10)
        }
        dot(p, white, 0, 0.322, 0, 0.116)
        return
    }
    if (id === 'sprout_hat') {
        bean(p, leaf, 0, 0.042, 0, 0.35, 0.101, 0.334)
        line(p, teal, 0.026, [
            [0, 0.11, 0],
            [0.03, 0.226, 0],
            [0, 0.316, 0],
        ])
        for (const s of sides)
            bean(p, s < 0 ? leaf : mint, s * 0.125, 0.31, 0, 0.079, 0.157, 0.061, -s * 0.99)
        petals(p, -0.155, 0.08, 0.319, 0.077, white)
        return
    }
    if (id === 'baker') {
        part(
            p,
            profile([
                [0, 0.322],
                [0.152, 0.298],
                [0.218, 0.341],
                [0.248, 0],
            ]),
            white,
        )
        part(
            p,
            profile([
                [0.01, 0.326],
                [0.071, 0.321],
            ]),
            pink,
        )
        for (let i = 0; i < 7; i++) {
            const a = (2 * PI * i) / 7
            bean(p, white, 0.213 * sin(a), 0.254, 0.203 * cos(a), 0.162, 0.155, 0.147)
        }
        bean(p, white, 0, 0.308, 0, 0.248, 0.15, 0.246)
        bow(p, 0, 0.05, 0.329, 0.084, red, yellow)
        return
    }
    if (id === 'pudding') {
        bean(p, white, 0, 0.019, 0, 0.391, 0.047, 0.383)
        part(
            p,
            profile([
                [0.033, 0.297],
                [0.054, 0.331],
                [0.121, 0.319],
                [0.248, 0.262],
                [0.281, 0.226],
                [0.288, 0],
            ]),
            yellow,
        )
        bean(p, cocoa, 0, 0.271, 0, 0.267, 0.056, 0.267)
        for (let i = 0; i < 7; i++) {
            const a = (2 * PI * i) / 7
            bean(
                p,
                cocoa,
                0.249 * sin(a),
                0.246,
                0.249 * cos(a),
                0.041,
                0.047 + 0.027 * cos(2 * a),
                0.035,
                0,
                a,
            )
        }
        dot(p, red, 0, 0.365, 0, 0.077)
        line(p, leaf, 0.012, [
            [0, 0.413, 0],
            [-0.017, 0.47, 0],
            [-0.058, 0.494, 0],
        ])
        bean(p, white, 0.057, 0.188, 0.299, 0.019, 0.039, 0.01, -0.2)
        return
    }
    if (id === 'lily_pad') {
        bean(p, teal, 0, 0.015, 0.03, 0.435, 0.044, 0.406)
        bean(p, leaf, 0, 0.038, 0, 0.358, 0.222, 0.343)
        for (const s of sides) {
            dot(p, leaf, s * 0.169, 0.205, 0.147, 0.102)
            dot(p, white, s * 0.169, 0.216, 0.186, 0.088)
            dot(p, ink, s * 0.169, 0.219, 0.248, 0.041)
            dot(p, white, s * 0.158, 0.232, 0.285, 0.011)
            bean(p, pink, s * 0.154, 0.107, 0.302, 0.042, 0.018, 0.018)
        }
        line(p, ink, 0.009, [
            [-0.076, 0.142, 0.303],
            [0, 0.114, 0.337],
            [0.076, 0.142, 0.303],
        ])
        return
    }
    if (id === 'toadstool') {
        bean(p, white, 0, 0.017, 0, 0.438, 0.067, 0.417)
        bean(p, red, 0, 0.078, 0, 0.455, 0.254, 0.44)
        for (let i = 0; i < 8; i++) {
            const a = (2 * PI * i) / 8
            bean(p, white, 0.425 * sin(a), 0.161, 0.409 * cos(a), 0.07, 0.058, 0.033, 0, a)
        }
        for (const s of sides) bean(p, white, s * 0.148, 0.295, 0, 0.082, 0.034, 0.112, -s * 0.186)
        return
    }
    if (id === 'party_cone') {
        part(
            p,
            profile([
                [0.004, 0.311],
                [0.478, 0.048],
                [0.53, 0],
            ]),
            violet,
        )
        for (const [i, color] of [pink, sky, yellow].entries()) {
            const h = 0.069 + 0.132 * i,
                r = 0.279 - i * 0.073
            part(
                p,
                profile([
                    [h, r],
                    [h + 0.071, r - 0.039],
                ]),
                color,
            )
        }
        dot(p, pink, 0, 0.504, 0, 0.077)
        star(p, 0, 0.229, 0.193, 0.085, white, 0.19, -0.5)
        return
    }
    if (id === 'saturn') {
        bean(p, violet, 0, 0.097, 0, 0.317, 0.264, 0.317)
        const orbit = new THREE.TorusGeometry(0.412, 0.048, 10, 48)
        part(p, orbit.rotateX(PI / 2).scale(1, 0.35, 1), yellow, 0, 0.102, 0, 0.234)
        dot(p, sky, 0.442, 0.216, 0, 0.062)
        star(p, 0.141, 0.212, 0.263, 0.057, lemon, 0.224)
        star(p, -0.033, 0.26, 0.245, 0.035, white, -0.112)
        star(p, -0.199, 0.042, 0.237, 0.047, pink)
        return
    }
    if (id === 'swan_tiara') {
        part(
            p,
            profile([
                [0, 0.274],
                [0.018, 0.34],
                [0.069, 0.344],
                [0.088, 0.273],
            ]),
            yellow,
        )
        for (const s of sides) {
            for (let i = 0; i < 3; i++) {
                bean(
                    p,
                    white,
                    s * (0.175 + i * 0.052),
                    0.131 + i * 0.055,
                    0.245,
                    0.152,
                    0.048,
                    0.048,
                    s * (0.41 + 0.151 * i),
                )
            }
            dot(p, lemon, s * 0.144, 0.088, 0.309, 0.042)
        }
        bean(p, lemon, 0, 0.148, 0.293, 0.105, 0.158, 0.056)
        bean(p, sky, 0, 0.153, 0.329, 0.076, 0.121, 0.053)
        dot(p, white, -0.017, 0.19, 0.371, 0.023)
        star(p, 0, 0.316, 0.287, 0.064, yellow)
    }
}

// Glasses sit on two tangent planes. Each temple curves back to the head,
// leaving the eye and smile joints free to blink or react inside the rims.
const rims = {
    apple_specs: red,
    bloom_specs: berry,
    snow_specs: blue,
    readers: ink,
    gumdrop: pink,
    square: navy,
    rose_gold: 0xe9845b,
    sundae: teal,
    heart_specs: red,
    hex_specs: yellow,
    bubble: blue,
    cat_specs: violet,
    superstar: yellow,
}
function rim(p, c, s, yaw, vertices, r) {
    const curve = new THREE.CatmullRomCurve3(
        vertices.map(([x, y]) => new THREE.Vector3(x * s, y, 0)),
        true,
    )
    part(p, new THREE.TubeGeometry(curve, 48, r, 8, true), c, 0.224 * s, 0, 0.487, 0, yaw)
}
export function glasses(p, id, animal) {
    const { snout, eyes } = silhouettes[animal] ?? silhouettes.bunny
    // Move the front rims clear of the muzzle while keeping the temples on the head.
    p.scale.z = 1 + snout * 1.4
    p.scale.y = 1 + Math.max(0, eyes[1] - 1) * 0.5
    const c = rims[id]
    const radius = id === 'rose_gold' ? 0.012 : id === 'bubble' ? 0.032 : 0.019
    line(p, c, radius * 0.84, [
        [-0.081, 0.011, 0.534],
        [0, 0.039, 0.533],
        [0.081, 0.011, 0.534],
    ])
    for (const s of sides) {
        const yaw = 0.32 * s
        line(p, c, id === 'bubble' ? 0.03 : 0.013, [
            [0.361 * s, 0.017, 0.438],
            [0.485 * s, 0.018, 0.326],
            [0.567 * s, 0.024, 0.175],
            [0.575 * s, 0.021, 0.027],
        ])
        dot(p, id === 'rose_gold' ? white : yellow, 0.375 * s, 0.024, 0.439, 0.02)
        if (id === 'apple_specs') {
            rim(p, c, s, yaw, [
                [-0.148, 0.023], [-0.111, 0.115], [-0.055, 0.135], [0, 0.121],
                [0.069, 0.139], [0.149, 0.055], [0.12, -0.067], [0.066, -0.143],
                [0, -0.128], [-0.063, -0.143], [-0.113, -0.078],
            ], radius)
            bean(p, cocoa, 0.212 * s, 0.148, 0.495, 0.014, 0.049, 0.014, s * 0.33)
            bean(p, leaf, 0.258 * s, 0.16, 0.49, 0.022, 0.052, 0.016, -s * 1.02, yaw)
        } else if (id === 'bloom_specs') {
            const petalsRim = Array.from({ length: 24 }, (_, i) => {
                const a = (i * PI) / 12
                const r = 0.142 + 0.019 * cos(6 * a)
                return [r * cos(a), r * sin(a) * 1.08]
            })
            rim(p, c, s, yaw, petalsRim, radius)
            petals(p, 0.354 * s, 0.081, 0.459, 0.054, pink)
        } else if (id === 'snow_specs') {
            rim(p, c, s, yaw, [
                [-0.147, 0.052], [-0.132, 0.093], [0, 0.129], [0.165, 0.082],
                [0.116, -0.058], [0.009, -0.156], [-0.109, -0.073],
            ], radius)
            for (const i of [-1, 0, 1]) {
                bean(p, i ? sky : white, (0.377 + 0.018 * i) * s, 0.095 - 0.019 * i,
                    0.45, 0.019, i ? 0.049 : 0.07, 0.02, -s * (0.71 + i * 0.53), yaw)
            }
        } else if (id === 'square' || id === 'cat_specs') {
            const cat = id === 'cat_specs'
            rim(
                p,
                c,
                s,
                yaw,
                [
                    [-0.137, 0],
                    [-0.124, 0.098],
                    [-0.053, 0.127],
                    [0.063, 0.127],
                    [cat ? 0.172 : 0.143, cat ? 0.147 : 0.095],
                    [0.143, 0],
                    [0.115, -0.103],
                    [0, -0.124],
                    [-0.119, -0.104],
                ],
                radius,
            )
            if (cat) star(p, 0.411 * s, 0.133, 0.443, 0.042, pink, 0.314 * s)
        } else if (id === 'heart_specs') {
            rim(
                p,
                c,
                s,
                yaw,
                [
                    [0, 0.082],
                    [-0.086, 0.132],
                    [-0.149, 0.079],
                    [-0.144, -0.005],
                    [0, -0.153],
                    [0.144, -0.005],
                    [0.149, 0.079],
                    [0.086, 0.132],
                ],
                radius,
            )
        } else if (id === 'hex_specs' || id === 'superstar') {
            const points = id === 'hex_specs' ? 6 : 10
            const vertices = Array.from({ length: points }, (_, i) => {
                const a = (i * 2 * PI) / points
                const r = points === 6 ? 0.155 : i % 2 ? 0.113 : 0.185
                return [r * sin(a), r * cos(a)]
            })
            rim(p, c, s, yaw, vertices, radius)
            if (id === 'superstar') star(p, 0.415 * s, 0.101, 0.453, 0.038, white, 0.3 * s)
        } else {
            const oval = id === 'gumdrop' || id === 'sundae' || id === 'bubble'
            const h = oval ? 0.115 : 0.14
            part(
                p,
                new THREE.TorusGeometry(0.146, radius, 8, 32).scale(1, h / 0.146, 1),
                c,
                0.224 * s,
                0,
                0.487,
                0,
                yaw,
            )
            if (id === 'sundae') {
                bean(p, navy, 0.224 * s, 0, 0.488, 0.148, h, 0.027, 0, yaw)
                bean(p, sky, 0.224 * s - 0.045, 0.055, 0.527, 0.034, 0.012, 0.01, 0.421, yaw)
            }
            if (id === 'bubble') {
                part(
                    p,
                    new THREE.TorusGeometry(0.145, 0.014, 8, 32).scale(1, 0.8, 1),
                    sky,
                    0.234 * s,
                    0,
                    0.518,
                    0,
                    yaw,
                )
            }
        }
    }
}

// Pins share a spot above the left temple between the hat and the glasses.
// Seat the clasp in the fur. A fixed depth hides the pin on wider faces.
export function pin(p, id, animal) {
    const x = -0.37, y = 0.235
    const surface = cheekDepth(silhouettes[animal] ?? silhouettes.bunny, x, y)
    p.position.set(x, y, surface + 0.025)
    p.rotation.set(-0.531, -0.65, 0.135, 'YXZ')
    bean(p, cocoa, id === 'luna_pin' ? -0.069 : 0, 0, -0.021, 0.012, 0.012, 0.026)
    if (id === 'pencil_pin') {
        p.rotation.z = -0.72
        box(p, yellow, 0, 0, 0, 0.064, 0.138, 0.036, 0.009)
        box(p, orange, 0.021, 0, 0.017, 0.014, 0.128, 0.005, 0.002)
        box(p, pink, 0, 0.084, 0, 0.063, 0.045, 0.036, 0.011)
        box(p, navy, 0, 0.064, 0, 0.067, 0.022, 0.042, 0.006)
        badge(p, tan, 0, -0.066, -0.005, [[-0.026, 0], [0, -0.049], [0.026, 0]])
        dot(p, ink, 0, -0.109, 0, 0.011)
    }
    if (id === 'snow_pin') snowflake(p, 0, 0, 0, 0.105)
    if (id === 'anchor_pin') {
        part(p, new THREE.TorusGeometry(0.024, 0.011, 8, 16), yellow, 0, 0.075, 0)
        box(p, navy, 0, -0.011, 0, 0.035, 0.132, 0.031, 0.009)
        box(p, red, 0, 0.019, 0.005, 0.108, 0.026, 0.031, 0.011)
        for (const s of sides) {
            line(p, navy, 0.016, [[0, -0.075, 0], [0.056 * s, -0.061, 0], [0.085 * s, -0.027, 0]])
            badge(p, navy, 0.083 * s, -0.031, -0.004, [[-0.021, 0], [0, 0.03], [0.021, 0]], -s * 0.51)
        }
    }
    if (id === 'red_bow') bow(p, 0, 0, 0, 0.104, red, yellow)
    if (id === 'daisy') petals(p, 0, 0, 0, 0.101, white)
    if (id === 'peach_heart') {
        badge(p, red, 0, 0, 0, [
            [0, 0.049],
            [-0.045, 0.081],
            [-0.081, 0.067],
            [-0.097, 0.026],
            [-0.084, -0.022],
            [0, -0.091],
            [0.084, -0.022],
            [0.097, 0.026],
            [0.081, 0.067],
            [0.045, 0.081],
        ])
        bean(p, pink, -0.052, 0.043, 0.019, 0.02, 0.012, 0.007, 0.46)
    }
    if (id === 'cherries') {
        for (const s of sides) {
            line(p, leaf, 0.009, [
                [s * 0.054, -0.042, 0],
                [s * 0.035, 0.028, 0],
                [0, 0.077, 0],
            ])
            dot(p, red, s * 0.054, -0.044, 0, 0.048)
            dot(p, white, s * 0.054 - 0.013, -0.031, 0.041, 0.01)
        }
        bean(p, leaf, 0.043, 0.064, 0, 0.065, 0.027, 0.019, -0.393)
    }
    if (id === 'sparkle') {
        star(p, 0, 0, 0, 0.091, yellow, -0.102)
        star(p, 0.088, 0.064, 0, 0.042, white)
        star(p, -0.075, -0.063, 0, 0.034, pink, 0.395)
    }
    if (id === 'rainbow_pin') {
        for (const [i, c] of [red, yellow, mint, blue].entries()) {
            part(p, new THREE.TorusGeometry(0.098 - i * 0.022, 0.014, 8, 20, PI), c, 0, -0.037, 0)
        }
        for (const s of sides) dot(p, white, 0.069 * s, -0.041, 0.011, 0.041)
    }
    if (id === 'butterfly_pin') {
        for (const s of sides) {
            bean(p, violet, s * 0.063, 0.036, 0, 0.05, 0.073, 0.02, -s * 0.71)
            bean(p, pink, s * 0.056, 0.033, 0.012, 0.031, 0.052, 0.021, -s * 0.71)
            bean(p, blue, s * 0.053, -0.044, 0, 0.049, 0.037, 0.02, -s * 0.48)
            dot(p, sky, s * 0.054, -0.044, 0.017, 0.022)
        }
        bean(p, yellow, 0, 0, 0.02, 0.021, 0.064, 0.022)
    }
    if (id === 'carrot_pin') {
        p.rotation.z = -0.45
        part(
            p,
            profile(
                [
                    [-0.119, 0],
                    [-0.079, 0.029],
                    [0.009, 0.059],
                    [0.035, 0.055],
                    [0.052, 0],
                ],
                16,
            ),
            orange,
        )
        for (const s of sides) bean(p, leaf, s * 0.025, 0.068, 0, 0.024, 0.051, 0.02, -s * 0.462)
        bean(p, lemon, 0.021, 0.012, 0.054, 0.021, 0.007, 0.006)
        bean(p, lemon, -0.016, -0.036, 0.04, 0.015, 0.006, 0.005)
    }
    if (id === 'maple_pin') {
        badge(p, red, 0, 0, 0, [
            [-0.015, -0.1],
            [-0.012, -0.058],
            [-0.076, -0.061],
            [-0.061, -0.044],
            [-0.111, 0.004],
            [-0.082, 0.006],
            [-0.083, 0.042],
            [-0.038, 0.019],
            [-0.054, 0.084],
            [-0.022, 0.071],
            [0, 0.114],
            [0.022, 0.071],
            [0.054, 0.084],
            [0.038, 0.019],
            [0.083, 0.042],
            [0.082, 0.006],
            [0.111, 0.004],
            [0.061, -0.044],
            [0.076, -0.061],
            [0.012, -0.058],
            [0.015, -0.1],
        ])
        line(p, orange, 0.008, [
            [0, -0.087, 0.018],
            [0, 0.042, 0.018],
        ])
    }
    if (id === 'fish_pin') {
        bean(p, sky, -0.022, 0, 0, 0.094, 0.061, 0.025)
        badge(p, blue, 0.048, 0, 0, [
            [0, 0],
            [0.067, 0.058],
            [0.067, -0.058],
        ])
        dot(p, ink, -0.063, 0.008, 0.022, 0.013)
        bean(p, blue, -0.014, -0.014, 0.021, 0.029, 0.014, 0.013, 0.211)
    }
    if (id === 'bamboo_pin' || id === 'leaf_pin') {
        const bamboo = id === 'bamboo_pin'
        p.rotation.z = bamboo ? 0.523 : -0.601
        for (const s of sides) {
            for (let j = 0; j < (bamboo ? 1 : 3); j++) {
                bean(
                    p,
                    s < 0 ? leaf : teal,
                    s * 0.036,
                    0.033 - j * 0.046,
                    0,
                    0.031,
                    0.074 - j * 0.01,
                    0.02,
                    -s * 0.724,
                )
            }
        }
        line(p, bamboo ? leaf : lemon, bamboo ? 0.018 : 0.008, [
            [0, -0.112, 0.005],
            [0, 0.08, 0.016],
        ])
        if (bamboo) dot(p, teal, 0, -0.038, 0.006, 0.021)
    }
    if (id === 'cookie_pin') {
        bean(p, tan, 0, 0, 0, 0.098, 0.098, 0.025)
        for (const [x, y] of [
            [-0.05, 0.032],
            [0.022, 0.063],
            [0.002, -0.009],
            [0.059, -0.031],
            [-0.034, -0.059],
        ])
            dot(p, cocoa, x, y, 0.021, 0.016)
    }
    if (id === 'quill_pin') {
        p.rotation.z = -0.577
        bean(p, sky, 0, 0.019, 0, 0.05, 0.102, 0.019)
        line(p, navy, 0.009, [
            [0, -0.111, 0.018],
            [0, 0.081, 0.021],
        ])
        for (const s of sides)
            line(p, white, 0.007, [
                [0, -0.044, 0.019],
                [0.038 * s, 0.003, 0.019],
            ])
    }
    if (id === 'shell_pin') {
        for (let i = -2; i <= 2; i++)
            bean(p, i % 2 ? pink : berry, 0.034 * i, 0.01, 0, 0.033, 0.09, 0.025, -0.345 * i)
        dot(p, white, 0, -0.056, 0.033, 0.041)
    }
    if (id === 'bolt_pin')
        badge(p, yellow, 0, 0, 0, [
            [0.057, 0.111],
            [-0.073, -0.019],
            [0, -0.014],
            [-0.051, -0.116],
            [0.084, 0.025],
            [0.012, 0.022],
        ])
    if (id === 'ice_pin') {
        part(
            p,
            profile(
                [
                    [-0.12, 0],
                    [0.006, 0.056],
                    [0.008, 0],
                ],
                12,
            ),
            tan,
        )
        for (let i = 0; i < 3; i++)
            bean(
                p,
                i === 1 ? white : pink,
                0,
                0.015 + 0.035 * i,
                0,
                0.077 - 0.019 * i,
                0.039,
                0.062 - 0.014 * i,
            )
    }
    if (id === 'luna_pin') {
        const arc = []
        for (let i = 0; i <= 16; i++) {
            const a = PI * (0.347 + (i * 1.306) / 16)
            arc.push([cos(a) * 0.102, sin(a) * 0.102])
        }
        for (let i = 16; i >= 0; i--) {
            const a = PI * (0.515 + (i * 0.97) / 16)
            arc.push([cos(a) * 0.093 + 0.051, sin(a) * 0.092])
        }
        badge(p, yellow, 0, 0, 0, arc)
        star(p, 0.055, 0.011, 0.011, 0.052, white, 0.177)
    }
    if (id === 'gem_pin') {
        for (let i = -1; i <= 1; i++)
            part(
                p,
                new THREE.OctahedronGeometry(0.056).scale(1, i ? 1.36 : 2, 1),
                i ? sky : violet,
                0.057 * i,
                i ? -0.014 : 0,
                i ? 0 : 0.021,
                -i * 0.417,
            )
        star(p, 0.057, 0.069, 0.045, 0.034, yellow)
    }
}

const fabrics = {
    overalls: [0x4b8bdb, lemon, navy],
    argyle: [0x942a58, white, 0xf69f83],
    dive_suit: [navy, teal, yellow],
    frost_dress: [lilac, white, blue],
    sailor: [blue, white, red],
    sunny: [yellow, orange, lemon],
    honeybee: [yellow, ink, white],
    varsity: [red, white, navy],
    sprinkles: [pink, white, berry],
    tux: [ink, white, red],
    ladybug: [red, ink, white],
    stargazer: [violet, lilac, lemon],
    raincoat: [yellow, teal, white],
    sakura: [white, pink, berry],
    orbit_suit: [white, navy, orange],
    mermaid: [teal, mint, lilac],
}

const skirtStyles = ['sprinkles', 'sakura', 'mermaid', 'frost_dress']

export function sleeves(p, id) {
    const [cloth, trim] = fabrics[id]
    const baseball = ['varsity', 'overalls', 'argyle'].includes(id)
    const puff = skirtStyles.includes(id)
    bean(p, baseball ? trim : cloth, 0, -0.061, 0, puff ? 0.126 : 0.111, 0.13, puff ? 0.131 : 0.114)
    if (!puff)
        part(
            p,
            profile(
                [
                    [-0.176, 0.096],
                    [-0.157, 0.106],
                    [-0.115, 0.111],
                    [-0.109, 0.098],
                ],
                18,
            ),
            baseball ? cloth : trim,
        )
}

// Closely spaced seam rings keep stripes crisp without requiring textures.
// The vest ends above the feet, so a skirt can flare without hiding the shoes.
export function outfit(p, id) {
    const [cloth, trim, accent] = fabrics[id]
    const skirt = skirtStyles.includes(id)
    const stripe = (y) => id === 'honeybee' && ((y >= -0.087 && y <= -0.017) || (y >= 0.056 && y <= 0.125))
    part(
        p,
        profile([
            [-0.215, 0.235, 0.255],
            [-0.201, 0.29, 0.268],
            [-0.158, 0.317, 0.286],
            [-0.101, 0.335, 0.293],
            [-0.089, 0.339, 0.296],
            [-0.086, 0.34, 0.298],
            [-0.019, 0.347, 0.311],
            [-0.015, 0.347, 0.311],
            [0.043, 0.345, 0.306],
            [0.053, 0.344, 0.305],
            [0.059, 0.343, 0.305],
            [0.122, 0.332, 0.291],
            [0.128, 0.33, 0.29],
            [0.19, 0.303, 0.245],
            [0.22, 0.263, 0.206],
        ]),
        (_, y) => (stripe(y) ? trim : cloth),
    )
    // Neckline and hem.
    part(
        p,
        profile([
            [0.103, 0.328, 0.292],
            [0.133, 0.362, 0.317],
            [0.178, 0.355, 0.306],
            [0.212, 0.274, 0.225],
        ]),
        trim,
    )
    if (skirt) {
        const scallop = profile(
            [
                [-0.222, 0.347, 0.297],
                [-0.215, 0.391, 0.338],
                [-0.19, 0.393, 0.339],
                [-0.17, 0.377, 0.325],
                [-0.165, 0.376, 0.323],
                [-0.095, 0.34, 0.298],
                [-0.075, 0.341, 0.3],
            ],
            60,
        )
        const v = scallop.attributes.position
        for (let i = 0; i < v.count; i++) {
            const a = (PI * i) / 3
            const pleat = (0.018 * sin(a) * Math.max(0, -v.getY(i) - 0.075)) / 0.145
            v.setXYZ(i, v.getX(i) * (1 + pleat), v.getY(i) + pleat, v.getZ(i) * (1 + pleat))
        }
        scallop.computeVertexNormals()
        part(p, scallop, (_, y, z, i) => (i < 240 ? trim : cloth))
        part(
            p,
            profile([
                [-0.098, 0.349, 0.308],
                [-0.033, 0.349, 0.314],
            ]),
            accent,
        )
    } else {
        part(
            p,
            profile([
                [-0.207, 0.287, 0.258],
                [-0.201, 0.305, 0.278],
                [-0.186, 0.313, 0.29],
                [-0.147, 0.332, 0.298],
                [-0.136, 0.326, 0.288],
            ]),
            trim,
        )
    }
    if (id === 'overalls') {
        for (const s of sides) {
            line(p, cloth, 0.034, [
                [s * 0.19, 0.202, 0.203], [s * 0.153, 0.146, 0.287], [s * 0.141, 0.056, 0.285],
            ])
            dot(p, yellow, s * 0.144, 0.074, 0.305, 0.026)
        }
        box(p, accent, 0, -0.056, 0.302, 0.198, 0.134, 0.051, 0.025)
        box(p, trim, 0, -0.004, 0.329, 0.196, 0.017, 0.013, 0.006)
        for (const s of sides) bean(p, mint, s * 0.024, -0.06, 0.331, 0.019, 0.04, 0.013, -s * 0.88)
    }
    if (id === 'argyle') {
        for (const s of sides)
            bean(p, trim, s * 0.083, 0.127, 0.303, 0.054, 0.105, 0.018, -s * 0.79, 0.27 * s)
        box(p, navy, 0, 0.102, 0.324, 0.07, 0.071, 0.035, 0.016)
        for (const i of [-2, -1, 0, 1, 2]) {
            const yaw = i * 0.34
            part(
                p,
                new RoundedBoxGeometry(0.078, 0.078, 0.014, 1, 0.005).rotateZ(PI / 4).scale(1, 1.47, 1),
                i % 2 ? trim : accent, 0.344 * sin(yaw), -0.042, 0.313 * cos(yaw), 0, yaw,
            )
        }
    }
    if (id === 'dive_suit') {
        for (const s of sides) {
            line(p, trim, 0.025, [
                [0.19 * s, 0.134, 0.258], [0.103 * s, 0.023, 0.298], [0.189 * s, -0.135, 0.236],
            ])
        }
        box(p, sky, 0, -0.018, 0.306, 0.026, 0.26, 0.017, 0.008)
        part(p, new THREE.TorusGeometry(0.029, 0.01, 6, 16), accent, 0, 0.061, 0.324)
        // Depth gauge and hose.
        line(p, ink, 0.017, [[0.147, -0.049, 0.285], [0.226, -0.118, 0.239], [0.335, 0.044, 0.111]])
        dot(p, accent, 0.147, -0.049, 0.286, 0.064)
        bean(p, white, 0.147, -0.049, 0.334, 0.046, 0.046, 0.019)
        bean(p, red, 0.153, -0.042, 0.35, 0.008, 0.025, 0.006, -0.73)
    }
    if (id === 'frost_dress') {
        for (let i = -4; i <= 4; i++) {
            const a = 0.307 * i
            bean(p, trim, 0.311 * sin(a), 0.112, 0.28 * cos(a), 0.075, 0.066, 0.056, 0, a)
            dot(p, sky, 0.367 * sin(a), -0.155, 0.321 * cos(a), 0.025)
        }
        snowflake(p, 0, 0.004, 0.335, 0.086)
    }
    if (id === 'sailor' || id === 'tux') {
        for (const s of sides) {
            line(p, trim, 0.031, [
                [s * 0.218, 0.141, 0.239],
                [s * 0.144, 0.066, 0.289],
                [0, -0.026, 0.315],
            ])
            if (id === 'sailor')
                line(p, navy, 0.01, [
                    [s * 0.207, 0.14, 0.272],
                    [s * 0.14, 0.075, 0.313],
                    [0, -0.015, 0.345],
                ])
        }
        if (id === 'sailor') {
            for (const s of sides) bean(p, red, s * 0.035, -0.054, 0.332, 0.029, 0.081, 0.025, s * 0.475)
            dot(p, yellow, 0, -0.008, 0.353, 0.027)
        } else {
            bow(p, 0, 0.071, 0.347, 0.103, red, berry)
            for (const y of [-0.031, -0.111]) dot(p, yellow, 0, y, 0.311, 0.02)
        }
    }
    if (id === 'sunny') {
        for (let i = 0; i < 8; i++) {
            const a = (i * PI) / 4
            bean(p, lemon, 0.113 * sin(a), -0.019 + 0.113 * cos(a), 0.301, 0.013, 0.026, 0.009, -a)
        }
        dot(p, orange, 0, -0.021, 0.317, 0.074)
        for (const s of sides) dot(p, ink, 0.028 * s, -0.014, 0.384, 0.009)
        line(p, ink, 0.005, [
            [-0.012, -0.034, 0.387],
            [0, -0.04, 0.388],
            [0.012, -0.034, 0.387],
        ])
    }
    if (id === 'honeybee') {
        petals(p, -0.177, 0.046, 0.273, 0.069, white)
    }
    if (id === 'varsity') {
        line(p, white, 0.015, [
            [0, 0.135, 0.302],
            [0, -0.03, 0.316],
            [0, -0.147, 0.29],
        ])
        for (const y of [0.068, -0.01, -0.089]) dot(p, accent, 0, y, 0.316, 0.018)
        star(p, 0.149, 0.037, 0.294, 0.061, lemon, 0.103)
    }
    if (id === 'sprinkles') {
        for (let i = 0; i < 13; i++) {
            const a = (i * 2 * PI) / 13
            bean(
                p,
                [sky, yellow, white, violet][i % 4],
                0.368 * sin(a),
                -0.131,
                0.323 * cos(a),
                0.011,
                0.031,
                0.009,
                i % 2 ? -0.48 : 0.6,
                a,
                10,
            )
        }
        bow(p, 0, 0.061, 0.338, 0.094, white, berry)
    }
    if (id === 'ladybug') {
        line(p, ink, 0.017, [
            [0, 0.131, 0.302],
            [0, -0.03, 0.314],
            [0, -0.156, 0.28],
        ])
        for (const s of sides) {
            for (const [x, y, z] of [
                [0.133, 0.049, 0.285],
                [0.187, -0.079, 0.252],
                [0.072, -0.108, 0.287],
            ]) {
                bean(p, ink, s * x, y, z, 0.046, 0.046, 0.018, 0, s * 0.443)
            }
        }
    }
    if (id === 'stargazer') {
        for (const [i, [x, y, z]] of [
            [0, 0.023, 0.319],
            [-0.179, 0.081, 0.262],
            [0.134, -0.096, 0.283],
            [0.177, 0.057, 0.271],
            [-0.138, -0.078, 0.283],
        ].entries()) {
            star(p, x, y, z, i ? 0.039 : 0.083, i ? white : lemon, i * 0.62)
        }
    }
    if (id === 'raincoat') {
        for (const s of sides) {
            for (const [i, y] of [0.066, -0.006, -0.078].entries()) {
                dot(p, navy, s * 0.072, y, i === 1 ? 0.306 : 0.298, 0.019)
            }
        }
        bow(p, 0, 0.103, 0.327, 0.076, teal, yellow)
    }
    if (id === 'sakura') {
        line(p, pink, 0.024, [
            [0.169, 0.134, 0.276],
            [0.058, 0.067, 0.314],
            [-0.117, -0.034, 0.305],
        ])
        petals(p, -0.107, -0.046, 0.325, 0.067, pink)
        petals(p, 0.137, 0.028, 0.303, 0.039, pink)
        petals(p, 0.168, -0.126, 0.303, 0.035, berry)
    }
    if (id === 'orbit_suit') {
        box(p, navy, 0, 0.011, 0.303, 0.244, 0.142, 0.056, 0.026)
        box(p, sky, -0.031, 0.015, 0.336, 0.119, 0.068, 0.022, 0.012)
        for (const s of sides) dot(p, s > 0 ? red : yellow, 0.071, 0.011 + s * 0.027, 0.338, 0.018)
        for (const s of sides)
            line(p, orange, 0.021, [
                [0.207 * s, 0.135, 0.262],
                [0.191 * s, 0.023, 0.261],
                [0.181 * s, -0.151, 0.248],
            ])
    }
    if (id === 'mermaid') {
        for (const s of sides) {
            for (let i = 0; i < 3; i++)
                bean(
                    p,
                    i === 1 ? pink : lilac,
                    s * (0.069 + i * 0.044),
                    0.032,
                    0.304 - i * 0.013,
                    0.048,
                    0.076,
                    0.034,
                    -i * s * 0.34,
                )
            for (let i = 0; i < 4; i++) {
                const a = (i + 0.5) * 0.181
                dot(p, white, s * 0.347 * sin(a), -0.071 + 0.043 * a, 0.317 * cos(a), 0.021)
            }
        }
        star(p, 0, -0.057, 0.337, 0.062, yellow, 0.223)
    }
}

const footwear = {
    flower_clogs: [teal, lemon],
    polar_boots: [0x8574d8, sky],
    shark_slips: [0x388fda, white],
    high_tops: [red, white],
    teacup: [pink, berry],
    wellies: [yellow, teal],
    skaters: [navy, sky],
    berry_boot: [berry, leaf],
    fluffy: [white, lilac],
    duck_slip: [yellow, orange],
    lady_boot: [red, ink],
    rocket_boot: [blue, orange],
    wing_boot: [lilac, yellow],
}

export function shoes(p, id, s) {
    const [cloth, trim] = footwear[id]
    // Sculpted toe cap, ankle opening and flat sole in foot-local space.
    part(
        p,
        profile(
            [
                [-0.193, 0.146, 0.181, 0, 0.053],
                [-0.151, 0.164, 0.202, 0, 0.057],
                [-0.093, 0.165, 0.207, 0, 0.059],
                [-0.052, 0.157, 0.191, 0, 0.049],
                [-0.017, 0.142, 0.157, 0, 0.025],
                [0.005, 0.117, 0.142, 0, 0.02],
            ],
            24,
        ),
        cloth,
    )
    part(
        p,
        profile(
            [
                [-0.21, 0, 0, 0, 0.054],
                [-0.21, 0.141, 0.179, 0, 0.054],
                [-0.197, 0.162, 0.198, 0, 0.054],
                [-0.162, 0.166, 0.203, 0, 0.054],
                [-0.15, 0.16, 0.2, 0, 0.055],
            ],
            24,
        ),
        trim,
    )
    // Paw-print tread becomes visible in the sitting and jumping poses.
    bean(p, cloth, 0, -0.211, 0.026, 0.073, 0.006, 0.056)
    for (const i of [-1, 0, 1]) bean(p, cloth, 0.061 * i, -0.211, i ? 0.112 : 0.143, 0.025, 0.006, 0.031)
    if (['wellies', 'berry_boot', 'rocket_boot', 'lady_boot', 'polar_boots'].includes(id)) {
        part(
            p,
            profile(
                [
                    [-0.041, 0.152, 0.164, 0, 0.028],
                    [0.049, 0.154, 0.149, 0, 0.003],
                    [0.067, 0.122, 0.109, 0, 0.002],
                ],
                20,
            ),
            cloth,
        )
        part(
            p,
            profile(
                [
                    [0.004, 0.156, 0.16, 0, 0.011],
                    [0.045, 0.161, 0.156, 0, 0.008],
                    [0.054, 0.145, 0.139, 0, 0.006],
                ],
                20,
            ),
            trim,
        )
    }
    if (id === 'flower_clogs') {
        line(p, mint, 0.021, [
            [-0.149, -0.054, 0.067], [-0.111, -0.021, 0.143], [0, -0.009, 0.18],
            [0.111, -0.021, 0.143], [0.149, -0.054, 0.067],
        ])
        dot(p, yellow, s * 0.157, -0.054, 0.067, 0.023)
        petals(p, 0, -0.066, 0.249, 0.075, yellow, cocoa)
        for (const d of sides) dot(p, mint, d * 0.098, -0.098, 0.22, 0.016)
    }
    if (id === 'polar_boots') {
        for (let i = 0; i < 10; i++) {
            const a = (i * PI) / 5
            dot(p, white, 0.14 * sin(a), 0.039, 0.136 * cos(a), 0.053)
        }
        for (const d of sides)
            line(p, lemon, 0.012, [
                [0.063 * d, -0.007, 0.162], [0, -0.046, 0.239], [-0.068 * d, -0.102, 0.251],
            ])
        dot(p, sky, s * 0.161, -0.07, 0.068, 0.031)
    }
    if (id === 'shark_slips') {
        bean(p, cloth, s * 0.149, -0.12, 0.017, 0.093, 0.027, 0.056, -0.3 * s, s * 0.52)
        badge(p, cloth, 0, -0.025, 0.193, [[-0.047, -0.031], [0.023, 0.086], [0.048, -0.031]])
        bean(p, ink, 0, -0.126, 0.251, 0.084, 0.038, 0.024)
        for (const d of sides) {
            dot(p, ink, d * 0.083, -0.076, 0.234, 0.018)
            dot(p, white, d * 0.083 - 0.004, -0.071, 0.249, 0.006)
            badge(p, trim, d * 0.031, -0.098, 0.258, [[-0.015, 0], [0, -0.021], [0.015, 0]])
        }
    }
    if (id === 'high_tops' || id === 'skaters') {
        bean(p, white, 0, -0.126, 0.212, 0.122, 0.055, 0.066)
        for (const [i, z] of [0.24, 0.203].entries()) {
            const y = i ? -0.024 : -0.052
            line(p, trim, 0.011, [
                [-0.062, y - 0.008, z - 0.018],
                [0, y + 0.003, z],
                [0.062, y - 0.008, z - 0.018],
            ])
        }
        if (id === 'skaters') {
            for (const z of [-0.05, 0.147]) {
                dot(p, navy, 0.161 * s, -0.149, z, 0.041)
                dot(p, yellow, 0.187 * s, -0.149, z, 0.021)
            }
        } else {
            dot(p, white, 0.155 * s, -0.082, 0.036, 0.045)
            dot(p, blue, 0.186 * s, -0.082, 0.036, 0.021)
        }
    }
    if (id === 'teacup') bow(p, 0, -0.037, 0.233, 0.088, pink, berry)
    if (id === 'wellies') petals(p, 0, -0.048, 0.239, 0.052, white)
    if (id === 'berry_boot') {
        for (const [x, y, z] of [
            [0, -0.053, 0.242],
            [0.073, -0.092, 0.238],
            [-0.073, -0.092, 0.238],
            [0.043, -0.141, 0.255],
            [-0.043, -0.141, 0.255],
        ]) {
            bean(p, lemon, x, y, z, 0.009, 0.017, 0.01)
        }
    }
    if (id === 'fluffy') {
        for (let i = 0; i < 8; i++) {
            const a = (i * PI) / 4
            dot(p, white, 0.115 * sin(a), -0.039, 0.131 * cos(a) + 0.051, 0.059)
        }
        star(p, 0, -0.075, 0.258, 0.056, lilac, 0.28 * s)
    }
    if (id === 'duck_slip') {
        dot(p, yellow, 0, -0.034, 0.195, 0.098)
        for (const d of sides) dot(p, ink, d * 0.048, -0.012, 0.278, 0.012)
        bean(p, orange, 0, -0.051, 0.292, 0.054, 0.019, 0.031)
    }
    if (id === 'lady_boot') {
        for (const d of sides) {
            dot(p, ink, 0.088 * d, -0.068, 0.222, 0.024)
            dot(p, ink, 0.143 * d, -0.118, 0.145, 0.034)
        }
        dot(p, ink, 0, -0.129, 0.254, 0.031)
    }
    if (id === 'rocket_boot') {
        bean(p, white, s * 0.151, -0.077, 0.009, 0.055, 0.092, 0.111)
        bean(p, orange, s * 0.189, -0.077, 0.009, 0.036, 0.059, 0.062)
        star(p, 0, -0.092, 0.265, 0.059, white, 0.143 * s)
    }
    if (id === 'wing_boot') {
        for (let i = 0; i < 3; i++) {
            bean(
                p,
                white,
                s * (0.174 + i * 0.024),
                -0.087 + i * 0.046,
                0.038,
                0.092,
                0.034,
                0.059,
                s * (0.22 + 0.162 * i),
            )
        }
        star(p, 0, -0.091, 0.265, 0.056, yellow, 0.317 * s)
    }
}

const bags = {
    pencil_pack: [0x404990, yellow],
    garden_basket: [tan, teal],
    sub_pack: [yellow, navy],
    satchel: [tan, cocoa],
    peach_pack: [pink, berry],
    trail: [teal, yellow],
    bumble: [yellow, ink],
    frog_pack: [leaf, mint],
    picnic: [tan, red],
    jetpack: [blue, navy],
    cherub: [white, yellow],
    fairy: [lilac, violet],
}

export function backpack(p, id) {
    const [cloth, trim] = bags[id]
    // Work from the back, with positive Z toward the viewer. Keep the base
    // clear of the tail and the straps over the shoulder outside the shirt.
    p.rotation.y = PI
    for (const s of sides) {
        line(p, trim, 0.025, [
            [0.149 * s, 0.074, 0.313],
            [0.2 * s, 0.193, 0.11],
            [0.235 * s, 0.172, -0.125],
            [0.228 * s, 0.062, -0.234],
            [0.277 * s, -0.054, -0.178],
            [0.226 * s, -0.079, 0.248],
        ])
    }
    if (id === 'cherub' || id === 'fairy') {
        bean(p, trim, 0, 0.041, 0.305, 0.176, 0.119, 0.076)
        const wings = sides.map((s) => {
            const wing = meshKit.joint(p, id + (s < 0 ? 'WingL' : 'WingR'), 0.11 * s, 0, 0.329)
            if (id === 'cherub') {
                for (let i = 0; i < 4; i++) {
                    bean(
                        wing,
                        white,
                        s * (0.2 + i * 0.057),
                        0.032 + i * 0.076,
                        0,
                        0.257,
                        0.085,
                        0.071,
                        s * (0.21 + i * 0.141),
                    )
                }
                bean(wing, lemon, s * 0.107, 0.053, 0.045, 0.126, 0.091, 0.059, 0.47 * s)
            } else {
                for (const [i, [x, y, w, h, angle, c]] of [
                    [0.276, 0.269, 0.169, 0.376, -0.897, pink],
                    [0.232, -0.018, 0.128, 0.244, -1.87, sky],
                ].entries()) {
                    bean(wing, trim, s * x, y, 0, w, h, 0.057, s * angle)
                    for (const d of sides) {
                        bean(wing, c, s * x, y, d * 0.031, w * 0.82, h * 0.87, 0.045, s * angle)
                        dot(wing, white, s * (x + 0.083), y + (i ? -0.019 : 0.083), d * 0.066, 0.041)
                    }
                }
            }
            return wing
        })
        p.userData.flap = (t, joy) => {
            const beat = sin(t * (id === 'cherub' ? 3.4 : 6.3))
            const angle = 0.19 + 0.153 * beat + joy * (0.12 + 0.24 * sin(12 * t))
            wings[0].rotation.y = angle
            wings[1].rotation.y = -angle
        }
        star(p, 0, 0.055, 0.379, 0.092, yellow)
        return
    }
    if (id === 'sub_pack') {
        // Build out toward the camera to keep the periscope behind the head.
        bean(p, cloth, -0.025, 0.033, 0.346, 0.323, 0.158, 0.159)
        box(p, cloth, -0.033, 0.171, 0.405, 0.155, 0.092, 0.116, 0.03)
        line(p, trim, 0.025, [[-0.044, 0.189, 0.428], [-0.047, 0.258, 0.478], [-0.108, 0.267, 0.478]])
        box(p, red, -0.119, 0.267, 0.478, 0.041, 0.074, 0.076, 0.013)
        for (const s of sides) {
            bean(p, red, 0.307, 0.033 + 0.058 * s, 0.346, 0.049, 0.085, 0.033, -s * 0.52)
            dot(p, trim, s * 0.094 - 0.041, 0.04, 0.477, 0.071)
            dot(p, sky, s * 0.094 - 0.041, 0.04, 0.501, 0.056)
            dot(p, white, s * 0.094 - 0.059, 0.059, 0.547, 0.014)
        }
        dot(p, orange, 0.284, 0.033, 0.353, 0.047)
        return
    }
    line(p, trim, 0.024, [
        [-0.071, 0.182, 0.331],
        [0, 0.252, 0.331],
        [0.071, 0.182, 0.331],
    ])
    box(p, cloth, 0, 0.044, 0.322, 0.463, 0.341, 0.23, 0.083)
    if (id === 'pencil_pack') {
        for (const [i, c] of [red, yellow, teal, lilac].entries()) {
            const x = (i - 1.5) * 0.094
            const y = i === 1 ? 0.27 : i === 2 ? 0.232 : 0.201
            part(p, new THREE.CylinderGeometry(0.045, 0.045, 0.22, 6), c, x, y - 0.11, 0.418)
            part(p, new THREE.CylinderGeometry(0.015, 0.045, 0.06, 6), lemon, x, y + 0.03, 0.418)
            part(p, new THREE.ConeGeometry(0.016, 0.033, 6), c, x, y + 0.075, 0.418)
        }
        box(p, blue, 0, -0.006, 0.432, 0.43, 0.219, 0.112, 0.041)
        box(p, trim, 0, 0.053, 0.488, 0.379, 0.018, 0.012, 0.005)
        part(p, new THREE.TorusGeometry(0.022, 0.009, 6, 12), white, -0.139, 0.032, 0.501)
        star(p, 0.104, -0.039, 0.489, 0.057, trim)
    }
    if (id === 'garden_basket') {
        for (const i of [-1, 0, 1]) {
            box(p, 0xc27442, 0, i * 0.065, 0.322, 0.479, 0.026, 0.249, 0.013)
            box(p, cloth, i * 0.14, 0, 0.444, 0.035, 0.182, 0.016, 0.008)
        }
        box(p, trim, 0, 0.113, 0.333, 0.486, 0.047, 0.272, 0.021)
        for (const s of sides) {
            bean(p, leaf, s * 0.244, 0.183, 0.378, 0.051, 0.116, 0.032, -s * 0.96)
            bean(p, teal, s * 0.103, 0.224, 0.39, 0.046, 0.1, 0.027, -s * 0.37)
            petals(p, 0.164 * s, 0.174, 0.431, 0.093, s < 0 ? pink : white)
        }
        petals(p, 0, 0.23, 0.451, 0.111, yellow, cocoa)
    }
    if (id === 'satchel' || id === 'peach_pack') {
        box(p, trim, 0, 0.107, 0.423, 0.42, 0.166, 0.083, 0.041)
        if (id === 'satchel') {
            for (const s of sides) {
                box(p, cocoa, s * 0.124, -0.026, 0.439, 0.054, 0.157, 0.034, 0.017)
                box(p, yellow, s * 0.124, 0.001, 0.464, 0.052, 0.047, 0.016, 0.008)
            }
        } else {
            bow(p, 0, 0.042, 0.465, 0.134, pink, lemon)
        }
    }
    if (id === 'trail') {
        box(p, trim, 0, -0.024, 0.428, 0.323, 0.153, 0.114, 0.037)
        box(p, teal, 0, 0.003, 0.485, 0.272, 0.017, 0.009, 0.004)
        part(p, new THREE.CylinderGeometry(0.079, 0.079, 0.51, 20).rotateZ(PI / 2), mint, 0, 0.182, 0.382)
        for (const s of sides)
            part(
                p,
                new THREE.CylinderGeometry(0.081, 0.081, 0.039, 20).rotateZ(PI / 2),
                navy,
                0.148 * s,
                0.182,
                0.382,
            )
    }
    if (id === 'bumble') {
        for (const s of sides) {
            bean(p, white, 0.254 * s, 0.117, 0.336, 0.098, 0.204, 0.056, -0.76 * s)
            box(p, ink, 0, 0.05 + 0.073 * s, 0.431, 0.422, 0.058, 0.027, 0.013)
        }
        petals(p, 0, 0.054, 0.469, 0.089, white)
    }
    if (id === 'frog_pack') {
        for (const s of sides) {
            dot(p, leaf, 0.127 * s, 0.184, 0.403, 0.084)
            dot(p, white, 0.127 * s, 0.191, 0.445, 0.061)
            dot(p, ink, 0.127 * s, 0.196, 0.476, 0.036)
            bean(p, pink, 0.144 * s, 0.036, 0.439, 0.046, 0.019, 0.012)
        }
        line(p, ink, 0.011, [
            [-0.062, 0.053, 0.441],
            [0, 0.024, 0.445],
            [0.062, 0.053, 0.441],
        ])
        box(p, mint, 0, -0.055, 0.436, 0.271, 0.096, 0.06, 0.029)
    }
    if (id === 'picnic') {
        box(p, red, 0, 0.132, 0.431, 0.438, 0.127, 0.06, 0.026)
        for (let i = -2; i <= 2; i++) {
            box(p, white, 0.078 * i, 0.132, 0.463, 0.033, 0.115, 0.011, 0.005)
            box(p, cocoa, 0.078 * i, -0.015, 0.433, 0.019, 0.171, 0.013, 0.005)
        }
        box(p, orange, 0, -0.009, 0.444, 0.431, 0.032, 0.025, 0.01)
        petals(p, 0, 0.101, 0.463, 0.066, lemon)
    }
    if (id === 'jetpack') {
        for (const s of sides) {
            part(
                p,
                profile(
                    [
                        [-0.136, 0.048],
                        [-0.119, 0.11],
                        [0.147, 0.11],
                        [0.218, 0.082],
                        [0.282, 0],
                    ],
                    20,
                ),
                white,
                0.207 * s,
                0,
                0.433,
            )
            part(
                p,
                profile(
                    [
                        [-0.152, 0.114],
                        [-0.048, 0.098],
                    ],
                    20,
                ),
                navy,
                0.207 * s,
                0,
                0.433,
            )
            bean(p, orange, 0.207 * s, -0.161, 0.433, 0.079, 0.087, 0.079)
            dot(p, blue, 0.207 * s, 0.081, 0.519, 0.048)
        }
        star(p, 0, 0.062, 0.451, 0.081, yellow)
    }
}
