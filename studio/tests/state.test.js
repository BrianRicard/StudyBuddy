import { test } from 'node:test'
import assert from 'node:assert/strict'
import { defaults, restore, price, equip, reward, challenges, today, collections } from '../src/state.js'
import { createRoom, destinations } from '../src/room.js'

test('A completed quest grants stars just once per day', () => {
    const s = defaults()
    const before = s.stars
    for (const id in challenges) {
        assert.equal(reward(s, id), challenges[id].bonus)
        assert.equal(reward(s, id), 0)
    }
    assert.equal(s.stars, before + 16)
    assert.deepEqual(restore({ ...s, day: today() }), s)
    assert.deepEqual(restore({ ...s, day: 'yesterday' }), { ...s, done: [] })
})
test('The wallet guards a paid item, and owned styles can be reapplied for free', () => {
    const s = defaults()
    assert.equal(equip(s, 'rug', 'star'), false)
    assert.deepEqual(s, defaults())
    for (const id in challenges) reward(s, id)
    assert(equip(s, 'rug', 'star'))
    assert.equal(s.stars, 6)
    assert(equip(s, 'rug', 'peach'))
    assert.equal(price(s, 'rug', 'star'), 0)
    assert(equip(s, 'rug', 'star'))
    assert.equal(s.stars, 6)
    assert.equal(restore(s).rug, 'star')
})
test('Preferences are restored with safe defaults', () => {
    assert.deepEqual(
        restore({ theme: 'x', animal: null, hat: 'nonexistent', stars: -5, done: ['fake'], sound: false }),
        { ...defaults(), sound: false },
    )
})
test('Furniture and deck positions stay within the play space', () => {
    for (const id in challenges) assert(id in destinations)
    for (const {
        target: [x, z],
    } of Object.values(destinations)) {
        assert(Math.abs(x) < 4 && Math.abs(z) < 3.1)
    }
    for (let i = 0; i < 3; i++) {
        const s = Object.fromEntries(
            ['theme', 'rug', 'plant', 'wall'].map((key) => [key, collections[key][i][0]]),
        )
        const room = createRoom(s)
        assert(room.children.length <= 3)
        for (const child of room.children) {
            const g = child.geometry
            assert.equal(g.attributes.color.count, g.attributes.position.count)
            assert(g.attributes.position.array.every(Number.isFinite))
            g.dispose()
            child.material.dispose()
        }
    }
})

import { catalog, syncEarnings } from '../src/state.js'
import { games } from '../src/arcadeRules.js'
import { existsSync } from 'node:fs'
test('Every buddy, pet and wearable has a shelf picture, and paid IDs are unique across shops', () => {
    const sold = Object.values(catalog)
        .flat()
        .filter((i) => i.price)
    assert.equal(sold.length, new Set(sold.map((i) => i.id)).size)
    for (const slot of ['animal', 'pet', 'hat', 'backpack', 'shoes', 'outfit', 'charm', 'glasses']) {
        for (const item of catalog[slot]) {
            if (item.id !== 'none')
                assert(existsSync(new URL('../src/thumbs/' + item.id + '.webp', import.meta.url)), item.id)
        }
    }
})
test('Paid items cannot be loaded for free and character pins stay in the closet when swapping buddies', () => {
    const s = restore({
        stars: 70,
        animal: 'moon_wolf',
        hat: 'saturn',
        expansion: 'terrace',
        owned: ['nope'],
    })
    assert.equal(s.animal, 'bunny')
    assert.equal(s.hat, 'none')
    assert.equal(s.expansion, 'cottage')
    assert.deepEqual(s.owned, [])
    assert(!equip(s, 'animal', 'unknown'))
    assert(!equip(s, 'charm', 'fish_pin'))
    assert(equip(s, 'charm', 'carrot_pin'))
    assert(equip(s, 'animal', 'fox'))
    assert.equal(s.charm, 'none')
    assert(equip(s, 'animal', 'bunny'))
    assert(equip(s, 'charm', 'carrot_pin'))
    assert.equal(s.stars, 35)
    assert.equal(restore(s).charm, s.charm)
})
test('Profile earnings are credited once, even across reloads, rollbacks, and purchases', () => {
    const s = defaults()
    assert.equal(syncEarnings(s, 126), 126)
    assert(equip(s, 'expansion', 'terrace'))
    assert.equal(s.stars, 46)
    const reload = restore(s)
    for (const n of [126, 100, -1, 3.5, null, NaN]) assert.equal(syncEarnings(reload, n), 0)
    assert.equal(syncEarnings(reload, 137), 11)
    assert.equal(reload.stars, 57)
    assert.equal(reload.expansion, 'terrace')
    assert.equal(price(reload, 'expansion', 'terrace'), 0)
})
test('The three arcade rewards survive a reload and reset with the other daily quests', () => {
    const s = defaults()
    for (const { id, bonus } of games) assert.equal(reward(s, id), bonus)
    assert.equal(reward(s, 'not-a-game'), 0)
    const reload = restore({ ...s, day: today() })
    for (const { id } of games) assert.equal(reward(reload, id), 0)
    assert.equal(reload.stars, 29)
    assert.deepEqual(restore({ ...reload, day: 'yesterday' }).done, [])
})

test('A week of saving buys a buddy while smaller rewards stay within reach', () => {
    const accessories = ['hat', 'outfit', 'shoes', 'backpack', 'glasses', 'charm']
        .flatMap((slot) => catalog[slot]).filter((item) => item.id !== 'none')
    const prices = accessories.map((item) => item.price).filter(Boolean)
    assert.equal(accessories.length, 95)
    assert.equal(Math.min(...prices), 30)
    assert.equal(Math.max(...prices), 275)
    const s = defaults()
    // A perfect 20-word medium dictée and ten first-try table facts.
    const daily = 33 + 23
    syncEarnings(s, 3 * 33 + 2 * 23)
    assert(s.stars >= Math.min(...prices))
    assert(prices.every((cost) => cost < price(s, 'animal', 'axolotl')))
    assert(!equip(s, 'animal', 'axolotl'))
    syncEarnings(s, 7 * daily)
    assert(equip(s, 'animal', 'axolotl'))
    assert.equal(s.stars, 92)
})

test('An existing wallet and unlocks retain their value across repricing', () => {
    const old = { stars: 7, imported: 650, owned: ['moon_wolf', 'saturn', 'chick'],
        animal: 'moon_wolf', hat: 'saturn', pet: 'chick' }
    const s = restore(old)
    for (const key of ['animal', 'hat', 'pet']) {
        assert.equal(s[key], old[key])
        assert.equal(price(s, key, old[key]), 0)
    }
    assert.equal(syncEarnings(s, 650), 0)
    assert.equal(s.stars, 7)
})
