package com.goesplayer.library.impl.ui

import androidx.core.net.toUri
import com.goesplayer.library.Song
import com.goesplayer.presentation.components.DoubleTextWithAlbumItemView

internal fun Song.toItemView(unknownArtist: String) =
    DoubleTextWithAlbumItemView(
        id = id.value,
        name = title,
        artist = artist ?: unknownArtist,
        uri = uri.toUri(),
        thumb = null,
    )
