import { test } from 'node:test'
import assert from 'node:assert/strict'
import * as T from 'three'
import { defaults } from '../src/state.js'
import { deckOffset, edges, pieces, transformPoint } from '../src/floor.js'
import { activities, aimCamera, startVisit } from '../src/furniture.js'
import { createEnvironment } from '../src/environment.js'
import {
    anchorsFor,
    bedColor,
    createRoom,
    destinations,
    destinationsFor,
    frameFurniture,
    furnitureHit,
    liftFurniture,
    spotAnchors,
} from '../src/room.js'

function overhead(group, x, z) {
    return new T.Raycaster(new T.Vector3(x, 6, z), new T.Vector3(0, -1, 0)).intersectObject(group)[0]
}

function dispose(group) {
    for (const mesh of group.children) {
        mesh.geometry.dispose()
        mesh.material.dispose()
    }
}

test('Tabletop anchors, labels and activity targets follow their supporting piece', () => {
    assert.deepEqual(anchorsFor(), spotAnchors)
    assert.deepEqual(destinationsFor(), destinations)
    const floor = { desk: { x: 1.5, z: -0.5, r: 1 }, books: { r: 3 }, closet: { x: -2, r: 2 } }
    const anchors = anchorsFor(floor)
    const places = destinationsFor(floor)
    assert.deepEqual(anchors.desk, transformPoint(floor, 'desk', spotAnchors.desk))
    assert.deepEqual(anchors.bookshelf, places.books.anchor)
    assert.deepEqual(anchors.wardrobe, places.closet.anchor)
    assert.deepEqual(anchors.nightstand, spotAnchors.nightstand)
    assert.equal(places.desk.label, destinations.desk.label)
    assert(Math.abs(places.desk.target[0] - 3.15) < 1e-6)
    assert(Math.abs(places.desk.target[1] + 1.4) < 1e-6)
    assert.notDeepEqual(anchors.desk, spotAnchors.desk)
    assert.deepEqual(destinations.desk.target, [0.33, -1.08])
})

test('All eight pieces keep their own ray hits, paint colors and detachable geometry after a turn', () => {
    const tint = '#50c7ab'
    const floor = Object.fromEntries(
        Object.entries(pieces).map(([id, { x, z }]) => [id, { x: -x, z: -z, r: 2, tint }]),
    )
    const room = createRoom({
        ...defaults(),
        floor,
        expansion: 'terrace',
        layout: {
            wardrobe: 'mini_egg',
            desk: 'mini_music',
            bookshelf: 'mini_tree',
            nightstand: 'mini_moon',
        },
    })
    assert.equal(room.children.length, 2)
    assert.equal(bedColor('sunset', 'cloudBed', tint), tint)
    assert.equal(furnitureHit(undefined), null)
    assert.equal(furnitureHit(overhead(room, 0, 4.5 + deckOffset)), null)
    for (const [id, { x, z }] of Object.entries(floor)) {
        assert.equal(furnitureHit(overhead(room, x, z)), id)
        const lifted = liftFurniture(room, id)
        assert(lifted.root.position.equals(new T.Vector3()))
        assert.equal(furnitureHit(overhead(lifted.root, x, z)), id)
        assert.notEqual(furnitureHit(overhead(room, x, z)), id)
        const expected = new T.Color(tint)
        const painted = lifted.root.children.some(({ geometry }) => {
            const colors = geometry.attributes.color
            for (let i = 0; i < colors.count; i++) {
                if (
                    Math.abs(colors.getX(i) - expected.r) < 1e-6 &&
                    Math.abs(colors.getY(i) - expected.g) < 1e-6 &&
                    Math.abs(colors.getZ(i) - expected.b) < 1e-6
                )
                    return true
            }
            return false
        })
        assert(painted, id)
        lifted.restore()
        assert.equal(lifted.root.children.length, 0)
        assert.equal(furnitureHit(overhead(room, x, z)), id)
    }
    const owners = { wardrobe: 'closet', desk: 'desk', bookshelf: 'books', nightstand: 'nightstand' }
    for (const [name, [x, y, z]] of Object.entries(anchorsFor(floor))) {
        const hit = overhead(room, x, z)
        assert.equal(furnitureHit(hit), owners[name])
        assert(hit.point.y > y - 0.9, name)
    }
    dispose(room)
})

