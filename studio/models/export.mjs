// Run with Node after installing studio dependencies. No browser is needed.
import * as T from 'three'
import { GLTFExporter } from 'three/addons/exporters/GLTFExporter.js'
import { writeFile } from 'node:fs/promises'
import { createBuddy } from '../src/buddy.js'

// GLTFExporter's untextured binary path only needs this FileReader operation.
globalThis.FileReader ??= class {
    async readAsArrayBuffer(blob) {
        this.result = await blob.arrayBuffer()
        this.onloadend()
    }
}

function clip(buddy, joints, mood) {
    const walking = mood === 'walk'
    const duration = walking ? (Math.PI * 4) / 11 : mood === 'idle' ? 3.77 : 2
    const frames = Math.round(30 * duration)
    const times = Array.from({ length: frames + 1 }, (_, f) => (duration * f) / frames)
    const tracks = []
    const samples = joints.map(() => ({ position: [], quaternion: [], scale: [] }))
    times.forEach((t) => {
        buddy.update(t, mood, t)
        joints.forEach((node, i) => {
            const sample = samples[i]
            sample.position.push(...node.position.toArray())
            sample.quaternion.push(...node.quaternion.toArray())
            sample.scale.push(...(node.visible ? node.scale.toArray() : [0.0001, 0.0001, 0.0001]))
        })
    })
    for (const [i, joint] of joints.entries()) {
        for (const [key, values] of Object.entries(samples[i])) {
            const quaternion = key === 'quaternion'
            const stride = quaternion ? 4 : 3
            if (values.every((v, n) => v === values[n % stride])) continue
            // Close locomotion loops by blending the last few keys to the initial pose.
            if (walking || mood === 'idle') {
                for (let j = 0; j < stride; j++) {
                    for (let k = 0; k < 6; k++) {
                        const index = (frames - k) * stride + j
                        values[index] = T.MathUtils.lerp(values[j], values[index], k / 6)
                    }
                }
            }
            const Track = quaternion ? T.QuaternionKeyframeTrack : T.VectorKeyframeTrack
            const track = new Track(joint.name + '.' + key, times, values)
            if (quaternion) {
                const q = new T.Quaternion()
                for (let f = 0; f <= frames; f++)
                    q.fromArray(track.values, f * 4)
                        .normalize()
                        .toArray(track.values, f * 4)
            }
            tracks.push(track.optimize())
        }
    }
    return new T.AnimationClip(mood, duration, tracks)
}

for (const animal of ['bunny', 'fox']) {
    const buddy = createBuddy(animal)
    const joints = []
    buddy.root.traverse((node) => {
        if (node.isGroup) joints.push(node)
    })
    const animations = ['idle', 'walk', 'wave', 'think', 'happy', 'celebrate'].map((m) =>
        clip(buddy, joints, m),
    )
    buddy.update()
    // glTF has no core visibility track. Keep interchangeable accessories
    // and alternate expressions at their joints, scaled down inside the head.
    joints.filter((node) => !node.visible).forEach((node) => node.scale.setScalar(0.0001))
    const file = await new GLTFExporter().parseAsync(buddy.root, {
        binary: true,
        onlyVisible: false,
        animations,
    })
    await writeFile(new URL(animal + '.glb', import.meta.url), new Uint8Array(file))
    console.log(animal, file.byteLength, 'bytes')
}
