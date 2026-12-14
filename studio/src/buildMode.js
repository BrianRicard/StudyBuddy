import * as T from 'three'
import { edges, pieces, footprint, pose, grid, starterFloor, isStarterFloor } from './floor.js'
import { drop, placement, rotate, snap, switchPlan } from './plans.js'
import { furnitureHit, liftFurniture } from './room.js'

// Render the grid and the selected footprint separately from the room's batches.
// The original remains in the save until a legal drop finishes.
function guides() {
    const root = new T.Group()
    const lines = []
    const { left, right, back, front } = edges
    for (let x = left; x <= right; x += grid) lines.push(x, 0.16, back, x, 0.16, front)
    for (let z = back; z <= front; z += grid) lines.push(left, 0.16, z, right, 0.16, z)
    const g = new T.BufferGeometry()
    g.setAttribute('position', new T.Float32BufferAttribute(lines, 3))
    root.add(
        new T.LineSegments(
            g,
            new T.LineBasicMaterial({ color: 0x643b8f, transparent: true, opacity: 0.24, depthWrite: false }),
        ),
    )
    const outline = new T.MeshBasicMaterial({
        depthTest: false,
        depthWrite: false,
        transparent: true,
        opacity: 0.93,
    })
    const fill = outline.clone()
    fill.opacity = 0.1
    const plane = new T.PlaneGeometry(1, 1).rotateX(-Math.PI / 2)
    const pads = Array.from({ length: 2 }, () => {
        const pad = new T.Group()
        root.add(pad)
        for (let i = 0; i < 5; i++) {
            const mesh = new T.Mesh(plane, i === 0 ? fill : outline)
            mesh.renderOrder = 10 + i
            pad.add(mesh)
        }
        return pad
    })
    function update(floor, id, status) {
        const bounds = footprint(floor, id)
        outline.color.set(status === 'bad' ? 0xe64360 : status === 'ok' ? 0x008d69 : 0x6842d8)
        fill.color.copy(outline.color)
        pads.forEach((pad, i) => {
            const b = bounds[i]
            pad.visible = !!b
            if (!b) return
            pad.position.set(b.x, 0.18, b.z)
            const [tint, left, right, top, bottom] = pad.children
            tint.scale.set(b.w, 1, b.d)
            for (const mesh of [left, right]) {
                mesh.scale.set(0.051, 1, b.d)
                mesh.position.x = ((mesh === left ? -1 : 1) * b.w) / 2
            }
            for (const mesh of [top, bottom]) {
                mesh.scale.set(b.w + 0.051, 1, 0.051)
                mesh.position.z = ((mesh === top ? -1 : 1) * b.d) / 2
            }
        })
    }
    return { root, update }
}

