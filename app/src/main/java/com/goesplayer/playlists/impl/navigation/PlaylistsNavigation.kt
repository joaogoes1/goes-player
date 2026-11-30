package com.goesplayer.playlists.impl.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import com.goesplayer.playlists.AddToPlaylistOutcome
import com.goesplayer.playlists.AddToPlaylistRoute
import com.goesplayer.playlists.PlaylistDetailRoute
import com.goesplayer.playlists.impl.ui.addtoplaylist.AddToPlaylistRoute
import com.goesplayer.playlists.impl.ui.detail.PlaylistDetailRoute

fun NavGraphBuilder.playlistsGraph(
    onBack: () -> Unit,
    onOpenPlayer: () -> Unit,
    onAddToPlaylistFinished: (AddToPlaylistOutcome?) -> Unit,
) {
    composable<PlaylistDetailRoute> {
        PlaylistDetailRoute(onBack = onBack, onOpenPlayer = onOpenPlayer)
    }
    dialog<AddToPlaylistRoute> {
        AddToPlaylistRoute(onFinish = onAddToPlaylistFinished)
    }
}
