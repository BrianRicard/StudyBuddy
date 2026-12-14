import { requests, sayings } from './voiceLines.js'

export function saying(index, french) {
    return sayings[index % sayings.length][french ? 1 : 0]
}

export function requestLine(id, index, french) {
    const lines = requests[id]
    return lines[index % lines.length][french ? 1 : 0]
}

// The Android "next" shortcut can include automatic reviews. Use only
// unfinished parent tasks for detours, and the actual unlock list for locks.
export function reminderTasks(plan, profile, locked = false) {
    if (!plan.ready) return []
    const required = plan.tasks.filter((t) => !t.complete).map((t) => t.id)
    const assigned = Array.isArray(profile?.pending) ? profile.pending.filter((id) =>
        Object.hasOwn(requests, id) && (!['dictee', 'tables'].includes(id) || required.includes(id)),
    ) : []
    if (!locked) return assigned
    return [...new Set([...assigned.filter((id) => required.includes(id)), ...required])]
}

export function matchesTask(route, tasks) {
    return tasks.includes(route) || (route === 'mathLabs' && tasks.some((id) => id.endsWith('Lab')))
}
