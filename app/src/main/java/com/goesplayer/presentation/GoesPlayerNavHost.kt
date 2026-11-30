package com.goesplayer.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.goesplayer.presentation.home.HomeRoute
import com.goesplayer.library.impl.navigation.libraryGraph
import com.goesplayer.library.toRoute
import com.goesplayer.playback.PlayerRoute
import com.goesplayer.playback.impl.navigation.playerGraph
import com.goesplayer.playback.impl.ui.miniplayer.MiniPlayerRoute
import com.goesplayer.playlists.AddToPlaylistOutcome
import com.goesplayer.playlists.AddToPlaylistRoute
import com.goesplayer.playlists.PlaylistDetailRoute
import com.goesplayer.playlists.impl.navigation.playlistsGraph
import com.goesplayer.presentation.components.UserMessage

private const val ADD_TO_PLAYLIST_MESSAGE_KEY = "add_to_playlist_message"
private const val TRANSITION_DURATION_MS = 400

object GoesPlayerDestinations {
    const val HOME_ROUTE = "home"
}

@Composable
fun GoesPlayerNavGraph(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    startDestination: String = GoesPlayerDestinations.HOME_ROUTE,
) {
    val currentEntry by navController.currentBackStackEntryAsState()
    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            AnimatedVisibility(
                visible = currentEntry?.destination.showsMiniPlayer(),
                enter = expandVertically(tween(TRANSITION_DURATION_MS)),
                exit = shrinkVertically(tween(TRANSITION_DURATION_MS)),
            ) {
                MiniPlayerRoute(onOpenPlayer = { navController.navigate(PlayerRoute) })
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
            enterTransition = { fadeIn(tween(TRANSITION_DURATION_MS)) },
            exitTransition = { fadeOut(tween(TRANSITION_DURATION_MS)) },
            popEnterTransition = { fadeIn(tween(TRANSITION_DURATION_MS)) },
            popExitTransition = { fadeOut(tween(TRANSITION_DURATION_MS)) },
        ) {
            composable(
                route = GoesPlayerDestinations.HOME_ROUTE,
            ) { entry ->
                val addToPlaylistMessage by remember(entry) {
                    entry.savedStateHandle
                        .getStateFlow<UserMessage<AddToPlaylistOutcome>?>(ADD_TO_PLAYLIST_MESSAGE_KEY, null)
                }.collectAsStateWithLifecycle()
                HomeRoute(
                    navigateToCollection = { navController.navigate(it.toRoute()) },
                    navigateToPlaylistDetails = { id -> navController.navigate(PlaylistDetailRoute(id.value)) },
                    navigateToAddToPlaylist = { id -> navController.navigate(AddToPlaylistRoute(listOf(id.value))) },
                    addToPlaylistMessage = addToPlaylistMessage,
                    onAddToPlaylistMessageShown = { id ->
                        entry.savedStateHandle.clearMessageIfShown(ADD_TO_PLAYLIST_MESSAGE_KEY, id)
                    },
                )
            }
            playerGraph(
                onBack = navController::navigateUp,
                transitionDurationMs = TRANSITION_DURATION_MS,
            )
            libraryGraph(onBack = navController::navigateUp)
            playlistsGraph(
                onBack = navController::navigateUp,
                onAddToPlaylistFinished = { outcome ->
                    if (outcome != null) {
                        navController.previousBackStackEntry
                            ?.savedStateHandle
                            ?.set(ADD_TO_PLAYLIST_MESSAGE_KEY, UserMessage(outcome))
                    }
                    navController.popBackStack<AddToPlaylistRoute>(inclusive = true)
                },
            )
        }
    }
}

internal fun NavDestination?.showsMiniPlayer(): Boolean = this?.hasRoute<PlayerRoute>() != true

private fun SavedStateHandle.clearMessageIfShown(key: String, id: Long) {
    if (get<UserMessage<*>>(key)?.id == id) set(key, null)
}
