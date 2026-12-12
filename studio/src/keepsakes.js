import { art as gardenArt } from './garden/art.js'

// The garden awards these directly. They don't have a shop price.
export const gardenGifts = [
    { id: 'harvest_sunflower', label: 'Sunny pot', kind: 'sunflower' },
    { id: 'harvest_pea', label: 'Pea pals', kind: 'pea' },
    { id: 'harvest_pumpkin', label: 'Pumpkin pal', kind: 'pumpkin' },
    { id: 'harvest_radish', label: 'Rosy radish', kind: 'radish' },
]

export const keepsakes = [
    { id: 'mini_egg', label: 'Egg light', price: 0, rarity: 'common' },
    { id: 'mini_puppy', label: 'Nap time', price: 5, rarity: 'common' },
    { id: 'mini_tree', label: 'Pink bonsai', price: 10, rarity: 'common' },
    { id: 'mini_game', label: 'Pocket play', price: 15, rarity: 'rare' },
    { id: 'mini_cottage', label: 'Tiny cottage', price: 20, rarity: 'rare' },
    { id: 'mini_music', label: 'Music box', price: 25, rarity: 'epic' },
    { id: 'mini_star', label: 'Star crystal', price: 30, rarity: 'epic' },
    { id: 'mini_moon', label: 'Moon globe', price: 40, rarity: 'legendary' },
]

