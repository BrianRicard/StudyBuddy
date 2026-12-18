package com.studybuddy.core.domain.model.conjugation

// Each ending works for all six persons. Avoid adjectives or possessives whose
// agreement would depend on the child or introduce a second possible answer.
private val endings = mapOf(
    "être" to "de bonne humeur",
    "avoir" to "une idée",
    "aimer" to "les histoires de dragons",
    "aller" to "au parc",
    "faire" to "un dessin",
    "dire" to "bonjour au facteur",
    "chanter" to "une chanson",
    "jouer" to "au ballon",
    "manger" to "une pomme",
    "donner" to "une carotte au lapin",
    "regarder" to "les étoiles",
    "écouter" to "de la musique",
    "finir" to "le puzzle",
    "choisir" to "un livre",
    "grandir" to "très vite",
    "venir" to "à la fête",
    "prendre" to "le train",
    "voir" to "un renard",
    "vouloir" to "visiter le château",
    "pouvoir" to "aider un ami",
    "savoir" to "répondre à la question",
    "devoir" to "ranger la chambre",
    "partir" to "en voyage",
    "mettre" to "la table",
    "dormir" to "sous les étoiles",
    "lire" to "une histoire",
    "écrire" to "une lettre",
    "boire" to "un verre d’eau",
)

/** Use the same sentence for the question and its correction, including the chosen agreement. */
fun ConjugationCue.sentence(
    infinitive: String,
    tense: ConjugationTense,
    form: String? = null,
): String {
    val phrase = withSubject(form ?: "___")
    val ending = endings[infinitive] ?: return phrase.replaceFirstChar { it.uppercase() }
    val whenCue = when (tense) {
        ConjugationTense.PRESENT -> "Aujourd’hui"
        ConjugationTense.FUTUR -> "Demain"
        ConjugationTense.IMPARFAIT -> "Avant"
        ConjugationTense.PASSE_COMPOSE -> if (infinitive == "grandir") "L’an dernier" else "Hier"
        ConjugationTense.CONDITIONNEL -> "Si tout était possible"
    }
    return "$whenCue, $phrase $ending."
}
