import { gardenGifts, keepsakes } from './keepsakes.js'

// Miniatures travel with the surface they are snapped to.
export const defaultLayout = Object.freeze({
    nightstand: 'lamp',
    desk: 'sprout',
    bookshelf: 'bear',
    wardrobe: 'rocket',
})
export const spots = Object.keys(defaultLayout)

export function restoreLayout(saved, owned = []) {
    // Older saves have no layout. Recover just this part if an item is missing or duplicated.
    const remaining = new Set(Object.values(defaultLayout))
    for (const item of keepsakes) if (!item.price || owned.includes(item.id)) remaining.add(item.id)
    for (const item of gardenGifts) if (owned.includes(item.id)) remaining.add(item.id)
    const layout = {}
    for (const spot of spots) {
        const item = saved?.[spot]
        if (!remaining.delete(item)) return defaultLayout
        layout[spot] = item
    }
    return layout
}

export function swapItems(layout, from, to) {
    if (from === to || !spots.includes(from) || !spots.includes(to)) return layout
    return { ...layout, [from]: layout[to], [to]: layout[from] }
}

// Replacing a miniature returns it to the shelf. If the new piece was already
// on display, exchange it with the old one so there are never two copies.
export function displayItem(layout, spot, id) {
    if (!spots.includes(spot)) return layout
    const from = spots.find((key) => layout[key] === id)
    return from ? swapItems(layout, from, spot) : { ...layout, [spot]: id }
}
