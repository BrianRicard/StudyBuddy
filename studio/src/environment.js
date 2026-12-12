import * as T from 'three'
import { anchorsFor, windowView } from './room.js'
import { defaultLayout } from './layout.js'

function option(id, label, trait, price = 0, rarity = 'common') {
    return { id, label, trait, price, rarity }
}

export const upgrades = {
    daylight: [
        option('clock', 'Automatic', 'Local time'),
        option('dawn', 'Sunrise', 'Peach sky'),
        option('day', 'Daytime', 'Bright sunshine'),
        option('dusk', 'Sunset', 'Golden hour'),
        option('night', 'Night', 'Cozy lamplight'),
    ],
    season: [
        option('calendar', 'Automatic', 'Local calendar'),
        option('spring', 'Spring', 'Cherry blossoms'),
        option('summer', 'Summer', 'Green meadows'),
        option('autumn', 'Autumn', 'Golden leaves'),
        option('winter', 'Winter', 'Frosty pines'),
    ],
    weather: [
        option('forecast', 'Automatic', 'Changes every 4 hours'),
        option('clear', 'Clear', 'Drifting clouds'),
        option('rain', 'Rain', 'Soft showers'),
        option('snow', 'Snow', 'Dancing flakes'),
        option('sunshower', 'Rainbow', 'Sparkling mist'),
    ],
    deskStyle: [
        option('oakDesk', 'Oak desk', 'Star chair'),
        option('pandaDesk', 'Panda desk', 'Bamboo drawers', 20, 'rare'),
        option('neonDesk', 'Cyber desk', 'Glowing edges', 50, 'epic'),
    ],
    bedStyle: [
        option('oakBed', 'Oak bed', 'Striped quilt'),
        option('cloudBed', 'Cloud bed', 'Rainbow quilt', 25, 'rare'),
        option('starBed', 'Dream castle', 'Twinkling stars', 65, 'epic'),
    ],
    tvStyle: [
        option('retroTV', 'Retro TV', 'Oak console'),
        option('kittyTV', 'Kitty TV', 'Paw speakers', 30, 'rare'),
        option('orbitTV', 'Orbit TV', 'Rocket speakers', 75, 'epic'),
    ],
    expansion: [
        option('cottage', 'Cozy room', 'Original floor plan'),
        option('terrace', 'Garden deck', 'Extra space for pets', 100, 'legendary'),
    ],
}

// The clock and playful weather work offline. Local calendar dates determine the
// forecast, so returning from a game never rolls new weather for the same hour.
export function resolveEnvironment(state, date = new Date()) {
    const month = date.getMonth()
    const hour = date.getHours()
    const choose = (key, auto) => {
        const value = state[key]
        return upgrades[key].some(({ id }, i) => i > 0 && id === value) ? value : auto
    }
    const season = choose(
        'season',
        ['winter', 'spring', 'summer', 'autumn'][Math.floor(((month + 1) % 12) / 3)],
    )
    const daylight = choose(
        'daylight',
        hour < 5 || hour >= 20 ? 'night' : hour < 8 ? 'dawn' : hour < 17 ? 'day' : 'dusk',
    )
    const day = Date.UTC(date.getFullYear(), month, date.getDate()) / 86400000
    const wet = season === 'winter' ? 'snow' : 'rain'
    const cycle = ['clear', wet, 'sunshower', 'clear', 'sunshower', wet, 'clear', wet, 'sunshower']
    const slot = day * 6 + Math.floor(hour / 4)
    const weather = choose('weather', cycle[slot % cycle.length])
    return { season, daylight, weather }
}

const skyColors = {
    dawn: ['#928de4', '#ffd3b5', '#fff5be'],
    day: ['#4bb9f4', '#bdeeff', '#fbffb7'],
    dusk: ['#7852ca', '#ff90ac', '#ffdc81'],
    night: ['#141445', '#464394', '#ac86d8'],
}
const foliage = {
    spring: ['#82c99e', '#c2e989', '#e6659d', '#ffb3cc'],
    summer: ['#3dabaa', '#a5df7a', '#118a79', '#6ac963'],
    autumn: ['#e58057', '#ffcf64', '#c54945', '#ff9033'],
    winter: ['#94b2e8', '#f1fbff', '#4c78aa', '#e5fbff'],
}

