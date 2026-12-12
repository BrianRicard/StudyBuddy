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
    const context = await browser.newContext({
        viewport: { width: 1280, height: 800 }, deviceScaleFactor: 0.5, hasTouch: true, reducedMotion: 'reduce',
    })
    const page = await context.newPage()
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
    assert.deepEqual((await saved()).practiceProgress, { dictee: 1 })
    await page.reload()
    assert.match(await page.innerText('aside [data-homework=dictee]'), /Continue/)
    await tap('aside [data-homework=dictee]')
    assert.equal(await page.innerText('#practiceProgress'), 'Word 2 of 3')
    // A second tab can advance this round while it is open.
    const other = await page.context().newPage()
    await other.route('https://room.invalid/other', (r) => r.fulfill({ body: '<body></body>', contentType: 'text/html' }))
    await other.goto('https://room.invalid/other')
    await other.evaluate(() => {
        const key = 'studybuddy-studio-v1'
        const state = JSON.parse(localStorage.getItem(key))
        state.practiceProgress.dictee = 2
        state.stars = 12
        localStorage.setItem(key, JSON.stringify(state))
    })
    await other.close()
    await page.getByText('Word 3 of 3').waitFor()
    assert.equal((await saved()).stars, 12)
    await answer(words[2].answer)
    await tap('dialog .primary[data-homework=tables]')
    const facts = dailyPractice('tables', morning)
    await answer(facts[0].answer)
    await tap('nav [data-view=studio]')
    assert.deepEqual((await saved()).practiceProgress, { tables: 1 })
    await page.reload()
    assert.equal(await page.locator('.living').getAttribute('aria-pressed'), 'false')
    assert.deepEqual((await saved()).homeworkDone, ['dictee'])
    assert(await locked())
    await tap('aside .quest.tv')
    await tap('dialog [data-homework=tables]')
    assert.equal(await page.innerText('#practiceProgress'), 'Fact 2 of 5')
    for (const card of facts.slice(1)) await answer(card.answer)
    assert.equal(await page.innerText('.homeworkWin #title'), 'Homework complete!')
    assert.equal(await page.locator('#toolbar button').count(), 0)
    assert.deepEqual((await saved()).practiceProgress, {})
    assert.equal(await locked(), false)
    await tap('.homeworkWin [data-action=visitArcade]')
    await page.locator('[data-action=arcade]').waitFor()
    await close()
    await tap('nav [data-view=garden]')
    await page.locator('body[data-view=garden]').waitFor()
    await page.clock.setFixedTime(new Date(2026, 6, 6, 9))
    await page.evaluate(() => document.dispatchEvent(new Event('visibilitychange')))
    await page.locator('body[data-locked][data-view=room]').waitFor()
    assert.deepEqual((await saved()).homeworkDone, [])
    // A stale card left open overnight cannot count for a new set.
    await tap('aside [data-homework=dictee]')
    const yesterday = dailyPractice('dictee', new Date(2026, 6, 6, 9))
    await answer(yesterday[0].answer)
    await answer(yesterday[1].answer)
    await page.clock.setFixedTime(new Date(2026, 6, 7, 9))
    await answer(yesterday[2].answer)
    assert.deepEqual((await saved()).homeworkDone, [])
    assert.deepEqual((await saved()).practiceProgress, {})
    assert.equal(await input.count(), 0)
    assert.deepEqual(errors, [])
    console.log('Passed room taps, study controls, retries, saving, unlocks and local day rollover.')
} finally {
    await browser.close()
}
