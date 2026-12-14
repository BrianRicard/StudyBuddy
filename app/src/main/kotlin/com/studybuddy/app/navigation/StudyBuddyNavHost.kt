package com.studybuddy.app.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.studybuddy.core.domain.model.conjugation.ConjugationStep
import com.studybuddy.core.ui.animation.isReducedMotionEnabled
import com.studybuddy.core.ui.navigation.StudyBuddyRoutes
import com.studybuddy.core.ui.navigation.navigateSafely
import com.studybuddy.core.ui.navigation.navigateTopLevelRoute
import com.studybuddy.core.ui.navigation.popBackStackOrHome
import com.studybuddy.core.ui.navigation.rememberParentRouteGuard
import com.studybuddy.feature.avatar.AvatarClosetScreen
import com.studybuddy.feature.backup.BackupExportScreen
import com.studybuddy.feature.conjugation.atelier.AtelierScreen
import com.studybuddy.feature.conjugation.battle.BattleScreen
import com.studybuddy.feature.conjugation.boss.BossScreen
import com.studybuddy.feature.conjugation.drill.DrillScreen
import com.studybuddy.feature.conjugation.grammar.GrammarWorkshopScreen
import com.studybuddy.feature.conjugation.learn.LearnScreen
import com.studybuddy.feature.conjugation.path.ConjugationPathScreen
import com.studybuddy.feature.conjugation.speak.SpeakScreen
import com.studybuddy.feature.conjugation.write.WriteScreen
import com.studybuddy.feature.dictee.add.AddDicteeScreen
import com.studybuddy.feature.dictee.list.DicteeListScreen
import com.studybuddy.feature.dictee.practice.DicteePracticeScreen
import com.studybuddy.feature.home.HomeScreen
import com.studybuddy.feature.home.dailymix.DailyMixScreen
import com.studybuddy.feature.math.challenge.MathChallengeScreen
import com.studybuddy.feature.math.labs.ClockLabScreen
import com.studybuddy.feature.math.labs.FractionsLabScreen
import com.studybuddy.feature.math.labs.GeometryLabScreen
import com.studybuddy.feature.math.labs.MathLabsHubScreen
import com.studybuddy.feature.math.labs.MoneyLabScreen
import com.studybuddy.feature.math.labs.WordProblemsLabScreen
import com.studybuddy.feature.math.play.MathPlayScreen
import com.studybuddy.feature.math.results.MathResultsScreen
import com.studybuddy.feature.math.setup.MathSetupScreen
import com.studybuddy.feature.math.tables.TablesGardenScreen
import com.studybuddy.feature.math.tables.drill.TablesDrillScreen
import com.studybuddy.feature.onboarding.OnboardingScreen
import com.studybuddy.feature.poems.PoemDetailScreen
import com.studybuddy.feature.poems.PoemsScreen
import com.studybuddy.feature.poems.create.PoemCreateScreen
import com.studybuddy.feature.reading.detail.ReadingDetailScreen
import com.studybuddy.feature.reading.home.ReadingHomeScreen
import com.studybuddy.feature.reading.questions.QuestionsScreen
import com.studybuddy.feature.reading.results.ReadingResultsScreen
import com.studybuddy.feature.rewards.RewardsShopScreen
import com.studybuddy.feature.settings.SettingsScreen
import com.studybuddy.feature.settings.plan.ParentPlanScreen
import com.studybuddy.feature.stats.StatsScreen
import com.studybuddy.feature.stats.trophies.TrophyRoomScreen

private const val TRANSITION_DURATION = 300

