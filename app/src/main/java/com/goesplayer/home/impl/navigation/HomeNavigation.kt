package com.goesplayer.home.impl.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.goesplayer.home.StartRoute
import com.goesplayer.home.impl.ui.start.StartRoute
import com.goesplayer.playlists.PlaylistId

fun NavGraphBuilder.homeGraph(
    onOpenPlaylist: (PlaylistId) -> Unit,
    onOpenPlaylists: () -> Unit,
    onOpenLibrary: () -> Unit,
) {
    composable<StartRoute> {
        StartRoute(
            onOpenPlaylist = onOpenPlaylist,
            onOpenPlaylists = onOpenPlaylists,
            onOpenLibrary = onOpenLibrary,
        )
    }
}