// Draw the landscape on a single small texture. World-space curtains, window
// bars and furnishings naturally occlude the scene as the camera moves.
function drawView(ctx, { daylight, weather, season }, time) {
    const { width, height } = ctx.canvas
    const tau = Math.PI * 2
    const night = daylight === 'night'
    const snowy = weather === 'snow'
    const wet = weather === 'rain' || snowy
    const [top, middle, horizon] = skyColors[daylight]
    const [far, near, bark, leaf] = foliage[season]
    function ellipse(color, x, y, rx, ry = rx, tilt = 0) {
        ctx.fillStyle = color
        ctx.beginPath()
        ctx.ellipse(x, y, rx, ry, tilt, 0, tau)
        ctx.fill()
    }
    const sky = ctx.createLinearGradient(0, 0, 0, 174)
    sky.addColorStop(0, top)
    sky.addColorStop(0.68, middle)
    sky.addColorStop(1, horizon)
    ctx.fillStyle = sky
    ctx.fillRect(0, 0, width, height)

    if (night) {
        for (let i = 0; i < 18; i++) {
            const x = (i * 67 + 34) % width
            const y = (i * 113 + 16) % 149
            const r = 2.8 + 1.9 * Math.sin(1.5 * time + i)
            ellipse('#fff7be', x, y, 1.4, r + 1)
            ellipse('#fff7be', x, y, r, 1.2)
        }
    }
    const sx = daylight === 'dawn' && weather !== 'sunshower' ? 78 : 232
    const sy = daylight === 'dusk' ? 78 : 55
    if (!night) {
        for (let i = 0; i < 10; i++) {
            const a = (tau * i) / 10 + 0.09 * time
            ellipse('#fff285', sx + 38 * Math.sin(a), sy - 38 * Math.cos(a), 2.8, 6, a)
        }
    }
    ellipse('#fff19848', sx, sy, 34)
    ellipse(night ? '#fff4c4' : '#ffd640', sx, sy, 27)
    for (const side of [-1, 1]) {
        ellipse('#623b56', sx + 10 * side, sy, night ? 4 : 2.8, night ? 1.7 : 4.5)
        ellipse('#ff9181', sx + 16 * side, sy + 7, 5, 2.8)
    }
    ctx.strokeStyle = '#623b56'
    ctx.lineWidth = 2.6
    ctx.beginPath()
    ctx.arc(sx, sy + 4, 4, 0, Math.PI)
    ctx.stroke()

    if (weather === 'sunshower') {
        const bands = ['#ff758c', '#ffd36e', '#aff58c', '#68deee', '#a794ff']
        for (const [i, color] of bands.entries()) {
            ctx.strokeStyle = color
            ctx.lineWidth = 9
            ctx.beginPath()
            ctx.arc(63, 172, 111 - i * 8, Math.PI, tau)
            ctx.stroke()
        }
    }
    if (wet) {
        ctx.fillStyle = '#7b8fb957'
        ctx.fillRect(0, 0, width, height)
    }
    ctx.fillStyle = night ? '#a898d075' : wet ? '#e6edff' : '#fffef4'
    for (let i = 0; i < (wet ? 5 : 2); i++) {
        const x = ((i * 163 + time * (4 + i) + 128) % (width + 128)) - 64
        const y = wet ? [25, 94, 107, 12, 98][i] : 89 + 36 * i
        const r = wet ? 23 : 19
        ctx.beginPath()
        for (const side of [-1, 1]) {
            ctx.moveTo(x + side * r, y)
            ctx.ellipse(x + side * r, y, r * 1.4, r * 0.59, 0, 0, tau)
        }
        ctx.moveTo(x, y - r * 0.44)
        ctx.arc(x, y - r * 0.44, r, 0, tau)
        ctx.fill()
    }
    ellipse(far, 218, 218, 131, 78)
    ellipse(far, 28, 183, 101, 46)
    ellipse(near, 90, 225, 153, 63)
    ellipse(near, 289, 220, 114, 47)
    for (const [x, y, r] of [
        [54, 167, 17],
        [112, 181, 21],
        [252, 178, 23],
        [282, 172, 14],
    ]) {
        ctx.fillStyle = '#965f63'
        ctx.fillRect(x - 3, y - r, 6, 2 * r)
        if (season === 'winter') {
            for (let i = 0; i < 2; i++) {
                ctx.fillStyle = i ? leaf : bark
                const base = y - 0.6 * i * r
                ctx.beginPath()
                ctx.moveTo(x, y - 2.45 * r)
                ctx.lineTo(x + r * (1 - i * 0.2), base)
                ctx.lineTo(x - r * (1 - i * 0.2), base)
                ctx.fill()
            }
        } else {
            ellipse(bark, x, y - r, r, r * 1.28)
            ellipse(leaf, x, y - 1.43 * r, r, r)
        }
    }
    if (night) {
        const shade = ctx.createLinearGradient(0, 94, 0, 170)
        shade.addColorStop(0, '#26165600')
        shade.addColorStop(1, '#26165682')
        ctx.fillStyle = shade
        ctx.fillRect(0, 0, width, height)
    }
    // Show drifting petals and maple leaves even when the forecast is clear.
    if (weather !== 'clear' || season === 'spring' || season === 'autumn') {
        const raining = weather === 'rain'
        const speed = raining ? 202 : snowy ? 46 : 26
        for (let i = 0; i < (wet ? 55 : 14); i++) {
            const t = time * (1 + (i % 4) * 0.15)
            const y = ((i * 83 + t * speed) % (height + 20)) - 10
            const x = (i * 119 + 65 - (raining ? 0.26 * y : 12 * Math.sin(i + t))) % width
            if (snowy) ellipse('#ffffff', x, y, 1.6 + (i % 3))
            else if (raining) ellipse('#deffffbd', x, y, 1.3, 8, 0.26)
            else ellipse(weather === 'sunshower' ? '#fffacd' : leaf, x, y, 4.6, 2.8, i + t)
        }
    }
}

