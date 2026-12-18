import * as T from 'three'
import { makePetRig } from './petRig.js'
import { deckOffset, edges, pieces, transformPoint, yaw as floorYaw } from './floor.js'
import { clear, deck, gate, nearestFree, pathTo } from './routes.js'

export const pets = [
    { id: 'kitten', label: 'Kitten', trait: 'Book napper', price: 0, rarity: 'common' },
    { id: 'puppy', label: 'Puppy', trait: 'Zoomies', price: 110, rarity: 'rare' },
    { id: 'chick', label: 'Chick', trait: 'Tiny dancer', price: 80, rarity: 'common' },
    { id: 'egg', label: 'Egg', trait: 'Shy explorer', price: 0, rarity: 'common' },
    { id: 'dragon', label: 'Little Dragon', trait: 'Cloud surfer', price: 240, rarity: 'legendary' },
    { id: 'butterfly', label: 'Butterfly', trait: 'Flower seeker', price: 160, rarity: 'epic' },
]

const { sin, cos, PI, abs } = Math
const { clamp, smoothstep } = T.MathUtils
const faceCamera = Math.atan2(8, 12)
// Ground contact points and yaw. Keep clear of the workbook, quilt and TV sightline.
const perches = {
    bed: [-1.41, 1.156, 2.24, 0.45],
    desk: [-1.3, 0.054, -0.62, 1.93],
    tv: [2.38, 0.054, -1.28, 2.1],
    books: [3.82, 1.733, 1.19, 0.08],
    terrace: [-1.62, 0.242, 4.48 + deckOffset, 0.67],
    flowers: [3.46, 0.632, -0.52, -0.26],
}
const defaultFloor = {}
const rugCenter = [pieces.rug.x, 0, pieces.rug.z]
const fallback = new T.Vector3(0.64, 0.135, 0.76)
const roomScale = { kitten: 1, puppy: 1, chick: 0.88, egg: 0.86, dragon: 1.12, butterfly: 0.95 }

// Keep wandering companions on the room side of the terrace gate.
const roomPoint = (floor, x, z) => nearestFree(floor, [x, Math.min(z, gate[1])])

// The oval's long axis turns with the rug, independently of its position.
function floorHeight(floor, x, z) {
    if (z > edges.front) return 0.135
    const [cx, , cz] = transformPoint(floor, 'rug', rugCenter)
    const angle = floorYaw(floor, 'rug')
    const dx = (x - cx) * cos(angle) - (z - cz) * sin(angle)
    const dz = (z - cz) * cos(angle) + (x - cx) * sin(angle)
    return ((2 * dx) / pieces.rug.w) ** 2 + ((2 * dz) / pieces.rug.d) ** 2 < 1 ? 0.135 : 0.054
}

// Chase a moving target directly on clear ground. Reuse longer detours
// for a few frames, then replan as the buddy walks around the furniture.
function walker(position) {
    let path
    let plannedAt
    let plannedFloor

    return (floor, goal, time, dt, lap) => {
        const here = [position.x, position.z]
        const end = [goal.x, goal.z]
        if (clear(floor, here, end)) {
            path = null
        } else if (
            !path ||
            floor !== plannedFloor ||
            time - plannedAt >= 0.2 ||
            time < plannedAt ||
            (path.length && !clear(floor, here, path[0]))
        ) {
            // Moving furniture in the editor can put a pet inside a footprint.
            const start = nearestFree(floor, here)
            position.set(start[0], floorHeight(floor, ...start), start[1])
            path = pathTo(floor, start, end)
            plannedAt = time
            plannedFloor = floor
        }
        if (path?.length === 0) return
        const [x, z] = path ? path[0] : end
        const distance = Math.hypot(position.x - x, position.z - z)
        if (distance <= dt * 6 && path?.length > 1) {
            position.x = x
            position.z = z
            path.shift()
        } else if (distance > 0) {
            const ease = path?.length > 1 ? 1 : 1 - Math.exp(-dt * (lap ? 10 : 7))
            const progress = Math.min((6 * dt) / distance, ease)
            position.x += (x - position.x) * progress
            position.z += (z - position.z) * progress
        }
        position.y = floorHeight(floor, position.x, position.z)
    }
}