@Composable
fun StudyBuddyNavHost(
    navController: NavHostController,
    startDestination: String,
    clubhouse: Boolean,
    onClubhouseChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val parentRoutes = rememberParentRouteGuard(navController)
    val showClubhouse by rememberUpdatedState(clubhouse)
    val changeClubhouse by rememberUpdatedState(onClubhouseChanged)
    val duration = if (isReducedMotionEnabled()) 0 else TRANSITION_DURATION
    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier,
        enterTransition = {
            slideIntoContainer(
                AnimatedContentTransitionScope.SlideDirection.Left,
                tween(duration),
            )
        },
        exitTransition = {
            slideOutOfContainer(
                AnimatedContentTransitionScope.SlideDirection.Left,
                tween(duration),
            )
        },
        popEnterTransition = {
            slideIntoContainer(
                AnimatedContentTransitionScope.SlideDirection.Right,
                tween(duration),
            )
        },
        popExitTransition = {
            slideOutOfContainer(
                AnimatedContentTransitionScope.SlideDirection.Right,
                tween(duration),
            )
        },
    ) {
        // Onboarding
        composable(
            route = StudyBuddyRoutes.ONBOARDING,
            enterTransition = { fadeIn(tween(duration)) },
            exitTransition = { fadeOut(tween(duration)) },
        ) {
            OnboardingScreen(
                onNavigateToHome = {
                    navController.navigateSafely(StudyBuddyRoutes.HOME) {
                        popUpTo(StudyBuddyRoutes.ONBOARDING) { inclusive = true }
                    }
                },
            )
        }

        // Home
        composable(
            route = StudyBuddyRoutes.HOME,
            enterTransition = { fadeIn(tween(duration)) },
            exitTransition = { fadeOut(tween(duration)) },
        ) {
            HomeScreen(
                clubhouse = showClubhouse,
                onClubhouseChanged = changeClubhouse,
                onNavigateToHomework = { route ->
                    navController.navigateSafely(route) { launchSingleTop = true }
                },
                onNavigateToDictee = {
                    navController.navigateSafely(StudyBuddyRoutes.DICTEE_LISTS) {
                        launchSingleTop = true
                    }
                },
                onNavigateToWordGarden = {
                    navController.navigateSafely(StudyBuddyRoutes.dicteeWordGarden()) {
                        launchSingleTop = true
                    }
                },
                onNavigateToMath = {
                    navController.navigateSafely(StudyBuddyRoutes.MATH_SETUP) {
                        launchSingleTop = true
                    }
                },
                onNavigateToTables = {
                    navController.navigateSafely(StudyBuddyRoutes.MATH_TABLES) {
                        launchSingleTop = true
                    }
                },
                onNavigateToMathLabs = {
                    navController.navigateSafely(StudyBuddyRoutes.MATH_LABS_HUB) {
                        launchSingleTop = true
                    }
                },
                onNavigateToMathChallenge = {
                    navController.navigateSafely(StudyBuddyRoutes.MATH_CHALLENGE) {
                        launchSingleTop = true
                    }
                },
                onNavigateToPoems = {
                    navController.navigateSafely(StudyBuddyRoutes.POEMS) {
                        launchSingleTop = true
                    }
                },
                onNavigateToReading = {
                    navController.navigateSafely(StudyBuddyRoutes.READING) {
                        launchSingleTop = true
                    }
                },
                onNavigateToConjugation = {
                    navController.navigateSafely(StudyBuddyRoutes.CONJUGATION) {
                        launchSingleTop = true
                    }
                },
                onNavigateToAtelier = {
                    navController.navigateSafely(StudyBuddyRoutes.CONJUGATION_ATELIER) {
                        launchSingleTop = true
                    }
                },
                onNavigateToGrammar = {
                    navController.navigateSafely(StudyBuddyRoutes.GRAMMAR_WORKSHOP) {
                        launchSingleTop = true
                    }
                },
                onNavigateToDailyMix = {
                    navController.navigateSafely(StudyBuddyRoutes.DAILY_MIX) {
                        launchSingleTop = true
                    }
                },
                onNavigateToTrophies = {
                    navController.navigateSafely(StudyBuddyRoutes.TROPHY_ROOM) {
                        launchSingleTop = true
                    }
                },
                onNavigateToAvatar = {
                    navController.navigateTopLevelRoute(StudyBuddyRoutes.AVATAR)
                },
                onNavigateToStats = {
                    navController.navigateTopLevelRoute(StudyBuddyRoutes.STATS)
                },
                onNavigateToRewards = {
                    navController.navigateTopLevelRoute(StudyBuddyRoutes.REWARDS)
                },
                onNavigateToSettings = {
                    navController.navigateTopLevelRoute(StudyBuddyRoutes.SETTINGS)
                },
            )
        }

        // Dictée flow
        composable(route = StudyBuddyRoutes.DICTEE_LISTS) {
            DicteeListScreen(
                onNavigateToPractice = { listId ->
                    navController.navigateSafely(StudyBuddyRoutes.dicteePractice(listId))
                },
                onNavigateToChallenge = { listIds ->
                    navController.navigateSafely(StudyBuddyRoutes.dicteeChallenge(listIds))
                },
                onNavigateToAdd = {
                    navController.navigateSafely(StudyBuddyRoutes.DICTEE_ADD)
                },
                onNavigateToEdit = { setId ->
                    navController.navigateSafely(StudyBuddyRoutes.dicteeEdit(setId))
                },
                onNavigateToVerbDrill = { route -> navController.navigateSafely(route) },
                onNavigateBack = { navController.popBackStack() },
            )
        }

        composable(route = StudyBuddyRoutes.DICTEE_ADD) {
            AddDicteeScreen(
                onNavigateBack = { navController.popBackStack() },
            )
        }

        composable(
            route = StudyBuddyRoutes.DICTEE_EDIT,
            arguments = listOf(navArgument("setId") { type = NavType.StringType }),
        ) {
            AddDicteeScreen(
                onNavigateBack = { navController.popBackStack() },
            )
        }

        composable(
            route = StudyBuddyRoutes.DICTEE_PRACTICE,
            arguments = listOf(navArgument("listId") { type = NavType.StringType }),
        ) {
            DicteePracticeScreen(
                onNavigateBack = { navController.popBackStack() },
            )
        }

        composable(
            route = StudyBuddyRoutes.DICTEE_CHALLENGE,
            arguments = listOf(navArgument("listIds") { type = NavType.StringType }),
        ) {
            DicteePracticeScreen(
                onNavigateBack = { navController.popBackStack() },
            )
        }

        // Math flow
        composable(route = StudyBuddyRoutes.MATH_SETUP) {
            MathSetupScreen(
                onNavigateBack = { navController.popBackStack() },
                onOpenFractionsLab = {
                    navController.navigateSafely(StudyBuddyRoutes.MATH_FRACTIONS_LAB)
                },
                onOpenClockLab = {
                    navController.navigateSafely(StudyBuddyRoutes.MATH_CLOCK_LAB)
                },
                onOpenMoneyLab = {
                    navController.navigateSafely(StudyBuddyRoutes.MATH_MONEY_LAB)
                },
                onOpenWordProblemsLab = {
                    navController.navigateSafely(StudyBuddyRoutes.MATH_WORD_PROBLEMS_LAB)
                },
                onOpenGeometryLab = {
                    navController.navigateSafely(StudyBuddyRoutes.MATH_GEOMETRY_LAB)
                },
                onStartGame = { setupState ->
                    val operatorsStr = setupState.selectedOperators
                        .joinToString(",") { it.name }
                    navController.navigateSafely(
                        StudyBuddyRoutes.mathPlay(
                            operators = operatorsStr,
                            rangeMin = setupState.numberRangeMin,
                            rangeMax = setupState.numberRangeMax,
                            timerSeconds = setupState.timerSeconds,
                            problemCount = setupState.problemCount,
                        ),
                    )
                },
            )
        }

        composable(route = StudyBuddyRoutes.MATH_LABS_HUB) {
            MathLabsHubScreen(
                onNavigateBack = { navController.popBackStack() },
                onOpenFractionsLab = {
                    navController.navigateSafely(StudyBuddyRoutes.MATH_FRACTIONS_LAB)
                },
                onOpenClockLab = {
                    navController.navigateSafely(StudyBuddyRoutes.MATH_CLOCK_LAB)
                },
                onOpenMoneyLab = {
                    navController.navigateSafely(StudyBuddyRoutes.MATH_MONEY_LAB)
                },
                onOpenWordProblemsLab = {
                    navController.navigateSafely(StudyBuddyRoutes.MATH_WORD_PROBLEMS_LAB)
                },
                onOpenGeometryLab = {
                    navController.navigateSafely(StudyBuddyRoutes.MATH_GEOMETRY_LAB)
                },
            )
        }

        composable(route = StudyBuddyRoutes.MATH_FRACTIONS_LAB) {
            FractionsLabScreen(onNavigateBack = { navController.popBackStack() })
        }

        composable(route = StudyBuddyRoutes.MATH_CLOCK_LAB) {
            ClockLabScreen(onNavigateBack = { navController.popBackStack() })
        }

        composable(route = StudyBuddyRoutes.MATH_MONEY_LAB) {
            MoneyLabScreen(onNavigateBack = { navController.popBackStack() })
        }

        composable(route = StudyBuddyRoutes.MATH_WORD_PROBLEMS_LAB) {
            WordProblemsLabScreen(onNavigateBack = { navController.popBackStack() })
        }

        composable(route = StudyBuddyRoutes.MATH_GEOMETRY_LAB) {
            GeometryLabScreen(onNavigateBack = { navController.popBackStack() })
        }

        composable(route = StudyBuddyRoutes.MATH_TABLES) {
            TablesGardenScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToDrill = { mode, table, style ->
                    navController.navigateSafely(
                        StudyBuddyRoutes.tablesDrill(mode = mode, table = table, style = style),
                    )
                },
            )
        }

        composable(
            route = StudyBuddyRoutes.MATH_TABLES_DRILL,
            arguments = listOf(
                navArgument("mode") { type = NavType.StringType },
                navArgument("table") {
                    type = NavType.StringType
                    nullable = true
                },
                navArgument("style") {
                    type = NavType.StringType
                    nullable = true
                },
            ),
        ) {
            TablesDrillScreen(onNavigateBack = { navController.popBackStack() })
        }

        composable(
            route = StudyBuddyRoutes.MATH_PLAY,
            arguments = listOf(
                navArgument("operators") { type = NavType.StringType },
                navArgument("rangeMin") { type = NavType.IntType },
                navArgument("rangeMax") { type = NavType.IntType },
                navArgument("timerSeconds") { type = NavType.IntType },
                navArgument("problemCount") { type = NavType.IntType },
            ),
        ) {
            MathPlayScreen(
                onGameComplete = { total, correct, streak, avgMs, score, ops, rMin, rMax ->
                    navController.navigateSafely(
                        StudyBuddyRoutes.mathResults(
                            totalProblems = total,
                            correctCount = correct,
                            bestStreak = streak,
                            avgResponseMs = avgMs,
                            sessionScore = score,
                            operators = ops,
                            rangeMin = rMin,
                            rangeMax = rMax,
                        ),
                    ) {
                        popUpTo(StudyBuddyRoutes.MATH_SETUP)
                    }
                },
                onQuit = { navController.popBackStackOrHome() },
            )
        }

        composable(
            route = StudyBuddyRoutes.MATH_RESULTS,
            arguments = listOf(
                navArgument("totalProblems") { type = NavType.IntType },
                navArgument("correctCount") { type = NavType.IntType },
                navArgument("bestStreak") { type = NavType.IntType },
                navArgument("avgResponseMs") { type = NavType.LongType },
                navArgument("sessionScore") { type = NavType.IntType },
                navArgument("operators") { type = NavType.StringType },
                navArgument("rangeMin") { type = NavType.IntType },
                navArgument("rangeMax") { type = NavType.IntType },
            ),
        ) {
            MathResultsScreen(
                onPlayAgain = {
                    navController.navigateSafely(StudyBuddyRoutes.MATH_SETUP) {
                        popUpTo(StudyBuddyRoutes.HOME)
                    }
                },
                onHome = {
                    navController.navigateSafely(StudyBuddyRoutes.HOME) {
                        popUpTo(StudyBuddyRoutes.HOME) { inclusive = false }
                        launchSingleTop = true
                    }
                },
            )
        }

        // Math Challenge
        composable(route = StudyBuddyRoutes.MATH_CHALLENGE) {
            MathChallengeScreen(
                onNavigateBack = { navController.popBackStackOrHome() },
                onNavigateHome = {
                    navController.navigateSafely(StudyBuddyRoutes.HOME) {
                        popUpTo(StudyBuddyRoutes.HOME) { inclusive = false }
                        launchSingleTop = true
                    }
                },
            )
        }

        // Avatar Closet
        composable(route = StudyBuddyRoutes.AVATAR) {
            AvatarClosetScreen(
                onNavigateBack = { navController.popBackStackOrHome() },
                onNavigateToShop = {
                    navController.navigateTopLevelRoute(StudyBuddyRoutes.REWARDS)
                },
            )
        }

        // Rewards Shop
        composable(route = StudyBuddyRoutes.REWARDS) {
            RewardsShopScreen(
                onNavigateBack = { navController.popBackStackOrHome() },
                onNavigateToAvatar = {
                    navController.navigateTopLevelRoute(StudyBuddyRoutes.AVATAR)
                },
            )
        }

        // Stats & Trophy Room
        composable(route = StudyBuddyRoutes.STATS) {
            StatsScreen(
                onNavigateBack = { navController.popBackStackOrHome() },
                onOpenTrophyRoom = {
                    navController.navigateSafely(StudyBuddyRoutes.TROPHY_ROOM) {
                        launchSingleTop = true
                    }
                },
            )
        }

        composable(route = StudyBuddyRoutes.TROPHY_ROOM) {
            TrophyRoomScreen(
                onNavigateBack = { navController.popBackStack() },
            )
        }

        composable(route = StudyBuddyRoutes.DAILY_MIX) {
            DailyMixScreen(
                onNavigateBack = { navController.popBackStack() },
            )
        }

        // Settings
        composable(route = StudyBuddyRoutes.SETTINGS) {
            SettingsScreen(
                onNavigateBack = { navController.popBackStackOrHome() },
                onNavigate = parentRoutes::navigateFromSettings,
                onAppReset = {
                    navController.navigateSafely(StudyBuddyRoutes.ONBOARDING) {
                        popUpTo(0) { inclusive = true }
                    }
                },
            )
        }

        composable(route = StudyBuddyRoutes.PARENT_PLAN) { entry ->
            parentRoutes.Protected(entry) {
                ParentPlanScreen(onNavigateBack = { navController.popBackStack() })
            }
        }

        // Poems
        composable(route = StudyBuddyRoutes.POEMS) {
            PoemsScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToDetail = { poemId ->
                    navController.navigateSafely(StudyBuddyRoutes.poemDetail(poemId))
                },
                onNavigateToCreate = {
                    navController.navigateSafely(StudyBuddyRoutes.POEM_CREATE)
                },
            )
        }

        composable(route = StudyBuddyRoutes.POEM_CREATE) {
            PoemCreateScreen(
                onNavigateBack = { navController.popBackStack() },
            )
        }

        composable(
            route = StudyBuddyRoutes.POEM_DETAIL,
            arguments = listOf(navArgument("poemId") { type = NavType.StringType }),
        ) {
            PoemDetailScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToSettings = {
                    navController.navigateSafely(StudyBuddyRoutes.SETTINGS)
                },
            )
        }

        // Reading Comprehension
        composable(route = StudyBuddyRoutes.READING) {
            ReadingHomeScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToPassage = { passageId ->
                    navController.navigateSafely(StudyBuddyRoutes.readingDetail(passageId))
                },
            )
        }

        composable(
            route = StudyBuddyRoutes.READING_DETAIL,
            arguments = listOf(navArgument("passageId") { type = NavType.StringType }),
        ) {
            ReadingDetailScreen(
                onNavigateBack = { navController.popBackStackOrHome() },
                onNavigateToQuestions = { passageId, readingTimeMs ->
                    navController.navigateSafely(
                        StudyBuddyRoutes.readingQuestions(passageId, readingTimeMs),
                    )
                },
                onNavigateToSettings = {
                    navController.navigateSafely(StudyBuddyRoutes.SETTINGS)
                },
            )
        }

        composable(
            route = StudyBuddyRoutes.READING_QUESTIONS,
            arguments = listOf(
                navArgument("passageId") { type = NavType.StringType },
                navArgument("readingTimeMs") { type = NavType.LongType },
            ),
        ) {
            QuestionsScreen(
                onNavigateBack = { navController.popBackStackOrHome() },
                onNavigateToResults = { passageId, score, total, readTime, qTime, firstTry, tier ->
                    navController.navigateSafely(
                        StudyBuddyRoutes.readingResults(
                            passageId,
                            score,
                            total,
                            readTime,
                            qTime,
                            firstTry,
                            tier,
                        ),
                    ) {
                        popUpTo(StudyBuddyRoutes.READING)
                    }
                },
            )
        }

        composable(
            route = StudyBuddyRoutes.READING_RESULTS,
            arguments = listOf(
                navArgument("passageId") { type = NavType.StringType },
                navArgument("score") { type = NavType.IntType },
                navArgument("totalQuestions") { type = NavType.IntType },
                navArgument("readingTimeMs") { type = NavType.LongType },
                navArgument("questionsTimeMs") { type = NavType.LongType },
                navArgument("allCorrectFirstTry") { type = NavType.BoolType },
                navArgument("tier") { type = NavType.IntType },
            ),
        ) {
            ReadingResultsScreen(
                onNavigateToPassage = { passageId ->
                    navController.navigateSafely(StudyBuddyRoutes.readingDetail(passageId)) {
                        popUpTo(StudyBuddyRoutes.READING)
                    }
                },
                onNavigateHome = {
                    navController.navigateSafely(StudyBuddyRoutes.HOME) {
                        popUpTo(StudyBuddyRoutes.HOME) { inclusive = false }
                        launchSingleTop = true
                    }
                },
            )
        }

        // Conjugation Quest
        composable(route = StudyBuddyRoutes.CONJUGATION) {
            ConjugationPathScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToStep = { stageId, step ->
                    val route = when (step) {
                        ConjugationStep.LEARN -> StudyBuddyRoutes.conjugationLearn(stageId)
                        ConjugationStep.WRITE -> StudyBuddyRoutes.conjugationWrite(stageId)
                        ConjugationStep.SPEAK -> StudyBuddyRoutes.conjugationSpeak(stageId)
                        ConjugationStep.BATTLE -> StudyBuddyRoutes.conjugationBattle(stageId)
                        ConjugationStep.BOSS -> StudyBuddyRoutes.conjugationBoss(stageId)
                    }
                    navController.navigateSafely(route)
                },
            )
        }

        composable(route = StudyBuddyRoutes.CONJUGATION_ATELIER) {
            AtelierScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToDrill = { mode, verbId, tense ->
                    navController.navigateSafely(
                        StudyBuddyRoutes.conjugationDrill(mode = mode, verbId = verbId, tense = tense),
                    )
                },
            )
        }

        composable(route = StudyBuddyRoutes.GRAMMAR_WORKSHOP) {
            GrammarWorkshopScreen(
                onNavigateBack = { navController.popBackStack() },
            )
        }

        composable(
            route = StudyBuddyRoutes.CONJUGATION_DRILL,
            arguments = listOf(
                navArgument("mode") { type = NavType.StringType },
                navArgument("verbId") {
                    type = NavType.StringType
                    nullable = true
                },
                navArgument("tense") {
                    type = NavType.StringType
                    nullable = true
                },
            ),
        ) {
            DrillScreen(onNavigateBack = { navController.popBackStack() })
        }

        composable(
            route = StudyBuddyRoutes.CONJUGATION_LEARN,
            arguments = listOf(navArgument("stageId") { type = NavType.StringType }),
        ) {
            LearnScreen(onNavigateBack = { navController.popBackStack() })
        }

        composable(
            route = StudyBuddyRoutes.CONJUGATION_WRITE,
            arguments = listOf(navArgument("stageId") { type = NavType.StringType }),
        ) {
            WriteScreen(onNavigateBack = { navController.popBackStack() })
        }

        composable(
            route = StudyBuddyRoutes.CONJUGATION_SPEAK,
            arguments = listOf(navArgument("stageId") { type = NavType.StringType }),
        ) {
            SpeakScreen(onNavigateBack = { navController.popBackStack() })
        }

        composable(
            route = StudyBuddyRoutes.CONJUGATION_BATTLE,
            arguments = listOf(navArgument("stageId") { type = NavType.StringType }),
        ) {
            BattleScreen(onNavigateBack = { navController.popBackStack() })
        }

        composable(
            route = StudyBuddyRoutes.CONJUGATION_BOSS,
            arguments = listOf(navArgument("stageId") { type = NavType.StringType }),
        ) {
            BossScreen(onNavigateBack = { navController.popBackStack() })
        }

        // Backup & Export
        composable(route = StudyBuddyRoutes.BACKUP) { entry ->
            parentRoutes.Protected(entry) {
                BackupExportScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onFilePickerLaunched = parentRoutes::filePickerLaunched,
                )
            }
        }
    }
}