// The main light stays in place so the renderer can keep its shadow map.
// The little fill lamp follows the child's choice of tabletop.
const lighting = {
    dawn: [0xffedfa, 0xfab2d4, 0xffdcaf, 0xffbbd0, 2.0, 1.92, 0.84, 0.85],
    day: [0xfffaff, 0xffd6d3, 0xfff3da, 0xe6e5ff, 1.83, 2.04, 0.6, 0],
    dusk: [0xfbd3e6, 0xeaabd7, 0xffc185, 0xff627f, 1.92, 1.88, 0.8, 1.35],
    night: [0xc1c9ff, 0xc398dd, 0xb9c7ff, 0xbe9bff, 1.7, 1.65, 0.84, 2.75],
}
const overcast = new T.Color(0xc6d9ff)

// A soft projection of the four panes costs one quad. Keep it just above
// the boards so the rug, furniture and walking companions interrupt it.
function windowLight() {
    const size = 64
    const rgba = new Uint8Array(size * size * 4).fill(255)
    const fade = (n) => T.MathUtils.smoothstep(Math.min(n, size - n, Math.abs(n - size / 2)), 0, 6)
    for (let y = 0; y < size; y++)
        for (let x = 0; x < size; x++) rgba[(y * size + x) * 4 + 3] = 255 * fade(x + 0.5) * fade(y + 0.5)
    const map = new T.DataTexture(rgba, size, size)
    map.minFilter = map.magFilter = T.LinearFilter
    map.needsUpdate = true
    const geometry = new T.PlaneGeometry(2.5, 1.88)
    geometry.applyMatrix4(new T.Matrix4().makeShear(0, 0, -0.69, 0, 0, 0))
    const material = new T.MeshBasicMaterial({
        map,
        blending: T.AdditiveBlending,
        transparent: true,
        depthWrite: false,
    })
    const patch = new T.Mesh(geometry, material)
    patch.rotation.x = -Math.PI / 2
    patch.position.set(1.18, 0.043, -1.17)
    return patch
}

