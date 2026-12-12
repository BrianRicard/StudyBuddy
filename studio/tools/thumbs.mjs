import { mkdir, writeFile } from 'node:fs/promises'
import { chromium } from 'playwright-core'
import { createServer } from 'vite'

// Render only at authoring time. The catalogue loads with zero extra WebGL contexts.
const vite = await createServer({
    server: { host: '127.0.0.1', port: 0, hmr: false, watch: null },
    appType: 'custom',
})
vite.middlewares.use((req, res) => {
    res.setHeader('Content-Type', 'text/html')
    res.end('<body></body>')
})
await vite.listen()
const browser = await chromium.launch({
    executablePath: process.env.CHROMIUM_PATH || '/usr/bin/chromium',
    args: ['--enable-unsafe-swiftshader', '--use-angle=swiftshader'],
})
try {
    const page = await browser.newPage()
    await page.goto(vite.resolvedUrls.local[0])
    const files = await page.evaluate(async () => {
        const { createBuddy, avatars } = await import('/src/buddy.js')
        const { dress, wardrobe } = await import('/src/wardrobe.js')
        const { pets, createPet } = await import('/src/pets.js')
        const T = await import('/node_modules/three/build/three.module.js')
        const renderer = new T.WebGLRenderer({ alpha: true, antialias: true })
        renderer.setSize(176, 160)
        const scene = new T.Scene(),
            camera = new T.OrthographicCamera(-1.1, 1.1, 1, -1, 0.1, 20)
        const images = {}
        for (const [key, items] of Object.entries({ animal: avatars, pet: pets, ...wardrobe })) {
            for (const item of items) {
                if (item.id === 'none') continue
                const species = key === 'animal' ? item.id : item.animals?.[0] || 'bunny'
                const rig = key === 'pet' ? createPet(item.id) : createBuddy(species)
                const { root } = rig
                scene.add(root)
                if (key === 'pet') rig.update({ time: 1.31, preview: true })
                else {
                    dress(rig, { animal: species, [key]: item.id })
                    rig.update(0.25, 'idle', 0.25)
                    if (key !== 'animal')
                        root.traverse((node) => {
                            if (!node.isMesh) return
                            let owner = node.parent
                            while (owner !== root && !owner.name.startsWith(item.id)) owner = owner.parent
                            node.visible = owner !== root
                        })
                }
                root.rotation.order = 'YXZ'
                root.rotation.y = key === 'backpack' ? 2.84 : key === 'shoes' ? -0.42 : -0.14
                root.updateMatrixWorld(true)
                camera.position.set(0, ['hat', 'shoes'].includes(key) ? 3.7 : 1.55, 10)
                camera.lookAt(0, 0, 0)
                camera.updateMatrixWorld()
                const box = new T.Box3()
                root.traverseVisible((node) => {
                    if (!node.geometry) return
                    const point = new T.Vector3()
                    const m = camera.matrixWorldInverse.clone().multiply(node.matrixWorld)
                    const vertices = node.geometry.attributes.position
                    for (let i = 0; i < vertices.count; i++)
                        box.expandByPoint(point.fromBufferAttribute(vertices, i).applyMatrix4(m))
                })
                if (box.isEmpty()) throw Error('No mesh for ' + key + ' / ' + item.id)
                const size = box.getSize(new T.Vector3()),
                    center = box.getCenter(new T.Vector3())
                const span = Math.max(size.x / 1.1, size.y) * 0.54
                Object.assign(camera, {
                    left: center.x - 1.1 * span,
                    right: center.x + 1.1 * span,
                    top: center.y + span,
                    bottom: center.y - span,
                })
                camera.updateProjectionMatrix()
                renderer.render(scene, camera)
                images[item.id] = renderer.domElement.toDataURL('image/webp', 0.91).split(',')[1]
                scene.remove(root)
                root.traverse((node) => {
                    node.geometry?.dispose()
                    node.material?.dispose()
                })
            }
        }
        return images
    })
    await mkdir('src/thumbs', { recursive: true })
    for (const [id, data] of Object.entries(files))
        await writeFile('src/thumbs/' + id + '.webp', Buffer.from(data, 'base64'))
    console.log('Rendered', Object.keys(files).length, 'catalogue pictures')
} finally {
    await browser.close()
    await vite.close()
}
