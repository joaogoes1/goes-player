package com.goesplayer.playlists

import com.goesplayer.library.Song

@JvmInline
value class PlaylistId(val value: Long)

data class Playlist(
    val id: PlaylistId,
    val name: String,
    val songCount: Int,
)

data class PlaylistEntry(
    val position: Int,
    val song: Song,
)

sealed interface CreatePlaylistResult {
    data class Created(val id: PlaylistId) : CreatePlaylistResult
    data object EmptyName : CreatePlaylistResult
    data object DuplicateName : CreatePlaylistResult
}

sealed interface AddToPlaylistResult {
    data object Added : AddToPlaylistResult
    data object AlreadyInPlaylist : AddToPlaylistResult
    data object SongUnavailable : AddToPlaylistResult
    data object PlaylistUnavailable : AddToPlaylistResult
}
