import assert from 'node:assert/strict'
import { readFile } from 'node:fs/promises'
import { chromium } from 'playwright-core'
import { readSavedRoom } from './completedHomework.mjs'

const html = await readFile(new URL('../dist/index.html', import.meta.url), 'utf8')
const browser = await chromium.launch({
    executablePath: process.env.CHROMIUM_PATH || '/usr/bin/chromium',
    args: ['--enable-unsafe-swiftshader', '--use-angle=swiftshader'],
})
try {
    const page = await browser.newPage({
        viewport: { width: 1280, height: 800 }, locale: 'fr-CA', hasTouch: true, reducedMotion: 'reduce',
    })
    const errors = []
    page.on('pageerror', (error) => errors.push(error.message))
    const url = 'https://closet.invalid/'
    await page.route(url, (route) => route.fulfill({ body: html, contentType: 'text/html;charset=utf-8' }))
    await page.addInitScript(() => {
        const key = 'studybuddy-studio-v1'
        if (!localStorage.getItem(key)) localStorage.setItem(key, JSON.stringify({
            day: new Date().toDateString(), homeworkDone: ['dictee', 'tables'], stars: 90, sound: false,
            outfit: 'overalls', glasses: 'bloom_specs', shoes: 'flower_clogs', backpack: 'garden_basket',
            owned: ['overalls', 'bloom_specs', 'flower_clogs', 'garden_basket'],
        }))
    })
    const click = (selector) => page.locator(selector).evaluate((button) => button.click())
    const count = (filter) => page.locator('[data-closet=' + filter + '] span').textContent()
    await page.goto(url)
    await click('nav [data-view=studio]')
    await click('[data-category=hat]')
    await click('[data-closet=shop]')
    assert.equal(await count('all'), '19')
    assert.equal(await count('mine'), '6')
    assert.equal(await count('shop'), '13')
    assert.equal(await page.locator('.collectible').count(), 13)
    assert.equal(await page.locator('[data-value=none]').count(), 0)
    assert.match(await page.innerText('[data-closet=shop]'), /Boutique/)
    await click('[data-value=octopus_hat]')
    assert.equal(await page.locator('[data-buy=hat]').count(), 0)
    await click('[data-closet=mine]')
    assert.equal(await page.locator('.trial').count(), 0)
    assert.equal(await page.locator('[data-value=none]').count(), 1)
    await click('[data-closet=shop]')
    await click('[data-value=straw_hat]')
    assert.equal((await readSavedRoom(page)).stars, 90)
    if (process.env.SHOTS) {
        await page.waitForTimeout(1000)
        await page.screenshot({ path: process.env.SHOTS + '/closet.png' })
    }
    await page.locator('[data-buy=hat]').tap()
    const purchased = await readSavedRoom(page)
    assert.equal(purchased.hat, 'straw_hat')
    assert.equal(purchased.stars, 40)
    assert.equal(await count('mine'), '7')
    assert.equal(await count('shop'), '12')
    assert.equal(await page.getAttribute('[data-closet=mine]', 'aria-pressed'), 'true')
    await click('[data-value=none]')
    await click('[data-value=straw_hat]')
    assert.equal((await readSavedRoom(page)).stars, 40)
    await click('[data-closet=shop]')
    await click('[data-category=animal]')
    assert.equal(await page.locator('.collectible').count(), 6)
    await click('[data-value=crystal_dragon]')
    for (const [width, height] of [[1024, 600], [390, 844], [320, 568]]) {
        await page.setViewportSize({ width, height })
        assert(await page.evaluate(() => {
            const grid = document.querySelector('.closetGrid')
            return document.documentElement.scrollWidth <= innerWidth &&
                grid.clientHeight >= grid.querySelector('button').offsetHeight &&
                grid.clientWidth >= grid.scrollWidth
        }), 'Scrollable shop at ' + width)
        if (process.env.SHOTS) await page.screenshot({ path: process.env.SHOTS + '/closet-' + width + '.png', fullPage: true })
    }
    assert.deepEqual(errors, [])
    console.log('Passed bilingual wardrobe filters, preview, unlock, free re-equip and tablet/phone layout.')
} finally {
    await browser.close()
}
