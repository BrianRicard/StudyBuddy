// Shared vector sprites for the TV covers and the games. No external images
// or emoji fonts are required in the offline Android WebView.
function svg(view, body, name = '') {
    return `<svg class="${name}" xmlns="http://www.w3.org/2000/svg" viewBox="${view}" aria-hidden="true" fill="none" stroke-linecap="round" stroke-linejoin="round">${body}</svg>`
}

const face = `<g fill="#392345"><ellipse cx="-21" rx="5" ry="7"/><ellipse cx="21" rx="5" ry="7"/>
<g fill="white"><circle cx="-22" cy="-2" r="2"/><circle cx="20" cy="-2" r="2"/></g>
<g fill="#ff92a7"><ellipse cx="-30" cy="9" rx="8" ry="4"/><ellipse cx="30" cy="9" rx="8" ry="4"/></g>
<path d="M-7 7q7 6 14 0q-1 12-7 12t-7-12" stroke="#392345" stroke-width="2"/>
<path d="M-4 14q4-3 8 0q-4 7-8 0" fill="#ff889e"/></g>`

const bunnyBody = `<g stroke="#4c3675" stroke-width="4" fill="#fffbef">
<ellipse cx="54" cy="142" rx="16" ry="11"/><ellipse cx="110" cy="142" rx="16" ry="11"/>
<path d="M57 102Q23 83 24 102q-1 19 31 19M103 102q36-16 34 0q0 16-32 19"/>
<path d="M53 97q-31 53 26 48q60 6 28-48Z" fill="#61e4ca"/>
<path d="M51 118q33 17 59 0M78 123v20" stroke="#308da7" stroke-width="3"/>
<path d="M53 53C26-9 77-14 73 47Q80 44 90 47C88-14 134-6 109 53C148 81 123 120 80 116C31 121 16 79 53 53Z"/>
<path d="M59 38Q55 24 58 19M101 38Q106 24 103 19" stroke="#ffacb9" stroke-width="9"/>
<path d="M61 114q-17 6-15 20q17 2 27-14" fill="#ff9066"/>
<path d="M49 111q25 11 62 0l-2 11q-31 10-59 0Z" fill="#ffbc43"/>
</g><g transform="translate(80 81)">${face}</g>`
export const bunny = svg('0 0 160 160', bunnyBody, 'arc-bunny')

export const cloud = svg(
    '0 0 200 110',
    `<path d="M42 100C1 104-5 48 31 47Q35 19 65 26Q105-17 138 27Q166 18 173 49C205 57 199 102 155 100Z" fill="#cabdfa" stroke="#594689" stroke-width="5"/>
<path d="M42 88C5 92 1 49 34 50Q40 21 66 30Q105-13 136 31Q162 21 171 52C204 61 192 89 156 88Z" fill="white"/>`,
    'arc-cloud',
)

const foxBody = `<g stroke="#8d4248" stroke-width="4" fill="#ff9957">
<path d="M105 142q19-59 48-60q25 78-66 69"/><path d="M126 100q11-16 27-18q6 13 3 26l-14-4l-1 8Z" fill="#fffbef"/>
<path d="M62 104Q24 156 80 153Q136 156 98 104"/>
<path d="M62 148Q72 112 86 120Q103 126 98 150" fill="#fffbef" stroke="none"/>
<path d="M35 65C29 27 30 8 64 42Q85 36 98 42C120 19 139 12 125 66L137 85Q123 119 79 120Q38 119 24 85Z"/>
<path d="M42 56l-3-21l17 13M104 48l17-13l-3 21" stroke="none" fill="#ffccc4"/>
<path d="M28 85Q64 80 79 98Q95 82 133 85Q117 117 79 118Q46 115 28 85" stroke="none" fill="#fffbef"/>
<path d="M69 46l-5-14q13 2 14 11l4-15q9 7 5 16"/>
</g><g transform="translate(80 83)">${face}</g>
<g fill="#44263a"><ellipse cx="80" cy="86" rx="5" ry="3"/></g>`
export const fox = svg('0 0 165 160', foxBody, 'arc-fox')

const jellyColors = [
    ['#ff9fb3', '#fc647f'],
    ['#ffdf69', '#ffa439'],
    ['#6cf6d7', '#33bcbd'],
    ['#bfafff', '#9672f8'],
]
export function jelly(i) {
    const [top, base] = jellyColors[i]
    const crest = [
        '<path d="M62 45Q23 7 48 10Q67 13 69 39Q84 7 94 17T79 44Z"/>',
        '<path d="M49 42l-9-24l21 11l9-21l12 21l20-9l-9 24Z"/>',
        '<path d="M29 63C11 12 55 10 55 48M87 48C96 7 127 12 111 62"/>',
        '<path d="M58 44C16 20 61 5 70 35C76 4 122 19 78 44Z"/>',
    ][i]
    return svg(
        '0 0 140 134',
        `<g fill="${top}" stroke="#382357" stroke-width="4">${crest}
    <path d="M12 96Q14 32 70 32Q125 32 128 96Q133 126 103 126Q70 121 38 126Q7 125 12 96Z" fill="${base}"/></g>
    <path d="M14 94Q20 32 70 34Q118 32 126 94Q119 117 70 112Q16 113 14 94" fill="${top}"/>
    <path d="M37 54Q42 48 50 48" stroke="white" stroke-width="7"/>
    <g transform="translate(70 78)">${face}</g>`,
        'arc-jelly',
    )
}

