import { CatmullRomCurve3, ExtrudeGeometry, RingGeometry, Shape, TubeGeometry, Vector3 } from 'three'
import { cheekDepth, silhouettes } from './silhouettes.js'

export const avatars = [
    { id: 'bunny', label: 'Bunny', price: 0, rarity: 'common', trait: 'Springy hops' },
    { id: 'fox', label: 'Fox', price: 0, rarity: 'common', trait: 'Tail spins' },
    { id: 'cat', label: 'Cat', price: 0, rarity: 'common', trait: 'Paw shuffle' },
    { id: 'panda', label: 'Panda', price: 0, rarity: 'common', trait: 'Bamboo sway' },
    { id: 'dog', label: 'Dog', price: 0, rarity: 'common', trait: 'Happy wiggle' },
    { id: 'owl', label: 'Owl', price: 0, rarity: 'common', trait: 'Wing beats' },
    { id: 'axolotl', label: 'Axolotl', price: 320, rarity: 'rare', trait: 'Bubble bounce' },
    { id: 'hero_gecko', label: 'Hero Gecko', price: 450, rarity: 'rare', trait: 'Super leap' },
    { id: 'thunder_ram', label: 'Thunder Ram', price: 600, rarity: 'epic', trait: 'Lightning stomp' },
    { id: 'royal_unicorn', label: 'Royal Unicorn', price: 750, rarity: 'epic', trait: 'Royal prance' },
    { id: 'moon_wolf', label: 'Moon Wolf', price: 950, rarity: 'legendary', trait: 'Moonwalk' },
    { id: 'crystal_dragon', label: 'Crystal Dragon', price: 1200, rarity: 'legendary', trait: 'Sky twirl' },
]

const cream = 0xfff5e7,
    navy = 0x38334d,
    gold = 0xffc233,
    pink = 0xff85ae,
    ice = 0x72f6ee
// Each pair of ear anchors is measured from the centre of the head. The
// second X coordinate leaves space around the crown of a fitted hat.
export const species = {
    bunny: { fur: cream, belly: 0xffe4cc, nose: 0xc96776 },
    fox: { fur: 0xff9447, bib: cream, paws: 0x703938, plume: true, spread: 0.4 },
    cat: { fur: 0xaaa6de, bib: cream, scarf: 0xff648f, nose: 0xd66881, spread: 0.34 },
    panda: {
        fur: cream,
        paws: navy,
        arms: navy,
        belly: 0xfadeca,
        scarf: 0x34b790,
        ear: [0.371, 0.41, 0.325],
        spread: 0.46,
    },
    dog: { fur: 0xffc36b, bib: cream, scarf: 0x418bed, ear: [0.39, 0.435, 0.291], spread: -0.4 },
    owl: {
        fur: 0xb56948,
        bib: 0xffdb9a,
        paws: 0xffaa2e,
        scarf: 0x00b6c4,
        ear: [0.306, 0.392, 0.291],
        spread: 0.55,
    },
    axolotl: {
        fur: 0xffafc9,
        belly: 0xffeeee,
        paws: 0xffcfda,
        scarf: 0x765adf,
        ear: [0.486, 0.486, 0.026],
        spread: 0,
        plume: true,
    },
    hero_gecko: {
        fur: 0x60de81,
        bib: 0xffef9e,
        paws: 0xdafa80,
        scarf: 0xf13c61,
        ear: [0.321, 0.395, 0.283],
        spread: 0.39,
        plume: true,
    },
    thunder_ram: {
        fur: 0x554ba0,
        bib: 0xb8b5fd,
        paws: 0x302868,
        scarf: gold,
        ear: [0.456, 0.464, 0.167],
        spread: 0.05,
    },
    royal_unicorn: {
        fur: 0xfaf4ff,
        paws: 0xe494fb,
        nose: 0xe177a7,
        scarf: 0xea69b4,
        ear: [0.331, 0.39, 0.322],
        spread: 0.39,
        plume: true,
    },
    moon_wolf: { fur: 0x464886, bib: 0xcbd7ff, paws: 0xa8bfff, scarf: 0x8371ff, spread: 0.33, plume: true },
    crystal_dragon: {
        fur: 0x54d9db,
        bib: 0xcdfff7,
        paws: 0x407acc,
        scarf: 0x6665f8,
        ear: [0.326, 0.405, 0.315],
        spread: 0.47,
        plume: true,
    },
}

