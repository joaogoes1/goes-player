package com.goesplayer.presentation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.goesplayer.presentation.home.HomeRoute
import com.goesplayer.presentation.player.PlayerRoute
import com.goesplayer.library.impl.navigation.libraryGraph
import com.goesplayer.library.toRoute
import com.goesplayer.playlists.AddToPlaylistOutcome
import com.goesplayer.playlists.AddToPlaylistRoute
import com.goesplayer.playlists.PlaylistDetailRoute
import com.goesplayer.playlists.impl.navigation.playlistsGraph
import com.goesplayer.presentation.components.UserMessage

private const val ADD_TO_PLAYLIST_MESSAGE_KEY = "add_to_playlist_message"
private const val TRANSITION_DURATION_MS = 400

object GoesPlayerDestinations {
    const val PLAYER_ROUTE = "player"
    const val HOME_ROUTE = "home"
}

@Composable
fun GoesPlayerNavGraph(
    activityViewModel: MainActivityViewModel,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    startDestination: String = GoesPlayerDestinations.HOME_ROUTE,
) {
    val songs by activityViewModel.songs.collectAsStateWithLifecycle()
    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier,
        enterTransition = { fadeIn(tween(TRANSITION_DURATION_MS)) },
        exitTransition = { fadeOut(tween(TRANSITION_DURATION_MS)) },
        popEnterTransition = { fadeIn(tween(TRANSITION_DURATION_MS)) },
        popExitTransition = { fadeOut(tween(TRANSITION_DURATION_MS)) },
    ) {
        composable(
            route = GoesPlayerDestinations.HOME_ROUTE,
        ) { entry ->
            val addToPlaylistMessage by remember(entry) {
                entry.savedStateHandle.getStateFlow<UserMessage<AddToPlaylistOutcome>?>(ADD_TO_PLAYLIST_MESSAGE_KEY, null)
            }.collectAsStateWithLifecycle()
            HomeRoute(
                navigateToPlayer = { navController.navigate(GoesPlayerDestinations.PLAYER_ROUTE) },
                navigateToCollection = { navController.navigate(it.toRoute()) },
                navigateToPlaylistDetails = { id -> navController.navigate(PlaylistDetailRoute(id.value)) },
                navigateToAddToPlaylist = { id -> navController.navigate(AddToPlaylistRoute(listOf(id.value))) },
                addToPlaylistMessage = addToPlaylistMessage,
                onAddToPlaylistMessageShown = { id ->
                    entry.savedStateHandle.clearMessageIfShown(ADD_TO_PLAYLIST_MESSAGE_KEY, id)
                },
                songs = songs,
                homeViewModel = hiltViewModel(),
            )
        }
        composable(
            route = GoesPlayerDestinations.PLAYER_ROUTE,
            enterTransition = {
                return@composable slideIntoContainer(
                    AnimatedContentTransitionScope.SlideDirection.Up, tween(TRANSITION_DURATION_MS)
                )
            }
        ) {
            PlayerRoute(
                viewModel = hiltViewModel(),
                onBack = navController::navigateUp,
            )
        }
        libraryGraph(
            onBack = navController::navigateUp,
            onOpenPlayer = { navController.navigate(GoesPlayerDestinations.PLAYER_ROUTE) },
        )
        playlistsGraph(
            onBack = navController::navigateUp,
            onOpenPlayer = { navController.navigate(GoesPlayerDestinations.PLAYER_ROUTE) },
            onAddToPlaylistFinished = { outcome ->
                if (outcome != null) {
                    navController.previousBackStackEntry?.savedStateHandle?.set(ADD_TO_PLAYLIST_MESSAGE_KEY, UserMessage(outcome))
                }
                navController.popBackStack<AddToPlaylistRoute>(inclusive = true)
            },
        )
    }
}

private fun SavedStateHandle.clearMessageIfShown(key: String, id: Long) {
    if (get<UserMessage<*>>(key)?.id == id) set(key, null)
}
