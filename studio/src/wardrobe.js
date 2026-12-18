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
        item('lemon_pom', 'Pom-pom', 30),
        item('sprout_hat', 'Sprout', 35),
        item('baker', 'Little chef', 45),
        item('straw_hat', 'Sun hat', 50),
        item('pudding', 'Caramel flan', 60, 'rare'),
        item('grad_cap', 'Graduate', 65, 'rare'),
        item('lily_pad', 'Frog friend', 75, 'rare'),
        item('toadstool', 'Toadstool', 80, 'rare'),
        item('party_cone', 'Birthday', 115, 'epic'),
        item('penguin_hat', 'Penguin', 135, 'epic'),
        item('saturn', 'Planet Pop', 155, 'epic'),
        item('octopus_hat', 'Octo pal', 230, 'legendary'),
        item('swan_tiara', 'Swan queen', 245, 'legendary'),
    ],
    outfit: [
        none,
        item('sailor', 'Sailor'),
        item('sunny', 'Sunshine'),
        item('honeybee', 'Honeybee', 35),
        item('varsity', 'Varsity', 40),
        item('overalls', 'Overalls', 45),
        item('sprinkles', 'Cake skirt', 50),
        item('tux', 'Tuxedo', 60, 'rare'),
        item('ladybug', 'Ladybug', 65, 'rare'),
        item('argyle', 'Argyle', 75, 'rare'),
        item('stargazer', 'Star PJs', 80, 'rare'),
        item('raincoat', 'Raincoat', 85, 'rare'),
        item('dive_suit', 'Diver', 110, 'epic'),
        item('sakura', 'Cherry bloom', 125, 'epic'),
        item('orbit_suit', 'Space suit', 155, 'epic'),
        item('frost_dress', 'Frost fairy', 220, 'legendary'),
        item('mermaid', 'Sea princess', 255, 'legendary'),
    ],
    shoes: [
        none,
        item('high_tops', 'High tops'),
        item('teacup', 'Tea shoes'),
        item('wellies', 'Rain boots', 35),
        item('skaters', 'Skaters', 45),
        item('flower_clogs', 'Flower clogs', 50),
        item('berry_boot', 'Berry boots', 55, 'rare'),
        item('fluffy', 'Cloud slippers', 70, 'rare'),
        item('polar_boots', 'Polar boots', 80, 'rare'),
        item('duck_slip', 'Ducky feet', 85, 'rare'),
        item('lady_boot', 'Bug boots', 115, 'epic'),
        item('shark_slips', 'Shark fins', 120, 'epic'),
        item('rocket_boot', 'Rocket boots', 135, 'epic'),
        item('wing_boot', 'Sky runners', 220, 'legendary'),
    ],
    backpack: [
        none,
        item('satchel', 'Book bag'),
        item('peach_pack', 'Peach pack'),
        item('trail', 'Trail pack', 45),
        item('pencil_pack', 'Pencil case', 50, 'rare'),
        item('bumble', 'Bee bag', 60, 'rare'),
        item('frog_pack', 'Froggy', 70, 'rare'),
        item('garden_basket', 'Flower basket', 80, 'rare'),
        item('picnic', 'Picnic', 80, 'rare'),
        item('jetpack', 'Jetpack', 125, 'epic'),
        item('sub_pack', 'Submarine', 140, 'epic'),
        item('cherub', 'Cloud wings', 155, 'epic'),
        item('fairy', 'Fairy wings', 275, 'legendary'),
    ],
    glasses: [
        none,
        item('readers', 'Readers'),
        item('gumdrop', 'Gumdrop'),
        item('square', 'Ink frames', 30),
        item('rose_gold', 'Rose gold', 35),
        item('apple_specs', 'Candy apple', 45),
        item('sundae', 'Sun shades', 50, 'rare'),
        item('heart_specs', 'Sweetheart', 60, 'rare'),
        item('hex_specs', 'Honeycomb', 70, 'rare'),
        item('bloom_specs', 'Flower power', 80, 'rare'),
        item('bubble', 'Swim goggles', 110, 'epic'),
        item('cat_specs', 'Cat eyes', 125, 'epic'),
        item('snow_specs', 'Ice crystals', 135, 'epic'),
        item('superstar', 'Superstar', 210, 'legendary'),
    ],
    charm: [
        none,
        item('red_bow', 'Ruby bow'),
        item('daisy', 'Daisy'),
        item('peach_heart', 'Peach heart', 30),
        item('pencil_pin', 'Pencil', 35),
        item('cherries', 'Cherries', 35),
        item('anchor_pin', 'Anchor', 45),
        item('sparkle', 'Twinkle', 60, 'rare'),
        item('snow_pin', 'Snowflake', 70, 'rare'),
        item('rainbow_pin', 'Prism', 110, 'epic'),
        item('butterfly_pin', 'Butterfly', 200, 'legendary'),
        item('carrot_pin', 'Baby carrot', 35, 'common', 'bunny'),
        item('maple_pin', 'Maple leaf', 35, 'common', 'fox'),
        item('fish_pin', 'Little fish', 35, 'common', 'cat'),
        item('bamboo_pin', 'Bamboo', 35, 'common', 'panda'),
        item('cookie_pin', 'Biscuit', 35, 'common', 'dog'),
        item('quill_pin', 'Quill', 45, 'common', 'owl'),
        item('shell_pin', 'Seashell', 55, 'rare', 'axolotl'),
        item('leaf_pin', 'Island leaf', 55, 'rare', 'hero_gecko'),
        item('bolt_pin', 'Lightning', 55, 'rare', 'thunder_ram'),
        item('ice_pin', 'Soft serve', 65, 'rare', 'royal_unicorn'),
        item('luna_pin', 'Moonbeam', 75, 'rare', 'moon_wolf'),
        item('gem_pin', 'Geode', 75, 'rare', 'crystal_dragon'),
    ],
}

const worn = new WeakMap()

// One draw call for each occupied attachment point. Share the character's
// cel material, but own the clothing meshes so a swap can release just those.
function attach(rig, slot, id, animal) {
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
    if (slot === 'glasses') on('Head', (node) => glasses(node, id, animal))
    if (slot === 'charm') on('Head', (node) => pin(node, id, animal))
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
        if (slot === 'shoes') {
            // Tuck toes inside the curved sides without shrinking the shoe joint.
            for (const side of ['L', 'R'])
                rig.root.getObjectByName('Foot' + side + 'Shape').scale.setScalar(id === 'none' ? 1 : 0.92)
        }
        if (slot === 'backpack' || slot === 'outfit') {
            const base = rig.root.getObjectByName(slot === 'backpack' ? 'NaturalWings' : 'Collar')
            if (base) base.visible = id === 'none'
        }
        current[slot] = { id, pieces: id === 'none' ? [] : attach(rig, slot, id, state.animal) }
    }
}
