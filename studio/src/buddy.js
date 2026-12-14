import * as THREE from 'three'
import { avatars, species, addFeatures } from './species.js'
import { cheekDepth, cheekWidth, fitTorso, silhouettes, sculptLimbs } from './silhouettes.js'
import { dance, gesture } from './dances.js'
import { buildActivity } from './handProps.js'
import { mergeGeometries } from 'three/addons/utils/BufferGeometryUtils.js'

export { avatars }

const ink = 0x372039,
    ivory = 0xfff5e7,
    coral = 0xff8792,
    cinnamon = 0x623435
const orange = 0xff9447,
    teal = 0x16bca7,
    honey = 0xffc340,
    white = 0xffffff
const { PI, sin, cos, abs } = Math
const clamp = (t) => Math.min(1, Math.max(0, t))

// One colored mesh per moving rigid part. View-space bands keep the character
// readable against both the brighter room and the neutral inspection backdrop.
function paint() {
    const mat = new THREE.MeshStandardMaterial({ vertexColors: true, roughness: 0.85 })
    mat.name = 'Candy cel'
    mat.onBeforeCompile = (s) => {
        s.fragmentShader = s.fragmentShader.replace(
            '#include <opaque_fragment>',
            `
      float key = dot(normal, normalize(vec3(-0.45, 0.76, 0.55)));
      float rim = 1.0 - max(0.0, dot(normal, isOrthographic ? vec3(0.0,0.0,1.0) : normalize(vViewPosition)));
      vec3 tone = mix(vec3(.63, .52, .64), vec3(.85, .79, .84), smoothstep(-.25, -.22, key));
      tone = mix(tone, vec3(1.04, 1.025, 1.0), smoothstep(.07, .105, key));
      outgoingLight = diffuseColor.rgb * tone;
      outgoingLight += (diffuseColor.rgb + vec3(.12, .08, .045)) * .09 * smoothstep(.76, .79, key);
      outgoingLight += vec3(.14, .095, .065) * smoothstep(.954, .992, key);
      outgoingLight *= 1.0 - .59 * smoothstep(.70, .89, rim);
      #include <opaque_fragment>
    `,
        )
    }
    return mat
}

function joint(parent, name, x = 0, y = 0, z = 0) {
    const group = new THREE.Group()
    group.name = name
    group.position.set(x, y, z)
    parent.add(group)
    return group
}

// Rounded profiles, from bottom to top. Rings can shift off the centreline,
// useful for floppy ear tips and the crook of a wizard's hat.
function profile(rings, count = 32) {
    const positions = [],
        tris = []
    for (const [y, w, d = w, x = 0, z = 0] of rings) {
        for (let i = 0; i < count; i++) {
            const a = (i * 2 * PI) / count
            positions.push(x + Math.max(0.0001, w) * cos(a), y, z + Math.max(0.0001, d) * sin(a))
        }
    }
    for (let j = 0; j < rings.length - 1; j++) {
        for (let i = 0; i < count; i++) {
            const a = j * count + i,
                b = j * count + ((i + 1) % count)
            tris.push(a, a + count, b, b, a + count, b + count)
        }
    }
    const g = new THREE.BufferGeometry()
    g.setAttribute('position', new THREE.Float32BufferAttribute(positions, 3))
    g.setIndex(tris)
    g.computeVertexNormals()
    return g
}

function part(parent, geo, shade, x = 0, y = 0, z = 0, roll = 0, yaw = 0) {
    const colors = []
    const pos = geo.attributes.position
    const color = new THREE.Color(shade instanceof Function ? 0 : shade)
    for (let i = 0; i < pos.count; i++) {
        if (shade instanceof Function) color.set(shade(pos.getX(i), pos.getY(i), pos.getZ(i), i))
        colors.push(color.r, color.g, color.b)
    }
    geo.setAttribute('color', new THREE.Float32BufferAttribute(colors, 3))
    geo.deleteAttribute('uv')
    if (!geo.index) geo.setIndex(Array.from({ length: pos.count }, (_, i) => i))
    geo.rotateZ(roll).rotateY(yaw).translate(x, y, z)
    parent.parts ??= []
    parent.parts.push(geo)
}

