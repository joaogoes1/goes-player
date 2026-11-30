package com.goesplayer.presentation.home

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goesplayer.library.Song
import com.goesplayer.playlists.PlaylistId
import com.goesplayer.playlists.impl.ui.playlists.PlaylistsTabRoute
import com.goesplayer.presentation.MusicListRouteConfig
import com.goesplayer.presentation.home.tabs.AlbumTab
import com.goesplayer.presentation.home.tabs.ArtistTab
import com.goesplayer.presentation.home.tabs.FolderTab
import com.goesplayer.presentation.home.tabs.GenreTab
import com.goesplayer.presentation.home.tabs.MusicTab
import com.goesplayer.presentation.home.tabs.StartTab

@Composable
fun HomeRoute(
    navigateToPlayer: () -> Unit,
    navigateToMusicList: (MusicListRouteConfig) -> Unit,
    navigateToPlaylistDetails: (PlaylistId) -> Unit,
    songs: List<Song>,
    homeViewModel: HomeViewModel,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val userMessage by homeViewModel.userMessage.collectAsStateWithLifecycle()
    val duplicateSongPrompt by homeViewModel.duplicateSongPrompt.collectAsStateWithLifecycle()

    HomeScreen(
        playerViewState = homeViewModel.playerViewState.collectAsStateWithLifecycle(),
        snackbarHostState = snackbarHostState,
        userMessage = userMessage,
        onMessageShown = homeViewModel::onMessageShown,
        duplicateSongPrompt = duplicateSongPrompt,
        onConfirmDuplicateSong = homeViewModel::confirmDuplicateSong,
        onDismissDuplicateSong = homeViewModel::dismissDuplicateSong,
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
                addMusicToPlaylistAction = homeViewModel::addSongToPlaylist,
                getPlaylistsAction = homeViewModel::getPlaylist,
                songList = songs,
            )
            HomeTab.Artists -> ArtistTab(openArtistMusics = navigateToMusicList, songList = songs)
            HomeTab.Albums -> AlbumTab(openAlbumMusics = navigateToMusicList, songList = songs)
            HomeTab.Genres -> GenreTab(openGenreMusics = navigateToMusicList, songList = songs)
            HomeTab.Folders -> FolderTab(openFolderMusics = navigateToMusicList, songList = songs)
        }
    }
}
