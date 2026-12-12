// All sizes live in joint space. Face attachments inherit the head shape,
// boots inherit the foot shape, and the activity grips stay in world space.
// The first two values after head size sculpt the jaw and the cheek fullness.
function build(head, taper, fullness, torso, wrist, feet, eyes, snout = 0) {
    return { head, taper, fullness, torso, wrist, feet, eyes, snout }
}

// prettier-ignore
export const silhouettes = {
    bunny: build([0.91, 1.04, 0.96], -0.22, 0.08, [0.94, 0.96, 1], 0.96, [1.12, 1.17], [1, 1]),
    fox: build([1.08, 0.91, 1], 0.21, -0.14, [0.85, 1.13, 0.94], 0.88, [0.92, 1.06], [0.93, 1.03], 0.055),
    cat: build([1, 0.89, 0.96], -0.14, 0.31, [0.86, 0.9, 0.87], 0.93, [0.91, 0.86], [1.08, 1.23]),
    panda: build([1.12, 1.01, 1.07], -0.07, 0.035, [1.28, 1.05, 1.12], 1.22, [1.17, 1.12], [1.08, 1]),
    dog: build([0.95, 1.06, 1.03], -0.16, 0.19, [1, 1.08, 1], 1.09, [1.06, 1.14], [1.1, 1], 0.066),
    owl: build([0.94, 0.88, 1], 0.04, 0.3, [1.19, 1.26, 1.09], 1, [0.88, 0.93], [1.35, 1.28]),
    axolotl: build([1.22, 0.84, 1], -0.1, 0.32, [1.05, 1.25, 1], 0.91, [0.96, 0.87], [0.72, 0.89]),
    hero_gecko: build([1.05, 0.84, 1], 0.22, 0.025, [0.8, 1.23, 0.92], 0.85, [0.98, 1.07], [1, 1.26]),
    thunder_ram: build([1.03, 0.94, 1], 0.07, 0.14, [1.16, 1.12, 1.04], 1.16, [1, 0.88], [0.95, 1], 0.036),
    royal_unicorn: build([0.87, 1.06, 1.04], 0.105, -0.08, [0.87, 1.24, 0.94], 0.91, [0.89, 0.94], [1.21, 1.05], 0.084),
    moon_wolf: build([0.99, 1.03, 1.01], 0.2, -0.21, [0.92, 1.21, 1.01], 1.04, [1.13, 1.08], [0.97, 0.95], 0.072),
    crystal_dragon: build([1.07, 0.93, 1.04], 0.09, 0.25, [1.1, 1.26, 1.09], 1.13, [1.12, 1.16], [1, 1.23]),
}

// Latitude ranges from -1 at the chin to +1 at the crown. The same profile
// is used to lay colour patches flush against each species' face.
export function cheekWidth({ taper, fullness }, latitude) {
    return 1 + latitude * (taper + fullness * latitude)
}

export function cheekDepth(form, x, y) {
    const ny = y / 0.489
    const nx = x / (0.576 * cheekWidth(form, ny))
    return 0.486 * Math.sqrt(Math.max(0, 1 - nx * nx - ny * ny))
}

// Stretch taller torsos from a point below the belly. This keeps their hips
// on the seat and the soles on the floor regardless of the character's size.
export function fitTorso(node, torso) {
    node.scale.set(...torso)
    node.position.y = 0.31 * (torso[1] - 1)
}

// The grip centre is always at (0, -0.215, 0.014), even when a wing takes
// the place of the hand. All anatomy is baked into its moving limb.
export function sculptLimbs(id, skin, side, arm, foot, { bean, part, profile }) {
    const { fur, paws = 0xfff5e7, arms = fur } = skin
    const hoof = id === 'royal_unicorn' || id === 'thunder_ram'
    const bird = id === 'owl'
    const toes = bird || id === 'axolotl' || id === 'hero_gecko' || id === 'crystal_dragon'
    const soft = (parent, color, x, y, z, w, h, d, tilt = 0) =>
        bean(parent, color, x, y, z, w, h, d, tilt, 0, 12)
    if (bird) {
        // Scalloped, two-tone flight feathers fan out along the wing.
        bean(arm, 0x844339, 0.02 * side, -0.11, 0, 0.122, 0.168, 0.087, 0.23 * side)
        for (let i = 0; i < 3; i++) {
            const x = i * 0.059 * side
            const y = -0.218 + i * 0.018
            soft(arm, i === 1 ? 0x6c3640 : 0x874235, x, y, 0, 0.05, 0.117, 0.059, i * 0.17 * side)
            soft(arm, i === 1 ? 0xd7763c : 0xef9952, x, y + 0.067, 0.055, 0.04, 0.079, 0.04)
        }
    } else {
        bean(arm, arms, 0, -0.108, 0, 0.095, 0.161, 0.098)
        if (hoof) {
            part(
                arm,
                profile(
                    [
                        [-0.292, 0],
                        [-0.288, 0.074],
                        [-0.264, 0.096],
                        [-0.187, 0.085],
                        [-0.182, 0.086],
                        [-0.16, 0.084],
                        [-0.151, 0.065],
                    ],
                    18,
                ),
                (_, y) => (y > -0.184 ? 0xffc342 : paws),
                0,
                0,
                0.014,
            )
        } else {
            bean(arm, paws, 0, -0.215, 0.014, 0.095, 0.092, 0.098)
            if (toes) {
                for (const finger of [-1, 0, 1]) {
                    const claw = id === 'crystal_dragon'
                    soft(
                        arm,
                        claw ? 0xfff5e7 : paws,
                        finger * 0.051,
                        -0.293 + Math.abs(finger) * 0.021,
                        0.047,
                        0.032,
                        0.048,
                        0.033,
                        0.43 * finger,
                    )
                }
            }
        }
    }

    bean(foot, arms, 0, -0.063, 0.017, 0.126, 0.125, 0.13)
    if (hoof) {
        part(
            foot,
            profile(
                [
                    [-0.199, 0],
                    [-0.196, 0.114, 0.128],
                    [-0.167, 0.14, 0.16],
                    [-0.091, 0.134, 0.151],
                    [-0.085, 0.136, 0.15],
                    [-0.064, 0.132, 0.151],
                    [-0.052, 0.089, 0.114],
                ],
                22,
            ),
            (_, y) => (y > -0.089 ? 0xffc342 : paws),
            0,
            0,
            0.046,
        )
    } else if (toes) {
        bean(foot, paws, 0, -0.119, 0.047, 0.126, 0.079, 0.133)
        for (const i of [-1, 0, 1]) {
            const x = i * 0.082
            const z = 0.158 - Math.abs(i) * 0.024
            soft(foot, paws, x, -0.144, z, 0.052, 0.055, 0.08)
            if (id === 'hero_gecko') soft(foot, 0x6fbe43, x, -0.163, z + 0.052, 0.039, 0.036, 0.032)
            if (id === 'crystal_dragon') soft(foot, 0xfffae7, x, -0.162, z + 0.051, 0.035, 0.035, 0.039)
        }
    } else {
        bean(foot, paws, 0, -0.099, 0.058, 0.147, 0.103, 0.177)
        for (const toe of [-1, 0, 1])
            soft(foot, paws, toe * 0.078, -0.123, 0.174 - Math.abs(toe) * 0.025, 0.06, 0.068, 0.073)
        if (id === 'bunny' || id === 'cat' || id === 'panda') {
            // Paw pads peek out while sitting with a book or controller.
            const pad = id === 'panda' ? 0xaa738b : 0xff9ab1
            soft(foot, pad, 0, -0.194, 0.057, 0.067, 0.009, 0.053)
        }
    }
}
