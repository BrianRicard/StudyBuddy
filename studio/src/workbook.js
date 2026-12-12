import * as T from 'three'
import { transformPoint, yaw } from './floor.js'

// The two paper surfaces match the slight fold of the open notebook on the desk.
// Project the moving pencil tip onto the near page so the ink follows the paw.
export function createWorkbook() {
    const root = new T.Group()
    function sync(floor) {
        root.position.fromArray(transformPoint(floor, 'desk', [-0.52, 1.29, -2.52]))
        root.rotation.y = yaw(floor, 'desk')
    }
    sync()
    const pageWidth = 0.455,
        pageHeight = 0.578
    const width = 176,
        height = 224
    function page(side) {
        const canvas = document.createElement('canvas')
        canvas.width = width
        canvas.height = height
        const texture = new T.CanvasTexture(canvas)
        texture.colorSpace = T.SRGBColorSpace
        texture.anisotropy = 4
        const material = new T.MeshBasicMaterial({ map: texture })
        material.addEventListener('dispose', () => texture.dispose())
        const geometry = new T.PlaneGeometry(pageWidth, pageHeight)
        const mesh = new T.Mesh(geometry, material)
        mesh.rotation.set(-Math.PI / 2, 0, -0.045 * side, 'ZXY')
        mesh.position.x = 0.246 * side
        root.add(mesh)
        const ctx = canvas.getContext('2d')
        ctx.lineCap = 'round'
        function clear() {
            ctx.fillStyle = '#fff5df'
            ctx.fillRect(0, 0, width, height)
            ctx.fillStyle = '#c3cfdd'
            for (let i = 0; i < 5; i++) ctx.fillRect(7, 58 + i * 37, width - 14, 3)
            texture.needsUpdate = true
        }
        clear()
        return { ctx, mesh, clear, texture }
    }
    const { ctx } = page(-1)
    ctx.fillStyle = '#48427d'
    ctx.font = 'bold 45px sans-serif'
    ctx.textAlign = 'center'
    ctx.fillText('8 + 5', width / 2, 48)
    for (let i = 0; i < 13; i++) {
        const n = i < 8 ? i : i - 8
        const x = 27 + (n % 4) * 40
        const y = (i < 8 ? 80 : 154) + Math.floor(n / 4) * 37
        ctx.fillStyle = i < 8 ? '#ee606f' : '#7260ca'
        ctx.beginPath()
        ctx.arc(x, y, 13, 0, Math.PI * 2)
        ctx.fill()
        ctx.fillStyle = '#4b9b75'
        ctx.fillRect(x - 3, y - 16, 12, 6)
    }
    const right = page(1)
    const pen = right.ctx
    pen.strokeStyle = '#55449c'
    pen.lineWidth = 5
    const point = new T.Vector3()
    let last = null,
        solved = false,
        dirty = false
    function update(pencil, correct) {
        if (!pencil || !pencil.visible) {
            if (dirty || solved) right.clear()
            dirty = false
            last = null
            solved = false
            return
        }
        if (correct && !solved) {
            solved = true
            pen.fillStyle = '#10836a'
            pen.font = 'bold 56px sans-serif'
            pen.fillText('13', 50, 91)
            right.texture.needsUpdate = true
        }
        if (solved) return
        pencil.getWorldPosition(point)
        // Project into the actual tilted sheet, including the desk's rotation.
        // In page space +Y points up the page and +Z measures the pencil lift.
        right.mesh.worldToLocal(point)
        const x = (0.5 + point.x / pageWidth) * width
        const y = (0.5 - point.y / pageHeight) * height
        if (point.z > 0.016 || y >= height || y <= 0 || x >= width || x <= 0) {
            last = null
            return
        }
        if (!last && dirty) {
            right.clear()
            dirty = false
        } else if (last && (last.x !== x || last.y !== y)) {
            pen.beginPath()
            pen.moveTo(last.x, last.y)
            pen.lineTo(x, y)
            pen.stroke()
            dirty = true
            right.texture.needsUpdate = true
        }
        last = { x, y }
    }
    return { root, update, sync }
}
