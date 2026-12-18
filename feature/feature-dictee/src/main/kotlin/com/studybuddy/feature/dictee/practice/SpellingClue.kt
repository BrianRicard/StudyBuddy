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
    "méchant" to "méchante",
    "mort" to "morte",
    "ouvert" to "ouverte",
    "mauvais" to "mauvaise",
    "important" to "importante",
    "épais" to "épaisse",
    "court" to "courte",
    "droit" to "droite",
    "bord" to "bordure",
    "chant" to "chanter",
    "dos" to "dossier",
    "fond" to "fonder",
    "nid" to "nidifier",
    "pot" to "poterie",
    "retard" to "retarder",
    "courant" to "courante",
    "bas" to "basse",
)

// Treat real words with the wrong meaning or agreement as a single teaching moment.
private val feminineWithE = setOf(
    "lapin", "ours", "professeur", "rat", "renard", "docteur", "mort", "brutal",
    "dur", "méchant", "ouvert", "rond", "voisin", "mauvais", "important", "haut",
    "grand", "certain", "clair", "court", "prochain", "meilleur", "droit", "lent", "chacun",
)

private val pluralInAux = mapOf(
    "hôpitaux" to "hôpital",
    "journaux" to "journal",
    "métaux" to "métal",
    "travaux" to "travail",
    "brutaux" to "brutal",
)

@StringRes
private fun contrastHint(
    target: String,
    answer: String,
): Int? = when {
    target == "bel" && (answer == "beau" || answer == "belle") -> R.string.spelling_bel
    target == "beau" && (answer == "bel" || answer == "belle") -> R.string.spelling_beau
    target == "belle" && (answer == "beau" || answer == "bel") -> R.string.spelling_belle
    target == "faim" && answer == "fin" -> R.string.spelling_faim
    target == "pin" && answer == "pain" -> R.string.spelling_pin
    target == "chant" && answer == "champ" -> R.string.spelling_chant
    target == "pot" && answer == "peau" -> R.string.spelling_pot
    target == "lièvre" && answer == "lèvre" -> R.string.spelling_lievre
    target == "lèvre" && answer == "lièvre" -> R.string.spelling_levre
    target == "vacances" && answer == "vacance" -> R.string.spelling_vacances
    target == "poids" && answer == "pois" -> R.string.spelling_poids
    target == "mer" && (answer == "mère" || answer == "maire") -> R.string.spelling_mer
    target == "fol" && (answer == "fou" || answer == "folle") -> R.string.spelling_fol
    target == "bonshommes" && (answer == "bonhomme" || answer == "bonhommes") -> R.string.spelling_bonshommes
    target == "brutales" && answer == "brutale" -> R.string.spelling_plural_s
    pluralInAux[target]?.let { answer == it || answer == it + "s" || answer == target.dropLast(1) } == true ->
        R.string.spelling_plural_aux
    target == "demi" && answer == "demie" -> R.string.spelling_demi
    target == "demie" && answer == "demi" -> R.string.spelling_demie
    target == "verre" && (answer == "vert" || answer == "vers" || answer == "ver") -> R.string.spelling_verre
    target == "vert" && (answer == "verre" || answer == "vers" || answer == "ver") -> R.string.spelling_vert
    target == "vers" && (answer == "verre" || answer == "vert" || answer == "ver") -> R.string.spelling_vers
    target == "conte" && (answer == "compte" || answer == "comte") -> R.string.spelling_conte
    target == "compte" && (answer == "conte" || answer == "comte") -> R.string.spelling_compte
    target == "mai" && (answer == "mais" || answer == "mes") -> R.string.spelling_mai
    target == "mais" && (answer == "mai" || answer == "mes") -> R.string.spelling_mais
    target == "mes" && (answer == "mai" || answer == "mais") -> R.string.spelling_mes
    target == "bientôt" && answer == "bien tôt" -> R.string.spelling_bientot
    target == "aussitôt" && answer == "aussi tôt" -> R.string.spelling_aussitot
    target == "fer" && answer == "faire" -> R.string.spelling_fer
    target == "faire" && answer == "fer" -> R.string.spelling_faire
    target == "marché" && answer == "marcher" -> R.string.spelling_marche
    target == "marcher" && answer == "marché" -> R.string.spelling_marcher
    target == "part" && answer == "par" -> R.string.spelling_part
    target == "premier" && answer == "première" -> R.string.spelling_premier
    target == "première" && answer == "premier" -> R.string.spelling_premiere
    target == "son" && answer == "sont" -> R.string.spelling_son
    target == "champ" && answer == "chant" -> R.string.spelling_champ
    answer in feminineWithE && target == answer + "e" -> R.string.spelling_feminine
    target in feminineWithE && answer == target + "e" -> R.string.spelling_masculine
    target.endsWith("eau") && (answer == target.dropLast(3) + "o" || answer == target.dropLast(3) + "au") ->
        R.string.spelling_eau
    else -> null
}

