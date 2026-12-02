package com.goesplayer.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Constraints
import com.goesplayer.core.designsystem.component.LocalUserMessageArea
import com.goesplayer.core.designsystem.component.UserMessageArea
import com.goesplayer.core.designsystem.component.UserMessageHost
import com.goesplayer.core.designsystem.component.UserMessageHostState
import kotlin.math.roundToInt

internal const val TRANSITION_DURATION_MS = 400

@Composable
internal fun AppScaffold(
    barsVisible: Boolean,
    usesNavigationRail: Boolean,
    userMessageHostState: UserMessageHostState,
    miniPlayer: @Composable () -> Unit,
    navigationBar: @Composable () -> Unit,
    navigationRail: @Composable () -> Unit,
    content: @Composable (Modifier) -> Unit,
) {
    val messageArea = remember { UserMessageArea() }
    SubcomposeLayout { constraints ->
        val rail = if (usesNavigationRail) {
            subcompose(AppScaffoldSlot.Rail) {
                NavigationRailSlot(visible = barsVisible, navigationRail = navigationRail)
            }.map { it.measure(constraints.copy(minWidth = 0)) }
        } else {
            emptyList()
        }
        val railWidth = rail.maxOfOrNull { it.width } ?: 0
        val railPadding = PaddingValues(start = railWidth.toDp())
        val contentWidth = (constraints.maxWidth - railWidth).coerceAtLeast(0)
        val content = subcompose(AppScaffoldSlot.Content) {
            CompositionLocalProvider(LocalUserMessageArea provides messageArea) {
                Scaffold(
                    bottomBar = {
                        BottomBars(
                            visible = barsVisible,
                            usesNavigationRail = usesNavigationRail,
                            miniPlayer = miniPlayer,
                            navigationBar = navigationBar,
                        )
                    },
                    modifier = Modifier.consumeWindowInsets(railPadding),
                ) { innerPadding ->
                    val bottomPadding = PaddingValues(bottom = innerPadding.calculateBottomPadding())
                    Box(Modifier.fillMaxSize()) {
                        content(
                            Modifier
                                .padding(bottomPadding)
                                .consumeWindowInsets(bottomPadding)
                        )
                        UserMessageOverlay(
                            state = userMessageHostState,
                            atTheBottom = barsVisible,
                            bottomPadding = bottomPadding,
                            area = messageArea,
                        )
                    }
                }
            }
        }.map { it.measure(constraints.copy(minWidth = contentWidth, maxWidth = contentWidth)) }
        layout(constraints.maxWidth, constraints.maxHeight) {
            rail.forEach { it.placeRelative(0, 0) }
            content.forEach { it.placeRelative(railWidth, 0) }
        }
    }
}

@Composable
private fun UserMessageOverlay(
    state: UserMessageHostState,
    atTheBottom: Boolean,
    bottomPadding: PaddingValues,
    area: UserMessageArea,
) {
    val inArea by remember(area) { derivedStateOf { area.bounds?.isEmpty == false } }
    val onTheArea = !atTheBottom && inArea
    val insets = ScaffoldDefaults.contentWindowInsets
    val hostModifier = when {
        atTheBottom -> Modifier
            .windowInsetsPadding(insets.only(WindowInsetsSides.Horizontal))
            .padding(bottomPadding)
        onTheArea -> Modifier
        else -> Modifier.windowInsetsPadding(insets.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
    }
    Layout(
        content = { UserMessageHost(state = state, modifier = hostModifier) },
        modifier = Modifier.fillMaxSize(),
    ) { measurables, constraints ->
        val bounds = if (onTheArea) area.bounds?.takeUnless { it.isEmpty } else null
        val maxWidth = bounds?.width?.roundToInt()?.coerceAtMost(constraints.maxWidth) ?: constraints.maxWidth
        val host = measurables.single().measure(Constraints(maxWidth = maxWidth, maxHeight = constraints.maxHeight))
        layout(constraints.maxWidth, constraints.maxHeight) {
            val origin = coordinates?.positionInRoot()
            if (bounds != null && origin != null) {
                host.place(
                    x = (bounds.left - origin.x).roundToInt() + (bounds.width.roundToInt() - host.width) / 2,
                    y = (bounds.top - origin.y).roundToInt(),
                )
            } else {
                val y = if (atTheBottom) constraints.maxHeight - host.height else 0
                host.place((constraints.maxWidth - host.width) / 2, y)
            }
        }
    }
}

@Composable
private fun BottomBars(
    visible: Boolean,
    usesNavigationRail: Boolean,
    miniPlayer: @Composable () -> Unit,
    navigationBar: @Composable () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(tween(TRANSITION_DURATION_MS)),
        exit = shrinkVertically(tween(TRANSITION_DURATION_MS)),
    ) {
        Column {
            miniPlayer()
            if (usesNavigationRail) {
                Spacer(
                    Modifier.windowInsetsBottomHeight(
                        ScaffoldDefaults.contentWindowInsets.only(WindowInsetsSides.Bottom)
                    )
                )
            } else {
                navigationBar()
            }
        }
    }
}

@Composable
private fun NavigationRailSlot(
    visible: Boolean,
    navigationRail: @Composable () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = expandHorizontally(tween(TRANSITION_DURATION_MS)),
        exit = shrinkHorizontally(tween(TRANSITION_DURATION_MS)),
        modifier = Modifier.fillMaxHeight(),
    ) {
        navigationRail()
    }
}

private enum class AppScaffoldSlot { Rail, Content }
