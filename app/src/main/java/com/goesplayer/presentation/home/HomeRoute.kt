package com.goesplayer.presentation.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.livedata.observeAsState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goesplayer.presentation.MainActivityViewModel
import com.goesplayer.presentation.MusicListRouteConfig

@Composable
fun HomeRoute(
    navigateToPlayer: () -> Unit,
    navigateToMusicList: (MusicListRouteConfig) -> Unit,
    navigateToPlaylistDetails: (Long, String) -> Unit,
    activityViewModel: MainActivityViewModel,
    homeViewModel: HomeViewModel,
) {
    homeViewModel.loadPlaylists()
    val playlistViewState = homeViewModel
        .playlistTabViewState
        .observeAsState(PlaylistTabViewState.Loading)

    HomeScreen(
        playSongs = { queue, startIndex ->
            homeViewModel.playSongs(queue, startIndex)
            navigateToPlayer()
        },
        deletePlaylistAction = homeViewModel::deletePlaylist,
        createPlaylistAction = homeViewModel::createPlaylist,
        showPlaylistDetailsAction = { playlist ->
            navigateToPlaylistDetails(playlist.id, playlist.name)
        },
        loadPlaylistsRetryAction = homeViewModel::loadPlaylists,
        skipToPreviousAction = homeViewModel::skipToPrevious,
        playOrPauseAction = homeViewModel::togglePlayPause,
        skipToNextAction = homeViewModel::skipToNext,
        navigateToMusicList = navigateToMusicList,
        navigateToPlayer = navigateToPlayer,
        songList = activityViewModel.songList,
        playerViewState = homeViewModel.playerViewState.collectAsStateWithLifecycle(),
        addMusicToPlaylistAction = homeViewModel::addMusicToPlaylist,
        getPlaylistsAction = homeViewModel::getPlaylist,
        playlistTabViewState = playlistViewState,
    )
}