const icons = {
    mini_egg: `
        <ellipse cx="40" cy="66" rx="29" ry="9" fill="#46ba8d"/>
        <ellipse cx="40" cy="63" rx="28" ry="8" fill="#b9e984"/>
        <path d="M30 51V61M50 51V61"/>
        <g fill="#ffc43d"><ellipse cx="29" cy="62" rx="8" ry="4.5"/><ellipse cx="51" cy="62" rx="8" ry="4.5"/></g>
        <path fill="#fff9c8" d="M40 5C22 5 5 36 19 50Q26 57 40 57Q54 57 61 50C75 36 58 5 40 5Z"/>
        <path fill="#ffe798" stroke="none" d="M54 15Q75 59 20 48C38 64 82 55 54 15"/>
        <path stroke="none" fill="#ffbf37" d="M32 14L34 18L38 19L35 22L36 26L32 24L28 26L29 22L26 19L30 18Z"/>
        <path stroke-width="5" d="M30 32V34M50 32V34"/>
        <path d="M37 36Q40 40 43 36" stroke-width="2.5"/>
        <path stroke="#ff8598" stroke-width="5" d="M21 39H27M53 39H59"/>`,
    mini_puppy: `
        <g stroke-width="3">
            <rect x="14" y="60" width="52" height="13" rx="5" fill="#7b60ce"/>
            <rect x="18" y="49" width="52" height="12" rx="5" fill="#34caba"/>
            <rect x="10" y="38" width="53" height="12" rx="5" fill="#f55075"/>
            <path stroke="#ffefd9" stroke-width="5" d="M26 66H61M29 55H65M20 44H58"/>
        </g>
        <ellipse cx="40" cy="27" rx="25" ry="20" fill="#ffc373"/>
        <path fill="#a4553d" d="M23 11C9 7 0 34 11 37Q20 40 23 11ZM57 11C71 7 80 34 69 37Q60 40 57 11Z"/>
        <path d="M26 26Q30 30 34 26M46 26Q50 30 54 26"/>
        <path stroke="#f4838b" stroke-width="5" d="M25 33H28M52 33H55"/>
        <ellipse cx="40" cy="34" rx="8.5" ry="6" fill="#fff3d3" stroke="none"/>
        <ellipse cx="40" cy="32" rx="4" ry="2.8" fill="#492b39" stroke="none"/>
        <g fill="#fff3d3"><ellipse cx="27" cy="45" rx="8" ry="5"/><ellipse cx="53" cy="45" rx="8" ry="5"/></g>`,
    mini_tree: `
        <path fill="#a3624a" d="M37 58L35 43L20 34L24 28L36 35L37 23H44L43 35L58 29L59 36L44 43L47 58Z"/>
        <path fill="#ff9ebf" d="M10 32Q4 16 24 15C29 2 51 1 55 16C79 15 77 42 60 40Q47 45 39 37Q31 45 21 40Q13 40 10 32Z"/>
        <path fill="#f66d99" stroke="none" d="M11 29Q20 37 26 31Q32 40 40 30Q51 39 69 28Q70 39 55 39Q45 42 39 35Q30 44 21 38Q12 38 11 29"/>
        <g fill="#fff6e7" stroke="#fff6e7" stroke-width="3"><path d="M18 25H28M23 20V30M31 17H39M35 13V21M50 29H60M55 24V34"/></g>
        <g fill="#ffc53e" stroke="none"><circle cx="23" cy="25" r="2.5"/><circle cx="35" cy="17" r="2.5"/><circle cx="55" cy="29" r="2.5"/></g>
        <path fill="#3986da" d="M18 54H62L58 68Q56 74 40 74Q24 74 22 68Z"/>
        <rect x="16" y="49" width="48" height="9" rx="4" fill="#7dd9ff"/>
        <path fill="#ffdc6c" stroke="none" d="M40 59L42 63L47 64L43 67L44 71L40 69L36 71L37 67L33 64L38 63Z"/>`,
    mini_game: `
        <ellipse cx="40" cy="68" rx="25" ry="7" fill="#936bdc"/>
        <ellipse cx="40" cy="64" rx="24" ry="6" fill="#56dad7"/>
        <rect x="16" y="6" width="48" height="59" rx="8" fill="#ff97b7"/>
        <path fill="#eb5484" stroke="none" d="M58 10Q64 62 21 62Q25 65 55 63Q62 63 62 55V15Q62 12 58 10"/>
        <rect x="23" y="13" width="34" height="26" rx="3" fill="#5154bc"/>
        <path fill="#ffcf4b" stroke="none" d="M40 16L43 22L50 23L45 28L46 35L40 31L34 35L35 28L30 23L37 22Z"/>
        <path stroke-width="5" d="M25 50H35M30 45V55"/>
        <circle cx="45" cy="52" r="3.4" fill="#8d69d6" stroke-width="2"/><circle cx="54" cy="47" r="3.4" fill="#ff5277" stroke-width="2"/>
        <path stroke="#fff6e7" d="M37 59H43"/>`,
    mini_cottage: `
        <ellipse cx="40" cy="65" rx="29" ry="9" fill="#85ce70"/>
        <rect x="18" y="32" width="44" height="35" rx="6" fill="#fff5d1"/>
        <path fill="#f04b70" d="M10 35L36 9H44L70 35Z"/>
        <rect x="8" y="32" width="64" height="8" rx="4" fill="#ff92b5"/>
        <circle cx="40" cy="10" r="6" fill="#ffca43"/>
        <path fill="#3bb88b" d="M33 66V52Q40 40 47 52V66Z"/>
        <circle cx="43" cy="58" r="2" fill="#ffca43" stroke="none"/>
        <g fill="#ffdc71" stroke-width="2"><circle cx="25" cy="49" r="4"/><circle cx="55" cy="49" r="4"/></g>
        <g stroke="none" fill="#fff5ef"><circle cx="30" cy="26" r="3.5"/><circle cx="50" cy="26" r="3.5"/></g>
        <g fill="#85ce70"><circle cx="19" cy="62" r="8"/><circle cx="61" cy="62" r="8"/></g>`,
    mini_music: `
        <path fill="#7b60ce" d="M12 54V66C12 78 68 78 68 66V54Z"/>
        <path fill="#ff95b5" d="M12 50V61C12 73 68 73 68 61V50Z"/>
        <ellipse cx="40" cy="51" rx="29" ry="8" fill="#ffcc58"/>
        <path fill="#ff94bb" d="M28 46L36 30H44L52 46Q40 52 28 46Z"/>
        <path fill="#fff4df" d="M33 18C22 0 37 1 38 15H42C45 0 58 0 47 18C59 31 44 36 40 35C36 36 21 32 33 18Z"/>
        <path d="M35 24V25M45 24V25" stroke-width="3.5"/>
        <path d="M38 28Q40 31 42 28" stroke-width="2"/>
        <path d="M61 33V18L71 21"/><ellipse cx="57" cy="34" rx="5" ry="4" fill="#f1527b"/>
        <path stroke="#fffbdf" d="M16 27H24M20 23V31"/>
        <circle cx="40" cy="63" r="3" fill="#fff4df" stroke="none"/>`,
    mini_star: `
        <ellipse cx="40" cy="66" rx="28" ry="8" fill="#7650c7"/>
        <path fill="#54dede" d="M31 65L29 40H51L49 65Q40 70 31 65Z"/>
        <path fill="#69baf2" d="M24 65L11 47L13 36L24 42L34 65ZM56 65L69 47L67 36L56 42L46 65Z"/>
        <path fill="#ffce45" d="M40 6L49 21L66 24L54 37L57 54L40 46L23 54L26 37L14 24L31 21Z"/>
        <path fill="#ffae32" stroke="none" d="M62 25L52 37L55 51L40 44L26 51Q51 35 62 25"/>
        <path d="M32 30V32M48 30V32" stroke-width="4"/>
        <path d="M37 34Q40 38 43 34" stroke-width="2.2"/>
        <path stroke="#fff5c2" d="M37 20L40 15"/>`,
    mini_moon: `
        <path fill="#805bd6" d="M17 54H63L67 66Q67 74 40 74Q13 74 13 66Z"/>
        <ellipse cx="40" cy="57" rx="26" ry="6" fill="#ffbe42"/>
        <circle cx="40" cy="33" r="28" fill="#5763bf"/>
        <path fill="#44489f" stroke="none" d="M64 23Q62 55 20 49C35 68 75 59 64 23"/>
        <path fill="#ffe891" d="M44 16C16 10 13 54 45 50Q28 33 44 16Z"/>
        <path fill="#fff7df" stroke-width="2" d="M50 21L53 27L60 28L55 33L56 40L50 37L44 40L45 33L40 28L47 27Z"/>
        <path stroke="#b6deff" stroke-width="4" d="M19 23L24 17"/>
        <path stroke="#ffd55e" d="M35 67H45"/>`,
}
export function keepsakeArt(id) {
    const gift = gardenGifts.find((item) => item.id === id)
    if (gift) return gardenArt(gift.kind)
    if (!Object.hasOwn(icons, id)) return ''
    return `<svg aria-hidden="true" viewBox="0 0 80 80" fill="none" stroke="#492b39" stroke-width="3.4" stroke-linejoin="round" stroke-linecap="round">${icons[id]}</svg>`
}