test('The full room including the terrace fits in portrait and landscape at the start of a visit', () => {
    const room = createRoom({ ...defaults(), expansion: 'terrace' })
    const camera = new T.OrthographicCamera(-1, 1, 1, -1, 0.1, 90)
    const visit = startVisit('desk', new T.Vector3(), 0)
    const p = new T.Vector3()
    for (const aspect of [0.55, 1, 1.8]) {
        aimCamera(camera, aspect, visit)
        const box = new T.Box3()
        for (const { geometry } of room.children) {
            const vertices = geometry.attributes.position
            for (let i = 0; i < vertices.count; i++) box.expandByPoint(p.fromBufferAttribute(vertices, i).project(camera))
        }
        assert(box.min.x > -1 && box.min.y > -1 && box.max.x < 1 && box.max.y < 1)
        assert(Math.max(box.max.x, box.max.y) > 0.9)
    }
    dispose(room)
})

test('Rotating a close-up past a wall exposes the activity, then restores the full room', () => {
    for (const [id, r] of [
        ['desk', 1],
        ['tv', 2],
        ['bed', 3],
    ]) {
        const floor = { [id]: { x: 0, z: 0, r } }
        const room = createRoom({ ...defaults(), floor })
        const visit = startVisit(id, new T.Vector3(), 0, floor)
        const camera = new T.OrthographicCamera(-1, 1, 1, -1, 0.1, 90)
        const wallAt = (x, z) => overhead(room, x, z)?.point.y ?? 0
        assert(wallAt(edges.left, 0) > 3 && wallAt(0, edges.back - 0.14) > 3)
        for (const progress of [0.25, 0.5, 0.75, 1]) {
            visit.progress = progress
            aimCamera(camera, 1.6, visit)
            const activity = progress > 0.56 ? id : null
            frameFurniture(room, activity, camera)
            assert.equal(frameFurniture(room, activity, camera), false)
            const direction = camera.getWorldDirection(new T.Vector3())
            assert.equal(wallAt(edges.left, 0) > 3, direction.x <= 0)
            assert.equal(wallAt(0, edges.back - 0.14) > 3, direction.z <= 0)
        }
        const point = new T.Vector3(...transformPoint(floor, id, activities[id].seat))
        point.y += 1.1
        const look = camera.getWorldDirection(new T.Vector3())
        const eye = point.clone().addScaledVector(look, -12)
        const ray = new T.Raycaster(eye, look, 0, 11.99)
        assert.equal(ray.intersectObject(room).length, 0, id)
        assert.equal(furnitureHit(overhead(room, 0, 0)), id)
        assert(frameFurniture(room))
        assert(wallAt(edges.left, 0) > 3 && wallAt(0, edges.back - 0.14) > 3)
        for (const mesh of room.children) assert.equal(mesh.geometry.drawRange.count, Infinity)
        dispose(room)
    }
})

test('The editor hides the walls and window, and the lamp follows the relocated nightstand', () => {
    const floor = { nightstand: { x: 1.25, z: -0.5, r: 1 } }
    const state = { ...defaults(), floor, hideRoof: true, daylight: 'night' }
    const room = createRoom(state)
    assert(overhead(room, edges.left, 0).point.y < 0.2)
    assert(overhead(room, 0, edges.back - 0.14).point.y < 0.2)
    const scene = new T.Scene()
    const environment = createEnvironment({
        scene,
        hemi: new T.HemisphereLight(),
        key: new T.DirectionalLight(),
        fill: new T.DirectionalLight(),
        canvas: { getContext: () => null },
    })
    environment.sync(state)
    const lamp = scene.children.find((o) => o.isPointLight)
    const pane = scene.children.find((o) => o.material?.map?.isCanvasTexture)
    assert.equal(lamp.position.x, 1.25)
    assert.equal(lamp.position.z, -0.32)
    assert.equal(lamp.intensity, 0)
    assert.equal(pane.visible, false)
    environment.sync({ ...state, hideRoof: false })
    assert(pane.visible)
    assert(lamp.intensity > 0)
    const camera = new T.OrthographicCamera()
    camera.position.z = -8
    camera.lookAt(0, 0, 0)
    camera.updateMatrixWorld()
    environment.update({ camera, time: 1 })
    assert.equal(pane.visible, false)
    environment.sync({ ...state, hideRoof: false, layout: { ...state.layout, nightstand: 'mini_tree' } })
    assert.equal(lamp.intensity, 0)
    environment.sync({ ...state, hideRoof: false, layout: { ...state.layout, nightstand: 'mini_egg' } })
    assert(lamp.intensity > 0)
    dispose(room)
})
