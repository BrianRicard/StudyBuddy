import assert from 'node:assert/strict'
import { chromium } from 'playwright-core'
import { preview } from 'vite'
import { once } from 'node:events'
import { quickPractice } from '../src/quickPractice.js'
import { withCompletedHomework } from './completedHomework.mjs'

const host = '127.0.0.1'
const server = await preview({ preview: { host, port: 0, open: false } })
const browser = await chromium.launch({
    executablePath: process.env.CHROMIUM_PATH || '/usr/bin/chromium',
    args: ['--enable-unsafe-swiftshader', '--use-angle=swiftshader'],
})
try {
    const page = await browser.newPage({
        viewport: { width: 1280, height: 800 },
        deviceScaleFactor: 0.5,
        hasTouch: true,
    })
    const errors = []
    page.on('pageerror', (e) => errors.push(e.message))
    page.on('console', (m) => {
        if (m.type() === 'error') errors.push(m.text())
    })
    const url = 'http://' + host + ':' + server.httpServer.address().port
    const extraRequests = []
    page.on('request', (req) => {
        if (req.resourceType() !== 'document' && req.url().startsWith('http')) extraRequests.push(req.url())
    })
    await withCompletedHomework(page)
    await page.goto(url)
    assert.equal(await page.locator('template#licenses').count(), 1)
    const click = (selector) => page.locator(selector).click()
    const action = (key) => click('[data-action="' + key + '"]')
    const pick = (id) => click('aside [data-value="' + id + '"]')
    const pin = (id) => click('.pin.' + id)
    const answer = (id, right = true) => {
        const { correct, options } = quickPractice(id)
        const index = (options.indexOf(correct) + (right ? 0 : 1)) % options.length
        return click(`[data-answer="${id}"][data-index="${index}"]`)
    }
    const money = async (n) =>
        assert.equal((await page.locator('#balance').innerText()).match(/[0-9]+/)[0], String(n))
    const checkActivity = async (seat, actionLabel) => {
        const active = page.locator('#scene[data-seat="' + seat + '"][data-phase=seated]')
        await active.waitFor()
        assert.equal(await page.isVisible('#pins'), false)
        const scene = await active.boundingBox()
        const card = await page.locator('dialog[open]').boundingBox()
        assert(scene.x + scene.width <= card.x + 1 || scene.y + scene.height <= card.y + 1)
        assert.equal((await page.innerText('[data-action=perform]')).trim(), actionLabel)
        await action('perform')
        assert.equal(await active.isVisible(), true)
    }
    const checkRoom = async () => {
        await page.locator('#scene:not([data-seat])').waitFor()
        assert(await page.isVisible('#pins'))
        assert(!(await page.isVisible('#modal')))
    }
    await click('#audio')
    await money(20)
    await pin('desk')
    await checkActivity('desk', 'Write')
    await answer('desk', false)
    assert.match(await page.innerText('#result'), /Try another/)
    await answer('desk')
    await click('dialog .primary')
    await checkRoom()
    await money(35)
    // Exercise Skip while the walk is still in progress. On a slow renderer
    // the buddy can arrive before Playwright sees two stable frames.
    await page.locator('.pin.books').evaluate((books) => {
        books.click()
        const skip = document.querySelector('#skip')
        if (skip.hidden) throw new Error('Missing Skip walk button')
        skip.click()
    })
    await answer('books')
    await click('button[aria-label=Close]')
    await money(50)
    await action('decorate')
    await pick('star')
    await action('revert')
    await money(50)
    await pick('star')
    await click('[data-buy="rug"]')
    await money(20)
    await action('arrange')
    const spot = (name, container = '#spots') => page.locator(container + ' [data-spot="' + name + '"]')
    const item = async (name, expected) => {
        for (const parent of ['#spots', '#itemList'])
            assert.equal(await spot(name, parent).getAttribute('data-item'), expected)
    }
    await spot('bookshelf').click()
    await spot('nightstand', '#itemList').press('Enter')
    await item('nightstand', 'bear')
    await item('bookshelf', 'lamp')
    await spot('wardrobe').dragTo(spot('desk'))
    await item('desk', 'rocket')
    assert.equal(await page.locator('[data-spot][aria-pressed=true]').count(), 0)
    await action('undo')
    await item('desk', 'sprout')
    await action('restore')
    await item('nightstand', 'lamp')
    await action('undo')
    await item('nightstand', 'bear')
    await action('finish')
    await money(20)
    await action('decorate')
    await pick('moon')
    await action('quests')
    await page.emulateMedia({ reducedMotion: 'reduce' })
    await page.locator('body.still').waitFor()
    // A trip to the desk must not leave the unpaid deck active on Home.
    await action('decorate')
    await action('upgrades')
    await pick('terrace')
    assert(await page.isVisible('.trial'))
    await pin('desk')
    await click('button[aria-label=Close]')
    await checkRoom()
    assert.equal(await page.evaluate(() => window.clubhouseBack()), false)
    await action('decorate')
    await action('arrange')
    await click('[data-gift=mini_puppy]')
    await page.keyboard.press('Escape')
    assert.equal(await page.locator('.trial').count(), 0)
    await page.keyboard.press('Escape')
    await page.locator('body[data-panel=quests]').waitFor()
    await money(20)
    // Hit the bed mesh itself, away from its label.
    const room = await page.locator('#canvas').boundingBox()
    await page.mouse.click(room.x + room.width * 0.29, room.y + room.height * 0.59)
    await page.locator('dialog[open]').waitFor()
    assert.equal(await page.innerText('#title'), 'Story time')
    await checkActivity('bed', 'Turn page')
    await answer('bed')
    await click('button[aria-label=Close]')
    await checkRoom()
    await pin('tv')
    await checkActivity('tv', 'Jump')
    await action('arcade')
    await click('[data-arc=cloud-hop]')
    await click('[data-arc=pause]')
    await click('[data-arc=resume]')
    await page.keyboard.press('Escape')
    await click('[data-arc=exit]')
    await checkRoom()
    await pin('tv')
    await click('[data-practice="tv"]')
    await answer('tv')
    await click('button[aria-label=Close]')
    await money(50)
    await checkRoom()
    assert.match(await page.innerText('h1'), /You did it/)
    await action('decorate')
    await pick('galaxy')
    await action('back')
    await pin('closet')
    await pick('fox')
    await click('[data-category="hat"]')
    await pick('wizard')
    const model = await page.locator('#canvas').boundingBox()
    await page.mouse.move(model.x + 30, model.y + model.height / 2)
    await page.mouse.down()
    await page.mouse.move(model.x + 400, model.y + model.height / 2, { steps: 5 })
    await page.mouse.up()
    await action('spin')
    await action('in')
    await action('reset')
    await click('[data-mood="celebrate"]')
    await action('back')
    await page.reload()
    await money(50)
    assert.equal(await page.getAttribute('#audio', 'aria-label'), 'Enable sounds')
    assert.equal(await page.getAttribute('body', 'data-theme'), 'galaxy')
    await pin('plant')
    assert.equal(await page.getAttribute('[data-value="star"]', 'aria-pressed'), 'true')
    await page.setViewportSize({ width: 390, height: 844 })
    await action('arrange')
    await item('nightstand', 'bear')
    await spot('nightstand').click()
    await page.keyboard.press('Escape')
    assert.equal(await spot('nightstand').getAttribute('aria-pressed'), 'false')
    assert(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth))
    // Verify a touch drag and the tap that follows it without a second click.
    const source = await spot('desk').boundingBox()
    const dest = await spot('bookshelf').boundingBox()
    const touch = await page.context().newCDPSession(page)
    for (let i = 0; i <= 5; i++) {
        const x = source.x + source.width / 2 + ((dest.x - source.x) * i) / 5
        const y = source.y + source.height / 2 + ((dest.y - source.y) * i) / 5
        await touch.send('Input.dispatchTouchEvent', {
            type: i ? 'touchMove' : 'touchStart',
            touchPoints: [{ x, y }],
        })
    }
    await touch.send('Input.dispatchTouchEvent', { type: 'touchEnd', touchPoints: [] })
    await touch.detach()
    await item('bookshelf', 'sprout')
    await page.locator('[data-action=finish]').tap()
    await page.locator('[data-action=decorate]').waitFor()
    await pin('closet')
    assert.equal(await page.getAttribute('[data-value=fox]', 'aria-pressed'), 'true')
    await click('[data-category=hat]')
    assert.equal(await page.getAttribute('[data-value=wizard]', 'aria-pressed'), 'true')
    for (const id of ['cap', 'headphones', 'crown', 'none', 'tophat']) await pick(id)
    await click('[data-category=animal]')
    await pick('bunny')
    assert(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth))
    await action('back')
    assert(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth))
    await page.locator('.pin.tv').tap()
    await checkActivity('tv', 'Jump')
    await page.keyboard.press('Escape')
    await checkRoom()
    await pin('bed')
    await checkActivity('bed', 'Turn page')
    await click('[data-view=studio]')
    assert(!(await page.isVisible('#modal')))
    await action('back')
    await checkRoom()
    await money(50)
    await page.setViewportSize({ width: 800, height: 360 })
    await action('pets')
    await pick('dragon')
    assert(await page.locator('.closetGrid').evaluate((grid) =>
        grid.clientHeight > grid.querySelector('button').offsetHeight))
    await click('#audio')
    const notes = await page.evaluate(() => {
        const played = []
        const original = OscillatorNode.prototype.start
        OscillatorNode.prototype.start = function (...args) {
            played.push(this.frequency.value)
            original.apply(this, args)
        }
        document.querySelector('[data-mood=pet]').click()
        OscillatorNode.prototype.start = original
        return played.filter((_, i) => i % 2 === 0)
    })
    assert.deepEqual(notes, [294, 440, 588, 880])
    await action('revert')
    assert.equal(await page.getAttribute('[data-value=kitten]', 'aria-pressed'), 'true')
    await money(50)
    assert.deepEqual(extraRequests, [])
    await page.addInitScript(() => {
        HTMLCanvasElement.prototype.getContext = () => null
    })
    await page.reload()
    assert.match(await page.innerText('[role=alert]'), /WebGL 2/)
    assert.deepEqual(errors, [])
    console.log(
        'Passed room, activities, rewards, item placement, drag, undo, persistence, reduced motion, avatar studio and phone layout.',
    )
} finally {
    await browser.close()
    server.httpServer.close()
    await once(server.httpServer, 'close')
}
