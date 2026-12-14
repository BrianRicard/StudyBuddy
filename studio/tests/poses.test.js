import assert from 'node:assert/strict'
import test from 'node:test'
import { Vector3 } from 'three'
import { avatars, createBuddy } from '../src/buddy.js'

const tools = { desk: 'Pencil', bed: 'Storybook', tv: 'Gamepad' }

function visiblePose(root) {
    const pose = {}
    root.updateMatrixWorld(true)
    root.traverseVisible((node) => (pose[node.name] = node.matrixWorld.toArray()))
    return pose
}

for (const { id: animal } of avatars) {
    test(animal + ' keeps its seat, headwear and grip through seated reactions', () => {
        const { root, setHat, update } = createBuddy(animal)
        const get = (name) => root.getObjectByName(name)
        root.position.set(-0.68, 0.772, -1.705)
        root.rotation.y = 2.635
        root.scale.setScalar(1.08)
        root.updateMatrix()
        const anchor = root.matrix.clone()
        for (const [activity, name] of Object.entries(tools)) {
            for (const mood of ['idle', 'wave', 'think', 'celebrate']) {
                const hat = mood === 'wave' ? 'wizard' : 'headphones'
                setHat(hat)
                for (let i = 0; i <= 24; i++) {
                    update(i / 12, mood, i / 12, activity, 1)
                    root.updateMatrixWorld(true)
                    assert.ok(root.matrix.equals(anchor))
                    assert.equal(get('Pose').position.y, 0)
                    assert.equal(get('Pose').rotation.y, 0)
                    assert.ok(get('FootR').rotation.x < -1)
                    assert.ok(get(hat).visible)
                    assert.ok(get(name).visible)
                    for (const side of ['L', 'R']) {
                        const paw = new Vector3(0, -0.215, 0.014).applyMatrix4(get('Arm' + side).matrixWorld)
                        const grip = get(name).worldToLocal(paw)
                        if (activity === 'desk' && side === 'L')
                            assert.ok(grip.distanceTo(new Vector3(0, 0.271, 0)) < 1e-6)
                        if (activity === 'tv' || activity === 'bed') {
                            const edge = grip.x * (side === 'L' ? -1 : 1)
                            assert.ok(edge > 0.2 && edge < 0.31)
                        }
                    }
                }
            }
        }
    })

    test(animal + ' creates tools on demand and returns to the original walking pose', () => {
        const { root, update } = createBuddy(animal)
        update(1, 'walk')
        const walking = visiblePose(root)
        for (const [activity, name] of Object.entries(tools)) {
            assert.equal(root.getObjectByName(name), undefined)
            for (const sit of [0.2, 0.5, 1, 0.8, 0.3]) {
                update(1, 'think', 0.8, activity, sit)
                const pose = visiblePose(root)
                assert.deepEqual(
                    Object.values(tools).filter((tool) => tool in pose),
                    [name],
                )
                assert.ok(Object.values(pose).every((matrix) => matrix.every(Number.isFinite)))
            }
            update(1, 'walk', 0, activity, 0)
            assert.deepEqual(visiblePose(root), walking)
        }
    })
}

test('manual actions turn a page, press and release jump, and write on the workbook', () => {
    const { root, update } = createBuddy('bunny')
    const get = (name) => root.getObjectByName(name)
    const act = (activity, elapsed) => update(1.3, 'wave', elapsed, activity, 1)
    act('bed', 0.2)
    const page = get('TurningPage')
    const angle = page.rotation.y
    act('bed', 0.8)
    assert.ok(page.visible && page.rotation.y > angle + 1)
    act('bed', 1.1)
    assert.ok(!page.visible)
    act('tv', 0.17)
    const pressed = get('JumpButton').position.y
    act('tv', 0.42)
    assert.ok(get('JumpButton').position.y > pressed)
    act('desk', 0.21)
    const tip = get('Pencil').position.clone()
    act('desk', 0.35)
    assert.ok(tip.distanceTo(get('Pencil').position) > 0.05)
    assert.ok(Math.abs(tip.y - 0.47) < 0.01)
    assert.ok(tip.z > 0.52)
})

test('talking moves every buddy’s mouth and restores the original expression', () => {
    for (const { id } of avatars) {
        const { root, update } = createBuddy(id)
        const grin = root.getObjectByName('Grin')
        const mouth = root.getObjectByName('Mouth')
        const rest = grin.position.clone()
        update(1, 'idle', 0, 'bed', 1, 0.45)
        assert(grin.visible && !mouth.visible && grin.scale.y < 1, id)
        update(1, 'idle', 0, 'bed', 1, 0)
        assert(mouth.visible && !grin.visible, id)
        update(1, 'idle', 0, 'bed', 1)
        assert(mouth.visible && !grin.visible, id)
        assert(grin.position.equals(rest) && grin.scale.y === 1 && grin.scale.x === 1, id)
    }
})