function bean(p, c, x, y, z, w, h, d, roll = 0, yaw = 0, segments = 20) {
    const g = new THREE.SphereGeometry(1, segments, Math.round(segments * 0.65))
    part(p, g.scale(w, h, d), c, x, y, z, roll, yaw)
}

function line(p, c, radius, points) {
    const vs = points.map((v) => new THREE.Vector3(...v))
    const curve = new THREE.CatmullRomCurve3(vs)
    part(p, new THREE.TubeGeometry(curve, vs.length * 3, radius, 8), c)
    for (const v of [vs[0], vs.at(-1)]) bean(p, c, ...v.toArray(), radius, radius, radius, 0, 0, 8)
}

function star(p, x, y, z, r, c = honey, tilt = 0, pitch = 0) {
    const shape = new THREE.Shape()
    for (let i = 0; i < 10; i++) {
        const a = PI * (i / 5 + 0.5),
            m = r * (i % 2 ? 0.5 : 0.92)
        shape[i ? 'lineTo' : 'moveTo'](cos(a) * m, sin(a) * m)
    }
    shape.closePath()
    const g = new THREE.ExtrudeGeometry(shape, {
        depth: r * 0.15,
        bevelSegments: 2,
        bevelThickness: r * 0.1,
        bevelSize: r * 0.12,
    })
    part(p, g.rotateX(pitch), c, x, y, z, tilt)
}

function freeze(group, material) {
    for (const child of group.children) freeze(child, material)
    if (!group.parts) return
    const mesh = new THREE.Mesh(mergeGeometries(group.parts), material)
    mesh.name = group.name + 'Shape'
    mesh.castShadow = true
    group.add(mesh)
    for (const g of group.parts) g.dispose()
    delete group.parts
}

export const meshKit = { joint, paint, part, bean, line, star, profile, freeze }
export { joint, paint, part, bean, line, star, profile, freeze }

function ear(head, animal, side) {
    const node = joint(head, side < 0 ? 'EarL' : 'EarR', 0.282 * side, 0.298, -0.042)
    if (animal === 'fox') {
        part(
            node,
            profile([
                [-0.08, 0.19, 0.128],
                [0.07, 0.192, 0.13],
                [0.16, 0.163, 0.112],
                [0.242, 0.128, 0.094],
                [0.25, 0.123, 0.09],
                [0.35, 0.076, 0.06],
                [0.394, 0.053, 0.045],
                [0.415, 0.032, 0.028],
                [0.425, 0],
            ]),
            (_, y) => (y > 0.245 ? cinnamon : orange),
        )
        part(
            node,
            profile([
                [0.045, 0.105, 0.022, 0, 0.103],
                [0.09, 0.11, 0.035, 0, 0.105],
                [0.16, 0.085, 0.027, 0, 0.098],
                [0.27, 0.043, 0.021, 0, 0.074],
                [0.315, 0.024, 0.012, 0, 0.066],
                [0.33, 0, 0, 0, 0.062],
            ]),
            0xffd5ab,
        )
    } else if (animal === 'bunny') {
        if (side === -1) {
            // Bend one tip forwards. The ear root stays attached when a hat spreads the ears.
            part(
                node,
                profile([
                    [-0.079, 0],
                    [0.09, 0.122, 0.083],
                    [0.23, 0.129, 0.1, 0, 0.01],
                    [0.32, 0.126, 0.105, -0.018, 0.033],
                    [0.4, 0.109, 0.093, -0.06, 0.077],
                    [0.434, 0.082, 0.068, -0.101, 0.109],
                    [0.448, 0, 0, -0.137, 0.13],
                ]),
                ivory,
            )
            bean(node, coral, -0.014, 0.182, 0.08, 0.074, 0.17, 0.048, 0.111)
            bean(node, ivory, -0.145, 0.344, 0.147, 0.139, 0.091, 0.087, 0.602, 0, 26)
        } else {
            bean(node, ivory, 0, 0.218, 0, 0.131, 0.338, 0.101, 0, 0, 28)
            bean(node, coral, 0, 0.244, 0.056, 0.078, 0.247, 0.055)
        }
    }
    return node
}

