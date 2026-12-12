import assert from 'node:assert/strict'
import test from 'node:test'
import { finishPractice, homework, localDay, mergePractice } from '../src/homework.js'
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

test('Only valid partial counts resume, and fresh progress wins over stale tabs', () => {
    const day = today()
    const data = { day, practiceProgress: { dictee: 2, tables: 1, tv: 3 }, homeworkCelebrated: true }
    const s = restore(data)
    assert.deepEqual(s.practiceProgress, { dictee: 2, tables: 1 })
    assert.equal(s.homeworkCelebrated, true)
    assert.equal(homework(s).tasks[0].resume, true)
    assert.equal(homework(s).completed, 0)
    assert.equal(mergePractice(s, { day, practiceProgress: { dictee: 1, tables: 4 } }, day), true)
    assert.deepEqual(s.practiceProgress, { dictee: 2, tables: 4 })
    finishPractice(s, 'dictee')
    assert.equal(mergePractice(s, data, day), false)
    assert.deepEqual(s.practiceProgress, { tables: 4 })
    assert.equal(mergePractice(s, { day, homeworkDone: ['tables'] }, day), true)
    assert.deepEqual(s.practiceProgress, {})
    assert.equal(homework(s).locked, false)
    const tomorrow = restore({ ...data, day: 'another day' })
    assert.deepEqual(tomorrow.practiceProgress, {})
    assert.equal(tomorrow.homeworkCelebrated, false)
    for (const dictee of [-1, '1', 0, 1.5, 3, 99]) {
        assert.deepEqual(restore({ day, practiceProgress: { dictee, tables: 5 } }).practiceProgress, {})
    }
})

test('A native assignment uses the parent label and native progress only', () => {
    const state = { homeworkDone: ['dictee'], practiceProgress: { tables: 2 } }
    const ledger = {
        day: localDay(),
        dictee: { target: 1, done: 0, label: 'Week 6', progress: 5, total: 9 },
        tables: { target: 1, done: 0, resume: true },
    }
    const { tasks } = homework(state, { homework: ledger })
    assert.equal(tasks[0].resume, true)
    assert.equal(tasks[0].label, 'Week 6')
    assert.equal(tasks[0].progress, 5)
    assert.equal(tasks[1].resume, true)
    assert.equal(tasks[1].progress, 0)
})
