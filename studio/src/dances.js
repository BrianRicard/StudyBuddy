import { MathUtils } from 'three'

const { sin, cos, PI, abs } = Math
const { smoothstep } = MathUtils
const hop = (e, start, end) => {
    const u = MathUtils.clamp((e - start) / (end - start), 0, 1)
    return 4 * u * (1 - u)
}

// Two-second routines in the buddy's own frame. Offsets are layered onto
// the base expression so that walking, turning, and sitting can resume cleanly.
const routines = {
    bunny(e) {
        const rise = abs(sin(2 * PI * e))
        return {
            lift: 0.19 * rise,
            stretch: rise * 0.11 - 0.052,
            ears: -0.36 * sin(4 * PI * e),
            tilt: 0.11 * sin(2 * PI * e),
        }
    },
    fox(e) {
        const turn = smoothstep(e, 0.36, 1.18)
        return {
            lift: 0.197 * abs(sin(1.65 * PI * e)),
            yaw: 2 * PI * (turn === 1 ? 0 : turn),
            wag: 0.22 * sin(e * 13),
        }
    },
    cat(e) {
        const shuffle = sin(3 * PI * e)
        return {
            slide: 0.156 * shuffle,
            tilt: -0.11 * shuffle,
            kick: 0.73 * cos(3 * PI * e),
            reach: 0.69 * shuffle,
            lift: 0.042 * abs(shuffle),
        }
    },
    panda(e) {
        const sway = sin(2 * PI * e)
        return {
            tilt: -0.26 * sway,
            nod: 0.139 * abs(sway),
            reach: -0.763 * sway,
            arms: -0.426,
            stretch: 0.038 * cos(4 * PI * e),
        }
    },
    dog(e) {
        const shake = sin(5 * PI * e)
        return {
            yaw: shake * 0.397,
            lift: 0.078 * abs(shake),
            wag: -0.596 * shake,
            ears: 0.31 * cos(5 * PI * e),
            arms: -0.86,
            reach: 0.451 * shake,
        }
    },
    owl(e) {
        const flutter = cos(e * 6 * PI)
        return {
            lift: 0.174 + flutter * 0.054,
            arms: -0.55 - 0.568 * flutter,
            tilt: 0.125 * sin(PI * e),
            nod: 0.164 * flutter,
        }
    },
    axolotl(e) {
        const bubble = sin(2 * PI * e)
        return {
            slide: 0.182 * bubble,
            lift: 0.135 - 0.093 * cos(2 * PI * e),
            tilt: 0.24 * bubble,
            ears: 0.141 * sin(6 * PI * e),
            arms: -0.612 + 0.42 * bubble,
        }
    },
    hero_gecko(e) {
        const soar = hop(e, 0.32, 1.29)
        const land = hop(e, 1.29, 1.68)
        return {
            lift: 0.29 * soar,
            stretch: 0.064 * soar - 0.122 * (land + hop(e, 0, 0.32)),
            tilt: -0.274 * soar,
            reach: 0.94,
            arms: -0.835,
            kick: 0.84 * soar,
            nod: 0.228 * land,
        }
    },
    thunder_ram(e) {
        const stomp = sin(2 * PI * e)
        return {
            kick: 1.08 * stomp,
            tilt: 0.198 * stomp,
            arms: -0.72,
            reach: -0.54 * stomp,
            stretch: -0.094 * (1 - abs(stomp)),
            nod: 0.176 * cos(4 * PI * e),
        }
    },
    royal_unicorn(e) {
        const prance = sin(3 * PI * e)
        const bow = hop(e, 1.46, 2)
        return {
            lift: 0.149 * abs(prance) * (1 - bow),
            yaw: 0.406 * sin(PI * e),
            kick: 0.8 * prance,
            nod: 0.35 * bow,
            arms: -0.536 - 0.57 * bow,
            wag: 0.232 * prance,
        }
    },
    moon_wolf(e) {
        const glide = sin(PI * e)
        return {
            yaw: 0.876 * glide,
            slide: -0.192 * glide,
            nod: -0.154,
            arms: -0.92,
            skate: 0.122 * cos(4 * PI * e),
            reach: 0.416 * sin(4 * PI * e),
        }
    },
    crystal_dragon(e) {
        const turn = smoothstep(e, 0.25, 1.44)
        const soar = hop(e, 0.12, 1.75)
        return {
            lift: 0.262 * soar,
            yaw: -2 * PI * (turn === 1 ? 0 : turn),
            tilt: 0.193 * sin(e * 3 * PI),
            arms: -0.575,
            ears: 0.176 * soar,
            wag: 0.24 * sin(e * 4 * PI),
        }
    },
}

