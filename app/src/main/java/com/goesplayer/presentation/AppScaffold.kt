package com.goesplayer.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.goesplayer.presentation.components.UserMessageHost
import com.goesplayer.presentation.components.UserMessageHostState

internal const val TRANSITION_DURATION_MS = 400

@Composable
internal fun AppScaffold(
    barsVisible: Boolean,
    userMessageHostState: UserMessageHostState,
    miniPlayer: @Composable () -> Unit,
    navigationBar: @Composable () -> Unit,
    content: @Composable (Modifier) -> Unit,
) {
    Scaffold(
        snackbarHost = { UserMessageHost(userMessageHostState) },
        bottomBar = {
            AnimatedVisibility(
                visible = barsVisible,
                enter = expandVertically(tween(TRANSITION_DURATION_MS)),
                exit = shrinkVertically(tween(TRANSITION_DURATION_MS)),
            ) {
                Column {
                    miniPlayer()
                    navigationBar()
                }
            }
        },
    ) { innerPadding ->
        val bottomPadding = PaddingValues(bottom = innerPadding.calculateBottomPadding())
        content(
            Modifier
                .padding(bottomPadding)
                .consumeWindowInsets(bottomPadding)
        )
    }
}
