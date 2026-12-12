package com.studybuddy.core.ui.navigation

import androidx.lifecycle.Lifecycle
import androidx.navigation.NavController
import androidx.navigation.NavOptionsBuilder

/**
 * Navigates to [route] only if the current back-stack entry is in the [Lifecycle.State.RESUMED]
 * state. This is the canonical fix for the Compose Navigation "double-navigate" issue where
 * rapid taps, ripple/animation re-triggers, or recomposition during a transition cause the
 * source composable to invoke `navigate()` twice before the destination change completes,
 * pushing two entries onto the back stack and breaking the Back button.
 *
 * See: https://issuetracker.google.com/issues/289302623 and Ian Lake's "Don't navigate twice"
 * guidance for Jetpack Compose Navigation.
 */
fun NavController.navigateSafely(
    route: String,
    builder: NavOptionsBuilder.() -> Unit = {},
) {
    if (currentBackStackEntry?.lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) == true) {
        navigate(route, builder)
    }
}

/**
 * Safely pops the back stack; if there is nothing to pop (e.g. after switching top-level tabs),
 * returns cleanly to [StudyBuddyRoutes.HOME] instead of leaving the back button unresponsive.
 */
fun NavController.popBackStackOrHome() {
    if (!popBackStack()) {
        if (currentDestination?.route != StudyBuddyRoutes.HOME) {
            navigate(StudyBuddyRoutes.HOME) {
                popUpTo(graph.id) { inclusive = false }
                launchSingleTop = true
            }
        }
    }
}

/**
 * Navigates to a top-level destination using [StudyBuddyRoutes.HOME] as the anchor rather than
 * `graph.findStartDestination()`, which breaks when onboarding was the initial startDestination
 * and was popped off the back stack. Re-tapping the active destination pops nested screens back
 * to its root route.
 */
fun NavController.navigateTopLevelRoute(route: String) {
    val currentRoute = currentDestination?.route
    if (currentRoute == route) return

    // If we are inside a nested route under this same root, pop back to it if present
    if (popBackStack(route, inclusive = false)) {
        return
    }

    navigate(route) {
        popUpTo(StudyBuddyRoutes.HOME) {
            saveState = canRetainTab(currentRoute)
        }
        launchSingleTop = true
        restoreState = canRetainTab(route)
    }
}

// Parent screens must reauthenticate. Dictée and Tables restore their own per-child,
// same-day checkpoints, so restoring an entire tab could resurrect an old round.
internal fun canRetainTab(route: String?): Boolean = route != null &&
    route != StudyBuddyRoutes.SETTINGS && !isParentRoute(route) &&
    !route.startsWith("dictee/practice/") && !route.startsWith("dictee/challenge/") &&
    !route.startsWith("math/tables/drill/")

/** Only exercises without checkpoints need a warning that progress will be lost. */
private val ACTIVE_SESSION_PREFIXES = listOf(
    "math/play/",
    "reading/questions/",
    "conjugation/learn/",
    "conjugation/write/",
    "conjugation/speak/",
    "conjugation/battle/",
    "conjugation/boss/",
    "conjugation/drill/",
)

private val ACTIVE_SESSION_EXACT = setOf(
    StudyBuddyRoutes.MATH_CHALLENGE,
)

fun requiresSessionExitWarning(currentRoute: String?): Boolean {
    if (currentRoute == null) return false
    if (currentRoute in ACTIVE_SESSION_EXACT) return true
    return ACTIVE_SESSION_PREFIXES.any { currentRoute.startsWith(it) }
}
