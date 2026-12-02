package com.goesplayer.playlists.impl.ui.detail

import com.goesplayer.playback.CurrentSong
import com.goesplayer.playlists.PlaylistEntry

sealed interface PlaylistDetailUiState {
    data object Loading : PlaylistDetailUiState

    data class Gone(val deletedHere: Boolean) : PlaylistDetailUiState

    data class Loaded(
        val name: String,
        val coverUris: List<String>,
        val totalDurationMs: Long,
        val entries: List<PlaylistEntry>,
        val currentSong: CurrentSong? = null,
        val options: PlaylistEntryOptions? = null,
        val entryToRemove: PlaylistEntry? = null,
        val confirmingDelete: Boolean = false,
    ) : PlaylistDetailUiState
}

data class PlaylistEntryOptions(
    val entry: PlaylistEntry,
    val canOpenAlbum: Boolean,
    val canOpenArtist: Boolean,
)
