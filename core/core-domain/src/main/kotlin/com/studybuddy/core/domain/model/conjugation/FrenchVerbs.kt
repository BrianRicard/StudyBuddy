package com.studybuddy.core.domain.model.conjugation

import com.studybuddy.core.domain.model.conjugation.ConjugationTense.CONDITIONNEL
import com.studybuddy.core.domain.model.conjugation.ConjugationTense.FUTUR
import com.studybuddy.core.domain.model.conjugation.ConjugationTense.IMPARFAIT
import com.studybuddy.core.domain.model.conjugation.ConjugationTense.PASSE_COMPOSE
import com.studybuddy.core.domain.model.conjugation.ConjugationTense.PRESENT

/**
 * Builds a person→form map from six space-separated forms in canonical order:
 * je, tu, il/elle, nous, vous, ils/elles.
 */
private fun conjugation(forms: String): Map<ConjugationPerson, String> {
    val parts = forms.split(' ')
    require(parts.size == 6) { "expected 6 forms, got ${parts.size}: \"$forms\"" }
    return ConjugationPerson.entries.zip(parts).toMap()
}

/**
 * Derives conditionnel présent from the futur simple je-form (removing -ai and
 * appending the universal -ais, -ais, -ait, -ions, -iez, -aient endings).
 */
private fun conditionnelFromFutur(futurForms: Map<ConjugationPerson, String>): Map<ConjugationPerson, String> {
    val stem = futurForms.getValue(ConjugationPerson.JE).removeSuffix("ai")
    return mapOf(
        ConjugationPerson.JE to "${stem}ais",
        ConjugationPerson.TU to "${stem}ais",
        ConjugationPerson.IL_ELLE to "${stem}ait",
        ConjugationPerson.NOUS to "${stem}ions",
        ConjugationPerson.VOUS to "${stem}iez",
        ConjugationPerson.ILS_ELLES to "${stem}aient",
    )
}

/**
 * Builds passé composé forms with auxiliary avoir + past participle.
 */
private fun passeComposeAvoir(participle: String): Map<ConjugationPerson, String> = mapOf(
    ConjugationPerson.JE to "ai $participle",
    ConjugationPerson.TU to "as $participle",
    ConjugationPerson.IL_ELLE to "a $participle",
    ConjugationPerson.NOUS to "avons $participle",
    ConjugationPerson.VOUS to "avez $participle",
    ConjugationPerson.ILS_ELLES to "ont $participle",
)

/**
 * Builds passé composé forms with auxiliary être + past participle (masculine plural -s
 * for nous, vous, ils/elles).
 */
private fun passeComposeEtre(participle: String): Map<ConjugationPerson, String> = mapOf(
    ConjugationPerson.JE to "suis $participle",
    ConjugationPerson.TU to "es $participle",
    ConjugationPerson.IL_ELLE to "est $participle",
    ConjugationPerson.NOUS to "sommes ${participle}s",
    ConjugationPerson.VOUS to "êtes ${participle}s",
    ConjugationPerson.ILS_ELLES to "sont ${participle}s",
)

private fun buildVerb(
    id: String,
    infinitive: String,
    group: VerbGroup,
    present: String,
    futur: String,
    imparfait: String,
    participle: String,
    usesEtreAuxiliary: Boolean = false,
    bossSentences: List<String> = emptyList(),
): ConjugationVerb {
    val futurMap = conjugation(futur)
    return ConjugationVerb(
        id = id,
        infinitive = infinitive,
        group = group,
        tenses = mapOf(
            PRESENT to conjugation(present),
            FUTUR to futurMap,
            IMPARFAIT to conjugation(imparfait),
            PASSE_COMPOSE to if (usesEtreAuxiliary) {
                passeComposeEtre(participle)
            } else {
                passeComposeAvoir(participle)
            },
            CONDITIONNEL to conditionnelFromFutur(futurMap),
        ),
        bossSentences = bossSentences,
        usesEtreAuxiliary = usesEtreAuxiliary,
    )
}

/**
 * Conjugation tables for the Verb Quest and the Atelier des Verbes.
 *
 * The verb content itself is French only (the app UI around it is localized).
 * Boss sentences are story-flavoured: the child is on a quest to bring back the
 * Grumpy King's smile across three chapters.
 */
