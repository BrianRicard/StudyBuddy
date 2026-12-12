import assert from 'node:assert/strict'
import test from 'node:test'
import * as T from 'three'
import { createBuddy } from '../src/buddy.js'
import { pieces } from '../src/floor.js'
import { activities, aimAtGame, aimCamera, makeQuilt, placeBuddy, startVisit } from '../src/furniture.js'
import { bedColor, destinations } from '../src/room.js'
import { createTVScreen } from '../src/tvScreen.js'
import { createWorkbook } from '../src/workbook.js'

const up = new T.Vector3(0, 1, 0)
const near = (a, b) => assert.ok(a.distanceTo(b) < 1e-7, a.toArray() + ' vs ' + b.toArray())
const facing = (object) => object.getWorldDirection(new T.Vector3())

// Compare the whole shot with a rigid rotation of the original set about the
// item's centre. This also catches accidentally rotating around the room origin.
function moved(id, r) {
    const floor = { [id]: { x: 0.75, z: -0.5, r, tint: '#63b3ed' } }
    const center = new T.Vector3(pieces[id].x, 0, pieces[id].z)
    const turn = (v) => v.clone().applyAxisAngle(up, (r * Math.PI) / 2)
    const point = (v) => turn(v.clone().sub(center)).add(new T.Vector3(0.75, 0, -0.5))
    return { floor, turn, point }
}

for (const id of Object.keys(activities)) {
    test(id + ' approach stays framed and matches the seat after every quarter turn', () => {
        const [x, z] = destinations[id].target
        const base = startVisit(id, new T.Vector3(x, 0.135, z), 0)
        base.progress = 1
        const reference = new T.OrthographicCamera()
        aimCamera(reference, 1, base)
        for (const r of [0, 1, 2, 3]) {
            const { floor, point, turn } = moved(id, r)
            const visit = startVisit(id, point(base.start), -2.92, floor)
            const camera = new T.OrthographicCamera()
            const root = new T.Group()
            let previous
            for (let i = 0; i <= 40; i++) {
                visit.progress = i / 40
                placeBuddy(root, visit)
                for (const aspect of [0.55, 1.8]) {
                    aimCamera(camera, aspect, visit)
                    for (const y of [0, 2.16]) {
                        const p = root.position.clone().addScaledVector(up, y).project(camera)
                        assert.ok(Math.abs(p.x) < 1 && Math.abs(p.y) < 1)
                    }
                }
                const direction = facing(camera)
                if (previous) assert.ok(previous.dot(direction) > 0.98)
                previous = direction
            }
            near(camera.position, point(reference.position))
            near(facing(camera), turn(facing(reference)))
            near(root.position, point(new T.Vector3(...activities[id].seat)))
            near(facing(root), turn(new T.Vector3(0, 0, 1).applyAxisAngle(up, activities[id].yaw)))
            visit.progress = 0
            placeBuddy(root, visit)
            near(root.position, visit.start)
        }
    })
}

test('the raised quilt follows the bed corner, orientation and tint without accumulating transforms', () => {
    const quilt = makeQuilt()
    quilt.update(1, 'sunset')
    const corner = new T.Vector3(0, 0, 1.018)
    const start = quilt.root.localToWorld(corner.clone())
    for (const r of [1, 2, 3, 0]) {
        const { floor, point } = moved('bed', r)
        quilt.sync(floor)
        quilt.update(1, 'sunset')
        near(quilt.root.localToWorld(corner.clone()), point(start))
        const expected = new T.Color(bedColor('sunset', undefined, floor.bed.tint))
        assert.ok(quilt.root.children[0].material.color.equals(expected))
    }
    quilt.sync()
    near(quilt.root.localToWorld(corner.clone()), start)
})

// Three.js uses the actual page and TV meshes. Record pen strokes instead of
// drawing pixels so projection can be checked in the Node test runner.
function recordCanvas(t) {
    const strokes = []
    const noop = () => {}
    const original = globalThis.document
    t.after(() => {
        if (original) globalThis.document = original
        else delete globalThis.document
    })
    globalThis.document = {
        createElement: () => ({
            getContext: () => ({
                beginPath: noop,
                fillRect: noop,
                fillText: noop,
                fill: noop,
                arc: noop,
                clip: noop,
                drawImage: noop,
                roundRect: noop,
                stroke: noop,
                createLinearGradient: () => ({ addColorStop: noop }),
                moveTo: (x, y) => strokes.push(new T.Vector2(x, y)),
                lineTo: (x, y) => strokes.push(new T.Vector2(x, y)),
            }),
        }),
    }
    return strokes
}

test('the writing paw leaves an identical ink trail in page coordinates on a moved desk', (t) => {
    const strokes = recordCanvas(t)
    const workbook = createWorkbook()
    const buddy = createBuddy('fox')
    function write(floor) {
        const visit = startVisit('desk', new T.Vector3(), 0, floor)
        visit.progress = 1
        placeBuddy(buddy.root, visit)
        workbook.sync(floor)
        for (let frame = 0; frame < 20; frame++) {
            buddy.update(frame / 30, 'idle', 0, 'desk', 1)
            workbook.update(buddy.root.getObjectByName('Pencil'), false)
        }
        workbook.update(null)
        return strokes.splice(0)
    }
    const reference = write()
    assert.ok(reference.length > 10)
    for (const r of [0, 1, 2, 3]) {
        const trail = write(moved('desk', r).floor)
        assert.equal(trail.length, reference.length)
        trail.forEach((point, i) => near(point, reference[i]))
    }
})

test('the game zoom starts from the rotated seated camera and ends centred on the live TV', (t) => {
    recordCanvas(t)
    const game = createTVScreen()
    const shot = new T.OrthographicCamera()
    const camera = new T.PerspectiveCamera(45, 1, 0.025, 90)
    const reference = camera.clone()
    for (const r of [0, 1, 2, 3]) {
        const { floor, turn, point } = moved('tv', r)
        const visit = startVisit('tv', new T.Vector3(), 0, floor)
        visit.progress = 1
        game.sync(floor)
        for (const aspect of [0.55, 1.8]) {
            aimCamera(shot, aspect, visit)
            aimAtGame(camera, aspect, 0, floor)
            near(shot.position, camera.position)
            near(facing(shot), facing(camera))
            for (const progress of [0.25, 0.68, 0.8, 1]) {
                aimAtGame(reference, aspect, progress)
                aimAtGame(camera, aspect, progress, floor)
                near(camera.position, point(reference.position))
                near(facing(camera), turn(facing(reference)))
                assert.ok(Math.abs(camera.fov - reference.fov) < 1e-7)
            }
            const center = game.root.position.clone().project(camera)
            assert.ok(Math.hypot(center.x, center.y) < 1e-7)
            const edge = game.root.localToWorld(new T.Vector3(1, 0.522, 0)).project(camera)
            assert.ok(edge.x > 1 && edge.y > 1)
        }
    }
})
