// Run after building the standalone audition page.
import assert from 'node:assert/strict'
import { readFile } from 'node:fs/promises'
import { chromium } from 'playwright-core'
import { avatars } from '../src/species.js'
import { collectionFrench } from '../src/frCollection.js'

const html = await readFile(new URL('../dist-audition/index.html', import.meta.url), 'utf8')
const script = JSON.parse(await readFile(new URL('./script.json', import.meta.url), 'utf8'))
const timing = JSON.parse(await readFile(new URL('./timings.json', import.meta.url), 'utf8'))
const cast = JSON.parse(await readFile(new URL('./cast.json', import.meta.url), 'utf8'))
const names = JSON.parse(await readFile(new URL('./crew.json', import.meta.url), 'utf8'))
const ids = Object.keys(names)
const labels = Object.fromEntries(avatars.map(({ id, label }) => [id, { en: label, fr: collectionFrench[label] }]))
const locales = ['en', 'fr']
const scenes = ['reading', 'retry', 'celebrate']
const total = ids.length * locales.length
assert.deepEqual([...ids].sort(), avatars.map(({ id }) => id).sort())
assert.deepEqual(Object.keys(script).sort(), [...ids].sort())
const recordings = new Map()
for (const buddy of ids) {
    assert.equal(names[buddy].length, 3, buddy)
    assert.equal(new Set(names[buddy]).size, 3, buddy)
    assert.deepEqual(Object.keys(script[buddy]).sort(), [...scenes].sort(), buddy)
    for (const scene of scenes) {
        for (const locale of locales) {
            assert(script[buddy][scene][locale].trim(), [buddy, scene, locale].join('/'))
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
assert.equal(recordings.size, total * scenes.length * 3)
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
        // Read each WebGL frame immediately after selection, before the compositor clears it.
        window.buddyFrames = {}
        document.addEventListener('click', ({ target }) => {
            const id = target.closest('[data-buddy]')?.dataset.buddy
            const canvas = document.querySelector('#character')
            if (id && !canvas.hidden) window.buddyFrames[id] ??= canvas.toDataURL()
        })
    })
    const tap = async selector => {
        await page.locator(selector).tap()
        assert.deepEqual(errors, [], selector)
    }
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
        const [content, viewport] = await page.evaluate(() => [document.documentElement.scrollWidth, innerWidth])
        assert(content <= viewport + 1, `Content width ${content}px exceeds the ${viewport}px viewport`)
    }
    const checkCount = async n => assert.equal(await page.innerText('#review b'), n + '/' + total)
    const choose = async buddy => {
        await tap(`#buddies [data-buddy="${buddy}"]`)
        assert.equal(await page.getAttribute('body', 'data-active'), buddy)
        assert.equal(await page.getAttribute('#buddies [aria-pressed=true]', 'data-buddy'), buddy)
        assert.deepEqual(await page.locator('#choices [data-play] strong').allTextContents(), names[buddy])
    }

    await page.goto(origin)
    assert.deepEqual(errors, [])
    assert(await page.isVisible('#character'))
    assert.equal(await page.getAttribute('body', 'data-active'), 'cat')
    await checkCount(total)
    await tap('#review')
    const initialDownload = page.waitForEvent('download')
    await tap('#download')
    assert.deepEqual(JSON.parse(await readFile(await (await initialDownload).path(), 'utf8')), cast.picks)
    await tap('#closePicks')
    const buttons = await page.locator('#buddies [data-buddy]').evaluateAll(items =>
        items.map(button => [button.dataset.buddy, button.querySelector('img').src]))
    assert.deepEqual(buttons.map(([buddy]) => buddy).sort(), [...ids].sort())
    for (const [buddy, src] of buttons) {
        const image = await readFile(new URL(`../src/thumbs/${buddy}.webp`, import.meta.url))
        assert(src.endsWith(image.toString('base64')), 'Wrong portrait for ' + buddy)
    }
    // A fresh copy starts with the Clubhouse cast. Each pick remains editable.
    for (const lang of ['fr', 'en']) {
        await tap(`[data-lang="${lang}"]`)
        for (const id of ids) {
            const name = cast.picks[lang][id]
            const index = names[id].indexOf(name)
            assert(index >= 0, id + '/' + lang)
            await choose(id)
            await checkPick(index)
            assert.equal(await page.innerText(`[data-play="${index}"] strong`), name)
            await tap(`[data-pick="${index}"]`)
        }
    }
    await page.reload()
    await checkPick()
    await checkCount(0)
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
            if (!audio.getChannelData(0).some(sample => Math.abs(sample) > .05)) throw new Error('Silent clip ' + id)
            if (Math.abs(audio.duration * 1000 - timing[id].ms) > 50) throw new Error('Timing mismatch for ' + id)
        }
    }, { clips: [...recordings], timing })
    await tap('#playAll')
    await heard(2)
    await tap('#playAll')
    await stopped()
    assert(await page.evaluate(() => new Set(window.auditions).size === 2))

    const auditions = ids.map((buddy, i) => ({
        buddy, scene: scenes[i % scenes.length], en: i % 3, fr: (i + 1) % 3,
    }))
    const expected = { en: {}, fr: {} }
    for (const { buddy, scene, ...choice } of auditions) {
        await choose(buddy)
        await tap(`[data-scene="${scene}"]`)
        for (const lang of locales) {
            await tap(`[data-lang="${lang}"]`)
            await stopped()
            assert.equal(await page.innerText('#actorTitle'), labels[buddy][lang])
            await checkPick()
            const index = choice[lang]
            expected[lang][buddy] = names[buddy][index]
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
    assert.equal(await page.evaluate(() => new Set(Object.values(window.buddyFrames)).size), ids.length,
        'Each buddy must render a distinct character')
    // Exercise the portrait fallback on mobile browsers without a WebGL context.
    await page.setViewportSize({ width: 390, height: 844 })
    await page.addInitScript(() => {
        const getContext = HTMLCanvasElement.prototype.getContext
        HTMLCanvasElement.prototype.getContext = function (kind, options) {
            return kind.startsWith('webgl') ? null : getContext.call(this, kind, options)
        }
    })
    await page.reload()
    await stopped()
    assert(await page.isVisible('#portrait'))
    assert.equal(await page.getAttribute('[data-lang="fr"]', 'aria-pressed'), 'true')
    await checkCount(total)
    for (const lang of locales) {
        await tap(`[data-lang="${lang}"]`)
        for (const { buddy, ...choice } of auditions) {
            await choose(buddy)
            assert(await page.evaluate(() => document.querySelector('#portrait').src ===
                document.querySelector('#buddies [aria-pressed=true] img').src), buddy)
            await checkPick(choice[lang])
            await checkWidth()
        }
    }
    await page.setViewportSize({ width: 320, height: 568 })
    await tap('#review')
    assert(await page.isVisible('#picks'))
    await checkWidth()
    assert(await page.locator('#picks').evaluate(el => el.scrollWidth <= el.clientWidth + 1))
    assert(await page.locator('#saved').evaluate(el => el.scrollWidth <= el.clientWidth + 1))
    const downloaded = page.waitForEvent('download')
    await tap('#download')
    const file = await downloaded
    const picks = JSON.parse(await readFile(await file.path(), 'utf8'))
    assert.deepEqual(picks, expected)
    for (const [lang, choices] of Object.entries(picks)) {
        for (const [buddy, name] of Object.entries(choices)) {
            const row = page.locator(`[data-review="${buddy}"][data-locale="${lang}"]`)
            assert((await row.innerText()).includes(name))
        }
    }
    // Reach a buddy at the end of the scrollable list on a small phone.
    const last = await page.locator('[data-review][data-locale="en"]').last().getAttribute('data-review')
    await tap(`[data-review="${last}"][data-locale="en"]`)
    assert(await page.isHidden('#picks'))
    assert.equal(await page.getAttribute('[data-lang="en"]', 'aria-pressed'), 'true')
    assert.equal(await page.getAttribute('#buddies [aria-pressed=true]', 'data-buddy'), last)
    await checkPick(names[last].indexOf(picks.en[last]))

    // Existing per-language choices survive the expanded roster. Empty slots stay empty.
    await page.evaluate(() => {
        localStorage.setItem('studybuddy.voice-auditions.v2', JSON.stringify({
            lang: 'fr', en: { bunny: 'Pip', fox: 'Scout' }, fr: { bunny: 'Petal', panda: 'Lulu' },
        }))
    })
    await page.reload()
    await checkCount(4)
    assert.equal(await page.getAttribute('[data-lang="fr"]', 'aria-pressed'), 'true')
    await checkPick()
    await choose('bunny')
    await checkPick(1)
    await tap('[data-lang="en"]')
    await checkPick(2)
    await choose('panda')
    await checkPick()

    // Only the English cast is unchanged from the previous shared selection.
    await page.evaluate(() => {
        localStorage.clear()
        localStorage.setItem('studybuddy.voice-auditions.v1', JSON.stringify({ lang: 'en', bunny: 'Petal' }))
    })
    await page.reload()
    await checkCount(1)
    await choose('bunny')
    await checkPick(1)
    await tap('[data-lang="fr"]')
    await checkPick()
    await tap('[data-pick="0"]')
    await tap('[data-pick="0"]')
    await page.reload()
    await choose('bunny')
    await checkPick()
    await tap('[data-lang="en"]')
    await checkPick(1)
    assert.deepEqual(errors, [])
    console.log(`Passed ${recordings.size} offline recordings, ${ids.length} characters, queue, both languages, migration, export and phone layout.`)
} finally {
    await browser.close()
}
