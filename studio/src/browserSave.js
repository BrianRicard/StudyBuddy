import { catalog, restore, reward, unlock } from './state.js'
import { mergePractice } from './homework.js'

const settings = [...Object.keys(catalog), 'sound', 'living']
const placement = ['floor', 'layout', 'plans', 'plan']
const changed = (a, b) => JSON.stringify(a) !== JSON.stringify(b)

// Base is what this tab last saw, not necessarily what another tab saved.
// Replay each new reward and purchase against the latest balance exactly once.
// Never add the two star balances or trust a stale tab's spending limit.
export function mergeRoomChanges(base, local, saved) {
    const room = restore(saved)
    room.day = local.day
    mergePractice(room, local, local.day)
    for (const id of local.done) {
        if (base.day !== local.day || !base.done.includes(id)) reward(room, id)
    }
    let rejected = false
    for (const id of local.owned) {
        if (!base.owned.includes(id) && !unlock(room, id)) rejected = true
    }

    // A passive tab must not revert decorations. Keep a floor, its furniture
    // and saved plans together. Never place a purchase that just failed.
    if (!rejected) {
        for (const key of settings) if (base[key] !== local[key]) room[key] = local[key]
        if (placement.some((key) => changed(base[key], local[key]))) {
            for (const key of placement) room[key] = local[key]
        }
    }
    if (base.garden.active !== local.garden.active) room.garden.active = local.garden.active
    local.garden.plots.forEach((plot, i) => {
        if (changed(base.garden.plots[i], plot)) room.garden.plots[i] = plot
    })
    return { room, rejected }
}

// Browser-only, one shared storage key per origin. Serialize read/merge/write
// where Web Locks are available. Offline files and older browsers may only
// support the synchronous localStorage fallback.
export function browserRoom(state, key, day, onChange) {
    const snapshot = () => JSON.stringify({ ...state, day: day() })
    let base = snapshot()
    let pending = false
    function sync(room, rejected = false) {
        const homework = mergePractice(state, room, day())
        const wallet = state.stars !== room.stars || changed(state.owned, room.owned) || changed(state.done, room.done)
        if (wallet) {
            state.stars = room.stars
            state.owned.splice(0, state.owned.length, ...room.owned)
            // An open arcade picker retains the same completion list.
            state.done.splice(0, state.done.length, ...room.done)
        }
        if (rejected) {
            for (const key of [...settings, ...placement]) state[key] = room[key]
        }
        base = snapshot()
        if (homework || wallet || rejected) onChange({ homework, wallet, rejected })
    }

    function flush() {
        if (!pending) return
        pending = false
        let latest
        try {
            latest = localStorage.getItem(key)
        } catch {
            return
        }
        let next = snapshot()
        let merged
        if (latest && latest !== base) {
            let saved
            try {
                saved = JSON.parse(latest)
            } catch {
                // Replace a malformed save on the next successful write.
            }
            if (saved) {
                merged = mergeRoomChanges(JSON.parse(base), JSON.parse(next), saved)
                next = JSON.stringify(merged.room)
            }
        }
        try {
            if (latest !== next) localStorage.setItem(key, next)
        } catch {
            return // Still playable if storage is unavailable.
        }
        if (merged) sync(merged.room, merged.rejected)
        else base = next
    }

    window.addEventListener('storage', (event) => {
        if (pending || event.key !== key || !event.newValue) return
        let saved
        try {
            // A more recent event or a local write may have overtaken this one.
            if (localStorage.getItem(key) !== event.newValue) return
            saved = JSON.parse(event.newValue)
        } catch {
            return
        }
        if (saved?.day === day()) sync({ ...restore(saved), day: saved.day })
    })
    window.addEventListener('pagehide', flush)

    return function save() {
        if (pending) return
        pending = true
        if (navigator.locks) navigator.locks.request(key, flush).catch(flush)
        else flush()
    }
}
