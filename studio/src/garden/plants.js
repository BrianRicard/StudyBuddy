import * as T from 'three'
import { mergeGeometries } from 'three/addons/utils/BufferGeometryUtils.js'

const { sin, cos, PI } = Math
const tau = PI * 2
const stem = 0x499346,
    mint = 0x72bf45,
    light = 0xbce95b
const mul = ([x, y, z], n) => [x * n, y * n, z * n]
const add = ([x, y, z], [a, b, c]) => [x + a, y + b, z + c]

// Bake all the petals, veins and seeds into one draw call. The anchors in
// userData remain relative to the soil, so visitors can ride a swaying leaf.
export function createPlant(kind, stage, stress) {
    const root = new T.Group()
    root.name = kind + '-' + stage
    const parts = []
    function paint(g, tint) {
        g.deleteAttribute('uv')
        const color = new T.Color(tint)
        const n = g.attributes.position.count
        const colors = new Float32Array(n * 3)
        for (let i = 0; i < n; i++) color.toArray(colors, 3 * i)
        g.setAttribute('color', new T.BufferAttribute(colors, 3))
        parts.push(g)
    }
    function oval(c, xyz, w, h = w, d = w, angle = 0, tilt = 0) {
        const detail = w < 0.05 ? 7 : w < 0.1 ? 10 : 14
        const g = new T.SphereGeometry(1, detail, detail - 2)
        g.scale(w, h, d)
            .rotateX(tilt)
            .rotateZ(angle)
            .translate(...xyz)
        paint(g, c)
    }
    function vine(c, r, ...points) {
        const curve = new T.CatmullRomCurve3(points.map((p) => new T.Vector3(...p)))
        paint(new T.TubeGeometry(curve, points.length * 3, r, 6), c)
    }
    function curl([x, y, z], side) {
        const arc = [[x, y, z]]
        for (let i = 0; i <= 14; i++) {
            const a = i * 0.54,
                r = 0.146 - i * 0.008
            arc.push([x + side * (0.21 + r * sin(a)), y + 0.16 - r * cos(a), z + i * 0.004])
        }
        vine(mint, 0.015, ...arc)
    }

    // Form each blade along a curved midrib. Peas have smooth leaflets,
    // pumpkin leaves are palmate and radishes have deeply lobed edges.
    function leaf(a, b, width, color, type = kind) {
        const delta = b.map((v, i) => v - a[i])
        const side = Math.sign(delta[0]) || 1
        const normal = new T.Vector3(-delta[1] * side, Math.abs(delta[0]), -0.28).normalize().toArray()
        function blade(t, s) {
            const wave = sin(t * PI)
            let span = Math.max(0.01, wave) ** (type === 'pea' ? 0.55 : 0.72)
            if (type === 'radish') span *= 0.77 + 0.24 * sin(5 * tau * (t - 0.1)) + 0.4 * (t - 0.5)
            if (type === 'pumpkin') span *= 1.01 + 0.17 * cos(t * 3 * tau)
            if (type === 'sunflower') span *= 1.4 - 0.85 * t
            const p = add(a, mul(delta, t))
            p[1] += wave * width * 0.43
            // Bend the veins and blade together as the leaf loses firmness.
            if (stress) p[1] -= stress.wilt * Math.min(0.82, a[1] * 0.9) * t * t
            p[2] += wave * width * (0.38 - 0.49 * s * s)
            return add(p, mul(normal, span * width * s))
        }
        const g = new T.PlaneGeometry(1, 1, 4, 24)
        for (let i = 0; i < 25; i++)
            for (let j = 0; j <= 4; j++)
                g.attributes.position.setXYZ(i * 5 + j, ...blade(i / 24, j * 0.5 - 1))
        g.computeVertexNormals()
        paint(g, color)
        if (stress) {
            const tint = new T.Color(color).lerp(new T.Color(0xffcf42), stress.yellow)
            const brown = new T.Color(0xa45329)
            for (let i = 0; i < 25; i++) {
                const tip = stress.burn * T.MathUtils.smoothstep(i, 10, 21)
                const shade = tint.clone().lerp(brown, tip)
                for (let j = 0; j <= 4; j++) shade.toArray(g.attributes.color.array, (i * 5 + j) * 3)
            }
        }
        const rib = (t, s = 0) => add(blade(t, s), [0, 0.005, 0.006])
        vine(light, width * 0.045, rib(0), rib(0.34), rib(0.64), rib(0.94))
        if (width > 0.17)
            for (const s of [-0.7, 0.7])
                for (const t of [0.18, 0.42])
                    vine(light, 0.008, rib(t), rib(t + 0.1, s / 2), rib(t + 0.22, s))
        return rib(0.56)
    }
    function seed() {
        const color = { pumpkin: 0xfed998, sunflower: 0x473142, radish: 0xa85237, pea: 0x88bc40 }[kind]
        const wide = kind === 'pumpkin' || kind === 'sunflower'
        const crack = stage === 1
        for (const s of [-1, 1]) {
            const x = s * (crack ? 0.12 : 0.06)
            const shape = new T.SphereGeometry(1, 14, 12, s > 0 ? PI / 2 : -PI / 2, PI)
            shape
                .scale(wide ? 0.24 : 0.16, 0.146, 0.14)
                .rotateZ(-s * (crack ? 0.5 : 0))
                .translate(crack ? s * 0.045 : 0, crack ? 0.073 : 0.027, 0)
            paint(shape, color)
            if (kind === 'sunflower')
                vine(0xf2e5c7, 0.012, [s * 0.012, 0.082, 0.12], [x, 0.075, 0.13], [0.24 * s, 0.035, 0.045])
        }
        if (crack) {
            vine(light, 0.037, [0, 0, 0], [0, 0.15, 0], [-0.05, 0.25, 0], [0, 0.32, 0])
            oval(mint, [0.065, 0.35, 0], 0.065, 0.115, 0.05, -0.9)
            oval(light, [-0.04, 0.356, 0.02], 0.04, 0.095, 0.05, 0.45)
        }
    }
    function sunflower(p, ripe) {
        const c = add(p, [0, 0, -0.14])
        // Two offset rings of ray florets around a spiral of disk florets.
        for (let i = 0; i < 28; i++) {
            const angle = (tau * i) / 28
            const back = i % 2,
                r = ripe ? 0.34 : 0.36
            const xyz = add(c, [r * sin(angle), r * cos(angle), -back * 0.06])
            oval(
                ripe ? 0xd68529 : back ? 0xff9a07 : 0xffce12,
                xyz,
                0.092,
                ripe ? 0.12 : 0.195,
                0.05,
                -angle,
                0.08,
            )
        }
        oval(ripe ? 0x663221 : 0x8a4226, c, 0.294, 0.294, 0.127)
        const count = ripe ? 52 : 37
        for (let i = 0; i < count; i++) {
            const angle = i * PI * (3 - Math.sqrt(5))
            const r = 0.255 * Math.sqrt(i / count)
            const xyz = add(c, [r * sin(angle), r * cos(angle), 0.125 - 0.88 * r * r])
            if (ripe) {
                oval(0x432939, xyz, 0.031, 0.046, 0.03, -angle)
                oval(0xf9ca7e, add(xyz, [0, 0, 0.025]), 0.008, 0.024, 0.009, -angle)
            } else oval(i > 23 ? 0xfba029 : 0xbc6128, xyz, 0.025)
        }
    }
    function blossom(p, side) {
        const at = (x, y, z) => add(p, [x, y, z])
        if (kind === 'sunflower') return sunflower(p, false)
        if (kind === 'pumpkin') {
            if (side > 0) {
                // A ribbed ovary below the female flower is a baby pumpkin.
                for (const lobe of [-1, 0, 1])
                    oval(lobe ? stem : mint, at(lobe * 0.113, -0.404, -0.086), 0.094, 0.201, 0.129)
            }
            // Flared, five-lobed corolla.
            for (let i = 0; i < 5; i++) {
                const a = (i * tau) / 5
                oval(0xffab11, at(0.196 * sin(a), 0.196 * cos(a), -0.065), 0.204, 0.277, 0.087, -a, 0.31)
                oval(0xff7811, at(0.128 * sin(a), 0.128 * cos(a), 0.018), 0.076, 0.23, 0.025, -a, 0.25)
            }
            oval(0xffec65, at(0, 0, 0.04), 0.077, 0.14, 0.06)
        }
        if (kind === 'pea') {
            // Broad banner petal, two wings and a folded keel.
            for (const s of [-1, 1]) {
                oval(0xcb92f5, at(s * 0.13, 0.163, -0.11), 0.237, 0.277, 0.083, -s * 0.72)
                oval(0xffdbf1, at(s * 0.057, 0.087, -0.042), 0.085, 0.175, 0.045, -s * 0.5)
                oval(0xb14fe0, at(s * 0.17, -0.1, -0.03), 0.128, 0.229, 0.081, -s * 1.03)
            }
            oval(0xffc633, p, 0.071)
            oval(0xfff0f8, at(0, -0.135, 0.063), 0.112, 0.138, 0.065)
            return
        }
        if (kind === 'radish') {
            for (let i = 0; i < 4; i++) {
                const a = (i * PI) / 2 + 0.42
                oval(0xffe7fa, at(0.182 * sin(a), 0.182 * cos(a), -0.055), 0.147, 0.226, 0.056, -a)
                oval(0xef92ce, at(0.112 * sin(a), 0.112 * cos(a), -0.004), 0.047, 0.137, 0.022, -a)
            }
            oval(0xff9424, p, 0.093)
        }
        const n = kind === 'radish' ? 6 : side > 0 ? 3 : 8
        for (let i = 0; i < n; i++) {
            const a = (tau * i) / n
            oval(0xffda25, at(0.088 * sin(a), 0.088 * cos(a), 0.071), 0.037)
        }
    }
    function peas(s) {
        const at = (t) => [s * (0.48 + 0.28 * sin(t * PI)), 1.91 - t * 1.19, 0.3]
        const arc = Array.from({ length: 9 }, (_, i) => at(i / 8))
        vine(0x449344, 0.167, ...arc)
        for (const d of [-1, 1]) vine(mint, 0.038, ...arc.map((p) => add(p, [d * 0.13, 0, 0.11])))
        for (let i = 0; i < 5; i++) oval(0xabe339, add(at(0.09 + i * 0.203), [0, 0, 0.15]), 0.129)
        oval(stem, at(0), 0.17, 0.113, 0.157, s * 0.6)
        oval(mint, at(1), 0.151, 0.209, 0.16, -s * 0.5)
    }
    function pumpkin() {
        const x = 0.433,
            y = 0.531
        for (let i = 0; i < 10; i++) {
            const a = (i * tau) / 10
            oval(
                i % 2 ? 0xff7715 : 0xff9120,
                [x + 0.347 * sin(a), y, 0.185 + 0.225 * cos(a)],
                0.291,
                y,
                0.218,
            )
        }
        vine(0x628c32, 0.074, [x, 0.853, 0.2], [x, 1.133, 0.2], [0.29, 1.203, 0.19], [0, 1.181, -0.097])
        curl([x, 1.133, 0.2], 1)
    }
    function foliage() {
        const radish = kind === 'radish'
        const pea = kind === 'pea'
        const size = stage === 2 ? 0.66 : 1
        const ripe = stage === 5
        if (radish) oval(0xef3865, [0, 0, 0], 0.24 * size, 0.204 * size, 0.24 * size)
        const top = stage === 2 ? 0.61 : stage === 3 ? 1.12 : ripe && kind === 'pumpkin' ? 1.27 : 1.09
        const center = [0, top, -0.1]
        vine(stem, pea ? 0.04 : 0.055, [0, 0, 0], [-0.05, top * 0.43, -0.07], center)
        if (pea && stage > 2) {
            vine(0xc47a43, 0.04, [-0.22, 0, -0.27], [0.085, stage === 3 ? 1.58 : 2.27, -0.27])
            curl([0, top - 0.08, -0.11], -1)
        }
        const flowers = []
        for (const s of [-1, 1]) {
            const high = s > 0
            const point = (x, y, z) => mul([s * x, y, z], size)
            if (kind === 'pumpkin' && ripe && high) {
                // Only the flower with an ovary sets a pumpkin.
                pumpkin()
                leaf(center, point(0.822, 1.588, -0.223), 0.253, mint)
                continue
            }
            const base = [-0.05, radish ? 0.18 * size : top * 0.43, -0.07]
            const arm = point(0.217, high ? 0.648 : 0.79, 0.102)
            const green = high ? 0x60bd4b : 0x279c63
            vine(stem, 0.032, base, arm)
            const tip = point(1.036, high ? 0.813 : 0.97, 0.343)
            const anchor = leaf(arm, tip, (pea ? 0.21 : 0.29) * size, green, stage === 2 ? 'pea' : kind)
            if (high && stage === 3) root.userData.leaf = add(anchor, [0, 0, 0.035])
            if (stage < 4) {
                leaf(
                    center,
                    point(high ? 0.508 : 0.326, high ? 1.373 : 1.546, -0.076),
                    size * 0.175,
                    high ? mint : 0x55ac3f,
                )
            }
            if (stage === 2) continue
            const low = radish ? [0, 0.174, 0] : [-0.023, 0.32, -0.036]
            leaf(low, point(0.79, high ? 0.31 : 0.203, 0.392), pea ? 0.16 : 0.208, high ? 0x248b64 : 0x71aa34)
            const rib = leaf(
                arm,
                point(0.731, high ? 1.212 : 1.342, -0.25),
                0.211,
                high ? 0x328e47 : 0x77b932,
            )
            if (pea || kind === 'pumpkin') curl(rib, s)
            if (stage < 4) continue
            const head = point(0.556, high ? 1.629 : 1.798, 0.24)
            const end = ripe && pea ? point(0.48, 1.91, 0.24) : add(head, [0, 0, -0.14])
            const fork = point(0.26, 1.4, -0.128)
            if (kind === 'pumpkin' && ripe) {
                leaf(center, point(0.822, 1.821, -0.223), 0.253, mint)
                leaf(center, [-0.148, 2.193, -0.233], 0.233, 0x369850)
                curl(center, -1)
                continue
            }
            vine(stem, 0.044, center, fork, end)
            if (radish || pea) {
                const bud = point(0.155, high ? 1.958 : 2.215, -0.164)
                vine(stem, 0.025, fork, point(0.192, 1.746, -0.187), bud)
                oval(pea ? mint : 0xffbbdf, bud, 0.085, 0.13, 0.083, s * 0.19)
            }
            if (!ripe) {
                flowers.push(head)
                blossom(head, s)
            } else if (pea) peas(s)
            else if (radish) {
                for (const [a, rot] of [
                    [end, -s * 0.65],
                    [fork, -s * 1.26],
                ]) {
                    const offset = (n) => add(a, [-sin(rot) * n, cos(rot) * n, 0.03])
                    oval(0xcdac53, offset(0.238), 0.105, 0.332, 0.078, rot)
                    for (let i = 0; i < 3; i++)
                        oval(0xa77739, add(offset(0.093 + i * 0.116), [0, 0, 0.051]), 0.054)
                }
            } else sunflower(head, true)
        }
        if (stage === 4) root.userData.blooms = flowers
    }

    // The guide compares two mature specimens with our flowering crops.
    function fern() {
        function frond(x, h, bow, depth, c, turned = false) {
            const at = (t) => [x * t, h * t + bow * sin(PI * t), depth * t]
            vine(turned ? light : mint, 0.028, ...Array.from({ length: 10 }, (_, i) => at(i / 9)))
            for (let i = 0; i < 8; i++) {
                const t = 0.244 + i * 0.102
                const angle = Math.atan2(x, h + bow * PI * cos(PI * t))
                const len = (0.15 + sin(PI * t) * 0.175) * (turned ? 1.09 : 1)
                for (const side of [-1, 1]) {
                    const a = angle + side * 1.12
                    const dir = [sin(a), cos(a), 0]
                    const pos = (d) => add(at(t), mul(dir, d * len))
                    oval(c, pos(0.46), 0.067, len * 0.55, 0.038, -a)
                    if (turned && i < 7) {
                        // Visible sori (clusters of spore cases) on the underside.
                        for (const d of [0.25, 0.51, 0.77]) oval(0xad5324, add(pos(d), [0, 0, 0.036]), 0.025)
                    }
                }
            }
            oval(c, at(1), 0.067, 0.13, 0.04, -Math.atan2(x, h - bow * PI))
        }
        frond(-1, 1.02, 0.44, -0.1, 0x16915e)
        frond(-0.15, 2.21, 0.27, -0.23, 0x3db448)
        frond(0.985, 1.161, 0.47, -0.17, 0x258d4c)
        frond(-0.94, 0.29, 0.335, 0.22, 0x44b936)
        // Two young fronds still curled at the tips.
        for (const s of [-1, 1]) {
            const x = s * 0.691,
                y = s > 0 ? 1.942 : 1.657
            const coil = [
                [0, 0, 0],
                [x * 0.59, y * 0.54, 0.075],
            ]
            for (let i = 0; i <= 24; i++) {
                const a = i * 0.37,
                    r = 0.23 - 0.008 * i
                coil.push([x - s * r * cos(a), y + r * sin(a), 0.114])
            }
            vine(mint, 0.047, ...coil)
            oval(light, coil.at(-1), 0.068)
        }
        frond(0.968, 0.97, 0.11, 0.462, 0x93cf4e, true)
    }

    function pine() {
        const wood = 0x8c4d32
        paint(new T.CylinderGeometry(0.052, 0.148, 2.066, 12).translate(0, 1.033, 0), wood)
        function needles(point, a, scale) {
            for (let i = -3; i <= 3; i++) {
                const g = new T.ConeGeometry(0.035 * scale, (0.272 - Math.abs(i) * 0.021) * scale, 6)
                g.translate(0, 0.121 * scale, 0)
                    .rotateZ(a + i * 0.284)
                    .translate(...point)
                paint(g, i % 2 ? 0x3cb878 : 0x8bd450)
            }
        }
        for (let i = 0; i < 4; i++) {
            const y = 0.62 + i * 0.406
            const r = 0.861 - i * 0.168
            // Layered whorls of evergreen branches, with needle bundles
            // on the light-catching tips of the nearest twigs.
            paint(
                new T.ConeGeometry(r, 0.71 - i * 0.064, 11)
                    .scale(1, 1, 0.5)
                    .translate(0, y + 0.26 - i * 0.028, 0),
                i % 2 ? 0x138563 : 0x126a55,
            )
            for (const s of [-1, 1]) {
                vine(wood, 0.035, [0, y + 0.27, 0], [s * r * 0.45, y + 0.04, 0.081], [s * r, y, 0.066])
                for (let j = 0; j <= 4; j++) {
                    const t = j / 4
                    const tip = [s * r * t, y + 0.123 * (1 - t), r * (0.414 - t * 0.342)]
                    oval(
                        i % 2 ? 0x1c985f : 0x168866,
                        tip,
                        0.116,
                        0.237 - i * 0.024,
                        0.105,
                        s * (0.39 + t * 0.998),
                    )
                    if (j || s > 0) needles(add(tip, [0, 0, 0.115]), -s * (0.13 + t * 1.03), 1 - i * 0.079)
                }
            }
        }
        needles([0, 2.079, 0], 0, 1)
        for (const s of [-1, 1]) {
            const x = s * (s > 0 ? 0.406 : 0.654),
                y = s > 0 ? 1.189 : 0.794
            vine(wood, 0.03, [x, y, 0.195], [x, y - 0.134, 0.39])
            oval(wood, [x, y - 0.24, 0.39], 0.152, 0.23, 0.148)
            for (let row = 0; row < 4; row++) {
                const r = 0.113 - 0.014 * (row - 1) ** 2
                for (let k = 0; k < 7; k++) {
                    const a = (tau * (k + row * 0.5)) / 7
                    const pos = [x + r * sin(a), y - 0.118 - row * 0.09, 0.39 + r * cos(a)]
                    oval(
                        row % 2 ? 0xb26234 : 0xc37740,
                        pos,
                        0.071,
                        0.091,
                        0.065,
                        0.54 * sin(a),
                        -0.54 * cos(a),
                    )
                }
            }
        }
    }

    if (kind === 'fern') fern()
    else if (kind === 'pine') pine()
    else if (stage < 2) seed()
    else foliage()
    const mesh = new T.Mesh(
        mergeGeometries(parts),
        new T.MeshStandardMaterial({
            vertexColors: true,
            side: T.DoubleSide,
            roughness: 0.82,
        }),
    )
    for (const g of parts) g.dispose()
    mesh.castShadow = true
    root.add(mesh)
    return root
}