function face(head, animal, skin) {
    const form = silhouettes[animal]
    const fox = animal === 'fox'
    const snout = animal === 'royal_unicorn'
    const muzzle = !['hero_gecko', 'axolotl', 'owl', 'crystal_dragon'].includes(animal)
    const bill = animal === 'owl'
    const cheeks = new THREE.SphereGeometry(1, 64, 36)
    const v = cheeks.attributes.position
    // Two tightly spaced latitude rings follow the curved edge of a lighter coat,
    // keeping the color transition crisp even from the sides.
    for (let i = 0; i < v.count; i++) {
        const row = Math.floor(i / 65)
        const a = (2 * PI * (i % 65)) / 64
        const xn = -cos(a),
            zn = sin(a)
        let y = v.getY(i)
        if (skin.bib) {
            const border =
                -0.23 + 0.171 * Math.exp(-18 * xn * xn) - 0.13 * Math.exp(-34 * (abs(xn) - 0.43) ** 2)
            const cutoff = Math.max(-0.87, border - 0.73 * clamp((0.14 - zn) * 1.75) ** 2)
            y =
                row <= 18
                    ? cutoff + (1 - cutoff) * y
                    : cutoff - 0.004 - (cutoff + 0.996) * sin(((row - 19) * PI) / 34)
        }
        const radius = Math.sqrt(Math.max(0, 1 - y * y))
        v.setXYZ(i, xn * radius * cheekWidth(form, y), y, zn * radius)
    }
    cheeks.computeVertexNormals()
    // Smooth the UV sphere's shared longitude after changing its silhouette.
    const n = cheeks.attributes.normal
    for (let i = 0; i < n.count; i += 65) {
        const normal = new THREE.Vector3()
            .fromBufferAttribute(n, i)
            .add(new THREE.Vector3().fromBufferAttribute(n, i + 64))
            .normalize()
        n.setXYZ(i, ...normal.toArray())
        n.setXYZ(i + 64, ...normal.toArray())
    }
    cheeks.scale(0.576, 0.489, 0.486)
    part(head, cheeks, (_, y, z, i) => (skin.bib && i >= 65 * 19 ? skin.bib : skin.fur))
    const eyes = joint(head, 'Eyes')
    const smiles = joint(head, 'Smiles')
    const mouth = joint(head, 'Mouth')
    const grin = joint(head, 'Grin')
    const {
        snout: extension,
        eyes: [eyeWidth, eyeHeight],
    } = form
    const noseScale = animal === 'dog' ? 1.54 : fox || animal === 'moon_wolf' ? 1.2 : 1
    mouth.position.z = grin.position.z = extension
    for (const s of [-1, 1]) {
        const yaw = 0.357 * s
        if (muzzle) {
            const color = snout ? 0xffcee3 : skin.bib || white
            bean(
                head,
                color,
                0.065 * s,
                -0.127,
                0.448,
                snout ? 0.139 : 0.116,
                snout ? 0.116 : 0.081 + extension * 0.28,
                0.067 + extension,
                0,
                0.12 * s,
            )
        }
        if (fox) {
            bean(head, ivory, 0.225 * s, 0.146, 0.421, 0.056, 0.028, 0.031, 0.18 * s, yaw)
            for (let n = 0; n < 2; n++) {
                const tuft = profile(
                    [
                        [-0.089, 0.015],
                        [0, 0.082, 0.123],
                        [0.098, 0.046, 0.059],
                        [0.181, 0],
                    ],
                    16,
                )
                part(
                    head,
                    tuft,
                    ivory,
                    (0.451 - n * 0.064) * s,
                    -0.131 - 0.091 * n,
                    0.128,
                    -s * (1.097 + n * 0.21),
                )
            }
        }
        bean(eyes, ink, 0.218 * s, -0.006, 0.449, 0.072 * eyeWidth, 0.094 * eyeHeight, 0.027, 0, yaw, 28)
        bean(
            eyes,
            0x875068,
            0.216 * s,
            -0.056 * eyeHeight,
            0.468,
            0.036 * eyeWidth,
            0.022 * eyeHeight,
            0.008,
            0,
            yaw,
        )
        bean(
            eyes,
            white,
            (0.218 - 0.021 * eyeWidth) * s,
            0.031 * eyeHeight,
            0.482,
            0.022 * eyeWidth,
            0.024 * eyeHeight,
            0.01,
            0,
            yaw,
        )
        bean(
            eyes,
            white,
            (0.218 + 0.024 * eyeWidth) * s,
            -0.034 * eyeHeight,
            0.465,
            0.009 * eyeWidth,
            0.01 * eyeHeight,
            0.008,
        )
        line(smiles, ink, 0.016, [
            [0.157 * s, -0.018, 0.48],
            [0.186 * s, 0.016, 0.469],
            [0.223 * s, 0.023, 0.46],
            [0.279 * s, -0.018, 0.431],
        ])
        const blush = cheekDepth(form, 0.334, -0.101)
        bean(head, coral, 0.334 * s, -0.101, blush, 0.078, 0.038, 0.019, 0, 0.6 * s)
        for (const dx of [-0.018, 0.014]) {
            const x = 0.334 + dx
            line(head, 0xffdacd, 0.004, [
                [(x - 0.005) * s, -0.109, blush + 0.021 - 0.7 * dx],
                [(x + 0.005) * s, -0.095, blush + 0.021 - 0.7 * dx],
            ])
        }
        if (muzzle)
            line(mouth, ink, 0.011, [
                [0, -0.113, 0.516],
                [0.035 * s, -0.14, 0.518],
                [0.068 * s, -0.136, 0.518],
                [0.088 * s, -0.112, 0.516],
            ])
        else if (!bill)
            line(mouth, ink, 0.011, [
                [0, -0.147, 0.472],
                [0.063 * s, -0.139, 0.47],
                [0.107 * s, -0.11, 0.471],
            ])
    }
    if (muzzle) {
        bean(head, skin.nose ?? ink, 0, -0.079, 0.507 + extension, 0.044 * noseScale, 0.03 * noseScale, 0.025)
        bean(head, white, -0.011, -0.069, 0.53 + extension, 0.01, 0.005, 0.004)
        line(head, ink, 0.01, [
            [0, -0.096, 0.513 + extension],
            [0, -0.114, 0.516 + extension],
        ])
    } else {
        grin.position.z = -0.044
        if (bill) grin.position.y = -0.014
    }
    bean(grin, ink, 0, -0.157, 0.508, 0.076, 0.065, 0.017)
    bean(grin, coral, 0, -0.182, 0.522, 0.054, 0.031, 0.012)
    return { eyes, smiles, mouth, grin }
}

