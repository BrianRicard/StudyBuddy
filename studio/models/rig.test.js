import test from 'node:test'
import assert from 'node:assert/strict'
import { readFile } from 'node:fs/promises'
import * as T from 'three'
import { GLTFLoader } from 'three/addons/loaders/GLTFLoader.js'
import { createBuddy } from '../src/buddy.js'

const hats = ['tophat', 'cap', 'crown', 'wizard', 'headphones']
const moods = ['idle', 'walk', 'wave', 'think', 'happy', 'celebrate']

for (const animal of ['bunny', 'fox']) {
    test(animal + ' wears one hat with a fixed head attachment throughout each pose', () => {
        const { root, setHat, update } = createBuddy(animal)
        const head = root.getObjectByName('Head')
        for (const hat of [...hats, 'none']) {
            setHat(hat)
            const active = hats.map((name) => root.getObjectByName(name)).filter((node) => node.visible)
            assert.deepEqual(
                active.map((node) => node.name),
                hat === 'none' ? [] : [hat],
            )
            for (const h of active) assert.equal(h.parent, head)
            const anchor = active[0]?.position.clone()
            for (const mood of moods) {
                for (let frame = 0; frame <= 60; frame++) {
                    update(frame / 30, mood, frame / 30)
                    root.updateMatrixWorld(true)
                    if (anchor) assert.ok(anchor.equals(active[0].position))
                    root.traverseVisible((node) => {
                        assert.ok(node.matrixWorld.elements.every(Number.isFinite))
                        assert.ok(node.matrixWorld.determinant() > 0)
                    })
                    assert.notEqual(
                        head.getObjectByName('Eyes').visible,
                        head.getObjectByName('Smiles').visible,
                    )
                    assert.notEqual(
                        head.getObjectByName('Mouth').visible,
                        head.getObjectByName('Grin').visible,
                    )
                }
            }
        }
    })

    test(animal + ' has finite normalized geometry and the expected bare standing height', () => {
        const { root } = createBuddy(animal)
        root.updateMatrixWorld(true)
        const bounds = new T.Box3()
        root.traverse((node) => {
            if (!node.isMesh) return
            const { position, normal, color } = node.geometry.attributes
            assert.equal(color.count, position.count)
            assert.ok(color.array.every(Number.isFinite))
            const n = new T.Vector3()
            for (let i = 0; i < normal.count; i++)
                assert.ok(Math.abs(1 - n.fromBufferAttribute(normal, i).length()) < 0.001)
        })
        root.traverseVisible((node) => {
            if (node.isMesh) bounds.expandByObject(node, true)
        })
        assert.ok(bounds.max.y > 1.55 && bounds.max.y < 1.9)
        assert.ok(Math.abs(bounds.min.y) < 0.01)
    })

    test(animal + ' glTF loads with six animated clips and all accessory joints', async () => {
        const bytes = await readFile(new URL(animal + '.glb', import.meta.url))
        const { scene, animations } = await new GLTFLoader().parseAsync(
            bytes.buffer.slice(bytes.byteOffset, bytes.byteOffset + bytes.byteLength),
            '',
        )
        assert.deepEqual(
            animations.map((anim) => anim.name),
            moods,
        )
        for (const id of hats) assert.equal(scene.getObjectByName(id).parent.name, 'Head')
        const mixer = new T.AnimationMixer(scene)
        for (const clip of animations) {
            assert.ok(clip.validate())
            mixer.clipAction(clip).play()
            mixer.update(clip.duration * 0.33)
            const pose = scene.getObjectByName('EarR')
            assert.ok(pose.quaternion.toArray().every(Number.isFinite))
            assert.ok(pose.quaternion.angleTo(new T.Quaternion()) > 0.01)
            mixer.stopAllAction()
        }
    })
}
