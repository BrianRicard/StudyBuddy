import assert from 'node:assert/strict'
import { readFile } from 'node:fs/promises'
import { chromium } from 'playwright-core'

const html = await readFile(new URL('../dist/index.html', import.meta.url), 'utf8')
const browser = await chromium.launch({
    executablePath: process.env.CHROMIUM_PATH || '/usr/bin/chromium',
    args: ['--enable-unsafe-swiftshader', '--use-angle=swiftshader'],
})
const errors = []
try {
    const page = await browser.newPage({
        viewport: { width: 1280, height: 800 }, deviceScaleFactor: process.env.SHOTS ? 1 : 0.5, hasTouch: true,
    })
    page.on('pageerror', (e) => { errors.push(e.message); console.error(e) })
    await page.clock.install({ time: new Date(2026, 10, 5, 9) })
    await page.clock.pauseAt(new Date(2026, 10, 5, 9, 1))
    await page.route('https://room.invalid/', (r) => r.fulfill({ body: html, contentType: 'text/html;charset=utf-8' }))
    await page.addInitScript(() => {
        window.lines = []
        window.launches = []
        window.data = {
            name: 'Chloé', sound: true, reduced: true, earned: 20, locale: 'en-CA',
            homework: {
                day: new Date().toLocaleDateString('sv-SE'),
                dictee: { target: 1, done: 0, label: 'Animals', resume: true },
                tables: { target: 1, done: 0 },
            },
            pending: ['reading', 'dictee', 'tables'], next: 'reading',
        }
        window.ClubhouseAndroid = {
            snapshot: () => JSON.stringify(data),
            ready() {}, setSound(enabled) { data.sound = enabled },
            launch(id) { launches.push(id) },
            sayBuddy(text) { lines.push(text) },
            quietBuddy() { lines.push('STOP') },
        }
    })
    await page.goto('https://room.invalid/')
    const click = (selector) => page.locator(selector).evaluate((el) => el.click())
    const shot = async (name) => {
        if (process.env.SHOTS) await page.screenshot({ path: process.env.SHOTS + '/' + name + '.png' })
    }
    const update = (patch) => page.evaluate((values) => {
        Object.assign(data, values)
        window.clubhouseUpdate(structuredClone(data))
    }, patch)
    const back = () => page.evaluate(() => window.clubhouseBack())
    const last = () => page.evaluate(() => lines.at(-1))
    const launched = () => page.evaluate(() => launches.at(-1))
    const advance = async (ms) => {
        const before = await page.evaluate(() => performance.now())
        await page.clock.fastForward(ms)
        assert.equal(await page.evaluate(() => performance.now()) - before, ms)
    }
    const bubble = page.locator('#buddyBubble')
    const stillQuiet = async () => {
        const before = await page.evaluate(() => lines.length)
        await advance(38_000)
        assert(!await bubble.isVisible())
        assert.equal(await page.evaluate(() => lines.length), before)
    }

    await advance(25_000)
    assert(!await bubble.isVisible())
    await page.keyboard.press('Tab')
    await advance(20_000)
    assert(!await bubble.isVisible())
    await advance(17_000)
    assert(await bubble.isVisible())
    assert.match(await last(), /drink water/)
    assert.equal(await bubble.innerText(), await last())
    assert.equal(await bubble.evaluate((el) => getComputedStyle(el).animationName), 'none')
    const clearPins = async () => {
        const covered = await bubble.evaluate((el) => {
            const b = el.getBoundingClientRect()
            return [...document.querySelectorAll('.pin:not([hidden])')].filter((pin) => {
                const r = pin.getBoundingClientRect()
                return r.top < b.bottom && r.bottom > b.top && r.left < b.right && r.right > b.left
            }).map((pin) => pin.getAttribute('aria-label'))
        })
        assert.deepEqual(covered, [])
    }
    await page.evaluate(() => document.activeElement.blur())
    await shot('Water')
    await clearPins()
    await advance(9_000)
    assert(!await bubble.isVisible())
    await advance(82_000)
    assert.match(await last(), /bird/)
    await page.evaluate(() => window.clubhousePause())
    assert.equal(await last(), 'STOP')
    await stillQuiet()
    await page.evaluate(() => window.clubhouseResume())

    // Android supplies only availability. Rehearsing must leave both locks intact.
    assert(!await page.isVisible('.warmUp'))
    await update({ warmUp: true })
    assert(await page.isVisible('.warmUp'))
    await shot('WarmUp')
    await click('.warmUp')
    assert.equal(await launched(), 'warmUp')
    assert.equal(await page.locator('.assignment:not(.complete)').count(), 2)

    await click('.pin.books')
    assert.match(await page.innerText('.stationAssignment'), /Animals/)
    assert(await page.isVisible('dialog [data-launch=dictee]'))
    await click('dialog [data-homework=dictee]')
    assert.equal(await launched(), 'homeworkDictee')
    // The desk has a plan item, so choosing it or the assigned tables is quiet.
    await click('.pin.desk')
    assert(!await page.isVisible('.buddyInline'))
    await click('dialog [data-launch=tables]')
    assert.equal(await launched(), 'tables')
    // Inside the same menu, choosing a different exercise asks once.
    await click('.pin.desk')
    await click('dialog [data-launch=math]')
    assert.equal(await last(), 'Read me a book!')
    assert(await page.isVisible('.buddyChoice'))
    await page.evaluate(() => document.activeElement.blur())
    await shot('Choice')
    await click('[data-proceed]')
    assert.equal(await launched(), 'math')
    assert.equal(await last(), 'STOP')
    await click('.pin.desk')
    await click('dialog [data-practice]')
    assert(await page.isVisible('.answers'))
    await stillQuiet()
    await back()

    // A play lock suggests only work that actually unlocks play.
    await click('nav [data-view=garden]')
    assert.equal(await last(), 'I really should finish my dictée first.')
    assert(await page.isVisible('.homeworkPrompt'))
    await page.evaluate(() => document.activeElement.blur())
    await shot('Locked')
    await click('dialog [data-homework=dictee]')
    assert.equal(await launched(), 'homeworkDictee')
    await update({ pending: ['reading'], locale: 'fr-CA' })
    await advance(7_000)
    await click('.pin.books')
    assert.match(await last(), /Lis-moi un livre|On lit une histoire/)
    assert(await page.isVisible('dialog [data-launch=grammar]'))
    await shot('Lecture')
    await click('.buddyInline')
    assert.equal(await launched(), 'reading')
    await update({ pending: ['tables'] })
    await advance(7_000)
    await click('.pin.bed')
    assert.match(await last(), /multiplication/)
    await page.evaluate(() => document.activeElement.blur())
    await shot('Tables')
    await click('.buddyInline')
    assert.equal(await launched(), 'homeworkTables')

    await update({ pending: ['math'] })
    await advance(7_000)
    await click('nav [data-view=studio]')
    assert.match(await last(), /maths/)
    await shot('Wardrobe')
    await click('#audio')
    assert.equal(await last(), 'STOP')
    await stillQuiet()
    await back()
    const length = await page.evaluate(() => lines.length)
    await page.setViewportSize({ width: 390, height: 844 })
    await advance(37_000)
    assert.match(await bubble.innerText(), /bras/)
    const box = await bubble.boundingBox()
    assert(box.x >= 0 && box.x + box.width <= 390)
    await shot('Phone')
    await clearPins()
    assert.equal(await page.evaluate(() => lines.length), length)
    await click('#audio')
    await advance(37_000)
    assert.match(await last(), /têtes/)
    await click('.pin.bed')
    assert(await page.isVisible('.buddyInline'))
    await update({ pending: [], next: 'tables' })
    assert(!await page.isVisible('.buddyInline'))
    await click('dialog [data-launch=reading]')
    assert.equal(await launched(), 'reading')
    await update({ pending: ['fractionsLab'] })
    await click('.pin.desk')
    assert(!await page.isVisible('.buddyInline'))
    await click('dialog [data-launch=mathLabs]')
    assert.equal(await launched(), 'mathLabs')
    await click('.pin.bed')
    assert(await page.isVisible('.buddyInline[data-launch=fractionsLab]'))
    await click('.buddyInline')
    assert.equal(await launched(), 'fractionsLab')

    const done = await page.evaluate(() => {
        data.homework.dictee.done = data.homework.tables.done = 1
        return data.homework
    })
    await update({ homework: done, locale: 'en', pending: ['reading'], next: 'reading' })
    assert(!await page.isVisible('.warmUp'))
    assert.match(await page.innerText('.next'), /Up next/)
    await advance(7_000)
    await click('nav [data-view=garden]')
    assert(await page.isVisible('.buddyChoice'))
    await shot('Garden')
    await click('[data-proceed]')
    assert.equal(await page.getAttribute('body', 'data-view'), 'garden')
    await stillQuiet()
    await back()
    await update({ pending: ['math'] })
    await click('[data-action=decorate]')
    await click('[data-action=floor]')
    await advance(61_000)
    await click('nav [data-view=garden]')
    assert(await page.isVisible('.buddyChoice'))
    await back()
    await click('[data-piece=bed]')
    assert.equal(await page.getAttribute('[data-piece=bed]', 'aria-pressed'), 'true')
    await click('[data-action=finish]')
    await advance(61_000)
    await click('#profile')
    await click('[data-launch=settings]')
    assert.equal(await launched(), 'settings')
    await click('.pin.tv')
    assert(await page.isVisible('.buddyInline[data-launch=math]'))
    await back()
    await update({ pending: [], next: 'tables' })
    await advance(65_000)
    await click('.pin.bed')
    assert(!await page.isVisible('.buddyInline'))
    await click('dialog [data-launch=poems]')
    assert.equal(await launched(), 'poems')
    // Standalone mode has its own daily lock but no parent assignments.
    const web = await browser.newPage({
        viewport: { width: 960, height: 680 }, deviceScaleFactor: 0.5, locale: 'fr-CA', reducedMotion: 'reduce',
    })
    web.on('pageerror', (e) => errors.push(e.message))
    await web.clock.install({ time: new Date(2026, 10, 5, 9) })
    await web.clock.pauseAt(new Date(2026, 10, 5, 9, 1))
    await web.addInitScript(() => {
        window.spoken = []
        window.voices = [{ lang: 'fr-CA', localService: false }, { lang: 'en-US', localService: true }]
        Object.defineProperty(window, 'speechSynthesis', { value: {
            getVoices: () => voices,
            speak: (line) => spoken.push([line.text, line.voice.lang, line.voice.localService]),
            cancel: () => spoken.push('STOP'),
        } })
        window.SpeechSynthesisUtterance = class { constructor(text) { this.text = text } }
    })
    await web.route('https://web.invalid/', (r) => r.fulfill({ body: html, contentType: 'text/html;charset=utf-8' }))
    await web.goto('https://web.invalid/')
    if (await web.isVisible('#audio .lucide-volume-x')) await web.locator('#audio').evaluate((el) => el.click())
    await web.clock.fastForward(36_000)
    assert.match(await web.innerText('#buddyBubble'), /eau/)
    assert.deepEqual(await web.evaluate(() => spoken), [])
    await web.evaluate(() => voices.push({ lang: 'fr-FR', localService: true }))
    await web.clock.fastForward(91_000)
    assert.deepEqual(await web.evaluate(() => spoken), [[await web.innerText('#buddyBubble'), 'fr-FR', true]])
    await web.locator('#audio').evaluate((el) => el.click())
    assert.deepEqual(await web.evaluate(() => spoken.at(-1)), 'STOP')
    await web.locator('.pin.tv').evaluate((el) => el.click())
    assert.match(await web.innerText('.buddyQuote'), /dictée/)
    assert.equal(await web.evaluate(() => spoken.length), 2)
    assert.deepEqual(errors, [])
    console.log('PASS · bilingual idle speech, pause, sound, assignment matching, soft choices, locks and shortcuts')
} finally {
    await browser.close()
}
