package com.studybuddy.core.domain.model.grammar

import com.studybuddy.core.common.locale.SupportedLocale
import kotlin.random.Random
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

enum class GrammarCategory {
    HOMOPHONES,
    ARTICLES_GENDER,
    PLURALS_AGREEMENT,
}

/**
 * A single Grade 2-4 French grammar challenge sentence with blank, choices,
 * and a kid-friendly 1-line memory trick localized in FR, EN, and DE.
 */
data class GrammarQuestion(
    val id: String,
    val category: GrammarCategory,
    val ruleTag: String,
    val sentenceWithBlank: String,
    val options: List<String>,
    val correctAnswer: String,
    val trickHintFr: String,
    val trickHintEn: String,
    val trickHintDe: String,
) {
    val fullSentence: String
        get() = sentenceWithBlank.replace("___", correctAnswer)

    fun trickForLocale(locale: String): String = when (SupportedLocale.fromCode(locale)) {
        SupportedLocale.FRENCH -> trickHintFr
        SupportedLocale.GERMAN -> trickHintDe
        SupportedLocale.ENGLISH -> trickHintEn
    }
}

/**
 * Lightweight Leitner spaced-repetition record for a grammar question.
 */
data class GrammarCardProgress(
    val questionId: String,
    val box: Int,
    val nextReviewEpochDay: Long,
    val correctStreak: Int,
)

/**
 * Schema-safe JSON codec for storing [GrammarCardProgress] per profile in DataStore.
 */
object GrammarMasteryCodec {

    private val json = Json { ignoreUnknownKeys = true }

    fun encode(entries: Collection<GrammarCardProgress>): String {
        val array = buildJsonArray {
            entries.forEach { entry ->
                add(
                    buildJsonObject {
                        put("id", JsonPrimitive(entry.questionId))
                        put("box", JsonPrimitive(entry.box))
                        put("nextDay", JsonPrimitive(entry.nextReviewEpochDay))
                        put("streak", JsonPrimitive(entry.correctStreak))
                    },
                )
            }
        }
        return array.toString()
    }

