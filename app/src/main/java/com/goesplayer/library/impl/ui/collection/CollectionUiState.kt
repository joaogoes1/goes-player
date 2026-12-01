package com.goesplayer.library.impl.ui.collection

import com.goesplayer.library.ArtistId
import com.goesplayer.library.Song
import com.goesplayer.playback.CurrentSong

sealed interface CollectionUiState {
    data object Loading : CollectionUiState

    data object Gone : CollectionUiState

    data class Loaded(
        val header: CollectionHeader,
        val totalDurationMs: Long,
        val songs: List<Song>,
        val currentSong: CurrentSong? = null,
        val options: CollectionSongOptions? = null,
    ) : CollectionUiState
}

sealed interface CollectionHeader {
    data class Artist(val name: String?) : CollectionHeader

    data class Album(val title: String?, val artist: AlbumArtist?, val artworkUri: String) : CollectionHeader

    data class Genre(val name: String?) : CollectionHeader

    data class Folder(val name: String) : CollectionHeader
}

data class AlbumArtist(val id: ArtistId, val name: String)

data class CollectionSongOptions(
    val song: Song,
    val canOpenAlbum: Boolean,
    val canOpenArtist: Boolean,
)