object FrenchVerbs {

    val ETRE = buildVerb(
        id = "etre",
        infinitive = "être",
        group = VerbGroup.AUXILIAIRE,
        present = "suis es est sommes êtes sont",
        futur = "serai seras sera serons serez seront",
        imparfait = "étais étais était étions étiez étaient",
        participle = "été",
        bossSentences = listOf(
            "Je suis ton ami",
            "Nous sommes des héros",
            "Tu es vraiment super",
        ),
    )

    val AVOIR = buildVerb(
        id = "avoir",
        infinitive = "avoir",
        group = VerbGroup.AUXILIAIRE,
        present = "ai as a avons avez ont",
        futur = "aurai auras aura aurons aurez auront",
        imparfait = "avais avais avait avions aviez avaient",
        participle = "eu",
        bossSentences = listOf(
            "J'ai un grand sourire",
            "Nous avons du courage",
            "Ils ont des étoiles",
        ),
    )

    val AIMER = buildVerb(
        id = "aimer",
        infinitive = "aimer",
        group = VerbGroup.PREMIER_GROUPE,
        present = "aime aimes aime aimons aimez aiment",
        futur = "aimerai aimeras aimera aimerons aimerez aimeront",
        imparfait = "aimais aimais aimait aimions aimiez aimaient",
        participle = "aimé",
        bossSentences = listOf(
            "J'aime chanter avec toi",
            "Nous aimons les fleurs",
            "Vous aimez la musique",
        ),
    )

    val ALLER = buildVerb(
        id = "aller",
        infinitive = "aller",
        group = VerbGroup.TROISIEME_GROUPE,
        present = "vais vas va allons allez vont",
        futur = "irai iras ira irons irez iront",
        imparfait = "allais allais allait allions alliez allaient",
        participle = "allé",
        usesEtreAuxiliary = true,
        bossSentences = listOf(
            "Je vais au château",
            "Nous allons très vite",
            "Tu vas gagner",
        ),
    )

    val FAIRE = buildVerb(
        id = "faire",
        infinitive = "faire",
        group = VerbGroup.TROISIEME_GROUPE,
        present = "fais fais fait faisons faites font",
        futur = "ferai feras fera ferons ferez feront",
        imparfait = "faisais faisais faisait faisions faisiez faisaient",
        participle = "fait",
        bossSentences = listOf(
            "Je fais de la magie",
            "Nous faisons la fête",
            "Vous faites un gâteau",
        ),
    )

    val DIRE = buildVerb(
        id = "dire",
        infinitive = "dire",
        group = VerbGroup.TROISIEME_GROUPE,
        present = "dis dis dit disons dites disent",
        futur = "dirai diras dira dirons direz diront",
        imparfait = "disais disais disait disions disiez disaient",
        participle = "dit",
        bossSentences = listOf(
            "Je dis que tu es super",
            "Nous disons bonjour au roi",
            "Vous dites des mots magiques",
        ),
    )

    val CHANTER = buildVerb(
        id = "chanter",
        infinitive = "chanter",
        group = VerbGroup.PREMIER_GROUPE,
        present = "chante chantes chante chantons chantez chantent",
        futur = "chanterai chanteras chantera chanterons chanterez chanteront",
        imparfait = "chantais chantais chantait chantions chantiez chantaient",
        participle = "chanté",
    )

    val JOUER = buildVerb(
        id = "jouer",
        infinitive = "jouer",
        group = VerbGroup.PREMIER_GROUPE,
        present = "joue joues joue jouons jouez jouent",
        futur = "jouerai joueras jouera jouerons jouerez joueront",
        imparfait = "jouais jouais jouait jouions jouiez jouaient",
        participle = "joué",
    )

    val MANGER = buildVerb(
        id = "manger",
        infinitive = "manger",
        group = VerbGroup.PREMIER_GROUPE,
        present = "mange manges mange mangeons mangez mangent",
        futur = "mangerai mangeras mangera mangerons mangerez mangeront",
        imparfait = "mangeais mangeais mangeait mangions mangiez mangeaient",
        participle = "mangé",
    )

    val DONNER = buildVerb(
        id = "donner",
        infinitive = "donner",
        group = VerbGroup.PREMIER_GROUPE,
        present = "donne donnes donne donnons donnez donnent",
        futur = "donnerai donneras donnera donnerons donnerez donneront",
        imparfait = "donnais donnais donnait donnions donniez donnaient",
        participle = "donné",
    )

