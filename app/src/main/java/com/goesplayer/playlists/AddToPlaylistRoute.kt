package com.goesplayer.playlists

import kotlinx.serialization.Serializable

@Serializable
data class AddToPlaylistRoute(val songIds: List<Long>) {
    companion object {
        const val OUTCOME_KEY = "add_to_playlist_outcome"
    }
}

enum class AddToPlaylistOutcome { Added, SongUnavailable }
