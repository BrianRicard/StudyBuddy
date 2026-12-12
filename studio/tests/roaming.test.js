import { test } from 'node:test'
import assert from 'node:assert/strict'
import { Group, Vector3 } from 'three'
import { createRoutine } from '../src/roaming.js'
import { createPet } from '../src/pets.js'
import { destinationsFor } from '../src/room.js'
import { activities, placeBuddy } from '../src/furniture.js'
import { clear } from '../src/routes.js'
import { transformPoint } from '../src/floor.js'

function play({ floor = {}, locked = false, companion, random = 0.5 } = {}) {
    const routine = createRoutine(() => random)
    const actor = new Group()
    actor.position.set(0.64, 0.135, 0.76)
    const pet = companion && createPet(companion)
    const destinations = destinationsFor(floor)
    const context = { floor, destinations, pet: pet?.root, locked }
    let time = 0
    function step(dt = 1 / 30) {
        const before = actor.position.clone()
        const walking = routine.current?.phase === 'walking'
        routine.step(dt, actor, context)
        const trip = routine.current
        if (walking) {
            // Check whole steps, including turns around the desk chair.
            assert.ok(clear(floor, [before.x, before.z], [actor.position.x, actor.position.z]))
            assert.ok(before.distanceTo(actor.position) <= 2.05 * dt + 1e-6)
        }
        if (trip?.seat) placeBuddy(actor, trip.seat)
        time += dt
        pet?.update({
            time,
            dt,
            position: actor.position,
            mood: trip?.mood,
            walking: trip?.phase === 'walking',
            activity: trip?.phase === 'inspecting' ? trip.id : trip?.seat?.id,
            floor,
        })
        return trip
    }
    return { routine, actor, step, pet, context }
}

test('routine uses moved furniture, turns pages, writes and plays at the chair, bed and TV', () => {
    const floor = {
        bed: { x: -2.5, z: 1.6, r: 0 },
        books: { x: 2, z: 2.75, r: 3 },
        desk: { x: -0.15, z: -2.8, r: 0 },
    }
    const { step, actor } = play({ floor })
    const performed = new Set()
    const inspected = new Set()
    for (let i = 0; i < 30 * 70; i++) {
        const trip = step()
        if (!trip) continue
        assert.notEqual(trip.id, 'pet')
        if (trip.phase === 'inspecting') inspected.add(trip.id)
        if (trip.mood !== 'wave') continue
        const target = new Vector3(...transformPoint(floor, trip.id, activities[trip.id].seat))
        assert.ok(actor.position.distanceTo(target) < 1e-7)
        assert.equal(trip.seat.progress, 1)
        performed.add(trip.id)
    }
    assert.deepEqual([...performed], ['desk', 'bed', 'tv'])
    assert.deepEqual([...inspected], ['books', 'plant'])
})

test('a locked room avoids the TV and a companion greets the buddy on the moved rug', () => {
    const floor = { rug: { x: 0.5, z: 1, r: 1 } }
    const { step, actor, pet } = play({ floor, locked: true, companion: 'kitten' })
    let greeted = false
    for (let i = 0; i < 30 * 65; i++) {
        const trip = step()
        assert.notEqual(trip?.id, 'tv')
        if (trip?.phase !== 'greeting' || trip.elapsed < 0.95 || trip.elapsed > 1.3) continue
        assert.equal(actor.position.x, floor.rug.x)
        assert.equal(actor.position.z, floor.rug.z)
        assert.ok(pet.root.getObjectByName('Heart').visible)
        const toward = pet.root.position.clone().sub(actor.position).normalize()
        assert.ok(pet.root.position.distanceTo(actor.position) < 1)
        assert.ok(pet.root.getWorldDirection(new Vector3()).dot(toward) < -0.4)
        greeted = true
    }
    assert.ok(greeted)
})

test('immediate walking takeover and quick seated dismount return to the navigable aisle', () => {
    for (const phase of ['walking', 'entering', 'seated', 'leaving']) {
        const { step, routine, actor } = play()
        for (let i = 0; i < 400; i++) {
            const trip = step()
            if (trip?.phase === phase && (phase !== 'entering' || trip.seat.progress > 0.35)) break
        }
        const trip = routine.current
        assert.equal(trip.phase, phase)
        const expected = (trip.seat?.start ?? actor.position).clone()
        assert.equal(routine.interrupt(actor), phase !== 'walking')
        for (let i = 0; i < 12; i++) step()
        assert.equal(routine.current, null)
        assert.ok(actor.position.distanceTo(expected) < 1e-7)
        for (let i = 0; i < 90; i++) assert.equal(step(), null)
    }
})

test('a kitten naps on the shelf and a butterfly perches on the plant during shared visits', () => {
    for (const [companion, id] of [['kitten', 'books'], ['butterfly', 'plant']]) {
        const { pet, step } = play({ companion, locked: true })
        let trip
        for (let i = 0; i < 30 * 75; i++) {
            trip = step()
            if (trip?.phase === 'inspecting' && trip.id === id && trip.elapsed > 1.4) break
        }
        assert.equal(trip?.id, id)
        assert.ok(pet.root.position.x > 3)
        assert.ok(pet.root.position.y > 0.6)
        if (id === 'books') assert.ok(pet.root.getObjectByName('ClosedEyes').visible)
    }
})

test('cancelling a background activity clears the seat immediately and restarts the idle clock', () => {
    const { step, routine, actor } = play({ random: 1 })
    for (let i = 0; i < 35 && routine.current?.phase !== 'seated'; i++) step(0.25)
    const seat = routine.current.seat
    assert.equal(seat.progress, 1)
    routine.reset(actor)
    assert.equal(routine.current, null)
    assert.ok(actor.position.distanceTo(seat.start) < 1e-7)
    for (let i = 0; i < 23; i++) assert.equal(step(0.25), null)
    assert.equal(step(0.25).phase, 'walking')
})
