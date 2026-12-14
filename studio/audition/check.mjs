// Run after building the standalone audition page.
import assert from 'node:assert/strict'
import { readFile } from 'node:fs/promises'
import { chromium } from 'playwright-core'

const html = await readFile(new URL('../dist-audition/index.html', import.meta.url), 'utf8')
const script = JSON.parse(await readFile(new URL('./script.json', import.meta.url), 'utf8'))
const timing = JSON.parse(await readFile(new URL('./timings.json', import.meta.url), 'utf8'))
const { buddies } = JSON.parse(await readFile(new URL('./cast.json', import.meta.url), 'utf8'))
const recordings = new Map()
for (const [buddy, scenes] of Object.entries(script)) {
    for (const scene of Object.keys(scenes)) {
        for (const locale of ['en', 'fr']) {
            for (const index of [0, 1, 2]) {
                const id = [buddy, index, locale, scene].join('-')
                const bytes = await readFile(new URL('./clips/' + id + '.mp3', import.meta.url))
                const encoded = bytes.toString('base64')
                assert(html.includes(encoded), id + ' not embedded')
                assert(!recordings.has(encoded), id + ' duplicate')
                recordings.set(encoded, id)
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
        assert.deepEqual(picked, index === undefined ? [] : [index])
    }
    const checkWidth = async () => {
        assert(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth + 1))
    }

    await page.goto(origin)
    assert(await page.isVisible('#character'))
    assert((await page.innerText('#review')).includes('6/6'))
    // A fresh copy starts with the Clubhouse cast. Each pick remains editable.
    for (const lang of ['fr', 'en']) {
        await tap(`[data-lang="${lang}"]`)
        for (const [id, { name, index }] of Object.entries(buddies)) {
            await tap(`#buddies [data-buddy="${id}"]`)
            await checkPick(index)
            assert.equal(await page.innerText(`[data-play="${index}"] strong`), name)
            await tap(`[data-pick="${index}"]`)
        }
    }
    await page.reload()
    await checkPick()
    assert((await page.innerText('#review')).includes('0/6'))
    await tap('#review')
    assert(await page.isDisabled('#download'))
    await tap('#closePicks')
    await checkWidth()
    // Check all embedded takes, including the ones we don't play through in the UI.
    await page.evaluate(async ({ clips, timing }) => {
        const decoder = new OfflineAudioContext(1, 1, 24000)
        for (const [encoded, id] of clips) {
            const bytes = Uint8Array.from(atob(encoded), c => c.charCodeAt(0))
            const audio = await decoder.decodeAudioData(bytes.buffer)
            if (Math.abs(audio.duration * 1000 - timing[id].ms) > 50) throw new Error('Timing mismatch for ' + id)
        }
    }, { clips: [...recordings], timing })
    await tap('#playAll')
    await heard(2)
    await tap('#playAll')
    await stopped()
    assert(await page.evaluate(() => new Set(window.auditions).size === 2))

    const auditions = [
        { buddy: 'bunny', scene: 'reading', en: 0, fr: 1 },
        { buddy: 'fox', scene: 'retry', en: 1, fr: 2 },
        { buddy: 'panda', scene: 'celebrate', en: 2, fr: 0 },
    ]
    for (const { buddy, scene, ...choice } of auditions) {
        await tap(`#buddies [data-buddy="${buddy}"]`)
        await tap(`[data-scene="${scene}"]`)
        for (const lang of ['en', 'fr']) {
            await tap(`[data-lang="${lang}"]`)
            await stopped()
            await checkPick()
            const index = choice[lang]
            if (buddy === 'bunny') await tap('[data-pick="2"]')
            await tap(`[data-pick="${index}"]`)
            await checkPick(index)
            const caption = await page.innerText('#caption')
            assert.equal(caption.replaceAll('\u00a0', ' '), script[buddy][scene][lang])
            if (lang === 'fr') assert(!/ [!?]/.test(caption), caption)
            const count = await page.evaluate(() => window.auditions.length)
            await tap(`#choices [data-play="${index}"]`)
            await heard(count + 1)
            const encoded = await page.evaluate(() => window.auditions.at(-1).split(',')[1])
            assert.equal(recordings.get(encoded), [buddy, index, lang, scene].join('-'))
        }
    }
    await page.reload()
    await stopped()
    await page.setViewportSize({ width: 390, height: 844 })
    assert.equal(await page.getAttribute('[data-lang="fr"]', 'aria-pressed'), 'true')
    assert((await page.innerText('#review')).includes('6/6'))
    for (const lang of ['en', 'fr']) {
        await tap(`[data-lang="${lang}"]`)
        for (const { buddy, ...choice } of auditions) {
            await tap(`#buddies [data-buddy="${buddy}"]`)
            await checkPick(choice[lang])
            await checkWidth()
        }
    }
    await tap('#review')
    assert(await page.isVisible('#picks'))
    await checkWidth()
    assert(await page.locator('#picks').evaluate(el => el.scrollWidth <= el.clientWidth + 1))
    const downloaded = page.waitForEvent('download')
    await tap('#download')
    const file = await downloaded
    const picks = JSON.parse(await readFile(await file.path(), 'utf8'))
    assert.deepEqual(picks, {
        en: { bunny: 'Clover', fox: 'Ember', panda: 'Mochi' },
        fr: { bunny: 'Petal', fox: 'Finn', panda: 'Bao' },
    })
    for (const [lang, choices] of Object.entries(picks)) {
        for (const [buddy, name] of Object.entries(choices)) {
            const row = page.locator(`[data-review="${buddy}"][data-locale="${lang}"]`)
            assert((await row.innerText()).includes(name))
        }
    }
    await tap('[data-review="fox"][data-locale="en"]')
    assert(await page.isHidden('#picks'))
    assert.equal(await page.getAttribute('[data-lang="en"]', 'aria-pressed'), 'true')
    assert.equal(await page.getAttribute('[data-buddy="fox"]', 'aria-pressed'), 'true')
    await checkPick(1)

    // Only the English cast is unchanged from the previous shared selection.
    await page.evaluate(() => {
        localStorage.clear()
        localStorage.setItem('studybuddy.voice-auditions.v1', JSON.stringify({ lang: 'en', bunny: 'Petal' }))
    })
    await page.reload()
    assert((await page.innerText('#review')).includes('1/6'))
    await checkPick(1)
    await tap('[data-lang="fr"]')
    await checkPick()
    await tap('[data-pick="0"]')
    await tap('[data-pick="0"]')
    await page.reload()
    await checkPick()
    await tap('[data-lang="en"]')
    await checkPick(1)
    assert.deepEqual(errors, [])
    console.log('Passed offline audio, queue, per-language picks, migration, export and phone layout.')
} finally {
    await browser.close()
}
