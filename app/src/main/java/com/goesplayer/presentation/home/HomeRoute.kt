package com.goesplayer.presentation.home

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.goesplayer.library.SongCollection
import com.goesplayer.home.impl.ui.start.StartTabRoute
import com.goesplayer.library.SongId
import com.goesplayer.library.impl.ui.albums.AlbumsTabRoute
import com.goesplayer.library.impl.ui.artists.ArtistsTabRoute
import com.goesplayer.library.impl.ui.folders.FoldersTabRoute
import com.goesplayer.library.impl.ui.genres.GenresTabRoute
import com.goesplayer.library.impl.ui.songs.SongsTabRoute
import com.goesplayer.playlists.AddToPlaylistOutcome
import com.goesplayer.playlists.PlaylistId
import com.goesplayer.playlists.impl.ui.playlists.PlaylistsTabRoute
import com.goesplayer.presentation.components.UserMessage

@Composable
fun HomeRoute(
    navigateToCollection: (SongCollection) -> Unit,
    navigateToPlaylistDetails: (PlaylistId) -> Unit,
    navigateToAddToPlaylist: (SongId) -> Unit,
    addToPlaylistMessage: UserMessage<AddToPlaylistOutcome>?,
    onAddToPlaylistMessageShown: (Long) -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }

    HomeScreen(
        snackbarHostState = snackbarHostState,
        userMessage = addToPlaylistMessage,
        onMessageShown = onAddToPlaylistMessageShown,
    ) { tab ->
        when (tab) {
            HomeTab.Start -> StartTabRoute()
            HomeTab.Playlists -> PlaylistsTabRoute(onOpenPlaylist = navigateToPlaylistDetails)
            HomeTab.Songs -> SongsTabRoute(onOpenAddToPlaylist = navigateToAddToPlaylist)
            HomeTab.Artists -> ArtistsTabRoute(onOpenCollection = navigateToCollection)
            HomeTab.Albums -> AlbumsTabRoute(onOpenCollection = navigateToCollection)
            HomeTab.Genres -> GenresTabRoute(onOpenCollection = navigateToCollection)
            HomeTab.Folders -> FoldersTabRoute(onOpenCollection = navigateToCollection)
        }
    }
}
