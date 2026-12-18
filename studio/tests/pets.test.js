import assert from 'node:assert/strict'
import test from 'node:test'
import { Box3, Vector3 } from 'three'
import { createPet, pets } from '../src/pets.js'
import { deckOffset, transformPoint, yaw, obstacles } from '../src/floor.js'

function pose(root) {
    const matrices = []
    root.updateMatrixWorld(true)
    root.traverseVisible((node) => matrices.push(...node.matrixWorld.elements))
    assert.ok(matrices.every(Number.isFinite))
    return matrices
}

function advance(pet) {
    let frame = 0
    return (seconds, options = {}) => {
        for (let i = 0; i < Math.round(seconds * 30); i++) {
            pet.update({ ...options, time: ++frame / 30, dt: 1 / 30 })
        }
        return pet.root.position.clone()
    }
}

test('all six adoptions have fixed IDs, a trait, rarity and a supported price', () => {
    assert.deepEqual(
        pets.map(({ id }) => id),
        ['kitten', 'puppy', 'chick', 'egg', 'dragon', 'butterfly'],
    )
    for (const pet of pets) {
        assert.ok(pet.label && pet.trait)
        assert.ok(['common', 'rare', 'epic', 'legendary'].includes(pet.rarity))
        if (['kitten', 'egg'].includes(pet.id)) assert.equal(pet.price, 0)
        else assert.ok(pet.price >= 80 && pet.price <= 240)
    }
    assert.throws(() => createPet('unknown'), RangeError)
})

for (const { id } of pets) {
    test(id + ' animates in the portrait and freezes under reduced motion', () => {
        const pet = createPet(id)
        const { root, update } = pet
        const start = pose(root)
        const bounds = new Box3()
        root.traverseVisible((node) => {
            if (node.isMesh) bounds.expandByObject(node)
        })
        assert.ok(bounds.max.y < 1.08 && bounds.max.y > 0.7)
        assert.ok(bounds.min.y > -0.02)
        const advanceBy = advance(pet)
        advanceBy(1.5, { preview: true })
        assert.equal(root.position.length(), 0)
        assert.equal(root.rotation.y, 0)
        assert.notDeepEqual(pose(root), start)
        for (const activity of [null, 'bed', 'tv', 'desk']) {
            const still = { activity, reduced: true }
            update({ ...still, time: 10 })
            const stopped = pose(root)
            update({ ...still, time: 33, dt: 0.14 })
            assert.deepEqual(pose(root), stopped)
            update({ ...still, time: 33, mood: 'celebrate' })
            assert.ok(root.getObjectByName('Heart').visible)
        }
    })

    test(id + ' follows, settles, approaches for pats and responds to praise', () => {
        const pet = createPet(id)
        const advanceBy = advance(pet)
        const { root } = pet
        const start = advanceBy(1)
        const position = new Vector3(-0.35, 0.135, 1.34)
        const follow = advanceBy(1, { position, walking: true })
        assert.ok(start.distanceTo(follow) > 0.7)
        const close = advanceBy(1, { position, mood: 'pet' })
        assert.ok(close.distanceTo(position) < follow.distanceTo(position))
        assert.ok(root.getObjectByName('Heart').visible)
        advanceBy(1.5, { activity: 'bed' })
        assert.ok(root.getObjectByName('ClosedEyes').visible)
        assert.equal(root.getObjectByName('Heart').visible, false)
        const chair = advanceBy(1.5, { activity: 'desk' })
        assert.ok(chair.z > -1 && chair.y < 0.15)
        const rug = advanceBy(1.5, { activity: 'tv' })
        assert.ok(rug.z < -1 && rug.x > 2)
        advanceBy(0.5, { activity: 'tv', mood: 'celebrate' })
        assert.ok(root.getObjectByName('SmilingEyes').visible)
        assert.ok(root.getObjectByName('Heart').visible)
        assert.ok(root.position.distanceTo(rug) < 0.001)
    })
}

test('kitten leaps onto the books, naps and comes back on request', () => {
    const kitten = createPet('kitten')
    const advanceBy = advance(kitten)
    const initial = advanceBy(1)
    const airborne = advanceBy(5.5)
    const nap = advanceBy(1.5)
    assert.ok(initial.y < airborne.y && nap.y > 1.7 && nap.x > 3.5)
    assert.ok(kitten.root.getObjectByName('ClosedEyes').visible)
    const back = advanceBy(1.2, { mood: 'pet' })
    assert.ok(back.y < 0.15 && back.x < 2)
})

