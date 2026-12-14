import assert from 'node:assert/strict'
import { chromium } from 'playwright-core'
import { readFile } from 'node:fs/promises'
import { starterFloor } from '../src/floor.js'
import { readSavedRoom, withCompletedHomework } from './completedHomework.mjs'

const html = await readFile(new URL('../dist/index.html', import.meta.url), 'utf8')
const browser = await chromium.launch({
    executablePath: process.env.CHROMIUM_PATH || '/usr/bin/chromium',
    args: ['--enable-unsafe-swiftshader', '--use-angle=swiftshader'],
})
try {
    const page = await browser.newPage({
        viewport: { width: 1280, height: 768 },
        hasTouch: true,
        reducedMotion: 'reduce',
    })
    const errors = []
    page.on('pageerror', (e) => errors.push(e.message))
    page.on('console', (m) => {
        if (m.type() === 'error') errors.push(m.text())
    })
    await page.route('https://clubhouse.invalid/', (route) =>
        route.fulfill({ body: html, contentType: 'text/html;charset=utf-8' }),
    )
    await withCompletedHomework(page)
    await page.goto('https://clubhouse.invalid/')
    const tap = (selector) => page.locator(selector).first().tap()
    const act = (key) => tap('[data-action=' + key + ']')
    const tool = (key) => tap('[data-floor=' + key + ']')
    const saved = () => readSavedRoom(page)
    await act('decorate')
    await act('floor')
    const area = await page.locator('#canvas').boundingBox()
    const client = await page.context().newCDPSession(page)
    function touch(type, x, y) {
        return client.send('Input.dispatchTouchEvent', {
            type,
            touchPoints:
                type === 'touchEnd' ? [] : [{ x: area.x + area.width * x, y: area.y + area.height * y }],
        })
    }
    async function drag(x, y, endX, status) {
        await touch('touchStart', x, y)
        await touch('touchMove', endX, y)
        await page.locator('#floorHint[data-status=' + status + ']').waitFor({ timeout: 5000 })
        await touch('touchEnd')
    }
    await drag(0.57, 0.63, 0.625, 'ok')
    const rug = (await saved()).floor.rug
    assert(rug.x > 1.1)
    // Drag the bed from the left wall onto the bookcase at the right wall.
    await drag(0.24, 0.68, 0.79, 'bad')
    assert.deepEqual((await saved()).floor.bed, starterFloor().bed)
    // Tap near two opposite corners on a tablet and a phone. The pot
    // should fit inside the rim, and its Decorate action must still work.
    await tap('[data-piece=plant]')
    await page.touchscreen.tap(area.x + area.width * 0.90, area.y + area.height * 0.89)
    const corner = (await saved()).floor.plant
    assert(corner.x > 4.45 && corner.z >= 3.5)
    await page.setViewportSize({ width: 390, height: 844 })
    const phone = await page.locator('#canvas').boundingBox()
    await page.touchscreen.tap(phone.x + phone.width * 0.07, phone.y + phone.height * 0.20)
    const plant = (await saved()).floor.plant
    assert(plant.x < -4.45 && plant.z <= -3.5)
    await act('finish')
    await tap('.pin.plant')
    await act('floor')
    await page.setViewportSize({ width: 1280, height: 768 })
    await tap('[data-piece=bed]')
    await tool('turn')
    await tap('[data-swatch="#a184ef"]')
    assert.equal((await saved()).floor.bed.r, 1)
    await tool('undo')
    assert.equal((await saved()).floor.bed.tint, undefined)
    await tool('redo')
    assert.equal((await saved()).floor.bed.tint, '#a184ef')
    await tap('[data-plan="1"]')
    assert.deepEqual((await saved()).floor, starterFloor())
    await tap('[data-piece=desk]')
    await tool('turn')
    await act('finish')
    await tap('.pin.desk')
    await page.locator('#scene[data-phase=seated]').waitFor()
    await act('perform')
    await act('close')
    await act('decorate')
    await act('arrange')
    await tap('[data-gift=mini_game]')
    assert.equal((await saved()).stars, 20)
    await tap('[data-gift=cancel]')
    assert.equal((await saved()).layout.nightstand, 'lamp')
    await tap('[data-gift=mini_game]')
    await tap('[data-gift=confirm]')
    await act('undo')
    assert.equal((await saved()).stars, 5)
    assert.equal((await saved()).layout.nightstand, 'lamp')
    await act('redo')
    await page.reload()
    assert.equal((await saved()).layout.nightstand, 'mini_game')
    assert.equal((await saved()).floor.desk.r, 1)
    await act('decorate')
    await act('floor')
    await tap('[data-plan="2"]')
    await tap('[data-piece=tv]')
    await tool('clockwise')
    assert.equal((await saved()).floor.tv.r, 3)
    await act('finish')
    await tap('.pin.tv')
    await act('arcade')
    await tap('[data-arc=exit]')
    await act('decorate')
    await act('floor')
    await tap('[data-plan="0"]')
    assert.deepEqual((await saved()).floor.rug, rug)
    assert.deepEqual((await saved()).floor.plant, plant)
    assert.equal((await saved()).floor.bed.tint, '#a184ef')
    assert.equal((await saved()).layout.nightstand, 'lamp')
    await tool('reset')
    assert.deepEqual((await saved()).floor, starterFloor())
    await tool('undo')
    await act('finish')
    await tap('.pin.bed')
    await act('perform')
    await act('close')
    assert.deepEqual(errors, [])
    console.log(
        'Passed touch dragging, invalid drops, rotation, undo/redo, three persistent layouts, gift purchases, reading, math and TV after moving.',
    )
} finally {
    await browser.close()
}
