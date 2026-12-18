package com.studybuddy.feature.conjugation.atelier

import com.studybuddy.core.domain.model.conjugation.ConjugationPerson
import com.studybuddy.core.domain.model.conjugation.ConjugationPerson.ILS_ELLES
import com.studybuddy.core.domain.model.conjugation.ConjugationPerson.IL_ELLE
import com.studybuddy.core.domain.model.conjugation.ConjugationTense.IMPARFAIT
import com.studybuddy.core.domain.model.conjugation.ConjugationTense.PASSE_COMPOSE
import com.studybuddy.core.domain.model.conjugation.ConjugationVerb
import com.studybuddy.core.domain.model.conjugation.FrenchVerbs
import com.studybuddy.core.domain.model.conjugation.sentence

internal enum class RepairStep { AUXILIARY, PARTICIPLE, AGREEMENT, DONE }

/**
 * The buddy's draft is deliberately wrong. Derive every correction from the
 * same French forms as a graded drill. These third-person subjects are unambiguous.
 */
internal class VerbRepair(
    val verb: ConjugationVerb,
    person: ConjugationPerson,
    draft: String,
    alternateSubject: Boolean = false,
) {
    private val cue = verb.cue(PASSE_COMPOSE, person, alternateSubject)
    private val auxiliary = cue.answer.substringBefore(' ')
    private val participle = verb.form(PASSE_COMPOSE, IL_ELLE).substringAfter(' ')
    private val ending = cue.answer.substringAfter(' ').removePrefix(participle)

    val subject = cue.subject
    val draftSentence = cue.sentence(verb.infinitive, PASSE_COMPOSE, draft)

    fun sentence(step: RepairStep): String {
        val form = when (step) {
            RepairStep.AUXILIARY -> "___ ___"
            RepairStep.PARTICIPLE -> "$auxiliary ___"
            RepairStep.AGREEMENT -> "$auxiliary ${participle}___"
            RepairStep.DONE -> cue.answer
        }
        return cue.sentence(verb.infinitive, PASSE_COMPOSE, form)
    }

    fun options(step: RepairStep): List<String> = when (step) {
        RepairStep.AUXILIARY -> listOf("est", "a", "sont", "ont")
        RepairStep.PARTICIPLE -> listOf(verb.infinitive, participle, verb.form(IMPARFAIT, IL_ELLE)).sorted()
        RepairStep.AGREEMENT -> listOf("e", "s", "es", "")
        RepairStep.DONE -> emptyList()
    }

    fun select(
        step: RepairStep,
        choice: String,
    ): RepairStep = when (step) {
        RepairStep.AUXILIARY -> if (choice == auxiliary) RepairStep.PARTICIPLE else step
        RepairStep.PARTICIPLE -> if (choice == participle) RepairStep.AGREEMENT else step
        RepairStep.AGREEMENT -> if (choice == ending) RepairStep.DONE else step
        RepairStep.DONE -> step
    }
}

// The objects of choisir and finir follow the participle, so there is no
// preceding direct object to trigger agreement with avoir in these sentences.
internal val verbRepairs = listOf(
    VerbRepair(FrenchVerbs.ALLER, ILS_ELLES, "sont allé"),
    VerbRepair(FrenchVerbs.VENIR, IL_ELLE, "a venu"),
    VerbRepair(FrenchVerbs.CHOISIR, ILS_ELLES, "ont choisies", alternateSubject = true),
    VerbRepair(FrenchVerbs.PARTIR, ILS_ELLES, "sont partir", alternateSubject = true),
    VerbRepair(FrenchVerbs.FINIR, IL_ELLE, "a finie", alternateSubject = true),
    VerbRepair(FrenchVerbs.PARTIR, ILS_ELLES, "est partie"),
)