test('the puppy races around the rug and can rest on the garden cushion', () => {
    const puppy = createPet('puppy')
    const advanceBy = advance(puppy)
    const lap = advanceBy(5.5)
    const turn = advanceBy(1)
    assert.ok(turn.distanceTo(lap) > 2)
    const deck = { position: new Vector3(0.25, 0.135, 4.2 + deckOffset), expansion: 'terrace' }
    advanceBy(0.5, { ...deck, walking: true })
    const nap = advanceBy(5, deck)
    assert.ok(nap.distanceTo(new Vector3(-1.62, 0.24, 4.48 + deckOffset)) < 0.01)
    assert.ok(puppy.root.getObjectByName('ClosedEyes').visible)
})

test('repainting the same tick does not move the pet, even mid-leap', () => {
    const pet = createPet('kitten')
    const options = { dt: 1 / 30 }
    for (let frame = 1; frame <= 480; frame++) {
        const tick = { ...options, time: frame / 30 }
        pet.update(tick)
        if (frame % 10 !== 0) continue
        const current = pose(pet.root)
        pet.update(tick)
        assert.deepEqual(pose(pet.root), current)
    }
})

test('activity companions turn with the furniture and stay at the authored offset', () => {
    for (const [activity, placement] of [
        ['bed', { x: -2.75, z: 1.5, r: 2 }],
        ['desk', { x: -1.67, z: -1.66, r: 1 }],
        ['tv', { x: 0.86, z: 1.5, r: 1 }],
    ]) {
        const pet = createPet('chick')
        pet.update({ activity, reduced: true })
        const floor = { [activity]: placement }
        const [x, , z] = transformPoint(floor, activity, pet.root.position.toArray())
        const angle = pet.root.rotation.y + yaw(floor, activity)
        pet.update({ activity, floor, reduced: true })
        assert.ok(Math.hypot(pet.root.position.x - x, pet.root.position.z - z) < 0.001, activity)
        assert.equal(pet.root.rotation.y, angle)
        const still = pose(pet.root)
        pet.update({ activity, floor, time: 8, dt: 0.1, reduced: true })
        assert.deepEqual(pose(pet.root), still)
    }
})

test('autonomous book naps and flower visits land on rearranged objects', () => {
    for (const [id, item, placement] of [
        ['kitten', 'books', { x: 2.9, z: 2.7, r: 1 }],
        ['butterfly', 'plant', { x: 2.91, z: -0.712, r: 3 }],
    ]) {
        const pet = createPet(id)
        const floor = { [item]: placement }
        const original = advance(createPet(id))(8)
        const destination = new Vector3(...transformPoint(floor, item, original.toArray()))
        const landing = advance(pet)(8, { floor })
        assert.ok(landing.distanceTo(destination) < 0.001)
    }
})

test('puppy laps and paw height follow the turned rug', () => {
    const pet = createPet('puppy')
    const advanceBy = advance(pet)
    const rug = { x: 1.18, z: 1.32, r: 1 }
    const floor = { rug }
    const lap = advanceBy(6, { floor })
    const opposite = advanceBy(1, { floor })
    const center = lap.clone().lerp(opposite, 0.5)
    assert.ok(center.distanceTo(new Vector3(rug.x, 0.135, rug.z)) < 0.1)
    assert.ok(lap.distanceTo(opposite) > 2)
    assert.equal(lap.y, 0.135)
    assert.equal(opposite.y, 0.135)
})

test('walking pets take a continuous free path around a moved plant', () => {
    const pet = createPet('egg')
    const floor = { plant: { x: 1.06, z: 0.84, r: 1 } }
    const footprints = obstacles(floor)
    const position = new Vector3(0.1, 0.135, -0.47)
    const options = { floor, position, walking: true, dt: 1 / 30 }
    pet.update(options)
    const prior = pet.root.position.clone()
    assert.ok(prior.z < floor.plant.z - 0.61)
    position.z = 2.9
    for (let frame = 1; frame <= 90; frame++) {
        pet.update({ ...options, time: frame / 30 })
        const { x, z } = pet.root.position
        assert.ok(Math.hypot(x - prior.x, z - prior.z) <= 0.201)
        for (const footprint of footprints) {
            assert.ok(
                Math.abs(x - footprint.x) >= footprint.w / 2 || Math.abs(z - footprint.z) >= footprint.d / 2,
                footprint.id,
            )
        }
        prior.copy(pet.root.position)
    }
    assert.ok(prior.z > floor.plant.z + 0.61)
    assert.ok(prior.distanceTo(position) < 1.4)
})

test('placing a piece over a stationary pet moves it onto free floor immediately', () => {
    const pet = createPet('egg')
    pet.update({ time: 1 })
    const { x, z } = pet.root.position
    const floor = { plant: { x, z, r: 0 } }
    pet.update({ time: 1, floor })
    assert.ok(Math.hypot(pet.root.position.x - x, pet.root.position.z - z) >= 0.61)
    const still = pose(pet.root)
    pet.update({ time: 1, floor })
    assert.deepEqual(pose(pet.root), still)
})
