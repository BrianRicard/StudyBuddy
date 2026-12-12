import { dailyPractice } from './practiceRounds.js'

// The native lesson ledger is authoritative in the app. Browser practice is
// deliberately separate and cannot grant progress on an Android profile.
export const subjects = ['dictee', 'tables']

export function localDay(date = new Date()) {
    const pad = (value) => String(value).padStart(2, '0')
    return [date.getFullYear(), pad(date.getMonth() + 1), pad(date.getDate())].join('-')
}

const count = (n) => Number.isSafeInteger(n) && n >= 0
export function homework(state, profile, day = localDay()) {
    const ledger = profile?.homework
    const ready = !profile || (ledger?.day === day &&
        subjects.every((id) => count(ledger[id]?.target) && count(ledger[id]?.done)) &&
        subjects.some((id) => ledger[id].target > 0))
    const tasks = subjects.map((id) => {
        const { target, done, label, progress, total, resume } = profile && ready
            ? ledger[id]
            : {
                target: 1, done: !profile && state.homeworkDone.includes(id) ? 1 : 0,
                progress: state.practiceProgress?.[id] || 0, total: dailyPractice(id).length,
            }
        const partial = count(progress) && count(total) && progress > 0 && progress < total
        return {
            id, target, done: Math.min(done, target), complete: done >= target,
            label: typeof label === 'string' ? label : '',
            resume: resume === true || partial,
            progress: partial ? progress : 0, total: partial ? total : 0,
        }
    }).filter((task) => task.target > 0)
    const completed = tasks.filter((t) => t.complete).length
    return { ready, tasks, completed, locked: completed < tasks.length }
}

export function finishPractice(state, id) {
    if (!subjects.includes(id) || state.homeworkDone.includes(id)) return false
    state.homeworkDone.push(id)
    delete state.practiceProgress[id]
    return true
}

// Same-day progress only moves forward. Keep counts, never a child's spelling
// or a guess. A partial round cannot unlock anything, even in a malformed save.
export function mergePractice(state, saved, day) {
    if (saved?.day !== day) return false
    let changed = false
    for (const id of subjects) {
        if (state.homeworkDone.includes(id)) continue
        if (Array.isArray(saved.homeworkDone) && saved.homeworkDone.includes(id)) {
            finishPractice(state, id)
            changed = true
            continue
        }
        const n = saved.practiceProgress?.[id]
        if (count(n) && n > (state.practiceProgress[id] || 0) && n < dailyPractice(id).length) {
            state.practiceProgress[id] = n
            changed = true
        }
    }
    return changed
}
