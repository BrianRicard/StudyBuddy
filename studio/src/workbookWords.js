import banks from '../../core/core-data/src/main/res/raw/dictee_fr_default.json' with { type: 'json' }

// Only the shared workbook determines which words are assigned. Each hint
// pairs a meaning for English readers with a French sentence. The missing
// word also fills the sentence for the local French voice.
const hints = {
    alphabet: ['The letters from A to Z', 'La première lettre de l’___ est le a.'],
    boîte: ['A box with a lid', 'Je range mes crayons dans une ___ à couvercle.'],
    bonjour: ['Hello in the morning', 'Le matin, je dis ___ à mes amis.'],
    bonsoir: ['Hello in the evening', 'Le soir, je dis ___ à mes voisins.'],
    coin: ['The corner of a room', 'Le bureau est dans le ___ de la chambre.'],
    étoile: ['A star in the night sky', 'Une ___ brille dans le ciel.'],
    mois: ['A month on the calendar', 'Janvier est le premier ___ de l’année.'],
    point: ['A dot at the end of a sentence', 'Je termine ma phrase par un ___.'],
    septembre: ['The ninth month', 'Après août vient le mois de ___.'],
    soin: ['Care for a pet', 'Je prends ___ de mon chat.'],
    trottoir: ['A sidewalk beside the road', 'Je marche sur le ___ le long de la rue.'],
    boire: ['To drink water', 'J’ai soif, je veux ___ de l’eau.'],
    croire: ['To believe a story', 'J’ai du mal à ___ cette histoire.'],
    rejoindre: ['To join my friends', 'Je vais ___ mes amis au parc.'],
    valoir: ['To be worth something', 'Cette pièce peut ___ dix dollars.'],
    moi: ['Me, as in “for me”', 'Ce cadeau est pour ___ et pas pour toi.'],

    amoureux: ['In love, masculine singular', 'Il est ___ de sa voisine.'],
    choix: ['A choice between two things', 'J’ai le ___ entre deux desserts.'],
    moyen: ['A way to travel', 'Le train est un ___ de transport.'],
    pays: ['A country, like Canada', 'Le Canada est un grand ___.'],
    prix: ['The price on a tag', 'Le ___ du jouet est de cinq dollars.'],
    rayon: ['A ray of sunlight', 'Un ___ de soleil passe par la fenêtre.'],
    voyage: ['A trip far from home', 'Nous partons en ___ en avion.'],
    zoo: ['A park where you can see lions', 'Nous allons au ___ voir les lions.'],
    fixe: ['Fixed in place', 'La base reste ___ quand la roue tourne.'],
    joyeux: ['Happy, as in “happy birthday”', 'Je te souhaite un ___ anniversaire !'],
    vieux: ['Old, masculine singular', 'Mon grand-père a un ___ vélo.'],
    payer: ['To pay at the store', 'Je vais ___ mes achats à la caisse.'],
    assez: ['Enough for everyone', 'Il y a ___ de pain pour tout le monde.'],
    chez: ['At someone’s home', 'Je vais ___ ma grand-mère.'],
    mieux: ['Better than yesterday', 'Je vais ___ qu’hier.'],

    abri: ['Shelter from the rain', 'Je me mets à l’___ de la pluie.'],
    adulte: ['A grown-up', 'Je demande de l’aide à un ___.'],
    allure: ['The speed of a moving car', 'La voiture roule à vive ___.'],
    amour: ['Love for someone', 'Je lui donne un câlin plein d’___.'],
    autobus: ['A school bus', 'Je prends l’___ scolaire.'],
    avion: ['An airplane with wings', 'Le pilote fait décoller son ___.'],
    enfant: ['A child', 'Avant de devenir adulte, on est un ___.'],
    herbe: ['Green grass', 'La vache mange de l’___ dans le pré.'],
    invitation: ['A note asking you to a party', 'Je reçois une ___ à une fête.'],
    or: ['Gold, the yellow metal', 'Ma bague est en ___ jaune.'],
    horrible: ['Awful or terrible', 'Quelle odeur ___ ! Je me bouche le nez.'],
    avaler: ['To swallow a bite', 'Je mâche avant d’___ ma bouchée.'],
    écouter: ['To listen to music', 'J’aime ___ de la musique.'],
    habiter: ['To live in a house', 'Je voudrais ___ près de la mer.'],
    oublier: ['To forget something', 'Je ne veux pas ___ mon sac à la maison.'],

    âge: ['How old someone is', 'Quel ___ as-tu ?'],
    année: ['A year of twelve months', 'Une ___ dure douze mois.'],
    bâton: ['A walking stick', 'Je marche avec un ___ de bois.'],
    clé: ['A key for a lock', 'Je tourne la ___ dans la serrure.'],
    crème: ['Cream made from milk', 'Je garnis le gâteau de ___ fouettée.'],
    hôpital: ['A hospital', 'L’ambulance arrive à l’___.'],
    lumière: ['Light from a lamp', 'J’allume la ___ pour mieux voir.'],
    métier: ['A job or trade', 'Plus tard, je veux faire le ___ de pilote.'],
    mètre: ['A unit of length, 100 cm', 'Cent centimètres font un ___.'],
    minute: ['A unit of time, 60 seconds', 'Il y a soixante secondes dans une ___.'],
    téléphone: ['A phone for making calls', 'Le ___ sonne, je réponds.'],
    télévision: ['A TV for watching shows', 'Je regarde une émission à la ___.'],
    pâle: ['Pale, the opposite of dark', 'Mon chandail est bleu ___ et le tien est bleu foncé.'],
    écrire: ['To write a letter', 'Je prends un crayon pour ___ une lettre.'],
    préparer: ['To prepare a meal', 'Je vais ___ le repas.'],
    rêver: ['To dream while asleep', 'Quand je dors, je peux ___ que je vole.'],

    joue: ['The cheek on your face', 'Je lui donne un bisou sur la ___.'],
    lapin: ['A male rabbit', 'Le ___ a de longues oreilles.'],
    lapine: ['A female rabbit', 'La ___ nourrit ses petits lapereaux.'],
    octobre: ['The tenth month', 'Après septembre vient le mois d’___.'],
    ours: ['A male bear', 'Le grand ___ brun aime le miel.'],
    ourse: ['A female bear', 'La grande ___ brune protège ses oursons.'],
    partie: ['A game of cards', 'On fait une ___ de cartes ?'],
    professeur: ['A teacher, masculine form', 'Mon ___ de maths explique la leçon.'],
    professeure: ['A teacher, feminine form ending in e', 'Ma ___ de maths explique la leçon.'],
    rat: ['A male rodent larger than a mouse', 'Le ___ est un rongeur plus gros que la souris.'],
    rate: ['A female rat', 'La ___ est la maman des ratons.'],
    renard: ['A male fox', 'Le ___ roux a une longue queue touffue.'],
    renarde: ['A female fox', 'La ___ nourrit ses renardeaux.'],
    quel: ['Which? Masculine singular', '___ livre est sur la table ?'],
    quels: ['Which? Masculine plural', '___ livres sont sur la table ?'],
    quelle: ['Which? Feminine singular', '___ chanson est ta préférée ?'],
    quelles: ['Which? Feminine plural', '___ chansons sont tes préférées ?'],
    courir: ['To run a race', 'Je mets mes espadrilles pour ___ vite.'],
    découvrir: ['To discover a new place', 'Je pars ___ une île inconnue.'],
    mourir: ['To die, the opposite of living', 'Sans eau, une plante peut ___.'],
    nourrir: ['To feed a pet', 'Je dois ___ mon chat tous les jours.'],
    réussir: ['To succeed at a challenge', 'Je m’entraîne pour ___ ce défi.'],
}

export const frenchClues = Object.fromEntries(Object.values(hints))
export const acceptedVariants = { boîte: 'boite', boite: 'boîte', clé: 'clef', clef: 'clé' }

// Each slot visits the next unit. Every complete pass through the five
// units advances each list by one word, even when their lengths differ.
export function workbookCards(day) {
    return Array.from({ length: 3 }, (_, i) => {
        const slot = day * 3 + i
        const bank = banks[slot % banks.length]
        const answer = bank.words[Math.floor(slot / banks.length) % bank.words.length]
        const [prompt, sentence] = hints[answer]
        return { answer, prompt, sentence, unit: bank.unit }
    })
}
