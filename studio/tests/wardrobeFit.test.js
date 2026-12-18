import assert from 'node:assert/strict'
import test from 'node:test'
import { Vector3 } from 'three'
import { avatars, createBuddy } from '../src/buddy.js'
import { cheekDepth, silhouettes } from '../src/silhouettes.js'
import { dress } from '../src/wardrobe.js'

test('pins sit on the fur and the bridge of the glasses clears every muzzle', () => {
    const point = new Vector3()
    for (const { id: animal } of avatars) {
        const rig = createBuddy(animal)
        const form = silhouettes[animal]
        dress(rig, { animal, hat: 'grad_cap', charm: 'pencil_pin', glasses: 'apple_specs' })
        const { x, y, z } = rig.root.getObjectByName('pencil_pin').position
        const gap = z - cheekDepth(form, x, y)
        assert.ok(gap > 0 && gap < 0.04, animal)

        const frames = rig.root.getObjectByName('apple_specs')
        frames.updateMatrix()
        const vertices = frames.getObjectByName('apple_specsShape').geometry.attributes.position
        let bridge = 0
        for (let i = 0; i < vertices.count; i++) {
            point.fromBufferAttribute(vertices, i).applyMatrix4(frames.matrix)
            if (Math.abs(point.x) < 0.03) bridge = Math.max(bridge, point.z)
        }
        assert.ok(bridge > 0.516 + form.snout, animal)
    }
})

test('round paws stay inside the toe box and regain their shape when shoes come off', () => {
    const rig = createBuddy('panda')
    const paw = rig.root.getObjectByName('FootLShape')
    const natural = paw.scale.clone()
    const point = new Vector3()
    for (const shoes of ['flower_clogs', 'polar_boots', 'shark_slips']) {
        dress(rig, { animal: 'panda', shoes })
        paw.updateMatrix()
        const vertices = paw.geometry.attributes.position
        for (let i = 0; i < vertices.count; i++) {
            point.fromBufferAttribute(vertices, i).applyMatrix4(paw.matrix)
            // Elliptical cross-section where the widest toes meet the sides.
            if (point.y < -0.151 || point.y > -0.093) continue
            const radius = Math.hypot(point.x / 0.164, (point.z - 0.057) / 0.202)
            assert.ok(radius < 1, shoes)
        }
    }
    dress(rig, { animal: 'panda' })
    assert.deepEqual(paw.scale, natural)
})
