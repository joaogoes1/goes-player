package com.goesplayer.presentation.home

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goesplayer.library.Song
import com.goesplayer.library.SongCollection
import com.goesplayer.library.SongId
import com.goesplayer.playlists.AddToPlaylistOutcome
import com.goesplayer.playlists.PlaylistId
import com.goesplayer.playlists.impl.ui.playlists.PlaylistsTabRoute
import com.goesplayer.presentation.home.tabs.AlbumTab
import com.goesplayer.presentation.home.tabs.ArtistTab
import com.goesplayer.presentation.home.tabs.FolderTab
import com.goesplayer.presentation.home.tabs.GenreTab
import com.goesplayer.presentation.home.tabs.MusicTab
import com.goesplayer.presentation.home.tabs.StartTab

@Composable
fun HomeRoute(
    navigateToPlayer: () -> Unit,
    navigateToCollection: (SongCollection) -> Unit,
    navigateToPlaylistDetails: (PlaylistId) -> Unit,
    navigateToAddToPlaylist: (SongId) -> Unit,
    addToPlaylistOutcome: AddToPlaylistOutcome?,
    onAddToPlaylistOutcomeShown: () -> Unit,
    songs: List<Song>,
    homeViewModel: HomeViewModel,
) {
    val snackbarHostState = remember { SnackbarHostState() }

    HomeScreen(
        playerViewState = homeViewModel.playerViewState.collectAsStateWithLifecycle(),
        snackbarHostState = snackbarHostState,
        userMessage = addToPlaylistOutcome?.toHomeMessage(),
        onMessageShown = onAddToPlaylistOutcomeShown,
        navigateToPlayer = navigateToPlayer,
        skipToPreviousAction = homeViewModel::skipToPrevious,
        playOrPauseAction = homeViewModel::togglePlayPause,
        skipToNextAction = homeViewModel::skipToNext,
    ) { tab ->
        when (tab) {
            HomeTab.Start -> StartTab()
            HomeTab.Playlists -> PlaylistsTabRoute(onOpenPlaylist = navigateToPlaylistDetails)
            HomeTab.Songs -> MusicTab(
                playSongs = { queue, startIndex ->
                    homeViewModel.playSongs(queue, startIndex)
                    navigateToPlayer()
                },
                openAddToPlaylist = navigateToAddToPlaylist,
                songList = songs,
            )
            HomeTab.Artists -> ArtistTab(openCollection = navigateToCollection, songList = songs)
            HomeTab.Albums -> AlbumTab(openCollection = navigateToCollection, songList = songs)
            HomeTab.Genres -> GenreTab(openCollection = navigateToCollection, songList = songs)
            HomeTab.Folders -> FolderTab(openCollection = navigateToCollection, songList = songs)
        }
    }
}

private fun AddToPlaylistOutcome.toHomeMessage(): HomeMessage = when (this) {
    AddToPlaylistOutcome.Added -> HomeMessage.SongAddedToPlaylist
    AddToPlaylistOutcome.SongUnavailable -> HomeMessage.SongUnavailable
}
