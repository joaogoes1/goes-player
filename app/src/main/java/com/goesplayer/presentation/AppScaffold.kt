package com.goesplayer.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.SubcomposeLayout
import com.goesplayer.presentation.components.UserMessageHost
import com.goesplayer.presentation.components.UserMessageHostState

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
            Scaffold(
                snackbarHost = { UserMessageHost(userMessageHostState) },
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
                content(
                    Modifier
                        .padding(bottomPadding)
                        .consumeWindowInsets(bottomPadding)
                )
            }
        }.map { it.measure(constraints.copy(minWidth = contentWidth, maxWidth = contentWidth)) }
        layout(constraints.maxWidth, constraints.maxHeight) {
            rail.forEach { it.placeRelative(0, 0) }
            content.forEach { it.placeRelative(railWidth, 0) }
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
