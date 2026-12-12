import { chromium } from 'playwright-core'
import assert from 'node:assert/strict'
import { readFile } from 'node:fs/promises'
import { withCompletedHomework } from './completedHomework.mjs'

const html = await readFile(new URL('../dist/index.html', import.meta.url), 'utf8')
const browser = await chromium.launch({
    executablePath: process.env.CHROMIUM_PATH || '/usr/bin/chromium',
    args: ['--enable-unsafe-swiftshader', '--use-angle=swiftshader'],
})
try {
    const page = await browser.newPage({
        viewport: { width: 1280, height: 800 },
        deviceScaleFactor: 0.5,
        hasTouch: true,
        reducedMotion: 'reduce',
    })
    const errors = []
    page.on('pageerror', (e) => errors.push(e.message))
    page.on('console', (e) => {
        if (e.type() === 'error') errors.push(e.text())
    })
    await page.route('https://garden.invalid/', (r) =>
        r.fulfill({ body: html, contentType: 'text/html;charset=utf-8' }),
    )
    await withCompletedHomework(page)
    await page.goto('https://garden.invalid/')
    const tap = (selector) => page.locator(selector).tap()
    const saved = () => page.evaluate(() => JSON.parse(localStorage.getItem('studybuddy-studio-v1')))
    const go = () => tap('nav [data-view=garden]')
    const pick = (id) => tap('aside [data-pick=' + id + ']')
    const act = (id) => tap('aside [data-garden=' + id + ']')
    const step = async (n) => {
        const { active, plots } = (await saved()).garden
        assert.equal(plots[active]?.step, n)
    }
    const hasText = async (selector, regexp) => assert.match(await page.locator(selector).innerText(), regexp)
    const cdp = await page.context().newCDPSession(page)
    async function dragTo(id) {
        const position = async (name) => {
            const { x, y, width, height } = await page.locator('[data-pin=' + name + ']').boundingBox()
            return { x: x + width / 2, y: y + height / 2 }
        }
        const from = await position('left'),
            to = await position(id)
        const touch = (type, point) =>
            cdp.send('Input.dispatchTouchEvent', { type, touchPoints: point ? [point] : [] })
        await touch('touchStart', from)
        await touch('touchMove', { x: (from.x + to.x) / 2, y: from.y - 10 })
        await touch('touchMove', to)
        // Hold at the destination so Chromium recognizes a drop. A fast
        // synthetic flick can consume the next tap as a fling cancellation.
        await page.waitForTimeout(180)
        await touch('touchEnd')
    }

    await go()
    await tap('[data-seed=pumpkin]')
    await act('plant')
    await pick('sun')
    await step(0)
    await hasText('.gardenFeedback', /moisture/)
    await tap('[data-pin=water]')
    await tap('[data-pin=root]')
    await pick('sun')
    await pick('butterfly')
    await step(3)
    await hasText('.gardenFeedback', /beetle/)
    await pick('ladybug')
    await pick('bloom')
    await pick('pollen')
    await tap('[data-pin=left]')
    await step(6)
    await hasText('.gardenFeedback', /tiny fruit/)
    await tap('[data-plot="1"]')
    await tap('[data-seed=pea]')
    await act('plant')
    await page.reload()
    await go()
    await step(0)
    await tap('[data-plot="0"]')
    await step(6)
    await dragTo('right')
    await step(7)
    await pick('ripen')
    await step(8)
    await pick('flower')
    await step(9)
    assert.equal((await saved()).stars, 35)
    await act('gifts')
    await tap('[data-gift=harvest_pumpkin]')
    assert.equal((await saved()).layout.nightstand, 'harvest_pumpkin')
    await tap('[data-action=finish]')
    await go()
    await act('again')
    await step(undefined)
    await tap('[data-plot="1"]')
    for (const id of ['water', 'root', 'sun', 'ladybug', 'bloom', 'pollen']) await pick(id)
    await pick('right')
    await step(6)
    await tap('[data-pin=left]')
    await step(7)
    await act('guide')
    await tap('[data-species=radish]')
    await tap('[data-phase="5"]')
    await hasText('.plantNote', /pods/)
    await tap('[data-guide=types]')
    await tap('[data-guess=Flowers]')
    await hasText('.gardenFeedback', /Try again/)
    for (const [plant, choice] of [
        ['Fern', 'Spores'],
        ['Pine', 'Cones'],
        ['Sunflower', 'Flowers'],
    ]) {
        assert.equal(await page.locator('aside h2').innerText(), plant)
        await tap('[data-guess=' + choice + ']')
        await hasText('.plantNote', /You found it/)
        await act('compare')
    }
    await tap('[data-guide=bugs]')
    for (const bug of ['ladybug', 'butterfly', 'aphid', 'bee']) await tap('[data-insect=' + bug + ']')
    await page.keyboard.press('Escape')
    await step(7)
    await page.keyboard.press('Escape')
    assert.equal(await page.locator('body').getAttribute('data-view'), 'room')
    await page.setViewportSize({ width: 390, height: 844 })
    await go()
    await pick('ripen')
    await pick('peas')
    await step(9)
    await tap('[data-plot="2"]')
    await tap('[data-seed=radish]')
    assert(await page.evaluate(() => document.body.scrollWidth <= innerWidth))
    await page.emulateMedia({ reducedMotion: 'no-preference' })
    await act('plant')
    await tap('[data-pin=water]')
    await step(1)
    await page.reload()
    assert.equal((await saved()).stars, 50)
    assert.equal((await saved()).layout.nightstand, 'harvest_pumpkin')
    assert.deepEqual(errors, [])
    console.log(
        'Passed garden touch, pollen drag, tap alternatives, plot saves, gifts, field guide, back and mobile play.',
    )
} finally {
    await browser.close()
}
