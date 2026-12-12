// A plot stores just its species and lesson step. Stage is the visible growth
// phase. A child can pause half-way through a visit without a timer or a penalty.
export const crops = {
    sunflower: {
        name: 'Sunflower',
        type: 'Tall flower',
        intro: 'A sunflower head holds hundreds of tiny flowers. Each one can make a seed.',
        leaf: 'A young sunflower turns toward the sun as it grows. A grown flower head usually faces east.',
        visit: 'A butterfly sips nectar from tiny flowers in the head. What powder sticks to its body?',
        travel: 'Carry pollen to a tiny flower on the other head. Tap its sticky part, called the stigma.',
        fruit: 'Each pollinated flower can make one little fruit. We call it a sunflower seed. The real seed is inside its shell!',
        question: 'Where will you find the seeds?',
        options: [
            ['head', 'In the head', 'sunflower'],
            ['root', 'In the roots', 'root'],
        ],
        answer: 'head',
        hint: 'The roots take up water. Look for the dark dots where the tiny flowers grew.',
        spread: 'A bird may drop a seed as it flies. If it lands in a good spot, another sunflower can grow.',
        visitor: 'butterfly',
    },
    pea: {
        name: 'Pea',
        type: 'Climbing vine',
        intro: 'Peas grab supports with curly tendrils. The green peas we eat are seeds.',
        leaf: 'See the little curls? They are tendrils. They wrap around nearby supports to help the pea climb.',
        visit: 'Pea flowers often pollinate themselves before they even open. What powder moves inside a flower?',
        travel: 'Move pollen from the anther to the sticky stigma in the same flower. A pea can do this without a bee!',
        fruit: 'The pea flower becomes a pod. The pod is a fruit and the round green peas inside are its seeds.',
        question: 'Which part could grow into a new plant?',
        options: [
            ['pod', 'The pod wall', 'pod'],
            ['peas', 'A pea inside', 'pea'],
        ],
        answer: 'peas',
        hint: 'The pod protects the seeds. Look inside for the little round peas.',
        spread: 'A dry pea pod can split open and scatter its seeds. Each ripe pea holds a tiny new plant.',
        visitor: null,
    },
    pumpkin: {
        name: 'Pumpkin',
        type: 'Trailing vine',
        intro: 'This vine spreads across the ground. Look for two kinds of flowers and a fruit that grows big and orange.',
        leaf: 'A broad pumpkin leaf catches light like a solar panel. The long vine spreads its leaves across the ground.',
        visit: 'A bee visits the male flower on the left. What yellow powder brushes onto the bee?',
        travel: 'Visit the female flower. Look for a tiny pumpkin under it! Leave pollen on its sticky stigma.',
        fruit: 'The tiny swelling under the female flower has grown into a pumpkin. The seeds are tucked inside.',
        question: 'Why is a pumpkin a fruit?',
        options: [
            ['flower', 'It grew from a flower', 'flower'],
            ['colour', 'It turned orange', 'pumpkin'],
        ],
        answer: 'flower',
        hint: 'Some pumpkins stay green or white. Think about what was there before the pumpkin.',
        spread: 'A pumpkin can break down and leave seeds behind. Next season, a seed can grow into a new vine.',
        visitor: 'bee',
    },
    radish: {
        name: 'Radish',
        type: 'Root vegetable',
        intro: 'The crunchy part grows underground. Leave a radish in the garden and it can flower and make seed pods.',
        leaf: 'Look below the soil! This radish stores sugar in its thick root and lower stem. We will let it grow past picking time.',
        visit: 'A bee flew here from another radish plant. What powder did it pick up on that plant’s flowers?',
        travel: 'Tap a flower to leave pollen on its sticky stigma. Radishes often need pollen from a different radish plant.',
        fruit: 'The radish grew a tall flower stalk. The flowers made seed pods above ground. The red part is not the fruit!',
        question: 'Where are the new radish seeds?',
        options: [
            ['root', 'In the red part', 'radish'],
            ['pods', 'In the pods', 'seeds'],
        ],
        answer: 'pods',
        hint: 'The red part stores food. Look higher, where the flowers used to be.',
        spread: 'Seeds fall out when dry pods break apart. A new radish can grow from one of those seeds.',
        visitor: 'bee',
    },
}
export const kinds = Object.keys(crops)
export const stages = ['Seed', 'Germination', 'Seedling', 'Growing plant', 'Flower', 'New seeds']
export const stageIcons = ['kernel', 'seed', 'sprout', 'plant', 'flower', 'seeds']
export const growth = [0, 1, 2, 3, 3, 4, 4, 4, 5, 5]
export const finished = growth.length - 1

export function readGarden(data) {
    const plots = Array.from({ length: 3 }, (_, i) => {
        const p = data?.plots?.[i]
        if (!kinds.includes(p?.kind) || !Number.isInteger(p.step) || p.step < 0 || p.step > finished)
            return null
        const plot = { kind: p.kind, step: p.step }
        if (p.kind === 'radish' && p.step === 7 && p.bloom === 'left') plot.bloom = 'left'
        return plot
    })
    return { plots, active: [0, 1, 2].includes(data?.active) ? data.active : 0 }
}

