// Exercise the JS end of the Android bridge using a local document at two distinct
// HTTPS origins. Android's own tests cover the host, intent map and profile key.
import assert from 'node:assert/strict'
import { readFile } from 'node:fs/promises'
import { createHash } from 'node:crypto'
import { chromium } from 'playwright-core'
import { withCompletedHomework } from './completedHomework.mjs'

const html = await readFile(new URL('../dist/index.html', import.meta.url), 'utf8')
const scripts = Array.from(html.matchAll(/<script[^>]*>([\s\S]*?)<\/script>/g))
assert.equal(scripts.length, 1)
const hash = createHash('sha256').update(scripts[0][1].replaceAll(/\r\n?/g, '\n')).digest('base64')
const policy =
    "default-src 'none'; script-src 'sha256-" +
    hash +
    "'; style-src 'unsafe-inline'; img-src data: blob:; font-src data:; media-src data: blob:; form-action 'none'; base-uri 'none'"
const documentHtml = html.replace(
    '<head>',
    '<head><meta http-equiv="Content-Security-Policy" content="' + policy + '">',
)
const browser = await chromium.launch({
    executablePath: process.env.CHROMIUM_PATH || '/usr/bin/chromium',
    args: ['--enable-unsafe-swiftshader', '--use-angle=swiftshader'],
})
const errors = []
try {
    const page = await browser.newPage({
        viewport: { width: 1280, height: 800 },
        deviceScaleFactor: 0.5, // Keep tablet CSS dimensions while limiting SwiftShader's fill cost.
        hasTouch: true,
        timezoneId: 'America/Toronto',
    })
    page.setDefaultTimeout(90_000)
    // A completed standalone round must never unlock a native profile.
    await withCompletedHomework(page)
    page.on('pageerror', (e) => errors.push(e.message))
    page.on('console', (m) => {
        if (m.type() === 'error') errors.push(m.text())
    })
    await page.route('**/*', (route) => {
        if (
            route.request().resourceType() !== 'document' ||
            !route.request().url().endsWith('.studybuddy.invalid/')
        ) {
            errors.push(route.request().url())
            return route.abort()
        }
        return route.fulfill({ status: 200, contentType: 'text/html; charset=utf-8', body: documentHtml })
    })
    await page.addInitScript(() => {
        const first = location.hostname.startsWith('p-a.')
        window.events = []
        window.buddies = []
        window.data = {
            name: first ? '<b>"Zoe"</b>' : 'Alex',
            earned: first ? 1071 : 0,
            sound: false,
            streak: 3,
            reduced: true,
            dailyGoal: 4,
            sessions: 1,
            next: 'reading',
            homework: JSON.parse(sessionStorage.getItem('lessonReturn')),
        }
        window.ClubhouseAndroid = {
            snapshot: () => JSON.stringify(data),
            loadRoom: () => sessionStorage.getItem('nativeRoom'),
            saveRoom: (room) => {
                sessionStorage.setItem('nativeRoom', room)
                return true
            },
            launch: (id) => events.push(id),
            setBuddy: (id) => buddies.push(id),
            setSound: (value) => {
                events.push('sound-' + value)
                data.sound = value
            },
            ready: () => events.push('ready'),
            fallback: () => events.push('fallback'),
        }
    })
    const load = async (profile) => {
        await page.goto('https://p-' + profile + '.studybuddy.invalid/')
        assert.deepEqual(await page.evaluate(() => events), ['ready'], errors.join('\n'))
    }
    const click = (selector) => page.locator(selector).tap()
    const run = (selector) => page.locator(selector).evaluate((el) => el.click())
    const back = () => page.evaluate(() => window.clubhouseBack())
    const save = () => page.evaluate(() => JSON.parse(localStorage.getItem('studybuddy-studio-v1')))
    const buddyHistory = () => page.evaluate(() => buddies)
    const updateHomework = (dictee, tables, day) =>
        page.evaluate(
            (homework) => {
                // Use the browser's local date. Playwright's fake clock also
                // replaces requestAnimationFrame, which drives the TV camera.
                homework.day ??= new Date().toLocaleDateString('sv-SE')
                data.homework = homework
                window.clubhouseUpdate(structuredClone(data))
            },
            { day, dictee: { target: 1, done: dictee }, tables: { target: 2, done: tables } },
        )
    const isLocked = () => page.locator('body[data-locked]').isVisible()
    await load('a')
    assert.deepEqual(await buddyHistory(), ['bunny'])
    assert.equal(await page.innerText('#greeting'), 'Hi, <b>"Zoe"</b>!')
    assert.equal(await page.locator('#greeting b').count(), 0)
    assert(await isLocked())
    assert(await page.isVisible('aside .checking'))
    await updateHomework(1, 2, '2000-01-01')
    assert(await isLocked())
    await updateHomework(0, 0)
    await page.evaluate(() => {
        Object.assign(data.homework.dictee, { label: '<b>Week 5</b>', resume: true, progress: 3, total: 7 })
        Object.assign(data.homework.tables, { label: '× 20', resume: true, progress: 19, total: 20 })
        window.clubhouseUpdate(structuredClone(data))
    })
    assert.match(await page.innerText('aside [data-homework=tables]'), /Continue · 19 \/ 20 · 0 \/ 2 sessions · × 20/)
    assert.match(await page.innerText('aside [data-homework=dictee]'), /Continue · 3 \/ 7 · <b>Week 5<\/b>/)
    assert.equal(await page.locator('.assignmentLabel b').count(), 0)
    await click('nav [data-view=garden]')
    assert.equal(await page.getAttribute('body', 'data-view'), 'room')
    await click('dialog [data-homework=dictee]')
    assert(await isLocked())
    await updateHomework(1, 1)
    assert(await page.isVisible('aside .complete[data-homework=dictee]'))
    assert.match(await page.innerText('aside [data-homework=tables]'), /1 \/ 2 sessions/)
    await click('aside [data-homework=tables]')
    await click('.pin.tv')
    assert(await page.isVisible('dialog[open] .homeworkPrompt'))
    assert.equal(await page.getAttribute('#scene', 'data-seat'), null)
    assert.deepEqual((await save()).homeworkDone, ['dictee', 'tables'])
    await updateHomework(1, 2)
    assert(!(await isLocked()))
    assert.equal((await save()).homeworkCelebrated, true)
    assert.match(await page.textContent('#status'), /Garden and Arcade are open/)
    assert(!(await page.isVisible('dialog[open]')))
    await click('nav [data-view=garden]')
    assert.equal(await page.getAttribute('body', 'data-view'), 'garden')
    await updateHomework(1, 1)
    assert(await isLocked())
    assert.equal(await page.getAttribute('body', 'data-view'), 'room')
    await updateHomework(1, 2)
    await click('nav [data-view=garden]')
    await click('[data-seed=radish]')
    await click('[data-garden=plant]')
    await click('[data-pin=water]')
    await click('[data-garden=guide]')
    assert(await back())
    assert.equal((await save()).garden.plots[0].step, 1)
    assert(await back())
    await click('.next')
    // Parent-assigned labs need their own shortcuts even though the desk offers a single hub.
    for (const lab of ['fractionsLab', 'clockLab', 'wordProblemsLab', 'geometryLab', 'moneyLab']) {
        await page.evaluate((next) => {
            data.next = next
            window.clubhouseUpdate(structuredClone(data))
        }, lab)
        assert.equal(await page.getAttribute('.next', 'data-launch'), lab)
    }
    assert.match(await page.innerText('.next'), /Canadian money/)
    await click('.next')
    const routes = {
        desk: ['math', 'tables', 'mathLabs', 'mathChallenge'],
        bed: ['reading', 'poems'],
        books: ['dictee', 'wordGarden', 'conjugation', 'atelier', 'grammar'],
    }
    for (const [id, options] of Object.entries(routes)) {
        await click('.pin.' + id)
        assert.deepEqual(
            await page
                .locator('[data-launch]:not(.next)')
                .evaluateAll((nodes) => nodes.map((n) => n.dataset.launch)),
            options,
        )
        await click('dialog [data-launch=' + options[0] + ']')
    }
    await click('#profile')
    assert.equal(await page.innerText('[data-launch=rewards]'), 'Classic rewards')
    assert.equal(await page.locator('[data-launch=chest]').count(), 0)
    await click('[data-launch=profiles]')
    await click('#audio')
    assert.deepEqual(await page.evaluate(() => events), [
        'ready',
        'homeworkDictee',
        'homeworkTables',
        'reading',
        'moneyLab',
        'math',
        'reading',
        'dictee',
        'profiles',
        'sound-true',
    ])
    await page.evaluate(() => {
        data.earned += 24
        window.clubhouseUpdate(data)
        window.clubhouseUpdate(data)
    })
    assert.equal((await save()).stars, 1115)
    await click('[data-action=pets]')
    await click('[data-value=dragon]')
    assert.equal((await save()).pet, 'kitten')
    assert(await back())
    await click('[data-value=dragon]')
    await click('[data-buy=pet]')
    await click('[data-category=animal]')
    await click('[data-value=royal_unicorn]')
    assert.deepEqual(await buddyHistory(), ['bunny'])
    await click('[data-buy=animal]')
    assert.deepEqual(await buddyHistory(), ['bunny', 'royal_unicorn'])
    for (const [key, id] of Object.entries({
        hat: 'berry_beret',
        outfit: 'sailor',
        shoes: 'high_tops',
        backpack: 'satchel',
        glasses: 'readers',
        charm: 'red_bow',
    })) {
        await run('[data-category=' + key + ']')
        await run('[data-value=' + id + ']')
        assert.equal((await save())[key], id)
    }
    assert(await back())
    await click('[data-action=decorate]')
    await click('[data-action=upgrades]')
    await click('[data-value=terrace]')
    await click('[data-buy=expansion]')
    assert.equal((await save()).stars, 25)
    await click('[data-action=sky]')
    await click('[data-value=dusk]')
    await click('[data-value=rain]')
    assert(await back())
    await click('.deckGarden')
    assert.equal(await page.locator('body').getAttribute('data-view'), 'garden')
    assert(await back())
    await page.evaluate(() => {
        data.reduced = false
        window.clubhouseUpdate(data)
    })
    await click('.pin.tv')
    await page.locator('[data-phase=seated]').waitFor()
    await click('[data-action=arcade]')
    await page.locator('#scene[data-phase=zoom]').waitFor()
    await page.locator('dialog.sb-arcade[open]').waitFor()
    assert.equal(await page.locator('#scene').getAttribute('data-phase'), 'playing')
    await click('[data-arc=cloud-hop]')
    assert(await back())
    assert(await back())
    await page.locator('#scene:not([data-seat])').waitFor()
    assert.equal(await back(), false)
    await load('b')
    assert.deepEqual(await buddyHistory(), ['bunny'])
    assert(await isLocked())
    assert.deepEqual((await save()).garden.plots, [null, null, null])
    assert.equal((await save()).stars, 20)
    assert.equal((await save()).pet, 'kitten')
    assert.equal((await save()).expansion, 'cottage')
    await click('#profile')
    await click('[data-action=classic]')
    assert.deepEqual(await page.evaluate(() => events), ['ready', 'fallback'])
    await load('a')
    assert.deepEqual(await buddyHistory(), ['royal_unicorn'])
    const first = await save()
    assert.deepEqual(first.garden.plots[0], { kind: 'radish', step: 1 })
    assert.equal(first.stars, 25)
    assert.equal(first.pet, 'dragon')
    assert.equal(first.animal, 'royal_unicorn')
    assert.equal(first.expansion, 'terrace')
    assert.equal(first.weather, 'rain')
    assert.equal(first.daylight, 'dusk')
    // Android can recreate the entire WebView when a lesson finishes.
    await updateHomework(1, 1)
    assert.equal((await save()).homeworkCelebrated, false)
    await page.evaluate(() => {
        data.homework.tables.done = 2
        sessionStorage.setItem('lessonReturn', JSON.stringify(data.homework))
        // An imported backup must supersede the old WebView's local cache.
        const room = JSON.parse(sessionStorage.getItem('nativeRoom'))
        room.stars = 42
        room.pet = 'puppy'
        room.owned.push('puppy')
        sessionStorage.setItem('nativeRoom', JSON.stringify(room))
    })
    await page.reload()
    assert.equal((await save()).stars, 42)
    assert.equal((await save()).pet, 'puppy')
    assert.equal((await save()).homeworkCelebrated, true)
    assert.deepEqual(await page.evaluate(() => JSON.parse(sessionStorage.getItem('nativeRoom'))), await save())
    assert.match(await page.textContent('#status'), /Garden and Arcade are open/)
    await page.reload()
    assert.equal(await page.textContent('#status'), '')
    await page.addInitScript(() => {
        HTMLCanvasElement.prototype.getContext = () => null
    })
    await page.reload()
    assert.deepEqual(await page.evaluate(() => events), ['fallback'])
    assert.deepEqual(errors, [])
    console.log(
        'Passed offline bridge, daily homework locks, buddy sync, profile isolation, Android routes, reward sync, 3D shopping, expanded room, animated TV camera, back controls and WebGL fallback.',
    )
} finally {
    await browser.close()
}
