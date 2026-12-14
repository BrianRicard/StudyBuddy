import { readFileSync } from 'node:fs'
import { fileURLToPath } from 'node:url'
import { avatars } from '../src/species.js'
import { voiceLines } from '../src/voiceLines.js'

const moduleId = 'virtual:buddy-voices'

// The standalone page must work offline from file://. On Android keep this
// payload out of the WebView and stream each recording from the APK instead.
function packs(plugin, android) {
    const voices = {}
    const ids = Object.keys(voiceLines)
    for (const { id } of avatars) {
        if (!android) voices[id] = {}
        for (const lang of ['en', 'fr']) {
            const file = fileURLToPath(new URL(`../voices/${id}/${lang}.json`, import.meta.url))
            if (!android) plugin.addWatchFile(file)
            const clips = JSON.parse(readFileSync(file, 'utf8'))
            if (!ids.length || Object.keys(clips).length !== ids.length)
                throw new Error(`Expected ${ids.length} clips in ${file}`)
            for (const key of ids) {
                if (!/^[a-z][a-z0-9_]{0,39}$/.test(key) || typeof clips[key] !== 'string')
                    throw new Error(`Invalid or missing clip ${key} in ${file}`)
                const source = Buffer.from(clips[key], 'base64')
                if (source.toString('base64') !== clips[key] ||
                    source.toString('ascii', 0, 4) !== 'OggS' || !source.includes('OpusHead'))
                    throw new Error(`Expected Ogg Opus for ${key} in ${file}`)
                if (android) {
                    plugin.emitFile({ type: 'asset', fileName: `voices/${id}/${lang}/${key}.ogg`, source })
                }
            }
            if (!android) voices[id][lang] = clips
        }
    }
    return voices
}

export function bundleVoices(android) {
    return {
        name: 'bundle-buddy-voices',
        enforce: 'post',
        resolveId(id) {
            if (id === moduleId) return '\0' + moduleId
        },
        load(id) {
            if (id !== '\0' + moduleId) return
            return android ? 'export default {}' : 'export default ' + JSON.stringify(packs(this, false))
        },
        // Only emit the Android assets after viteSingleFile has inlined the page.
        generateBundle: {
            order: 'post',
            handler() {
                if (android) packs(this, true)
            },
        },
    }
}
