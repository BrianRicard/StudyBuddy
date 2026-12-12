import { test } from 'node:test'
import assert from 'node:assert/strict'
import * as T from 'three'
import { activities, aimCamera, placeBuddy, startVisit, makeQuilt } from '../src/furniture.js'
import { createRoom, destinations, frameFurniture } from '../src/room.js'
import { defaults } from '../src/state.js'

for (const [id, activity] of Object.entries(activities)) {
    test(id + ' has a reversible approach, full seat contact and a stable close-up', () => {
        const [x, z] = destinations[id].target
        const start = new T.Vector3(x, 0.135, z)
        const visit = startVisit(id, start, -2.92)
        const camera = new T.OrthographicCamera(-1, 1, 1, -1, 0.1, 90)
        const root = new T.Group()
        const poses = []
        let previous = 0
        for (let frame = 0; frame <= 60; frame++) {
            visit.progress = frame / 60
            const seated = placeBuddy(root, visit)
            assert.ok(seated >= previous && seated <= 1)
            previous = seated
            poses.push(root.position.clone())
            assert.ok(root.scale.y > 0 && root.position.y > 0)
            if (frame > 0) assert.ok(poses[frame - 1].distanceTo(root.position) < 0.15)
            for (const aspect of [0.95, 1.3, 1.8]) {
                aimCamera(camera, aspect, visit)
                for (const height of [0, 2.16]) {
                    const p = root.position
                        .clone()
                        .add(new T.Vector3(0, height, 0))
                        .project(camera)
                    assert(
                        [p.x, p.y, p.z].every((n) => Math.abs(n) < 1),
                        id + ' frame ' + frame,
                    )
                }
            }
        }
        assert.ok(root.position.distanceTo(new T.Vector3(...activity.seat)) < 0.0001)
        assert.equal(previous, 1)
        visit.leaving = true
        for (let frame = 60; frame >= 0; frame--) {
            visit.progress = frame / 60
            placeBuddy(root, visit)
            assert(root.position.equals(poses[frame]))
        }
        assert(root.position.equals(start))
    })
}

test('The quilt rises from the duvet and clears the pillow on exit', () => {
    const quilt = makeQuilt()
    quilt.update(1, 'ocean')
    const bounds = new T.Box3().setFromObject(quilt.root)
    assert.ok(bounds.max.y > 1.44 && bounds.max.y < 1.54)
    assert.ok(bounds.min.x > -3.1 && bounds.max.x < -1.3)
    quilt.update(0, 'ocean')
    assert.equal(quilt.root.visible, false)
    quilt.root.children.forEach((child) => {
        child.geometry.dispose()
        child.material.dispose()
    })
})

test('TV cutaway removes every foreground vertex, including the plant and shelf toys, and restores the full room', () => {
    const room = createRoom(defaults())
    assert(frameFurniture(room, 'tv'))
    assert.equal(frameFurniture(room, 'tv'), false)
    for (const { geometry } of room.children) {
        const vertices = geometry.attributes.position
        const limit = geometry.drawRange.count
        assert(limit > 0 && limit <= vertices.count)
        for (let i = 0; i < limit; i++) {
            const x = vertices.getX(i),
                y = vertices.getY(i),
                z = vertices.getZ(i)
            if (x > 3.12 && x < 4.4 && z > -1.52 && y > 0.2) assert.fail('An object is blocking the player')
        }
    }
    assert(frameFurniture(room, 'desk'))
    assert(frameFurniture(room))
    for (const { geometry, material } of room.children) {
        assert.equal(geometry.drawRange.count, Infinity)
        geometry.dispose()
        material.dispose()
    }
})

import { aimAtGame } from '../src/furniture.js'
import { PerspectiveCamera, Vector3 as Point } from 'three'
test('TV camera passes through a seated eye position and ends inside the screen at every aspect', () => {
    for (const a of [0.55, 1, 1.6, 2.2]) {
        const camera = new PerspectiveCamera(45, a, 0.025, 90)
        for (let i = 0; i <= 100; i++) {
            aimAtGame(camera, a, i / 100)
            assert(camera.projectionMatrix.elements.every(Number.isFinite))
            if (i === 68) assert(camera.position.distanceTo(new Point(1.44, 1.39, -0.72)) < 0.1)
        }
        const edge = new Point(3.7, 2.168, -2.846).project(camera)
        assert(edge.x >= 1 && edge.y >= 1)
    }
})
