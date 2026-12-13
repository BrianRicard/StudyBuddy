// Every spoken line is authored here. Profile names, custom lesson titles and
// children's answers never become speech input.
const requests = {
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

const sayings = [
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

export function saying(index, french) {
    return sayings[index % sayings.length][french ? 1 : 0]
}

export function requestLine(id, index, french) {
    const lines = requests[id]
    return lines[index % lines.length][french ? 1 : 0]
}

// The Android "next" shortcut can include automatic reviews. Use only
// unfinished parent tasks for detours, and the actual unlock list for locks.
export function reminderTasks(plan, profile, locked = false) {
    if (!plan.ready) return []
    const required = plan.tasks.filter((t) => !t.complete).map((t) => t.id)
    const assigned = Array.isArray(profile?.pending) ? profile.pending.filter((id) =>
        Object.hasOwn(requests, id) && (!['dictee', 'tables'].includes(id) || required.includes(id)),
    ) : []
    if (!locked) return assigned
    return [...new Set([...assigned.filter((id) => required.includes(id)), ...required])]
}

export function matchesTask(route, tasks) {
    return tasks.includes(route) || (route === 'mathLabs' && tasks.some((id) => id.endsWith('Lab')))
}