// A choice id is shared by the illustrated controls and the 3D scene pins.
// Use the same rules for touch, keyboard and a restored lesson.
export function lesson({ kind, step }) {
    const crop = crops[kind]
    switch (step) {
        case 0:
            return {
                title: 'Wake up a seed',
                fact: 'Inside this seed is a tiny plant with stored food. The soil is warm and airy, but dry.',
                question: 'What is missing?',
                options: [
                    ['sun', 'More light', 'sun'],
                    ['water', 'Water', 'water'],
                ],
                answer: 'water',
                hint: 'Light alone won’t soften the seed coat. A little moisture helps it open.',
            }
        case 1:
            return {
                title: 'Which way is down?',
                fact: 'The seed drank water and split open. This start of growth is called germination.',
                question: 'Find the part that takes up water from the soil.',
                options: [
                    ['root', 'Root', 'root'],
                    ['shoot', 'Shoot', 'sprout'],
                ],
                answer: 'root',
                hint: 'The shoot grows up toward the light. Look at the pale part reaching down into the soil.',
            }
        case 2:
            return {
                title: 'Feed the seedling',
                fact: 'The roots take up water. Green leaves use water and carbon dioxide from the air to make sugar for the plant.',
                question: 'Where do leaves get energy to do this?',
                options: [
                    ['soil', 'From soil', 'soil'],
                    ['sun', 'From light', 'sun'],
                ],
                answer: 'sun',
                hint: 'Soil supplies water and minerals. Look up for the energy that powers the leaves.',
            }
        case 3:
            return {
                title: 'Tiny leaf visitors',
                fact: 'Making sugar with light is called photosynthesis. These little aphids sip sugary plant sap. Too many can weaken the plant.',
                question: 'Which insect eats aphids?',
                options: [
                    ['bee', 'Bee', 'bee'],
                    ['ladybug', 'Ladybug', 'ladybug'],
                    ['butterfly', 'Butterfly', 'butterfly'],
                ],
                answer: 'ladybug',
                hint: 'This visitor looks for nectar. Try the red beetle with black spots.',
            }
        case 4:
            return {
                title: 'A garden helper',
                fact: 'Ladybugs eat aphids. The aphids are pests to our plant, but food for a ladybug!',
                question: crop.leaf,
                options: [['bloom', 'Watch it bloom', 'flower']],
                answer: 'bloom',
            }
        case 5:
            return {
                title: kind === 'pea' ? 'Inside one flower' : 'Flower visitors',
                fact:
                    kind === 'pea'
                        ? 'The anther is the part of a flower that makes pollen.'
                        : 'Nectar is a sweet liquid. Pollen is a powder made by flower parts called anthers.',
                question: crop.visit,
                options: [
                    ['nectar', 'Nectar', 'nectar'],
                    ['pollen', 'Pollen', 'pollen'],
                ],
                answer: 'pollen',
                hint: 'Nectar is a drink. Look for tiny grains of powder on the anther.',
            }
        case 6: {
            const either = kind === 'radish'
            const same = kind === 'pea'
            return {
                title: 'Move the pollen',
                fact: 'Pollination happens when pollen reaches a flower’s stigma.',
                question: crop.travel,
                options: [
                    ['left', same ? 'Same flower' : 'Left flower', 'flower'],
                    ['right', same ? 'Other flower' : 'Right flower', 'flower'],
                ],
                answer: same ? 'left' : 'right',
                either,
                hint: same
                    ? 'For self-pollination, stay in the first flower on the left.'
                    : kind === 'pumpkin'
                      ? 'The flower on the left makes pollen. Find the one with a tiny fruit.'
                      : 'We collected pollen here. Carry it to the other sunflower head.',
            }
        }
        case 7:
            return {
                title: 'Pollinated!',
                fact: 'A pollen grain can grow a tiny tube down into the flower. This helps two cells join. That’s called fertilization.',
                question: 'Now seeds can form and part of the flower can grow into a fruit.',
                options: [['ripen', 'Watch seeds form', 'seeds']],
                answer: 'ripen',
            }
        case 8:
            return { title: 'Seed detective', ...crop, fact: crop.fruit }
        case finished:
            return { title: 'Full circle!', fact: crop.spread }
    }
}

export function plantSeed(garden, kind) {
    if (!kinds.includes(kind) || garden.plots[garden.active]) return false
    garden.plots[garden.active] = { kind, step: 0 }
    return true
}
export function progress(plot, choice) {
    if (!plot || plot.step === finished) return false
    const { answer, options, either } = lesson(plot)
    if (!options.some(([id]) => id === choice) || (!either && answer !== choice)) return false
    // Either radish flower accepts the visitor's pollen. Keep its landing
    // point across a reload or a trip to the guide.
    if (either && choice === 'left') plot.bloom = choice
    else delete plot.bloom
    plot.step++
    return true
}