// All measurements are in the same local space as the original four toys.
// The room orients each model and batches the pieces into its two meshes.
export function buildKeepsake(id, { box, ball, cyl, star, face, cream, ink, gold, leaf }) {
    const pink = '#ff7fa6',
        violet = '#7b60ce',
        aqua = '#4ce3e3',
        rose = '#f44c74',
        sky = '#7dd9ff'
    const sides = [-1, 1]
    if (id === 'harvest_sunflower') {
        cyl('#3083c4', 0, 0.099, 0, 0.209, 0.198, 0.146)
        cyl(sky, 0, 0.209, 0, 0.231, 0.065)
        cyl('#77533a', 0, 0.246, 0, 0.2, 0.021)
        star(0, 0.11, 0.185, 0.05, gold)
        cyl(leaf, 0, 0.405, 0, 0.029, 0.326)
        for (const s of sides) {
            ball('#67c353', s * 0.109, 0.355, 0, 0.139, 0.058, 0.062, s * 0.48)
        }
        for (let i = 0; i < 12; i++) {
            const a = (i * Math.PI) / 6
            ball(
                i % 2 ? gold : '#ffe04a',
                Math.cos(a) * 0.181,
                0.616 + Math.sin(a) * 0.181,
                0,
                0.094,
                0.061,
                0.051,
                a,
            )
        }
        ball('#da8548', 0, 0.616, 0.047, 0.164, 0.163, 0.092)
        face(0.624, 0.134, 0.059, 0.009)
    }
    if (id === 'harvest_pea') {
        cyl(leaf, 0, 0.052, 0, 0.264, 0.104, 0.239)
        cyl('#94dd65', 0, 0.117, 0, 0.266, 0.046)
        // Two peas peek through the split green pod.
        ball('#2d9c5e', 0, 0.445, -0.032, 0.216, 0.36, 0.115)
        for (const s of sides) {
            ball(leaf, 0.178 * s, 0.419, 0.063, 0.064, 0.316, 0.08, s * 0.058)
            ball('#6bc24b', 0.074 * s, 0.779, 0, 0.118, 0.054, 0.046, s * 0.693)
            const y = 0.448 + s * 0.139
            ball(s > 0 ? '#c4ec63' : '#a0e65e', 0, y, 0.102, 0.15, 0.143, 0.155)
            face(y + 0.01, 0.25, 0.054, 0.01)
        }
    }
    if (id === 'harvest_pumpkin') {
        cyl(violet, 0, 0.072, 0, 0.262, 0.144, 0.283)
        cyl('#bb9bf6', 0, 0.157, 0, 0.276, 0.045)
        star(0, 0.078, 0.274, 0.05, gold)
        for (let i = 0; i < 8; i++) {
            const a = (i * Math.PI) / 4
            ball(
                i % 2 ? '#ff8026' : '#ff9a28',
                0.167 * Math.sin(a),
                0.428,
                0.167 * Math.cos(a),
                0.16,
                0.261,
                0.16,
            )
        }
        face(0.475, 0.302, 0.086, 0.022)
        cyl('#598d4b', -0.028, 0.738, 0, 0.056, 0.291, 0.072, 0, 0.392)
        ball('#71c748', 0.127, 0.74, 0, 0.155, 0.062, 0.083, 0.354)
    }
    if (id === 'harvest_radish') {
        cyl('#d86186', 0, 0.048, 0, 0.26, 0.096, 0.223)
        cyl(pink, 0, 0.103, 0, 0.27, 0.031)
        cyl(cream, 0, 0.221, 0, 0.202, 0.221, 0.057)
        ball(rose, 0, 0.441, 0, 0.262, 0.231, 0.246)
        face(0.445, 0.235, 0.084)
        ball('#ffabbd', -0.099, 0.572, 0.174, 0.047, 0.022, 0.019, 0.54)
        ball(leaf, 0, 0.747, -0.041, 0.068, 0.152, 0.055)
        for (const s of sides) {
            ball('#89d84a', 0.107 * s, 0.727, 0.014, 0.072, 0.157, 0.069, -s * 0.865)
        }
    }
    if (id === 'mini_egg') {
        cyl(leaf, 0, 0.044, 0, 0.302, 0.088, 0.271)
        cyl('#b9e984', 0, 0.093, 0, 0.305, 0.03)
        for (const s of sides) {
            cyl('#dd8143', s * 0.103, 0.205, 0, 0.027, 0.19)
            ball(gold, s * 0.103, 0.14, 0.048, 0.09, 0.042, 0.118)
        }
        ball('#fff9c8', 0, 0.506, 0, 0.291, 0.318, 0.283, 0, 0, 2)
        ball('#fff9c8', 0, 0.602, 0, 0.256, 0.274, 0.245, 0, 0, 2)
        face(0.564, 0.267, 0.094)
        for (const s of sides) {
            ball(cream, s * 0.231, 0.388, 0.133, 0.069, 0.082, 0.059, -s * 0.315)
        }
        star(-0.112, 0.715, 0.204, 0.049, gold, -0.395)
    }

    if (id === 'mini_puppy') {
        for (const [i, color] of [violet, '#40c9bc', rose].entries()) {
            const x = (i - 1) * 0.019,
                y = i * 0.122
            box(color, x, y + 0.06, 0, 0.48, 0.12, 0.416, 0.021)
            box(cream, x, y + 0.063, 0.011, 0.445, 0.069, 0.412, 0.012)
            box(color, x - 0.201, y + 0.06, 0, 0.078, 0.121, 0.421, 0.022)
        }
        ball('#ef9954', 0, 0.523, -0.08, 0.272, 0.174, 0.223)
        ball('#ffbf74', 0, 0.604, 0.066, 0.247, 0.217, 0.212)
        for (const s of sides) {
            ball('#ab5840', s * 0.221, 0.611, 0.017, 0.104, 0.171, 0.129, s * 0.376)
            ball(cream, s * 0.116, 0.412, 0.195, 0.091, 0.059, 0.087)
            ball(ink, s * 0.093, 0.616, 0.263, 0.043, 0.012, 0.015, -s * 0.088)
            ball(pink, s * 0.143, 0.572, 0.235, 0.037, 0.019, 0.016)
        }
        ball(cream, 0, 0.548, 0.263, 0.089, 0.062, 0.041)
        ball(ink, 0, 0.575, 0.299, 0.036, 0.025, 0.019)
        ball('#f3a65e', 0, 0.817, 0.051, 0.039, 0.058, 0.03, -0.704)
    }

    if (id === 'mini_tree') {
        cyl('#3885d4', 0, 0.107, 0, 0.219, 0.214, 0.16)
        cyl(sky, 0, 0.22, 0, 0.236, 0.065)
        cyl('#874750', 0, 0.25, 0, 0.21, 0.026)
        star(0, 0.131, 0.202, 0.053, gold)
        cyl('#93523a', -0.018, 0.449, 0, 0.049, 0.452, 0.069, 0, 0.215)
        for (const s of sides) cyl('#93523a', s * 0.066, 0.494, 0, 0.027, 0.294, 0.046, 0, -s * 0.742)
        for (const [x, y, z, r] of [
            [-0.158, 0.584, 0, 0.17],
            [0.165, 0.603, -0.018, 0.173],
            [0, 0.71, 0, 0.188],
            [0.037, 0.61, 0.114, 0.142],
        ]) {
            ball('#f76b98', x, y, z, r, r * 0.739, r)
            ball('#ffadcb', x, y + 0.054, z, r * 0.938, r * 0.715, r * 0.966)
        }
        for (const [x, y, z] of [
            [-0.146, 0.652, 0.158],
            [0.066, 0.675, 0.225],
            [0.19, 0.569, 0.146],
        ]) {
            for (let i = 0; i < 5; i++) {
                const a = (i * Math.PI * 2) / 5
                ball(cream, x + 0.038 * Math.sin(a), y + 0.038 * Math.cos(a), z, 0.027)
            }
            ball(gold, x, y, z + 0.017, 0.026)
        }
    }

    if (id === 'mini_game') {
        cyl(violet, 0, 0.047, 0, 0.272, 0.094, 0.283)
        cyl(aqua, 0, 0.106, 0, 0.259, 0.035)
        box('#ec548c', 0, 0.463, 0, 0.536, 0.69, 0.186, 0.063)
        box('#ff9fc1', 0, 0.463, 0.037, 0.529, 0.686, 0.173, 0.062)
        box(ink, 0, 0.595, 0.122, 0.443, 0.317, 0.045, 0.024)
        box('#4d51b2', 0, 0.595, 0.147, 0.379, 0.249, 0.014, 0.007, 0, 0, 0, 2)
        star(0, 0.595, 0.156, 0.105, gold)
        for (const s of sides) {
            ball(cream, s * 0.134, 0.595 + 0.06 * s, 0.159, 0.014)
            ball(s > 0 ? rose : violet, 0.143 + s * 0.049, 0.311 + 0.033 * s, 0.125, 0.042, 0.042, 0.031)
        }
        for (const angle of [0, Math.PI / 2])
            box(ink, -0.131, 0.312, 0.133, 0.181, 0.059, 0.042, 0.013, 0, 0, angle)
        box(cream, 0.025, 0.181, 0.125, 0.092, 0.016, 0.013, 0.006, 0, 0, -0.138)
        ball(aqua, 0.186, 0.812, 0, 0.04)
    }

    if (id === 'mini_cottage') {
        cyl('#80c463', 0, 0.046, 0, 0.32, 0.092, 0.302)
        cyl(cream, 0, 0.291, 0, 0.24, 0.429)
        cyl(rose, 0, 0.646, 0, 0.057, 0.348, 0.344)
        cyl(pink, 0, 0.478, 0, 0.344, 0.058)
        ball(gold, 0, 0.811, 0, 0.068)
        box(leaf, 0, 0.216, 0.23, 0.138, 0.242, 0.048, 0.022)
        ball(leaf, 0, 0.337, 0.23, 0.069, 0.069, 0.024)
        ball(gold, 0.043, 0.225, 0.256, 0.017)
        for (const s of sides) {
            ball('#ffe68d', s * 0.159, 0.332, 0.176, 0.048, 0.062, 0.045, 0, 0, 2)
            ball('#80c463', s * 0.216, 0.127, 0.09, 0.089, 0.091, 0.087)
            ball(pink, s * 0.216, 0.211, 0.101, 0.034)
            ball(cream, s * 0.118, 0.602, 0.188, 0.045, 0.046, 0.041)
        }
    }

    if (id === 'mini_music') {
        cyl(violet, 0, 0.057, 0, 0.309, 0.114, 0.273)
        cyl(pink, 0, 0.169, 0, 0.299, 0.155)
        cyl(gold, 0, 0.261, 0, 0.316, 0.044)
        cyl(cream, 0, 0.295, 0, 0.266, 0.035)
        star(0, 0.164, 0.302, 0.056, cream)
        for (const s of sides) ball(cream, s * 0.142, 0.165, 0.267, 0.024)
        // Little porcelain dancer in a bell-shaped skirt.
        cyl(gold, 0, 0.361, 0, 0.036, 0.11)
        ball(cream, 0, 0.482, 0, 0.088, 0.117, 0.083)
        cyl('#f68ec3', 0, 0.424, 0, 0.07, 0.085, 0.165)
        for (const s of sides) {
            ball(cream, s * 0.117, 0.516, 0, 0.088, 0.033, 0.043, s * 0.22)
            ball(cream, s * 0.074, 0.786, 0, 0.041, 0.119, 0.038, -s * 0.235)
            ball(pink, s * 0.074, 0.799, 0.024, 0.022, 0.081, 0.016, -s * 0.235)
        }
        ball(cream, 0, 0.632, 0, 0.156, 0.129, 0.136)
        face(0.649, 0.129, 0.058, 0.009)
        ball(rose, 0.201, 0.649, 0, 0.05, 0.036, 0.036, 0.3)
        box(rose, 0.241, 0.714, 0, 0.022, 0.148, 0.021, 0.005)
        box(rose, 0.274, 0.78, 0, 0.083, 0.037, 0.027, 0.009, 0, 0, -0.295)
    }

    if (id === 'mini_star') {
        cyl(violet, 0, 0.059, 0, 0.307, 0.118, 0.294)
        cyl('#b899ff', 0, 0.134, 0, 0.314, 0.044)
        cyl(aqua, 0, 0.353, 0, 0.107, 0.417, 0.143)
        cyl('#c1faff', 0, 0.634, 0, 0.01, 0.152, 0.108)
        for (const s of sides) {
            cyl(leaf, s * 0.153, 0.259, 0, 0.067, 0.244, 0.094, 0, -s * 0.432)
            cyl(sky, s * 0.234, 0.43, 0, 0.008, 0.147, 0.069, 0, -s * 0.432)
            star(s * 0.186, 0.235, 0.134, 0.069, cream)
        }
        star(0, 0.635, 0.114, 0.263, gold)
        face(0.645, 0.147, 0.073, 0.009)
        ball('#fff7cf', -0.052, 0.758, 0.145, 0.017, 0.036, 0.008, -0.378)
    }

    if (id === 'mini_moon') {
        cyl('#4f3990', 0, 0.065, 0, 0.255, 0.13, 0.302)
        cyl(gold, 0, 0.143, 0, 0.269, 0.038)
        cyl(violet, 0, 0.197, 0, 0.227, 0.079, 0.256)
        star(0, 0.074, 0.278, 0.046, cream)
        ball('#5361c4', 0, 0.546, 0, 0.316)
        // A tapered luminous crescent follows the globe rather than a flat decal.
        for (let i = 0; i <= 24; i++) {
            const a = Math.PI * (0.386 + (i * 1.228) / 24)
            const x = 0.136 * Math.cos(a),
                y = 0.148 * Math.sin(a)
            const radius = 0.015 + 0.049 * Math.sin((Math.PI * i) / 24)
            const z = Math.sqrt(0.313 ** 2 - x * x - (y + 0.022) ** 2)
            ball('#ffe783', x, 0.568 + y, z, radius, radius, radius * 0.64, 0, Math.asin(x / 0.316), 2)
        }
        star(0.078, 0.61, 0.302, 0.083, cream, 0.29)
        star(0.196, 0.725, 0.185, 0.054, gold, 0.72)
        star(-0.177, 0.437, 0.242, 0.043, cream, -0.61)
        ball('#9ed5ff', -0.151, 0.756, 0.176, 0.049, 0.047, 0.028)
    }
}
