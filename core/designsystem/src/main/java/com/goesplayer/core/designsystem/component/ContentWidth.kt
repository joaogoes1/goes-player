package com.goesplayer.core.designsystem.component

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

val MaxContentWidth = 840.dp

fun Modifier.maxContentWidth(): Modifier = fillMaxWidth()
    .wrapContentWidth()
    .widthIn(max = MaxContentWidth)
    .fillMaxWidth()

fun contentSidePadding(availableWidth: Dp): Dp = ((availableWidth - MaxContentWidth) / 2).coerceAtLeast(0.dp)

@Composable
fun MaxContentWidthBox(
    modifier: Modifier = Modifier,
    content: @Composable (sidePadding: Dp) -> Unit,
) {
    BoxWithConstraints(modifier = modifier) {
        content(contentSidePadding(maxWidth))
    }
}
