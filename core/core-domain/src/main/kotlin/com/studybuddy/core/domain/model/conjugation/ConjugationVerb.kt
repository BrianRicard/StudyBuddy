package com.studybuddy.core.domain.model.conjugation

// NOTE: 'h' is deliberately excluded — elision before 'h' depends on h muet vs
// h aspiré and must be modelled per-verb if an h-verb is ever added.
private val VOWELS = setOf('a', 'e', 'i', 'o', 'u', 'é', 'è', 'ê')

/**
 * A verb with its conjugated forms for every supported tense and person.
 *
 * @property id Stable identifier used for persistence and navigation (e.g. "etre").
 * Progress and review rows reference this id — treat it like a database column
 * name and never rename it.
 * @property infinitive Display form of the verb (e.g. "être").
 * @property group School classification used to organise the Atelier grid.
 * @property tenses The conjugated forms (without pronoun) per tense and person.
 * @property bossSentences Short, kid-friendly sentences the stage boss raps.
 * Only the six Verb Quest verbs have these; Atelier-only verbs leave it empty.
 */
data class ConjugationVerb(
    val id: String,
    val infinitive: String,
    val group: VerbGroup,
    val tenses: Map<ConjugationTense, Map<ConjugationPerson, String>>,
    val bossSentences: List<String> = emptyList(),
    val usesEtreAuxiliary: Boolean = false,
) {

    /** Present-tense forms — the Verb Quest shorthand. */
    val forms: Map<ConjugationPerson, String>
        get() = tenses.getValue(ConjugationTense.PRESENT)

    /** The present-tense form for [person], e.g. "suis". */
    fun form(person: ConjugationPerson): String = form(ConjugationTense.PRESENT, person)

    /** The conjugated form for [tense] and [person], e.g. "serai". */
    fun form(
        tense: ConjugationTense,
        person: ConjugationPerson,
    ): String = tenses.getValue(tense).getValue(person)

    /**
     * The full present-tense display form with pronoun, applying elision:
     * "je" + "aime" → "j'aime", but "je" + "suis" → "je suis".
     */
    fun display(person: ConjugationPerson): String = display(ConjugationTense.PRESENT, person)

    /** The full display form with pronoun for [tense], applying elision. */
    fun display(
        tense: ConjugationTense,
        person: ConjugationPerson,
    ): String = cue(tense, person).phrase

    /** Read the exercise aloud before the attempt, leaving the answer for the child. */
    fun spokenClue(
        tense: ConjugationTense,
        person: ConjugationPerson,
        question: ConjugationCue = cue(tense, person),
    ): String {
        val subject = question.subject
        val pronoun = if (subject == "j'") "je" else subject
        val number = when (person) {
            ConjugationPerson.IL_ELLE -> " au singulier"
            ConjugationPerson.ILS_ELLES -> " au pluriel"
            else -> ""
        }
        val tenseClue = if (tense == ConjugationTense.IMPARFAIT) "à l'imparfait" else "au ${tense.displayName}"
        return "Conjugue le verbe $infinitive $tenseClue avec le pronom $pronoun$number."
    }

    /** Use a single stated subject in every question. The roster still has six stable person keys. */
    fun cue(
        tense: ConjugationTense,
        person: ConjugationPerson,
        alternateSubject: Boolean = false,
    ): ConjugationCue {
        val base = form(tense, person)
        val agrees = tense == ConjugationTense.PASSE_COMPOSE && usesEtreAuxiliary
        val useFeminine = agrees != alternateSubject
        val subject = when {
            person == ConjugationPerson.JE && base.first() in VOWELS -> "j'"
            useFeminine && person == ConjugationPerson.IL_ELLE -> "elle"
            useFeminine && person == ConjugationPerson.ILS_ELLES -> "elles"
            else -> person.spokenPronoun
        }
        if (!agrees) return ConjugationCue(subject, listOf(base))

        // For the current être verbs the feminine suffix is -e, before plural -s.
        val plural = person == ConjugationPerson.NOUS || person == ConjugationPerson.VOUS ||
            person == ConjugationPerson.ILS_ELLES
        val feminine = if (plural) base.removeSuffix("s") + "es" else base + "e"
        val forms = when (person) {
            ConjugationPerson.IL_ELLE, ConjugationPerson.ILS_ELLES -> listOf(if (useFeminine) feminine else base)
            // Vous can address a group or a single person politely.
            ConjugationPerson.VOUS -> listOf(base, feminine, base.removeSuffix("s"), feminine.removeSuffix("s"))
            else -> listOf(base, feminine)
        }
        return ConjugationCue(subject, forms)
    }
}

/** Keep visible clues, spoken prompts and marking consistent, including j’ and agreement. */
data class ConjugationCue(val subject: String, val acceptedForms: List<String>) {
    val answer: String get() = acceptedForms.first()
    val phrase: String get() = withSubject(answer)
    val blank: String get() = withSubject("___")

    fun withSubject(form: String): String = if (subject.endsWith("'")) subject + form else "$subject $form"
}
