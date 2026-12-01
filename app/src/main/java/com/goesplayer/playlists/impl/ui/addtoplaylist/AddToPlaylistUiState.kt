package com.goesplayer.playlists.impl.ui.addtoplaylist

import com.goesplayer.library.Song
import com.goesplayer.playlists.Playlist
import com.goesplayer.playlists.impl.ui.PlaylistNameError

sealed interface AddToPlaylistUiState {
    data object Loading : AddToPlaylistUiState

    data class Loaded(
        val songs: List<Song>,
        val playlists: List<Playlist>,
        val dialog: AddToPlaylistDialog = AddToPlaylistDialog.None,
        val finished: Finished? = null,
    ) : AddToPlaylistUiState
}

sealed interface AddToPlaylistDialog {
    data object None : AddToPlaylistDialog
    data class Create(val nameError: PlaylistNameError? = null, val failedAttempts: Int = 0) : AddToPlaylistDialog
    data class ConfirmDuplicates(val songTitles: List<String>, val playlistName: String) : AddToPlaylistDialog
}

enum class AddToPlaylistOutcome { Added, SongUnavailable }

data class Finished(val outcome: AddToPlaylistOutcome?)
