package com.studybuddy.core.ui.navigation

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class NavigationPolicyTest {
    private data class Entry(val route: String)

    @Test
    fun `a restored route cannot inherit permission even if all its arguments match`() {
        val original = Entry(StudyBuddyRoutes.PARENT_PLAN)
        val grant = ParentEntryGrant<Entry>()
        assertFalse(grant.allows(original))
        grant.grant(original)
        assertTrue(grant.allows(original))
        assertFalse(grant.allows(original.copy()))
        assertFalse(ParentEntryGrant<Entry>().allows(original))

        grant.onPause()
        assertFalse(grant.allows(original))
        grant.grant(original)
        grant.clear()
        assertFalse(grant.allows(original))
    }

    @Test
    fun `a backup picker permits a single pause and leaving the route cancels the exception`() {
        val backup = Entry(StudyBuddyRoutes.BACKUP)
        val grant = ParentEntryGrant<Entry>()
        grant.grant(backup)
        grant.filePickerLaunched()
        grant.onPause()
        assertTrue(grant.allows(backup))
        grant.onPause()
        assertFalse(grant.allows(backup))

        grant.grant(backup)
        grant.filePickerLaunched()
        grant.clear()
        grant.grant(backup)
        grant.onPause()
        assertFalse(grant.allows(backup))
    }

    @Test
    fun `settings and protected destinations cannot be restored as unlocked tabs`() {
        assertFalse(canRetainTab(StudyBuddyRoutes.SETTINGS))
        for (route in listOf(StudyBuddyRoutes.PARENT_PLAN, StudyBuddyRoutes.BACKUP)) {
            assertTrue(isParentRoute(route))
            assertFalse(canRetainTab(route))
        }
        assertFalse(isParentRoute(StudyBuddyRoutes.STATS))
        assertTrue(canRetainTab(StudyBuddyRoutes.STATS))
    }

    @Test
    fun `checkpointed sessions need neither an exit warning nor a stale tab copy`() {
        val resumable = listOf(
            StudyBuddyRoutes.DICTEE_PRACTICE,
            StudyBuddyRoutes.DICTEE_CHALLENGE,
            StudyBuddyRoutes.MATH_TABLES_DRILL,
            "dictee/practice/weekly",
            "dictee/challenge/one|two",
            "math/tables/drill/FOCUS?table=7",
        )
        for (route in resumable) {
            assertFalse(requiresSessionExitWarning(route), route)
            assertFalse(canRetainTab(route), route)
        }
        assertFalse(requiresSessionExitWarning(null))
        assertFalse(requiresSessionExitWarning(StudyBuddyRoutes.MATH_RESULTS))
        assertFalse(requiresSessionExitWarning(StudyBuddyRoutes.READING_RESULTS))
    }

    @Test
    fun `exercises without a checkpoint keep the exit confirmation`() {
        for (route in listOf(
            StudyBuddyRoutes.MATH_PLAY,
            StudyBuddyRoutes.MATH_CHALLENGE,
            StudyBuddyRoutes.READING_QUESTIONS,
            StudyBuddyRoutes.CONJUGATION_BATTLE,
            StudyBuddyRoutes.CONJUGATION_DRILL,
        )) {
            assertTrue(requiresSessionExitWarning(route), route)
        }
    }
}
