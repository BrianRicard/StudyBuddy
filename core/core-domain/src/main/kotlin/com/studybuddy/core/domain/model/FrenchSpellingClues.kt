package com.studybuddy.core.domain.model

import com.studybuddy.core.common.extensions.normalizedSpelling

// A visible gap indicates which sound to spell. The speaker reads the complete
// sentence, then repeats its target. Keep the noun visible for silent plurals.
private val frenchSentences = mapOf(
    "an" to "Mon petit frère a un ___.",
    "en" to "Je vais à l’école ___ vélo.",
    "leur" to "Les enfants rangent ___ unique livre.",
    "leurs" to "Les enfants rangent ___ deux livres.",
    "quelque" to "Je cherche ___ chose dans mon sac.",
    "quelques" to "Il reste ___ pommes dans le panier.",
    "seul" to "Mon frère lit tout ___.",
    "seule" to "Ma sœur lit toute ___.",
    "sel" to "Ajoute une pincée de ___ dans la soupe.",
    "sels" to "Les ___ minéraux sont utiles au corps.",
    "tache" to "Une ___ de chocolat salit ma chemise.",
    "tâche" to "Ma ___ est de ranger ma chambre.",
    "cent" to "Dix fois dix font ___.",
    "sang" to "Le cœur fait circuler le ___.",
    "sans" to "Je bois du thé ___ sucre.",
    "temps" to "Quel ___ fait-il aujourd’hui ?",
    "tant" to "Il y a ___ de monde ici !",
    "vers" to "Le bateau se dirige ___ le port.",
    "vert" to "Le feu passe au ___.",
    "verre" to "Je bois un ___ d’eau.",
    "ver" to "Un ___ de terre creuse une galerie.",
    "cour" to "Les élèves jouent dans la ___ de l’école.",
    "cours" to "Je prends un ___ de piano.",
    "court" to "Le pantalon est trop ___.",
    "voix" to "Je chante à haute ___.",
    "voie" to "Le train arrive sur la ___ trois.",
    "on" to "Ce soir, ___ joue dehors.",
    "ont" to "Mes amis ___ des vélos.",
    "son" to "Elle met ___ chapeau.",
    "sont" to "Les oiseaux ___ dans le nid.",
    "et" to "Je mange une pomme ___ une poire.",
    "est" to "Le soleil ___ jaune.",
    "à" to "Je vais ___ la piscine.",
    "a" to "Le chat ___ faim.",
    "ou" to "Tu préfères le chocolat ___ la vanille ?",
    "où" to "Je sais ___ habite mon amie.",
    "ces" to "Regarde ___ trois nuages que je te montre !",
    "ses" to "Léa met ___ propres chaussures.",
    "c'est" to "___ mon anniversaire aujourd’hui !",
    "s'est" to "Elle ___ levée tôt.",
    "mes" to "Je range ___ propres cahiers.",
    "mais" to "Il pleut ___ je joue dehors.",
    "cane" to "La ___ nage avec ses canetons.",
    "canne" to "Il marche avec une ___.",
    "compter" to "Je sais ___ jusqu’à dix.",
    "conter" to "Grand-mère va ___ une histoire.",
    "fils" to "Mon frère est le ___ de ma mère.",
    "que" to "Je sais ___ tu es là.",
    "qu'" to "Je sais ___il est là.",
    "lorsqu'" to "Je rentre ___il pleut.",
    "lorsque" to "Je rentre ___ la pluie commence.",
    "parce que" to "Je ris ___ tu me chatouilles.",
    "parce qu'" to "Je ris ___il me chatouille.",
    "aujourd'hui" to "Hier, il pleuvait. ___, il fait beau.",
    "château" to "Le roi habite dans un ___.",
    "châteaux" to "Il y a deux ___ sur la colline.",
    "papillon" to "Un ___ aux ailes colorées se pose sur la fleur.",
    "fenêtre" to "J’ouvre la ___ pour laisser entrer l’air.",
    "école" to "Les élèves vont à l’___ pour apprendre.",
    "café" to "Ma mère boit un ___ le matin.",
    "m." to "Écris l’abréviation de monsieur dans « ___ Dupont ».",
    "monsieur" to "Écris en toutes lettres « Bonjour, ___ Dupont ! ».",

    // 1.1
    "alphabet" to "Les lettres de l’___ vont de A à Z.",
    "boîte" to "Je range mes crayons dans une ___.",
    "bonjour" to "Le matin, je dis ___ à mon voisin.",
    "bonsoir" to "À la tombée de la nuit, je dis ___ à ma voisine.",
    "coin" to "Je m’arrête au ___ de la rue.",
    "étoile" to "Une ___ brille près de la lune.",
    "mois" to "Février est le ___ le plus court de l’année.",
    "point" to "À la fin de ma phrase, je mets un ___.",
    "septembre" to "Le mois de ___ vient juste après août.",
    "soin" to "Je prends ___ de mon chat.",
    "trottoir" to "Je marche sur le ___ à côté de la rue.",
    "boire" to "Quand j’ai soif, j’aime ___ de l’eau.",
    "croire" to "J’ai du mal à ___ que les dragons existent.",
    "rejoindre" to "Je vais ___ mes amis dans la cour.",
    "valoir" to "Combien peut ___ cette pièce de monnaie ?",
    "moi" to "Veux-tu t’asseoir près de ___ ?",

    // 1.2
    "amoureux" to "Mon oncle est ___ de sa fiancée.",
    "choix" to "Tu as le ___ entre la pomme et la poire.",
    "moyen" to "Le train est un ___ de transport.",
    "pays" to "Le Canada est un grand ___.",
    "prix" to "Je regarde le ___ du livre avant de l’acheter.",
    "rayon" to "Un ___ de soleil traverse la fenêtre.",
    "voyage" to "Nous partons en ___ demain.",
    "zoo" to "Au ___, nous observons les singes.",
    "fixe" to "Le banc est ___ et ne bouge pas.",
    "joyeux" to "Mon frère est tout ___ de voir la neige.",
    "vieux" to "Un ___ chêne pousse dans notre cour.",
    "payer" to "Je vais ___ mon goûter à la caisse.",
    "assez" to "Il reste ___ de soupe pour nous deux.",
    "chez" to "Après l’école, je vais ___ mon ami.",
    "mieux" to "Mon rhume est presque fini. Je vais ___.",

    // 1.3
    "abri" to "Nous cherchons un ___ contre la pluie.",
    "adulte" to "Demande l’aide d’un ___ pour allumer le four.",
    "allure" to "Le train passe à toute ___.",
    "amour" to "Je prépare ce gâteau avec beaucoup d’___.",
    "autobus" to "Je monte dans l’___ scolaire.",
    "avion" to "Un ___ décolle de la piste.",
    "enfant" to "Un ___ joue dans le sable.",
    "herbe" to "Le lapin mange de l’___ fraîche.",
    "invitation" to "Je reçois une ___ pour la fête de mon amie.",
    "or" to "La bague de ma grand-mère est en ___.",
    "horrible" to "Quelle odeur ___ !",
    "avaler" to "Il faut bien mâcher avant d’___.",
    "écouter" to "J’aime ___ les oiseaux chanter.",
    "habiter" to "J’aimerais ___ près d’un lac.",
    "oublier" to "J’ai peur d’___ mon sac.",

    // 1.4
    "âge" to "Quel ___ as-tu ?",
    "année" to "Il y a douze mois dans une ___.",
    "bâton" to "Un petit ___ de bois flotte sur l’eau.",
    "clé" to "Je tourne la ___ dans la serrure.",
    "crème" to "Je mange une ___ glacée à la vanille.",
    "hôpital" to "Le médecin soigne les blessés à l’___.",
    "lumière" to "J’allume la ___ pour lire.",
    "métier" to "Quel ___ aimerais-tu faire plus tard ?",
    "mètre" to "Il y a cent centimètres dans un ___.",
    "mettre" to "Je vais ___ la table pour le souper.",
    "minute" to "Une ___ dure soixante secondes.",
    "téléphone" to "Le ___ sonne et je réponds.",
    "télévision" to "Nous regardons un film à la ___.",
    "pâle" to "Son visage est tout ___.",
    "écrire" to "Je prends un crayon pour ___ mon nom.",
    "préparer" to "Papa va ___ le repas.",
    "rêver" to "Cette histoire me fait ___ de voyages.",

    // 2.1
    "joue" to "Un bisou sur la ___ me fait sourire.",
    "lapin" to "Le ___ grignote une carotte.",
    "lapine" to "La ___ nourrit ses lapereaux.",
    "octobre" to "Le mois d’___ vient juste avant novembre.",
    "ours" to "Un ___ brun attrape un poisson.",
    "ourse" to "Une ___ brune protège ses oursons.",
    "partie" to "On fait une ___ de cartes ?",
    "professeur" to "Mon ___ de musique s’appelle monsieur Roy.",
    "professeure" to "Ma ___ de musique s’appelle madame Roy.",
    "rat" to "Un petit ___ gris agite ses moustaches.",
    "rate" to "La ___ est la femelle du rat.",
    "renard" to "Le ___ roux traverse le sentier.",
    "renarde" to "La ___ rousse rentre au terrier.",
    "quel" to "___ est ton livre préféré ?",
    "quels" to "___ sont tes livres préférés ?",
    "quelle" to "___ est ta couleur préférée ?",
    "quelles" to "___ sont tes couleurs préférées ?",
    "courir" to "J’aime ___ dans le parc.",
    "découvrir" to "Nous allons ___ une grotte.",
    "mourir" to "Sans eau, cette plante risque de ___.",
    "nourrir" to "Je vais ___ les poissons de l’aquarium.",
    "réussir" to "Je m’entraîne pour ___ ce saut.",
)

// Only these two pairs are interchangeable. Removing accents in general would
// merge different words, such as « tache » and « tâche ».
private val frenchVariants = listOf("boîte" to "boite", "clé" to "clef")
    .flatMap { (first, second) -> listOf(first to second, second to first) }
    .toMap()

fun frenchSpellingVariant(word: String): String? = frenchVariants[word.normalizedSpelling()]

fun frenchSpellingClue(word: String): String? {
    val key = word.normalizedSpelling()
    return frenchSentences[key] ?: frenchVariants[key]?.let(frenchSentences::get)
}

fun frenchSpellingPrompt(word: String): String {
    val clue = frenchSpellingClue(word) ?: return word
    return when (word.normalizedSpelling()) {
        "m." -> "Monsieur Dupont. Écris l’abréviation du mot monsieur, avec son point."
        "monsieur" -> "Bonjour, monsieur Dupont ! Écris le mot monsieur en toutes lettres."
        else -> clue.replace("___", word) + " Écris le mot manquant. " + word
    }
}