function character(parent, animal, skin) {
    const { fur } = skin
    const form = silhouettes[animal]
    const legs = [],
        arms = [],
        ears = []
    const body = joint(parent, 'Body', 0, 0.36)
    bean(body, fur, 0, 0, 0, 0.323, 0.337, 0.275, 0, 0, 32)
    bean(body, skin.belly || skin.bib || 0xffe4cc, 0, -0.033, 0.19, 0.227, 0.227, 0.098)
    const tail = joint(body, 'Tail', 0.12, -0.133, -0.205)
    if (animal === 'fox') {
        part(
            tail,
            profile([
                [-0.05, 0],
                [0, 0.084],
                [0.12, 0.144],
                [0.27, 0.18],
                [0.385, 0.166],
                [0.399, 0.16],
                [0.48, 0.126, 0.121, -0.018],
                [0.56, 0.078, 0.075, -0.042],
                [0.625, 0.038, 0.034, -0.081],
                [0.683, 0, 0, -0.142],
            ]),
            (_, y) => (y > 0.39 ? ivory : orange),
        )
    } else if (animal === 'bunny') {
        bean(tail, white, 0, 0.056, -0.075, 0.136, 0.129, 0.133)
    }
    const head = joint(body, 'Head', 0, 0.591)
    head.scale.set(...form.head)
    const features = face(head, animal, skin)
    for (const s of [-1, 1]) {
        const side = s < 0 ? 'L' : 'R'
        const leg = joint(parent, 'Foot' + side, 0.167 * s, 0.195, 0)
        leg.scale.set(form.feet[0], 1, form.feet[1])
        legs.push(leg)
        const arm = joint(body, 'Arm' + side, 0.266 * s, 0.087, 0.034)
        sculptLimbs(animal, skin, s, arm, leg, meshKit)
        arm.scale.set(form.wrist, 1, form.wrist)
        arms.push(arm)
        ears.push(ear(head, animal, s))
    }
    const collar = joint(body, 'Collar')
    bean(collar, skin.scarf || teal, 0, 0.126, 0, 0.365, 0.092, 0.324)
    bean(collar, skin.scarf || 0x099b92, 0, 0.078, 0.251, 0.208, 0.072, 0.085)
    bean(collar, ivory, 0, 0.074, 0.323, 0.088, 0.088, 0.026)
    star(collar, 0, 0.074, 0.35, 0.072)
    const nodes = { body, head, tail, legs, arms, ears, collar, ...features }
    return { ...nodes, ...addFeatures(animal, nodes, meshKit) }
}

