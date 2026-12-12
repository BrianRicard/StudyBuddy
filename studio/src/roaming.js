import { Vector3 } from 'three'
import { activities, placeBuddy, startVisit } from './furniture.js'
import { pose } from './floor.js'
import { pathTo } from './routes.js'

// A quiet background activity never calls a lesson, opens a panel or earns stars.
// Alternate the busy stations with short, social stops on the floor.
const stops = ['desk', 'pet', 'bed', 'books', 'tv', 'pet', 'plant']

function face(actor, angle, dt) {
    const delta = angle - actor.rotation.y
    actor.rotation.y += Math.atan2(Math.sin(delta), Math.cos(delta)) * (1 - Math.exp(-dt * 9))
}

export function createRoutine(random = Math.random) {
    let cursor = 0
    let wait = 5
    let trip = null

    function plan(actor, { floor, destinations, pet, locked }) {
        const here = [actor.position.x, actor.position.z]
        for (let i = 0; i < stops.length; i++) {
            const id = stops[cursor++ % stops.length]
            if ((id === 'pet' && !pet) || (id === 'tv' && locked)) continue
            const rug = pose(floor, 'rug')
            const target = id === 'pet' ? [rug.x, rug.z] : destinations[id].target
            const path = pathTo(floor, here, target)
            if (!path.length) continue
            trip = {
                id,
                phase: 'walking',
                mood: 'walk',
                elapsed: 0,
                path: path.map(([x, z]) => new Vector3(x, 0.135, z)),
            }
            return
        }
    }

    function reset(actor) {
        if (trip?.seat) {
            trip.seat.progress = 0
            placeBuddy(actor, trip.seat)
        }
        trip = null
        wait = 4 + 2 * random()
    }

    // A new tap can redirect a walk instantly. From a seat, first lower the
    // buddy to its own approach point, then hand control back to the player.
    function interrupt(actor) {
        if (trip?.seat?.progress) {
            trip.phase = 'leaving'
            trip.mood = 'idle'
            trip.interrupted = true
            return true
        }
        reset(actor)
        return false
    }

    function step(dt, actor, context) {
        if (!trip) {
            wait -= dt
            if (wait <= 0) {
                plan(actor, context)
                if (!trip) wait = 5
            }
            return
        }
        const { id, phase, seat, path } = trip
        trip.elapsed += dt
        if (phase === 'walking') {
            const p = actor.position
            const next = path[0]
            const distance = p.distanceTo(next)
            const stride = dt * 2.05
            if (distance > 0.001) face(actor, Math.atan2(next.x - p.x, next.z - p.z), dt)
            if (distance > stride) {
                p.lerp(next, stride / distance)
                return
            }
            p.copy(path.shift())
            if (path.length) return
            trip.elapsed = 0
            if (activities[id]) {
                trip.phase = 'entering'
                trip.mood = 'idle'
                trip.seat = startVisit(id, p, actor.rotation.y, context.floor)
            } else {
                trip.phase = id === 'pet' ? 'greeting' : 'inspecting'
                trip.mood = id === 'pet' ? 'pet' : 'inspect'
            }
        } else if (phase === 'entering') {
            seat.progress = Math.min(1, seat.progress + dt / 0.92)
            if (seat.progress === 1) {
                trip.phase = 'seated'
                trip.elapsed = 0
            }
        } else if (phase === 'seated') {
            // Use the same hand animation as tapping Write, Turn page or Jump.
            if (trip.mood === 'idle' && trip.elapsed >= 0.7) {
                trip.mood = 'wave'
                trip.elapsed = 0
            } else if (trip.mood === 'wave' && trip.elapsed >= 3.1) {
                trip.phase = 'leaving'
                trip.mood = 'idle'
            }
        } else if (phase === 'leaving') {
            seat.progress = Math.max(0, seat.progress - dt / (trip.interrupted ? 0.38 : 0.74))
            if (seat.progress === 0) reset(actor)
        } else {
            const p = actor.position
            if (id === 'pet') {
                // The patting paw reaches to the right of the buddy's forward axis.
                const { x, z } = context.pet.position
                face(actor, Math.atan2(x - p.x, z - p.z) - 0.92, dt)
            } else {
                const [x, , z] = context.destinations[id].anchor
                face(actor, Math.atan2(x - p.x, z - p.z), dt)
            }
            if (trip.elapsed >= 2.2) reset(actor)
        }
    }
    return {
        step,
        reset,
        interrupt,
        get current() {
            return trip
        },
    }
}