function follow(id, root) {
    const target = new T.Vector3()
    const launch = new T.Vector3()
    const walk = walker(root.position)
    let perch = null
    let journey = 1
    let rest = 0
    let side = 1
    let initial = true

    return (buddy, t, dt, { active, petting, moving, activity, reduced, preview, expansion, floor }) => {
        if (preview) {
            root.position.set(0, 0, 0)
            root.rotation.y = 0
            root.scale.setScalar(1)
            initial = true
            perch = null
            rest = 0
            return { running: false, sleeping: false }
        }
        rest = active || moving || activity || reduced ? 0 : rest + dt
        const onDeck = expansion === 'terrace' && buddy.z > edges.front
        // Rest time advances only while the buddy is free. A tap brings a pet
        // back from its outing, including during a leap or a nap.
        let next = activity
        if (onDeck && rest % 13 > 3.5) next = 'terrace'
        else if (!onDeck && rest % 19 >= 6 && rest % 19 < 12) {
            if (id === 'kitten') next = 'books'
            if (id === 'butterfly') next = 'flowers'
        }
        const seat = perches[next]
        const lap = id === 'puppy' && !onDeck && rest % 9 > 5
        const flying = id === 'dragon' || id === 'butterfly'
        let yaw = faceCamera
        if (seat) {
            const item = next === 'flowers' ? 'plant' : next
            const terrace = next === 'terrace'
            const [x, y, z] = terrace ? seat : transformPoint(floor, item, seat)
            if (next === 'desk' || next === 'tv') {
                const [sx, sz] = roomPoint(floor, x, z)
                target.set(sx, floorHeight(floor, sx, sz), sz)
            } else {
                target.set(x, y, z)
            }
            yaw = seat[3] + (terrace ? 0 : floorYaw(floor, item))
        } else {
            let point
            if (lap) {
                const phase = ((rest % 9) - 5) * PI
                const [x, , z] = transformPoint(floor, 'rug', [
                    rugCenter[0] + 1.05 * cos(phase) + 0.6 * sin(phase),
                    0,
                    rugCenter[2] + 1.05 * sin(phase) - 0.6 * cos(phase),
                ])
                point = roomPoint(floor, x, z)
            } else {
                // Stay alongside the buddy. Switch sides only if a wall or a
                // rearranged piece of furniture blocks the preferred side.
                const reach = moving ? 1.17 : 1.05
                const flutter = flying && !reduced && !moving && !active
                const beside = (s) => {
                    // Approach the outstretched paw from the side, so the heart
                    // stays in view beside the buddy's face in the room camera.
                    const x = buddy.x + s * (active ? 0.76 : reach * 0.87) + (flutter ? 0.25 * sin(t * 1.4) : 0)
                    const dz = petting ? -s * 0.26 : active ? 0.35 : -s * reach * 0.45
                    const z = buddy.z + dz + (flutter ? 0.16 * cos(t * 2.1) : 0)
                    return onDeck ? [clamp(x, deck.left, deck.right), clamp(z, edges.front + 0.02, deck.front)] : roomPoint(floor, x, z)
                }
                const distance = ([x, z]) => Math.hypot(x - buddy.x, z - buddy.z)
                point = beside(side)
                if (distance(point) < 0.67) {
                    const other = beside(-side)
                    if (distance(other) > distance(point) + 0.1) {
                        side *= -1
                        point = other
                    }
                }
                if (petting) {
                    // Turn toward the approaching paw while keeping both faces visible.
                    const toward = Math.atan2(buddy.x - point[0], buddy.z - point[1]) - faceCamera
                    yaw += 0.6 * Math.atan2(sin(toward), cos(toward))
                } else if (active) yaw -= side * 0.74
            }
            target.set(point[0], floorHeight(floor, ...point), point[1])
        }
        root.scale.setScalar(roomScale[id] * (seat ? 0.83 : 1))
        if (next !== perch) {
            launch.copy(root.position)
            perch = next
            journey = 0
        }
        if (initial || reduced) {
            root.position.copy(target)
            root.rotation.y = yaw
            initial = false
            journey = 1
        }
        const beforeX = root.position.x
        const beforeZ = root.position.z
        if (journey < 1) {
            journey = Math.min(1, journey + dt / (activity ? 0.67 : 0.89))
            root.position.lerpVectors(launch, target, smoothstep(journey, 0, 1))
            if (journey < 1) root.position.y += Math.sin(journey * PI) * (flying ? 0.21 : 0.54)
        } else if (seat || reduced) {
            root.position.copy(target)
        } else {
            walk(floor, target, t, dt, lap)
        }
        const dx = root.position.x - beforeX
        const dz = root.position.z - beforeZ
        const running =
            !seat && !reduced && (moving || lap || target.distanceToSquared(root.position) > 0.045)
        if (running && dx * dx + dz * dz > 0.00001) yaw = Math.atan2(dx, dz)
        const turn = yaw - root.rotation.y
        root.rotation.y += Math.atan2(sin(turn), cos(turn)) * (1 - Math.exp(-dt * 9))
        const sleeping =
            !active &&
            journey === 1 &&
            (next === 'books' ||
                next === 'terrace' ||
                activity === 'bed' ||
                (!moving && !seat && !lap && rest % 23 > 19))
        return { running, sleeping, airborne: journey < 1 || next === 'flowers' }
    }
}

