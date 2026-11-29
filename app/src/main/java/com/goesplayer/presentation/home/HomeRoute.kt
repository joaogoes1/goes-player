package com.goesplayer.presentation.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goesplayer.library.Song
import com.goesplayer.presentation.MusicListRouteConfig

@Composable
fun HomeRoute(
    navigateToPlayer: () -> Unit,
    navigateToMusicList: (MusicListRouteConfig) -> Unit,
    navigateToPlaylistDetails: (Long, String) -> Unit,
    songs: List<Song>,
    homeViewModel: HomeViewModel,
) {
    val userMessage by homeViewModel.userMessage.collectAsStateWithLifecycle()
    val duplicateSongPrompt by homeViewModel.duplicateSongPrompt.collectAsStateWithLifecycle()

    HomeScreen(
        playSongs = { queue, startIndex ->
            homeViewModel.playSongs(queue, startIndex)
            navigateToPlayer()
        },
        deletePlaylistAction = homeViewModel::deletePlaylist,
        createPlaylistAction = homeViewModel::createPlaylist,
        showPlaylistDetailsAction = { playlist ->
            navigateToPlaylistDetails(playlist.id.value, playlist.name)
        },
        skipToPreviousAction = homeViewModel::skipToPrevious,
        playOrPauseAction = homeViewModel::togglePlayPause,
        skipToNextAction = homeViewModel::skipToNext,
        navigateToMusicList = navigateToMusicList,
        navigateToPlayer = navigateToPlayer,
        songList = songs,
        playerViewState = homeViewModel.playerViewState.collectAsStateWithLifecycle(),
        addMusicToPlaylistAction = homeViewModel::addSongToPlaylist,
        getPlaylistsAction = homeViewModel::getPlaylist,
        playlistTabViewState = homeViewModel.playlistTabViewState.collectAsStateWithLifecycle(),
        userMessage = userMessage,
        onMessageShown = homeViewModel::onMessageShown,
        duplicateSongPrompt = duplicateSongPrompt,
        onConfirmDuplicateSong = homeViewModel::confirmDuplicateSong,
        onDismissDuplicateSong = homeViewModel::dismissDuplicateSong,
    )
}
