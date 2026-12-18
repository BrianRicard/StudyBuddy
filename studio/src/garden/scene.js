import * as T from 'three'
import { makeGardenBed, makeRoots, wateringCan } from './diorama.js'
import { createPlant } from './plants.js'
import { createBug } from './bugs.js'
import { crops, growth } from './lessons.js'
import { bean, freeze } from '../buddy.js'
import { makeExperimentScene } from './experimentScene.js'

const plantX = 0.65
const { sin, cos, PI } = Math
const ease = (x) => T.MathUtils.smoothstep(x, 0, 1)
function particles(color, n, r) {
    const g = new T.Group()
    for (let i = 0; i < n; i++) {
        const a = i * 2.399
        bean(g, color, r * 2.6 * cos(a), r * (i % 3), r * sin(a) * 1.9, r, r, r, 0, 0, 8)
    }
    freeze(g, new T.MeshStandardMaterial({ vertexColors: true }))
    return g
}

// The garden borrows the existing WebGL renderer and dressed buddy. No second
// GL context or animation loop is needed in Android's WebView.
export function makeGardenScene(rig, dispose) {
    const scene = new T.Scene()
    const camera = new T.OrthographicCamera(-4, 4, 3, -3, 0.1, 40)
    const key = new T.DirectionalLight(0xffefd6, 2.3)
    key.position.set(-3, 7, 4)
    scene.add(key, new T.HemisphereLight(0xfefaff, 0xffdbcc, 1.85), makeGardenBed())
    const buddy = rig.root
    const home = buddy.parent
    const start = buddy.position.clone()
    scene.add(buddy)
    buddy.scale.setScalar(1.03)
    buddy.position.set(-1.46, -0.798, 0.15)
    buddy.rotation.y = 0.37
    const tray = new T.Group()
    tray.position.x = plantX
    scene.add(tray)
    const bugs = new Map()
    function bug(id) {
        if (!bugs.has(id)) {
            const visitor = createBug(id.split('-')[0])
            scene.add(visitor.root)
            bugs.set(id, visitor)
        }
        return bugs.get(id)
    }
    const grains = particles(0xffce0c, 11, 0.031)
    const can = wateringCan()
    const drops = Array.from({ length: 9 }, () => particles(0x42d8ff, 1, 0.035))
    scene.add(grains, can, ...drops)
    let plant,
        roots,
        step,
        kind,
        stage,
        guide,
        target,
        time = 0,
        lastSize = ''
    let cue,
        experiment,
        started = 0,
        carried = null
    function sync(model) {
        carried = null
        if (model.trial) {
            experiment ??= makeExperimentScene(dispose)
            experiment.sync(model.trial, time)
            return
        }
        experiment?.close()
        experiment = null
        step = model.step
        guide = model.insect
        const next = growth[step] ?? model.preview
        if (kind !== model.kind || next !== stage) {
            kind = model.kind
            stage = next
            dispose(tray)
            tray.clear()
            plant = createPlant(kind, stage)
            // Put the seed on the soil face. After sprouting the stem grows
            // just behind the edge with its visible roots below.
            plant.position.z = stage < 2 ? 0.64 : 0.43
            roots = makeRoots(kind, stage)
            tray.add(plant, roots)
        }
        target = model.target === 'left' || kind === 'pea' ? 0 : 1
        cue = model.cue
        started = time
        lastSize = ''
    }
    function layout(canvas) {
        const w = canvas.clientWidth,
            h = canvas.clientHeight
        if (!w || !h || lastSize === w + '/' + h) return
        lastSize = w + '/' + h
        const span = Math.max(4.84, (6.94 * h) / w)
        camera.top = span / 2
        camera.right = (span * w) / h / 2
        camera.left = -camera.right
        camera.bottom = -camera.top
        camera.position.set(0, 2.66, 12)
        camera.lookAt(0, 0.58, 0)
        camera.updateProjectionMatrix()
        camera.updateMatrixWorld()
        const pins = document.querySelectorAll('#gardenOverlay [data-pin]')
        for (const pin of pins) {
            const [x, y, z] = {
                carrier: kind === 'radish' ? [-1.48, 2.25, 0.58] : [-0.58, 2.03, 0.58],
                water: [1.48, 1.05, 0.47],
                root: [0.59, -0.37, 0.64],
                shoot: [0.64, 0.37, 0.64],
                aphids: plant.userData.leaf,
                left: plant.userData.blooms?.[0],
                right: plant.userData.blooms?.[1],
            }[pin.dataset.pin]
            const local = !['root', 'shoot', 'water'].includes(pin.dataset.pin)
            const p = new T.Vector3(x + (local ? plantX : 0), y, z + (local ? plant.position.z : 0)).project(
                camera,
            )
            pin.style.left = (p.x + 1) * 50 + '%'
            pin.style.top = (1 - p.y) * 50 + '%'
            pin.style.setProperty('--reach', Math.max(38, Math.min(92, (h / span) * 0.91)) + 'px')
        }
    }

    function render(renderer, canvas, t, still) {
        time = t
        if (experiment) return experiment.render(renderer, canvas, t, still)
        layout(canvas)
        const elapsed = still ? 3 : t - started
        const phase = still ? 0 : t
        key.intensity = 2.3 + (cue === 'light' ? 1.6 * sin(PI * ease(elapsed / 1.34)) : 0)
        rig.update(phase, cue === 'win' ? 'cheer' : cue && !still ? 'happy' : 'idle', still ? 0.3 : elapsed)
        buddy.getObjectByName('Head').rotation.x -= 0.12
        const water = cue === 'water'
        const growing = ['plant', 'water', 'grow', 'light', 'bloom', 'ripen'].includes(cue)
        const amount = growing ? ease((elapsed - (water ? 0.6 : 0)) / 0.72) : 1
        roots.scale.y = 0.28 + 0.72 * amount
        plant.scale.set(1, 0.3 + 0.7 * amount + 0.12 * sin(amount * PI), 1)
        plant.rotation.z = stage >= 2 ? 0.018 * sin(phase * 1.77) : 0
        can.visible = step === 0 || (water && elapsed < 1.28)
        if (can.visible) {
            can.position.set(1.48, 1.05 + 0.04 * sin(phase * 2.8), 0.47)
            can.rotation.z = step === 0 ? 0 : ease(elapsed * 3) * 1.03
            can.scale.setScalar(step === 0 ? 1.2 : 1.2 * (1 - ease((elapsed - 0.94) / 0.34)))
        }
        drops.forEach((drop, i) => {
            const a = (elapsed - 0.24 - i * 0.057) / 0.45
            drop.visible = water && a > 0 && a < 1
            if (drop.visible) drop.position.set(0.9 - a * (0.19 + 0.17 * sin(i * 4)), 0.77 - a * a * 0.73, 0.42)
        })
        for (const { root } of bugs.values()) root.visible = false
        grains.visible = false
        function place(id, x, y, z, size, turn = 0, faceRight = false) {
            const { root, update } = bug(id)
            root.visible = true
            root.position.set(x, y, z)
            root.scale.setScalar(size)
            if (faceRight) root.scale.x *= -1
            root.rotation.y = turn
            update(phase)
        }
        const hover = sin(phase * 3.6)
        if (guide) {
            // A magnified visitor floats above the bed in the field guide.
            place(guide, 0.52, 1.48 + hover * 0.051, 1, 1.78, sin(phase * 0.94) * 0.42)
        } else if (stage === 3 && step !== null) {
            const [x, y, z] = plant.userData.leaf
            const size = step === 3 ? 1 : cue === 'rescue' ? 1 - ease((elapsed - 0.55) / 0.36) : 0
            if (size > 0)
                for (let i = 0; i < 3; i++) {
                    place(
                        'aphid-' + i,
                        plantX + x + (i - 1) * 0.187,
                        y + 0.06 + 0.107 * (i % 2),
                        z + 0.49,
                        0.21 * size,
                    )
                }
            if (step === 4) {
                const f = cue === 'rescue' ? ease(elapsed / 0.81) : 1
                place('ladybug', plantX + x + 1.28 * (1 - f), y + 0.183 + 0.64 * (1 - f), z + 0.56, 0.53)
            }
        } else if (stage === 4 && step !== null) {
            const [a, b] = plant.userData.blooms
            const visitor = crops[kind].visitor
            const arrival = step === 7 ? (cue === 'deliver' ? ease(elapsed / 1.05) : 1) : 0
            const from = kind === 'radish' ? [-1.48, 2.02, 0.44] : a
            const to = target ? b : a
            const x = carried?.x ?? plantX + T.MathUtils.lerp(from[0], to[0], arrival)
            const y = carried?.y ?? T.MathUtils.lerp(from[1], to[1], arrival) + sin(PI * arrival) * 0.44
            if (visitor) {
                const offset = step === 5 ? 0.45 : 0.022
                place(visitor, x - offset - 0.07, y + 0.31 + offset * 0.45 + hover * 0.038, 0.96, 0.64, 0, true)
            }
            grains.visible = step > 5
            grains.position.set(x, y + 0.108 * (1 - arrival), 1.05)
            grains.scale.setScalar(step === 6 ? 1.17 : 0.88)
        } else if (crops[kind] && (step === null || step >= 8 || step === 2)) {
            place('bee', -0.97 + 0.322 * sin(phase * 1.49), 1.96 + 0.12 * hover, 0.78, 0.7, 0, true)
        }
        renderer.render(scene, camera)
    }

    function carry(canvas, event) {
        carried = null
        if (!event) return
        const rect = canvas.getBoundingClientRect()
        const p = new T.Vector3(
            (2 * (event.clientX - rect.left)) / rect.width - 1,
            1 - (2 * (event.clientY - rect.top)) / rect.height,
            0,
        ).unproject(camera)
        const direction = camera.getWorldDirection(new T.Vector3())
        carried = p.addScaledVector(direction, (1.05 - p.z) / direction.z)
    }

    function close() {
        experiment?.close()
        home.add(buddy)
        buddy.position.copy(start)
        dispose(scene)
    }
    return { sync, render, carry, close }
}
