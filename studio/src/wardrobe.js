import { meshKit } from './buddy.js'
import { fitTorso } from './silhouettes.js'
import { backpack, glasses, hat, outfit, pin, shoes, sleeves } from './wardrobeShapes.js'

function item(id, label, price = 0, rarity = 'common', animal) {
    return { id, label, price, rarity, ...(animal && { animals: [animal] }) }
}

// IDs share one inventory with room decorations. The starter hats retain their
// original IDs and cost, so old saves and the standalone models keep working.
const none = item('none', 'None')
export const wardrobe = {
    hat: [
        none,
        item('cap', 'Cap'),
        item('wizard', 'Wizard'),
        item('tophat', 'Top hat'),
        item('crown', 'Crown'),
        item('headphones', 'Headset'),
        item('berry_beret', 'Berry beret'),
        item('lemon_pom', 'Pom-pom', 8),
        item('sprout_hat', 'Sprout', 12),
        item('baker', 'Little chef', 16),
        item('pudding', 'Caramel flan', 24, 'rare'),
        item('lily_pad', 'Frog friend', 32, 'rare'),
        item('toadstool', 'Toadstool', 36, 'rare'),
        item('party_cone', 'Birthday', 54, 'epic'),
        item('saturn', 'Planet Pop', 75, 'epic'),
        item('swan_tiara', 'Swan queen', 125, 'legendary'),
    ],
    outfit: [
        none,
        item('sailor', 'Sailor'),
        item('sunny', 'Sunshine'),
        item('honeybee', 'Honeybee', 10),
        item('varsity', 'Varsity', 14),
        item('sprinkles', 'Cake skirt', 18),
        item('tux', 'Tuxedo', 24, 'rare'),
        item('ladybug', 'Ladybug', 28, 'rare'),
        item('stargazer', 'Star PJs', 35, 'rare'),
        item('raincoat', 'Raincoat', 38, 'rare'),
        item('sakura', 'Cherry bloom', 60, 'epic'),
        item('orbit_suit', 'Space suit', 75, 'epic'),
        item('mermaid', 'Sea princess', 130, 'legendary'),
    ],
    shoes: [
        none,
        item('high_tops', 'High tops'),
        item('teacup', 'Tea shoes'),
        item('wellies', 'Rain boots', 12),
        item('skaters', 'Skaters', 15),
        item('berry_boot', 'Berry boots', 22, 'rare'),
        item('fluffy', 'Cloud slippers', 30, 'rare'),
        item('duck_slip', 'Ducky feet', 38, 'rare'),
        item('lady_boot', 'Bug boots', 54, 'epic'),
        item('rocket_boot', 'Rocket boots', 65, 'epic'),
        item('wing_boot', 'Sky runners', 110, 'legendary'),
    ],
    backpack: [
        none,
        item('satchel', 'Book bag'),
        item('peach_pack', 'Peach pack'),
        item('trail', 'Trail pack', 16),
        item('bumble', 'Bee bag', 25, 'rare'),
        item('frog_pack', 'Froggy', 30, 'rare'),
        item('picnic', 'Picnic', 36, 'rare'),
        item('jetpack', 'Jetpack', 60, 'epic'),
        item('cherub', 'Cloud wings', 75, 'epic'),
        item('fairy', 'Fairy wings', 140, 'legendary'),
    ],
    glasses: [
        none,
        item('readers', 'Readers'),
        item('gumdrop', 'Gumdrop'),
        item('square', 'Ink frames', 8),
        item('rose_gold', 'Rose gold', 12),
        item('sundae', 'Sun shades', 20, 'rare'),
        item('heart_specs', 'Sweetheart', 25, 'rare'),
        item('hex_specs', 'Honeycomb', 30, 'rare'),
        item('bubble', 'Swim goggles', 50, 'epic'),
        item('cat_specs', 'Cat eyes', 60, 'epic'),
        item('superstar', 'Superstar', 105, 'legendary'),
    ],
    charm: [
        none,
        item('red_bow', 'Ruby bow'),
        item('daisy', 'Daisy'),
        item('peach_heart', 'Peach heart', 8),
        item('cherries', 'Cherries', 12),
        item('sparkle', 'Twinkle', 24, 'rare'),
        item('rainbow_pin', 'Prism', 52, 'epic'),
        item('butterfly_pin', 'Butterfly', 100, 'legendary'),
        item('carrot_pin', 'Baby carrot', 12, 'common', 'bunny'),
        item('maple_pin', 'Maple leaf', 12, 'common', 'fox'),
        item('fish_pin', 'Little fish', 12, 'common', 'cat'),
        item('bamboo_pin', 'Bamboo', 12, 'common', 'panda'),
        item('cookie_pin', 'Biscuit', 12, 'common', 'dog'),
        item('quill_pin', 'Quill', 15, 'common', 'owl'),
        item('shell_pin', 'Seashell', 22, 'rare', 'axolotl'),
        item('leaf_pin', 'Island leaf', 22, 'rare', 'hero_gecko'),
        item('bolt_pin', 'Lightning', 22, 'rare', 'thunder_ram'),
        item('ice_pin', 'Soft serve', 28, 'rare', 'royal_unicorn'),
        item('luna_pin', 'Moonbeam', 32, 'rare', 'moon_wolf'),
        item('gem_pin', 'Geode', 32, 'rare', 'crystal_dragon'),
    ],
}

