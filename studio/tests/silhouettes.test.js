import assert from 'node:assert/strict'
import test from 'node:test'
import { Box3, Vector3 } from 'three'
import { avatars, createBuddy } from '../src/buddy.js'
import { dress } from '../src/wardrobe.js'

test('species have different proportions even without ears, tails or clothes', () => {
    const proportions = {}
    const profiles = new Set()
    for (const { id } of avatars) {
        const { root } = createBuddy(id)
        root.updateMatrixWorld(true)
        const size = (name) =>
            new Box3().setFromObject(root.getObjectByName(name), true).getSize(new Vector3())
        const head = size('HeadShape')
        const body = size('BodyShape')
        const face = head.x / head.y
        const torso = body.x / body.y
        proportions[id] = { face, torso }
        profiles.add([face.toFixed(2), torso.toFixed(2)].join())
    }
    assert.equal(profiles.size, avatars.length)
    assert.ok(proportions.axolotl.face > proportions.bunny.face * 1.5)
    assert.ok(proportions.fox.face > proportions.royal_unicorn.face * 1.3)
    assert.ok(proportions.panda.torso > proportions.hero_gecko.torso * 1.6)
})

test('clothes and backpacks follow each body shape when sitting and standing again', () => {
    for (const { id } of avatars) {
        const rig = createBuddy(id)
        const get = (name) => rig.root.getObjectByName(name)
        const body = get('BodyShape')
        dress(rig, { animal: id, outfit: 'sailor', backpack: 'satchel' })
        for (const activity of ['bed', 'tv', 'desk', null]) {
            rig.update(0.35, 'wave', 0.35, activity, activity ? 1 : 0)
            rig.root.updateMatrixWorld(true)
            assert.ok(get('sailor').matrixWorld.equals(body.matrixWorld), id)
            assert.ok(get('satchel').position.equals(body.position), id)
            if (activity) assert.ok(get('satchel').scale.z < body.scale.z, id)
            else assert.ok(get('satchel').scale.equals(body.scale), id)
        }
        dress(rig, { animal: id })
        rig.root.updateMatrixWorld(true)
        assert.ok(get('Collar').visible && get('Collar').matrixWorld.equals(body.matrixWorld), id)
    }
})
