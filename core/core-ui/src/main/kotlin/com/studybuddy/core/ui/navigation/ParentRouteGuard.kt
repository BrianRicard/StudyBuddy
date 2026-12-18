package com.studybuddy.core.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.referentialEqualityPolicy
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.yield

fun isParentRoute(route: String?): Boolean = route == StudyBuddyRoutes.PARENT_PLAN || route == StudyBuddyRoutes.BACKUP

/** An unlock belongs to one live destination. It is never serialized into the navigation stack. */
internal class ParentEntryGrant<T : Any> {
    private var entry by mutableStateOf<T?>(null, referentialEqualityPolicy())
    private var pickingFile = false

    fun grant(destination: T) {
        entry = destination
        pickingFile = false
    }

    fun allows(destination: T): Boolean = entry === destination

    fun filePickerLaunched() {
        pickingFile = true
    }

    fun onPause() {
        // Android pauses the host Activity when it shows OpenDocument or CreateDocument.
        if (!pickingFile) clear()
        pickingFile = false
    }

    fun clear() {
        entry = null
        pickingFile = false
    }
}

class ParentRouteGuard internal constructor(private val controller: NavController) {
    internal val access = ParentEntryGrant<NavBackStackEntry>()

    /** Only called from the Settings screen after the ViewModel has accepted the parent action. */
    fun navigateFromSettings(route: String) {
        val source = controller.currentBackStackEntry ?: return
        if (source.destination.route != StudyBuddyRoutes.SETTINGS) return
        controller.navigateSafely(route)
        val target = controller.currentBackStackEntry ?: return
        if (target !== source && isParentRoute(route) && target.destination.route == route) access.grant(target)
    }

    fun filePickerLaunched() {
        val current = controller.currentBackStackEntry ?: return
        if (current.destination.route == StudyBuddyRoutes.BACKUP && access.allows(current)) {
            access.filePickerLaunched()
        }
    }

    @Composable
    fun Protected(
        entry: NavBackStackEntry,
        content: @Composable () -> Unit,
    ) {
        if (access.allows(entry)) {
            content()
        } else {
            // Skip composing sensitive UI on restore. Wait for lifecycle dispatch to finish before popping.
            LaunchedEffect(entry) {
                entry.lifecycle.currentStateFlow.first { it == Lifecycle.State.RESUMED }
                yield()
                if (controller.currentBackStackEntry === entry && !access.allows(entry)) {
                    controller.popBackStackOrHome()
                }
            }
        }
    }
}

@Composable
fun rememberParentRouteGuard(controller: NavController): ParentRouteGuard {
    val guard = remember(controller) { ParentRouteGuard(controller) }
    // This observer belongs to the host Activity, not a single destination's transition.
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { guard.access.onPause() }
    DisposableEffect(controller) {
        val listener = NavController.OnDestinationChangedListener { _, _, _ -> guard.access.clear() }
        controller.addOnDestinationChangedListener(listener)
        onDispose {
            controller.removeOnDestinationChangedListener(listener)
            guard.access.clear()
        }
    }
    return guard
}