const worn = new WeakMap()

// One draw call for each occupied attachment point. Share the character's
// cel material, but own the clothing meshes so a swap can release just those.
function attach(rig, slot, id) {
    const pieces = []
    function on(name, build, side) {
        const parent = rig.root.getObjectByName(name)
        const node = meshKit.joint(parent, id + (side ? name : ''))
        build(node, id, side)
        if (name === 'Body') fitTorso(node, rig.torso)
        meshKit.freeze(node, parent.getObjectByName(name + 'Shape').material)
        pieces.push(node)
    }

    if (slot === 'outfit') {
        on('Body', outfit)
        on('ArmL', sleeves, -1)
        on('ArmR', sleeves, 1)
    }
    if (slot === 'shoes') {
        on('FootL', shoes, -1)
        on('FootR', shoes, 1)
    }
    if (slot === 'backpack') on('Body', backpack)
    if (slot === 'glasses') on('Head', glasses)
    if (slot === 'charm') on('Head', pin)
    if (slot === 'hat' && !rig.root.getObjectByName(id)) on('Head', hat)
    return pieces
}

// Pass a complete selection. The same state can be reapplied every frame
// without rebuilding geometry. Purchase rules live in state, allowing try-ons.
export function dress(rig, state) {
    if (!worn.has(rig)) {
        const current = {}
        worn.set(rig, current)
        const body = rig.root.getObjectByName('Body')
        const feet = ['FootL', 'FootR'].map((name) => rig.root.getObjectByName(name))
        // The pose solver restores the leg joints before this hook each frame.
        // Leave extra room for the hem and tuck the pack against the back
        // when the buddy sits on the chair or leans into the pillow.
        body.userData.poseOutfit = (sit, t, joy) => {
            if (sit && current.outfit.id !== 'none') {
                for (const foot of feet) foot.position.z += 0.032 * sit
            }
            const pack = current.backpack.pieces[0]
            if (pack) {
                pack.scale.z = rig.torso[2] * (1 - sit * 0.26)
                pack.userData.flap?.(t, joy)
            }
        }
    }
    const current = worn.get(rig)
    for (const slot in wardrobe) {
        const selected = wardrobe[slot].find((option) => option.id === state[slot])
        const id =
            selected && (!selected.animals || selected.animals.includes(state.animal)) ? selected.id : 'none'
        if (current[slot]?.id === id) continue
        for (const node of current[slot]?.pieces ?? []) {
            node.removeFromParent()
            node.traverse((child) => child.geometry?.dispose())
        }
        if (slot === 'hat') rig.setHat(id)
        if (slot === 'backpack' || slot === 'outfit') {
            const base = rig.root.getObjectByName(slot === 'backpack' ? 'NaturalWings' : 'Collar')
            if (base) base.visible = id === 'none'
        }
        current[slot] = { id, pieces: id === 'none' ? [] : attach(rig, slot, id) }
    }
}