    fun decode(raw: String): Map<String, GrammarCardProgress> {
        if (raw.isBlank() || raw == "[]") return emptyMap()
        return runCatching {
            val element = json.parseToJsonElement(raw)
            if (element !is JsonArray) return emptyMap()
            buildMap {
                element.forEach { item ->
                    val obj = item as? JsonObject ?: return@forEach
                    val id = obj["id"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                        ?: return@forEach
                    val box = obj["box"]?.jsonPrimitive?.intOrNull ?: 0
                    val nextDay = obj["nextDay"]?.jsonPrimitive?.longOrNull ?: 0L
                    val streak = obj["streak"]?.jsonPrimitive?.intOrNull ?: 0
                    put(
                        id,
                        GrammarCardProgress(
                            questionId = id,
                            box = box.coerceIn(0, MAX_BOX),
                            nextReviewEpochDay = nextDay,
                            correctStreak = streak.coerceAtLeast(0),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyMap())
    }

    private const val MAX_BOX = 4
}

private data class TrickTriple(
    val fr: String,
    val en: String,
    val de: String,
)

/**
 * Pure-Kotlin Grade 2-4 French Grammar & Homophones Workshop engine ("Atelier Grammaire").
 *
 * Covers the three pillars of elementary French grammar:
 * 1. Homophones (a/à, et/est, son/sont, on/ont, ou/où, ce/se, ces/ses)
 * 2. Gender & Articles (le/la/l'/les, un/une/des)
 * 3. Plurals & Adjective Agreements (-s/-x/-aux, feminine/plural accords)
 */
object FrenchGrammarEngine {

    private val LEITNER_INTERVALS_DAYS = intArrayOf(0, 1, 3, 7, 14)
    private const val MAX_BOX = 4
    private const val MASTERED_MIN_BOX = 2
    const val DEFAULT_SESSION_SIZE = 8

    private val TRICK_A = TrickTriple(
        fr = "Astuce : remplace par « avait ». Si ça marche, écris « a » (verbe avoir) !",
        en = "Trick: replace with \"avait\" (had). If it works, use \"a\" (verb)!",
        de = "Tipp: Ersetze durch „avait“ (hatte). Wenn es passt, schreibe „a“!",
    )
    private val TRICK_ET = TrickTriple(
        fr = "Astuce : remplace par « était ». Si ça marche, écris « est » (verbe être) !",
        en = "Trick: replace with \"était\" (was). If it works, use \"est\"!",
        de = "Tipp: Ersetze durch „était“ (war). Wenn es passt, schreibe „est“!",
    )
    private val TRICK_SON = TrickTriple(
        fr = "Astuce : remplace par « étaient ». Si ça marche, écris « sont » !",
        en = "Trick: replace with \"étaient\" (were). If it works, use \"sont\"!",
        de = "Tipp: Ersetze durch „étaient“ (waren). Wenn es passt, schreibe „sont“!",
    )
    private val TRICK_ON = TrickTriple(
        fr = "Astuce : remplace par « avaient ». Si ça marche, écris « ont » !",
        en = "Trick: replace with \"avaient\" (had). If it works, use \"ont\"!",
        de = "Tipp: Ersetze durch „avaient“ (hatten). Wenn es passt, schreibe „ont“!",
    )
    private val TRICK_OU = TrickTriple(
        fr = "Astuce : remplace par « ou bien ». Si ça marche, écris « ou » sans accent !",
        en = "Trick: replace with \"ou bien\" (or else). If it fits, use \"ou\" (no accent)!",
        de = "Tipp: Ersetze durch „ou bien“ (oder). Wenn es passt, schreibe „ou“ ohne Akzent!",
    )
    private val TRICK_CE = TrickTriple(
        fr = "Astuce : « ce » montre un nom (ce chat), « se » va devant un verbe (se lave) !",
        en = "Trick: \"ce\" points to a noun (ce chat), \"se\" goes before a verb (se lave)!",
        de = "Tipp: „ce“ steht vor einem Nomen (ce chat), „se“ vor einem Verb (se lave)!",
    )
    private val TRICK_CES = TrickTriple(
        fr = "Astuce : « ses » = les siens ; « ces » = ceux-là qu'on montre du doigt !",
        en = "Trick: \"ses\" means his/her own; \"ces\" points to these/those!",
        de = "Tipp: „ses“ = seine/ihre eigenen; „ces“ = diese dort!",
    )
    private val TRICK_ELISION = TrickTriple(
        fr = "Astuce : devant une voyelle ou un h muet, « le » et « la » deviennent « l' » !",
        en = "Trick: before a vowel or silent h, \"le\" and \"la\" shorten to \"l'\"!",
        de = "Tipp: Vor einem Vokal oder stummen h werden „le“ und „la“ zu „l'“!",
    )
    private val TRICK_GENDER = TrickTriple(
        fr = "Astuce : écoute le genre du nom — masculin (le / un) ou féminin (la / une) !",
        en = "Trick: check the noun's gender — masculine (le / un) or feminine (la / une)!",
        de = "Tipp: Achte auf das Geschlecht — männlich (le / un) oder weiblich (la / une)!",
    )
    private val TRICK_PLURAL_AL = TrickTriple(
        fr = "Astuce : la plupart des noms en -al font leur pluriel en -aux !",
        en = "Trick: most French nouns ending in -al change to -aux in the plural!",
        de = "Tipp: Die meisten Nomen auf -al bilden den Plural auf -aux!",
    )
    private val TRICK_PLURAL_EAU = TrickTriple(
        fr = "Astuce : les noms en -eau, -au ou -eu prennent un -x au pluriel !",
        en = "Trick: nouns ending in -eau, -au, or -eu take -x in the plural!",
        de = "Tipp: Nomen auf -eau, -au oder -eu bekommen im Plural ein -x!",
    )
    private val TRICK_PLURAL_OU = TrickTriple(
        fr = "Astuce : bijou, caillou, chou, genou, hibou, joujou, pou prennent un -x !",
        en = "Trick: the 7 famous -ou words (hibou, bijou, genou, joujou...) take -x!",
        de = "Tipp: Die 7 bekannten -ou-Wörter (hibou, bijou, genou...) nehmen -x!",
    )
    private val TRICK_ACCORD = TrickTriple(
        fr = "Astuce : l'adjectif s'accorde en genre (féminin -e) et en nombre (-s) avec le nom !",
        en = "Trick: match the adjective to the noun's gender (-e) and number (-s)!",
        de = "Tipp: Passe das Adjektiv in Geschlecht (-e) und Zahl (-s) an das Nomen an!",
    )

    val allQuestions: List<GrammarQuestion> = buildList {
        addAll(homophoneQuestions())
        addAll(articleQuestions())
        addAll(pluralAgreementQuestions())
    }

    private fun homophoneQuestions(): List<GrammarQuestion> = listOf(
        // a / à
        q(
            "hom_a_1",
            GrammarCategory.HOMOPHONES,
            "a / à",
            "Léo ___ un nouveau vélo rouge.",
            listOf("a", "à"),
            "a",
            TRICK_A,
        ),
        q(
            "hom_a_2",
            GrammarCategory.HOMOPHONES,
            "a / à",
            "Nous allons ___ la bibliothèque ce matin.",
            listOf("a", "à"),
            "à",
            TRICK_A,
        ),
        q(
            "hom_a_3",
            GrammarCategory.HOMOPHONES,
            "a / à",
            "Ma sœur ___ mangé une pomme croquante.",
            listOf("a", "à"),
            "a",
            TRICK_A,
        ),
        q(
            "hom_a_4",
            GrammarCategory.HOMOPHONES,
            "a / à",
            "Le cours de musique commence ___ neuf heures.",
            listOf("a", "à"),
            "à",
            TRICK_A,
        ),
        q(
            "hom_a_5",
            GrammarCategory.HOMOPHONES,
            "a / à",
            "Le chien ___ caché son os dans le jardin.",
            listOf("a", "à"),
            "a",
            TRICK_A,
        ),
        q(
            "hom_a_6",
            GrammarCategory.HOMOPHONES,
            "a / à",
            "J'ai écrit une lettre ___ ma grand-mère.",
            listOf("a", "à"),
            "à",
            TRICK_A,
        ),
        // et / est
        q(
            "hom_et_1",
            GrammarCategory.HOMOPHONES,
            "et / est",
            "Le ciel ___ bleu aujourd'hui.",
            listOf("et", "est"),
            "est",
            TRICK_ET,
        ),
        q(
            "hom_et_2",
            GrammarCategory.HOMOPHONES,
            "et / est",
            "J'aime les fraises ___ les framboises.",
            listOf("et", "est"),
            "et",
            TRICK_ET,
        ),
        q(
            "hom_et_3",
            GrammarCategory.HOMOPHONES,
            "et / est",
            "Mon cahier ___ rangé dans mon sac.",
            listOf("et", "est"),
            "est",
            TRICK_ET,
        ),
        q(
            "hom_et_4",
            GrammarCategory.HOMOPHONES,
            "et / est",
            "Paul ___ Maya jouent au soccer.",
            listOf("et", "est"),
            "et",
            TRICK_ET,
        ),
        q(
            "hom_et_5",
            GrammarCategory.HOMOPHONES,
            "et / est",
            "Cette histoire ___ vraiment drôle !",
            listOf("et", "est"),
            "est",
            TRICK_ET,
        ),
        q(
            "hom_et_6",
            GrammarCategory.HOMOPHONES,
            "et / est",
            "Le chat dort ___ ronronne sur le tapis.",
            listOf("et", "est"),
            "et",
            TRICK_ET,
        ),
        // son / sont
        q(
            "hom_son_1",
            GrammarCategory.HOMOPHONES,
            "son / sont",
            "Les élèves ___ prêts pour la sortie.",
            listOf("son", "sont"),
            "sont",
            TRICK_SON,
        ),
        q(
            "hom_son_2",
            GrammarCategory.HOMOPHONES,
            "son / sont",
            "Noah cherche ___ manteau d'hiver.",
            listOf("son", "sont"),
            "son",
            TRICK_SON,
        ),
        q(
            "hom_son_3",
            GrammarCategory.HOMOPHONES,
            "son / sont",
            "Mes bottes ___ mouillées par la neige.",
            listOf("son", "sont"),
            "sont",
            TRICK_SON,
        ),
        q(
            "hom_son_4",
            GrammarCategory.HOMOPHONES,
            "son / sont",
            "Elle prête ___ crayon vert à son voisin.",
            listOf("son", "sont"),
            "son",
            TRICK_SON,
        ),
        q(
            "hom_son_5",
            GrammarCategory.HOMOPHONES,
            "son / sont",
            "Les étoiles ___ brillantes ce soir.",
            listOf("son", "sont"),
            "sont",
            TRICK_SON,
        ),
        q(
            "hom_son_6",
            GrammarCategory.HOMOPHONES,
            "son / sont",
            "L'oiseau construit ___ nid dans le chêne.",
            listOf("son", "sont"),
            "son",
            TRICK_SON,
        ),
        // on / ont
        q(
            "hom_on_1",
            GrammarCategory.HOMOPHONES,
            "on / ont",
            "Les enfants ___ fabriqué un bonhomme.",
            listOf("on", "ont"),
            "ont",
            TRICK_ON,
        ),
        q(
            "hom_on_2",
            GrammarCategory.HOMOPHONES,
            "on / ont",
            "En été, ___ mange souvent des glaces.",
            listOf("on", "ont"),
            "on",
            TRICK_ON,
        ),
        q(
            "hom_on_3",
            GrammarCategory.HOMOPHONES,
            "on / ont",
            "Mes parents ___ préparé une tarte.",
            listOf("on", "ont"),
            "ont",
            TRICK_ON,
        ),
        q(
            "hom_on_4",
            GrammarCategory.HOMOPHONES,
            "on / ont",
            "À l'école, ___ apprend de nouveaux mots.",
            listOf("on", "ont"),
            "on",
            TRICK_ON,
        ),
        q(
            "hom_on_5",
            GrammarCategory.HOMOPHONES,
            "on / ont",
            "Les tortues ___ une carapace solide.",
            listOf("on", "ont"),
            "ont",
            TRICK_ON,
        ),
        q(
            "hom_on_6",
            GrammarCategory.HOMOPHONES,
            "on / ont",
            "Est-ce qu'___ peut lire cette histoire ?",
            listOf("on", "ont"),
            "on",
            TRICK_ON,
        ),
        // ou / où
        q(
            "hom_ou_1",
            GrammarCategory.HOMOPHONES,
            "ou / où",
            "Veux-tu du jus d'orange ___ de l'eau ?",
            listOf("ou", "où"),
            "ou",
            TRICK_OU,
        ),
        q(
            "hom_ou_2",
            GrammarCategory.HOMOPHONES,
            "ou / où",
            "___ as-tu posé tes lunettes ?",
            listOf("Ou", "Où"),
            "Où",
            TRICK_OU,
        ),
        q(
            "hom_ou_3",
            GrammarCategory.HOMOPHONES,
            "ou / où",
            "Voici le parc ___ nous jouons le samedi.",
            listOf("ou", "où"),
            "où",
            TRICK_OU,
        ),
        q(
            "hom_ou_4",
            GrammarCategory.HOMOPHONES,
            "ou / où",
            "Préfères-tu les chats ___ les chiens ?",
            listOf("ou", "où"),
            "ou",
            TRICK_OU,
        ),
        q(
            "hom_ou_5",
            GrammarCategory.HOMOPHONES,
            "ou / où",
            "Je sais ___ se trouve la salle de gym.",
            listOf("ou", "où"),
            "où",
            TRICK_OU,
        ),
        q(
            "hom_ou_6",
            GrammarCategory.HOMOPHONES,
            "ou / où",
            "On peut dessiner ___ faire un jeu.",
            listOf("ou", "où"),
            "ou",
            TRICK_OU,
        ),
        // ce / se
        q(
            "hom_ce_1",
            GrammarCategory.HOMOPHONES,
            "ce / se",
            "___ livre parle des dinosaures.",
            listOf("Ce", "Se"),
            "Ce",
            TRICK_CE,
        ),
        q(
            "hom_ce_2",
            GrammarCategory.HOMOPHONES,
            "ce / se",
            "Le renard ___ cache derrière le buisson.",
            listOf("ce", "se"),
            "se",
            TRICK_CE,
        ),
        q(
            "hom_ce_3",
            GrammarCategory.HOMOPHONES,
            "ce / se",
            "Regarde ___ grand sapin enneigé !",
            listOf("ce", "se"),
            "ce",
            TRICK_CE,
        ),
        q(
            "hom_ce_4",
            GrammarCategory.HOMOPHONES,
            "ce / se",
            "Chaque matin, Emma ___ brosse les dents.",
            listOf("ce", "se"),
            "se",
            TRICK_CE,
        ),
        q(
            "hom_ce_5",
            GrammarCategory.HOMOPHONES,
            "ce / se",
            "J'adore ___ gâteau au chocolat.",
            listOf("ce", "se"),
            "ce",
            TRICK_CE,
        ),
        q(
            "hom_ce_6",
            GrammarCategory.HOMOPHONES,
            "ce / se",
            "Les nuages ___ déplacent vite.",
            listOf("ce", "se"),
            "se",
            TRICK_CE,
        ),
        // ces / ses
        q(
            "hom_ces_1",
            GrammarCategory.HOMOPHONES,
            "ces / ses",
            "Lucas a oublié ___ propres patins à la maison.",
            listOf("ces", "ses"),
            "ses",
            TRICK_CES,
        ),
        q(
            "hom_ces_2",
            GrammarCategory.HOMOPHONES,
            "ces / ses",
            "Regarde ___ fleurs-ci dans le parc !",
            listOf("ces", "ses"),
            "ces",
            TRICK_CES,
        ),
        q(
            "hom_ces_3",
            GrammarCategory.HOMOPHONES,
            "ces / ses",
            "Pour dire « les yeux du hibou », on peut dire « ___ yeux ».",
            listOf("ces", "ses"),
            "ses",
            TRICK_CES,
        ),
        q(
            "hom_ces_4",
            GrammarCategory.HOMOPHONES,
            "ces / ses",
            "À qui appartiennent ___ billes-là ?",
            listOf("ces", "ses"),
            "ces",
            TRICK_CES,
        ),
        q(
            "hom_ces_5",
            GrammarCategory.HOMOPHONES,
            "ces / ses",
            "Chloé range ___ propres livres.",
            listOf("ces", "ses"),
            "ses",
            TRICK_CES,
        ),
        q(
            "hom_ces_6",
            GrammarCategory.HOMOPHONES,
            "ces / ses",
            "___ montagnes-là sont très hautes.",
            listOf("Ces", "Ses"),
            "Ces",
            TRICK_CES,
        ),
    )

    private fun articleQuestions(): List<GrammarQuestion> = listOf(
        q(
            "art_1",
            GrammarCategory.ARTICLES_GENDER,
            "le / la / l'",
            "Nous arrivons à ___école à huit heures.",
            listOf("le ", "la ", "l'"),
            "l'",
            TRICK_ELISION,
        ),
        q(
            "art_2",
            GrammarCategory.ARTICLES_GENDER,
            "le / la / l'",
            "Le singe grimpe dans ___arbre.",
            listOf("le ", "la ", "l'"),
            "l'",
            TRICK_ELISION,
        ),
        q(
            "art_3",
            GrammarCategory.ARTICLES_GENDER,
            "le / la / l'",
            "Écoute ___horloge qui sonne midi.",
            listOf("le ", "la ", "l'"),
            "l'",
            TRICK_ELISION,
        ),
        q(
            "art_4",
            GrammarCategory.ARTICLES_GENDER,
            "le / la / l'",
            "___ soleil brille fort sur la plage.",
            listOf("Le", "La", "Les"),
            "Le",
            TRICK_GENDER,
        ),
        q(
            "art_5",
            GrammarCategory.ARTICLES_GENDER,
            "le / la / l'",
            "___ lune éclaire le sentier la nuit.",
            listOf("Le", "La", "Les"),
            "La",
            TRICK_GENDER,
        ),
        q(
            "art_6",
            GrammarCategory.ARTICLES_GENDER,
            "le / la / l'",
            "Nous nageons dans ___ mer bleue.",
            listOf("le", "la", "les"),
            "la",
            TRICK_GENDER,
        ),
        q(
            "art_7",
            GrammarCategory.ARTICLES_GENDER,
            "le / la / l'",
            "La souris adore ___ fromage.",
            listOf("le", "la", "les"),
            "le",
            TRICK_GENDER,
        ),
        q(
            "art_8",
            GrammarCategory.ARTICLES_GENDER,
            "le / la / l'",
            "Les ours vivent dans ___ forêt.",
            listOf("le", "la", "les"),
            "la",
            TRICK_GENDER,
        ),
        q(
            "art_9",
            GrammarCategory.ARTICLES_GENDER,
            "le / la / l'",
            "Le chevalier habite dans ___ château.",
            listOf("le", "la", "les"),
            "le",
            TRICK_GENDER,
        ),
        q(
            "art_10",
            GrammarCategory.ARTICLES_GENDER,
            "le / la / l'",
            "J'ai observé ___abeille sur une fleur.",
            listOf("le ", "la ", "l'"),
            "l'",
            TRICK_ELISION,
        ),
        q(
            "art_11",
            GrammarCategory.ARTICLES_GENDER,
            "un / une / des",
            "Mars est ___ planète rouge.",
            listOf("un", "une", "des"),
            "une",
            TRICK_GENDER,
        ),
        q(
            "art_12",
            GrammarCategory.ARTICLES_GENDER,
            "un / une / des",
            "Il y a ___ gros nuage gris dans le ciel.",
            listOf("un", "une", "des"),
            "un",
            TRICK_GENDER,
        ),
        q(
            "art_13",
            GrammarCategory.ARTICLES_GENDER,
            "un / une / des",
            "J'ai vu ___ papillon bleu au jardin.",
            listOf("un", "une", "des"),
            "un",
            TRICK_GENDER,
        ),
        q(
            "art_14",
            GrammarCategory.ARTICLES_GENDER,
            "un / une / des",
            "Elle dessine ___ maison avec un toit.",
            listOf("un", "une", "des"),
            "une",
            TRICK_GENDER,
        ),
        q(
            "art_15",
            GrammarCategory.ARTICLES_GENDER,
            "un / une / des",
            "Dans le panier, il y a ___ pommes mûres.",
            listOf("un", "une", "des"),
            "des",
            TRICK_GENDER,
        ),
        q(
            "art_16",
            GrammarCategory.ARTICLES_GENDER,
            "un / une / des",
            "Le castor construit ___ barrage solide.",
            listOf("un", "une", "des"),
            "un",
            TRICK_GENDER,
        ),
        q(
            "art_17",
            GrammarCategory.ARTICLES_GENDER,
            "un / une / des",
            "Nous avons entendu ___ chouette hier.",
            listOf("un", "une", "des"),
            "une",
            TRICK_GENDER,
        ),
        q(
            "art_18",
            GrammarCategory.ARTICLES_GENDER,
            "le / la / l'",
            "___hiver au Canada est très enneigé.",
            listOf("Le ", "La ", "L'"),
            "L'",
            TRICK_ELISION,
        ),
        q(
            "art_19",
            GrammarCategory.ARTICLES_GENDER,
            "le / la / l'",
            "___ étoiles scintillent sur le lac.",
            listOf("Le", "La", "Les"),
            "Les",
            TRICK_GENDER,
        ),
        q(
            "art_20",
            GrammarCategory.ARTICLES_GENDER,
            "du / de la",
            "Mon ami joue ___ guitare chaque soir.",
            listOf("de la", "du", "des"),
            "de la",
            TRICK_GENDER,
        ),
        q(
            "art_21",
            GrammarCategory.ARTICLES_GENDER,
            "du / de la",
            "Le matin, je bois ___ chocolat chaud.",
            listOf("de la", "du", "des"),
            "du",
            TRICK_GENDER,
        ),
        q(
            "art_22",
            GrammarCategory.ARTICLES_GENDER,
            "le / la / l'",
            "Regarde ___oiseau qui chante là-haut.",
            listOf("le ", "la ", "l'"),
            "l'",
            TRICK_ELISION,
        ),
        q(
            "art_23",
            GrammarCategory.ARTICLES_GENDER,
            "un / une / des",
            "Il porte ___ écharpe jaune en hiver.",
            listOf("un", "une", "des"),
            "une",
            TRICK_GENDER,
        ),
        q(
            "art_24",
            GrammarCategory.ARTICLES_GENDER,
            "le / la / l'",
            "___ neige recouvre les trottoirs.",
            listOf("Le", "La", "Les"),
            "La",
            TRICK_GENDER,
        ),
    )

    private fun pluralAgreementQuestions(): List<GrammarQuestion> = listOf(
        q(
            "plu_1",
            GrammarCategory.PLURALS_AGREEMENT,
            "-al → -aux",
            "Les ___ galopent vite dans le pré.",
            listOf("chevals", "chevaux", "cheval"),
            "chevaux",
            TRICK_PLURAL_AL,
        ),
        q(
            "plu_2",
            GrammarCategory.PLURALS_AGREEMENT,
            "-al → -aux",
            "Au zoo, nous voyons beaucoup d'___.",
            listOf("animals", "animaux", "animal"),
            "animaux",
            TRICK_PLURAL_AL,
        ),
        q(
            "plu_3",
            GrammarCategory.PLURALS_AGREEMENT,
            "-al → -aux",
            "Mon grand-père lit plusieurs ___.",
            listOf("journals", "journaux", "journal"),
            "journaux",
            TRICK_PLURAL_AL,
        ),
        q(
            "plu_4",
            GrammarCategory.PLURALS_AGREEMENT,
            "-eau → -eaux",
            "Des ___ naviguent sur le grand fleuve.",
            listOf("bateaus", "bateaux", "bateau"),
            "bateaux",
            TRICK_PLURAL_EAU,
        ),
        q(
            "plu_5",
            GrammarCategory.PLURALS_AGREEMENT,
            "-eau → -eaux",
            "Les enfants bâtissent des ___ de sable.",
            listOf("châteaus", "châteaux", "château"),
            "châteaux",
            TRICK_PLURAL_EAU,
        ),
        q(
            "plu_6",
            GrammarCategory.PLURALS_AGREEMENT,
            "-eau → -eaux",
            "Les ___ chantent dès le matin.",
            listOf("oiseaus", "oiseaux", "oiseau"),
            "oiseaux",
            TRICK_PLURAL_EAU,
        ),
        q(
            "plu_7",
            GrammarCategory.PLURALS_AGREEMENT,
            "-eau → -eaux",
            "Le pâtissier prépare trois ___.",
            listOf("gâteaus", "gâteaux", "gâteau"),
            "gâteaux",
            TRICK_PLURAL_EAU,
        ),
        q(
            "plu_8",
            GrammarCategory.PLURALS_AGREEMENT,
            "-eu → -eux",
            "Nous avons inventé de nouveaux ___.",
            listOf("jeus", "jeux", "jeu"),
            "jeux",
            TRICK_PLURAL_EAU,
        ),
        q(
            "plu_9",
            GrammarCategory.PLURALS_AGREEMENT,
            "-ou → -oux",
            "Deux ___ observent la forêt la nuit.",
            listOf("hibous", "hiboux", "hibou"),
            "hiboux",
            TRICK_PLURAL_OU,
        ),
        q(
            "plu_10",
            GrammarCategory.PLURALS_AGREEMENT,
            "-ou → -oux",
            "Le coffre au trésor déborde de ___.",
            listOf("bijous", "bijoux", "bijou"),
            "bijoux",
            TRICK_PLURAL_OU,
        ),
        q(
            "plu_11",
            GrammarCategory.PLURALS_AGREEMENT,
            "-ou → -oux",
            "J'ai ramassé des ___ sur la plage.",
            listOf("caillous", "cailloux", "caillou"),
            "cailloux",
            TRICK_PLURAL_OU,
        ),
        q(
            "plu_12",
            GrammarCategory.PLURALS_AGREEMENT,
            "-ou → -oux",
            "Elle s'est égratigné les ___.",
            listOf("genous", "genoux", "genou"),
            "genoux",
            TRICK_PLURAL_OU,
        ),
        q(
            "plu_13",
            GrammarCategory.PLURALS_AGREEMENT,
            "Accord adjectif",
            "La ___ tortue avance lentement.",
            listOf("petit", "petite", "petites"),
            "petite",
            TRICK_ACCORD,
        ),
        q(
            "plu_14",
            GrammarCategory.PLURALS_AGREEMENT,
            "Accord adjectif",
            "Les fleurs rouges sont très ___.",
            listOf("joli", "jolie", "jolies"),
            "jolies",
            TRICK_ACCORD,
        ),
        q(
            "plu_15",
            GrammarCategory.PLURALS_AGREEMENT,
            "Accord adjectif",
            "Ma meilleure amie est toujours ___.",
            listOf("heureux", "heureuse", "heureuses"),
            "heureuse",
            TRICK_ACCORD,
        ),
        q(
            "plu_16",
            GrammarCategory.PLURALS_AGREEMENT,
            "Accord adjectif",
            "Les ours polaires ont une fourrure ___.",
            listOf("blanc", "blanche", "blanches"),
            "blanche",
            TRICK_ACCORD,
        ),
        q(
            "plu_17",
            GrammarCategory.PLURALS_AGREEMENT,
            "Accord adjectif",
            "Quelle ___ journée pour faire du vélo !",
            listOf("beau", "belle", "belles"),
            "belle",
            TRICK_ACCORD,
        ),
        q(
            "plu_18",
            GrammarCategory.PLURALS_AGREEMENT,
            "Accord adjectif",
            "Nous avons acheté des pommes ___.",
            listOf("vert", "verte", "vertes"),
            "vertes",
            TRICK_ACCORD,
        ),
        q(
            "plu_19",
            GrammarCategory.PLURALS_AGREEMENT,
            "Accord adjectif",
            "Cette maîtresse est très ___.",
            listOf("gentil", "gentille", "gentils"),
            "gentille",
            TRICK_ACCORD,
        ),
        q(
            "plu_20",
            GrammarCategory.PLURALS_AGREEMENT,
            "Accord adjectif",
            "Les grands arbres sont ___ en automne.",
            listOf("coloré", "colorée", "colorés"),
            "colorés",
            TRICK_ACCORD,
        ),
        q(
            "plu_21",
            GrammarCategory.PLURALS_AGREEMENT,
            "Accord adjectif",
            "Sara porte sa ___ robe bleue.",
            listOf("nouveau", "nouvelle", "nouvelles"),
            "nouvelle",
            TRICK_ACCORD,
        ),
        q(
            "plu_22",
            GrammarCategory.PLURALS_AGREEMENT,
            "Accord adjectif",
            "Mes deux cousins sont très ___.",
            listOf("grand", "grande", "grands"),
            "grands",
            TRICK_ACCORD,
        ),
        q(
            "plu_23",
            GrammarCategory.PLURALS_AGREEMENT,
            "Accord adjectif",
            "Ces histoires sont vraiment ___.",
            listOf("passionnant", "passionnante", "passionnantes"),
            "passionnantes",
            TRICK_ACCORD,
        ),
        q(
            "plu_24",
            GrammarCategory.PLURALS_AGREEMENT,
            "Accord adjectif",
            "Le lion a une ___ crinière dorée.",
            listOf("long", "longue", "longues"),
            "longue",
            TRICK_ACCORD,
        ),
    )

    fun questionsFor(category: GrammarCategory?): List<GrammarQuestion> = if (category == null) {
        allQuestions
    } else {
        allQuestions.filter { it.category == category }
    }

    /**
     * Selects up to [count] questions prioritizing due review cards first, then unseen cards,
     * then earliest-due cards so every practice round feels fresh and productive.
     */
    fun selectSession(
        category: GrammarCategory?,
        progressMap: Map<String, GrammarCardProgress>,
        todayEpochDay: Long,
        count: Int = DEFAULT_SESSION_SIZE,
        random: Random = Random.Default,
    ): List<GrammarQuestion> {
        val pool = questionsFor(category)
        if (pool.isEmpty() || count <= 0) return emptyList()

        val due = pool.filter { q ->
            val p = progressMap[q.id]
            p != null && (p.box == 0 || p.nextReviewEpochDay <= todayEpochDay)
        }.sortedBy { q -> progressMap[q.id]?.box ?: 0 }

        val unseen = pool.filter { q -> q.id !in progressMap }.shuffled(random)

        val scheduled = pool.filter { q ->
            val p = progressMap[q.id]
            p != null && p.box > 0 && p.nextReviewEpochDay > todayEpochDay
        }.sortedBy { q -> progressMap[q.id]?.nextReviewEpochDay ?: Long.MAX_VALUE }

        // Shuffle once when building the session. A retry uses the same card and button order.
        return (due + unseen + scheduled).take(count).map { question ->
            question.copy(options = question.options.shuffled(random))
        }
    }

    fun recordAnswer(
        current: GrammarCardProgress?,
        questionId: String,
        isCorrect: Boolean,
        todayEpochDay: Long,
    ): GrammarCardProgress {
        val prevBox = current?.box ?: 0
        val nextBox = if (isCorrect) (prevBox + 1).coerceAtMost(MAX_BOX) else 0
        val interval = LEITNER_INTERVALS_DAYS[nextBox]
        val nextStreak = if (isCorrect) (current?.correctStreak ?: 0) + 1 else 0
        return GrammarCardProgress(
            questionId = questionId,
            box = nextBox,
            nextReviewEpochDay = todayEpochDay + interval,
            correctStreak = nextStreak,
        )
    }

    fun countDueCards(
        progressMap: Map<String, GrammarCardProgress>,
        todayEpochDay: Long,
    ): Int = progressMap.values.count { it.box == 0 || it.nextReviewEpochDay <= todayEpochDay }

    fun countMastered(
        progressMap: Map<String, GrammarCardProgress>,
        category: GrammarCategory? = null,
    ): Int {
        val ids = questionsFor(category).mapTo(mutableSetOf()) { it.id }
        return progressMap.values.count { it.questionId in ids && it.box >= MASTERED_MIN_BOX }
    }

    private fun q(
        id: String,
        category: GrammarCategory,
        ruleTag: String,
        sentenceWithBlank: String,
        options: List<String>,
        correctAnswer: String,
        trick: TrickTriple,
    ) = GrammarQuestion(
        id = id,
        category = category,
        ruleTag = ruleTag,
        sentenceWithBlank = sentenceWithBlank,
        options = options,
        correctAnswer = correctAnswer,
        trickHintFr = trick.fr,
        trickHintEn = trick.en,
        trickHintDe = trick.de,
    )
}