export function createPet(id) {
    if (!pets.some((pet) => pet.id === id)) throw new RangeError('Unknown companion')
    const root = new T.Group()
    root.name = 'Pet-' + id
    const rig = makePetRig(id, root)
    const locate = follow(id, root)
    let lastTime
    let restPose = 0
    let excitement = 0

    function update({
        time = 0,
        dt = 0,
        position = fallback,
        mood = 'idle',
        activity = null,
        walking = false,
        reduced = false,
        preview = false,
        expansion = null,
        floor = defaultFloor,
    } = {}) {
        // The stage may render the same tick repeatedly for layout and pointer updates.
        const tick = reduced || lastTime === time ? 0 : clamp(dt, 0, 0.15)
        lastTime = time
        const t = reduced ? 0 : time
        const praise = ['pet', 'happy', 'cheer', 'celebrate'].includes(mood)
        // A companion can show off its own favorite spot while the buddy
        // looks at the shelf or the plant, even on short idle breaks.
        if (activity === 'books' && id !== 'kitten') activity = null
        if (activity === 'plant') activity = id === 'butterfly' ? 'flowers' : null
        const active = praise || (mood === 'inspect' && !activity)
        const { running, sleeping, airborne } = locate(position, t, tick, {
            active,
            petting: mood === 'pet',
            moving: walking || mood === 'walk',
            activity,
            reduced,
            preview,
            expansion,
            floor,
        })
        const blend = reduced ? 1 : 1 - Math.exp(-tick * 8)
        restPose += ((sleeping ? 1 : 0) - restPose) * blend
        excitement += ((praise ? 1 : 0) - excitement) * blend
        const pace = running ? 1 : id === 'chick' && !activity && !preview ? 0.23 : 0
        const stride = reduced ? 0 : sin(t * (id === 'egg' ? 10 : 14)) * pace * (1 - restPose)
        const bounce = reduced ? 0 : abs(stride) * 0.095 + excitement * abs(sin(t * 7)) * 0.18
        rig.pose(t, {
            stride,
            bounce,
            mood,
            reduced,
            preview,
            activity,
            running,
            airborne,
            sleep: restPose,
            joy: excitement,
        })
    }
    update({ preview: true })
    return { root, update }
}
