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
        const { target, done } = profile && ready
            ? ledger[id]
            : { target: 1, done: !profile && state.homeworkDone.includes(id) ? 1 : 0 }
        return { id, target, done: Math.min(done, target), complete: done >= target }
    }).filter((task) => task.target > 0)
    const completed = tasks.filter((t) => t.complete).length
    return { ready, tasks, completed, locked: completed < tasks.length }
}

export function finishPractice(state, id) {
    if (!subjects.includes(id) || state.homeworkDone.includes(id)) return false
    state.homeworkDone.push(id)
    return true
}
