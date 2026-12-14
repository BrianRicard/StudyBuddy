package com.studybuddy.app.navigation

import com.studybuddy.core.ui.adaptive.LayoutType
import com.studybuddy.core.ui.navigation.StudyBuddyRoutes
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class NavigationChromeTest {
    @Test
    fun `clubhouse uses full screens for every window width including settings and parent routes`() {
        val routes = NavDestination.entries.map { it.route } + listOf(
            null,
            StudyBuddyRoutes.ONBOARDING,
            StudyBuddyRoutes.PARENT_PLAN,
            StudyBuddyRoutes.BACKUP,
            StudyBuddyRoutes.TROPHY_ROOM,
            StudyBuddyRoutes.READING_DETAIL,
            StudyBuddyRoutes.MATH_TABLES_DRILL,
        )
        for (width in LayoutType.entries) {
            for (route in routes) {
                assertEquals(NavigationChrome.NONE, navigationChrome(true, width, route), "$width $route")
            }
        }
    }

    @Test
    fun `classic fallback keeps adaptive navigation and hides tabs during exercises`() {
        for (tab in PHONE_NAV_DESTINATIONS) {
            assertEquals(NavigationChrome.BOTTOM_BAR, navigationChrome(false, LayoutType.COMPACT, tab.route))
        }
        val drill = StudyBuddyRoutes.MATH_TABLES_DRILL
        assertEquals(NavigationChrome.NONE, navigationChrome(false, LayoutType.COMPACT, drill))
        assertEquals(NavigationChrome.RAIL, navigationChrome(false, LayoutType.MEDIUM, drill))
        assertEquals(NavigationChrome.DRAWER, navigationChrome(false, LayoutType.EXPANDED, drill))
    }
}
