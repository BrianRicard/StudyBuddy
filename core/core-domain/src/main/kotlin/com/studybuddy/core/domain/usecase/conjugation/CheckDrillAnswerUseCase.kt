package com.studybuddy.core.domain.usecase.conjugation

import com.studybuddy.core.common.extensions.normalizedSpelling
import com.studybuddy.core.common.extensions.stripAccents
import com.studybuddy.core.domain.model.conjugation.AtelierCard
import com.studybuddy.core.domain.model.conjugation.ConjugationCue
import com.studybuddy.core.domain.model.conjugation.ConjugationPerson
import javax.inject.Inject

enum class DrillVerdict { CORRECT, ACCENT_MISS, ELISION_MISS, WRONG_PRONOUN, WRONG }

/** [expected] is the verb for the blank, including the child's own correct agreement when given. */
data class DrillAnswerCheck(
    val verdict: DrillVerdict,
    val expected: String,
    val matchedPrefixLength: Int = 0,
)

/** The subject is visible. Accept a bare verb or the entire matching phrase, never a different subject. */
class CheckDrillAnswerUseCase @Inject constructor() {
    operator fun invoke(
        input: String,
        card: AtelierCard,
    ): DrillAnswerCheck {
        val cue = card.cue
        val given = input.canonical()
        cue.acceptedForms.firstOrNull { given == it || given == cue.withSubject(it) }?.let {
            return DrillAnswerCheck(DrillVerdict.CORRECT, it)
        }
        val expected = cue.answer
        val variants = cue.spellings()
        val letters = given.lettersOnly()
        if (variants.any { letters == it.lettersOnly() }) {
            return DrillAnswerCheck(DrillVerdict.ELISION_MISS, expected)
        }
        val unaccented = letters.stripAccents()
        if (variants.any { unaccented == it.lettersOnly().stripAccents() }) {
            return DrillAnswerCheck(DrillVerdict.ACCENT_MISS, expected)
        }

        // A correctly written *different* phrase gets a reminder about the subject.
        val otherPerson = ConjugationPerson.entries.any { person ->
            val candidates = if (person == ConjugationPerson.IL_ELLE || person == ConjugationPerson.ILS_ELLES) {
                listOf(card.verb.cue(card.tense, person), card.verb.cue(card.tense, person, alternateSubject = true))
            } else {
                listOf(card.verb.cue(card.tense, person))
            }
            candidates.any { other ->
                other.subject != cue.subject && other.acceptedForms.any { form ->
                    other.withSubject(form).lettersOnly().stripAccents() == unaccented
                }
            }
        }
        if (otherPerson) return DrillAnswerCheck(DrillVerdict.WRONG_PRONOUN, expected)

        val target = if (given.startsWith(cue.withSubject(""))) cue.phrase else expected
        return DrillAnswerCheck(DrillVerdict.WRONG, expected, given.commonPrefixWith(target).length)
    }

    private fun ConjugationCue.spellings() = acceptedForms.flatMap { form ->
        if (subject == "j'") listOf(form, withSubject(form), "je $form") else listOf(form, withSubject(form))
    }

    private fun String.lettersOnly(): String = replace("'", "").replace(" ", "")
}

internal fun String.canonical(): String = normalizedSpelling().replace(Regex("\\s+"), " ")
