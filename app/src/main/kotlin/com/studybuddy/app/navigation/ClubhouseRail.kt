package com.studybuddy.app.navigation

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.studybuddy.app.R
import com.studybuddy.core.ui.theme.SubjectArcade
import com.studybuddy.core.ui.theme.SubjectDictee
import com.studybuddy.core.ui.theme.SubjectMath
import com.studybuddy.core.ui.theme.SubjectPoems
import com.studybuddy.core.ui.theme.SubjectReading
import com.studybuddy.core.ui.theme.SubjectVerbs
import com.studybuddy.core.ui.theme.subjectPalette

/**
 * Keep the return to the room pinned while subjects scroll on short tablets.
 * Navigation goes through the existing session-exit confirmation.
 */
@Composable
internal fun ClubhouseRail(
    active: NavDestination?,
    onNavigate: (NavDestination) -> Unit,
) {
    Surface(modifier = Modifier.width(116.dp).fillMaxHeight()) {
        Column(
            modifier = Modifier.safeDrawingPadding().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                onClick = { onNavigate(NavDestination.HOME) },
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(bottom = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Image(
                        painter = painterResource(R.drawable.clubhouse_star),
                        contentDescription = null,
                        modifier = Modifier.size(60.dp),
                    )
                    Text(
                        stringResource(NavDestination.HOME.labelResId),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                LEARNING_DESTINATIONS.filterNot { it == NavDestination.HOME }.forEach { destination ->
                    LessonLink(destination, active == destination, onNavigate)
                }
                HorizontalDivider(Modifier.padding(vertical = 6.dp))
                listOf(NavDestination.STATS, NavDestination.SHOP, NavDestination.SETTINGS).forEach { destination ->
                    LessonLink(destination, active == destination, onNavigate)
                }
            }
        }
    }
}

@Composable
private fun LessonLink(destination: NavDestination, active: Boolean, onNavigate: (NavDestination) -> Unit) {
    val palette = subjectPalette(
        when (destination) {
            NavDestination.POEMS -> SubjectPoems
            NavDestination.DICTEE -> SubjectDictee
            NavDestination.CONJUGATION -> SubjectVerbs
            NavDestination.SPEED_MATH -> SubjectMath
            NavDestination.READING -> SubjectReading
            NavDestination.MATH_CHALLENGE -> SubjectArcade
            else -> MaterialTheme.colorScheme.primary
        },
    )
    Surface(
        onClick = { onNavigate(destination) },
        modifier = Modifier.fillMaxWidth().semantics { selected = active },
        shape = RoundedCornerShape(18.dp),
        color = if (active) MaterialTheme.colorScheme.primary else palette.container,
        contentColor = if (active) MaterialTheme.colorScheme.onPrimary else palette.onContainer,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
        ) {
            Icon(
                imageVector = if (active) destination.selectedIcon else destination.unselectedIcon,
                contentDescription = null,
                tint = if (active) MaterialTheme.colorScheme.onPrimary else palette.accent,
            )
            Text(
                text = stringResource(destination.labelResId),
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
