import { test } from 'node:test'
import assert from 'node:assert/strict'
import * as T from 'three'
import { createEnvironment, resolveEnvironment, upgrades } from '../src/environment.js'
import { deckOffset, sideOffset } from '../src/floor.js'
import { createRoom, frameFurniture, spotAnchors } from '../src/room.js'
import { catalog, defaults, equip, restore, reward, syncEarnings } from '../src/state.js'

test('Local daylight and seasons follow the clock unless the child chooses a scene', () => {
    for (const [hour, daylight] of [
        [4, 'night'],
        [5, 'dawn'],
        [8, 'day'],
        [17, 'dusk'],
        [20, 'night'],
    ]) {
        const date = new Date(2026, 5, 21, hour)
        assert.equal(resolveEnvironment(defaults(), date).daylight, daylight)
    }
    for (const [month, season] of [
        [2, 'spring'],
        [5, 'summer'],
        [8, 'autumn'],
        [11, 'winter'],
        [1, 'winter'],
    ]) {
        assert.equal(resolveEnvironment({}, new Date(2026, month, 1)).season, season)
    }
    const scene = { daylight: 'dawn', season: 'winter', weather: 'snow' }
    assert.deepEqual(resolveEnvironment(scene, new Date(2026, 6, 1, 12)), scene)
    const date = new Date(2026, 8, 1, 12)
    assert.deepEqual(
        resolveEnvironment({ daylight: 'bad', season: 'bad', weather: 'bad' }, date),
        resolveEnvironment({}, date),
    )
})

test('The offline forecast changes every four hours, including over local midnight', () => {
    for (const [month, precipitation] of [
        [6, 'rain'],
        [11, 'snow'],
    ]) {
        const weather = (hour, minute) =>
            resolveEnvironment({}, new Date(2026, month, 1, hour, minute)).weather
        const seen = new Set()
        for (let hour = 0; hour < 48; hour += 4) {
            const current = weather(hour, 0)
            assert.equal(current, weather(hour + 3, 59))
            assert.notEqual(current, weather(hour + 4, 0))
            seen.add(current)
        }
        assert.deepEqual(seen, new Set(['clear', 'sunshower', precipitation]))
    }
})

test('Room choices share one inventory and the deck can be unlocked with learning stars', () => {
    const inventory = Object.values(catalog).flat()
    for (const [key, choices] of Object.entries(upgrades)) {
        assert.equal(choices[0].price, 0)
        assert.equal(choices[0].id, defaults()[key])
        for (const choice of choices) {
            assert.equal(inventory.filter((item) => item.id === choice.id).length, 1)
            if (['daylight', 'weather', 'season'].includes(key)) assert.equal(choice.price, 0)
            else if (choice !== choices[0]) assert.ok(choice.price > 0)
        }
    }
    const state = defaults()
    const price = upgrades.expansion.find(({ id }) => id === 'terrace').price
    assert.equal(equip(state, 'expansion', 'terrace'), false)
    reward(state, 'desk')
    syncEarnings(state, price - state.stars)
    assert(equip(state, 'expansion', 'terrace'))
    assert.equal(state.stars, 0)
    assert.equal(restore(state).expansion, 'terrace')
    assert(equip(state, 'expansion', 'cottage'))
    assert(equip(state, 'expansion', 'terrace'))
    assert.equal(state.stars, 0)
})

test('Upgrades preserve seat and pet contact, walkable deck and a clear close-up', () => {
    for (const i of [0, 1, 2]) {
        const room = createRoom({
            ...defaults(),
            deskStyle: upgrades.deskStyle[i].id,
            bedStyle: upgrades.bedStyle[i].id,
            tvStyle: upgrades.tvStyle[i].id,
            expansion: i ? 'terrace' : 'cottage',
        })
        assert.equal(room.children.length, 2)
        const height = (x, z) =>
            new T.Raycaster(new T.Vector3(x, 4, z), new T.Vector3(0, -1, 0)).intersectObject(room)[0]?.point.y
        assert.ok(Math.abs(height(-0.68, -1.705 - deckOffset) - 0.772) < 0.01)
        assert.ok(Math.abs(height(-1.41 - sideOffset, 2.24) - 1.156) < 0.015)
        if (i) {
            assert.ok(Math.abs(height(-1.62, 4.48 + deckOffset) - 0.24) < 0.01)
            for (const x of [-0.5, 0, 1]) {
                for (const z of [3.8, 4.5, 5]) assert.ok(Math.abs(height(x, z + deckOffset) - 0.114) < 0.01)
            }
            for (const activity of ['desk', 'tv']) {
                assert(frameFurniture(room, activity))
                assert.equal(height(0, 4.5 + deckOffset), undefined)
            }
            assert(frameFurniture(room))
            assert.ok(height(0, 4.5 + deckOffset) > 0)
        } else assert.equal(height(0, 4.5 + deckOffset), undefined)
        for (const { geometry, material } of room.children) {
            assert(geometry.attributes.position.array.every(Number.isFinite))
            geometry.dispose()
            material.dispose()
        }
    }
})

test('The window throttles updates, respects reduced motion and leaves the avatar studio evenly lit', () => {
    const scene = new T.Scene()
    const hemi = new T.HemisphereLight()
    const key = new T.DirectionalLight()
    const fill = new T.DirectionalLight()
    // Canvas commands are inert here. Inspect actual Three.js texture versions and lights.
    const noop = () => {}
    const canvas = {
        getContext: () => ({
            canvas,
            createLinearGradient: () => ({ addColorStop: noop }),
            beginPath: noop,
            ellipse: noop,
            fill: noop,
            fillRect: noop,
            arc: noop,
            stroke: noop,
            moveTo: noop,
            lineTo: noop,
        }),
    }
    const environment = createEnvironment({ scene, hemi, key, fill, canvas })
    const pane = scene.children.find((object) => object.material?.map?.isCanvasTexture)
    const patch = scene.children.find((object) => object.material?.map?.isDataTexture)
    const lamp = scene.children.find((object) => object.isPointLight)
    const state = { ...defaults(), daylight: 'night', weather: 'snow', season: 'winter' }
    environment.sync(state)
    environment.update({ time: 0 })
    const version = pane.material.map.version
    const moonlight = key.color.clone()
    assert.ok(lamp.intensity > 0)
    environment.update({ time: 0.01 })
    assert.equal(pane.material.map.version, version)
    environment.update({ time: 0.2 })
    assert.ok(pane.material.map.version > version)
    environment.sync({ ...state, layout: { ...state.layout, nightstand: 'sprout', desk: 'lamp' } })
    assert.equal(lamp.position.x, spotAnchors.desk[0])
    assert.ok(Math.abs(lamp.position.z - (spotAnchors.desk[2] - deckOffset + 0.18)) < 1e-6)
    environment.update({ time: 2, reduced: true })
    const frozen = pane.material.map.version
    const brightness = lamp.intensity
    const glow = patch.material.opacity
    environment.update({ time: 60, reduced: true })
    assert.equal(pane.material.map.version, frozen)
    assert.equal(lamp.intensity, brightness)
    assert.equal(patch.material.opacity, glow)
    environment.sync({ ...state, studio: true })
    assert.equal(pane.visible, false)
    assert.equal(patch.visible, false)
    assert.equal(lamp.intensity, 0)
    assert.ok(!moonlight.equals(key.color))
    environment.sync(state)
    assert.ok(moonlight.equals(key.color))
    assert(pane.visible)
})
