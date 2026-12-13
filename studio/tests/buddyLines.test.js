import test from 'node:test'
import assert from 'node:assert/strict'
import { matchesTask, reminderTasks, requestLine, saying } from '../src/buddyLines.js'
import { homework } from '../src/homework.js'

const day = '2026-12-13'
const profile = {
    pending: ['reading', 'tables', 'dictee'],
    homework: { day, dictee: { done: 0, target: 1 }, tables: { done: 1, target: 2 } },
}
const plan = homework({}, profile, day)

test('reminders distinguish parent assignments, automatic suggestions and play locks', () => {
    assert.deepEqual(reminderTasks(plan, profile), ['reading', 'tables', 'dictee'])
    assert.deepEqual(reminderTasks(plan, profile, true), ['tables', 'dictee'])
    for (const pending of [[], null, undefined, ['unknown', '__proto__', 'constructor']]) {
        const auto = { next: 'tables', pending }
        assert.deepEqual(reminderTasks(plan, auto), [])
        assert.deepEqual(reminderTasks(plan, auto, true), ['dictee', 'tables'])
    }
    const web = homework({ homeworkDone: ['tables'] }, null, day)
    assert.deepEqual(reminderTasks(web, null), [])
    assert.deepEqual(reminderTasks(web, null, true), ['dictee'])
})

test('a stale day, missing ledger, finished or exempt subject never produces a false request', () => {
    for (const p of [homework({}, profile, '2026-12-14'), homework({}, {}, day)]) {
        assert.deepEqual(reminderTasks(p, profile), [])
        assert.deepEqual(reminderTasks(p, profile, true), [])
    }
    const unlocked = homework({}, { homework: {
        day, dictee: { done: 0, target: 0 }, tables: { done: 2, target: 2 },
    } }, day)
    assert.deepEqual(reminderTasks(unlocked, profile), ['reading'])
    assert.deepEqual(reminderTasks(unlocked, profile, true), [])
})

test('any pending task, including a specific lab through the desk hub, is on task', () => {
    assert(matchesTask('tables', profile.pending))
    assert(matchesTask('dictee', profile.pending))
    assert(matchesTask('mathLabs', ['grammar', 'fractionsLab']))
    assert(!matchesTask('mathLabs', ['math']))
    assert(!matchesTask('math', ['tables']))
    assert(!matchesTask('wordGarden', ['dictee']))
})

test('each plan mode has a short English and French request, including the next variant', () => {
    const modes = ['math', 'mathChallenge', 'tables', 'dictee', 'reading', 'poems', 'atelier', 'conjugation',
        'grammar', 'dailyMix', 'clockLab', 'moneyLab', 'geometryLab', 'fractionsLab', 'wordProblemsLab']
    assert.deepEqual(reminderTasks(plan, { pending: modes }), modes)
    for (const id of modes) for (const n of [0, 1]) {
        const en = requestLine(id, n, false), fr = requestLine(id, n, true)
        assert.notEqual(en, fr)
        for (const text of [en, fr]) assert.match(text, /^[^<>]{1,100}$/)
    }
    assert.notEqual(requestLine('reading', 0, true), requestLine('reading', 1, true))
})

test('idle lines cycle through health tips and sayings in both room languages', () => {
    for (const french of [false, true]) {
        const lines = Array.from({ length: 10 }, (_, n) => saying(n, french))
        assert.equal(new Set(lines).size, lines.length)
        assert.equal(lines[0], saying(10, french))
        assert.match(lines[0], french ? /eau/ : /water/)
        assert.match(lines[1], french ? /oiseau/ : /bird/)
    }
})
