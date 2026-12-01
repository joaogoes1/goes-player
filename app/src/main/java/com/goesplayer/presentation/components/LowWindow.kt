package com.goesplayer.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp

@Composable
fun isLowWindow(): Boolean {
    val height = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
    return height < LOW_WINDOW_HEIGHT
}

private val LOW_WINDOW_HEIGHT = 480.dp
