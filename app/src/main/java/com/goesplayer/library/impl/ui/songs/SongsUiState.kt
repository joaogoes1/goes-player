package com.goesplayer.library.impl.ui.songs

import com.goesplayer.library.Song
import com.goesplayer.playback.CurrentSong

sealed interface SongsUiState {
    data object Loading : SongsUiState

    data class Empty(val isSyncing: Boolean) : SongsUiState

    data class Loaded(
        val songs: List<Song>,
        val currentSong: CurrentSong? = null,
        val optionsSong: Song? = null,
    ) : SongsUiState
}
