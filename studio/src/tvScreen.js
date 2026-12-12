import * as T from 'three'
import { transformPoint, yaw } from './floor.js'

export const screenAnchor = [2.7, 1.646, -2.846]

const width = 132
const height = 69
const fps = 24
const ink = '#372556'
const shades = {
    X: ink,
    o: '#fff6dc',
    s: '#dbbdf6',
    p: '#ff8998',
    r: '#ff4369',
    a: '#ffae29',
    y: '#ffeb66',
    w: '#ffffff',
    c: '#49f5e2',
    b: '#44abb7',
}

// Small, original pixel tiles. Cache their canvases so the animation only blits sprites.
function tile(rows) {
    const canvas = document.createElement('canvas')
    canvas.width = Math.max(...rows.map((row) => row.length))
    canvas.height = rows.length
    const g = canvas.getContext('2d')
    rows.forEach((row, y) => {
        for (let x = 0; x < row.length; x++) {
            if (row[x] === '.') continue
            g.fillStyle = shades[row[x]]
            g.fillRect(x, y, 1, 1)
        }
    })
    return canvas
}

function artwork() {
    return {
        bunny: tile([
            '..XXX...XXX.....',
            '.XoooX.XoooX....',
            '.XopoX.XopoX....',
            '.XopoX.XopoX....',
            '..XopoXXopoX....',
            '..XooooooooXX...',
            '.XoooooooooooX..',
            '.XoooXXoooXXoX..',
            'XooooXXoooXXoX..',
            'XooppwooXooppX..',
            '.XsooooXXXoooX..',
            '..XsssooooooX...',
            '.XXXXcccccXX....',
            'XooXccbyyyX.....',
            'XosXbbbyayXX....',
            '.XXossoooooX....',
            '...XXXXXXXX.....',
        ]),
        star: tile([
            '.....X.....',
            '....XyX....',
            '....XyX....',
            'XXXXyyyXXXX',
            'XywwyyyyyyX',
            '.XyyyyyyaX.',
            '..XyyyyaX..',
            '..XyyayaX..',
            '.XyyXXXyaX.',
            '.XaX...XaX.',
            '.XX.....XX.',
        ]),
        moon: tile([
            '...XXXXX...',
            '..XwwwX....',
            '.XwwwX.....',
            'XwwwX......',
            'XwwwX......',
            'XwwwsX...XX',
            'XwwwwsXXXsX',
            '.XwwwwwwsX.',
            '.XsswwwssX.',
            '..XXsssXX..',
            '....XXX....',
        ]),
        heart: tile(['.XX.XX.', 'XrrXrrX', 'XwrrrrX', 'XrrrrrX', '.XrrrX.', '..XrX..', '...X...']),
        question: tile([
            '.wwwww.',
            'ww...ww',
            '.....ww',
            '....ww.',
            '...ww..',
            '...w...',
            '.......',
            '...w...',
        ]),
        cloud: tile([
            '......ooooo.....',
            '....oooooooo....',
            '...ooooowwwwooo.',
            '.ooooowwwwwwwwoo',
            'oowwwwwwwwwwwwwo',
            '.ssssssssssssss.',
        ]),
    }
}

