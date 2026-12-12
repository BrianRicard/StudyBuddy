// Cel-shaded garden stickers. Shapes use local coordinates only, so several
// copies of a sticker can share a page without conflicting SVG identifiers.
function mirror(side) {
    return side + '<g transform="translate(80 0) scale(-1 1)">' + side + '</g>'
}

function face(x, y, scale = 1) {
    return `<g transform="translate(${x} ${y}) scale(${scale})" stroke="none">
        <g fill="#382544"><ellipse cx="-9" rx="3.4" ry="4.3"/><ellipse cx="9" rx="3.4" ry="4.3"/></g>
        <g fill="white"><circle cx="-10" cy="-1.5" r="1.4"/><circle cx="8" cy="-1.5" r="1.4"/></g>
        <g fill="#ff8491"><ellipse cx="-14" cy="5" rx="3.8" ry="2.3"/><ellipse cx="14" cy="5" rx="3.8" ry="2.3"/></g>
        <path stroke="#382544" d="M-3.4 4Q0 9 3.4 4"/>
    </g>`
}

const soil = `<path fill="#be724e" stroke="#783f43" d="M12 69Q11 62 22 60Q25 50 39 52Q51 51 55 59Q67 59 68 69Q43 75 12 69Z"/>
    <path fill="#e49763" stroke="none" d="M16 65Q22 59 31 62Q36 56 45 56Q27 51 24 62Q19 61 16 65"/>
    <path stroke="#874543" d="M48 65h2M27 66h1M37 60h1"/>`

const leaves = `<g stroke="#227854">
    <path fill="#62d781" d="M40 39Q34 9 71 8Q73 38 40 39Z"/>
    <path fill="#3bb679" stroke="none" d="M42 37Q49 37 57 33Q69 27 69 11Z"/>
    <path fill="#b0e961" d="M39 41Q12 46 8 17Q39 12 39 41Z"/>
    <path fill="#83ce4d" stroke="none" d="M37 40Q18 41 11 21Z"/>
    <path d="M40 56Q35 31 56 22M40 43L23 29"/>
    <path stroke="#e2ffab" d="M19 22Q24 22 28 25M46 25Q48 20 54 17"/>
</g>`

const petals = Array.from(
    { length: 12 },
    (_, i) => `
    <g transform="rotate(${i * 30} 40 40)">
        <path fill="#ffdf47" stroke="#d57124" stroke-width="2.5" d="M33 23Q31 10 40 4Q49 10 47 23L40 29Z"/>
        <path fill="#ffaf2f" stroke="none" d="M35 22Q44 17 41 7Q46 13 46 22L40 27Z"/>
    </g>`,
).join('')

