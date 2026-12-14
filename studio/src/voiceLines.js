import cast from '../audition/cast.json' with { type: 'json' }
import audition from '../audition/script.json' with { type: 'json' }

// Only authored lines are spoken. Profile names, custom lesson titles and
// children's answers never become speech input.
export const requests = {
    dictee: [
        ['I really should finish my dictée first.', 'Je devrais d’abord finir ma dictée.'],
        ['Will you help me spell my words?', 'Tu m’aides à écrire mes mots de dictée ?'],
    ],
    tables: [
        ['Hmm… let’s do our times tables first!', 'Hum… on fait nos tables de multiplication d’abord ?'],
        ['Let’s practise our times tables together!', 'On révise nos tables de multiplication ensemble ?'],
    ],
    math: [
        ['I don’t know… let’s do some math instead!', 'Je ne sais pas… on ferait un peu de maths ?'],
        ['Race me at mental math!', 'On fait une course de calcul mental ?'],
    ],
    reading: [
        ['Read me a book!', 'Lis-moi un livre !'],
        ['Can we read a story together?', 'On lit une histoire ensemble ?'],
    ],
    poems: [['Read me a poem!', 'Lis-moi un poème !']],
    conjugation: [['Let’s take on the Verb Quest boss!', 'On affronte le boss de la Quête des Verbes ?']],
    atelier: [['Let’s practise a verb together!', 'On conjugue un verbe ensemble ?']],
    grammar: [['Help me with my grammar?', 'Tu m’aides avec ma grammaire ?']],
    dailyMix: [['Let’s try today’s mix!', 'On essaie les défis du jour ?']],
    mathChallenge: [['Let’s try a math challenge!', 'On relève un défi de maths ?']],
    fractionsLab: [['Can we practise fractions first?', 'On fait des fractions d’abord ?']],
    clockLab: [['Teach me to tell time!', 'Apprends-moi à lire l’heure !']],
    moneyLab: [['Help me count my coins!', 'Aide-moi à compter mes pièces !']],
    wordProblemsLab: [['Let’s solve a word problem!', 'On résout un problème en histoire ?']],
    geometryLab: [['Let’s explore shapes together!', 'On explore les formes ensemble ?']],
}

export const sayings = [
    ['Don’t forget to drink water!', 'N’oublie pas de boire de l’eau !'],
    ['Little by little, the bird builds its nest.', 'Petit à petit, l’oiseau fait son nid.'],
    ['Let’s stretch our arms up to the sky!', 'On étire les bras vers le ciel !'],
    ['Two heads are better than one!', 'Deux têtes valent mieux qu’une !'],
    ['Give your eyes a break. Look far away for a bit.', 'Repose tes yeux. Regarde au loin un moment.'],
    ['Every cloud has a silver lining.', 'Après la pluie, le beau temps !'],
    ['Let’s take a slow breath together.', 'On respire doucement ensemble.'],
    ['Practice makes perfect!', 'C’est en forgeant qu’on devient forgeron !'],
    ['A kind word can make someone’s day.', 'Un mot gentil peut donner le sourire.'],
    ['Slow and steady wins the race.', 'Rien ne sert de courir, il faut partir à point.'],
]

// Clip IDs are also asset names in Android. Keep every voice and caption in
// sync without sending a child's name, a list title or an answer to a speaker.
export const voiceLines = {
    read: ['Yay! I love reading!', 'Youpi ! J’adore lire !'],
    story: ['Ooh, story time!', 'Chouette, une histoire !'],
    numbers: ['Let’s play with numbers!', 'On joue avec les nombres !'],
    solve: ['Let’s solve it together!', 'On trouve la réponse ensemble !'],
    words: ['Word games! My favourite!', 'Les jeux de mots, j’adore !'],
    spell: ['Let’s spell together!', 'On épelle ensemble !'],
    games: ['Game time!', 'À nous de jouer !'],
    garden: ['Let’s see what’s growing!', 'Allons voir ce qui pousse !'],
    hello: ['Hi, study buddy!', 'Salut ! On étudie ensemble ?'],
    dance: ['Let’s dance!', 'On danse !'],
    pet: ['Aww, so cute!', 'Oh, trop mignon !'],
    homework: ['You did it! Let’s go play!', 'Tu as réussi ! On va jouer !'],
    buddy_try_again: ['We can try again together.', 'On réessaie ensemble.'],
    buddy_high_five: ['You got it! High five!', 'Bravo ! Tape m’en cinq !'],
    buddy_finish: ['We did it! High five!', 'On a réussi ! Tape m’en cinq !'],
    buddy_persistence: ['You kept trying. Great work!', 'Tu as persévéré. Bravo !'],
    companion_cheering: ['Awesome job! Keep going!', 'Super travail ! Continue comme ça !'],
    companion_encouraging: ['Almost there! Give it another try!', 'Presque ! Essaie encore une fois !'],
    companion_victory: ['Woohoo! What a superstar finish!', 'Youpi ! Quelle fin de champion !'],
    companion_streak_fire: ['On fire!', 'En feu !'],
}
export const requestKey = (id, n) => 'ask_' + id.toLowerCase() + '_' + (n % requests[id].length)
export const sayingKey = (n) => 'tip_' + (n % sayings.length)
for (const [id, lines] of Object.entries(requests)) {
    lines.forEach((pair, index) => { voiceLines[requestKey(id, index)] = pair })
}
sayings.forEach((pair, index) => { voiceLines[sayingKey(index)] = pair })

// The cast uses the audition script for its original takes only.
export function voiceCaption(species, clip, lang) {
    const scene = cast.cues[clip]
    if (scene && cast.buddies[species]) return audition[species][scene][lang]
    return voiceLines[clip][lang === 'fr' ? 1 : 0]
}
