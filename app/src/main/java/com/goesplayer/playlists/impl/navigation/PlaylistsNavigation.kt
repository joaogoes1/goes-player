package com.goesplayer.playlists.impl.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.goesplayer.playlists.PlaylistDetailRoute
import com.goesplayer.playlists.impl.ui.detail.PlaylistDetailRoute

fun NavGraphBuilder.playlistsGraph(
    onBack: () -> Unit,
    onOpenPlayer: () -> Unit,
) {
    composable<PlaylistDetailRoute> {
        PlaylistDetailRoute(onBack = onBack, onOpenPlayer = onOpenPlayer)
    }
}
