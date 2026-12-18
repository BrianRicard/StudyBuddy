package com.studybuddy.core.domain.usecase.conjugation

import com.studybuddy.core.common.extensions.matchesWord
import com.studybuddy.core.domain.model.Feedback
import com.studybuddy.core.domain.model.conjugation.ConjugationCue
import javax.inject.Inject

/**
 * Grades a typed conjugation form. Accent-lenient by default ("etes" passes
 * for "êtes") because the write step is about memorizing the forms, not
 * keyboard gymnastics — a hint shows the accented spelling either way.
 */
class CheckConjugationAnswerUseCase @Inject constructor() {
    fun matchingForm(
        input: String,
        cue: ConjugationCue,
    ): String? {
        val given = input.canonical()
        return cue.acceptedForms.firstOrNull {
            invoke(given, it) is Feedback.Correct || invoke(given, cue.withSubject(it)) is Feedback.Correct
        }
    }

    operator fun invoke(
        userInput: String,
        correctForm: String,
        accentStrict: Boolean = false,
    ): Feedback = if (userInput.matchesWord(correctForm, strict = accentStrict)) {
        Feedback.Correct
    } else {
        Feedback.Incorrect(correctAnswer = correctForm)
    }
}
