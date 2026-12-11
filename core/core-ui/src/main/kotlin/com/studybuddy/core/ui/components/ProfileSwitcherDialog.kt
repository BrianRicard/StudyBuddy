package com.studybuddy.core.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.studybuddy.core.domain.model.RewardCatalog
import com.studybuddy.core.domain.usecase.profile.ChildProfileSummary
import com.studybuddy.core.ui.R as CoreUiR

private val STARTER_BUDDY_IDS = listOf("bunny", "squirrel", "dog", "cat", "fox", "panda")

/**
 * Shared "Who's Studying?" sibling switcher dialog used by both Home and Settings.
 * Displays every child profile with their live dressed-up [AvatarComposite], supports
 * 1-tap switching, adding a new child profile, and optional deletion (Parent Zone only).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileSwitcherDialog(
    profiles: List<ChildProfileSummary>,
    onSelectProfile: (String) -> Unit,
    onCreateProfile: (name: String, bodyId: String) -> Unit,
    onDismiss: () -> Unit,
    onDeleteProfile: ((String) -> Unit)? = null,
) {
    var showAddForm by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var selectedBodyId by remember { mutableStateOf(STARTER_BUDDY_IDS.first()) }
    val starterCharacters = remember {
        STARTER_BUDDY_IDS.mapNotNull { id -> RewardCatalog.characters.firstOrNull { it.id == id } }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(CoreUiR.string.profiles_switcher_title),
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                profiles.forEach { summary ->
                    Surface(
                        onClick = {
                            onSelectProfile(summary.profile.id)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (summary.isActive) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        },
                        border = if (summary.isActive) {
                            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                        } else {
                            null
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AvatarComposite(
                                config = summary.avatarConfig,
                                size = 44.dp,
                                showGroundShadow = false,
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = summary.profile.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                if (summary.isActive) {
                                    Text(
                                        text = stringResource(CoreUiR.string.profiles_active_badge),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                            if (summary.isActive) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = stringResource(CoreUiR.string.profiles_active_badge),
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            } else if (onDeleteProfile != null && profiles.size > 1) {
                                IconButton(onClick = { onDeleteProfile(summary.profile.id) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = stringResource(CoreUiR.string.profiles_delete_cd),
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                if (!showAddForm) {
                    OutlinedButton(
                        onClick = { showAddForm = true },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(CoreUiR.string.profiles_add_child))
                    }
                }

                AnimatedVisibility(visible = showAddForm) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = newName,
                            onValueChange = { if (it.length <= 24) newName = it },
                            label = { Text(stringResource(CoreUiR.string.profiles_name_label)) },
                            placeholder = { Text(stringResource(CoreUiR.string.profiles_name_hint)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = stringResource(CoreUiR.string.profiles_pick_buddy),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            starterCharacters.forEach { character ->
                                FilterChip(
                                    selected = selectedBodyId == character.id,
                                    onClick = { selectedBodyId = character.id },
                                    label = { Text("${character.emoji} ${character.name}") },
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Button(
                            onClick = {
                                if (newName.isNotBlank()) {
                                    onCreateProfile(newName.trim(), selectedBodyId)
                                    onDismiss()
                                }
                            },
                            enabled = newName.isNotBlank(),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(CoreUiR.string.profiles_create_action))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(CoreUiR.string.cancel))
            }
        },
    )
}
