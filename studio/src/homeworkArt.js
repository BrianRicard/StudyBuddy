// Small inline stationery illustrations for the homework list.
const notebook = `<g transform="rotate(-9 31 31)">
 <rect x="11" y="10" width="39" height="48" rx="6" fill="#157c7c"/>
 <rect x="11" y="7" width="39" height="47" rx="6" fill="#36bfab"/>
 <rect x="18" y="10" width="29" height="41" rx="3.5" fill="#fffdf4"/>
 <path d="M23 22h17m-17 7h17m-17 7h12m-12 7h8" stroke="#8dcfc9" stroke-width="2.5" stroke-linecap="round"/>
 <path d="M9 17h7M9 26h7M9 35h7M9 44h7" stroke="#26536e" stroke-width="3" stroke-linecap="round"/>
</g>
<g transform="rotate(32 46 38)">
 <path d="M41 22h10v24l-5 9-5-9Z" fill="#f4a13b" stroke="#a76031" stroke-width="1.5"/>
 <path d="M42 23h5v23h-5Z" fill="#ffdb62"/>
 <path d="M41 23v-4q0-3 3-3h4q3 0 3 3v4Z" fill="#f57886"/>
 <path d="M41 23h10" stroke="#fff5d9" stroke-width="3"/>
 <path d="M42 46h8l-4 8Z" fill="#ffe6ce"/>
 <path d="M44 51h4l-2 4Z" fill="#55334a"/>
</g>`
const cards = `<g transform="rotate(-13 26 30)">
 <rect x="7" y="9" width="38" height="43" rx="7" fill="#d87554"/>
 <rect x="7" y="6" width="38" height="43" rx="7" fill="#ffab6f"/>
 <path d="M14 15h12" stroke="#ffeacf" stroke-width="3.4" stroke-linecap="round"/>
</g>
<g transform="rotate(10 38 36)">
 <rect x="18" y="15" width="39" height="42" rx="7" fill="#523599"/>
 <rect x="18" y="12" width="39" height="42" rx="7" fill="#8f72ec"/>
 <rect x="21" y="15" width="33" height="34" rx="5" fill="#fff6e9"/>
 <path d="M30 25l15 15m0-15L30 40" stroke="#704fcb" stroke-width="5.5" stroke-linecap="round"/>
</g>`
export function homeworkArt(id) {
    return `<svg class="stationery" viewBox="0 0 64 64" aria-hidden="true">${id === 'dictee' ? notebook : cards}</svg>`
}