    val REGARDER = buildVerb(
        id = "regarder",
        infinitive = "regarder",
        group = VerbGroup.PREMIER_GROUPE,
        present = "regarde regardes regarde regardons regardez regardent",
        futur = "regarderai regarderas regardera regarderons regarderez regarderont",
        imparfait = "regardais regardais regardait regardions regardiez regardaient",
        participle = "regardé",
    )

    val ECOUTER = buildVerb(
        id = "ecouter",
        infinitive = "écouter",
        group = VerbGroup.PREMIER_GROUPE,
        present = "écoute écoutes écoute écoutons écoutez écoutent",
        futur = "écouterai écouteras écoutera écouterons écouterez écouteront",
        imparfait = "écoutais écoutais écoutait écoutions écoutiez écoutaient",
        participle = "écouté",
    )

    val FINIR = buildVerb(
        id = "finir",
        infinitive = "finir",
        group = VerbGroup.DEUXIEME_GROUPE,
        present = "finis finis finit finissons finissez finissent",
        futur = "finirai finiras finira finirons finirez finiront",
        imparfait = "finissais finissais finissait finissions finissiez finissaient",
        participle = "fini",
        bossSentences = listOf(
            "Je finis mon dessin",
            "Nous finissons le défi",
            "Vous finissez très vite",
        ),
    )

    val CHOISIR = buildVerb(
        id = "choisir",
        infinitive = "choisir",
        group = VerbGroup.DEUXIEME_GROUPE,
        present = "choisis choisis choisit choisissons choisissez choisissent",
        futur = "choisirai choisiras choisira choisirons choisirez choisiront",
        imparfait = "choisissais choisissais choisissait choisissions choisissiez choisissaient",
        participle = "choisi",
    )

    val GRANDIR = buildVerb(
        id = "grandir",
        infinitive = "grandir",
        group = VerbGroup.DEUXIEME_GROUPE,
        present = "grandis grandis grandit grandissons grandissez grandissent",
        futur = "grandirai grandiras grandira grandirons grandirez grandiront",
        imparfait = "grandissais grandissais grandissait grandissions grandissiez grandissaient",
        participle = "grandi",
    )

    val VENIR = buildVerb(
        id = "venir",
        infinitive = "venir",
        group = VerbGroup.TROISIEME_GROUPE,
        present = "viens viens vient venons venez viennent",
        futur = "viendrai viendras viendra viendrons viendrez viendront",
        imparfait = "venais venais venait venions veniez venaient",
        participle = "venu",
        usesEtreAuxiliary = true,
    )

    val PRENDRE = buildVerb(
        id = "prendre",
        infinitive = "prendre",
        group = VerbGroup.TROISIEME_GROUPE,
        present = "prends prends prend prenons prenez prennent",
        futur = "prendrai prendras prendra prendrons prendrez prendront",
        imparfait = "prenais prenais prenait prenions preniez prenaient",
        participle = "pris",
        bossSentences = listOf(
            "Je prends la clé dorée",
            "Nous prenons le sentier",
            "Ils prennent des pommes",
        ),
    )

    val VOIR = buildVerb(
        id = "voir",
        infinitive = "voir",
        group = VerbGroup.TROISIEME_GROUPE,
        present = "vois vois voit voyons voyez voient",
        futur = "verrai verras verra verrons verrez verront",
        imparfait = "voyais voyais voyait voyions voyiez voyaient",
        participle = "vu",
    )

    val VOULOIR = buildVerb(
        id = "vouloir",
        infinitive = "vouloir",
        group = VerbGroup.TROISIEME_GROUPE,
        present = "veux veux veut voulons voulez veulent",
        futur = "voudrai voudras voudra voudrons voudrez voudront",
        imparfait = "voulais voulais voulait voulions vouliez voulaient",
        participle = "voulu",
        bossSentences = listOf(
            "Je veux sauver le royaume",
            "Nous voulons danser ensemble",
            "Vous voulez une victoire",
        ),
    )

