import test from 'node:test'
import assert from 'node:assert/strict'
import { mergeRoomChanges } from '../src/browserSave.js'
import { defaults, equip, reward, today } from '../src/state.js'

const fresh = () => ({ ...defaults(), day: today() })

test('Two stale tabs keep both rewards, merge their homework, and cannot earn twice', () => {
    const base = fresh()
    const one = fresh()
    const two = fresh()
    reward(one, 'desk')
    one.homeworkDone.push('tables')
    one.theme = 'ocean'
    reward(two, 'bed')
    two.practiceProgress.dictee = 1
    const { room } = mergeRoomChanges(base, two, one)
    assert.equal(room.stars, 29)
    assert.deepEqual(room.done, ['desk', 'bed'])
    assert.equal(room.theme, 'ocean')
    assert.deepEqual(room.practiceProgress, { dictee: 1 })
    assert.deepEqual(room.homeworkDone, ['tables'])
    assert.deepEqual(mergeRoomChanges(base, two, room).room, room)
})

test('Same purchase costs once, different purchases are both kept if affordable', () => {
    const base = fresh()
    const one = fresh()
    const two = fresh()
    assert(equip(one, 'rug', 'pond'))
    assert(equip(two, 'rug', 'pond'))
    const same = mergeRoomChanges(base, two, one)
    assert.equal(same.room.stars, 5)
    assert.deepEqual(same.room.owned, ['pond'])
    for (const id of ['desk', 'books', 'bed', 'tv']) reward(two, id)
    assert(equip(two, 'wall', 'rainbow'))
    const { room, rejected } = mergeRoomChanges(base, two, one)
    assert.equal(rejected, false)
    assert.equal(room.stars, 1)
    assert.deepEqual(room.owned, ['pond', 'rainbow'])
    assert.equal(room.rug, 'pond')
    assert.equal(room.wall, 'rainbow')
})

test('A stale purchase cannot overspend or equip an unowned item', () => {
    const base = fresh()
    const one = fresh()
    const two = fresh()
    assert(equip(one, 'rug', 'pond'))
    assert(equip(two, 'wall', 'rainbow'))
    const { room, rejected } = mergeRoomChanges(base, two, one)
    assert.equal(rejected, true)
    assert.deepEqual(room, one)
})

test('Garden gifts pay only once per species, even on a new day', () => {
    const base = fresh()
    const one = fresh()
    const two = fresh()
    one.day = base.day = 'yesterday'
    reward(one, 'desk')
    one.owned.push('harvest_pea')
    one.stars += 5
    one.garden.plots[0] = { kind: 'pea', step: 1 }
    two.owned.push('harvest_pea', 'harvest_pumpkin')
    two.stars += 10
    two.garden.plots[1] = { kind: 'pumpkin', step: 1 }
    reward(two, 'bed')
    const { room } = mergeRoomChanges(base, two, one)
    assert.deepEqual(room.done, ['bed'])
    assert.deepEqual(room.owned, ['harvest_pea', 'harvest_pumpkin'])
    assert.equal(room.stars, 39)
    assert.deepEqual(room.garden.plots, [one.garden.plots[0], two.garden.plots[1], null])
})
