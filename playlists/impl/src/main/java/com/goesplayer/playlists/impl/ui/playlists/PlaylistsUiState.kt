package com.goesplayer.playlists.impl.ui.playlists

import com.goesplayer.playlists.Playlist
import com.goesplayer.playlists.impl.ui.PlaylistNameError
import com.goesplayer.core.designsystem.component.UserMessage

sealed interface PlaylistsUiState {
    data object Loading : PlaylistsUiState

    data class Loaded(
        val playlists: List<Playlist>,
        val dialog: PlaylistsDialog = PlaylistsDialog.None,
        val userMessage: UserMessage<PlaylistsMessage>? = null,
    ) : PlaylistsUiState
}

sealed interface PlaylistsDialog {
    data object None : PlaylistsDialog
    data class Create(val nameError: PlaylistNameError? = null, val failedAttempts: Int = 0) : PlaylistsDialog
    data class ConfirmDelete(val playlist: Playlist) : PlaylistsDialog
}

enum class PlaylistsMessage { PlaylistDeleted }