    val POUVOIR = buildVerb(
        id = "pouvoir",
        infinitive = "pouvoir",
        group = VerbGroup.TROISIEME_GROUPE,
        present = "peux peux peut pouvons pouvez peuvent",
        futur = "pourrai pourras pourra pourrons pourrez pourront",
        imparfait = "pouvais pouvais pouvait pouvions pouviez pouvaient",
        participle = "pu",
        bossSentences = listOf(
            "Je peux grimper la tour",
            "Nous pouvons réussir ensemble",
            "Tu peux tout apprendre",
        ),
    )

    val SAVOIR = buildVerb(
        id = "savoir",
        infinitive = "savoir",
        group = VerbGroup.TROISIEME_GROUPE,
        present = "sais sais sait savons savez savent",
        futur = "saurai sauras saura saurons saurez sauront",
        imparfait = "savais savais savait savions saviez savaient",
        participle = "su",
    )

    val DEVOIR = buildVerb(
        id = "devoir",
        infinitive = "devoir",
        group = VerbGroup.TROISIEME_GROUPE,
        present = "dois dois doit devons devez doivent",
        futur = "devrai devras devra devrons devrez devront",
        imparfait = "devais devais devait devions deviez devaient",
        participle = "dû",
    )

    val PARTIR = buildVerb(
        id = "partir",
        infinitive = "partir",
        group = VerbGroup.TROISIEME_GROUPE,
        present = "pars pars part partons partez partent",
        futur = "partirai partiras partira partirons partirez partiront",
        imparfait = "partais partais partait partions partiez partaient",
        participle = "parti",
        usesEtreAuxiliary = true,
    )

    val METTRE = buildVerb(
        id = "mettre",
        infinitive = "mettre",
        group = VerbGroup.TROISIEME_GROUPE,
        present = "mets mets met mettons mettez mettent",
        futur = "mettrai mettras mettra mettrons mettrez mettront",
        imparfait = "mettais mettais mettait mettions mettiez mettaient",
        participle = "mis",
    )

    val DORMIR = buildVerb(
        id = "dormir",
        infinitive = "dormir",
        group = VerbGroup.TROISIEME_GROUPE,
        present = "dors dors dort dormons dormez dorment",
        futur = "dormirai dormiras dormira dormirons dormirez dormiront",
        imparfait = "dormais dormais dormait dormions dormiez dormaient",
        participle = "dormi",
    )

    val LIRE = buildVerb(
        id = "lire",
        infinitive = "lire",
        group = VerbGroup.TROISIEME_GROUPE,
        present = "lis lis lit lisons lisez lisent",
        futur = "lirai liras lira lirons lirez liront",
        imparfait = "lisais lisais lisait lisions lisiez lisaient",
        participle = "lu",
    )

    val ECRIRE = buildVerb(
        id = "ecrire",
        infinitive = "écrire",
        group = VerbGroup.TROISIEME_GROUPE,
        present = "écris écris écrit écrivons écrivez écrivent",
        futur = "écrirai écriras écrira écrirons écrirez écriront",
        imparfait = "écrivais écrivais écrivait écrivions écriviez écrivaient",
        participle = "écrit",
    )

    val BOIRE = buildVerb(
        id = "boire",
        infinitive = "boire",
        group = VerbGroup.TROISIEME_GROUPE,
        present = "bois bois boit buvons buvez boivent",
        futur = "boirai boiras boira boirons boirez boiront",
        imparfait = "buvais buvais buvait buvions buviez buvaient",
        participle = "bu",
    )

    /** The original six Chapter 1 Verb Quest verbs in teaching order. */
    val questVerbs: List<ConjugationVerb> = listOf(ETRE, AVOIR, AIMER, ALLER, FAIRE, DIRE)

    /** Every verb available in the Atelier, ordered by group then difficulty. */
    val all: List<ConjugationVerb> = listOf(
        ETRE, AVOIR,
        AIMER, CHANTER, JOUER, MANGER, DONNER, REGARDER, ECOUTER,
        FINIR, CHOISIR, GRANDIR,
        ALLER, FAIRE, DIRE, VENIR, PRENDRE, VOIR, VOULOIR, POUVOIR,
        SAVOIR, DEVOIR, PARTIR, METTRE, DORMIR, LIRE, ECRIRE, BOIRE,
    )

    private val byId = all.associateBy { it.id }

    fun byId(id: String): ConjugationVerb? = byId[id]
}
