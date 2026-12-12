import assert from 'node:assert/strict'
import { readFile } from 'node:fs/promises'
import { chromium } from 'playwright-core'
import { dailyPractice } from '../src/practiceRounds.js'

const html = await readFile(new URL('../dist/index.html', import.meta.url), 'utf8')
const browser = await chromium.launch({
    executablePath: process.env.CHROMIUM_PATH || '/usr/bin/chromium',
    args: ['--enable-unsafe-swiftshader', '--use-angle=swiftshader'],
})
try {
    const page = await browser.newPage({ viewport: { width: 1280, height: 800 }, hasTouch: true, reducedMotion: 'reduce' })
    const errors = []
    page.on('pageerror', (e) => errors.push(e.message))
    await page.route('https://room.invalid/', (r) => r.fulfill({ body: html, contentType: 'text/html;charset=utf-8' }))
    // Keep both the child's date and the exercise generator stable across midnight.
    const morning = new Date(2026, 6, 5, 9)
    await page.clock.setFixedTime(morning)
    await page.goto('https://room.invalid/')
    const tap = (s) => page.locator(s).tap()
    const saved = () => page.evaluate(() => JSON.parse(localStorage.getItem('studybuddy-studio-v1')))
    const locked = () => page.locator('body').evaluate((el) => el.hasAttribute('data-locked'))
    const input = page.locator('.homePractice [name=answer]')
    const answer = async (value) => {
        await input.fill(value)
        await input.press('Enter')
    }
    const close = () => tap('dialog [data-action=close][aria-label]')
    assert(await locked())
    for (const sel of ['#canvas', '.pin.desk', 'nav button:first-child']) {
        assert.deepEqual(await page.locator(sel).evaluate((el) => {
            const css = getComputedStyle(el)
            return [css.webkitTapHighlightColor, css.userSelect]
        }), ['rgba(0, 0, 0, 0)', 'none'])
    }
    const area = await page.locator('#canvas').boundingBox()
    for (let i = 0; i < 2; i++) await page.touchscreen.tap(area.x + area.width * .48, area.y + area.height * .78)
    assert.equal(await page.evaluate(() => getSelection().toString()), '')
    await tap('.living')
    assert.equal((await saved()).living, false)
    await tap('.pin.tv')
    await page.locator('.homeworkPrompt').waitFor()
    await close()
    await tap('nav [data-view=garden]')
    await tap('dialog [data-homework=dictee]')
    assert.notEqual(await input.evaluate((el) => getComputedStyle(el).userSelect), 'none')
    await answer('oops')
    assert.ok(await page.innerText('[data-feedback]'))
    await tap('[data-peek]')
    const words = dailyPractice('dictee', morning)
    assert.equal(await page.innerText('[data-practice-prompt]'), words[0].answer)
    await answer(words[0].answer)
    await close()
    assert.deepEqual((await saved()).homeworkDone, [])
    await tap('aside [data-homework=dictee]')
    for (const card of words) await answer(card.answer)
    await tap('dialog .primary[data-action=close]')
    await page.reload()
    assert.equal(await page.locator('.living').getAttribute('aria-pressed'), 'false')
    assert.deepEqual((await saved()).homeworkDone, ['dictee'])
    assert(await locked())
    await tap('aside .quest.tv')
    await tap('dialog [data-homework=tables]')
    for (const card of dailyPractice('tables', morning)) await answer(card.answer)
    await tap('dialog .primary[data-action=close]')
    assert.equal(await locked(), false)
    await tap('.pin.tv')
    await page.locator('[data-action=arcade]').waitFor()
    await close()
    await tap('nav [data-view=garden]')
    await page.locator('body[data-view=garden]').waitFor()
    await page.clock.setFixedTime(new Date(2026, 6, 6, 9))
    await page.evaluate(() => document.dispatchEvent(new Event('visibilitychange')))
    await page.locator('body[data-locked][data-view=room]').waitFor()
    assert.deepEqual((await saved()).homeworkDone, [])
    assert.deepEqual(errors, [])
    console.log('Passed room taps, study controls, retries, saving, unlocks and local day rollover.')
} finally {
    await browser.close()
}