const styles = {
    tophat(p) {
        const plum = 0x55356e
        bean(p, plum, 0, 0, 0, 0.388, 0.045, 0.36)
        part(
            p,
            profile([
                [0, 0],
                [0, 0.224],
                [0.278, 0.271],
                [0.312, 0.26],
                [0.315, 0],
            ]),
            plum,
        )
        part(
            p,
            profile([
                [0.045, 0.239],
                [0.125, 0.253],
            ]),
            0xec4267,
        )
        bean(p, 0xa080bb, -0.139, 0.216, 0.201, 0.027, 0.06, 0.017, -0.13, -0.55)
        star(p, 0.097, 0.094, 0.247, 0.066)
    },
    cap(p) {
        const blue = 0x3784ed
        bean(p, 0x294ba9, 0, 0.005, 0.279, 0.378, 0.042, 0.35)
        bean(p, blue, 0, 0.024, 0.283, 0.379, 0.045, 0.352)
        part(
            p,
            profile([
                [0, 0],
                [0, 0.385, 0.371],
                [0.08, 0.375, 0.361],
                [0.161, 0.328, 0.319],
                [0.22, 0.26, 0.25],
                [0.271, 0.158],
                [0.29, 0],
            ]),
            blue,
        )
        bean(p, 0x214d9e, 0, 0.29, 0, 0.055, 0.024, 0.055)
        star(p, 0, 0.154, 0.328, 0.092, white, 0, -0.645)
    },
    crown(p) {
        const points = 8
        const g = profile(
            [
                [0, 0.292],
                [0.05, 0.298],
                [0.194, 0.335],
                [0.194, 0.301],
                [0.054, 0.265],
                [0.0, 0.269],
                [0, 0.292],
            ],
            points * 8,
        )
        const a = g.attributes.position
        for (let i = 0; i < a.count; i++) {
            if (a.getY(i) > 0.1) a.setY(i, 0.137 + 0.159 * (abs((i % 8) - 4) / 4) ** 1.5)
        }
        g.computeVertexNormals()
        part(p, g, honey)
        for (let i = 0; i < points; i++) {
            const r = (i * PI * 2) / points
            bean(p, 0xffdf77, 0.317 * cos(r), 0.289, 0.317 * sin(r), 0.031, 0.031, 0.031)
        }
        part(
            p,
            profile([
                [-0.012, 0.277],
                [0, 0.306],
                [0.045, 0.305],
                [0.059, 0.28],
            ]),
            0xe89124,
        )
        bean(p, 0xffe6aa, 0, 0.113, 0.305, 0.073, 0.09, 0.028)
        bean(p, 0xf33865, 0, 0.113, 0.321, 0.057, 0.073, 0.029)
        bean(p, white, -0.016, 0.142, 0.348, 0.015, 0.019, 0.006)
    },
    wizard(p) {
        const violet = 0x945ae8
        bean(p, 0x6935b2, 0, 0, 0, 0.472, 0.057, 0.466)
        bean(p, violet, 0, 0.017, 0, 0.47, 0.054, 0.46)
        part(
            p,
            profile([
                [0, 0.312],
                [0.159, 0.25, 0.25, 0.012],
                [0.25, 0.212, 0.208, 0.04],
                [0.36, 0.16, 0.153, 0.077],
                [0.451, 0.115, 0.112, 0.129],
                [0.52, 0.077, 0.074, 0.194],
                [0.556, 0.044, 0.042, 0.272],
                [0.565, 0, 0, 0.365],
            ]),
            violet,
        )
        part(
            p,
            profile([
                [0.061, 0.308],
                [0.125, 0.285],
            ]),
            0xffb63f,
        )
        star(p, -0.014, 0.223, 0.232, 0.079, honey, 0, -0.424)
        star(p, 0.13, 0.387, 0.139, 0.051, 0xffedab, 0.36, -0.353)
        star(p, 0.334, 0.539, 0.033, 0.067, honey, 0.39)
        star(p, 0.144, 0.174, 0.212, 0.035, white, -0.33, -0.45)
    },
    headphones(p) {
        const band = []
        for (let i = 0; i <= 16; i++) {
            const a = (i * PI) / 16
            band.push([0.581 * cos(a), 0.562 * sin(a), 0.048])
        }
        line(p, 0x195071, 0.049, band)
        line(
            p,
            teal,
            0.037,
            band.map(([x, y, z]) => [x * 1.05, y * 1.046, z]),
        )
        for (const s of [-1, 1]) {
            bean(p, 0x244369, 0.565 * s, 0, 0.039, 0.089, 0.203, 0.176)
            bean(p, teal, 0.621 * s, 0, 0.04, 0.105, 0.19, 0.164)
            bean(p, honey, 0.7 * s, 0, 0.04, 0.039, 0.125, 0.11)
            bean(p, 0xffe697, 0.733 * s, 0, 0.04, 0.012, 0.073, 0.066)
        }
    },
}

