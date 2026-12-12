package com.studybuddy.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.studybuddy.core.domain.model.RewardCategory
import com.studybuddy.core.domain.model.RewardItem

data class RewardReveal(val item: RewardItem, override val message: String) : SnackbarVisuals {
    override val actionLabel: String? = null
    override val withDismissAction = false
    override val duration = SnackbarDuration.Short
}

/** A small unlock celebration that doesn't take over the screen or block browsing. */
@Composable
fun BoutiqueSnackbarHost(state: SnackbarHostState) {
    SnackbarHost(state) { data ->
        val reveal = data.visuals as? RewardReveal
        if (reveal == null) {
            Snackbar(data)
        } else {
            val item = reveal.item
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = BoutiqueTokens.HeroShape,
                shadowElevation = 6.dp,
                modifier = Modifier.padding(12.dp).semantics { liveRegion = LiveRegionMode.Polite },
            ) {
                Box {
                    AvatarEffectLayer(
                        effectId = if (item.category == RewardCategory.EFFECT) item.id else "effect_stars",
                        modifier = Modifier.matchParentSize(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = Modifier.size(60.dp), contentAlignment = Alignment.Center) {
                            when (item.category) {
                                RewardCategory.CHARACTER ->
                                    CharacterPreview(item.id.removePrefix("char_"), size = 60.dp)
                                RewardCategory.HAT, RewardCategory.FACE, RewardCategory.OUTFIT, RewardCategory.PET ->
                                    AccessoryPreview(item.id, size = 52.dp)
                                else -> Text(item.icon, fontSize = 34.sp)
                            }
                        }
                        Text(
                            reveal.message,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }
        }
    }
}
