package com.goesplayer.presentation.playlistdetails

import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.rememberNavController
import kotlinx.serialization.Serializable

@Serializable
data class PlaylistDetailsRouteConfig(
    val playlistId: Long,
    val name: String,
)

@Composable
fun PlaylistDetailsRoute(
    navigateToPlayer: () -> Unit,
    viewModel: PlaylistDetailsViewModel,
    arguments: PlaylistDetailsRouteConfig,
) {
    PlaylistDetailsScreen(
        onClickAction = { queue, startIndex ->
            viewModel.play(queue, startIndex)
            navigateToPlayer()
        },
        title = arguments.name,
        state = viewModel.viewState.collectAsStateWithLifecycle(),
        navController = rememberNavController(),
    )
}