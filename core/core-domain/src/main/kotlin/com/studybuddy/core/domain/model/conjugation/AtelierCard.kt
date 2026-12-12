package com.studybuddy.core.domain.model.conjugation

/**
 * One exercise with a visible subject, a spoken clue and a verb to write.
 *
 * @property box Current Leitner box (0 for a card never seen).
 * @property isNew True when the card has never been answered.
 */
data class AtelierCard(
    val verb: ConjugationVerb,
    val tense: ConjugationTense,
    val person: ConjugationPerson,
    val box: Int,
    val isNew: Boolean,
) {
    // Alternate il/elle and ils/elles in successive reviews without changing the six stored keys.
    val cue: ConjugationCue get() = verb.cue(tense, person, alternateSubject = box % 2 == 1)
    val spokenClue: String get() = verb.spokenClue(tense, person, cue)

    /** The completed phrase is used only for positive feedback and optional full-phrase input. */
    val prompt: String get() = cue.phrase
}
