package com.goesplayer.playlists.impl.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import com.goesplayer.library.SongCollection
import com.goesplayer.library.SongId
import com.goesplayer.playlists.AddToPlaylistRoute
import com.goesplayer.playlists.PlaylistDetailRoute
import com.goesplayer.playlists.PlaylistId
import com.goesplayer.playlists.PlaylistsRoute
import com.goesplayer.playlists.impl.ui.addtoplaylist.AddToPlaylistRoute
import com.goesplayer.playlists.impl.ui.detail.PlaylistDetailRoute
import com.goesplayer.playlists.impl.ui.playlists.PlaylistsRoute
import com.goesplayer.core.designsystem.component.BottomPanelDialogProperties
import com.goesplayer.core.designsystem.component.UserMessageHostState

fun NavGraphBuilder.playlistsGraph(
    userMessageHostState: UserMessageHostState,
    onBack: () -> Unit,
    onOpenPlaylist: (PlaylistId) -> Unit,
    onOpenCollection: (SongCollection) -> Unit,
    onOpenAddToPlaylist: (SongId) -> Unit,
    onAddToPlaylistClosed: () -> Unit,
) {
    composable<PlaylistsRoute> {
        PlaylistsRoute(
            userMessageHostState = userMessageHostState,
            onOpenPlaylist = onOpenPlaylist,
        )
    }
    composable<PlaylistDetailRoute> {
        PlaylistDetailRoute(
            userMessageHostState = userMessageHostState,
            onBack = onBack,
            onOpenCollection = onOpenCollection,
            onOpenAddToPlaylist = onOpenAddToPlaylist,
        )
    }
    dialog<AddToPlaylistRoute>(dialogProperties = BottomPanelDialogProperties) {
        AddToPlaylistRoute(
            userMessageHostState = userMessageHostState,
            onClose = onAddToPlaylistClosed,
        )
    }
}
