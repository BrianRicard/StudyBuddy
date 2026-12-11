package com.studybuddy.core.domain.model.conjugation

/**
 * The activities inside a stage, in the order the child plays them.
 */
enum class ConjugationStep {
    LEARN,
    WRITE,
    SPEAK,
    BATTLE,
    BOSS,
}

/**
 * Progressive worlds on the Verb Quest map.
 *
 * Each chapter starts with its first stage unlocked so advanced learners can jump
 * straight into Explorer (irregulars & imparfait) or Champion (futur, passé composé,
 * conditionnel) while beginners follow Chapter 1 step by step.
 */
enum class QuestChapter(val number: Int) {
    CHAPTER_1_PRESENT(1),
    CHAPTER_2_EXPLORER(2),
    CHAPTER_3_CHAMPION(3),
}

/**
 * One stop on the Verb Quest path.
 *
 * Story text (titles, narration) lives in string resources keyed by [order];
 * the domain model carries game logic, target [tense], [chapter], boss rap lines,
 * and sentence-in-context templates for fill-in-the-blank battle rounds.
 *
 * @property id Stable persistence key; Chapter 1 stages keep their original verb ids.
 * @property friendCharacterId Creature the child cheers up in the battle step.
 * @property bossCharacterId Creature that challenges the child in the boss step.
 * @property tense Target tense taught and drilled across all 5 steps of this stage.
 * @property chapter World chapter grouping this stage on the quest map.
 * @property bossSentences Story sentences rebuilt during Phase 2 of the boss step.
 * @property contextSuffix Optional French sentence ending for context fill-in-the-blank
 * rounds (e.g. "au château" -> "Demain, nous ___ au château.").
 * @property timeCue Optional French temporal cue shown before the pronoun (e.g. "Hier,").
 */
data class ConjugationStage(
    val order: Int,
    val verb: ConjugationVerb,
    val friendCharacterId: String,
    val bossCharacterId: String,
    val id: String = verb.id,
    val tense: ConjugationTense = ConjugationTense.PRESENT,
    val chapter: QuestChapter = QuestChapter.CHAPTER_1_PRESENT,
    val bossSentences: List<String> = verb.bossSentences,
    val timeCue: String? = null,
    val contextSuffix: String? = null,
) {
    /** Builds a French context sentence with a blank for the conjugated form. */
    fun buildContextSentence(person: ConjugationPerson): String? {
        val suffix = contextSuffix ?: return null
        val display = verb.display(tense, person)
        val pronoun = if (display.startsWith("j'")) "j'" else person.pronoun
        val subjectSlot = if (pronoun.endsWith("'")) "${pronoun}___" else "$pronoun ___"
        return if (timeCue != null) {
            "$timeCue $subjectSlot $suffix."
        } else {
            val capitalized = subjectSlot.replaceFirstChar { it.uppercase() }
            "$capitalized $suffix."
        }
    }
}

object ConjugationStages {

