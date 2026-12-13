import assert from 'node:assert/strict'
import { readFile } from 'node:fs/promises'
import { chromium } from 'playwright-core'
import { dailyPractice } from '../src/practiceRounds.js'
import { readSavedRoom } from './completedHomework.mjs'

const html = await readFile(new URL('../dist/index.html', import.meta.url), 'utf8')
const browser = await chromium.launch({
    executablePath: process.env.CHROMIUM_PATH || '/usr/bin/chromium',
    args: ['--enable-unsafe-swiftshader', '--use-angle=swiftshader'],
})
try {
    const page = await browser.newPage({
        locale: 'fr-CA', viewport: { width: 1280, height: 800 }, deviceScaleFactor: process.env.SHOTS ? 1 : 0.5,
        hasTouch: true, reducedMotion: 'reduce',
    })
    const errors = []
    page.on('pageerror', (error) => { errors.push(error.message); console.error(error) })
    const day = new Date(2027, 8, 13, 9) // herbe, bâton, professeure and 8 × 7
    await page.clock.setFixedTime(day)
    await page.route('https://tutor.invalid/', (route) =>
        route.fulfill({ contentType: 'text/html;charset=utf-8', body: html }))
    await page.goto('https://tutor.invalid/')
    const click = (selector) => page.locator(selector).evaluate((el) => el.click())
    const text = async (selector) => (await page.innerText(selector)).trim()
    const shot = async (name) => {
        if (process.env.SHOTS) await page.screenshot({ path: process.env.SHOTS + '/' + name + '-workbook.png' })
    }
    const input = page.locator('#practiceAnswer')
    const answer = async (value) => {
        await input.fill(value)
        await input.press('Enter')
    }
    await click('aside [data-homework=dictee]')
    const words = dailyPractice('dictee', day)
    await answer(words[0].answer)
    await answer('baton')
    assert.equal(await text('#practiceUnit'), 'Unité 1.4')
    assert.match(await text('[data-feedback]'), /toit/)
    assert.deepEqual(await input.evaluate((el) => [el.selectionStart, el.selectionEnd]), [1, 2])
    await shot('Spelling')
    await page.locator('[data-accent=â]').tap()
    assert.equal(await input.inputValue(), 'bâton')
    await input.press('Enter')
    await answer('professeur')
    assert.equal(await text('#practiceUnit'), 'Unité 2.1')
    assert.match(await text('[data-feedback]'), /féminine/)
    await shot('Agreement')
    await input.press('e')
    assert.equal(await input.inputValue(), 'professeure')
    await input.press('Enter')
    const beforeReview = await readSavedRoom(page)
    assert.deepEqual(beforeReview.homeworkDone, ['dictee'])
    assert(!JSON.stringify(beforeReview).includes('baton'))
    assert.equal(await text('[data-review] span'), '2')
    assert.equal(await page.locator('.wordResults .fixed').count(), 2)
    assert.equal(await text('.wordResults .first b'), 'herbe')
    await page.evaluate(() => document.activeElement.blur())
    await shot('Review')
    await click('[data-review]')
    assert.equal(await text('#title'), 'Mes mots difficiles')
    assert.equal(await text('#practiceProgress'), 'Mot 1 sur 2')
    await answer(words[1].answer)
    assert.equal(await text('#practiceProgress'), 'Mot 2 sur 2')
    await click('[data-peek]')
    await answer(words[2].answer)
    assert.equal(await text('#title'), 'Révision terminée !')
    assert(!await page.isVisible('[data-review]'))
    assert.equal(await text('.wordResults .peeked b'), 'professeure')
    assert.deepEqual(await readSavedRoom(page), beforeReview)
    await click('dialog [data-homework=tables]')
    const facts = dailyPractice('tables', day)
    await answer(facts[0].answer)
    assert(!await page.isVisible('#starBoard'))
    await answer('49')
    assert(await page.isVisible('#starBoard'))
    assert.equal(await text('[data-equation]'), '7 × 7 = 49')
    assert.equal(await page.locator('.starGrid > i').count(), 49)
    assert.equal(await page.locator('.starGrid div i').count(), 7)
    await shot('Build')
    await page.locator('[data-row]').tap()
    assert.equal(await text('[data-equation]'), '49 + 7 = ?')
    assert.equal(await text('[data-count]'), '8 rangées de 7')
    assert.equal(await page.locator('.starGrid.filled i').count(), 56)
    await shot('Stars')
    await click('[data-row]')
    assert.equal(await text('[data-equation]'), '7 × 7 = 49')
    assert.deepEqual((await readSavedRoom(page)).practiceProgress, { tables: 1 })
    await answer(facts[1].answer)
    assert(!await page.isVisible('#starBoard'))
    await click('[data-stars]')
    await click('[data-row]')
    assert.equal(await text('[data-count]'), '1 rangée de 7')
    await page.setViewportSize({ width: 390, height: 844 })
    await page.locator('#starBoard').scrollIntoViewIfNeeded()
    const fit = await page.locator('#modal').evaluate((modal) => modal.scrollWidth <= modal.clientWidth)
    assert(fit)
    await shot('Phone')
    for (const card of facts.slice(2)) await answer(card.answer)
    assert.deepEqual((await readSavedRoom(page)).homeworkDone, ['dictee', 'tables'])
    assert.equal(await page.locator('body[data-locked]').count(), 0)

    // Check all five later units, including the noun son, on a phone.
    for (const [date, slips] of [
        [new Date(2028, 6, 4, 9), [
            ['son', 'sont', /le ___ de la cloche/, /nom/],
            ['champ', 'chant', /blé/, /p muet/],
            ['faute', 'faute', /orthographe/],
        ]],
        [new Date(2028, 11, 27, 9), [
            ['docteure', 'docteur', /La ___/, /féminine/],
            ['fraise', 'fraisse', /rouge/, /voyelles/],
            ['pousser', 'poser', /balançoire/, /« ou »/],
        ]],
    ]) {
        await page.clock.setFixedTime(date)
        await page.reload()
        await click('aside [data-homework=dictee]')
        const cards = dailyPractice('dictee', date)
        for (const [i, [word, guess, context, hint]] of slips.entries()) {
            assert.equal(cards[i].answer, word)
            assert.equal(await text('#practiceUnit'), 'Unité ' + cards[i].unit)
            assert.match(await text('#practicePrompt'), context)
            if (word !== guess) {
                await answer(guess)
                assert.match(await text('[data-feedback]'), hint)
                assert.equal(await text('#practiceProgress'), 'Mot ' + (i + 1) + ' sur 3')
                assert(await page.locator('#modal').evaluate((modal) => modal.scrollWidth <= modal.clientWidth))
                if (word === 'son') {
                    await page.locator('#modal .primary').scrollIntoViewIfNeeded()
                    await shot('Sound')
                }
            }
            await answer(word)
        }
        assert.deepEqual((await readSavedRoom(page)).homeworkDone, ['dictee'])
    }
    assert.deepEqual(errors, [])
    console.log('Passed French spelling, accents, homophones, agreement, review, star rows and homework credit.')
} finally {
    await browser.close()
}
