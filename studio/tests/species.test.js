import test from 'node:test'
import assert from 'node:assert/strict'
import { Box3, Vector3 } from 'three'
import { avatars, createBuddy } from '../src/buddy.js'

test('the roster has unique IDs, starter choices, and a clear first savings goal', () => {
    assert.equal(new Set(avatars.map((a) => a.id)).size, avatars.length)
    const starters = avatars.filter((a) => a.price === 0).map((a) => a.id)
    assert.ok(starters.includes('bunny') && starters.includes('fox'))
    assert.deepEqual(avatars.filter((a) => a.price).map((a) => a.price), [320, 450, 600, 750, 950, 1200])
    for (const { id, label, trait, price, rarity } of avatars) {
        assert.ok(label && trait, id)
        assert.ok(Number.isSafeInteger(price) && price >= 0 && price <= 1200, id)
        assert.ok(['common', 'rare', 'epic', 'legendary'].includes(rarity), id)
    }
})

test('each avatar is grounded, has finite meshes and a different silhouette in 3D', () => {
    const bounds = new Set()
    for (const { id } of avatars) {
        const { root } = createBuddy(id)
        root.updateMatrixWorld(true)
        const box = new Box3()
        root.traverseVisible((node) => {
            if (!node.isMesh) return
            const { position, normal, color } = node.geometry.attributes
            assert.ok(position.count && normal.count === position.count && color.count === position.count, id)
            for (const attr of [position, normal, color]) assert.ok(attr.array.every(Number.isFinite), id)
            box.expandByObject(node, true)
        })
        assert.ok(Math.abs(box.min.y) < 0.01 && box.max.y > 1.35 && box.max.y < 1.9, id)
        bounds.add(
            box
                .getSize(new Vector3())
                .toArray()
                .map((n) => n.toFixed(3))
                .join(),
        )
    }
    assert.equal(bounds.size, avatars.length)
})

function snapshot(root) {
    const joints = {}
    root.updateMatrixWorld(true)
    root.traverseVisible((node) => {
        assert.ok(node.matrixWorld.elements.every(Number.isFinite), node.name)
        assert.ok(node.matrixWorld.determinant() > 0, node.name)
        if (node.isGroup) joints[node.name] = node.matrixWorld.toArray()
    })
    return joints
}

test('animations have individual dance steps and return to rest without changing the hat', () => {
    const dances = new Set()
    for (const { id } of avatars) {
        const { root, update, setHat } = createBuddy(id)
        setHat('cap')
        update(1)
        const baseline = snapshot(root)
        for (const mood of ['stretch', 'look', 'inspect', 'pet', 'cheer', 'wave', 'think', 'celebrate']) {
            update(1, mood, 0.69)
            const frame = snapshot(root)
            assert.ok(frame.cap, id)
            assert.notDeepEqual(frame, baseline, id + ' ' + mood)
            if (mood === 'celebrate') dances.add([frame.Pose, frame.ArmL, frame.FootR].join())
            update(1)
            assert.deepEqual(snapshot(root), baseline, id + ' ' + mood)
        }
        for (const activity of ['desk', 'tv', 'bed']) {
            update(1, 'celebrate', 0.67, activity, 1)
            const frame = snapshot(root)
            assert.deepEqual(frame.Pose, root.matrixWorld.toArray(), id)
            assert.ok(frame[{ desk: 'Pencil', tv: 'Gamepad', bed: 'Storybook' }[activity]], id)
            update(1)
            assert.deepEqual(snapshot(root), baseline, id)
        }
    }
    assert.equal(dances.size, avatars.length)
})