// A coat marking conforms to the same cheek profile as the base mesh. Flat
// decals or extra spheres would stick out when the buddy turns sideways.
function marking(form, x, y, width, height, roll, lift) {
    const g = new RingGeometry(0.0001, 1, 28, 7)
    const p = g.attributes.position
    const c = Math.cos(roll),
        s = Math.sin(roll)
    for (let i = 0; i < p.count; i++) {
        const u = p.getX(i) * width,
            v = p.getY(i) * height
        const px = x + u * c - v * s,
            py = y + v * c + u * s
        p.setXYZ(i, px, py, cheekDepth(form, px, py) + lift)
    }
    g.computeVertexNormals()
    return g
}

// Curves with a changing radius give the horns and tails a rounded base
// and a fine tip, without a chain of disconnected primitive shapes.
function taper(points, base, tip) {
    const path = new CatmullRomCurve3(points.map((v) => new Vector3(...v)))
    const steps = points.length * 4
    const g = new TubeGeometry(path, steps, 1, 12)
    const p = g.attributes.position
    const v = new Vector3()
    for (let i = 0; i <= steps; i++) {
        const t = i / steps
        const radius = (base + (tip - base) * t) * Math.min(1, (1 - t) * steps * 0.7 + 0.001)
        const center = path.getPointAt(t)
        for (let j = 0; j <= 12; j++) {
            const n = i * 13 + j
            v.fromBufferAttribute(p, n).sub(center).multiplyScalar(radius).add(center)
            p.setXYZ(n, v.x, v.y, v.z)
        }
    }
    g.computeVertexNormals()
    return g
}

function badge(points) {
    const shape = new Shape()
    for (const [i, [x, y]] of points.entries()) shape[i ? 'lineTo' : 'moveTo'](x, y)
    shape.closePath()
    return new ExtrudeGeometry(shape, {
        depth: 0.017,
        bevelSegments: 2,
        bevelSize: 0.006,
        bevelThickness: 0.005,
    })
}

