import assert from 'node:assert/strict'
import { readFile } from 'node:fs/promises'
import { chromium } from 'playwright-core'
import audition from '../audition/script.json' with { type: 'json' }
import { voiceCaption } from '../src/voiceLines.js'
import { quickPractice } from '../src/quickPractice.js'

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
    const morning = new Date(2026, 10, 5, 9)
    await page.clock.install({ time: morning })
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
            setBuddy(species) { window.equipped = species },
            playBuddy(species, clip) {
                if (species !== window.equipped) throw new Error('Voice does not match the active buddy')
                lines.push([species, clip])
            },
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
    const expectClip = async (clip, selector = '#buddyBubble', species = 'bunny') => {
        assert.deepEqual(await last(), [species, clip])
        const language = await page.getAttribute('html', 'lang')
        assert(await page.isVisible(selector), selector)
        assert.equal(await page.innerText(selector), voiceCaption(species, clip, language))
    }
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
    await expectClip('tip_0')
    assert.match(await bubble.innerText(), /drink water/)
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
    await expectClip('tip_1')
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
    await expectClip('words', '.buddyAside')
    assert.match(await page.innerText('.stationAssignment'), /Animals/)
    assert(await page.isVisible('dialog [data-launch=dictee]'))
    await click('dialog [data-homework=dictee]')
    assert.equal(await launched(), 'homeworkDictee')
    // The desk has a plan item, so the buddy greets without redirecting.
    await advance(7_000)
    await click('.pin.desk')
    assert(!await page.isVisible('.buddyInline'))
    await expectClip('numbers')
    await click('dialog [data-launch=tables]')
    assert.equal(await launched(), 'tables')
    assert.equal(await last(), 'STOP')
    // Inside the same menu, choosing a different exercise asks once.
    await advance(7_000)
    await click('.pin.desk')
    await expectClip('solve')
    await advance(7_000)
    await click('dialog [data-launch=math]')
    await expectClip('ask_reading_0', '.buddyQuote')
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
    const quiz = quickPractice('desk', 0, morning)
    const right = quiz.options.indexOf(quiz.correct)
    const wrong = `[data-answer=desk][data-index="${(right + 1) % quiz.options.length}"]`
    await click(wrong)
    await expectClip('buddy_try_again')
    await click(wrong)
    assert.equal(await last(), 'STOP')
    await advance(7_000)
    await click(`[data-answer=desk][data-index="${right}"]`)
    await expectClip('buddy_persistence')
    await back()

    // A play lock suggests only work that actually unlocks play.
    await advance(7_000)
    await click('nav [data-view=garden]')
    await expectClip('ask_dictee_0', '.buddyQuote')
    assert(await page.isVisible('.homeworkPrompt'))
    await page.evaluate(() => document.activeElement.blur())
    await shot('Locked')
    await click('dialog [data-homework=dictee]')
    assert.equal(await launched(), 'homeworkDictee')
    await update({ pending: ['reading'], locale: 'fr-CA' })
    await advance(7_000)
    await click('.pin.books')
    await expectClip('ask_reading_1', '.buddyQuote')
    assert(await page.isVisible('dialog [data-launch=grammar]'))
    await shot('Lecture')
    await click('.buddyInline')
    assert.equal(await launched(), 'reading')
    await update({ pending: ['tables'] })
    await advance(7_000)
    await click('.pin.bed')
    await expectClip('ask_tables_0', '.buddyQuote')
    assert(!await bubble.isVisible())
    await page.evaluate(() => document.activeElement.blur())
    await shot('Tables')
    await click('.buddyInline')
    assert.equal(await launched(), 'homeworkTables')

    await update({ pending: ['math'] })
    await advance(7_000)
    await click('nav [data-view=studio]')
    await expectClip('ask_math_0')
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
    await expectClip('tip_3')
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
    await expectClip('homework')
    assert(!await page.isVisible('.warmUp'))
    assert.match(await page.innerText('.next'), /Up next/)
    await advance(7_000)
    await click('nav [data-view=garden]')
    assert(await page.isVisible('.buddyChoice'))
    await shot('Garden')
    await click('[data-proceed]')
    assert.equal(await page.getAttribute('body', 'data-view'), 'garden')
    await expectClip('garden', '#status')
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
    await expectClip('read')
    assert.equal(await bubble.innerText(), audition.bunny.reading.en)
    await click('dialog [data-launch=poems]')
    assert.equal(await launched(), 'poems')
    assert.equal(await last(), 'STOP')

    // Changing buddies replaces both the portrait and each subsequent voice.
    await click('nav [data-view=studio]')
    await click('[data-value=fox]')
    await expectClip('hello', '#buddyBubble', 'fox')
    await advance(7_000)
    await click('[data-mood=cheer]')
    await expectClip('companion_cheering', '#buddyBubble', 'fox')
    await back()
    await advance(7_000)
    await click('.pin.bed')
    await expectClip('story', '#buddyBubble', 'fox')
    await click('dialog [data-practice]')
    const story = quickPractice('bed', 0, morning)
    await click(`[data-answer=bed][data-index="${story.options.indexOf(story.correct)}"]`)
    await expectClip('buddy_high_five', '#buddyBubble', 'fox')
    await page.close()

    // Observe actual Chromium playback of the embedded French clips. Even when
    // a local voice is installed, buddy lines must leave dictée speech alone.
    const web = await browser.newPage({
        viewport: { width: 960, height: 680 }, deviceScaleFactor: 0.5, locale: 'fr-CA', reducedMotion: 'reduce',
    })
    web.on('pageerror', (e) => errors.push(e.message))
    await web.clock.install({ time: new Date(2026, 10, 5, 9) })
    await web.clock.pauseAt(new Date(2026, 10, 5, 9, 1))
    await web.addInitScript(() => {
        localStorage.setItem('studybuddy-studio-v1', JSON.stringify({ owned: ['crystal_dragon'] }))
        window.players = []
        const play = HTMLMediaElement.prototype.play
        HTMLMediaElement.prototype.play = function () {
            const started = play.call(this)
            players.push({ audio: this, started })
            return started
        }
        Object.defineProperty(window, 'speechSynthesis', { value: {
            getVoices: () => [{ lang: 'fr-CA', localService: true }],
            speak() { throw new Error('Buddy used dictée speech') },
            cancel() { throw new Error('Buddy cancelled dictée speech') },
        } })
    })
    const checkRecording = async (clip, species = 'bunny') => {
        const french = JSON.parse(await readFile(new URL('../voices/' + species + '/fr.json', import.meta.url), 'utf8'))
        const matches = await web.evaluate(async (encoded) => {
            const { audio, started } = players.at(-1)
            await started
            return audio.currentSrc === 'data:audio/ogg;base64,' + encoded && audio.duration > 0
        }, french[clip])
        assert(matches, clip)
        assert.equal(await web.innerText('#buddyBubble'), voiceCaption(species, clip, 'fr'))
    }
    await web.route('**/*', (r) => {
        if (r.request().url() === 'https://web.invalid/') {
            return r.fulfill({ body: html, contentType: 'text/html;charset=utf-8' })
        }
        errors.push(r.request().url())
        return r.abort()
    })
    await web.goto('https://web.invalid/')
    if (await web.isVisible('#audio .lucide-volume-x')) await web.locator('#audio').evaluate((el) => el.click())
    await web.keyboard.press('Tab')
    await web.clock.fastForward(36_000)
    await checkRecording('tip_0')
    await web.clock.fastForward(91_000)
    await checkRecording('tip_1')
    await web.locator('#audio').evaluate((el) => el.click())
    assert(await web.evaluate(() => players.at(-1).audio.paused))
    await web.locator('.pin.tv').evaluate((el) => el.click())
    assert.match(await web.innerText('.buddyQuote'), /dictée/)
    assert.equal(await web.evaluate(() => players.length), 2)
    await web.evaluate(() => window.clubhouseBack())
    await web.locator('#audio').evaluate((el) => el.click())
    await web.evaluate(() => { speechSynthesis.speaking = true })
    await web.locator('.pin.bed').evaluate((el) => el.click())
    assert.equal(await web.innerText('#buddyBubble'), audition.bunny.reading.fr)
    assert.equal(await web.evaluate(() => players.length), 2)
    // These buddies have different English and French casting choices. Both
    // generated lines and the original reading takes must follow the selection.
    await web.evaluate(() => {
        speechSynthesis.speaking = false
        window.clubhouseBack()
    })
    for (const species of ['dog', 'crystal_dragon']) {
        await web.locator('nav [data-view=studio]').evaluate(el => el.click())
        await web.locator('[data-value=' + species + ']').evaluate(el => el.click())
        await checkRecording('hello', species)
        await web.evaluate(() => window.clubhouseBack())
        await web.locator('.pin.bed').evaluate(el => el.click())
        await checkRecording(species === 'dog' ? 'story' : 'read', species)
        await web.evaluate(() => window.clubhouseBack())
    }
    assert.deepEqual(errors, [])
    console.log('PASS · bilingual offline clips, species, actions, encouragement, pause, mute, assignments and locks')
} finally {
    await browser.close()
}
