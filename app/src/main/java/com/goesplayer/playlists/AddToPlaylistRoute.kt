package com.goesplayer.playlists

import kotlinx.serialization.Serializable

@Serializable
data class AddToPlaylistRoute(val songIds: List<Long>)

enum class AddToPlaylistOutcome { Added, SongUnavailable }
