import { frenchText, frenchClues } from './fr.js'
import './fr.css'

const attributes = ['aria-label', 'title', 'alt', 'placeholder']
const skip = 'script, style, template, svg, textarea, [contenteditable], .assignmentLabel, [translate="no"]'
const originals = new WeakMap()
let observer

// Store the source on the node, never in markup. Reused elements (e.g. the
// sound button) can receive a new source string between locale changes.
function render(node, french, attribute) {
    const element = attribute ? node : node.parentElement
    const value = attribute ? node.getAttribute(attribute) : node.data
    if (!value || !element) return
    const previous = originals.get(node)?.get(attribute)
    const source = previous?.translated === value ? previous.source : value
    const text = source.trim()
    if (!text || !/[a-z]/i.test(text)) return
    let output = text
    if (french) {
        // The profile name and custom list titles are never dictionary keys.
        if (element.id === 'greeting') output = text.replace(/^Hi, /, 'Salut, ').replace(/!$/, ' !')
        else if (text === 'Buddy' && element.matches('.arc-picker h1')) output = 'Salle de'
        else if (text === 'Arcade' && element.matches('.arc-picker h1 span')) output = 'jeux'
        else if (element.parentElement?.id === 'practicePrompt') output = frenchClues[text] ?? text
        else output = frenchText(text)
    }
    const translated = source.replace(text, () => output)
    if (translated === value) return
    if (!originals.has(node)) originals.set(node, new Map())
    originals.get(node).set(attribute, { source, translated })
    if (attribute) node.setAttribute(attribute, translated)
    else node.data = translated
}

function translateTree(node, french) {
    if (node.nodeType === Node.TEXT_NODE) return render(node, french)
    if (node.nodeType !== Node.ELEMENT_NODE || node.matches(skip)) return
    for (const attribute of attributes) {
        if (node.hasAttribute(attribute)) render(node, french, attribute)
    }
    for (const child of node.childNodes) translateTree(child, french)
}

// The room, garden and arcade render HTML independently. Observe only text
// and accessible labels, ignoring all game-loop position and style updates.
// Never replace an element, move focus, or touch an input value.
export function localizeClubhouse(locale) {
    const preferred = locale && !/^system$/i.test(locale) ? locale : navigator.language
    const french = /^fr(?:[-_]|$)/i.test(preferred)
    if (!!observer === french) return
    observer?.disconnect()
    observer = null
    document.documentElement.lang = french ? 'fr' : 'en'
    document.title = french ? 'StudyBuddy · Mon club' : 'StudyBuddy · Clubhouse'
    translateTree(document.body, french)
    if (!french) return

    const options = { subtree: true, childList: true, characterData: true, attributeFilter: attributes }
    observer = new MutationObserver((records) => {
        // Ignore our own translations, including words also present in English.
        observer.disconnect()
        try {
            for (const record of records) {
                const { target } = record
                if (!target.isConnected || (target.parentElement ?? target).closest(skip)) continue
                if (record.type === 'childList') {
                    if (!target.matches(skip)) {
                        for (const node of record.addedNodes) translateTree(node, true)
                    }
                } else if (record.type === 'characterData') render(target, true)
                else if (!target.matches(skip)) render(target, true, record.attributeName)
            }
        } finally {
            observer.observe(document.body, options)
        }
    })
    observer.observe(document.body, options)
}
