package com.goesplayer.presentation.musiclist

import androidx.compose.runtime.Composable
import com.goesplayer.library.Song
import com.goesplayer.presentation.MusicListRouteConfig

@Composable
fun MusicListRoute(
    onBack: () -> Unit,
    navigateToPlayer: () -> Unit,
    viewModel: MusicListViewModel,
    title: String,
    musicList: List<Song>,
    searchProperties: MusicListRouteConfig
) {
    val filteredMusics = musicList
        .filter {
            var result = true
            if (searchProperties.artist != null) result =
                result && it.artist == searchProperties.artist
            if (searchProperties.album != null) result =
                result && it.artist == searchProperties.artist && it.album == searchProperties.album
            if (searchProperties.genre != null) result =
                result && it.genre == searchProperties.genre
            if (searchProperties.folder != null) result =
                result && it.folderPath == searchProperties.folder
            result
        }

    MusicListScreen(
        onBack = onBack,
        onClickAction = { queue, startIndex ->
            viewModel.play(queue, startIndex)
            navigateToPlayer()
        },
        title = title,
        songList = filteredMusics
    )
}