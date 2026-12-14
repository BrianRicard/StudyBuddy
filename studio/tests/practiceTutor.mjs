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
    page.setDefaultTimeout(90_000)
    const errors = []
    page.on('pageerror', (error) => { errors.push(error.message); console.error(error) })
    const day = new Date(2027, 2, 17, 9) // quelques-unes, longtemps, libre and 2 × 15
    await page.clock.setFixedTime(day)
    await page.route('https://tutor.invalid/', (route) =>
        route.fulfill({ contentType: 'text/html;charset=utf-8', body: html }))
    await page.goto('https://tutor.invalid/')
    const click = (selector) => page.locator(selector).evaluate((el) => el.click())
    const text = async (selector) => (await page.innerText(selector)).trim()
    const shot = async (name, target) => {
        if (!process.env.SHOTS) return
        if (target) await page.locator(target).evaluate((el) => el.scrollIntoView({ block: 'nearest', behavior: 'instant' }))
        await page.screenshot({ path: process.env.SHOTS + '/' + name + '-workbook.png' })
    }
    const input = page.locator('#practiceAnswer')
    const answer = async (value) => {
        await input.fill(value)
        await input.press('Enter')
    }
    await click('aside [data-homework=dictee]')
    const words = dailyPractice('dictee', day)
    await answer('quelques‑unes')
    await answer('lontemps')
    assert.equal(await text('#practiceUnit'), 'Unité 5.2')
    assert.match(await text('[data-feedback]'), /g muet/)
    assert.deepEqual(await input.evaluate((el) => [el.selectionStart, el.selectionEnd]), [3, 3])
    await shot('Spelling')
    await input.press('g')
    assert.equal(await input.inputValue(), 'longtemps')
    await input.press('Enter')
    await answer('libré')
    assert.equal(await text('#practiceUnit'), 'Unité 5.3')
    assert.match(await text('[data-feedback]'), /pas d’accent/)
    await shot('Accent')
    await input.press('e')
    assert.equal(await input.inputValue(), 'libre')
    await input.press('Enter')
    const beforeReview = await readSavedRoom(page)
    assert.deepEqual(beforeReview.homeworkDone, ['dictee'])
    assert(!JSON.stringify(beforeReview).includes('lontemps'))
    assert.equal(await text('[data-review] span'), '2')
    assert.equal(await page.locator('.wordResults .fixed').count(), 2)
    assert.equal(await text('.wordResults .first b'), 'quelques-unes')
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
    assert.equal(await text('.wordResults .peeked b'), 'libre')
    assert.deepEqual(await readSavedRoom(page), beforeReview)
    await click('dialog [data-homework=tables]')
    const facts = dailyPractice('tables', day)
    await answer(facts[0].answer)
    assert(!await page.isVisible('#starBoard'))
    await answer('15')
    assert(await page.isVisible('#starBoard'))
    assert.equal(await text('[data-equation]'), '1 × 15 = 15')
    assert.equal(await text('[data-count]'), '1 rangée de 15')
    assert.equal(await page.locator('.starGrid span i').count(), 15)
    assert.equal(await page.locator('.starGrid div i').count(), 15)
    await shot('Build')
    await page.locator('[data-row]').tap()
    assert.equal(await text('[data-equation]'), '15 + 15 = ?')
    assert.equal(await text('[data-count]'), '2 rangées de 15')
    assert.equal(await page.locator('.starGrid.filled i').count(), 30)
    await shot('Stars')
    await click('[data-row]')
    assert.equal(await text('[data-equation]'), '1 × 15 = 15')
    assert.deepEqual((await readSavedRoom(page)).practiceProgress, { tables: 1 })
    await answer(facts[1].answer)
    assert(!await page.isVisible('#starBoard'))
    await click('[data-stars]')
    await click('[data-row]')
    assert.equal(await text('[data-count]'), '5 rangées de 15')
    await page.setViewportSize({ width: 390, height: 844 })
    const fit = await page.locator('#modal').evaluate((modal) => modal.scrollWidth <= modal.clientWidth)
    assert(fit)
    await shot('Phone', '#starBoard')
    for (const card of facts.slice(2)) await answer(card.answer)
    assert.deepEqual((await readSavedRoom(page)).homeworkDone, ['dictee', 'tables'])
    assert.equal(await page.locator('body[data-locked]').count(), 0)

    // Follow the actual rotation so adding a unit never silently skips a
    // targeted phone check. Finish each selected day without additional peeks.
    const cases = new Map([
        ['chant', ['champ', /oiseaux/, /t muet/]],
        ['docteure', ['docteur', /La ___/, /féminine/]],
        ['mauvaise', ['mauvais', /odeur/, /féminine/]],
        ['fol', ['fou', /un ___ espoir/, /voyelle/]],
        ['d’abord', ['dabord', /mains/, /apostrophe/, '’']],
        ['quelques-uns', ['quelques uns', /cousins sont venus/, /trait d’union/, '-']],
        ['son', ['sont', /le ___ de la cloche/, /nom/]],
        ['champ', ['chant', /blé/, /p muet/]],
        ['quelques-unes', ['quelques-uns', /cousines sont venues/, /féminin pluriel/]],
        ['bonshommes', ['bonhommes', /deux ___ de neige/, /deux parties/]],
        ['sans que', ['sansque', /bébé/, /espace/, ' ']],
        ['après-midi', ['après midi', /trois heures/, /trait d’union/, '-']],
        ['aujourd’hui', ['aujourdhui', /Hier/, /apostrophe/, '’']],
        ['été', ['éte', /baigne/, /accent aigu/, 'é']],
        ['dès que', ['dèsque', /cloche/, /espace/, ' ']],
        ['mais', ['mes', /il pleut/, /opposer deux idées/]],
        ['mai', ['mais', /avril/, /nom du mois/]],
        ['demie', ['demi', /une heure et ___/, /féminine/]],
        ['enquête', ['enquete', /détective/, /petit toit/]],
        ['fer', ['faire', /aimant/, /métal/]],
        ['faire', ['fer', /gâteau/, /verbe/]],
        ['marché', ['marcher', /fruits/, /se termine par é/]],
        ['marcher', ['marché', /école/, /infinitif/]],
        ['appartement', ['apartement', /étage/, /deux fois/]],
        ['lèvre', ['lièvre', /mords/, /bouche/]],
        ['lièvre', ['lèvre', /tortue/, /animal/]],
        ['août', ['aoùt', /juillet/, /petit toit/, 'û']],
        ['vacances', ['vacance', /fin des classes/, /pluriel/]],
    ])
    const date = new Date(day)
    for (let offset = 1; cases.size && offset <= 215; offset++) {
        date.setDate(date.getDate() + 1)
        const cards = dailyPractice('dictee', date)
        if (!cards.some(({ answer }) => cases.has(answer))) continue
        await page.clock.setFixedTime(date)
        await page.evaluate(() => document.dispatchEvent(new Event('visibilitychange')))
        await click('aside [data-homework=dictee]')
        for (const [i, { answer: word, unit }] of cards.entries()) {
            assert.equal(await text('#practiceUnit'), 'Unité ' + unit)
            assert.equal(await page.isVisible('.joinKeys'), /[’ -]/.test(word))
            if (!cases.has(word)) {
                await answer(word.replace('’', "'"))
                continue
            }
            const [guess, context, hint, key] = cases.get(word)
            cases.delete(word)
            assert.match(await text('#practicePrompt'), context)
            const letters = word.replace(/[’ -]/g, '').length
            assert.equal(await text('#practiceClue'), 'Commence par « ' + word[0] + ' » · ' + letters + ' lettres')
            await answer(guess)
            assert.match(await text('[data-feedback]'), hint)
            assert.equal(await text('#practiceProgress'), 'Mot ' + (i + 1) + ' sur 3')
            assert(await page.locator('#modal').evaluate((modal) => modal.scrollWidth <= modal.clientWidth))
            if (key === 'û') {
                await page.setViewportSize({ width: 320, height: 760 })
                const keys = await page.locator('[data-accent]').evaluateAll((buttons) =>
                    buttons.map((b) => b.getBoundingClientRect().toJSON()))
                assert.equal(keys.length, 7)
                assert(keys.every((k) => k.width >= 44 && k.height >= 44 && k.left >= 0 && k.right <= 320))
                assert(keys[0].top < keys[6].top)
            }
            if (key || word === 'mais') await shot(word, '#modal .primary')
            if (key) {
                const join = /[’ -]/.test(key)
                const button = page.locator('[data-' + (join ? 'join' : 'accent') + '="' + key + '"]')
                if (join) assert.match(await button.getAttribute('aria-label'), /Insérer/)
                await button.tap()
                assert.equal(await input.inputValue(), word)
                await input.press('Enter')
                if (key === 'û') await page.setViewportSize({ width: 390, height: 844 })
            } else {
                await answer(word)
            }
        }
        assert.deepEqual((await readSavedRoom(page)).homeworkDone, ['dictee'])
    }
    assert.deepEqual([...cases.keys()], [])

    const maxDay = Array.from({ length: 76 }, (_, i) =>
        new Date(date.getFullYear(), date.getMonth(), date.getDate() + i + 1, 9))
        .find((d) => dailyPractice('tables', d).some((card) => card.answer === '400'))
    assert(maxDay)
    await page.clock.setFixedTime(maxDay)
    await page.evaluate(() => document.dispatchEvent(new Event('visibilitychange')))
    await click('aside [data-homework=tables]')
    await page.setViewportSize({ width: 320, height: 760 })
    for (const card of dailyPractice('tables', maxDay)) {
        await click('[data-stars]')
        assert(await page.locator('.starGrid').evaluate((grid) => grid.scrollWidth <= grid.clientWidth))
        if (card.answer === '400') {
            await answer('380')
            assert.equal(await text('[data-equation]'), '19 × 20 = 380')
            await click('[data-row]')
            assert.equal(await text('[data-equation]'), '380 + 20 = ?')
            assert.equal(await text('[data-count]'), '20 rangées de 20')
            assert.equal(await page.locator('.starGrid.filled i').count(), 400)
            for (const viewport of [{ width: 1280, height: 800 }, { width: 320, height: 760 }]) {
                await page.setViewportSize(viewport)
                assert(await page.locator('#modal').evaluate((modal) => modal.scrollWidth <= modal.clientWidth))
                assert(await page.locator('.starGrid i').evaluateAll((stars) =>
                    stars.every((s) => s.offsetWidth >= 8 && s.offsetHeight >= 8)))
                await shot('Stars-' + viewport.width, '#starBoard')
            }
            await answer('350')
            assert.equal(await text('[data-feedback]'), '19 × 20 = 380. Ajoute encore 20.')
        }
        await answer(card.answer)
    }
    assert.deepEqual((await readSavedRoom(page)).homeworkDone, ['tables'])
    assert.deepEqual(errors, [])
    console.log('Passed French spelling, accents, homophones, agreement, review, star rows and homework credit.')
} finally {
    await browser.close()
}
