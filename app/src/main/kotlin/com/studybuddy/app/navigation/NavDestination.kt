package com.studybuddy.app.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Castle
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FaceRetouchingNatural
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Castle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.ui.graphics.vector.ImageVector
import com.studybuddy.core.ui.R as CoreUiR
import com.studybuddy.core.ui.navigation.StudyBuddyRoutes

/**
 * All top-level navigation destinations with cohesive rounded Material 3 iconography.
 * Phone uses 5 bottom-bar tabs (Home, Avatar, Shop, Stats, Settings);
 * tablet uses all learning + utility destinations.
 */
enum class NavDestination(
    val route: String,
    @StringRes val labelResId: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME(
        route = StudyBuddyRoutes.HOME,
        labelResId = CoreUiR.string.nav_home,
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home,
    ),
    POEMS(
        route = StudyBuddyRoutes.POEMS,
        labelResId = CoreUiR.string.nav_poems,
        selectedIcon = Icons.AutoMirrored.Rounded.MenuBook,
        unselectedIcon = Icons.AutoMirrored.Outlined.MenuBook,
    ),
    DICTEE(
        route = StudyBuddyRoutes.DICTEE_LISTS,
        labelResId = CoreUiR.string.nav_dictee,
        selectedIcon = Icons.Rounded.EditNote,
        unselectedIcon = Icons.Outlined.EditNote,
    ),
    CONJUGATION(
        route = StudyBuddyRoutes.CONJUGATION,
        labelResId = CoreUiR.string.nav_conjugation,
        selectedIcon = Icons.Rounded.Castle,
        unselectedIcon = Icons.Outlined.Castle,
    ),
    SPEED_MATH(
        route = StudyBuddyRoutes.MATH_SETUP,
        labelResId = CoreUiR.string.nav_speed_math,
        selectedIcon = Icons.Rounded.Calculate,
        unselectedIcon = Icons.Outlined.Calculate,
    ),
    READING(
        route = StudyBuddyRoutes.READING,
        labelResId = CoreUiR.string.nav_reading,
        selectedIcon = Icons.Rounded.AutoStories,
        unselectedIcon = Icons.Outlined.AutoStories,
    ),
    MATH_CHALLENGE(
        route = StudyBuddyRoutes.MATH_CHALLENGE,
        labelResId = CoreUiR.string.nav_challenge,
        selectedIcon = Icons.Rounded.Bolt,
        unselectedIcon = Icons.Outlined.Bolt,
    ),
    AVATAR(
        route = StudyBuddyRoutes.AVATAR,
        labelResId = CoreUiR.string.nav_avatar,
        selectedIcon = Icons.Rounded.FaceRetouchingNatural,
        unselectedIcon = Icons.Outlined.FaceRetouchingNatural,
    ),
    SHOP(
        route = StudyBuddyRoutes.REWARDS,
        labelResId = CoreUiR.string.nav_rewards,
        selectedIcon = Icons.Rounded.Storefront,
        unselectedIcon = Icons.Outlined.Storefront,
    ),
    STATS(
        route = StudyBuddyRoutes.STATS,
        labelResId = CoreUiR.string.nav_stats,
        selectedIcon = Icons.Rounded.BarChart,
        unselectedIcon = Icons.Outlined.BarChart,
    ),
    SETTINGS(
        route = StudyBuddyRoutes.SETTINGS,
        labelResId = CoreUiR.string.nav_settings,
        selectedIcon = Icons.Rounded.Settings,
        unselectedIcon = Icons.Outlined.Settings,
    ),
}

/** Subset shown in phone bottom bar (5 items per Material 3 guidelines). */
val PHONE_NAV_DESTINATIONS = listOf(
    NavDestination.HOME,
    NavDestination.AVATAR,
    NavDestination.SHOP,
    NavDestination.STATS,
    NavDestination.SETTINGS,
)

/** Full list shown in tablet rail / drawer. */
val TABLET_NAV_DESTINATIONS = NavDestination.entries.toList()

/** Learning section destinations (shown under "Learn" group in drawer). */
val LEARNING_DESTINATIONS = listOf(
    NavDestination.HOME,
    NavDestination.READING,
    NavDestination.DICTEE,
    NavDestination.POEMS,
    NavDestination.SPEED_MATH,
    NavDestination.CONJUGATION,
    NavDestination.MATH_CHALLENGE,
)

/** Utility destinations (shown under separate group in drawer). */
val UTILITY_DESTINATIONS = listOf(
    NavDestination.AVATAR,
    NavDestination.SHOP,
    NavDestination.STATS,
)

/** Routes on which the phone bottom nav is shown. */
val PHONE_NAV_ROUTES = PHONE_NAV_DESTINATIONS.map { it.route }.toSet()

/**
 * Resolves the active top-level destination from the current route.
 * Handles nested routes (e.g. "poems/detail/123" -> POEMS).
 */
fun resolveActiveDestination(currentRoute: String?): NavDestination? = when {
    currentRoute == null -> null
    currentRoute == StudyBuddyRoutes.HOME -> NavDestination.HOME
    currentRoute.startsWith("poems") -> NavDestination.POEMS
    currentRoute.startsWith("reading") -> NavDestination.READING
    currentRoute.startsWith("dictee") -> NavDestination.DICTEE
    currentRoute.startsWith("conjugation") -> NavDestination.CONJUGATION
    currentRoute == StudyBuddyRoutes.MATH_CHALLENGE -> NavDestination.MATH_CHALLENGE
    currentRoute.startsWith("math") -> NavDestination.SPEED_MATH
    currentRoute == StudyBuddyRoutes.AVATAR -> NavDestination.AVATAR
    currentRoute == StudyBuddyRoutes.REWARDS -> NavDestination.SHOP
    currentRoute == StudyBuddyRoutes.STATS -> NavDestination.STATS
    currentRoute == StudyBuddyRoutes.SETTINGS -> NavDestination.SETTINGS
    currentRoute == StudyBuddyRoutes.BACKUP -> NavDestination.SETTINGS
    currentRoute == StudyBuddyRoutes.PARENT_PLAN -> NavDestination.SETTINGS
    else -> null
}

/** Routes where the child is in an active practice session. */
private val ACTIVE_SESSION_PREFIXES = listOf(
    "dictee/practice/",
    "dictee/challenge/",
    "math/play/",
    "math/tables/drill/",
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

/** Returns true if the current route is an active practice/play session. */
fun isActiveSessionRoute(currentRoute: String?): Boolean {
    if (currentRoute == null) return false
    if (currentRoute in ACTIVE_SESSION_EXACT) return true
    return ACTIVE_SESSION_PREFIXES.any { currentRoute.startsWith(it) }
}