internal fun DicteeWordScore.spellingClues(french: Boolean): List<SpellingClue> {
    if (isCorrect || childAnswer.isBlank()) return emptyList()
    val target = referenceWord.normalizedSpelling()
    if (french) {
        contrastHint(target, childAnswer.normalizedSpelling())?.let { hint ->
            val firstError = scoredLetters.indexOfFirst { it.status != LetterStatus.CORRECT }
            if (firstError >= 0) return listOf(SpellingClue(firstError, hint))
        }
    }
    var next = 0
    return scoredLetters.mapIndexedNotNull { position, letter ->
        val index = next
        val expected = letter.referenceCharacter
        if (expected != null) next++
        if (letter.status == LetterStatus.CORRECT) return@mapIndexedNotNull null

        val missing = letter.status == LetterStatus.MISSING
        val previous = target.getOrNull(index - 1)
        val following = target.getOrNull(index + 1)
        val afterN = target.getOrNull(index + 2)
        val nasal = following == 'n' && (afterN == null || (afterN in CONSONANTS && afterN != 'n'))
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
            expected == 'u' && previous == 'q' && missing -> R.string.spelling_qu
            expected == 'g' && following == 'n' && missing -> R.string.spelling_gn
            expected == 'g' && letter.character == 'j' && following != null && following in "eéièêy" ->
                R.string.spelling_soft_g
            expected == 'c' && letter.character == 'k' && following != null && following in "aou" ->
                R.string.spelling_hard_c
            expected == 'c' && letter.character == 's' && following != null && following in "eéièêy" ->
                R.string.spelling_soft_c
            expected == 'e' && nasal && letter.character == 'a' -> R.string.spelling_en
            expected == 'a' && nasal && letter.character == 'e' -> R.string.spelling_an
            expected == 's' && letter.character == 'z' &&
                previous != null && previous in VOWELS && following != null && following in VOWELS ->
                R.string.spelling_between_vowels
            missing && expected == 's' && target.isDoubleSBetweenVowels(index) ->
                R.string.spelling_double_s
            expected == 'm' && (missing || letter.character == 'n') &&
                previous != null && previous in VOWELS && (following == 'b' || following == 'p') ->
                R.string.spelling_before_bp
            missing && expected in CONSONANTS &&
                (expected == previous || expected == following) -> R.string.spelling_double
            expected in VOWELS -> R.string.spelling_vowel
            expected in CONSONANTS -> R.string.spelling_consonant
            else -> R.string.spelling_change
        }
        SpellingClue(position, tip, family)
    }
}

private fun String.isDoubleSBetweenVowels(index: Int): Boolean {
    val start = if (getOrNull(index - 1) == 's') index - 1 else index
    return start > 0 && start + 2 < length && startsWith("ss", start) &&
        this[start - 1] in VOWELS && this[start + 2] in VOWELS
}

// A missing letter stays hidden, even from accessibility services, until the explicit reveal.
internal fun ScoredLetter.attemptGlyph(): Char = when (character) {
    null -> '□'
    ' ' -> '␣'
    else -> character
}
