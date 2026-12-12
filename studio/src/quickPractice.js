// Keep each bilingual question with its answer. The missing letter is the same
// in both languages, even if its position changes (B U _ N Y and L A P I _).
const stories = [
    [
        ['Fox tucked a book under the blue pillow. Bunny found it at bedtime. Where was the book?',
            'Renard a glissé un livre sous l’oreiller bleu. Lapin l’a trouvé au coucher. Où était le livre ?'],
        ['Under the pillow', 'Sous l’oreiller'], ['On the shelf', 'Sur l’étagère'], ['In a bag', 'Dans un sac'],
    ],
    [
        ['Bear put on boots and opened an umbrella. Drops splashed on the path. What was the weather like?',
            'Ourson a mis ses bottes et ouvert son parapluie. Des gouttes tombaient sur le chemin. Quel temps faisait-il ?'],
        ['Rainy', 'Il pleuvait'], ['Snowy', 'Il neigeait'], ['Dry', 'Il faisait sec'],
    ],
    [
        ['First Cat picked apples. Then she baked a pie. At last, she shared it. What did she do first?',
            'Minette cueille des pommes, puis elle fait une tarte. Enfin, elle la partage. Que fait-elle en premier ?'],
        ['Picked apples', 'Elle cueille des pommes'], ['Baked a pie', 'Elle fait une tarte'], ['Shared the pie', 'Elle partage la tarte'],
    ],
    [
        ['Owl heard a tiny chirp in a nest. A little beak poked out. Who was in the nest?',
            'Hibou a entendu un petit cri dans le nid. Un bec minuscule est apparu. Qui était dans le nid ?'],
        ['A chick', 'Un oisillon'], ['A kitten', 'Un chaton'], ['A puppy', 'Un chiot'],
    ],
    [
        ['Fox lent Bunny a red kite and kept a green one. Which kite did Bunny fly?',
            'Renard a prêté un cerf-volant rouge à Lapin et a gardé le vert. Lequel Lapin a-t-il fait voler ?'],
        ['The red one', 'Le rouge'], ['The green one', 'Le vert'], ['The blue one', 'Le bleu'],
    ],
    [
        ['Panda planted a seed. Each day she watered it. A leaf appeared. What was growing?',
            'Panda a planté une graine et l’a arrosée chaque jour. Une feuille est apparue. Que voit-elle pousser ?'],
        ['A plant', 'Une plante'], ['A stone', 'Une pierre'], ['A cloud', 'Un nuage'],
    ],
    [
        ['Two wet paws left prints beside the pond. A duck swam away. Where were the prints?',
            'Deux pattes mouillées ont laissé des traces près de l’étang. Un canard s’est éloigné en nageant. Où étaient les traces ?'],
        ['Beside the pond', 'Près de l’étang'], ['Under a bed', 'Sous un lit'], ['In a book', 'Dans un livre'],
    ],
    [
        ['Bunny was shivering. Fox wrapped a blanket around her. Why did Fox do that?',
            'Lapin grelottait. Renard l’a enveloppé dans une couverture. Pourquoi ?'],
        ['To keep her warm', 'Pour le réchauffer'], ['To cool her down', 'Pour le rafraîchir'], ['To dry a dish', 'Pour sécher une assiette'],
    ],
]

const spelling = [
    [['A pet with long ears.  B U _ N Y', 'Il a de longues oreilles.  L A P I _'], 'N', 'M', 'L'],
    [['A crunchy fruit.  A _ P L E', 'Un fruit croquant.  _ O M M E'], 'P', 'B', 'T'],
    [['It meows.  C _ T', 'Il miaule.  C H _ T'], 'A', 'O', 'U'],
    [['A flower with thorns.  R O _ E', 'Une fleur avec des épines.  R O _ E'], 'S', 'T', 'V'],
    [['A machine with metal arms.  R _ B O T', 'Une machine aux bras de métal.  R _ B O T'], 'O', 'E', 'U'],
    [['It swims with fins.  F _ S H', 'Il nage avec des nageoires.  P O _ S S O N'], 'I', 'A', 'E'],
    [['It shines in the daytime.  _ U N', 'Il brille le jour.  _ O L E I L'], 'S', 'R', 'F'],
    [['A house for baby birds.  _ E S T', 'La maison des oisillons.  _ I D'], 'N', 'M', 'V'],
]

export const quickFrench = Object.fromEntries([
    ...stories.flat(),
    ...spelling.map(([clue]) => clue),
])

const symbols = ['Moon', 'Star', 'Sun']
const motifs = ['011', '01', '001', '012', '021', '022', '02', '002']
function card(id, turn) {
    if (id === 'desk') {
        const pair = turn * 19 % 64
        const left = 2 + pair % 8
        const right = 2 + Math.floor(pair / 8)
        const total = left + right
        const [a, b] = [[-1, 2], [-2, -1], [1, 2], [-2, 1]][turn % 4]
        return {
            question: 'Bunny has ' + left + ' berries. Fox brings ' + right + ' more. How many berries are there?',
            equation: left + ' + ' + right,
            choices: [total, total + a, total + b].map(String),
        }
    }
    if (id === 'bed') {
        const [[question], ...options] = stories[turn % stories.length]
        return { question, choices: options.map(([text]) => text) }
    }
    if (id === 'books') {
        const [[question], ...choices] = spelling[turn % spelling.length]
        return { question, choices }
    }
    if (id === 'tv') {
        // Show two full repeats before the next symbol is requested.
        const motif = [...motifs[turn % motifs.length]].map((n) => symbols[(Number(n) + turn) % 3])
        const pattern = [...motif, ...motif, motif[0]]
        const answer = motif[1]
        return {
            question: 'What comes next?', pattern,
            choices: [answer, ...symbols.filter((symbol) => symbol !== answer)],
        }
    }
    throw new RangeError('Unknown activity')
}

// A fresh question for every visit and a different starting point tomorrow.
// Rotate through all six orderings, so repeated plays cannot reward a fixed tap.
const orders = [[1, 0, 2], [0, 2, 1], [1, 2, 0], [0, 1, 2], [2, 0, 1], [2, 1, 0]]
export function quickPractice(id, attempt = 0, date = new Date()) {
    const day = Date.UTC(date.getFullYear(), date.getMonth(), date.getDate()) / 86400000
    const turn = day + attempt
    const { choices, ...prompt } = card(id, turn)
    const offset = ['desk', 'bed', 'books', 'tv'].indexOf(id)
    const order = orders[(turn + offset) % orders.length]
    return { ...prompt, options: order.map((i) => choices[i]), correct: choices[0] }
}