export function createTVScreen() {
    const canvas = document.createElement('canvas')
    canvas.width = width
    canvas.height = height
    const g = canvas.getContext('2d')
    g.imageSmoothingEnabled = false
    g.beginPath()
    g.roundRect(0, 0, width, height, 4)
    g.clip()
    const texture = new T.CanvasTexture(canvas)
    texture.colorSpace = T.SRGBColorSpace
    texture.magFilter = texture.minFilter = T.NearestFilter
    texture.generateMipmaps = false
    const material = new T.MeshBasicMaterial({ map: texture, toneMapped: false, alphaTest: 0.5 })
    material.addEventListener('dispose', () => texture.dispose())
    const root = new T.Mesh(new T.PlaneGeometry(2, 1.044), material)
    root.name = 'Pattern Play'
    function sync(floor) {
        root.position.fromArray(transformPoint(floor, 'tv', screenAnchor))
        root.rotation.y = yaw(floor, 'tv')
    }
    sync()
    const art = artwork()
    const rect = (x, y, w, h, color) => {
        g.fillStyle = color
        g.fillRect(Math.round(x), Math.round(y), w, h)
    }
    const sky = g.createLinearGradient(0, 13, 0, 58)
    sky.addColorStop(0, '#6664e5')
    sky.addColorStop(0.6, '#ea99cf')
    sky.addColorStop(1, '#ffce8d')

    function landscape(t) {
        rect(0, 0, width, height, sky)
        for (let i = 0; i < 9; i++) {
            const x = 2 + ((i * 37 + Math.floor(t * 2)) % 126)
            const y = 17 + ((i * 13) % 20)
            rect(x, y, 1, 1, '#fff4e5')
            if (Math.sin(t * 4 + i) > 0.45) {
                rect(x - 1, y, 3, 1, '#fff4e5')
                rect(x, y - 1, 1, 3, '#fff4e5')
            }
        }
        // Layered scrolling clouds and violet foothills.
        for (let i = 0; i < 4; i++) {
            const x = width - ((i * 41 + Math.floor(t * 6) + 7) % 164)
            g.drawImage(art.cloud, x, 21 + ((i * 11) % 17), 24, 9)
        }
        for (let i = 0; i < 6; i++) {
            const x = width - ((i * 30 + Math.floor(t * 13)) % 180)
            const y = 43 + ((i * 7) % 9)
            rect(x, y + 6, 38, 16, '#7d63bc')
            rect(x + 4, y + 3, 30, 11, '#7d63bc')
            rect(x + 9, y, 20, 11, '#7d63bc')
            rect(x + 10, y, 15, 2, '#bc86d6')
        }
    }

    function platform(x, y, blocks) {
        const w = blocks * 12
        rect(x, y, w, 12, ink)
        rect(x + 1, y + 1, w - 2, 3, '#6afdd4')
        rect(x + 1, y + 3, w - 2, 2, '#16b7ae')
        for (let i = 0; i < blocks; i++) {
            const left = x + i * 12
            rect(left + 1, y + 6, 10, 5, '#a56695')
            rect(left + 2, y + 6, 5, 2, '#ed92a9')
            rect(left + 7, y + 4, 3, 3, '#16b7ae')
            rect(left + 2, y + 1, 4, 1, '#d7ffdc')
        }
    }

    function score(won, thinking) {
        rect(0, 0, width, 14, ink)
        rect(0, 14, width, 1, '#ffcb91')
        for (let i = 0; i < 3; i++) g.drawImage(art.heart, 4 + i * 8, 4)
        rect(30, 3, 1, 8, '#986ec2')
        for (let i = 0; i < 7; i++) g.drawImage(i % 3 === 0 ? art.moon : art.star, 34 + 12 * i, 1)
        if (won) g.drawImage(art.star, 118, 1)
        else {
            rect(118, 1, 11, 11, thinking ? '#de6083' : '#6f5aaa')
            g.drawImage(art.question, 120, 3)
        }
    }

    let lastFrame = -1
    let lastMood = ''
    let lastReaction = -1
    function update(seconds, mood, elapsedSeconds) {
        const frame = Math.floor(seconds * fps)
        const reaction = Math.floor(elapsedSeconds * fps)
        // One texture upload per game frame. A fresh press can restart a jump immediately.
        if (frame === lastFrame && mood === lastMood && reaction >= lastReaction) return
        lastFrame = frame
        lastMood = mood
        lastReaction = reaction
        const t = frame / fps
        const dt = reaction / fps
        const won = mood === 'celebrate'
        const thinking = mood === 'think'
        landscape(t)
        const scroll = Math.floor(t * 36)
        platform(-(scroll % 12), 57, 13)
        const hero = 33
        const distance = ((scroll + 10) % 96) - 48
        const autoJump = Math.max(0, 1 - (distance / 27) ** 2)
        const manual = mood === 'wave' && dt < 0.55 ? 4 * (dt / 0.55) * (1 - dt / 0.55) : 0
        const dance = won ? Math.abs(Math.sin(8 * dt)) : 0
        const lift = Math.round(Math.max(13 * autoJump + manual * (22 - 13 * autoJump), 21 * dance))
        const feet = 57 - lift
        for (let x = hero - distance; x < width + 12; x += 96) {
            platform(x - 12, 49, 2)
            if (x > hero + 5) {
                g.drawImage(art.star, x - 5, 25 + Math.round(1.5 * Math.sin(t * 5)))
            } else if (x > hero - 10) {
                for (let i = -1; i <= 1; i += 2) {
                    rect(hero + i * (hero - x + 6), 20 + Math.abs(hero - x), 3, 3, '#ffef84')
                }
            }
        }

        const stride = lift || Math.floor(t * 8) % 2
        const back = hero - (stride ? 6 : 4)
        const front = hero + (stride ? 2 : 0)
        rect(back, feet - 4, 5, 4, ink)
        rect(back + 1, feet - 3, 3, 2, '#fff6dc')
        rect(front, feet - 4, 5, 4, ink)
        rect(front + 1, feet - 3, 3, 2, '#fff6dc')
        g.drawImage(art.bunny, hero - 8, feet - 19 + (stride ? 0 : 1))
        if (!lift) rect(hero - 11 - (scroll % 5), 55 - (scroll % 3), 3, 2, '#fff6dc')
        if (thinking) {
            rect(hero + 9, feet - 17, 13, 13, ink)
            rect(hero + 8, feet - 6, 3, 3, ink)
            g.drawImage(art.question, hero + 12, feet - 15)
        }
        if (won) {
            for (let i = 0; i < 20; i++) {
                const x = (i * 41 + 4 * Math.sin(i + 6 * dt)) % width
                const y = 15 + ((dt * 33 + i * 27) % 42)
                rect(x, y, 2, 3, ['#ffec65', '#58ffe6', '#ff496c', '#fff6dc'][i % 4])
            }
            g.drawImage(art.heart, hero + 10, feet - 16)
        }
        score(won, thinking)
        texture.needsUpdate = true
    }
    update(0, 'idle', 0)
    return { root, update, sync }
}