    val all: List<ConjugationStage> = listOf(
        // Chapter 1: Kingdom of Present (Apprentice — original 6 stage ids preserved)
        ConjugationStage(
            order = 1,
            verb = FrenchVerbs.ETRE,
            friendCharacterId = "bunny",
            bossCharacterId = "frog",
            chapter = QuestChapter.CHAPTER_1_PRESENT,
            timeCue = "Aujourd'hui,",
            contextSuffix = "très content",
        ),
        ConjugationStage(
            order = 2,
            verb = FrenchVerbs.AVOIR,
            friendCharacterId = "squirrel",
            bossCharacterId = "owl",
            chapter = QuestChapter.CHAPTER_1_PRESENT,
            timeCue = "Maintenant,",
            contextSuffix = "un grand sourire",
        ),
        ConjugationStage(
            order = 3,
            verb = FrenchVerbs.AIMER,
            friendCharacterId = "cat",
            bossCharacterId = "snail",
            chapter = QuestChapter.CHAPTER_1_PRESENT,
            contextSuffix = "les belles histoires",
        ),
        ConjugationStage(
            order = 4,
            verb = FrenchVerbs.ALLER,
            friendCharacterId = "dog",
            bossCharacterId = "shark",
            chapter = QuestChapter.CHAPTER_1_PRESENT,
            timeCue = "Aujourd'hui,",
            contextSuffix = "au château",
        ),
        ConjugationStage(
            order = 5,
            verb = FrenchVerbs.FAIRE,
            friendCharacterId = "panda",
            bossCharacterId = "dragon",
            chapter = QuestChapter.CHAPTER_1_PRESENT,
            contextSuffix = "de la magie",
        ),
        // Friend is deliberately NOT the ladybug: the battle's gift is a ladybug.
        ConjugationStage(
            order = 6,
            verb = FrenchVerbs.DIRE,
            friendCharacterId = "bear",
            bossCharacterId = "lion",
            chapter = QuestChapter.CHAPTER_1_PRESENT,
            contextSuffix = "des mots magiques",
        ),

        // Chapter 2: Forest of Irregulars (Explorer — 2nd/3rd group & Imparfait)
        ConjugationStage(
            order = 7,
            verb = FrenchVerbs.FINIR,
            friendCharacterId = "fox",
            bossCharacterId = "blue_monster",
            id = "finir",
            tense = ConjugationTense.PRESENT,
            chapter = QuestChapter.CHAPTER_2_EXPLORER,
            bossSentences = FrenchVerbs.FINIR.bossSentences,
            timeCue = "Aujourd'hui,",
            contextSuffix = "le grand défi",
        ),
        ConjugationStage(
            order = 8,
            verb = FrenchVerbs.PRENDRE,
            friendCharacterId = "otter",
            bossCharacterId = "bear",
            id = "prendre",
            tense = ConjugationTense.PRESENT,
            chapter = QuestChapter.CHAPTER_2_EXPLORER,
            bossSentences = FrenchVerbs.PRENDRE.bossSentences,
            contextSuffix = "la clé dorée",
        ),
        ConjugationStage(
            order = 9,
            verb = FrenchVerbs.POUVOIR,
            friendCharacterId = "butterfly",
            bossCharacterId = "owl",
            id = "pouvoir",
            tense = ConjugationTense.PRESENT,
            chapter = QuestChapter.CHAPTER_2_EXPLORER,
            bossSentences = FrenchVerbs.POUVOIR.bossSentences,
            contextSuffix = "ouvrir le portail",
        ),
        ConjugationStage(
            order = 10,
            verb = FrenchVerbs.VOULOIR,
            friendCharacterId = "koala",
            bossCharacterId = "dragon",
            id = "vouloir",
            tense = ConjugationTense.PRESENT,
            chapter = QuestChapter.CHAPTER_2_EXPLORER,
            bossSentences = FrenchVerbs.VOULOIR.bossSentences,
            contextSuffix = "sauver le royaume",
        ),
        ConjugationStage(
            order = 11,
            verb = FrenchVerbs.ETRE,
            friendCharacterId = "moose",
            bossCharacterId = "shark",
            id = "etre_imparfait",
            tense = ConjugationTense.IMPARFAIT,
            chapter = QuestChapter.CHAPTER_2_EXPLORER,
            bossSentences = listOf(
                "J'étais dans la forêt",
                "Nous étions des explorateurs",
                "Tu étais très courageux",
            ),
            timeCue = "Autrefois,",
            contextSuffix = "dans la forêt magique",
        ),
        ConjugationStage(
            order = 12,
            verb = FrenchVerbs.AVOIR,
            friendCharacterId = "hedgehog",
            bossCharacterId = "lion",
            id = "avoir_imparfait",
            tense = ConjugationTense.IMPARFAIT,
            chapter = QuestChapter.CHAPTER_2_EXPLORER,
            bossSentences = listOf(
                "J'avais une carte secrète",
                "Nous avions un trésor",
                "Vous aviez une lanterne",
            ),
            timeCue = "Autrefois,",
            contextSuffix = "une carte secrète",
        ),

        // Chapter 3: Citadel of Time (Champion — Futur, Passé Composé & Conditionnel)
        ConjugationStage(
            order = 13,
            verb = FrenchVerbs.ALLER,
            friendCharacterId = "unicorn",
            bossCharacterId = "dragon",
            id = "aller_futur",
            tense = ConjugationTense.FUTUR,
            chapter = QuestChapter.CHAPTER_3_CHAMPION,
            bossSentences = listOf(
                "J'irai vers les étoiles",
                "Nous irons au sommet",
                "Tu iras très loin",
            ),
            timeCue = "Demain,",
            contextSuffix = "vers les étoiles",
        ),
        ConjugationStage(
            order = 14,
            verb = FrenchVerbs.FAIRE,
            friendCharacterId = "cat",
            bossCharacterId = "octopus",
            id = "faire_futur",
            tense = ConjugationTense.FUTUR,
            chapter = QuestChapter.CHAPTER_3_CHAMPION,
            bossSentences = listOf(
                "Je ferai un beau voyage",
                "Nous ferons la grande fête",
                "Vous ferez des merveilles",
            ),
            timeCue = "Demain,",
            contextSuffix = "un beau voyage",
        ),
        ConjugationStage(
            order = 15,
            verb = FrenchVerbs.AIMER,
            friendCharacterId = "bunny",
            bossCharacterId = "owl",
            id = "aimer_passe_compose",
            tense = ConjugationTense.PASSE_COMPOSE,
            chapter = QuestChapter.CHAPTER_3_CHAMPION,
            bossSentences = listOf(
                "J'ai aimé cette aventure",
                "Nous avons aimé le spectacle",
                "Tu as aimé la chanson",
            ),
            timeCue = "Hier,",
            contextSuffix = "cette belle aventure",
        ),
        ConjugationStage(
            order = 16,
            verb = FrenchVerbs.ALLER,
            friendCharacterId = "fox",
            bossCharacterId = "shark",
            id = "aller_passe_compose",
            tense = ConjugationTense.PASSE_COMPOSE,
            chapter = QuestChapter.CHAPTER_3_CHAMPION,
            bossSentences = listOf(
                "Je suis allé au château",
                "Nous sommes allés au parc",
                "Tu es allé à l'école",
            ),
            timeCue = "Hier,",
            contextSuffix = "au grand château",
        ),
        ConjugationStage(
            order = 17,
            verb = FrenchVerbs.PRENDRE,
            friendCharacterId = "panda",
            bossCharacterId = "lion",
            id = "prendre_passe_compose",
            tense = ConjugationTense.PASSE_COMPOSE,
            chapter = QuestChapter.CHAPTER_3_CHAMPION,
            bossSentences = listOf(
                "J'ai pris la couronne",
                "Nous avons pris le train",
                "Vous avez pris les clés",
            ),
            timeCue = "Hier,",
            contextSuffix = "la couronne magique",
        ),
        ConjugationStage(
            order = 18,
            verb = FrenchVerbs.VOULOIR,
            friendCharacterId = "unicorn",
            bossCharacterId = "dragon",
            id = "vouloir_conditionnel",
            tense = ConjugationTense.CONDITIONNEL,
            chapter = QuestChapter.CHAPTER_3_CHAMPION,
            bossSentences = listOf(
                "Je voudrais un grand château",
                "Nous voudrions voler haut",
                "Vous voudriez voir le roi",
            ),
            timeCue = "Si possible,",
            contextSuffix = "visiter la citadelle",
        ),
    )

    fun byId(stageId: String): ConjugationStage? = all.firstOrNull { it.id == stageId }

    fun inChapter(chapter: QuestChapter): List<ConjugationStage> = all.filter { it.chapter == chapter }
}
