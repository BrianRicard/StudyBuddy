import * as T from 'three'
import { bedColor } from './room.js'
import { transformPoint, yaw } from './floor.js'
import { screenAnchor } from './tvScreen.js'

// All positions use the same world coordinates as the room. The seat origin is the
// contact point under the buddy, not the center of its body.
export const activities = {
    desk: {
        seat: [-0.68, 0.772, -1.705],
        yaw: 2.635,
        lift: 0.66,
        focus: [-0.57, 1.585, -2.015],
        eye: [1, 0.4, 0.09],
        height: 3.18,
        width: 3.98,
        action: 'Write',
    },
    bed: {
        seat: [-3.04, 1.132, 1.55],
        yaw: 1.15,
        lift: 0.96,
        focus: [-2.56, 1.91, 1.58],
        eye: [0.83, 0.42, 1],
        height: 3.4,
        width: 4.2,
        action: 'Turn page',
    },
    tv: {
        seat: [1.34, 0.079, -0.59],
        yaw: 2.305,
        lift: 0,
        focus: [2.1, 1.16, -1.66],
        eye: [1.14, 0.54, 1],
        height: 3.94,
        width: 5.4,
        action: 'Jump',
    },
}
const ease = (x, lo = 0, hi = 1) => T.MathUtils.smoothstep(x, lo, hi)
const mix = T.MathUtils.lerp
const roomEye = new T.Vector3(8, 9.2, 12)
const roomFocus = new T.Vector3(0, 1.78, 0)
// Use the same wide shot for the room and both ends of each visit.
export const roomSpan = (aspect) => Math.max(11.9, 15.4 / aspect)
const orbit = new T.Spherical().setFromVector3(roomEye)
const up = new T.Vector3(0, 1, 0)
const shortestTurn = (from, to) => Math.atan2(Math.sin(to - from), Math.cos(to - from))

export function startVisit(id, position, angle, floor) {
    return {
        id,
        floor,
        start: position.clone(),
        startAngle: angle,
        progress: 0,
        leaving: false,
    }
}

// The same contact path runs in reverse to dismount. Only the body turns and
// settles on the floor in front of the TV. The bed and chair need a hop.
export function placeBuddy(root, visit) {
    const { id, floor, progress, start, startAngle } = visit
    const { seat: anchor, yaw: facing, lift } = activities[id]
    const seat = transformPoint(floor, id, anchor)
    const travel = ease(progress, id === 'bed' ? 0.16 : 0.09, 0.83)
    const flight = T.MathUtils.clamp((progress - 0.055) / 0.79, 0, 1)
    const arc = 4 * flight * (1 - flight)
    const crouch = Math.sin(Math.PI * ease(progress, 0, 0.13))
    const land = Math.sin(Math.PI * ease(progress, 0.845, 1))
    const bend = lift ? 0.065 * crouch + 0.045 * land : 0
    root.position.set(
        mix(start.x, seat[0], travel),
        mix(start.y, seat[1], flight) + arc * lift,
        mix(start.z, seat[2], travel),
    )
    const turn = shortestTurn(startAngle, facing + yaw(floor, id))
    root.rotation.y = startAngle + turn * ease(progress, 0.03, 0.74)
    const scale = mix(1.12, 1.08, travel)
    root.scale.set(scale + bend * 0.38, scale - bend, scale + bend * 0.38)
    return ease(progress, lift ? 0.46 : 0.15, 0.9)
}

export function aimCamera(camera, aspect, visit) {
    const { id, floor, progress } = visit
    const { focus, eye, height, width } = activities[id]
    const blend = ease(progress)
    const wide = roomSpan(aspect)
    const tight = Math.max(height, width / aspect)
    const span = mix(wide, tight, blend)
    const focal = new T.Vector3(...transformPoint(floor, id, focus)).lerp(roomFocus, 1 - blend)
    // Orbit around the vertical axis. A straight line between opposite camera
    // positions passes directly overhead and flips the view halfway through.
    const shot = new T.Spherical().setFromCartesianCoords(...eye)
    const turn = shortestTurn(orbit.theta, shot.theta + yaw(floor, id))
    camera.position
        .setFromSphericalCoords(orbit.radius, mix(orbit.phi, shot.phi, blend), orbit.theta + turn * blend)
        .add(focal)
    camera.lookAt(focal)
    camera.top = span * 0.5
    camera.bottom = -camera.top
    camera.right = camera.top * aspect
    camera.left = -camera.right
    camera.updateProjectionMatrix()
    camera.updateMatrixWorld()
}

