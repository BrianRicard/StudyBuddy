package com.studybuddy.feature.dictee.practice

import androidx.annotation.StringRes
import com.studybuddy.core.common.extensions.normalizedSpelling
import com.studybuddy.feature.dictee.R

/** Position in the scorer's alignment, including gaps. Only the submitted letters are shown. */
internal data class SpellingClue(
    val position: Int,
    @StringRes val explanation: Int,
    val relatedWord: String? = null,
)

private const val VOWELS = "aeiouyàâäéèêëîïôöùûüÿœæ"
private const val CONSONANTS = "bcdfghjklmnpqrstvwxz"

// Final consonants are not uniformly silent. Only use a word family we can illustrate.
private val silentEndings = mapOf(
    "chat" to "chaton",
    "grand" to "grande",
    "petit" to "petite",
    "blond" to "blonde",
    "froid" to "froide",
    "chaud" to "chaude",
    "haut" to "haute",
    "vert" to "verte",
    "gris" to "grise",
    "fort" to "forte",
    "rond" to "ronde",
    "lent" to "lente",
)

internal fun DicteeWordScore.spellingClues(french: Boolean): List<SpellingClue> {
    if (isCorrect || childAnswer.isBlank()) return emptyList()
    val target = referenceWord.normalizedSpelling()
    var next = 0
    return scoredLetters.mapIndexedNotNull { position, letter ->
        val index = next
        val expected = letter.referenceCharacter
        if (expected != null) next++
        if (letter.status == LetterStatus.CORRECT) return@mapIndexedNotNull null

        val missing = letter.status == LetterStatus.MISSING
        val previous = target.getOrNull(index - 1)
        val following = target.getOrNull(index + 1)
        val family = if (french && missing && index == target.lastIndex) silentEndings[target] else null
        val tip = when {
            letter.status == LetterStatus.EXTRA || expected == null -> R.string.spelling_extra
            expected == ' ' -> R.string.spelling_space
            expected == '\'' -> R.string.spelling_apostrophe
            expected == '-' -> R.string.spelling_hyphen
            !french -> when (letter.status) {
                LetterStatus.ACCENT_WRONG -> R.string.spelling_mark
                LetterStatus.MISSING -> R.string.spelling_gap
                else -> R.string.spelling_change
            }
            family != null -> R.string.spelling_silent
            letter.status == LetterStatus.ACCENT_WRONG -> when (expected) {
                'é' -> R.string.spelling_acute
                'à', 'è', 'ù' -> R.string.spelling_grave
                'â', 'ê', 'î', 'ô', 'û' -> R.string.spelling_circumflex
                'ë', 'ï', 'ü', 'ÿ' -> R.string.spelling_trema
                'ç' -> R.string.spelling_cedilla
                in 'a'..'z' -> R.string.spelling_plain
                else -> R.string.spelling_mark
            }
            expected == 's' && letter.character == 'z' &&
                previous != null && previous in VOWELS && following != null && following in VOWELS ->
                R.string.spelling_between_vowels
            missing && expected in CONSONANTS &&
                (expected == previous || expected == following) -> R.string.spelling_double
            expected in VOWELS -> R.string.spelling_vowel
            expected in CONSONANTS -> R.string.spelling_consonant
            else -> R.string.spelling_change
        }
        SpellingClue(position, tip, family)
    }
}

// A missing letter stays hidden, even from accessibility services, until the explicit reveal.
internal fun ScoredLetter.attemptGlyph(): Char = when (character) {
    null -> '□'
    ' ' -> '␣'
    else -> character
}
