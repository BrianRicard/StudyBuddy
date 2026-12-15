import * as T from 'three'
import { createBuddy } from '../src/buddy.js'
import { mouthOpening } from '../src/voiceMotion.js'

// Frames include the headphones and space for the tallest pose in each take.
const framing = {
    cat: { height: 1.8, width: 1.84, tempo: 1.08 },
    dog: { height: 1.98, width: 1.61, tempo: 1.18 },
    owl: { height: 1.88, width: 1.86, tempo: 0.88 },
    axolotl: { height: 1.82, width: 2.26, tempo: 1.06 },
    hero_gecko: { height: 1.81, width: 1.76, tempo: 1.19 },
    thunder_ram: { height: 1.87, width: 1.97, tempo: 0.98 },
    royal_unicorn: { height: 2.14, width: 1.65, tempo: 0.95 },
    moon_wolf: { height: 2.14, width: 1.68, tempo: 0.91 },
    crystal_dragon: { height: 2.1, width: 1.89, tempo: 1.09 },
    bunny: { height: 2.2, width: 1.56, tempo: 1.04 },
    fox: { height: 1.97, width: 1.82, tempo: 1.1 },
    panda: { height: 1.93, width: 1.86, tempo: 0.82 },
}
const reactions = { retry: 'think', celebrate: 'cheer', wave: 'wave' }

function groundShadow() {
    const stamp = document.createElement('canvas')
    stamp.width = stamp.height = 128
    const ctx = stamp.getContext('2d')
    const gradient = ctx.createRadialGradient(64, 64, 0, 64, 64, 64)
    gradient.addColorStop(0, 'rgba(75, 41, 78, .48)')
    gradient.addColorStop(0.44, 'rgba(80, 48, 88, .26)')
    gradient.addColorStop(1, 'rgba(87, 51, 86, 0)')
    ctx.fillStyle = gradient
    ctx.fillRect(0, 0, 128, 128)
    const map = new T.CanvasTexture(stamp)
    map.colorSpace = T.SRGBColorSpace
    const shadow = new T.Mesh(
        new T.PlaneGeometry(1.56, 1.28),
        new T.MeshBasicMaterial({ map, transparent: true, depthWrite: false }),
    )
    shadow.rotation.x = -Math.PI / 2
    shadow.position.set(0.035, -0.004, 0)
    return shadow
}

export function createBuddyStage(canvas) {
    // The Clubhouse rigs already include their own cel lighting in view space.
    const renderer = new T.WebGLRenderer({ canvas, alpha: true, antialias: true })
    const scene = new T.Scene()
    const shadow = groundShadow()
    scene.add(shadow)
    const camera = new T.OrthographicCamera(-1, 1, 1, -1, 0.1, 20)
    camera.position.set(0, 1.65, 10)
    camera.lookAt(0, 0, 0)
    const reduced = matchMedia('(prefers-reduced-motion: reduce)')
    let rig, profile, head, pose, audio, track
    let action, started = 0, animation, previous = 0, time = 0.14, book = 0

    function draw(now) {
        if (!rig) return
        const still = reduced.matches
        const dt = Math.min((now - previous) / 1000, 0.1)
        previous = now
        const playing = audio && !audio.paused && !audio.ended
        const opening = playing && track && !still ? mouthOpening(track, audio.currentTime) : null
        const elapsed = (now - started) / 1000
        if (!still) time += dt * profile.tempo
        if (elapsed >= 2 && !playing) action = null
        const reading = action === 'reading'
        // Ease both hands onto the existing book grips and back out of the pose.
        book = still ? Number(reading) : T.MathUtils.clamp(book + (reading ? 1 : -1) * dt * 3, 0, 1)
        const seated = T.MathUtils.smoothstep(book, 0, 1)
        rig.update(time, reactions[action] || 'idle', still ? 0.3 : elapsed, 'bed', seated, opening)
        head.rotation.x -= 0.08 + seated * 0.06
        rig.root.rotation.y = 0.22 + 0.035 * Math.sin(time * 1.42)
        shadow.material.opacity = 1 - pose.position.y * 3
        shadow.position.z = seated * 0.14
        renderer.render(scene, camera)
    }

    function frame(now) {
        if (now - previous >= 1000 / (audio || action ? 40 : 24)) draw(now)
        animation = requestAnimationFrame(frame)
    }

    function resume() {
        cancelAnimationFrame(animation)
        if (document.hidden || !rig || !canvas.clientWidth || !canvas.clientHeight) return
        draw(performance.now())
        if (!reduced.matches) animation = requestAnimationFrame(frame)
    }

    function resize() {
        const w = canvas.clientWidth, h = canvas.clientHeight
        if (rig && w && h) {
            renderer.setPixelRatio(Math.min(devicePixelRatio, 2))
            renderer.setSize(w, h, false)
            const { width, height } = profile
            const span = Math.max(height, width * h / w)
            camera.left = -span * w / h / 2
            camera.right = -camera.left
            // Keep the feet at 91% of the full frame, centering narrow crops.
            camera.bottom = height * 0.41 - span * 0.5
            camera.top = camera.bottom + span
            camera.updateProjectionMatrix()
        }
        resume()
    }

    function releaseBuddy() {
        if (!rig) return
        scene.remove(rig.root)
        const materials = new Set()
        rig.root.traverse(node => {
            if (!node.isMesh) return
            node.geometry.dispose()
            materials.add(node.material)
        })
        for (const material of materials) material.dispose()
        rig = head = pose = profile = null
        audio = track = action = null
    }

    function stop() {
        audio = track = action = null
        resume()
    }

    const observer = new ResizeObserver(resize)
    observer.observe(canvas)
    reduced.addEventListener('change', resume)
    document.addEventListener('visibilitychange', resume)
    canvas.addEventListener('webglcontextrestored', resume)

    return {
        setBuddy(id) {
            if (!Object.hasOwn(framing, id) || profile === framing[id]) return
            releaseBuddy()
            profile = framing[id]
            rig = createBuddy(id)
            rig.setHat('headphones')
            head = rig.root.getObjectByName('Head')
            pose = rig.root.getObjectByName('Pose')
            scene.add(rig.root)
            book = 0
            resize()
        },
        react(next) {
            action = next
            started = performance.now()
            resume()
        },
        speak(element, levels) {
            audio = element
            track = levels
            resume()
        },
        stop,
        dispose() {
            observer.disconnect()
            document.removeEventListener('visibilitychange', resume)
            reduced.removeEventListener('change', resume)
            canvas.removeEventListener('webglcontextrestored', resume)
            cancelAnimationFrame(animation)
            releaseBuddy()
            shadow.geometry.dispose()
            shadow.material.map.dispose()
            shadow.material.dispose()
            renderer.dispose()
        },
    }
}