export function createBuddy(animal) {
    const avatar = avatars.find((item) => item.id === animal) || avatars[0]
    animal = avatar.id
    const skin = species[animal]
    const form = silhouettes[animal]
    const [width, height, depth] = form.torso
    const neck = 0.102 + 0.46 * (height - 1)
    const [earX, hatX, earY] = skin.ear || [0.273, 0.337, 0.298]
    const root = new THREE.Group()
    root.name = avatar.label.replaceAll(' ', '')
    const mat = paint()
    const rig = joint(root, 'Pose')
    const pose = { rig, ...character(rig, animal, skin) }
    const {
        body,
        head,
        arms,
        legs,
        ears,
        tail,
        eyes,
        mouth,
        smiles,
        grin,
        wings,
        cape,
        horn,
        forelock,
        gills,
    } = pose
    const hats = new Map()
    for (const [name, build] of Object.entries(styles)) {
        const hat = joint(head, name, 0, name === 'headphones' ? 0 : name === 'crown' ? 0.396 : 0.37, 0.04)
        build(hat)
        hat.visible = false
        hats.set(name, hat)
    }
    freeze(root, mat)
    fitTorso(body.getObjectByName('BodyShape'), form.torso)
    fitTorso(body.getObjectByName('Collar'), form.torso)
    let equipped, wearing
    function setHat(id) {
        if (equipped) equipped.visible = false
        equipped = hats.get(id)
        wearing = Boolean(id && id !== 'none' && id !== 'headphones')
        if (equipped) equipped.visible = true
    }
    // Leave standing poses and asset exports free of activity meshes. Each prop
    // is built once when first used, then its joints are driven in pose space.
    const activities = new Map()
    const localHand = new THREE.Vector3()
    const paw = new THREE.Vector3()
    const aim = new THREE.Quaternion()
    const inverseBody = new THREE.Quaternion()
    const restY = grin.position.y
    let prop
    function update(seconds = 0, mood = 'idle', elapsedSeconds = 0, activity = null, seated = 0, speaking = null) {
        const sit = activity ? clamp(seated) : 0
        if (prop) prop.tool.visible = false
        if (sit > 0) {
            if (!activities.has(activity)) {
                activities.set(
                    activity,
                    buildActivity(activity, rig, { joint, part, bean, star, freeze }, mat),
                )
            }
            prop = activities.get(activity)
            prop.tool.visible = true
        }
        const t = seconds,
            e = elapsedSeconds
        const walk = mood === 'walk'
        const reaction = clamp(8 * e) * clamp(5 * (2 - e))
        const think = mood === 'think' ? reaction : 0
        const wave = mood === 'wave' ? reaction : 0
        const joy = mood === 'happy' || mood === 'celebrate' ? reaction : 0
        const dancing = mood === 'celebrate' && !sit
        const step = walk ? sin(t * 11) * (1 - sit) : 0
        const breath = sin(t * 2.84)
        const jump = dancing ? 0 : Math.pow(abs(sin(e * PI * 1.65)), 0.8) * joy * (1 - sit)
        const stretch = (0.017 * breath + 0.082 * jump - 0.036 * joy) * (1 - sit)
        rig.scale.set(1 - stretch * 0.5, 1 + stretch, 1 - stretch * 0.5)
        rig.position.set(0, 0.056 * abs(step) + 0.175 * jump, 0)
        rig.rotation.y = 0
        body.rotation.set(0, 0, 0.053 * step + 0.075 * wave + 0.071 * joy * sin(e * 10))
        head.rotation.z = 0.032 * sin(t * 1.67) - 0.23 * think + 0.069 * wave
        head.rotation.y = sin(t * 0.91) * 0.046 + 0.155 * think
        head.rotation.x = -0.021 * breath - 0.143 * think - 0.093 * jump
        tail.rotation.z =
            (skin.plume ? -0.98 : -0.32) + 0.18 * sin(t * 3.4) + step * 0.15 + joy * 0.24 * sin(t * 15)
        tail.rotation.y = 0.15 * cos(t * 3.7)
        const desk = activity === 'desk'
        const reading = activity === 'bed'
        body.position.set(0, 0.36 - 0.023 * sit, (desk ? 0.078 : 0.028) * sit)
        head.position.y = neck + 0.489 * form.head[1] + sit * (0.009 * breath + 0.038 * joy * sin(e * 12))
        tail.position.set(0.12 + 0.093 * sit, -0.133, -0.205 + 0.094 * sit)
        if (sit > 0) {
            const manual = mood === 'wave'
            const press = manual ? sin(PI * THREE.MathUtils.smoothstep(e, 0, reading ? 1.025 : 0.42)) : 0
            const gaze = desk
                ? -0.209 + sin(t * 2.4) * 0.075
                : reading
                  ? sin(t * 2.15) * 0.15
                  : sin(t * 3.8) * 0.081
            body.rotation.z *= 1 - sit * 0.55
            head.rotation.y += sit * gaze
            head.rotation.x +=
                sit *
                ((desk ? 0.214 : reading ? 0.172 : -0.066) - 0.21 * joy - (reading ? 0.169 : 0.08) * press)
            head.rotation.z += sit * (0.041 * sin(2.61 * t) - 0.038 * press)
            // Keep the tail curled alongside the seat rather than through the back.
            tail.rotation.y -= (skin.plume ? 0.61 : 0.4) * sit
            tail.rotation.z += (skin.plume ? 0.245 : -0.518) * sit
            prop.pose({ t, e, joy, think, manual })
            prop.tool.scale.setScalar(Math.max(0.0001, THREE.MathUtils.smoothstep(sit, 0.38, 0.92)))
            inverseBody.copy(body.quaternion).invert()
        }
        for (let i = 0; i < 2; i++) {
            const s = i * 2 - 1
            const arm = arms[i]
            const raised = joy + (i ? wave : 0)
            arm.position.x = s * (0.266 * width + 0.041 * raised)
            arm.position.z = 0.034 + 0.154 * raised + (i ? 0 : think * 0.19)
            arm.scale.y = height + 0.25 * raised
            arm.rotation.y = 0
            arm.rotation.z =
                s *
                (0.285 +
                    0.06 * breath +
                    joy * (1.72 + 0.235 * sin(t * 13)) +
                    (i ? wave * (1.77 + 0.325 * sin(e * 17)) : -think * 1.16))
            arm.rotation.x = -step * s * 0.82 - (i ? wave * 0.27 : think * 1.41)
            arm.position.y = neck - 0.015 + (i ? 0 : 0.084 * think)
            if (sit > 0) {
                // Solve the shoulder-to-grip rotation in torso space. The paw
                // centre is 0.215 below the shoulder with a 0.014 forward offset.
                arm.position.z += ((desk ? 0.195 : 0.169) - arm.position.z) * sit
                localHand.copy(prop.grips[i])
                if (prop.restingHand !== i)
                    localHand.applyQuaternion(prop.tool.quaternion).add(prop.tool.position)
                localHand.sub(body.position).applyQuaternion(inverseBody).sub(arm.position)
                const tip = 0.014 * arm.scale.z
                const reach = Math.sqrt(Math.max(0, localHand.lengthSq() - tip ** 2))
                paw.set(0, -reach, tip)
                aim.setFromUnitVectors(paw.normalize(), localHand.normalize())
                arm.quaternion.slerp(aim, sit)
                arm.scale.y += (reach / 0.215 - arm.scale.y) * sit
            }
            // Carry the feet forward with the hips to clear the belly as the buddy sits.
            legs[i].position.set(
                s * 0.167 * form.feet[0],
                0.195 - 0.054 * sit,
                body.position.z + (0.123 + 0.2 * (depth - 1)) * sit,
            )
            legs[i].rotation.set(
                s * (0.84 * step + 0.29 * jump) - sit * (1.415 + 0.04 * sin(3 * t + i)),
                s * 0.17 * sit,
                0,
            )
            ears[i].position.x = s * (wearing ? hatX : earX)
            ears[i].position.y = earY
            ears[i].rotation.z =
                -s *
                ((skin.spread ?? (i ? 0.18 : 0.26)) +
                    (wearing && !skin.ear ? 0.325 : 0) +
                    0.074 * sin(t * 3.4 + i) +
                    joy * 0.11 * cos(e * 12 + i))
            ears[i].rotation.x = (wearing ? -0.205 : -0.05) + sit * 0.059 * sin(t * 5.1 + i)
        }
        if (horn) {
            forelock.visible = !wearing
            horn.rotation.x = wearing ? 1.14 : 0.178
            horn.scale.setScalar(wearing ? 0.6 : 1)
            horn.position.set(0, wearing ? 0.202 : 0.306, wearing ? 0.426 : 0.317)
        }
        if (cape) cape.rotation.x = 0.65 + 0.074 * breath + 0.35 * abs(step)
        if (gills) {
            for (let i = 0; i < gills.length; i++)
                gills[i].rotation.x = (0.18 + 0.193 * joy) * sin(t * 3.79 + (i % 3) * 1.474)
        }
        if (wings) {
            const flap = sin(t * (joy ? 13 : 5)) * (0.13 + 0.23 * joy)
            wings[0].rotation.y = -0.184 - flap
            wings[1].rotation.y = 0.184 + flap
        }
        if (animal === 'dog') tail.rotation.z += 0.208 * sin(t * 9.7)
        if (animal === 'cat') ears[0].rotation.x -= 0.193 * Math.max(0, cos(t * 3.6)) ** 16
        if (animal === 'owl' && !sit && mood === 'idle') head.rotation.y += 0.214 * sin(t * 1.43)
        const blink = clamp((abs(((t + 1.707) % 3.77) - 2) - 0.015) * 11)
        eyes.scale.y = 0.05 + 0.95 * blink
        eyes.visible = joy < 0.6
        mouth.visible = joy < 0.6 && wave < 0.6
        smiles.visible = !eyes.visible
        grin.visible = !mouth.visible
        grin.scale.x = grin.scale.y = 1
        grin.position.y = restY
        if (dancing) dance(animal, e, pose)
        else if (!sit && mood !== 'idle' && !walk) gesture(mood, e, pose)
        if (speaking != null) {
            mouth.visible = speaking < 0.1
            grin.visible = !mouth.visible
            grin.scale.x = 0.68 + 0.32 * speaking
            grin.scale.y = 0.27 + 0.73 * speaking
            // Anchor the top lip instead of scaling around the head origin.
            grin.position.y = restY - 0.11 * (1 - grin.scale.y)
        }
        body.userData.poseOutfit?.(sit, t, joy)
    }
    update()
    return { root, setHat, update, torso: form.torso }
}