export function dance(animal, e, { rig, body, head, arms, legs, ears, tail }) {
    const a = smoothstep(e, 0, 0.159) * (1 - smoothstep(e, 1.799, 2))
    const {
        lift = 0,
        slide = 0,
        yaw = 0,
        tilt = 0,
        nod = 0,
        wag = 0,
        stretch = 0,
        arms: armLift = 0,
        reach = 0,
        kick = 0,
        skate = 0,
        ears: flick = 0,
    } = routines[animal](e)
    rig.position.x += a * slide
    rig.position.y += a * lift
    rig.rotation.y += a * yaw
    rig.scale.y += a * stretch
    rig.scale.x -= a * 0.5 * stretch
    rig.scale.z -= a * 0.5 * stretch
    head.rotation.x += a * nod
    body.rotation.z += a * tilt
    tail.rotation.z += a * wag
    for (let i = 0; i < 2; i++) {
        const s = i * 2 - 1
        ears[i].rotation.z += a * flick * s
        arms[i].rotation.z += a * (armLift * s + reach)
        // Keep the shoulder on the torso when a paw swings back down.
        arms[i].position.z -= 0.085 * a * (1 - smoothstep(abs(arms[i].rotation.z), 0.7, 1.7))
        legs[i].rotation.x -= a * Math.max(0, s * kick)
        legs[i].position.y += a * (0.078 * Math.max(0, s * kick) + Math.max(0, s * skate) * 0.48)
        legs[i].position.z += a * s * skate
    }
}

// Short idle and interaction clips. All mutations target the same animated
// joints as the base pose. Their starting values are reset on every frame.
export function gesture(mood, e, { rig, body, head, arms, ears, grin, eyes, mouth, smiles }) {
    const a = smoothstep(e, 0, 0.33) * (1 - smoothstep(e, 1.47, 2))
    const beat = sin(e * 5 * PI)
    if (mood === 'look') {
        const sweep = 1 - 2 * smoothstep(e, 0.66, 1.12)
        head.rotation.y += a * sweep * 0.697
        head.rotation.z -= a * sweep * 0.135
        body.rotation.y += a * sweep * 0.175
        ears[0].rotation.x -= 0.293 * a * sweep
    } else if (mood === 'inspect') {
        head.rotation.x += 0.45 * a
        head.rotation.z -= 0.26 * a
        head.rotation.y += 0.269 * a * sin(e * PI)
        body.rotation.x += 0.174 * a
        for (const arm of arms) {
            arm.rotation.x -= 1.68 * a
            arm.position.z += 0.145 * a
        }
        arms[0].rotation.z += 0.84 * a
        arms[1].rotation.z -= 0.84 * a
    } else if (mood === 'stretch') {
        const yawn = smoothstep(e, 0.235, 0.84) * (1 - smoothstep(e, 1.212, 1.83))
        head.rotation.x -= 0.243 * yawn
        body.rotation.z += 0.11 * a * sin(e * PI)
        rig.scale.y += 0.088 * yawn
        grin.scale.x = 1 - 0.356 * yawn
        for (let i = 0; i < 2; i++) {
            arms[i].rotation.z += (i ? 1 : -1) * (0.951 * a + 1.145 * yawn)
            arms[i].position.z += 0.142 * a
            arms[i].scale.y += 0.23 * a
            ears[i].rotation.x -= 0.354 * yawn
        }
        eyes.visible = yawn < 0.27
        smiles.visible = !eyes.visible
        mouth.visible = yawn < 0.39
        grin.visible = !mouth.visible
    } else if (mood === 'pet') {
        body.position.x += 0.092 * a
        body.position.z += 0.084 * a
        body.position.y -= 0.045 * a
        body.rotation.z -= 0.154 * a
        body.rotation.x += 0.208 * a
        head.rotation.y += 0.567 * a
        head.rotation.x += 0.515 * a
        head.rotation.z -= 0.12 * a
        const paw = arms[1]
        paw.position.z += 0.163 * a
        paw.position.y += 0.123 * a
        paw.rotation.z += (1.947 + 0.157 * beat) * a
        paw.rotation.x += (0.816 + 0.228 * beat) * a
        paw.scale.y += 0.465 * a
        arms[0].rotation.z -= 0.47 * a
    } else if (mood === 'cheer') {
        const clap = 0.5 - 0.5 * beat
        rig.position.y += a * 0.08 * clap
        for (let i = 0; i < 2; i++) {
            arms[i].position.z += 0.239 * a
            arms[i].rotation.z -= (i ? 1 : -1) * a * (0.469 + 0.758 * clap)
            arms[i].rotation.x -= 1.64 * a
        }
        head.rotation.z += 0.13 * sin(e * 2 * PI) * a
        eyes.visible = a < 0.45
        smiles.visible = !eyes.visible
        mouth.visible = a < 0.31
        grin.visible = !mouth.visible
    }
}
