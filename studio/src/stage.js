import * as T from 'three'
import { createRoom, destinationsFor, anchorsFor, frameFurniture, furnitureHit } from './room.js'
import { buildMode } from './buildMode.js'
import { deckOffset, edges, halfDepth, halfWidth } from './floor.js'
import { deck, gate, nearestFree, pathTo } from './routes.js'
import { createRoutine } from './roaming.js'
import { createBuddy } from './buddy.js'
import { activities, aimCamera, aimAtGame, placeBuddy, roomSpan, startVisit, makeQuilt } from './furniture.js'
import { createWorkbook } from './workbook.js'
import { createTVScreen } from './tvScreen.js'
import { createPet } from './pets.js'
import { dress } from './wardrobe.js'
import { createEnvironment } from './environment.js'
import { makeGardenScene } from './garden/scene.js'
import { reduced } from './motion.js'

const face = Math.atan2(8, 12)
const center = new T.Vector3(0.64, 0.135, 0.76)
const goal = (x, z) => new T.Vector3(x, 0.135, z)
const plane = new T.Plane(new T.Vector3(0, 1, 0), -0.135)
function dispose(group) {
    group.traverse((obj) => {
        if (obj.isMesh) {
            obj.geometry.dispose()
            obj.material.dispose()
        }
    })
}
export function makeStage(canvas, onVisit, onWalking, canVisit = () => true) {
    const gl = canvas.getContext('webgl2', {
        alpha: true,
        antialias: true,
        powerPreference: 'high-performance',
    })
    if (!gl) {
        const message = document.createElement('p')
        message.setAttribute('role', 'alert')
        message.textContent =
            'The 3D clubhouse needs WebGL 2. Enable hardware acceleration or open this demo in a recent browser with WebGL 2 support.'
        document.querySelector('main').replaceChildren(message)
        document.querySelector('nav').hidden = true
        document.querySelector('#wallet').hidden = true
        return null
    }
    const renderer = new T.WebGLRenderer({ canvas, context: gl, alpha: true })
    renderer.setPixelRatio(Math.min(1.5, devicePixelRatio))
    renderer.shadowMap.enabled = true
    renderer.shadowMap.type = T.PCFSoftShadowMap
    // Only refresh the depth pass for furniture or camera changes.
    renderer.shadowMap.autoUpdate = false
    renderer.shadowMap.needsUpdate = true
    const scene = new T.Scene()
    const viewport = canvas.parentElement
    const quilt = makeQuilt()
    const workbook = createWorkbook()
    scene.add(workbook.root)
    const game = createTVScreen()
    game.root.visible = false
    scene.add(quilt.root, game.root)
    let garden
    let visit = null
    const routine = createRoutine()
    let living = true,
        locked = false,
        afterDismount = null
    let state
    let pov = null
    let nextIdle = 6,
        idleIndex = 0
    const firstPerson = new T.PerspectiveCamera(45, 1, 0.025, 90)
    const gestures = ['wave', 'look', 'pet', 'stretch', 'inspect', 'cheer', 'celebrate']
    const camera = new T.OrthographicCamera(-5, 5, 5, -5, 0.1, 90)
    const hemi = new T.HemisphereLight(0xfffaff, 0xffd6d3, 1.83)
    const key = new T.DirectionalLight(0xfff3da, 2.04)
    key.position.set(3, 9, 5)
    key.castShadow = true
    key.shadow.mapSize.set(1024, 1024)
    Object.assign(key.shadow.camera, { left: -8, right: 8, top: 8, bottom: -8, near: 0.5, far: 24 })
    key.shadow.normalBias = 0.025
    key.shadow.bias = -0.00035
    const fill = new T.DirectionalLight(0xe6e5ff, 0.6)
    fill.position.set(-4, 4, -2)
    scene.add(hemi, key, fill)
    const environment = createEnvironment({ scene, hemi, key, fill })
    const shadow = new T.Mesh(
        new T.CircleGeometry(0.57, 48),
        new T.MeshBasicMaterial({ color: 0x6b3753, opacity: 0.25, transparent: true, depthWrite: false }),
    )
    shadow.rotation.x = -Math.PI / 2
    shadow.scale.y = 0.76
    const stand = new T.Mesh(
        new T.CylinderGeometry(1.12, 1.19, 0.155, 72),
        new T.MeshStandardMaterial({ color: 0xfff2de }),
    )
    stand.position.y = -0.08
    stand.receiveShadow = true
    scene.add(shadow, stand)
    let room,
        appearance,
        animal,
        pet,
        petId,
        rig,
        head,
        studio = false,
        turn = false,
        zoom = 1,
        yaw = 0
    let t = 0,
        previous = 0,
        mood = 'idle',
        began = 0,
        walk = null,
        drag = null
    const labelBox = document.querySelector('#pins')
    const bubble = document.querySelector('#buddyBubble')
    let speechLevel
    const speechPoint = new T.Vector3()
    const placed = []
    function positionBubble() {
        if (bubble.hidden || !head) return
        // Project the same head used by the seated and roaming animations.
        const w = canvas.clientWidth, h = canvas.clientHeight
        const half = bubble.offsetWidth / 2, height = bubble.offsetHeight
        const scale = h / (camera.top - camera.bottom)
        head.getWorldPosition(speechPoint).project(camera)
        const x = (1 + speechPoint.x) * w / 2
        const y = (1 - speechPoint.y) * h / 2
        const clamp = T.MathUtils.clamp
        const center = clamp(x, half + 5, w - half - 5)
        let left = center
        let top = Math.max(6, y - (studio ? 0.95 : 1.04) * scale - height)
        // Slide the bubble sideways past nearby pins. On a phone the whole
        // row can be full, so point back up from below the buddy instead.
        const row = visit ? [] : placed.filter((p) => top < p.y + 8 && top + height + 6 > p.y - p.h)
        const gap = (p) => p.w + half + 8
        const candidates = [center, ...row.flatMap((p) => [p.x - gap(p), p.x + gap(p)])]
        const clear = candidates.filter((c) => c >= half + 5 && c <= w - half - 5 &&
            Math.abs(c - x) <= half - 22 && row.every((p) => Math.abs(c - p.x) >= gap(p)))
        const below = !studio && !clear.length && y + 30 + height < h
        if (below) top = Math.min(h - height - 7, y + 1.6 * scale)
        else if (clear.length) left = clear.sort((a, b) => Math.abs(a - x) - Math.abs(b - x))[0]
        bubble.classList.toggle('below', below)
        bubble.style.left = Math.round(left) + 'px'
        bubble.style.top = Math.round(top) + 'px'
        bubble.style.setProperty('--tip', Math.round(clamp(x - left, 21 - half, half - 21)) + 'px')
    }
    const spotBox = document.querySelector('#spots')
    const ray = new T.Raycaster()
    let destinations = destinationsFor(),
        spotAnchors = anchorsFor()
    const editor = buildMode({
        canvas,
        scene,
        camera,
        getRoom: () => room,
        render: () => {
            renderer.shadowMap.needsUpdate = true
            render()
        },
        showBook: (value) => {
            workbook.root.visible = value
        },
    })
    function layout() {
        const w = canvas.clientWidth,
            h = canvas.clientHeight
        if (!w || !h) return
        if (!renderer.getSize(new T.Vector2()).equals(new T.Vector2(w, h))) renderer.setSize(w, h, false)
        if (visit || garden) {
            render()
            return
        }
        const editing = editor.editing()
        const span = editing
            ? Math.max(2 * halfDepth + 1.5, ((2 * halfWidth + 1) * h) / w)
            : studio
              ? Math.max(3.4, (3.3 * h) / w) / zoom
              : roomSpan(w / h)
        camera.top = span / 2
        camera.bottom = -span / 2
        camera.right = (span * w) / h / 2
        camera.left = -camera.right
        const focal = editing
            ? new T.Vector3(0, 0.97, 0)
            : studio
              ? new T.Vector3(0, 1.04, 0)
              : new T.Vector3(0, 1.78, 0)
        camera.position
            .copy(focal)
            .add(
                editing
                    ? new T.Vector3(0, 19, 7)
                    : studio
                      ? new T.Vector3(0, 1.3, 10)
                      : new T.Vector3(8, 9.2, 12),
            )
        camera.lookAt(focal)
        camera.updateProjectionMatrix()
        camera.updateMatrixWorld()
        labelBox.classList.toggle('compact', w < 778 || h < 568)
        placed.length = 0
        if (!studio) {
            // Include the miniature itself in the hit area below its pin.
            spotBox.style.setProperty('--reach', (h / span) * 0.97 + 'px')
            const markers = spotBox.hidden ? labelBox.children : spotBox.children
            for (const pin of markers) {
                if (pin.hidden) continue
                const { spot, place } = pin.dataset
                const anchor =
                    pin.dataset.view === 'garden'
                        ? [-2.51, 1.55, 4.12 + deckOffset]
                        : spot
                          ? spotAnchors[spot]
                          : destinations[place].anchor
                const p = new T.Vector3(...anchor).project(camera)
                const px = pin.offsetWidth / 2,
                    py = pin.offsetHeight + 6
                const x = T.MathUtils.clamp(((p.x + 1) * w) / 2, px + 3, w - px - 3)
                const y = T.MathUtils.clamp(((1 - p.y) * h) / 2, py, h - 3)
                let top = y
                const clear = (v) =>
                    placed.every((o) => Math.abs(o.x - x) > px + o.w + 3 || Math.abs(o.y - v) > py)
                // Keep both labels tappable when tall objects are aligned in depth.
                for (let i = 1; i <= 6 && !clear(top); i++) {
                    const dir = i % 2 ? -1 : 1
                    const v = y + dir * Math.ceil(i / 2) * (py + 2)
                    if (v >= py && v <= h - 3) top = v
                }
                pin.style.left = x + 'px'
                pin.style.top = top + 'px'
                placed.push({ x, y: top, w: px, h: py })
            }
        }
        render()
    }
    function sync(s, lab) {
        const changeView = studio !== lab
        studio = lab
        state = s
        const hideRoof = editor.editing()
        destinations = destinationsFor(s.floor)
        spotAnchors = anchorsFor(s.floor)
        environment.sync({ ...state, studio, hideRoof })
        workbook.sync(s.floor)
        quilt.sync(s.floor)
        game.sync(s.floor)
        const next = [
            s.theme,
            s.rug,
            s.plant,
            s.wall,
            s.deskStyle,
            s.tvStyle,
            s.bedStyle,
            s.expansion,
            ...Object.values(s.layout),
            JSON.stringify(s.floor),
            hideRoof,
        ].join('/')
        const rebuild = !studio && next !== appearance
        if (changeView || rebuild || animal !== s.animal || petId !== s.pet) stopRoutine()
        if (rebuild) {
            const old = room
            room = createRoom({ ...s, hideRoof })
            scene.add(room)
            if (old) {
                scene.remove(old)
                dispose(old)
            }
            appearance = next
        }
        if (room) room.visible = !studio
        workbook.root.visible = !studio
        stand.visible = studio
        if (animal !== s.animal) {
            const pos = rig?.root.position.clone() || center
            if (rig) {
                scene.remove(rig.root)
                dispose(rig.root)
            }
            rig = createBuddy(s.animal)
            head = rig.root.getObjectByName('Head')
            rig.root.position.copy(pos)
            scene.add(rig.root)
            animal = s.animal
        }
        dress(rig, s)
        if (petId !== s.pet) {
            if (pet) {
                scene.remove(pet.root)
                dispose(pet.root)
            }
            petId = s.pet
            pet = petId === 'none' ? null : createPet(petId)
            if (pet) scene.add(pet.root)
        }
        // Moving companions use contact shadows. Leave them out of the cached depth map.
        for (const actor of [rig, pet])
            actor?.root.traverse((m) => {
                if (m.isMesh) m.castShadow = false
            })
        if (changeView || rebuild) renderer.shadowMap.needsUpdate = true
        if (changeView) {
            cancel()
            rig.root.position.copy(studio ? new T.Vector3() : center)
            yaw = 0
            zoom = 1
            turn = false
        }
        if (studio) rig.root.position.x = pet ? -0.33 : 0
        else if (state.expansion !== 'terrace' && rig.root.position.z > edges.front) rig.root.position.copy(center)
        if (!studio && !visit && !walk && !routine.current) {
            const p = rig.root.position
            const [x, z] = nearestFree(s.floor, [p.x, p.z])
            // If an edit enclosed the old position, respawn in the connected aisle.
            if (pathTo(s.floor, gate, [x, z]).length) p.copy(goal(x, z))
            else p.copy(goal(...destinations.desk.target))
        }
        if (!routine.current) {
            rig.root.scale.setScalar(studio ? 1 : 1.12)
            rig.root.rotation.y = studio ? yaw : face
        }
        layout()
    }
    function stopRoutine() {
        afterDismount = null
        routine.reset(rig?.root)
    }
    function takeControl(action) {
        if (routine.interrupt(rig.root)) afterDismount = action
        else action()
    }
    function react(action) {
        stopRoutine()
        mood = action
        began = t
        nextIdle = t + 6 + ((idleIndex * 7) % 5)
        render()
    }
    function endVisit() {
        if (!visit) return
        rig.root.position.copy(visit.start)
        rig.root.rotation.y = face
        rig.root.scale.setScalar(1.12)
        visit = null
        delete viewport.dataset.seat
        delete viewport.dataset.phase
        quilt.root.visible = game.root.visible = false
        pov = null
        workbook.root.visible = !studio
        workbook.update(null)
        frameFurniture(room)
        renderer.shadowMap.needsUpdate = true
        labelBox.hidden = false
        mood = 'idle'
        layout()
    }
    function cancel() {
        drag = null
        endVisit()
        walk = null
        onWalking(null)
        react('idle')
    }
    function leave() {
        if (!visit) return
        if (pov) {
            if (!reduced.matches && pov.progress > 0) {
                pov.returning = true
                viewport.dataset.phase = 'returning'
                return
            }
            pov = null
        }
        visit.leaving = true
        if (visit.progress >= 0.75) visit.startAngle = face
        viewport.dataset.phase = 'leaving'
        react('idle')
        if (reduced.matches || !visit.progress) endVisit()
    }
    function finish(skip = true) {
        if (!walk) return
        const { id, onArrival } = walk
        const destination = walk.path.at(-1)
        const p = rig.root.position
        if (p.distanceTo(destination) > 0.001) {
            rig.root.rotation.y = Math.atan2(destination.x - p.x, destination.z - p.z)
        }
        p.copy(destination)
        walk = null
        onWalking(null)
        if (id && !canVisit(id)) {
            react('idle')
            return
        }
        if (activities[id]) {
            visit = startVisit(id, p, rig.root.rotation.y, state.floor)
            if (skip || reduced.matches) visit.progress = 1
            viewport.dataset.seat = id
            viewport.dataset.phase = visit.progress ? 'seated' : 'entering'
            // During a visit, render the actual room and the buddy in one depth buffer.
            // The desktop, seat back and duvet can now pass in front of the character.
            labelBox.hidden = true
            workbook.root.visible = room.visible = true
            renderer.shadowMap.enabled = true
            react('idle')
        } else {
            rig.root.rotation.y = face
            react(id ? 'wave' : 'idle')
        }
        if (onArrival) onArrival(id)
        else if (id) onVisit(id)
    }
    function go(id, point, onArrival) {
        if (studio || garden || pov || editor.editing()) return
        if (id && !canVisit(id)) return
        takeControl(() => walkTo(id, point, onArrival))
    }
    function walkTo(id, point, onArrival) {
        endVisit()
        if (id && walk?.id === id) {
            if (onArrival) walk.onArrival = onArrival
            finish()
            return
        }
        const end = point || goal(...destinations[id].target)
        const origin = rig.root.position
        const points = pathTo(state.floor, [origin.x, origin.z], [end.x, end.z])
        if (!points.length) return
        walk = { id, onArrival, path: points.map(([x, z]) => goal(x, z)) }
        if (reduced.matches) {
            finish()
            return
        }
        onWalking(id)
        react('walk')
    }
    function enterGame(onReady) {
        if (visit?.id !== 'tv' || pov) return
        pov = { progress: 0, onReady, returning: false }
        viewport.dataset.phase = 'zoom'
        if (reduced.matches) {
            pov.progress = 1
            viewport.dataset.phase = 'playing'
            onReady()
        }
    }
    function render(dt = 0) {
        if (!rig) return
        if (garden) return garden.render(renderer, canvas, t, reduced.matches)
        const trip = routine.current
        const seat = visit || trip?.seat
        const action = trip?.mood ?? mood
        if (trip && viewport.dataset.roamPhase !== trip.phase) {
            viewport.dataset.roam = trip.id
            viewport.dataset.roamPhase = trip.phase
        } else if (!trip && viewport.dataset.roam) {
            delete viewport.dataset.roam
            delete viewport.dataset.roamPhase
        }
        // A still pose keeps reactions readable with system animations disabled.
        const time = reduced.matches ? 0.14 : t
        const elapsed = reduced.matches ? 0.26 : trip?.elapsed ?? t - began
        const seated = seat ? placeBuddy(rig.root, seat) : 0
        rig.update(time, action, elapsed, seat?.id, seated, reduced.matches ? null : speechLevel?.())
        if (!studio) head.rotation.x -= 0.34 * (1 - seated)
        const behindCamera = pov && pov.progress > 0.43
        rig.root.visible = shadow.visible = !behindCamera && !editor.editing()
        if (pet) {
            pet.root.visible = !behindCamera && !editor.editing()
            pet.update({
                time,
                dt,
                position: rig.root.position,
                mood: action,
                activity: trip?.phase === 'inspecting' ? trip.id : seat?.id,
                walking: !!walk || trip?.phase === 'walking',
                reduced: reduced.matches,
                preview: studio,
                expansion: state.expansion,
                floor: state.floor,
            })
            if (studio) {
                const reach =
                    mood === 'pet'
                        ? T.MathUtils.smoothstep(elapsed, 0, 0.35) *
                          (1 - T.MathUtils.smoothstep(elapsed, 2, 2.7))
                        : 0
                pet.root.position.set(0.69 - 0.35 * reach, 0.005, 0.15 + reach * 0.326)
                pet.root.rotation.y = -0.28
                pet.root.scale.setScalar(0.95)
            }
        }

        shadow.position.copy(rig.root.position)
        shadow.scale.set(1, 0.76, 1)
        if (seat) {
            const { id, start, progress } = seat
            // A background visit shares the pose and props, never the activity
            // camera, occlusion cuts or interaction controls.
            if (visit) aimCamera(camera, canvas.width / canvas.height, visit)
            const landing = T.MathUtils.smoothstep(progress, 0.42, 0.84)
            const radius = 1 - 0.31 * landing
            shadow.scale.set(radius, radius * 0.76, 1)
            const height = id === 'tv' ? 0.134 : id === 'desk' ? 0.782 : 1.196
            shadow.position.y = progress > 0.42 ? height : start.y
            if (id === 'bed') quilt.update(seated, state.theme, state.bedStyle)
            if (id === 'desk')
                workbook.update(
                    seated >= 0.99 ? rig.root.getObjectByName('Pencil') : null,
                    action === 'celebrate',
                )
            if (visit && frameFurniture(room, progress > 0.56 ? id : null, camera)) {
                renderer.shadowMap.needsUpdate = true
            }
            workbook.root.visible = !visit || progress <= 0.56 || id === 'desk'
            game.root.visible = id === 'tv' && progress > 0.56
            if (game.root.visible) game.update(time, action, elapsed)
        } else {
            quilt.root.visible = game.root.visible = false
            workbook.update(null)
        }
        if (pov) aimAtGame(firstPerson, canvas.width / canvas.height, pov.progress, state.floor)
        environment.update({
            time,
            dt,
            reduced: reduced.matches,
            activity: visit?.progress > 0.56 ? visit.id : null,
            studio,
            camera: pov ? firstPerson : camera,
        })
        renderer.render(scene, pov ? firstPerson : camera)
        positionBubble()
    }
    function frame(now) {
        requestAnimationFrame(frame)
        if (!rig || editor.editing() || document.hidden || (pov?.progress === 1 && !pov.returning)) return
        const moving =
            turn || pov || routine.current || mood !== 'idle' || (visit && (visit.leaving || visit.progress < 1))
        if (now - previous < (moving ? 15 : 32)) return
        const dt = Math.min(0.25, (now - previous) / 1000)
        previous = now
        t += dt
        if (garden) {
            if (!reduced.matches) render(dt)
            return
        }
        if (visit) {
            if (visit.leaving) {
                visit.progress = Math.max(0, visit.progress - dt / 0.68)
                if (!visit.progress) endVisit()
            } else if (visit.progress < 1) {
                visit.progress = Math.min(1, visit.progress + dt / 0.92)
                if (visit.progress === 1 && !pov) viewport.dataset.phase = 'seated'
            } else if (pov) {
                if (pov.returning) {
                    pov.progress = Math.max(0, pov.progress - dt / 0.64)
                    if (!pov.progress) leave()
                } else {
                    pov.progress = Math.min(1, pov.progress + dt / 1.24)
                    if (pov.progress === 1) {
                        render(dt)
                        viewport.dataset.phase = 'playing'
                        pov.onReady()
                        return
                    }
                }
            }
        }
        if (walk) {
            const dest = walk.path[0],
                p = rig.root.position
            const step = dt * 3.45,
                dist = p.distanceTo(dest)
            rig.root.rotation.y = Math.atan2(dest.x - p.x, dest.z - p.z)
            if (dist <= step || reduced.matches) {
                if (walk.path.length === 1) finish(false)
                else p.copy(walk.path.shift())
            } else p.lerp(dest, step / dist)
        } else if (
            mood !== 'idle' &&
            t - began > (['stretch', 'celebrate', 'pet'].includes(mood) ? 2.7 : 2.05)
        ) {
            mood = 'idle'
            if (reduced.matches) render()
        }
        const free = !visit && !walk && !drag && !reduced.matches && !document.querySelector('dialog[open]')
        const { view, panel } = document.body.dataset
        if (free && living && !studio && view === 'room' && panel === 'quests' && mood === 'idle') {
            routine.step(dt, rig.root, { floor: state.floor, destinations, pet: pet?.root, locked })
            if (!routine.current && afterDismount) {
                const resume = afterDismount
                afterDismount = null
                resume()
            }
        } else if (routine.current && !drag) stopRoutine()
        if (free && !routine.current && !visit && !walk) {
            if (studio && t >= nextIdle) {
                const action = gestures[idleIndex++ % gestures.length]
                react(!pet && action === 'pet' ? 'look' : action)
            }
            if (!studio) {
                // Look at the nearest decoration, then face the child again.
                const actor = rig.root
                const target =
                    mood === 'inspect'
                        ? new T.Vector3(...spotAnchors[actor.position.x > 0 ? 'bookshelf' : 'nightstand'])
                        : mood === 'pet' && pet
                          ? pet.root.position
                          : null
                const angle = target
                    ? Math.atan2(target.x - actor.position.x, target.z - actor.position.z) -
                      (mood === 'pet' ? 0.72 : 0)
                    : face
                const delta = angle - actor.rotation.y
                actor.rotation.y += Math.atan2(Math.sin(delta), Math.cos(delta)) * (1 - Math.exp(-dt * 6))
            }
        }
        if (studio && turn && !drag) rig.root.rotation.y = yaw += 0.85 * dt
        if (!reduced.matches || turn || drag) render(dt)
    }
    reduced.addEventListener('change', () => {
        if (reduced.matches) {
            stopRoutine()
            finish()
            if (pov?.returning || visit?.leaving) endVisit()
            if (pov && pov.progress < 1) {
                pov.progress = 1
                pov.onReady()
            }
            if (visit) {
                visit.progress = 1
                viewport.dataset.phase = 'seated'
            }
        }
        render()
    })
    const resize = new ResizeObserver(layout)
    resize.observe(canvas)
    new ResizeObserver(positionBubble).observe(bubble)
    canvas.onpointerdown = (e) => {
        if (garden || visit || editor.editing()) return
        drag = { x: e.clientX, y: e.clientY, yaw }
        canvas.setPointerCapture(e.pointerId)
    }
    canvas.onpointercancel = () => {
        drag = null
    }
    canvas.onpointermove = (e) => {
        if (!drag || !studio) return
        yaw = drag.yaw + (e.clientX - drag.x) * 0.017
        rig.root.rotation.y = yaw
        render()
    }
    canvas.onpointerup = (e) => {
        if (!drag || visit) return
        const moved = Math.hypot(e.clientX - drag.x, e.clientY - drag.y)
        drag = null
        if (moved > 6) return
        if (studio) {
            react('wave')
            return
        }
        const rect = canvas.getBoundingClientRect()
        ray.setFromCamera(
            {
                x: (2 * (e.clientX - rect.left)) / rect.width - 1,
                y: 1 - (2 * (e.clientY - rect.top)) / rect.height,
            },
            camera,
        )
        if (
            ray.intersectObject(rig.root, true).some((hit) => {
                for (let obj = hit.object; obj; obj = obj.parent) if (!obj.visible) return false
                return true
            })
        ) {
            takeControl(() => {
                cancel()
                rig.root.rotation.y = face
                react('wave')
            })
            return
        }
        if (pet && ray.intersectObject(pet.root, true).length) {
            takeControl(() => {
                cancel()
                react('pet')
            })
            return
        }
        const hit = ray.intersectObject(room, true)[0]
        if (!hit) return
        const id = furnitureHit(hit)
        if (destinations[id]) return go(id)
        const { x, z, y } = hit.point
        if (state.expansion === 'terrace' && z > edges.front) {
            if (x < -2.1 && y > 0.22) {
                if (canVisit('garden')) onVisit('garden')
                return
            }
            go(null, goal(T.MathUtils.clamp(x, deck.left, deck.right), T.MathUtils.clamp(z, deck.back, deck.front)))
        } else if (y < 0.2 || id === 'rug') {
            const pos = ray.ray.intersectPlane(plane, new T.Vector3())
            if (pos) go(null, goal(pos.x, Math.min(pos.z, gate[1])))
        }
    }
    requestAnimationFrame(frame)
    return {
        editor,
        positionBubble,
        trackSpeech(readLevel) { speechLevel = readLevel },
        sync,
        living(enabled, homeworkLocked) {
            living = enabled
            locked = homeworkLocked
            if (!living || (locked && routine.current?.id === 'tv')) stopRoutine()
        },
        enterGame,
        garden(model) {
            drag = null
            garden ??= makeGardenScene(rig, dispose)
            garden.sync(model)
            layout()
        },
        carryPollen(event) {
            if (!garden) return
            garden.carry(canvas, event)
            render()
        },
        exitGarden() {
            if (!garden) return
            garden.close()
            garden = null
            renderer.shadowMap.needsUpdate = true
        },
        faceBack(back) {
            yaw = back ? 2.69 : 0
            rig.root.rotation.y = yaw
            render()
        },
        go,
        finish,
        leave,
        react,
        cancel,
        turntable(enabled) {
            turn = enabled
        },
        zoom(amount) {
            zoom = T.MathUtils.clamp(zoom + amount, 0.75, 1.25)
            layout()
        },
        reset() {
            yaw = 0
            rig.root.rotation.y = 0
            zoom = 1
            layout()
        },
    }
}
