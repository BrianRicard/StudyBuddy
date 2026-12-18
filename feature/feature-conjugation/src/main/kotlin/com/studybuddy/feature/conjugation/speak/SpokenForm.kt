package com.studybuddy.feature.conjugation.speak

import com.studybuddy.core.common.extensions.stripAccents
import com.studybuddy.core.domain.model.conjugation.ConjugationPerson
import com.studybuddy.core.domain.model.conjugation.ConjugationStage
import com.studybuddy.core.domain.model.conjugation.ConjugationTense

/** A similar-looking ending cannot compensate for a missing or different spoken subject. */
internal fun ConjugationStage.matchesSpokenForm(
    person: ConjugationPerson,
    transcript: String,
): Boolean {
    val heard = transcript.spokenWords()
    val cue = verb.cue(tense, person)
    if (cue.acceptedForms.any { cue.withSubject(it).spokenWords() == heard }) return true

    // The agreement marks in allé(e)(s), venu(e)(s) and parti(e)(s) are silent.
    // Preserve the entire subject and auxiliary even when ASR guesses the wrong spelling.
    if (tense == ConjugationTense.PASSE_COMPOSE && verb.usesEtreAuxiliary) {
        val base = verb.form(tense, person).removeSuffix("s")
        return base.last() in "éiu" && listOf("", "e", "s", "es").any { suffix ->
            cue.withSubject(base + suffix).spokenWords() == heard
        }
    }

    // In a recording the recognizer may choose "ils voudraient" for "il voudrait".
    // Before a vowel liaison distinguishes il/ils, as in "il aime" and "ils aiment".
    val other = when (person) {
        ConjugationPerson.IL_ELLE -> ConjugationPerson.ILS_ELLES
        ConjugationPerson.ILS_ELLES -> ConjugationPerson.IL_ELLE
        else -> return false
    }
    val singular = verb.form(tense, ConjugationPerson.IL_ELLE)
    if (singular.stripAccents().first() in "aeiouyh") return false
    val plural = verb.form(tense, ConjugationPerson.ILS_ELLES)
    val sameSound = when {
        singular.endsWith("e") -> plural == singular + "nt"
        singular.endsWith("ait") || singular == "voit" -> plural == singular.dropLast(1) + "ent"
        else -> false
    }
    return sameSound && heard == verb.cue(tense, other).phrase.spokenWords()
}

private fun String.spokenWords() = stripAccents()
    .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
    .trim()
    .replace(Regex("^j (?=[aeiou])"), "j")
