import { decorationArt } from './decorationArt.js'
import { keepsakes, keepsakeArt, gardenGifts } from './keepsakes.js'
import { price, equip } from './state.js'
import { Star, createElement } from 'lucide'
import { defaultLayout, spots, swapItems, displayItem } from './layout.js'

const items = { lamp: 'Lamp', sprout: 'Sprout', bear: 'Teddy', rocket: 'Rocket' }
const starter = Object.entries(items).map(([id, label]) => ({ id, label, price: 0 }))
for (const { id, label } of [...keepsakes, ...gardenGifts]) items[id] = label
const art = (id) => decorationArt(id) || keepsakeArt(id)
const star = createElement(Star, { width: 14, height: 14, 'aria-hidden': 'true' }).outerHTML
const places = { nightstand: 'Nightstand', wardrobe: 'Wardrobe', desk: 'Desk', bookshelf: 'Bookshelf' }

export function createArranger(state, onChange, cue, preview) {
    const pins = document.querySelector('#spots')
    const history = state.plans.map(() => ({ past: [], future: [] }))
    let selected = null,
        trial = null
    function shelf() {
        const spot = selected || 'nightstand'
        const cost = trial ? price(state, 'keepsake', trial) : 0
        const confirm = trial
            ? '<div class="trial"><button data-gift="cancel" aria-label="Cancel preview">×</button>' +
              '<div><strong>' +
              items[trial] +
              '</strong><small>' +
              (cost <= state.stars ? 'Previewing' : cost - state.stars + ' more stars') +
              '</small></div>' +
              (cost <= state.stars
                  ? '<button data-gift="confirm" class="unlock">Buy ' + star + cost + '</button>'
                  : '') +
              '</div>'
            : ''
        const harvest = gardenGifts.filter((item) => state.owned.includes(item.id))
        const cards = [...harvest, ...keepsakes, ...starter]
            .map((item) => {
                const owned = !item.price || state.owned.includes(item.id)
                const active = (trial || state.layout[spot]) === item.id
                const placed = spots.find((key) => state.layout[key] === item.id)
                return (
                    '<button data-gift="' +
                    item.id +
                    '" aria-pressed="' +
                    active +
                    '">' +
                    art(item.id) +
                    item.label +
                    (owned
                        ? '<small>' + (placed ? places[placed] : 'Owned') + '</small>'
                        : '<span class="price">' + star + item.price + '</span>') +
                    '</button>'
                )
            })
            .join('')
        document.querySelector('#giftShelf').innerHTML =
            '<h2>Gifts for the ' +
            places[spot].toLowerCase() +
            '</h2>' +
            confirm +
            '<div class="choices">' +
            cards +
            '</div>'
    }
    function cancelPreview() {
        if (!trial) return false
        trial = null
        preview(state.layout)
        render()
        return true
    }
    function gift(id) {
        if (id === 'cancel') return cancelPreview()
        const spot = selected || 'nightstand'
        if (id === 'confirm') {
            if (!trial || !equip(state, 'keepsake', trial)) return
            id = trial
        } else if (!Object.hasOwn(items, id)) return
        else if (gardenGifts.some((item) => item.id === id) && !state.owned.includes(id)) return
        else if (keepsakes.some((item) => item.id === id) && price(state, 'keepsake', id)) {
            trial = id
            preview(displayItem(state.layout, spot, id))
            render('Previewing ' + items[id] + ' on the ' + places[spot].toLowerCase())
            cue([587, 784])
            return
        }
        const layout = displayItem(state.layout, spot, id)
        if (layout === state.layout) return cancelPreview()
        trial = null
        apply(layout, items[id] + ' on the ' + places[spot].toLowerCase() + '!', true, spot)
    }

    // Both the room and the list use the same controls. Keep buttons mounted for keyboard focus.
    function createButtons(parent) {
        parent.replaceChildren()
        for (const spot of spots) {
            const button = document.createElement('button')
            button.dataset.spot = spot
            parent.append(button)
        }
    }
    createButtons(pins)
    function render(message = 'Pick two items to swap places') {
        shelf()
        for (const button of document.querySelectorAll('[data-spot]')) {
            const spot = button.dataset.spot
            const item = state.layout[spot]
            button.setAttribute('aria-pressed', String(spot === selected))
            if (button.dataset.item === item) continue
            button.dataset.item = item
            button.setAttribute('aria-label', items[item] + ' on the ' + places[spot].toLowerCase())
            button.innerHTML = art(item)
            if (!pins.contains(button)) {
                button.innerHTML += '<strong>' + items[item] + '</strong><small>' + places[spot] + '</small>'
            }
        }
        document.querySelector('[data-action="undo"]').disabled = !history[state.plan].past.length
        document.querySelector('[data-action="redo"]').disabled = !history[state.plan].future.length
        document.querySelector('[data-action="restore"]').disabled = spots.every(
            (spot) => state.layout[spot] === defaultLayout[spot],
        )
        document.querySelector('#moveHint').textContent = message
    }
    function mount() {
        trial = null
        selected = null
        createButtons(document.querySelector('#itemList'))
        render()
    }
    function apply(layout, message, remember = true, keep = null) {
        trial = null
        if (layout === state.layout) return
        if (remember) {
            const { past, future } = history[state.plan]
            past.push(state.layout)
            if (past.length > 24) past.shift()
            future.length = 0
        }
        state.layout = layout
        selected = keep
        render(message)
        onChange()
    }
    function swap(from, to) {
        const name = items[state.layout[from]]
        apply(swapItems(state.layout, from, to), name + ' moved to the ' + places[to].toLowerCase() + '!')
    }
    function pick(spot) {
        if (cancelPreview()) {
            selected = spot
            render()
            return
        }
        if (selected && spot && selected !== spot) return swap(selected, spot)
        selected = selected === spot ? null : spot
        render(selected ? 'Swap ' + items[state.layout[selected]] + ' with another item' : undefined)
        if (selected) cue([659])
    }
    function undo() {
        const { past, future } = history[state.plan]
        if (!past.length) return
        future.push(state.layout)
        apply(past.pop(), 'Move undone · Purchased gifts stay yours', false)
    }
    function redo() {
        const { past, future } = history[state.plan]
        if (!future.length) return
        past.push(state.layout)
        apply(future.pop(), 'Gift restored', false)
    }
    function reset() {
        apply(defaultLayout, 'Back to the starting layout')
    }
    enableDrag(pins, swap)
    return { mount, pick, undo, redo, reset, gift, cancelPreview }
}