export function buildMode({ canvas, scene, camera, getRoom, render, showBook }) {
    const gridView = guides()
    scene.add(gridView.root)
    gridView.root.visible = false
    const ray = new T.Raycaster()
    const ground = new T.Plane(new T.Vector3(0, 1, 0), -0.135)
    const histories = Array.from({ length: 3 }, () => ({ undo: [], redo: [] }))
    let state, save, cue, drag, lifted
    let selected = 'rug'
    const $ = (selector) => document.querySelector(selector)
    const editing = () => gridView.root.visible
    function mount(data, saveFloor, play) {
        state = data
        save = saveFloor
        cue = play
        gridView.root.visible = true
        refresh('Drag furniture, or choose a piece and tap the floor')
    }
    function unmount() {
        cancel()
        gridView.root.visible = false
    }
    function refresh(text, status = '', floor = state.floor) {
        if (!editing()) return
        const pos = pose(floor, selected)
        gridView.update(floor, selected, status)
        const hint = $('#floorHint')
        if (hint) {
            hint.textContent = text
            hint.dataset.status = status
        }
        const title = $('#pieceName')
        if (title) title.textContent = pieces[selected].label + ' · ' + pos.r * 90 + '°'
        for (const button of document.querySelectorAll('[data-piece]'))
            button.setAttribute('aria-pressed', button.dataset.piece === selected)
        for (const button of document.querySelectorAll('[data-swatch]'))
            button.setAttribute('aria-pressed', button.dataset.swatch === (pos.tint || ''))
        for (const button of document.querySelectorAll('[data-plan]'))
            button.setAttribute('aria-pressed', Number(button.dataset.plan) === state.plan)
        for (const key of ['undo', 'redo', 'reset']) {
            const button = $('[data-floor="' + key + '"]')
            if (button)
                button.disabled =
                    key === 'reset' ? isStarterFloor(state.floor) : !histories[state.plan][key].length
        }
        render()
    }
    function dropGhost() {
        if (!lifted) return
        scene.remove(lifted.root)
        lifted.restore()
        lifted = null
        showBook(true)
    }
    function cancel() {
        drag = null
        dropGhost()
    }
    function abort() {
        if (!drag) return false
        cancel()
        refresh('Move cancelled')
        return true
    }
    function commit(result, text, mode = 'edit') {
        if (result.error) {
            cue([294, 247])
            return refresh(result.error, 'bad')
        }
        if (JSON.stringify(result.floor) === JSON.stringify(state.floor)) return refresh('Already in place')
        const history = histories[state.plan]
        if (mode === 'edit') {
            history.undo.push(state.floor)
            if (history.undo.length > 40) history.undo.shift()
            history.redo = []
        } else history[mode === 'undo' ? 'redo' : 'undo'].push(state.floor)
        state.floor = result.floor
        save()
        refresh(text, 'ok')
        cue([554, 830], 0.19)
    }
    function select(id) {
        selected = id
        refresh('Drag the ' + pieces[id].label.toLowerCase() + ' or tap a new spot')
    }
    function nudge(dx, dz) {
        const pos = pose(state.floor, selected)
        commit(
            placement(state.floor, selected, { x: pos.x + dx * grid, z: pos.z + dz * grid }),
            'Moved one square',
        )
    }
    function handle(button) {
        const { piece, plan, floor, swatch } = button.dataset
        if (!editing() || !(piece || plan || floor || swatch !== undefined)) return false
        cancel()
        if (piece) select(piece)
        else if (plan) {
            if (switchPlan(state, Number(plan))) {
                save()
                refresh('Layout ' + (state.plan + 1) + ' · Changes save automatically')
                cue([523, 659, 784])
            }
        } else if (swatch !== undefined)
            commit(placement(state.floor, selected, { tint: swatch }), 'New colour saved')
        else if (floor === 'turn' || floor === 'clockwise') {
            const result = rotate(state.floor, selected, floor === 'turn' ? 1 : -1)
            commit(result, result.relocated ? 'Turned in the nearest open spot' : 'Turned a quarter turn')
        } else if (floor === 'reset') commit({ floor: starterFloor() }, 'Furniture reset · Undo to go back')
        else if (floor === 'undo' || floor === 'redo') {
            const to = histories[state.plan][floor].pop()
            if (to) commit({ floor: to }, floor === 'undo' ? 'Move undone' : 'Move restored', floor)
        } else {
            const steps = { left: [-1, 0], right: [1, 0], up: [0, -1], down: [0, 1] }
            if (steps[floor]) nudge(...steps[floor])
        }
        return true
    }
    function project(e) {
        const rect = canvas.getBoundingClientRect()
        ray.setFromCamera(
            {
                x: ((e.clientX - rect.left) / rect.width) * 2 - 1,
                y: 1 - ((e.clientY - rect.top) / rect.height) * 2,
            },
            camera,
        )
        return ray.ray.intersectPlane(ground, new T.Vector3())
    }
    function start(e) {
        if (!editing() || drag || !e.isPrimary || e.button !== 0) return
        const p = project(e)
        if (!p) return
        const hit = ray.intersectObject(getRoom(), true)[0]
        const id = hit && furnitureHit(hit)
        // A tall item can project above the back edge of the floor.
        if (!id && (p.x < edges.left || p.x > edges.right || p.z < edges.back || p.z > edges.front)) return
        // The rug is a floor covering. Let another selected piece land on it.
        const tapFloor = !id || (id === 'rug' && selected !== 'rug')
        canvas.setPointerCapture(e.pointerId)
        drag = { id: e.pointerId, hit: id, start: p, x: e.clientX, y: e.clientY, tapFloor }
        if (id && !tapFloor) select(id)
    }
    function move(e) {
        if (drag?.id !== e.pointerId || !drag.hit) return
        if (!lifted) {
            if (Math.hypot(e.clientX - drag.x, e.clientY - drag.y) < 6) return
            selected = drag.hit
            lifted = liftFurniture(getRoom(), selected)
            scene.add(lifted.root)
            if (selected === 'desk') showBook(false)
        }
        const p = project(e)
        if (!p) return
        const dx = snap(p.x - drag.start.x),
            dz = snap(p.z - drag.start.z)
        if (drag.dx === dx && drag.dz === dz) return
        drag.dx = dx
        drag.dz = dz
        const origin = pose(state.floor, selected)
        const result = drop(state.floor, selected, origin.x + dx, origin.z + dz)
        drag.result = result
        const next = result.floor[selected]
        lifted.root.position.set(next.x - origin.x, 0.16, next.z - origin.z)
        refresh(result.error || 'Release to place', result.error ? 'bad' : 'ok', result.floor)
    }
    function release(e) {
        if (drag?.id !== e.pointerId) return
        move(e)
        const { result, tapFloor, start, x, y } = drag
        cancel()
        if (result) commit(result, 'Placed ' + pieces[selected].label.toLowerCase())
        else if (tapFloor && Math.hypot(e.clientX - x, e.clientY - y) < 8) {
            commit(drop(state.floor, selected, snap(start.x), snap(start.z)), 'New spot saved')
        }
    }
    canvas.addEventListener('pointerdown', start)
    canvas.addEventListener('pointermove', move)
    canvas.addEventListener('pointerup', release)
    for (const event of ['lostpointercapture', 'pointercancel'])
        canvas.addEventListener(event, (e) => {
            if (e.pointerId === drag?.id) abort()
        })
    document.addEventListener('keydown', (e) => {
        if (
            !editing() ||
            drag ||
            e.altKey ||
            e.ctrlKey ||
            e.metaKey ||
            document.querySelector('dialog[open]')
        )
            return
        const name = { ArrowLeft: 'left', ArrowRight: 'right', ArrowUp: 'up', ArrowDown: 'down', r: 'turn' }[
            e.key
        ]
        if (!name) return
        e.preventDefault()
        handle($('[data-floor="' + name + '"]'))
    })
    return { mount, unmount, abort, editing, handle }
}
