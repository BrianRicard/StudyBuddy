package com.studybuddy.core.domain.model.conjugation

/**
 * The tenses available for conjugation practice.
 *
 * Enum names are a persistence contract: Atelier review rows store them as
 * strings — never rename an entry.
 *
 * @property displayName French label shown to the child (the verb content is
 * French only; the UI around it is localized).
 * @property shortName Compact label used in dense garden grid cells.
 */
enum class ConjugationTense(
    val displayName: String,
    val shortName: String = displayName,
) {
    PRESENT("présent", "présent"),
    FUTUR("futur", "futur"),
    IMPARFAIT("imparfait", "imparfait"),
    PASSE_COMPOSE("passé composé", "p. comp."),
    CONDITIONNEL("conditionnel", "cond."),
}
