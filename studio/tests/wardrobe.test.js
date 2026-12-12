import assert from 'node:assert/strict'
import test from 'node:test'
import { avatars, createBuddy } from '../src/buddy.js'
import { dress, wardrobe } from '../src/wardrobe.js'

const starters = ['cap', 'wizard', 'tophat', 'crown', 'headphones']
const outfit = {
    animal: 'crystal_dragon',
    hat: 'berry_beret',
    outfit: 'sailor',
    shoes: 'high_tops',
    glasses: 'readers',
    backpack: 'satchel',
    charm: 'gem_pin',
}

test('every slot has free options, priced upgrades and unique inventory IDs', () => {
    const ids = new Set()
    for (const options of Object.values(wardrobe)) {
        assert.equal(options[0].id, 'none')
        assert.equal(options[0].price, 0)
        assert.ok(options.slice(1).some((item) => item.price === 0 && !item.animals))
        assert.deepEqual(
            new Set(options.map((item) => item.rarity)),
            new Set(['common', 'rare', 'epic', 'legendary']),
        )
        for (const item of options.slice(1)) {
            assert.ok(!ids.has(item.id), item.id)
            ids.add(item.id)
            assert.ok(item.label && item.id !== 'none')
            assert.ok(Number.isSafeInteger(item.price) && item.price >= 0)
            for (const id of item.animals ?? []) assert.ok(avatars.some((a) => a.id === id))
        }
    }
    for (const id of starters) assert.equal(wardrobe.hat.find((item) => item.id === id).price, 0)
    for (const { id } of avatars) assert.ok(wardrobe.charm.some((item) => item.animals?.includes(id)))
})

test('every item builds a visible cel mesh on each of its attachment points', () => {
    const rigs = new Map()
    for (const [slot, options] of Object.entries(wardrobe)) {
        for (const { id, animals } of options.slice(1)) {
            const animal = animals?.[0] ?? 'bunny'
            if (!rigs.has(animal)) rigs.set(animal, createBuddy(animal))
            const rig = rigs.get(animal)
            const material = rig.root.getObjectByName('BodyShape').material
            dress(rig, { animal, [slot]: id })
            const shapes = []
            rig.root.traverseVisible((node) => {
                if (node.isMesh && node.parent.name.startsWith(id)) shapes.push(node)
            })
            const wings = id === 'cherub' || id === 'fairy'
            assert.equal(shapes.length, { outfit: 3, shoes: 2, backpack: wings ? 3 : 1 }[slot] ?? 1, id)
            for (const { geometry, material: paint } of shapes) {
                assert.equal(paint, material, id)
                const { position, color, normal } = geometry.attributes
                assert.ok(
                    position.count > 0 && position.count === color.count && color.count === normal.count,
                    id,
                )
                for (const attribute of [position, normal, color])
                    assert.ok(attribute.array.every(Number.isFinite), id)
            }
        }
    }
})

test('try-ons release only replaced pieces, keep owned hats and restore the natural wings and collar', () => {
    const rig = createBuddy(outfit.animal)
    const get = (name) => rig.root.getObjectByName(name)
    const baseMaterial = get('HeadShape').material
    const originalHat = get('wizardShape').geometry
    const disposed = []
    baseMaterial.addEventListener('dispose', () => disposed.push('material'))
    originalHat.addEventListener('dispose', () => disposed.push('wizard'))
    dress(rig, outfit)
    assert.equal(get('NaturalWings').visible, false)
    assert.equal(get('Collar').visible, false)
    const pieces = [
        'berry_beret',
        'sailor',
        'sailorArmL',
        'sailorArmR',
        'high_topsFootL',
        'high_topsFootR',
        'readers',
        'satchel',
        'gem_pin',
    ]
    for (const name of pieces) {
        get(name + 'Shape').geometry.addEventListener('dispose', () => disposed.push(name))
    }
    dress(rig, { ...outfit })
    assert.deepEqual(disposed, [])
    dress(rig, { ...outfit, hat: 'wizard' })
    assert.deepEqual(disposed, ['berry_beret'])
    assert.ok(get('wizard').visible)
    dress(rig, { ...outfit, hat: 'cap', charm: 'carrot_pin' })
    assert.equal(get('carrot_pin'), undefined)
    assert.equal(get('gem_pin'), undefined)
    assert.equal(get('wizard').visible, false)
    assert.ok(get('cap').visible)
    dress(rig, { animal: outfit.animal, hat: 'removed' })
    assert.equal(get('cap').visible, false)
    assert.ok(get('NaturalWings').visible && get('Collar').visible)
    assert.deepEqual(disposed.sort(), pieces.sort())
})

test('accessories follow animated joints during movement and seated activities', () => {
    const rig = createBuddy(outfit.animal)
    dress(rig, outfit)
    const joints = {
        berry_beret: 'Head',
        readers: 'Head',
        gem_pin: 'Head',
        sailor: 'Body',
        satchel: 'Body',
        sailorArmR: 'ArmR',
        sailorArmL: 'ArmL',
        high_topsFootR: 'FootR',
        high_topsFootL: 'FootL',
    }
    for (const [mood, activity] of [
        ['walk'],
        ['celebrate'],
        ['think', 'desk'],
        ['wave', 'tv'],
        ['idle', 'bed'],
    ]) {
        rig.update(0.81, mood, 0.5, activity, activity ? 1 : 0)
        rig.root.updateMatrixWorld()
        for (const [id, joint] of Object.entries(joints)) {
            const node = rig.root.getObjectByName(id)
            assert.equal(node.parent.name, joint)
            assert.ok(node.matrixWorld.elements.every(Number.isFinite))
        }
    }
})

test('wing packs flap in mirrored pairs, tuck in for a seat and return to their standing pose', () => {
    const rig = createBuddy('bunny')
    const get = (name) => rig.root.getObjectByName(name)
    for (const backpack of ['fairy', 'cherub']) {
        dress(rig, { animal: 'bunny', outfit: 'sakura', backpack })
        const left = get(backpack + 'WingL')
        const right = get(backpack + 'WingR')
        rig.update(0)
        const before = left.rotation.y
        rig.update(0.26, 'celebrate', 0.26)
        assert.notEqual(left.rotation.y, before)
        assert.equal(left.rotation.y, -right.rotation.y)
        rig.update(0.26, 'idle', 0, 'desk', 1)
        const seated = get('FootR').position.z
        assert.ok(get(backpack).scale.z < 1)
        rig.update(0.35, 'idle', 0, 'desk', 1)
        assert.equal(get('FootR').position.z, seated)
        rig.update(0)
        assert.equal(get('FootR').position.z, 0)
        assert.equal(get(backpack).scale.z, 1)
        assert.equal(left.rotation.y, before)
    }
})
