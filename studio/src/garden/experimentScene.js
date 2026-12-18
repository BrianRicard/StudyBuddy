import * as T from 'three'
import { RoundedBoxGeometry } from 'three/addons/geometries/RoundedBoxGeometry.js'
import { bean, part, line, freeze } from '../buddy.js'
import { makeRoots, planter } from './diorama.js'
import { createPlant } from './plants.js'
import { control, readings } from './experiment.js'

const spacing = 1.58
const cm = 0.145
const { sin, cos, PI } = Math

function weather(board, light, x) {
    const cloud = light === 'shade'
    const y = 1.85
    const sun = light === 'scorching' ? 0xff7735 : 0xffc926
    if (cloud) {
        for (const side of [-1, 1])
            bean(board, 0x9cb5e2, x + side * 0.21, y - 0.04, 0, 0.21, 0.2, 0.2)
        bean(board, 0xc2d1f4, x, y + 0.032, 0, 0.27, 0.28, 0.265)
    } else {
        for (let i = 0; i < 8; i++) {
            const a = (PI * i) / 4
            bean(board, sun, x - 0.37 * sin(a), y + 0.37 * cos(a), 0, 0.04, 0.08, 0.042, a, 0, 10)
        }
        bean(board, sun, x, y, 0, 0.25, 0.25, 0.25)
    }
    for (const s of [-1, 1]) {
        bean(board, 0x552f40, x + s * 0.085, y, 0.24, 0.026, 0.044, 0.027)
        bean(board, 0xff8e93, x + s * 0.145, y - 0.069, 0.208, 0.043, 0.025, 0.023)
    }
    line(board, 0x552f40, 0.012, [[x - 0.036, y - 0.06, 0.26], [x, y - 0.082, 0.26], [x + 0.036, y - 0.06, 0.26]])
}

function makeBench(trial) {
    const bench = new T.Group()
    const box = (color, x, y, z, w, h, d, radius = 0.04) =>
        part(bench, new RoundedBoxGeometry(w, h, d, 1, radius), color, x, y, z)
    box(0xc9754e, 0, -1.12, 0, 6.53, 0.32, 1.95, 0.15)
    box(0xffc87f, 0, -1, 0, 6.64, 0.2, 2.02, 0.092)
    for (const i of [0, 1]) {
        const { light, water } = i ? trial : control
        const x = (i ? 1 : -1) * spacing
        const rail = i ? 0x8f74e8 : 0x17b697
        const rim = i ? 0xc5aeff : 0x75ebbe
        planter(bench, x, water, rail, rim)
        if (water === 'soaked') {
            box(0x4bb7eb, x, 0.01, 0.05, 2.39, 0.058, 1.05)
            for (const s of [-1, 1])
                bean(bench, 0xbbf5ff, x + s * 0.72, 0.04, -s * 0.12, 0.31, 0.013, 0.08)
        } else if (water === 'dry') {
            for (const s of [-1, 1]) {
                const edge = x + 0.78 * s
                line(bench, 0x965139, 0.019, [
                    [edge, 0, 0.574], [edge - 0.1, -0.15, 0.574], [edge + 0.06, -0.28, 0.574],
                    [edge - 0.09, -0.51, 0.574],
                ])
            }
        }
        // The zero mark is level with the soil. One small tick per centimetre.
        const ruler = x - 1.13
        box(0xffdc79, ruler, 1.19, 0.41, 0.21, 2.48, 0.1)
        for (let n = 0; n <= 16; n++) {
            const long = n % 5 === 0
            box(0x97523e, ruler + (long ? 0 : 0.045), cm * n, 0.461, long ? 0.17 : 0.08, 0.019, 0.02)
        }
        weather(bench, light, x + 0.91)
    }
    freeze(bench, new T.MeshStandardMaterial({ vertexColors: true }))
    return bench
}

// Share the garden renderer, motion preference, clock and disposal routine.
// Rebuild plants only on an observation, never in the animation loop.
export function makeExperimentScene(dispose) {
    const scene = new T.Scene()
    const camera = new T.OrthographicCamera(-4, 4, 3, -3, 0.1, 40)
    const key = new T.DirectionalLight(0xffefd6, 2.3)
    key.position.set(-3, 7, 4)
    scene.add(key, new T.HemisphereLight(0xfefaff, 0xffdbcc, 1.85))
    const samples = new T.Group()
    scene.add(samples)
    let bench, pair, started, labels, lastSize
    function sync(trial, time) {
        if (!trial.day || !bench) {
            if (bench) {
                scene.remove(bench)
                dispose(bench)
            }
            bench = makeBench(trial)
            scene.add(bench)
        }
        started = time
        labels = document.querySelector('.labCards')
        lastSize = ''
        dispose(samples)
        samples.clear()
        pair = readings(trial).map((data, i) => {
            const x = (i ? 1 : -1) * spacing
            const plant = createPlant(trial.kind, 3, data)
            const roots = makeRoots(trial.kind, 3)
            plant.position.set(x, 0, 0.54)
            roots.position.x = x
            samples.add(plant, roots)
            const height = new T.Box3().setFromObject(plant).max.y
            const scale = { y: data.height * cm / height, size: 0.51 + data.growth * 0.49 }
            const previous = trial.day && pair ? pair[i].scale : scale
            return { plant, roots, scale, previous }
        })
    }
    function render(renderer, canvas, time, still) {
        const w = canvas.clientWidth
        const h = canvas.clientHeight
        if (!w || !h) return
        if (lastSize !== w + '/' + h) {
            lastSize = w + '/' + h
            const header = labels.offsetHeight + 12
            const unit = Math.min(w / 6.89, Math.max(h - header, 1) / 4.13)
            camera.left = -(camera.right = w / unit / 2)
            camera.bottom = -(camera.top = h / unit / 2)
            const centre = 0.48 + header / unit / 2
            camera.position.set(0, centre + 2.13, 12)
            camera.lookAt(0, centre, 0)
            camera.updateProjectionMatrix()
            labels.style.width = Math.min(w, Math.max(310, unit * spacing * 4)) + 'px'
        }
        const f = still ? 1 : T.MathUtils.smoothstep(time - started, 0, 0.55)
        for (const { plant, roots, scale, previous } of pair) {
            const width = T.MathUtils.lerp(previous.size, scale.size, f)
            plant.scale.set(width, T.MathUtils.lerp(previous.y, scale.y, f), width)
            plant.rotation.z = still ? 0 : 0.016 * sin(time * 1.6)
            roots.scale.set(width, width, 1)
        }
        renderer.render(scene, camera)
    }
    return { sync, render, close: () => dispose(scene) }
}