export function addFeatures(
    id,
    { head, ears, body, tail, mouth, collar },
    { joint, part, profile, star, bean, line },
) {
    const { fur, bib } = species[id]
    const features = {}
    const patch = (color, x, y, width, height, roll = 0, lift = 0.005) =>
        part(head, marking(silhouettes[id], x, y, width, height, roll, lift), color)
    const dot = (color, x, y, r) => patch(color, x, y, r, r, 0, 0.009)
    function point(node, shade, height, width, depth, x = 0, y = 0, z = 0, sides = 24) {
        const shape = profile(
            [
                [-0.046, width * 0.78, depth * 0.8],
                [height * 0.1, width, depth],
                [height * 0.35, width * 0.91, depth * 0.87],
                [height * 0.91, width * 0.226, depth * 0.24],
                [height, 0],
            ],
            sides,
        )
        if (sides < 10) {
            const faceted = shape.toNonIndexed()
            faceted.computeVertexNormals()
            part(node, faceted, shade, x, y, z)
            shape.dispose()
        } else part(node, shape, shade, x, y, z)
    }
    for (let i = 0; i < 2; i++) {
        const side = 2 * i - 1,
            ear = ears[i]
        switch (id) {
            case 'cat':
                point(ear, fur, 0.367, 0.186, 0.122)
                point(ear, pink, 0.248, 0.102, 0.056, 0, 0.046, 0.077)
                patch(0x7567b4, side * 0.118, 0.247, 0.033, 0.071, -side * 0.44)
                for (let j = 0; j < 2; j++) {
                    line(head, 0x60497e, 0.009, [
                        [0.398 * side, -0.071 - j * 0.046, 0.355],
                        [0.525 * side, -0.043 - j * 0.089, 0.336],
                        [0.614 * side, -0.015 - j * 0.14, 0.306],
                    ])
                }
                break
            case 'panda':
                bean(ear, navy, 0, 0.034, 0, 0.191, 0.19, 0.119)
                bean(ear, 0x76628b, 0, 0.045, 0.074, 0.122, 0.111, 0.061)
                patch(navy, 0.239 * side, -0.012, 0.134, 0.17, side * 0.61)
                patch(0x785e89, 0.218 * side, -0.008, 0.084, 0.112, 0, 0.009)
                break
            case 'dog':
                ear.position.z = 0.034
                bean(ear, 0x95512f, side * 0.035, -0.183, 0, 0.144, 0.313, 0.137)
                bean(ear, 0x95512f, side * 0.031, -0.369, 0, 0.166, 0.172, 0.149)
                bean(ear, 0xc58042, side * 0.04, -0.337, 0.108, 0.077, 0.111, 0.048)
                break
            case 'owl':
                point(ear, 0x824133, 0.298, 0.164, 0.117)
                patch(0x743d3a, 0.218 * side, 0.007, 0.214, 0.208)
                patch(cream, 0.218 * side, 0.007, 0.196, 0.19, 0, 0.008)
                patch(gold, 0.218 * side, -0.006, 0.131, 0.149, 0, 0.011)
                patch(cream, 0.294 * side, 0.18, 0.145, 0.038, side * 0.45, 0.013)
                bean(head, 0xef9952, 0.467 * side, -0.144, 0.136, 0.143, 0.065, 0.076, side * 0.28)
                for (const y of [-0.075, -0.154])
                    bean(collar, 0xd58443, 0.064 * side, y, 0.294 + y * 0.19, 0.03, 0.043, 0.019, side * 0.52)
                break
            case 'axolotl':
                for (let n = 0; n < 3; n++) {
                    const a = (n - 1) * 0.84
                    const y = Math.sin(a)
                    const gill = joint(ear, 'Gill' + i + n, 0, y * 0.118, -0.038)
                    gill.rotation.set(0, 0, side * (a - Math.PI / 2), 'ZXY')
                    features.gills ??= []
                    features.gills.push(gill)
                    bean(gill, 0xf74f89, 0, 0.156, 0, 0.064, 0.174, 0.057)
                    for (const s of [-1, 1])
                        bean(gill, 0xff749d, 0.05 * s, 0.211, 0, 0.039, 0.077, 0.041, -s * 0.54)
                    bean(gill, 0xffa3ad, 0, 0.261, 0.029, 0.034, 0.054, 0.022)
                }
                dot(0xe9558d, 0.131 * side, 0.141, 0.021)
                dot(0xe9558d, 0.075 * side, 0.175, 0.019)
                dot(cream, 0.356 * side, 0.087, 0.032)
                break
            case 'hero_gecko':
                bean(ear, fur, 0, 0.033, 0, 0.169, 0.175, 0.143)
                bean(ear, 0xdafa80, 0, 0.078, 0.081, 0.078, 0.081, 0.071)
                patch(0x137974, 0.207 * side, 0.029, 0.229, 0.119, side * 0.216)
                patch(0xe2fd82, 0.218 * side, -0.004, 0.086, 0.11, 0, 0.009)
                dot(0xffed8b, 0.424 * side, -0.094, 0.023)
                dot(0xffed8b, 0.464 * side, -0.032, 0.018)
                dot(0x208868, 0.044 * side, -0.07, 0.016)
                break
            case 'thunder_ram':
                ear.position.z = -0.039
                part(
                    ear,
                    taper(
                        [
                            [-0.12 * side, 0.12, 0],
                            [0.056 * side, 0.196, 0.023],
                            [0.247 * side, 0.126, 0.067],
                            [0.284 * side, -0.079, 0.135],
                            [0.155 * side, -0.157, 0.215],
                            [0.072 * side, -0.039, 0.239],
                            [0.148 * side, 0.033, 0.261],
                            [0.19 * side, -0.017, 0.271],
                        ],
                        0.124,
                        0.026,
                    ),
                    (_, y, z, j) => (Math.floor(j / 13) % 5 < 1 ? 0xe77b2c : gold),
                )
                for (let j = 0; j < 3; j++) {
                    const a = 0.28 + j * 0.42
                    bean(
                        head,
                        0xe3dcff,
                        side * 0.44 * Math.sin(a),
                        0.394 * Math.cos(a),
                        0.148,
                        0.144,
                        0.131,
                        0.134,
                    )
                }
                patch(cream, 0.214 * side, 0.132, 0.062, 0.026, 0.24 * side)
                break
            case 'royal_unicorn':
                point(ear, fur, 0.274, 0.129, 0.093)
                point(ear, pink, 0.184, 0.071, 0.043, 0, 0.023, 0.071)
                star(head, 0.337 * side, 0.106, 0.394, 0.048, 0xf992bf, side * 0.254)
                for (let n = 0; n < 3; n++) {
                    const color = [0x72e5f3, 0xb384ff, 0xff89b1][n]
                    bean(
                        head,
                        color,
                        (0.311 + 0.066 * n) * side,
                        -0.267 + 0.146 * n,
                        -0.149,
                        0.189,
                        0.231,
                        0.205,
                    )
                }
                break
            case 'moon_wolf':
                point(ear, fur, 0.383, 0.194, 0.141)
                point(ear, 0xb69bff, 0.269, 0.115, 0.056, 0, 0.063, 0.089)
                star(ear, 0, 0.174, 0.137, 0.059, gold, side * 0.2)
                for (let n = 0; n < 2; n++) {
                    const t = n * 0.092
                    bean(
                        head,
                        bib,
                        side * (0.496 - t * 0.6),
                        -0.12 - t,
                        0.158,
                        0.156,
                        0.063,
                        0.107,
                        side * 0.36,
                    )
                }
                star(head, side * 0.325, 0.081, 0.401, 0.045, gold, -0.24)
                dot(cream, side * 0.369, 0.042, 0.015)
                dot(cream, side * 0.123, 0.204, 0.019)
                break
            case 'crystal_dragon':
                point(ear, 0x5251d9, 0.398, 0.124, 0.114, 0, 0, 0, 6)
                point(ear, ice, 0.268, 0.094, 0.085, side * 0.136, 0.006, -0.012, 6)
                point(ear, 0x7781f3, 0.211, 0.081, 0.063, -side * 0.11, 0.023, -0.021, 6)
                for (let j = 0; j < 2; j++) {
                    bean(
                        head,
                        j ? 0x6f79e6 : 0x4679c7,
                        side * (0.518 - j * 0.034),
                        -0.067 - j * 0.105,
                        0.094,
                        0.172 - j * 0.023,
                        0.074,
                        0.091,
                        side * 0.41,
                    )
                }
                dot(0x2688b7, 0.418 * side, 0.076, 0.03)
                dot(0x2688b7, 0.374 * side, 0.14, 0.021)
                dot(0x176e93, 0.048 * side, -0.074, 0.016)
                break
        }
    }

    switch (id) {
        case 'cat':
            patch(0x7567b4, 0, 0.254, 0.042, 0.104)
            part(
                tail,
                taper(
                    [
                        [0, 0, 0],
                        [0.206, 0.098, -0.095],
                        [0.32, 0.346, -0.101],
                        [0.261, 0.52, -0.146],
                        [0.138, 0.571, -0.159],
                    ],
                    0.068,
                    0.054,
                ),
                (_, y) => (y > 0.484 ? cream : Math.floor(y * 13) % 2 ? fur : 0x7668bb),
            )
            break
        case 'panda':
            bean(tail, navy, 0, 0.087, -0.092, 0.143, 0.124, 0.128)
            break
        case 'dog':
            patch(0x95512f, -0.272, 0.055, 0.174, 0.231, -0.476)
            patch(cream, 0, 0.04, 0.07, 0.158)
            bean(mouth, 0xff6d8f, 0, -0.153, 0.511, 0.045, 0.054, 0.018)
            part(
                tail,
                taper(
                    [
                        [0, 0, 0],
                        [0.124, 0.105, -0.098],
                        [0.236, 0.251, -0.062],
                        [0.195, 0.396, -0.042],
                        [0.09, 0.395, -0.02],
                    ],
                    0.113,
                    0.063,
                ),
                (_, y) => (y > 0.308 ? cream : fur),
            )
            break
        case 'owl':
            part(
                head,
                profile([
                    [-0.147, 0],
                    [-0.067, 0.068, 0.05],
                    [-0.029, 0.047, 0.041],
                    [-0.014, 0],
                ]),
                0xffab17,
                0,
                0.013,
                0.493,
            )
            for (let i = -1; i <= 1; i++)
                bean(tail, i ? fur : 0x955033, 0.067 * i, -0.034, -0.094, 0.069, 0.132, 0.076, i * 0.37)
            break
        case 'axolotl':
            dot(0xe9558d, 0, 0.151, 0.023)
            bean(tail, 0xf35791, -0.026, 0.283, -0.09, 0.151, 0.337, 0.054)
            bean(tail, fur, 0, 0.239, -0.065, 0.094, 0.298, 0.081)
            break
        case 'hero_gecko':
            for (let i = -1; i <= 1; i++) dot(0x289762, i * 0.101, 0.202 - Math.abs(i) * 0.034, 0.035)
            part(
                tail,
                taper(
                    [
                        [0, 0, 0],
                        [0.073, 0.221, -0.056],
                        [0.029, 0.416, -0.038],
                        [-0.133, 0.467, -0.067],
                        [-0.214, 0.354, -0.083],
                        [-0.117, 0.295, -0.042],
                    ],
                    0.119,
                    0.034,
                ),
                (_, y) => (y > 0.42 ? 0x229969 : fur),
            )
            features.cape = joint(body, 'NaturalWings', 0, 0.116, -0.235)
            part(
                features.cape,
                badge([
                    [-0.195, 0],
                    [0.195, 0],
                    [0.348, -0.366],
                    [0.158, -0.31],
                    [0, -0.39],
                    [-0.158, -0.31],
                    [-0.348, -0.366],
                ]),
                0xe63251,
            )
            star(features.cape, 0, -0.18, -0.022, 0.102, gold)
            break
        case 'thunder_ram':
            part(
                head,
                badge([
                    [0.046, 0.285],
                    [-0.052, 0.197],
                    [0.003, 0.197],
                    [-0.039, 0.102],
                    [0.064, 0.208],
                    [0.011, 0.208],
                ]).rotateX(-0.39),
                gold,
                0,
                0,
                0.536,
            )
            for (let i = -1; i <= 1; i++)
                bean(tail, 0xe3dcff, 0.067 * i, 0.102 - Math.abs(i) * 0.055, -0.093, 0.092, 0.101, 0.092)
            break
        case 'royal_unicorn': {
            const colors = [0x65e7e1, pink, 0xb488fb]
            features.forelock = joint(head, 'Forelock')
            for (let i = -1; i <= 1; i++) {
                bean(
                    features.forelock,
                    colors[i + 1],
                    i * 0.127,
                    0.349 - 0.036 * i,
                    0.255,
                    0.092,
                    0.158,
                    0.112,
                    -0.71,
                )
                bean(head, colors[i + 1], i * 0.055, 0.025 + i * 0.19, -0.422, 0.193, 0.225, 0.109, -0.413)
                part(
                    tail,
                    taper(
                        [
                            [0, 0, 0],
                            [i * 0.072, 0.198, -0.142],
                            [i * 0.073, 0.368, -0.104],
                            [i * 0.083 + 0.022, 0.535, -0.072],
                            [i * 0.082 - 0.016, 0.672 - Math.abs(i) * 0.055, -0.142],
                        ],
                        0.076,
                        0.045,
                    ),
                    colors[i + 1],
                )
            }
            const horn = joint(head, 'Horn', 0, 0.306, 0.317)
            for (let n = 0; n < 5; n++) {
                const radius = 0.094 - 0.017 * n
                part(
                    horn,
                    profile([
                        [0, radius * 0.81],
                        [0.027, radius],
                        [0.1, radius - 0.02],
                    ]),
                    n % 2 ? 0xffaf24 : 0xffde65,
                    0,
                    n * 0.076,
                )
            }
            features.horn = horn
            break
        }
        case 'moon_wolf': {
            const moon = new Shape()
            moon.absarc(0, 0, 0.086, 1.16, 5.34, false)
            moon.bezierCurveTo(-0.059, -0.074, -0.046, 0.05, 0.034, 0.079)
            part(
                head,
                new ExtrudeGeometry(moon, {
                    depth: 0.01,
                    bevelSize: 0.004,
                    bevelThickness: 0.004,
                    bevelSegments: 2,
                }).rotateX(-0.429),
                gold,
                0,
                0.199,
                0.45,
            )
            part(
                tail,
                profile([
                    [-0.044, 0],
                    [0.163, 0.123],
                    [0.285, 0.152],
                    [0.43, 0.141, 0.113, -0.03],
                    [0.552, 0.098, 0.089, -0.114],
                    [0.655, 0, 0, -0.25],
                ]),
                (_, y) => (y > 0.479 ? bib : y > 0.38 ? 0x877bde : fur),
            )
            star(tail, 0, 0.282, 0.151, 0.067, gold)
            break
        }
        case 'crystal_dragon': {
            part(
                head,
                badge([
                    [0, 0.096],
                    [0.063, 0],
                    [0, -0.086],
                    [-0.063, 0],
                ]).rotateX(-0.38),
                0x5158cb,
                0,
                0.198,
                0.459,
            )
            part(
                head,
                badge([
                    [0, 0.061],
                    [0.026, 0],
                    [0, -0.05],
                    [-0.024, 0],
                ]).rotateX(-0.38),
                ice,
                0,
                0.198,
                0.479,
            )
            part(
                tail,
                taper(
                    [
                        [0, 0, 0],
                        [0.083, 0.191, -0.108],
                        [0.055, 0.379, -0.128],
                        [-0.031, 0.604, -0.094],
                    ],
                    0.132,
                    0.042,
                ),
                fur,
            )
            point(tail, 0x6163df, 0.186, 0.075, 0.066, -0.023, 0.542, -0.101, 6)
            const wings = joint(body, 'NaturalWings', 0, 0.065, -0.203)
            features.wings = [-1, 1].map((s) => {
                const wing = joint(wings, s < 0 ? 'WingL' : 'WingR', s * 0.154, 0, 0)
                const outline = [
                    [0, 0],
                    [0.26, 0.189],
                    [0.629, 0.197],
                    [0.481, 0.057],
                    [0.553, -0.037],
                    [0.322, -0.057],
                    [0.293, -0.168],
                    [0.117, -0.121],
                    [0, -0.136],
                ]
                part(wing, badge(outline.map(([x, y]) => [s * x, y])), 0x886ce3)
                line(wing, 0x4846ae, 0.028, [
                    [0, 0, 0],
                    [0.264 * s, 0.19, 0],
                    [0.62 * s, 0.197, 0],
                ])
                for (const [x, y] of [
                    [0.322, -0.055],
                    [0.481, 0.057],
                ])
                    line(wing, ice, 0.013, [
                        [0.248 * s, 0.18, 0.023],
                        [x * s, y, 0.021],
                    ])
                return wing
            })
            break
        }
    }
    return features
}
