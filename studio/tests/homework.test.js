import assert from 'node:assert/strict'
import test from 'node:test'
import { finishPractice, homework, localDay } from '../src/homework.js'
import { defaults, restore, today } from '../src/state.js'

test('Only distinct completed practice rounds count toward today’s browser unlock', () => {
    const s = defaults()
    s.done = ['desk', 'books', 'tv']
    assert.equal(homework(s).completed, 0)
    assert.equal(finishPractice(s, 'desk'), false)
    assert.equal(finishPractice(s, 'dictee'), true)
    assert.equal(finishPractice(s, 'dictee'), false)
    assert.equal(homework(s).locked, true)
    assert.equal(finishPractice(s, 'tables'), true)
    assert.equal(homework(s).locked, false)
    const data = { ...s, living: false, day: today() }
    assert.equal(homework(restore(data)).locked, false)
    const tomorrow = restore({ ...data, day: 'a previous day' })
    assert.equal(tomorrow.living, false)
    assert.equal(homework(tomorrow).completed, 0)
    assert.equal(restore({}).living, true)
    assert.deepEqual(restore({ ...data, homeworkDone: ['tv', 'tables', 'tables'] }).homeworkDone, ['tables'])
})

test('A native profile waits for valid counts for its local day, regardless of browser state', () => {
    const s = { homeworkDone: ['dictee', 'tables'] }
    const day = localDay(new Date(2026, 0, 4, 0, 1))
    assert.equal(day, '2026-01-04')
    const dictee = { target: 2, done: 3 }
    const tables = { target: 1, done: 1 }
    for (const value of [null, {}, { day, dictee }, { day: '2026-01-03', dictee, tables },
        { day, dictee, tables: { target: 1, done: -1 } },
        { day, dictee: { target: 0, done: 0 }, tables: { target: 0, done: 0 } }]) {
        const plan = homework(s, { homework: value }, day)
        assert.equal(plan.ready, false)
        assert.equal(plan.locked, true)
    }
    const plan = homework(s, { homework: { day, dictee, tables } }, day)
    assert.equal(plan.ready, true)
    assert.equal(plan.tasks[0].done, 2)
    assert.equal(plan.locked, false)
})

test('A parent can set one specific subject and require multiple complete sessions', () => {
    const tables = { target: 3, done: 2 }
    const profile = { homework: { day: localDay(), dictee: { target: 0, done: 3 }, tables } }
    const pending = homework(defaults(), profile)
    assert.deepEqual(pending.tasks.map((item) => item.id), ['tables'])
    assert.equal(pending.locked, true)
    tables.done++
    assert.equal(homework(defaults(), profile).locked, false)
})
