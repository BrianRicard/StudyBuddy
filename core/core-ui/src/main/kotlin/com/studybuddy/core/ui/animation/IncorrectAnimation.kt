package com.studybuddy.core.ui.animation

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.studybuddy.core.ui.modifier.shake

@Composable
fun IncorrectAnimation(
    trigger: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(modifier = modifier.shake(trigger)) {
        content()
    }
}
