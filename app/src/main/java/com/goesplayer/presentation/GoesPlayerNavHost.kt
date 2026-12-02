package com.goesplayer.presentation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.NavHost
import com.goesplayer.home.StartRoute
import com.goesplayer.home.impl.navigation.homeGraph
import com.goesplayer.library.SongCollection
import com.goesplayer.library.SongId
import com.goesplayer.library.impl.navigation.libraryGraph
import com.goesplayer.library.toRoute
import com.goesplayer.playback.PlayerRoute
import com.goesplayer.playback.impl.navigation.playerGraph
import com.goesplayer.playback.impl.ui.miniplayer.MiniPlayerRoute
import com.goesplayer.playback.impl.ui.skipped.SkippedSongNotice
import com.goesplayer.playlists.AddToPlaylistRoute
import com.goesplayer.playlists.impl.navigation.playlistsGraph
import com.goesplayer.core.designsystem.component.UserMessageHostState
import com.goesplayer.core.designsystem.component.rememberUserMessageHostState

@Composable
fun GoesPlayerNavGraph() {
    val navigationState = rememberAppNavigationState()
    val navController = navigationState.navController
    val userMessageHostState = rememberUserMessageHostState()
    val onOpenCollection: (SongCollection) -> Unit = { navController.navigate(it.toRoute()) }
    val onOpenAddToPlaylist: (SongId) -> Unit = { navController.navigate(AddToPlaylistRoute(listOf(it.value))) }
    SkippedSongNotice(userMessageHostState)
    AppNavHost(
        navigationState = navigationState,
        userMessageHostState = userMessageHostState,
        miniPlayer = { MiniPlayerRoute(onOpenPlayer = { navController.navigate(PlayerRoute) }) },
    ) {
        homeGraph(
            onOpenPlaylist = navigationState::openPlaylist,
            onOpenPlaylists = { navigationState.openTopLevelRoot(TopLevelDestination.Playlists) },
            onOpenLibrary = { navigationState.openTopLevelRoot(TopLevelDestination.Library) },
        )
        libraryGraph(
            onBack = navController::navigateUp,
            onOpenCollection = onOpenCollection,
            onOpenAddToPlaylist = onOpenAddToPlaylist,
        )
        playlistsGraph(
            userMessageHostState = userMessageHostState,
            onBack = navController::navigateUp,
            onOpenPlaylist = navigationState::openPlaylist,
            onOpenCollection = onOpenCollection,
            onOpenAddToPlaylist = onOpenAddToPlaylist,
            onAddToPlaylistClosed = { navController.popBackStack<AddToPlaylistRoute>(inclusive = true) },
        )
        playerGraph(
            onBack = navController::navigateUp,
            onOpenCollection = navigationState::openCollectionFromPlayer,
            onOpenAddToPlaylist = onOpenAddToPlaylist,
            transitionDurationMs = TRANSITION_DURATION_MS,
        )
    }
}

@Composable
internal fun AppNavHost(
    navigationState: AppNavigationState,
    userMessageHostState: UserMessageHostState,
    miniPlayer: @Composable () -> Unit,
    graph: NavGraphBuilder.() -> Unit,
) {
    val navController = navigationState.navController
    AppScaffold(
        barsVisible = navigationState.barsVisible,
        usesNavigationRail = usesNavigationRailWindow(),
        userMessageHostState = userMessageHostState,
        miniPlayer = miniPlayer,
        navigationBar = {
            AppNavigationBar(
                selected = navigationState.selected,
                onSelect = navigationState::navigateTo,
            )
        },
        navigationRail = {
            AppNavigationRail(
                selected = navigationState.selected,
                onSelect = navigationState::navigateTo,
            )
        },
    ) { modifier ->
        NavHost(
            navController = navController,
            startDestination = StartRoute,
            modifier = modifier,
            enterTransition = { fadeIn(tween(TRANSITION_DURATION_MS)) },
            exitTransition = { fadeOut(tween(TRANSITION_DURATION_MS)) },
            popEnterTransition = { fadeIn(tween(TRANSITION_DURATION_MS)) },
            popExitTransition = { fadeOut(tween(TRANSITION_DURATION_MS)) },
            builder = graph,
        )
    }
}