// The pins also support dragging. A tap or keyboard activation always works on its own.
function enableDrag(pins, swap) {
    let drag
    const dropTarget = (event) =>
        document.elementFromPoint(event.clientX, event.clientY)?.closest('#spots button')
    function cleanUp() {
        drag?.ghost?.remove()
        drag?.target?.classList.remove('drop')
        drag = null
    }
    pins.addEventListener('pointerdown', (event) => {
        const source = event.target.closest('button')
        if (!source || !event.isPrimary || event.button !== 0) return
        source.setPointerCapture(event.pointerId)
        drag = { source, id: event.pointerId, x: event.clientX, y: event.clientY }
    })
    // A fast touch drag can otherwise become a browser fling and swallow the next tap.
    pins.addEventListener(
        'touchmove',
        (event) => {
            if (drag?.ghost && event.cancelable) event.preventDefault()
        },
        { passive: false },
    )
    pins.addEventListener('pointermove', (event) => {
        if (event.pointerId !== drag?.id) return
        if (!drag.ghost) {
            if (Math.hypot(event.clientX - drag.x, event.clientY - drag.y) < 7) return
            drag.ghost = drag.source.querySelector('svg').cloneNode(true)
            drag.ghost.classList.add('flyingItem')
            document.body.append(drag.ghost)
        }
        drag.ghost.style.left = event.clientX + 'px'
        drag.ghost.style.top = event.clientY + 'px'
        drag.target?.classList.remove('drop')
        drag.target = dropTarget(event)
        if (drag.target !== drag.source) drag.target?.classList.add('drop')
    })
    pins.addEventListener('pointerup', (event) => {
        if (event.pointerId !== drag?.id) return
        const { source, ghost } = drag
        cleanUp()
        if (!ghost) return
        // Pointer capture sends the synthetic click back to the starting pin.
        const suppress = (e) => e.stopPropagation()
        source.addEventListener('click', suppress, { once: true })
        setTimeout(() => source.removeEventListener('click', suppress), 0)
        const target = dropTarget(event)
        if (target && target !== source) swap(source.dataset.spot, target.dataset.spot)
    })
    pins.addEventListener('lostpointercapture', (event) => {
        if (event.pointerId === drag?.id) cleanUp()
    })
}