// A curved, stitched cover lifts over the buddy's knees. A narrow folded
// edge follows the same surface, so the fabric stays together as it rises.
export function makeQuilt() {
    const root = new T.Group()
    let tint
    function sync(floor) {
        root.position.fromArray(transformPoint(floor, 'bed', [-2.93, 1.146, 1.595]))
        root.rotation.y = yaw(floor, 'bed')
        tint = floor?.bed?.tint
    }
    sync()

    function fabric(start, end, color, bias = 0) {
        const points = [],
            indices = []
        const nx = 30,
            nz = 40
        for (let i = 0; i <= nx; i++) {
            const u = mix(start, end, i / nx)
            for (let j = 0; j <= nz; j++) {
                const z = (j / nz) * 2 - 1
                const fold = 1 - ease(u, 0.18, 1)
                const rise = (1 - Math.pow(Math.abs(z), 2.2)) ** 2
                const puff = (0.32 + 0.022 * Math.cos(z * 14 + u * 2)) * rise * fold
                points.push(1.35 * u + (1 - z * z) * 0.074, 0.005 + puff + bias * fold, z * 1.018)
                if (i && j) {
                    const p = i * (nz + 1) + j
                    indices.push(p - nz - 2, p - nz - 1, p, p - nz - 2, p, p - 1)
                }
            }
        }
        const geometry = new T.BufferGeometry()
        geometry.setAttribute('position', new T.Float32BufferAttribute(points, 3))
        geometry.setIndex(indices)
        geometry.computeVertexNormals()
        const material = new T.MeshStandardMaterial({ color, side: T.DoubleSide, roughness: 0.95 })
        const mesh = new T.Mesh(geometry, material)
        root.add(mesh)
        return mesh
    }
    const shell = fabric(0, 1, 0xffffff)
    fabric(0, 0.13, 0xfff3d8, 0.013)
    fabric(0.035, 0.05, 0xffb765, 0.017)
    for (let i = 0; i < 3; i++) fabric(0.28 + i * 0.215, 0.304 + i * 0.215, 0xffeed4, 0.009)
    root.visible = false
    return {
        root,
        sync,
        update(t, theme, bedStyle) {
            root.visible = t > 0.35
            root.scale.y = ease(t, 0.35, 1)
            shell.material.color.set(bedColor(theme, bedStyle, tint))
        },
    }
}

// Match the seated shot at the start. Dolly toward the buddy's eye line,
// then glide forward until the TV fills the viewport at any aspect ratio.
export function aimAtGame(camera, aspect, progress, floor) {
    const { focus, eye, height, width } = activities.tv
    const angle = yaw(floor, 'tv')
    const frame = new T.Vector3(...transformPoint(floor, 'tv', focus))
    const toward = new T.Vector3(...eye).normalize().applyAxisAngle(up, angle)
    const screen = new T.Vector3(...transformPoint(floor, 'tv', screenAnchor))
    const approach = ease(progress, 0, 0.68)
    const through = ease(progress, 0.65, 1)
    const turn = ease(progress, 0.12, 0.67)
    const distance = mix(roomEye.length(), 2.5, approach)
    const seatEye = new T.Vector3(...transformPoint(floor, 'tv', [1.44, 1.39, -0.72]))
    const screenEye = new T.Vector3(0, 0, 0.766).applyAxisAngle(up, angle).add(screen)
    camera.position.copy(frame).addScaledVector(toward, distance).lerp(seatEye, turn).lerp(screenEye, through)
    const target = frame.lerp(screen, turn)
    const span = mix(
        mix(Math.max(height, width / aspect), 2.25, approach),
        Math.min(1, 1.94 / aspect),
        through,
    )
    camera.aspect = aspect
    camera.fov = T.MathUtils.radToDeg(2 * Math.atan(span / (2 * camera.position.distanceTo(target))))
    camera.lookAt(target)
    camera.updateProjectionMatrix()
    camera.updateMatrixWorld()
}
