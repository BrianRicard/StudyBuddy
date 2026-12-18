// Run after vite build. CLUBHOUSE_DIST may point at an isolated build directory.
import assert from 'node:assert/strict'
import { readFile } from 'node:fs/promises'
import { chromium } from 'playwright-core'
import { dailyPractice } from '../src/practiceRounds.js'
import { sentencesFor } from '../src/workbookWords.js'
import { frenchClues, frenchText } from '../src/fr.js'
import { quickPractice } from '../src/quickPractice.js'
import { localDay } from '../src/homework.js'

const documentHtml = await readFile(process.env.CLUBHOUSE_DIST
    ? process.env.CLUBHOUSE_DIST + '/index.html'
    : new URL('../dist/index.html', import.meta.url), 'utf8')
const browser = await chromium.launch({
    executablePath: process.env.CHROMIUM_PATH || '/usr/bin/chromium',
    args: ['--enable-unsafe-swiftshader', '--use-angle=swiftshader'],
})
try {
    const page = await browser.newPage({
        locale: 'fr-CA', viewport: { width: 1280, height: 800 }, deviceScaleFactor: 0.5,
        hasTouch: true, reducedMotion: 'reduce',
    })
    const errors = []
    page.setDefaultTimeout(90_000)
    page.on('pageerror', (error) => errors.push(error.message))
    await page.route('https://clubhouse.invalid/', (route) =>
        route.fulfill({ contentType: 'text/html;charset=utf-8', body: documentHtml }))
    const click = (selector) => page.locator(selector).evaluate((button) => button.click())
    const text = async (selector) => (await page.locator(selector).textContent()).trim()
    const open = async () => {
        await page.goto('https://clubhouse.invalid/')
        assert.deepEqual(errors, [])
        assert.equal(await page.locator('html').getAttribute('lang'), 'fr')
        assert.equal(await text('nav [data-view=room]'), 'Ma chambre')
    }
    const morning = new Date(2028, 10, 19, 9) // beau, langue, fraîche
    await page.clock.setFixedTime(morning)
    await open()
    assert.equal(await text('aside h1'), 'Mes devoirs du jour')
    assert.equal(await page.locator('#audio').getAttribute('aria-label'), 'Couper le son')
    await click('#audio')
    assert.equal(await page.locator('#audio').getAttribute('aria-label'), 'Activer le son')
    // The French voice should say a complete sentence even if two forms
    // sound the same in isolation. Never select a network-only voice.
    await page.evaluate(() => {
        window.SpeechSynthesisUtterance = class { constructor(text) { this.text = text } }
        Object.defineProperty(window, 'speechSynthesis', { value: Object.assign(new EventTarget(), {
            getVoices: () => [{ lang: 'fr-FR', localService: false }, { lang: 'fr-CA', localService: true }],
            speak(line) { window.spoken = [line.lang, line.text] },
            cancel() {},
        }) })
    })
    await click('aside [data-homework=dictee]')
    const words = dailyPractice('dictee', morning)
    const [{ prompt, answer }] = words
    assert.equal(await text('#practicePrompt'), frenchClues[prompt])
    assert.equal(await text('#practiceClue'), `Commence par « ${answer[0]} » · ${answer.length} lettres`)
    await click('#audio')
    await click('[data-listen]')
    assert.deepEqual(await page.evaluate(() => window.spoken), ['fr-CA', 'beau. Quel beau jardin fleuri !'])
    await page.fill('#practiceAnswer', 'be')
    assert.equal(await text('[data-example]'), 'Autre phrase')
    const sentences = sentencesFor(words[0])
    for (const turn of [1, 2, 0]) {
        await click('[data-example]')
        assert.equal(await text('#practicePrompt'), sentences[turn])
        assert.equal(await page.inputValue('#practiceAnswer'), 'be')
        await click('[data-listen]')
        assert.deepEqual(await page.evaluate(() => window.spoken),
            ['fr-CA', 'beau. ' + sentences[turn].replace('___', 'beau')])
    }
    await click('#audio')
    await page.fill('#practiceAnswer', 'Garden')
    assert.equal(await page.inputValue('#practiceAnswer'), 'Garden')
    await click('[data-peek]')
    assert.equal(await text('#practicePrompt'), answer)
    assert(await page.locator('#practiceClue').isHidden())
    for (const card of words.slice(0, 2)) {
        await page.fill('#practiceAnswer', card.answer)
        await page.press('#practiceAnswer', 'Enter')
    }
    assert.equal(await text('#practicePrompt'), words[2].sentence)
    assert.equal(await text('#practiceUnit'), 'Unité 3.4')
    assert.equal(await text('#practiceClue'), 'Commence par « f » · 7 lettres')
    await page.fill('#practiceAnswer', 'fraiche')
    await page.press('#practiceAnswer', 'Enter')
    assert.equal(await text('.wordResults li:last-child b'), 'fraîche')
    await click('#modal [data-action=close][aria-label]')
    await click('nav [data-view=studio]')
    assert.equal(await text('aside h1'), 'Mon avatar')
    assert.equal(await text('[data-value=bunny] strong'), 'Lapin')

    // Native app locale wins over the browser. A profile update can change
    // that setting without rebuilding the whole WebView.
    await page.addInitScript((day) => {
        window.data = {
            locale: 'FR', name: 'Garden', reduced: true, earned: 0, sound: false,
            homework: { day, dictee: { done: 0, target: 1, label: 'My room' }, tables: { done: 0, target: 1 } },
        }
        window.ClubhouseAndroid = {
            snapshot: () => JSON.stringify(data), ready() {}, setBuddy() {}, setSound() {},
        }
    }, localDay(morning))
    await open()
    assert.equal(await text('#greeting'), 'Salut, Garden !')
    assert.equal(await text('.assignmentLabel'), 'My room')
    const locale = (locale) => page.evaluate((locale) => {
        data.locale = locale
        clubhouseUpdate({ ...data })
    }, locale)
    await locale('en-US')
    assert.equal(await text('#greeting'), 'Hi, Garden!')
    assert.equal(await text('nav [data-view=room]'), 'My room')
    await locale('fr-CA')
    assert.equal(await text('#greeting'), 'Salut, Garden !')
    await page.evaluate(() => {
        data.homework.dictee.done = data.homework.tables.done = 1
        clubhouseUpdate(data)
    })
    await click('nav [data-view=garden]')
    assert.equal(await text('aside h1'), 'Choisis une graine')
    await click('[data-garden=plant]')
    assert.equal(await text('aside h1'), 'Réveille une graine')
    await click('aside [data-pick=water]')
    assert.equal(await text('aside h1'), 'Vers le bas')
    await click('nav [data-view=room]')
    await click('.pin.books')
    assert.equal(await text('#modal [data-launch=atelier]'), 'L’Atelier des Verbes')
    await click('#modal [data-practice=books]')
    const quiz = quickPractice('books', 0, morning)
    assert.equal(await text('#modal p:first-of-type'), frenchText(quiz.question))
    await click(`[data-answer=books][data-index="${quiz.options.indexOf(quiz.correct)}"]`)
    assert.equal(await text('#title'), 'Bonne réponse !')
    await click('#modal .primary')
    await click('.pin.tv')
    await click('[data-action=arcade]')
    assert.equal(await text('.arc-picker h1'), 'Salle de jeux')
    assert.equal(await text('[data-arc=word-picnic] b'), 'Pique-nique')
    await click('[data-arc=word-picnic]')
    assert.equal(await text('.arc-prompt'), 'Écris le nom de la collation de Renard !')
    assert.deepEqual(errors, [])
    console.log('French browser and native WebView localization passed')
} finally {
    await browser.close()
}
