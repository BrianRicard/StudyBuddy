package com.studybuddy.core.domain.model.conjugation

/**
 * One multiple-choice question in the battle step: either a direct prompt
 * ("pronoun + ___ (infinitive)") or a sentence-in-context fill-in-the-blank
 * ("Demain, nous ___ au château.").
 *
 * @property verb Target verb being drilled.
 * @property person Target grammatical person.
 * @property tense Target conjugation tense.
 * @property options Candidate conjugated forms, already shuffled.
 * @property isReview True when the round drills a stage from earlier in the quest.
 * @property contextSentence Optional French fill-in-the-blank sentence with temporal cue.
 */
data class BattleRound(
    val verb: ConjugationVerb,
    val person: ConjugationPerson,
    val options: List<String>,
    val isReview: Boolean,
    val tense: ConjugationTense = ConjugationTense.PRESENT,
    val contextSentence: String? = null,
) {
    val correctForm: String get() = verb.form(tense, person)

    /** Pronoun as shown in the prompt, elided for JE where needed ("j' ___"). */
    val promptPronoun: String
        get() = if (verb.display(tense, person).startsWith("j'")) "j'" else person.pronoun
}
