package com.goesplayer.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

@Composable
fun windowSize(): DpSize = LocalWindowInfo.current.containerDpSize

@Composable
fun isLowWindow(): Boolean = isLowWindow(windowSize().height)

@Composable
fun isSideBySideWindow(): Boolean = windowSize().let { isSideBySide(it.width, it.height) }

fun isLowWindow(height: Dp): Boolean = height < LOW_WINDOW_HEIGHT

fun isLargeWindow(size: DpSize): Boolean = size.width >= MEDIUM_WINDOW_WIDTH && !isLowWindow(size.height)

fun isSideBySide(width: Dp, height: Dp): Boolean = width > height && width >= MIN_SIDE_BY_SIDE_WIDTH

fun usesNavigationRail(width: Dp, height: Dp): Boolean =
    width >= MEDIUM_WINDOW_WIDTH || isSideBySide(width, height)

private val LOW_WINDOW_HEIGHT = 480.dp
private val MIN_SIDE_BY_SIDE_WIDTH = 560.dp
private val MEDIUM_WINDOW_WIDTH = 600.dp
