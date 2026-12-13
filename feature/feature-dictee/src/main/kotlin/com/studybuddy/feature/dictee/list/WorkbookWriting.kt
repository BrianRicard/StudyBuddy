package com.studybuddy.feature.dictee.list

import com.studybuddy.core.common.extensions.normalizedSpelling
import com.studybuddy.core.domain.model.conjugation.ConjugationPerson
import com.studybuddy.core.domain.model.conjugation.ConjugationTense
import com.studybuddy.core.domain.model.conjugation.ConjugationVerb
import com.studybuddy.core.domain.model.conjugation.FrenchVerbs

// These forms belong to workbook practice only. The Atelier review keys stay unchanged.
internal enum class WritingForm { FUTUR_PROCHE, PARTICIPE_PRESENT }

internal data class WorkbookWriting(
    override val verb: ConjugationVerb,
    val form: WritingForm,
) : WorkbookDrill {
    val questions: List<WritingQuestion> = when (form) {
        WritingForm.FUTUR_PROCHE -> ConjugationPerson.entries.map { person ->
            // The pronoun precedes the conjugated aller, even for “je vais être”.
            val helper = FrenchVerbs.ALLER.cue(
                ConjugationTense.PRESENT,
                person,
                alternateSubject = person == ConjugationPerson.IL_ELLE,
            )
            WritingQuestion(helper.subject, "${helper.answer} ${verb.infinitive}")
        }
        WritingForm.PARTICIPE_PRESENT -> {
            val stem = when (verb.id) {
                FrenchVerbs.AVOIR.id -> "ay"
                FrenchVerbs.ETRE.id -> "ét"
                else -> verb.form(ConjugationPerson.NOUS).removeSuffix("ons")
            }
            listOf(WritingQuestion(null, stem + "ant"))
        }
    }
}

internal data class WritingQuestion(val subject: String?, val answer: String) {
    val phrase: String get() = if (subject == null) answer else "$subject $answer"
    val hint: String get() = if (subject == null) answer.removeSuffix("ant") else phrase.substringBeforeLast(' ')

    fun accepts(input: String): Boolean {
        val text = input.normalizedSpelling()
        return text == answer || text == phrase
    }
}
