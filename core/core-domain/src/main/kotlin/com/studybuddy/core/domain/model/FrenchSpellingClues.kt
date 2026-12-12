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
)

fun frenchSpellingClue(word: String): String? = frenchSentences[word.normalizedSpelling()]

fun frenchSpellingPrompt(word: String): String {
    val clue = frenchSpellingClue(word) ?: return word
    return when (word.normalizedSpelling()) {
        "m." -> "Monsieur Dupont. Écris l’abréviation du mot monsieur, avec son point."
        "monsieur" -> "Bonjour, monsieur Dupont ! Écris le mot monsieur en toutes lettres."
        else -> clue.replace("___", word) + " Écris le mot manquant. " + word
    }
}