const leaf = '<path d="M50 29Q50 9 41 7M50 20Q46 0 74 5Q69 24 50 20" fill="#73cf78"/>'
const foods = {
    EGG: '<path d="M18 56C17 23 49-20 75 29Q100 83 52 92Q16 91 18 56Z" fill="#fffaf0"/>',
    PIE: '<path d="M9 50h82L80 78H20Z" fill="#c6baf3"/><path d="M7 50Q50-4 93 50L82 57L70 50L59 57L47 50L34 57L22 50L13 55Z" fill="#ffbb53"/><path d="M40 36l3-7M54 36l3-7"/>',
    JAM: '<rect x="22" y="20" width="56" height="70" rx="15" fill="#ff648a"/><rect x="20" y="12" width="60" height="16" rx="6" fill="#ffd274"/><rect x="31" y="41" width="38" height="32" rx="5" fill="white"/><path d="M50 65Q27 44 50 51Q73 44 50 65Z" fill="#fc6686"/>',
    PEAR: leaf + '<path d="M31 42C32 14 68 14 69 42C114 105-10 111 31 42Z" fill="#b0df59"/>',
    CORN: '<rect x="23" y="7" width="54" height="79" rx="26" fill="#ffdd5d"/><path d="M40 11v60M60 11v60M27 28h46M27 46h46" stroke="#f69e42"/><path d="M50 93Q13 89 10 40Q39 53 50 73Q65 48 90 41Q87 92 50 93" fill="#79ce65"/>',
    CAKE: '<path d="M50 6Q33 23 50 23Q66 23 50 6" fill="#ff8b4e"/><rect x="45" y="24" width="10" height="23" fill="#96bbff"/><rect x="10" y="39" width="80" height="45" rx="6" fill="#ffc975"/><path d="M11 68h78" stroke="white"/><path d="M10 51Q4 32 20 34H80Q92 33 90 54Q80 64 68 51Q61 69 49 52Q40 63 33 53Q20 68 10 51" fill="#ffb6d9"/>',
    APPLE:
        leaf + '<path d="M50 27C88 4 105 63 70 89Q57 95 50 88Q32 97 19 80C-9 45 18 7 50 27" fill="#ff5f68"/>',
    GRAPE:
        leaf +
        '<g fill="#b889ff"><circle cx="50" cy="77" r="15"/><circle cx="34" cy="59" r="15"/><circle cx="64" cy="59" r="15"/><circle cx="21" cy="35" r="15"/><circle cx="50" cy="35" r="15"/><circle cx="79" cy="35" r="15"/></g>',
    LEMON: '<path d="M12 81C3 55 28 14 70 16Q94-4 85 33Q87 75 33 82Q10 102 12 81" fill="#ffdd54"/><path d="M23 57Q27 41 44 34" stroke="#fffbdb" stroke-width="7"/>',
    BANANA: '<path d="M7 70Q67 79 67 25L62 12L74 7L79 22C117 73 43 113 7 77Z" fill="#ffda4d"/><path d="M73 43Q71 68 36 79" stroke="#f39b30"/>',
    CARROT: '<path d="M61 30Q34 6 59 5L71 24Q75-4 88 8L80 25Q110 21 90 38L64 45Z" fill="#7bd358"/><path d="M9 89Q45-6 74 32Q97 56 9 89" fill="#ff9f4b"/><path d="M36 43l9 10M64 62l-5-6"/>',
    CHEESE: '<path d="M9 45L68 13Q87 21 91 37V75L9 86Z" fill="#ffbe41"/><path d="M10 45L68 13Q87 21 91 37Z" fill="#ffec83"/><circle cx="28" cy="66" r="6"/><circle cx="65" cy="57" r="9"/>',
}

export function snack(word) {
    return svg(
        '0 0 100 100',
        `<g stroke="#833c4b" stroke-width="4" fill="#f49134">${foods[word]}</g>`,
        'arc-snack',
    )
}

const star =
    '<path d="M40 5L51 26L76 29L58 47L62 72L40 60L18 72L22 47L4 29L29 26Z" fill="#ffdb53" stroke="#ff9d36" stroke-width="6"/><path d="M19 34L32 32L37 22" stroke="#fffcdf" stroke-width="5"/>'
export const coin = svg('0 0 80 80', star, 'arc-coin')

export function cover(id) {
    if (id === 'cloud-hop') {
        return `${cloud}${bunny}${coin}${coin}`
    }
    if (id === 'word-picnic') {
        return `${fox}${snack('APPLE')}${snack('BANANA')}${snack('CAKE')}`
    }
    return `${jelly(2)}${jelly(0)}${jelly(1)}<i>♪</i><i>♫</i>`
}