const stickers = {
    fern: `<g stroke="#197453">
        <path fill="#45c587" d="M34 71Q34 22 8 21Q7 33 22 36Q9 31 5 35Q10 46 25 47Q13 43 6 49Q14 59 28 59L33 71Z"/>
        <path fill="#83db58" d="M19 26Q8 18 13 5Q26 8 26 23Q27 11 34 8Q39 20 29 31Q38 20 44 23Q42 37 33 42Q39 35 45 37Q44 50 35 55L34 70Q29 38 19 26Z"/>
        <path d="M26 26Q34 46 34 72"/>
        <path fill="#a8e65b" d="M35 71Q45 60 46 40C46 9 75 14 75 30C75 44 56 46 56 34Q56 27 63 28Q66 29 65 33Q68 27 62 25Q53 24 53 39Q53 61 40 72Z"/>
        <path fill="#63cd71" d="M44 64Q50 45 72 47Q68 66 44 64Z"/>
        <path d="M44 64L59 55"/>
        <path stroke="#e1ffac" d="M16 12L19 17M53 23L56 21M13 51L19 53"/>
    </g>`,
    pine: `<rect x="28" y="51" width="13" height="22" rx="3" fill="#ba7040" stroke="#744138"/>
        <g stroke="#176356">
            <path fill="#239e79" d="M35 22L64 56Q66 60 61 60L44 59Q35 67 24 59L8 60Q4 59 7 55Z"/>
            <path fill="#47c285" d="M35 13L57 40Q60 44 56 44L42 43Q34 50 26 43L13 44Q9 44 12 40Z"/>
            <path fill="#77db82" d="M32 7Q35 2 38 7L51 26Q53 29 49 29L40 28Q35 33 29 28L21 29Q17 29 19 26Z"/>
            <path stroke="#c6ff99" d="M28 23L33 15M21 39L25 34M15 55L19 50"/>
        </g>
        <g transform="rotate(12 21 61)" stroke="#783e34" stroke-width="2.5">
            <path fill="#cf8245" d="M15 57Q21 51 27 57Q31 65 21 72Q11 65 15 57Z"/>
            <path d="M15 59Q18 62 21 59Q24 62 27 59M16 65Q21 69 26 65"/>
        </g>
        <g stroke="#783e34" transform="rotate(23 61 57)">
            <path fill="#dc8f54" d="M61 39Q70 40 71 48Q76 53 73 61Q74 69 67 71Q61 77 55 71Q48 69 49 61Q46 53 51 48Q52 40 61 39Z"/>
            <path fill="#ad5c34" d="M49 61Q55 66 61 60Q67 66 73 61Q74 69 67 71Q61 77 55 71Q48 69 49 61Z"/>
            <path d="M51 48Q55 52 61 47Q67 52 71 48M49 54Q52 58 55 54Q61 60 67 54Q71 58 73 54M61 63V67"/>
            <path stroke="#ffdd95" d="M57 45L59 44"/>
        </g>`,
    sunflower: `${petals}
        <circle cx="40" cy="40" r="19.5" fill="#7d3e36" stroke="#663136"/>
        <circle cx="39" cy="38" r="17" fill="#aa5733" stroke="none"/>
        <g stroke="#f29b4b" stroke-width="4">
            <path d="M34 30h.5M45 30h.5M29 39h.5M39 39h.5M49 39h.5M34 48h.5M45 48h.5"/>
        </g>
        <path stroke="#fff6ac" d="M38 11L37 14M22 18L23 21M11 39L14 38"/>
    `,
    pea: `<g transform="rotate(-34 40 40)" stroke="#1c7e56">
        <path d="M4 44Q38 -4 68 30L73 41Z" fill="#69cc59"/>
        <path fill="#2c9b5e" d="M4 44Q39 22 73 38Q58 72 4 44Z"/>
        ${[23, 40, 57]
            .map(
                (x, i) => `<g transform="translate(${x} ${i === 1 ? 36 : 39})">
            <circle r="10.4" fill="#8dd747" stroke-width="2.5"/>
            <circle cx="-1" cy="-2" r="7.7" fill="#b9ed58" stroke="none"/>
            <path stroke="#f9ffd5" d="M-5-3L-3-5"/>
        </g>`,
            )
            .join('')}
        <path fill="#6bda70" d="M4 44Q44 57 73 38Q57 77 4 44Z"/>
        <path stroke="#d8ff99" d="M33 53Q48 54 58 50"/>
        <path fill="#43b969" d="M67 30Q61 27 61 21Q68 22 71 28L76 25Q77 35 72 40Q67 34 60 35Q61 31 67 30Z"/>
    </g>`,
    pumpkin: `<path fill="#64be61" stroke="#36704a" d="M34 27Q38 18 31 10L42 7Q48 17 46 28Z"/>
        <path stroke="#36704a" d="M44 24Q62 21 58 14Q55 9 51 15Q49 21 65 18"/>
        <g stroke="#ae4425">
            <path fill="#f67a27" d="M19 26Q29 17 40 24Q53 16 62 26C84 25 79 70 55 66Q40 75 25 66C1 70-3 23 19 26Z"/>
            <path fill="#ffa629" d="M34 24C8 14 2 77 34 67H46C77 78 72 15 46 24Z"/>
            <ellipse cx="40" cy="47" rx="13" ry="25" fill="#ffc13b"/>
        </g>
        <path fill="#f07425" stroke="none" d="M29 54Q38 71 51 51Q49 70 40 70Q32 70 29 54"/>
        <path stroke="#fff1a6" stroke-width="4" d="M20 38Q22 32 25 31M34 39Q35 33 38 31"/>
    `,
    radish: `<g transform="rotate(27 40 40)">
        <g stroke="#25734f" fill="#8ada57">
            <path d="M38 35Q37 25 26 27Q15 28 16 20Q10 8 25 12Q36 10 38 27"/>
            <path fill="#47c674" d="M40 35Q32 2 45 4Q54 4 51 14Q52 20 45 25"/>
            <path d="M43 31Q47 15 59 17Q72 14 67 24Q67 31 58 29Q54 35 43 31Z"/>
            <path d="M26 19L40 32L57 24"/>
        </g>
        <path fill="#fff9e5" stroke="#a92951" d="M40 29C12 24 9 55 32 63Q39 66 38 72L35 76Q45 75 48 64C72 54 65 24 40 29Z"/>
        <path fill="#eb3657" stroke="none" d="M21 50Q18 29 40 31Q62 28 60 50Q55 58 41 55Q25 58 21 50"/>
        <path fill="#ff6270" stroke="none" d="M21 47Q20 30 40 31Q47 30 52 33Q57 45 42 50Q30 52 21 47"/>
        <path stroke="#ffdce6" stroke-width="4" d="M28 43Q29 38 34 37"/>
    </g>`,
    bee: `<path fill="#b1e7ff" stroke="#517ba9" d="M42 34Q27 13 42 7Q57 3 53 24Q67 9 72 22Q76 35 51 39Z"/>
        <path stroke="#fff" d="M42 16Q42 13 45 13M63 24L66 22"/>
        <path stroke="#563348" d="M16 35Q13 23 7 22M28 30Q28 19 23 16M32 58L30 67M44 60L43 68M55 60L57 65" stroke-width="4"/>
        <path fill="#493042" stroke="#493042" d="M68 43L77 47L68 52Z"/>
        <ellipse cx="47" cy="47" rx="24" ry="18" stroke="#593349" fill="#ffbe33"/>
        <ellipse cx="46" cy="43" rx="22" ry="13" stroke="none" fill="#ffe064"/>
        <path fill="#533247" stroke="none" d="M48 29Q57 48 46 65L38 64Q48 49 40 29ZM60 32Q68 48 59 63L65 59Q72 49 66 37Z"/>
        <circle cx="25" cy="45" r="19" stroke="#593349" fill="#ffcc3e"/>
        <ellipse cx="24" cy="42" rx="16" ry="14" fill="#ffe87d" stroke="none"/>
        ${face(24, 44, 0.9)}
    `,
    ladybug: `<g transform="translate(2 2) scale(.95) rotate(24 40 40)" stroke="#382542">
        ${mirror(`<path d="M21 41L10 35M20 51L8 52M25 60L16 68M32 20Q29 10 22 9" stroke-width="4"/>
            <circle cx="22" cy="9" r="2" fill="#382542"/>`)}
        <ellipse cx="40" cy="46" rx="26" ry="26" fill="#bf2144"/>
        <ellipse cx="40" cy="43" rx="25" ry="24" fill="#fb4961" stroke="none"/>
        <path d="M40 32V71"/>
        ${mirror(`<g fill="#382542" stroke="none">
            <circle cx="25" cy="41" r="5"/><circle cx="30" cy="56" r="5.5"/>
        </g>`)}
        <path stroke="#ffb0a7" stroke-width="4" d="M19 48L21 53"/>
        <ellipse cx="40" cy="25" rx="19" ry="15" fill="#544366"/>
        <ellipse cx="40" cy="26" rx="15" ry="11" fill="#ffe0bd" stroke="none"/>
        ${face(40, 25, 0.78)}
    </g>`,
    aphid: `<g stroke="#24634d">
        <path d="M26 58L19 69M41 60L39 71M54 58L63 68M17 34Q11 25 6 25M27 32Q27 21 18 15" stroke-width="4"/>
        <path d="M49 31L46 14M61 34L68 19" stroke-width="5"/>
        <path fill="#7ccf55" d="M22 43C37 34 37 20 54 21Q75 23 73 44Q73 66 48 64Q28 62 22 43Z"/>
        <path fill="#afec64" stroke="none" d="M25 44Q27 42 39 31Q51 17 65 29Q72 52 43 54Z"/>
        <path stroke="#589147" d="M42 36L45 37M54 43L57 43M55 54L59 53"/>
        <ellipse cx="25" cy="46" rx="18" ry="16" fill="#b0e960"/>
        <path stroke="#ecffbf" stroke-width="4" d="M46 30L52 27M17 37L20 36"/>
        ${face(24, 45, 0.89)}
    </g>`,
    butterfly: `<g stroke="#442943">
        ${mirror(`<path fill="#442943" d="M40 47Q30 22 16 28C-6 69 28 84 40 47Z"/>
            <path fill="#ffae35" stroke="none" d="M35 46Q29 33 17 40C1 63 31 70 35 46Z"/>
            <path fill="#442943" d="M38 50C-5 52 2 10 9 10Q30 10 38 40Z"/>
            <path fill="#ff7e33" stroke="none" d="M36 45Q10 44 14 16Q32 19 36 45"/>
            <path d="M36 44L14 27M24 33L14 36M36 47L20 62M37 37Q38 18 30 11" stroke-width="2.5"/>
            <circle fill="#442943" cx="30" cy="11" r="1.9"/>
            <path stroke="#fff9c8" d="M10 21h.2M10 29h.2M13 36h.2M13 56h.2M18 63h.2M25 65h.2"/>
        `)}
        <ellipse cx="40" cy="48" rx="5" ry="16" fill="#6d4564"/>
        <circle cx="40" cy="36" r="11.5" fill="#ffd384"/>
        ${face(40, 35, 0.59)}
    </g>`,
    pod: `<g transform="rotate(-34 40 40)" stroke="#1c7e56">
        <path d="M4 44Q37 -4 68 30L73 41Q56 73 4 44Z" fill="#69cc59"/>
        <path d="M4 44Q33 41 69 34Q40 27 4 44Z" fill="#2c9b5e"/>
        <path fill="#adf278" stroke="none" d="M16 46Q36 44 67 38Q47 59 16 46Z"/>
        <path stroke="#edffd3" d="M24 31Q38 24 43 24"/>
        <path fill="#43b969" d="M67 30Q61 27 61 21Q68 22 71 28L76 25Q77 35 72 40Q67 34 60 35Q61 31 67 30Z"/>
    </g>`,
    root: `<path fill="#bc7852" stroke="#814744" d="M8 26H72V60Q72 72 60 72H20Q8 72 8 60Z"/>
        <path stroke="#8c4e37" d="M17 56H19M64 42H65M49 65H51M17 32H18M55 34H58M29 63H30"/>
        <path stroke="#206d4a" stroke-width="5" d="M40 24V8"/>
        <g stroke="#ffebbe">
            <path d="M40 26Q40 39 39 44Q35 56 41 63" stroke-width="5"/>
            <path d="M40 29Q23 32 26 44L21 51M26 40L18 42M40 37Q54 38 51 47L58 57M51 47L46 54M39 46L31 54"/>
        </g>
        <path d="M7 24H73" stroke="#396c43" stroke-width="7"/>
        <path d="M7 24H73" stroke="#8bd35d"/>
    `,
    soil: `<path fill="#bb7447" stroke="#844541" d="M5 60Q5 45 15 43Q14 29 27 28Q42 9 57 33Q68 32 67 46Q77 47 75 60Q44 67 5 60Z"/>
        <path fill="#e8995a" stroke="none" d="M8 55Q10 45 17 45Q16 29 29 30Q42 12 55 35Q66 33 65 46Q50 29 32 42Q17 40 8 55"/>
        <path d="M19 51H21M23 38L26 36M34 55H37M43 31H44M46 45H48M59 54H63" stroke="#844541" stroke-width="4"/>
    `,
    nectar: `<path fill="#f4739a" stroke="#a5356a" d="M42 57Q56 36 74 42Q70 64 48 68Q40 78 32 68Q10 64 6 42Q24 36 42 57Z"/>
        <path stroke="#ffb8d0" d="M26 58L16 49M55 58L64 50"/>
        <path fill="#fc9c1c" stroke="#b95730" d="M40 6Q13 36 24 50C32 63 52 60 57 48Q64 35 40 6Z"/>
        <path fill="#ffdc3b" stroke="none" d="M40 9Q20 31 24 45Q50 58 52 27Z"/>
        <path stroke="#fff9d5" stroke-width="5" d="M31 37Q32 32 37 26"/>
    `,
    pollen: `<g stroke="#bf5e26" fill="#ffaf29">
        ${[
            [41, 24],
            [58, 47],
            [23, 49],
        ]
            .map(
                ([x, y]) => `<g transform="translate(${x} ${y})">
            <path d="M0-18V18M-18 0H18M-13-13L13 13M-13 13L13-13" stroke-width="5"/>
            <circle r="14"/>
            <circle cx="-2" cy="-3" r="10.5" fill="#ffe761" stroke="none"/>
            <path stroke="#e78d17" d="M5-4v1M-1 5h1"/>
            <path stroke="#fffbd2" d="M-7-3L-4-6"/>
        </g>`,
            )
            .join('')}
    </g>`,
    kernel: `<path fill="#c87540" stroke="#814041" d="M61 13Q24 9 13 33C-3 71 52 81 66 39Q72 25 61 13Z"/>
        <path fill="#f8ac55" stroke="none" d="M60 15Q24 11 15 34Q9 47 18 56Q50 65 60 15Z"/>
        <path stroke="#ffd579" d="M37 49Q49 42 55 29"/>
        <path stroke="#fff0b7" stroke-width="5" d="M23 36Q26 29 33 27"/>
    `,
    seed: `<g stroke="#794449">
        <path fill="#ffeba7" d="M47 34Q71 43 58 56Q51 64 63 72Q40 68 46 55Q54 42 39 43Z"/>
        <path fill="#d78745" d="M46 45Q11 74 10 38Q9 10 44 13L56 31Z"/>
        <path fill="#ffc767" d="M46 45L38 36L45 31L36 24L43 19L41 13Q70 2 68 28Q67 40 46 45Z"/>
        <path fill="#e8a951" stroke="none" d="M12 39Q11 15 38 15L34 22L40 31Q30 42 12 39"/>
        <path stroke="#ffe5a7" stroke-width="5" d="M20 31Q22 25 27 24"/>
    </g>`,
    sprout: leaves + soil,
    plant: `<g transform="translate(2 -3) scale(.95 .82)">${leaves}</g>
        <g stroke="#247859">
            <path stroke-width="4" d="M40 31V56"/>
            <path fill="#4dc873" d="M39 53Q10 60 5 37Q27 32 39 53Z"/>
            <path fill="#a4e855" d="M41 50Q49 28 75 32Q70 55 41 50Z"/>
            <path d="M21 44L40 54L59 41"/>
        </g>${soil}`,
    flower: `<g stroke="#347a50">
        <path d="M40 41V70" stroke-width="5"/>
        <path fill="#8fda5e" d="M40 68Q12 72 12 50Q32 47 40 68Z"/>
        <path fill="#52cb74" d="M40 66Q47 46 68 50Q67 70 40 66Z"/>
    </g>
        <path fill="#ff8fb4" stroke="#b93763" d="M28 16C31 1 50 1 52 16C71 12 76 34 58 39C64 56 44 61 40 49C29 64 10 52 21 38C2 31 10 9 28 16Z"/>
        <path stroke="#f65788" stroke-width="6" d="M40 29V18M40 29L56 25M40 29L49 43M40 29L31 43M40 29L24 25"/>
        <circle cx="40" cy="30" r="11" stroke="#bd593a" fill="#ffd345"/>
        <path stroke="#fff4a3" d="M36 28L38 26"/>
        <path stroke="#ffe1ea" d="M17 26L20 22M35 14L39 11"/>
    `,
    seeds: `<g stroke="#844041" transform="rotate(-10 40 40)">
        <path fill="#ffce7a" d="M17 7H61V66Q39 73 17 66Z"/>
        <path fill="#eda25e" stroke="none" d="M19 12H52L49 62H19V65Q34 69 59 65V11Z"/>
        <path fill="#ff8158" d="M16 7H62V18H16Z"/>
        <circle cx="38" cy="41" r="18" fill="#fff7da" stroke="none"/>
        <g transform="translate(22 28) scale(.4 .45)" stroke-width="5">${leaves}</g>
        <g fill="#bd7044">
            <path d="M43 68Q46 49 56 59Q61 68 43 68Z"/>
            <path d="M61 61Q58 43 69 48Q77 53 61 61Z"/>
        </g>
    </g>`,
    water: `<g stroke="#325b89">
        <rect x="41" y="21" width="31" height="32" rx="14" stroke-width="12"/>
        <rect x="41" y="21" width="31" height="32" rx="14" stroke="#50d4dc" stroke-width="6"/>
        <path fill="#4babbf" d="M36 44L12 21L9 27L28 59L39 58Z"/>
        <path fill="#79e6dd" d="M7 19L21 13Q24 28 9 33Q5 32 7 19Z"/>
        <path fill="#53cfcf" d="M26 27H62L65 62Q63 72 43 72Q21 72 22 62Z"/>
        <path fill="#399fbe" stroke="none" d="M24 60Q60 69 54 28H60L63 62Q59 71 43 70Q22 70 24 60"/>
        <rect x="23" y="23" width="41" height="10" rx="5" fill="#9ef6e5"/>
        <path stroke="#d3ffff" d="M31 28H40M30 40L29 45"/>
        <path fill="#72dbff" stroke-width="2.5" d="M9 39Q-1 56 10 55Q20 54 9 39Z"/>
        <path stroke="white" stroke-width="2" d="M8 50V49"/>
        ${face(44, 51, 0.88)}
    </g>`,
    sun: `<g stroke="#df7929" stroke-width="6">
        ${Array.from({ length: 10 }, (_, i) => `<path d="M40 5V10" transform="rotate(${i * 36} 40 40)"/>`).join('')}
    </g>
        <circle cx="40" cy="40" r="24" fill="#ffb72c" stroke="#e07424"/>
        <ellipse cx="40" cy="37" rx="22" ry="20" fill="#ffe359" stroke="none"/>
        <path stroke="#fff6ae" stroke-width="4" d="M26 29L30 26"/>
        ${face(40, 40, 1.12)}`,
}

export function art(id) {
    if (!Object.hasOwn(stickers, id)) return ''
    return `<svg viewBox="0 0 80 80" aria-hidden="true" xmlns="http://www.w3.org/2000/svg" fill="none" stroke-width="3.1" stroke-linejoin="round" stroke-linecap="round">${stickers[id]}</svg>`
}
