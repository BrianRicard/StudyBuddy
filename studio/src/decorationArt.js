const pieces = {
    lamp: `
        <ellipse cx="40" cy="66" rx="19" ry="6" fill="#f8a638"/>
        <path fill="#ffc340" d="M36 39H44V55Q58 58 58 64Q40 70 22 64Q22 58 36 55Z"/>
        <path stroke="#ffe7a0" d="M30 61L35 59"/>
        <path fill="#fff2ac" d="M27 13Q40 8 53 13L67 43Q40 54 13 43Z"/>
        <path fill="#ffcd53" stroke="none" d="M47 14L53 42Q30 45 16 41Q40 52 65 42L52 15Z"/>
        <path stroke="#fff" stroke-width="4" d="M26 31L31 19"/>
        <path d="M57 47V56"/><circle cx="57" cy="57" r="3.5" fill="#ff9d3e" stroke-width="2"/>
        <path stroke="#ffb642" stroke-width="4" d="M9 21L14 25M71 21L66 25M40 4V5"/> `,
    rocket: `
        <g transform="rotate(30 40 40)">
            <path fill="#ffbe30" d="M32 53Q26 62 40 75Q54 62 48 53Z"/>
            <path fill="#fff2ac" stroke="none" d="M36 57Q35 63 40 68Q45 63 44 57Z"/>
            <path fill="#ef4961" d="M25 37Q12 42 14 65L29 54H51L66 65Q68 42 55 37Z"/>
            <path fill="#8374a6" d="M29 51H51L49 58H31Z"/>
            <path fill="#fff5e7" d="M40 5Q16 20 26 52Q40 55 54 52Q64 20 40 5Z"/>
            <path fill="#e7c8c3" stroke="none" d="M49 18Q58 40 42 52L53 51Q59 32 49 18"/>
            <path fill="#f44858" d="M26 23Q29 12 40 5Q51 12 54 23Z"/>
            <circle cx="40" cy="37" r="9" fill="#56cce3"/>
            <path stroke="white" d="M36 36L39 33"/>
        </g> `,
    bear: `
        <ellipse cx="40" cy="56" rx="20" ry="16" fill="#d58558"/>
        <ellipse cx="40" cy="60" rx="10" ry="9" fill="#ffddb0" stroke="none"/>
        <g fill="#d58558">
            <circle cx="20" cy="18" r="11"/><circle cx="60" cy="18" r="11"/>
            <ellipse cx="22" cy="64" rx="10" ry="10"/><ellipse cx="58" cy="64" rx="10" ry="10"/>
        </g>
        <path fill="#ffc098" stroke="none" d="M14 18a6 6 0 1 0 12 0a6 6 0 1 0-12 0M54 18a6 6 0 1 0 12 0a6 6 0 1 0-12 0M17 64a5 5 0 1 0 10 0a5 5 0 1 0-10 0M53 64a5 5 0 1 0 10 0a5 5 0 1 0-10 0"/>
        <path fill="#f4a66d" d="M40 11C4 11 1 54 40 54S76 11 40 11Z"/>
        <path fill="#cb754e" stroke="none" d="M15 36Q38 57 64 32C63 56 20 60 15 36"/>
        <g stroke="none" fill="#422737">
            <circle cx="29" cy="30" r="3.7"/><circle cx="51" cy="30" r="3.7"/>
            <ellipse cx="40" cy="39" rx="10" ry="8" fill="#fff5e7"/>
            <ellipse cx="40" cy="36" rx="4" ry="3"/>
        </g>
        <path fill="none" stroke-width="2" d="M40 38V40Q37 44 35 41M40 40Q43 44 45 41"/> `,
    sprout: `
        <path fill="#40b687" d="M39 37Q36 12 69 8Q70 39 39 37Z"/>
        <path fill="#a0df69" d="M40 37Q11 41 8 15Q37 11 40 37Z"/>
        <path fill="none" d="M40 44Q38 31 56 21M39 37L23 26"/>
        <path fill="#ffb483" d="M17 44H63L58 66Q57 73 40 73Q23 73 22 66Z"/>
        <path fill="#e78061" stroke="none" d="M54 48L50 63Q47 71 24 67Q29 73 50 70Q56 69 57 65L61 48Z"/>
        <rect x="13" y="38" width="54" height="12" rx="5" fill="#ffdab1"/>
        <path stroke="#fff3dd" d="M20 43H30"/>
        <path stroke-width="5" d="M30 58V59M50 58V59"/>
        <path fill="none" d="M36 61Q40 66 44 61"/> `,
}

export function decorationArt(id) {
    if (!Object.hasOwn(pieces, id)) return ''
    return `<svg aria-hidden="true" viewBox="0 0 80 80" fill="none" stroke="#492b39" stroke-width="3.4" stroke-linejoin="round" stroke-linecap="round">${pieces[id]}</svg>`
}
