package com.goesplayer.presentation.home.tabs

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.goesplayer.R
import com.goesplayer.library.Song
import com.goesplayer.library.SongCollection
import com.goesplayer.presentation.components.SingleTextList

@Composable
fun ArtistTab(
    openCollection: (SongCollection) -> Unit,
    songList: List<Song>
) {
    val artistsList = songList.filterArtists()
    SingleTextList(
        title = stringResource(R.string.artist_fragment_title),
        items = artistsList,
        key = { it.artistId.value },
        text = { it.artist },
        emptyStateMessage = stringResource(R.string.artist_tab_empty_state_message),
        onClick = { openCollection(SongCollection.ByArtist(it.artistId)) },
    )
}

private fun List<Song>.filterArtists() =
    this
        .filter { it.artist != "<unknown>" }
        .distinctBy { it.artistId }
        .sortedBy { it.artist }
