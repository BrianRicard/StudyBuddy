// Verify real browser storage events and writes while both tabs have stale balances.
import assert from 'node:assert/strict'
import { readFile } from 'node:fs/promises'
import { chromium } from 'playwright-core'
import { quickPractice } from '../src/quickPractice.js'
import { readSavedRoom, withCompletedHomework } from './completedHomework.mjs'

const html = await readFile(new URL('../dist/index.html', import.meta.url), 'utf8')
const browser = await chromium.launch({
    executablePath: process.env.CHROMIUM_PATH || '/usr/bin/chromium',
    args: ['--enable-unsafe-swiftshader', '--use-angle=swiftshader'],
})
try {
    const context = await browser.newContext({
        viewport: { width: 1280, height: 800 }, deviceScaleFactor: 0.35, reducedMotion: 'reduce',
    })
    const errors = []
    const url = 'https://room.invalid/'
    const morning = new Date(2026, 6, 5, 9)
    await context.route(url, (route) => route.fulfill({ body: html, contentType: 'text/html;charset=utf-8' }))
    const open = async () => {
        const page = await context.newPage()
        page.on('pageerror', (error) => errors.push(error.message))
        await withCompletedHomework(page)
        await page.clock.setFixedTime(morning)
        await page.goto(url)
        await page.locator('aside .quest.desk').waitFor()
        return page
    }
    const a = await open()
    const b = await open()
    const click = (page, selector) => page.locator(selector).evaluate((button) => button.click())
    const key = 'studybuddy-studio-v1'
    const saved = () => readSavedRoom(a)
    const answer = async (page, id, attempt = 0) => {
        const { correct, options } = quickPractice(id, attempt, morning)
        await click(page, `[data-answer="${id}"][data-index="${options.indexOf(correct)}"]`)
    }
    // Force two requests to queue before either tab can commit.
    async function simultaneous(first, second) {
        await a.evaluate((key) => new Promise((locked) => {
            navigator.locks.request(key, () => new Promise((release) => {
                window.release = release
                locked()
            }))
        }), key)
        try {
            await Promise.all([first(), second()])
        } finally {
            await a.evaluate(() => window.release())
        }
        return saved()
    }
    await click(a, 'aside .quest.desk')
    await click(b, 'aside .quest.bed')
    const earned = await simultaneous(() => answer(a, 'desk'), () => answer(b, 'bed'))
    assert.equal(earned.stars, 55)
    assert.deepEqual(earned.done.sort(), ['bed', 'desk'])
    for (const page of [a, b]) {
        await page.waitForFunction(() => document.querySelector('#balance').textContent.includes('55'))
        await click(page, 'dialog .primary')
        await click(page, '[data-action=decorate]')
        await click(page, 'aside [data-value=star]')
    }
    const spent = await simultaneous(() => click(a, '[data-buy=rug]'), () => click(b, '[data-buy=rug]'))
    assert.equal(spent.stars, 25)
    assert.deepEqual(spent.owned, ['star'])
    await b.reload()
    assert.match(await b.textContent('#balance'), /25/)
    assert.deepEqual(errors, [])
    console.log('Two tabs retain concurrent rewards and charge for a shared purchase once.')
} finally {
    await browser.close()
}