export function createEnvironment({ scene, hemi, key, fill, canvas = document.createElement('canvas') }) {
    canvas.width = 320
    canvas.height = 224
    const ctx = canvas.getContext('2d', { alpha: false })
    const sky = new T.CanvasTexture(canvas)
    sky.colorSpace = T.SRGBColorSpace
    sky.generateMipmaps = false
    sky.minFilter = T.LinearFilter
    const pane = new T.Mesh(
        new T.PlaneGeometry(windowView.width, windowView.height),
        new T.MeshBasicMaterial({ map: sky }),
    )
    pane.position.set(windowView.x, windowView.y, windowView.z)
    const lamp = new T.PointLight(0xffb257, 0, 4.6)
    const patch = windowLight()
    scene.add(pane, lamp, patch)
    let state = {}
    let profile
    let nextCheck = 0
    let lastFrame = -1
    let lampPower = 0
    let hasLamp = false
    let brightness = 0
    function refresh() {
        const now = new Date()
        nextCheck = (Math.floor(+now / 60000) + 1) * 60000
        // Paint and outfit swatches share neutral lighting. A dragged lamp
        // should not leave a pool of light behind at its previous position.
        const next =
            state.studio || state.hideRoof
                ? { daylight: 'day', weather: 'clear' }
                : resolveEnvironment(state, now)
        if (profile && Object.keys(next).every((key) => next[key] === profile[key])) return
        profile = next
        lastFrame = -1
        const { daylight, weather } = profile
        const [sky, ground, sun, bounce, ambient, direct, rim, power] = lighting[daylight]
        const clouds = weather === 'rain' ? 0.36 : weather === 'snow' ? 0.2 : 0
        hemi.color.set(sky)
        hemi.groundColor.set(ground)
        key.color.set(sun).lerp(overcast, clouds)
        fill.color.set(bounce)
        hemi.intensity = ambient + clouds * 0.5
        key.intensity = direct * (1 - clouds)
        fill.intensity = rim
        lampPower = hasLamp ? power + clouds * 2 : 0
        lamp.intensity = lampPower
        patch.material.color.copy(key.color)
        brightness = (daylight === 'night' ? 0.086 : 0.163) * (1 - clouds * 2)
    }
    return {
        sync(s) {
            state = s
            pane.visible = patch.visible = !s.studio && !s.hideRoof
            profile = null
            const anchors = anchorsFor(s.floor)
            const layout = s.layout ?? defaultLayout
            const spots = Object.keys(anchors)
            const spot =
                spots.find((name) => layout[name] === 'lamp') ??
                spots.find((name) => layout[name] === 'mini_egg')
            hasLamp = Boolean(spot)
            if (spot) {
                const [x, y, z] = anchors[spot]
                lamp.position.set(x, y - 0.42, z + 0.18)
            }
            refresh()
        },
        update({ time, reduced, camera }) {
            if (state.studio || state.hideRoof) return
            pane.visible = !camera || camera.matrixWorld.elements[10] >= 0
            if (Date.now() >= nextCheck) refresh()
            const t = reduced ? 0 : time
            lamp.intensity = lampPower * (1 + 0.045 * Math.sin(1.7 * t))
            patch.material.opacity = brightness * (1 + 0.16 * Math.sin(t * 0.48))
            if (!pane.visible) return
            const frame = Math.floor(t * 12)
            if (frame === lastFrame) return
            lastFrame = frame
            drawView(ctx, profile, t)
            sky.needsUpdate = true
        },
    }
}
