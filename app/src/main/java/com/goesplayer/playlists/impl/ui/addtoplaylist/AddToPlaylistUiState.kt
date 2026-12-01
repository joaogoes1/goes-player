package com.goesplayer.playlists.impl.ui.addtoplaylist

import com.goesplayer.playlists.Playlist
import com.goesplayer.playlists.PlaylistId

sealed interface AddToPlaylistUiState {
    data object Loading : AddToPlaylistUiState

    data class Loaded(
        val playlists: List<Playlist>,
        val selectedId: PlaylistId? = null,
        val duplicatePrompt: DuplicatePrompt? = null,
        val finished: Finished? = null,
    ) : AddToPlaylistUiState
}

data class DuplicatePrompt(
    val songTitles: List<String>,
    val playlistName: String,
)

enum class AddToPlaylistOutcome { Added, SongUnavailable }

data class Finished(val outcome: AddToPlaylistOutcome?)
