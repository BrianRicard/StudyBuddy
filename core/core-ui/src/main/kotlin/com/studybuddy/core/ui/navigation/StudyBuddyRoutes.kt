package com.studybuddy.core.ui.navigation

/**
 * Navigation routes for the StudyBuddy app.
 * The actual NavHost composable is wired up in the app module (Phase 6).
 */
object StudyBuddyRoutes {
    const val HOME = "home"
    const val DAILY_MIX = "home/daily-mix"
    const val TROPHY_ROOM = "stats/trophies"
    const val DICTEE_LISTS = "dictee/lists"
    const val DICTEE_PRACTICE = "dictee/practice/{listId}"

    // listIds = pipe-separated UUIDs, e.g. "uuid1|uuid2|uuid3"
    const val DICTEE_CHALLENGE = "dictee/challenge/{listIds}"
    const val MATH_SETUP = "math/setup"
    const val MATH_PLAY =
        "math/play/{operators}/{rangeMin}/{rangeMax}/{timerSeconds}/{problemCount}"
    const val MATH_RESULTS =
        "math/results/{totalProblems}/{correctCount}/{bestStreak}/{avgResponseMs}" +
            "/{sessionScore}/{operators}/{rangeMin}/{rangeMax}"
    const val AVATAR = "avatar"
    const val REWARDS = "rewards"
    const val STATS = "stats"
    const val SETTINGS = "settings"
    const val BACKUP = "backup"
    const val PARENT_PLAN = "parent/plan"
    const val POEMS = "poems"
    const val POEM_DETAIL = "poems/detail/{poemId}"
    const val POEM_CREATE = "poems/create"
    const val MATH_CHALLENGE = "math/challenge"
    const val MATH_TABLES = "math/tables"
    const val MATH_TABLES_DRILL = "math/tables/drill/{mode}?table={table}&style={style}"
    const val MATH_LABS_HUB = "math/labs"
    const val MATH_FRACTIONS_LAB = "math/lab/fractions"
    const val MATH_CLOCK_LAB = "math/lab/clock"
    const val MATH_MONEY_LAB = "math/lab/money"
    const val MATH_WORD_PROBLEMS_LAB = "math/lab/word-problems"
    const val MATH_GEOMETRY_LAB = "math/lab/geometry"
    const val DICTEE_ADD = "dictee/add"
    const val DICTEE_EDIT = "dictee/edit/{setId}"
    const val READING = "reading"
    const val CONJUGATION = "conjugation"
    const val CONJUGATION_LEARN = "conjugation/learn/{stageId}"
    const val CONJUGATION_WRITE = "conjugation/write/{stageId}"
    const val CONJUGATION_SPEAK = "conjugation/speak/{stageId}"
    const val CONJUGATION_BATTLE = "conjugation/battle/{stageId}"
    const val CONJUGATION_BOSS = "conjugation/boss/{stageId}"
    const val CONJUGATION_ATELIER = "conjugation/atelier"
    const val CONJUGATION_DRILL = "conjugation/drill/{mode}?verbId={verbId}&tense={tense}"
    const val GRAMMAR_WORKSHOP = "conjugation/grammar"
    const val READING_DETAIL = "reading/detail/{passageId}"
    const val READING_QUESTIONS =
        "reading/questions/{passageId}/{readingTimeMs}"
    const val READING_RESULTS =
        "reading/results/{passageId}/{score}/{totalQuestions}/{readingTimeMs}" +
            "/{questionsTimeMs}/{allCorrectFirstTry}/{tier}"

    fun poemDetail(poemId: String) = "poems/detail/$poemId"
    fun dicteeEdit(setId: String) = "dictee/edit/$setId"
    const val ONBOARDING = "onboarding"

    fun readingDetail(passageId: String) = "reading/detail/$passageId"

    fun conjugationLearn(stageId: String) = "conjugation/learn/$stageId"
    fun conjugationWrite(stageId: String) = "conjugation/write/$stageId"
    fun conjugationSpeak(stageId: String) = "conjugation/speak/$stageId"
    fun conjugationBattle(stageId: String) = "conjugation/battle/$stageId"
    fun conjugationBoss(stageId: String) = "conjugation/boss/$stageId"

    fun tablesDrill(
        mode: String,
        table: Int? = null,
        style: String? = null,
    ) = buildString {
        append("math/tables/drill/$mode")
        val params = listOfNotNull(
            table?.let { "table=$it" },
            style?.let { "style=$it" },
        )
        if (params.isNotEmpty()) append("?${params.joinToString("&")}")
    }

    fun conjugationDrill(
        mode: String,
        verbId: String? = null,
        tense: String? = null,
    ) = buildString {
        append("conjugation/drill/$mode")
        val params = listOfNotNull(
            verbId?.let { "verbId=$it" },
            tense?.let { "tense=$it" },
        )
        if (params.isNotEmpty()) append("?${params.joinToString("&")}")
    }
    fun readingQuestions(
        passageId: String,
        readingTimeMs: Long,
    ) = "reading/questions/$passageId/$readingTimeMs"

    fun readingResults(
        passageId: String,
        score: Int,
        totalQuestions: Int,
        readingTimeMs: Long,
        questionsTimeMs: Long,
        allCorrectFirstTry: Boolean,
        tier: Int,
    ) = "reading/results/$passageId/$score/$totalQuestions/$readingTimeMs" +
        "/$questionsTimeMs/$allCorrectFirstTry/$tier"

    const val DICTEE_WORD_GARDEN_ID = "__word_garden__"

    fun dicteePractice(listId: String) = "dictee/practice/$listId"
    fun dicteeWordGarden() = dicteePractice(DICTEE_WORD_GARDEN_ID)
    fun dicteeChallenge(listIds: List<String>) = "dictee/challenge/${listIds.joinToString("|")}"

    fun mathPlay(
        operators: String,
        rangeMin: Int,
        rangeMax: Int,
        timerSeconds: Int,
        problemCount: Int,
    ) = "math/play/$operators/$rangeMin/$rangeMax/$timerSeconds/$problemCount"

    fun mathResults(
        totalProblems: Int,
        correctCount: Int,
        bestStreak: Int,
        avgResponseMs: Long,
        sessionScore: Int,
        operators: String,
        rangeMin: Int,
        rangeMax: Int,
    ) = "math/results/$totalProblems/$correctCount/$bestStreak/$avgResponseMs" +
        "/$sessionScore/$operators/$rangeMin/$rangeMax"
}
