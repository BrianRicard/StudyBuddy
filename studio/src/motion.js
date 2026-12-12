// Either Android's in-app setting or the browser preference can limit motion.
const media = matchMedia('(prefers-reduced-motion: reduce)')
let native = false
export const reduced = Object.assign(new EventTarget(), { matches: media.matches })
function sync() {
    const next = native || media.matches
    document.body.classList.toggle('still', next)
    if (next === reduced.matches) return
    reduced.matches = next
    reduced.dispatchEvent(new Event('change'))
}
export function nativeMotion(value) {
    native = Boolean(value)
    sync()
}
media.addEventListener('change', sync)
