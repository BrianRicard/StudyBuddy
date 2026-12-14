// Run after building the standalone audition page.
import assert from 'node:assert/strict'
import { readFile } from 'node:fs/promises'
import { chromium } from 'playwright-core'

const html = await readFile(new URL('../dist-audition/index.html', import.meta.url), 'utf8')
const script = JSON.parse(await readFile(new URL('./script.json', import.meta.url), 'utf8'))
const timing = JSON.parse(await readFile(new URL('./timings.json', import.meta.url), 'utf8'))
const recordings = new Set()
for (const [buddy, scenes] of Object.entries(script)) {
    for (const scene of Object.keys(scenes)) {
        for (const locale of ['en', 'fr']) {
            for (const index of [0, 1, 2]) {
                const id = [buddy, index, locale, scene].join('-')
                const bytes = await readFile(new URL('./clips/' + id + '.mp3', import.meta.url))
                const encoded = bytes.toString('base64')
                assert(html.includes(encoded), id + ' not embedded')
                assert(!recordings.has(encoded), id + ' duplicate')
                recordings.add(encoded)
                const { levels, peaks, ms } = timing[id]
                assert(ms >= 600 && ms <= 6100, id)
                assert.match(peaks, /^\d{49}$/)
                assert.match(levels, /^[0-9]*[5-9][0-9]*0$/)
                assert(Math.abs(levels.length - 1 - ms / 50) <= 1, id)
            }
        }
    }
}
assert.equal(recordings.size, 54)
assert.equal(Object.keys(timing).length, recordings.size)
const origin = 'https://audition.invalid/'
const browser = await chromium.launch({
    executablePath: process.env.CHROMIUM_PATH || '/usr/bin/chromium',
    args: ['--enable-unsafe-swiftshader', '--use-angle=swiftshader'],
})

try {
    const page = await browser.newPage({
        viewport: { width: 1280, height: 800 }, deviceScaleFactor: 0.5,
        hasTouch: true, locale: 'en-CA', reducedMotion: 'reduce', serviceWorkers: 'block',
    })
    const errors = []
    page.on('pageerror', error => errors.push(error.message))
    await page.route('**/*', route => {
        const request = route.request()
        if (request.url() === origin && request.isNavigationRequest())
            return route.fulfill({ body: html, contentType: 'text/html;charset=utf-8' })
        errors.push('Unexpected network request ' + request.url().slice(0, 120))
        return route.abort()
    })
    // Observe the native decoder. A button changing colour alone is not a playback test.
    await page.addInitScript(() => {
        window.auditions = []
        document.addEventListener('playing', ({ target }) => {
            if (target.id === 'voice') window.auditions.push(target.currentSrc)
        }, true)
    })
    const tap = selector => page.locator(selector).tap()
    const heard = count => page.waitForFunction(n => {
        const audio = document.querySelector('#voice')
        return window.auditions.length >= n && !audio.paused && audio.currentTime > 0 && audio.duration > 0
    }, count)
    const stopped = () => page.waitForFunction(() => document.querySelector('#voice').paused)
    const checkPick = async index => {
        const picked = await page.locator('#choices [data-pick][aria-pressed="true"]').evaluateAll(
            buttons => buttons.map(button => Number(button.dataset.pick)),
        )
        assert.deepEqual(picked, [index])
    }
    const checkWidth = async () => {
        assert(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth + 1))
    }

    await page.goto(origin)
    assert(await page.isVisible('#character'))
    await checkWidth()
    await tap('#playAll')
    await heard(2)
    await tap('#playAll')
    await stopped()
    assert(await page.evaluate(() => new Set(window.auditions).size === 2))

    const buddies = Object.keys(script)
    for (const [index, buddy] of buddies.entries()) {
        const scene = ['reading', 'retry', 'celebrate'][index]
        await tap(`#buddies [data-buddy="${buddy}"]`)
        await tap(`[data-scene="${scene}"]`)
        await tap('[data-lang="en"]')
        if (index === 0) await tap('[data-pick="2"]')
        await tap(`[data-pick="${index}"]`)
        for (const lang of ['en', 'fr']) {
            if (lang === 'fr') {
                await tap('[data-lang="fr"]')
                await stopped()
            }
            await checkPick(index)
            const caption = await page.innerText('#caption')
            assert(caption.includes(script[buddy][scene][lang]), caption)
            const count = await page.evaluate(() => window.auditions.length)
            await tap(`#choices [data-play="${index}"]`)
            await heard(count + 1)
        }
    }
    // Two queue items, then six takes. The English Bunny line also occurs in the queue.
    assert(await page.evaluate(() => new Set(window.auditions.slice(2)).size === 6))
    await page.reload()
    await stopped()
    await page.setViewportSize({ width: 390, height: 844 })
    await tap('[data-lang="fr"]')
    for (const [index, buddy] of buddies.entries()) {
        await tap(`#buddies [data-buddy="${buddy}"]`)
        await checkPick(index)
        await checkWidth()
    }
    await tap('#review')
    assert(await page.isVisible('#picks'))
    await checkWidth()
    const downloaded = page.waitForEvent('download')
    await tap('#download')
    const file = await downloaded
    const picks = JSON.parse(await readFile(await file.path(), 'utf8'))
    assert.deepEqual(picks, { bunny: 'Clover', fox: 'Ember', panda: 'Mochi' })
    await tap('#closePicks')
    assert(await page.isHidden('#picks'))
    assert.deepEqual(errors, [])
    console.log('Passed offline audio, queue, three bilingual buddies, saved choices and phone layout.')
} finally {
    await browser.close()
}
