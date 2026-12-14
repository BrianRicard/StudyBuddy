import { readFileSync } from 'node:fs'
import { defineConfig } from 'vite'
import { viteSingleFile } from 'vite-plugin-singlefile'
import { bundleVoices } from './tools/bundleVoices.js'

// Keep the redistribution notices with the downloadable demo, even offline.
const notices = ['three', 'lucide', '@fontsource-variable/nunito']
    .map(
        (name) =>
            name +
            '\n' +
            readFileSync(new URL('./node_modules/' + name + '/LICENSE', import.meta.url), 'utf8'),
    )
    .join('\n\n')
export default defineConfig(({ mode }) => ({
    root: mode === 'audition' ? 'audition' : '.',
    plugins: [
        viteSingleFile(),
        mode !== 'audition' && bundleVoices(mode === 'android'),
        {
            name: 'bundle-licenses',
            transformIndexHtml: {
                order: 'post',
                handler(html) {
                    return html.replace(
                        '</body>',
                        '<template id="licenses"><pre>' +
                            notices.replaceAll('&', '&amp;').replaceAll('<', '&lt;') +
                            '</pre></template></body>',
                    )
                },
            },
        },
    ],
    build: {
        target: 'es2022',
        reportCompressedSize: false,
        outDir: mode === 'audition' ? '../dist-audition' : mode === 'android' ? 'dist-android' : 'dist',
        emptyOutDir: true,
    },
}))
